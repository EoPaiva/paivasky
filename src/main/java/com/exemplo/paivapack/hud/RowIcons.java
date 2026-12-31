package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.SafariList;
import com.exemplo.paivapack.core.SafariList.Critter;
import com.exemplo.paivapack.inventory.Icons;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.paint.Colors;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/** O item desenhado antes de cada linha, e a cor da raridade quando a linha fala de um item do SkyBlock. */
final class RowIcons {
    /** @param color a cor da raridade, ou -1 @param own o desenho é desta linha, e não o que o painel repete */
    record Look(ItemStack icon, int color, boolean own) { }

    private static final int KEPT = 600;
    /** As linhas destes painéis são pessoas. */
    private static final Set<String> PEOPLE = Set.of("grupo", "carry");
    /** Nestes, todo número é dinheiro. */
    private static final Set<String> MONEY = Set.of("minions", "metas", "lucromina", "pescalucro", "corpos", "bausdarun", "ordens");
    private static final Pattern COINS = Pattern.compile("[+-]?[\\d.,]+[kMB]?");
    private static final Pattern GAIN = Pattern.compile("(?i)^(lucro|profit|moedas|coins|margem|margin|valor|worth|valem|rendeu|earned|bolsa|purse|preço|price)\\b.*");
    /** Uma contagem no começo ou no fim do nome: "1 Royal Mines", "Titanium 310", "Lapis 5x". */
    private static final Pattern COUNT = Pattern.compile("^\\d+ +|[ \\u00A0]+x?[\\d.,]+[kMB]?x?$");
    private static final Map<String, String> WORDS = new LinkedHashMap<>();
    /** O que o jogo desenha em cada criatura do Safari, ou o que mais lembra ela. */
    private static final Map<String, String> CRITTERS = Map.ofEntries(Map.entry("Foxtrot", "fox_spawn_egg"), Map.entry("Bluebird", "blue_dye"), Map.entry("Honeybug", "bee_spawn_egg"), Map.entry("Treefrog", "frog_spawn_egg"),
            Map.entry("Woodchucker", "creaking_spawn_egg"), Map.entry("Fluffling", "panda_spawn_egg"), Map.entry("Hideonfloor", "green_shulker_box"), Map.entry("Parakeet", "lime_dye"), Map.entry("Macaw", "parrot_spawn_egg"),
            Map.entry("Cavernfish", "tropical_fish"), Map.entry("Flitter", "feather"), Map.entry("Shyworm", "string"), Map.entry("Driftling", "phantom_membrane"), Map.entry("Chuckwalla", "turtle_scute"),
            Map.entry("Rockmite", "silverfish_spawn_egg"), Map.entry("Scrappy", "armadillo_spawn_egg"), Map.entry("Snoozle", "sniffer_spawn_egg"), Map.entry("Gemzie", "amethyst_shard"), Map.entry("Strongarm", "snow_golem_spawn_egg"),
            Map.entry("Tepid", "tropical_fish_spawn_egg"), Map.entry("Polaris", "polar_bear_spawn_egg"), Map.entry("Shuddersquid", "glow_squid_spawn_egg"), Map.entry("Billygoat", "goat_spawn_egg"), Map.entry("Mantis Shrimp", "nautilus_shell"),
            Map.entry("Nozzlenose", "dolphin_spawn_egg"), Map.entry("Troodon", "bone"), Map.entry("Wumpa", "ravager_spawn_egg"), Map.entry("Areita", "cave_spider_spawn_egg"), Map.entry("Bloodbat", "bat_spawn_egg"),
            Map.entry("Duplico", "chest"), Map.entry("Gazer", "ender_eye"), Map.entry("Litterbug", "endermite_spawn_egg"), Map.entry("Solsnatcher", "phantom_spawn_egg"), Map.entry("Gimmiegold", "gold_ingot"),
            Map.entry("Hideonwall", "purple_shulker_box"), Map.entry("Hideyho", "player_head"), Map.entry("Doomspiral", "warden_spawn_egg"));
    private static final Map<String, Look> CACHE = new HashMap<>();
    private static Catalog cachedWith;

    private RowIcons() { }

    private static void words(String icon, String... starts) { for (String s : starts) WORDS.put(s, icon); }

    static {
        words("clock", "tempo", "time", "média", "average", "último", "última", "last", "até ", "until ", "próximo", "próxima", "próxima volta", "next", "dia", "day", "hora", "sobe em", "levels up", "no seu ritmo", "at your pace",
                "ritmo", "pace", "deve acabar", "on pace", "zera em", "resets", "tranca", "locks", "fecha em", "closes", "abrir o sangue", "blood open", "laser em", "laser in", "na água", "in water", "na lava", "in lava");
        words("gold_ingot", "lucro", "profit", "moedas", "coins", "margem", "margin", "valor", "worth", "valem", "total", "rendeu", "earned", "bolsa", "purse", "preço", "price", "por mês", "per month", "por ano", "per year");
        words("gold_nugget", "falta", "faltam", "missing", "left");
        words("hopper", "por hora", "per hour", "shards por hora", "shards per hour");
        words("nether_star", "melhor", "best", "seu melhor", "your best", "runs", "vezes");
        words("chest", "guardado", "stored", "abertos", "opened", "suprimentos", "supplies");
        words("compass", "onde", "where", "sala", "room", "rota", "route", "depois", "then", "direção", "direction", "buracos", "burrows", "dig at", "cave em");
        words("totem_of_undying", "mortes", "deaths");
        words("mossy_stone_bricks", "criptas", "crypts");
        words("iron_sword", "matar em", "kill in", "mortos", "killed", "mortas", "bosses", "nesta sessão", "this session", "berserk");
        words("ender_eye", "watcher");
        words("target", "marco", "milestone");
        words("beacon", "bênçãos", "blessings", "wither shield");
        words("armor", "você fez", "you did");
        words("lapis_lazuli", "lapis");
        words("brown_terracotta", "umber");
        words("light_gray_terracotta", "tungsten");
        words("diamond_helmet", "vanguard");
        words("stone", "blocos por hora", "blocks per hour", "por batida", "per break");
        words("silverfish_spawn_egg", "scathas", "minhocas", "worms", "seguidas", "scathas seguidas", "scathas in a row", "pragas", "pests");
        words("bone_block", "escavações", "digs", "tusk");
        words("enchanted_book", "flash", "ultimate");
        words("packed_ice", "frio", "cold", "congela", "freezes", "frozen for");
        words("blaze_powder", "calor", "heat");
        words("shield", "escudo", "shield", "sem tomar dano", "invulnerable", "can't be hit");
        words("tripwire_hook", "chaves", "keys", "terminais", "terminals", "alavancas", "levers", "aparelho", "device");
        words("experience_bottle", "ganho", "gained", "tokens");
        words("player_head", "pessoas", "people");
        words("villager_spawn_egg", "visitantes", "visitors");
        words("composter", "composter");
        words("cod", "criaturas", "creatures", "por perto", "nearby");
        words("string", "iscas", "bait");
        words("coal", "combustível", "fuel");
        words("cookie", "biscoito", "cookie");
        words("cake", "bolos", "cakes");
        words("potion", "poção divina", "god potion", "healer");
        words("iron_chestplate", "tank");
        words("blaze_rod", "mage");
        words("bow", "archer");
        words("name_tag", "tipo", "type");
        words("armor_stand", "corpos", "corpses");
        words("diamond", "diamante", "diamond");
        words("iron_ingot", "ferro", "iron");
        words("redstone", "tps", "servidor travado", "server stopped");
        words("ender_pearl", "ping", "zealots", "desde o último olho", "since last eye");
        words("item_frame", "fps");
        words("prismarine_crystals", "mithril");
        words("amethyst_shard", "gemstone", "shards");
        words("ice", "glacite");
        words("bell", "dark auction");
        words("wheat", "concurso", "jacob");
        words("firework_star", "culto da estrela", "star cult");
        words("egg", "ovo", "hoppity", "coelhos", "new rabbits");
        words("oak_sapling", "forest");
        words("pointed_dripstone", "cavern", "montes", "mounds");
        words("snowball", "icy");
        words("soul_lantern", "haunted");
        words("bee_nest", "ninhos", "bee nests");
        words("wheat_seeds", "comida de ave", "bird food");
        words("cracked_stone_bricks", "paredes", "snoozle walls");
        words("emerald", "gemas", "podium");
        words("ender_eye", "gazers");
        words("oak_log", "toras", "logs", "árvores", "trees");
    }

    static Look of(String panel, Row row) {
        Catalog catalog = ItemDrawer.catalog();
        if (catalog != cachedWith || CACHE.size() > KEPT) {
            CACHE.clear();
            cachedWith = catalog;
        }
        String key = panel + '\n' + row.label();
        Look look = CACHE.get(key);
        if (look != null) return look;
        look = find(panel, row, catalog);
        // Quem ainda não apareceu no Tab pode aparecer depois
        if (!look.icon.is(Items.PLAYER_HEAD) || look.icon.has(DataComponents.PROFILE)) CACHE.put(key, look);
        return look;
    }

    private static Look find(String panel, Row row, Catalog catalog) {
        String name = COUNT.matcher(row.label().strip()).replaceAll("").strip();
        Critter critter = SafariList.named(name);
        if (critter != null && panel.startsWith("safari")) return new Look(Icons.get(CRITTERS.getOrDefault(critter.name(), "lead")), Math.max(rarity(critter.tier()), 0) == 0 ? Colors.WHITE : rarity(critter.tier()), true);
        String id = PEOPLE.contains(panel) || name.isEmpty() ? null : ItemDrawer.id(name);
        if (id != null) return new Look(ItemDrawer.of(id), rarity(catalog.get(id).tier()), true);
        String low = name.toLowerCase(Locale.ROOT);
        for (var w : WORDS.entrySet()) if (starts(low, w.getKey())) return new Look(Icons.get(w.getValue()), -1, true);
        return PEOPLE.contains(panel) ? new Look(face(name), -1, true) : new Look(Icons.get(PanelGroup.icon(panel)), -1, false);
    }

    /** A palavra inteira: "dia" não é o começo de "diamante". */
    private static boolean starts(String text, String word) {
        return text.startsWith(word) && (text.length() == word.length() || word.endsWith(" ") || !Character.isLetter(text.charAt(word.length())));
    }

    /** A cabeça de quem está no Tab; quem não está fica com a cabeça comum. */
    private static ItemStack face(String player) {
        var net = Minecraft.getInstance().getConnection();
        var info = net == null ? null : net.getPlayerInfo(player);
        ItemStack head = new ItemStack(Items.PLAYER_HEAD);
        if (info != null) head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(info.getProfile()));
        return head;
    }

    private static int rarity(String tier) {
        return tier == null ? -1 : switch (tier) {
            case "UNCOMMON" -> Colors.soft(0x55FF55);
            case "RARE" -> Colors.soft(0x5555FF);
            case "EPIC" -> Colors.soft(0xAA00AA);
            case "LEGENDARY" -> Colors.soft(0xFFAA00);
            case "MYTHIC" -> Colors.soft(0xFF55FF);
            case "SUPREME", "DIVINE" -> Colors.soft(0x55FFFF);
            case "SPECIAL", "VERY_SPECIAL", "ULTIMATE" -> Colors.soft(0xFF5555);
            default -> -1;
        };
    }

    /** O valor desta linha é dinheiro. */
    static boolean money(String panel, Row row) {
        return GAIN.matcher(row.label()).matches() || MONEY.contains(panel) && COINS.matcher(row.value()).matches() && row.value().matches(".*[kMB]");
    }
}
