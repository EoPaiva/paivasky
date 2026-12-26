package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.List;

/** O que fica parado se o jogador sair agora: forja vazia, Kat livre, coisa pronta para pegar e o que só dá uma vez por dia. */
public final class Leaving {
    /** @param command para ir resolver, ou vazio */
    public record Loose(String text, String command) { }

    static final String FORGE = "parado.forja";
    static final String KAT = "parado.kat";
    private static final int NAMES = 2;

    private Leaving() { }

    /** @param empty quantas forjas estão vazias, ou negativo fora das minas: o Tab só mostra lá */
    public static void forge(Notebook book, int empty) { if (empty >= 0) book.set(FORGE, empty); }

    /** @param ready o que já dá para pegar @param daily o que ainda falta fazer hoje */
    public static List<Loose> list(Notebook book, List<String> ready, List<Daily.Task> daily, boolean forges, boolean kat) {
        List<Loose> all = new ArrayList<>();
        if (!ready.isEmpty()) all.add(new Loose(t("Pronto para pegar", "Ready to collect") + names(ready), ""));
        long empty = forges ? book.get(FORGE) : 0;
        if (empty > 0) all.add(new Loose(empty == 1 ? t("1 forja vazia", "1 empty forge") : empty + t(" forjas vazias", " empty forges"), "warp forge"));
        if (kat && book.get(KAT) > 0) all.add(new Loose(t("Kat sem nenhum pet", "Kat has no pet"), "warp hub"));
        List<String> left = daily.stream().filter(Daily.Task::ready).map(Daily.Task::name).toList();
        if (!left.isEmpty()) all.add(new Loose(t("Falta hoje", "Left today") + names(left), "hoje"));
        return all;
    }

    /** " (5): Fetchur, Puzzler...". O número vem antes, para não sumir quando a janela é pequena. */
    private static String names(List<String> all) {
        String text = ": " + String.join(", ", all.subList(0, Math.min(NAMES, all.size())));
        return all.size() <= NAMES ? text : " (" + all.size() + ")" + text + "...";
    }
}
