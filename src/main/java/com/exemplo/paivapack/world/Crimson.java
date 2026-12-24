package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** Quando cada miniboss da Crimson Isle volta e quando o Ashfang chama os blazes. */
final class Crimson {
    private static final long BACK = 120_000;
    private static final long CALL = 46_100;
    /** Depois da hora, a linha ainda fica um pouco. */
    private static final long LINGER = 30_000;

    private static final Map<String, Long> back = new LinkedHashMap<>();
    private static long blazesSeen;
    private static long called;

    private Crimson() { }

    static boolean here() { return SkyBlock.active() && SkyBlock.area().equals("Crimson Isle"); }

    static void register() {
        Hud.add(new Panel("crimson", "Minibosses", "Minibosses", Stack.Side.LEFT, () -> PaivaPack.config().crimson, Crimson::rows, () -> List.of(
                Row.of("Bladesoul", "1:12"), Row.of("Mage Outlaw", t("agora", "now"), Colors.READY))));
        SkyBlock.onLeave(() -> {
            back.clear();
            called = blazesSeen = 0;
        });
        SkyBlock.onRead(() -> back.values().removeIf(at -> System.currentTimeMillis() - at > LINGER));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !here()) return;
            String text = Texts.plain(message);
            String down = CombatText.down(text);
            if (down != null) back.put(down, System.currentTimeMillis() + BACK);
            String rising = CombatText.rising(text);
            if (rising == null) return;
            back.remove(rising);
            if (PaivaPack.config().crimson) Alerts.show(rising + t(" nascendo", " spawning"), Colors.WHITE);
        });
        Entities.watch(() -> PaivaPack.config().crimson && here(), () -> { }, Crimson::look);
    }

    private static void look(Entity e) {
        if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
        String name = Texts.plain(e.getCustomName());
        if (!name.contains("Ashfang ") || !name.contains("Follower") && !name.contains("Underling") && !name.contains("Acolyte")) return;
        long now = System.currentTimeMillis();
        // Os três grupos nascem juntos; quem já estava lá não conta
        if (now - blazesSeen > 10_000 || e.tickCount < 10 && now - called > 10_000) called = now;
        blazesSeen = now;
    }

    private static List<Row> rows() {
        if (!here()) return List.of();
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        if (called > 0 && now - blazesSeen < CALL) {
            long left = called + CALL - now;
            rows.add(Row.big(t("blazes do Ashfang", "Ashfang's blazes"), left <= 0 ? t("agora", "now") : SlayerHelp.seconds(left), left < 5000 ? Colors.DANGER : Colors.WHITE));
        }
        back.forEach((name, at) -> rows.add(at <= now ? Row.of(name, t("agora", "now"), Colors.READY) : Row.of(name, SkyTime.clock(at - now))));
        return rows;
    }
}
