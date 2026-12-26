package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.Hollows;
import com.exemplo.paivapack.core.HollowsFinds;
import com.exemplo.paivapack.core.HollowsFinds.Crystal;
import com.exemplo.paivapack.core.HollowsFinds.Find;
import com.exemplo.paivapack.core.HollowsPlace;
import com.exemplo.paivapack.core.MapLabels;
import com.exemplo.paivapack.core.HollowsPlace.Quarter;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.HollowsMap;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** /hollows: tudo o que há nas Crystal Hollows, o que já se achou neste lobby e o estado dos cristais. */
public final class HollowsScreen extends InkScreen {
    private static final Quarter[] CORNERS = {Quarter.JUNGLE, Quarter.MITHRIL, Quarter.GOBLIN, Quarter.PRECURSOR};

    public HollowsScreen() { super("PaivaSky", null); }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, "Crystal Hollows", margin, base, Colors.WHITE);
        float from = base + (tall ? 56 : 28) * s;
        float bottom = h - (tall ? 64 : 24) * s;
        float size = Math.min(bottom - (tall ? 60 : 30) * s, w - 2 * margin - 360 * s);
        chart(w - margin - size, bottom - size, size);
        list(margin, from, Math.min(420 * s, w - 2 * margin - size - 30 * s), bottom, tall);
    }

    private void list(float x, float y, float width, float bottom, boolean tall) {
        Type body = Style.BODY.at(s);
        Type small = Style.LABEL.at(s);
        List<String> tab = SkyBlock.tab().lines();
        var me = minecraft.player.position();
        float step = Math.min((tall ? 34 : 24) * s, (bottom - y - 40 * s) / (HollowsPlace.ALL.size() + 1));
        int order = 0;
        for (HollowsPlace p : HollowsPlace.ALL) {
            Find f = HollowsMap.finds().of(p, me.x, me.y, me.z);
            boolean on = f != null && f.equals(HollowsMap.goal());
            boolean over = f != null && spot("place:" + p.name(), x - 16 * s, y - 17 * s, width + 16 * s, step, () -> HollowsMap.go(f));
            float in = arrive(order++);
            if (on) ink.rect(x - 16 * s, y - 13 * s, Math.max(2, 2 * s), 17 * s, 0xFFFFFFFF);
            if (f != null) ink.round(x, y - 9 * s, 8 * s, 8 * s, 4 * s, Colors.argb(in, p.color));
            else ink.ring(x, y - 9 * s, 8 * s, 8 * s, 4 * s, 1, Colors.argb(0.5 * in, p.color));
            ink.text(body, p.title, x + 20 * s, y, Colors.argb(in, f == null ? Colors.DIM : on || over ? Colors.WHITE : 0xBDBDBD));
            String side = f != null ? Math.round(f.far(me.x, me.y, me.z)) + "m" : p.quarter.title;
            ink.text(small, side, x + width - small.width(side), y, Colors.argb(in, f != null ? Colors.WHITE : Colors.DIM));
            Crystal crystal = p.crystal.isEmpty() ? null : HollowsFinds.crystal(tab, p.crystal);
            if (crystal != null) {
                String state = crystal == Crystal.MISSING ? t("falta ", "missing ") + p.crystal : crystal == Crystal.HELD ? t("com você", "you have it") : t("no lugar", "placed");
                ink.text(small, state, x + 32 * s + body.width(p.title), y, Colors.argb(in, crystal == Crystal.MISSING ? Colors.DIM : Colors.READY));
            }
            y += p == HollowsPlace.KHAZAD ? step * (tall ? 1.7F : 1.3F) : step;
        }
        List<Find> known = HollowsMap.goal() != null ? List.of(HollowsMap.goal()) : HollowsMap.finds().all();
        if (known.isEmpty()) {
            if (tall) ink.text(small, t("O que você ou a party achar aparece aqui.", "What you or the party find shows up here."), x, y + 12 * s, Colors.argb(arrive(order), Colors.DIM));
            return;
        }
        String send = t("Mandar na party", "Send to party");
        pill("send", send, x, y, pillWidth(send), 30 * s, false, () -> PartyChat.tell(HollowsFinds.say(known)));
    }

    private void chart(float x, float y, float size) {
        float in = arrive(2);
        Type small = Style.LABEL.at(s);
        ink.ring(x, y, size, size, 18 * s, 1, Colors.argb(0.22 * in, Colors.WHITE));
        ink.rect(x + size / 2, y, 1, size, Colors.argb(0.14 * in, Colors.WHITE));
        ink.rect(x, y + size / 2, size, 1, Colors.argb(0.14 * in, Colors.WHITE));
        float core = size * 0.16F;
        ink.round(x + (size - core) / 2, y + (size - core) / 2, core, core, core / 2, Colors.argb(0.16 * in, Colors.MOON));
        for (int i = 0; i < 4; i++) {
            String name = CORNERS[i].title;
            float tx = i % 2 == 0 ? x + 20 * s : x + size - 20 * s - small.width(name);
            ink.text(small, name, tx, i < 2 ? y + 30 * s : y + size - 20 * s, Colors.argb(0.8 * in, Colors.DIM));
        }
        var player = minecraft.player;
        float ax = x + (float) Hollows.map(player.getX()) * size, ay = y + (float) Hollows.map(player.getZ()) * size;
        Find goal = HollowsMap.goal();
        if (goal != null) ink.line(ax, ay, px(goal, x, size), pz(goal, y, size), 1.5F * s, Colors.argb(0.7 * in, goal.place().color));
        List<Find> all = HollowsMap.finds().all();
        MapLabels labels = new MapLabels(x + 4 * s, y + 4 * s, size - 8 * s, 12 * s);
        for (Find f : all) labels.dot(px(f, x, size), pz(f, y, size), 14 * s);
        for (Find f : all) {
            float cx = px(f, x, size), cy = pz(f, y, size), big = (f.equals(goal) ? 14 : 11) * s;
            ink.round(cx - big / 2, cy - big / 2, big, big, big / 2, Colors.argb(in, f.place().color));
            double[] at = labels.place(cx, cy, small.width(f.place().title), 14 * s);
            ink.text(small, f.place().title, (float) at[0], (float) at[1] + 12 * s, Colors.argb(in, Colors.WHITE));
        }
        if (!SkyBlock.area().equals("Crystal Hollows")) return;
        double turn = Math.toRadians(player.getYRot());
        ink.line(ax, ay, ax - (float) Math.sin(turn) * 13 * s, ay + (float) Math.cos(turn) * 13 * s, 2 * s, Colors.argb(in, Colors.MOON));
        ink.round(ax - 5 * s, ay - 5 * s, 10 * s, 10 * s, 5 * s, Colors.argb(in, Colors.MOON));
    }

    private static float px(Find f, float x, float size) { return x + (float) Hollows.map(f.x()) * size; }

    private static float pz(Find f, float y, float size) { return y + (float) Hollows.map(f.z()) * size; }
}
