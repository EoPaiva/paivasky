package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Diagnosis;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.paint.Colors;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/** As boas-vindas na primeira vez, uma linha depois de atualizar, e o diagnóstico para pedir ajuda. */
public final class Greeting {
    /** Ao entrar, o servidor enche o chat: a linha espera passar. */
    private static final int SETTLED = 160;
    private static int inside;

    private Greeting() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            inside = mc.player != null && SkyBlock.active() ? inside + 1 : 0;
            if (inside == SETTLED) greet();
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"diagnostico", "psdiagnosis"}) dispatcher.register(ClientCommands.literal(name).executes(c -> {
                Minecraft.getInstance().keyboardHandler.setClipboard(diagnosis());
                Offer.say(t("Diagnóstico copiado, sem nomes, conversas ou chaves. Cole onde você pediu ajuda.", "Diagnosis copied, with no names, chats or keys. Paste it where you asked for help."), Colors.READY);
                return 1;
            }));
        });
    }

    /** Para os testes: como se tivesse acabado de entrar. */
    public static void again() { inside = 0; }

    private static void greet() {
        Config c = PaivaPack.config();
        String mine = Updates.mine(), before = c.lastVersion;
        if (before.equals(mine)) return;
        c.lastVersion = mine;
        c.save();
        if (before.isEmpty() && c.firstTime()) Offer.line(t("Bem-vindo ao PaivaSky! Tudo se liga e desliga no menu, com ", "Welcome to PaivaSky! Everything turns on and off in the menu, with ") + "/ps. ", t("[Abrir o menu]", "[Open the menu]"), "ps");
        else Offer.line(t("Você está no PaivaSky ", "You are on PaivaSky ") + mine + ". ", t("[Versão e novidades]", "[Version and news]"), "atualizar");
    }

    static String diagnosis() {
        Minecraft mc = Minecraft.getInstance();
        FabricLoader loader = FabricLoader.getInstance();
        Map<String, String> facts = new LinkedHashMap<>(), mods = new HashMap<>();
        loader.getAllMods().stream().filter(m -> m.getContainingMod().isEmpty() && !m.getMetadata().getType().equals("builtin")).forEach(m -> mods.put(m.getMetadata().getId(), m.getMetadata().getVersion().getFriendlyString()));
        Runtime r = Runtime.getRuntime();
        facts.put("Versão", Updates.mine() + (Edition.FULL ? " Completa" : " Básica"));
        facts.put("Minecraft", version(loader, "minecraft") + ", Fabric " + version(loader, "fabricloader") + ", Java " + Runtime.version());
        facts.put("Sistema", System.getProperty("os.name") + " " + System.getProperty("os.arch") + ", " + r.availableProcessors() + " núcleos");
        facts.put("Memória do jogo", (r.totalMemory() - r.freeMemory() >> 20) + " de " + (r.maxMemory() >> 20) + " MB");
        facts.put("Vídeo", video());
        facts.put("Tela", mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight() + ", escala " + mc.getWindow().getGuiScale() + ", distância " + mc.options.renderDistance().get() + ", " + mc.getFps() + " FPS");
        return Diagnosis.text(facts, PaivaPack.config(), mods);
    }

    private static String video() { return RenderSystem.getDevice().getDeviceInfo().name(); }

    private static String version(FabricLoader loader, String mod) { return loader.getModContainer(mod).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?"); }
}
