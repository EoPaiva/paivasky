package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.exemplo.paivapack.core.TabGrid.Cell;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TabGridTest {
    private static String kinds(List<Cell> column) { return String.join(" ", column.stream().map(c -> c.kind().name()).toList()); }

    @Test
    void eightyLinesAreFourColumnsOfTwentyAsInTheGame() {
        List<String> tab = new ArrayList<>();
        for (int c = 0; c < 4; c++) {
            tab.add(c < 2 ? "         Players (23)" : "               Info");
            for (int i = 1; i < 20; i++) tab.add(c == 0 ? "[" + (300 - i) + "] Jogador" + i : c == 2 && i == 1 ? "Area: Hub" : c == 2 && i == 2 ? " Server: mini12A" : "");
        }
        List<List<Cell>> all = TabGrid.of(tab);
        assertEquals(List.of(20, 20, 20, 20), all.stream().map(List::size).toList());
        assertEquals("TITLE" + " PLAYER".repeat(19), kinds(all.get(0)));
        assertEquals("TITLE" + " EMPTY".repeat(19), kinds(all.get(1)), "a coluna vazia continua no lugar");
        assertEquals("TITLE LINE LINE" + " EMPTY".repeat(17), kinds(all.get(2)));
        assertEquals(41, all.get(2).get(1).at());
    }

    @Test
    void aShortListIsOneColumn() {
        assertEquals("LINE LINE PLAYER LINE", kinds(TabGrid.of(List.of("Area: Hub", " Gems: 1", "[12] Ana", "    longe do alto")).getFirst()));
        assertEquals(List.of(), TabGrid.of(List.of()));
    }

    @Test
    void twentyOneLinesMakeTwoColumnsLikeTheGame() {
        List<List<Cell>> all = TabGrid.of(java.util.Collections.nCopies(21, "linha"));
        assertEquals(List.of(11, 10), all.stream().map(List::size).toList());
        assertEquals(11, all.get(1).getFirst().at());
    }

    @Test
    void columnsAreEqualWhileTheyFitAndNeverCutAText() {
        assertArrayEquals(new int[] {120, 120, 120}, TabGrid.widths(new int[] {80, 120, 60}, 400));
        assertArrayEquals(new int[] {90, 120, 90}, TabGrid.widths(new int[] {80, 120, 60}, 300));
        assertArrayEquals(new int[] {80, 120, 60}, TabGrid.widths(new int[] {80, 120, 60}, 200), "sem espaço, cada uma com o seu: quem desenha diminui a letra");
    }
}
