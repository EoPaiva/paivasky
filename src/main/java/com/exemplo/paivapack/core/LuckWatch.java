package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Junta os sinais do jogo em chances: um boss morto espera os drops dele, e um baú só conta uma vez por sorteio. */
public final class LuckWatch {
    /** Os drops do boss chegam logo depois da mensagem dele; até aqui, o que chegar ainda é dele. */
    static final long SETTLE = 3000;
    static final long LATE = 10_000;
    private static final long EARLY = 2000;
    private static final long SUDDEN = 1500;
    public static final String XP = "sorte.xp.";
    private static final List<String> CHESTS = List.of("Wood", "Gold", "Diamond", "Emerald", "Obsidian", "Bedrock");

    private static final class Boss {
        private String pool;
        private long when;
        private String goal;
        private boolean ripe;
        private final Map<String, Integer> got = new HashMap<>();
        private String sure = "";
        /** O medidor voltou sem que o drop dele fosse visto. */
        private boolean reset;
        private LuckBook.Try written;
    }

    private record Early(String name, int count, long when) { }

    private Boss boss;
    private Early early;

    /**
     * O jogo disse que o boss do jogador morreu.
     * @param goal o item escolhido no medidor, ou vazio @param ripe o medidor já garantia ele antes deste boss
     */
    public void boss(LuckBook book, String pool, String goal, boolean ripe, long now) {
        write(book);
        boss = new Boss();
        boss.pool = pool;
        boss.when = now;
        boss.goal = goal;
        boss.ripe = ripe;
        if (early != null && now - early.when < EARLY) drop(book, early.name, early.count, now);
        early = null;
    }

    /** O medidor logo depois do boss. Se ele andou mais do que um boss, houve outros que o mod não viu. */
    public void meter(LuckBook book, Notebook notes, long before, long stored, long now) {
        if (boss == null || boss.written != null || now - boss.when > SETTLE || before <= 0) return;
        if (stored <= before) {
            boss.reset = stored < before;
            return;
        }
        long step = stored - before;
        long each = notes.get(XP + boss.pool);
        if (each > 0 && step > each * 3 / 2) book.gap(family(boss.pool), boss.when);
        if (each == 0 || step < each) notes.set(XP + boss.pool, step);
    }

    private static String family(String pool) { return pool.substring(0, pool.lastIndexOf('/')); }

    /** Um drop do chat. @param name já como no caderno */
    public void drop(LuckBook book, String name, int count, long now) {
        if (boss == null || now - boss.when > LATE || !LuckRules.from(name, boss.pool)) {
            early = new Early(name, count, now);
            return;
        }
        boolean sure = boss.ripe && name.equals(boss.goal);
        if (boss.written != null) {
            book.late(boss.written, name, count, sure);
            return;
        }
        boss.got.merge(name, count, Integer::sum);
        if (sure) boss.sure = name;
    }

    public void tick(LuckBook book, long now) { if (boss != null && boss.written == null && now - boss.when > SETTLE) write(book); }

    /** Trocou de mundo ou fechou: o que ainda podia chegar já não chega. */
    public void leave(LuckBook book, long now) {
        if (boss != null && boss.written == null && boss.got.isEmpty() && now - boss.when < SUDDEN) book.gap(boss.pool, boss.when);
        else write(book);
        boss = null;
        early = null;
    }

    private void write(LuckBook book) {
        if (boss == null || boss.written != null) return;
        if (boss.reset && !boss.goal.isEmpty() && !boss.got.containsKey(boss.goal)) book.gap(family(boss.pool), boss.when);
        boss.written = book.add(boss.pool, boss.when, boss.got);
        if (!boss.sure.isEmpty()) book.sure(boss.written.id, boss.sure, true);
    }

    // ---- baús

    /** Os baús de uma corrida cujo conteúdo foi visto. Olhar de novo, ou comprar, não é outro sorteio. */
    public static void chests(LuckBook book, ChestMemory.Run r, List<ChestMemory.Seen> seen, long now) {
        for (ChestMemory.Seen s : seen) {
            Map<String, Integer> got = new HashMap<>();
            for (ChestMemory.Part p : s.parts) if (!p.key().startsWith("ESSENCE_")) got.merge(LuckRules.name(p.name(), ""), (int) Math.max(1, p.count()), Integer::sum);
            if (s.parts.isEmpty()) continue;
            String key = Long.toString(r.born, 36) + r.id + "/" + s.chest + (r.rolled.contains(s.chest) ? "/2" : "");
            book.once(key, LuckRules.chest(r.floor, s.chest), now, got);
        }
    }

    /** Uma corrida que saiu do Croesus sem que todos os baús fossem olhados. */
    public static void gone(LuckBook book, ChestMemory.Run r) {
        if (r.whole) return;
        if (r.chests.isEmpty() || r.floor.startsWith("K")) {
            book.gap("chest/" + r.floor, r.to);
            return;
        }
        for (String c : CHESTS) if (r.chests.stream().noneMatch(s -> s.chest.startsWith(c))) book.gap("chest/" + r.floor + "/" + c, r.to);
    }
}
