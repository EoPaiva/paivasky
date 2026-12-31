package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MineMap;
import com.exemplo.paivapack.core.MiningText;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.VeinTour;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Os Glacite Tunnels: a linha vai ao próximo veio do minério escolhido e, com frio demais, de volta ao acampamento. */
public final class Tunnels {
    public static final String CAMP = "Dwarven Base Camp";
    /** Daqui em diante é melhor voltar: no acampamento o frio some. */
    private static final int COLD = 80;
    private static final int WARM = 20;
    private static final double SEEN = 70;
    private static final Map<String, Integer> COLOURS = Map.ofEntries(Map.entry("Ruby", 0xFF7A85), Map.entry("Amber", 0xFFB35C), Map.entry("Sapphire", 0x7FB2FF), Map.entry("Jade", 0x7EE08A),
            Map.entry("Amethyst", 0xC99BFF), Map.entry("Topaz", 0xFFE066), Map.entry("Jasper", 0xFF8AD0), Map.entry("Opal", 0xF0F0F0), Map.entry("Aquamarine", 0x74DDE8), Map.entry("Citrine", 0xE8A05A),
            Map.entry("Onyx", 0xA0A0A8), Map.entry("Peridot", 0xB4DB55), Map.entry("Umber", 0xE0A060), Map.entry("Tungsten", 0xC4CCD6), Map.entry("Mithril", 0x9FE0E6));

    private static final VeinTour tour = new VeinTour();
    private static String now = "";
    private static int vein = -1;
    private static boolean freezing;

    private Tunnels() { }

    static void register(Config c) {
        Hud.add(new Panel("tuneis", "Glacite Tunnels", "Glacite Tunnels", Stack.Side.LEFT, () -> c.tunnels, Tunnels::rows, () -> List.of(
                Row.of("Umber", "42m", color("Umber")), Row.of(t("Veios prontos", "Veins ready"), "49 / 56"))));
        SkyBlock.onLeave(() -> {
            tour.forget();
            now = "";
            vein = -1;
            freezing = false;
        });
        WorldDrawing.add(camera -> { if (c.tunnels && !now.isEmpty() && here()) draw(); });
    }

    public static int color(String ore) { return COLOURS.getOrDefault(ore.replace(" Gemstone", ""), Colors.WHITE); }

    /** O que o jogador escolheu em /tuneis, ou vazio. */
    public static String chosen() { return PaivaPack.config().tunnelOre; }

    /** Escolhe um minério ou o acampamento; o mesmo de novo para. */
    public static void choose(String ore) {
        PaivaPack.config().tunnelOre = chosen().equals(ore) ? "" : ore;
        PaivaPack.config().save();
        vein = -1;
    }

    private static boolean here() { return SkyBlock.area().equals("Dwarven Mines") && MiningMore.glacite(); }

    /** O destino de agora, antes dos eventos e das comissões; nulo se o jogador não escolheu nada e não está com frio. */
    static MineEventWatch.Goal goal(Vec3 me) {
        Config c = PaivaPack.config();
        now = "";
        if (!c.tunnels || !SkyBlock.area().equals("Dwarven Mines")) return null;
        int cold = MiningText.cold(SkyBlock.board());
        boolean was = freezing;
        freezing = c.tunnelCamp && here() && cold >= (freezing ? WARM : COLD);
        if (freezing && !was) Alerts.show(t("Volte para se aquecer", "Go back and warm up"), t("A linha leva ao acampamento", "The line leads to the camp"), Colors.DANGER, 0.8F);
        if (freezing || chosen().equals(CAMP)) return new MineEventWatch.Goal(t("Acampamento", "Base camp"), MineRoute.map().area(CAMP), CAMP, false);
        return chosen().isEmpty() ? null : next(chosen(), me);
    }

    /** O próximo veio deste minério. */
    static MineEventWatch.Goal next(String ore, Vec3 me) {
        MineMap map = MineRoute.map();
        vein = tour.plan(map, ore, me.x, me.y, me.z, System.currentTimeMillis());
        now = vein < 0 ? "" : ore;
        return vein < 0 ? null : new MineEventWatch.Goal(ore.replace(" Gemstone", ""), List.of(vein), "-", false);
    }

    /** O minério que esta comissão pede e que há nos túneis, ou vazio. */
    static String ore(String commission) {
        if (!PaivaPack.config().tunnels || !here() || !commission.endsWith(" Collector")) return "";
        String ore = commission.substring(0, commission.length() - 10);
        return MineRoute.map().veins(ore).isEmpty() ? "" : ore;
    }

    /** O minério que a linha segue agora, para o teste. */
    public static String now() { return now; }

    public static int vein() { return vein; }

    private static List<Row> rows() {
        if (now.isEmpty() || !here()) return List.of();
        MineMap map = MineRoute.map();
        long time = System.currentTimeMillis();
        List<Integer> all = map.veins(now);
        Vec3 me = Minecraft.getInstance().player.position();
        long wait = tour.mining() ? 0 : tour.left(vein, time);
        List<Row> rows = new ArrayList<>();
        rows.add(Row.of(now.replace(" Gemstone", ""), tour.mining() ? t("aqui", "here") : wait > 0 ? t("em ", "in ") + SkyTime.clock(wait) : Math.round(map.straight(List.of(vein), me.x, me.y, me.z)) + "m", color(now)));
        rows.add(Row.of(t("Veios prontos", "Veins ready"), all.stream().filter(v -> tour.left(v, time) == 0).count() + " / " + all.size()));
        return rows;
    }

    /** Os outros veios por perto: os prontos bem fracos, e os que descansam com o tempo que falta. */
    private static void draw() {
        MineMap map = MineRoute.map();
        Vec3 me = Lead.player();
        long time = System.currentTimeMillis();
        for (int v : map.veins(now)) {
            if (v == vein || map.straight(List.of(v), me.x, me.y, me.z) > SEEN) continue;
            int[] at = map.floor(v);
            BlockPos pos = new BlockPos(at[0], at[1], at[2]);
            long wait = tour.left(v, time);
            if (wait == 0) Draw.faint(Kind.MINE_PLACE, pos, color(now));
            else Draw.place(Kind.MINE_PLACE, pos, Colors.DIM, SkyTime.clock(wait));
        }
    }
}
