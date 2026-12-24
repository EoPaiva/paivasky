package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Mensagens do chat: o que merece aviso e o que só polui. */
public final class ChatText {
    private static final Pattern ANY_DROP = Pattern.compile("(?:(CRAZY RARE|INSANE|PRAY TO RNGESUS)|VERY RARE|RARE) (?:DROP|REWARD)!\\s+(?!.* found an? )(.+?)(?: \\(\\+[^()]*\\))?");
    private static final Pattern COUNTED = Pattern.compile("([\\d,]+)x (.+)");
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

    /** @param rarest o jogo o anunciou como dos mais raros */
    public record Loot(String name, int count, boolean rarest) {

        /** Quanto vale; zero se o preço não é conhecido. */
        public double worth(Prices prices) {
            double price = DungeonChest.worth(name, prices);
            // Alguns livros vêm só com o nome do encantamento
            return count * (price > 0 ? price : DungeonChest.worth("Enchanted Book (" + name + ")", prices));
        }
    }

    /** O que caiu, em qualquer das mensagens de drop raro, ou nulo. */
    public static Loot loot(String message) {
        Matcher m = ANY_DROP.matcher(message.strip());
        if (!m.matches()) return null;
        String name = m.group(2);
        if (name.startsWith("(") && name.endsWith(")")) name = name.substring(1, name.length() - 1);
        Matcher many = COUNTED.matcher(name);
        return many.matches() ? new Loot(many.group(2), Digits.whole(many.group(1)), m.group(1) != null) : new Loot(name, 1, m.group(1) != null);
    }

    public static boolean noise(String message) {
        String text = message.strip();
        return NOISE.stream().anyMatch(p -> p.matcher(text).matches());
    }
}
