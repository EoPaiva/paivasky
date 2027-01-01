package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Coords;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SafariList;
import com.exemplo.paivapack.core.Sparkles;
import com.exemplo.paivapack.core.Sparkles.Sight;
import com.exemplo.paivapack.core.Sparkles.Thing;
import com.exemplo.paivapack.core.SafariStyle.Notice;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.DoomReel;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Row;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** As brilhantes à vista no Safari: aviso, painel, marca e, se o jogador quiser, uma linha para o grupo. As regras estão em {@link Sparkles}. */
final class SparkleWatch {
    static final int GOLD = 0xFFD700;
    private static final int MOST = 6;

    private record Near(Entity body, Sight sight, boolean fair) { }

    private static final List<Thing> things = new ArrayList<>();
    private static final Map<Integer, Entity> bodies = new HashMap<>();
    /** Uma vez por espécie em cada partida. */
    private static final Set<String> told = new HashSet<>();
    private static List<Near> near = List.of();
    /** As que ganharam o contorno no último quadro. */
    private static final Set<Entity> lit = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    private SparkleWatch() { }

    static void clear() {
        things.clear();
        bodies.clear();
    }

    /** Outra partida. */
    static void begin() {
        told.clear();
        near = List.of();
    }

    /** @param skin o código da skin que a entidade carrega, ou vazio */
    static void look(Entity e, String label, String skin) {
        boolean body = e instanceof LivingEntity && !(e instanceof ArmorStand) && !(e instanceof Player);
        Thing t = new Thing(e.getId(), e.getX(), e.getY(), e.getZ(), Sparkles.skin(skin), label, body);
        if (e == Minecraft.getInstance().player || !Sparkles.matters(t)) return;
        things.add(t);
        bodies.put(e.getId(), e);
    }

    static void read(Config c) {
        List<Near> now = new ArrayList<>();
        for (Sight s : Sparkles.find(things)) {
            Entity e = bodies.get(s.id());
            now.add(new Near(e, s, s.fair(Entities.sees(box(e).getCenter()))));
        }
        var player = Minecraft.getInstance().player;
        now.sort(Comparator.comparingDouble(n -> n.body.distanceToSqr(player)));
        near = now;
        for (Near n : now) if (shown(c, n) && !DoomReel.holds(n.sight.name()) && told.add(n.sight.name())) tell(c, n);
    }

    /** O que o jogador não vê só aparece com o ESP do Safari, que é da Completa e vem desligado. */
    private static boolean shown(Config c, Near n) { return n.fair || Edition.FULL && c.safariEsp; }

    private static void tell(Config c, Near n) {
        String name = n.sight.name(), biome = SafariList.named(name).biome().label;
        int away = Math.round(n.body.distanceTo(Minecraft.getInstance().player));
        if (c.safariSpark) Alerts.safari(Notice.SPARKLING, Critters.called(c, name) + ", " + biome + ", " + away + " m", GOLD, Map.of("critter", Critters.called(c, name)));
        if (n.fair) SafariParty.sparkle(name, Critters.time());
        if (c.safariSparkTell && n.fair)
            PartyChat.tell(Coords.format((int) Math.floor(n.body.getX()), (int) Math.floor(n.body.getY()), (int) Math.floor(n.body.getZ())) + " | Sparkling " + name);
    }

    private static AABB box(Entity e) {
        return e instanceof Display || e instanceof ArmorStand ? AABB.ofSize(e.position().add(0, 0.4, 0), 0.9, 0.9, 0.9) : Entities.box(e);
    }

    static List<Row> rows() {
        Config c = PaivaPack.config();
        var player = Minecraft.getInstance().player;
        if (player == null || !Forest.safari()) return List.of();
        List<Near> all = near.stream().filter(n -> shown(c, n) && !n.body.isRemoved()).toList();
        List<Row> rows = new ArrayList<>();
        for (Near n : all.subList(0, Math.min(MOST, all.size()))) rows.add(Row.of(Critters.called(c, n.sight.name()), Math.round(n.body.distanceTo(player)) + " m", GOLD));
        if (all.size() > MOST) rows.add(Row.of(t("Mais", "More"), "+" + (all.size() - MOST)));
        return rows;
    }

    static void draw(Config c) {
        lit.clear();
        if (!c.safariSpark || !Forest.safari() || !Hud.visible()) return;
        boolean esp = Edition.FULL && c.safariEsp;
        for (Near n : near) {
            if (n.body.isRemoved()) continue;
            AABB box = box(n.body);
            boolean seen = Entities.sees(box.getCenter());
            if (!seen && !esp) continue;
            lit.add(n.body);
            boolean framed = !Edition.FULL || c.safariStyle.boxed.contains(n.sight.name());
            if (framed && esp) Draw.through(Kind.CRITTER, box, GOLD);
            else if (framed) Draw.visible(Kind.CRITTER, box, GOLD);
            if (c.safariStyle.marker()) Draw.tag(Kind.CRITTER, new Vec3(box.getCenter().x, box.maxY + 0.4, box.getCenter().z), "SPARKLING " + Critters.called(c, n.sight.name()), GOLD, true, 1);
            Critters.cover(c, n.sight.name(), n.body);
        }
    }

    /** Uma brilhante dessa espécie está à vista. */
    static boolean near(String name) { return near.stream().anyMatch(n -> n.sight.name().equals(name) && shown(PaivaPack.config(), n)); }

    static boolean any() { return !lit.isEmpty(); }

    static Integer glow(Entity e) { return lit.contains(e) ? (Integer) GOLD : null; }

    /** Verdadeiro se esta já tem a marca dourada: a comum não vai por cima. */
    static boolean owns(Entity e) { return near.stream().anyMatch(n -> n.body == e); }
}
