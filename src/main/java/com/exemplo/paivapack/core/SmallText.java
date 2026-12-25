package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Mensagens de coisas pequenas do jogo: tempos, o Protector, o Trapper e os preços dos leilões. */
public final class SmallText {
    public record Damage(long amount, int position) { }
    /** @param height quantos blocos acima (ou abaixo, se negativo) @param away a distância no chão */
    public record Hint(int height, double away) { }

    private static final Pattern DAMAGE = Pattern.compile("Your Damage: ([\\d,]+) \\((?:NEW RECORD!\\) \\()?Position #(\\d+)\\)?");
    private static final Pattern ZEALOTS = Pattern.compile("Zealots Contributed: (\\d+)/\\d+");
    private static final List<String> PHASES = List.of("Resting", "Dormant", "Agitated", "Disturbed", "Awakening", "Summoned");
    private static final Pattern WAIT = Pattern.compile("SPLIT! You need to wait (?:(\\d+)h ?)?(?:(\\d+)m ?)?(?:(\\d+)s)? ?before you can play again\\.");
    private static final Pattern HINT = Pattern.compile("The target is around (\\d{1,3}) blocks (above|below),? at an? (?:\\w+ )?(\\d{1,2}(?:\\.\\d+)?) degrees? angle.*");
    private static final Pattern PRICE = Pattern.compile("(?:Item price|Price|Buy it now|Cost): ([\\d,]+) coins.*", Pattern.CASE_INSENSITIVE);
    /** O segundo símbolo é o do Rift. */
    private static final Pattern PLACE = Pattern.compile("[⏣ф](.*)");
    private static final Pattern PURSE = Pattern.compile("(?:Purse|Piggy): ([\\d,.]+).*");
    /** Quantos Endermen a armadura Final Destination precisa para cada bônus de defesa. */
    private static final int[] KILLS = {100, 200, 300, 500, 800, 1200, 1750, 2500, 3500, 5000, 10000, 25000, 50000, 75000, 100000, 125000, 150000, 200000};

    private SmallText() { }

    private static long number(String text) { return Digits.large(text); }

    public static Damage damage(String text) {
        Matcher m = DAMAGE.matcher(text.strip());
        return m.matches() ? new Damage(number(m.group(1)), Digits.whole(m.group(2))) : null;
    }

    public static int zealots(String text) {
        Matcher m = ZEALOTS.matcher(text.strip());
        return m.matches() ? Digits.whole(m.group(1)) : -1;
    }

    /** A fase do Protector no tab, de 0 a 5, ou -1 se o nome não é nenhum dos conhecidos. */
    public static int protector(String text) {
        return text == null ? -1 : PHASES.indexOf(text.strip().replaceFirst("\\W.*", ""));
    }

    /** Quanto falta para jogar com o cubo do Ubik outra vez, ou zero. */
    public static long ubik(String text) {
        text = text.strip();
        if (text.matches("You earned [\\d,]+ Motes in this match!")) return 2 * 3_600_000L;
        Matcher m = WAIT.matcher(text);
        if (!m.matches()) return 0;
        long seconds = 0;
        for (int i = 1; i <= 3; i++) seconds = seconds * 60 + (m.group(i) == null ? 0 : Digits.large(m.group(i)));
        return seconds * 1000;
    }

    /** O queijo do pet Rat dá sorte por um minuto. */
    public static boolean cheese(String text) { return text.startsWith("CHEESE! ") && text.contains(" buffed you"); }

    public static Hint hint(String text) {
        Matcher m = HINT.matcher(text.strip());
        if (!m.matches()) return null;
        int height = Digits.whole(m.group(1));
        double angle = Math.toRadians(Digits.real(m.group(3)));
        if (angle <= 0.01 || angle > 1.56) return null;
        return new Hint(m.group(2).equals("above") ? height : -height, height / Math.tan(angle));
    }

    public static double price(List<String> lines) {
        for (String line : lines) {
            Matcher m = PRICE.matcher(line.strip());
            if (m.matches()) return number(m.group(1));
        }
        return 0;
    }

    /** @return as moedas na bolsa, ou -1 */
    public static double purse(List<String> board) {
        for (String line : board) {
            Matcher m = PURSE.matcher(line.strip());
            if (m.matches()) return Digits.real(m.group(1));
        }
        return -1;
    }

    /** O nome do lugar que o placar mostra depois do símbolo. */
    public static String place(List<String> board) {
        for (String line : board) {
            Matcher m = PLACE.matcher(line);
            if (m.find()) return m.group(1).strip();
        }
        return "";
    }

    /** @return a próxima meta de Endermen da Final Destination, ou zero no fim */
    public static int nextKills(int kills) {
        for (int k : KILLS) if (kills < k) return k;
        return 0;
    }
}
