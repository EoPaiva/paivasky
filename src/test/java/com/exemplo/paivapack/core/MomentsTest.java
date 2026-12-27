package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Moments.Filter;
import com.exemplo.paivapack.core.Moments.Moment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MomentsTest {
    private static final long DAY = 86_400_000L;

    private static Moment of(String kind, String what, long when) {
        Moment m = new Moment(kind, what, when, when + ":" + what);
        if (!kind.equals(Moments.RECORD) && !kind.equals(Moments.MANUAL)) m.items.add(what);
        return m;
    }

    /** X01: o baú comprado, a linha do chat e a seca que acabou são um destaque só, com três selos. */
    @Test
    void umFeitoUmaFicha() {
        Moments all = new Moments();
        Moment line = all.add(of(Moments.DROP, "Necron's Handle", 1000));
        all.add(of(Moments.DRY, "Necron's Handle", 1200).num("misses", 212));
        Moment chest = new Moment(Moments.CHEST, "Bedrock Chest", 4000, "F7:Bedrock").num("margin", 4e8);
        chest.items.addAll(List.of("Wither Blood", "Necron's Handle"));
        assertSame(line, all.add(chest));
        assertEquals(1, all.all().size());
        assertEquals(Set.of("drop", "dry", "chest"), line.seals);
        assertEquals("Bedrock Chest", line.what, "o baú conta mais do que a linha do chat");
        assertEquals(212, line.get("misses"));
        assertEquals(1000, line.when, "o instante é o do primeiro sinal");
    }

    @Test
    void doisDropsIguaisSaoDois() {
        Moments all = new Moments();
        all.add(of(Moments.DROP, "Warden Heart", 1000));
        all.add(of(Moments.DROP, "Warden Heart", 1001));
        assertEquals(2, all.all().size());
        all.add(of(Moments.DROP, "Warden Heart", 1001));
        assertEquals(2, all.all().size(), "o mesmo sinal de novo não é outro");
        all.add(of(Moments.DRY, "Warden Heart", 60_000));
        assertEquals(3, all.all().size(), "um minuto depois já é outra coisa");
    }

    @Test
    void apagadoNaoVolta() {
        Moments all = new Moments();
        Moment m = all.add(of(Moments.DROP, "Warden Heart", 1000));
        all.remove(m);
        assertNull(all.add(of(Moments.DROP, "Warden Heart", 1000)));
        assertTrue(all.all().isEmpty());
    }

    @Test
    void empateNaoERecorde() {
        Moments all = new Moments();
        assertTrue(all.record("F7", 300_000).first());
        assertEquals(new Moments.Mark(false, 300_000), all.record("F7", 300_000));
        assertEquals(new Moments.Mark(false, 300_000), all.record("F7", 310_000));
        assertEquals(new Moments.Mark(true, 300_000), all.record("F7", 299_999));
        all.seed("M7", 400_000);
        all.seed("M7", 500_000);
        assertEquals(new Moments.Mark(false, 400_000), all.record("M7", 450_000), "o recorde de antes dos destaques vale");
        assertFalse(all.record("M7", 0).best());
    }

    @Test
    void videoDivididoSoSaiQuandoNinguemUsa() {
        Moments all = new Moments();
        Moment a = all.add(of(Moments.DROP, "A", 1000));
        Moment b = all.add(of(Moments.DROP, "B", 2000));
        a.clip = b.clip = "x.mp4";
        assertEquals(2, all.uses("x.mp4"));
        assertFalse(all.unclip(a));
        assertEquals("x.mp4", b.clip);
        assertTrue(all.unclip(b));
        assertFalse(all.unclip(b), "sem vídeo não há o que apagar");
        assertEquals(2, all.all().size());
    }

    @Test
    void filtros() {
        Moments all = new Moments();
        Moment run = of(Moments.RECORD, "F7", 10 * DAY);
        run.mode = "dungeon";
        run.floor = "F7";
        all.add(run);
        Moment drop = all.add(of(Moments.DROP, "Warden Heart", 400 * DAY));
        drop.star = true;
        drop.clip = "a.mp4";
        assertEquals(List.of(drop, run), all.find(Filter.ALL, ZoneOffset.UTC), "o mais novo primeiro");
        assertEquals(List.of(run), all.find(new Filter("", "", 1970, 0, "", false, false), ZoneOffset.UTC));
        assertEquals(List.of(drop), all.find(new Filter("", "", 0, 2, "", false, false), ZoneOffset.UTC));
        assertEquals(List.of(run), all.find(new Filter("", "record", 0, 0, "", false, false), ZoneOffset.UTC));
        assertEquals(List.of(run), all.find(new Filter("", "", 0, 0, "F7", false, false), ZoneOffset.UTC));
        assertEquals(List.of(run), all.find(new Filter("", "", 0, 0, "dungeon", false, false), ZoneOffset.UTC));
        assertEquals(List.of(drop), all.find(new Filter("", "", 0, 0, "", true, false), ZoneOffset.UTC));
        assertEquals(List.of(drop), all.find(new Filter("", "", 0, 0, "", false, true), ZoneOffset.UTC));
        assertEquals(List.of(drop), all.find(new Filter("warden", "", 0, 0, "", false, false), ZoneOffset.UTC));
        assertEquals(Set.of("1970", "1971"), all.choices(ZoneOffset.UTC).get("year"));
    }

    @Test
    void vaiEVoltaDoDisco(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("a.json");
        Moments all = Moments.load(file);
        assertNull(all.pending(), "nada para gravar");
        Moment m = all.add(of(Moments.DROP, "Warden Heart", 1000).num("worth", 54e6));
        m.name = "Finalmente é meu";
        all.record("F7", 300_000);
        SafeFile.write(file, all.pending());
        assertNull(all.pending());
        Moments back = Moments.load(file);
        assertEquals("Finalmente é meu", back.get(m.id).name);
        assertEquals(54e6, back.get(m.id).get("worth"));
        assertFalse(back.record("F7", 300_000).best());
        Files.writeString(file, "{\"moments\":[");
        assertThrows(IOException.class, () -> Moments.load(file), "um arquivo quebrado não pode virar um vazio");
        Files.writeString(file, "{\"moments\":[null,{\"id\":\"a\"},{\"id\":null}]}");
        assertEquals(1, Moments.load(file).all().size());
    }

    @Test
    void oNomeDoVideoNuncaViraUmaPasta(@org.junit.jupiter.api.io.TempDir java.nio.file.Path folder) throws IOException {
        java.nio.file.Path file = folder.resolve("m.json");
        java.util.function.Function<String, String> one = clip -> "{\"id\":\"" + clip.hashCode() + "\",\"kind\":\"drop\",\"what\":\"x\",\"when\":5,\"clip\":\"" + clip + "\"}";
        Files.writeString(file, "{\"moments\":[" + one.apply("2026-12-27 00-50-26.mp4") + "," + one.apply("2026-12-27 00-50-26 2.mp4") + "," + one.apply("../../config/opcoes.mp4") + "," + one.apply("C:/fotos/a.mp4") + "]}");
        assertEquals(List.of("2026-12-27 00-50-26.mp4", "2026-12-27 00-50-26 2.mp4", "", ""), Moments.load(file).all().stream().map(m -> m.clip).toList());
    }
}
