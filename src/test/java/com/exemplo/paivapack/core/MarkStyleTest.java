package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MarkStyle.Shape;
import com.google.gson.Gson;
import java.util.List;
import org.junit.jupiter.api.Test;

class MarkStyleTest {
    @Test void everyKindStartsPlainAndNamed() {
        for (Kind k : Kind.values()) {
            assertTrue(k.normal.plain(k), k.name());
            assertTrue(k.normal.copy().plain(k), k.name());
            assertFalse(k.label().isBlank());
        }
    }

    @Test void aBrokenFileFallsBack() {
        MarkStyle m = new Gson().fromJson("{\"shape\":\"BOLHA\",\"width\":900,\"fill\":-3,\"color\":99999999,\"line\":0}", MarkStyle.class).fix(Kind.SECRET);
        assertEquals(Shape.CORNERS, m.shape);
        assertEquals(4, m.width);
        assertEquals(0, m.fill);
        assertEquals(0, m.line);
        assertEquals(Vivid.of(0x123456), m.color(0x123456));
        assertEquals(Shape.LINE, new Gson().fromJson("{\"shape\":\"BODY\"}", MarkStyle.class).fix(Kind.ROUTE).shape);
        assertEquals(Shape.CORNERS, new Gson().fromJson("{\"shape\":\"BODY\"}", MarkStyle.class).fix(Kind.KEY).shape);
    }

    @Test void oneLookForAllKeepsColorsAndLines() {
        MarkStyle red = Kind.SECRET.normal.copy();
        red.color = 0xFF0000;
        red.width = 2;
        red.shape = Shape.EDGES;
        MarkStyle route = Kind.ROUTE.normal.copy();
        route.take(red);
        assertEquals(Shape.LINE, route.shape);
        assertEquals(2, route.width);
        assertEquals(-1, route.color);
        MarkStyle star = Kind.STAR.normal.copy();
        star.take(red);
        assertEquals(Shape.EDGES, star.shape);
    }

    @Test void beadsKeepTheirDistanceAroundCorners() {
        List<double[]> at = Beads.along(List.of(new double[] {0, 0, 0}, new double[] {3, 0, 0}, new double[] {3, 0, 0}, new double[] {3, 0, 4}), 1, 2, 10);
        assertEquals(4, at.size());
        assertArrayEquals(new double[] {1, 0, 0}, at.get(0), 1e-9);
        assertArrayEquals(new double[] {3, 0, 0}, at.get(1), 1e-9);
        assertArrayEquals(new double[] {3, 0, 4}, at.get(3), 1e-9);
        assertEquals(2, Beads.along(List.of(new double[] {0, 0, 0}, new double[] {100, 0, 0}), 0, 1, 2).size());
        assertTrue(Beads.along(List.of(), 0, 1, 5).isEmpty());
    }

    @Test void namesDoNotCoverEachOther() {
        Spread s = new Spread();
        assertEquals(100, s.place(10, 100, 50, 20));
        assertEquals(79, s.place(30, 105, 50, 20));
        assertEquals(100, s.place(200, 100, 50, 20));
        for (int i = 0; i < 4; i++) s.place(10, 100, 50, 20);
        assertTrue(Float.isNaN(s.place(10, 100, 50, 20)), "longe demais do lugar, melhor não mostrar");
    }

    @Test
    void whatYouLookForStaysStrongBehindWalls() {
        for (Kind k : new Kind[] {Kind.SECRET, Kind.NOW, Kind.KEY, Kind.ROUTE, Kind.OPEN_DOOR, Kind.WITHER_DOOR, Kind.BLOOD_DOOR}) assertEquals(0.85, k.normal.behind, k.name());
        assertEquals(0.6, Kind.OTHER_SECRET.normal.behind);
    }

    @Test void splitKindsKeepWhatThePlayerHadChosen() {
        Config c = new Config();
        MarkStyle outside = c.markToChange(Kind.OTHER);
        outside.color = 0x112233;
        outside.width = 2;
        assertEquals(0x112233, c.mark(Kind.SLAYER).color);
        assertEquals(-1, c.mark(Kind.BOSS).color, "o feixe do boss é só dele");
        assertEquals(2, c.mark(Kind.FARM).width);
        assertEquals(-1, c.mark(Kind.OTHER_LINE).color);
        assertEquals(-1, c.mark(Kind.SECRET).color);
        assertEquals(-1, c.mark(Kind.GYRO).color, "os círculos nunca foram parte dela");
        MarkStyle own = c.markToChange(Kind.SLAYER);
        assertTrue(own.same(c.usual(Kind.SLAYER)), "abrir a tela não muda nada");
        own.color = 0xFF0000;
        assertEquals(0x112233, c.mark(Kind.OTHER).color);
        assertEquals(0xFF0000, c.mark(Kind.SLAYER).color);
        c.markToChange(Kind.OTHER_LINE).width = 3;
        assertEquals(3, c.mark(Kind.WAY).width);
        for (Kind k : Kind.values()) if (k.parent() != null) {
            assertEquals(k.line(), k.parent().line(), k.name());
            assertNull(k.parent().parent(), k.name());
        }
    }

    @Test void shapesThatAreNotBoxesStayThemselves() {
        for (Kind k : Kind.values()) {
            MarkStyle m = k.normal.copy();
            m.take(Kind.SECRET.normal);
            assertEquals(k.shape.free() ? k.shape == Shape.PLAIN ? Shape.PLAIN : Shape.CORNERS : k.shape, m.shape, k.name());
            m.shape = Shape.RING;
            assertEquals(k.shape, m.fix(k).shape, k.name());
            assertTrue(k.group < Kind.GROUPS && !Kind.group(k.group).isBlank(), k.name());
        }
    }

    /** Cor, traço e opacidade: cada uma tem o que ajustar, e o pedido foi "tudo o que fica na tela". */
    @Test void everythingDrawnCanBeChanged() {
        for (Kind k : Kind.values()) {
            assertTrue(k.painted() || k == Kind.RARITY_SLOT, k.name());
            assertTrue(k.lined() || k.filled() || k.shape == Shape.TOWER, k.name() + " sem opacidade");
            assertTrue(k.thick() || k.letters() || k.filled() || k.shape == Shape.TOWER, k.name() + " sem largura nem tamanho");
        }
    }

    /** Um desenho feito por fora destes tipos nasceria com cor e largura fixas. */
    @Test void nothingDrawsAroundTheStyles() throws java.io.IOException {
        java.nio.file.Path root = java.nio.file.Path.of("src/main/java");
        java.util.Map<String, String> files = new java.util.TreeMap<>();
        try (var all = java.nio.file.Files.walk(root)) {
            for (var f : (Iterable<java.nio.file.Path>) all.filter(p -> p.toString().endsWith(".java"))::iterator) files.put(f.getFileName().toString(), java.nio.file.Files.readString(f));
        }
        assertTrue(files.get("Draw.java").contains("Gizmos."), "o teste não está lendo os arquivos");
        assertEquals(List.of("Draw.java"), files.entrySet().stream().filter(e -> e.getValue().contains("Gizmos.")).map(java.util.Map.Entry::getKey).toList());
        for (Kind k : Kind.values()) {
            var use = java.util.regex.Pattern.compile("Kind\\." + k.name() + "\\b");
            assertTrue(files.entrySet().stream().anyMatch(e -> !java.util.Set.of("MarkStyle.java", "MarksScreen.java", "MenuScreen.java").contains(e.getKey()) && use.matcher(e.getValue()).find()), k.name() + " não muda nada");
        }
    }

    private static String kinds(java.util.function.Predicate<Kind> which) {
        return String.join(" ", java.util.Arrays.stream(Kind.values()).filter(which).map(Kind::name).toList());
    }

    /** O que cada folha da tela mostra: um ajuste que não faz nada seria um botão morto. */
    @Test void eachSheetOffersOnlyWhatWorks() {
        assertEquals("ALERT COUNTDOWN DROP PLACE_TITLE WAYPOINT FLOATING ARROW HEALTH MANA DEFENSE LOW_HEALTH COLD TAB FOUND_SLOT REST_SLOT HELP_SLOT LOCKED_SLOT BOUND_SLOT RARITY_SLOT COOLDOWN_SLOT OFFER_BADGE INSTANT_BADGE", kinds(Kind::screen));
        assertEquals("ALERT COUNTDOWN DROP PLACE_TITLE WAYPOINT FLOATING HEALTH MANA DEFENSE TAB OFFER_BADGE INSTANT_BADGE", kinds(k -> k.screen() && k.letters()));
        assertEquals("BOSS ZEALOT WAYPOINT FLOATING DEFENSE TAB REST_SLOT COOLDOWN_SLOT OFFER_BADGE INSTANT_BADGE", kinds(k -> !k.thick()));
        assertEquals("BOSS ZEALOT REST_SLOT COOLDOWN_SLOT", kinds(k -> !k.lined()));
        assertEquals("HEALTH MANA TAB FOUND_SLOT REST_SLOT HELP_SLOT LOCKED_SLOT BOUND_SLOT RARITY_SLOT COOLDOWN_SLOT", kinds(k -> k.screen() && k.filled()));
        assertEquals(kinds(k -> !k.screen() && !k.line() && k.shape != Shape.TOWER), kinds(k -> !k.screen() && k.filled()));
        assertEquals("WAYPOINT FLOATING ARROW", kinds(k -> k.screen() && k.switched()));
        assertEquals("DOOR_ROUTE ROUTE WAY", kinds(Kind::lit));
        assertEquals("BLOCK AIM WAND BOSS ZEALOT GYRO LOOT_RANGE", kinds(k -> k.group == 5 && !k.line() && !k.named() && k != Kind.FISHING && k != Kind.FOREST));
        for (Kind k : new Kind[] {Kind.LIVID, Kind.MATE, Kind.SKELETON_MASTER, Kind.SECRET, Kind.HOTSPOT, Kind.TRAPPER, Kind.SLAYER}) assertTrue(k.named(), k.name());
        for (Kind k : new Kind[] {Kind.STAR, Kind.ROUTE, Kind.WRONG, Kind.ALERT, Kind.FOUND_SLOT}) assertFalse(k.named(), k.name());
        assertEquals("BLOOD_LINE DRAGON_TIME CLICKED DUNGEON_PLACE NODE_LINE MINE_PLACE CAPSULE AIM WAND WAY RACE GHOST BEAM SLAYER SLAYER_LINE END KUUDRA RIFT HUNT HIVE FISHING FARM PEST PEST_LINE FOREST DIANA DIANA_LINE FINDS GAMES", kinds(k -> k.parent() != null));
    }

    /** Os círculos, as barras e o inventário ficam como eram. Os lugares ficaram fortes a pedido: caixa mais cheia, linha mais grossa. */
    @Test void factoryLooksDidNotMove() {
        StringBuilder all = new StringBuilder();
        for (Kind k : Kind.values()) if (!k.normal.strong && (k.normal.line != 1 || k.normal.fill != 0.14)) all.append(k).append(' ').append(k.normal.line).append(' ').append(k.normal.fill).append('\n');
        assertEquals("""
                CRITTER 1.0 0.0
                SAFARI_PLACE 1.0 0.0
                BLOCK 0.95 0.16
                GYRO 0.95 0.1
                LOOT_RANGE 0.8 0.0
                TRAPPER 0.9 0.0
                HEALTH 1.0 0.42
                MANA 1.0 0.42
                TAB 1.0 0.55
                FOUND_SLOT 1.0 0.22
                REST_SLOT 1.0 0.72
                HELP_SLOT 1.0 0.45
                LOCKED_SLOT 0.55 0.0
                BOUND_SLOT 1.0 0.0
                RARITY_SLOT 0.9 0.42
                COOLDOWN_SLOT 1.0 0.63
                """, all.toString());
        for (Kind k : Kind.values()) if (k.normal.strong && !k.line() && k.shape.ordinal() <= Shape.PLAIN.ordinal()) {
            assertEquals(0.24, k.normal.fill, k.name());
            assertTrue(k.normal.width >= 1.3 && k.normal.behind == 0.85, k.name());
        }
        assertEquals("STAR MINIBOSS FEL SKELETON_MASTER WITHER BAT BAT_LINE KEY LIVID BLOOD_MOB LAST_SEEN MATE THORN SPIRIT_BEAR SPIRIT_BOW DRAGON DRAGON_LINE OTHER_SECRET NOW SOON WRONG PUZZLE_LINE CRITTER SAFARI_PLACE BLOCK GYRO LOOT_RANGE TRAPPER",
                kinds(k -> !k.screen() && !k.normal.strong), "mobs e solvers não mudaram de cor");
    }

    @Test void anyChangeCounts() {
        assertEquals(0, black().color(0x123456), "preto também é uma escolha");
        List<java.util.function.Consumer<MarkStyle>> changes = List.of(m -> m.on = false, m -> m.color = 0, m -> m.shape = Shape.EDGES, m -> m.width = 2, m -> m.line = 0.5, m -> m.fill = 0.5,
                m -> m.behind = 0.1, m -> m.name = false, m -> m.distance = false, m -> m.letters = 2, m -> m.lights = false, m -> m.strong = false, m -> m.tower = true, m -> m.towerWidth = 2, m -> m.towerLine = 0.5);
        for (int i = 0; i < changes.size(); i++) {
            MarkStyle m = Kind.SECRET.normal.copy();
            changes.get(i).accept(m);
            assertFalse(m.plain(Kind.SECRET), "mudança " + i);
        }
    }

    private static MarkStyle black() {
        MarkStyle m = Kind.SECRET.normal.copy();
        m.color = 0;
        return m;
    }
}
