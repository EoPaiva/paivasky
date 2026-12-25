package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.MonthRecap.Day;
import com.exemplo.paivapack.core.RunLog.Run;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class MonthRecapTest {
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);

    private final Notebook book = new Notebook();
    private final RunLog log = new RunLog();
    private final DropLog found = new DropLog();

    private static long at(int month, int day, int hour) { return LocalDateTime.of(2026, month, day, hour, 0).atZone(ZONE).toInstant().toEpochMilli(); }

    private void run(String floor, long when, long time) {
        Run r = new Run();
        r.floor = floor;
        r.when = when;
        r.time = time;
        log.add(r);
    }

    private void drop(String name, long worth, long when) {
        DropLog.Drop d = new DropLog.Drop();
        d.name = name;
        d.worth = worth;
        d.when = when;
        found.add(d);
    }

    private MonthRecap december() { return MonthRecap.of(DECEMBER, book, log, found, ZONE); }

    @Test void onlyWhatHappenedInTheMonth() {
        run("F7", at(11, 30, 23), 300_000);
        run("F7", at(12, 1, 0), 400_000);
        run("M4", at(12, 31, 23), 200_000);
        drop("Velho", 9_000_000, at(11, 30, 23));
        drop("Novo", 5_000_000, at(12, 25, 12));
        MonthRecap m = december();
        assertEquals(31, m.days().size());
        assertEquals(2, m.runs());
        assertEquals(1, m.days().getFirst().runs());
        assertEquals(1, m.days().getLast().runs());
        assertEquals(5_000_000, m.found());
        assertEquals(5_000_000, m.days().get(24).drops());
        assertEquals(3, m.played());
    }

    @Test void recordIsAgainstEveryRunEver() {
        run("F7", at(11, 30, 12), 300_000);
        run("F7", at(12, 2, 12), 400_000);
        run("M4", at(11, 30, 13), 300_000);
        run("M4", at(12, 2, 13), 250_000);
        run("M4", at(12, 2, 14), 260_000);
        run("F1", at(12, 3, 13), 90_000);
        MonthRecap m = december();
        assertEquals(new MonthRecap.Floor("M4", 2, 250_000, true), m.floors().getFirst());
        assertTrue(m.floors().contains(new MonthRecap.Floor("F7", 1, 400_000, false)));
        assertTrue(m.floors().contains(new MonthRecap.Floor("F1", 1, 90_000, false))); // a primeira não é recorde de nada
    }

    @Test void coinsLeaveTheBankOut() {
        long day = LocalDate.of(2026, 12, 10).toEpochDay();
        book.set("extrato." + day + ".PLAY.in", 700);
        book.set("extrato." + day + ".SHOP.out", 200);
        book.set("extrato." + day + ".BANK.in", 9000);
        book.set("extrato." + (day + 1) + ".SHOP.out", 100);
        book.set("extrato." + (day - 10) + ".PLAY.in", 5000); // 30 de novembro
        MonthRecap m = december();
        assertEquals(400, m.coins(book).net());
        Day best = m.richest();
        assertEquals(10, best.date().getDayOfMonth());
        assertEquals(500, best.coins());
        assertFalse(m.empty());
    }

    @Test void anEmptyMonthSaysSo() {
        assertTrue(december().empty());
        assertNull(december().richest());
    }

    @Test void timeCountsOnlyWhileTheGameIsRead() {
        PlayTime time = new PlayTime();
        for (int i = 0; i <= 150; i++) time.seen(book, 5, i * 1000L);
        assertEquals(2, PlayTime.minutes(book, 5));
        time.seen(book, 5, 10_000_000); // o computador dormiu
        time.leave();
        time.seen(book, 6, 10_050_000);
        for (int i = 51; i <= 80; i++) time.seen(book, 6, 10_000_000 + i * 1000L);
        assertEquals(2, PlayTime.minutes(book, 5));
        assertEquals(1, PlayTime.minutes(book, 6)); // 30 s que sobraram e 30 s novos
    }

    @Test void keepsTwoWholeMonths() {
        for (LocalDate today : new LocalDate[] {LocalDate.of(2026, 8, 31), LocalDate.of(2027, 1, 31)}) {
            long first = today.minusMonths(1).withDayOfMonth(1).toEpochDay();
            Notebook kept = new Notebook();
            kept.set("tempo." + first, 10);
            kept.set("tempo." + (first - 1), 10);
            PlayTime.prune(kept, today.toEpochDay());
            assertEquals(10, PlayTime.minutes(kept, first));
            assertEquals(0, PlayTime.minutes(kept, first - 1));
        }
    }

    @Test void writesHoursShort() {
        assertEquals("45m", MonthRecap.hours(45));
        assertEquals("1h 20m", MonthRecap.hours(80));
        assertEquals("2h", MonthRecap.hours(120));
        assertEquals("38h", MonthRecap.hours(38 * 60 + 25));
    }
}
