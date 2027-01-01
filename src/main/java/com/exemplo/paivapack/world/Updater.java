package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.Releases;
import com.exemplo.paivapack.core.UpdateSheet;
import com.exemplo.paivapack.core.UpdateStore;
import com.exemplo.paivapack.core.UpdateSwap;
import com.exemplo.paivapack.core.Web;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/** Baixa a versão nova, se o jogador quiser, e troca o arquivo depois que o jogo fecha. Só na Completa. */
public final class Updater {
    /** Por que esta instalação só recebe o aviso. */
    public enum Cannot {
        BASIC("Na Básica o mod só avisa. A troca é feita por onde você a instalou.", "The Basic edition only tells you. Update it where you installed it."),
        KEY("Esta versão só avisa: a instalação automática ainda não foi ativada.", "This version only tells you: automatic installation is not enabled yet."),
        PLACE("O mod não está em um arquivo próprio na pasta mods.", "The mod is not in a file of its own in the mods folder."),
        MANAGED("O seu launcher cuida deste arquivo. Atualize por ele, para não ficar com dois.", "Your launcher manages this file. Update there, so you do not end up with two.");

        public final String pt, en;

        Cannot(String pt, String en) {
            this.pt = pt;
            this.en = en;
        }
    }

    public enum Step { IDLE, LOADING, FAILED }

    public static final int TELL = 1, LOAD = 2, INSTALL = 3;
    private static final String FILES = "https://github.com/EoPaiva/paivasky/releases/download/v";
    private static final int SLOW = 20 * 60;

    public interface Source { InputStream open(String version, String name) throws IOException, InterruptedException; }
    /** De onde vêm os arquivos de uma versão. Trocado pelos testes; a assinatura é conferida do mesmo jeito. */
    public static Source source = (version, name) -> Web.big(FILES + version + "/" + name, "PaivaPack", SLOW);

    private static volatile Step step = Step.IDLE;
    private static volatile double progress;
    private static volatile String trouble = "";
    private static volatile UpdateStore store;
    private static volatile UpdateStore.News greeting = UpdateStore.News.NOTHING;
    private static Cannot cannot;
    private static PublicKey key;
    private static FileLock lock;
    private static String tried = "", told = "";

    private Updater() { }

    public static void register() {
        cannot = place();
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> Thread.ofVirtual().name("PaivaPack troca").start(Updater::begin));
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> finish());
        ClientTickEvents.END_CLIENT_TICK.register(Updater::tick);
    }

    /** Nulo se dá para instalar por aqui. */
    public static Cannot cannot() { return cannot; }

    public static Step step() { return step; }

    public static double progress() { return progress; }

    public static String trouble() { return trouble; }

    public static String waiting() { return store == null ? "" : store.waiting(); }

    public static boolean approved() { return store != null && store.approved(); }

    public static String previous() { return store == null ? "" : store.previous(); }

    private static Cannot place() {
        if (!Edition.FULL) return Cannot.BASIC;
        try (InputStream in = Updater.class.getResourceAsStream("/assets/paivapack/dados/atualizacao.pub")) {
            if (in == null) return Cannot.KEY;
            key = UpdateSheet.key(new String(in.readAllBytes(), StandardCharsets.US_ASCII));
        } catch (IOException | GeneralSecurityException | RuntimeException e) {
            return Cannot.KEY;
        }
        Path game = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize(), mods = game.resolve("mods");
        Path jar = FabricLoader.getInstance().getModContainer("paivapack").map(m -> m.getOrigin()).filter(o -> o.getKind() == ModOrigin.Kind.PATH && o.getPaths().size() == 1)
                .map(o -> o.getPaths().getFirst().toAbsolutePath().normalize()).orElse(null);
        if (jar == null || !mods.equals(jar.getParent()) || !Files.isRegularFile(jar) || Files.isSymbolicLink(jar) || Files.isSymbolicLink(mods)) return Cannot.PLACE;
        if (managed(game, jar.getFileName().toString())) return Cannot.MANAGED;
        store = new UpdateStore(game.resolve("paivasky").resolve("atualizacao"), jar);
        return null;
    }

    /** Se um launcher anota este arquivo como dele. */
    static boolean managed(Path game, String jar) {
        if (Files.isRegularFile(game.resolve("profile.json")) || game.toString().replace('\\', '/').contains("/ModrinthApp/")) return true;
        try {
            Path curse = game.resolve("minecraftinstance.json"), index = game.resolve("mods").resolve(".index");
            if (Files.isRegularFile(curse) && Files.readString(curse).contains(jar)) return true;
            if (!Files.isDirectory(index)) return false;
            try (var all = Files.list(index)) {
                for (Path p : all.filter(f -> f.toString().endsWith(".toml")).toList()) if (Files.readString(p).contains(jar)) return true;
            }
            return false;
        } catch (IOException | RuntimeException e) {
            return true; // na dúvida, só avisa
        }
    }

    private static void begin() {
        UpdateStore s = store;
        if (s == null || config().mode < LOAD && !Files.isDirectory(s.lock().getParent())) return;
        try {
            Files.createDirectories(s.lock().getParent());
            lock = UpdateSwap.hold(s.lock());
            greeting = s.opened(Updates.mine());
        } catch (IOException | RuntimeException e) {
            log(e);
        }
    }

    private static Config.Update config() { return PaivaPack.config().update; }

    private static void tick(Minecraft mc) {
        if (store == null || mc.player == null || mc.player.tickCount < 100) return;
        UpdateStore.News g = greeting;
        if (g != UpdateStore.News.NOTHING) {
            greeting = UpdateStore.News.NOTHING;
            switch (g) {
                case UPDATED -> Offer.say(t("Atualizado para o PaivaSky ", "Updated to PaivaSky ") + Updates.mine() + t(". A versão anterior ficou guardada: /atualizar volta para ela.", ". The previous version was kept: /atualizar goes back to it."), Colors.READY);
                case RETURNED -> Offer.say(t("Você voltou para o PaivaSky ", "You are back on PaivaSky ") + Updates.mine() + ".", Colors.READY);
                case FAILED -> Offer.say(t("A atualização não foi feita, e a sua versão continua no lugar. Veja em /atualizar.", "The update was not made and your version is still in place. See /atualizar."), Colors.DANGER);
                default -> { }
            }
        }
        Releases.News n = Updates.news();
        if (n != null && config().mode >= LOAD && !n.version().equals(tried) && !n.version().equals(config().skip) && !n.version().equals(waiting())) load(n);
        String ready = waiting();
        if (ready.isEmpty() || ready.equals(told) || step == Step.LOADING) return;
        told = ready;
        if (approved()) Offer.say(t("O PaivaSky ", "PaivaSky ") + ready + t(" está pronto e entra quando você fechar o jogo.", " is ready and goes in when you close the game."), Colors.READY);
        else Offer.line(t("O PaivaSky ", "PaivaSky ") + ready + t(" foi baixado e conferido.", " was downloaded and checked."), t("[Instalar ao fechar]", "[Install on close]"), "atualizar");
    }

    /** Baixa e confere em outra linha de trabalho. */
    public static void load(Releases.News n) {
        UpdateStore s = store;
        if (s == null || step == Step.LOADING) return;
        step = Step.LOADING;
        progress = 0;
        trouble = "";
        tried = n.version();
        boolean yes = config().mode == INSTALL;
        long seen = config().seen;
        Thread.ofVirtual().name("PaivaPack atualização").start(() -> {
            try {
                if (lock == null) {
                    Files.createDirectories(s.lock().getParent());
                    lock = UpdateSwap.hold(s.lock());
                }
                UpdateSheet.Mine mine = new UpdateSheet.Mine(Edition.FULL, Updates.mine(), version("minecraft"), version("fabricloader"), Runtime.version().feature());
                UpdateStore.Staged got = s.stage(name -> source.open(n.version(), name), key, mine, n.version(), seen, System.currentTimeMillis() / 1000, p -> progress = p);
                s.approve(yes);
                Minecraft.getInstance().execute(() -> {
                    config().seen = got.number();
                    PaivaPack.config().save();
                });
                step = Step.IDLE;
            } catch (UpdateSheet.Refused e) {
                fail(t(e.why.pt, e.why.en), e);
            } catch (Web.Refused e) {
                fail(t("Esta versão não tem os arquivos da instalação automática. Baixe pela página.", "This version has no files for automatic installation. Download it from the page."), e);
            } catch (IOException | InterruptedException | RuntimeException e) {
                fail(t("Não deu para baixar agora. A sua versão continua como está.", "Could not download now. Your version stays as it is."), e);
            }
        });
    }

    private static void fail(String text, Exception e) {
        trouble = text;
        step = Step.FAILED;
        log(e);
    }

    private static String version(String mod) { return FabricLoader.getInstance().getModContainer(mod).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse(""); }

    public static void approve(boolean yes) { run(() -> store.approve(yes)); }

    /** Esquece o que foi baixado e não baixa esta versão de novo sozinho. */
    public static void cancel() {
        config().skip = waiting();
        PaivaPack.config().save();
        run(() -> store.cancel());
    }

    /** Volta para a versão anterior quando o jogo fechar. */
    public static void back() {
        config().skip = Updates.mine();
        PaivaPack.config().save();
        run(() -> {
            if (!store.back()) trouble = t("A cópia da versão anterior não está mais lá.", "The copy of the previous version is gone.");
        });
    }

    private interface Job { void run() throws IOException; }

    private static void run(Job job) {
        if (store == null) return;
        try {
            job.run();
        } catch (IOException | RuntimeException e) {
            fail(t("Não deu para gravar na pasta do jogo.", "Could not write to the game folder."), e);
        }
    }

    /** O jogo está fechando: chama o programa que espera ele sair e faz a troca. */
    private static void finish() {
        if (store == null || !store.approved() || lock == null) return;
        try {
            Path home = Path.of(System.getProperty("java.home"), "bin"), java = home.resolve("javaw.exe");
            if (!Files.isRegularFile(java)) java = home.resolve(Files.isRegularFile(home.resolve("java.exe")) ? "java.exe" : "java");
            List<String> call = store.installer(java, ProcessHandle.current().pid());
            new ProcessBuilder(call).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        } catch (IOException | RuntimeException e) {
            log(e); // fica para a próxima vez
        }
    }

    private static void log(Exception e) { LoggerFactory.getLogger("PaivaPack").info("Atualização: {}", e.toString()); }
}
