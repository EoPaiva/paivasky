package com.exemplo.paivapack.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

/**
 * Troca o arquivo do mod depois que o jogo fecha. Roda sozinho em outro processo, então só usa o próprio Java.
 * O arquivo antigo é copiado antes, e a troca é uma operação só: em nenhum momento a pasta fica sem o mod ou com dois.
 */
public final class UpdateSwap {
    /** READY: baixado e conferido. SWAPPING: a troca começou. DONE: trocado, falta o jogo abrir. STARTED: abriu. UNDONE: a pessoa voltou. FAILED: não trocou. */
    public enum State { READY, SWAPPING, DONE, STARTED, UNDONE, FAILED }

    /** As anotações da troca: é por elas que se sabe onde parou. */
    public static final class Diary {
        private final Path file;
        private final Properties all = new Properties();

        public Diary(Path file) { this.file = file; }

        /** @return falso se não há anotações */
        public boolean load() {
            all.clear();
            try (InputStream in = Files.newInputStream(file)) {
                all.load(in);
                state();
                return true;
            } catch (IOException | IllegalArgumentException e) {
                all.clear();
                return false;
            }
        }

        public State state() { return State.valueOf(all.getProperty("state", "")); }

        public String get(String name) { return all.getProperty(name, ""); }

        public Diary set(String name, String value) {
            all.setProperty(name, value);
            return this;
        }

        public void save(State state) throws IOException {
            all.setProperty("state", state.name());
            Path next = file.resolveSibling(file.getFileName() + ".novo");
            try (OutputStream out = Files.newOutputStream(next)) {
                all.store(out, "PaivaSky");
            }
            move(next, file);
        }

        public void delete() throws IOException {
            all.clear();
            Files.deleteIfExists(file);
        }
    }

    private static final long CLOSE = 10 * 60;

    private UpdateSwap() { }

    /** @param args as anotações, a trava do jogo e o número do processo dele */
    public static void main(String[] args) throws Exception {
        Diary d = new Diary(Path.of(args[0]));
        if (!d.load() || d.state() != State.READY) return;
        var game = ProcessHandle.of(Long.parseLong(args[2]));
        if (game.isPresent()) try {
            game.get().onExit().get(CLOSE, TimeUnit.SECONDS);
        } catch (java.util.concurrent.TimeoutException e) {
            return; // o jogo não fechou: fica para a próxima vez
        }
        try (FileLock lock = hold(Path.of(args[1]))) {
            if (lock == null) return; // outro jogo aberto na mesma pasta
            swap(d, 60);
        }
    }

    /** Nulo se outro jogo está usando a pasta. */
    public static FileLock hold(Path file) throws IOException {
        FileChannel c = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        FileLock lock = null;
        try {
            lock = c.tryLock();
        } catch (OverlappingFileLockException e) {
            // este mesmo processo já a tem
        }
        if (lock == null) c.close();
        return lock;
    }

    /** @param seconds quanto insistir se o Windows ainda segura o arquivo @return se trocou */
    public static boolean swap(Diary d, int seconds) throws IOException {
        Path old = Path.of(d.get("old")), staged = Path.of(d.get("staged")), backup = Path.of(d.get("backup"));
        Path beside = old.resolveSibling("paivasky-atualizacao.tmp"); // o Fabric só olha .jar
        boolean touched = false;
        try {
            if (!Files.isRegularFile(old, LinkOption.NOFOLLOW_LINKS) || !hash(old).equals(d.get("oldHash"))) return fail(d, "mudou");
            if (!Files.isRegularFile(staged, LinkOption.NOFOLLOW_LINKS) || !hash(staged).equals(d.get("newHash"))) return fail(d, "baixado");
            Files.createDirectories(backup.getParent());
            Path half = backup.resolveSibling(backup.getFileName() + ".tmp");
            Files.copy(old, half, StandardCopyOption.REPLACE_EXISTING);
            if (!hash(half).equals(d.get("oldHash"))) return fail(d, "copia");
            move(half, backup);
            Files.copy(staged, beside, StandardCopyOption.REPLACE_EXISTING);
            if (!hash(beside).equals(d.get("newHash"))) return fail(d, "espaco");
            d.save(State.SWAPPING);
            touched = true;
            replace(beside, old, seconds);
            if (!hash(old).equals(d.get("newHash"))) {
                Files.copy(backup, beside, StandardCopyOption.REPLACE_EXISTING);
                replace(beside, old, seconds);
                return fail(d, "troca");
            }
        } catch (IOException e) {
            // O disco encheu ou o arquivo continua preso: o antigo segue no lugar
            if (touched && Files.exists(old) && hash(old).equals(d.get("newHash"))) d.save(State.DONE);
            else return fail(d, "arquivo");
        } finally {
            try {
                Files.deleteIfExists(beside);
            } catch (IOException e) {
                // sobra um .tmp que o Fabric ignora
            }
        }
        Path named = old.resolveSibling(d.get("name"));
        if (!named.equals(old) && !Files.exists(named)) try {
            move(old, named);
            d.set("old", named.toString());
        } catch (IOException e) {
            // com o nome antigo funciona igual
        }
        d.save(State.DONE);
        try {
            Files.deleteIfExists(staged);
        } catch (IOException e) {
            // só ocupa espaço
        }
        return true;
    }

    private static boolean fail(Diary d, String why) throws IOException {
        d.set("why", why).save(State.FAILED);
        return false;
    }

    private static void replace(Path from, Path to, int seconds) throws IOException {
        for (int i = 0; ; i++) try {
            move(from, to);
            return;
        } catch (AtomicMoveNotSupportedException e) {
            throw e;
        } catch (IOException e) {
            if (i >= seconds * 2) throw e;
            try {
                Thread.sleep(500);
            } catch (InterruptedException stop) {
                throw e;
            }
        }
    }

    private static void move(Path from, Path to) throws IOException { Files.move(from, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }

    public static String hash(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest sum = MessageDigest.getInstance("SHA-256");
            byte[] piece = new byte[65_536];
            for (int n; (n = in.read(piece)) > 0; ) sum.update(piece, 0, n);
            return HexFormat.of().formatHex(sum.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }
}
