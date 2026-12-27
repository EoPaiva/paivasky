package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Quanto falta para cada coleção subir: o menu ensina onde ela está, e os sacks contam o que entra desde então. */
public final class Collecting {
    /** @param level o nível a que ela vai chegar @param hourly o ritmo, ou zero enquanto não dá para saber */
    public record Now(String id, int level, long have, long need, double hourly) {
        public long left() { return Math.max(0, need - have); }

        /** Em milissegundos, ou -1 sem ritmo. */
        public long time() { return hourly <= 0 ? -1 : Math.round(left() / hourly * 3_600_000); }
    }

    private static final Pattern NEXT = Pattern.compile("Progress to .+ ([IVXL]+): .*%");
    private static final Pattern COUNT = Pattern.compile(".*?([\\d,.]+[kKmMbB]?)/([\\d,.]+[kKmMbB]?)");
    private static final String HAVE = "colecao.tem.";
    private static final String NEED = "colecao.meta.";
    private static final String LEVEL = "colecao.nivel.";
    /** Parado há mais que isto, o painel some e a pausa não conta no ritmo. */
    private static final long PAUSE = 120_000;
    private static final int DEEP = 6;

    private final Map<String, Rate> rates = new HashMap<>();
    /** O que saiu dos sacks: quando voltar, não é coleção nova. */
    private final Map<String, Long> taken = new HashMap<>();
    private final Map<String, List<Recipes.Way>> recipes;

    public Collecting(Map<String, List<Recipes.Way>> recipes) { this.recipes = recipes; }

    /** Um item do menu de coleções. @return falso se ele não é uma coleção por completar */
    public static boolean learn(Notebook book, String id, List<String> lore) {
        int level = 0;
        for (String line : lore) {
            Matcher m = NEXT.matcher(line.strip());
            if (m.matches()) level = Roman.of(m.group(1));
            m = COUNT.matcher(line.strip());
            if (level == 0 || !m.matches()) continue;
            long have = Math.round(Digits.amount(m.group(1)));
            long need = Math.round(Digits.amount(m.group(2)));
            if (need <= have) break;
            book.set(HAVE + id, have);
            book.set(NEED + id, need);
            book.set(LEVEL + id, level);
            return true;
        }
        for (String key : new String[] {HAVE, NEED, LEVEL}) book.remove(key + id); // completa: não há o que contar
        return false;
    }

    /** O que os sacks receberam ou perderam. Um item encantado vale os comuns de que é feito. */
    public void sack(Notebook book, String id, long amount, long now) {
        double each = 1;
        for (int i = 0; i < DEEP && !book.has(NEED + id); i++) {
            Recipes.Part raw = raw(id);
            if (raw == null) return;
            each *= raw.amount();
            id = raw.id();
        }
        if (!book.has(NEED + id)) return;
        long all = Math.round(amount * each);
        if (all < 0) {
            taken.merge(id, -all, Long::sum);
            return;
        }
        long back = Math.min(all, taken.getOrDefault(id, 0L));
        if (back > 0) taken.merge(id, -back, Long::sum);
        all -= back;
        if (all <= 0) return;
        book.add(HAVE + id, all);
        rates.computeIfAbsent(id, k -> new Rate(PAUSE)).add(all, now);
    }

    /** O único material de um item encantado, com quantos vão em cada um; nulo se é feito de mais de uma coisa. */
    private Recipes.Part raw(String id) {
        for (Recipes.Way w : recipes.getOrDefault(id, List.of())) {
            if (w.kind() == 'C' && w.parts().size() == 1 && w.parts().getFirst().amount() > w.makes()) return new Recipes.Part(w.parts().getFirst().id(), w.parts().getFirst().amount() / w.makes());
        }
        return null;
    }

    /** A que está mais perto de subir entre as que o jogador junta agora, ou nulo. */
    public Now now(Notebook book, long now) {
        Now best = null;
        for (Map.Entry<String, Rate> e : rates.entrySet()) {
            if (e.getValue().idle(now) || !book.has(NEED + e.getKey())) continue;
            Now n = new Now(e.getKey(), (int) book.get(LEVEL + e.getKey()), book.get(HAVE + e.getKey()), book.get(NEED + e.getKey()), e.getValue().steady(now));
            if (best == null || (double) n.left() / n.need() < (double) best.left() / best.need()) best = n;
        }
        return best;
    }

    /** Outro perfil: o que saiu e o ritmo eram do anterior. */
    public void clear() {
        rates.clear();
        taken.clear();
    }
}
