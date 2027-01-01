package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * A busca do Bazar e da AH: o que existe em cada um e o que vai escrito na placa.
 * Como o nível do pet e as estrelas entram no texto foi aprendido com a busca do Skyblocker (LGPL-3.0-or-later).
 */
public final class Finds {
    /** @param level o maior nível, se for um pet; senão zero  @param stars quantas estrelas a busca distingue; zero se ele não leva estrelas */
    public record Thing(String id, String name, int level, int stars) {
        public boolean pet() { return level > 0; }
    }

    /** O que a pessoa escreveu, com o nível e as estrelas à parte; zero quando ela não disse. */
    public record Asked(String words, int level, int stars) { }

    public static final int MOST_STARS = 10;
    public static final int MOST_LEVEL = 200;
    private static final int GOLD = 5;
    private static final String STAR = "✪";
    private static final String MASTER = "➊➋➌➍➎";
    /** O mais que cabe em uma linha que o servidor lê inteira. */
    private static final int WIDE = 15;
    private static final String PET = "PET-";
    /** Só o nome de um pet tem "] " antes do nome: é o fim do "[Lvl 100]". */
    public static final String ONLY_PETS = "] ";
    private static final Pattern LEVEL = Pattern.compile("(?iu)(?<!\\p{L})\\[?(?:lvl|level|n[ií]vel)\\s*(\\d{1,3})(?!\\d)]?");
    private static final Pattern WRITTEN = Pattern.compile("(✪{1,5})([➊➋➌➍➎])?");
    private static final Pattern STARS = Pattern.compile("(?iu)(?<![\\p{L}\\d])(10|[1-9])\\s*(?:\\*|(?:estrelas?|stars?)(?!\\p{L}))");

    /** A lista oficial cola o nome da skin no do pet: "Neon BlueSheep". */
    private static final Pattern GLUED = Pattern.compile("(?<=\\p{Ll})(?=\\p{Lu})");

    private Finds() { }

    // ---- o que existe

    public static List<Thing> bazaar(Prices prices, Catalog catalog) {
        Map<String, Thing> all = new LinkedHashMap<>();
        for (String id : prices.products()) {
            String name = product(id, catalog);
            all.putIfAbsent(name, new Thing(id, name, 0, 0));
        }
        return List.copyOf(all.values());
    }

    /** O nome que o Bazar mostra. */
    private static String product(String id, Catalog catalog) {
        Catalog.Entry known = catalog.get(id);
        if (known != null) return known.name();
        int cut = id.lastIndexOf('_');
        if (id.startsWith("ENCHANTMENT_") && id.substring(cut + 1).matches("\\d{1,2}")) {
            return Enchants.name(id.substring("ENCHANTMENT_".length(), cut).toLowerCase(Locale.ROOT)) + " " + Roman.write(Integer.parseInt(id.substring(cut + 1)));
        }
        Attributes.Shard shard = Attributes.byId().get(id);
        if (shard != null) return shard.name().endsWith(" Shard") ? shard.name() : shard.name() + " Shard";
        if (id.startsWith("ESSENCE_")) return ItemNames.of(id.substring("ESSENCE_".length())) + " Essence";
        if (id.startsWith("FACTION_RABBIT_")) return ItemNames.of(id.substring("FACTION_RABBIT_".length()));
        return ItemNames.item(id);
    }

    public static List<Thing> auction(Prices prices, Catalog catalog) {
        Map<String, Thing> all = new LinkedHashMap<>();
        for (String key : prices.auctions()) {
            if (key.startsWith(PET)) {
                String type = key.split("-")[1];
                boolean far = key.endsWith("-" + MOST_LEVEL);
                all.merge("pet " + type, new Thing(PET + type, ItemNames.of(type), far ? MOST_LEVEL : 100, 0), (a, b) -> a.level >= b.level ? a : b);
                continue;
            }
            Catalog.Entry known = catalog.get(key);
            String name = known != null ? key.startsWith("PET_SKIN_") ? GLUED.matcher(known.name()).replaceAll(" ") : known.name() : key.startsWith("DYE_") ? ItemNames.of(key.substring(4)) + " Dye" : null;
            if (name == null) continue; // um código sem nome oficial: melhor não sugerir do que errar
            // Dois itens podem ter o mesmo nome, e a busca da AH mostra os dois: vale o mais barato
            all.merge(name, new Thing(key, name, 0, known == null ? 0 : stars(known.stars())), (a, b) -> cheaper(b, a, prices) ? b : a);
        }
        return List.copyOf(all.values());
    }

    private static boolean cheaper(Thing a, Thing b, Prices prices) {
        double one = prices.buy(a.id), other = prices.buy(b.id);
        return one > 0 && (other <= 0 || one < other);
    }

    /** As de Crimson passam de cinco mudando só de cor, e a busca não vê cor. */
    private static int stars(String costs) { return !costs.contains("ESSENCE_") ? 0 : costs.contains("ESSENCE_CRIMSON") ? GOLD : MOST_STARS; }

    /** Procura com erro de digitação, com "fortune 4" no lugar de "Fortune IV" e com as iniciais, como "aotd". */
    public static Finder<Thing> finder(Collection<Thing> all) {
        List<Finder.Doc<Thing>> docs = new ArrayList<>();
        for (Thing t : all) {
            List<String> also = new ArrayList<>();
            String title = t.name;
            int level = Roman.last(title);
            int cut = title.lastIndexOf(' ');
            if (level > 0 && cut > 0 && t.id.startsWith("ENCHANTMENT_")) { // com o número, os níveis saem em ordem
                also.add(title);
                title = title.substring(0, cut) + " " + level;
            }
            if (t.id.contains("_ULTIMATE_") && !t.name.startsWith("Ultimate")) also.add("Ultimate " + t.name);
            List<String> words = Finder.words(t.name);
            if (words.size() > 2) also.add(words.stream().map(w -> w.substring(0, 1)).collect(Collectors.joining()));
            docs.add(new Finder.Doc<>(t, title, also, "", List.of(), List.of(), () -> false));
        }
        return new Finder<>(docs, false);
    }

    /** Quem pediu nível quer um pet, e quem pediu estrelas quer o que as leva: esses vêm antes. */
    public static List<Thing> search(Finder<Thing> in, String words, int level, int stars) {
        List<Thing> found = in.search(words);
        if (level <= 0 && stars <= 0) return found;
        List<Thing> sorted = new ArrayList<>(found);
        sorted.sort(Comparator.comparing(t -> !(level > 0 && t.pet() || stars > 0 && t.stars > 0)));
        return sorted;
    }

    // ---- o que se escreve

    /** O texto da busca por este item, como ele aparece no nome: "[Lvl 100] Ender Dragon", "Hyperion ✪✪✪✪✪➋". */
    public static String write(Thing t, int level, int stars) {
        if (t.pet()) return level <= 0 ? ONLY_PETS + t.name : "[Lvl " + Math.min(level, t.level) + "] " + t.name;
        int n = Math.min(stars, t.stars);
        return n <= 0 ? t.name : t.name + " " + STAR.repeat(Math.min(n, GOLD)) + (n > GOLD ? "" + MASTER.charAt(n - GOLD - 1) : "");
    }

    /** O mesmo para um nome que não está na lista: sem saber o que ele é, vale o que a pessoa pediu. */
    public static String write(Asked asked) { return write(new Thing("", asked.words, asked.level > 0 ? MOST_LEVEL : 0, MOST_STARS), asked.level, asked.stars); }

    /** O contrário de {@link #write}; também entende "ender dragon lvl 100" e "hyperion 5*". */
    public static Asked read(String text) {
        int level = 0;
        int stars = 0;
        String rest = text.startsWith(ONLY_PETS) ? text.substring(ONLY_PETS.length()) : text;
        Matcher m = LEVEL.matcher(rest);
        if (m.find() && Integer.parseInt(m.group(1)) >= 1 && Integer.parseInt(m.group(1)) <= MOST_LEVEL) {
            level = Integer.parseInt(m.group(1));
            rest = m.replaceFirst(" ");
        }
        m = WRITTEN.matcher(rest);
        if (m.find()) {
            stars = m.group(1).length() + (m.group(2) == null ? 0 : MASTER.indexOf(m.group(2)) + 1);
            rest = m.replaceFirst(" ");
        } else {
            m = STARS.matcher(rest);
            if (m.find()) {
                stars = Integer.parseInt(m.group(1));
                rest = m.replaceFirst(" ");
            }
        }
        return new Asked(rest.strip().replaceAll("\\s+", " "), level, stars);
    }

    /** O texto que vai ao servidor, que recusa uma placa começada em "null". */
    public static String sent(String text) {
        String clean = text.strip();
        return clean.toLowerCase(Locale.ROOT).startsWith("null") ? "\"" + clean + "\"" : clean;
    }

    /** As duas linhas da placa; o servidor junta as duas com um espaço. Um nome grande demais perde letras, nunca as estrelas. */
    public static String[] lines(String text) {
        String clean = text.strip();
        int star = clean.indexOf(STAR);
        if (star > 0) {
            String name = clean.substring(0, star).strip();
            return new String[] {name.length() <= WIDE ? name : name.substring(name.length() - WIDE).strip(), clean.substring(star)};
        }
        return SignKind.split(clean);
    }

    // ---- quanto custa

    /** @param average zero quando não há  @param exact falso se não existe preço do nível pedido, e o menor é o de qualquer nível */
    public record Cost(double lowest, double average, boolean exact) { }

    /** Quanto custa no nível pedido. A média é da mesma raridade do menor preço: a de outra pareceria uma barganha. */
    public static Cost cost(ToDoubleFunction<String> lowest, ToDoubleFunction<String> average, Thing t, int level) {
        if (!t.pet()) return new Cost(lowest.applyAsDouble(t.id), average.applyAsDouble(t.id), true);
        boolean priced = priced(t, level);
        Cost found = cheapest(lowest, average, t, priced ? "-" + Math.min(level, t.level) : "");
        if (priced && found.lowest <= 0) return new Cost(cheapest(lowest, average, t, "").lowest, 0, false);
        return priced || level <= 1 ? found : new Cost(found.lowest, 0, false);
    }

    private static Cost cheapest(ToDoubleFunction<String> lowest, ToDoubleFunction<String> average, Thing t, String end) {
        Cost best = new Cost(0, 0, true);
        for (String tier : Kat.TIERS) {
            double price = lowest.applyAsDouble(t.id + "-" + tier + end);
            if (price > 0 && (best.lowest <= 0 || price < best.lowest)) best = new Cost(price, average.applyAsDouble(t.id + "-" + tier + end), true);
        }
        return best;
    }

    /** "Legendary 12M, Epic 3M": as raridades à venda, da melhor para a pior. */
    public static String tiers(ToDoubleFunction<String> of, Thing t, int level, int most) {
        String end = priced(t, level) ? "-" + Math.min(level, t.level) : "";
        return Kat.TIERS.reversed().stream().filter(tier -> of.applyAsDouble(t.id + "-" + tier + end) > 0).limit(most)
                .map(tier -> ItemNames.of(tier) + " " + Prices.format(of.applyAsDouble(t.id + "-" + tier + end))).collect(Collectors.joining(", "));
    }

    /** A maior raridade deste pet que está à venda, ou vazio. */
    public static String best(ToDoubleFunction<String> of, Thing t, int level) {
        String end = priced(t, level) ? "-" + Math.min(level, t.level) : "";
        return Kat.TIERS.reversed().stream().filter(tier -> of.applyAsDouble(t.id + "-" + tier + end) > 0 || of.applyAsDouble(t.id + "-" + tier) > 0).findFirst().orElse("");
    }

    /** Se a lista de preços separa este nível dos outros. */
    private static boolean priced(Thing t, int level) { return t.pet() && Arrays.asList(100, MOST_LEVEL).contains(Math.min(level, t.level)); }
}
