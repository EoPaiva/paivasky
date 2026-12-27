package com.exemplo.paivapack.world;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.ChestMemory;
import com.exemplo.paivapack.core.DropText;
import com.exemplo.paivapack.core.LuckBook;
import com.exemplo.paivapack.core.LuckRules;
import com.exemplo.paivapack.core.LuckWatch;
import com.exemplo.paivapack.core.LootText;
import com.exemplo.paivapack.core.SafeFile;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/** Guarda as chances de cada perfil, só neste computador. Sem saber o perfil, elas ficam só na memória. */
public final class LuckKeeper {
    private static final int EVERY = 600;
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PaivaSky-sorte");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        return t;
    });

    private static Path root;
    private static Path folder;
    private static LuckBook book = new LuckBook();
    private static LuckWatch watch = new LuckWatch();
    /** O que aconteceu enquanto o arquivo era lido. */
    private static List<Consumer<LuckBook>> waiting;
    private static int ticks;
    private static int changes;

    private LuckKeeper() { }

    public static boolean on() { return PaivaPack.config().luckLog; }

    /** O do perfil em uso. */
    public static LuckBook book() { return book; }

    /** Muda a cada chance nova: a tela só refaz as contas quando é preciso. */
    public static int changes() { return changes; }

    public static void changed() { changes++; }

    /** Falso enquanto o arquivo do perfil ainda está sendo lido. */
    public static boolean ready() { return waiting == null; }

    public static void register(Path to) {
        root = to;
        Profile.onChange(LuckKeeper::open);
        SkyBlock.onLeave(() -> with(b -> watch.leave(b, System.currentTimeMillis())));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (waiting != null) return;
            if (++ticks % 10 == 0) {
                int before = book.tries().size();
                watch.tick(book, System.currentTimeMillis());
                if (book.tries().size() != before) changes++;
                broke();
            }
            if (ticks % EVERY == 0) save();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            if (waiting == null) watch.leave(book, System.currentTimeMillis());
            save();
            worker.shutdown();
            try {
                worker.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private static void with(Consumer<LuckBook> job) {
        if (waiting != null) waiting.add(job);
        else {
            job.accept(book);
            changes++;
            broke();
        }
    }

    /** Conta aos destaques as secas que acabaram agora. */
    private static void broke() {
        for (LuckBook.Hit h : book.hits()) book.look(h.target(), 0, false).streaks().stream().filter(s -> s.id() == h.in().id).findFirst().ifPresent(s -> Highlights.broke(h.target(), s, h.in()));
    }

    private static void open(String profile) {
        if (waiting == null) {
            watch.leave(book, System.currentTimeMillis());
            save();
        }
        watch = new LuckWatch();
        List<Consumer<LuckBook>> mine = waiting = new ArrayList<>();
        Path to = root.resolve(Minecraft.getInstance().getUser().getProfileId().toString()).resolve(profile);
        folder = null; // até ler, nada se escreve nele
        worker.execute(() -> {
            LuckBook read = null;
            try {
                read = LuckBook.load(to.resolve("chances.txt"), to.resolve("alvos.json"));
                if (read.bulky()) SafeFile.write(to.resolve("chances.txt"), read.all());
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler as chances", e);
            }
            LuckBook done = read;
            Minecraft.getInstance().execute(() -> {
                if (waiting != mine) return; // já é outro perfil
                book = done == null ? new LuckBook() : done;
                folder = done == null ? null : to; // um arquivo que não deu para ler não é trocado por um vazio
                waiting = null;
                mine.forEach(j -> j.accept(book));
                changes++;
                broke();
            });
        });
    }

    /** O que o jogador muda na tela vai para o disco na hora. */
    public static void save() {
        if (waiting != null || folder == null) return;
        Path to = folder;
        String[] text = book.pending();
        if (text[0].isEmpty() && text[1] == null) return;
        worker.execute(() -> {
            try {
                if (!text[0].isEmpty()) LuckBook.append(to.resolve("chances.txt"), text[0]);
                if (text[1] != null) SafeFile.write(to.resolve("alvos.json"), text[1]);
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar as chances", e);
            }
        });
    }

    // ---- os sinais

    /** @param quest como "Revenant Horror V" */
    static void boss(String quest, long now) {
        String pool = LuckRules.slayer(quest);
        if (!on() || pool == null) return;
        String name = quest.substring(0, quest.lastIndexOf(' '));
        String goal = "";
        long need = 0;
        for (var e : Notes.book().under("rng.meta." + name + ".").entrySet()) {
            goal = LuckRules.name(e.getKey(), "");
            need = e.getValue();
        }
        String item = goal;
        boolean ripe = need > 0 && Notes.book().get("rng.agora." + name) >= need;
        with(b -> watch.boss(b, pool, item, ripe, now));
    }

    static void meter(long before, long stored) {
        long now = System.currentTimeMillis();
        if (on()) with(b -> watch.meter(b, Notes.book(), before, stored, now));
    }

    static void drop(DropText d, long now) { if (on()) with(b -> watch.drop(b, LuckRules.name(d.name(), d.tier()), Math.max(1, d.count()), now)); }

    /** Uma isca dupla são duas criaturas, cada uma com o seu sorteio. */
    static void creature(String name, int amount, long now) {
        String area = SkyBlock.area();
        if (on() && !area.isEmpty()) with(b -> { for (int i = 0; i < amount; i++) b.add("fish/" + area, now, Map.of(name, 1)); });
    }

    static void shaft(String type, long now) { if (on() && !type.isEmpty()) with(b -> b.add("shaft", now, Map.of(type, 1))); }

    static void corpse(LootText.Loot loot, long now) {
        if (!on()) return;
        Map<String, Integer> got = new HashMap<>();
        loot.items().forEach((name, count) -> got.merge(LuckRules.name(name, ""), Math.max(1, count), Integer::sum));
        with(b -> b.add("corpse/" + loot.kind(), now, got));
    }

    /** Os baús de uma corrida cujo conteúdo está na tela. */
    public static void chests(ChestMemory.Run run, List<ChestMemory.Seen> seen) {
        long now = System.currentTimeMillis();
        if (on()) with(b -> LuckWatch.chests(b, run, seen, now));
    }

    public static void gone(List<ChestMemory.Run> runs) { if (on()) with(b -> runs.forEach(r -> LuckWatch.gone(b, r))); }
}
