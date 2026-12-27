package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Como cada item do SkyBlock era antes de o servidor ter um pacote de texturas. O item que o servidor manda hoje costuma ser um papel com
 * outro desenho por cima, então o item de base não serve. A tabela e as formas que mudam vêm do PackDisabler, de Noamm e jcnlk (GPL-3.0).
 */
public final class OldLooks {
    public static final String PACK = "hypixel_skyblock";

    /** @param item o código do Minecraft, sem o "minecraft:" @param head o desenho da cabeça, ou vazio */
    public record Look(String item, String head) { }

    private static final Map<String, String> SHOVELS = Map.of("carnival_shovel_iron", "iron_shovel", "carnival_shovel_gold", "golden_shovel", "carnival_shovel_diamond", "diamond_shovel");
    private static final List<String> GOLD = List.of("FIREDUST_DAGGER", "BURSTFIRE_DAGGER", "HEARTFIRE_DAGGER", "STARRED_HEARTFIRE_DAGGER");
    private static final List<String> DIAMOND = List.of("MAWDUST_DAGGER", "BURSTMAW_DAGGER", "HEARTMAW_DAGGER", "STARRED_HEARTMAW_DAGGER");
    private static final List<String> KATANAS = List.of("VOIDEDGE_KATANA", "VORPAL_KATANA", "ATOMSPLIT_KATANA", "STARRED_ATOMSPLIT_KATANA");
    /** Os arquivos do pacote que mudam as cores do texto do jogo inteiro. */
    private static final List<String> COLORS = List.of("shaders/core/text.vsh", "shaders/core/rendertype_text.vsh", "shaders/core/rendertype_text_intensity.vsh", "shaders/core/rendertype_text_see_through.vsh",
            "shaders/core/rendertype_text_intensity_see_through.vsh", "shaders/include/color_util.glsl", "shaders/include/modify_vanilla_color.glsl");

    private static final class Table {
        static final Map<String, Look> ALL = read();
    }

    private OldLooks() { }

    private static Map<String, Look> read() {
        Map<String, Look> all = new HashMap<>(2800);
        try (var in = new BufferedReader(new InputStreamReader(OldLooks.class.getResourceAsStream("/assets/paivapack/dados/aparencia.txt"), StandardCharsets.UTF_8))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                String[] p = line.split("\t", -1);
                if (p.length >= 2) all.put(p[0], new Look(p[1], p.length > 2 ? p[2] : ""));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return all;
    }

    /**
     * O desenho antigo deste item, ou nulo quando não se conhece um: aí é melhor ficar com o do servidor do que virar um papel.
     *
     * @param listed o mesmo item na lista oficial, ou nulo
     */
    public static Look of(String id, Catalog.Entry listed) {
        String key = id.replace(':', '-');
        Look known = Table.ALL.get(key);
        if (known != null && (!known.item.equals("player_head") || !known.head.isEmpty())) return known;
        if (listed == null) return null;
        if (!listed.skin().isEmpty()) return new Look("player_head", listed.skin());
        return listed.material().isEmpty() || listed.material().equals("PAPER") ? null : new Look("", "");
    }

    /**
     * Os poucos itens que trocam de desenho conforme o uso.
     *
     * @param model o desenho que o servidor mandou @param attuned o modo da adaga @param fungi o modo da Fungi Cutter @param cooling se ele está em espera
     * @return o código do item, ou vazio se ele não muda
     */
    public static String form(String id, String model, int attuned, String fungi, boolean cooling) {
        if (id.equals("CARNIVAL_SHOVEL")) return SHOVELS.getOrDefault(model.substring(model.lastIndexOf('/') + 1), "");
        if (GOLD.contains(id)) return attuned == 1 ? "golden_sword" : "";
        if (DIAMOND.contains(id)) return attuned == 3 ? "diamond_sword" : "";
        if (KATANAS.contains(id)) return cooling ? "golden_sword" : "";
        if (!id.startsWith("FUNGI_CUTTER")) return "";
        return fungi.equals("RED") ? "red_mushroom" : fungi.equals("BROWN") ? "brown_mushroom" : "";
    }

    public static boolean katana(String id) { return KATANAS.contains(id); }

    /** Os arquivos do próprio Minecraft que o pacote troca e que voltam ao normal: cores do texto, dicas e barra de armadura. */
    public static boolean covers(String path) { return path.startsWith("textures/gui/") || COLORS.contains(path); }
}
