package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Quanto cada atributo dá por nível. A lista traz o texto do nível I (NotEnoughUpdates-REPO, MIT) e cada nível soma o mesmo de novo;
 * o que o jogador já viu no menu dele corrige a lista. Só entra na conta o que é um número simples de uma estatística.
 */
public final class ShardEffects {
    /** @param when a condição escrita no jogo, como "while on Foraging Islands"; vazia se vale sempre @param sure falso quando o ganho depende de algo que o mod não sabe */
    public record Effect(String stat, double per, boolean percent, String when, boolean sure) { }

    private static final String NUMBER = "\\+([\\d.,]+)(%?)";
    private static final String STAT = "([A-Z][A-Za-z' ]*?)";
    private static final Pattern ONE = Pattern.compile("Grants " + NUMBER + " " + STAT + "(?: which .+?)?(?: ((?:while|during|towards|against|on|when|for|if|in|per|inside|at) .+?))?\\.?(?: \\(.*\\))?");
    private static final Pattern TWO = Pattern.compile("Grants " + NUMBER + " " + STAT + " and " + NUMBER + " " + STAT + "(?: (while .+?))?\\.?");
    private static final Pattern MANY = Pattern.compile("Grants " + NUMBER + " ((?:" + STAT + ", )+)and ([A-Z][A-Za-z' ]*?)\\.?");
    private static Map<String, String> texts;
    private static final Map<String, List<Effect>> effects = new HashMap<>();

    private ShardEffects() { }

    /** @param text o texto do atributo, sem cores e em uma linha */
    public static List<Effect> parse(String text) {
        String line = text.replaceAll("[^\\x20-\\x7e]", "").replaceAll("\\s+", " ").replace(" .", ".").replace(" ,", ",").strip();
        Matcher m = MANY.matcher(line);
        if (m.matches()) {
            List<Effect> all = new ArrayList<>();
            for (String stat : (m.group(3) + m.group(5)).split(", ")) all.add(new Effect(stat.strip(), number(m.group(1)), !m.group(2).isEmpty(), "", true));
            return all;
        }
        m = TWO.matcher(line);
        if (m.matches()) {
            String when = m.group(7) == null ? "" : m.group(7);
            return List.of(new Effect(m.group(3), number(m.group(1)), !m.group(2).isEmpty(), when, true), new Effect(m.group(6), number(m.group(4)), !m.group(5).isEmpty(), when, true));
        }
        m = ONE.matcher(line);
        if (!m.matches()) return List.of();
        String when = m.group(4) == null ? "" : m.group(4);
        return List.of(new Effect(m.group(3), number(m.group(1)), !m.group(2).isEmpty(), when, !when.startsWith("for ")));
    }

    private static double number(String text) { return Double.parseDouble(text.replace(",", "")); }

    /** O texto do nível I, em inglês como no jogo; vazio se não é conhecido. */
    public static String text(String id) { return texts().getOrDefault(id, ""); }

    public static List<Effect> of(String id) { return effects.computeIfAbsent(id, k -> parse(text(k))); }

    /**
     * O que o menu do jogador mostra em um nível.
     *
     * @return quanto o jogo dá por nível, ou -1 se o texto não combina com o da lista
     */
    public static double measured(String id, int level, String text) {
        List<Effect> known = of(id), seen = parse(text);
        if (level < 1 || known.isEmpty() || seen.isEmpty() || !seen.getFirst().stat.equals(known.getFirst().stat)) return -1;
        return seen.getFirst().per / level;
    }

    static synchronized Map<String, String> texts() {
        if (texts != null) return texts;
        Map<String, String> all = new HashMap<>();
        var data = ShardEffects.class.getResourceAsStream("/assets/paivapack/dados/efeitos.txt");
        if (data == null) return texts = Map.of();
        try (var in = new BufferedReader(new InputStreamReader(data, StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null;) {
                int cut = line.indexOf('|');
                if (cut > 0 && line.charAt(0) != '#') all.put(line.substring(0, cut), line.substring(cut + 1));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return texts = all;
    }
}
