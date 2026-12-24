package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Textos que a dungeon mostra. */
public final class DungeonText {
    private static final Pattern SECRETS = Pattern.compile("(\\d+/\\d+) Secrets");
    private static final Pattern DEAD = Pattern.compile("(?<![\\d.,])0(?:/[\\d.,]+[kKMB]?)?❤");

    private static final Pattern KEY = Pattern.compile("RIGHT CLICK on (the BLOOD DOOR|a WITHER door) to open it\\..*");
    private static final Pattern FAILED = Pattern.compile("^(?:PUZZLE FAIL! |\\[STATUE] Oruo the Omniscient: )(\\w{2,16}) (?!thinks).+");
    private static final Pattern SCORE = Pattern.compile("\\s*Team Score: (\\d+) \\(.+\\).*");
    private static final Pattern TOOK = Pattern.compile("\\s*☠ Defeated .+ in (?:(\\d+)h )?(?:(\\d+)m )?(\\d+)s.*");

    private DungeonText() { }

    /** Um aviso curto para o que muda o que o jogador faz agora, ou nulo. */
    public static String note(String message) {
        String text = message.strip();
        Matcher m = KEY.matcher(text);
        if (m.matches()) return m.group(1).startsWith("the") ? t("Chave do sangue: abra a porta", "Blood key: open the door") : t("Chave: abra a próxima porta", "Key: open the next door");
        String who = failed(text);
        return who == null ? null : who + t(" errou o enigma", " failed the puzzle");
    }

    /** Quem errou um enigma, ou nulo. */
    public static String failed(String message) {
        Matcher m = FAILED.matcher(message.strip());
        return m.find() ? m.group(1) : null;
    }

    /** A pontuação do fim da dungeon, ou -1. */
    public static int score(String message) {
        Matcher m = SCORE.matcher(message);
        return m.matches() ? Digits.whole(m.group(1)) : -1;
    }

    /** Quanto a dungeon durou, em milissegundos, ou 0. */
    public static long took(String message) {
        Matcher m = TOOK.matcher(message);
        return m.matches() ? 1000L * (number(m.group(1)) * 3600 + number(m.group(2)) * 60 + number(m.group(3))) : 0;
    }

    private static int number(String text) { return text == null ? 0 : Digits.whole(text); }

    /** Secrets da sala, como "3/7", tirados da barra de ação. */
    public static String secrets(String bar) {
        Matcher m = SECRETS.matcher(bar);
        return m.find() ? m.group(1) : null;
    }

    public static boolean starred(String name) { return name.contains("✯") && !DEAD.matcher(name).find(); }
}
