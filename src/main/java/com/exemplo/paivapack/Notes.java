package com.exemplo.paivapack;

import com.exemplo.paivapack.core.Notebook;
import java.io.IOException;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import org.slf4j.LoggerFactory;

/** O caderno do perfil em uso. É gravado de meio em meio minuto, e só quando algo mudou. */
public final class Notes {
    private static final int EVERY = 600;
    private static Notebook book = new Notebook();
    private static Path folder;
    private static int ticks;

    private Notes() { }

    public static Notebook book() { return book; }

    static void register(Path saveFolder) {
        folder = saveFolder;
        Profile.onChange(next -> {
            Notebook earlier = Profile.id() == null ? book : new Notebook();
            save();
            try {
                book = Notebook.load(folder.resolve(next + ".json"));
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler as anotações do perfil", e);
                book = new Notebook();
            }
            book.merge(earlier);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (++ticks % EVERY == 0) save(); });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> save());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> save());
    }

    private static void save() {
        if (!book.changed() || Profile.id() == null) return;
        try {
            book.save(folder.resolve(Profile.id() + ".json"));
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui salvar as anotações do perfil", e);
        }
    }
}
