package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SafariList;
import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.Shyworm;
import com.exemplo.paivapack.paint.Colors;
import java.util.Locale;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Dicas de criaturas que têm um jeito próprio: por onde o Shyworm vai e a cama do Gazer. */
final class SafariHints {
    private static final Shyworm worms = new Shyworm();
    private static final int SOON = 0xFFD58A;

    private SafariHints() { }

    static void register() {
        Config c = PaivaPack.config();
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen instanceof InBedChatScreen) ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                var me = mc.player;
                if (!c.gazerBed || event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT || me == null || !me.isSleeping() || !Forest.safari()
                        || SafariList.at(me.getX(), me.getY(), me.getZ()) != Biome.HAUNTED) return true;
                s.onClose(); // o mesmo que o botão de sair da cama
                return false;
            });
        });
    }

    static void clear() { worms.clear(); }

    /** @param worm um Shyworm que o jogo mostra; só conta se o jogador o vê */
    static void read(Entity worm) {
        Config c = PaivaPack.config();
        if (Critters.esp(c) || c.shywormPath && Entities.sees(worm.position().add(0, 1.7, 0))) worms.seen(worm.getUUID(), worm.getX(), worm.getY(), worm.getZ(), System.currentTimeMillis());
    }

    /** A altura da cabeça de um que entrou na terra, ou nulo. */
    static Double lifted(Entity worm) { return worms.lifted(worm.getUUID(), worm.getY()); }

    static java.util.Map.Entry<String, Integer> timer(Entity worm, long now) { return worms.timer(worm.getUUID(), now); }

    static java.util.List<double[]> away(java.util.Set<java.util.UUID> here) { return worms.away(here); }

    static void heard(String text, boolean caught) {
        var me = Minecraft.getInstance().player;
        if (me == null) return;
        if (caught) worms.caught(me.getX(), me.getZ(), System.currentTimeMillis());
        else worms.heard(text, me.getX(), me.getZ(), System.currentTimeMillis());
    }

    static void draw(Config c) {
        if (!c.shywormPath) return;
        for (Shyworm.Side s : worms.sides(System.currentTimeMillis())) {
            int color = s.rest() < 0 ? Colors.READY : s.rest() > 2_000 ? Colors.WHITE : SOON;
            Draw.flat(Kind.CRITTER, s.minX(), s.minZ(), s.maxX(), s.maxZ(), s.ground() + 0.02, color, false);
            if (s.rest() >= 0) Draw.name(Kind.CRITTER, new Vec3((s.minX() + s.maxX()) / 2, s.ground() + 0.8, (s.minZ() + s.maxZ()) / 2),
                    "Shyworm " + (s.rest() == 0 ? t("já vai sair", "about to move") : String.format(Locale.ROOT, "%.1fs", s.rest() / 1000.0)), color, false);
        }
    }
}
