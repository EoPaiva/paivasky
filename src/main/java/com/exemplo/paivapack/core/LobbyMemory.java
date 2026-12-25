package com.exemplo.paivapack.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os servidores em que o jogador já esteve hoje, para ele saber que voltou ao mesmo lobby. */
public final class LobbyMemory {
    private static final Pattern ID = Pattern.compile("\\d\\d/\\d\\d/\\d\\d (m(?:ini|ega)?\\d+[A-Z]{1,3})\\b.*");
    /** Menos que isto é só uma ida e volta. */
    private static final long BRIEF = 60_000;
    private static final long OLD = 6 * 3_600_000L;
    private final Map<String, Long> left = new HashMap<>();
    private String here;

    /** O nome do servidor, que o placar escreve ao lado da data; nulo se não está lá. */
    public static String id(List<String> board) {
        for (String line : board) {
            Matcher m = ID.matcher(line.strip());
            if (m.matches()) return m.group(1);
        }
        return null;
    }

    /** @return há quanto tempo ele saiu deste mesmo servidor, ou -1 se é novo, se já foi dito ou se foi agora há pouco */
    public long arrive(String id, long now) {
        if (id.equals(here)) {
            left.put(id, now);
            return -1;
        }
        left.values().removeIf(at -> now - at > OLD);
        here = id;
        Long before = left.put(id, now);
        return before == null || now - before < BRIEF ? -1 : now - before;
    }
}
