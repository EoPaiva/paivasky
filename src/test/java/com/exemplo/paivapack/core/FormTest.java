package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FormTest {
    private static final long MINUTE = 60_000;
    private static final long DAY = 1440 * MINUTE;

    @BeforeEach
    void portuguese() { Words.use("pt", ""); }

    private static RunLog.Run run(String floor, long when, int seconds, int deaths) {
        RunLog.Run r = new RunLog.Run();
        r.floor = floor;
        r.when = when;
        r.time = seconds * 1000L;
        r.deaths = deaths;
        return r;
    }

    /** Uma sessão por dia, com corridas de dez em dez minutos a partir da hora dada. */
    private static void session(List<RunLog.Run> to, int day, int hour, int... seconds) {
        for (int i = 0; i < seconds.length; i++) to.add(run("F7", day * DAY + hour * 60 * MINUTE + i * 10 * MINUTE, seconds[i], i >= 6 ? 2 : 0));
    }

    @Test
    void findsWhenTheLongSessionStartsToHurt() {
        List<RunLog.Run> all = new ArrayList<>();
        for (int d = 0; d < 4; d++) session(all, d, 14, 300, 300, 300, 300, 300, 300, 345, 345, 345);
        assertEquals(List.of("Da 7ª corrida seguida em diante você fica 15% mais lento e morre mais."), Form.lines(all, ZoneOffset.UTC));
    }

    @Test
    void findsTheBestPartOfTheDay() {
        List<RunLog.Run> all = new ArrayList<>();
        for (int d = 0; d < 4; d++) {
            session(all, d, 9, 330, 330);
            session(all, d, 20, 300, 300);
        }
        assertEquals(List.of("Você joga melhor à noite: 9% mais rápido que de manhã."), Form.lines(all, ZoneOffset.UTC));
    }

    @Test
    void floorsAreNotMixed() {
        List<RunLog.Run> all = new ArrayList<>();
        for (int d = 0; d < 8; d++) {
            all.add(run("F1", d * DAY + 9 * 60 * MINUTE, 90, 0));
            all.add(run("M7", d * DAY + 20 * 60 * MINUTE, 400, 0));
        }
        assertEquals(List.of(), Form.lines(all, ZoneOffset.UTC));
    }

    @Test
    void fewRunsSayNothing() {
        List<RunLog.Run> all = new ArrayList<>();
        session(all, 0, 14, 300, 300, 300, 300, 300, 300, 400, 400);
        assertEquals(List.of(), Form.lines(all, ZoneOffset.UTC));
        assertEquals(List.of(), Form.lines(List.of(), ZoneOffset.UTC));
        // Muitas corridas no começo da sessão, mas só duas depois da sétima
        for (int d = 1; d < 5; d++) session(all, d, 14, 300, 300, 300, 300);
        assertEquals(List.of(), Form.lines(all, ZoneOffset.UTC));
    }

    @Test
    void warnsWhenThisSessionGotSlow() {
        List<RunLog.Run> all = new ArrayList<>();
        session(all, 0, 14, 300, 300, 300, 340, 340, 340);
        assertEquals("Suas 3 últimas corridas foram 0:40 mais lentas que as primeiras desta sessão. Uma pausa costuma ajudar.", Form.tired(all));
        all.clear();
        session(all, 0, 14, 300, 300, 300, 305, 305, 305);
        assertNull(Form.tired(all));
        all.clear();
        session(all, 0, 14, 300, 340, 340, 340);
        assertNull(Form.tired(all)); // uma corrida só não é começo de comparação
    }

    @Test
    void theWarningOnlyComparesTheSameFloor() {
        List<RunLog.Run> all = new ArrayList<>();
        for (int i = 0; i < 3; i++) all.add(run("F1", i * 10 * MINUTE, 90, 0));
        for (int i = 3; i < 6; i++) all.add(run("F7", i * 10 * MINUTE, 300, 0));
        assertNull(Form.tired(all));
    }
}
