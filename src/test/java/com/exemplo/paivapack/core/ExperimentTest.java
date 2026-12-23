package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.exemplo.paivapack.core.Terminal.Cell;
import com.exemplo.paivapack.core.Terminal.Mark;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExperimentTest {
    private static Cell clock(String name) { return new Cell(49, "clock", name, 1, false); }

    /** Três botões; o que está em lit brilha. */
    private static List<Cell> board(String clock, int lit) {
        List<Cell> cells = new ArrayList<>(List.of(clock(clock)));
        String[] colors = {"red", "blue", "lime"};
        for (int i = 0; i < 3; i++) {
            cells.add(new Cell(20 + i, colors[i] + (i == lit ? "_terracotta" : "_stained_glass"), colors[i], 1, i == lit));
        }
        return cells;
    }

    @Test
    void chronomatronRepeatsTheNotes() {
        Experiment e = Experiment.of("Chronomatron (High)");
        String remember = "Remember the pattern!";
        for (int note : new int[] {2, -1, 0, -1, 0, -1}) assertEquals(List.of(), e.look(board(remember, note)));
        String timer = "Timer: 9s";
        assertEquals(List.of(new Mark(22, "", 1)), e.look(board(timer, -1)));
        e.clicked(21); // errado: não anda
        assertEquals(List.of(new Mark(22, "", 1)), e.look(board(timer, -1)));
        e.clicked(22);
        assertEquals(List.of(new Mark(20, "", 1)), e.look(board(timer, -1)));
        e.clicked(20);
        e.clicked(20);
        assertEquals(List.of(), e.look(board(timer, -1)));
        // Rodada nova: esquece a antiga
        for (int note : new int[] {1, -1}) e.look(board(remember, note));
        assertEquals(List.of(new Mark(21, "", 1)), e.look(board(timer, -1)));
    }

    @Test
    void ultrasequencerFollowsTheNumbers() {
        Experiment e = Experiment.of("Ultrasequencer (Supreme)");
        e.look(List.of(clock("Remember the pattern!"), new Cell(12, "red_dye", "2", 2, false), new Cell(30, "blue_dye", "1", 1, false),
                new Cell(31, "gray_dye", "3", 3, false), new Cell(13, "gray_stained_glass_pane", " ", 1, false)));
        List<Cell> hidden = List.of(clock("Timer: 8s"), new Cell(12, "gray_stained_glass_pane", " ", 1, false),
                new Cell(30, "gray_stained_glass_pane", " ", 1, false), new Cell(31, "gray_stained_glass_pane", " ", 1, false));
        assertEquals(List.of(new Mark(12, "2", 0.5F), new Mark(30, "1", 1), new Mark(31, "3", 0.2F)), e.look(hidden));
        e.clicked(30);
        assertEquals(List.of(new Mark(12, "2", 1), new Mark(31, "3", 0.5F)), e.look(hidden));
    }

    private static Cell card(int slot, String name) {
        return name.isEmpty() ? new Cell(slot, "cyan_stained_glass", "?", 1, false) : new Cell(slot, "diamond", name, 1, false);
    }

    @Test
    void superpairsRemembersCards() {
        Experiment e = Experiment.of("Superpairs (Metaphysical)");
        e.look(List.of(card(10, "XP 10k"), card(11, "Livro"), card(12, ""), card(13, "")));
        e.look(List.of(card(10, ""), card(11, ""), card(12, "XP 10k"), card(13, "")));
        assertEquals(List.of(new Mark(10, "", 0.5F), new Mark(11, "", 0), new Mark(12, "", 0.5F)),
                e.look(List.of(card(10, ""), card(11, ""), card(12, ""), card(13, ""))));
        Cell wait = new Cell(10, "cyan_stained_glass", "Click a second button!", 1, false);
        assertEquals(List.of(new Mark(10, "", 0.5F), new Mark(11, "", 1)),
                e.look(List.of(wait, card(11, ""), card(12, "XP 10k"), card(13, "Livro"))).stream().filter(m -> m.slot() != 12).toList());
    }

    @Test
    void otherMenusAreNotExperiments() { assertNull(Experiment.of("Experimentation Table")); }
}
