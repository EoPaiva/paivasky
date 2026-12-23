package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que o jogo escreve sobre lotes, sprays, pragas e a estufa do Garden. */
public final class GardenText {
    /** @param plots os lotes citados; vazio quando o spray foi lavado de todos */
    public record Spray(String plot, String kind) { }

    public record Pest(String name, String crop, String spray, String vinyl) { }

    /** O tamanho de um lote, em blocos. */
    public static final int PLOT = 96;
    public static final long SPRAY_TIME = 30 * 60_000L;
    /** Os números dos lotes como aparecem na mesa; -1 é o celeiro. */
    private static final int[][] PLOTS = {{21, 13, 9, 14, 22}, {15, 5, 1, 6, 16}, {10, 2, -1, 3, 11}, {17, 7, 4, 8, 18}, {23, 19, 12, 20, 24}};

    private static final Pattern SPRAYED = Pattern.compile("SPRAYONATOR! You sprayed Plot - (\\S+) with (?:\\d+ )?(.+)!");
    private static final Pattern STAGE = Pattern.compile("Next Stage: (.+)");
    private static final Pattern TIME = Pattern.compile("(\\d+)([dhms])");
    private static final Pattern KILLED = Pattern.compile("You received (\\d+)x (.+) for killing an? (.+)!");
    private static final Pattern PEST = Pattern.compile("(?:RARE|PET) DROP! (.+)");

    private static final List<Pest> PESTS = List.of(
            new Pest("Beetle", "Nether Wart", "Dung", "Not Just a Pest"), new Pest("Cricket", "Carrot", "Honey Jar", "Cricket Choir"),
            new Pest("Earthworm", "Melon", "Compost", "Earthworm Ensemble"), new Pest("Fly", "Wheat", "Dung", "Pretty Fly"),
            new Pest("Locust", "Potato", "Plant Matter", "Cicada Symphony"), new Pest("Mite", "Cactus", "Tasty Cheese", "DynaMITES"),
            new Pest("Mosquito", "Sugar Cane", "Compost", "Buzzin' Beats"), new Pest("Moth", "Cocoa Beans", "Honey Jar", "Wings of Harmony"),
            new Pest("Rat", "Pumpkin", "Tasty Cheese", "Rodent Revolution"), new Pest("Slug", "Mushroom", "Plant Matter", "Slow and Groovy"),
            new Pest("Praying Mantis", "Wild Rose", "Jelly", "Pray For Me"), new Pest("Firefly", "Moonflower", "Jelly", "Firefly in the Hole"),
            new Pest("Dragonfly", "Sunflower", "Jelly", "Imagine Dragonflies"));
    private static final Map<String, Pest> BY_CROP = new HashMap<>();

    static { for (Pest p : PESTS) BY_CROP.put(p.crop, p); }

    private GardenText() { }

    /** @return a praga que nasce desta planta, ou nulo */
    public static Pest pest(String crop) { return BY_CROP.get(crop); }

    public static Pest vinyl(String name) {
        String text = name.toLowerCase(Locale.ROOT);
        for (Pest p : PESTS) if (text.startsWith(p.vinyl.toLowerCase(Locale.ROOT))) return p;
        return null;
    }

    /** @return o lote onde se está: "4", "Barn", ou nulo fora do Garden */
    public static String plot(double x, double z) {
        int column = (int) Math.floor((x + 240) / PLOT);
        int row = (int) Math.floor((z + 240) / PLOT);
        if (column < 0 || row < 0 || column > 4 || row > 4) return null;
        int n = PLOTS[row][column];
        return n < 0 ? "Barn" : "" + n;
    }

    /** @return o canto {x, z} de um lote pelo nome, ou nulo */
    public static int[] corner(String plot) {
        for (int r = 0; r < 5; r++) for (int c = 0; c < 5; c++) {
            if (("" + PLOTS[r][c]).equals(plot)) return new int[] {c * PLOT - 240, r * PLOT - 240};
        }
        return null;
    }

    public static Spray sprayed(String chat) {
        Matcher m = SPRAYED.matcher(chat);
        return m.matches() ? new Spray(m.group(1), m.group(2)) : null;
    }

    public static boolean washed(String chat) { return chat.startsWith("SPLASH! Your Garden was cleared of all active Sprayonator"); }

    /** "1h 40m 20s" em milissegundos; -1 se não há tempo no texto. */
    public static long time(String text) {
        long sum = -1;
        for (Matcher m = TIME.matcher(text); m.find();) {
            long each = switch (m.group(2)) {
                case "d" -> 86_400_000L;
                case "h" -> 3_600_000L;
                case "m" -> 60_000L;
                default -> 1000L;
            };
            sum = Math.max(sum, 0) + Digits.large(m.group(1)) * each;
        }
        return sum;
    }

    /** @return milissegundos até a próxima fase da estufa, ou -1 */
    public static long stage(List<String> lore) {
        for (String line : lore) {
            Matcher m = STAGE.matcher(line.strip());
            if (m.matches()) return time(m.group(1));
        }
        return -1;
    }

    /** @return 1 perto, 0 longe: o som do Phantomleaf fica mais alto quanto menor a distância; -1 se não é ele */
    public static double leaf(String sound, float pitch, float volume) {
        return sound.endsWith("note_block.basedrum") && pitch > 0.605 && pitch < 0.625 && volume <= 1 ? (1 - volume) * 30 : -1;
    }

    /** @param mob a praga; @param item o que ela deu */
    public record Kill(String mob, String item, int count) { }

    public static Kill killed(String chat) {
        Matcher m = KILLED.matcher(chat);
        return m.matches() ? new Kill(m.group(3), m.group(2), Digits.whole(m.group(1))) : null;
    }

    public static String dropped(String chat) {
        Matcher m = PEST.matcher(chat);
        return m.lookingAt() ? m.group(1).replaceAll("\\s*\\([^)]*\\)", "").strip() : null;
    }
}
