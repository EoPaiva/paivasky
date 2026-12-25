package com.exemplo.paivapack.core;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Os endereços e as respostas do SkyCofl (sky.coflnet.com). Só o código do item sai do computador, nunca o nome do jogador nem o inventário. */
public final class Cofl {
    /** @param perDay quantos são vendidos por dia */
    public record Summary(double min, double median, double mean, double perDay, double max) { }
    /** @param time em segundos */
    public record Point(long time, double low, double high, double average, double volume) { }
    public record Sale(double coins, long time) { }
    /** Um leilão de compra imediata que está aberto. */
    public record Listing(String name, String tier, double coins, long ends) { }
    /** Quantos pedidos e quanto se move por semana no Bazar. */
    public record Bazaar(double buy, double sell, double buyWeek, double sellWeek, int buyOrders, int sellOrders) { }
    /** @param cells nove lugares da bancada; nulo é vazio; @param makes quantos saem de uma vez */
    public record Recipe(List<Part> cells, int makes) {
        public Map<String, Integer> total() {
            Map<String, Integer> all = new LinkedHashMap<>();
            for (Part p : cells) if (p != null) all.merge(p.id, p.count, Integer::sum);
            return all;
        }
    }
    public record Part(String id, int count) { }

    public enum Span {
        DAY("day"), WEEK("week"), MONTH("month"), ALL("full");

        private final String path;

        Span(String path) { this.path = path; }

        public String label() {
            return switch (this) {
                case DAY -> Words.t("Dia", "Day");
                case WEEK -> Words.t("Semana", "Week");
                case MONTH -> Words.t("Mês", "Month");
                case ALL -> Words.t("Tudo", "All");
            };
        }
    }

    public static final String SITE = "https://sky.coflnet.com";
    private static final String API = SITE + "/api/";

    private Cofl() { }

    /** O nome do item como o SkyCofl escreve. Pets trazem a raridade à parte. */
    private static String url(String before, String key, String after) {
        if (!key.startsWith("PET-")) return before + key + after;
        int tier = key.lastIndexOf('-');
        return before + "PET_" + key.substring(4, tier) + after + "?Rarity=" + key.substring(tier + 1);
    }

    /** Só códigos de item normais viram endereço. Um pet precisa do tipo e da raridade. */
    public static boolean known(String key) { return key != null && key.matches("PET-[A-Z0-9_]{1,60}-[A-Z_]{1,20}|(?!(?:PET|RUNE|POTION|NEW_YEAR_CAKE)-)[A-Z0-9_:-]{2,80}"); }

    public static String page(String key) { return url(SITE + "/item/", key, ""); }

    public static String summary(String key) { return url(API + "item/price/", key, ""); }

    public static String history(String key, Span span) { return url(API + "item/price/", key, "/history/" + span.path); }

    public static String listings(String key) { return url(API + "auctions/tag/", key, "/active/bin"); }

    public static String recipe(String key) { return API + "craft/recipe/" + key; }

    public static String bazaar(String key) { return API + "bazaar/" + key + "/snapshot"; }

    /** @param uuid o número único do item, com ou sem traços */
    public static String sales(String uuid) { return API + "auctions/uid/" + uuid.substring(uuid.length() - 12) + "/sold"; }

    public static boolean uuid(String text) { return text.matches("[0-9a-fA-F-]{32,36}"); }

    public static Summary readSummary(String json) {
        Tree t = Tree.parse(json);
        return new Summary(t.number("min"), t.number("median"), t.number("mean"), t.number("volume"), t.number("max"));
    }

    /** Do mais antigo para o mais novo: o Bazar vem ao contrário dos leilões. */
    public static List<Point> readHistory(String json) {
        List<Point> all = new ArrayList<>();
        for (Tree t : Tree.parse(json).list("")) {
            Point p = new Point(time(t.text("time")), t.number("min"), t.number("max"), t.number("avg"), t.number("volume"));
            if (p.time > 0 && p.average > 0) all.add(p);
        }
        all.sort(Comparator.comparingLong(Point::time));
        return all;
    }

    public static List<Listing> readListings(String json) {
        List<Listing> all = new ArrayList<>();
        for (Tree t : Tree.parse(json).list("")) {
            all.add(new Listing(t.text("itemName").replaceAll("§.", ""), t.text("tier"), t.number("startingBid"), time(t.text("end"))));
        }
        all.sort(Comparator.comparingDouble(Listing::coins));
        return all;
    }

    /** @return a última venda, ou nulo se o item nunca passou pelo leilão */
    public static Sale readSale(String json) {
        Sale last = null;
        for (Tree t : Tree.parse(json).list("")) {
            Sale s = new Sale(t.number("highestBid"), time(t.text("timestamp")));
            if (s.coins > 0 && (last == null || s.time > last.time)) last = s;
        }
        return last;
    }

    public static Bazaar readBazaar(String json) {
        Tree t = Tree.parse(json);
        return new Bazaar(t.number("buyPrice"), t.number("sellPrice"), t.number("buyMovingWeek"), t.number("sellMovingWeek"), (int) t.whole("buyOrdersCount"), (int) t.whole("sellOrdersCount"));
    }

    /** @return nulo se o item não se fabrica na bancada */
    public static Recipe readRecipe(String json) {
        Tree t = Tree.parse(json);
        List<Part> cells = new ArrayList<>();
        boolean any = false;
        for (String row : new String[] {"A", "B", "C"}) {
            for (int i = 1; i <= 3; i++) {
                String text = t.text(row + i);
                int split = text.lastIndexOf(':');
                Part part = null;
                if (split > 0 && text.substring(split + 1).matches("\\d{1,6}")) part = new Part(text.substring(0, split), Integer.parseInt(text.substring(split + 1)));
                else if (!text.isEmpty()) part = new Part(text, 1);
                any |= part != null;
                cells.add(part);
            }
        }
        return any ? new Recipe(cells, Math.clamp((long) t.number("count"), 1, 64)) : null;
    }

    private static long time(String text) {
        try {
            return LocalDateTime.parse(text.replaceFirst("Z$", "")).toEpochSecond(ZoneOffset.UTC);
        } catch (DateTimeParseException e) {
            return 0;
        }
    }

    /** Há quanto tempo, com uma medida só. */
    public static String ago(long time, long now) {
        long hours = Math.max(0, now - time) / 3600;
        if (hours < 1) return Words.t("agora há pouco", "just now");
        if (hours < 48) return Words.t("há " + hours + " h", hours + "h ago");
        long days = hours / 24;
        if (days < 60) return Words.t("há " + days + " dias", days + " days ago");
        if (days < 730) return Words.t("há " + days / 30 + " meses", days / 30 + " months ago");
        return Words.t("há " + days / 365 + " anos", days / 365 + " years ago");
    }

    /** Marcas redondas para o eixo dos preços: 1, 2 ou 5 vezes uma potência de dez. */
    public static List<Double> ticks(double low, double high, int about) {
        double raw = Math.max((high - low) / about, 1e-9);
        double unit = Math.pow(10, Math.floor(Math.log10(raw)));
        double step = raw / unit <= 1 ? unit : raw / unit <= 2 ? 2 * unit : raw / unit <= 5 ? 5 * unit : 10 * unit;
        List<Double> all = new ArrayList<>();
        for (double v = Math.ceil(low / step) * step; v <= high; v += step) all.add(v);
        return all;
    }
}
