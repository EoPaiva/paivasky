package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Os shards de um perfil: o que os menus mostraram, corrigido pelo chat, o que está guardado e quanto tempo cada um leva para caçar. */
public final class ShardStock {
    /** Sem outro desse shard por este tempo, a caça dele parou. */
    static final long IDLE = 180_000;

    public static final class Hunt {
        public long count;
        public long time;
        public long last;

        /** Por hora, ou NaN com menos de três capturas medidas. */
        public double hour() { return count < 3 || time < 60_000 ? Double.NaN : count * 3_600_000.0 / time; }
    }

    /** A meta: ter {@code count}, ou chegar ao nível {@code level} do atributo. */
    public static final class Pin {
        public String id = "";
        public long count = 1;
        public int level;
    }

    public static final class Book {
        public Map<String, Long> own = new TreeMap<>();
        public Map<String, Long> kept = new TreeMap<>();
        public Map<String, Integer> level = new TreeMap<>();
        /** Quantos faltam para o próximo nível, como o jogo escreveu. */
        public Map<String, Integer> next = new TreeMap<>();
        public Map<String, Hunt> hunts = new TreeMap<>();
        public Pin pin;
        public boolean worth;
        /** Quando a Hunting Box foi vista; zero é nunca. */
        public long when;
        /** Uma fusão foi confirmada sem o mod saber as entradas. */
        public boolean unsure;

        public long own(String id) { return own.getOrDefault(id, 0L); }

        public void add(String id, long n) { own.merge(id, n, (a, b) -> Math.max(0, a + b)); }
    }

    private final Set<String> seen = new HashSet<>();
    private final Set<Integer> pages = new HashSet<>();

    /**
     * Uma página da Hunting Box. Depois de ver todas, o que não apareceu em nenhuma acabou.
     *
     * @param whole falso com uma pesquisa ligada: o que falta só está escondido
     */
    public boolean page(Book b, int page, int of, Map<String, Integer> shown, boolean whole, long now) {
        boolean news = b.when == 0 || b.unsure;
        for (var e : shown.entrySet()) news |= !Long.valueOf(e.getValue()).equals(b.own.put(e.getKey(), (long) e.getValue()));
        if (whole) {
            seen.addAll(shown.keySet());
            pages.add(page);
            if (pages.size() == of) {
                news |= b.own.keySet().removeIf(id -> !seen.contains(id));
                b.unsure = false;
            }
        }
        b.when = now;
        return news;
    }

    /** O menu fechou: a próxima volta começa do zero. */
    public void closed() {
        seen.clear();
        pages.clear();
    }

    public static void hunted(Book b, String id, long n, long now) {
        b.add(id, n);
        Hunt h = b.hunts.computeIfAbsent(id, k -> new Hunt());
        // O primeiro só abre o relógio: não se sabe quanto ele levou
        if (h.last > 0 && now - h.last <= IDLE) {
            h.time += now - h.last;
            h.count += n;
        }
        h.last = now;
    }

    /**
     * Uma fusão confirmada no chat.
     *
     * @param menu   os shards que o menu de confirmação mostrava
     * @param a,b    as entradas do próximo passo do plano, ou -1
     * @return falso se as entradas não são conhecidas
     */
    public static boolean fused(Book book, Fusion.Table t, int out, long n, Set<Integer> menu, int a, int b) {
        String id = t.shards().get(out).id();
        book.add(id, n);
        Set<Integer> in = new HashSet<>(menu);
        in.remove(out);
        if (in.size() == 2) {
            var it = in.iterator();
            int x = it.next();
            int y = it.next();
            if (menu.contains(out) && t.yields(x, y, out) > 0) {
                a = x;
                b = y;
            }
        }
        // Mais que o dobro não é uma fusão só
        if (a < 0 || b < 0 || t.yields(a, b, out) == 0 || n > 2L * t.yields(a, b, out)) {
            book.unsure = true;
            return false;
        }
        book.add(t.shards().get(a).id(), -t.shards().get(a).need());
        book.add(t.shards().get(b).id(), -t.shards().get(b).need());
        return true;
    }

    public static Map<String, Long> copy(Map<String, Long> of) { return new HashMap<>(of); }
}
