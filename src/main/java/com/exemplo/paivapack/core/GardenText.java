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

    /** A imagem da cabeça de cada praga, e o nome dela. O fim do Earthworm é outra cabeça, e não conta de novo. Os códigos vêm do Skyblocker (LGPL-3.0). */
    private static final Map<String, String> HEADS = Map.ofEntries(
            Map.entry("70a1e836bf1968b2eaa4837227a19204f17295d870ee9e754bd6b6d60ddbed3c", "Beetle"),
            Map.entry("a24c69f96ce556221e195c8ef2bfad71ebf7f95f5ae914a484a8d0ec21672674", "Cricket"),
            Map.entry("254aff4c0b2dce3a672349cc0ee9e6f3a9deebe4b3556e84611eca250a7821bf", "Dragonfly"),
            Map.entry("6403ba4027a333d8d2fd32ab59d1cfdbaa7d908d80d2381db2a69cbe65450ad8", "Earthworm"),
            Map.entry("f379e09252817314bd0b694f7d53b48af2c7fa8499109802a41bb294d2f93e3e", "Field Mouse"),
            Map.entry("4ce79e90adf34718f313ec24d6c6135b69b3788c618498446ccc83ca640c0b14", "Firefly"),
            Map.entry("3e52782d7f2aaee8af5ba2928fec7885e94879334c2296bc9e7e2dbc5418e58f", "Firefly"),
            Map.entry("9d90e777826a52461368e26d1b2e19bfa1ba582d602483e545f4124d0f731842", "Fly"),
            Map.entry("4b24a482a32db1ea78fb98060b0c2fa4a373cbd18a68edddeb7419455a59cda9", "Locust"),
            Map.entry("bee4fcc5aac27bdbb0be210df08b05bca5aebc89bf2821f608a55fd2cf0434be", "Lunar Moth"),
            Map.entry("be6baf6431a9daa2ca604d5a3c26e9a761d5952f0817174a4fe0b764616e21ff", "Mite"),
            Map.entry("52a9fe05bc663efcd12e56a3ccc5ec035bf577b78708548b6f4ffcf1d30eccfe", "Mosquito"),
            Map.entry("65485c4b34e5b5470be94de100e61f7816f81bc5a11dfdf0eccf890172da5d0a", "Moth"),
            Map.entry("1e04bb6367caa4e88f5fd0ee80f0745d137a6060223dbbc42a16471fdf64bb83", "Praying Mantis"),
            Map.entry("a8abb471db0ab78703011979dc8b40798a941f3a4dec3ec61cbeec2af8cffe8", "Rat"),
            Map.entry("7a79d0fd677b54530961117ef84adc206e2cc5045c1344d61d776bf8ac2fe1ba", "Slug"));

    private GardenText() { }

    /** @param skin o código da imagem da cabeça @return o nome da praga, ou nulo */
    public static String pestOf(String skin) { return HEADS.get(skin); }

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
