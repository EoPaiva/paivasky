package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que as placas em volta de um boss de slayer dizem, e o que fazer com isso. */
public final class SlayerSigns {
    public enum Kind {
        ZOMBIE("Revenant Horror", "Atoned Horror"), SPIDER("Tarantula Broodfather", "Primordial Broodfather", "Conjoined Brood"), WOLF("Sven Packmaster", "Packmaster Soul"),
        ENDERMAN("Voidgloom Seraph"), BLAZE("Inferno Demonlord"), VAMPIRE("Bloodfiend");

        private final List<String> names;

        Kind(String... names) { this.names = List.of(names); }

        /** O boss que este texto cita, ou nulo. */
        public static Kind of(String text) {
            if (text != null) for (Kind k : values()) for (String n : k.names) if (text.contains(n)) return k;
            return null;
        }
    }

    /** O que falta para a adaga na mão servir. */
    public enum Dagger { RIGHT, TURN, SWAP }

    /** @param left quantos golpes até a sintonia trocar; zero se a placa não diz */
    public record Attunement(String mode, int left) {
        public boolean immune() { return mode.equals("IMMUNE"); }
    }

    private static final Pattern ATTUNED = Pattern.compile("\\b(ASHEN|SPIRIT|AURIC|CRYSTAL|IMMUNE)\\b(?: ♨(\\d+))?");
    private static final Pattern HITS = Pattern.compile("Voidgloom Seraph.* (\\d+) Hits?\\b");
    private static final Pattern PILLAR = Pattern.compile("(\\d+)s (\\d+) hits?");
    private static final Pattern CLAWS = Pattern.compile("TWINCLAWS(?: (\\d+(?:\\.\\d+)?)s)?");
    private static final Pattern EGG = Pattern.compile("(\\d+)s \\d+/\\d+");
    private static final Pattern WOLF = Pattern.compile("\\b(Warrior|Ranger|Howling|Explosive) Wolf\\b");
    private static final Pattern CLOCK = Pattern.compile(".*?(?:(\\d+) )?\\d+:\\d+");
    private static final Pattern OPEN = Pattern.compile("Vulnerable \\((\\d+)s\\)");
    /** A ordem em que o escudo do boss gira. */
    private static final List<String> TURNS = List.of("ASHEN", "SPIRIT", "AURIC", "CRYSTAL");

    private SlayerSigns() { }

    public static Attunement attunement(String sign) {
        Matcher m = ATTUNED.matcher(sign);
        return m.find() ? new Attunement(m.group(1), m.group(2) == null ? 0 : Digits.whole(m.group(2))) : null;
    }

    /** A próxima sintonia do boss. A dos demônios dele segue outra ordem. */
    public static String next(String mode) { return TURNS.contains(mode) ? TURNS.get((TURNS.indexOf(mode) + 1) % TURNS.size()) : ""; }

    /** Quazii e Typhoeus vêm escritos com letras dentro de círculos. */
    public static String demon(String sign) { return sign.contains("ⓆⓊⒶⓏⒾⒾ") ? "Quazii" : sign.contains("ⓉⓎⓅⒽⓄⒺⓊⓈ") ? "Typhoeus" : null; }

    /** O modo da adaga, ou nulo se o item não é uma. @param attuned o número guardado no item, ou -1 @param lore a descrição dele */
    public static String dagger(String id, int attuned, List<String> lore) {
        boolean fire = fire(id);
        if (!fire && !maw(id)) return null;
        if (attuned >= 0) return fire ? attuned == 1 ? "AURIC" : "ASHEN" : attuned == 3 ? "CRYSTAL" : "SPIRIT";
        for (String line : lore) {
            if (!line.contains("Attuned: ")) continue;
            for (String mode : TURNS) if (line.toUpperCase(java.util.Locale.ROOT).contains(mode) && fire(mode, fire)) return mode;
        }
        return fire ? "ASHEN" : "SPIRIT";
    }

    private static boolean fire(String mode, boolean fire) { return needsFire(mode) == fire; }

    /** Se é a Firedust, e não a Twilight, que dá esta sintonia. */
    public static boolean needsFire(String mode) { return mode.equals("ASHEN") || mode.equals("AURIC"); }

    /** A Firedust e as que vêm dela. */
    public static boolean fire(String id) { return id.endsWith("FIREDUST_DAGGER") || id.endsWith("BURSTFIRE_DAGGER") || id.endsWith("HEARTFIRE_DAGGER"); }

    /** A Twilight e as que vêm dela. */
    public static boolean maw(String id) { return id.endsWith("MAWDUST_DAGGER") || id.endsWith("BURSTMAW_DAGGER") || id.endsWith("HEARTMAW_DAGGER"); }

    /** O outro modo da mesma adaga. */
    public static String other(String mode) {
        return switch (mode) {
            case "ASHEN" -> "AURIC";
            case "AURIC" -> "ASHEN";
            case "SPIRIT" -> "CRYSTAL";
            default -> "SPIRIT";
        };
    }

    /** O nome que o jogador vê na adaga. */
    public static String name(String id) {
        return id.endsWith("BURSTFIRE_DAGGER") ? "Kindlebane" : id.endsWith("HEARTFIRE_DAGGER") ? "Pyrochaos" : id.endsWith("BURSTMAW_DAGGER") ? "Mawdredge"
                : id.endsWith("HEARTMAW_DAGGER") ? "Deathripper" : fire(id) ? "Firedust" : "Twilight";
    }

    /** @param held o modo da adaga na mão, ou nulo sem adaga */
    public static Dagger hint(String held, String needed) {
        if (held == null || needsFire(held) != needsFire(needed)) return Dagger.SWAP;
        return held.equals(needed) ? Dagger.RIGHT : Dagger.TURN;
    }

    /** Qual das duas adagas dá esta sintonia, pelo nome da mais simples. */
    public static String family(String mode) { return needsFire(mode) ? "Firedust" : "Twilight"; }

    /** Quantos golpes o escudo do Voidgloom ainda aguenta, ou -1 sem escudo. */
    public static int hits(String sign) { return number(HITS, sign); }

    /** Com quantos golpes o escudo começa. */
    public static int mostHits(String quest) { return quest.endsWith("IV") ? 100 : quest.endsWith("III") ? 60 : quest.endsWith("II") ? 30 : 15; }

    /** Segundos e golpes que faltam para o pilar de fogo, ou nulo. */
    public static int[] pillar(String sign) {
        Matcher m = PILLAR.matcher(sign.strip());
        return m.matches() ? new int[] {Digits.whole(m.group(1)), Digits.whole(m.group(2))} : null;
    }

    /** Quanto falta para as garras saírem: zero se a placa não diz o tempo, -1 se ela não é das garras. */
    public static double claws(String sign) {
        Matcher m = CLAWS.matcher(sign);
        return !m.find() ? -1 : m.group(1) == null ? 0 : Digits.real(m.group(1));
    }

    /** O boss do Rift já pode ser morto com a estaca. */
    public static boolean stake(String sign) { return sign.contains("Bloodfiend") && sign.contains("҉"); }

    /** Segundos até o Egg Sac abrir, ou -1. */
    public static int egg(String sign) {
        Matcher m = EGG.matcher(sign.strip());
        return m.matches() ? Digits.whole(m.group(1)) : -1;
    }

    /** Qual dos quatro lobos do Sven, ou nulo. */
    public static String wolf(String sign) {
        Matcher m = WOLF.matcher(sign);
        return m.find() ? m.group(1) : null;
    }

    /** Quantas cargas de Bloodfrenzy o relógio do Sven mostra, ou -1 se a placa não é o relógio. */
    public static int frenzy(String sign) {
        Matcher m = CLOCK.matcher(sign.strip());
        return !m.matches() ? -1 : m.group(1) == null ? 0 : Digits.whole(m.group(1));
    }

    /** Por quantos segundos o Sven ainda leva dano, ou -1. */
    public static int open(String sign) { return number(OPEN, sign); }

    private static int number(Pattern p, String sign) {
        Matcher m = p.matcher(sign);
        return m.find() ? Digits.whole(m.group(1)) : -1;
    }
}
