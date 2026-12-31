package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.CapsulePath;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Onde a Critter Capsule deve bater: a linha para no primeiro contato. Não muda o arremesso. */
public final class CapsuleAim {
    private static final Set<String> CAPSULES = Set.of("CRITTER_CAPSULE", "MASTERFUL_CRITTER_CAPSULE");
    private static final double SLACK = 0.05;
    private static final List<Entity> animals = new ArrayList<>();
    private static String aimed = "";

    private CapsuleAim() { }

    static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onLeave(animals::clear);
        Entities.watch(() -> c.capsulePath && Forest.safari(), animals::clear, e -> {
            if (e instanceof LivingEntity && !(e instanceof Player) && !(e instanceof ArmorStand)) animals.add(e);
        });
        WorldDrawing.add(camera -> {
            aimed = "";
            if (c.capsulePath && Forest.safari() && CAPSULES.contains(Rift.held())) draw(c);
        });
    }

    /** Em que ela bateria agora: "criatura", "bloco", "longe", ou vazio sem a linha. Para os testes. */
    public static String aimed() { return aimed; }

    private static boolean ready(Minecraft mc, LocalPlayer me) {
        return mc.gui.screen() == null && Hud.visible() && !me.getAbilities().flying && !me.isPassenger() && !me.isInLava();
    }

    private static void draw(Config c) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (!ready(mc, me)) return;
        float part = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), wide = (float) c.capsuleWidth;
        Vec3 from = me.getEyePosition(part), look = me.getViewVector(part), last = from;
        List<AABB> boxes = new ArrayList<>();
        double reach = (CapsulePath.REACH + 4) * (CapsulePath.REACH + 4);
        for (Entity e : animals) if (e.isAlive() && e.distanceToSqr(me) < reach) boxes.add(Entities.box(e));
        Critters.models(boxes);
        aimed = "longe";
        for (int i = 1; i <= CapsulePath.REACH; i++) {
            Vec3 at = from.add(look.scale(i)).add(0, CapsulePath.fall(i), 0);
            if (!mc.level.isLoaded(BlockPos.containing(at))) return;
            var block = mc.level.clip(new ClipContext(last, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, me));
            Vec3 end = block.getType() == HitResult.Type.MISS ? null : block.getLocation();
            AABB hit = null;
            for (AABB box : boxes) {
                AABB wider = box.inflate(SLACK);
                Vec3 touch = wider.contains(last) ? last : wider.clip(last, at).orElse(null);
                if (touch == null || end != null && touch.distanceToSqr(last) >= end.distanceToSqr(last)) continue;
                end = touch;
                hit = box;
            }
            if (i > CapsulePath.FIRST) Draw.line(Kind.CAPSULE, last, end == null ? at : end, hit == null ? Colors.WHITE : Colors.READY, wide);
            if (hit != null) {
                Draw.visible(Kind.CRITTER, hit, Colors.READY);
                aimed = "criatura";
                return;
            }
            if (end != null) {
                Draw.visible(Kind.SAFARI_PLACE, AABB.ofSize(end, 0.3, 0.3, 0.3), Colors.WHITE);
                aimed = "bloco";
                return;
            }
            last = at;
        }
    }
}
