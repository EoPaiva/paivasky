package com.exemplo.paivapack.core;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/** Uma conta pesada feita fora do desenho. Quem pede recebe a última que terminou; a resposta de um pedido antigo é jogada fora. */
public final class Later<T> {
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PaivaSky-contas");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        return t;
    });

    private volatile Object asked;
    private volatile Object done;
    private volatile T value;

    /**
     * @param key  do que a conta depende; igual ao de antes, nada é refeito
     * @param work só pode olhar para cópias, nunca para o jogo
     */
    public T ask(Object key, Supplier<T> work) {
        if (!Objects.equals(key, asked)) {
            asked = key;
            worker.execute(() -> {
                if (asked != key) return;
                T made = work.get();
                if (asked != key) return;
                value = made;
                done = key;
            });
        }
        return value;
    }

    /** O que está em {@link #ask} já é a resposta do último pedido. */
    public boolean fresh() { return asked != null && done == asked; }

    /** Outro perfil: a resposta de antes não serve mais. */
    public void forget() {
        asked = null;
        done = null;
        value = null;
    }
}
