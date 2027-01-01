package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Places;
import com.exemplo.paivapack.core.Places.Npc;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** "/ir Kat": uma linha pelo chão até o NPC. Em outra ilha, o botão da viagem; a linha aparece ao chegar. */
final class NpcGuide {
    private static final double ARRIVED = 4;
    private static final Map<String, String> TRIPS = Map.ofEntries(Map.entry("Hub", "hub"), Map.entry("Dwarven Mines", "warp mines"), Map.entry("Crystal Hollows", "warp crystals"),
            Map.entry("Deep Caverns", "warp deep"), Map.entry("Golemforge", "warp gold"), Map.entry("The Park", "warp park"), Map.entry("Galatea", "warp galatea"),
            Map.entry("The Farming Islands", "warp barn"), Map.entry("Spider's Den", "warp spider"), Map.entry("The End", "warp end"), Map.entry("Crimson Isle", "warp nether"),
            Map.entry("Jerry's Workshop", "warp winter"), Map.entry("Dungeon Hub", "warp dungeon_hub"), Map.entry("Garden", "warp garden"));
    private static final Lead lead = new Lead();
    private static Npc target;

    private NpcGuide() { }

    static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"ir", "goto"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> PaivaPack.config().npcGuide && KeyCommands.onHypixel()).executes(c -> stop())
                        .then(ClientCommands.argument("npc", StringArgumentType.greedyString()).suggests((c, all) -> {
                            String typed = all.getRemaining().toLowerCase(Locale.ROOT);
                            Places.npcs().stream().map(Npc::name).distinct().filter(n -> n.toLowerCase(Locale.ROOT).contains(typed)).limit(60).forEach(all::suggest);
                            return all.buildFuture();
                        }).executes(c -> go(StringArgumentType.getString(c, "npc")))));
            }
        });
        SkyBlock.onLeave(lead::stop);
        SkyBlock.onRead(() -> {
            if (target == null || !target.area().equals(SkyBlock.area())) return;
            Minecraft mc = Minecraft.getInstance();
            if (target.at().away(mc.player.getX(), mc.player.getY(), mc.player.getZ()) < ARRIVED) {
                Alerts.quiet(target.name());
                stop();
            } else lead.go(mc, at(), 1);
        });
        WorldDrawing.add(camera -> {
            if (target == null || !target.area().equals(SkyBlock.area())) return;
            Draw.way(Kind.WAY, lead.line(Lead.player()), Colors.MOON, 4);
            Draw.beam(Kind.WAYPOINT, Vec3.atBottomCenterOf(at()), Colors.MOON);
            Labels.add(Kind.WAYPOINT, Vec3.atCenterOf(at()).add(0, 1.8, 0), target.name(), Colors.MOON, true);
        });
    }

    private static BlockPos at() { return new BlockPos(target.at().x(), target.at().y(), target.at().z()); }

    private static int stop() {
        target = null;
        lead.stop();
        return 1;
    }

    private static int go(String name) {
        var me = Minecraft.getInstance().player;
        Npc found = Places.npc(name, SkyBlock.area(), me.getX(), me.getY(), me.getZ());
        if (found == null) {
            Offer.say(t("Não conheço nenhum NPC chamado ", "I know no NPC called ") + name + ".", Colors.DANGER);
            return 0;
        }
        lead.stop();
        target = found;
        if (found.area().equals(SkyBlock.area())) {
            Alerts.quiet(found.name() + t(": siga a linha", ": follow the line"));
            return 1;
        }
        String trip = TRIPS.get(found.area());
        String text = found.name() + t(" fica em ", " is in ") + found.area() + ". ";
        if (trip == null) Offer.say(text + t("A linha aparece quando você chegar.", "The line shows up when you get there."), Colors.WHITE);
        else Offer.line(text, t("[Ir para lá]", "[Go there]"), trip);
        return 1;
    }
}
