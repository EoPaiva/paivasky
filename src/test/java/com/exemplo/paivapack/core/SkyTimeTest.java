package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SkyTimeTest {
    @Test void clock() {
        assertEquals("0:05", SkyTime.clock(5_400));
        assertEquals("12:00", SkyTime.clock(720_000));
        assertEquals("1h 02m", SkyTime.clock(3_720_000));
    }

    @Test void shortNumbers() {
        assertEquals("950", SkyTime.number(950));
        assertEquals("12.3k", SkyTime.number(12_345));
        assertEquals("1.2M", SkyTime.number(1_234_567));
        assertEquals("3B", SkyTime.number(3_000_000_000L));
    }

    @Test void starCult() {
        long day = 1_200_000, start = SkyTime.EPOCH;
        assertEquals(6 * day, SkyTime.cultIn(start));                 // dia 1: começa no dia 7
        assertEquals(0, SkyTime.cultIn(start + 6 * day + 1000));      // acontecendo
        assertEquals(7 * day - 300_000, SkyTime.cultIn(start + 6 * day + 300_000)); // acabou às 6h; o próximo é no dia 14
        assertEquals(10 * day - 300_000, SkyTime.cultIn(start + 27 * day + 300_000)); // o mês tem 31 dias
    }

    @Test void everyHourEvents() {
        long hour = 3_600_000;
        assertEquals(hour, SkyTime.darkAuctionIn(SkyTime.EPOCH + 1) + 1);
        assertEquals(20 * 60_000, SkyTime.contestIn(SkyTime.EPOCH)); // leilão às :55, concurso às :15
    }

    @Test void ratePausesWhileThePlayerIsAway() {
        Rate rate = new Rate(120_000);
        rate.add(100, 0);
        rate.add(100, 60_000);
        assertEquals(200, rate.total());
        assertEquals(12_000, rate.perHour(60_000), 1);
        assertEquals(4_000, rate.perHour(3_600_000), 1, "só contam os 2 minutos depois do último ganho");
        rate.add(100, 7_200_000);
        assertEquals(6_000, rate.perHour(7_200_000), 1);
        assertEquals(0, new Rate(1000).perHour(5), 0);
    }
}
