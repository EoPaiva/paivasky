package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Layouts.Activity;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LayoutsTest {
    private static final Set<String> KNOWN = Set.of("mapa", "safari", "slayer");

    private static Config config() {
        Config c = new Config();
        c.fill();
        c.panels.put("mapa", new Place(0.25, 0.5, 1));
        c.look("mapa").size = 1.5;
        c.hiddenPanels.add("slayer");
        c.lockedPanels.add("safari");
        return c;
    }

    @Test
    void aCopyNeverTouchesTheOriginal() {
        Config c = config();
        String was = HudState.of(c);
        String copy = Layouts.add(c, "Safari", Layouts.state(c, Layouts.GENERAL));
        assertTrue(Layouts.go(c, copy));
        assertEquals(was, HudState.of(c));
        c.look("mapa").size = 2;
        c.panels.get("mapa").x = 0.9;
        c.hiddenPanels.clear();
        String changed = HudState.of(c);
        Layouts.rename(c, copy, "  Meu §cSafari\n ");
        assertEquals("Meu cSafari", c.layouts.get(copy).name);
        assertTrue(Layouts.go(c, Layouts.GENERAL));
        assertEquals(was, HudState.of(c), "o Geral continua como era");
        Layouts.go(c, copy);
        assertEquals(changed, HudState.of(c));
        Layouts.remove(c, copy);
        assertEquals(Layouts.GENERAL, c.layoutNow, "apagar o que está em uso volta ao Geral");
        assertEquals(was, HudState.of(c));
        Layouts.remove(c, Layouts.GENERAL);
        assertTrue(c.layouts.containsKey(Layouts.GENERAL));
        Layouts.rename(c, Layouts.GENERAL, "Outro");
        assertEquals("", c.layouts.get(Layouts.GENERAL).name);
        assertFalse(Layouts.go(c, "sumiu"));
    }

    @Test
    void theFileKeepsEveryLayout() {
        Config c = config();
        String id = Layouts.add(c, "Safari", Layouts.state(c, Layouts.GENERAL));
        Layouts.use(c, id, Activity.SAFARI, true);
        Layouts.go(c, id);
        c.look("mapa").size = 0.7;
        Config back = ConfigFile.read(ConfigFile.write(c, "1")).from();
        assertEquals(id, back.layoutNow);
        assertEquals(0.7, back.look("mapa").size);
        assertEquals(Set.of(Activity.SAFARI), back.layouts.get(id).where);
        Layouts.go(back, Layouts.GENERAL);
        assertEquals(1.5, back.look("mapa").size);
        back.layoutNow = "sumiu";
        back.layouts = null;
        back.fill();
        assertEquals(Layouts.GENERAL, back.layoutNow);
        assertEquals(1.5, back.look("mapa").size, "sem a lista, o que está em uso vira o Geral");
        back.layouts = new java.util.LinkedHashMap<>();
        back.layouts.put(null, new Layouts.Layout("a", HudState.take(back)));
        back.layouts.put("nulo", null);
        back.layouts.put("vazio", new Layouts.Layout("b", null));
        back.layouts.put("bom", new Layouts.Layout(" ", HudState.take(back)));
        back.layouts.put(Layouts.GENERAL, new Layouts.Layout("Outro", null));
        for (int i = 0; i < 30; i++) back.layouts.put("x" + i, new Layouts.Layout("x" + i, HudState.take(back)));
        back.fill();
        assertEquals(Layouts.MOST, back.layouts.size());
        assertEquals(Layouts.GENERAL, back.layouts.keySet().iterator().next());
        assertTrue(back.layouts.get(Layouts.GENERAL).name.isEmpty() && back.layouts.get("bom").name.equals("Layout bom"));
        assertTrue(!back.layouts.containsKey("vazio") && !back.layouts.containsKey("nulo"));
    }

    @Test
    void theSafariBeatsTheHuntAndTheChoiceBeatsBoth() {
        Config c = config();
        String hunt = Layouts.add(c, "Caçada", Layouts.state(c, Layouts.GENERAL)), safari = Layouts.add(c, "Safari", Layouts.state(c, Layouts.GENERAL));
        Layouts.use(c, hunt, Activity.HUNTING, true);
        assertEquals(List.of(Activity.SAFARI, Activity.HUNTING), Layouts.doing("Critter Safari", false, false, false));
        Layouts.use(c, Layouts.GENERAL, Activity.RIFT, true);
        assertTrue(c.layouts.get(Layouts.GENERAL).where.isEmpty());
        Layouts.go(c, hunt);
        c.look("mapa").size = 0.8;
        String third = Layouts.add(c, "Do Geral", Layouts.state(c, Layouts.GENERAL));
        Layouts.go(c, third);
        assertEquals(1.5, c.look("mapa").size, "a cópia de um que não está em uso é dele, e não do que está à vista");
        List<Activity> inSafari = Layouts.doing("Critter Safari", false, true, false), hunting = Layouts.doing("Galatea", false, true, false), hub = Layouts.doing("Hub", false, false, false);
        assertEquals(hunt, Layouts.pick(c, "", inSafari), "sem um só dele, o Safari usa o da caçada");
        Layouts.use(c, safari, Activity.SAFARI, true);
        assertEquals(safari, Layouts.pick(c, "", inSafari));
        assertEquals(hunt, Layouts.pick(c, "", hunting));
        assertEquals(Layouts.GENERAL, Layouts.pick(c, "", hub));
        assertEquals(hunt, Layouts.pick(c, hunt, inSafari), "o que o jogador fixou vale em todo lugar");
        assertEquals(safari, Layouts.pick(c, "apagado", inSafari));
        Layouts.use(c, hunt, Activity.SAFARI, true);
        assertEquals(hunt, Layouts.pick(c, "", inSafari), "uma atividade fica em um layout só");
        assertTrue(c.layouts.get(safari).where.isEmpty());
        assertEquals(List.of(Activity.SLAYER, Activity.COMBAT), Layouts.doing("The End", true, false, false));
        assertEquals(List.of(Activity.DUNGEON), Layouts.doing("Catacombs", false, false, false));
    }

    @Test
    void namesNeverRepeatAndTheListHasAnEnd() {
        Config c = config();
        for (int i = 0; i < 60; i++) Layouts.add(c, "Um nome comprido demais para caber aqui", Layouts.state(c, Layouts.GENERAL));
        assertEquals(Layouts.MOST, c.layouts.size());
        assertEquals(Layouts.MOST, c.layouts.values().stream().map(Layouts.Layout::label).distinct().count());
        assertTrue(c.layouts.values().stream().allMatch(l -> l.name.length() <= Layouts.LONGEST));
    }

    @Test
    void whatComesFromOutsideIsOnlyTheLook() {
        Config c = config();
        String text = LayoutFile.write("Meu", HudState.take(c));
        var same = LayoutFile.read(text, KNOWN);
        assertEquals("Meu", same.name());
        assertTrue(same.state().differs(HudState.take(c)).isEmpty() && same.unknown().isEmpty() && same.ignored().isEmpty());
        assertEquals(Set.of("mapa", "safari", "slayer"), same.state().differs(new HudState()));
        c.look("mapa").hidden.addAll(List.of("Total", "UmAmigo"));
        c.look("mapa").order.addAll(List.of("OutroAmigo", "Total"));
        String sent = LayoutFile.write("Meu", HudState.take(c).shared(java.util.Map.of("mapa", Set.of("Total", "Tempo"))));
        assertFalse(sent.contains("Amigo"), "o nome de um jogador não vai junto");
        assertTrue(sent.contains("Total"));
        assertFalse(OptionCode.read(OptionCode.write(c, java.util.Map.of(), java.util.Map.of())).look().toString().contains("Amigo"));
        assertEquals(2, c.look("mapa").hidden.size(), "o do jogador continua como estava");
        c.looks.clear();
        c.look("mapa").size = 1.5;
        var less = LayoutFile.read(text, Set.of("mapa"));
        assertEquals(List.of("safari", "slayer"), less.unknown());
        assertEquals(Set.of("mapa"), less.state().panels());
        var none = LayoutFile.read(text, Set.of("slayer"));
        assertEquals(List.of("mapa", "safari"), none.unknown());
        assertEquals(Set.of("slayer"), none.state().panels());
        StringBuilder many = new StringBuilder("{\"paivasky\":\"layout\",\"version\":1,\"state\":{\"hidden\":[\"p0\"");
        for (int i = 1; i < 401; i++) many.append(",\"p").append(i).append('"');
        assertThrows(IllegalArgumentException.class, () -> LayoutFile.read(many + "]}}", KNOWN));
        assertThrows(IllegalArgumentException.class, () -> LayoutFile.read(null, KNOWN));
        var extra = LayoutFile.read(text.replace("\"name\"", "\"aliases\":{\"a\":\"/p kick x\"},\"name\""), KNOWN);
        assertEquals(List.of("aliases"), extra.ignored());
        var wild = LayoutFile.read(text.replace("1.5", "99").replace("0.25", "-7"), KNOWN);
        Config into = config();
        wild.state().put(into);
        assertEquals(PanelLook.MOST, into.look("mapa").size);
        assertEquals(0, into.panels.get("mapa").x);
        // Feito para travar ou derrubar o jogo de quem cola
        var hostile = LayoutFile.read(text.replaceFirst("\"scale\":1.0", "\"scale\":1e999").replace("\"hidden\":[]", "\"hidden\":[null," + "\"a\",".repeat(900) + "\"" + "b".repeat(4000) + "\"]"), KNOWN);
        assertFalse(hostile.state().differs(new HudState()).isEmpty());
        Config safe = config();
        hostile.state().put(safe);
        assertEquals(1, safe.panels.get("mapa").scale);
        assertEquals(200, safe.look("mapa").hidden.size());
        ConfigFile.write(safe, "1");
        var holes = LayoutFile.read("{\"paivasky\":\"layout\",\"version\":1,\"state\":{\"places\":{\"mapa\":null},\"looks\":{\"mapa\":null,\"safari\":{}}}}", KNOWN);
        assertEquals(Set.of("safari"), holes.state().panels());
        assertEquals(Set.of("safari"), new HudState().differs(holes.state()));
        String before = HudState.of(c);
        for (String bad : new String[] {"", "oi", "[]", "{}", "{\"paivasky\":\"config\",\"version\":1}", "{\"paivasky\":\"layout\",\"version\":1}", "{\"paivasky\":\"layout\",\"version\":\"x\",\"state\":{}}",
                text.replace("\"version\":1", "\"version\":2"), text.substring(0, text.length() / 2), "{\"paivasky\":\"layout\",\"version\":1,\"state\":{\"places\":3}}", "x".repeat(300_000)}) {
            assertThrows(IllegalArgumentException.class, () -> LayoutFile.read(bad, KNOWN), bad.length() > 90 ? bad.substring(0, 90) : bad);
        }
        assertEquals(before, HudState.of(c));
    }
}
