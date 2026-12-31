package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** Atoned Horror: até onde vai a explosão e quanto falta para ela. */
final class RevenantHelp implements SlayerTactic {
    private static final long FUSE = 5000;
    private static final double REACH = 7;
    private static final int SIDES = 32;

    /** Quem vai explodir. */
    private LivingEntity bomb;
    private long boomAt;
    private boolean charging;

    @Override
    public boolean on(Config c) { return c.slayerZombie; }

    @Override
    public void clear() {
        bomb = null;
        boomAt = 0;
        charging = false;
    }

    @Override
    public void read(Scene s, long now) {
        LivingEntity next = null;
        for (ArmorStand sign : s.signs()) if (Texts.plain(sign.getCustomName()).contains("Boom!") && s.under(sign) instanceof LivingEntity e && (next == null || e == bomb)) next = e;
        boolean boom = next != null;
        if (boom) bomb = next;
        if (boom && !charging) {
            boomAt = now + FUSE;
            Alerts.show(t("Explosão: afaste 7 blocos", "Explosion: get 7 blocks away"), Colors.DANGER);
        }
        charging = boom;
    }

    private boolean near() { return Minecraft.getInstance().player.position().distanceTo(bomb.position()) < REACH + 0.5; }

    private boolean live(long now) { return charging && boomAt > now && bomb != null; }

    @Override
    public void draw(Vec3 aim, long now) {
        if (!live(now)) return;
        int color = near() ? Colors.DANGER : Colors.READY;
        Vec3 before = null;
        for (int i = 0; i <= SIDES; i++) {
            double a = Math.PI * 2 * i / SIDES;
            Vec3 at = bomb.position().add(Math.cos(a) * REACH, 0.1, Math.sin(a) * REACH);
            if (before != null) Draw.sight(Kind.SLAYER_LINE, before, at, color, 1);
            before = at;
        }
    }

    @Override
    public void rows(List<Row> rows, long now) {
        if (live(now)) rows.add(Row.big(near() ? t("Afaste-se", "Get away") : t("Longe o bastante", "Far enough"), SlayerHelp.seconds(boomAt - now), near() ? Colors.DANGER : Colors.READY));
    }
}
