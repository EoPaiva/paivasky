package com.exemplo.paivapack.performance;

import com.exemplo.paivapack.core.Config;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.CrashReport;
import net.minecraft.ReportType;
import org.slf4j.LoggerFactory;

/** O que o jogo espera ao abrir sem precisar. Roda antes de o jogo existir: aqui só cabe o que não depende dele. */
public final class Startup {
    private static Config config;
    private static boolean owed;

    private Startup() { }

    /** As opções, lidas uma vez só: o jogo pergunta por elas antes de o mod começar. */
    public static Config config() {
        if (config == null) {
            Path folder = FabricLoader.getInstance().getConfigDir();
            config = Config.load(folder.resolve("paivapack/opcoes.json"), folder.resolve("compactchat.txt"));
        }
        return config;
    }

    public static boolean fast() { return config().fastStart; }

    /** O relatório de erro de ensaio fica para depois do menu. Se o jogo fechar antes, ele monta o de verdade do mesmo jeito. */
    public static void later() { owed = true; }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!owed || mc.gui.overlay() != null || mc.gui.screen() == null) return;
            owed = false;
            Thread t = new Thread(Startup::rehearse, "PaivaPack relatório");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        });
    }

    /** O mesmo que o jogo faz ao abrir: deixa prontas as peças do relatório, para ele sair mesmo sem memória sobrando. */
    private static void rehearse() {
        try {
            new CrashReport("Don't panic!", new Throwable()).getFriendlyReport(ReportType.CRASH);
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("PaivaPack").debug("O ensaio do relatório de erro falhou", e);
        }
    }
}
