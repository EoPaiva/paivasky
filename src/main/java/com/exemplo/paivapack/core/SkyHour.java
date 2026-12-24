package com.exemplo.paivapack.core;

import java.util.Locale;

/** A hora do céu escrita pelo jogador, em ticks do Minecraft. */
public final class SkyHour {
    public static final int DAY = 24_000;

    private SkyHour() { }

    /** @return de 0 a 23999, ou -1 se não dá para entender */
    public static int read(String text) {
        String word = text.strip().toLowerCase(Locale.ROOT);
        return switch (word) {
            case "manha", "manhã", "morning", "dia", "day" -> 1000;
            case "meio-dia", "meiodia", "noon" -> 6000;
            case "tarde", "afternoon" -> 9000;
            case "por-do-sol", "pordosol", "sunset" -> 12_600;
            case "noite", "night" -> 14_000;
            case "meia-noite", "meianoite", "midnight" -> 18_000;
            case "amanhecer", "sunrise" -> 23_000;
            default -> {
                int ticks = word.matches("\\d{1,5}") ? Integer.parseInt(word) : -1;
                yield ticks < DAY ? ticks : -1;
            }
        };
    }
}
