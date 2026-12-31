package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class FinderTest {
    private static Finder.Doc<String> doc(String id, String name, String other, String about, String place, boolean on) {
        return new Finder.Doc<>(id, name, List.of(other), about, id.equals("chat") ? List.of("Tamanho da letra") : List.of(), List.of(place), () -> on);
    }

    private final Finder<String> finder = new Finder<>(List.of(
            doc("mapa", "Mapa da dungeon", "Dungeon map", "Salas, portas e o time.", "Dungeon", true),
            doc("pesca", "Painel de pesca", "Fishing panel", "Tempo da isca e criaturas.", "Pesca", false),
            doc("isca", "Isca acabando", "Bait running out", "Avisa antes de acabar.", "Pesca", true),
            doc("chat", "Chat novo", "New chat", "Abas, busca e cores por canal.", "Chat", true),
            doc("mineracao", "Lucro da mineração", "Mining profit", "Quanto rende por hora.", "Mineração", false)));

    @Test void quemTemNoNomeVemPrimeiro() { assertEquals(List.of("isca", "pesca"), finder.search("isca")); }

    @Test void achaNosDoisIdiomasESemAcento() {
        assertEquals(List.of("pesca"), finder.search("fishing"));
        assertEquals(List.of("mineracao"), finder.search("MINERACAO"));
    }

    @Test void perdoaErroDeDigitacaoEEspacoEsquecido() {
        assertEquals(List.of("mapa"), finder.search("dugneon map"));
        assertEquals(List.of("mapa"), finder.search("mapadungeon"));
        assertEquals(List.of("mineracao"), finder.search("mineraçao lucor"));
    }

    @Test void umaPalavraQueNaoExisteEsvaziaALista() {
        assertTrue(finder.search("mapa xyzw").isEmpty());
        assertTrue(finder.search("").isEmpty());
    }

    @Test void achaPeloAjusteEPelaPagina() {
        assertEquals(List.of("chat"), finder.search("letra"));
        assertEquals(List.of("pesca", "isca"), finder.search("pesca"));
    }

    @Test void ligadasEDesligadasFiltramNaOrdemDoMenu() {
        assertEquals(List.of("mapa", "isca", "chat"), finder.search("ligadas"));
        assertEquals(List.of("pesca", "mineracao"), finder.search("off"));
        assertEquals(List.of("isca"), finder.search("pesca ligada"));
    }

    @Test void palavraPequenaNaoTiraNinguem() { assertEquals(List.of("pesca"), finder.search("painel da pesca")); }
}
