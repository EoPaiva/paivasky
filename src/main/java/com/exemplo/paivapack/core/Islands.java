package com.exemplo.paivapack.core;

/** O nome de cada ilha. A Gold Mine foi refeita em dezembro de 2026 e virou Golemforge; o que foi salvo antes ainda traz o nome velho. */
final class Islands {
    private Islands() { }

    static String name(String area) { return area.equals("Gold Mine") ? "Golemforge" : area; }
}
