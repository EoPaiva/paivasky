package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Com a espada certa e agachado, mostra em que bloco o Etherwarp vai parar. */
final class Etherwarp {
    /** @param free se cabe alguém em cima do bloco */
    record Aim(BlockPos block, boolean free) { }

    private static final int RANGE = 57;
    private static ItemStack held = ItemStack.EMPTY;
    private static int range;

    private Etherwarp() { }

    static void register() {
        WorldDrawing.add(camera -> {
            Minecraft mc = Minecraft.getInstance();
            if (!PaivaPack.config().etherwarp || !SkyBlock.active()) return;
            Aim aim = aim(mc, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
            if (aim != null) Draw.visible(Kind.AIM, new AABB(aim.block).inflate(0.005), aim.free ? Colors.READY : Colors.DANGER);
        });
    }

    /** O bloco na mira, ou nulo se o jogador não está agachado com o item certo ou não há bloco ao alcance. */
    static Aim aim(Minecraft mc, float delta) {
        if (mc.player == null || !mc.player.isShiftKeyDown()) return null;
        ItemStack now = mc.player.getMainHandItem();
        if (now != held) {
            held = now;
            range = range(now);
        }
        if (range == 0) return null;
        Vec3 eye = mc.player.getEyePosition(delta);
        BlockHitResult hit = mc.level.clip(new ClipContext(eye, eye.add(mc.player.getViewVector(delta).scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = hit.getBlockPos();
        return new Aim(pos, free(mc, pos.above()) && free(mc, pos.above(2)));
    }

    /** O alcance em blocos, ou zero se o item não faz Etherwarp. */
    static int range(ItemStack item) {
        String id = SkyBlockItem.id(item);
        if (id.equals("ETHERWARP_CONDUIT")) return RANGE;
        if (!id.equals("ASPECT_OF_THE_VOID") && !id.equals("ASPECT_OF_THE_END")) return 0;
        var tag = SkyBlockItem.tag(item);
        return tag.getIntOr("ethermerge", 0) == 1 ? RANGE + tag.getIntOr("tuned_transmission", 0) : 0;
    }

    /** Quantos blocos anda o teleporte simples do item, ou zero se ele não tem. */
    static int hop(ItemStack item) {
        String id = SkyBlockItem.id(item);
        return id.equals("ASPECT_OF_THE_VOID") || id.equals("ASPECT_OF_THE_END") ? 8 + SkyBlockItem.tag(item).getIntOr("tuned_transmission", 0) : 0;
    }

    private static boolean free(Minecraft mc, BlockPos pos) { return mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty(); }
}
