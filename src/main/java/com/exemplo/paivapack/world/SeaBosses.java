package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.FishingText;
import com.exemplo.paivapack.core.SeaBoss;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** Jawbus, Thunder, Ragnarok e os outros chefes da pesca: vida, invulnerável, tempo de matar e o alcance de quem recebe loot. */
final class SeaBosses {
    private static final double LOOT = 30;
    private static final int MOST = 3;
    private static final double HELPER = 5;
    private static final Map<Integer, SeaBoss> bosses = new HashMap<>();
    private static final Map<Integer, Entity> signs = new HashMap<>();
    private static final Set<Integer> seen = new HashSet<>();
    private static final List<Vec3> helpers = new ArrayList<>();
    private static List<Vec3> lastHelpers = List.of();
    private static boolean arrived;

    private SeaBosses() { }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("chefesmar", "Chefes do mar", "Sea bosses", Stack.Side.TOP, () -> c.seaBosses, SeaBosses::rows, () -> List.of(
                Row.bar("Lord Jawbus", "61M", Colors.DANGER, 0.61), Row.of(t("Sem tomar dano", "Invulnerable"), "1.8s"))));
        SkyBlock.onLeave(() -> {
            bosses.clear();
            signs.clear();
            arrived = false;
        });
        Entities.watch(() -> c.seaBosses || c.lootRange, () -> {
            seen.clear();
            lastHelpers = List.copyOf(helpers);
            helpers.clear();
        }, SeaBosses::read, SeaBosses::ended);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && SkyBlock.active() && c.lootRange && Texts.plain(message).strip().startsWith("LOOT SHARE You received loot for assisting ")) {
                Alerts.quiet(t("Você recebeu loot de ", "You got loot from ") + Texts.plain(message).strip().substring("LOOT SHARE You received loot for assisting ".length()).replaceAll("!$", ""));
            }
        });
        WorldDrawing.add(camera -> {
            if (!c.lootRange) return;
            Vec3 me = Minecraft.getInstance().player.position();
            for (Entity e : signs.values()) {
                if (!Entities.sight(e)) continue; // só o que o jogador já vê
                Vec3 at = e.getPosition(1);
                boolean in = Math.hypot(at.x - me.x, at.z - me.z) <= LOOT;
                Gizmos.circle(new Vec3(at.x, me.y + 0.05, at.z), (float) LOOT, GizmoStyle.stroke(Colors.argb(0.8, in ? Colors.READY : Colors.DANGER), 2.5F));
            }
        });
    }

    private static void read(Entity e) {
        if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
        String name = Texts.plain(e.getCustomName());
        if (name.contains("Jawbus Follower")) helpers.add(e.position());
        FishingText.Life life = FishingText.boss(name);
        if (life == null) return;
        int id = e.getId();
        seen.add(id);
        signs.put(id, e);
        long now = System.currentTimeMillis();
        SeaBoss boss = bosses.computeIfAbsent(id, k -> new SeaBoss(life.name(), now, arrived && e.tickCount < 40));
        int near = (int) lastHelpers.stream().filter(p -> p.distanceTo(e.position()) < HELPER).count();
        boss.read(life.now(), life.max(), near, now);
    }

    private static void ended() {
        arrived = true;
        long now = System.currentTimeMillis();
        bosses.entrySet().removeIf(e -> {
            if (seen.contains(e.getKey())) return false;
            SeaBoss b = e.getValue();
            boolean killed = b.part() < 0.05;
            if (killed && b.timed() && PaivaPack.config().seaBosses) {
                String key = "kill." + b.name;
                long took = b.alive(now);
                long best = Notes.book().get(key);
                boolean record = best == 0 || took < best;
                if (record) Notes.book().set(key, took);
                Alerts.quiet(b.name + " " + SkyTime.clock(took) + (record ? t(", recorde", ", personal best") : ""));
            }
            return true;
        });
        signs.keySet().retainAll(bosses.keySet());
    }

    private static List<Row> rows() {
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        bosses.values().stream().limit(MOST).forEach(b -> {
            long left = b.shielded(now);
            rows.add(Row.bar(b.name, SkyTime.number(b.health()), left == 0 ? Colors.DANGER : Colors.WHITE, b.part()));
            if (left > 0) rows.add(Row.of(t("Sem tomar dano", "Invulnerable"), String.format(java.util.Locale.ROOT, "%.1fs", left / 1000.0)));
            else if (left < 0) rows.add(Row.of(t("Sem tomar dano", "Invulnerable"), t("mate os ajudantes", "kill the followers")));
        });
        return rows;
    }
}
