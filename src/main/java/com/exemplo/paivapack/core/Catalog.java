package com.exemplo.paivapack.core;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A lista oficial de itens do SkyBlock, que o Hypixel publica sem pedir chave. Guardada só com o que o mod usa, ela cabe em um arquivo pequeno. */
public final class Catalog {
    /** @param skin o desenho da cabeça, ou vazio; @param color a cor do couro, ou -1; @param npc quanto um NPC paga; @param model o desenho do pacote de texturas do servidor, ou vazio;
     *  @param needs o que o jogador precisa para usar, no formato de {@link Needs}; @param crafted se ele vem de uma receita; @param stars o custo das estrelas, no formato de {@link Stars};
     *  @param stats o que ele dá, como "DAMAGE=100;STRENGTH=50" */
    public record Entry(String id, String name, String material, int damage, String skin, int color, boolean shiny, String tier, String category, double npc, double motes, String model, String needs, boolean crafted, String stars, String stats) { }

    private static final Pattern TEXTURE = Pattern.compile("texture/([0-9a-f]+)");
    private static final int PARTS = 16;
    /** Como o texto oficial conta que o item é fabricado. */
    private static final Pattern CRAFTED = Pattern.compile("recipe_unlock:|The Forge|^Crafted using|^Upgraded (?:using|by applying)|^(?:Recipe|Upgrade) unlocked");
    private static final Map<String, String> OLD = new HashMap<>();
    private final Map<String, Entry> all = new LinkedHashMap<>();

    static { // nomes do servidor antigo que não são os da versão 1.8 do jogo
        String[] pairs = ("BOOK_AND_QUILL writable_book BREWING_STAND_ITEM brewing_stand BRICK brick_block CARROT_ITEM carrot CARROT_STICK carrot_on_a_stick "
                + "CAULDRON_ITEM cauldron CLAY_BRICK brick COBBLESTONE_STAIRS stone_stairs COBBLE_WALL cobblestone_wall COMMAND command_block DEAD_BUSH deadbush "
                + "DIODE repeater EMPTY_MAP map MAP filled_map ENCHANTMENT_TABLE enchanting_table ENDER_PORTAL_FRAME end_portal_frame ENDER_STONE end_stone "
                + "EXPLOSIVE_MINECART tnt_minecart EXP_BOTTLE experience_bottle EYE_OF_ENDER ender_eye FIREWORK fireworks FLOWER_POT_ITEM flower_pot "
                + "GOLD_PLATE light_weighted_pressure_plate IRON_PLATE heavy_weighted_pressure_plate STONE_PLATE stone_pressure_plate WOOD_PLATE wooden_pressure_plate "
                + "GOLD_RECORD record_13 GREEN_RECORD record_cat RECORD_3 record_blocks RECORD_4 record_chirp RECORD_5 record_far RECORD_6 record_mall "
                + "RECORD_7 record_mellohi RECORD_8 record_stal RECORD_9 record_strad RECORD_10 record_ward RECORD_12 record_wait GRILLED_PORK cooked_porkchop "
                + "HARD_CLAY hardened_clay HUGE_MUSHROOM_1 brown_mushroom_block HUGE_MUSHROOM_2 red_mushroom_block INK_SACK dye IRON_FENCE iron_bars "
                + "JACK_O_LANTERN lit_pumpkin LEASH lead LEAVES_2 leaves2 LOG_2 log2 LONG_GRASS tallgrass MONSTER_EGG spawn_egg MUSHROOM_SOUP mushroom_stew "
                + "MYCEL mycelium NETHER_BRICK_ITEM netherbrick NETHER_FENCE nether_brick_fence NETHER_STALK nether_wart NOTE_BLOCK noteblock PISTON_BASE piston "
                + "PISTON_STICKY_BASE sticky_piston PORK porkchop POTATO_ITEM potato POWERED_MINECART furnace_minecart POWERED_RAIL golden_rail RAILS rail "
                + "RAW_BEEF beef RAW_CHICKEN chicken RAW_FISH fish REDSTONE_COMPARATOR comparator REDSTONE_LAMP_OFF redstone_lamp REDSTONE_TORCH_ON redstone_torch "
                + "RED_ROSE red_flower SEEDS wheat_seeds SKULL_ITEM skull SMOOTH_BRICK stonebrick SMOOTH_STAIRS stone_brick_stairs SNOW_BALL snowball SNOW_BLOCK snow "
                + "STAINED_CLAY stained_hardened_clay STEP stone_slab STORAGE_MINECART chest_minecart SUGAR_CANE reeds SULPHUR gunpowder THIN_GLASS glass_pane "
                + "TRAP_DOOR trapdoor WATCH clock WATER_LILY waterlily WOOD planks WOOD_STAIRS oak_stairs WOOD_STEP wooden_slab WORKBENCH crafting_table").split(" ");
        for (int i = 0; i < pairs.length; i += 2) OLD.put(pairs[i], pairs[i + 1]);
    }

    public Entry get(String id) { return all.get(id); }

    public Collection<Entry> entries() { return all.values(); }

    /** O código do material na versão 1.8 do jogo, sem o "minecraft:". */
    public static String legacy(String material) {
        String known = OLD.get(material);
        if (known != null) return known;
        return material.replaceFirst("_SPADE$", "_SHOVEL").replaceFirst("_DOOR_ITEM$", "_DOOR").replaceFirst("_WOOD_STAIRS$", "_STAIRS")
                .replaceFirst("_BARDING$", "_HORSE_ARMOR").replaceFirst("^WOOD_", "WOODEN_")
                .replaceFirst("^GOLD_(?=AXE|HOE|PICKAXE|SHOVEL|SWORD|HELMET|CHESTPLATE|LEGGINGS|BOOTS|HORSE)", "GOLDEN_").toLowerCase(Locale.ROOT)
                .replace("gold_horse_armor", "golden_horse_armor");
    }

    /** Lê a resposta do Hypixel sem guardar o texto inteiro na memória: ela tem 5 MB. */
    public static Catalog parse(Reader json) throws IOException {
        Catalog c = new Catalog();
        JsonReader in = new JsonReader(json);
        in.beginObject();
        while (in.hasNext()) {
            if (!in.nextName().equals("items") || in.peek() != JsonToken.BEGIN_ARRAY) {
                in.skipValue();
                continue;
            }
            in.beginArray();
            while (in.hasNext()) c.read(in);
            in.endArray();
        }
        in.endObject();
        return c;
    }

    private void read(JsonReader in) throws IOException {
        String id = "";
        String name = "";
        String material = "";
        String skin = "";
        String model = "";
        String tier = "";
        String category = "";
        int damage = 0;
        int color = -1;
        boolean shiny = false;
        double npc = 0;
        double motes = 0;
        String needs = "";
        boolean crafted = false;
        String stars = "";
        String stats = "";
        in.beginObject();
        while (in.hasNext()) {
            switch (in.nextName()) {
                case "id" -> id = in.nextString();
                case "name" -> name = clean(in.nextString());
                case "material" -> material = in.nextString();
                case "durability" -> damage = in.nextInt();
                case "skin" -> skin = skin(in);
                case "item_model" -> model = in.nextString();
                case "color" -> color = color(in.nextString());
                case "glowing" -> shiny = in.nextBoolean();
                case "tier" -> tier = in.nextString();
                case "category" -> category = in.nextString();
                case "npc_sell_price" -> npc = in.nextDouble();
                case "motes_sell_price" -> motes = in.nextDouble();
                case "upgrade_costs" -> stars = Stars.read(in);
                case "stats" -> stats = stats(in);
                case "requirements" -> needs = Needs.read(in);
                case "obtainment" -> crafted = in.peek() == JsonToken.STRING && CRAFTED.matcher(in.nextString()).find();
                default -> in.skipValue();
            }
        }
        in.endObject();
        if (!id.isEmpty()) all.put(id, new Entry(id, name.isEmpty() ? ItemNames.of(id) : name, material, damage, skin, color, shiny, tier, category, npc, motes, model, needs, crafted, stars, stats));
    }

    /** Só números soltos: o que muda por andar vem em outra lista. */
    private static String stats(JsonReader in) throws IOException {
        if (in.peek() != JsonToken.BEGIN_OBJECT) {
            in.skipValue();
            return "";
        }
        Map<String, String> all = new java.util.TreeMap<>();
        in.beginObject();
        while (in.hasNext()) {
            String name = in.nextName();
            if (in.peek() == JsonToken.NUMBER) all.put(name, in.nextString().replaceAll("\\.0+$", ""));
            else in.skipValue();
        }
        in.endObject();
        return all.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(java.util.stream.Collectors.joining(";"));
    }

    private static String skin(JsonReader in) throws IOException {
        if (in.peek() != JsonToken.BEGIN_OBJECT) {
            in.skipValue();
            return "";
        }
        String found = "";
        in.beginObject();
        while (in.hasNext()) {
            if (in.nextName().equals("value")) found = texture(in.nextString());
            else in.skipValue();
        }
        in.endObject();
        return found;
    }

    /** O código do desenho dentro do texto que o jogo usa para uma cabeça. */
    public static String texture(String value) {
        try {
            Matcher m = TEXTURE.matcher(new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8));
            return m.find() ? m.group(1) : "";
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    private static int color(String rgb) {
        String[] parts = rgb.split(",");
        if (parts.length != 3) return -1;
        try {
            return Integer.parseInt(parts[0].strip()) << 16 | Integer.parseInt(parts[1].strip()) << 8 | Integer.parseInt(parts[2].strip());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String clean(String name) { return name.replaceAll("§.|%%[a-z_]+%%", "").replace('\t', ' ').strip(); }

    public String toText() {
        StringBuilder text = new StringBuilder();
        for (Entry e : all.values()) {
            text.append(String.join("\t", e.id, e.name, e.material, "" + e.damage, e.skin, "" + e.color, e.shiny ? "1" : "", e.tier, e.category, "" + e.npc, "" + e.motes, e.model, e.needs, e.crafted ? "1" : "", e.stars, e.stats)).append('\n');
        }
        return text.toString();
    }

    public static Catalog fromText(String text) {
        Catalog c = new Catalog();
        text.lines().forEach(line -> {
            String[] p = line.split("\t", -1);
            if (p.length != PARTS) return;
            try {
                c.all.put(p[0], new Entry(p[0], p[1], p[2], Integer.parseInt(p[3]), p[4], Integer.parseInt(p[5]), !p[6].isEmpty(), p[7], p[8],
                        Double.parseDouble(p[9]), Double.parseDouble(p[10]), p[11], p[12], !p[13].isEmpty(), p[14], p[15]));
            } catch (NumberFormatException e) {
                // uma linha estragada não derruba as outras
            }
        });
        return c;
    }

    /** Os itens que têm todas as palavras da busca, os de nome mais curto primeiro. */
    public List<Entry> find(String query) {
        List<Entry> found = new ArrayList<>();
        for (Entry e : all.values()) if (Search.matches(e.name + " " + e.id, query)) found.add(e);
        found.sort((a, b) -> a.name.length() != b.name.length() ? a.name.length() - b.name.length() : a.name.compareTo(b.name));
        return found;
    }
}
