package com.exemplo.paivapack.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Contas simples: + - * / ^ e parênteses, com 1.5k, 20m, 3b, 64 (st) e porcentagem. */
public final class Calculator {
    private static final int LIMIT = 120;
    private final String text;
    private int at;

    private Calculator(String text) { this.text = text; }

    /** @return NaN se não é uma conta */
    public static double solve(String text) {
        String clean = text.toLowerCase(Locale.ROOT).replaceAll("[\\s,]+", "").replace('x', '*').replace('×', '*').replace('÷', '/');
        if (clean.isEmpty() || clean.length() > LIMIT) return Double.NaN;
        Calculator c = new Calculator(clean);
        double value = c.sum();
        return c.at == clean.length() ? value : Double.NaN;
    }

    /** Como se escreve em uma placa: até uma casa, sem expoente. Nulo se não dá para escrever. */
    public static String written(double value) {
        if (!(value >= 0) || value > 1e13) return null;
        BigDecimal round = BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP);
        return value > 0 && round.signum() == 0 ? null : round.stripTrailingZeros().toPlainString();
    }

    private boolean eat(char c) {
        if (at >= text.length() || text.charAt(at) != c) return false;
        at++;
        return true;
    }

    private double sum() {
        double value = product();
        while (true) {
            if (eat('+')) value += product();
            else if (eat('-')) value -= product();
            else return value;
        }
    }

    private double product() {
        double value = power();
        while (true) {
            if (eat('*')) value *= power();
            else if (eat('/')) value /= power();
            else return value;
        }
    }

    private double power() {
        double value = one();
        return eat('^') ? Math.pow(value, power()) : value;
    }

    private double one() {
        if (eat('-')) return -one();
        if (eat('(')) {
            double inside = sum();
            return eat(')') ? inside : Double.NaN;
        }
        int from = at;
        while (at < text.length() && (Character.isDigit(text.charAt(at)) || text.charAt(at) == '.')) at++;
        if (at == from) return Double.NaN;
        double value;
        try {
            value = Double.parseDouble(text.substring(from, at));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
        if (text.startsWith("st", at)) {
            at += 2;
            return value * 64;
        }
        if (eat('k')) return value * 1e3;
        if (eat('m')) return value * 1e6;
        if (eat('b')) return value * 1e9;
        return eat('%') ? value / 100 : value;
    }
}
