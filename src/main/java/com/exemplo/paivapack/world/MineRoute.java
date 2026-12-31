package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Commissions;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MineGuide;
import com.exemplo.paivapack.core.MineMap;
import com.exemplo.paivapack.core.TabInfo;
import com.exemplo.paivapack.core.Walk;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** O caminho a pé até a comissão que vale a pena agora, pelas passagens de verdade das Dwarven Mines e dos túneis de gelo. */
public final class MineRoute {
    private record Mark(BlockPos at, String name) { }

    private static final int EVERY = 10;
    private static final int PIGEON = 100;
    /** Só o começo aparece: a linha inteira cruzaria a montanha. */
    private static final double SIGHT = 80;
    private static MineMap map;
    private static MineGuide guide;
    private static MineGuide.Target target;
    /** O evento que a linha segue, ou nulo se ela é de uma comissão. */
    private static MineEventWatch.Goal event;
    private static BlockPos goal;
    private static List<Vec3> way = List.of();
    private static List<Mark> marks = List.of();
    private static boolean pigeon;
    private static String told = "";

    private MineRoute() { }

    public static MineMap map() {
        if (map == null) {
            map = MineMap.load();
            guide = new MineGuide(map);
        }
        return map;
    }

    private static boolean here() {
        Config c = PaivaPack.config();
        return (c.mineRoute || c.commissionPlaces || c.tunnels || c.mineEvents && c.mineEventRoute || !MineEventWatch.following().isEmpty() || ShaftRoute.portal() != null) && SkyBlock.area().equals("Dwarven Mines");
    }

    /** Para onde a linha vai, ou vazio. Usado pelo teste. */
    public static String to() { return target == null ? "" : target.name(); }

    /** Quantos pontos a linha tem. */
    public static List<Vec3> way() { return way; }

    static void register() {
        SkyBlock.onLeave(MineRoute::clear);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || !here()) {
                if (target != null || !marks.isEmpty()) clear();
                return;
            }
            if (mc.player.tickCount % PIGEON == 0 || map == null) pigeon = mc.player.getInventory().getNonEquipmentItems().stream().anyMatch(i -> SkyBlockItem.id(i).equals("ROYAL_PIGEON"));
            if (mc.player.tickCount % EVERY == 0 || map == null) plan(mc.player.position());
        });
        WorldDrawing.add(camera -> { if (here()) draw(); });
    }

    private static void clear() {
        target = null;
        event = null;
        goal = null;
        way = List.of();
        marks = List.of();
        told = "";
        if (guide != null) guide.forget();
    }

    private static void plan(Vec3 me) {
        map();
        Config c = PaivaPack.config();
        List<TabInfo.Commission> commissions = SkyBlock.tab().commissions();
        // Um evento dura pouco: a linha é dele até você chegar, e depois volta para as comissões
        MineEventWatch.Goal shaft = ShaftRoute.goal(), tour = shaft == null ? Tunnels.goal(me) : null;
        MineEventWatch.Goal wanted = shaft != null ? shaft : tour != null ? tour : MineEventWatch.goal();
        target = wanted == null ? null : guide.visit(wanted.name(), wanted.at(), wanted.garry(), MineEventWatch.inside(wanted), me.x, me.y, me.z);
        event = target == null ? null : wanted;
        if (wanted != null && target == null && shaft == null && tour == null) MineEventWatch.arrived();
        if (target == null && shaft == null && tour == null) {
            target = c.mineRoute ? guide.choose(commissions, !pigeon, me.x, me.y, me.z) : null;
            String ore = target == null || target.hand() ? "" : Tunnels.ore(target.name());
            // Nos túneis, a comissão segue de veio em veio em vez de parar no mais perto
            if (!ore.isEmpty() && Tunnels.next(ore, me) instanceof MineEventWatch.Goal vein) {
                target = guide.visit(vein.name(), vein.at(), false, false, me.x, me.y, me.z);
                event = target == null ? null : vein;
            }
        }
        goal = shaft != null ? ShaftRoute.portal() : target == null ? null : block(target.way().goal());
        way = target == null ? List.of() : near(target.way().points());
        if (shaft != null) {
            // O mapa acaba perto do portal; o último pedaço é direto até ele
            if (target == null) way = List.of(me.add(0, 0.15, 0));
            if (target == null || target.way().length() < SIGHT) {
                way = new ArrayList<>(way);
                way.addAll(ShaftRoute.end());
            }
        }
        if (target == null) told = "";
        else if (!target.warp().isEmpty() && !told.equals(target.name() + target.warp())) {
            told = target.name() + target.warp();
            Alerts.quiet(t("Mais perto por ", "Closer through ") + target.warp());
        }
        List<Mark> all = new ArrayList<>();
        boolean hand = false;
        if (c.commissionPlaces) for (TabInfo.Commission one : commissions) {
            hand |= one.done();
            if (one.done() || target != null && target.name().equals(one.name()) || MineGuide.anywhere(one.name())) continue;
            int at = map.nearest(map.goals(one.name()), me.x, me.y, me.z);
            if (at >= 0) all.add(new Mark(block(at), one.name()));
            else if (Commissions.place(one.name()) != null) all.add(new Mark(block(Commissions.place(one.name())), one.name()));
        }
        if (hand && !pigeon && (target == null || !target.hand())) all.add(new Mark(block(map.nearest(map.emissaries(), me.x, me.y, me.z)), t("entregar comissão", "hand in commission")));
        marks = all;
    }

    private static BlockPos block(int node) { return block(map.floor(node)); }

    private static BlockPos block(int[] at) { return new BlockPos(at[0], at[1], at[2]); }

    private static List<Vec3> near(List<double[]> points) {
        List<double[]> first = new ArrayList<>();
        double length = 0;
        for (int i = 0; i < points.size() && length < SIGHT; i++) {
            double[] p = points.get(i);
            if (i > 0) length += new Vec3(p[0], p[1], p[2]).distanceTo(new Vec3(points.get(i - 1)[0], points.get(i - 1)[1], points.get(i - 1)[2]));
            first.add(p);
        }
        return Walk.soften(first).stream().map(p -> new Vec3(p[0], p[1], p[2])).toList();
    }

    private static void draw() {
        for (Mark m : marks) Draw.place(Kind.MINE_PLACE, m.at, Colors.MOON, m.name);
        if (ShaftRoute.portal() != null && goal != null) {
            Draw.way(Kind.WAY, Lead.ahead(Lead.player(), way), Colors.READY, 5);
            Draw.place(Kind.MINE_PLACE, goal, Colors.READY, ShaftRoute.label());
            return;
        }
        if (target == null || goal == null) return;
        int color = event != null ? Tunnels.now().isEmpty() ? MineEventWatch.GOLD : Tunnels.color(Tunnels.now()) : target.hand() ? Colors.READY : Colors.WHITE;
        Vec3 me = Lead.player();
        Draw.way(Kind.WAY, Lead.ahead(me, way), color, 5);
        String name = event != null && target.name().equals(MineGuide.GARRY) ? t("Garry leva até ", "Garry takes you to ") + event.place() : target.name();
        Draw.place(Kind.MINE_PLACE, goal, color, (target.hand() ? t("entregar: ", "hand in: ") : "") + name);
    }
}
