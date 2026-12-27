package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** O texto de cada página do visualizador de perfil, separado do desenho. As páginas são as do visualizador do NEU antigo. */
public final class PlayerPages {
    public enum Page {
        BASIC("Geral", "Overview"), WEALTH("Patrimônio", "Net worth"), IMPROVE("O que melhorar", "What to improve"), COMPARE("Comparar", "Compare"), DUNGEON("Dungeon", "Dungeons"), INVENTORY("Inventários", "Inventories"), PETS("Pets", "Pets"),
        COLLECTIONS("Coleções", "Collections"), MINING("Mineração", "Mining"), FORAGING("Floresta", "Foraging"), GARDEN("Fazenda", "Garden"), MUSEUM("Museu", "Museum"),
        TROPHY("Pesca", "Fishing"), BESTIARY("Bestiário", "Bestiary"), CRIMSON("Crimson Isle", "Crimson Isle"), RIFT("Rift", "Rift"),
        SACKS("Sacos", "Sacks"), CHOCOLATE("Chocolate", "Chocolate"), EXTRA("Extra", "Extra");

        private final String portuguese;
        private final String english;

        Page(String portuguese, String english) {
            this.portuguese = portuguese;
            this.english = english;
        }

        public String label() { return t(portuguese, english); }
    }

    /**
     * @param part quanto da barra está cheia, ou negativo quando a linha não tem barra
     * @param command o que o clique na linha manda ao jogo, sem a barra; vazio quando a linha não tem clique
     */
    public record Line(String label, String value, float part, int color, List<String> tip, String command) {
        Line(String label, String value, float part, int color, List<String> tip) { this(label, value, part, color, tip, ""); }
        Line(String label, String value) { this(label, value, -1, WHITE, List.of()); }
        Line(String label, String value, int color) { this(label, value, -1, color, List.of()); }
    }

    /** Um grupo de linhas com título. */
    public record Block(String title, List<Line> lines) { }

    public static final int WHITE = 0xFFFFFF;
    public static final int GOLD = 0xFFD58A;
    public static final int GREEN = 0x9BE8BF;
    public static final int RED = 0xFF8A8A;
    private static final int GREY = 0x9A9A9A;
    static final List<String> SKILLS = List.of("farming", "mining", "combat", "foraging", "fishing", "enchanting", "alchemy", "taming",
            "carpentry", "hunting", "runecrafting", "social");
    static final Map<String, String> SLAYERS = ordered("zombie", "Revenant", "spider", "Tarantula", "wolf", "Sven", "enderman", "Voidgloom",
            "blaze", "Inferno", "vampire", "Riftstalker");
    private static final Map<String, String> DOJO = ordered("mob_kb", "Force", "wall_jump", "Stamina", "archer", "Mastery", "sword_swap", "Discipline",
            "snake", "Swiftness", "lock_head", "Control", "fireball", "Tenacity");
    private static final Map<String, String> KUUDRA = ordered("none", "Basic", "hot", "Hot", "burning", "Burning", "fiery", "Fiery", "infernal", "Infernal");
    private static final Map<String, List<String>> COLLECTIONS = new LinkedHashMap<>();
    private static final Map<String, Integer> TIERS = new LinkedHashMap<>();
    private static final List<String> ORDER = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    static {
        COLLECTIONS.put("Farming", List.of("WHEAT", "CARROT_ITEM", "POTATO_ITEM", "PUMPKIN", "MELON", "SUGAR_CANE", "CACTUS", "INK_SACK:3", "NETHER_STALK",
                "MUSHROOM_COLLECTION", "DOUBLE_PLANT", "MOONFLOWER", "WILD_ROSE", "SEEDS", "FEATHER", "LEATHER", "PORK", "RAW_CHICKEN", "MUTTON", "RABBIT"));
        COLLECTIONS.put("Mining", List.of("COBBLESTONE", "COAL", "IRON_INGOT", "GOLD_INGOT", "DIAMOND", "EMERALD", "REDSTONE", "INK_SACK:4", "QUARTZ",
                "OBSIDIAN", "MITHRIL_ORE", "GEMSTONE_COLLECTION", "HARD_STONE", "TUNGSTEN", "UMBER", "GLACITE", "SULPHUR_ORE", "MYCEL", "SAND:1",
                "GLOWSTONE_DUST", "NETHERRACK", "ENDER_STONE", "GRAVEL", "ICE", "SAND"));
        COLLECTIONS.put("Combat", List.of("ROTTEN_FLESH", "BONE", "STRING", "SPIDER_EYE", "SULPHUR", "ENDER_PEARL", "GHAST_TEAR", "SLIME_BALL", "BLAZE_ROD",
                "MAGMA_CREAM", "CHILI_PEPPER"));
        COLLECTIONS.put("Foraging", List.of("LOG", "LOG:1", "LOG:2", "LOG_2:1", "LOG_2", "LOG:3", "FIG_LOG", "MANGROVE_LOG", "TENDER_WOOD", "VINESAP",
                "LUSHLILAC", "SEA_LUMIES"));
        COLLECTIONS.put("Fishing", List.of("RAW_FISH", "RAW_FISH:1", "RAW_FISH:2", "RAW_FISH:3", "PRISMARINE_SHARD", "PRISMARINE_CRYSTALS", "CLAY_BALL",
                "WATER_LILY", "INK_SACK", "SPONGE", "MAGMA_FISH"));
        COLLECTIONS.put("Rift", List.of("AGARICUS_CAP", "CADUCOUS_STEM", "HALF_EATEN_CARROT", "HEMOVIBE", "METAL_HEART", "WILTED_BERBERIS", "TIMITE"));
        TIERS.put("bronze", 0xE0A878);
        TIERS.put("silver", 0xD6DCE2);
        TIERS.put("gold", GOLD);
        TIERS.put("diamond", 0x8FE3F2);
    }

    private PlayerPages() { }

    /** @param prices nulo enquanto não chegam; @param catalog a lista de itens do jogo, ou nulo */
    public static List<Block> of(Page page, Tree m, Prices prices, Catalog catalog) {
        List<Block> all = switch (page) {
            case BASIC -> basic(m, prices);
            case WEALTH -> wealth(m, prices);
            case IMPROVE -> Improve.of(m, prices, catalog);
            case MUSEUM -> museum(m, prices, catalog);
            case DUNGEON -> dungeon(m);
            case COLLECTIONS -> collections(m);
            case MINING -> mining(m);
            case FORAGING -> foraging(m);
            case GARDEN -> garden(m);
            case TROPHY -> fishing(m);
            case BESTIARY -> bestiary(m);
            case CRIMSON -> crimson(m);
            case RIFT -> rift(m);
            case SACKS -> sacks(m);
            case CHOCOLATE -> chocolate(m);
            case EXTRA -> extra(m);
            case PETS -> pets(m);
            case INVENTORY, COMPARE -> List.of(); // têm tela própria
        };
        return all.stream().filter(b -> !b.lines.isEmpty()).toList();
    }

    public static double weight(Tree m) {
        double sum = 0;
        for (Map.Entry<String, Tree> e : m.children("stats.skills.levels").entrySet()) {
            Tree s = e.getValue();
            sum += Weight.skill(e.getKey(), s.number("level") + part(s) % 1, s.number("xp"));
        }
        for (String boss : SLAYERS.keySet()) sum += Weight.slayer(boss, m.number("stats.slayer.bosses." + boss + ".xp"));
        sum += Weight.catacombs(m.number("stats.dungeons.catacombsLevel") + share(m.number("stats.dungeons.catacombsProgress")),
                m.number("stats.dungeons.catacombsExperience"));
        for (Tree c : m.children("stats.dungeons.classLevels").values()) sum += Weight.playedClass(c.number("level") + part(c) % 1, c.number("xp"));
        return sum;
    }

    private static List<Block> basic(Tree m, Prices prices) {
        List<Line> about = new ArrayList<>();
        double level = m.number("skyblockXp") / 100;
        about.add(new Line(t("Nível do SkyBlock", "SkyBlock level"), String.valueOf((int) level), (float) (level % 1), WHITE, List.of(count(m.number("skyblockXp")) + " XP")));
        Wealth worth = Wealth.of(m, prices);
        if (worth != null) about.add(new Line(t("Patrimônio", "Net worth"), count(worth.all()), -1, GOLD, about(m, worth, prices)));
        about.add(new Line(t("Bolsa", "Purse"), count(m.number("purse"))));
        about.add(new Line(t("Banco", "Bank"), count(m.number("bankBalance"))));
        add(about, t("Banco pessoal", "Personal bank"), m.number("personalBank"));
        about.add(new Line(t("Peso Senither", "Senither weight"), count(weight(m))));
        add(about, "Accessory Power", m.number("stats.accessories.highestMagicalPower"));
        String power = m.text("stats.accessories.selectedPower");
        if (!power.isEmpty()) about.add(new Line(t("Poder escolhido", "Selected power"), ItemNames.of(power)));
        for (Tree p : m.list("pets")) if (p.yes("active")) about.add(new Line(t("Pet em uso", "Active pet"), pet(p), Rarity.soft(p.text("tier"))));
        about.add(new Line("Booster Cookie", m.yes("cookieBuffActive") ? t("ativo", "active") : t("sem", "none"), m.yes("cookieBuffActive") ? GREEN : GREY));

        List<Line> skills = new ArrayList<>();
        for (String name : SKILLS) {
            Tree s = m.at("stats.skills.levels." + name);
            if (s.exists()) skills.add(level(ItemNames.of(name), s));
        }
        double average = m.number("stats.skills.average");
        List<Line> slayers = new ArrayList<>();
        SLAYERS.forEach((id, name) -> {
            Tree s = m.at("stats.slayer.bosses." + id);
            if (!s.exists()) return;
            List<String> tip = new ArrayList<>(List.of(count(s.number("xp")) + " XP"));
            new TreeMap<>(s.children("bossKills")).forEach((tier, kills) -> tip.add("Tier " + tier + ": " + count(kills.number())));
            slayers.add(new Line(name, s.text("level"), top(s) ? 1 : (float) Math.min(1, s.number("xp") / Math.max(1, s.number("xpForNext"))), top(s) ? GOLD : WHITE, tip));
        });
        return List.of(new Block(t("Resumo", "Summary"), about),
                new Block("Skills" + (average > 0 ? t("  média ", "  average ") + tenth(average) : ""), skills),
                new Block("Slayers" + (m.number("stats.slayer.totalXp") > 0 ? "  " + count(m.number("stats.slayer.totalXp")) + " XP" : ""), slayers));
    }

    private static List<String> about(Tree m, Wealth w, Prices prices) {
        List<String> tip = new ArrayList<>(List.of(t("O que custaria comprar tudo de novo", "What buying it all again would cost"), t("Fora do cofre e da bolsa: ", "Not counting coins: ") + count(w.items()),
                t("Só o que dá para vender: ", "Only what can be sold: ") + count(w.all() - w.bound())));
        double cookie = prices.buy("BOOSTER_COOKIE");
        if (cookie > 0) tip.add(t("São ", "That is ") + count(w.all() / cookie) + " Booster Cookies");
        if (!m.yes("api.inventories")) tip.add(t("Os inventários estão fechados: o valor real é maior", "Inventories are hidden: the real value is higher"));
        return tip;
    }

    private static List<Block> wealth(Tree m, Prices prices) {
        Wealth w = Wealth.of(m, prices);
        if (w == null) return List.of();
        List<Line> places = new ArrayList<>();
        places.add(new Line("Total", count(w.all()), -1, GOLD, about(m, w, prices)));
        add(places, t("Bolsa e banco", "Purse and bank"), w.coins());
        if (w.looks() > 0) places.add(new Line(t("Skins e cosméticos", "Skins and cosmetics"), count(w.looks()), -1, WHITE,
                List.of(t("O que pedem por eles no leilão. Fora do total.", "What auctions ask for them. Not in the total."))));
        w.places().forEach((place, n) -> places.add(new Line(PlayerBag.title(place), count(n), (float) (n / Math.max(1, w.items())), WHITE, List.of())));
        List<Line> best = new ArrayList<>();
        for (Wealth.Thing t : w.things().subList(0, Math.min(60, w.things().size()))) {
            List<String> tip = new ArrayList<>(List.of(PlayerBag.title(t.place())));
            if (t.bound()) tip.add(t("Preso ao jogador", "Bound to the player"));
            if (t.parts().size() > 1) t.parts().stream().sorted((a, b) -> Double.compare(b.coins(), a.coins())).limit(8)
                    .forEach(p -> tip.add(piece(p.key()) + ": " + count(p.coins())));
            best.add(new Line(t.name(), count(t.coins()), -1, t.tier().isEmpty() ? WHITE : Rarity.soft(t.tier()), tip));
        }
        int half = (best.size() + 1) / 2;
        return List.of(new Block(t("Onde está", "Where it is"), places), new Block(t("O que mais vale", "Most valuable"), best.subList(0, half)), new Block(" ", best.subList(half, best.size())));
    }

    private static String piece(String key) {
        if (key.equals(Estimate.COIN)) return t("Moedas das estrelas", "Coins for the stars");
        return key.startsWith("ESSENCE_") ? ItemNames.of(key.substring(8)) + " Essence" : ItemNames.of(key.replaceFirst("^PET-", ""));
    }

    private static List<Block> museum(Tree m, Prices prices, Catalog catalog) {
        Tree d = m.at("museum");
        if (!d.at("max").exists()) return List.of();
        List<Line> general = new ArrayList<>();
        general.add(new Line(t("Doados", "Donated"), d.text("done") + "/" + d.text("max"), (float) (d.number("done") / Math.max(1, d.number("max"))), WHITE, List.of()));
        add(general, t("Valor", "Value"), d.number("value"));
        for (Tree w : d.list("wings")) {
            boolean full = w.number("done") >= w.number("max");
            general.add(new Line(ItemNames.of(w.text("name")), Math.min(w.whole("done"), w.whole("max")) + "/" + w.text("max"), (float) (w.number("done") / Math.max(1, w.number("max"))),
                    full ? GOLD : WHITE, List.of()));
        }
        List<Line> cheap = prices == null ? List.of() : Improve.donations(m, prices, catalog, 50);
        int half = (cheap.size() + 1) / 2;
        return List.of(new Block(t("Museu", "Museum"), general), new Block(t("O que falta, do mais barato", "Missing, cheapest first"), cheap.subList(0, half)),
                new Block(" ", cheap.subList(half, cheap.size())));
    }

    /** Os do perfil ou, quando o Hypixel não separa, os da conta inteira. */
    static double secrets(Tree m) {
        double own = m.number("stats.dungeons.secretsFound");
        return own > 0 ? own : m.number("accountSecrets");
    }

    private static List<Block> dungeon(Tree m) {
        Tree d = m.at("stats.dungeons");
        List<Line> general = new ArrayList<>();
        if (d.exists()) {
            general.add(new Line("Catacombs", d.text("catacombsLevel"), (float) share(d.number("catacombsProgress")), d.number("catacombsLevel") >= 50 ? GOLD : WHITE,
                    List.of(count(d.number("catacombsExperience")) + " XP")));
            general.add(new Line(t("Média das classes", "Class average"), tenth(d.number("classAverage"))));
            double runs = 0;
            for (String kind : new String[] {"floors", "masterFloors"}) for (Tree f : d.children(kind).values()) runs += f.number("completions");
            double secrets = secrets(m);
            general.add(new Line("Secrets", count(secrets)));
            if (runs > 0) {
                general.add(new Line(t("Secrets por run", "Secrets per run"), tenth(secrets / runs)));
                general.add(new Line(t("Runs completas", "Completed runs"), count(runs)));
            }
        }
        List<Line> classes = new ArrayList<>();
        d.children("classLevels").forEach((name, c) -> {
            Line l = level(ItemNames.of(name), c);
            classes.add(name.equalsIgnoreCase(d.text("selectedClass")) ? new Line(l.label + t(" (em uso)", " (selected)"), l.value, l.part, l.color, l.tip) : l);
        });
        List<Line> bosses = new ArrayList<>();
        m.children("collectionSummary.bosses").forEach((id, b) -> bosses.add(new Line(b.text("name").isEmpty() ? ItemNames.of(id) : b.text("name"), count(b.number("amount")),
                b.number("nextThreshold") > 0 ? (float) Math.min(1, b.number("amount") / b.number("nextThreshold")) : 1,
                b.number("currentTier") >= b.number("maxTier") ? GOLD : WHITE, List.of("Tier " + b.text("currentTier") + "/" + b.text("maxTier")))));
        return List.of(new Block("Catacombs", general), new Block(t("Classes", "Classes"), classes), new Block(t("Andares", "Floors"), floors(d, "floors", "F")),
                new Block("Master Mode", floors(d, "masterFloors", "M")), new Block(t("Coleção dos bosses", "Boss collections"), bosses));
    }

    private static List<Line> floors(Tree d, String kind, String letter) {
        Map<Integer, Line> all = new TreeMap<>();
        d.children(kind).forEach((key, f) -> {
            String number = key.replaceAll("\\D", "");
            if (number.isEmpty() || f.number("completions") <= 0) return;
            List<String> tip = new ArrayList<>();
            time(tip, t("Mais rápida: ", "Fastest: "), f.number("fastestTime"));
            time(tip, "S: ", f.number("fastestTimeS"));
            if (f.number("bestScore") > 0) tip.add(t("Melhor nota: ", "Best score: ") + f.whole("bestScore"));
            if (f.number("mobsKilled") > 0) tip.add(t("Mobs mortos: ", "Mobs killed: ") + count(f.number("mobsKilled")));
            double best = f.number("fastestTimeSPlus");
            int floor = Digits.whole(number);
            all.put(floor, new Line(floor == 0 ? "Entrance" : letter + floor, count(f.number("completions")) + (best > 0 ? "   S+ " + clock(best) : ""), -1,
                    best > 0 ? GOLD : WHITE, tip));
        });
        return new ArrayList<>(all.values());
    }

    private static List<Block> collections(Tree m) {
        List<Block> all = new ArrayList<>();
        Tree amounts = m.at("collections");
        Tree tiers = m.at("collectionTiers");
        COLLECTIONS.forEach((group, ids) -> {
            List<Line> lines = new ArrayList<>();
            for (String id : ids) {
                double n = amounts.number(id);
                if (n <= 0) continue;
                String tier = tiers.text(id);
                lines.add(new Line(ItemNames.item(id), count(n), -1, WHITE, tier.isEmpty() ? List.of() : List.of("Tier " + tier)));
            }
            all.add(new Block(group, lines));
        });
        Tree minions = m.at("minionSummary");
        List<Line> own = new ArrayList<>();
        if (minions.exists()) {
            double wanted = minions.number("nextSlotAtUniqueTiers");
            own.add(new Line(t("Espaços", "Slots"), minions.text("currentSlots"), wanted > 0 ? (float) (minions.number("uniqueTiersCrafted") / wanted) : 1, WHITE,
                    List.of(t("Faltam ", "Missing ") + minions.text("uniqueTiersToNextSlot") + t(" para o próximo espaço", " for the next slot"))));
            own.add(new Line(t("Níveis únicos feitos", "Unique tiers crafted"), count(minions.number("uniqueTiersCrafted"))));
            own.add(new Line(t("Tipos no máximo", "Maxed types"), minions.text("maxedMinionTypes") + "/" + minions.text("uniqueMinionTypes")));
        }
        all.addFirst(new Block("Minions", own));
        return all;
    }

    private static List<Block> mining(Tree m) {
        Tree d = m.at("stats.mining");
        List<Line> hotm = new ArrayList<>();
        if (d.exists()) {
            hotm.add(new Line("Heart of the Mountain", d.text("hotmLevel"), d.number("hotmLevel") >= 10 ? 1 : (float) share(d.number("hotmProgress")),
                    d.number("hotmLevel") >= 10 ? GOLD : WHITE, List.of(count(d.number("experience")) + " XP")));
            add(hotm, "Peak of the Mountain", d.number("peakOfTheMountainLevel"));
            add(hotm, "Nucleus", d.number("crystalNucleusRuns"));
            add(hotm, t("Marco de comissões", "Commission milestone"), d.number("commissionMilestone"));
            String ability = d.text("selectedPickaxeAbility");
            if (!ability.isEmpty()) hotm.add(new Line(t("Habilidade", "Ability"), ItemNames.of(ability)));
        }
        List<Line> powder = new ArrayList<>();
        for (String kind : new String[] {"mithril", "gemstone", "glacite"}) {
            Tree p = d.at("powder." + kind);
            if (p.number("total") > 0) powder.add(new Line(ItemNames.of(kind), count(p.number("total")), (float) (p.number("spent") / p.number("total")), WHITE,
                    List.of(t("Livre: ", "Available: ") + count(p.number("available")), t("Gasto: ", "Spent: ") + count(p.number("spent")))));
        }
        List<Line> crystals = new ArrayList<>();
        d.children("crystals").forEach((name, c) -> {
            boolean found = c.text("state").equals("FOUND") || c.text("state").equals("PLACED");
            String placed = c.number("totalPlaced") > 0 ? count(c.number("totalPlaced")) + "x  " : "";
            crystals.add(new Line(ItemNames.of(name.replace("_crystal", "")), placed + (found ? t("tem", "found") : t("falta", "missing")), found ? GREEN : GREY));
        });
        List<Line> forge = new ArrayList<>();
        for (Tree f : d.list("forgeProcesses")) forge.add(new Line(t("Espaço ", "Slot ") + f.text("slot"), ItemNames.item(f.text("id"))));
        List<Line> tunnels = new ArrayList<>();
        Tree g = d.at("glacite");
        add(tunnels, t("Minas visitadas", "Mineshafts entered"), g.number("mineshaftsEntered"));
        add(tunnels, t("Fósseis doados", "Fossils donated"), g.number("fossilsDonatedCount"));
        add(tunnels, t("Pó de fóssil", "Fossil dust"), g.number("fossilDust"));
        g.children("corpsesLooted").forEach((kind, n) -> tunnels.add(new Line(t("Corpos ", "Corpses ") + ItemNames.of(kind), count(n.number()))));
        return List.of(new Block("HOTM", hotm), new Block("Powder", powder), new Block(t("Cristais", "Crystals"), crystals), new Block(t("Forja", "Forge"), forge),
                new Block("Glacite Tunnels", tunnels), new Block("Perks", perks(d)));
    }

    private static List<Line> perks(Tree d) {
        List<Line> all = new ArrayList<>();
        d.children("nodes").forEach((id, n) -> {
            if (n.number() <= 0) return;
            boolean off = d.at("nodeToggles." + id).exists() && !d.yes("nodeToggles." + id);
            all.add(new Line(ItemNames.of(id), off ? n.text() + t(" desligado", " off") : n.text(), off ? GREY : WHITE));
        });
        all.sort(Comparator.comparing(Line::label));
        return all;
    }

    private static List<Block> foraging(Tree m) {
        Tree d = m.at("stats.foraging");
        List<Line> hotf = new ArrayList<>();
        if (d.exists()) {
            hotf.add(new Line("Heart of the Forest", d.text("hotfLevel"), (float) share(d.number("hotfProgress")), WHITE, List.of(count(d.number("hotfExperience")) + " XP")));
            add(hotf, "Center of the Forest", d.number("centerOfTheForestLevel"));
            d.children("whispers").forEach((kind, n) -> hotf.add(new Line(ItemNames.of(kind) + " Whispers", count(n.number("available")), -1, WHITE,
                    List.of("Total: " + count(n.number("total"))))));
        }
        List<Line> gifts = new ArrayList<>();
        d.children("treeGifts").forEach((tree, g) -> gifts.add(new Line(ItemNames.of(tree), count(g.number("totalGifts")), -1, WHITE,
                List.of(t("Marco ", "Milestone ") + g.text("milestoneTier")))));
        List<Line> best = new ArrayList<>();
        d.children("personalBests").forEach((tree, n) -> best.add(new Line(ItemNames.of(tree), count(n.number()))));
        List<Line> shards = new ArrayList<>();
        m.children("memberData.attributes").entrySet().stream().sorted((a, b) -> Double.compare(b.getValue().number(), a.getValue().number()))
                .forEach(e -> shards.add(new Line(ItemNames.of(e.getKey()), count(e.getValue().number()))));
        return List.of(new Block("HOTF", hotf), new Block(t("Presentes das árvores", "Tree gifts"), gifts), new Block(t("Recordes", "Personal bests"), best),
                new Block("Perks", perks(d)), new Block(t("Atributos", "Attributes"), shards));
    }

    private static List<Block> garden(Tree m) {
        Tree g = m.at("garden");
        List<Line> general = new ArrayList<>();
        if (g.exists()) {
            general.add(new Line("Garden", g.text("gardenLevel"), (float) share(g.number("gardenProgress")), g.number("gardenLevel") >= 15 ? GOLD : WHITE,
                    List.of(count(g.number("experience")) + " XP")));
            general.add(new Line(t("Visitantes atendidos", "Visitors served"), count(g.number("completedVisitors"))));
            general.add(new Line(t("Visitantes diferentes", "Unique visitors"), count(g.number("uniqueVisitors"))));
            general.add(new Line("Plots", g.list("plots").size() + "/24"));
        }
        add(general, "Brass", m.number("memberData.garden.copper"));
        List<Line> crops = new ArrayList<>();
        g.children("cropMilestoneLevels").forEach((crop, n) -> crops.add(new Line(ItemNames.of(spaced(crop)), n.text(), -1, WHITE,
                List.of(t("Melhoria ", "Upgrade ") + g.text("cropUpgrades." + crop), t("Colhido: ", "Harvested: ") + count(g.number("crops." + crop))))));
        List<Line> composter = new ArrayList<>();
        g.children("composter.upgrades").forEach((name, n) -> composter.add(new Line(ItemNames.of(name), n.text() + "/25", (float) n.number() / 25, WHITE, List.of())));
        List<Line> medals = new ArrayList<>();
        for (String kind : new String[] {"diamond", "platinum", "gold", "silver", "bronze"}) add(medals, ItemNames.of(kind), m.number("jacob.earnedMedals." + kind));
        add(medals, t("Participações", "Contests"), m.number("jacob.participations"));
        List<Line> pests = new ArrayList<>();
        m.children("pests").forEach((name, n) -> add(pests, ItemNames.of(spaced(name)), n.number()));
        return List.of(new Block("Garden", general), new Block(t("Marcos das plantações", "Crop milestones"), crops), new Block(t("Composteira", "Composter"), composter),
                new Block(t("Medalhas do Jacob", "Jacob medals"), medals), new Block("Pests", pests));
    }

    private static List<Block> fishing(Tree m) {
        Tree d = m.at("stats.fishing");
        List<Line> general = new ArrayList<>();
        String rank = d.text("trophyRank");
        if (!rank.isEmpty()) general.add(new Line("Trophy Fisher", ItemNames.of(rank), TIERS.getOrDefault(rank.toLowerCase(Locale.ROOT).split("[_ ]")[0], WHITE)));
        add(general, t("Trophy fish pegos", "Trophy fish caught"), d.number("totalTrophyFishCaught"));
        add(general, t("Itens pescados", "Items fished"), d.number("itemsFished"));
        add(general, t("Tesouros", "Treasures"), d.number("treasuresCaught"));
        add(general, t("Tesouros grandes", "Large treasures"), d.number("largeTreasuresCaught"));
        add(general, t("Criaturas do mar", "Sea creatures"), d.number("seaCreatureKills"));
        add(general, t("Criaturas da lava", "Lava creatures"), d.number("lavaSeaCreatureKills"));
        add(general, "Lord Jawbus", m.number("stats.bestiary.families.lord_jawbus.kills"));
        add(general, "Thunder", m.number("stats.bestiary.families.thunder.kills"));
        Map<String, Map<String, Double>> fish = new TreeMap<>();
        List<Line> tiers = new ArrayList<>();
        for (String source : new String[] {"trophyFishCounts", "trophyFishTierCounts"}) {
            d.children(source).forEach((key, n) -> {
                String low = key.toLowerCase(Locale.ROOT);
                int cut = low.lastIndexOf('_');
                String end = low.substring(cut + 1);
                if (cut < 0 && TIERS.containsKey(low)) tiers.add(new Line(ItemNames.of(low), count(n.number()), TIERS.get(low)));
                else if (TIERS.containsKey(end)) fish.computeIfAbsent(low.substring(0, cut), k -> new LinkedHashMap<>()).put(end, n.number());
                else if (n.number() > 0) fish.computeIfAbsent(low, k -> new LinkedHashMap<>()).put("", n.number());
            });
        }
        List<Line> list = new ArrayList<>();
        fish.forEach((name, own) -> {
            int color = WHITE;
            List<String> tip = new ArrayList<>();
            double sum = 0;
            for (Map.Entry<String, Integer> tier : TIERS.entrySet()) {
                double n = own.getOrDefault(tier.getKey(), 0.0);
                sum += n;
                if (n > 0) color = tier.getValue();
                if (own.size() > 1 || !own.containsKey("")) tip.add(ItemNames.of(tier.getKey()) + ": " + count(n));
            }
            list.add(new Line(ItemNames.of(name), count(own.getOrDefault("", sum)), -1, color, tip));
        });
        return List.of(new Block(t("Pesca", "Fishing"), general), new Block(t("Por raridade", "By tier"), tiers), new Block("Trophy Fish", list));
    }

    private static List<Block> bestiary(Tree m) {
        Tree d = m.at("stats.bestiary");
        List<Line> general = new ArrayList<>();
        if (d.exists()) {
            general.add(new Line(t("Marco", "Milestone"), tenth(d.number("milestone"))));
            general.add(new Line(t("Níveis", "Tiers"), d.text("tiers") + "/" + d.text("maxTiers"), (float) (d.number("tiers") / Math.max(1, d.number("maxTiers"))), WHITE, List.of()));
            general.add(new Line(t("Famílias completas", "Families maxed"), d.text("familiesMaxed") + "/" + d.text("familyCount")));
            general.add(new Line(t("Abates", "Kills"), count(d.number("totalKills"))));
            general.add(new Line(t("Mortes", "Deaths"), count(d.number("totalDeaths"))));
        }
        List<Line> groups = new ArrayList<>();
        d.children("categories").forEach((name, c) -> groups.add(new Line(ItemNames.of(name), c.text("familiesMaxed") + "/" + c.text("familyCount"),
                (float) (c.number("tiers") / Math.max(1, c.number("maxTiers"))), c.number("tiers") >= c.number("maxTiers") ? GOLD : WHITE, List.of())));
        List<Line> near = new ArrayList<>();
        List<Line> most = new ArrayList<>();
        d.children("families").entrySet().stream().filter(e -> e.getValue().number("kills") > 0)
                .sorted((a, b) -> Double.compare(b.getValue().number("kills"), a.getValue().number("kills"))).forEach(e -> {
                    Tree f = e.getValue();
                    boolean full = f.number("tier") >= f.number("maxTier");
                    float part = full ? 1 : (float) Math.min(1, f.number("kills") / Math.max(1, f.number("nextTierKills")));
                    Line line = new Line(ItemNames.of(e.getKey()), count(f.number("kills")), part, full ? GOLD : WHITE,
                            List.of(t("Nível ", "Tier ") + f.text("tier") + "/" + f.text("maxTier"), t("Mortes: ", "Deaths: ") + count(f.number("deaths"))));
                    if (most.size() < 60) most.add(line);
                    if (!full && part >= 0.75F) near.add(line);
                });
        near.sort((a, b) -> Float.compare(b.part, a.part));
        return List.of(new Block(t("Bestiário", "Bestiary"), general), new Block(t("Lugares", "Places"), groups),
                new Block(t("Quase no próximo nível", "Close to the next tier"), near.subList(0, Math.min(20, near.size()))), new Block(t("Mais abatidos", "Most killed"), most));
    }

    private static List<Block> crimson(Tree m) {
        Tree d = m.at("stats.crimsonIsle");
        List<Line> faction = new ArrayList<>();
        String chosen = d.text("selectedFaction");
        if (!chosen.isEmpty()) faction.add(new Line(t("Facção", "Faction"), ItemNames.of(chosen), chosen.toLowerCase(Locale.ROOT).startsWith("mage") ? 0xC58BE8 : RED));
        if (d.exists()) {
            faction.add(reputation(t("Magos", "Mages"), d.number("magesReputation")));
            faction.add(reputation(t("Bárbaros", "Barbarians"), d.number("barbariansReputation")));
        }
        List<Line> kuudra = new ArrayList<>();
        KUUDRA.forEach((id, name) -> {
            double runs = d.number("kuudraCompletions." + id);
            double wave = d.number("kuudraHighestWaves." + id);
            if (runs > 0 || wave > 0) kuudra.add(new Line(name, count(runs), -1, WHITE, wave > 0 ? List.of(t("Maior onda: ", "Highest wave: ") + (int) wave) : List.of()));
        });
        add(kuudra, "Total", d.number("totalKuudraRuns"));
        List<Line> dojo = new ArrayList<>();
        d.children("dojoTests").forEach((id, test) -> dojo.add(new Line("Test of " + DOJO.getOrDefault(id, ItemNames.of(id)),
                count(test.number("points")) + (test.text("rank").isEmpty() ? "" : "  " + test.text("rank")), (float) Math.clamp(test.number("points") / 1000, 0, 1),
                test.number("points") >= 1000 ? GOLD : WHITE, List.of())));
        add(dojo, t("Pontos", "Points"), d.number("dojoPointsTotal"));
        return List.of(new Block(t("Reputação", "Reputation"), faction), new Block("Kuudra", kuudra), new Block("Dojo", dojo));
    }

    private static Line reputation(String side, double n) {
        String title = n >= 12000 ? "Hero" : n >= 6000 ? "Honored" : n >= 3000 ? "Trusted" : n >= 1000 ? "Friendly" : n > -1000 ? "Neutral" : n > -3000 ? "Unfriendly" : "Hostile";
        return new Line(side, count(n) + "  " + title, (float) Math.clamp(n / 12000, 0, 1), n >= 12000 ? GOLD : WHITE, List.of());
    }

    private static List<Block> rift(Tree m) {
        Tree d = m.at("stats.rift");
        List<Line> general = new ArrayList<>();
        if (d.exists()) {
            general.add(new Line("Motes", count(d.number("motesPurse")), 0xF5B3EC));
            general.add(new Line("Lifetime Motes", count(d.number("lifetimeMotesEarned"))));
            double souls = d.number("enigmaSoulsTotal") > 0 ? d.number("enigmaSoulsTotal") : 52;
            general.add(new Line("Enigma Souls", d.whole("enigmaSoulsFound") + "/" + (int) souls, (float) (d.number("enigmaSoulsFound") / souls), WHITE, List.of()));
            general.add(new Line("Grubber Burger", d.whole("grubberStacks") + "/5", (float) d.number("grubberStacks") / 5, WHITE, List.of()));
            general.add(new Line("Montezuma", d.list("foundCats").size() + "/9", d.list("foundCats").size() / 9F, WHITE, List.of()));
            add(general, t("Visitas", "Visits"), d.number("visits"));
        }
        List<Line> charms = new ArrayList<>();
        for (Tree c : d.list("securedTrophies")) charms.add(new Line(ItemNames.of(c.text("type")), date(c.number("timestamp")), GREEN));
        List<Line> eyes = new ArrayList<>();
        for (Tree e : d.list("unlockedEyes")) eyes.add(new Line(ItemNames.of(e.text()), t("aberto", "unlocked"), GREEN));
        return List.of(new Block("Rift", general), new Block("Timecharms " + charms.size() + "/8", charms), new Block(t("Olhos", "Eyes"), eyes));
    }

    private static List<Block> sacks(Tree m) {
        List<Line> all = new ArrayList<>();
        m.children("sacks").entrySet().stream().filter(e -> e.getValue().number() > 0).sorted((a, b) -> Double.compare(b.getValue().number(), a.getValue().number()))
                .forEach(e -> all.add(new Line(ItemNames.item(e.getKey()), count(e.getValue().number()))));
        return inThree(t("Sacos", "Sacks"), all);
    }

    /** Uma lista comprida em três pedaços, para encher a largura da tela em vez de descer sem fim. */
    private static List<Block> inThree(String title, List<Line> all) {
        List<Block> parts = new ArrayList<>();
        int step = Math.max(1, (all.size() + 2) / 3);
        for (int i = 0; i < all.size(); i += step) parts.add(new Block(i == 0 ? title : " ", all.subList(i, Math.min(all.size(), i + step))));
        return parts;
    }

    private static List<Block> pets(Tree m) {
        List<Tree> all = new ArrayList<>(m.list("pets"));
        all.sort(Comparator.comparing((Tree p) -> !p.yes("active")).thenComparing(p -> -ORDER.indexOf(p.text("tier"))).thenComparing(p -> -p.number("level"))
                .thenComparing(p -> p.text("type")));
        List<Line> lines = new ArrayList<>();
        for (Tree p : all) {
            List<String> tip = new ArrayList<>(List.of(ItemNames.of(p.text("tier")), count(p.number("exp")) + " XP"));
            boolean top = p.number("maxLevel") > 0 && p.number("level") >= p.number("maxLevel");
            if (!top && p.number("xpForNext") > 0) tip.add(t("Próximo nível: ", "Next level: ") + count(p.number("xpCurrent")) + " / " + count(p.number("xpForNext")));
            if (!p.text("heldItem").isEmpty()) tip.add(t("Segura: ", "Holds: ") + ItemNames.of(p.text("heldItem").replaceFirst("^PET_ITEM_", "")));
            if (!p.text("skin").isEmpty()) tip.add("Skin: " + ItemNames.of(p.text("skin")));
            if (p.number("candyUsed") > 0) tip.add(t("Doces usados: ", "Candy used: ") + p.whole("candyUsed"));
            lines.add(new Line(ItemNames.of(p.text("type")) + (p.yes("active") ? t(" (em uso)", " (active)") : ""), p.text("level"), top ? 1 : part(p),
                    Rarity.soft(p.text("tier")), tip));
        }
        return inThree("Pets " + all.size(), lines);
    }

    private static List<Block> chocolate(Tree m) {
        Tree d = m.at("chocolateFactory");
        List<Line> general = new ArrayList<>();
        if (d.exists()) {
            general.add(new Line("Chocolate", count(d.number("chocolate"))));
            general.add(new Line("Total", count(d.number("totalChocolate"))));
            general.add(new Line(t("Desde o prestígio", "Since prestige"), count(d.number("chocolateSincePrestige"))));
            general.add(new Line(t("Prestígio", "Prestige"), d.text("prestige")));
            general.add(new Line(t("Gasto na loja", "Spent in the shop"), count(d.number("chocolateSpent"))));
            add(general, "Refined Dark Cacao Truffle", d.number("refinedTrufflesConsumed"));
            general.add(new Line("Zorro", d.yes("unlockedZorro") ? t("tem", "found") : t("falta", "missing"), d.yes("unlockedZorro") ? GREEN : GREY));
        }
        List<Line> rabbits = new ArrayList<>();
        double[] sum = new double[2];
        d.children("uniqueRabbits").forEach((tier, n) -> {
            sum[0] += n.number();
            sum[1] += d.number("totalRabbits." + tier);
            rabbits.add(new Line(ItemNames.of(tier), count(n.number()), -1, Rarity.soft(tier),
                    List.of(t("Com repetidos: ", "With duplicates: ") + count(d.number("totalRabbits." + tier)))));
        });
        if (sum[0] > 0) rabbits.addFirst(new Line(t("Coelhos diferentes", "Unique rabbits"), count(sum[0]), -1, WHITE, List.of(t("Com repetidos: ", "With duplicates: ") + count(sum[1]))));
        return List.of(new Block("Hoppity", general), new Block(t("Coelhos", "Rabbits"), rabbits));
    }

    private static List<Block> extra(Tree m) {
        Tree s = m.at("stats");
        List<Line> general = new ArrayList<>();
        general.add(new Line("Fairy Souls", s.whole("playerStats.fairySouls.collected") + "/" + s.whole("playerStats.fairySouls.total"),
                (float) (s.number("playerStats.fairySouls.collected") / Math.max(1, s.number("playerStats.fairySouls.total"))), WHITE, List.of()));
        if (s.number("miscStats.firstJoin") > 0) general.add(new Line(t("Entrou em", "Joined"), date(s.number("miscStats.firstJoin"))));
        add(general, t("Contatos no Abiphone", "Abiphone contacts"), s.number("abiphone.contactCount"));
        add(general, "Soulflow", s.number("miscStats.soulflow"));
        add(general, "Pelts", s.number("miscStats.pelts"));
        add(general, "Pet Score", s.number("miscStats.highestPetScore"));
        add(general, t("Maior crítico", "Highest crit"), s.number("playerStats.damage.highestCriticalDamage"));
        List<Line> auctions = new ArrayList<>();
        Tree a = s.at("playerStats.auctions");
        add(auctions, t("Ganhos", "Won"), a.number("won"));
        add(auctions, t("Lances", "Bids"), a.number("bids"));
        add(auctions, t("Maior lance", "Highest bid"), a.number("highestBid"));
        add(auctions, t("Criados", "Created"), a.number("created"));
        add(auctions, t("Moedas gastas", "Coins spent"), a.number("goldSpent"));
        add(auctions, t("Moedas ganhas", "Coins earned"), a.number("goldEarned"));
        List<Line> essence = new ArrayList<>();
        s.children("miscStats.essence").forEach((kind, n) -> add(essence, ItemNames.of(kind), n.number()));
        List<Line> kills = tops(s, "topKills");
        kills.addFirst(new Line("Total", count(s.number("playerStats.killsDeaths.totalKills"))));
        List<Line> deaths = tops(s, "topDeaths");
        deaths.addFirst(new Line("Total", count(s.number("playerStats.killsDeaths.totalDeaths"))));
        List<Line> mythos = new ArrayList<>();
        s.children("playerStats.mythos").forEach((name, n) -> {
            if (name.startsWith("kills")) add(mythos, ItemNames.of(spaced(name.substring(5))), n.number());
        });
        List<Line> tables = new ArrayList<>();
        ordered("simon", "Chronomatron", "numbers", "Ultrasequencer", "pairings", "Superpairs").forEach((id, name) -> {
            Collection<Tree> best = s.children("enchanting." + id + ".bestScores").values();
            add(tables, name, best.stream().mapToDouble(Tree::number).max().orElse(0));
        });
        List<Line> songs = new ArrayList<>();
        s.children("harpQuest.songs").forEach((name, song) -> songs.add(new Line(ItemNames.of(name), Math.round(share(song.number("bestCompletion")) * 100) + "%",
                (float) share(song.number("bestCompletion")), song.number("perfectCompletions") > 0 ? GOLD : WHITE, List.of())));
        return List.of(new Block(t("Geral", "General"), general), new Block(t("Leilão", "Auctions"), auctions), new Block("Essence", essence),
                new Block(t("Abates", "Kills"), kills), new Block(t("Mortes", "Deaths"), deaths), new Block("Mythological", mythos),
                new Block(t("Experimentos", "Experiments"), tables), new Block("Melody", songs));
    }

    private static List<Line> tops(Tree s, String kind) {
        List<Line> all = new ArrayList<>();
        for (Tree k : s.list("playerStats.derivations." + kind)) if (all.size() < 12) all.add(new Line(ItemNames.of(k.text("mobId")), count(k.number("count"))));
        return all;
    }

    /** O nome de um pet com nível, como em "[100] Golden Dragon". */
    public static String pet(Tree p) { return "[" + p.whole("level") + "] " + ItemNames.of(p.text("type")); }

    private static Line level(String name, Tree s) {
        boolean top = top(s);
        List<String> tip = new ArrayList<>();
        if (!top && s.number("xpForNext") > 0) tip.add(count(s.number("xpCurrent")) + " / " + count(s.number("xpForNext")));
        tip.add("Total: " + count(s.number("xp")) + " XP");
        return new Line(name, s.text("level"), top ? 1 : part(s), top ? GOLD : WHITE, tip);
    }

    private static boolean top(Tree s) { return s.number("maxLevel") > 0 && s.number("level") >= s.number("maxLevel"); }

    private static float part(Tree s) {
        double next = s.number("xpForNext");
        return (float) (next > 0 && s.at("xpCurrent").exists() ? Math.clamp(s.number("xpCurrent") / next, 0, 1) : share(s.number("progress")));
    }

    /** Uma parte do todo, venha ela de 0 a 1 ou de 0 a 100. */
    private static double share(double n) { return Math.clamp(n > 1 ? n / 100 : n, 0, 1); }

    private static void add(List<Line> to, String label, double n) {
        if (n > 0) to.add(new Line(label, count(n)));
    }

    private static void time(List<String> to, String label, double ms) {
        if (ms > 0) to.add(label + clock(ms));
    }

    static String clock(double ms) {
        long seconds = Math.round(ms / 1000);
        return seconds / 60 + ":" + String.format(Locale.ROOT, "%02d", seconds % 60);
    }

    /** @param when em segundos ou em milésimos */
    static String date(double when) {
        long ms = (long) (when < 1e11 ? when * 1000 : when);
        return DAY.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()));
    }

    static String count(double n) { return n < 0 ? "-" + Prices.format(-n) : n < 100 && n != Math.rint(n) ? tenth(n) : Prices.format(n); }

    private static String tenth(double n) { return String.format(Locale.ROOT, "%.1f", n).replaceAll("\\.0$", ""); }

    /** "sugarCane" vira "sugar_Cane". */
    private static String spaced(String camel) { return camel.replaceAll("(?<=[a-z])(?=[A-Z])", "_"); }

    private static Map<String, String> ordered(String... pairs) {
        Map<String, String> all = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) all.put(pairs[i], Objects.requireNonNull(pairs[i + 1]));
        return all;
    }
}
