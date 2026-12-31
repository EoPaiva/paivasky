package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.UpdateSheet.Item;
import com.exemplo.paivapack.core.UpdateSheet.Mine;
import com.exemplo.paivapack.core.UpdateSheet.No;
import com.exemplo.paivapack.core.UpdateSheet.Refused;
import com.exemplo.paivapack.core.UpdateSheet.Sheet;
import com.exemplo.paivapack.core.UpdateSwap.Diary;
import com.exemplo.paivapack.core.UpdateSwap.State;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UpdateTest {
    private static KeyPair keys;
    private static final Mine ME = new Mine(true, "0.3.12-alpha", "26.2", "0.20.1", 25);

    @TempDir
    Path dir;

    @BeforeAll
    static void keys() throws Exception { keys = KeyPairGenerator.getInstance("Ed25519").generateKeyPair(); }

    private static String sign(byte[] what, KeyPair by) throws Exception {
        Signature s = Signature.getInstance("Ed25519");
        s.initSign(by.getPrivate());
        s.update(what);
        return Base64.getEncoder().encodeToString(s.sign());
    }

    private static byte[] sheet(String id, long number, String version, String minecraft, long size, String hash) {
        return ("{\"id\":\"" + id + "\",\"number\":" + number + ",\"until\":2000,\"files\":[{\"edition\":\"Completa\",\"version\":\"" + version + "\",\"minecraft\":[\"" + minecraft
                + "\"],\"loader\":\"0.20.1\",\"java\":25,\"name\":\"PaivaSky-Completa-" + version + ".jar\",\"size\":" + size + ",\"sha256\":\"" + hash + "\"}]}").getBytes(StandardCharsets.UTF_8);
    }

    private static Sheet read(byte[] json) throws Exception { return UpdateSheet.read(json, sign(json, keys), keys.getPublic()); }

    private static void refused(No why, org.junit.jupiter.api.function.Executable job) { assertEquals(why, assertThrows(Refused.class, job).why); }

    private static final String HASH = "a".repeat(64);

    @Test
    void onlyTheRightSignatureIsRead() throws Exception {
        byte[] json = sheet("paivapack", 5, "0.3.13-alpha", "26.2", 10, HASH);
        assertEquals(5, read(json).number());
        String good = sign(json, keys);
        byte[] changed = sheet("paivapack", 5, "0.3.14-alpha", "26.2", 10, HASH);
        refused(No.SIGNATURE, () -> UpdateSheet.read(changed, good, keys.getPublic()));
        KeyPair other = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        String stranger = sign(json, other);
        refused(No.SIGNATURE, () -> UpdateSheet.read(json, stranger, keys.getPublic()));
        for (String bad : new String[] {"", "não é base64", "AAAA"}) refused(No.SIGNATURE, () -> UpdateSheet.read(json, bad, keys.getPublic()));
        refused(No.SIGNATURE, () -> read(sheet("outromod", 5, "0.3.13-alpha", "26.2", 10, HASH)));
        String text = Base64.getEncoder().encodeToString(keys.getPublic().getEncoded());
        assertEquals(5, UpdateSheet.read(json, good, UpdateSheet.key(text)).number());
    }

    @Test
    void onlyWhatFitsIsChosen() throws Exception {
        String v = "0.3.13-alpha";
        Sheet s = read(sheet("paivapack", 5, v, "26.2", 10, HASH));
        assertEquals(v, UpdateSheet.choose(s, ME, v, 5, 2000).version());
        refused(No.OLD, () -> UpdateSheet.choose(s, ME, v, 6, 1000));
        refused(No.OLD, () -> UpdateSheet.choose(s, ME, v, 5, 2001));
        refused(No.OLD, () -> UpdateSheet.choose(s, new Mine(true, v, "26.2", "0.20.1", 25), v, 5, 1000));
        refused(No.FIT, () -> UpdateSheet.choose(s, new Mine(false, "0.3.12-alpha", "26.2", "0.20.1", 25), v, 5, 1000));
        refused(No.FIT, () -> UpdateSheet.choose(s, new Mine(true, "0.3.12-alpha", "26.3", "0.20.1", 25), v, 5, 1000));
        refused(No.FIT, () -> UpdateSheet.choose(s, new Mine(true, "0.3.12-alpha", "26.2", "0.19.9", 25), v, 5, 1000));
        refused(No.FIT, () -> UpdateSheet.choose(s, new Mine(true, "0.3.12-alpha", "26.2", "0.20.1", 21), v, 5, 1000));
        refused(No.FILE, () -> UpdateSheet.choose(read(sheet("paivapack", 5, v, "26.2", UpdateSheet.BIGGEST + 1, HASH)), ME, v, 5, 1000));
        refused(No.FILE, () -> UpdateSheet.choose(read(sheet("paivapack", 5, v, "26.2", 10, "xyz")), ME, v, 5, 1000));
        Item escape = new Item("Completa", v, List.of("26.2"), "0", 1, "../../PaivaSky.jar", 10, HASH);
        refused(No.FILE, () -> UpdateSheet.choose(new Sheet(5, 2000, List.of(escape)), ME, v, 5, 1000));
        assertTrue(UpdateSheet.atLeast("0.20.1+build", "0.20") && UpdateSheet.atLeast("0.100.0", "0.99.9") && !UpdateSheet.atLeast("0.20", "0.20.1"));
    }

    private Path jar(String name, String id, String version) throws IOException {
        Path file = dir.resolve(name);
        Files.createDirectories(file.getParent());
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
            zip.putNextEntry(new ZipEntry("fabric.mod.json"));
            zip.write(("{\"id\":\"" + id + "\",\"version\":\"" + version + "\"}").getBytes());
        }
        return file;
    }

    @Test
    void theFileMustBeTheOneInTheSheet() throws Exception {
        Path good = jar("a.jar", "paivapack", "0.3.13-alpha");
        Item item = new Item("Completa", "0.3.13-alpha", List.of("26.2"), "0", 1, "x", Files.size(good), UpdateSwap.hash(good));
        assertDoesNotThrow(() -> UpdateSheet.inspect(good, item));
        for (Path bad : List.of(jar("b.jar", "outro", "0.3.13-alpha"), jar("c.jar", "paivapack", "0.3.12-alpha"), Files.writeString(dir.resolve("d.jar"), "não é um zip"))) {
            Item same = new Item("Completa", "0.3.13-alpha", List.of(), "0", 1, "x", Files.size(bad), UpdateSwap.hash(bad));
            refused(No.FILE, () -> UpdateSheet.inspect(bad, same));
            refused(No.FILE, () -> UpdateSheet.inspect(bad, item));
        }
    }

    // ---- a troca

    private Path mods, old, staged;

    private Diary ready() throws IOException {
        old = jar("mods/PaivaSky-Completa-0.3.12-alpha.jar", "paivapack", "0.3.12-alpha");
        mods = old.getParent();
        staged = jar("paivasky/novo.jar", "paivapack", "0.3.13-alpha");
        Diary d = new Diary(dir.resolve("paivasky/diario.txt"));
        d.set("old", old.toString()).set("staged", staged.toString()).set("backup", dir.resolve("paivasky/anterior/velho.jar").toString()).set("name", "PaivaSky-Completa-0.3.13-alpha.jar")
                .set("oldHash", UpdateSwap.hash(old)).set("newHash", UpdateSwap.hash(staged)).set("from", "0.3.12-alpha").set("to", "0.3.13-alpha").save(State.READY);
        return d;
    }

    private List<String> mods() throws IOException {
        try (var all = Files.list(mods)) {
            return new ArrayList<>(all.map(p -> p.getFileName().toString()).sorted().toList());
        }
    }

    @Test
    void swapsAndKeepsTheOldOne() throws Exception {
        Diary d = ready();
        String before = d.get("oldHash"), after = d.get("newHash");
        assertTrue(UpdateSwap.swap(d, 0));
        assertEquals(List.of("PaivaSky-Completa-0.3.13-alpha.jar"), mods());
        assertEquals(after, UpdateSwap.hash(mods.resolve("PaivaSky-Completa-0.3.13-alpha.jar")));
        assertEquals(before, UpdateSwap.hash(Path.of(d.get("backup"))));
        Diary again = new Diary(dir.resolve("paivasky/diario.txt"));
        assertTrue(again.load());
        assertEquals(State.DONE, again.state());
    }

    @Test
    void anythingUnexpectedLeavesTheOldOne() throws Exception {
        Diary d = ready();
        String before = d.get("oldHash");
        Files.writeString(staged, "trocado por outra coisa");
        assertFalse(UpdateSwap.swap(d, 0));
        assertEquals(State.FAILED, d.state());
        assertEquals("baixado", d.get("why"));
        assertEquals(before, UpdateSwap.hash(old));

        d = ready();
        Files.writeString(old, "a pessoa trocou à mão");
        assertFalse(UpdateSwap.swap(d, 0));
        assertEquals("mudou", d.get("why"));
        assertEquals("a pessoa trocou à mão", Files.readString(old));

        // A pasta da cópia não pode ser criada: há um arquivo no lugar
        d = ready();
        Files.writeString(dir.resolve("paivasky/cheio"), "");
        d.set("backup", dir.resolve("paivasky/cheio/velho.jar").toString());
        assertFalse(UpdateSwap.swap(d, 0));
        assertEquals(before, UpdateSwap.hash(old));
        assertEquals(List.of("PaivaSky-Completa-0.3.12-alpha.jar"), mods());
    }

    @Test
    void theNewNameAlreadyTakenKeepsTheOldName() throws Exception {
        Diary d = ready();
        Files.writeString(mods.resolve("PaivaSky-Completa-0.3.13-alpha.jar"), "de outra pessoa");
        assertTrue(UpdateSwap.swap(d, 0));
        assertEquals("de outra pessoa", Files.readString(mods.resolve("PaivaSky-Completa-0.3.13-alpha.jar")));
        assertEquals(d.get("newHash"), UpdateSwap.hash(old));
    }

    @Test
    void aBrokenDiaryIsIgnored() throws Exception {
        Path file = dir.resolve("x.txt");
        assertFalse(new Diary(file).load());
        Files.writeString(file, "state=INVENTADO");
        assertFalse(new Diary(file).load());
        Files.write(file, new byte[] {0, 1, 2});
        assertFalse(new Diary(file).load());
    }

    private Process installer(long game) throws IOException {
        // Só esta classe, como o mod a entrega: se ela precisar de outra coisa, isto falha
        Path classes = dir.resolve("instalador/com/exemplo/paivapack/core");
        Files.createDirectories(classes);
        for (String c : new String[] {"UpdateSwap", "UpdateSwap$Diary", "UpdateSwap$State"})
            try (var in = UpdateSwap.class.getResourceAsStream(c + ".class")) { Files.copy(in, classes.resolve(c + ".class"), java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
        return new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp", dir.resolve("instalador").toString(), "com.exemplo.paivapack.core.UpdateSwap",
                dir.resolve("paivasky/diario.txt").toString(), dir.resolve("paivasky/aberto.lock").toString(), "" + game).inheritIO().start();
    }

    @Test
    void theInstallerWaitsForTheGameToClose() throws Exception {
        Diary d = ready();
        Process game = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-version").start(); // já fecha sozinho
        Process installer = installer(game.pid());
        assertTrue(installer.waitFor(30, TimeUnit.SECONDS));
        assertEquals(0, installer.exitValue());
        assertTrue(d.load());
        assertEquals(State.DONE, d.state());
        assertEquals(List.of("PaivaSky-Completa-0.3.13-alpha.jar"), mods());
    }

    @Test
    void anotherGameOpenPostponesIt() throws Exception {
        Diary d = ready();
        try (var lock = UpdateSwap.hold(dir.resolve("paivasky/aberto.lock"))) {
            assertNotNull(lock);
            Process installer = installer(Long.MAX_VALUE);
            assertTrue(installer.waitFor(30, TimeUnit.SECONDS));
        }
        assertTrue(d.load());
        assertEquals(State.READY, d.state());
        assertEquals(List.of("PaivaSky-Completa-0.3.12-alpha.jar"), mods());
    }

    /** Cada campo errado sozinho já basta para recusar. */
    @Test
    void oneWrongFieldIsEnough() {
        String v = "0.3.13-alpha", name = "PaivaSky-Completa-" + v + ".jar";
        List<Item> bad = List.of(new Item("Completa", v, List.of("26.2"), "0", 1, "PaivaSky-Completa-0.3.14-alpha.jar", 10, HASH), new Item("Completa", v, List.of("26.2"), "0", 1, "PaivaSky-Basica-" + v + ".jar", 10, HASH),
                new Item("Completa", v, List.of("26.2"), "0", 1, name, 0, HASH), new Item("Completa", v, List.of("26.2"), "0", 1, name, -1, HASH), new Item("Completa", v, List.of("26.2"), "0", 1, name, UpdateSheet.BIGGEST + 1, HASH),
                new Item("Completa", v, List.of("26.2"), "0", 1, name, 10, HASH.toUpperCase()), new Item("Completa", v, List.of("26.2"), "0", 1, name, 10, HASH + "a"));
        for (Item i : bad) refused(No.FILE, () -> UpdateSheet.choose(new Sheet(5, 2000, List.of(i)), ME, v, 5, 1000));
        assertDoesNotThrow(() -> UpdateSheet.choose(new Sheet(5, 2000, List.of(new Item("Completa", v, List.of("26.2"), "0", 1, name, UpdateSheet.BIGGEST, HASH))), ME, v, 5, 1000));
    }

    @Test
    void sizeAndContentAreBothChecked() throws Exception {
        Path file = jar("e.jar", "paivapack", "0.3.13-alpha");
        long size = Files.size(file);
        String hash = UpdateSwap.hash(file);
        refused(No.FILE, () -> UpdateSheet.inspect(file, new Item("Completa", "0.3.13-alpha", List.of(), "0", 1, "x", size + 1, hash)));
        refused(No.FILE, () -> UpdateSheet.inspect(file, new Item("Completa", "0.3.13-alpha", List.of(), "0", 1, "x", size, HASH)));
        Path empty = dir.resolve("f.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(empty))) {
            zip.putNextEntry(new ZipEntry("outra-coisa.txt"));
        }
        refused(No.FILE, () -> UpdateSheet.inspect(empty, new Item("Completa", "0.3.13-alpha", List.of(), "0", 1, "x", Files.size(empty), UpdateSwap.hash(empty))));
    }
}
