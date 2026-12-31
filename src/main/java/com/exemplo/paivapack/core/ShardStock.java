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

    /** Depois deste tempo sem abrir a caixa, a quantidade pode ter mudado por fora. */
    static final long OLD = 24 * 3_600_000L;
    /** De quanto em quanto tempo ver de novo a mesma quantidade vale guardar. */
    private static final long AGAIN = 600_000;

    /** KNOWN: vista na caixa e seguida pelo chat. OLD: vista há mais de um dia. GUESS: o chat não disse tudo. UNKNOWN: nunca vista. */
    public enum Sure { KNOWN, OLD, GUESS, UNKNOWN }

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

    /** O último pedido na tela do orçamento. */
    public static final class Wish {
        public String goal = "";
        public long budget = 10_000_000;
        public boolean often;
        public boolean mine;
        public boolean fuse = true;
        public boolean keep = true;
    }

    public static final class Book {
        public Map<String, Long> own = new TreeMap<>();
        public Map<String, Long> kept = new TreeMap<>();
        public Map<String, Integer> level = new TreeMap<>();
        /** Quantos faltam para o próximo nível, como o jogo escreveu. */
        public Map<String, Integer> next = new TreeMap<>();
        /** Quanto cada atributo dá por nível, medido no menu do jogador. */
        public Map<String, Double> per = new TreeMap<>();
        public Map<String, Hunt> hunts = new TreeMap<>();
        public Pin pin;
        public Wish wish = new Wish();
        public boolean worth;
        /** O que o painel ao lado da Hunting Box mostra; vazio para o mod escolher. */
        public String view = "";
        /** Quando a Hunting Box foi vista; zero é nunca. */
        public long when;
        /** Quando cada um foi visto em um menu pela última vez. */
        public Map<String, Long> at = new TreeMap<>();
        /** Quando todas as páginas foram vistas de uma vez, sem pesquisa; zero é nunca. */
        public long whole;
        /** Uma fusão foi confirmada sem o mod saber as entradas. */
        public boolean unsure;
        /** Quando isso aconteceu: o que foi visto depois está certo. */
        public long doubt;

        /** O que se sabe da quantidade deste shard. */
        public Sure sure(String id, long now) {
            long seen = Math.max(at.getOrDefault(id, 0L), whole);
            if (seen == 0) return own.containsKey(id) ? Sure.GUESS : Sure.UNKNOWN;
            if (unsure && doubt >= seen) return Sure.GUESS;
            return now - seen > OLD ? Sure.OLD : Sure.KNOWN;
        }

        public long own(String id) { return own.getOrDefault(id, 0L); }

        public void add(String id, long n) { own.merge(id, n, (a, b) -> Math.max(0, a + b)); }
    }

    private final Set<String> seen = new HashSet<>();
    private final Set<Integer> pages = new HashSet<>();
    private int pagesOf;
    private boolean filtered;

    /**
     * Uma página da Hunting Box. Depois de ver todas, o que não apareceu em nenhuma acabou.
     *
     * @param whole falso com uma pesquisa ligada: o que falta só está escondido
     */
    public boolean page(Book b, int page, int of, Map<String, Integer> shown, boolean whole, long now) {
        boolean news = b.when == 0 || b.unsure;
        news |= shown(b, shown, now);
        filtered = !whole;
        pagesOf = of;
        if (whole) {
            seen.addAll(shown.keySet());
            pages.add(page);
            if (pages.size() == of) {
                news |= b.own.keySet().removeIf(id -> !seen.contains(id));
                b.unsure = false;
                news |= now - b.whole > AGAIN;
                b.whole = now;
            }
        }
        b.when = now;
        return news;
    }

    /** Quantidades lidas em qualquer menu que diga quantos o jogador tem. @return algo novo para guardar */
    public static boolean shown(Book b, Map<String, Integer> shown, long now) {
        boolean news = false;
        for (var e : shown.entrySet()) {
            news |= !Long.valueOf(e.getValue()).equals(b.own.put(e.getKey(), (long) e.getValue()));
            Long before = b.at.put(e.getKey(), now);
            news |= before == null || now - before > AGAIN;
        }
        return news;
    }

    /** Quantas páginas desta volta já foram vistas. */
    public int pagesSeen() { return pages.size(); }

    /** Quantas páginas a caixa tem; zero antes de abrir. */
    public int pagesOf() { return pagesOf; }

    /** Há uma pesquisa ligada na caixa: o que não aparece só está escondido. */
    public boolean filtered() { return filtered; }

    /** O menu fechou: a próxima volta começa do zero. */
    public void closed() {
        seen.clear();
        pages.clear();
        pagesOf = 0;
        filtered = false;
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
    public static boolean fused(Book book, Fusion.Table t, int out, long n, Set<Integer> menu, int a, int b, long now) {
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
            book.doubt = now;
            return false;
        }
        book.add(t.shards().get(a).id(), -t.shards().get(a).need());
        book.add(t.shards().get(b).id(), -t.shards().get(b).need());
        return true;
    }

    public static Map<String, Long> copy(Map<String, Long> of) { return new HashMap<>(of); }
}
