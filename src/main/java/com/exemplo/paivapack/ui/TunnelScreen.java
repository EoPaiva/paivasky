package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.MineMap;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.MineRoute;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Tunnels;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** /tuneis: os Glacite Tunnels vistos de cima. Um clique em um minério põe a linha no próximo veio dele. */
public final class TunnelScreen extends InkScreen {
    private final MineMap map = MineRoute.map();
    private final List<int[]> ways;
    private final List<String> ores = map.ores();
    private final float west;
    private final float north;
    private final float span;

    public TunnelScreen() {
        super("PaivaSky", null);
        int[] low = {Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] high = {Integer.MIN_VALUE, Integer.MIN_VALUE};
        List<Integer> all = new java.util.ArrayList<>(map.area(Tunnels.CAMP));
        for (String ore : ores) all.addAll(map.veins(ore));
        for (int node : all) {
            int[] at = map.floor(node);
            for (int i = 0; i < 2; i++) {
                low[i] = Math.min(low[i], at[i * 2]);
                high[i] = Math.max(high[i], at[i * 2]);
            }
        }
        span = Math.max(high[0] - low[0], high[1] - low[1]) + 12;
        west = (low[0] + high[0] - span) / 2;
        north = (low[1] + high[1] - span) / 2;
        ways = map.tunnels().stream().filter(w -> inside(w[0]) && inside(w[1])).toList();
    }

    private boolean inside(int node) {
        int[] at = map.floor(node);
        return at[0] >= west && at[0] <= west + span && at[2] >= north && at[2] <= north + span;
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, "Glacite Tunnels", margin, base, Colors.WHITE);
        float from = base + (tall ? 56 : 28) * s;
        float bottom = h - (tall ? 64 : 24) * s;
        float size = Math.min(bottom - (tall ? 60 : 30) * s, w - 2 * margin - 330 * s);
        chart(w - margin - size, bottom - size, size);
        list(margin, from, Math.min(300 * s, w - 2 * margin - size - 30 * s), bottom, tall);
    }

    private void list(float x, float y, float width, float bottom, boolean tall) {
        Type body = Style.BODY.at(s);
        Type small = Style.LABEL.at(s);
        for (String l : body.wrap(t("Escolha um minério: a linha leva ao próximo veio cheio.", "Pick an ore: the line leads to the next full vein."), width)) {
            ink.text(body, l, x, y, Colors.argb(arrive(0), Colors.DIM));
            y += 22 * s;
        }
        y += (tall ? 22 : 6) * s;
        float step = Math.min((tall ? 34 : 24) * s, (bottom - y) / (ores.size() + 1));
        int order = 1;
        for (String ore : ores) {
            String name = ore.replace(" Gemstone", "");
            boolean on = Tunnels.chosen().equals(ore);
            double price = MenuNotes.named(ore.endsWith("Gemstone") ? "Fine " + ore : ore.equals("Mithril") ? "Mithril" : "Enchanted " + ore);
            String side = map.veins(ore).size() + t(" veios", " veins") + (price > 0 ? "   " + SkyTime.number(price) : "");
            float in = arrive(order++);
            boolean over = spot("ore:" + ore, x - 16 * s, y - 17 * s, width + 16 * s, step, () -> Tunnels.choose(ore));
            if (on) ink.rect(x - 16 * s, y - 13 * s, Math.max(2, 2 * s), 17 * s, 0xFFFFFFFF);
            ink.round(x, y - 9 * s, 8 * s, 8 * s, 4 * s, Colors.argb(in, Tunnels.color(ore)));
            ink.text(body, name, x + 20 * s, y, Colors.argb(in, on || over ? Colors.WHITE : 0xBDBDBD));
            ink.text(small, side, x + width - small.width(side), y, Colors.argb(in, Colors.DIM));
            y += step;
        }
        word("camp", t("Voltar ao acampamento", "Back to the base camp"), x, y + 4 * s, Tunnels.chosen().equals(Tunnels.CAMP), () -> Tunnels.choose(Tunnels.CAMP));
    }

    private void chart(float x, float y, float size) {
        float in = arrive(2);
        // O mais alto é o mais claro: dá para ver o que passa por cima
        for (int[] w : ways) {
            int[] a = map.floor(w[0]), b = map.floor(w[1]);
            double light = Math.clamp((a[1] + b[1] - 200) / 100.0, 0, 1);
            ink.line(px(a[0], x, size), pz(a[2], y, size), px(b[0], x, size), pz(b[2], y, size), 2.2F * s, Colors.argb((0.16 + 0.3 * light) * in, Colors.WHITE));
        }
        String chosen = Tunnels.chosen();
        for (String ore : ores) {
            boolean on = ore.equals(chosen);
            float big = (on ? 13 : 8) * s;
            for (int vein : map.veins(ore)) {
                int[] at = map.floor(vein);
                ink.round(px(at[0], x, size) - big / 2, pz(at[2], y, size) - big / 2, big, big, big / 2, Colors.argb((on ? 1 : chosen.isEmpty() ? 0.8 : 0.3) * in, Tunnels.color(ore)));
            }
        }
        var player = minecraft.player;
        if (player == null || !SkyBlock.area().equals("Dwarven Mines")) return;
        float ax = Math.clamp(px(player.getX(), x, size), x, x + size), ay = Math.clamp(pz(player.getZ(), y, size), y, y + size);
        double turn = Math.toRadians(player.getYRot());
        ink.line(ax, ay, ax - (float) Math.sin(turn) * 13 * s, ay + (float) Math.cos(turn) * 13 * s, 2 * s, Colors.argb(in, Colors.MOON));
        ink.round(ax - 5 * s, ay - 5 * s, 10 * s, 10 * s, 5 * s, Colors.argb(in, Colors.MOON));
    }

    private float px(double at, float x, float size) { return x + (float) ((at - west) / span) * size; }

    private float pz(double at, float y, float size) { return y + (float) ((at - north) / span) * size; }
}
