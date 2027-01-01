package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Tower;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

/** O feixe do beacon do próprio jogo: a mesma textura, o miolo que gira e o brilho em volta. Só muda que ele pode ser meio transparente. */
final class BeaconPaint {
    /** O brilho em volta, como no jogo: 32 de 255, e um quarto mais largo que o miolo. */
    private static final double GLOW = 32 / 255.0;
    private static final float WIDER = 1.25F;
    /** Em quantos tiques o giro e a textura voltam ao começo juntos. */
    private static final int ROUND = 160;

    private BeaconPaint() { }

    static void register() { LevelRenderEvents.COLLECT_SUBMITS.register(BeaconPaint::draw); }

    private static void draw(LevelRenderContext context) {
        if (Draw.ready().isEmpty()) return;
        PoseStack pose = context.poseStack();
        float time = (float) (System.nanoTime() / 5e7 % ROUND);
        float slide = -(time * 0.2F % 1);
        Vec3 eye = Draw.camera();
        for (Draw.Ready b : Draw.ready()) {
            float half = (float) b.half();
            float tall = (float) (Math.max(0, eye.y - b.foot()[1]) + Tower.TALL);
            pose.pushPose();
            pose.translate(b.foot()[0] - eye.x, b.foot()[1] - eye.y, b.foot()[2] - eye.z);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(time * 2.25F - 45));
            column(context, pose, new float[][] {{0, half}, {half, 0}, {0, -half}, {-half, 0}}, tall, ARGB.color((int) Math.round(255 * b.alpha()), b.rgb()), slide, tall * 0.5F / half);
            pose.popPose();
            float out = half * WIDER;
            column(context, pose, new float[][] {{-out, -out}, {out, -out}, {out, out}, {-out, out}}, tall, ARGB.color((int) Math.round(255 * GLOW * b.alpha()), b.rgb()), slide, tall);
            pose.popPose();
        }
    }

    private static void column(LevelRenderContext context, PoseStack pose, float[][] corners, float tall, int argb, float slide, float repeats) {
        context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.beaconBeam(BeaconRenderer.BEAM_LOCATION, true), (at, out) -> {
            for (int i = 0; i < 4; i++) {
                float[] a = corners[i], b = corners[(i + 1) % 4];
                vertex(at, out, a[0], tall, a[1], argb, 1, slide + repeats);
                vertex(at, out, a[0], 0, a[1], argb, 1, slide);
                vertex(at, out, b[0], 0, b[1], argb, 0, slide);
                vertex(at, out, b[0], tall, b[1], argb, 0, slide + repeats);
            }
        });
    }

    private static void vertex(PoseStack.Pose at, VertexConsumer out, float x, float y, float z, int argb, float u, float v) {
        out.addVertex(at, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(at, 0, 1, 0);
    }
}
