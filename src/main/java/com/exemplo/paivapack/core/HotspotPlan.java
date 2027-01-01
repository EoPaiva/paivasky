package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariList.Biome;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Quem fica com qual bioma quando duas pessoas do grupo têm o mesmo Hunting Hotspot. Tudo o que decide está escrito no chat do grupo,
 * então dois computadores chegam à mesma divisão sem falar com servidor nenhum. As regras seguem o Sparkling Mutuals (LGPL-2.1).
 */
public final class HotspotPlan {
    /** Só o começo da partida: depois, um nome de bioma no chat é outra conversa. */
    public static final long OPEN = 30_000;
    /** Uma mensagem pode chegar um pouco antes da frase que abre a partida. */
    private static final long EARLY = 15_000;
    /** Icy, Forest, Haunted, Cavern. */
    public static final String USUAL = "IFHC";
    private static final List<Biome> SPARE = List.of(Biome.FOREST, Biome.CAVERN, Biome.ICY, Biome.HAUNTED);
    private static final Pattern OURS = Pattern.compile("^\\[(?:PaivaSky|SM)] Hotspot: (\\w+)(?: \\(([FCIH]{4}) (\\d{1,4})\\))?\\W*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern WORD = Pattern.compile("(?<!\\w)(?:(forest|fprest|for)|(cavern|cav)|(icy|ice)|(haunted|haunte?|hvant))(?!\\w)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ORDER = Pattern.compile("(?i).*(?:\\?|assign|designad|go to|vai (?:no|na|pro|pra)|fica (?:no|na|com)|\\bdone\\b|clear|pronto|complet|need|precis|falta).*");
    private static final Biome[] BIOMES = Biome.values();

    /** @param mod  o mod da pessoa escreveu, e não ela
     *  @param wins quantas vezes ela já ganhou uma disputa com este grupo
     *  @param likes da que ela mais quer para a que menos quer; vazia quando não se sabe */
    public record Claim(String who, Biome real, boolean mod, int wins, List<Biome> likes) { }

    private record Told(Claim claim, long at) { }

    private final Map<String, Told> told = new LinkedHashMap<>();
    private final Map<String, Integer> wins = new HashMap<>();
    private Set<String> crew = Set.of();
    private long start;
    private boolean counted;
    /** Quantas partidas este mesmo grupo já dividiu. */
    private int runs;

    // ---- o que se escreve e se lê no chat

    public static String write(Biome real, String order, int wins) { return "Hotspot: " + real.label + " (" + order(order) + " " + Math.min(9999, wins) + ")"; }

    /** Uma ordem estragada volta a ser a de sempre. */
    public static String order(String text) {
        String t = text == null ? "" : text.toUpperCase(Locale.ROOT);
        return t.length() == 4 && t.chars().distinct().count() == 4 && t.matches("[FCIH]{4}") ? t : USUAL;
    }

    public static List<Biome> likes(String order) { return order(order).chars().mapToObj(c -> Arrays.stream(BIOMES).filter(b -> b.name().charAt(0) == c).findFirst().orElseThrow()).toList(); }

    /** Sobe um bioma na ordem. */
    public static String raise(String order, Biome b) {
        String o = order(order);
        int i = o.indexOf(b.name().charAt(0));
        return i <= 0 ? o : o.substring(0, i - 1) + o.charAt(i) + o.charAt(i - 1) + o.substring(i + 1);
    }

    /** @return nulo quando a mensagem não diz um hotspot só */
    static Claim read(String who, String body) {
        String text = body.strip();
        Matcher m = OURS.matcher(text);
        if (m.matches()) {
            Biome b = Arrays.stream(BIOMES).filter(x -> x.label.equalsIgnoreCase(m.group(1))).findFirst().orElse(null);
            return b == null ? null : new Claim(who, b, true, m.group(3) == null ? -1 : Integer.parseInt(m.group(3)), m.group(2) == null ? List.of() : likes(m.group(2)));
        }
        if (text.startsWith("[") || text.startsWith("!") || text.length() > 60 || ORDER.matcher(text).matches()) return null;
        if (text.length() == 1) {
            char c = Character.toUpperCase(text.charAt(0));
            for (Biome b : BIOMES) if (b.name().charAt(0) == c) return new Claim(who, b, false, -1, List.of());
            return null;
        }
        Set<Biome> said = new HashSet<>();
        Matcher w = WORD.matcher(text);
        while (w.find()) said.add(w.group(1) != null ? Biome.FOREST : w.group(2) != null ? Biome.CAVERN : w.group(3) != null ? Biome.ICY : Biome.HAUNTED);
        return said.size() == 1 ? new Claim(who, said.iterator().next(), false, -1, List.of()) : null;
    }

    // ---- a partida

    public void begin(long now) {
        start = now;
        counted = false;
        told.values().removeIf(t -> now - t.at > EARLY);
    }

    public void clear() {
        told.clear();
        wins.clear();
        runs = 0;
        crew = Set.of();
        start = 0;
    }

    /** Alguém falou no grupo. */
    public void heard(String who, String body, long now) {
        if (start != 0 && now - start > OPEN) return;
        Claim c = read(who, body);
        if (c == null) return;
        Told before = told.get(key(who));
        // O que o mod da pessoa leu do servidor vale mais do que o que ela digitou
        if (before == null || c.mod || !before.claim.mod) told.put(key(who), new Told(c, now));
    }

    /** O servidor disse o meu. */
    public void mine(String me, Biome real, String order, long now) { told.put(key(me), new Told(new Claim(me, real, true, wins(me), likes(order)), now)); }

    public int wins(String who) { return wins.getOrDefault(key(who), 0); }

    /**
     * A divisão, na ordem do grupo; vazia enquanto ainda se espera alguém.
     *
     * @param party quem está no grupo, contando o jogador
     */
    public Map<String, Biome> plan(Collection<String> party, long now) {
        if (start == 0 || party.size() < 2) return Map.of();
        Set<String> now4 = new HashSet<>();
        party.forEach(n -> now4.add(key(n)));
        if (!now4.equals(crew)) { // outro grupo: as vitórias de antes não valem com ele
            if (!crew.isEmpty()) wins.clear();
            runs = 0;
            crew = now4;
        }
        List<Told> here = told.entrySet().stream().filter(e -> now4.contains(e.getKey())).map(Map.Entry::getValue).toList();
        long first = here.stream().mapToLong(Told::at).min().orElse(Long.MAX_VALUE);
        if (here.isEmpty() || here.size() < now4.size() && now - Math.max(first, start) < OPEN) return Map.of();
        List<Claim> claims = here.stream().map(t -> t.claim.wins >= 0 ? t.claim : new Claim(t.claim.who, t.claim.real, t.claim.mod, wins(t.claim.who), t.claim.likes)).toList();
        Map<String, Biome> all = share(claims);
        if (!counted && here.size() == now4.size()) {
            counted = true;
            runs++;
            for (Claim c : claims) if (all.get(c.who) == c.real && claims.stream().anyMatch(o -> o != c && o.real == c.real)) wins.merge(key(c.who), 1, Integer::sum);
        }
        return all;
    }

    public int runs() { return runs; }

    public Claim claim(String who) {
        Told t = told.get(key(who));
        return t == null ? null : t.claim;
    }

    /** Só depende do que está nas falas, e não da ordem em que chegaram. */
    static Map<String, Biome> share(Collection<Claim> claims) {
        Comparator<Claim> rank = Comparator.comparingInt(Claim::wins).thenComparing(c -> !c.mod).thenComparingInt(c -> c.likes.isEmpty() ? BIOMES.length : c.likes.indexOf(c.real)).thenComparing(c -> key(c.who));
        Map<String, Biome> got = new LinkedHashMap<>();
        List<Claim> moved = new ArrayList<>();
        for (Biome b : BIOMES) {
            List<Claim> same = claims.stream().filter(c -> c.real == b).sorted(rank).toList();
            if (same.isEmpty()) continue;
            got.put(same.getFirst().who, b);
            moved.addAll(same.subList(1, same.size()));
        }
        for (Claim c : moved) {
            List<Biome> wants = c.likes.isEmpty() ? SPARE : c.likes;
            wants.stream().filter(b -> !got.containsValue(b)).findFirst().ifPresent(b -> got.put(c.who, b));
        }
        return got;
    }

    private static String key(String who) { return who.toLowerCase(Locale.ROOT); }
}
