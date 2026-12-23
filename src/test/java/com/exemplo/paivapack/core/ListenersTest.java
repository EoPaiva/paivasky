package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ListenersTest {

    /** Um erro solto ao ler um pacote faria o jogo cair do servidor. */
    @Test
    void oErroDeUmNaoAlcancaOsOutros() {
        Listeners<String> listeners = new Listeners<>("teste");
        List<String> heard = new ArrayList<>();
        listeners.add(s -> { throw new IllegalStateException("de propósito"); });
        listeners.add(heard::add);
        listeners.send("a");
        listeners.send("b");
        assertEquals(List.of("a", "b"), heard);
    }
}
