package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Onde cada botão do menu principal fica no desenho do mod. Os botões são os do jogo e os dos outros mods; aqui só se decide o lugar. */
public final class TitleList {
    /** NEWS: o aviso de versão nova, ao lado do número da versão. LEAVE: não tem o que escrever, e continua como o dono dele fez. */
    public enum Place { MAIN, SMALL, CREDIT, NEWS, LEAVE }

    /** Mods que fazem o próprio menu ou a própria abertura. Com um deles, o do PaivaSky não aparece. */
    private static final List<String> MENUS = List.of("fancymenu");
    private static final List<String> LOADERS = List.of("drippyloadingscreen", "rrls", "dark-loading-screen");
    /** Um botão desta largura é uma linha inteira do menu do jogo. */
    private static final int WHOLE = 150;

    private TitleList() { }

    public static boolean taken(Predicate<String> loaded) { return MENUS.stream().anyMatch(loaded); }

    public static boolean loadingTaken(Predicate<String> loaded) { return LOADERS.stream().anyMatch(loaded); }

    /** Falso se outro mod trocou os botões do jogo pelos dele. */
    public static boolean plain(Collection<String> keys) { return keys.containsAll(List.of("menu.singleplayer", "menu.multiplayer", "menu.options", "menu.quit")); }

    /** @param key o nome do texto no jogo, ou vazio se o botão não é dele */
    public static Place place(String key, String text, int width) {
        if (text.isBlank()) return Place.LEAVE;
        return switch (key) {
            case "menu.singleplayer", "menu.multiplayer", "menu.online" -> Place.MAIN;
            case "title.credits" -> Place.CREDIT;
            default -> width >= WHOLE ? Place.MAIN : Place.SMALL;
        };
    }

    /** A ordem da linha pequena: opções primeiro, sair por último, e o resto como veio. */
    public static List<Integer> order(List<String> keys) {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) all.add(i);
        all.sort(Comparator.comparingInt(i -> keys.get(i).equals("menu.options") ? 0 : keys.get(i).equals("menu.quit") ? 2 : 1));
        return all;
    }

    public static String label(String text) {
        String clean = text.strip().replaceFirst("\\s*(?:\\.\\.\\.|…)$", "");
        return clean.isEmpty() ? text.strip() : clean;
    }

    /** Quantas linhas grandes cabem na altura que há; pelo menos uma. */
    public static int fits(int count, float room, float step) { return Math.min(count, Math.max(1, (int) ((room + 1) / step))); }
}
