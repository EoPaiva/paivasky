package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * A busca do menu. Toda palavra digitada precisa estar em algum lugar, e quem a tem no nome vem primeiro. Perdoa acento, espaço esquecido e erro de digitação.
 * "ligadas" e "desligadas" filtram em vez de procurar. As regras e os pesos são os da busca do sb-ui-kit (MIT, SB Mod Menu).
 */
public final class Finder<T> {
    /** Por onde uma linha do menu pode ser achada. */
    public static final class Doc<T> {
        private final T item;
        private final String title;
        private final Phrase name;
        private final List<Phrase> aliases;
        private final List<String> about;
        private final List<String> settings;
        private final List<String> places;
        private final BooleanSupplier on;

        /** @param settings os nomes dos ajustes que a função tem; @param places a página em que ela fica */
        public Doc(T item, String name, List<String> aliases, String about, List<String> settings, List<String> places, BooleanSupplier on) {
            this.item = item;
            title = name;
            this.name = new Phrase(name);
            this.aliases = aliases.stream().map(Phrase::new).toList();
            this.about = words(about);
            this.settings = settings.stream().flatMap(s -> words(s).stream()).toList();
            this.places = places.stream().flatMap(s -> words(s).stream()).toList();
            this.on = on;
        }
    }

    private record Phrase(List<String> words, String compact) {
        Phrase(String text) { this(Finder.words(text), String.join("", Finder.words(text))); }
    }

    private record Hit<T>(Doc<T> doc, int score) { }

    private static final Set<String> ON = Set.of("on", "ligada", "ligadas", "ligado", "ligados");
    private static final Set<String> OFF = Set.of("off", "desligada", "desligadas", "desligado", "desligados");
    /** Ajudam quando estão no nome, mas não tiram ninguém da lista. */
    private static final Set<String> SMALL = Set.of("a", "o", "as", "os", "e", "de", "da", "do", "das", "dos", "no", "na", "em", "the", "of", "and", "in", "to");

    /** Quem escreve uma quer dizer a outra. */
    private static final List<Set<String>> SAME = List.of(Set.of("shard", "shards", "fragmento", "fragmentos"), Set.of("busca", "buscar", "pesquisa", "pesquisar", "procurar", "search"),
            Set.of("foraging", "coleta", "madeira"), Set.of("mouse", "cursor"), Set.of("leilao", "auction", "ah"), Set.of("bazar", "bazaar", "bz"), Set.of("atualizar", "atualizacao", "update", "versao"));

    private final List<Doc<T>> docs;
    private final boolean filters;

    public Finder(List<Doc<T>> docs) { this(docs, true); }

    /** @param filters se "ligadas" e "desligadas" filtram; onde nada liga, são palavras como as outras */
    public Finder(List<Doc<T>> docs, boolean filters) {
        this.docs = List.copyOf(docs);
        this.filters = filters;
    }

    static List<String> words(String text) { return Arrays.stream(Search.simple(text).split("[^\\p{L}\\p{N}]+")).filter(w -> !w.isEmpty()).toList(); }

    public List<T> search(String query) {
        List<String> tokens = new ArrayList<>(words(query));
        boolean on = filters && tokens.stream().anyMatch(ON::contains);
        boolean off = filters && tokens.stream().anyMatch(OFF::contains);
        if (filters) tokens.removeIf(w -> ON.contains(w) || OFF.contains(w));
        if (tokens.isEmpty() && !on && !off) return List.of();
        String whole = String.join("", tokens);
        List<List<Typo>> typos = tokens.stream().map(Finder::meant).toList();
        List<Hit<T>> hits = new ArrayList<>();
        for (Doc<T> doc : docs) {
            if (on != off && doc.on.getAsBoolean() != on) continue;
            int score = score(doc, typos);
            if (score >= 0) hits.add(new Hit<>(doc, score + (whole.isEmpty() ? 0 : whole(whole, doc))));
        }
        // Só o filtro: a ordem do menu continua
        if (!tokens.isEmpty()) hits.sort(Comparator.comparing((Hit<T> h) -> -h.score).thenComparing(h -> h.doc.title.length()).thenComparing(h -> h.doc.title));
        return hits.stream().map(h -> h.doc.item).toList();
    }

    /** A palavra digitada e, depois dela, as que querem dizer o mesmo. */
    private static List<Typo> meant(String token) {
        List<Typo> all = new ArrayList<>(List.of(new Typo(token)));
        for (Set<String> same : SAME) if (same.contains(token) || token.length() > 4 && begins(List.copyOf(same), token)) same.stream().filter(w -> !w.startsWith(token)).sorted().map(Typo::new).forEach(all::add);
        return all;
    }

    /** @return negativo se alguma palavra não está em lugar nenhum */
    private static int score(Doc<?> doc, List<List<Typo>> asked) {
        int total = 0;
        for (List<Typo> meant : asked) {
            int best = score(doc, meant.getFirst());
            for (int i = 1; i < meant.size(); i++) best = Math.max(best, score(doc, meant.get(i)) * 3 / 4);
            if (best == 0 && !SMALL.contains(meant.getFirst().token)) return -1;
            total += best;
        }
        return total;
    }

    private static int score(Doc<?> doc, Typo typo) {
        int best = name(typo, doc.name);
        if (best < 85) for (Phrase alias : doc.aliases) best = Math.max(best, name(typo, alias) * 85 / 100);
        if (best < 35 && begins(doc.settings, typo.token)) best = 35;
        boolean longer = typo.token.length() > 2;
        if (best < 20 && longer && begins(doc.about, typo.token)) best = 20;
        if (best < 15 && longer && begins(doc.places, typo.token)) best = 15;
        return best;
    }

    private static boolean begins(List<String> words, String token) {
        for (String w : words) if (w.startsWith(token)) return true;
        return false;
    }

    private static int whole(String query, Doc<?> doc) {
        if (doc.name.compact.equals(query)) return 1000;
        if (doc.aliases.stream().anyMatch(a -> a.compact.equals(query))) return 500;
        if (doc.name.compact.startsWith(query)) return 300;
        return query.length() > 2 && doc.name.compact.contains(query) ? 100 : 0;
    }

    private static int name(Typo typo, Phrase phrase) {
        String token = typo.token;
        if (phrase.words.contains(token)) return 100;
        if (begins(phrase.words, token)) return 80;
        if (segments(token, 0, phrase.words, 0)) return 70;
        if (token.length() > 2 && phrase.compact.contains(token)) return 55;
        if (token.length() < 4) return 0;
        int closest = typo.allowed + 1;
        for (String w : phrase.words) closest = Math.min(closest, typo.away(w));
        if (phrase.words.size() > 1) closest = Math.min(closest, typo.away(phrase.compact));
        return closest > typo.allowed ? 0 : 50 - 10 * closest;
    }

    /** Espaços que faltam: "mapadungeon" é o começo de "mapa" e depois o começo de "dungeon". */
    private static boolean segments(String token, int from, List<String> words, int word) {
        if (from == token.length()) return true;
        for (int i = word; i < words.size(); i++) {
            String next = words.get(i);
            int common = 0;
            while (common < next.length() && from + common < token.length() && next.charAt(common) == token.charAt(from + common)) common++;
            for (int length = common; length >= Math.min(2, next.length()); length--) if (segments(token, from + length, words, i + 1)) return true;
        }
        return false;
    }

    /** Uma palavra digitada e a distância dela até cada palavra do menu: as mesmas se repetem em centenas de linhas. */
    private static final class Typo {
        final String token;
        final int allowed;
        private final Map<String, Integer> seen = new HashMap<>();

        Typo(String token) {
            this.token = token;
            allowed = token.length() < 8 ? 1 : 2;
        }

        int away(String word) {
            return seen.computeIfAbsent(word, w -> {
                int closest = allowed + 1;
                if (w.length() < token.length() - allowed) return closest;
                // A pessoa pode ainda estar escrevendo a palavra
                for (int length : new int[] {w.length(), token.length(), token.length() + 1}) {
                    if (length <= w.length() && length <= token.length() + allowed) closest = Math.min(closest, distance(token, w.substring(0, length)));
                }
                return closest;
            });
        }
    }

    /** Quantas trocas separam duas palavras; duas letras invertidas contam como uma. */
    private static int distance(String a, String b) {
        int[] before = new int[b.length() + 1];
        int[] previous = new int[b.length() + 1];
        int[] row = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) previous[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            row[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                row[j] = Math.min(Math.min(row[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) row[j] = Math.min(row[j], before[j - 2] + 1);
            }
            int[] spare = before;
            before = previous;
            previous = row;
            row = spare;
        }
        return previous[b.length()];
    }
}
