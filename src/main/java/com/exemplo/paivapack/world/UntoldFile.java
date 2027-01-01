package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Untold;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.util.Util;
import org.slf4j.LoggerFactory;

/** O arquivo com as frases do jogo que ainda não têm tradução. Fica só neste computador; quem quiser ajudar manda ele para quem faz o mod. */
public final class UntoldFile {
    /** De quanto em quanto tempo as novas vão para o arquivo. */
    private static final int TICKS = 20 * 30;
    private static final Untold book = new Untold();
    private static Path file;
    private static boolean read;
    private static int wait;

    private UntoldFile() { }

    public static void register(Path at) {
        file = at;
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++wait < TICKS) return;
            wait = 0;
            Util.ioPool().execute(UntoldFile::save);
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> save());
    }

    static void add(String text, int words) {
        if (!PaivaPack.config().gamePtMissing) return;
        book.add(text, words);
    }

    /** Grava o que há de novo. @return quantas frases o arquivo tem */
    public static synchronized int save() {
        try {
            if (!read && Files.exists(file)) book.known(Files.readAllLines(file));
            read = true;
            List<String> fresh = book.take();
            if (!fresh.isEmpty()) {
                Files.createDirectories(file.getParent());
                Files.write(file, fresh, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
        } catch (IOException e) {
            read = true;
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui gravar as frases sem tradução", e);
        }
        return book.size();
    }

    public static Path file() { return file; }
}
