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
        assertTrue(style.notices.containsKey(Notice.RUN));
        style.change(Notice.RUN, l -> l.color = -1);
        assertFalse(style.notices.containsKey(Notice.RUN));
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
        assertEquals(-1, l.volume);
        assertEquals(85, style.volume(Notice.RUN), "sem volume escolhido vale o do aviso");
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

    /** O original guarda o Doomspiral e o Wumpa em chaves separadas. */
    @Test
    void eachRecordHasItsOwnSwitch() {
        assertEquals(SafariStyle.Best.SOLO, SafariStyle.Best.of("Doomspiral", true, false));
        assertEquals(SafariStyle.Best.SEEN_DUO, SafariStyle.Best.of("Doomspiral", false, true));
        assertEquals(SafariStyle.Best.WUMPA_DUO, SafariStyle.Best.of("Wumpa", false, false));
        assertEquals(SafariStyle.Best.WUMPA_SEEN_SOLO, SafariStyle.Best.of("Wumpa", true, true));
    }

    @Test
    void restoringAndTurningOffOnlyTouchTheSafari() {
        Config c = new Config();
        c.safariSplits = false;
        c.safariStyle.decimals = 0;
        c.miriaBest = true;
        c.fullBright = !new Config().fullBright;
        c.restoreSafari();
        assertTrue(c.safariSplits && c.safariStyle.decimals == 3 && !c.miriaBest);
        assertEquals(!new Config().fullBright, c.fullBright, "o resto do mod não muda");
        c.miriaBest = true;
        c.quietSafari();
        assertFalse(c.safari || c.miria || c.doomThrow || c.safariNotices);
        assertTrue(c.miriaBest, "o ticket escolhido é gosto, e não função");
    }

    /** As fáceis de conferir entram no Sparkling; as que só se acha indo atrás, não. */
    @Test
    void scanningAllAddsOnlyTheEasyOnes() {
        Set<String> all = CritterMarks.scanned(Set.of("Gazer"));
        assertTrue(all.contains("Gazer") && all.contains("Foxtrot") && !all.contains("Wumpa") && !all.contains("Macaw"));
        assertFalse(CritterMarks.scanned(null).contains("Gazer"));
    }

    /** O que o original traz de fábrica em cada aviso. */
    @Test
    void theNoticesStartLikeTheOriginal() {
        assertEquals(SafariStyle.SOUND, style.mode(Notice.FULL_PARTY));
        assertEquals(SafariStyle.SILENT, style.mode(Notice.FEEDER));
        assertEquals(SafariStyle.BOTH, style.mode(Notice.BIOME));
        assertEquals(2.5, style.look(Notice.BIOME).seconds);
        assertEquals(1.2, style.pitch(Notice.BIOME));
        assertEquals("melody:mystery", style.sound(Notice.CONTEST));
        assertEquals("melody:victory_march", style.sound(Notice.TICKET));
        assertEquals("ui.toast.challenge_complete", style.sound(Notice.RUN));
        assertTrue(style.look(Notice.FIVE).off && !style.look(Notice.THREE).off, "o aviso de 5 minutos vem desligado");
        style.change(Notice.FULL_PARTY, l -> l.mode = SafariStyle.BOTH);
        assertEquals(SafariStyle.BOTH, style.mode(Notice.FULL_PARTY), "a escolha do jogador vale mais que a de fábrica");
    }

    @Test
    void everySoundOfTheListCanPlay() {
        assertEquals(56, SafariStyle.SOUNDS.size());
        SafariStyle.SOUNDS.forEach((name, sound) -> {
            if (sound.startsWith(AlertSong.MARK)) assertFalse(AlertSong.notes(sound).isEmpty(), name);
            else assertTrue(sound.matches("[a-z_.]+"), name);
        });
        for (Notice n : Notice.values()) assertTrue(SafariStyle.SOUNDS.containsKey(n.sound), n + " usa um som fora da lista");
        var march = AlertSong.notes("melody:victory_march");
        assertEquals(new AlertSong.Note(27, "bell", 2), march.getLast());
        assertTrue(AlertSong.notes("melody:nada").isEmpty());
        assertTrue(AlertSong.notes("block.note_block.bell").isEmpty());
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
        assertEquals("2:31.987", style.clock(151_987), "o original começa com os milésimos");
        style.decimals = 0;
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
