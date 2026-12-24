package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.inventory.ItemCooldowns;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Com a Gyrokinetic Wand na mão: o círculo que ela vai puxar, e quanto falta para usar de novo. */
final class Gyro {
    static final String PULL = "Gravity Storm";
    static final String[] ABILITIES = {PULL, "Cells Alignment"};
    private static final int RANGE = 25;
    private static final float RADIUS = 10;
    private static ItemStack held = ItemStack.EMPTY;
    private static boolean wand;

    private Gyro() { }

    static void register() {
        WorldDrawing.add(camera -> {
            Minecraft mc = Minecraft.getInstance();
            if (!PaivaPack.config().gyro || mc.player == null) return;
            ItemStack now = mc.player.getMainHandItem();
            if (now != held) {
                held = now;
                wand = SkyBlockItem.id(now).equals("GYROKINETIC_WAND");
            }
            if (!wand) return;
            float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            Vec3 eye = mc.player.getEyePosition(delta);
            BlockHitResult hit = mc.level.clip(new ClipContext(eye, eye.add(mc.player.getViewVector(delta).scale(RANGE)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != HitResult.Type.BLOCK) return;
            double left = ItemCooldowns.left(PULL);
            int color = left > 0 ? Colors.DANGER : Colors.READY;
            Vec3 at = Vec3.atBottomCenterOf(hit.getBlockPos()).add(0, 1.05, 0);
            Gizmos.circle(at, RADIUS, GizmoStyle.strokeAndFill(Colors.argb(0.95, color), 3, Colors.argb(0.10, color)));
            if (left > 0) Labels.note(at.add(0, 0.6, 0), (int) Math.ceil(left) + "s", color);
        });
    }
}
