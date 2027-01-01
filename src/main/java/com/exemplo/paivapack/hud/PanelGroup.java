package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import java.util.Set;

/** Os painéis que aparecem juntos. O editor mostra um grupo por vez, com os gerais apagados ao fundo. */
enum PanelGroup {
    GENERAL, DUNGEON("dungeon", "dungeons", "pontos", "tempos", "mapa", "marcos", "dragoes", "shield", "vida", "setimo", "terminais", "sangue", "gelo", "mascaras", "bausdarun", "runs"),
    COMBAT("slayer", "slayertempos", "boss", "medidor", "bestiario", "end", "crimson", "pedidos", "diana", "arachne", "fantasmas", "efeitos", "kuudra"),
    MINING("po", "forja", "comissoes", "mineshaft", "corpos", "portal", "escavacao", "tuneis", "nucleus", "pecas", "tesouros", "rei", "scatha", "ferramenta", "gecko", "pickobulus", "flowstate", "melhorbloco", "dwarven", "hollows", "lucromina", "eventominas", "hotm"),
    FISHING("pesca", "pescalucro", "tempopesca", "trofeus", "raras", "chefesmar", "dourado", "xppesca", "rarasilha", "festival"), FARMING("colheita", "garden", "concurso", "visitantes", "pragas", "trapper"),
    FORAGING("arvore", "floresta", "caca", "fusao", "laco", "safari", "safarifalta", "safariobj", "safaricapturas", "safaritempos", "safaribrilho", "safarihotspot", "safariespera", "safariscrappy", "safaripaga", "doom", "miria", "colmeias", "crux"), EVENTS("rift", "ovos", "halloween", "presentes", "frutas", "bingo", "almas", "enigma", "reliquias");

    private final Set<String> ids;

    PanelGroup(String... ids) { this.ids = Set.of(ids); }

    static PanelGroup of(String id) {
        for (PanelGroup g : values()) if (g.ids.contains(id)) return g;
        return GENERAL;
    }

    /** Os de sempre falam de coisas diferentes: cada um tem o seu desenho. */
    static String icon(String id) {
        return switch (id) {
            case "relogio", "cronometros", "esperas", "mascaras", "tempos", "setimo", "eventos" -> "clock";
            case "carteira", "metas", "sessao", "lucromina", "pescalucro", "corpos" -> "gold_ingot";
            case "ordens" -> "bazaar";
            case "itens" -> "chest";
            case "montar" -> "crafting_table";
            case "minions" -> "island";
            case "grupo", "classes", "carry" -> "armor";
            case "colecao" -> "painting";
            case "skill", "estado", "xppesca" -> "experience_bottle";
            case "servidor", "lobby" -> "hub";
            case "corrida" -> "feather";
            case "mapa", "hollows", "dwarven" -> "filled_map";
            case "bausdarun", "tesouros" -> "chest";
            case "garden", "visitantes" -> "garden";
            case "safari", "safarifalta", "safariobj", "safaricapturas", "safaritempos", "safaribrilho", "safarihotspot", "safariespera", "safariscrappy", "safaripaga", "doom" -> "lead";
            case "miria", "colmeias" -> "bee_nest";
            case "gravacao" -> "spyglass";
            default -> of(id).icon();
        };
    }

    /** A cor da moldura e do título: a do assunto, e ouro no que é dinheiro. */
    static int color(String id) {
        return switch (id) {
            case "metas", "lucromina", "pescalucro", "corpos", "carteira", "bausdarun", "ordens", "minions", "sessao" -> 0xFFC04D;
            default -> switch (of(id)) {
                case GENERAL -> 0xBFAEFF;
                case DUNGEON -> 0xFF9466;
                case COMBAT -> 0xFF7F8C;
                case MINING -> 0x5FD9EA;
                case FISHING -> 0x74B4FF;
                case FARMING -> 0xF5DA6A;
                case FORAGING -> 0x86DE84;
                case EVENTS -> 0xF097EC;
            };
        };
    }

    String icon() {
        return switch (this) {
            case GENERAL -> "nether_star";
            case DUNGEON -> "bone";
            case COMBAT -> "diamond_sword";
            case MINING -> "diamond_pickaxe";
            case FISHING -> "cod";
            case FARMING -> "wheat";
            case FORAGING -> "iron_axe";
            case EVENTS -> "ender_eye";
        };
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
