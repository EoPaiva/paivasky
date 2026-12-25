package com.exemplo.paivapack.core;

import java.util.regex.Pattern;

/** As mensagens que valem chamar quem saiu da janela. O que outro jogador escreve no chat aberto nunca conta. */
public final class AwayText {
    private static final String NAME = "(?:\\[[^]]+] )?\\w{1,16}";
    private static final Pattern CALLS = Pattern.compile("From " + NAME + ": .+"
            + "|" + NAME + " has invited you to join .+"
            + "|" + NAME + " has sent you a trade request\\..*"
            + "|Party Leader, " + NAME + ", summoned you to their server\\."
            + "|" + NAME + " entered (?:MM )?(?:The Catacombs|Kuudra's Hollow).*"
            + "|Starting in 4 seconds\\."
            + "|You were spawned in Limbo\\."
            + "|You are AFK\\. Move around to return from AFK\\.");

    private AwayText() { }

    /** O convite vem com uma linha tracejada antes e outra depois. */
    public static boolean needsYou(String message) { return message.lines().anyMatch(l -> CALLS.matcher(l.strip()).matches()); }
}
