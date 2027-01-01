package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** A lista do Tab nas mesmas colunas e linhas em que o jogo a mostra. */
public final class TabGrid {
    public enum Kind { TITLE, LINE, PLAYER, EMPTY }

    /** @param at a linha do jogo de onde veio */
    public record Cell(Kind kind, int at) { }

    /** O jogo começa outra coluna quando passa disto. */
    public static final int ROWS = 20;
    /** O Hypixel centraliza o título de uma coluna com espaços. */
    private static final String CENTERED = "   ";
    private static final Pattern PLAYER = Pattern.compile("\\[\\d+] .+");

    private TabGrid() { }

    /** @param lines na ordem do jogo, sem as cores */
    public static List<List<Cell>> of(List<String> lines) {
        int rows = lines.size();
        for (int columns = 1; rows > ROWS; rows = (lines.size() + columns - 1) / columns) columns++;
        List<List<Cell>> all = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (i % rows == 0) all.add(new ArrayList<>());
            String line = lines.get(i);
            all.getLast().add(new Cell(line.isBlank() ? Kind.EMPTY : i % rows == 0 && line.startsWith(CENTERED) ? Kind.TITLE
                    : PLAYER.matcher(line.strip()).matches() ? Kind.PLAYER : Kind.LINE, i));
        }
        return all;
    }

    /**
     * A largura de cada coluna. No jogo todas são iguais, e o que não cabe passa por cima da coluna do lado; aqui quem precisa de mais espaço o
     * toma das que têm de sobra.
     *
     * @param needs o texto mais largo de cada uma
     * @param room  o que há para todas
     */
    public static int[] widths(int[] needs, int room) {
        int most = 0, sum = 0;
        for (int n : needs) {
            most = Math.max(most, n);
            sum += n;
        }
        int[] all = needs.clone();
        if (sum >= room) return all;
        // Iguais, se couber; senão, o maior piso em que a soma ainda cabe
        for (int floor = Math.min(most, room); floor > 0; floor--) {
            int total = 0;
            for (int n : needs) total += Math.max(n, floor);
            if (total > room) continue;
            for (int i = 0; i < all.length; i++) all[i] = Math.max(needs[i], floor);
            return all;
        }
        return all;
    }
}
