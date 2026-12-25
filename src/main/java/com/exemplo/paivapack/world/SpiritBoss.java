package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Andar 4: o Thorn, o Spirit Bear e o arco que ele deixa. Através da parede só para quem ligou isso. */
final class SpiritBoss {
    private static final Map<Entity, Kind> seen = new LinkedHashMap<>();

    private SpiritBoss() { }

    private static boolean on() { return PaivaPack.config().spiritMarks && Dungeon.boss('4'); }

    static void register() {
        SkyBlock.onLeave(seen::clear);
        Entities.watch(SpiritBoss::on, seen::clear, e -> {
            Kind kind = e instanceof Ghast ? Kind.THORN : e instanceof Player && Texts.plain(e.getName()).startsWith("Spirit Bear") ? Kind.SPIRIT_BEAR
                    : e instanceof ArmorStand s && Texts.plain(s.getItemBySlot(EquipmentSlot.MAINHAND).getHoverName()).equals("Bow") ? Kind.SPIRIT_BOW : null;
            // O suporte do arco é invisível: o que se vê é o arco
            if (kind != null && e.isAlive() && (StarredMobs.through() || (kind == Kind.SPIRIT_BOW ? Entities.sight(e) : Entities.visible(e)))) seen.put(e, kind);
        });
        WorldDrawing.add(camera -> {
            if (!seen.isEmpty() && on()) seen.forEach(SpiritBoss::draw);
        });
    }

    private static void draw(Entity e, Kind kind) {
        if (!e.isAlive() || StarredMobs.through() && Draw.style(kind).shape == MarkStyle.Shape.BODY) return;
        AABB box = Entities.box(e).inflate(kind == Kind.THORN ? 0.35 : 0.1); // o ghast é desenhado maior que a caixa dele
        if (StarredMobs.through()) Draw.through(kind, box, kind.sample);
        else Draw.visible(kind, box, kind.sample);
        if (kind == Kind.SPIRIT_BOW) Draw.name(kind, box.getCenter().add(0, box.getYsize() / 2 + 0.5, 0), t("arco", "bow"), kind.sample, false);
    }

    static Integer glow(Entity e) {
        Kind kind = seen.isEmpty() ? null : seen.get(e);
        if (kind == null || !on() || !StarredMobs.through()) return null;
        MarkStyle m = Draw.style(kind);
        return m.on && m.shape == MarkStyle.Shape.BODY ? (Integer) m.color(kind.sample) : null;
    }
}
