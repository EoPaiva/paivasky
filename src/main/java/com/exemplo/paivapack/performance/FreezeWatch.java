package com.exemplo.paivapack.performance;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Stall;
import com.exemplo.paivapack.world.SkyBlock;
import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Quando a tela congela o jogo não deixa relatório. Este vigia anota onde ele ficou preso, no log e em logs/paivasky-travou.txt. */
public final class FreezeWatch {
    private static final Logger LOG = LoggerFactory.getLogger("PaivaSky");
    private static final long BIGGEST = 2_000_000;

    private static volatile long beat;
    private static volatile boolean over;
    /** Fora de um mundo, abrir o jogo e trocar texturas param a tela por vários segundos em PC fraco, e isso é normal. */
    private static volatile boolean playing;
    private static long game = -1;
    private static Path file;

    private FreezeWatch() { }

    public static void register() {
        file = FabricLoader.getInstance().getGameDir().resolve("logs/paivasky-travou.txt");
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            beat = now();
            playing = mc.level != null;
            if (game >= 0) return;
            game = Thread.currentThread().threadId();
            Thread.ofPlatform().daemon().name("PaivaSky vigia").start(FreezeWatch::watch);
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> over = true);
    }

    private static long now() { return System.nanoTime() / 1_000_000; }

    private static void watch() {
        Stall stall = new Stall();
        while (!over) {
            try {
                Thread.sleep(500);
                boolean on = playing && PaivaPack.config().freezeReport;
                long last = on ? beat : now();
                boolean photo = stall.due(now(), last);
                long back = stall.ended(last);
                if (over || !on) continue;
                if (stall.slept() > 0) write("O processo inteiro parou por " + stall.slept() + " ms: memória cheia ou PC travado, não uma função presa. " + memory(), "");
                if (photo) photo(now() - last);
                if (back > 0) write("O jogo voltou depois de " + back + " ms.", "");
            } catch (InterruptedException e) {
                return;
            } catch (RuntimeException | IOException e) {
                LOG.warn("O vigia de congelamento falhou", e);
            }
        }
    }

    private static void photo(long frozen) throws IOException {
        ThreadInfo[] all = ManagementFactory.getThreadMXBean().dumpAllThreads(true, true);
        StringBuilder main = new StringBuilder("O jogo está congelado há " + frozen + " ms. Lugar: " + SkyBlock.area() + ". " + memory());
        StringBuilder rest = new StringBuilder();
        long owner = -1;
        for (ThreadInfo t : all) if (t != null && t.getThreadId() == game) {
            describe(main, t);
            owner = t.getLockOwnerId();
        }
        for (ThreadInfo t : all) {
            if (t == null || t.getThreadId() == game || t.getStackTrace().length == 0) continue;
            describe(t.getThreadId() == owner ? main : rest, t);
        }
        write(main.toString(), rest.toString());
    }

    private static void describe(StringBuilder out, ThreadInfo t) {
        out.append("\n\"").append(t.getThreadName()).append("\" ").append(t.getThreadState());
        if (t.getLockName() != null) out.append(" esperando ").append(t.getLockName());
        if (t.getLockOwnerName() != null) out.append(", que está com \"").append(t.getLockOwnerName()).append('"');
        for (StackTraceElement e : t.getStackTrace()) out.append("\n    at ").append(e.getClassName()).append('.').append(e.getMethodName())
                .append(e.isNativeMethod() ? "(nativo)" : "(" + e.getFileName() + ":" + e.getLineNumber() + ")");
    }

    private static String memory() {
        Runtime r = Runtime.getRuntime();
        long spent = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) spent += Math.max(0, gc.getCollectionTime());
        return "Memória: " + (r.totalMemory() - r.freeMemory() >> 20) + " de " + (r.maxMemory() >> 20) + " MB; limpeza de memória até agora: " + spent + " ms.";
    }

    /** Primeiro o arquivo: o jogo pode estar preso justamente dentro do log. */
    private static void write(String main, String rest) throws IOException {
        boolean fresh = !Files.exists(file) || Files.size(file) > BIGGEST;
        String mods = !fresh ? "" : FabricLoader.getInstance().getAllMods().stream().map(m -> m.getMetadata().getId() + " " + m.getMetadata().getVersion().getFriendlyString())
                .sorted().collect(Collectors.joining(", ", "Mods: ", "\n\n"));
        Files.createDirectories(file.getParent());
        Files.writeString(file, mods + "== " + LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS) + " " + main + "\n" + rest + "\n\n", StandardOpenOption.CREATE,
                StandardOpenOption.WRITE, fresh ? StandardOpenOption.TRUNCATE_EXISTING : StandardOpenOption.APPEND);
        LOG.warn(main);
    }
}
