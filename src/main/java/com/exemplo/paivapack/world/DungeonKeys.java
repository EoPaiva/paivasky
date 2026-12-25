package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A chave que caiu na dungeon, com contorno, nome e aviso assim que dá para ver. Atrás de parede ela não é marcada. */
public final class DungeonKeys {
    private static final int BLOOD = 0xFF6B6B;
    private static final double HEAD = 1.7;
    private static final List<Entity> keys = new ArrayList<>();
    private static final Set<Integer> told = new HashSet<>();

    private DungeonKeys() { }

    static void register() {
        SkyBlock.onLeave(() -> {
            keys.clear();
            told.clear();
        });
        Entities.watch(() -> PaivaPack.config().dungeonKeys && SkyBlock.inDungeon(), keys::clear, DungeonKeys::look);
        WorldDrawing.add(camera -> {
            if (!PaivaPack.config().dungeonKeys) return;
            for (Entity e : keys) {
                if (!e.isAlive()) continue;
                AABB box = AABB.ofSize(head(e), 0.8, 0.8, 0.8);
                if (StarredMobs.through()) Draw.through(Kind.KEY, box, color(e));
                else Draw.visible(Kind.KEY, box, color(e));
            }
        });
        Labels.source(() -> {
            if (!PaivaPack.config().dungeonKeys) return;
            for (Entity e : keys) if (e.isAlive()) Draw.name(Kind.KEY, head(e).add(0, 0.8, 0), name(e), color(e), true);
        });
    }

    /** Para o teste: quantas chaves estão marcadas. */
    public static int count() { return keys.size(); }

    private static void look(Entity e) {
        if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
        String name = Texts.plain(e.getCustomName()).strip();
        if (!name.equals("Wither Key") && !name.equals("Blood Key") || !StarredMobs.through() && !Entities.sight(e)) return;
        keys.add(e);
        if (told.add(e.getId())) Alerts.show(name(e) + "!", color(e));
    }

    private static Vec3 head(Entity e) { return e.position().add(0, HEAD, 0); }

    private static boolean blood(Entity e) { return e.hasCustomName() && Texts.plain(e.getCustomName()).contains("Blood"); }

    private static int color(Entity e) { return blood(e) ? BLOOD : Colors.MOON; }

    private static String name(Entity e) { return blood(e) ? t("Chave do sangue", "Blood key") : t("Chave do Wither", "Wither key"); }
}
