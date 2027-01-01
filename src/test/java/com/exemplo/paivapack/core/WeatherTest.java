package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class WeatherTest {
    @Test void theLinesOfTheTab() {
        assertEquals(List.of(new Weather.State("Thunderstorm", Weather.When.SOON, 7 * 60_000, "in 7m")), Weather.read(List.of("Area: Hub", "Thunderstorm: in 7m")));
        assertEquals(new Weather.State("Tropical Rain", Weather.When.NOW, 60_000, "for 1m 0s"), Weather.read(List.of("Tropical Rain: for 1m 0s")).getFirst());
        assertEquals(new Weather.State("Thunder", Weather.When.NOW, 150_000, "2m 30s left"), Weather.read(List.of("Thunder: 2m 30s left")).getFirst());
        assertEquals(new Weather.State("Rain", Weather.When.UNKNOWN, 84_000, "1m 24s"), Weather.read(List.of("Rain: 1m 24s")).getFirst(), "o jogo não diz se é o fim ou o começo");
        assertEquals(Weather.When.NONE, Weather.read(List.of("Rain: No rain!")).getFirst().when());
        assertTrue(Weather.read(List.of("Rainbow: in 7m", "Combat 54: 45.2%")).isEmpty());
    }

    private static List<Weather.News> see(Weather w, String line) { return w.look(Weather.read(List.of(line))); }

    @Test void itTellsOnce() {
        Weather w = new Weather();
        assertTrue(see(w, "Thunderstorm: in 7m").isEmpty());
        assertEquals(List.of(new Weather.News("Thunderstorm", Weather.When.SOON)), see(w, "Thunderstorm: in 58s"));
        assertTrue(see(w, "Thunderstorm: in 40s").isEmpty());
        assertEquals(List.of(new Weather.News("Thunderstorm", Weather.When.NOW)), see(w, "Thunderstorm: for 5m 0s"));
        assertTrue(see(w, "Thunderstorm: for 4m 0s").isEmpty());
        assertEquals(List.of(new Weather.News("Thunderstorm", Weather.When.NONE)), see(w, "Thunderstorm: in 20m"));
        assertEquals(1, see(w, "Thunderstorm: in 30s").size(), "a próxima avisa de novo");
    }

    @Test void arrivingInTheMiddleIsNotNews() {
        Weather w = new Weather();
        assertTrue(see(w, "Thunderstorm: for 5m 0s").isEmpty());
        w.clear();
        assertTrue(see(w, "Thunderstorm: for 4m 0s").isEmpty());
    }

    @Test void aLineThatVanishesForAMomentIsNotTheEnd() {
        Weather w = new Weather();
        see(w, "Thunderstorm: for 5m 0s");
        assertTrue(see(w, "Area: Hub").isEmpty());
        assertTrue(see(w, "Thunderstorm: for 4m 58s").isEmpty());
    }
}
