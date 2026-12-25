package com.exemplo.paivapack.performance;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Edition;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Quem está todo atrás de blocos cheios não precisa ser desenhado. A resposta vale por alguns ticks, para a conta não pesar mais que o desenho. */
final class Walls {
    /** Perto assim, a conta não compensa. */
    private static final double NEAR = 6;
    private static final int SEEN = 10;
    /** Quem está escondido é conferido mais vezes, para aparecer na hora em que sai de trás da parede. */
    private static final int HIDDEN = 2;
    private static final int KEPT = 4000;
    /** A folga em volta do corpo: aparece um pouco antes de dar para ver. */
    private static final double MARGIN = 0.4;
    /** Para cada entidade, o tick em que a resposta vence, com o sinal dizendo se ela está escondida (negativo). */
    private static final Int2IntOpenHashMap until = new Int2IntOpenHashMap();
    private static Level level;
    private static int now;

    private Walls() { }

    static void tick(Minecraft mc) {
        now++;
        if (until.size() > KEPT) until.clear();
        enter(mc.level);
    }

    /** Ao entrar em um mundo, o jogo pode desenhar antes do primeiro tick: quem desenha também confere. */
    private static void enter(Level current) {
        if (level == current) return;
        level = current;
        until.clear();
    }

    static boolean hide(Entity e, double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        enter(mc.level);
        if (e == mc.getCameraEntity() || e.isVehicle() || e.distanceToSqr(x, y, z) < NEAR * NEAR) return false;
        // A câmera pode estar dentro da parede, e dali se vê tudo
        if (Edition.FULL && PaivaPack.config().freeCamera && mc.gameRenderer.mainCamera().isDetached()) return false;
        // Nomes e contornos do próprio jogo aparecem através das paredes
        if (e.isCustomNameVisible() || mc.shouldEntityAppearGlowing(e)) return false;
        int known = until.get(e.getId());
        if (known != 0 && Math.abs(known) > now) return known < 0;
        boolean hidden = hidden(e, new Vec3(x, y, z));
        // O código da entidade espalha as contas: elas não caem todas no mesmo tick
        until.put(e.getId(), hidden ? -(now + HIDDEN) : now + SEEN + (e.getId() & 3));
        return hidden;
    }

    private static boolean hidden(Entity e, Vec3 eye) {
        AABB box = e.getBoundingBox().inflate(MARGIN, MARGIN, MARGIN);
        if (box.contains(eye) || !blocked(eye, box.getCenter())) return false;
        for (int i = 0; i < 8; i++) {
            Vec3 corner = new Vec3((i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY : box.maxY, (i & 4) == 0 ? box.minZ : box.maxZ);
            if (!blocked(eye, corner)) return false;
        }
        return true;
    }

    private static boolean blocked(Vec3 from, Vec3 to) {
        BlockPos end = BlockPos.containing(to);
        return BlockGetter.traverseBlocks(from, to, level, (l, pos) -> {
            // O canto pode cair dentro da parede ou do chão em que a entidade encosta: esse bloco não esconde ninguém
            return !pos.equals(end) && l.getBlockState(pos).isSolidRender() ? Boolean.TRUE : null;
        }, l -> Boolean.FALSE);
    }
}
