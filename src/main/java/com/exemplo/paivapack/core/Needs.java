package com.exemplo.paivapack.core;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** O que o jogador precisa ter para usar um item, como a lista oficial conta. Guardado em um texto: "slayer zombie 7;hotm 5". */
public final class Needs {
    private static final List<String> MEDALS = List.of("BRONZE", "SILVER", "GOLD", "DIAMOND");

    private Needs() { }

    static String read(JsonReader in) throws IOException {
        if (in.peek() != JsonToken.BEGIN_ARRAY) {
            in.skipValue();
            return "";
        }
        List<String> all = new ArrayList<>();
        in.beginArray();
        while (in.hasNext()) {
            Map<String, String> one = new HashMap<>();
            if (in.peek() != JsonToken.BEGIN_OBJECT) {
                in.skipValue();
                continue;
            }
            in.beginObject();
            while (in.hasNext()) {
                String name = in.nextName();
                if (in.peek() == JsonToken.STRING || in.peek() == JsonToken.NUMBER) one.put(name, in.nextString());
                else in.skipValue();
            }
            in.endObject();
            String text = switch (one.getOrDefault("type", "")) {
                case "SLAYER" -> "slayer " + one.get("slayer_boss_type") + " " + one.get("level");
                case "HEART_OF_THE_MOUNTAIN" -> "hotm " + one.get("tier");
                case "SKILL" -> "skill " + one.getOrDefault("skill", "").toLowerCase(java.util.Locale.ROOT) + " " + one.get("level");
                case "DUNGEON_SKILL" -> "cata " + one.get("level");
                case "TROPHY_FISHING" -> "trophy " + one.getOrDefault("trophy_type", "LAVA") + " " + one.get("reward");
                default -> "";
            };
            if (!text.isEmpty() && !text.contains("null")) all.add(text);
        }
        in.endArray();
        return String.join(";", all);
    }

    /** Para o jogador ler: "Zombie Slayer 7". */
    public static String label(String needs) {
        List<String> all = new ArrayList<>();
        for (String one : needs.split(";")) {
            String[] p = one.split(" ");
            switch (p[0]) {
                case "slayer" -> all.add(ItemNames.of(p[1]) + " Slayer " + p[2]);
                case "hotm" -> all.add("HOTM " + p[1]);
                case "skill" -> all.add(ItemNames.of(p[1]) + " " + p[2]);
                case "cata" -> all.add("Catacombs " + p[1]);
                case "trophy" -> all.add("Trophy Fishing " + ItemNames.of(p[2]));
                default -> { }
            }
        }
        return String.join(", ", all);
    }

    /** @return se o perfil mostra que falta algo; o que ele não conta não é dado como falta */
    public static boolean missing(String needs, Tree member) {
        for (String one : needs.split(";")) {
            String[] p = one.split(" ");
            boolean lacks = switch (p[0]) {
                case "slayer" -> member.at("stats.slayer.bosses").exists() && member.number("stats.slayer.bosses." + p[1] + ".level") < Digits.whole(p[2]);
                case "hotm" -> member.at("stats.mining.hotmLevel").exists() && member.number("stats.mining.hotmLevel") < Digits.whole(p[1]);
                case "skill" -> member.at("stats.skills.levels." + p[1]).exists() && member.number("stats.skills.levels." + p[1] + ".level") < Digits.whole(p[2]);
                case "cata" -> member.at("stats.dungeons.catacombsLevel").exists() && member.number("stats.dungeons.catacombsLevel") < Digits.whole(p[1]);
                case "trophy" -> {
                    int has = MEDALS.indexOf(member.text("stats.fishing.trophyRank").toUpperCase(java.util.Locale.ROOT));
                    yield p[1].equals("LAVA") && member.at("stats.fishing.trophyRank").exists() && has < MEDALS.indexOf(p[2]);
                }
                default -> false;
            };
            if (lacks) return true;
        }
        return false;
    }
}
