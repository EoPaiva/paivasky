package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Mensagens soltas da dungeon e do SkyBlock que pedem um aviso ou um botão. Os textos vêm do NoammAddons (GPL-3.0). */
public final class RunText {
    private static final Pattern RAGNAROCK = Pattern.compile("Ragnarock was cancelled due to (?:being hit|taking damage)!");
    private static final Pattern STRENGTH = Pattern.compile("Strength: \\+(\\d+).*");
    private static final Pattern ENTERED = Pattern.compile("(?:-+\\s+)?.+ entered .*The Catacombs, (?:Floor [IVX]+|Entrance)!(?:\\s+-+)?", Pattern.DOTALL);
    private static final Set<String> KICKED = Set.of("There was a problem joining SkyBlock, try again in a moment!",
            "A kick occurred in your connection, so you were put in the SkyBlock lobby!", "You were kicked while joining that server!");
    /** Quanto da força do machado vira força de quem o usa. */
    private static final double GAIN = 1.5;

    private RunText() { }

    public static boolean ragnarockLost(String chat) { return RAGNAROCK.matcher(chat.strip()).matches(); }

    /** A força que o Ragnarock dá, pela descrição dele, ou zero. */
    public static int ragnarock(List<String> lore) {
        for (String line : lore) {
            Matcher m = STRENGTH.matcher(line.strip());
            if (m.matches()) return (int) Math.round(Digits.whole(m.group(1)) * GAIN);
        }
        return 0;
    }

    /** Alguém do grupo entrou em uma dungeon: por 30 segundos não dá para entrar em outra. */
    public static boolean entered(String chat) { return !chat.contains(": ") && ENTERED.matcher(chat.strip()).matches(); }

    public static boolean kicked(String chat) { return KICKED.contains(chat.strip()); }

    /** A corrida acabou e o jogo oferece os números dela. */
    public static boolean over(String chat) { return chat.strip().equals("> EXTRA STATS <"); }
}
