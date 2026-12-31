package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.core.Words;

/** As páginas do menu, cada uma com o item que a lembra. */
enum Category {
    KEYS("Atalhos", "Shortcuts", "tripwire_hook"), COMMANDS("Comandos", "Commands", "writable_book"), CHAT("Chat", "Chat", "oak_sign"),
    INVENTORY("Inventário", "Inventory", "chest"), DUNGEON("Dungeon", "Dungeon", "bone"), SOLVERS("Dungeon Solvers", "Dungeon Solvers", "sea_lantern"),
    COMBAT("Combate", "Combat", "diamond_sword"), MINING("Mineração", "Mining", "diamond_pickaxe"),
    FISHING("Pesca", "Fishing", "cod"), FARMING("Fazenda", "Farming", "wheat"),
    FORAGING("Floresta e caça", "Foraging", "iron_axe"), RIFT("Rift", "Rift", "ender_eye"),
    EVENTS("Eventos", "Events", "cake"),
    PETS("Pets", "Pets", "lead"), SCREEN("Tela", "Screen", "painting"),
    PERFORMANCE("Desempenho", "Performance", "redstone");

    private final String portuguese;
    private final String english;
    final String icon;

    Category(String portuguese, String english, String icon) {
        this.portuguese = portuguese;
        this.english = english;
        this.icon = icon;
    }

    String label() { return Words.t(portuguese, english); }
}
