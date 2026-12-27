package com.exemplo.paivapack.core;

import java.util.Locale;

/** O que se diz de um drop raro: o nome, quanto vale e, na pesca, depois de quantas tentativas. */
public record DropNews(String name, String tier, String label, double worth, String after) {
    /** @param tier a raridade de um pet, ou "" @param label o nome com a quantidade, como "2x Warden Heart" */
    public DropNews(String name, String tier, String label, double worth) { this(name, tier, label, worth, ""); }

    public DropNews with(String end) { return new DropNews(name, tier, label, worth, after + end); }

    /** Em uma linha: "Warden Heart [+54m]", ou "Warden Heart!" sem preço. */
    public String text() {
        String value = value(1);
        return label + (value.isEmpty() ? after.isEmpty() ? "!" : "" : " [" + value + "]") + after;
    }

    /** "+54m", ou vazio sem preço. @param part de 0 a 1, para o número subir até o total */
    public String value(double part) { return worth <= 0 ? "" : "+" + Prices.format(worth * Math.clamp(part, 0, 1)).toLowerCase(Locale.ROOT); }
}
