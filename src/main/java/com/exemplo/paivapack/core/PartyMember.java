package com.exemplo.paivapack.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Quem acabou de entrar pelo Party Finder.
 *
 * @param role a classe escolhida, ou vazio fora da dungeon
 */
public record PartyMember(String name, String role) {
    private static final Pattern JOINED = Pattern.compile("Party Finder > (?:\\[[^]]+] )?(\\w{1,16}) joined the (?:dungeon )?group! \\((\\w+) Level \\d+\\)");

    /** @return nulo quando a mensagem é outra */
    public static PartyMember joined(String text) {
        Matcher m = JOINED.matcher(text.strip());
        return m.matches() ? new PartyMember(m.group(1), Party.isClass(m.group(2)) ? m.group(2) : "") : null;
    }
}
