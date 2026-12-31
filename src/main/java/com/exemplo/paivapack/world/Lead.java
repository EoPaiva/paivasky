package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Walk;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** O caminho a pé do jogador até um lugar, em volta das paredes. Só é refeito quando ele sai da linha ou o lugar muda. */
final class Lead {
    private static final int LOOK = 5000;
    private static final int AGAIN = 10;
    /** Sem caminho, procurar de novo custa caro: espera mais. */
    private static final int LOST = 40;
    private static final double OFF = 2.5;
    private BlockPos to;
    private List<Vec3> way;
    private int at;

    /** Uma vez a cada poucos ticks. @param reach a que distância já é chegar */
    void go(Minecraft mc, BlockPos target, int reach) {
        int now = mc.player.tickCount;
        boolean same = to != null && to.distManhattan(target) <= 1;
        if (same && Math.abs(now - at) < (way == null ? LOST : AGAIN)) return;
        if (same && way != null && off(way, mc.player.position()) < OFF) return;
        to = target;
        at = now;
        List<Walk.Goal> goals = new ArrayList<>();
        for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) for (int dy = -2; dy <= 2; dy++) {
            goals.add(new Walk.Goal(target.getX() + dx, target.getY() + dy, target.getZ() + dz, Math.abs(dx) + Math.abs(dy) + Math.abs(dz)));
        }
        Walk.Blocks blocks = blocks(mc);
        List<int[]> path = Walk.to(blocks, feet(mc, blocks), goals, LOOK);
        if (path == null) {
            way = null;
            return;
        }
        way = Walk.soften(Walk.line(Walk.corners(blocks, path))).stream().map(p -> new Vec3(p[0], p[1], p[2])).toList();
    }

    /** A que distância o jogador está da linha. */
    static double off(List<Vec3> way, Vec3 at) { return Walk.closest(way.stream().map(p -> new double[] {p.x, p.y, p.z}).toList(), at.x, at.y, at.z)[4]; }

    void stop() {
        to = null;
        way = null;
    }

    /** Do jogador até lá, agora. Sem caminho a pé, uma reta. */
    List<Vec3> line(Vec3 player) {
        if (to == null) return List.of(player);
        return way == null ? List.of(player, Vec3.atBottomCenterOf(to).add(0, 0.15, 0)) : ahead(player, way);
    }

    /** O que falta de um caminho, a partir do jogador. */
    static List<Vec3> ahead(Vec3 player, List<Vec3> way) {
        List<Vec3> all = new ArrayList<>(List.of(player));
        if (way.isEmpty()) return all;
        double[] near = Walk.closest(way.stream().map(p -> new double[] {p.x, p.y, p.z}).toList(), player.x, player.y, player.z);
        all.add(new Vec3(near[1], near[2], near[3])); // volta à linha antes de seguir por ela: cortar caminho cruzaria a parede
        all.addAll(way.subList(Math.min((int) near[0] + 1, way.size()), way.size()));
        return all;
    }

    /** O que segura ou barra o jogador, lido uma vez por conta. */
    static Walk.Blocks blocks(Minecraft mc) {
        Map<Long, Boolean> known = new HashMap<>();
        BlockPos.MutableBlockPos look = new BlockPos.MutableBlockPos();
        return (x, y, z) -> known.computeIfAbsent(BlockPos.asLong(x, y, z), k -> {
            var shape = mc.level.getBlockState(look.set(x, y, z)).getCollisionShape(mc.level, look);
            return !shape.isEmpty() && shape.max(Direction.Axis.Y) > 0.3; // um tapete não segura ninguém
        });
    }

    /** O chão embaixo do jogador, mesmo no meio de um pulo. */
    static int[] feet(Minecraft mc, Walk.Blocks blocks) {
        BlockPos from = mc.player.blockPosition();
        if (blocks.solid(from.getX(), from.getY(), from.getZ())) from = from.above();
        for (int i = 0; i < 12 && !blocks.solid(from.getX(), from.getY() - 1, from.getZ()); i++) from = from.below();
        return new int[] {from.getX(), from.getY(), from.getZ()};
    }

    /** Os pés do jogador neste quadro. */
    static Vec3 player() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)).add(0, 0.15, 0);
    }
}
