package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import java.util.Set;

/** Os painéis que aparecem juntos. O editor mostra um grupo por vez, com os gerais apagados ao fundo. */
enum PanelGroup {
    GENERAL, DUNGEON("dungeon", "dungeons", "pontos", "tempos", "mapa", "marcos", "dragoes", "shield", "vida", "setimo", "terminais", "sangue", "gelo", "mascaras", "bausdarun", "runs"),
    COMBAT("slayer", "slayertempos", "boss", "medidor", "bestiario", "end", "crimson", "pedidos", "diana", "arachne", "fantasmas", "efeitos", "kuudra"),
    MINING("po", "forja", "comissoes", "mineshaft", "corpos", "portal", "escavacao", "tuneis", "nucleus", "pecas", "tesouros", "rei", "scatha", "ferramenta", "gecko", "pickobulus", "flowstate", "melhorbloco", "dwarven", "hollows", "lucromina", "eventominas", "hotm"),
    FISHING("pesca", "pescalucro", "tempopesca", "trofeus", "raras", "chefesmar", "dourado"), FARMING("colheita", "garden", "concurso", "visitantes", "pragas", "trapper"),
    FORAGING("arvore", "floresta", "caca", "fusao", "laco", "safari", "crux"), EVENTS("rift", "ovos", "halloween", "presentes", "frutas", "bingo", "almas", "enigma", "reliquias");

    private final Set<String> ids;

    PanelGroup(String... ids) { this.ids = Set.of(ids); }

    static PanelGroup of(String id) {
        for (PanelGroup g : values()) if (g.ids.contains(id)) return g;
        return GENERAL;
    }

    String label() {
        return switch (this) {
            case GENERAL -> t("Sempre", "Always");
            case DUNGEON -> "Dungeon";
            case COMBAT -> t("Combate", "Combat");
            case MINING -> t("Mineração", "Mining");
            case FISHING -> t("Pesca", "Fishing");
            case FARMING -> t("Fazenda", "Farming");
            case FORAGING -> t("Floresta", "Foraging");
            case EVENTS -> t("Rift e eventos", "Rift and events");
        };
    }
}
