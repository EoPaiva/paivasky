package com.exemplo.paivapack.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Pergunta ao Modrinth se há versão nova dos mods instalados. Só vai a impressão digital de cada arquivo, a versão do jogo e o carregador. */
public final class ModNews {
    /** @param page onde ler as mudanças e baixar */
    public record News(String version, String page) { }

    public static final String URL = "https://api.modrinth.com/v2/version_files/update";

    private ModNews() { }

    public static String question(Collection<String> hashes, String game) {
        JsonObject ask = new JsonObject();
        JsonArray all = new JsonArray();
        hashes.forEach(all::add);
        ask.add("hashes", all);
        ask.addProperty("algorithm", "sha512");
        ask.add("loaders", list("fabric"));
        ask.add("game_versions", list(game));
        return ask.toString();
    }

    private static JsonArray list(String only) {
        JsonArray one = new JsonArray();
        one.add(only);
        return one;
    }

    /** @return de cada arquivo que o Modrinth conhece, a versão nova; nulo se a instalada já é a mais nova. Quem não está na resposta não está no Modrinth */
    public static Map<String, News> read(String answer) {
        Map<String, News> found = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> e : JsonParser.parseString(answer).getAsJsonObject().entrySet()) {
            JsonObject v = e.getValue().getAsJsonObject();
            boolean same = false;
            for (JsonElement f : v.getAsJsonArray("files")) same |= f.getAsJsonObject().getAsJsonObject("hashes").get("sha512").getAsString().equalsIgnoreCase(e.getKey());
            String project = v.get("project_id").getAsString(), id = v.get("id").getAsString();
            // O endereço é montado aqui: nada que venha na resposta pode levar o jogador a outro site
            boolean clean = project.matches("\\w+") && id.matches("\\w+");
            found.put(e.getKey(), same || !clean ? null : new News(v.get("version_number").getAsString(), "https://modrinth.com/project/" + project + "/version/" + id));
        }
        return found;
    }
}
