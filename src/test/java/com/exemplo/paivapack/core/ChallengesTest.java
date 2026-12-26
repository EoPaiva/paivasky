package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.Challenges.Kind;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChallengesTest {
    private static final long DAY = 86_400_000;
    private static final long TODAY = 100 * DAY;
    private final List<RunLog.Run> runs = new ArrayList<>();

    @BeforeEach
    void portuguese() { Words.use("pt", ""); }

    private RunLog.Run run(String floor, long when, int seconds, int secrets, boolean died) {
        RunLog.Run r = new RunLog.Run();
        r.floor = floor;
        r.when = when;
        r.time = seconds * 1000L;
        TeamRun.Part me = new TeamRun.Part();
        me.name = "Eu";
        me.secrets = secrets;
        r.team.add(me);
        if (died) r.falls.add(new RunLog.Fall("Eu", "Necron", 1));
        runs.add(r);
        return r;
    }

    private void usual() { for (int i = 0; i < 10; i++) run("F7", TODAY - (i + 1) * 3_600_000, 350 + i * 2, 8, i % 2 == 0); }

    private List<Challenges.Challenge> today() { return Challenges.today(runs, "Eu", 20e6, TODAY); }

    private Challenges.Challenge find(Kind kind) { return today().stream().filter(c -> c.kind() == kind).findFirst().orElse(null); }

    @Test
    void alittleBetterThanUsual() {
        usual();
        Challenges.Challenge pace = find(Kind.PACE);
        assertEquals("F7", pace.floor());
        assertEquals(345_000, pace.goal(), "a mediana é 5:59, menos 3%, de 5 em 5 segundos");
        assertEquals("Termine a F7 em menos de 5:45", pace.text());
        assertEquals(10, find(Kind.SECRETS).goal());
        assertEquals("Ache 10 secrets em uma F7", find(Kind.SECRETS).text());
        assertEquals("Faça 3 F7 seguidas sem morrer", find(Kind.CLEAN).text());
        assertEquals(24e6, find(Kind.COINS).goal());
        assertEquals("Ganhe 24M jogando", find(Kind.COINS).text());
    }

    @Test
    void todaysRunsDoNotMoveTheTarget() {
        usual();
        long goal = (long) find(Kind.PACE).goal();
        run("F7", TODAY + 1, 200, 20, false);
        assertEquals(goal, find(Kind.PACE).goal());
    }

    @Test
    void withoutHistoryThereIsNothingToAsk() {
        assertEquals(List.of(), Challenges.today(runs, "Eu", 0, TODAY));
        for (int i = 0; i < 4; i++) run("F7", TODAY - 1000 - i, 300, 8, true);
        assertEquals(List.of(), Challenges.today(runs, "Eu", 0, TODAY), "quatro corridas ainda enganam");
        assertNull(find(Kind.PACE));
        assertEquals(1, today().size());
    }

    @Test
    void whoNeverDiesIsNotAskedNotToDie() {
        for (int i = 0; i < 10; i++) run("M4", TODAY - 1000 - i, 300, -1, false);
        assertNull(find(Kind.CLEAN));
        assertNull(find(Kind.SECRETS), "sem saber os secrets não há alvo");
        assertEquals("M4", find(Kind.PACE).floor());
    }

    @Test
    void theFloorPlayedMostLately() {
        for (int i = 0; i < 30; i++) run("F5", TODAY - 40 * DAY - i, 200, 5, true);
        for (int i = 0; i < 6; i++) run("M3", TODAY - 1000 - i, 240, 5, true);
        for (int i = 0; i < 9; i++) run("K5", TODAY - 1000 - i, 100, 5, true);
        assertEquals("M3", find(Kind.PACE).floor(), "Kuudra não é dungeon");
    }

    @Test
    void progress() {
        usual();
        assertEquals(0, find(Kind.PACE).done(runs, "Eu", 0, TODAY));
        run("F7", TODAY + 1000, 350, 9, false);
        assertFalse(find(Kind.PACE).ready(runs, "Eu", 0, TODAY));
        run("F6", TODAY + 2000, 100, 30, false);
        assertFalse(find(Kind.PACE).ready(runs, "Eu", 0, TODAY), "outro andar");
        assertEquals(9, find(Kind.SECRETS).done(runs, "Eu", 0, TODAY));
        run("F7", TODAY + 3000, 344, 10, false);
        assertTrue(find(Kind.PACE).ready(runs, "Eu", 0, TODAY));
        assertTrue(find(Kind.SECRETS).ready(runs, "Eu", 0, TODAY));
        assertEquals(2, find(Kind.CLEAN).done(runs, "Eu", 0, TODAY));
        run("F7", TODAY + 4000, 400, 1, true);
        assertEquals(2, find(Kind.CLEAN).done(runs, "Eu", 0, TODAY), "vale a melhor sequência do dia");
        run("F7", TODAY + 5000, 400, 1, false);
        assertFalse(find(Kind.CLEAN).ready(runs, "Eu", 0, TODAY), "morrer recomeça a sequência");
        assertFalse(find(Kind.COINS).ready(runs, "Eu", 23.9e6, TODAY));
        assertTrue(find(Kind.COINS).ready(runs, "Eu", 24e6, TODAY));
    }

    @Test
    void aRunWithoutATimeIsNotARecord() {
        usual();
        run("F7", TODAY + 1000, 0, 0, false);
        assertFalse(find(Kind.PACE).ready(runs, "Eu", 0, TODAY));
    }

    @Test
    void daysInARow() {
        Notebook book = new Notebook();
        assertEquals(0, Challenges.streak(book, 10));
        assertEquals(1, Challenges.finished(book, 10));
        assertEquals(1, Challenges.finished(book, 10), "o segundo do dia não soma outro dia");
        assertEquals(2, Challenges.finished(book, 11));
        assertEquals(2, Challenges.streak(book, 12), "hoje ainda dá tempo");
        assertEquals(0, Challenges.streak(book, 13));
        assertEquals(1, Challenges.finished(book, 13));
        assertEquals(2, book.get("desafio.recorde"));
    }

    @Test
    void whatIsUsuallyEarnedByPlaying() {
        Notebook book = new Notebook();
        assertEquals(0, Challenges.usual(book, 10));
        book.set("extrato.8.PLAY.in", 10_000_000);
        book.set("extrato.9.PLAY.in", 30_000_000);
        book.set("extrato.9.AUCTION.in", 900_000_000);
        book.set("extrato.9.PLAY.out", 5_000_000);
        book.set("extrato.10.PLAY.in", 500_000_000);
        book.set("extrato.2.PLAY.in", 500_000_000);
        assertEquals(20e6, Challenges.usual(book, 10), "só os dias jogados da semana antes de hoje");
        assertEquals(500e6, Challenges.earned(book, 10));
    }
}
