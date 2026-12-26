package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Uma coordenada escrita no chat e onde ela está no texto. */
public record Coords(int x, int y, int z, int start, int end) {
    private static final int LOWEST = -64, HIGHEST = 512;
    /** Longe assim do meio do mapa, três números soltos são um lugar, e não uma contagem. */
    private static final int FAR = 20;
    private static final String N = "([-\u2212\u2013]?\\d{1,5})(?:\\.\\d+)?", GAP = "[\\s,;/|]*", APART = "(?:\\s*[,;/|]\\s*|\\s+)";
    private static final Pattern LABELED = Pattern.compile("(?i)(?<![a-z])x\\s*[:=]?\\s*" + N + GAP + "y\\s*[:=]?\\s*" + N + GAP + "z\\s*[:=]?\\s*" + N
            + "|(?<![\\w-])" + N + "\\s?x" + GAP + N + "\\s?y" + GAP + N + "\\s?z(?![a-z])");
    private static final Pattern PLAIN = Pattern.compile("(?<![\\w-])(?<!\\d[.,:/])" + N + APART + N + APART + N + "(?![\\w%]|[.,:/]\\d)");
    private static final Pattern THOUSANDS = Pattern.compile("[-\u2212\u2013]?\\d{1,3}(?:,\\d{3}){2}"), DATE = Pattern.compile("\\d{1,2}/\\d{1,2}/(?:\\d{2}|\\d{4})");

    /** Todas as coordenadas da mensagem, na ordem em que aparecem. */
    public static List<Coords> find(String text) {
        List<Coords> labeled = all(LABELED, text, 0);
        if (!labeled.isEmpty()) return labeled;
        int message = text.indexOf(": "); // três números soltos só contam na fala de alguém
        return message < 0 ? List.of() : all(PLAIN, text, message + 1);
    }

    private static List<Coords> all(Pattern pattern, String text, int from) {
        List<Coords> found = new ArrayList<>();
        Matcher m = pattern.matcher(text);
        int start = from;
        while (m.find(from)) {
            Coords c = of(m);
            if (c != null && !(pattern == PLAIN && other(m.group(), text.substring(start)))) found.add(c);
            from = m.end();
        }
        return found;
    }

    private static Coords of(Matcher m) {
        int first = m.group(1) != null ? 1 : 4;
        int y = whole(m.group(first + 1));
        return y < LOWEST || y > HIGHEST ? null : new Coords(whole(m.group(first)), y, whole(m.group(first + 2)), m.start(), m.end());
    }

    /** A de um campo feito só para isso, onde qualquer trio de números é um lugar; nula se não houver. */
    public static Coords typed(String text) {
        Matcher m = LABELED.matcher(text);
        if (m.find()) return of(m);
        m = PLAIN.matcher(text);
        return m.find() ? of(m) : null;
    }

    /** O menos pode vir como traço, de quem cola de outro programa. */
    private static int whole(String number) { return Digits.whole(number.replaceFirst("^[\u2212\u2013]", "-")); }

    /** Data ou dinheiro. Com vírgulas coladas, só é lugar quando está sozinho na mensagem. */
    private static boolean other(String numbers, String message) {
        if (DATE.matcher(numbers).matches()) return true;
        return THOUSANDS.matcher(numbers).matches() && (!message.strip().equals(numbers) || numbers.indexOf(',') < 3 || numbers.contains(",0"));
    }

    /**
     * Quem mandou a coordenada, em qualquer chat; nulo se foi o jogo, um NPC, você em uma mensagem privada, ou se os números parecem só uma contagem.
     *
     * @param known se há um jogador com esse nome no lobby
     */
    public static String sharedBy(String text, Predicate<String> known) {
        List<Coords> found = find(text);
        if (found.isEmpty()) return null;
        ChatLine line = ChatLine.read(text, known);
        if (!line.player() || line.mine()) return null;
        boolean labeled = LABELED.matcher(text.substring(line.body())).find();
        return found.stream().anyMatch(c -> labeled || Math.abs(c.x) >= FAR || Math.abs(c.z) >= FAR) ? line.name() : null;
    }

    /** O que vem depois de uma barra, como em "x: 1, y: 2, z: 3 | Boss de slayer". O que vier depois de outra é só para ler no chat. */
    public String note(String text) {
        String rest = text.substring(end).strip();
        return rest.startsWith("|") ? rest.substring(1).split("\\|", 2)[0].strip() : "";
    }

    public static String format(int x, int y, int z) { return "x: " + x + ", y: " + y + ", z: " + z; }
}
