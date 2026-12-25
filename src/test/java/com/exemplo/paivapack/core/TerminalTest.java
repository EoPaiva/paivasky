package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class TerminalTest {
    private static Terminal.Cell cell(int slot, String item, String name, int count) { return new Terminal.Cell(slot, item, name, count, false); }

    private static List<Integer> slots(List<Terminal.Mark> marks) { return marks.stream().map(Terminal.Mark::slot).toList(); }

    @Test
    void orderShowsTheNextThree() {
        List<Terminal.Mark> marks = Terminal.of("Click in order!").solve(List.of(cell(10, "red_stained_glass_pane", "4", 4),
                cell(11, "lime_stained_glass_pane", "1", 1), cell(12, "red_stained_glass_pane", "2", 2),
                cell(13, "red_stained_glass_pane", "5", 5), cell(14, "red_stained_glass_pane", "3", 3)));
        assertEquals(List.of(12, 14, 10), slots(marks));
        assertEquals(1, marks.getFirst().strength());
    }

    @Test
    void startsWithSkipsWhatWasClicked() {
        assertEquals(List.of(1), slots(Terminal.of("What starts with: 'B'?").solve(List.of(cell(1, "bone", "Bone", 1),
                new Terminal.Cell(2, "bread", "Bread", 1, true), cell(3, "apple", "Apple", 1), cell(4, "black_stained_glass_pane", " ", 1)))));
    }

    @Test
    void colorKnowsOldNamesAndDyes() {
        assertEquals(List.of(1, 2), slots(Terminal.of("Select all the SILVER items!").solve(List.of(
                cell(1, "light_gray_wool", "Light Gray Wool", 1), cell(2, "light_gray_dye", "Light Gray Dye", 1), cell(3, "gray_wool", "Gray Wool", 1)))));
        assertEquals(List.of(1), slots(Terminal.of("Select all the WHITE items!").solve(List.of(cell(1, "bone_meal", "Bone Meal", 1)))));
        assertEquals(List.of(1), slots(Terminal.of("Select all the LIGHT BLUE items!").solve(List.of(
                cell(1, "light_blue_stained_glass", "Light Blue Glass", 1), cell(2, "blue_wool", "Blue Wool", 1)))));
        assertEquals(List.of(), slots(Terminal.of("Select all the BLACK items!").solve(List.of(cell(2, "black_stained_glass_pane", " ", 1)))));
    }

    @Test
    void sameColorAsksForTheFewestClicks() {
        List<Terminal.Mark> marks = Terminal.of("Change all to same color!").solve(List.of(cell(1, "red_stained_glass_pane", "x", 1),
                cell(2, "red_stained_glass_pane", "x", 1), cell(3, "blue_stained_glass_pane", "x", 1), cell(4, "orange_stained_glass_pane", "x", 1),
                cell(5, "black_stained_glass_pane", " ", 1)));
        assertEquals(List.of(new Terminal.Mark(3, "1", 1), new Terminal.Mark(4, "-1", 1)), marks);
    }

    @Test
    void panes() {
        assertEquals(List.of(2), slots(Terminal.of("Correct all the panes!").solve(List.of(
                cell(1, "lime_stained_glass_pane", "On", 1), cell(2, "red_stained_glass_pane", "Off", 1)))));
        assertNull(Terminal.of("Ender Chest"));
    }

    @Test
    void onlyTheRightClickPasses() {
        Terminal order = Terminal.of("Click in order!");
        List<Terminal.Cell> cells = List.of(cell(10, "red_stained_glass_pane", "4", 4), cell(12, "red_stained_glass_pane", "2", 2));
        assertTrue(order.allows(cells, 12, 0));
        assertFalse(order.allows(cells, 10, 0)); // é o terceiro, ainda não
        assertFalse(order.allows(cells, 11, 0));
        assertTrue(order.allows(List.of(), 11, 0)); // os itens ainda não chegaram
    }

    @Test
    void theColorWheelTurnsBothWays() {
        Terminal same = Terminal.of("Change all to same color!");
        List<Terminal.Cell> cells = List.of(cell(1, "red_stained_glass_pane", "", 1), cell(2, "orange_stained_glass_pane", "", 1), cell(3, "orange_stained_glass_pane", "", 1),
                cell(4, "yellow_stained_glass_pane", "", 1));
        assertTrue(same.allows(cells, 1, 0));
        assertFalse(same.allows(cells, 1, 1)); // o direito anda para trás
        assertTrue(same.allows(cells, 4, 1));
        assertFalse(same.allows(cells, 4, 0));
        assertFalse(same.allows(cells, 2, 0)); // já está certo
    }
}
