package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Tudo o que já foi fisgado neste perfil. Cada rara é contada só com as criaturas da ilha dela: pescar na água não aumenta a espera pelo Thunder. */
public final class SeaRecords {
    /** @param creatures quantas vieram até esta, com ela @param millis desde a última igual, ou zero se é a primeira */
    public record Since(long creatures, long millis) { }

    /** @param average de quantas em quantas ela vem, ou zero @param when a hora da última, ou zero */
    public record Rare(String name, String rarity, long since, long average, long count, long when) { }

    /** As que não têm ilha (festival, Spooky, hotspot) só aparecem enquanto fazem sentido. */
    private static final long FRESH = 2 * 3_600_000;
    private static final List<String> ORDER = List.of("MYTHIC", "LEGENDARY", "EPIC", "RARE", "UNCOMMON", "COMMON");
    private static final String TOTAL = "sea.total";

    private SeaRecords() { }

    private static String counter(SeaCreatures.Creature c) { return c.place().isEmpty() ? TOTAL : "isle." + c.place(); }

    private static String last(SeaCreatures.Creature c) { return (c.place().isEmpty() ? "sea.last." : "at.last.") + c.name(); }

    private static String count(SeaCreatures.Creature c) { return (c.place().isEmpty() ? "sea.count." : "at.count.") + c.name(); }

    /** @return quanto demorou, ou nulo se não é uma rara */
    public static Since caught(Notebook book, SeaCreatures.Creature c, int amount, long now) {
        book.add(TOTAL, amount);
        book.add("sea.hooks", 1);
        if (amount > 1) book.add("sea.doubles", 1);
        book.add("sea.all." + c.name(), amount);
        if (!c.place().isEmpty()) book.add(counter(c), amount);
        for (FishingText.Drop d : FishingText.drops()) if (d.from().contains(c.name())) book.add("dry." + d.name(), amount);
        if (!c.rare()) return null;
        long at = book.get(counter(c));
        long before = book.get("sea.when." + c.name());
        Since since = new Since(at - book.get(last(c)), before == 0 ? 0 : Math.max(0, now - before));
        book.set(last(c), at);
        book.add(count(c), amount);
        book.set("sea.when." + c.name(), now);
        return since;
    }

    /** Que parte das fisgadas trouxe duas, desde sempre. */
    public static double doubles(Notebook book) { return book.get("sea.hooks") == 0 ? 0 : (double) book.get("sea.doubles") / book.get("sea.hooks"); }

    private static Rare rare(Notebook book, SeaCreatures.Creature c) {
        long count = book.get(count(c));
        long last = book.get(last(c));
        return new Rare(c.name(), c.rarity(), book.get(counter(c)) - last, count == 0 ? 0 : Math.round((double) last / count), count, book.get("sea.when." + c.name()));
    }

    /** As raras desta ilha, a mais difícil primeiro, e depois as que não são de ilha nenhuma e vieram há pouco. */
    public static List<Rare> here(Notebook book, SeaCreatures all, String area, long now) {
        List<Rare> found = new ArrayList<>();
        List<Rare> loose = new ArrayList<>();
        for (SeaCreatures.Creature c : all.all()) {
            if (!c.rare()) continue;
            if (c.place().equals(area)) found.add(rare(book, c));
            else if (c.place().isEmpty() && book.has("sea.when." + c.name()) && now - book.get("sea.when." + c.name()) < FRESH) loose.add(rare(book, c));
        }
        Comparator<Rare> order = Comparator.comparingInt(r -> ORDER.indexOf(r.rarity()));
        found.sort(order);
        loose.sort(order);
        found.addAll(loose);
        return found;
    }

    /** Toda rara que já veio, a mais esperada primeiro. */
    public static List<Rare> seen(Notebook book, SeaCreatures all) {
        return all.all().stream().filter(c -> c.rare() && book.get(count(c)) > 0).map(c -> rare(book, c)).sorted(Comparator.comparingLong(Rare::since).reversed()).toList();
    }

    /** A resposta para o grupo: as da ilha, ou só a que perguntaram. @return nulo se não há o que dizer */
    public static String tell(Notebook book, SeaCreatures all, String area, String asked, long now, int most) {
        String want = plain(asked);
        List<Rare> rares = want.isEmpty() ? here(book, all, area, now)
                : all.all().stream().filter(c -> c.rare() && plain(c.name()).contains(want)).map(c -> rare(book, c)).toList();
        return rares.isEmpty() ? null : rares.stream().limit(most).map(r -> r.name() + " " + r.since()).collect(Collectors.joining(", "));
    }

    private static String plain(String text) { return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", ""); }
}
