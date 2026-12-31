package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MineEventPages;
import com.exemplo.paivapack.core.MineEvents;
import com.exemplo.paivapack.core.MineEvents.Event;
import com.exemplo.paivapack.core.MineEvents.Kind;
import com.exemplo.paivapack.core.MineMap;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.mixin.BossBarAccessor;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Os eventos das minas no jogo: o painel, os avisos, para onde a linha vai e o que contornar. */
public final class MineEventWatch {
    /** Um destino da linha. @param garry se o Garry leva até lá */
    record Goal(String name, List<Integer> at, String place, boolean garry) { }

    public static final int GOLD = 0xFFD58A;
    private static final int EVERY = 10;
    private static final String DON = "Don Expresso";
    private static final String CULT = "Star Cult";
    /** Perto disto da marca, ela só atrapalha. */
    private static final double CLOSE = 14;
    private static final long HURRY = 45_000;
    private static final MineEvents events = new MineEvents(name -> MineRoute.map().place(name));
    private static final List<AABB> seen = new ArrayList<>();
    private static AABB box;
    private static AABB ghast;
    private static MineEvents.Progress progress = new MineEvents.Progress(-1, -1, false);
    private static int held;
    /** O que o jogador escolheu no guia. Continua valendo depois de um /warp. */
    private static String follow = "";
    private static boolean told;

    private MineEventWatch() { }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("eventominas", "Evento das minas", "Mines event", Stack.Side.LEFT, () -> c.mineEvents, MineEventWatch::rows, () -> List.of(
                Row.bar("Raffle", "2:10", GOLD, 0.7), Row.of(t("Onde", "Where"), "Royal Palace"), Row.of(t("Entregues", "Handed in"), "12/10", Colors.READY),
                Row.text(t("Prêmio garantido, junte mais", "Reward secured, get more"), Colors.DIM))));
        SkyBlock.onLeave(() -> {
            events.clear();
            forget();
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && c.mineEvents && here()) hear(Texts.plain(message), System.currentTimeMillis());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player != null && mc.player.tickCount % EVERY == 0 && c.mineEvents && here()) read(mc, System.currentTimeMillis());
        });
        Entities.watch(() -> c.mineEvents && c.mineEventItems && inMines() && (events.get(Kind.RAFFLE) != null || events.get(Kind.GHAST) != null), () -> {
            seen.clear();
            box = ghast = null;
        }, MineEventWatch::look);
        WorldDrawing.add(MineEventWatch::draw);
    }

    public static boolean inMines() { return SkyBlock.active() && SkyBlock.area().equals("Dwarven Mines"); }

    private static boolean here() { return inMines() || SkyBlock.active() && SkyBlock.area().equals("Crystal Hollows"); }

    private static void forget() {
        seen.clear();
        box = ghast = null;
        held = 0;
        told = false;
        progress = new MineEvents.Progress(-1, -1, false);
    }

    // ---- para a tela do guia

    /** O evento deste tipo, se está acontecendo agora aqui. */
    public static Event live(Kind kind) { return kind == null ? null : events.get(kind); }

    public static String following() { return follow; }

    /** Traça a linha até uma área ou um personagem das minas. De novo no mesmo, desliga. */
    public static void follow(String place) {
        follow = place.equals(follow) ? "" : place;
        if (!follow.isEmpty() && !inMines() && KeyCommands.onHypixel()) KeyCommands.send("warp mines");
    }

    static void arrived() {
        if (follow.isEmpty()) return;
        Alerts.quiet(t("Você chegou: ", "You are there: ") + name(follow));
        follow = "";
    }

    private static String name(String place) { return place.equals(CULT) ? t("Culto da Fallen Star", "Fallen Star Cult") : place; }

    // ---- leitura

    private static void hear(String text, long now) {
        Kind soon = MineEvents.soon(text);
        if (soon != null) Alerts.show(soon.title, t("Começa em 20 segundos", "Starts in 20 seconds"), GOLD, 1);
        Kind over = events.hear(text, now);
        if (over != null) {
            Alerts.quiet(over.title + t(" acabou", " ended"));
            forget();
        }
        if (text.contains("Don Expresso is leaving in") && held > 0) hurry();
    }

    private static void hurry() {
        if (told) return;
        told = true;
        Alerts.show(t("Entregue ao Don Expresso", "Hand it to Don Expresso"), held + " Tasty Mithril" + t(" com você", " on you"), GOLD, 1.3F);
        Offer.line(t("Você tem ", "You have ") + held + " Tasty Mithril. ", t("[Ir até o Don Expresso]", "[Go to Don Expresso]"), "tptodonexpresso");
    }

    private static void read(Minecraft mc, long now) {
        for (var bar : ((BossBarAccessor) mc.gui.hud.getBossOverlay()).paivapack$events().values()) events.bar(Texts.plain(bar.getName()), now);
        for (Event e : events.fresh(now)) {
            String detail = e.place().isEmpty() ? MineEventPages.now(e, 0, -1, false) : e.place();
            Alerts.show(e.kind().title + (now - e.from() < 8000 && e.part(now) > 0.9 ? t(" começou", " started") : t(" acontecendo", " is on")), detail, GOLD, 1);
        }
        Event main = events.main();
        progress = main == null ? new MineEvents.Progress(-1, -1, false) : MineEvents.progress(SkyBlock.board());
        held = main == null ? 0 : main.kind() == Kind.RAFFLE ? count(mc, "MINING_RAFFLE_TICKET") : main.kind() == Kind.GOURMAND ? count(mc, "MITHRIL_GOURMAND") : 0;
        if (main == null || main.kind() != Kind.GOURMAND) told = false;
        else if (deliver(main, now)) hurry();
    }

    private static int count(Minecraft mc, String id) {
        int all = 0;
        for (ItemStack item : mc.player.getInventory().getNonEquipmentItems()) if (SkyBlockItem.id(item).equals(id)) all += item.getCount();
        return all;
    }

    private static boolean deliver(Event e, long now) {
        if (e.kind() == Kind.RAFFLE) return held > 0 && e.left(now) < HURRY;
        MineMap map = MineRoute.map();
        Vec3 me = Minecraft.getInstance().player.position();
        // Em linha reta; o caminho de verdade dá voltas
        return MineEvents.deliver(e, held, map.straight(map.person(DON), me.x, me.y, me.z) * 1.6, now);
    }

    private static void look(Entity e) {
        if (e instanceof ItemEntity item) {
            if (SkyBlockItem.id(item.getItem()).equals("MINING_RAFFLE_TICKET") && Entities.visible(e)) seen.add(e.getBoundingBox().inflate(0.1));
        } else if (e instanceof Ghast && events.get(Kind.GHAST) != null) {
            if (!Entities.visible(e)) return;
            ghast = e.getBoundingBox();
            events.seen(Kind.GHAST, System.currentTimeMillis());
        } else if (e.hasCustomName() && events.get(Kind.RAFFLE) != null && Texts.plain(e.getCustomName()).toLowerCase().contains("raffle box") && Entities.sight(e)) {
            box = AABB.ofSize(e.position().add(0, 0.8, 0), 1.6, 1.6, 1.6);
        }
    }

    // ---- painel

    private static List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        if (!here()) return rows;
        long now = System.currentTimeMillis();
        for (Event e : events.now(now)) {
            Kind k = e.kind();
            rows.add(Row.bar(k.title, k == Kind.GHAST ? t("agora", "now") : SkyTime.clock(e.left(now)), GOLD, e.part(now)));
            if (!e.place().isEmpty()) rows.add(Row.of(t("Onde", "Where"), e.place()));
            if (k.need > 0) {
                int mine = progress.mine();
                String counted = k == Kind.RAID ? t("Seus goblins", "Your goblins") : t("Entregues", "Handed in");
                if (mine >= 0) rows.add(Row.of(counted, mine + "/" + k.need, mine >= k.need ? Colors.READY : Colors.WHITE));
                if (held > 0) rows.add(Row.of(t("Com você", "On you"), "" + held, held + Math.max(0, mine) >= k.need ? Colors.READY : Colors.WHITE));
                if (progress.full()) rows.add(Row.of(t("Meta de todos", "Everyone's goal"), t("batida", "reached"), Colors.READY));
                else if (progress.left() >= 0) rows.add(Row.of(t("Falta para todos", "Left for everyone"), "" + progress.left()));
            }
            rows.add(Row.text(MineEventPages.now(e, held, progress.mine(), k.need > 0 && deliver(e, now)), Colors.DIM));
        }
        if (!inMines()) return rows;
        SkyTime.Weather weather = SkyTime.weather(now);
        if (weather.on()) rows.add(Row.of(weather.mist() ? "Mist" : "Breeze", SkyTime.clock(weather.left()), weather.mist() ? Colors.MOON : Colors.WHITE));
        long cult = SkyTime.cultLeft(now);
        if (cult > 0) rows.add(Row.of(name(CULT), SkyTime.clock(cult), Colors.MOON));
        return rows;
    }

    // ---- no mundo

    /** Para onde a linha deve ir, ou nulo se ela é das comissões. */
    static Goal goal() {
        Config c = PaivaPack.config();
        if (!inMines()) return null;
        MineMap map = MineRoute.map();
        if (!follow.isEmpty()) {
            List<Integer> who = map.person(follow);
            return new Goal(name(follow), who.isEmpty() ? map.area(follow) : who, follow, false);
        }
        if (!c.mineEvents || !c.mineEventRoute) return null;
        long now = System.currentTimeMillis();
        Event ghastly = events.get(Kind.GHAST);
        if (ghastly != null) return to(map, ghastly, false);
        Event main = events.main();
        if (main != null && main.kind() == Kind.GOURMAND && deliver(main, now)) return new Goal(DON, map.person(DON), DON, false);
        if (main != null && !main.place().isEmpty()) return to(map, main, true);
        Event star = events.get(Kind.STAR);
        boolean asked = SkyBlock.tab().commissions().stream().anyMatch(one -> one.name().equals("Star Sentry Puncher") && !one.done());
        return star != null && asked ? to(map, star, false) : null;
    }

    private static Goal to(MineMap map, Event e, boolean garry) { return new Goal(e.kind().title + ": " + e.place(), map.area(e.place()), e.place(), garry); }

    /** O jogo diz no placar em que área o jogador está. */
    static boolean inside(Goal goal) { return MineRoute.map().place(SmallText.place(SkyBlock.board())).equals(goal.place); }

    private static void draw(Vec3 camera) {
        Config c = PaivaPack.config();
        if (!c.mineEvents || !inMines()) return;
        if (c.mineEventItems) {
            if (events.get(Kind.RAFFLE) != null) {
                for (AABB one : seen) Draw.visible(MarkStyle.Kind.MINE_PLACE, one, GOLD);
                if (box != null) Draw.visible(MarkStyle.Kind.MINE_PLACE, box, Colors.READY);
            }
            if (ghast != null && events.get(Kind.GHAST) != null) Draw.visible(MarkStyle.Kind.MINE_PLACE, ghast, GOLD);
        }
        if (!c.mineEventRoute) return;
        Event star = events.get(Kind.STAR);
        if (star != null) mark(MineRoute.map().area(star.place()), star.kind().title);
        if (SkyTime.cultLeft(System.currentTimeMillis()) > 0 && follow.isEmpty()) mark(MineRoute.map().person(CULT), name(CULT));
    }

    private static void mark(List<Integer> goals, String text) {
        MineMap map = MineRoute.map();
        Vec3 me = Lead.player();
        double far = map.straight(goals, me.x, me.y, me.z);
        if (goals.isEmpty() || far < CLOSE) return;
        int[] at = map.floor(map.nearest(goals, me.x, me.y, me.z));
        Draw.place(MarkStyle.Kind.MINE_PLACE, new BlockPos(at[0], at[1], at[2]), Colors.MOON, text + "  " + Math.round(far) + "m");
    }
}
