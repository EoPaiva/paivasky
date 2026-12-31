package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MarkStyle.Shape;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SolverTest {
    private static final Set<Solver> TERMINALS = EnumSet.of(Solver.ORDER, Solver.PANES, Solver.STARTS, Solver.COLORS, Solver.SAME);

    private static Set<Solver> which(java.util.function.Predicate<Solver> has) {
        Set<Solver> all = EnumSet.noneOf(Solver.class);
        for (Solver s : Solver.values()) if (has.test(s)) all.add(s);
        return all;
    }

    /** A página de cada um só mostra os ajustes que ele usa mesmo. */
    @Test void eachPageOffersOnlyWhatTheSolverHas() {
        Set<Solver> world = EnumSet.of(Solver.BOULDER, Solver.BEAMS, Solver.BLAZE, Solver.ICE_PATH, Solver.QUIZ, Solver.MAZE, Solver.WATER);
        Set<Solver> lines = EnumSet.copyOf(world);
        lines.add(Solver.ICE_FILL);
        assertEquals(lines, which(Solver::lines));
        Set<Solver> style = EnumSet.copyOf(lines);
        style.addAll(EnumSet.of(Solver.WEIRDOS, Solver.TIC_TAC_TOE, Solver.SIMON, Solver.TARGETS, Solver.LIGHTS, Solver.SPOTS));
        assertEquals(style, which(Solver::style));
        Set<Solver> texts = EnumSet.copyOf(world);
        texts.addAll(EnumSet.of(Solver.WEIRDOS, Solver.TIC_TAC_TOE, Solver.SAME, Solver.SIMON, Solver.ARROWS, Solver.TARGETS, Solver.SPOTS));
        assertEquals(texts, which(Solver::texts));
        assertEquals(EnumSet.of(Solver.WATER), which(Solver::sounds));
        assertEquals(EnumSet.of(Solver.QUIZ, Solver.WATER), which(Solver::notices));
        assertEquals(EnumSet.of(Solver.LIVID), which(Solver::ownMark));
        assertEquals(TERMINALS, which(Solver::menu));
    }

    @Test void theGroupsOfTheMenu() {
        boolean english = Words.english();
        assertEquals(EnumSet.range(Solver.BOULDER, Solver.WATER), which(s -> s.group().equals(english ? "Puzzles" : "Enigmas")));
        assertEquals(TERMINALS, which(s -> s.group().equals(english ? "Terminals" : "Terminais")));
        assertEquals(EnumSet.range(Solver.SIMON, Solver.SPOTS), which(s -> s.group().equals(english ? "Floor 7 devices" : "Aparelhos do andar 7")));
        assertEquals(EnumSet.of(Solver.LIVID), which(s -> s.group().equals("Boss")));
    }

    /** Sem nenhum enigma ligado a sala nem é olhada: terminal e aparelho não contam. */
    @Test void onlyPuzzlesKeepThePuzzleRoomWatched() {
        Config c = new Config();
        for (Solver s : Solver.values()) if (s.puzzle()) s.set(c, false);
        assertFalse(Solver.anyPuzzle(c));
        for (Solver s : Solver.values()) {
            if (!s.puzzle()) continue;
            s.set(c, true);
            assertTrue(Solver.anyPuzzle(c), s + "");
            s.set(c, false);
        }
    }

    /** Desligar um não pode mexer em nenhum outro, e o campo tem de ser o que o menu mostra. */
    @Test void eachSwitchTurnsOffOnlyItself() throws Exception {
        for (Solver s : Solver.values()) {
            Config c = new Config();
            for (Solver o : Solver.values()) assertTrue(o.on(c), o + " vem ligado");
            s.set(c, false);
            for (Solver o : Solver.values()) assertEquals(o != s, o.on(c), "desligando " + s + ", olhando " + o);
            assertFalse(Config.class.getField(s.option).getBoolean(c), s.option);
            assertSame(s, Solver.named(s.option));
        }
        assertNull(Solver.named("puzzles"));
    }

    @Test void everyPuzzleRoomHasItsSolver() {
        Map<String, Solver> rooms = Map.of("Boxes-Room", Solver.BOULDER, "Creeper-Room", Solver.BEAMS, "Blaze-Room-1-Low", Solver.BLAZE, "Blaze-Room-1-High", Solver.BLAZE, "Ice-Silverfish-Room", Solver.ICE_PATH,
                "Ice-Path", Solver.ICE_FILL, "Trivia-Room", Solver.QUIZ, "Teleport-Pad-Room", Solver.MAZE, "Three-Chests", Solver.WEIRDOS, "Tic-Tac-Toe-1", Solver.TIC_TAC_TOE);
        rooms.forEach((name, solver) -> assertSame(solver, Solver.room(name), name));
        assertSame(Solver.WATER, Solver.room("Water-Puzzle"));
        assertNull(Solver.room("Admin-1"));
    }

    @Test void theTerminalKnowsItsOwnSwitch() {
        assertSame(Solver.ORDER, Terminal.of("Click in order!").solver());
        assertSame(Solver.PANES, Terminal.of("Correct all the panes!").solver());
        assertSame(Solver.SAME, Terminal.of("Change all to same color!").solver());
        assertSame(Solver.STARTS, Terminal.of("What starts with: 'S'?").solver());
        assertSame(Solver.COLORS, Terminal.of("Select all the RED items!").solver());
    }

    private static Config load(Path dir, String json) throws Exception {
        Path file = dir.resolve("opcoes.json");
        Files.writeString(file, json);
        return Config.load(file, dir.resolve("nada.json"));
    }

    /** Quem tinha desligado tudo de uma vez não pode acordar com vinte coisas ligadas. */
    @Test void theOldSwitchesStillCount(@TempDir Path dir) throws Exception {
        Config c = load(dir, "{\"puzzles\":false,\"terminals\":true,\"devices\":false,\"bossHelp\":false,\"starredMobs\":true,\"mobsThroughWalls\":true}");
        for (Solver s : Solver.values()) assertEquals(TERMINALS.contains(s), s.on(c), s + "");
        assertTrue(c.felEsp, "quem já via os Fels continua vendo");
        c.solveBlaze = true;
        c.save();
        Config again = Config.load(dir.resolve("opcoes.json"), dir.resolve("nada.json"));
        assertTrue(again.solveBlaze, "as chaves antigas só valem uma vez");
        assertFalse(again.solveQuiz);
        assertFalse(Files.readString(dir.resolve("opcoes.json")).contains("\"puzzles\""));
    }

    @Test void aNewFileStartsWithTheSolversOnAndNoFelEsp(@TempDir Path dir) throws Exception {
        Config c = load(dir, "{\"mobsThroughWalls\":true,\"solveQuiz\":false}");
        assertFalse(c.felEsp);
        assertFalse(c.solveQuiz);
        assertTrue(c.solveBlaze && c.solveLivid);
    }

    private static MarkStyle over(SolverLook look, Kind kind, MarkStyle base) {
        MarkStyle to = kind.normal.copy();
        look.over(kind, base, to);
        return to;
    }

    @Test void untouchedItLooksLikeTheGeneralStyle() {
        for (Kind k : List.of(Kind.NOW, Kind.SOON, Kind.WRONG, Kind.PUZZLE_LINE)) {
            MarkStyle base = k.normal.copy();
            base.color = 0x123456;
            base.width = 2;
            base.fill = 0.3;
            base.distance = false;
            MarkStyle to = over(SolverLook.PLAIN, k, base);
            assertEquals(List.of(base.on, base.color, base.shape, base.width, base.line, base.fill, base.behind, base.name, base.distance, base.letters),
                    List.of(to.on, to.color, to.shape, to.width, to.line, to.fill, to.behind, to.name, to.distance, to.letters), k + "");
        }
        assertTrue(new SolverLook().plain());
    }

    @Test void theLookOfOneSolverGoesOverTheGeneralOne() {
        SolverLook look = new SolverLook();
        look.now = 0x5FD0E6;
        look.opacity = 0.5;
        look.width = 2;
        look.shape = Shape.EDGES;
        look.texts = look.lines = false;
        MarkStyle base = Kind.NOW.normal.copy();
        base.color = 0xFF0000;
        MarkStyle now = over(look, Kind.NOW, base);
        assertEquals(0x5FD0E6, now.color(look.own(Kind.NOW)), "a cor dele vence a geral");
        assertEquals(List.of(0.5, 0.07, 2.0, Shape.EDGES, false), List.of(now.line, now.fill, now.width, now.shape, now.name));
        assertEquals(0xFF0000, over(look, Kind.WRONG, base).color(0x9BE8BF), "o que ele não mudou segue a geral");
        assertFalse(over(look, Kind.PUZZLE_LINE, Kind.PUZZLE_LINE.normal).on);
        assertSame(Shape.LINE, over(look, Kind.PUZZLE_LINE, Kind.PUZZLE_LINE.normal).shape);
        assertFalse(look.plain());
    }

    @Test void aHandEditedLookCannotBreakTheGame() {
        SolverLook look = new SolverLook();
        look.now = 0x1000000;
        look.opacity = Double.NaN;
        look.width = 90;
        look.shape = Shape.BODY;
        look.fix();
        assertEquals(-1, look.now);
        assertTrue(look.opacity >= 0.1 && look.opacity <= 1);
        assertTrue(look.width >= 0.4 && look.width <= 3);
        assertNull(look.shape);
    }

    /** O botão de voltar ao padrão só aparece quando há o que voltar: cada ajuste sozinho já conta. */
    @Test void anySingleChangeIsAChange() {
        List<Consumer<SolverLook>> changes = List.of(l -> l.now = 0, l -> l.soon = 0, l -> l.wrong = 0, l -> l.opacity = 0.9, l -> l.width = 1.1, l -> l.shape = Shape.EDGES,
                l -> l.lines = false, l -> l.texts = false, l -> l.sounds = false, l -> l.notices = false);
        for (int i = 0; i < changes.size(); i++) {
            SolverLook look = new SolverLook();
            changes.get(i).accept(look);
            assertFalse(look.plain(), "ajuste " + i);
        }
    }

    @Test void eachColorIsItsOwn() {
        SolverLook look = new SolverLook();
        look.now = 0; // preto é uma cor escolhida
        look.soon = 0xFFFFFF;
        look.wrong = 3;
        look.fix();
        assertEquals(List.of(0, 0xFFFFFF, 3, -1), List.of(look.own(Kind.NOW), look.own(Kind.SOON), look.own(Kind.WRONG), look.own(Kind.PUZZLE_LINE)));
    }

    /** A linha usa a cor de quem desenha se qualquer uma das duas foi trocada; sem troca, a geral. */
    @Test void theLineFollowsEitherColor() {
        MarkStyle base = Kind.PUZZLE_LINE.normal.copy();
        base.color = 0x123456;
        SolverLook look = new SolverLook();
        look.soon = 0;
        assertEquals(-1, over(look, Kind.PUZZLE_LINE, base).color);
        look.soon = -1;
        look.now = 0;
        assertEquals(-1, over(look, Kind.PUZZLE_LINE, base).color);
        look.now = -1;
        look.wrong = 5;
        assertEquals(0x123456, over(look, Kind.PUZZLE_LINE, base).color);
        look.texts = true;
        base.on = false;
        assertFalse(over(look, Kind.PUZZLE_LINE, base).on, "a marca geral desligada continua desligada");
    }
}
