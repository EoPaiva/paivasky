package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.StorageGrid.Place;
import java.util.List;
import org.junit.jupiter.api.Test;

class StorageGridTest {
    @Test
    void theScaleShrinksUntilTheEnderChestFits() {
        List<String> four = List.of("Ender Chest 1", "Ender Chest 2", "Ender Chest 3", "Ender Chest 4");
        List<Integer> rows = List.of(5, 5, 5, 5);
        assertEquals(3, StorageGrid.scale(four, rows, 1920, 1080, 4, 8, 130), "três colunas e duas linhas cabem na escala 3");
        assertEquals(4, StorageGrid.scale(four.subList(0, 2), rows.subList(0, 2), 1920, 1080, 4, 8, 130), "o que já cabe não muda");
        assertEquals(2, StorageGrid.scale(four, rows, 1920, 1080, 2, 8, 130), "nunca passa da escala do jogador");
        List<String> many = new java.util.ArrayList<>(four);
        List<Integer> tall = new java.util.ArrayList<>(rows);
        for (int i = 1; i <= 18; i++) {
            many.add("Backpack " + i);
            tall.add(5);
        }
        assertEquals(3, StorageGrid.scale(many, tall, 1920, 1080, 4, 8, 130), "as mochilas rolam");
        assertEquals(2, StorageGrid.scale(many.subList(4, 22), tall.subList(4, 22), 1920, 1080, 4, 8, 130), "só mochilas: a menor que ainda se lê");
        assertEquals(4, StorageGrid.scale(many.subList(4, 22), tall.subList(4, 22), 3840, 2160, 8, 8, 130));
        assertEquals(1, StorageGrid.scale(four, rows, 854, 480, 1, 8, 130));
    }

    private static final List<String> PAGES = List.of("Ender Chest 1", "Ender Chest 2", "Ender Chest 3", "Ender Chest 4", "Backpack 1", "Backpack 2");
    private static final List<Integer> ROWS = List.of(5, 5, 5, 5, 3, 1);

    @Test
    void quatroPaginasCabemEmDuasLinhasDeDuas() {
        StorageGrid g = StorageGrid.of(PAGES.subList(0, 4), ROWS.subList(0, 4), 400);
        assertEquals(2, g.columns);
        assertEquals(2 * 162 + 14, g.width);
        assertEquals(List.of("0,0", "176,0", "0,112", "176,112"), g.places.stream().map(p -> p.x() + "," + p.y()).toList());
        assertEquals(103 + 9 + 103, g.height);
    }

    @Test
    void aLarguraDecideQuantasLadoALado() {
        assertEquals(1, StorageGrid.of(PAGES, ROWS, 100).columns);
        assertEquals(1, StorageGrid.of(PAGES, ROWS, 337).columns);
        assertEquals(2, StorageGrid.of(PAGES, ROWS, 338).columns);
        assertEquals(3, StorageGrid.of(PAGES, ROWS, 620).columns);
        assertEquals(4, StorageGrid.of(PAGES, ROWS, 5000).columns, "mais que quatro fica longe demais para o olho");
        assertEquals(1, StorageGrid.of(PAGES.subList(0, 1), ROWS.subList(0, 1), 5000).columns);
    }

    @Test
    void nenhumaPaginaFicaPorCimaDeOutra() {
        for (int room = 100; room < 900; room += 60) {
            StorageGrid g = StorageGrid.of(PAGES, ROWS, room);
            for (Place a : g.places) {
                assertTrue(a.y() + a.tall() <= g.height && a.x() + StorageGrid.WIDE <= g.width);
                for (Place b : g.places) {
                    boolean apart = a == b || a.x() + StorageGrid.WIDE <= b.x() || b.x() + StorageGrid.WIDE <= a.x() || a.y() + a.tall() <= b.y() || b.y() + b.tall() <= a.y();
                    assertTrue(apart, a + " e " + b);
                }
            }
        }
    }

    @Test
    void aRolagemMostraAPaginaInteiraSemAndarATela() {
        StorageGrid g = StorageGrid.of(PAGES, ROWS, 400);
        assertEquals(0, g.showing("Ender Chest 2", 0, 230));
        assertEquals(224 + 67 - 230, g.showing("Backpack 1", 0, 230), "desce só o que falta");
        assertEquals(61, g.showing("Backpack 1", 61, 230));
        assertEquals(0, g.showing("Ender Chest 1", 61, 230));
        assertEquals(112, g.showing("Ender Chest 3", 0, 60), "maior que a janela: vale o alto");
        assertEquals(0, g.clamp(-50, 230));
        assertEquals(g.height - 230, g.clamp(9999, 230));
        assertEquals(0, g.clamp(50, 9999));
        assertEquals(30, g.showing("Backpack 18", 30, 230), "uma que não existe não mexe em nada");
    }

    @Test
    void oPontoAchaAPaginaEOEspaco() {
        StorageGrid g = StorageGrid.of(PAGES, ROWS, 400);
        Place two = g.at(176 + 20, 13 + 19);
        assertEquals("Ender Chest 2", two.page());
        assertEquals(10, StorageGrid.slot(two, 176 + 20, 13 + 19));
        assertEquals(0, StorageGrid.slot(two, 176, 13));
        assertEquals(44, StorageGrid.slot(two, 176 + 161, 13 + 89));
        assertEquals(-1, StorageGrid.slot(two, 176 + 20, 5), "a linha do nome");
        assertEquals(-1, StorageGrid.slot(two, 175, 20));
        assertEquals(-1, StorageGrid.slot(two, 180, 13 + 90));
        assertNull(g.at(168, 20), "entre as duas");
        assertNull(g.at(20, 106), "entre as linhas");
    }

    @Test
    void oQueNaoCabeInteiroNaoAparece() {
        assertTrue(StorageGrid.inside(0, 18, 100));
        assertTrue(StorageGrid.inside(82, 18, 100));
        assertFalse(StorageGrid.inside(83, 18, 100));
        assertFalse(StorageGrid.inside(-1, 18, 100));
    }
}
