package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.SafariBook.Book;
import com.exemplo.paivapack.core.SafariLogs.Found;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SafariLogsTest {
    private static final ZoneId ZONE = ZoneOffset.UTC;
    private static final String RUN = """
            [10:00:00] [Render thread/INFO]: [System] [CHAT] Ana entered Critter Safari!
            [10:00:01] [Render thread/INFO]: [System] [CHAT] §eEu entered Critter Safari!
            [10:00:03] [Render thread/INFO]: [System] [CHAT] HOTSPOT! Your Hunting Hotspot is the Icy Biome!
            [10:01:00] [Render thread/INFO]: [System] [CHAT] §a§lCAPTURE! §7You caught a Tepid and gained 2x Tepid Shard!
            [10:01:30] [Render thread/INFO]: [System] [CHAT] LOOT SHARE! You gained 1x Polaris Shard from [MVP+] Ana catching a Polaris!
            [10:02:00] [Render thread/INFO]: [System] [CHAT] SPARKLING! Eu caught a SPARKLING Tepid!
            [10:02:01] [Render thread/INFO]: [System] [CHAT] Party > Ana: CAPTURE! You caught a Wumpa and gained 9x Wumpa Shard!
            [10:05:01] [Render thread/INFO]: [System] [CHAT] SAFARI REWARD SUMMARY
            [10:05:01] [Render thread/INFO]: [System] [CHAT] +1,250 Safari Essence
            [10:05:02] [Render thread/INFO]: [System] [CHAT] +30,000 Hunting Exp
            """;
    private static final String USER = "[09:00:00] [Render thread/INFO]: Setting user: Eu\n[09:01:00] [Render thread/INFO]: Connecting to mc.hypixel.net, 25565\n";

    @TempDir
    Path dir;

    private void put(String name, String text) throws IOException {
        Path at = dir.resolve(name);
        Files.createDirectories(at.getParent());
        if (!name.endsWith(".gz")) Files.writeString(at, text);
        else try (OutputStream out = new GZIPOutputStream(Files.newOutputStream(at))) { out.write(text.getBytes(StandardCharsets.UTF_8)); }
    }

    private Found read() throws IOException { return SafariLogs.read(List.of(dir), "Eu", null, ZONE); }

    private static long at(String when) { return LocalDateTime.parse(when).toInstant(ZoneOffset.UTC).toEpochMilli(); }

    @Test
    void oneRunFromACompressedLog() throws IOException {
        put("velhos/2026-12-20-3.log.gz", USER + RUN);
        Found f = read();
        assertEquals(1, f.runs().size());
        var r = f.runs().getFirst();
        assertEquals(at("2026-12-20T10:00:01"), r.start);
        assertEquals(300_000, r.time);
        assertEquals("Icy", r.hotspot);
        assertEquals("{Tepid=1}", r.own.toString());
        assertEquals("{Polaris=1, Tepid=1}", r.all.toString(), "a frase de um jogador não é captura");
        assertEquals("{Polaris=1, Tepid=2}", r.shards.toString());
        assertEquals("1250 30000 1 2 true", r.essence + " " + r.xp + " " + r.mine + " " + r.size + " " + r.old);
        assertEquals(1, f.sparkles().size());
        assertTrue(f.sparkles().getFirst().mine);
    }

    @Test
    void readingTheSameFolderTwiceAddsNothing() throws IOException {
        put("2026-12-20-1.log", USER + RUN);
        put("copia/2026-12-20-1.log.gz", USER + RUN);
        Book b = new Book();
        assertEquals(1, SafariBook.load(b, read().runs(), read().sparkles()));
        String once = b.totals.runs + " " + b.totals.caught + " " + b.totals.mine + " " + b.sparkles.size() + " " + b.totals.sparklings;
        assertEquals("1 1 1 1 {Tepid=1}", once);
        assertEquals(0, SafariBook.load(b, read().runs(), read().sparkles()));
        assertEquals(once, b.totals.runs + " " + b.totals.caught + " " + b.totals.mine + " " + b.sparkles.size() + " " + b.totals.sparklings);
        // Mesmo que a partida já tenha saído da lista
        b.runs.clear();
        assertEquals(0, SafariBook.load(b, read().runs(), read().sparkles()));
        assertEquals(1, b.totals.runs);
    }

    @Test
    void aRunTheModAlreadySawIsNotCountedAgain() throws IOException {
        put("2026-12-20-1.log", USER + RUN);
        Book b = new Book();
        var live = new SafariBook.Run();
        live.start = at("2026-12-20T10:00:04");
        live.time = 296_000;
        live.all.put("Tepid", 1);
        assertTrue(SafariBook.add(b, live, ZONE));
        int dry = b.totals.dry;
        assertEquals(0, SafariBook.load(b, read().runs(), read().sparkles()));
        assertEquals(1, b.totals.runs);
        assertEquals(0, b.sparkles.size());
        put("2026-12-19-1.log", USER + RUN);
        assertEquals(1, SafariBook.load(b, read().runs(), read().sparkles()));
        assertEquals(dry, b.totals.dry, "uma partida de log não mexe na sequência");
        assertTrue(b.runs.getFirst().old, "entra na ordem do tempo");
    }

    @Test
    void otherAccountsAndUnknownOnesStayOut() throws IOException {
        put("2026-12-18-1.log", USER.replace("Eu", "Irmao") + RUN);
        put("2026-12-17-1.log", RUN.replace("Eu entered", "Bia entered"));
        put("2026-12-16-1.log", USER.replace("mc.hypixel.net", "alpha.hypixel.net") + RUN);
        put("2026-12-15-1.log", USER.replace("mc.hypixel.net", "falsohypixel.net") + RUN);
        Found f = read();
        assertEquals(0, f.runs().size());
        assertEquals(1, f.others());
        assertEquals(1, f.unknown());
    }

    @Test
    void midnightInsideAFileAndBetweenTwo() throws IOException {
        put("2026-12-20-1.log", USER.replace("[09:0", "[23:0") + "[23:58:00] [Render thread/INFO]: [System] [CHAT] HOTSPOT! Your Hunting Hotspot is the Icy Biome!\n"
                + "[00:01:00] [Render thread/INFO]: [System] [CHAT] CAPTURE! You caught a Tepid and gained 1x Tepid Shard!\n");
        // O seguinte não diz de quem é: vale o dono do anterior, que acabou agora há pouco
        put("2026-12-21-1.log", "[00:02:00] [Render thread/INFO]: [System] [CHAT] CAPTURE! You caught a Polaris and gained 1x Polaris Shard!\n[00:03:00] [Render thread/INFO]: [System] [CHAT] SAFARI REWARD SUMMARY\n");
        Found f = read();
        assertEquals(1, f.runs().size());
        assertEquals("{Polaris=1, Tepid=1}", f.runs().getFirst().own.toString());
        assertEquals(at("2026-12-20T23:58:00"), f.runs().getFirst().start);
        assertEquals(300_000, f.runs().getFirst().time);
    }

    @Test
    void aBrokenFileLosesOnlyItself() throws IOException {
        put("2026-12-20-1.log", USER + RUN);
        byte[] whole;
        put("2026-12-19-1.log.gz", USER + RUN);
        whole = Files.readAllBytes(dir.resolve("2026-12-19-1.log.gz"));
        Files.write(dir.resolve("2026-12-19-1.log.gz"), java.util.Arrays.copyOf(whole, whole.length - 20));
        put("2026-12-18-1.log.gz", "");
        Files.writeString(dir.resolve("2026-12-17-1.log.gz"), "isto não é gzip");
        put("chat.json", "{\"entries\": [");
        put("foto.png", "x");
        Found f = read();
        assertEquals("5 3 1", f.files() + " " + f.broken() + " " + f.runs().size());
    }

    @Test
    void aFolderOnTheNetworkIsNeverOpened() throws IOException {
        for (String far : new String[] {"\\\\servidor\\pasta", "//servidor/pasta", "\\\\?\\UNC\\servidor\\pasta"}) {
            assertFalse(SafariLogs.local(Path.of(far)), far);
            assertThrows(IOException.class, () -> SafariLogs.read(List.of(Path.of(far)), "Eu", null, ZONE));
        }
        assertTrue(SafariLogs.local(dir));
        assertTrue(SafariLogs.local(Path.of("logs")));
    }

    @Test
    void aFileMadeToFillTheMemoryIsDropped() throws IOException {
        put("2026-12-20-1.log", USER + RUN);
        put("2026-12-19-1.log.gz", "x".repeat((1 << 20) + 5));
        put("chat.json", "[" + " ".repeat(33 << 20) + "]");
        Found f = read();
        assertEquals("3 2 1", f.files() + " " + f.broken() + " " + f.runs().size());
    }

    @Test
    void aSavedChat() throws IOException {
        long t = at("2026-12-10T10:00:00");
        put("chat.json", "[{\"timestamp\":" + t + ",\"message\":\"Eu entered Critter Safari!\"},{\"timestamp\":" + (t / 1000 + 60) + ",\"text\":\"CAPTURE! You caught a Tepid and gained 1x Tepid Shard!\"},"
                + "{\"time\":\"2026-12-10T10:04:00Z\",\"message\":\"SAFARI REWARD SUMMARY\"},{\"time\":\"ontem\",\"message\":\"SAFARI REWARD SUMMARY\"},7]");
        Found f = read();
        assertEquals(1, f.runs().size());
        assertEquals(240_000, f.runs().getFirst().time);
    }

    @Test
    void theRunStillBeingPlayedIsLeftAlone() throws IOException {
        put("latest.log", USER + RUN + "[11:00:00] [Render thread/INFO]: [System] [CHAT] HOTSPOT! Your Hunting Hotspot is the Icy Biome!\n[11:00:30] [Render thread/INFO]: [System] [CHAT] CAPTURE! You caught a Tepid and gained 1x Tepid Shard!\n");
        assertEquals(2, read().runs().size());
        assertEquals(0, read().runs().getLast().time, "sem ver o fim, não se inventa um tempo");
        assertEquals(1, SafariLogs.read(List.of(dir), "Eu", dir.resolve("latest.log"), ZONE).runs().size());
    }

    @Test
    void enteringTheSafariProvesWhoseLogItIs() throws IOException {
        put("2026-12-20-1.log", RUN);
        assertEquals(1, read().runs().size(), "o seu nome entrando no Safari basta");
    }

    /** O arquivo de hoje não tem data no nome: ela vem de quando ele foi mexido. */
    @Test
    void theDayOfTheCurrentLog() throws IOException {
        put("latest.log", USER + RUN);
        Files.setLastModifiedTime(dir.resolve("latest.log"), java.nio.file.attribute.FileTime.fromMillis(at("2026-12-20T10:30:00")));
        assertEquals(at("2026-12-20T10:00:01"), read().runs().getFirst().start);
        // Mexido depois da meia-noite, mas escrito na noite de antes
        Files.setLastModifiedTime(dir.resolve("latest.log"), java.nio.file.attribute.FileTime.fromMillis(at("2026-12-21T00:10:00")));
        assertEquals(at("2026-12-20T10:00:01"), read().runs().getFirst().start);
        // O relógio do arquivo pode estar um pouco atrás da última linha
        Files.setLastModifiedTime(dir.resolve("latest.log"), java.nio.file.attribute.FileTime.fromMillis(at("2026-12-20T09:30:00")));
        assertEquals(at("2026-12-20T10:00:01"), read().runs().getFirst().start);
    }

    @Test
    void leavingForAnotherServerEndsTheRun() throws IOException {
        String start = "[10:00:03] [Render thread/INFO]: [System] [CHAT] HOTSPOT! Your Hunting Hotspot is the Icy Biome!\n[10:01:00] [Render thread/INFO]: [System] [CHAT] CAPTURE! You caught a Tepid and gained 1x Tepid Shard!\n";
        put("2026-12-20-1.log", USER + start + "[10:03:03] [Render thread/INFO]: [System] [CHAT] Sending to server mini12A...\n");
        assertEquals(180_000, read().runs().getFirst().time);
    }
}
