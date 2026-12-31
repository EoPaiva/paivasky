package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.Grind;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MarkStyle.Shape;
import com.exemplo.paivapack.hud.Labels;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** M7 Grind Mode: marca os Skeleton Masters da sala do jogador, com ou sem estrela. Nunca cria rota e nunca olha outra sala. */
public final class SkeletonMasters {
    /** De cada um, a vida escrita no nome. */
    private static final Map<Entity, String> marked = new LinkedHashMap<>();
    private static final Map<Entity, String> found = new LinkedHashMap<>();

    private SkeletonMasters() { }

    private static boolean on() {
        Config c = PaivaPack.config();
        return Edition.FULL && c.grindMode && SkyBlock.inDungeon() && !Dungeon.run.inBoss() && Grind.floor(Dungeon.run.floor(), c.grindOnlyM7);
    }

    static void register() {
        SkyBlock.onLeave(marked::clear);
        Entities.watch(SkeletonMasters::on, () -> {
            found.clear();
            if (!on()) marked.clear();
        }, SkeletonMasters::look, () -> {
            marked.clear();
            marked.putAll(found);
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((e, level) -> marked.remove(e));
        // Morreu, ou o jogador saiu da sala: some neste tick, sem esperar a próxima passada
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!marked.isEmpty()) for (Entity e : List.copyOf(marked.keySet())) if (mc.player == null || !StarredMobs.alive(e) || !DungeonMap.withMe(e.getX(), e.getZ())) marked.remove(e);
        });
        WorldDrawing.add(camera -> {
            if (marked.isEmpty() || !on()) return;
            MarkStyle m = Draw.style(Kind.SKELETON_MASTER);
            if (m.on) marked.forEach((e, life) -> { if (near(e)) draw(m, e, life); });
        });
    }

    private static void look(Entity e) {
        if (!(e instanceof ArmorStand)) return;
        String name = Entities.name(e);
        if (!Grind.is(name)) return;
        Entity mob = StarredMobs.owner(e, name);
        if (mob == null) return;
        if (DungeonText.dead(name)) StarredMobs.fell(mob);
        else if (DungeonMap.withMe(mob.getX(), mob.getZ())) found.put(mob, Grind.health(name));
    }

    private static boolean near(Entity e) {
        Entity player = Minecraft.getInstance().player;
        double most = PaivaPack.config().grindRange;
        return player != null && player.distanceToSqr(e) <= most * most;
    }

    private static void draw(MarkStyle m, Entity e, String life) {
        AABB box = Entities.box(e);
        if (m.shape != Shape.BODY) Draw.through(Kind.SKELETON_MASTER, box.inflate(0.05), Kind.SKELETON_MASTER.sample);
        String text = Grind.label(m.name, PaivaPack.config().grindHealth, life);
        if (!text.isEmpty() || m.distance) Labels.add(new Vec3(box.getCenter().x, box.maxY + 0.7, box.getCenter().z), text, m.color(Kind.SKELETON_MASTER.sample), false, (float) m.letters, m.distance);
    }

    /** Já tem a marca deste modo: a de mob com estrela não vai por cima. */
    static boolean marks(Entity e) { return !marked.isEmpty() && marked.containsKey(e) && Draw.style(Kind.SKELETON_MASTER).on && near(e); }

    static Integer glow(Entity e) {
        if (!marks(e) || !on() || !StarredMobs.alive(e)) return null;
        MarkStyle m = Draw.style(Kind.SKELETON_MASTER);
        return m.shape == Shape.BODY ? (Integer) m.color(Kind.SKELETON_MASTER.sample) : null;
    }

    /** Para os testes. */
    public static int count() { return marked.size(); }
}
