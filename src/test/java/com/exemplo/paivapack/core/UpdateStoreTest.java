package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.UpdateSheet.Mine;
import com.exemplo.paivapack.core.UpdateSheet.No;
import com.exemplo.paivapack.core.UpdateSheet.Refused;
import com.exemplo.paivapack.core.UpdateStore.News;
import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.PublicKey;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Uma atualização inteira com arquivos de verdade: a folha sai da mesma ferramenta que assina as versões. */
class UpdateStoreTest {
    private static final String OLD = "0.3.12-alpha", NEW = "0.3.13-alpha";
    private static final Mine ME = new Mine(true, OLD, "26.2", "0.20.1", 25);

    /** O ">=" como o Gradle o escreve no .jar de verdade. */
    private static final String MORE = "\\" + "u003e" + "\\" + "u003d";

    @TempDir
    static Path release;
    private static PublicKey key;

    @TempDir
    Path game;

    private static void jar(Path file, String version, String inside) throws IOException {
        Files.createDirectories(file.getParent());
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
            zip.putNextEntry(new ZipEntry("fabric.mod.json"));
            zip.write(("{\"schemaVersion\":1,\"id\":\"paivapack\",\"version\":\"" + version + "\",\"depends\":{\"fabricloader\":\"" + MORE + "0.20.1\",\"minecraft\":\"~26.2\",\"java\":\"" + MORE + "25\"}}").getBytes());
            zip.putNextEntry(new ZipEntry("x"));
            zip.write(inside.getBytes());
        }
    }

    private static void sign(String... args) throws Exception {
        List<String> call = new java.util.ArrayList<>(List.of(java().toString(), "ferramentas/Assina.java"));
        call.addAll(List.of(args));
        Process p = new ProcessBuilder(call).redirectErrorStream(true).start();
        String said = new String(p.getInputStream().readAllBytes());
        assertTrue(p.waitFor(60, TimeUnit.SECONDS));
        assertEquals(0, p.exitValue(), said);
    }

    private static Path java() { return Path.of(System.getProperty("java.home"), "bin", "java"); }

    @BeforeAll
    static void publish() throws Exception {
        Path jar = release.resolve("PaivaSky-Completa-" + NEW + ".jar"), secret = release.resolve("segredo.txt"), open = release.resolve("aberta.pub");
        jar(jar, NEW, "a versão nova");
        sign("chave", secret.toString(), open.toString());
        String before = Files.readString(secret);
        sign("chave", secret.toString(), open.toString());
        assertEquals(before, Files.readString(secret), "a ferramenta trocou uma chave que já existia");
        sign("folha", secret.toString(), "26.2", jar.toString());
        key = UpdateSheet.key(Files.readString(open));
    }

    private UpdateStore store(String name) { return new UpdateStore(game.resolve("paivasky/atualizacao"), game.resolve("mods").resolve(name)); }

    private UpdateStore fresh() throws IOException {
        jar(game.resolve("mods/PaivaSky-Completa-" + OLD + ".jar"), OLD, "a versão antiga");
        return store("PaivaSky-Completa-" + OLD + ".jar");
    }

    private static InputStream open(String name) throws IOException { return Files.newInputStream(release.resolve(name)); }

    private static long now() { return System.currentTimeMillis() / 1000; }

    private List<String> mods() throws IOException {
        try (var all = Files.list(game.resolve("mods"))) {
            return all.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    private static void close(UpdateStore s) throws Exception {
        Process p = new ProcessBuilder(s.installer(java(), Long.MAX_VALUE)).inheritIO().start();
        assertTrue(p.waitFor(30, TimeUnit.SECONDS));
        assertEquals(0, p.exitValue());
    }

    @Test
    void updatesAndGoesBack() throws Exception {
        UpdateStore s = fresh();
        assertEquals(News.NOTHING, s.opened(OLD));
        double[] last = {0};
        var got = s.stage(UpdateStoreTest::open, key, ME, NEW, 0, now(), p -> last[0] = p);
        assertEquals(1, last[0], 1e-9);
        assertTrue(got.number() > 0);
        assertEquals(NEW, s.waiting());
        assertFalse(s.approved());
        assertEquals(List.of("PaivaSky-Completa-" + OLD + ".jar"), mods(), "mexeu na pasta mods antes da hora");

        // O jogo fechou e abriu sem o sim: continua esperando
        s = store("PaivaSky-Completa-" + OLD + ".jar");
        assertEquals(News.WAITING, s.opened(OLD));
        s.approve(true);
        assertTrue(s.approved());
        close(s);
        assertEquals(List.of("PaivaSky-Completa-" + NEW + ".jar"), mods());

        s = store("PaivaSky-Completa-" + NEW + ".jar");
        assertEquals(News.UPDATED, s.opened(NEW));
        assertEquals("", s.waiting());
        assertEquals(OLD, s.previous());
        s = store("PaivaSky-Completa-" + NEW + ".jar");
        assertEquals(News.NOTHING, s.opened(NEW), "avisou duas vezes");
        assertTrue(s.back());
        assertTrue(s.approved());
        close(s);
        assertEquals(List.of("PaivaSky-Completa-" + OLD + ".jar"), mods());
        s = store("PaivaSky-Completa-" + OLD + ".jar");
        assertEquals(News.RETURNED, s.opened(OLD));
        assertEquals("", s.previous());
    }

    @Test
    void askingDuringTheDownloadNeverWaits() throws Exception {
        UpdateStore s = fresh();
        var there = new java.util.concurrent.CountDownLatch(1);
        var go = new java.util.concurrent.CountDownLatch(1);
        Thread slow = Thread.ofVirtual().start(() -> assertDoesNotThrow(() -> s.stage(name -> {
            if (name.endsWith(".jar")) {
                there.countDown();
                go.await();
            }
            return open(name);
        }, key, ME, NEW, 0, now(), p -> { })));
        try {
            assertTrue(there.await(10, TimeUnit.SECONDS));
            assertTimeoutPreemptively(java.time.Duration.ofSeconds(2), () -> {
                assertEquals("", s.waiting());
                assertFalse(s.approved());
                assertEquals("", s.previous());
            }, "o jogo ficaria parado até o download acabar");
        } finally {
            go.countDown();
        }
        assertTrue(slow.join(java.time.Duration.ofSeconds(10)));
        assertEquals(NEW, s.waiting());
    }

    @Test
    void whatArrivesWrongIsThrownAway() throws Exception {
        UpdateStore s = fresh();
        byte[] good = Files.readAllBytes(release.resolve("PaivaSky-Completa-" + NEW + ".jar"));
        byte[] changed = good.clone();
        changed[changed.length / 2] ^= 1;
        byte[] longer = java.util.Arrays.copyOf(good, good.length + 1), half = java.util.Arrays.copyOf(good, good.length / 2);
        for (byte[] bad : new byte[][] {changed, longer, half, {}}) {
            Refused r = assertThrows(Refused.class, () -> s.stage(name -> name.endsWith(".jar") ? new ByteArrayInputStream(bad) : open(name), key, ME, NEW, 0, now(), p -> { }));
            assertEquals(No.FILE, r.why);
            assertEquals("", s.waiting());
        }
        // A internet caiu no meio
        assertThrows(IOException.class, () -> s.stage(name -> !name.endsWith(".jar") ? open(name) : new FilterInputStream(open(name)) {
            private boolean once;

            @Override
            public int read(byte[] b, int off, int len) throws IOException {
                if (once) throw new IOException("caiu");
                once = true;
                return super.read(b, off, 10);
            }
        }, key, ME, NEW, 0, now(), p -> { }));
        assertThrows(Refused.class, () -> s.stage(name -> new ByteArrayInputStream(new byte[70_000]), key, ME, NEW, 0, now(), p -> { }));
        assertThrows(Refused.class, () -> s.stage(UpdateStoreTest::open, key, ME, NEW, Long.MAX_VALUE, now(), p -> { }), "aceitou uma folha mais velha que a já vista");
        assertThrows(Refused.class, () -> s.stage(UpdateStoreTest::open, key, ME, NEW, 0, now() + 500L * 86_400, p -> { }), "aceitou uma folha vencida");
        try (var all = Files.list(game.resolve("paivasky/atualizacao"))) {
            assertEquals(List.of(), all.map(p -> p.getFileName().toString()).toList(), "sobrou arquivo");
        }
        assertEquals(List.of("PaivaSky-Completa-" + OLD + ".jar"), mods());
    }

    @Test
    void aFileSwappedByHandCancelsIt() throws Exception {
        UpdateStore s = fresh();
        s.stage(UpdateStoreTest::open, key, ME, NEW, 0, now(), p -> { });
        s.approve(true);
        jar(game.resolve("mods/PaivaSky-Completa-" + OLD + ".jar"), OLD, "outra montagem da mesma versão");
        s = store("PaivaSky-Completa-" + OLD + ".jar");
        assertEquals(News.NOTHING, s.opened(OLD));
        assertEquals("", s.waiting());
    }

    @Test
    void aStopInTheMiddleIsUnderstood() throws Exception {
        for (boolean swapped : new boolean[] {false, true}) {
            UpdateStore s = fresh();
            s.stage(UpdateStoreTest::open, key, ME, NEW, 0, now(), p -> { });
            var d = new UpdateSwap.Diary(game.resolve("paivasky/atualizacao/diario.txt"));
            assertTrue(d.load());
            d.save(UpdateSwap.State.SWAPPING); // a luz caiu aqui
            s = store("PaivaSky-Completa-" + OLD + ".jar");
            assertEquals(swapped ? News.UPDATED : News.FAILED, s.opened(swapped ? NEW : OLD));
            assertEquals(News.NOTHING, store("PaivaSky-Completa-" + OLD + ".jar").opened(swapped ? NEW : OLD));
        }
    }
}
