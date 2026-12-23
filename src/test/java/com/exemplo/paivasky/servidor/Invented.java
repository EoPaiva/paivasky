package com.exemplo.paivasky.servidor;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

/** Um jogador inventado, no formato em que o Hypixel responde. */
final class Invented {
    static final String PLAYER = "11111111111111111111111111111111";
    static final String MATE = "22222222222222222222222222222222";
    static final String GONE = "33333333333333333333333333333333";
    static final String SAVE = "aaaaaaaa-0000-0000-0000-000000000001";
    static final String OTHER = "aaaaaaaa-0000-0000-0000-000000000002";

    private Invented() { }

    static Map<String, Object> item(String id, int count, String name, List<String> lore, Map<String, Object> extra) {
        var tag = new java.util.LinkedHashMap<String, Object>(extra);
        tag.put("id", id);
        return Map.of("id", (short) 276, "Count", (byte) count, "Damage", (short) 0,
                "tag", Map.of("display", Map.of("Name", name, "Lore", lore), "ExtraAttributes", tag));
    }

    /** O inventário fechado, como vem na resposta. */
    static String pack(List<Map<String, Object>> items) { return pack(Map.of("i", items)); }

    static String pack(Map<String, Object> root) {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(new GZIPOutputStream(bytes))) {
            out.writeByte(10);
            out.writeUTF("");
            write(out, root);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return Base64.getEncoder().encodeToString(bytes.toByteArray());
    }

    private static int type(Object o) {
        return switch (o) {
            case Byte b -> 1;
            case Short s -> 2;
            case Integer i -> 3;
            case Long l -> 4;
            case Double d -> 6;
            case byte[] b -> 7;
            case String s -> 8;
            case List<?> l -> 9;
            case Map<?, ?> m -> 10;
            default -> throw new IllegalArgumentException(o.toString());
        };
    }

    private static void write(DataOutputStream out, Object o) throws IOException {
        switch (o) {
            case Byte b -> out.writeByte(b);
            case Short s -> out.writeShort(s);
            case Integer i -> out.writeInt(i);
            case Long l -> out.writeLong(l);
            case Double d -> out.writeDouble(d);
            case byte[] b -> { out.writeInt(b.length); out.write(b); }
            case String s -> out.writeUTF(s);
            case List<?> l -> {
                out.writeByte(l.isEmpty() ? 0 : type(l.getFirst()));
                out.writeInt(l.size());
                for (Object each : l) write(out, each);
            }
            case Map<?, ?> m -> {
                for (var e : m.entrySet()) {
                    out.writeByte(type(e.getValue()));
                    out.writeUTF((String) e.getKey());
                    write(out, e.getValue());
                }
                out.writeByte(0);
            }
            default -> throw new IllegalArgumentException(o.toString());
        }
    }

    static String bag(List<Map<String, Object>> items) { return "{\"type\":0,\"data\":\"" + pack(items) + "\"}"; }

    static String profiles() {
        String inventory = bag(List.of(
                item("HYPERION", 1, "§dHeroic Hyperion", List.of("§7Damage: §c+300", "§d§lMYTHIC DUNGEON SWORD"),
                        Map.of("rarity_upgrades", 1, "hot_potato_count", 15, "enchantments", Map.of("sharpness", 7), "ability_scroll", List.of("IMPLOSION_SCROLL"),
                                "gems", Map.of("SAPPHIRE_0", Map.of("quality", "PERFECT", "uuid", "x")), "bytes", new byte[] {1, 2})),
                Map.of(), item("ENCHANTED_DIAMOND", 64, "§aEnchanted Diamond", List.of("§a§lUNCOMMON"), Map.of()),
                item("ENCHANTED_DIAMOND", 32, "§aEnchanted Diamond", List.of("§a§lUNCOMMON"), Map.of()),
                item("PET_SKIN_SHEEP", 2, "§5Sheep Skin", List.of("§eapply this skin!", "§5§lEPIC COSMETIC"), Map.of()),
                item("SKYBLOCK_MENU", 1, "§aMenu", List.of("§8§l* §8Co-op Soulbound §8§l*"), Map.of())));
        String armor = bag(List.of(item("NECRON_BOOTS", 1, "§6Boots", List.of(), Map.of("hot_potato_count", 10)), Map.of(),
                item("NECRON_CHESTPLATE", 1, "§6Chestplate", List.of(), Map.of()), Map.of()));
        String talismans = bag(List.of(item("SPEED_TALISMAN", 1, "§fSpeed Talisman", List.of("§f§lCOMMON ACCESSORY"), Map.of())));
        String piece = bag(List.of(item("LAVA_SHELL_NECKLACE", 1, "§5Necklace", List.of(), Map.of())));
        return """
            {"success":true,"profiles":[
             {"profile_id":"%s","cute_name":"Mango","selected":false,"game_mode":"ironman","members":{"%s":{"leveling":{"experience":100},"player_data":{"experience":{}}}}},
             {"profile_id":"%s","cute_name":"Kiwi","selected":true,"banking":{"balance":1500000.5,"transactions":[{"initiator_name":"Outra Pessoa","amount":9}]},
              "community_upgrades":{"upgrade_states":[{"upgrade":"minion_slots","tier":1},{"upgrade":"minion_slots","tier":3},{"upgrade":"island_size","tier":9}]},
              "members":{
               "%s":{"collection":{"WHEAT":40,"DIAMOND":7},"player_data":{"crafted_generators":["WHEAT_2","COAL_1"],"last_death":5},"profile":{},"inventory":{"inv_contents":{"data":"segredo"}}},
               "%s":{"collection":{"WHEAT":1000},"profile":{"deletion_notice":{"timestamp":5}}},
               "%s":{
                "profile":{"first_join":1600000000000,"bank_account":2500,"cookie_buff_active":true},"leveling":{"experience":25050,"completions":{"NUCLEUS_RUNS":4}},
                "currencies":{"coin_purse":1234.5,"motes_purse":50,"essence":{"WITHER":{"current":900}}},"fairy_soul":{"total_collected":240},
                "player_data":{"experience":{"SKILL_FARMING":200000000,"SKILL_MINING":100,"SKILL_RUNECRAFTING":100,"SKILL_TAMING":0},"crafted_generators":["WHEAT_1","WHEAT_2","WHEAT_11"]},
                "jacobs_contest":{"perks":{"farming_level_cap":4},"contests":{"a":{"claimed_medal":"gold"},"b":{"claimed_medal":"gold"},"c":{}}},
                "slayer":{"slayer_bosses":{"zombie":{"xp":1500,"boss_kills_tier_0":3,"boss_kills_tier_4":2},"wolf":{"claimed_levels":{}}}},
                "pets_data":{"pets":[{"type":"SHEEP","tier":"LEGENDARY","exp":700,"active":true,"heldItem":null},{"type":"BEE","tier":"EPIC","exp":1e9,"heldItem":"PET_ITEM_TIER_BOOST","skin":"BEE_X","candyUsed":3},
                  {"type":"GOLDEN_DRAGON","tier":"LEGENDARY","exp":1e9}]},
                "collection":{"WHEAT":60,"DIAMOND":3},"bestiary":{"kills":{"pest_mite_1":40,"last_killed_mob":"zombie_1"},"deaths":{},"milestone":{"last_claimed_milestone":2}},
                "dungeons":{"selected_dungeon_class":"mage","secrets":500,"player_classes":{"mage":{"experience":50}},"dungeon_types":{"catacombs":{"experience":175,"tier_completions":{"0":1,"7":60,"total":61},
                  "fastest_time_s_plus":{"7":300000}},"master_catacombs":{"tier_completions":{"7":20}}}},
                "mining_core":{"powder_mithril":1000,"powder_spent_mithril":900,"powder_spent_mithril_2":400,"crystals":{"jade_crystal":{"state":"FOUND","total_placed":2}}},
                "skill_tree":{"selected_skill_tree_slot":{"mining":2},"selected_ability":{"mining":"pickobulus","mining_2":"maniac_miner"},"experience":{"mining":3500},
                  "nodes":{"mining":{"mole":9},"mining_2":{"mole":5,"toggle_mole":false,"core_of_the_mountain":3}}},
                "foraging_core":{"whispers":{"forest":{"total":500,"1":{"spent":120}},"desert":{"total":0}}},
                "foraging":{"songs":{"harp":{"selected_song":"x","song_hymn_joy_best_completion":0.5,"song_hymn_joy_perfect_completions":1}}},
                "nether_island_player_data":{"selected_faction":"mages","dojo":{"dojo_points_mob_kb":850,"dojo_time_mob_kb":3},"kuudra_completed_tiers":{"none":5,"highest_wave_none":7}},
                "trophy_fish":{"rewards":[1,2],"total_caught":9,"blobfish":4,"blobfish_gold":4,"last_caught":"blobfish/gold"},"player_stats":{"kills":{"total":10,"zombie":6,"wolf":4},"deaths":{"total":1},"items_fished":{"total":3}},
                "events":{"easter":{"chocolate":5,"chocolate_level":3,"rabbits":{"zorro":1,"collected_eggs":{"breakfast":1}}}},"objectives":{"tutorial":["commission_milestone_reward_mining_xp_tier_2"]},
                "accessory_bag_storage":{"highest_magical_power":700,"selected_power":"silky"},
                "inventory":{"inv_contents":%s,"inv_armor":%s,"bag_contents":{"talisman_bag":%s},"backpack_contents":{"10":%s,"2":%s},"sacks_counts":{"WHEAT":10,"COAL":0}},
                "loadout":{"equipment":{"10":{"id":10,"EQUIPMENT_SLOT_2":%s}}}
               }}}]}""".formatted(OTHER, PLAYER, SAVE, MATE, GONE, PLAYER.replaceFirst("^(.{8})(.{4})(.{4})(.{4})", "$1-$2-$3-$4-"), inventory, armor, talismans, piece, piece, piece);
    }

    static final String GARDEN = """
        {"success":true,"garden":{"garden_experience":300,"unlocked_plots_ids":["a","b"],"commission_data":{"total_completed":12,"unique_npcs_served":5},
         "resources_collected":{"WHEAT":100,"INK_SACK:3":5},"crop_upgrade_levels":{"WHEAT":2},"composter_data":{"upgrades":{"speed":3}}}}""";
    static final String GUEST = """
        {"success":true,"player":{"displayname":"Paiva","newPackageRank":"MVP_PLUS","rankPlusColor":"GOLD","achievements":{"skyblock_treasure_hunter":777},"socialMedia":{"links":{"DISCORD":"privado"}}}}""";
}
