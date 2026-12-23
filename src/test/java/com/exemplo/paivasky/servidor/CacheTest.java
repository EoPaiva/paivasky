package com.exemplo.paivasky.servidor;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class CacheTest {
    private final AtomicLong now = new AtomicLong();
    private final AtomicInteger loads = new AtomicInteger();

    private String load(String value) {
        loads.incrementAndGet();
        return value;
    }

    @Test void theOldestLeavesWhenItIsFull() throws Answer {
        var cache = new Cache<String>(1000, 10, String::length, now::get);
        cache.get("a", () -> load("12345"));
        cache.get("b", () -> load("12345"));
        cache.get("a", () -> load("outro")); // usado agora: fica
        cache.get("c", () -> load("12345"));
        assertEquals("12345", cache.peek("a"));
        assertNull(cache.peek("b"));
        assertEquals(3, loads.get());
        assertEquals("grande demais, mas é o pedido de agora", cache.get("d", () -> load("grande demais, mas é o pedido de agora")));
        assertNull(cache.peek("a"));
    }

    @Test void equalRequestsAtTheSameTimeAreOne() throws Exception {
        var cache = new Cache<String>(1000, 100, String::length, now::get);
        CountDownLatch go = new CountDownLatch(1);
        List<Thread> all = new ArrayList<>();
        List<String> got = java.util.Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < 20; i++) {
            all.add(Thread.ofVirtual().start(() -> {
                try {
                    got.add(cache.get("a", () -> {
                        try {
                            go.await();
                        } catch (InterruptedException e) {
                            throw new IllegalStateException(e);
                        }
                        return load("um");
                    }));
                } catch (Answer e) {
                    got.add("erro");
                }
            }));
        }
        go.countDown();
        for (Thread t : all) t.join();
        assertEquals(1, loads.get());
        assertEquals(java.util.Collections.nCopies(20, "um"), got);
    }

    @Test void anErrorIsNotKept() throws Answer {
        var cache = new Cache<String>(1000, 100, String::length, now::get);
        assertEquals(429, assertThrows(Answer.class, () -> cache.get("a", () -> { throw new Answer(429, "x"); })).status);
        assertEquals(502, assertThrows(Answer.class, () -> cache.get("a", () -> { throw new IllegalStateException(); })).status);
        assertEquals("bom", cache.get("a", () -> "bom"));
        now.set(1000);
        assertNull(cache.peek("a"));
    }

    @Test void inventedNamesDoNotFillTheMemory() {
        var cache = new Cache<String>(1000, 3, String::length, now::get);
        for (String key : List.of("a", "b", "c", "d")) assertThrows(Answer.class, () -> cache.get(key, () -> { loads.incrementAndGet(); throw new Answer(Answer.MISSING, "x"); }));
        assertThrows(Answer.class, () -> cache.get("d", () -> load("não busca")));
        assertEquals(4, loads.get());
        assertDoesNotThrow(() -> cache.get("a", () -> load("1"))); // o mais antigo saiu
        assertEquals(5, loads.get());
    }

    @Test void whoWaitsIsNotRefusedForTheFirstOne() throws Exception {
        var cache = new Cache<String>(1000, 100, String::length, now::get);
        CountDownLatch started = new CountDownLatch(1), go = new CountDownLatch(1);
        Thread first = Thread.ofVirtual().start(() -> assertThrows(Answer.class, () -> cache.get("a", () -> {
            started.countDown();
            try {
                go.await();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            throw new Answer(Answer.BUSY, "x");
        })));
        started.await();
        List<String> got = java.util.Collections.synchronizedList(new ArrayList<>());
        Thread second = Thread.ofVirtual().start(() -> {
            try {
                got.add(cache.get("a", () -> load("bom")));
            } catch (Answer e) {
                got.add("recusado");
            }
        });
        while (second.getState() != Thread.State.WAITING) Thread.onSpinWait();
        go.countDown();
        first.join();
        second.join();
        assertEquals(List.of("bom"), got);
    }
}
