package com.exemplo.paivapack.world;

import net.minecraft.world.entity.Entity;

/** Quem brilha em volta do corpo, do jeito que o próprio Minecraft faz. Quem brilha é desenhado mesmo atrás de blocos. */
public final class Glow {
    private Glow() { }

    /** @return a cor, ou nulo se este não brilha */
    public static Integer of(Entity e) {
        Integer mob = SkeletonMasters.glow(e);
        if (mob == null) mob = StarredMobs.glow(e);
        if (mob == null) mob = Livid.glow(e);
        if (mob == null) mob = SpiritBoss.glow(e);
        if (mob == null) mob = Critters.glow(e);
        return mob != null ? mob : Mates.glow(e);
    }
}
