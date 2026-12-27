package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DropLog;
import com.exemplo.paivapack.core.LuckBook;
import com.exemplo.paivapack.core.LuckRules;
import com.exemplo.paivapack.core.MomentText;
import com.exemplo.paivapack.core.Moments;
import com.exemplo.paivapack.core.Moments.Mark;
import com.exemplo.paivapack.core.Moments.Moment;
import com.exemplo.paivapack.core.RunLog;
import com.exemplo.paivapack.core.SafeFile;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.DropShow;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.video.Recorder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/** Os melhores momentos de cada perfil, só neste computador. Quem conta é o fato, não o aviso na tela: com os avisos desligados, tudo é guardado igual. */
public final class Highlights {
    private static final String FILE = "momentos.json";
    /** Um item que apareceu em um baú só é do jogador quando ele abre o baú. */
    private static final int HELD = 40;
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PaivaSky-destaques");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        return t;
    });

    /** @param misses quantas sem sair antes @param chance a de demorar tanto, ou zero se não se sabe */
    private record Streak(int misses, boolean sure, double chance) { }

    private static Path root;
    private static Path folder;
    /** O perfil que está abrindo ou aberto. */
    private static Path wanted;
    private static Moments book = new Moments();
    private static List<Runnable> waiting;
    private static final Map<String, Streak> held = new java.util.LinkedHashMap<>();
    private static int changes;
    private static int ticks;
    private static Boolean allowed;

    private Highlights() { }

    public static boolean on() { return PaivaPack.config().momentLog; }

    public static Moments book() { return book; }

    public static int changes() { return changes; }

    public static boolean ready() { return waiting == null; }

    /** A pasta do perfil em uso, ou nulo enquanto o jogo não disse qual é. */
    public static Path folder() { return waiting == null ? folder : null; }

    public static Path videos() { return folder == null ? null : folder.resolve("videos"); }

    public static void register(Path to) {
        root = to;
        Profile.onChange(Highlights::open);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (++ticks % 40 == 0) save(); });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            save();
            worker.shutdown();
            try {
                worker.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private static void open(String profile) {
        save();
        held.clear();
        List<Runnable> mine = waiting = new ArrayList<>();
        folder = null;
        Path to = root.resolve(Minecraft.getInstance().getUser().getProfileId().toString()).resolve(profile);
        wanted = to;
        worker.execute(() -> {
            Moments read = null;
            try {
                read = Moments.load(to.resolve(FILE));
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler os destaques", e);
            }
            Moments done = read;
            Minecraft.getInstance().execute(() -> {
                if (waiting != mine) return; // já é outro perfil
                book = done == null ? new Moments() : done;
                folder = done == null ? null : to; // um arquivo que não deu para ler não é trocado por um vazio
                waiting = null;
                mine.forEach(Runnable::run);
                changed();
            });
        });
    }

    /** A tela e o gravador precisam saber. */
    public static void changed() {
        changes++;
        Recorder.keep(book.all().stream().filter(m -> m.star && !m.clip.isEmpty()).map(m -> m.clip).collect(Collectors.toSet()));
    }

    public static void save() {
        if (waiting != null || folder == null) return;
        String text = book.pending();
        if (text == null) return;
        Path to = folder.resolve(FILE);
        worker.execute(() -> write(to, text));
    }

    private static void write(Path to, String text) {
        try {
            SafeFile.write(to, text);
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar os destaques", e);
        }
    }

    /** Um trabalho de arquivo, na ordem dos outros. */
    public static void files(Runnable job) { worker.execute(job); }

    // ---- o ok para gravar

    /** O aceite vale para este computador e este usuário: copiar a pasta do jogo para outro não liga a gravação lá. */
    private static String here() { return "1 " + Integer.toHexString(Objects.hash(System.getenv("COMPUTERNAME"), System.getProperty("user.name"), "gravar")); }

    public static boolean allowed() {
        if (allowed == null) try {
            Path file = root.resolve("gravar.txt");
            allowed = Files.exists(file) && Files.readString(file).strip().equals(here());
        } catch (IOException e) {
            allowed = false;
        }
        return allowed;
    }

    public static void allow(boolean yes) {
        allowed = yes;
        PaivaPack.config().clipVideo = yes;
        PaivaPack.config().save();
        try {
            if (yes) SafeFile.write(root.resolve("gravar.txt"), here());
            else Files.deleteIfExists(root.resolve("gravar.txt"));
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar o ok da gravação", e);
        }
        Recorder.again();
    }

    // ---- os feitos

    private static void with(Runnable job) {
        if (waiting != null) waiting.add(job);
        else job.run();
    }

    private static void add(Moment m) {
        with(() -> {
            Moment kept = book.add(m);
            if (kept == null) return;
            boolean fresh = kept == m;
            if (kept.clip.isEmpty()) Recorder.mark(kept.id, kept.when);
            changed();
            if (fresh && PaivaPack.config().momentNotice) DropShow.later(t("Guardado nos destaques: ", "Saved to highlights: ") + MomentText.title(kept));
        });
    }

    private static LuckBook.Target target(String item) {
        LuckBook.Target one = LuckKeeper.book().target(item);
        return one == null || one.archived ? null : one;
    }

    private static void streak(Moment m, Streak s) {
        m.seals.add(Moments.DRY);
        if (s.sure) m.seals.add("sure");
        m.num("misses", s.misses).num("chance", s.chance);
    }

    static void drop(DropLog.Drop d, boolean rarest) {
        Config c = PaivaPack.config();
        if (!on() || !c.momentDrops) return;
        String item = LuckRules.name(d.name, d.tier);
        boolean followed = target(item) != null;
        if (!rarest && !followed && d.worth < c.momentWorth) return;
        Moment m = new Moment(Moments.DROP, item, d.when, d.when + ":" + d.name).num("count", d.count).num("worth", d.worth).num("find", d.find);
        m.items.add(item);
        m.place = d.place == null ? "" : d.place;
        if (followed) m.seals.add("favorite");
        add(m);
    }

    /** A seca de um item acompanhado acabou. */
    static void broke(LuckBook.Target one, LuckBook.Streak s, LuckBook.Try t) {
        if (!on() || !PaivaPack.config().momentDry || s.misses() == 0) return;
        LuckRules.Chance some = LuckBook.some(one.item, s.dry());
        Streak streak = new Streak(s.misses(), s.sure(), some == null ? 0 : 1 - some.high());
        if (t.pool.startsWith("chest/")) {
            held.put(one.item, streak);
            while (held.size() > HELD) held.remove(held.keySet().iterator().next());
            return;
        }
        Moment m = new Moment(Moments.DRY, one.item, t.when, t.id + ":" + one.item);
        m.items.add(one.item);
        streak(m, streak);
        add(m);
    }

    /** Um ultrarraro da Experimentation Table, com a seca que ele acabou. */
    public static void table(String item, long round, int misses, boolean sure) {
        if (!on() || !PaivaPack.config().momentDry || misses == 0) return;
        Moment m = new Moment(Moments.DRY, item, System.currentTimeMillis(), "superpairs:" + round);
        m.items.add(item);
        streak(m, new Streak(misses, sure, 0));
        add(m);
    }

    /** Um baú que o jogador abriu e o jogo confirmou. @param run quando a corrida acabou, para o mesmo baú não virar dois */
    public static void chest(RunLog.Loot loot, long run, boolean kismet) {
        Config c = PaivaPack.config();
        if (!on()) return;
        Moment m = new Moment(Moments.CHEST, loot.chest, System.currentTimeMillis(), (run > 0 ? run : loot.when) + ":" + loot.floor + ":" + loot.chest)
                .num("cost", loot.cost).num("worth", loot.value).num("margin", loot.profit()).num("kismet", kismet ? 1 : 0);
        m.place = loot.chest;
        m.floor = loot.floor;
        m.mode = mode(loot.floor);
        RunLog.Thing best = null;
        Streak broken = null;
        boolean followed = false;
        for (RunLog.Thing i : loot.items) {
            String item = LuckRules.name(i.name().replaceFirst(" x\\d+$", ""), "");
            m.items.add(item);
            if (best == null || i.worth() > best.worth()) best = i;
            Streak s = held.remove(item);
            if (s != null) broken = s;
            followed |= target(item) != null;
        }
        if (best != null && best.worth() > 0) m.what = best.name();
        if (broken != null && c.momentDry) streak(m, broken);
        else broken = null;
        if (followed) m.seals.add("favorite");
        if (broken == null && !followed && !(c.momentChests && loot.profit() >= c.momentMargin)) return;
        if (!(loot.profit() >= c.momentMargin)) {
            // O baú em si não foi excepcional: quem dá o destaque é o item
            m.seals.remove(Moments.CHEST);
            if (broken == null) m.seals.add(Moments.DROP);
        }
        add(m);
    }

    static String mode(String floor) { return floor == null || floor.isEmpty() ? "" : floor.startsWith("K") ? "kuudra" : floor.startsWith("M") ? "master" : "dungeon"; }

    /** @param before o melhor de antes desta, ou nulo */
    static void run(RunLog.Run r, RunLog.Run before) {
        if (r.lost) return;
        record(mode(r.floor), r.floor, r.floor, r.time, before == null ? 0 : before.time, r.when, m -> m.num("score", r.score));
    }

    static void slayer(String quest, long time, long before, long when) { if (!quest.isEmpty()) record("slayer", quest, "", time, before, when, m -> { }); }

    static void race(String race, int kind, long time, long before) { record("race", race, "", time, before, System.currentTimeMillis(), m -> m.num("kind", kind)); }

    private static void record(String mode, String what, String floor, long time, long known, long when, Consumer<Moment> more) {
        with(() -> {
            String key = mode + ":" + what;
            book.seed(key, known);
            // O recorde é acompanhado mesmo com os destaques desligados: senão uma marca pior viraria recorde depois
            Mark mark = book.record(key, time);
            if (!on() || !PaivaPack.config().momentRecords || !mark.best()) return;
            Moment m = new Moment(Moments.RECORD, what, when, when + ":" + key).num("time", time);
            m.mode = mode;
            m.floor = floor;
            if (mark.first()) m.seals.add("first");
            else m.num("before", mark.before());
            more.accept(m);
            add(m);
        });
    }

    public static void goal(String name, double price, long since) {
        if (!on() || !PaivaPack.config().momentGoals) return;
        long now = System.currentTimeMillis();
        add(new Moment(Moments.GOAL, name, now, now + ":" + name).num("price", price).num("days", since > 0 ? (now - since) / 86_400_000L : 0));
    }

    /** O jogador apertou a tecla. */
    public static void hand() {
        if (!on() || !SkyBlock.active()) return;
        long now = System.currentTimeMillis();
        Moment m = new Moment(Moments.MANUAL, "", now, "" + now);
        m.quality = "manual";
        m.place = SkyBlock.area();
        add(m);
        if (!PaivaPack.config().momentNotice) Alerts.quiet(t("Momento marcado", "Moment marked"));
    }

    // ---- o vídeo

    /** O vídeo destes destaques ficou pronto. O perfil pode já ser outro: ele é entregue a quem gravou. */
    public static void clipped(Path profile, String clip, Map<String, Long> marks, boolean partial) {
        Consumer<Moments> put = b -> marks.forEach((id, at) -> {
            Moment m = b.get(id);
            if (m == null) return;
            m.clip = clip;
            m.mark = at;
            m.partial = partial;
        });
        change(profile, put);
    }

    /** A limpeza automática tirou este vídeo. */
    public static void lost(Path profile, String clip) { change(profile, b -> b.all().forEach(m -> { if (m.clip.equals(clip)) b.unclip(m); })); }

    private static void change(Path profile, Consumer<Moments> how) {
        if (profile.equals(wanted)) {
            with(() -> {
                how.accept(book);
                changed();
                save();
            });
            return;
        }
        worker.execute(() -> {
            try {
                Moments other = Moments.load(profile.resolve(FILE));
                how.accept(other);
                String text = other.pending();
                if (text != null) write(profile.resolve(FILE), text);
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar o vídeo no destaque", e);
            }
        });
    }

    /** O gravador tem algo a dizer. @param offer com um botão para abrir os ajustes */
    public static void say(String text, boolean offer) {
        if (offer) Offer.line(text, t("[Abrir ajustes]", "[Open settings]"), "destaques ajustes");
        else Offer.say(text, Colors.DIM);
    }

    /** Tira só o vídeo. O feito, a estatística e o ano ficam. */
    public static void unclip(Moment m) {
        String clip = m.clip;
        boolean last = book.unclip(m);
        changed();
        save();
        if (last && videos() != null) erase(videos(), clip);
    }

    /** Tira o destaque. O vídeo só vai junto se nenhum outro usa. */
    public static void remove(Moment m) {
        String clip = m.clip;
        boolean last = book.unclip(m);
        book.remove(m);
        changed();
        save();
        if (last && videos() != null) erase(videos(), clip);
    }

    private static void erase(Path videos, String clip) {
        worker.execute(() -> {
            try {
                Files.deleteIfExists(videos.resolve(clip));
                Files.deleteIfExists(videos.resolve(clip.replace(".mp4", ".png")));
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui apagar o vídeo", e);
            }
            Minecraft.getInstance().execute(Recorder::again);
        });
    }
}
