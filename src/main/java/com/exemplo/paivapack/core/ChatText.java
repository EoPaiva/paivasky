package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Mensagens do chat: o que merece aviso e o que só polui. */
public final class ChatText {
    private static final Pattern DROP = Pattern.compile("(?:CRAZY RARE|INSANE) DROP!\\s+\\(?(.+?)\\)?(?: \\(\\+.*)?");
    private static final List<Pattern> NOISE = List.of(
            "(?:>>> )?(?:\\[[^]]+] )?\\w{1,16} (?:joined|slid into|spooked into) the lobby!(?: <<<)?",
            "Warping\\.\\.\\.", "Warping you to your SkyBlock island\\.\\.\\.", "Warping using transfer token\\.\\.\\.",
            "Sending to server .*\\.\\.\\.", "Request join for .*\\.\\.\\.", "Finding player\\.\\.\\.", "Sending a visit request\\.\\.\\.",
            "✦ .* found an? .*Mystery Box!", "✦ You earned \\d+ Mystery Dust!", "You are still radiating with Generosity!",
            "You earned [\\d,]+ (?:GEXP|Event EXP).* from playing SkyBlock!", "You tipped \\d+ players? in \\d+(?: different)? games?!",
            "\\+\\d+ Kill Combo.*", "Your Kill Combo has expired! You reached a .* Kill Combo!",
            "Putting (?:item|coins) in escrow\\.\\.\\.", "Setting up the auction\\.\\.\\.", "Processing (?:purchase|bid)\\.\\.\\.",
            "Claiming BIN auction\\.\\.\\.", "Depositing coins\\.\\.\\.", "Withdrawing coins\\.\\.\\.",
            "\\[Bazaar] (?:Submitting|Executing|Cancelling|Claiming|Putting) .*\\.\\.\\.").stream().map(Pattern::compile).toList();

    private ChatText() { }

    /** O item, se o drop é dos mais raros. */
    public static String drop(String message) {
        Matcher m = DROP.matcher(message.strip());
        return m.matches() ? m.group(1) : null;
    }

    public static boolean noise(String message) {
        String text = message.strip();
        return NOISE.stream().anyMatch(p -> p.matcher(text).matches());
    }
}
