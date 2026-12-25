package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

/** O que o jogador pode aumentar ou diminuir de uma vez, em relação ao tamanho normal. */
public enum Size {
    PANELS, MENUS, BOARDS, ITEMS, TOOLTIPS, SLOTS, CARDS, ALERTS, VITALS, LABELS, TAB, DEBUG;

    public static final double LEAST = 0.5;
    public static final double MOST = 2;

    public String label() {
        return switch (this) {
            case PANELS -> t("Todos os painéis", "All panels");
            case MENUS -> t("Telas do mod", "Mod screens");
            case BOARDS -> t("Lista ao lado dos baús", "List beside chests");
            case ITEMS -> t("Todos os itens ao lado", "All items list");
            case TOOLTIPS -> t("Rodapé dos itens", "Item footer");
            case SLOTS -> t("Números nos espaços", "Numbers on slots");
            case CARDS -> t("Pulo, mochila e roupas", "Leap, backpack and wardrobe");
            case ALERTS -> t("Avisos", "Alerts");
            case VITALS -> t("Vida e mana", "Health and mana");
            case LABELS -> t("Nomes no mundo", "Names in the world");
            case TAB -> t("Lista do Tab", "Tab list");
            case DEBUG -> "F3";
        };
    }
}
