package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Mostra os blocos que a Builder's Wand vai colocar. A conta só é refeita quando a mira muda ou a cada meio segundo. */
final class WandPreview {
    private static final int MAX = 241;
    private static final long FRESH = 500;
    private static BlockPos aimed;
    private static Direction side;
    private static long at;
    private static List<AABB> boxes = List.of();

    private WandPreview() { }

    static void register() {
        WorldDrawing.add(camera -> {
            Minecraft mc = Minecraft.getInstance();
            if (!PaivaPack.config().wandPreview || !SkyBlock.active() || mc.player == null || !mc.player.getMainHandItem().is(Items.BLAZE_ROD)) return;
            if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                    || !SkyBlockItem.id(mc.player.getMainHandItem()).equals("BUILDERS_WAND")) return;
            long now = System.currentTimeMillis();
            if (!hit.getBlockPos().equals(aimed) || hit.getDirection() != side || now - at > FRESH) {
                aimed = hit.getBlockPos();
                side = hit.getDirection();
                at = now;
                boxes = find(mc);
            }
            for (AABB b : boxes) Draw.visible(Kind.WAND, b, Colors.READY);
        });
    }

    private static List<AABB> find(Minecraft mc) {
        if (!mc.level.getBlockState(aimed.relative(side)).isAir()) return List.of();
        BlockState state = mc.level.getBlockState(aimed);
        Queue<BlockPos> next = new ArrayDeque<>(List.of(aimed));
        Set<BlockPos> seen = new HashSet<>(next);
        while (!next.isEmpty()) {
            BlockPos from = next.poll();
            for (Direction d : Direction.values()) {
                BlockPos to = from.relative(d);
                if (d.getAxis() == side.getAxis() || seen.contains(to) || mc.level.getBlockState(to) != state
                        || !mc.level.getBlockState(to.relative(side)).isAir()) continue;
                seen.add(to);
                next.add(to);
            }
            if (seen.size() > MAX) return List.of(); // a varinha também não coloca tantos
        }
        List<AABB> all = new ArrayList<>(seen.size());
        for (BlockPos p : seen) all.add(new AABB(p.relative(side)).deflate(0.02));
        return all;
    }
}
