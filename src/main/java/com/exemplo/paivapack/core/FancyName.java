package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Um nome em que cada letra tem a sua cor e o seu estilo. Não muda depois de feito. */
public final class FancyName {
    public static final int BOLD = 1;
    public static final int ITALIC = 2;
    public static final int UNDERLINE = 4;
    public static final int STRIKE = 8;
    public static final int MAGIC = 16;
    public static final int WHITE = 0xFFFFFF;
    /** As dezesseis cores do jogo, de 0 a f. */
    private static final int[] GAME = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA, 0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555,
            0xFF55FF, 0xFFFF55, 0xFFFFFF};
    private static final String MARKS = "lonmk";
    private static final int HEX = 6;

    /** Letras seguidas com a mesma cor e o mesmo estilo. */
    public record Run(String text, int color, int marks) { }

    private final String text;
    private final int[] colors;
    private final int[] marks;

    private FancyName(String text, int[] colors, int[] marks) {
        this.text = text;
        this.colors = colors;
        this.marks = marks;
    }

    public static int game(int code) { return GAME[code]; }

    public static FancyName of(List<Run> runs) {
        StringBuilder all = new StringBuilder();
        for (Run r : runs) all.append(r.text);
        int[] colors = new int[all.length()];
        int[] marks = new int[all.length()];
        int at = 0;
        for (Run r : runs) {
            Arrays.fill(colors, at, at + r.text.length(), r.color);
            Arrays.fill(marks, at, at + r.text.length(), r.marks);
            at += r.text.length();
        }
        return new FancyName(all.toString(), colors, marks);
    }

    /** Como a pessoa escreve: &6, &l ou &#FFAA00. */
    public static FancyName typed(String text) { return parse(text, '&'); }

    /** Como fica no arquivo de ajustes. */
    public static FancyName read(String saved) { return parse(saved == null ? "" : saved, '§'); }

    private static FancyName parse(String from, char sign) {
        List<Run> runs = new ArrayList<>();
        StringBuilder now = new StringBuilder();
        int color = WHITE;
        int marks = 0;
        for (int i = 0; i < from.length(); i++) {
            char c = from.charAt(i);
            char next = c == sign && i + 1 < from.length() ? Character.toLowerCase(from.charAt(i + 1)) : 0;
            int code = next == 0 ? -1 : Character.digit(next, 16);
            int mark = next == 0 ? -1 : MARKS.indexOf(next);
            boolean free = next == '#' && hex(from, i + 2);
            if (code < 0 && mark < 0 && !free && next != 'r') {
                now.append(c);
                continue;
            }
            if (!now.isEmpty()) runs.add(new Run(now.toString(), color, marks));
            now.setLength(0);
            if (mark >= 0) {
                marks |= bit(next);
            } else {
                color = free ? Integer.parseInt(from.substring(i + 2, i + 2 + HEX), 16) : code >= 0 ? GAME[code] : WHITE;
                marks = 0;
            }
            i += free ? 1 + HEX : 1;
        }
        if (!now.isEmpty()) runs.add(new Run(now.toString(), color, marks));
        return of(runs);
    }

    private static int bit(char code) {
        return switch (code) {
            case 'l' -> BOLD;
            case 'o' -> ITALIC;
            case 'n' -> UNDERLINE;
            case 'm' -> STRIKE;
            default -> MAGIC;
        };
    }

    private static boolean hex(String from, int at) {
        if (at + HEX > from.length()) return false;
        for (int i = at; i < at + HEX; i++) if (Character.digit(from.charAt(i), 16) < 0) return false;
        return true;
    }

    /** @return a cor escrita como #FFAA00, com ou sem o sinal, ou -1 */
    public static int hex(String typed) {
        String clean = typed.strip().replace("#", "");
        return clean.length() == HEX && hex(clean, 0) ? Integer.parseInt(clean, 16) : -1;
    }

    public String saved() {
        StringBuilder out = new StringBuilder();
        for (Run r : runs()) {
            out.append("§#").append(String.format("%06x", r.color));
            for (char m : MARKS.toCharArray()) if ((r.marks & bit(m)) != 0) out.append('§').append(m);
            out.append(r.text);
        }
        return out.toString();
    }

    public String plain() { return text; }

    public boolean isBlank() { return text.isBlank(); }

    public List<Run> runs() {
        List<Run> runs = new ArrayList<>();
        int start = 0;
        for (int i = 1; i <= text.length(); i++) {
            if (i < text.length() && (same(i, i - 1) || Character.isLowSurrogate(text.charAt(i)))) continue;
            runs.add(new Run(text.substring(start, i), colors[start], marks[start]));
            start = i;
        }
        return runs;
    }

    private boolean same(int a, int b) { return colors[a] == colors[b] && marks[a] == marks[b]; }

    public FancyName color(int from, int to, int color) { return gradient(from, to, color, color); }

    public FancyName gradient(int from, int to, int first, int last) {
        int[] fresh = colors.clone();
        for (int i = from; i < to; i++) fresh[i] = to - from < 2 ? first : mix(first, last, (double) (i - from) / (to - from - 1));
        return new FancyName(text, fresh, marks);
    }

    /** Pela luz, e não pelo número: assim o meio do caminho não escurece. */
    private static int mix(int a, int b, double part) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            double x = a >> shift & 255;
            double y = b >> shift & 255;
            out |= (int) Math.round(Math.sqrt(x * x + (y * y - x * x) * part)) << shift;
        }
        return out;
    }

    public FancyName mark(int from, int to, int mark, boolean on) {
        int[] fresh = marks.clone();
        for (int i = from; i < to; i++) fresh[i] = on ? fresh[i] | mark : fresh[i] & ~mark;
        return new FancyName(text, colors, fresh);
    }

    /** Se todas estas letras têm o estilo. */
    public boolean has(int from, int to, int mark) {
        for (int i = from; i < to; i++) if ((marks[i] & mark) == 0) return false;
        return to > from;
    }

    /** O texto mudou: o que sobrou guarda a cor, e o que entrou segue a letra de antes. */
    public FancyName retype(String now) {
        int start = 0;
        int most = Math.min(text.length(), now.length());
        while (start < most && text.charAt(start) == now.charAt(start)) start++;
        int end = 0;
        while (end < most - start && text.charAt(text.length() - 1 - end) == now.charAt(now.length() - 1 - end)) end++;
        int[] c = new int[now.length()];
        int[] m = new int[now.length()];
        for (int i = 0; i < now.length(); i++) {
            int old = i < start ? i : i >= now.length() - end ? text.length() - now.length() + i : start > 0 ? start - 1 : 0;
            c[i] = text.isEmpty() ? WHITE : colors[old];
            m[i] = text.isEmpty() ? 0 : marks[old];
        }
        return new FancyName(now, c, m);
    }

    @Override
    public boolean equals(Object o) { return o instanceof FancyName n && runs().equals(n.runs()); }

    @Override
    public int hashCode() { return runs().hashCode(); }
}
