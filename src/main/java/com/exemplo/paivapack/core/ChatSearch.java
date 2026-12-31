package com.exemplo.paivapack.core;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** A busca nas mensagens, igual nos dois chats: maiúsculas, acentos e códigos de cor não contam, e o destaque cai nas letras originais. */
public final class ChatSearch {
    /** @param from de que letra do original saiu cada letra; no fim, o tamanho do original */
    public record Folded(String text, int[] from) { }

    /** @param what o texto, já simplificado @param who só o que esta pessoa falou; vazio se tanto faz */
    public record Query(String what, String who) {
        public boolean empty() { return what.isEmpty() && who.isEmpty(); }
    }

    private ChatSearch() { }

    /** "de:Ana obrigado" procura só no que a Ana falou. */
    public static Query query(String typed) {
        String who = "";
        StringBuilder what = new StringBuilder();
        for (String word : typed.strip().split("\\s+")) {
            String low = word.toLowerCase(Locale.ROOT);
            if (who.isEmpty() && (low.startsWith("de:") || low.startsWith("from:")) && !low.endsWith(":")) who = low.substring(low.indexOf(':') + 1);
            else what.append(what.isEmpty() ? "" : " ").append(word);
        }
        return new Query(fold(what.toString()).text, who);
    }

    public static Folded fold(String text) {
        StringBuilder to = new StringBuilder(text.length());
        int[] from = new int[text.length() + 1];
        for (int i = 0; i < text.length();) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < text.length()) {
                i += 2;
                continue;
            }
            int point = text.codePointAt(i), size = Character.charCount(point);
            if (c < 0x80) {
                from = put(from, to.length(), i);
                to.append(Character.toLowerCase(c));
            } else {
                String plain = Normalizer.normalize(text.substring(i, i + size), Normalizer.Form.NFD).toLowerCase(Locale.ROOT);
                for (int k = 0; k < plain.length(); k++) {
                    int type = Character.getType(plain.charAt(k));
                    if (type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK || type == Character.COMBINING_SPACING_MARK) continue;
                    from = put(from, to.length(), i);
                    to.append(plain.charAt(k));
                }
            }
            i += size;
        }
        from = put(from, to.length(), text.length());
        return new Folded(to.toString(), Arrays.copyOf(from, to.length() + 1));
    }

    private static int[] put(int[] all, int at, int value) {
        if (at >= all.length) all = Arrays.copyOf(all, at * 2 + 2);
        all[at] = value;
        return all;
    }

    /** Onde o texto aparece no original: começo e fim, fim de fora. Os acentos soltos depois da última letra vêm junto. */
    public static List<int[]> find(Folded in, String what) {
        List<int[]> all = new ArrayList<>();
        if (what.isEmpty()) return all;
        for (int i = in.text.indexOf(what); i >= 0; i = in.text.indexOf(what, i + what.length())) all.add(new int[] {in.from[i], in.from[i + what.length()]});
        return all;
    }

    /** @param speaker quem falou, ou vazio */
    public static boolean matches(Folded in, String speaker, Query q) { return in.text.contains(q.what) && (q.who.isEmpty() || speaker.toLowerCase(Locale.ROOT).startsWith(q.who)); }

    /**
     * O jogo quebra a mensagem em linhas, come espaços na quebra e põe um recuo na seguinte. Diz de que letra da mensagem veio cada letra da linha.
     *
     * @param start onde procurar a primeira @return -1 no que é só recuo; a última posição é onde a próxima linha começa a procurar
     */
    public static int[] align(String whole, String line, int start) {
        int[] at = new int[line.length() + 1];
        int p = start;
        boolean begun = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            int q = p;
            while (q < whole.length() && whole.charAt(q) != c && (Character.isWhitespace(whole.charAt(q)) || whole.charAt(q) == '§')) q += whole.charAt(q) == '§' ? 2 : 1;
            if (!begun && c == ' ' && start > 0) { // o recuo
                at[i] = -1;
                continue;
            }
            begun = true;
            if (q < whole.length() && whole.charAt(q) == c) {
                at[i] = q;
                p = q + 1;
            } else at[i] = -1;
        }
        at[line.length()] = p;
        return at;
    }

    /** O resultado em que o jogador está. Mensagem nova não tira ele de lá. */
    public static final class Hits<T> {
        private List<T> all = List.of();
        private T now;

        /** @param found do mais novo para o mais antigo */
        public void update(List<T> found) {
            int before = index();
            all = found;
            if (found.isEmpty()) now = null;
            else if (index() < 0) now = found.get(Math.clamp(before, 0, found.size() - 1));
        }

        private int index() {
            for (int i = 0; i < all.size(); i++) if (all.get(i) == now) return i;
            return -1;
        }

        /** Outra busca: volta ao mais novo. */
        public void reset() {
            all = List.of();
            now = null;
        }

        /** @param by 1 vai para o mais antigo, -1 para o mais novo; dá a volta */
        public void step(int by) { if (!all.isEmpty()) now = all.get(Math.floorMod(index() + by, all.size())); }

        public T now() { return now; }

        public int size() { return all.size(); }

        /** De 1 em diante, contando do mais novo; zero sem resultado. */
        public int number() { return index() + 1; }
    }
}
