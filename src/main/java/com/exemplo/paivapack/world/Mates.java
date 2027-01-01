package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Party;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.inventory.MenuHelp;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.paint.Colors;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Os companheiros da dungeon, na cor da classe, mesmo atrás da parede. Só para quem ligou isso. */
final class Mates {
    /** Mais perto que isto o nome só atrapalha. */
    private static final double CLOSE = 8;
    /** No Safari não há classe: todos do grupo na mesma cor. */
    private static final int FRIEND = 0x55FF55;
    /** Quem é do time e a cor da classe dele. */
    private static final Map<String, Integer> team = new HashMap<>();
    private static final Map<Entity, Integer> seen = new LinkedHashMap<>();

    private Mates() { }

    private static boolean on() { return Edition.FULL && (PaivaPack.config().matesThroughWalls && SkyBlock.inDungeon() || safari()); }

    private static boolean safari() { return PaivaPack.config().safariMates && Forest.safari(); }

    static void register() {
        SkyBlock.onLeave(() -> {
            team.clear();
            seen.clear();
        });
        SkyBlock.onRead(() -> {
            if (!on()) return;
            team.clear();
            if (safari()) for (String name : PartyChat.names()) team.put(name, FRIEND);
            else Party.classes(SkyBlock.tab().lines()).forEach((name, role) -> team.put(name, MenuHelp.color(role)));
        });
        Entities.watch(Mates::on, seen::clear, e -> {
            Integer color = e instanceof Player p && p != Minecraft.getInstance().player ? team.get(p.getGameProfile().name()) : null;
            if (color != null) seen.put(e, color);
        });
        WorldDrawing.add(camera -> {
            if (!on() || Draw.style(Kind.MATE).shape == MarkStyle.Shape.BODY) return;
            seen.forEach((e, color) -> { if (e.isAlive()) Draw.through(Kind.MATE, Entities.box(e).inflate(0.05), color); });
        });
        Labels.source(() -> {
            if (!on()) return;
            var me = Minecraft.getInstance().player;
            seen.forEach((e, color) -> {
                if (!e.isAlive() || e.distanceToSqr(me) < CLOSE * CLOSE) return;
                AABB box = Entities.box(e);
                Draw.name(Kind.MATE, box.getCenter().add(0, box.getYsize() / 2 + 0.5, 0), ((Player) e).getGameProfile().name(), color, false);
            });
        });
    }

    /** O brilho em volta do corpo, ou nulo se este não é do time. */
    static Integer glow(Entity e) {
        Integer color = seen.isEmpty() ? null : seen.get(e);
        if (color == null || !on()) return null;
        MarkStyle m = Draw.style(Kind.MATE);
        return m.on && m.shape == MarkStyle.Shape.BODY ? (Integer) m.color(color) : null;
    }
}
