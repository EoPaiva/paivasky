package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.UpdateSheet.Item;
import com.exemplo.paivapack.core.UpdateSheet.Mine;
import com.exemplo.paivapack.core.UpdateSheet.No;
import com.exemplo.paivapack.core.UpdateSheet.Refused;
import com.exemplo.paivapack.core.UpdateSwap.Diary;
import com.exemplo.paivapack.core.UpdateSwap.State;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.PublicKey;
import java.util.List;
import java.util.function.DoubleConsumer;

/** A pasta da atualização, fora de "mods": o que foi baixado, a cópia da versão anterior e em que pé está a troca. */
public final class UpdateStore {
    public interface Fetch { InputStream open(String name) throws IOException, InterruptedException; }

    /** @param number a folha de onde veio */
    public record Staged(Item item, long number) { }

    /** O que contar ao jogador ao abrir. */
    public enum News { NOTHING, WAITING, UPDATED, RETURNED, FAILED }

    public static final String SHEET = "atualizacao.json", SIGNATURE = "atualizacao.assinatura";
    private static final int SHEET_MOST = 65_536;
    private static final String[] INSTALLER = {"UpdateSwap", "UpdateSwap$Diary", "UpdateSwap$State"};

    private final Path home, jar;
    private final Diary diary;
    /** Um download de cada vez. O jogo pergunta em que pé está a cada instante, então isto nunca segura as outras perguntas. */
    private final Object loading = new Object();

    /** @param jar o arquivo do mod que está aberto */
    public UpdateStore(Path home, Path jar) {
        this.home = home.toAbsolutePath();
        this.jar = jar.toAbsolutePath();
        diary = new Diary(this.home.resolve("diario.txt"));
    }

    public Path lock() { return home.resolve("aberto.lock"); }

    /** Baixa e confere tudo. Nada disto toca na pasta mods. @param progress de 0 a 1 */
    public Staged stage(Fetch fetch, PublicKey key, Mine mine, String version, long seen, long now, DoubleConsumer progress) throws Refused, IOException, InterruptedException {
        synchronized (loading) {
            return load(fetch, key, mine, version, seen, now, progress);
        }
    }

    private Staged load(Fetch fetch, PublicKey key, Mine mine, String version, long seen, long now, DoubleConsumer progress) throws Refused, IOException, InterruptedException {
        Files.createDirectories(home);
        byte[] json = small(fetch, SHEET);
        UpdateSheet.Sheet sheet = UpdateSheet.read(json, new String(small(fetch, SIGNATURE), StandardCharsets.US_ASCII), key);
        Item item = UpdateSheet.choose(sheet, mine, version, seen, now);
        if (Files.getFileStore(home).getUsableSpace() < item.size() * 4) throw new IOException("sem espaço");
        Path half = home.resolve("novo.parte"), ready = home.resolve("novo.jar");
        try {
            try (InputStream in = fetch.open(item.name()); OutputStream out = Files.newOutputStream(half)) {
                byte[] piece = new byte[65_536];
                long total = 0;
                for (int n; (n = in.read(piece)) > 0; ) {
                    total += n;
                    if (total > item.size()) throw new Refused(No.FILE);
                    out.write(piece, 0, n);
                    progress.accept((double) total / item.size());
                }
            }
            UpdateSheet.inspect(half, item);
            synchronized (this) {
                diary.delete(); // o que estava pronto antes deixa de valer
                Files.move(half, ready, StandardCopyOption.REPLACE_EXISTING);
                note(ready, item.name(), item.sha256(), mine.version(), item.version()).save(State.READY);
            }
        } finally {
            Files.deleteIfExists(half);
        }
        return new Staged(item, sheet.number());
    }

    private static byte[] small(Fetch fetch, String name) throws IOException, InterruptedException, Refused {
        try (InputStream in = fetch.open(name)) {
            byte[] all = in.readNBytes(SHEET_MOST + 1);
            if (all.length > SHEET_MOST) throw new Refused(No.SIGNATURE);
            return all;
        }
    }

    private Diary note(Path staged, String name, String hash, String from, String to) throws IOException {
        return diary.set("old", jar.toString()).set("oldName", jar.getFileName().toString()).set("oldHash", UpdateSwap.hash(jar)).set("staged", staged.toString()).set("newHash", hash)
                .set("backup", home.resolve("anterior.jar").toString()).set("name", name).set("from", from).set("to", to).set("approved", "").set("back", "").set("why", "");
    }

    /** Ao abrir o jogo: vê se a troca deu certo. @param running a versão que abriu */
    public synchronized News opened(String running) throws IOException {
        if (!diary.load()) return News.NOTHING;
        switch (diary.state()) {
            case READY -> {
                Path staged = Path.of(diary.get("staged"));
                // A pessoa trocou o arquivo à mão, ou apagou o que foi baixado
                if (diary.get("from").equals(running) && Files.isRegularFile(staged) && UpdateSwap.hash(jar).equals(diary.get("oldHash"))) return News.WAITING;
                cancel();
                return News.NOTHING;
            }
            case SWAPPING, DONE -> {
                if (!running.equals(diary.get("to"))) {
                    diary.delete();
                    return News.FAILED;
                }
                diary.save(State.STARTED);
                return diary.get("back").isEmpty() ? News.UPDATED : News.RETURNED;
            }
            case FAILED -> {
                diary.delete();
                return News.FAILED;
            }
            default -> { return News.NOTHING; }
        }
    }

    /** A versão baixada que espera o jogo fechar; vazio se não há. */
    public synchronized String waiting() { return is(State.READY) ? diary.get("to") : ""; }

    public synchronized boolean approved() { return is(State.READY) && !diary.get("approved").isEmpty(); }

    public synchronized void approve(boolean yes) throws IOException {
        if (is(State.READY)) diary.set("approved", yes ? "sim" : "").save(State.READY);
    }

    public synchronized void cancel() throws IOException {
        diary.delete();
        Files.deleteIfExists(home.resolve("novo.jar"));
    }

    /** A versão para a qual dá para voltar; vazio se não há. */
    public synchronized String previous() { return is(State.STARTED) && diary.get("back").isEmpty() && Files.isRegularFile(Path.of(diary.get("backup"))) ? diary.get("from") : ""; }

    /** Prepara a volta para a versão anterior, também com o jogo fechado. @return falso se a cópia não é mais a mesma */
    public synchronized boolean back() throws IOException {
        if (previous().isEmpty()) return false;
        Path backup = Path.of(diary.get("backup")), ready = home.resolve("novo.jar");
        String hash = diary.get("oldHash"), name = diary.get("oldName"), from = diary.get("to"), to = diary.get("from");
        Files.copy(backup, ready, StandardCopyOption.REPLACE_EXISTING);
        if (!UpdateSwap.hash(ready).equals(hash)) {
            Files.deleteIfExists(ready);
            return false;
        }
        note(ready, name, hash, from, to).set("approved", "sim").set("back", "sim").save(State.READY);
        return true;
    }

    private boolean is(State state) {
        try {
            return diary.state() == state;
        } catch (IllegalArgumentException none) {
            return false;
        }
    }

    /** Prepara o programa que faz a troca e devolve como chamá-lo. */
    public List<String> installer(Path java, long game) throws IOException {
        Path at = home.resolve("instalador"), classes = at.resolve(UpdateSwap.class.getPackageName().replace('.', '/'));
        Files.createDirectories(classes);
        for (String c : INSTALLER) try (InputStream in = UpdateSwap.class.getResourceAsStream(c + ".class")) {
            if (in == null) throw new IOException(c);
            Files.copy(in, classes.resolve(c + ".class"), StandardCopyOption.REPLACE_EXISTING);
        }
        return List.of(java.toString(), "-Xmx64m", "-cp", at.toString(), UpdateSwap.class.getName(), home.resolve("diario.txt").toString(), lock().toString(), Long.toString(game));
    }
}
