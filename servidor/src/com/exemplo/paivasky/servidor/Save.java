package com.exemplo.paivasky.servidor;

import com.exemplo.paivapack.core.Tree;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Um perfil do SkyBlock como o Hypixel manda, só com o jogador pedido inteiro. Dos outros do co-op fica o que é somado por todos. */
final class Save {
    /** @param active falso para quem saiu ou ainda não aceitou o convite */
    record Mate(String id, boolean active) { }

    String id = "";
    String name = "";
    String mode = "";
    boolean selected;
    double bank;
    boolean hasBank;
    int moreMinions;
    Tree member = Tree.NOTHING;
    final List<Mate> mates = new ArrayList<>();
    final Map<String, Double> collections = new LinkedHashMap<>();
    final Set<String> minions = new HashSet<>();

    /**
     * Lê um perfil de cada vez: a resposta inteira pode passar de 20 MB, e o servidor é pequeno.
     *
     * @param player o código do jogador, sem traços
     */
    static void read(Reader from, String player, Consumer<Save> each) throws IOException, Answer {
        JsonReader in = new JsonReader(from);
        in.beginObject();
        while (in.hasNext()) {
            if (!in.nextName().equals("profiles") || in.peek() != JsonToken.BEGIN_ARRAY) {
                in.skipValue();
                continue;
            }
            in.beginArray();
            while (in.hasNext()) {
                Save s = one(in, player);
                if (s.member.exists()) each.accept(s);
            }
            in.endArray();
        }
        in.endObject();
    }

    private static Save one(JsonReader in, String player) throws IOException {
        Save s = new Save();
        in.beginObject();
        while (in.hasNext()) {
            switch (in.nextName()) {
                case "profile_id" -> s.id = text(in);
                case "cute_name" -> s.name = text(in);
                case "game_mode" -> s.mode = text(in);
                case "selected" -> s.selected = tree(in).yes("");
                case "banking" -> {
                    Tree bank = tree(in);
                    s.hasBank = bank.at("balance").exists();
                    s.bank = bank.number("balance");
                }
                case "community_upgrades" -> {
                    for (Tree up : tree(in).list("upgrade_states")) {
                        if (up.text("upgrade").equals("minion_slots")) s.moreMinions = Math.max(s.moreMinions, (int) up.whole("tier"));
                    }
                }
                case "members" -> s.members(in, player);
                default -> in.skipValue();
            }
        }
        in.endObject();
        return s;
    }

    private void members(JsonReader in, String player) throws IOException {
        if (in.peek() != JsonToken.BEGIN_OBJECT) {
            in.skipValue();
            return;
        }
        in.beginObject();
        while (in.hasNext()) {
            String who = in.nextName().replace("-", "");
            Tree m = who.equals(player) ? tree(in) : little(in);
            if (who.equals(player)) member = m;
            Tree about = m.at("profile");
            boolean invited = about.at("coop_invitation").exists() && !about.yes("coop_invitation.confirmed");
            mates.add(new Mate(who, !about.at("deletion_notice").exists() && !invited));
            m.children("collection").forEach((what, n) -> collections.merge(what, n.number(), Double::sum));
            m.list("player_data.crafted_generators").forEach(g -> minions.add(g.text()));
        }
        in.endObject();
    }

    /** De quem não foi pedido só passam as coleções, os minions e se ainda está no perfil. */
    private static Tree little(JsonReader in) throws IOException {
        var kept = new com.google.gson.JsonObject();
        if (in.peek() != JsonToken.BEGIN_OBJECT) {
            in.skipValue();
            return Tree.NOTHING;
        }
        in.beginObject();
        while (in.hasNext()) {
            String name = in.nextName();
            if (name.equals("collection") || name.equals("profile")) kept.add(name, JsonParser.parseReader(in));
            else if (name.equals("player_data") && in.peek() == JsonToken.BEGIN_OBJECT) {
                var data = new com.google.gson.JsonObject();
                in.beginObject();
                while (in.hasNext()) {
                    if (in.nextName().equals("crafted_generators")) data.add("crafted_generators", JsonParser.parseReader(in));
                    else in.skipValue();
                }
                in.endObject();
                kept.add(name, data);
            } else in.skipValue();
        }
        in.endObject();
        return new Tree(kept);
    }

    private static Tree tree(JsonReader in) {
        JsonElement e = JsonParser.parseReader(in);
        return new Tree(e);
    }

    private static String text(JsonReader in) { return tree(in).text(); }
}
