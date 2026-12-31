package com.exemplo.paivapack.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O gg do fim do jogo, a gorjeta de tempos em tempos e o link da recompensa diária. */
public final class Courtesy {
    private static final Pattern GAME = Pattern.compile("\\s*(?:1st Killer - |1st Place - |1st - |Winner: |Winners?(?: #1)? (?:- |\\()|Winning Team - |Top Seeker: |Last team standing!|SURVIVORS? \\().*");
    private static final Pattern TIPPED = Pattern.compile("You (?:tipped \\d+ players?(?: in \\d+ (?:different )?games?)?!|tipped .+ in .+!|already tipped everyone that has boosters active, so there isn't anybody to be tipped right now!|"
            + "'?ve already tipped .+)|You've already tipped .+|No one has a network booster active right now! Try again later\\.|You can only use the /tip command every .+");
    private static final Pattern REWARD = Pattern.compile("https://rewards\\.hypixel\\.net/claim-reward/([A-Za-z0-9]{4,32})");
    private static final long FIRST = 2 * 60_000;
    private static final long EVERY = 15 * 60_000;
    private static final long REST = 30_000;
    private static final long ANSWER = 5000;
    private long tipAt = -1;
    private long tippedAt = Long.MIN_VALUE / 2;
    private long cheeredAt = Long.MIN_VALUE / 2;

    /** @return o comando do gg, ou nulo se a mensagem não é o fim de nada */
    public String cheer(String chat, boolean party, long now) {
        String line = chat.strip();
        String command = line.equals("> EXTRA STATS <") || line.equals("KUUDRA DOWN!") ? party ? Brand.party("gg") : null : GAME.matcher(chat).matches() ? "ac gg" : null;
        if (command == null || now - cheeredAt < REST) return null;
        cheeredAt = now;
        return command;
    }

    /** Verdadeiro quando é hora de mandar a gorjeta. @param busy se agora não é hora: fica para depois */
    public boolean tip(boolean busy, long now) {
        if (tipAt < 0) tipAt = now + FIRST;
        if (now < tipAt || busy) return false;
        tipAt = now + EVERY;
        tippedAt = now;
        return true;
    }

    /** A resposta de uma gorjeta que o mod mandou, e não a que o jogador pediu. */
    public boolean answer(String chat, long now) { return now - tippedAt < ANSWER && TIPPED.matcher(chat.strip()).matches(); }

    /** O endereço da recompensa, só se for o do Hypixel. */
    public static String reward(String chat) {
        if (chat.contains(": ") && !chat.strip().startsWith("Click the link")) return null; // alguém falando
        Matcher m = REWARD.matcher(chat);
        return m.find() ? m.group() : null;
    }
}
