package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.M7Dragons;
import com.exemplo.paivapack.core.M7Dragons.Dragon;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Party;
import com.exemplo.paivapack.core.SeventhFloor;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Os dragões do M7: quando nascem, para qual ir, a vida de cada um e como foi a morte. */
final class Dragons {
    private static final int GROUND = 14;
    private static final int HIGH = 19;
    private static final M7Dragons all = new M7Dragons();
    /** Por quantos ticks ele pode sumir do mundo e do placar antes de contar como morto. */
    private static final int GONE = 40;
    private static final Map<Dragon, Long> seen = new EnumMap<>(Dragon.class);
    private static String role = "";
    private static Dragon mine;

    private Dragons() { }

    private static boolean here() { return Dungeon.boss('7') && Dungeon.run.master(); }

    static void register(Config c) {
        Hud.add(new Panel("dragoes", "Dragões", "Dragons", Stack.Side.TOP, () -> c.dragonTimers, Dragons::rows, () -> List.of(
                Row.big("Power", "4.2", Dragon.POWER.color))));
        SkyBlock.onLeave(() -> {
            all.clear();
            seen.clear();
            mine = null;
        });
        SkyBlock.onRead(() -> { if (here()) role = Party.classes(SkyBlock.tab().lines()).getOrDefault(Minecraft.getInstance().getUser().getName(), ""); });
        Particles.listen(p -> {
            if (p.getParticle().getType() == ParticleTypes.FLAME && p.getY() >= GROUND && p.getY() <= HIGH && here()) all.flame(p.getX(), p.getZ(), ServerClock.now());
        });
        Sounds.listen(p -> { if (Sounds.name(p).equals("entity.arrow.hit_player") && here()) all.arrow(role, ServerClock.now()); });
        Entities.watch(Dragons::here, () -> { }, e -> {
            if (e instanceof EnderDragon d) {
                if (all.of(d.getId()) == null && d.isAlive()) all.spawned(d.getId(), d.getX(), d.getZ(), ServerClock.now());
                all.health(d.getId(), d.getHealth() / d.getMaxHealth(), d.getHealth());
            } else if (e instanceof ArmorStand s && s.getItemBySlot(EquipmentSlot.HEAD).is(Items.PACKED_ICE)) {
                all.sprayed(s.getX(), s.getZ(), ServerClock.now());
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null || !here()) return;
            long now = ServerClock.now();
            all.clean(now);
            for (M7Dragons.Alive a : List.copyOf(all.alive().values())) {
                Dragon which = all.of(a.id());
                boolean dying = mc.level.getEntity(a.id()) instanceof EnderDragon d && d.isDeadOrDying();
                // Longe demais ele some do mundo sem morrer: enquanto estiver no placar da direita, continua vivo
                if (!dying && (mc.level.getEntity(a.id()) != null || SkyBlock.board().stream().anyMatch(l -> M7Dragons.listed(l, which)))) seen.put(which, now);
                if (!dying && now - seen.getOrDefault(which, a.since()) < GONE) continue;
                M7Dragons.Report r = all.gone(a.id(), dying ? now : seen.getOrDefault(which, now));
                seen.remove(which);
                if (c.dragonReport) tell(r);
            }
            Dragon next = all.target(c.dragonTarget ? role : "", now);
            if (next != null && next != mine && c.dragonTarget) Alerts.show(t("Vá no ", "Go to ") + next.label(), next.color);
            mine = next;
        });
        WorldDrawing.add(camera -> { if (here()) draw(c, camera); });
        Labels.source(() -> {
            if (!c.dragonHealth || !here()) return;
            all.alive().forEach((d, a) -> {
                if (Minecraft.getInstance().level.getEntity(a.id()) instanceof EnderDragon e && a.health() > 0 && Entities.visible(e)) {
                    Labels.add(Entities.box(e).getCenter(), SkyTime.number(a.health()), a.part() > 0.5 ? d.color : Colors.DANGER, false);
                }
            });
        });
    }

    private static void draw(Config c, Vec3 camera) {
        long now = ServerClock.now();
        for (Dragon d : Dragon.values()) {
            int left = all.left(d, now);
            if (c.dragonTimers && left > 0) Draw.place(Kind.DRAGON_TIME, new BlockPos(d.x, GROUND, d.z), d.color, d.label() + " " + SeventhFloor.seconds(left));
            if (c.dragonAreas && (left > 0 || all.alive().containsKey(d))) Draw.visible(Kind.DRAGON, new AABB(d.box[0], d.box[1], d.box[2], d.box[3], d.box[4], d.box[5]), d.color);
        }
        if (!c.dragonLine || mine == null) return;
        Vec3 aim = camera.add(new Vec3(Minecraft.getInstance().gameRenderer.mainCamera().forwardVector()).scale(0.5));
        Draw.line(Kind.DRAGON_LINE, aim, new Vec3(mine.x + 0.5, GROUND + 3.5, mine.z + 0.5), mine.color, 3);
    }

    private static void tell(M7Dragons.Report r) {
        String text = r.dragon().label() + "  " + SeventhFloor.seconds(r.ticks()) + "s";
        if (r.arrows() > 0) text += "  " + r.arrows() + (r.arrows() == 1 ? t(" flecha sua", " arrow of yours") : t(" flechas suas", " arrows of yours"));
        if (r.spray() >= 0) text += t("  gelo em ", "  sprayed at ") + SeventhFloor.seconds(r.spray()) + "s";
        Offer.say(text, r.dragon().color);
    }

    private static List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        if (!here()) return rows;
        for (Dragon d : Dragon.values()) {
            int left = all.left(d, ServerClock.now());
            if (left > 0) rows.add(Row.big(d.label(), SeventhFloor.seconds(left), d.color));
        }
        return rows;
    }
}
