package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A raridade fica em uma linha em maiúsculas, no fim da descrição do item. */
public final class Rarity {
    private static final Pattern LINE = Pattern.compile("(?:a )?(?:SHINY )?(?:VERY )?"
            + "(COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SPECIAL|SUPREME|ULTIMATE)(?: [A-Z ]+?)?(?: a)?");
    private static final Map<String, Integer> COLORS = Map.of("COMMON", 0xFFFFFF, "UNCOMMON", 0x55FF55, "RARE", 0x5555FF,
            "EPIC", 0xAA00AA, "LEGENDARY", 0xFFAA00, "MYTHIC", 0xFF55FF, "DIVINE", 0x55FFFF, "SPECIAL", 0xFF5555,
            "SUPREME", 0xAA0000, "ULTIMATE", 0xAA0000);

    private Rarity() { }

    /** -1 se o item não tem raridade. */
    public static int color(List<String> lore) {
        for (String line : lore.reversed()) {
            Matcher m = LINE.matcher(line.strip());
            if (m.matches()) return COLORS.get(m.group(1));
        }
        return -1;
    }

    /** A inicial da raridade que tem esta cor; vazia se nenhuma tem. */
    public static String letter(int color) {
        return switch (color) {
            case 0xFFFFFF -> "C";
            case 0x55FF55 -> "U";
            case 0x5555FF -> "R";
            case 0xAA00AA -> "E";
            case 0xFFAA00 -> "L";
            case 0xFF55FF -> "M";
            case 0x55FFFF -> "D";
            case 0xFF5555 -> "S";
            case 0xAA0000 -> "SS";
            default -> "";
        };
    }

    /** A cor do jogo, como ele a escreve no texto. */
    public static String code(String tier) {
        return switch (tier) {
            case "UNCOMMON" -> "§a";
            case "RARE" -> "§9";
            case "EPIC" -> "§5";
            case "LEGENDARY" -> "§6";
            case "MYTHIC" -> "§d";
            case "DIVINE" -> "§b";
            case "SPECIAL" -> "§c";
            case "SUPREME", "ULTIMATE" -> "§4";
            default -> "§f";
        };
    }

    /** A cor de uma raridade pelo nome dela, em tons que se leem bem sobre o fundo escuro das nossas telas. */
    public static int soft(String tier) {
        return switch (tier.toUpperCase(java.util.Locale.ROOT)) {
            case "UNCOMMON" -> 0x9BE8BF;
            case "RARE" -> 0x8FA8FF;
            case "EPIC" -> 0xC58BE8;
            case "LEGENDARY" -> 0xFFD58A;
            case "MYTHIC" -> 0xF5B3EC;
            case "DIVINE" -> 0x8FE3F2;
            case "SPECIAL", "SUPREME", "ULTIMATE" -> 0xFF8A8A;
            default -> 0xFFFFFF;
        };
    }
}
