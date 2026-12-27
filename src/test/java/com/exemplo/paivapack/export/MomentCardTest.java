package com.exemplo.paivapack.export;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.MomentText;
import com.exemplo.paivapack.core.Moments;
import com.exemplo.paivapack.core.Moments.Moment;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.export.Outbox.Shown;
import com.exemplo.paivapack.export.Sheet.Face;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MomentCardTest {
    @BeforeEach
    void pt() { Words.use("pt", ""); }

    @AfterEach
    void back() { Words.use("pt", ""); }

    static Moment record() {
        Moment m = new Moment(Moments.RECORD, "F7", 1_766_700_000_000L, "a").num("time", 272_000).num("before", 291_000).num("score", 307);
        m.mode = "dungeon";
        m.floor = "F7";
        return m;
    }

    static Moment handle() {
        Moment m = new Moment(Moments.CHEST, "Necron's Handle", 1_766_700_000_000L, "b").num("worth", 512_000_000).num("cost", 14_000_000).num("margin", 498_000_000).num("misses", 212).num("chance", 0.784);
        m.seals.add(Moments.DRY);
        m.place = "Bedrock Chest";
        m.floor = "F7";
        m.mode = "dungeon";
        return m;
    }

    @Test
    void umRecordeEmPalavras() {
        Moment m = record();
        assertEquals("Catacombs F7", MomentText.title(m));
        assertEquals("4:32", MomentText.big(m, true));
        assertEquals("0:19.0 mais rápido", MomentText.under(m, true));
        assertEquals(List.of("Recorde pessoal"), MomentText.seals(m));
        m.seals.add("first");
        assertEquals(List.of("Primeiro tempo registrado"), MomentText.seals(m), "a primeira marca não é recorde");
        Words.use("en", "");
        assertEquals("Previous best", MomentText.lines(m).get(1).name());
    }

    @Test
    void esconderValoresEscondeEmTudo() {
        Moment m = handle();
        assertEquals("+498M", MomentText.big(m, true));
        assertEquals("213", MomentText.big(m, false), "sem valores, o que conta é a seca");
        assertTrue(MomentText.lines(m).stream().filter(l -> l.value().contains("M") && !l.name().contains("Magic")).allMatch(MomentText.Line::money));
        m.quality = "manual";
        assertTrue(MomentText.lines(m).stream().anyMatch(l -> l.value().equals("marcado à mão")));
    }

    @Test
    void oCartaoTemOTamanhoCerto() throws Exception {
        BufferedImage photo = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 720; y++) for (int x = 0; x < 1280; x++) photo.setRGB(x, y, (x * 90 / 1280 + 40) << 16 | (y * 120 / 720 + 40) << 8 | 90);
        Moment odd = record();
        odd.name = "O recorde que eu persegui o ano inteiro com a mesma equipe, finalmente é meu ✪➜";
        Path out = Path.of("build/cards");
        Files.createDirectories(out);
        int i = 0;
        for (Sheet s : List.of(MomentCard.draw(record(), null, "Paiva", new Shown(true, true, true), ZoneOffset.UTC), MomentCard.draw(handle(), photo, "Paiva", new Shown(true, true, true), ZoneOffset.UTC),
                MomentCard.draw(odd, photo, "Paiva", new Shown(false, false, false), ZoneOffset.UTC))) {
            byte[] png = s.png();
            BufferedImage read = ImageIO.read(new ByteArrayInputStream(png));
            assertEquals(1200, read.getWidth());
            assertEquals(675, read.getHeight());
            assertFalse(new String(png, java.nio.charset.StandardCharsets.ISO_8859_1).contains("tEXt"), "nada além da imagem");
            Files.write(out.resolve("card" + ++i + ".png"), png);
        }
    }

    @Test
    void textosCabem() {
        String word = "Pneumoultramicroscopicossilicovulcanoconiótico";
        for (String l : Sheet.wrap(Face.LIGHT, 60, word + " de novo " + word, 400, 9)) assertTrue(Sheet.width(Face.LIGHT, 60, l) <= 400, l);
        assertEquals(2, Sheet.wrap(Face.REGULAR, 30, "um dois três quatro cinco seis sete oito nove dez", 150, 2).size());
        assertTrue(Sheet.wrap(Face.REGULAR, 30, "um dois três quatro cinco seis sete oito nove dez", 150, 2).getLast().endsWith("…"));
        assertTrue(Sheet.width(Face.REGULAR, 30, Sheet.fit(Face.REGULAR, 30, "😀😀😀😀😀😀😀😀😀😀", 100)) <= 100);
    }

    @Test
    void nomesDeArquivo() {
        assertEquals("Necron s Handle", Outbox.safe("Necron's Handle"));
        assertEquals("Acao e coracao", Outbox.safe("../Ação\\e/coração?"));
        assertEquals("PaivaSky", Outbox.safe("✪✪✪").strip());
        assertEquals("PaivaSky CON", Outbox.safe("con").replace("con", "CON"));
        assertTrue(Outbox.safe("a".repeat(300)).length() <= 60);
    }
}
