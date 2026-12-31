package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.GardenText;
import com.exemplo.paivapack.core.LeafFinder;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.SeasonText;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Estufa, sprays e o Phantomleaf do Garden. */
public final class Greenhouse {
    private static final double GROUND = 74;
    private static final double STILL = 0.001;
    private static final int GREEN = 0x9BE8BF;

    private static final LeafFinder leaf = new LeafFinder();
    private static boolean hiding;
    private static List<double[]> spots = List.of();
    private static Vec3 lastAt = Vec3.ZERO;

    private static final Rate kills = new Rate(300_000);
    private static final Rate coins = new Rate(300_000);
    private static String rare = "";

    private Greenhouse() { }

    static void register(Config c) {
        Hud.add(new Panel("pragas", "Pragas mortas", "Pests killed", Stack.Side.LEFT, () -> c.pestLoot, Greenhouse::pestRows, () -> List.of(
                Row.of(t("Mortas", "Killed"), "41"), Row.of(t("Moedas por hora", "Coins per hour"), "3.2M"))));
        SkyBlock.onLeave(Greenhouse::found);
        SkyBlock.onRead(() -> read(c));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && Farming.inGarden()) chat(c, Texts.plain(message).strip()); });
        Sounds.listen(p -> {
            if (!c.phantomleaf || !hiding || !Farming.inGarden()) return;
            double far = GardenText.leaf(Sounds.name(p), p.getPitch(), p.getVolume());
            Vec3 at = Minecraft.getInstance().player.position();
            // Andando, o som é de um lugar que já ficou para trás: só vale parado entre dois sons
            boolean still = at.distanceTo(lastAt) < STILL;
            lastAt = at;
            if (far < 0 || !still || !leaf.hear(at.x, at.z, far)) return;
            spots = leaf.spots();
            if (leaf.heard() == 1) Alerts.quiet(t("Ande um pouco e pare de novo", "Walk a bit and stop again"));
            else if (spots.size() == 1) Alerts.show(t("Phantomleaf achado", "Phantomleaf found"), GREEN);
        });
        WorldDrawing.add(camera -> {
            if (!c.phantomleaf || !Farming.inGarden()) return;
            for (double[] p : spots) Draw.place(Kind.FARM, BlockPos.containing(p[0], GROUND, p[1]), GREEN, spots.size() == 1 ? "Phantomleaf" : t("talvez aqui", "maybe here"));
        });
    }

    private static void found() {
        leaf.reset();
        hiding = false;
        spots = List.of();
    }

    private static void chat(Config c, String text) {
        if (text.startsWith("Phantomleaf: Poof!")) {
            found();
            hiding = true;
        } else if (text.startsWith("Phantomleaf: You found me!") || text.startsWith("Phantomleaf: That's not me!")) {
            found();
        }
        if (c.pestLoot) loot(text);
        if (!c.sprays) return;
        GardenText.Spray spray = GardenText.sprayed(text);
        if (spray != null) Notes.book().set("spray." + spray.plot(), System.currentTimeMillis() + GardenText.SPRAY_TIME);
        if (GardenText.washed(text)) for (String plot : Notes.book().under("spray.").keySet()) Notes.book().remove("spray." + plot);
    }

    private static void loot(String text) {
        long now = System.currentTimeMillis();
        GardenText.Kill kill = GardenText.killed(text);
        if (kill != null) {
            kills.add(1, now);
            coins.add(MenuNotes.named(kill.item()) * kill.count(), now);
        }
        String drop = kills.idle(now) ? null : GardenText.dropped(text);
        if (drop == null) return;
        var item = SeasonText.amount(drop);
        coins.add(MenuNotes.named(item.getKey()) * item.getValue(), now);
        rare = item.getKey();
    }

    private static List<Row> pestRows() {
        long now = System.currentTimeMillis();
        if (!Farming.inGarden() || kills.idle(now) || kills.total() == 0) return List.of();
        List<Row> rows = new ArrayList<>(List.of(Row.of(t("Mortas", "Killed"), "" + (int) kills.total()), Row.of(t("Moedas", "Coins"), Prices.format(coins.total()))));
        double hour = coins.steady(now);
        if (hour > 0) rows.add(Row.of(t("Moedas por hora", "Coins per hour"), Prices.format(hour)));
        if (!rare.isEmpty()) rows.add(Row.of(t("Último raro", "Last rare"), rare, Colors.MYTHIC));
        return rows;
    }

    private static void read(Config c) {
        long now = System.currentTimeMillis();
        if (c.sprays) for (Map.Entry<String, Long> e : new ArrayList<>(Notes.book().under("spray.").entrySet())) {
            if (now < e.getValue()) continue;
            Notes.book().remove("spray." + e.getKey());
            Alerts.show(t("Spray do lote ", "Spray on plot ") + e.getKey() + t(" acabou", " ran out"), Colors.WHITE);
        }
        long stage = Notes.book().get("greenhouse");
        if (stage > 0 && now > stage) {
            Notes.book().remove("greenhouse");
            if (c.greenhouse) Alerts.show(t("A estufa cresceu", "The greenhouse grew"), GREEN);
        }
    }

    /** As linhas do painel do Garden. */
    static void rows(Config c, List<Row> rows, String crop) {
        long now = System.currentTimeMillis();
        if (c.sprays) {
            Vec3 at = Minecraft.getInstance().player.position();
            String plot = GardenText.plot(at.x, at.z);
            long until = plot == null ? 0 : Notes.book().get("spray." + plot);
            if (until > now) rows.add(Row.of("Spray", SkyTime.clock(until - now), Colors.READY));
            GardenText.Pest pest = crop == null ? null : GardenText.pest(crop);
            if (pest != null) rows.add(Row.of(pest.name(), pest.spray()));
        }
        long stage = Notes.book().get("greenhouse");
        if (c.greenhouse && stage > now) rows.add(Row.of(t("Estufa", "Greenhouse"), SkyTime.clock(stage - now)));
    }

    public static String crop() { return Farming.cropName(); }
}
