package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.CombatText.Health;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;

/** A vida do boss mais perto, tirada da placa que ele já tem em cima. */
final class BossHealth {
    private static final double RANGE = 40;
    private static final int KUUDRA_SIZE = 30;

    private static Health now;
    private static Health reading;
    private static double nearest;
    private static double most;
    private static int called;

    private BossHealth() { }

    static void register() {
        Hud.add(new Panel("vida", "Boss", "Boss", Stack.Side.LEFT, () -> PaivaPack.config().bossHealth, BossHealth::rows, () -> List.of(
                Row.bar("Voidgloom Seraph", "142M", Colors.DANGER, 0.68))));
        SkyBlock.onLeave(() -> {
            now = null;
            most = called = 0;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.active() || !SkyBlock.area().equals("Spider's Den")) return;
            int placed = CombatText.arachne(Texts.plain(message));
            if (placed > 0) called = placed;
        });
        Entities.watch(() -> PaivaPack.config().bossHealth, () -> {
            reading = null;
            nearest = RANGE * RANGE;
        }, BossHealth::read, () -> {
            if (reading != null && (now == null || !now.name().equals(reading.name()))) most = 0;
            now = reading;
            if (now == null) return;
            most = Math.max(most, Math.max(now.now(), now.max()));
            if (now.name().equals("Arachne")) called = 0;
        });
    }

    private static void read(Entity e) {
        Health h = null;
        double far = Minecraft.getInstance().player.distanceToSqr(e);
        if (e instanceof MagmaCube cube && cube.getSize() == KUUDRA_SIZE && Kuudra.here()) {
            h = new Health("Kuudra", cube.getHealth(), cube.getMaxHealth());
            far = 0;
        } else if (e instanceof ArmorStand && e.hasCustomName() && far < nearest) {
            h = CombatText.health(Texts.plain(e.getCustomName()));
            if (h == null || h.now() <= 0 || !Minecraft.getInstance().player.hasLineOfSight(e) && !mine(e)) return;
            if (mine(e)) far = 0; // o do próprio jogador vem primeiro
        }
        if (h == null || far >= nearest) return;
        nearest = far;
        reading = h;
    }

    private static boolean mine(Entity sign) {
        LivingEntity boss = SlayerHelp.boss();
        return boss != null && boss.distanceToSqr(sign) < 16;
    }

    static List<Row> rows() {
        if (now == null) return called == 0 ? List.of() : List.of(called == 4 ? Row.of("Arachne", t("chegando", "coming"), Colors.DANGER) : Row.of("Arachne", called + "/4"));
        double part = most <= 0 ? 0 : now.now() / most;
        return List.of(Row.bar(now.name(), now.name().equals("Kuudra") ? Math.round(part * 100) + "%" : SkyTime.number(now.now()), Colors.DANGER, part));
    }
}
