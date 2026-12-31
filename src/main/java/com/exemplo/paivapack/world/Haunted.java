package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DoomClock;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.Hideyho;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.SafariStyle.Notice;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.DoomReel;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;

/** O bioma Haunted: onde o Hideyho se escondeu, e a hora de jogar a cápsula no Doomspiral. Nada é aceito, clicado nem jogado sozinho. */
final class Haunted {
    private static final int PURPLE = 0xC9B8FF;
    /** A conta só aparece com ele perto. */
    private static final double CLOSE = 10;
    /** O meio do ritual, e até onde a roleta vale. */
    private static final Vec3 RITUAL = new Vec3(-5.5, 46, -23.5);
    private static final double ROUND = 15;
    private static final Hideyho hideyho = new Hideyho();
    private static final DoomClock doom = new DoomClock();
    private static Hideyho.Spot spot;

    private Haunted() { }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("doom", "Cápsula no Doomspiral", "Doomspiral capsule", Stack.Side.RIGHT, () -> c.doomThrow, Haunted::rows, () -> List.of(Row.big(t("para jogar", "to throw"), "1.6s", Colors.WHITE))));
        DoomReel.register(Haunted::left);
    }

    static void clear() {
        hideyho.clear();
        doom.clear();
        spot = null;
        DoomReel.stop();
    }

    private static boolean seeks(Config c) { return Edition.FULL && c.hideyhoSpot; }

    /** @param body o Hideyho à vista do jogo, ou nulo */
    static void heard(Config c, String text, Entity body) {
        if (seeks(c)) hideyho.heard(text, body == null ? null : Hideyho.near(body.getX(), body.getY(), body.getZ()), System.currentTimeMillis());
        boolean near = near();
        if (c.doomReel && near && text.equals(DoomClock.CANDLE)) DoomReel.start();
        if (!doom.start(text, ServerClock.now())) return;
        if (c.doomReel && near) DoomReel.start();
    }

    private static boolean near() {
        var player = Minecraft.getInstance().player;
        return player != null && player.position().distanceTo(RITUAL) <= ROUND;
    }

    /** @param found quem o jogo mostra @param caught já foi achado ou capturado nesta partida */
    static void read(Config c, Entity body, boolean caught, boolean over) {
        if (over) {
            doom.stop();
            DoomReel.stop();
        }
        if (caught) spot = null;
        if (!seeks(c) || caught) return;
        Hideyho.Spot now = body == null ? null : hideyho.settled(Hideyho.near(body.getX(), body.getY(), body.getZ()), System.currentTimeMillis());
        if (now == null) return;
        spot = now;
        Alerts.safari(Notice.HIDEYHO, now.label(), PURPLE, java.util.Map.of("place", now.label()));
    }

    /** O nome que apareceu em cima dele diz como a roleta para. */
    static void named(boolean sparkling) { DoomReel.result(sparkling); }

    static void draw(Config c) {
        if (seeks(c) && spot != null) Draw.name(Kind.CRITTER, new Vec3(spot.x() + 0.5, spot.y() + 2.2, spot.z() + 0.5), "Hideyho", PURPLE, true);
    }

    /** Quantas batidas faltam para ele sair; -1 sem conta. */
    private static int left() { return doom.left(ServerClock.now(), DoomClock.EMERGES, 0); }

    private static List<Row> rows() {
        Config c = PaivaPack.config();
        var player = Minecraft.getInstance().player;
        int left = doom.left(ServerClock.now(), c.doomDelay, c.doomLead);
        if (left < 0 || player == null || !Forest.safari()
                || player.level().getEntitiesOfClass(Warden.class, player.getBoundingBox().inflate(CLOSE), w -> w.isAlive() && w.distanceTo(player) <= CLOSE).isEmpty()) return List.of();
        if (left == 0) return List.of(Row.big(t("agora", "now"), t("JOGUE", "THROW"), Colors.READY));
        return List.of(Row.big(t("para jogar", "to throw"), String.format(Locale.ROOT, "%.1fs", left / 20.0), left <= 10 ? Colors.DANGER : left <= 25 ? 0xFFC46B : Colors.WHITE));
    }
}
