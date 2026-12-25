package com.exemplo.paivapack.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O jeito de falar no SkyBlock. Um tradutor comum não conhece "lf healer" nem sabe que "to sem mana" não é com a irmã de ninguém:
 * aqui a frase fica clara antes de ir, os nomes do jogo voltam inteiros, e o que parece ter saído errado é apontado.
 */
public final class GameTalk {
    private record Rule(Pattern said, String clear) { }

    private record Name(String name, Pattern said, Pattern portuguese, Pattern english) { }

    private static final Pattern WORD = Pattern.compile("(?U)(?<![\\w'/-])[\\w'/]+(?![\\w'-])");
    private static final Pattern CALLED = Pattern.compile("(.+) (bro|man|dude|bruh|mate|guys|all|mano|cara|vei|irmao|galera|pessoal|gente)(\\??)");
    private static final java.util.Set<String> GROUP = java.util.Set.of("guys", "all", "galera", "pessoal", "gente");
    private static final Pattern NUMBER = Pattern.compile("\\d(?:[\\d.,:]*\\d)?");
    private static final String[] WRITTEN = {"zero", "um,uma,one,a,an", "dois,duas,two", "três,three", "quatro,four", "cinco,five", "seis,six", "sete,seven", "oito,eight", "nove,nine"};
    private static final Pattern NO_PT = Pattern.compile("(?iU)\\b(?:não|nao|nunca|jamais|nem|sem|nenhum|nenhuma|ninguém|nada|pare|parem|para de|deixe|deixa|impossível|falta|faltam|né|mal|tranquilo|tranquila|relaxa)\\b");
    private static final Pattern NO_EN = Pattern.compile("(?i)\\b(?:no|not|never|nobody|none|nothing|without|neither|nor|stop|unable|out of|missing|lack|cannot|unless|only)\\b|n't\\b");
    private static final Pattern SURE_PT = Pattern.compile("(?iU)\\b(?:não|nunca|ninguém|nenhum|nenhuma)\\b");
    private static final Pattern SURE_EN = Pattern.compile("(?i)\\b(?:not|never|nobody|cannot)\\b|n't\\b");

    private static final Map<String, String> english = new HashMap<>();
    private static final Map<String, String> portuguese = new HashMap<>();
    private static final List<Rule> englishRules = new ArrayList<>();
    private static final List<Rule> portugueseRules = new ArrayList<>();
    private static final Map<String, String> toPortuguese = new HashMap<>();
    private static final Map<String, String> toEnglish = new HashMap<>();
    private static final List<Name> names = new ArrayList<>();

    static {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(GameTalk.class.getResourceAsStream("/assets/paivapack/dados/girias.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) if (!line.startsWith("#") && !line.isBlank()) read(line);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private GameTalk() { }

    private static void read(String line) {
        // As expressões têm | dentro: o que vale é o primeiro e o último
        String kind = line.substring(0, 1);
        if (kind.equals("n")) {
            String[] p = line.split("\\|", -1);
            names.add(new Name(p[1], any(p[2].split(",")), any(p[3].split(";")), any(p[4].split(";"))));
            return;
        }
        String said = line.substring(2, line.lastIndexOf('|'));
        String clear = line.substring(line.lastIndexOf('|') + 1);
        boolean en = kind.equals("e") || kind.equals("i");
        if (kind.equals("i") || kind.equals("o")) (en ? toPortuguese : toEnglish).put(bare(said), clear);
        else if (said.startsWith("~")) (en ? englishRules : portugueseRules).add(new Rule(Pattern.compile("(?iU)" + said.substring(1)), clear));
        else (en ? english : portuguese).put(said, clear);
    }

    private static Pattern any(String[] words) {
        String all = String.join("|", Arrays.stream(words).filter(w -> !w.isBlank()).map(Pattern::quote).toList());
        return all.isEmpty() ? null : Pattern.compile("(?iU)(?<!\\w)(?:" + all + ")(?!\\w)");
    }

    /** Sem acento, maiúscula nem pontuação; a interrogação fica, porque "pronto" e "pronto?" não são a mesma coisa. */
    private static String bare(String text) {
        String low = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("[!.,;:]+", " ").replaceAll("\\s+", " ").strip();
        return low.replaceAll("\\s*\\?[\\s?]*$", "?");
    }

    /** A tradução pronta de uma frase inteira que todo mundo usa, ou nulo. */
    public static String phrase(String text, boolean english) {
        Map<String, String> all = english ? toEnglish : toPortuguese;
        String bare = bare(text);
        // Sem os acentos, "é aí" seria "e aí", que é um oi
        if (english && bare.startsWith("e ai") && text.toLowerCase(Locale.ROOT).contains("é")) return null;
        // "tyyyy" e "valeuuu"
        for (String each : new String[] {bare, bare.replaceAll("(\\p{L})\\1{2,}", "$1$1"), bare.replaceAll("(\\p{L})\\1+(?=\\W|$)", "$1")}) if (all.containsKey(each)) return all.get(each);
        // "tysm bro", "r guys?": quem é chamado no fim não muda a frase
        Matcher called = CALLED.matcher(bare);
        if (!called.matches()) return null;
        String rest = phrase(called.group(1) + called.group(3), english);
        if (rest == null || rest.endsWith("?")) return rest;
        return rest + (GROUP.contains(called.group(2)) ? english ? ", guys" : ", pessoal" : english ? ", bro" : ", mano");
    }

    /** A mesma frase, no mesmo idioma, sem gírias nem abreviações. */
    public static String clear(String text, boolean english) {
        String clear = text.strip();
        for (Rule r : english ? englishRules : portugueseRules) clear = r.said.matcher(clear).replaceAll(r.clear);
        Map<String, String> words = english ? GameTalk.english : portuguese;
        clear = WORD.matcher(clear).replaceAll(m -> {
            String full = words.get(m.group().toLowerCase(Locale.ROOT));
            return Matcher.quoteReplacement(full == null ? m.group() : full);
        });
        if (english) clear = clear.replaceAll("\\bi\\b", "I");
        return clear.isEmpty() ? clear : clear.substring(0, 1).toUpperCase(Locale.ROOT) + clear.substring(1);
    }

    /** Se é uma gíria deste idioma. */
    static boolean slang(String word, boolean english) { return (english ? GameTalk.english : portuguese).containsKey(word); }

    /** Os nomes do jogo voltam como são ditos nele. @param english o idioma de {@code made} */
    public static String names(String said, String made, boolean english) {
        for (Name n : names) {
            Pattern wrong = english ? n.english : n.portuguese;
            if (wrong == null || !n.said.matcher(said).find()) continue;
            made = wrong.matcher(made).replaceAll(Matcher.quoteReplacement(n.name));
        }
        return made;
    }

    /**
     * Se a tradução perdeu algo que muda o sentido: um "não", a pergunta, um número ou um nome do jogo.
     *
     * @param said a frase clara @param made a tradução @param english o idioma da tradução
     */
    public static boolean doubt(String said, String made, boolean english) {
        boolean lostNo = (english ? SURE_PT : SURE_EN).matcher(said).find() && !(english ? NO_EN : NO_PT).matcher(made).find();
        boolean newNo = (english ? SURE_EN : SURE_PT).matcher(made).find() && !(english ? NO_PT : NO_EN).matcher(said).find();
        if (lostNo || newNo || said.indexOf('?') >= 0 && made.indexOf('?') < 0) return true;
        java.util.Set<String> kept = new java.util.HashSet<>();
        Matcher number = NUMBER.matcher(made);
        while (number.find()) kept.add(number.group().replaceAll("[.,]", ""));
        String low = " " + made.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}]+", " ") + " ";
        number = NUMBER.matcher(said);
        while (number.find()) {
            String digits = number.group().replaceAll("[.,]", "");
            if (kept.contains(digits)) continue;
            // "1 more" vira "mais um", e está certo
            if (digits.length() > 1 || java.util.Arrays.stream(WRITTEN[digits.charAt(0) - '0'].split(",")).noneMatch(w -> low.contains(" " + w + " "))) return true;
        }
        for (Name n : names) if (Character.isUpperCase(n.name.charAt(0)) && n.said.matcher(said).find() && !n.said.matcher(made).find() && !made.toLowerCase(Locale.ROOT).contains(n.name.toLowerCase(Locale.ROOT))) return true;
        return false;
    }
}
