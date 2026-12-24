package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.DungeonText;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Contorna os mobs com estrela, os minibosses e os morcegos da dungeon, só quando o jogador os vê. */
public final class StarredMobs {
    private static final int STARRED = 0xFFC08A;
    private static final int BAT = 0x8FB8FF;
    private static final Map<String, Integer> MINIBOSSES = Map.of("Lost Adventurer", 0xFEE15C, "Shadow Assassin", 0xA06CFF,
            "Diamond Guy", 0x57C2F7);
    private static final Map<Entity, Integer> marked = new LinkedHashMap<>();

    private StarredMobs() { }

    public static int count() { return marked.size(); }

    public static void register() {
        SkyBlock.onLeave(marked::clear);
        Entities.watch(() -> PaivaPack.config().starredMobs && SkyBlock.inDungeon(), marked::clear, StarredMobs::look);
        WorldDrawing.add(camera -> {
            if (!PaivaPack.config().starredMobs) return;
            marked.forEach((e, color) -> { if (e.isAlive()) Draw.visible(Entities.box(e).inflate(0.05), color); });
        });
    }

    private static void look(Entity e) {
        Integer color = null;
        Entity mob = e;
        if (e instanceof ArmorStand) {
            if (!e.hasCustomName() || !DungeonText.starred(Texts.plain(e.getCustomName()))) return;
            mob = under(e);
            color = STARRED;
        } else if (e instanceof Bat) {
            color = BAT;
        } else if (e instanceof Player && e != Minecraft.getInstance().player) {
            color = MINIBOSSES.get(Texts.plain(e.getName()).strip());
        }
        if (mob != null && color != null && Entities.visible(mob)) marked.put(mob, color);
    }

    /** O nome fica em um suporte de armadura logo acima do mob. */
    static Entity under(Entity stand) {
        Entity best = null;
        for (Entity e : stand.level().getEntities(stand, stand.getBoundingBox().inflate(0.3, 2, 0.3), e -> e instanceof LivingEntity
                && !(e instanceof ArmorStand) && e != Minecraft.getInstance().player)) {
            if (best == null || flat(e, stand) < flat(best, stand)) best = e;
        }
        return best;
    }

    private static double flat(Entity a, Entity b) {
        Vec3 d = a.position().subtract(b.position());
        return d.x * d.x + d.z * d.z;
    }
}
