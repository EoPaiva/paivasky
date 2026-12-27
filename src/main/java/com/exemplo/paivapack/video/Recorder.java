package com.exemplo.paivapack.video;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.ClipPlan;
import com.exemplo.paivapack.core.ClipRing;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Mp4;
import com.exemplo.paivapack.core.Yuv;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.ui.InkScreen;
import com.exemplo.paivapack.world.Highlights;
import com.exemplo.paivapack.world.SkyBlock;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.slf4j.LoggerFactory;

/**
 * Guarda os últimos segundos do mundo na memória e, quando um destaque acontece, faz deles um vídeo. Desligado, não existe nada disto: nem
 * memória, nem thread, nem codificador. A imagem é tirada antes de o jogo desenhar o chat e os painéis.
 */
public final class Recorder {
    /** A maior duração de um vídeo com vários destaques. */
    static final long LONGEST = 60_000;
    /** Só os segundos comprimidos. Com os quadros a caminho e os da placa de vídeo, o total fica abaixo de 96 MiB. */
    private static final long MEMORY = 48L << 20;
    private static final int WAITING = 3;
    /** Quantos quadros olhar antes de decidir que o computador não acompanha. */
    private static final int JUDGE = 200;

    private sealed interface Job { }

    private record Picture(byte[] rgba, long at) implements Job { }

    private record Mark(String id, long at) implements Job { }

    private record Close(long at) implements Job { }

    /** Uma gravação, do começo até a pausa seguinte. Nada dela passa para a próxima, que pode ser de outro perfil. */
    private static final class Session {
        final Path folder;
        final int width;
        final int height;
        final int fps;
        final long before;
        final long after;
        final FrameGrab grab;
        final BlockingQueue<Job> jobs = new ArrayBlockingQueue<>(64);
        final AtomicInteger inside = new AtomicInteger();
        final ArrayDeque<byte[]> spare = new ArrayDeque<>();
        long next;
        int seen;
        int lost;
        volatile boolean failed;

        Session(Path folder, int width, int height, int fps, long before, long after) {
            this.folder = folder;
            this.width = width;
            this.height = height;
            this.fps = fps;
            this.before = before;
            this.after = after;
            grab = new FrameGrab(width, height);
        }
    }

    /** A janela do jogo está na frente. A prova automática troca isto, porque ela roda por trás. */
    public static BooleanSupplier focused = () -> Minecraft.getInstance().isWindowActive();

    private static Session session;
    private static Thread worker;
    private static String why = "";
    private static String broken = "";
    private static boolean full;
    private static boolean slow;
    /** Os vídeos de destaques favoritos: a limpeza automática não encosta neles. */
    private static volatile Set<String> kept = Set.of();

    private Recorder() { }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("gravacao", "Gravação", "Recording", Stack.Side.CORNER, () -> c.clipVideo && c.clipPanel, Recorder::rows, () -> List.of(Row.of(t("Gravando", "Recording"), "15s", Colors.DANGER))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> tick());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            stop();
            Thread last = worker;
            if (last != null) try {
                last.join(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private static List<Row> rows() {
        if (!SkyBlock.active()) return List.of();
        return List.of(session != null ? Row.of(t("Gravando", "Recording"), PaivaPack.config().clipBefore + "s", Colors.DANGER) : Row.of(t("Gravação parada", "Recording paused"), why, Colors.DIM));
    }

    public static boolean recording() { return session != null; }

    /** Por que não está gravando agora; vazio se está. */
    public static String why() { return session != null ? "" : why; }

    /** O jogador liberou espaço, ou mudou um ajuste: tenta de novo. */
    public static void again() {
        broken = "";
        full = false;
        stop();
    }

    public static long now() { return System.nanoTime() / 1_000_000; }

    private static void tick() {
        String reason = reason();
        why = reason;
        if (!reason.isEmpty()) {
            if (session != null) stop();
            return;
        }
        // Outro perfil: o que está na memória fecha com quem gravou, e o novo começa do zero
        if (session != null && (session.failed || !session.folder.equals(Highlights.folder().resolve("videos")))) {
            stop();
            return;
        }
        if (session == null && (worker == null || !worker.isAlive())) start();
    }

    /** Vazio quando pode gravar. */
    private static String reason() {
        Config c = PaivaPack.config();
        Minecraft mc = Minecraft.getInstance();
        if (!c.clipVideo || !c.momentLog) return t("desligada", "off");
        if (!Highlights.allowed()) return t("falta o seu ok", "needs your OK");
        if (!Com.windows()) return t("só no Windows", "Windows only");
        if (!broken.isEmpty()) return broken;
        if (full) return t("sem espaço", "no space left");
        if (!SkyBlock.active() || mc.level == null) return t("fora do SkyBlock", "outside SkyBlock");
        if (Highlights.folder() == null) return t("esperando o perfil", "waiting for the profile");
        if (!focused.getAsBoolean()) return t("jogo atrás de outra janela", "game in the background");
        return secret(mc.gui.screen()) ? t("menu aberto", "menu open") : "";
    }

    /** Baús, chat e telas do mod não entram na imagem, que é tirada antes deles. O resto pode mostrar algo do jogador. */
    private static boolean secret(Screen s) { return s != null && !(s instanceof AbstractContainerScreen) && !(s instanceof ChatScreen) && !(s instanceof InkScreen) && !s.getClass().getName().startsWith("com.exemplo.paivapack."); }

    /** O tamanho do vídeo, na proporção da janela e em múltiplos de 16, que é como ele é comprimido. */
    static int[] size(int screenW, int screenH, boolean light) {
        int height = light ? 480 : 720;
        int width = Math.round(height * (float) screenW / Math.max(1, screenH) / 16) * 16;
        return new int[] {Math.clamp(width, height / 32 * 16, height * 2 / 16 * 16), height};
    }

    private static void start() {
        Config c = PaivaPack.config();
        RenderTarget screen = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        boolean light = c.clipLight || slow;
        int[] size = size(screen.width, screen.height, light);
        Session s = new Session(Highlights.folder().resolve("videos"), size[0], size[1], light ? 20 : 30, c.clipBefore * 1000L, c.clipAfter * 1000L);
        session = s;
        long quota = c.clipQuota << 20;
        boolean clean = c.clipClean;
        Path profile = Highlights.folder();
        worker = new Thread(() -> work(s, profile, quota, clean), "PaivaSky-video");
        worker.setDaemon(true);
        worker.setPriority(Thread.MIN_PRIORITY + 1);
        worker.start();
    }

    private static void stop() {
        Session s = session;
        if (s == null) return;
        session = null;
        s.grab.close();
        try {
            s.jobs.offer(new Close(now()), 100, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (s.failed && broken.isEmpty()) broken = t("vídeo indisponível", "video unavailable");
    }

    /** Um destaque acabou de acontecer. @param when o relógio de parede do feito */
    public static void mark(String id, long when) {
        Session s = session;
        if (s != null) s.jobs.offer(new Mark(id, now() - Math.max(0, System.currentTimeMillis() - when)));
    }

    public static void keep(Set<String> clips) { kept = Set.copyOf(clips); }

    /** Logo antes de o jogo desenhar o chat, os painéis e os menus. Só o que está no mundo entra. */
    public static void frame(RenderTarget screen) {
        Session s = session;
        if (s == null) return;
        long now = now();
        if (now < s.next || Minecraft.getInstance().level == null) return;
        int[] size = size(screen.width, screen.height, s.height == 480);
        if (size[0] != s.width) { // a janela mudou de forma
            stop();
            return;
        }
        s.next = Math.max(s.next + 1000 / s.fps, now - 1000 / s.fps);
        s.seen++;
        if (s.inside.get() >= WAITING || !s.grab.take(screen, image -> arrive(s, image, now))) s.lost++;
        if (s.seen >= JUDGE) judge(s);
    }

    private static void arrive(Session s, java.nio.ByteBuffer image, long at) {
        if (session != s) return;
        byte[] raw;
        synchronized (s.spare) {
            raw = s.spare.pollFirst();
        }
        if (raw == null) raw = new byte[4 * s.width * s.height];
        image.get(0, raw);
        s.inside.incrementAndGet();
        if (!s.jobs.offer(new Picture(raw, at))) s.inside.decrementAndGet();
    }

    /** Perdendo muitos quadros, a gravação encolhe sozinha antes de pesar no jogo. */
    private static void judge(Session s) {
        boolean bad = s.lost > s.seen * 0.35;
        s.seen = s.lost = 0;
        if (!bad) return;
        if (s.height > 480) {
            slow = true;
            stop();
            Highlights.say(t("A gravação passou para o modo leve, porque este computador não acompanhou.", "Recording switched to light mode, because this computer could not keep up."), false);
        } else if (!complained) {
            complained = true;
            Highlights.say(t("A gravação está pesada mesmo no modo leve. ", "Recording is heavy even in light mode. "), true);
        }
    }

    private static boolean complained;

    // ---- a thread do vídeo

    private static void work(Session s, Path profile, long quota, boolean clean) {
        ClipRing ring = new ClipRing(MEMORY);
        ClipPlan plan = new ClipPlan(s.before, s.after, LONGEST);
        byte[] nv = new byte[Yuv.size(s.width, s.height)];
        try (Encoder encoder = new Encoder(s.width, s.height, s.fps, s.height == 480 ? 1_600_000 : 4_500_000)) {
            while (true) {
                switch (s.jobs.take()) {
                    case Picture p -> {
                        Yuv.from(p.rgba, s.width, s.height, nv);
                        s.inside.decrementAndGet();
                        synchronized (s.spare) {
                            if (s.spare.size() < WAITING) s.spare.addLast(p.rgba);
                        }
                        encoder.add(nv, p.at, f -> ring.add(f, plan.since(f.at())));
                        for (ClipPlan.Cut c = plan.due(ring.last()); c != null; c = plan.due(ring.last())) save(s, profile, encoder, ring, c, quota, clean);
                    }
                    case Mark m -> plan.mark(m.id, m.at);
                    case Close c -> {
                        if (plan.busy()) {
                            encoder.drain(f -> ring.add(f, plan.since(f.at())));
                            for (ClipPlan.Cut cut : plan.stop(ring.last())) save(s, profile, encoder, ring, cut, quota, clean);
                        }
                        return;
                    }
                }
            }
        } catch (Com.Refused | RuntimeException e) {
            s.failed = true;
            LoggerFactory.getLogger("PaivaPack").warn("O vídeo parou", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            ring.clear();
        }
    }

    private static void save(Session s, Path profile, Encoder encoder, ClipRing ring, ClipPlan.Cut cut, long quota, boolean clean) {
        List<ClipRing.Frame> frames = ring.cut(cut.from(), cut.to());
        if (frames.isEmpty() || encoder.sps == null || encoder.pps == null || frames.getLast().at() < cut.marks().values().iterator().next() - 1000) return;
        long zero = frames.getFirst().at();
        long length = frames.getLast().at() - zero + 1000 / s.fps;
        Mp4.Clip clip = new Mp4.Clip(s.width, s.height, encoder.sps, encoder.pps, frames.stream().map(f -> new Mp4.Sample(f.data(), f.at() - zero, f.key())).toList(), length);
        Map<String, Long> marks = new HashMap<>();
        cut.marks().forEach((id, at) -> marks.put(id, Math.clamp(at - zero, 0, length)));
        boolean partial = !cut.whole() || zero > cut.from() + 700;
        try {
            byte[] bytes = Mp4.write(clip);
            Files.createDirectories(s.folder);
            if (!Clips.fits(s.folder, bytes.length, quota, clean, kept, gone -> later(() -> Highlights.lost(profile, gone)))) {
                later(() -> {
                    full = true;
                    Highlights.say(t("Os vídeos chegaram ao limite de espaço. O destaque ficou só com o card. ", "Videos reached the space limit. The highlight kept only its card. "), true);
                });
                return;
            }
            String name = Clips.publish(s.folder, bytes, clip.samples().size(), length, marks.values().stream().min(Comparator.naturalOrder()).orElse(0L));
            later(() -> Highlights.clipped(profile, name, marks, partial));
        } catch (Com.Refused | IOException | UncheckedIOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar o vídeo", e);
            later(() -> Highlights.say(t("O vídeo não pôde ser guardado. O destaque ficou só com o card.", "The video could not be saved. The highlight kept only its card."), false));
        }
    }

    private static void later(Runnable job) { Minecraft.getInstance().execute(job); }
}
