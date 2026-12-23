package com.exemplo.paivasky.servidor;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.LongSupplier;
import java.util.function.ToLongFunction;

/** Guarda respostas na memória por um tempo e até um tamanho. Dois pedidos iguais ao mesmo tempo viram uma busca só. */
final class Cache<V> {
    interface Load<V> { V get() throws Answer; }

    private static final class Entry<V> {
        final CompletableFuture<V> value = new CompletableFuture<>();
        long until;
        long size;

        Entry(long until) { this.until = until; }
    }

    private static final long ABSENT = 60_000;
    private final Map<String, Entry<V>> all = new LinkedHashMap<>(16, 0.75F, true); // o menos usado fica na frente
    private final long life;
    private final long room;
    private final ToLongFunction<V> size;
    private final LongSupplier clock;
    private long used;

    /** @param life em milésimos; @param room a soma dos tamanhos que cabe */
    Cache(long life, long room, ToLongFunction<V> size, LongSupplier clock) {
        this.life = life;
        this.room = room;
        this.size = size;
        this.clock = clock;
    }

    V get(String key, Load<V> load) throws Answer { return get(key, load, true); }

    /** @param again se vale tentar outra vez quando quem perguntou primeiro foi recusado: o limite era dele, não de quem espera */
    private V get(String key, Load<V> load, boolean again) throws Answer {
        Entry<V> entry;
        boolean mine = false;
        synchronized (all) {
            entry = all.get(key);
            if (entry != null && entry.until <= clock.getAsLong()) {
                drop(key);
                entry = null;
            }
            if (entry == null) {
                entry = new Entry<>(clock.getAsLong() + life);
                all.put(key, entry);
                mine = true;
            }
        }
        if (mine) fill(key, entry, load);
        try {
            return entry.value.join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof Answer a) {
                if (!mine && again && a.status == Answer.BUSY) return get(key, load, false);
                throw a;
            }
            throw new Answer(Answer.BROKEN, "falha interna");
        }
    }

    /** O que já está guardado, ou nulo; nunca faz a busca. */
    V peek(String key) {
        synchronized (all) {
            Entry<V> entry = all.get(key);
            return entry == null || entry.until <= clock.getAsLong() || entry.value.isCompletedExceptionally() ? null : entry.value.getNow(null);
        }
    }

    private void fill(String key, Entry<V> entry, Load<V> load) {
        try {
            V value = load.get();
            synchronized (all) {
                if (all.get(key) == entry) {
                    entry.size = size.applyAsLong(value);
                    used += entry.size;
                    trim(entry);
                }
            }
            entry.value.complete(value);
        } catch (Throwable e) { // quem espera pela mesma resposta não pode ficar preso
            synchronized (all) {
                // "Não existe" também é uma resposta: por um minuto ninguém pergunta de novo
                if (all.get(key) == entry && e instanceof Answer a && a.status == Answer.MISSING) {
                    entry.until = Math.min(entry.until, clock.getAsLong() + ABSENT);
                    entry.size = 1;
                    used++;
                    trim(entry);
                } else if (all.get(key) == entry) drop(key);
            }
            entry.value.completeExceptionally(e);
        }
    }

    private void trim(Entry<V> newest) {
        for (Iterator<Entry<V>> i = all.values().iterator(); used > room && i.hasNext(); ) {
            Entry<V> old = i.next();
            if (old == newest || !old.value.isDone()) continue;
            used -= old.size;
            i.remove();
        }
    }

    private void drop(String key) { used -= all.remove(key).size; }
}
