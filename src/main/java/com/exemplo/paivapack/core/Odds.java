package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Contas de sorte. Cada tentativa é um sorteio novo: a seca não aumenta nem diminui a próxima chance. */
public final class Odds {
    private static final Pattern IN = Pattern.compile("([\\d.,]+) ?(?:em|in|/) ?([\\d.,]+)");
    private static final Pattern PERCENT = Pattern.compile("([\\d.,]+) ?%");

    private Odds() { }

    private static void check(double p) { if (!(p >= 0 && p <= 1)) throw new IllegalArgumentException("chance " + p); }

    /** A chance de tentar {@code n} vezes e não sair nenhuma. */
    public static double none(double p, long n) {
        check(p);
        if (n < 0) throw new IllegalArgumentException("tentativas " + n);
        return n == 0 || p == 0 ? 1 : p == 1 ? 0 : Math.exp(n * Math.log1p(-p));
    }

    /** A chance de sair pelo menos uma em {@code n} vezes. */
    public static double some(double p, long n) {
        check(p);
        if (n < 0) throw new IllegalArgumentException("tentativas " + n);
        return n == 0 || p == 0 ? 0 : p == 1 ? 1 : -Math.expm1(n * Math.log1p(-p));
    }

    /** O mesmo quando a chance muda de uma tentativa para a outra. */
    public static double some(List<Double> each) {
        double sum = 0;
        for (double p : each) {
            check(p);
            if (p == 1) return 1;
            sum += Math.log1p(-p);
        }
        return -Math.expm1(sum) + 0.0;
    }

    /** Quantas tentativas até a chance de já ter saído chegar em {@code q}; -1 se nunca chega. */
    public static long tries(double p, double q) {
        check(p);
        if (!(q > 0 && q < 1)) throw new IllegalArgumentException("alvo " + q);
        if (p == 0) return -1;
        if (p == 1) return 1;
        return Math.max(1, (long) Math.ceil(Math.log1p(-q) / Math.log1p(-p) - 1e-12));
    }

    /** A chance de um item escolhido no RNG Meter: cresce com o que já foi guardado, até o triplo. */
    public static double metered(double p, long stored, long need) {
        check(p);
        return need <= 0 || stored <= 0 ? p : stored >= need ? 1 : Math.min(1, p * (1 + 2.0 * stored / need));
    }

    /** "63,40%", "0,1067%". Nunca arredonda para 0% ou 100% o que não é. */
    public static String percent(double p) {
        check(p);
        if (p == 0) return "0%";
        if (p == 1) return "100%";
        if (p < 0.000001) return Words.t("menos de 0,0001%", "under 0.0001%");
        if (p > 0.9999) return Words.t("mais de 99,99%", "over 99.99%");
        String n = String.format(Locale.ROOT, p < 0.01 ? "%.4f" : "%.2f", p * 100);
        if (p < 0.01) n = n.replaceFirst("0{1,2}$", "");
        return Words.t(n.replace('.', ','), n) + "%";
    }

    /** "1 em 937". */
    public static String oneIn(double p) {
        check(p);
        if (p == 0) return Words.t("nunca", "never");
        double n = 1 / p;
        String text = n < 10 && Math.abs(n - Math.round(n)) > 0.05 ? String.format(Locale.ROOT, "%.1f", n) : "" + Math.round(n);
        return Words.t("1 em " + text.replace('.', ','), "1 in " + text);
    }

    /** "1 em 100", "1/100", "0,25%". @return a chance de 0 a 1, ou -1 se não dá para entender */
    public static double read(String text) {
        String typed = text.strip().toLowerCase(Locale.ROOT);
        Matcher m = IN.matcher(typed);
        double p;
        if (m.matches()) p = number(m.group(1)) / number(m.group(2));
        else {
            m = PERCENT.matcher(typed);
            if (!m.matches()) return -1;
            p = number(m.group(1)) / 100;
        }
        return p >= 0 && p <= 1 ? p : -1;
    }

    /** A vírgula é decimal. O ponto é decimal, menos quando separa grupos de três. */
    private static double number(String text) {
        String n = text.contains(",") ? text.replace(".", "").replace(',', '.') : text.matches("[1-9]\\d{0,2}(\\.\\d{3})+") ? text.replace(".", "") : text;
        try {
            return Double.parseDouble(n);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
