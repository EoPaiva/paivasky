package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariStyle.Notice;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SafariStyleTest {
    private final SafariStyle style = new SafariStyle();

    @Test
    void theWordsBetweenBracesAreFilled() {
        style.change(Notice.BIOME, l -> l.text = "Acabou {biome}, {nada}bora");
        assertEquals("Acabou Icy, bora", style.text(Notice.BIOME, Map.of("biome", "Icy")));
    }

    @Test
    void aNoticeBackToNormalLeavesTheFile() {
        style.change(Notice.RUN, l -> l.color = 0x112233);
        assertEquals(1, style.notices.size());
        style.change(Notice.RUN, l -> l.color = -1);
        assertTrue(style.notices.isEmpty());
    }

    @Test
    void valuesOutOfRangeAreHeld() {
        style.change(Notice.RUN, l -> {
            l.seconds = 900;
            l.pitch = 9;
            l.volume = -4;
            l.mode = 7;
            l.sound = "Não Existe!";
            l.text = "§aoi\n" + "x".repeat(200);
        });
        SafariStyle.Look l = style.look(Notice.RUN);
        assertEquals(15, l.seconds);
        assertEquals(2, l.pitch);
        assertEquals(0, l.volume);
        assertEquals(SafariStyle.SOUND, l.mode);
        assertEquals("", l.sound);
        assertEquals(80, l.text.length());
        assertFalse(l.text.contains("§"));
    }

    @Test
    void anyGameSoundCanBeUsed() {
        style.change(Notice.RUN, l -> l.sound = "minecraft:entity.cat.ambient");
        assertEquals("minecraft:entity.cat.ambient", style.sound(Notice.RUN));
        style.change(Notice.RUN, l -> l.sound = "bell");
        assertEquals("block.note_block.bell", style.sound(Notice.RUN));
    }

    @Test
    void aNicknameOnlyChangesWhatIsShown() {
        Map<String, String> names = new HashMap<>();
        CritterNames.call(names, "Wumpa", "Pé Grande");
        assertEquals("Pé Grande", CritterNames.called(names, "Wumpa"));
        CritterNames.call(names, "Wumpa", "Wumpa");
        assertTrue(names.isEmpty());
        CritterNames.call(names, "Pikachu", "x");
        assertTrue(names.isEmpty());
    }

    @Test
    void theLabelCarriesWhatWasAsked() {
        var wumpa = SafariList.named("Wumpa");
        assertEquals("Wumpa", style.label(wumpa, "Wumpa", 3));
        style.pity = true;
        assertEquals("Wumpa 3/20", style.label(wumpa, "Wumpa", 3));
        var honey = SafariList.named("Honeybug");
        assertEquals("Honeybug 0/2", style.label(honey, "Honeybug", 0));
        style.eagle = true;
        assertEquals("Honeybug", style.label(honey, "Honeybug", 0));
        assertEquals("Hideyho", style.label(SafariList.named("Hideyho"), "Hideyho", 1));
        assertEquals("Foxtrot", style.label(SafariList.named("Foxtrot"), "Foxtrot", 1));
    }

    @Test
    void theClockHasTheChosenPrecision() {
        assertEquals("2:31", style.clock(151_987));
        style.decimals = 1;
        assertEquals("2:31.9", style.clock(151_987));
        style.decimals = 3;
        assertEquals("0:00.007", style.clock(7));
        assertEquals("1:00:01.000", style.clock(3_601_000));
    }

    @Test
    void aBrokenFileComesBackWhole() {
        style.nameless = null;
        style.checks = new LinkedHashSet<>(List.of("Honeybug", "Wumpa", "Nada"));
        style.skip = null;
        style.biomeColors = new HashMap<>(Map.of(Biome.ICY, 0xFF112233));
        style.decimals = 99;
        style.feast = null;
        style.fill();
        assertTrue(style.nameless.isEmpty());
        assertEquals(Set.of("Honeybug"), style.checks);
        assertEquals(0x112233, style.tint(Biome.ICY, 1));
        assertEquals(1, style.tint(Biome.FOREST, 1));
        assertEquals(3, style.decimals);
        assertEquals(Feast.preset(0), style.feast);
    }

    @Test
    void itSurvivesTheFile() {
        Config c = new Config();
        c.safariStyle.change(Notice.TICKET, l -> l.text = "Peguei!");
        c.safariStyle.skip.add(Biome.HAUNTED);
        c.safariStyle.feast = Feast.preset(30);
        Config back = new com.google.gson.Gson().fromJson(new com.google.gson.Gson().toJson(c), Config.class);
        back.fill();
        assertEquals("Peguei!", back.safariStyle.look(Notice.TICKET).text);
        assertEquals(Set.of(Biome.HAUNTED), back.safariStyle.skip);
        assertEquals(Feast.preset(30), back.safariStyle.feast);
    }

    // ---- comemoração

    @Test
    void everyStyleIsStrongerThanTheOneBefore() {
        int before = -1;
        for (int i = 0; i < Feast.STYLES.size(); i++) {
            Feast f = Feast.preset(i);
            int sum = f.effects().stream().mapToInt(n -> n).sum() + f.pulse() + f.frame() + f.callout();
            assertTrue(sum > before, Feast.STYLES.get(i));
            before = sum;
            assertEquals(i, f.style());
            assertEquals(f, f.fixed());
            assertEquals(Feast.EFFECTS, f.effects().size());
        }
        assertEquals(41, Feast.STYLES.size());
        assertEquals(Feast.EFFECTS, java.util.stream.IntStream.range(0, Feast.EFFECTS).mapToObj(Feast::effect).distinct().count());
    }

    @Test
    void aRecipeTravelsAsACode() {
        Feast f = Feast.preset(12).with(5, 6).with("seconds", 9).named("Olha, veio!");
        assertEquals(f, Feast.read(f.write()));
        assertEquals(-1, f.style());
        assertNull(Feast.read("PSF1:lixo"));
        assertNull(Feast.read(null));
        assertNull(Feast.read("oi"));
    }

    @Test
    void theRecipeStaysInsideItsLimits() {
        Feast f = Feast.preset(0).with("seconds", 999).with("song", -3).with(2, 60);
        assertEquals(30, f.seconds());
        assertEquals(0, f.song());
        assertEquals(6, f.at(2));
    }
}
