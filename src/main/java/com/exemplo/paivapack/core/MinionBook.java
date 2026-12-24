package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/** Os minions da ilha que o jogador já abriu, cada um pelo lugar em que está. */
public final class MinionBook {
    public record Place(int x, int y, int z) { }

    /**
     * @param stored quanto valia o que ele tinha guardado
     * @param seen   quando o menu dele foi visto pela última vez
     */
    public record Seen(Minions.Setup setup, double stored, long seen) { }

    /**
     * Todos juntos, por dia.
     * @param stored o que já deve haver guardado, pelo que se viu e pelo tempo que passou
     */
    public record Total(int count, double coins, double fuel, double stored) {
        public double net() { return coins - fuel; }
    }

    private static final int PARTS = 7;
    private static final double DAY = 86_400_000;
    private final Map<Place, Seen> all = new LinkedHashMap<>();

    /** @return verdadeiro se algo além da hora mudou */
    public boolean put(Place at, Seen now) {
        Seen before = all.put(at, now);
        return before == null || !before.setup.equals(now.setup) || before.stored != now.stored;
    }

    public boolean remove(Place at) { return all.remove(at) != null; }

    public Collection<Place> places() { return List.copyOf(all.keySet()); }

    public Map<Place, Seen> all() { return all; }

    public Total total(ToDoubleFunction<String> sell, ToDoubleFunction<String> buy, long now) {
        double coins = 0;
        double fuel = 0;
        double stored = 0;
        for (Seen s : all.values()) {
            Minions.Yield y = Minions.perDay(s.setup, sell, buy);
            if (y == null) continue;
            coins += y.coins();
            fuel += y.fuel();
            stored += Math.max(s.stored, Math.min(y.coins() * y.full(), s.stored + y.coins() * Math.max(0, now - s.seen) / DAY));
        }
        return new Total(all.size(), coins, fuel, stored);
    }

    public String toText() {
        StringBuilder out = new StringBuilder();
        all.forEach((p, s) -> out.append(p.x + "," + p.y + "," + p.z).append('\t').append(s.setup.kind()).append('\t').append(s.setup.tier()).append('\t').append(String.join(",", s.setup.parts()))
                .append('\t').append(s.setup.seconds()).append('\t').append(s.stored).append('\t').append(s.seen).append('\n'));
        return out.toString();
    }

    public static MinionBook fromText(String text) {
        MinionBook book = new MinionBook();
        for (String line : text.split("\n")) {
            String[] p = line.split("\t", -1);
            if (p.length != PARTS) continue;
            try {
                String[] at = p[0].split(",");
                List<String> parts = new ArrayList<>(List.of(p[3].split(",")));
                parts.removeIf(String::isEmpty);
                book.all.put(new Place(Integer.parseInt(at[0]), Integer.parseInt(at[1]), Integer.parseInt(at[2])),
                        new Seen(new Minions.Setup(p[1], Integer.parseInt(p[2]), List.copyOf(parts), Double.parseDouble(p[4])), Double.parseDouble(p[5]), Long.parseLong(p[6])));
            } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                // uma linha estragada não derruba as outras
            }
        }
        return book;
    }
}
