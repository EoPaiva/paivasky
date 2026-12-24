package com.exemplo.paivasky.servidor;

import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.Tree;
import com.exemplo.paivasky.servidor.Tables.Family;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Do que o Hypixel manda para o que a tela do mod lê. Nada passa adiante sem estar nesta lista. */
final class Shape {
    private static final String[] BOSSES = {"Bonzo", "Scarf", "The Professor", "Thorn", "Livid", "Sadan", "Necron"};
    private static final double[] LOW = {25, 50, 100, 150, 250, 1000};
    private static final double[] THORN = {25, 50, 150, 250, 400, 1000};
    private static final double[] HIGH = {50, 100, 150, 250, 500, 750, 1000};
    /** Quantos minions diferentes pede cada espaço depois dos cinco primeiros. */
    private static final double[] SLOTS = {5, 15, 30, 50, 75, 100, 125, 150, 175, 200, 225, 250, 275, 300, 350, 400, 450, 500, 550, 600, 650, 700};
    private static final String[] TROPHIES = {"BRONZE_HUNTER", "SILVER_HUNTER", "GOLD_HUNTER", "DIAMOND_HUNTER"};
    private static final List<String> TIERS = List.of("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE");
    private static final Set<String> SMALL_SKILLS = Set.of("runecrafting", "social");
    /** O nome da plantação na coleção, na tabela de marcos e na tela. */
    private static final String[][] CROPS = {{"WHEAT", "WHEAT", "wheat"}, {"CARROT_ITEM", "CARROT", "carrot"}, {"POTATO_ITEM", "POTATO", "potato"},
            {"PUMPKIN", "PUMPKIN", "pumpkin"}, {"MELON", "MELON", "melon"}, {"SUGAR_CANE", "SUGAR_CANE", "sugarCane"}, {"INK_SACK:3", "COCOA_BEANS", "cocoaBeans"},
            {"CACTUS", "CACTUS", "cactus"}, {"MUSHROOM_COLLECTION", "MUSHROOM", "mushroom"}, {"NETHER_STALK", "NETHER_WART", "netherWart"},
            {"DOUBLE_PLANT", "SUNFLOWER", "sunflower"}, {"MOONFLOWER", "MOONFLOWER", "moonflower"}, {"WILD_ROSE", "WILD_ROSE", "wildRose"}};

    private final Tables tables;

    Shape(Tables tables) { this.tables = tables; }

    /** @param pairs nome e valor; o que é nulo fica de fora */
    static Map<String, Object> map(Object... pairs) {
        Map<String, Object> all = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) if (pairs[i + 1] != null) all.put((String) pairs[i], tidy(pairs[i + 1]));
        return all;
    }

    /** Um número inteiro sai sem casa decimal, porque a tela mostra alguns como vieram. */
    private static Object tidy(Object o) { return o instanceof Double d && d == Math.rint(d) && Math.abs(d) < 1e15 ? (Object) d.longValue() : o; }

    Map<String, Object> member(Save s, String player, Bags bags) {
        Tree m = s.member;
        Map<String, Object> all = map("profileId", s.id, "playerUuid", player, "profileName", s.name,
                "api", map("inventories", bags.open(), "collections", m.at("collection").exists(), "skills", m.at("player_data.experience").exists(),
                        "vault", bags.has("personal_vault"), "bank", s.hasBank),
                "skyblockXp", m.number("leveling.experience"), "purse", m.number("currencies.coin_purse"), "bankBalance", s.bank,
                "personalBank", m.number("profile.bank_account"), "cookieBuffActive", m.yes("profile.cookie_buff_active"),
                "collections", numbers(m, "collection"), "collectionTiers", tiers(s), "sacks", numbers(m, "inventory.sacks_counts"), "pets", pets(m),
                "minionSummary", minions(s), "collectionSummary", map("bosses", bosses(m)), "jacob", jacob(m), "chocolateFactory", chocolate(m),
                "memberData", map("attributes", numbers(m, "attributes.stacks"), "garden", map("copper", m.number("garden_player_data.copper"))));
        Map<String, Object> summary = bags.summary();
        Map<String, Object> bestiary = bestiary(m);
        all.put("inventories", summary.get("inventories"));
        all.put("goods", summary.get("goods"));
        all.put("pests", pests(m));
        all.put("stats", map("skills", skills(m), "slayer", slayers(m), "dungeons", dungeons(m), "mining", mining(m), "foraging", foraging(m), "bestiary", bestiary,
                "accessories", map("highestMagicalPower", m.number("accessory_bag_storage.highest_magical_power"),
                        "selectedPower", m.text("accessory_bag_storage.selected_power"), "owned", summary.get("accessories")),
                "fishing", fishing(m), "crimsonIsle", crimson(m), "rift", rift(m), "playerStats", player(m), "miscStats", misc(m),
                "abiphone", map("contactCount", m.list("nether_island_player_data.abiphone.active_contacts").size()),
                "enchanting", tables(m), "harpQuest", map("songs", songs(m))));
        return all;
    }

    // Níveis

    /** @param totals quanto XP somado pede cada nível */
    static Map<String, Object> level(double xp, double[] totals, int cap) {
        int level = Math.min(Tables.reached(totals, xp), cap);
        double from = level == 0 ? 0 : totals[level - 1];
        boolean more = level < Math.min(cap, totals.length);
        double next = more ? totals[level] - from : 0;
        return map("level", level, "maxLevel", cap, "xp", xp, "xpCurrent", more ? xp - from : null, "xpForNext", next, "progress", more ? (xp - from) / next : 0);
    }

    private Map<String, Object> skills(Tree m) {
        Tree xp = m.at("player_data.experience");
        if (!xp.exists()) return null;
        Map<String, Object> levels = new LinkedHashMap<>();
        double sum = 0;
        int counted = 0;
        for (var e : tables.skills.entrySet()) {
            int cap = switch (e.getKey()) {
                case "farming" -> 50 + (int) m.whole("jacobs_contest.perks.farming_level_cap");
                case "taming" -> 50 + m.list("pets_data.pet_care.pet_types_sacrificed").size();
                default -> e.getValue().length;
            };
            Map<String, Object> level = level(xp.number("SKILL_" + e.getKey().toUpperCase(Locale.ROOT)), e.getValue(), Math.min(cap, e.getValue().length));
            levels.put(e.getKey(), level);
            if (SMALL_SKILLS.contains(e.getKey())) continue;
            sum += (int) level.get("level");
            counted++;
        }
        return map("average", sum / counted, "levels", levels);
    }

    private Map<String, Object> slayers(Tree m) {
        Map<String, Object> bosses = new LinkedHashMap<>();
        double[] sum = {0};
        m.children("slayer.slayer_bosses").forEach((id, b) -> {
            double[] steps = tables.slayers.get(id);
            double xp = b.number("xp");
            if (steps == null || xp <= 0) return;
            sum[0] += xp;
            int level = Tables.reached(steps, xp);
            Map<String, Object> kills = new TreeMap<>();
            for (int i = 0; i < 5; i++) if (b.number("boss_kills_tier_" + i) > 0) kills.put(String.valueOf(i + 1), b.whole("boss_kills_tier_" + i));
            bosses.put(id, map("level", level, "maxLevel", steps.length, "xp", xp, "xpForNext", level < steps.length ? steps[level] : 0, "bossKills", kills));
        });
        return map("totalXp", sum[0], "bosses", bosses);
    }

    private List<Object> pets(Tree m) {
        List<Object> all = new ArrayList<>();
        for (Tree p : m.list("pets_data.pets")) {
            String type = p.text("type");
            String raw = p.text("tier");
            boolean raised = p.text("heldItem").equals("PET_ITEM_TIER_BOOST") && !type.equals("PHOENIX") && TIERS.indexOf(raw) >= 0;
            String tier = raised ? TIERS.get(Math.min(TIERS.indexOf(raw) + 1, TIERS.size() - 1)) : raw;
            double[] totals = petLevels(type, tier);
            double exp = p.number("exp");
            Map<String, Object> level = level(exp, totals, totals.length);
            // Todo pet começa no nível 1
            all.add(map("type", type, "tier", tier, "price", "PET-" + type + "-" + raw, "active", p.yes("active") ? true : null, "level", (int) level.get("level") + 1,
                    "maxLevel", totals.length + 1, "exp", exp, "xpCurrent", level.get("xpCurrent"), "xpForNext", level.get("xpForNext"),
                    "xpTo100", totals.length < 99 ? null : totals[98], "heldItem", full(p.text("heldItem")), "skin", full(p.text("skin")),
                    "candyUsed", p.number("candyUsed") > 0 ? p.whole("candyUsed") : null));
        }
        return all;
    }

    private double[] petLevels(String type, String tier) {
        Tree own = tables.pets.at("own." + type);
        int offset = (int) (own.at("rarity_offset").exists() ? own : tables.pets).number(own.at("rarity_offset").exists() ? "rarity_offset." + tier : "offsets." + tier);
        double faster = own.number("xp_multiplier") > 0 ? own.number("xp_multiplier") : 1;
        List<Double> steps = new ArrayList<>(tables.pets.list("steps").stream().skip(offset).limit(99).map(Tree::number).toList());
        if (own.whole("type") == 1) own.list("pet_levels").forEach(n -> steps.add(n.number()));
        double[] totals = new double[steps.size()];
        double sum = 0;
        for (int i = 0; i < totals.length; i++) totals[i] = sum += steps.get(i) / faster;
        return totals;
    }

    // Coleções

    private Map<String, Object> tiers(Save s) {
        Map<String, Object> all = new LinkedHashMap<>();
        s.collections.forEach((id, n) -> {
            double[] steps = tables.collections.get(id);
            if (steps != null) all.put(id, Tables.reached(steps, n));
        });
        return all;
    }

    private Map<String, Object> minions(Save s) {
        if (s.minions.isEmpty()) return null;
        Map<String, Integer> best = new HashMap<>();
        for (String made : s.minions) {
            int cut = made.lastIndexOf('_');
            if (cut > 0) best.merge(made.substring(0, cut), Digits.whole(made.substring(cut + 1)), Math::max);
        }
        long done = best.entrySet().stream().filter(e -> e.getValue() >= tables.minions.getOrDefault(e.getKey(), 99)).count();
        int slots = Tables.reached(SLOTS, s.minions.size());
        double next = slots < SLOTS.length ? SLOTS[slots] : 0;
        return map("uniqueTiersCrafted", s.minions.size(), "uniqueMinionTypes", best.size(), "maxedMinionTypes", done, "currentSlots", 5 + slots + s.moreMinions,
                "nextSlotAtUniqueTiers", next, "uniqueTiersToNextSlot", next > 0 ? next - s.minions.size() : 0);
    }

    private static Map<String, Object> bosses(Tree m) {
        Map<String, Object> all = new LinkedHashMap<>();
        for (int floor = 1; floor <= BOSSES.length; floor++) {
            double amount = m.number("dungeons.dungeon_types.catacombs.tier_completions." + floor) + 2 * m.number("dungeons.dungeon_types.master_catacombs.tier_completions." + floor);
            double[] steps = floor < 4 ? LOW : floor == 4 ? THORN : HIGH;
            int tier = Tables.reached(steps, amount);
            if (amount > 0) all.put("catacombs_" + floor, map("name", BOSSES[floor - 1], "amount", amount, "currentTier", tier, "maxTier", steps.length,
                    "nextThreshold", tier < steps.length ? steps[tier] : 0));
        }
        return all;
    }

    // Dungeon

    private Map<String, Object> dungeons(Tree m) {
        Tree d = m.at("dungeons");
        Tree normal = d.at("dungeon_types.catacombs");
        if (!normal.at("experience").exists()) return null;
        Map<String, Object> main = level(normal.number("experience"), tables.catacombs, tables.catacombs.length);
        Map<String, Object> classes = new LinkedHashMap<>();
        double sum = 0;
        for (String name : new String[] {"healer", "mage", "berserk", "archer", "tank"}) {
            Map<String, Object> level = level(d.number("player_classes." + name + ".experience"), tables.catacombs, 50);
            classes.put(name, level);
            sum += (int) level.get("level");
        }
        return map("catacombsExperience", normal.number("experience"), "catacombsLevel", main.get("level"), "catacombsProgress", main.get("progress"),
                "selectedClass", d.text("selected_dungeon_class"), "secretsFound", d.number("secrets"), "classAverage", sum / 5, "classLevels", classes,
                "floors", floors(normal), "masterFloors", floors(d.at("dungeon_types.master_catacombs")));
    }

    private static Map<String, Object> floors(Tree d) {
        Map<String, Object> all = new LinkedHashMap<>();
        d.children("tier_completions").forEach((floor, n) -> {
            if (!floor.matches("\\d")) return; // também vem o total
            all.put(floor, map("completions", n.number(), "fastestTime", d.number("fastest_time." + floor), "fastestTimeS", d.number("fastest_time_s." + floor),
                    "fastestTimeSPlus", d.number("fastest_time_s_plus." + floor), "bestScore", d.number("best_score." + floor),
                    "mobsKilled", d.number("mobs_killed." + floor)));
        });
        return all;
    }

    // Mineração e floresta

    private Map<String, Object> mining(Tree m) {
        Tree core = m.at("mining_core");
        if (!core.exists()) return null;
        Map<String, Object> hotm = level(m.number("skill_tree.experience.mining"), tables.hotm, tables.hotm.length);
        Map<String, Object> powder = new LinkedHashMap<>();
        for (String kind : new String[] {"mithril", "gemstone", "glacite"}) {
            // O que já foi ganho vale para todas as árvores; o gasto é de cada uma
            double total = core.number("powder_" + kind);
            double spent = core.number("powder_spent_" + kind + slot(m, "mining"));
            powder.put(kind, map("available", Math.max(0, total - spent), "spent", spent, "total", total));
        }
        Map<String, Object> crystals = new LinkedHashMap<>();
        core.children("crystals").forEach((name, c) -> crystals.put(name, map("state", c.text("state"), "totalPlaced", c.number("total_placed"))));
        List<Object> forge = new ArrayList<>();
        m.children("forge.forge_processes.forge_1").forEach((slot, f) -> forge.add(map("slot", f.at("slot").exists() ? f.whole("slot") : Digits.whole(slot), "id", f.text("id"))));
        int commissions = 0;
        for (Tree t : m.list("objectives.tutorial")) {
            if (t.text().startsWith("commission_milestone_reward_mining_xp_tier_")) commissions = Math.max(commissions, Digits.whole(t.text().replaceAll("\\D", "")));
        }
        Tree g = m.at("glacite_player_data");
        return map("experience", hotm.get("xp"), "hotmLevel", hotm.get("level"), "hotmProgress", hotm.get("progress"),
                "peakOfTheMountainLevel", m.number("skill_tree.nodes.mining" + slot(m, "mining") + ".core_of_the_mountain"), "crystalNucleusRuns", m.number("leveling.completions.NUCLEUS_RUNS"),
                "commissionMilestone", commissions, "selectedPickaxeAbility", m.text("skill_tree.selected_ability.mining" + slot(m, "mining")), "powder", powder, "crystals", crystals,
                "forgeProcesses", forge, "nodes", nodes(m, "mining", false), "nodeToggles", nodes(m, "mining", true),
                "glacite", map("mineshaftsEntered", g.number("mineshafts_entered"), "fossilsDonatedCount", g.list("fossils_donated").size(),
                        "fossilDust", g.number("fossil_dust"), "corpsesLooted", numbers(g, "corpses_looted")));
    }

    private Map<String, Object> foraging(Tree m) {
        if (!m.at("foraging").exists() && !m.at("foraging_core").exists()) return null;
        Map<String, Object> hotf = level(m.number("skill_tree.experience.foraging"), tables.hotf, tables.hotf.length);
        Map<String, Object> whispers = new LinkedHashMap<>();
        m.children("foraging_core.whispers").forEach((kind, w) -> {
            double total = w.number("total");
            double spent = w.number(Math.max(1, m.whole("skill_tree.selected_skill_tree_slot.foraging")) + ".spent");
            if (total > 0) whispers.put(kind, map("available", Math.max(0, total - spent), "total", total));
        });
        Map<String, Object> gifts = new LinkedHashMap<>();
        m.children("foraging.tree_gifts").forEach((tree, n) -> {
            if (n.number() > 0) gifts.put(tree, map("totalGifts", n.number(), "milestoneTier", m.whole("foraging.tree_gifts.milestone_tier_claimed." + tree)));
        });
        return map("hotfExperience", hotf.get("xp"), "hotfLevel", hotf.get("level"), "hotfProgress", hotf.get("progress"),
                "centerOfTheForestLevel", m.number("skill_tree.nodes.foraging" + slot(m, "foraging") + ".center_of_the_forest"),
                "whispers", whispers, "treeGifts", gifts, "personalBests", numbers(m, "foraging.starlyn.personal_bests"),
                "nodes", nodes(m, "foraging", false), "nodeToggles", nodes(m, "foraging", true));
    }

    /** Cada jogador tem até cinco árvores guardadas. A primeira não leva número no nome. */
    private static String slot(Tree m, String tree) {
        long slot = m.whole("skill_tree.selected_skill_tree_slot." + tree);
        return slot > 1 ? "_" + slot : "";
    }

    /** Os níveis e os desligados vêm misturados; os desligados com "toggle_" na frente. */
    private static Map<String, Object> nodes(Tree m, String tree, boolean toggles) {
        Map<String, Object> all = new LinkedHashMap<>();
        m.children("skill_tree.nodes." + tree + slot(m, tree)).forEach((id, n) -> {
            if (n.json().isJsonPrimitive() && n.json().getAsJsonPrimitive().isBoolean() == toggles) all.put(id.replaceFirst("^toggle_", ""), toggles ? (Object) n.yes("") : n.whole(""));
        });
        return all;
    }

    // Fazenda

    private static Map<String, Object> jacob(Tree m) {
        Map<String, Integer> medals = new TreeMap<>();
        Map<String, Tree> contests = m.children("jacobs_contest.contests");
        for (Tree c : contests.values()) if (!c.text("claimed_medal").isEmpty()) medals.merge(c.text("claimed_medal"), 1, Integer::sum);
        return contests.isEmpty() ? null : map("earnedMedals", medals, "participations", contests.size());
    }

    /** @param g o que o Hypixel responde sobre o Garden do perfil */
    Map<String, Object> garden(Tree g) {
        g = g.at("garden");
        double xp = g.number("garden_experience");
        Map<String, Object> level = level(xp, tables.garden, tables.garden.length);
        Map<String, Object> amounts = new LinkedHashMap<>();
        Map<String, Object> marks = new LinkedHashMap<>();
        Map<String, Object> upgrades = new LinkedHashMap<>();
        for (String[] crop : CROPS) {
            double n = g.number("resources_collected." + crop[0]);
            if (n <= 0) continue;
            amounts.put(crop[2], (long) n);
            marks.put(crop[2], Tables.reached(tables.crops.get(crop[1]), n));
            upgrades.put(crop[2], g.whole("crop_upgrade_levels." + crop[0]));
        }
        return map("experience", xp, "gardenLevel", level.get("level"), "gardenProgress", level.get("progress"), "completedVisitors", g.number("commission_data.total_completed"),
                "uniqueVisitors", g.number("commission_data.unique_npcs_served"), "plots", g.list("unlocked_plots_ids").stream().map(Tree::text).toList(), "crops", amounts,
                "cropMilestoneLevels", marks, "cropUpgrades", upgrades, "composter", map("upgrades", numbers(g, "composter_data.upgrades")));
    }

    /** @param t o museu do perfil, com um bloco por membro */
    Map<String, Object> museum(Tree t, String player) {
        Tree mine = t.children("members").entrySet().stream().filter(e -> e.getKey().replace("-", "").equals(player)).map(Map.Entry::getValue).findFirst().orElse(Tree.NOTHING);
        if (!mine.exists()) return Map.of();
        Set<String> given = new HashSet<>();
        for (String id : mine.children("items").keySet()) {
            // Quem doou a versão melhor já preenche as de baixo
            Set<String> path = new HashSet<>();
            for (String now = tables.alias.getOrDefault(id, id); now != null && path.add(now); now = tables.better.get(now)) given.add(now);
        }
        List<Object> wings = new ArrayList<>();
        int sum = 0;
        for (Tables.Wing w : tables.museum) {
            boolean special = w.name().equals("special");
            int done = special ? mine.list("special").size() : (int) w.items().keySet().stream().filter(given::contains).count();
            if (!special) sum += Math.min(done, w.max()); // o total do museu não conta os especiais
            Map<String, Object> missing = new LinkedHashMap<>();
            if (!special) w.items().forEach((id, pieces) -> { if (!given.contains(id)) missing.put(id, pieces); });
            wings.add(map("name", w.name(), "done", done, "max", w.max(), "missing", missing));
        }
        return map("value", mine.number("value"), "done", sum, "max", tables.museumMax, "wings", wings);
    }

    // Pesca, bestiário e o resto

    private static Map<String, Object> fishing(Tree m) {
        Tree fished = m.at("player_stats.items_fished");
        if (!fished.exists() && !m.at("trophy_fish").exists()) return null;
        Map<String, Object> fish = new LinkedHashMap<>();
        Map<String, Double> tiers = new LinkedHashMap<>();
        m.children("trophy_fish").forEach((id, n) -> {
            String tier = id.substring(id.lastIndexOf('_') + 1);
            if (!List.of("bronze", "silver", "gold", "diamond").contains(tier)) return;
            fish.put(id, n.number());
            tiers.merge(tier, n.number(), Double::sum);
        });
        int rank = m.list("trophy_fish.rewards").stream().mapToInt(r -> (int) r.number()).max().orElse(0);
        return map("trophyRank", rank > 0 && rank <= TROPHIES.length ? TROPHIES[rank - 1] : "", "totalTrophyFishCaught", m.number("trophy_fish.total_caught"),
                "itemsFished", fished.number("total"), "treasuresCaught", fished.number("treasure"), "largeTreasuresCaught", fished.number("large_treasure"),
                "seaCreatureKills", m.number("player_stats.pets.milestone.sea_creatures_killed"), "trophyFishCounts", fish, "trophyFishTierCounts", tiers);
    }

    private Map<String, Object> bestiary(Tree m) {
        Map<String, Tree> kills = m.children("bestiary.kills");
        if (kills.isEmpty()) return null;
        Map<String, Tree> deaths = m.children("bestiary.deaths");
        Map<String, Object> families = new LinkedHashMap<>();
        Map<String, int[]> places = new LinkedHashMap<>(); // completas, famílias, níveis, níveis possíveis
        for (Family f : tables.bestiary) {
            double killed = count(f, kills);
            int tier = Tables.reached(f.steps(), killed);
            int[] place = places.computeIfAbsent(f.place(), k -> new int[4]);
            place[0] += tier >= f.steps().length ? 1 : 0;
            place[1]++;
            place[2] += tier;
            place[3] += f.steps().length;
            if (killed > 0) families.put(f.name(), map("kills", killed, "deaths", count(f, deaths), "tier", tier, "maxTier", f.steps().length,
                    "nextTierKills", tier < f.steps().length ? f.steps()[tier] : 0));
        }
        Map<String, Object> groups = new LinkedHashMap<>();
        int[] sum = new int[4];
        places.forEach((name, p) -> {
            for (int i = 0; i < 4; i++) sum[i] += p[i];
            groups.put(name.equals("dynamic") ? "private_island" : name, map("familiesMaxed", p[0], "familyCount", p[1], "tiers", p[2], "maxTiers", p[3]));
        });
        // A lista de famílias pode estar um pouco atrás do jogo; o marco que a pessoa já resgatou é o mínimo certo
        double milestone = Math.max(sum[2] / 10.0, m.number("bestiary.milestone.last_claimed_milestone"));
        return map("milestone", milestone, "tiers", sum[2], "maxTiers", sum[3], "familiesMaxed", sum[0], "familyCount", sum[1],
                "totalKills", m.number("player_stats.kills.total"), "totalDeaths", m.number("player_stats.deaths.total"), "categories", groups, "families", families);
    }

    private static double count(Family f, Map<String, Tree> from) { return f.mobs().stream().mapToDouble(id -> from.getOrDefault(id, Tree.NOTHING).number()).sum(); }

    private Map<String, Object> pests(Tree m) {
        Map<String, Object> all = new LinkedHashMap<>();
        Map<String, Tree> kills = m.children("bestiary.kills");
        for (Family f : tables.bestiary) if (f.place().equals("garden") && f.mobs().stream().anyMatch(id -> id.startsWith("pest_"))) all.put(f.name(), tidy(count(f, kills)));
        return all;
    }

    private static Map<String, Object> crimson(Tree m) {
        Tree d = m.at("nether_island_player_data");
        if (!d.exists()) return null;
        Map<String, Object> runs = new LinkedHashMap<>();
        Map<String, Object> waves = new LinkedHashMap<>();
        double[] sum = new double[2];
        d.children("kuudra_completed_tiers").forEach((id, n) -> {
            if (id.startsWith("highest_wave_")) waves.put(id.substring("highest_wave_".length()), n.whole(""));
            else if (!id.equals("total")) {
                runs.put(id, n.whole(""));
                sum[0] += n.number();
            }
        });
        Map<String, Object> dojo = new LinkedHashMap<>();
        d.children("dojo").forEach((id, n) -> {
            if (!id.startsWith("dojo_points_")) return;
            double p = n.number();
            sum[1] += p;
            dojo.put(id.substring("dojo_points_".length()), map("points", p, "rank", p >= 1000 ? "S" : p >= 800 ? "A" : p >= 600 ? "B" : p >= 400 ? "C" : p >= 200 ? "D" : "F"));
        });
        return map("selectedFaction", d.text("selected_faction"), "magesReputation", d.number("mages_reputation"), "barbariansReputation", d.number("barbarians_reputation"),
                "kuudraCompletions", runs, "kuudraHighestWaves", waves, "totalKuudraRuns", sum[0], "dojoTests", dojo, "dojoPointsTotal", sum[1]);
    }

    private static Map<String, Object> rift(Tree m) {
        Tree d = m.at("rift");
        if (!d.exists()) return null;
        List<Object> trophies = new ArrayList<>();
        for (Tree t : d.list("gallery.secured_trophies")) trophies.add(map("type", t.text("type"), "timestamp", t.number("timestamp")));
        return map("motesPurse", m.number("currencies.motes_purse"), "lifetimeMotesEarned", m.number("player_stats.rift.lifetime_motes_earned"),
                "visits", m.number("player_stats.rift.visits"), "enigmaSoulsFound", d.list("enigma.found_souls").size(), "grubberStacks", d.number("castle.grubber_stacks"),
                "foundCats", d.list("dead_cats.found_cats").stream().map(Tree::text).toList(), "securedTrophies", trophies,
                "unlockedEyes", d.list("wither_cage.killed_eyes").stream().map(Tree::text).toList());
    }

    private Map<String, Object> chocolate(Tree m) {
        Tree d = m.at("events.easter");
        if (!d.at("chocolate").exists()) return null;
        Map<String, Integer> unique = new LinkedHashMap<>();
        Map<String, Integer> total = new LinkedHashMap<>();
        d.children("rabbits").forEach((name, n) -> {
            String tier = tables.rabbits.get(name);
            if (tier == null || n.number() <= 0) return; // no mesmo grupo vêm os ovos e os lugares achados
            unique.merge(tier, 1, Integer::sum);
            total.merge(tier, (int) n.number(), Integer::sum);
        });
        return map("chocolate", d.number("chocolate"), "totalChocolate", d.number("total_chocolate"), "chocolateSincePrestige", d.number("chocolate_since_prestige"),
                "chocolateSpent", d.number("shop.chocolate_spent"), "prestige", Math.max(1, d.whole("chocolate_level")), "refinedTrufflesConsumed", d.number("refined_dark_cacao_truffles"),
                "unlockedZorro", d.number("rabbits.zorro") > 0, "uniqueRabbits", unique, "totalRabbits", total);
    }

    private Map<String, Object> player(Tree m) {
        Tree s = m.at("player_stats");
        Tree a = s.at("auctions");
        Map<String, Object> mythos = new LinkedHashMap<>();
        Map<String, Tree> kills = m.children("bestiary.kills");
        for (Family f : tables.bestiary) if (f.place().equals("mythological_creatures") && count(f, kills) > 0) mythos.put("kills" + camel(f.name()), tidy(count(f, kills)));
        return map("fairySouls", map("collected", m.number("fairy_soul.total_collected"), "total", tables.souls),
                "damage", map("highestCriticalDamage", s.number("highest_critical_damage")),
                "auctions", map("won", a.number("won"), "bids", a.number("bids"), "highestBid", a.number("highest_bid"), "created", a.number("created"),
                        "goldSpent", a.number("gold_spent"), "goldEarned", a.number("gold_earned")),
                "killsDeaths", map("totalKills", s.number("kills.total"), "totalDeaths", s.number("deaths.total")),
                "derivations", map("topKills", top(s, "kills"), "topDeaths", top(s, "deaths")), "mythos", mythos);
    }

    private static List<Object> top(Tree s, String kind) {
        List<Object> all = new ArrayList<>();
        s.children(kind).entrySet().stream().filter(e -> !e.getKey().equals("total")).sorted(Comparator.comparingDouble(e -> -e.getValue().number())).limit(12)
                .forEach(e -> all.add(map("mobId", e.getKey(), "count", e.getValue().number())));
        return all;
    }

    private static Map<String, Object> misc(Tree m) {
        Map<String, Object> essence = new LinkedHashMap<>();
        m.children("currencies.essence").forEach((kind, e) -> essence.put(kind, e.whole("current")));
        return map("firstJoin", m.number("profile.first_join"), "soulflow", m.number("item_data.soulflow"), "favoriteArrow", m.text("item_data.favorite_arrow"), "pelts", m.number("quests.trapper_quest.pelt_count"),
                "highestPetScore", m.number("leveling.highest_pet_score"), "essence", essence);
    }

    private static Map<String, Object> tables(Tree m) {
        Map<String, Object> all = new LinkedHashMap<>();
        for (String table : new String[] {"simon", "numbers", "pairings"}) {
            Map<String, Object> best = new LinkedHashMap<>();
            m.children("experimentation." + table).forEach((name, n) -> { if (name.startsWith("best_score_")) best.put(name.substring("best_score_".length()), n.whole("")); });
            if (!best.isEmpty()) all.put(table, map("bestScores", best));
        }
        return all;
    }

    private static Map<String, Object> songs(Tree m) {
        Map<String, Object> all = new LinkedHashMap<>();
        Tree harp = m.at("foraging.songs.harp");
        harp.children("").forEach((name, n) -> {
            String song = name.replaceFirst("^song_", "").replaceFirst("_best_completion$", "");
            if (name.endsWith("_best_completion")) all.put(song, map("bestCompletion", n.number(), "perfectCompletions", harp.number("song_" + song + "_perfect_completions")));
        });
        return all;
    }

    /** Só os números de um grupo. */
    private static Map<String, Object> numbers(Tree t, String path) {
        Map<String, Object> all = new LinkedHashMap<>();
        t.children(path).forEach((id, n) -> { if (n.number() != 0) all.put(id, tidy(n.number())); });
        return all;
    }

    private static String full(String text) { return text.isEmpty() ? null : text; }

    private static String camel(String name) {
        StringBuilder all = new StringBuilder();
        for (String word : name.split("_")) if (!word.isEmpty()) all.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        return all.toString();
    }
}
