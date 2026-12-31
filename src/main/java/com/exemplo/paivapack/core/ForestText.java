package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que o servidor escreve sobre árvores, machado e shards. */
public final class ForestText {
    public record Tree(String name, int percent) { }

    /** Uma parte de árvore entregue: de 0 a 1. */
    public record Gift(String tree, double part) { }

    public record Shard(String name, int count) { }

    /** A última machadada: toras cortadas e, se perdeu força, por quê. */
    public record Cut(double logs, String tip) { }

    private static final Pattern TREE = Pattern.compile("(\\w{3,16}) TREE (\\d{1,3})%");
    private static final Pattern GIFT = Pattern.compile("You helped cut ([\\d.]+)% of the (.+?) Tree\\.");
    private static final Pattern WHISPERS = Pattern.compile("(Forest|Desert) Whispers\\s*x([\\d,]+)");
    private static final Pattern BONUS = Pattern.compile("(.+?) \\(([\\d.]+)%\\)");
    private static final Pattern PHANTOM = Pattern.compile("An? (Phanpyre|Phanflare|Dreadwing) fell from the Tree!");
    private static final Pattern SWEEP = Pattern.compile("Sweep:?\\s*\\W?\\s*([\\d,.]+)");
    private static final Pattern LOGS = Pattern.compile("\\s+.+: \\S+(?:% Sweep)? ([\\d,.]+) Logs(?: (.+?)!!)?");
    private static final List<Pattern> SHARDS = List.of(
            Pattern.compile("(?:\\W* ?\\w+ CATCH! )?You caught (?:(?:an? )+|x([\\d,]+) )?(.+?) Shards?(?: x([\\d,]+))?!"),
            Pattern.compile("LOOT SHARE!? You received (?:an? |([\\d,]+)x? )(.+?) Shards? (?:for assisting|from) .*!"),
            Pattern.compile("CHARM! You charmed the .+ and received ([\\d,]+) (.+?) Shards?!"));
    private static final Pattern FUSED = Pattern.compile("FUSION! You obtained (?:an? )?(.+?) Shard(?: x([\\d,]+))?!(?: NEW!)?");

    private static final Pattern CAPTURE = Pattern.compile("CAPTURE! You caught .+ and (?:gained|received|got) (?:an? .+ and )?(?:an? |([\\d,]+)x? )(.+?) Shards?!");
    private static final Pattern SENT = Pattern.compile("You sent (?:an? |([\\d,]+) )(.+?) Shards? to your Hunting Box\\.");
    private static final Pattern SYPHONED = Pattern.compile("\\+([\\d,]+) (.+) Attribute \\(Level (\\d+)\\) (?:- ([\\d,]+) more to upgrade!|MAXED)");

    /** Shards que viraram nível. @param next quantos faltam para o seguinte, zero no máximo */
    public record Syphon(String ability, int count, int level, int next) { }

    private ForestText() { }

    /** Um shard caçado de qualquer jeito. */
    public static Shard caught(String text) {
        Shard s = shard(text);
        return s != null ? s : counted(CAPTURE, text);
    }

    /** Shards que saíram do inventário para a Hunting Box. */
    public static Shard sent(String text) { return counted(SENT, text); }

    private static Shard counted(Pattern p, String text) {
        Matcher m = p.matcher(text.strip());
        return m.matches() ? new Shard(m.group(2), m.group(1) == null ? 1 : Digits.whole(m.group(1))) : null;
    }

    public static Syphon syphon(String text) {
        Matcher m = SYPHONED.matcher(text.strip());
        return m.matches() ? new Syphon(m.group(2), Digits.whole(m.group(1)), Digits.whole(m.group(3)), m.group(4) == null ? 0 : Digits.whole(m.group(4))) : null;
    }

    public static Tree tree(String name) {
        Matcher m = TREE.matcher(name);
        return m.find() ? new Tree(m.group(1).charAt(0) + m.group(1).substring(1).toLowerCase(java.util.Locale.ROOT), Math.min(100, Digits.whole(m.group(2)))) : null;
    }

    public static Gift gift(String text) {
        Matcher m = GIFT.matcher(text.strip());
        return m.matches() ? new Gift(m.group(2), Digits.real(m.group(1)) / 100) : null;
    }

    /** Os Whispers da lista que aparece ao passar o mouse no prêmio. */
    public static int whispers(String hover) {
        Matcher m = WHISPERS.matcher(hover);
        int sum = 0;
        while (m.find()) sum += Digits.whole(m.group(2));
        return sum;
    }

    /** @return o prêmio extra, se a chance dele for de no máximo um por cento */
    public static String rare(String text) {
        Matcher m = BONUS.matcher(text.strip());
        return m.matches() && Digits.real(m.group(2)) <= 1 ? m.group(1) : null;
    }

    public static String phantom(String text) {
        Matcher m = PHANTOM.matcher(text.strip());
        return m.matches() ? m.group(1) : null;
    }

    public static boolean felled(String text) { return text.startsWith("TIMBER! You felled the entire "); }

    /** @return o Sweep escrito no Tab, ou zero */
    public static double sweep(List<String> tab) {
        for (String line : tab) {
            Matcher m = SWEEP.matcher(line);
            if (m.find()) return Digits.real(m.group(1));
        }
        return 0;
    }

    /** As linhas depois de "Sweep Details". */
    public static Cut cut(String line) {
        Matcher m = LOGS.matcher(line);
        return m.matches() ? new Cut(Digits.real(m.group(1)), m.group(2) == null ? "" : m.group(2)) : null;
    }

    public static Shard shard(String text) {
        text = text.strip();
        for (Pattern p : SHARDS) {
            Matcher m = p.matcher(text);
            if (!m.matches()) continue;
            String count = m.group(1) != null ? m.group(1) : m.groupCount() > 2 ? m.group(3) : null;
            return new Shard(m.group(2), count == null ? 1 : Digits.whole(count));
        }
        return null;
    }

    public static Shard fused(String text) {
        Matcher m = FUSED.matcher(text.strip());
        return m.matches() ? new Shard(m.group(1), m.group(2) == null ? 1 : Digits.whole(m.group(2))) : null;
    }

    private static final int[] FIG = {7, 9, 11, 16, 21, 26, 34, 42, 50, 62, 74, 86, 102, 118, 134, 154, 174, 194, 214, 234};
    private static final int[] MANGROVE = {50, 55, 60, 75, 90, 105, 130, 155, 180, 230, 280, 330, 405, 480, 555, 655, 755, 855, 955, 1055};
    private static final int[] HELIX = {150, 160, 170, 200, 230, 260, 320, 380, 440, 540, 640, 740, 890, 1040, 1190, 1390, 1590, 1790, 1990, 2190};
    private static final int PLAIN = 36;

    /** Quantas toras uma machadada corta. Tabelas do Skyblocker (LGPL). */
    public static int logs(String tree, double sweep) {
        if (sweep <= 0) return 0;
        int[] needs = switch (tree) {
            case "Fig" -> FIG;
            case "Mangrove" -> MANGROVE;
            case "Helix" -> HELIX;
            default -> null;
        };
        if (needs == null) return (int) Math.min(1 + sweep, PLAIN);
        int logs = 0;
        while (logs < needs.length && sweep >= needs[logs]) logs++;
        return logs;
    }
}
