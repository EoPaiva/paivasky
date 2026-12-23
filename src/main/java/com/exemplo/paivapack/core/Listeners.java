package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Quem ouve o que o servidor manda. O erro de um não chega aos outros nem ao jogo, que cairia do servidor. */
public final class Listeners<T> {
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    private final List<Consumer<T>> all = new ArrayList<>();
    private final String name;
    private boolean told;

    public Listeners(String name) { this.name = name; }

    public void add(Consumer<T> listener) { all.add(listener); }

    public void send(T what) {
        for (Consumer<T> l : all) {
            try {
                l.accept(what);
            } catch (RuntimeException e) {
                if (!told) LOG.warn("Uma função falhou ao ler {}", name, e);
                told = true;
            }
        }
    }
}
