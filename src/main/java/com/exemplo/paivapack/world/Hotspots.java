package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Coords;
import com.exemplo.paivapack.core.FishingText;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SpotLife;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;

/** Os hotspots de pesca: onde estão, o que dão e o tamanho do círculo, medido pelas partículas que o jogo já mostra. */
public final class Hotspots {
    private static final class Spot {
        private final Vec3 center;
        private String buff = "";
        private int color = Colors.WHITE;
        private double radius;
        private long seen;
        /** A maior distância de que ele já foi visto. */
        private double far;
        private boolean offered;

        private Spot(Vec3 center) { this.center = center; }
    }

    private static final int PINK = 0xFF69B4;
    /** As partículas nascem na borda, até esta distância do centro. */
    private static final double EDGE = 6;
    private static final double SHARE = 10;
    /** Mais longe que isto, o fim dele não muda nada para quem está pescando. */
    private static final double NEAR = 40;
    private static final Map<BlockPos, Spot> spots = new HashMap<>();
    private static FishingHook judged;
    private static long thrown;

    /** Os dois textos do jogo, trocados pela nossa marca. */
    private static final Set<Integer> texts = new HashSet<>();

    private Hotspots() { }

    public static boolean hides(Entity e) { return !texts.isEmpty() && PaivaPack.config().hotspots && texts.contains(e.getId()); }

    static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onLeave(() -> {
            spots.clear();
            texts.clear();
        });
        Entities.watch(() -> c.hotspots || c.hotspotAlerts, () -> { }, Hotspots::read, Hotspots::check);
        Particles.listen(Hotspots::edge);
        WorldDrawing.add(camera -> {
            if (!c.hotspots) return;
            long now = System.currentTimeMillis();
            for (Spot s : spots.values()) {
                Draw.spot(Kind.HOTSPOT, s.center, (float) s.radius, s.color);
                Draw.name(Kind.HOTSPOT, s.center.add(0, 1.6, 0), SpotLife.label(s.buff, now - s.seen), s.color, false);
            }
        });
    }

    private static void read(Entity e) {
        if (!(e instanceof ArmorStand) || !e.hasCustomName() || !Texts.plain(e.getCustomName()).strip().equals("HOTSPOT")) return;
        Spot s = spots.computeIfAbsent(e.blockPosition(), k -> new Spot(ground(e)));
        s.seen = System.currentTimeMillis();
        s.far = Math.max(s.far, Minecraft.getInstance().player.position().distanceTo(s.center));
        if (!s.buff.isEmpty()) return;
        Entity note = Minecraft.getInstance().level.getEntity(e.getId() + 1);
        if (note == null || !note.hasCustomName()) return;
        String text = Texts.plain(note.getCustomName()).strip();
        int color = FishingText.hotspot(text);
        if (color == 0) return;
        texts.add(e.getId());
        texts.add(note.getId());
        s.buff = text;
        s.color = color;
    }

    /** O nome flutua; o círculo fica na água ou na lava embaixo dele. */
    private static Vec3 ground(Entity e) {
        for (int down = 0; down <= 5; down++) {
            BlockPos at = e.blockPosition().below(down);
            if (!e.level().getFluidState(at).isEmpty()) return new Vec3(e.getX(), at.getY() + 0.95, e.getZ());
        }
        return e.position();
    }

    private static void edge(ClientboundLevelParticlesPacket p) {
        if (spots.isEmpty()) return;
        boolean pink = p.getParticle() instanceof DustParticleOptions dust && same(dust);
        if (!pink && p.getParticle().getType() != ParticleTypes.SMOKE) return;
        for (Spot s : spots.values()) {
            double away = Math.hypot(p.getX() - s.center.x, p.getZ() - s.center.z);
            if (away < EDGE && Math.abs(p.getY() - s.center.y) < EDGE) s.radius = Math.max(s.radius, away);
        }
    }

    private static boolean same(DustParticleOptions dust) {
        var c = dust.getColor();
        return Math.abs(c.x() * 255 - (PINK >> 16 & 255)) < 2 && Math.abs(c.y() * 255 - (PINK >> 8 & 255)) < 2 && Math.abs(c.z() * 255 - (PINK & 255)) < 2;
    }

    private static void check() {
        Minecraft mc = Minecraft.getInstance();
        Config c = PaivaPack.config();
        long now = System.currentTimeMillis();
        for (Iterator<Spot> i = spots.values().iterator(); i.hasNext();) {
            Spot s = i.next();
            double away = mc.player.position().distanceTo(s.center);
            if (SpotLife.gone(now - s.seen, away, s.far)) {
                i.remove();
                if (c.hotspotAlerts && away < NEAR && now - Fishing.lastFished() < 60_000) Alerts.show(t("O hotspot acabou", "The hotspot is gone"), Colors.DANGER);
                continue;
            }
            if (c.shareHotspot && !s.offered && away < SHARE && !s.buff.isEmpty()) {
                s.offered = true;
                Offer.line("Hotspot, " + s.buff + ". ", t("[Contar ao grupo]", "[Tell the party]"),
                        Brand.party(Coords.format((int) s.center.x, (int) s.center.y, (int) s.center.z) + " | " + s.buff + " Hotspot"));
            }
        }
        FishingHook hook = mc.player.fishing;
        if (hook == null || !c.hotspotAlerts) return;
        if (hook != judged) {
            judged = hook;
            thrown = now;
            return;
        }
        if (thrown == 0 || now - thrown < 1500 || hook.level().getFluidState(hook.blockPosition()).isEmpty()) return;
        thrown = 0;
        judge(hook);
    }

    /** Uma conferida por arremesso: a boia ficou do lado de fora, ou dentro sem a máscara certa. */
    private static void judge(FishingHook hook) {
        for (Spot s : spots.values()) {
            double away = Math.hypot(hook.getX() - s.center.x, hook.getZ() - s.center.z);
            if (s.radius < 1 || away > s.radius + 5) continue;
            if (away > s.radius + 0.1) Alerts.quiet(t("A boia caiu fora do hotspot", "The bobber landed outside the hotspot"));
            else if (PaivaPack.config().tikiMask && !Minecraft.getInstance().player.getItemBySlot(EquipmentSlot.HEAD).getHoverName().getString().contains("Tiki Mask")) {
                Alerts.quiet(t("Hotspot sem a Tiki Mask", "Hotspot without the Tiki Mask"));
            }
            return;
        }
    }
}
