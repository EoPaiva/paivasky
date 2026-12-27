package com.exemplo.paivapack.world;

import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.SafeFile;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/**
 * Um arquivo por conta e perfil, só neste computador. O disco fica fora do jogo; sem saber o perfil, tudo fica só na memória.
 * A cópia de antes continua ao lado: se o arquivo estragar, é ela que volta.
 */
public final class Vault<T> {
    private static final int EVERY = 600;
    private static final Gson GSON = new GsonBuilder().serializeSpecialFloatingPointValues().create();
    private static final List<Vault<?>> all = new ArrayList<>();
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PaivaSky-perfil");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        return t;
    });
    private static Path root;
    private static int ticks;

    private final String name;
    private final Class<T> type;
    private final Supplier<T> fresh;
    private T now;
    private Path file;
    /** O que aconteceu enquanto o arquivo era lido; nulo quando ele já está aqui. */
    private List<Consumer<T>> waiting;
    private boolean dirty;
    private int changes;

    public Vault(String name, Class<T> type, Supplier<T> fresh) {
        this.name = name;
        this.type = type;
        this.fresh = fresh;
        now = fresh.get();
        all.add(this);
    }

    public static void register(Path to) {
        root = to;
        Profile.onChange(profile -> all.forEach(v -> v.open(profile)));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (++ticks % EVERY == 0) all.forEach(Vault::save); });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            all.forEach(Vault::save);
            worker.shutdown();
            try {
                worker.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    /** Só para ler; quem muda usa {@link #change}. */
    public T get() { return now; }

    public boolean ready() { return waiting == null; }

    /** Sobe a cada mudança: uma tela só refaz as contas quando é preciso. */
    public int changes() { return changes; }

    public void change(Consumer<T> job) {
        if (waiting != null) waiting.add(job);
        else {
            job.accept(now);
            dirty = true;
            changes++;
        }
    }

    private void open(String profile) {
        boolean loose = file == null && waiting == null && dirty; // visto antes de saber o perfil: vale para ele
        save();
        T early = now;
        List<Consumer<T>> mine = waiting = new ArrayList<>();
        Path to = root.resolve(Minecraft.getInstance().getUser().getProfileId().toString()).resolve(profile).resolve(name + ".json");
        file = null;
        worker.execute(() -> {
            T read = read(to);
            boolean lost = read == null && Files.exists(to);
            Minecraft.getInstance().execute(() -> {
                if (waiting != mine) return; // já é outro perfil
                now = read != null ? read : loose && !lost ? early : fresh.get();
                file = lost ? null : to; // um arquivo que não deu para ler não é trocado por um vazio
                waiting = null;
                dirty = loose && read == null;
                changes++;
                mine.forEach(this::change);
            });
        });
    }

    private T read(Path from) {
        for (Path p : List.of(from, old(from))) {
            if (!Files.exists(p)) continue;
            try {
                T read = GSON.fromJson(Files.readString(p), type);
                if (read != null) return read;
            } catch (IOException | JsonParseException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler {}", p.getFileName(), e);
            }
        }
        return null;
    }

    private static Path old(Path file) { return file.resolveSibling(file.getFileName() + ".antes"); }

    public void save() {
        if (!dirty || file == null || waiting != null) return;
        dirty = false;
        String text = GSON.toJson(now);
        Path to = file;
        worker.execute(() -> {
            try {
                if (Files.exists(to)) Files.copy(to, old(to), StandardCopyOption.REPLACE_EXISTING);
                SafeFile.write(to, text);
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar {}", to.getFileName(), e);
            }
        });
    }
}
