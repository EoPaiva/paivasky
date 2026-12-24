package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DeployText;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** Quanto ainda dura o orbe, a lanterna, o totem ou o sinalizador que está valendo para o jogador. */
final class Deployables {
    private static final long FLARE = 180_000;
    private static final int FLARE_RANGE = 40;
    private static final int TOTEM_RANGE = 16;
    private static final int LAST = 5;

    private static final Map<String, Integer> near = new TreeMap<>();
    private static String flare;
    private static Vec3 flareAt;
    private static long flareUntil;
    private static String told = "";

    private Deployables() { }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("efeitos", "Efeitos no chão", "Deployables", Stack.Side.LEFT, () -> c.deployables, Deployables::rows, () -> List.of(
                Row.of("Overflux", "0:24"), Row.of("Totem of Corruption", "1:30"))));
        SkyBlock.onLeave(() -> {
            near.clear();
            flare = null;
            told = "";
        });
        Entities.watch(() -> c.deployables, near::clear, e -> {
            if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
            String name = Texts.plain(e.getCustomName());
            double away = e.distanceTo(Minecraft.getInstance().player);
            DeployText.Thing thing = DeployText.read(name);
            if (thing != null && away < thing.range()) near.merge(thing.name(), thing.seconds(), Math::max);
            int totem = DeployText.totem(name);
            if (totem >= 0 && away < TOTEM_RANGE) near.merge("Totem of Corruption", totem, Math::max);
        }, Deployables::warn);
        UseItemCallback.EVENT.register((player, level, hand) -> {
            String name = c.deployables && player == Minecraft.getInstance().player && SkyBlock.active()
                    ? DeployText.flare(SkyBlockItem.id(player.getItemInHand(hand))) : null;
            if (name != null) {
                flare = name;
                flareAt = player.position();
                flareUntil = System.currentTimeMillis() + FLARE;
            }
            return InteractionResult.PASS;
        });
    }

    private static void warn() {
        long left = flareUntil - System.currentTimeMillis();
        if (left < 0) flare = null;
        if (flare != null && flareAt.closerThan(Minecraft.getInstance().player.position(), FLARE_RANGE)) near.put(flare, (int) (left / 1000));
        String ending = near.entrySet().stream().filter(e -> e.getValue() <= LAST).map(Map.Entry::getKey).findFirst().orElse("");
        if (!ending.isEmpty() && !ending.equals(told)) Alerts.quiet(ending + t(" acabando", " running out"));
        told = ending;
    }

    private static List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        near.forEach((name, seconds) -> rows.add(Row.of(name, SkyTime.clock(seconds * 1000L), seconds <= LAST ? Colors.DANGER : Colors.WHITE)));
        return rows;
    }
}
