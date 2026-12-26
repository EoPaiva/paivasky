package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.Trail.Leg;
import com.exemplo.paivapack.core.Trail.Square;
import com.exemplo.paivapack.core.Trail.Stop;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Duas salas lado a lado: a primeira de x -200 a -169, a segunda de -168 a -137, com o chão em 69 e os pés em 70. */
class TrailTest {
    private static final List<Cell> CELLS = List.of(new Cell(0, 0), new Cell(1, 0));
    private final Square a = new Square();
    private final Square b = new Square();

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2) {
        for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) (x < -168 ? a : b).solid(x + 200 & 31, y, z + 200);
    }

    /** O chão das duas e a parede entre elas, com a passagem em z -186 a -184. */
    private void rooms() {
        fill(-200, 69, -200, -137, 69, -169);
        fill(-170, 70, -200, -168, 90, -187);
        fill(-170, 70, -183, -168, 90, -169);
        fill(-170, 74, -186, -168, 90, -184);
    }

    private List<Leg> go(double x, double y, double z, Stop to, int range) {
        Trail trail = new Trail(CELLS, List.of(a, b));
        List<Leg> legs = trail.through(x, y, z, List.of(to), range).getFirst();
        // Nenhum ponto da linha dentro de um bloco
        for (Leg leg : legs) for (int i = 1; i < leg.points().size(); i++) {
            double[] p = leg.points().get(i - 1);
            double[] q = leg.points().get(i);
            for (int k = 0; k <= 200; k++) {
                double t = leg.warp() ? k / 200.0 * 0.97 : k / 200.0;
                int[] at = {(int) Math.floor(p[0] + (q[0] - p[0]) * t), (int) Math.floor(p[1] + (q[1] - p[1]) * t), (int) Math.floor(p[2] + (q[2] - p[2]) * t)};
                assertFalse(trail.solid(at[0], at[1], at[2]) && !(leg.warp() && at[0] == (int) Math.floor(q[0]) && at[1] == (int) Math.floor(q[1]) && at[2] == (int) Math.floor(q[2])),
                        "dentro da parede em " + at[0] + " " + at[1] + " " + at[2]);
            }
        }
        return legs;
    }

    private static double length(List<Leg> legs) {
        double all = 0;
        for (Leg leg : legs) for (int i = 1; i < leg.points().size(); i++) {
            double[] p = leg.points().get(i - 1);
            double[] q = leg.points().get(i);
            all += Math.sqrt(Math.pow(p[0] - q[0], 2) + Math.pow(p[1] - q[1], 2) + Math.pow(p[2] - q[2], 2));
        }
        return all;
    }

    private static final Stop DOOR = new Stop(-140, 70, -172, 1);

    @Test void goesThroughThePassageAndNotTheWall() {
        rooms();
        List<Leg> legs = go(-198.5, 70, -198.5, DOOR, 0);
        assertEquals(1, legs.size());
        assertTrue(legs.getFirst().points().stream().anyMatch(p -> p[0] > -170 && p[0] < -167 && p[2] > -186 && p[2] < -183), "passa pela abertura");
        assertEquals(-140 + 0.5, legs.getFirst().points().getLast()[0], 1.5);
        assertTrue(length(legs) < 70, "uma linha curta e reta: " + length(legs));
    }

    @Test void aroundAWallInTheMiddleOfTheRoom() {
        rooms();
        fill(-160, 70, -200, -160, 90, -172); // só sobra um lado
        List<Leg> legs = go(-198.5, 70, -198.5, new Stop(-145, 70, -198, 1), 0);
        assertTrue(legs.getFirst().points().stream().anyMatch(p -> p[2] > -172));
    }

    @Test void stepsAndJumps() {
        rooms();
        fill(-190, 70, -200, -188, 70, -169); // um degrau
        assertEquals(1, go(-198.5, 70, -198.5, DOOR, 0).size());
        fill(-190, 71, -200, -188, 71, -169); // agora dois: alto demais
        assertTrue(go(-198.5, 70, -198.5, DOOR, 0).stream().anyMatch(Leg::warp));
    }

    /** O chão da segunda sala some no meio: a pé não dá, e de um lado se vê o outro. */
    private void pit() {
        fill(-200, 69, -200, -160, 69, -169);
        fill(-148, 69, -200, -137, 69, -169);
    }

    @Test void warpsOnlyWhereThereIsNoOtherWay() {
        pit();
        List<Leg> legs = go(-198.5, 70, -198.5, DOOR, 0);
        assertEquals(3, legs.size());
        assertFalse(legs.getFirst().warp());
        assertTrue(legs.get(1).warp());
        double[] eye = legs.get(1).points().getFirst();
        double[] block = legs.get(1).points().getLast();
        assertTrue(eye[0] < -159 && block[0] > -148, "de um lado do vão para o outro");
        assertEquals(69, (int) Math.floor(block[1]), "mira no bloco do chão");
        fill(-159, 69, -190, -149, 69, -188); // uma ponte
        assertEquals(1, go(-198.5, 70, -198.5, DOOR, 0).size());
    }

    @Test void theWarpNeedsAClearLine() {
        pit();
        fill(-154, 30, -200, -154, 157, -170); // só se vê o outro lado pelo canto
        List<Leg> legs = go(-198.5, 70, -198.5, DOOR, 0);
        assertTrue(legs.get(1).warp());
        fill(-154, 30, -169, -154, 157, -169);
        assertTrue(go(-198.5, 70, -198.5, DOOR, 0).isEmpty(), "sem caminho nenhum, não há linha");
    }

    @Test void twoWarpsWhenOneIsNotEnough() {
        fill(-200, 69, -200, -190, 69, -169);
        fill(-190, 60, -200, -190, 157, -172); // esconde o fim de quem está no começo
        fill(-175, 69, -171, -172, 69, -169); // uma ilha
        fill(-172, 60, -200, -172, 157, -190);
        fill(-150, 69, -200, -137, 69, -190);
        List<Leg> legs = go(-198.5, 70, -180.5, new Stop(-140, 70, -198, 1), 0);
        long warps = legs.stream().filter(Leg::warp).count();
        assertTrue(warps == 1 || warps == 2, "" + warps);
    }

    @Test void withTheItemALongWayRoundBecomesAWarp() {
        rooms();
        for (int i = 0; i < 3; i++) { // um zigue-zague baixo: dá para ver por cima
            fill(-164 + i * 8, 70, i % 2 == 0 ? -200 : -198, -164 + i * 8, 71, i % 2 == 0 ? -171 : -169);
        }
        Stop end = new Stop(-139, 70, -199, 1);
        assertFalse(go(-166.5, 70, -198.5, end, 0).stream().anyMatch(Leg::warp), "sem o item, a pé");
        assertTrue(go(-166.5, 70, -198.5, end, 57).stream().anyMatch(Leg::warp), "com ele, por cima");
        assertFalse(go(-198.5, 70, -198.5, new Stop(-180, 70, -198, 1), 57).stream().anyMatch(Leg::warp), "perto, a pé");
    }

    @Test void lavaIsNotAFloorAndLaddersAreClimbed() {
        rooms();
        for (int z = 0; z < 32; z++) a.bad(10, 70, z);
        assertTrue(go(-198.5, 70, -198.5, DOOR, 0).stream().noneMatch(l -> l.points().stream().anyMatch(p -> p[0] > -190 && p[0] < -189 && p[1] < 71)));
        fill(-150, 70, -200, -137, 76, -169);
        for (int y = 70; y <= 76; y++) b.climb(17, y, 5);
        List<Leg> legs = go(-164.5, 70, -185.5, new Stop(-140, 77, -180, 1), 0);
        assertEquals(1, legs.size());
        assertEquals(77.15, legs.getFirst().points().getLast()[1], 0.01);
    }

    @Test void moreThanOneStop() {
        rooms();
        List<List<Leg>> all = new Trail(CELLS, List.of(a, b)).through(-198.5, 73, -198.5, List.of(new Stop(-180, 70, -190, 1), new Stop(-180, 120, -190, 1), DOOR), 0);
        assertEquals(1, all.get(0).size());
        assertTrue(all.get(1).isEmpty(), "um mob no ar não tem chão perto");
        double[] end = all.get(0).getFirst().points().getLast();
        assertArrayEquals(end, all.get(2).getFirst().points().getFirst(), 1e-6);
    }

    @Test void biggestDungeonIsQuick() {
        List<Cell> cells = new java.util.ArrayList<>();
        List<Square> read = new java.util.ArrayList<>();
        for (int i = 0; i < 12; i++) {
            Square s = new Square();
            for (int x = 0; x < 32; x++) for (int z = 0; z < 32; z++) for (int y = 69; y < 100; y += 6) if (i != 6) s.solid(x, y, z);
            cells.add(new Cell(i % 6, i / 6));
            read.add(s);
        }
        long from = System.nanoTime();
        new Trail(cells, read).through(-198.5, 70, -198.5, List.of(new Stop(-20, 70, -140, 1)), 57);
        long ms = (System.nanoTime() - from) / 1_000_000;
        System.out.println("rota em 12 quadrados: " + ms + " ms");
        assertTrue(ms < 3000, ms + " ms");
    }

    @Test void theCornerIsCutInsideItsBlock() {
        List<double[]> soft = Walk.soften(List.of(new double[] {0.5, 70, 0.5}, new double[] {20.5, 70, 0.5}, new double[] {20.5, 70, 20.5}));
        for (double[] p : soft) assertTrue(p[2] < 1 || p[0] > 20, "cortou a quina em " + p[0] + " " + p[2]);
    }

    @Test void theNearestPieceOfTheLine() {
        List<double[]> line = List.of(new double[] {0, 0, 0}, new double[] {10, 0, 0}, new double[] {10, 0, 10});
        double[] at = Walk.closest(line, 8, 0, 1);
        assertEquals(0, at[0]);
        assertEquals(8, at[1], 1e-9);
        assertEquals(1, at[4], 1e-9);
        assertEquals(1, Walk.closest(line, 11, 0, 6)[0]);
    }

    private List<Leg> quick(double x, double y, double z, Stop to, int warp, int hop) {
        return new Trail(CELLS, List.of(a, b)).through(x, y, z, List.of(to), new Trail.Gear(warp, hop, true)).getFirst();
    }

    /** Com o item, uma reta comprida vira teleportes: cada um cai em chão de verdade, à distância exata do item. */
    @Test void aLongStraightBecomesTeleports() {
        rooms();
        List<Leg> legs = quick(-198.5, 70, -184.5, new Stop(-140, 70, -185, 0), 0, 12);
        List<Leg> hops = legs.stream().filter(Leg::hop).toList();
        assertFalse(hops.isEmpty());
        int count = 0;
        for (Leg h : hops) for (int i = 1; i < h.points().size(); i++, count++) {
            double[] p = h.points().get(i - 1);
            double[] q = h.points().get(i);
            assertEquals(12, Math.hypot(p[0] - q[0], p[2] - q[2]), 1e-6);
            assertEquals(p[1], q[1], 1e-6);
        }
        assertEquals(4, count, "58 blocos: quatro de 12 e o resto a pé");
        for (int i = 1; i < legs.size(); i++) assertArrayEquals(legs.get(i - 1).points().getLast(), legs.get(i).points().getFirst(), 1e-6, "sem buraco entre um pedaço e outro");
        assertEquals(-139.5, legs.getLast().points().getLast()[0], 1);
        assertTrue(quick(-198.5, 70, -184.5, new Stop(-140, 70, -185, 0), 0, 0).stream().noneMatch(Leg::hop), "sem o item, a pé");
        assertTrue(quick(-198.5, 70, -184.5, new Stop(-190, 70, -185, 0), 0, 12).stream().noneMatch(Leg::hop), "perto, a pé");
    }

    @Test void neverTeleportsOverAHoleOrIntoAWall() {
        rooms();
        fill(-190, 70, -200, -190, 90, -172);
        for (Leg h : quick(-198.5, 70, -198.5, DOOR, 0, 12)) for (int i = 1; h.hop() && i < h.points().size(); i++) {
            double[] p = h.points().get(i - 1);
            double[] q = h.points().get(i);
            for (int k = 0; k <= 60; k++) {
                int x = (int) Math.floor(p[0] + (q[0] - p[0]) * k / 60);
                int z = (int) Math.floor(p[2] + (q[2] - p[2]) * k / 60);
                Trail t = new Trail(CELLS, List.of(a, b));
                assertFalse(t.solid(x, 70, z) || t.solid(x, 71, z), "parede em " + x + " " + z);
                assertTrue(t.solid(x, 69, z), "sem chão em " + x + " " + z);
            }
        }
    }

    /** Quem quer ir rápido aceita um Etherwarp que poupa menos, e mais de um se cada um ajuda. */
    @Test void quickUsesWarpsThatSaveLess() {
        rooms();
        Stop end = new Stop(-174, 70, -172, 1);
        assertTrue(go(-198.5, 70, -198.5, end, 57).stream().noneMatch(Leg::warp), "sem pressa, a pé");
        assertTrue(quick(-198.5, 70, -198.5, end, 57, 0).stream().anyMatch(Leg::warp));
        fill(-190, 70, -200, -190, 157, -173); // duas paredes, uma aberta em cada ponta: um só não vê o fim
        fill(-180, 70, -196, -180, 157, -169);
        Stop far = new Stop(-174, 70, -172, 1);
        List<Leg> legs = quick(-198.5, 70, -198.5, far, 57, 0);
        assertTrue(legs.stream().filter(Leg::warp).count() >= 2, "usou " + legs.stream().filter(Leg::warp).count());
    }
}
