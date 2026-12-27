package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os drops raros que existem, quais o jogador já conseguiu e o código para comparar com um amigo. */
public final class DropList {
    /** @param number não muda entre versões: é o lugar dele no código @param tier a raridade de um pet, ou "" @param book um livro: basta o nome aparecer no aviso */
    public record Thing(int number, String name, String tier, boolean book) {
        public boolean pet() { return !tier.isEmpty(); }
    }

    public record Section(String portuguese, String english, List<Thing> things) {
        public String title() { return Words.t(portuguese, english); }
    }

    /** @param times quantas vezes o mod viu cair; zero se foi marcado à mão @param when a última vez */
    public record Got(int times, long when, boolean hand) { }

    private static final Pattern CODE = Pattern.compile("PAIVADROPS:([\\w-]{2,400})(?![\\w-])");
    private static final Pattern COUNT = Pattern.compile(" x\\d+$");
    private static final String HEAD = "PAIVADROPS:";
    private static final String NOTE = "drop/";
    /** Os que não caem mais: só aparecem para quem já tem. */
    private static final Set<Thing> GONE = new HashSet<>();
    private static final List<Section> SECTIONS = load();
    private static final List<Thing> ALL = SECTIONS.stream().flatMap(s -> s.things.stream()).toList();
    private static final List<Thing> BOOKS = ALL.stream().filter(Thing::book).toList();
    private static final Map<String, Thing> NAMED = new HashMap<>();

    static {
        for (Thing t : ALL) if (!t.book) NAMED.put(key(t.name, t.tier), t);
    }

    private DropList() { }

    public static List<Section> sections() { return SECTIONS; }

    public static List<Thing> all() { return ALL; }

    /** Se este drop entra na lista: ou ainda cai, ou um dos dois já tem. */
    public static boolean listed(Thing t, Set<Thing> mine, Set<Thing> theirs) { return !GONE.contains(t) || mine.contains(t) || theirs.contains(t); }

    /** O que já caiu, pelo histórico de drops, pelos baús da dungeon e pelo que foi marcado à mão. */
    public static Map<Thing, Got> got(DropLog log, List<RunLog.Loot> chests, Notebook notes) {
        Map<Thing, Got> got = new HashMap<>();
        for (DropLog.Drop d : log.since(0)) add(got, find(d.name, d.tier), d.count, d.when);
        for (RunLog.Loot c : chests) for (RunLog.Thing i : c.items) add(got, find(i.name(), ""), 1, c.when);
        for (Thing t : ALL) if (notes.has(NOTE + t.number)) got.putIfAbsent(t, new Got(0, notes.get(NOTE + t.number), true));
        return got;
    }

    private static void add(Map<Thing, Got> got, Thing t, int count, long when) {
        if (t != null) got.merge(t, new Got(count, when, false), (a, b) -> new Got(a.times + b.times, Math.max(a.when, b.when), false));
    }

    /** Marca à mão o que veio antes do mod; de novo, desmarca. */
    public static void mark(Notebook notes, Thing t, long now) {
        if (notes.has(NOTE + t.number)) notes.remove(NOTE + t.number);
        else notes.set(NOTE + t.number, now);
    }

    /** O item da lista com este nome, ou nulo. */
    public static Thing find(String name, String tier) {
        if (name == null) return null;
        String bare = key(COUNT.matcher(name).replaceFirst(""), tier);
        Thing t = NAMED.get(bare);
        if (t != null || !tier.isEmpty()) return t;
        for (Thing b : BOOKS) if (words(bare, b.name.toLowerCase(Locale.ROOT))) return b;
        return null;
    }

    /** Inteiro: "Smite VI" não está em "Smite VII", nem o contrário. */
    private static boolean words(String text, String name) {
        int at = text.indexOf(name);
        int end = at + name.length();
        return at >= 0 && (at == 0 || !Character.isLetterOrDigit(text.charAt(at - 1))) && (end == text.length() || !Character.isLetterOrDigit(text.charAt(end)));
    }

    /** Sem os símbolos que o jogo põe na frente de alguns nomes. */
    private static String key(String name, String tier) { return name.replaceAll("[^\\p{ASCII}]", "").strip().toLowerCase(Locale.ROOT) + (tier.isEmpty() ? "" : "/" + tier); }

    // ---- o código

    public static String code(Collection<Thing> mine) {
        BitSet bits = new BitSet();
        bits.set(0); // para uma lista vazia também ter código
        for (Thing t : mine) bits.set(t.number);
        return HEAD + Base64.getUrlEncoder().withoutPadding().encodeToString(bits.toByteArray());
    }

    /** O que o amigo tem, ou nulo se não há um código no texto. O que esta versão não conhece fica de fora. */
    public static Set<Thing> read(String text) {
        Matcher m = CODE.matcher(text == null ? "" : text);
        if (!m.find()) return null;
        BitSet bits;
        try {
            bits = BitSet.valueOf(Base64.getUrlDecoder().decode(m.group(1)));
        } catch (IllegalArgumentException e) {
            return null;
        }
        Set<Thing> theirs = new HashSet<>();
        for (Thing t : ALL) if (bits.get(t.number)) theirs.add(t);
        return theirs;
    }

    private static List<Section> load() {
        Map<String, List<Thing>> all = new LinkedHashMap<>();
        List<Thing> now = new ArrayList<>();
        try (var in = new BufferedReader(new InputStreamReader(DropList.class.getResourceAsStream("/assets/paivapack/dados/drops.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                if (line.startsWith("= ")) {
                    all.put(line.substring(2), now = new ArrayList<>());
                    continue;
                }
                String[] p = line.split(" ", 2);
                boolean gone = p[1].startsWith("!");
                if (gone) p[1] = p[1].substring(1);
                boolean pet = p[1].startsWith("@");
                boolean book = p[1].startsWith("~");
                int space = p[1].indexOf(' ');
                now.add(new Thing(Integer.parseInt(p[0]), pet ? p[1].substring(space + 1) : book ? p[1].substring(1) : p[1], pet ? p[1].substring(1, space) : "", book));
                if (gone) GONE.add(now.getLast());
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return all.entrySet().stream().map(e -> new Section(e.getKey().substring(0, e.getKey().indexOf('|')), e.getKey().substring(e.getKey().indexOf('|') + 1), List.copyOf(e.getValue()))).toList();
    }
}
