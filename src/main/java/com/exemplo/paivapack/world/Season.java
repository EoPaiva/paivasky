package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Burrows;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Eggs;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.SeasonText;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

/** Os eventos do ano: ovos da Hoppity, Halloween, Jerry's Workshop, porco e bruxas. */
public final class Season {
    private static final long TRAIL = 3000;
    private static final int GOLD = 0xFFD58A;
    private static final int CHOCOLATE = 0xE0B090;
    private static final int ICE = 0xB9E4FF;

    private static final Rate rabbits = new Rate(600_000);
    private static int fresh;
    private static double chocolate;
    private static boolean toldAll;
    private static Burrows path = new Burrows();
    private static long lookedAt;
    private static BlockPos egg;

    private static final Rate gifts = new Rate(300_000);
    private static final Map<String, Integer> gifted = new LinkedHashMap<>();
    private static long fearAt;
    private static boolean fearTold = true;
    private static int cakeYear;

    private Season() { }

    static void register(Config c) {
        Hud.add(new Panel("ovos", "Ovos da Hoppity", "Hoppity eggs", Stack.Side.RIGHT, () -> c.eggHunt, Season::eggRows, () -> List.of(
                Row.of("Breakfast", t("pronto", "ready"), Colors.READY), Row.of("Lunch", "4:20"), Row.of(t("Coelhos novos", "New rabbits"), "3"))));
        Hud.add(new Panel("presentes", "Prêmios do evento", "Event prizes", Stack.Side.LEFT, () -> c.winter || c.yearEvents, Season::giftRows, () -> List.of(
                Row.of("Glacial Fragment", "2"), Row.of(t("Moedas", "Coins"), "4.1M", GOLD))));
        Hud.add(new Panel("halloween", "Halloween", "Halloween", Stack.Side.RIGHT, () -> c.halloween, Season::fearRows, () -> List.of(
                Row.of("Primal Fear", "2:14"))));
        SkyBlock.onLeave(() -> {
            egg = null;
            path.reset();
        });
        SkyBlock.onRead(() -> read(c));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) chat(c, Texts.plain(message).strip()); });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (c.eggLocator && player == Minecraft.getInstance().player && SkyBlock.active() && SkyBlockItem.id(player.getItemInHand(hand)).equals("EGGLOCATOR")) {
                lookedAt = System.currentTimeMillis();
                egg = null;
                path = new Burrows();
            }
            return InteractionResult.PASS;
        });
        Particles.listen(p -> {
            if (lookedAt == 0 || p.getParticle().getType() != ParticleTypes.HAPPY_VILLAGER || p.getCount() != 1 || p.getMaxSpeed() != 0) return;
            if (System.currentTimeMillis() - lookedAt > TRAIL) {
                lookedAt = 0;
                return;
            }
            path.spark(new Burrows.Point(p.getX(), p.getY(), p.getZ()));
            Burrows.Spot end = path.guess();
            if (end != null) egg = new BlockPos(end.x(), end.y(), end.z());
        });
        WorldDrawing.add(camera -> {
            if (egg == null || !c.eggLocator) return;
            Draw.place(Kind.FINDS, egg, CHOCOLATE, null);
            Labels.add(Vec3.atCenterOf(egg).add(0, 1.2, 0), t("Ovo por aqui", "Egg around here"), CHOCOLATE, true);
        });
    }

    static BlockPos egg() { return egg; }

    // ---- ovos

    private static List<Row> eggRows() {
        long now = System.currentTimeMillis();
        if (!SkyBlock.active() || SkyBlock.inDungeon() || !Eggs.season(now)) return List.of();
        List<Row> rows = new ArrayList<>();
        for (int meal = 0; meal < 6; meal++) {
            if (Eggs.ready(meal, Notes.book().get("egg." + meal), now)) rows.add(Row.of(Eggs.MEALS[meal], t("pronto", "ready"), Colors.READY));
            else if (Eggs.next(meal, now) > 0) rows.add(Row.of(Eggs.MEALS[meal], SkyTime.clock(Eggs.next(meal, now) - now)));
        }
        if (!rabbits.idle(now) && rabbits.total() > 0) {
            rows.add(Row.of(t("Coelhos novos", "New rabbits"), fresh + " / " + (int) rabbits.total()));
            if (chocolate > 0) rows.add(Row.of("Chocolate", SkyTime.number(chocolate), CHOCOLATE));
        }
        return rows;
    }

    private static void read(Config c) {
        long now = System.currentTimeMillis();
        if (c.eggHunt && Eggs.season(now)) {
            boolean all = true;
            for (int meal = 0; meal < 6; meal++) all &= Eggs.ready(meal, Notes.book().get("egg." + meal), now);
            if (all && !toldAll && !SkyBlock.inDungeon()) Alerts.show(t("Os 6 ovos estão esperando", "All 6 eggs are waiting"), CHOCOLATE);
            toldAll = all;
        }
        if (egg != null && egg.distToCenterSqr(Minecraft.getInstance().player.position()) < 4) egg = null;
        if (c.halloween && !fearTold && now > fearAt) {
            fearTold = true;
            Alerts.show(t("Primal Fear pronto", "Primal Fear ready"), Colors.READY);
        }
        long bottle = Notes.book().get("jyrre");
        if (bottle > 0 && now > bottle) {
            Notes.book().remove("jyrre");
            if (c.winter) Alerts.show(t("Garrafa de Jyrre acabou", "Jyrre bottle ran out"), Colors.DANGER);
        }
        int year = SkyTime.year(now);
        if (c.winter && cakeYear != year && Notes.book().get("cake.year") < year && SkyBlock.board().stream().anyMatch(l -> l.strip().startsWith("New Year Event!"))) {
            cakeYear = year;
            Offer.line(t("Seu bolo de ano novo está esperando. ", "Your New Year Cake is waiting. "), t("[Pegar]", "[Claim]"), "openbaker");
        }
    }

    /** Quanto falta para a garrafa de Jyrre acabar, para o painel de eventos. */
    static long bottleLeft() { return Notes.book().get("jyrre") - System.currentTimeMillis(); }

    // ---- mensagens

    private static void chat(Config c, String text) {
        long now = System.currentTimeMillis();
        if (c.eggHunt || c.eggLocator) {
            int meal = SeasonText.found(text);
            if (meal >= 0) {
                Notes.book().set("egg." + meal, now);
                egg = null;
            }
            SeasonText.Rabbit rabbit = SeasonText.rabbit(text);
            if (rabbit != null) {
                rabbits.add(1, now);
                if (rabbit.fresh()) fresh++;
                chocolate += rabbit.chocolate();
            }
        }
        if (c.halloween) scares(text, now);
        if (c.winter) {
            int minutes = SeasonText.bottle(text);
            if (minutes > 0) Notes.book().set("jyrre", now + minutes * 60_000L);
            if (text.startsWith("You claimed a New Year Cake")) Notes.book().set("cake.year", SkyTime.year(now));
            if (SeasonText.drake(text) && !SkyBlock.area().isEmpty()) {
                Alerts.show("Reindrake!", ICE);
                if (!SkyBlock.area().startsWith("Jerry")) Offer.line(t("Um Reindrake apareceu. ", "A Reindrake showed up. "), t("[Ir até lá]", "[Go there]"), "warp winter");
            }
            Map.Entry<String, Integer> found = SeasonText.frozen(text);
            if (found != null) gift(found, now);
        }
        if (c.yearEvents) {
            if (text.startsWith("SHINY! The orb is charged!")) Alerts.show(t("Clique no orbe do porco", "Click the pig's orb"), GOLD);
            String prize = SeasonText.orb(text);
            if (prize != null) for (String part : prize.split(",? and |, ")) gift(SeasonText.amount(part), now);
        }
    }

    private static void gift(Map.Entry<String, Integer> what, long now) {
        gifts.add(1, now);
        gifted.merge(what.getKey(), what.getValue(), Integer::sum);
    }

    private static List<Row> giftRows() {
        long now = System.currentTimeMillis();
        if (gifts.idle(now)) return List.of();
        List<Row> rows = new ArrayList<>();
        double coins = 0;
        for (Map.Entry<String, Integer> e : gifted.entrySet()) coins += MenuNotes.named(e.getKey()) * e.getValue();
        rows.add(Row.of(t("Prêmios", "Prizes"), "" + (int) gifts.total()));
        if (coins > 0) rows.add(Row.of(t("Valor", "Worth"), Prices.format(coins), GOLD));
        gifted.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(5)
                .forEach(e -> rows.add(Row.of(e.getKey(), SkyTime.number(e.getValue()))));
        return rows;
    }

    // ---- Halloween

    private static void scares(String text, long now) {
        String chest = SeasonText.chest(text);
        if (chest != null) Alerts.show(chest + "!", GOLD);
        if (text.startsWith("FEAR. A Primal Fear has been summoned!")) {
            Alerts.show("Primal Fear!", Colors.DANGER);
            fearAt = now + SeasonText.fearRest(SeasonText.fear(SkyBlock.tab().lines()));
            fearTold = false;
        }
    }

    private static List<Row> fearRows() {
        long left = fearAt - System.currentTimeMillis();
        return SkyBlock.active() && left > 0 ? List.of(Row.of("Primal Fear", SkyTime.clock(left))) : List.of();
    }
}
