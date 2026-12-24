package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.phys.Vec3;

/** Sadan: cada Terracotta morta vira um vaso e volta dali a 15 segundos, ou 12 no modo Master. O tempo aparece em cima do vaso. */
final class Terracottas {
    private static final long NORMAL = 15_000;
    private static final long MASTER = 12_000;
    private static final long SOON = 3000;
    private static final Map<BlockPos, Long> back = new HashMap<>();

    private Terracottas() { }

    private static boolean on() { return PaivaPack.config().terracottaTimer && Dungeon.boss('6'); }

    static void register() {
        SkyBlock.onLeave(back::clear);
        BlockChanges.listen(Terracottas::on, (pos, state) -> {
            if (state.getBlock() instanceof FlowerPotBlock) {
                back.putIfAbsent(pos, System.currentTimeMillis() + (Dungeon.run.floor().startsWith("M") ? MASTER : NORMAL));
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            String text = Texts.plain(message).strip();
            if (text.startsWith("[BOSS] Sadan: So you made it")) BlockChanges.check();
            if (text.equals("[BOSS] Sadan: ENOUGH!")) back.clear();
        });
        WorldDrawing.add(camera -> {
            if (back.isEmpty()) return;
            long now = System.currentTimeMillis();
            back.values().removeIf(end -> end <= now);
            if (!on()) return;
            back.forEach((pos, end) -> Labels.note(Vec3.atCenterOf(pos), String.format(Locale.ROOT, "%.1f", (end - now) / 1000.0),
                    end - now < SOON ? Colors.DANGER : Colors.WHITE));
        });
    }
}
