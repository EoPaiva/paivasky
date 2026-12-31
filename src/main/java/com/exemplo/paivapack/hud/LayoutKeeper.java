package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Layouts;
import com.exemplo.paivapack.core.Layouts.Activity;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Vault;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

/** Troca o layout dos painéis pela atividade. Os layouts são os mesmos em todos os perfis; o que cada perfil guarda é a escolha. */
public final class LayoutKeeper {
    private static final int EVERY = 10;
    /** Quantas olhadas iguais antes de trocar: entre dois lugares a leitura oscila. */
    private static final int SURE = 3;
    /** Depois da última fisgada ou da última caçada, ainda é a mesma atividade por este tempo, em olhadas. */
    private static final int LASTS = 120;

    static final class Choice {
        /** Vazio para seguir a atividade. */
        String layout = "";
    }

    private static final Vault<Choice> BOOK = new Vault<>("layout", Choice.class, Choice::new);
    private static int ticks;
    private static int fished;
    private static int hunted;
    private static String wanted = "";
    private static int seen;

    private LayoutKeeper() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (++ticks % EVERY == 0) look(mc); });
        SkyBlock.onLeave(() -> fished = hunted = 0);
    }

    private static void look(Minecraft mc) {
        Config c = PaivaPack.config();
        // Só com o Geral não há o que trocar. No editor, quem escolhe é o jogador
        if (c.layouts.size() == 1 || mc.player == null || !SkyBlock.active() || SkyBlock.area().isEmpty() || !BOOK.ready() || mc.gui.screen() instanceof HudEditor) return;
        String held = SkyBlockItem.id(mc.player.getMainHandItem());
        fished = mc.player.fishing != null ? LASTS : Math.max(0, fished - 1);
        hunted = held.contains("LASSO") || held.contains("BLACK_HOLE") ? LASTS : Math.max(0, hunted - 1);
        List<Activity> now = Layouts.doing(SkyBlock.area(), SkyBlock.board().stream().anyMatch(l -> l.contains("Slayer Quest")), hunted > 0, fished > 0);
        String next = Layouts.pick(c, BOOK.get().layout, now);
        seen = next.equals(wanted) ? seen + 1 : 0;
        wanted = next;
        if (seen >= SURE) go(next);
    }

    private static void go(String id) {
        if (!Layouts.go(PaivaPack.config(), id)) return;
        Hud.visibility();
        PaivaPack.config().save();
    }

    static boolean auto() { return BOOK.get().layout.isEmpty(); }

    /** Desligada, fica o que está em uso. */
    static void auto(boolean on) { BOOK.change(b -> b.layout = on ? "" : PaivaPack.config().layoutNow); }

    /** Com a troca sozinha ligada, vale só enquanto o editor está aberto: depois, a atividade decide. */
    static void choose(String id) {
        if (!auto()) BOOK.change(b -> b.layout = id);
        go(id);
    }

    /** Um layout foi apagado. */
    static void forget(String id) { if (BOOK.get().layout.equals(id)) BOOK.change(b -> b.layout = ""); }
}
