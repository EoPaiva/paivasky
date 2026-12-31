package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/** Um texto que carrega as opções de uma pessoa para outra. Vem de fora: nada nele é confiável, e o que ele não conhece é ignorado. */
public final class OptionCode {
    private static final String HEAD = "PAIVASKY1:";
    /** O maior que um código aberto pode ser; muito acima do que um de verdade usa. */
    private static final int LIMIT = 256 * 1024;
    /** O visual. Nenhum destes campos guarda nome, comando, mensagem ou lugar por onde o jogador passou. */
    private static final List<String> LOOKS = List.of("panels", "looks", "map", "debug", "marks", "solvers", "grindRange", "sizes", "fades", "tints", "menuDark", "chestDark", "chestLines", "chestColor", "textShadow", "alertTime", "alertHeight",
            "panelBackground", "panelGlass", "chatSize", "chatWide", "chatTall", "darkness", "backgroundFps");
    private static final Gson GSON = new Gson();

    /** @param on o que ligar e desligar @param look o visual, ainda sem conferir */
    public record Read(Map<String, Boolean> on, JsonObject look) {
        /** Passa o visual para as opções em uso. O que não servir fica como estava. */
        public void dress(Config config) {
            for (String field : LOOKS) {
                if (!look.has(field)) continue;
                JsonObject one = new JsonObject();
                one.add(field, look.get(field));
                try {
                    Config from = GSON.fromJson(one, Config.class);
                    from.fill(); // os limites de cada tamanho
                    var f = Config.class.getField(field);
                    f.set(config, f.get(from));
                } catch (JsonParseException | ReflectiveOperationException | IllegalArgumentException e) {
                    // este pedaço veio estragado; os outros ainda servem
                }
            }
            config.fill();
        }
    }

    private OptionCode() { }

    /** @param rows os nomes de linha fixos de cada painel: os outros podem ser nomes de jogadores, e não saem daqui */
    public static String write(Config config, Map<String, Boolean> on, Map<String, Set<String>> rows) {
        JsonObject all = new JsonObject();
        all.add("on", GSON.toJsonTree(on));
        JsonObject tree = GSON.toJsonTree(config).getAsJsonObject();
        JsonObject look = new JsonObject();
        for (String field : LOOKS) if (tree.has(field)) look.add(field, tree.get(field));
        Map<String, PanelLook> looks = new LinkedHashMap<>();
        config.looks.forEach((id, one) -> {
            PanelLook copy = GSON.fromJson(GSON.toJson(one), PanelLook.class);
            copy.keep(rows.getOrDefault(id, Set.of()));
            looks.put(id, copy);
        });
        look.add("looks", GSON.toJsonTree(looks));
        all.add("look", look);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (var out = new DeflaterOutputStream(bytes)) {
            out.write(all.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return HEAD + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
    }

    /** @return nulo se o texto não é um código */
    public static Read read(String text) {
        String code = text == null ? "" : text.strip();
        if (!code.startsWith(HEAD) || code.length() > LIMIT) return null;
        try (var in = new InflaterInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(code.substring(HEAD.length()))))) {
            byte[] open = in.readNBytes(LIMIT + 1);
            if (open.length > LIMIT) return null;
            JsonObject all = JsonParser.parseString(new String(open, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, Boolean> on = new LinkedHashMap<>();
            all.getAsJsonObject("on").entrySet().forEach(e -> {
                if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isBoolean()) on.put(e.getKey(), e.getValue().getAsBoolean());
            });
            return new Read(on, all.getAsJsonObject("look"));
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
