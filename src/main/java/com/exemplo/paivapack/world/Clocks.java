package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Alarm;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Daily;
import com.exemplo.paivapack.core.Eggs;
import com.exemplo.paivapack.core.Election;
import com.exemplo.paivapack.core.ForgeClock;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.PetSitter;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

/** Tudo o que o jogador está esperando, em um lugar só: forjas, estufa, sprays, colmeias, ovos, lembretes e eventos. */
public final class Clocks {
    /** @param at quando acontece; @param command para ir até lá, ou vazio */
    public record Wait(String name, String kind, long at, String command) {
        public boolean ready(long now) { return at <= now; }
    }

    private static final int LISTED = 5;

    private static final PetSitter kat = new PetSitter();

    private Clocks() { }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("esperas", "Esperando", "Waiting on", Stack.Side.LEFT, () -> c.clockPanel, Clocks::rows, () -> List.of(
                Row.of("Refined Diamond", t("pronto", "ready"), Colors.READY), Row.of(t("Estufa", "Greenhouse"), "42:10"), Row.of("Drill Motor", "3h 05m"))));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && c.dailyList && SkyBlock.active()) Daily.hear(Notes.book(), Texts.plain(message), System.currentTimeMillis());
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && c.katReminder && SkyBlock.active()) kat.hear(Notes.book(), Texts.plain(message).strip(), System.currentTimeMillis());
        });
        SkyBlock.onRead(() -> {
            if (c.katReminder && !SkyBlock.inDungeon()) for (String pet : PetSitter.done(Notes.book(), System.currentTimeMillis())) {
                Alerts.show(t("Pet pronto na Kat", "Pet ready at Kat"), pet, Colors.READY, 1.2F);
                Offer.line(pet + t(" está pronto. ", " is ready. "), t("[Ir até a Kat]", "[Go to Kat]"), "warp hub");
            }
            if (!c.clocks) return;
            long now = System.currentTimeMillis();
            Notebook book = Notes.book();
            ForgeClock.read(book, SkyBlock.tab().forges(), now);
            for (String item : ForgeClock.done(book, now)) {
                Alerts.show(t("Forja pronta: ", "Forge ready: ") + item, Colors.READY);
                if (SkyBlock.tab().forges().isEmpty()) Offer.line(t("Forja pronta: ", "Forge ready: ") + item + ". ", t("[Ir até a forja]", "[Go to the forge]"), "warp forge");
            }
        });
    }

    /** O que é do jogador, o mais perto primeiro. */
    public static List<Wait> mine(long now) { return mine(Notes.book(), now); }

    private static List<Wait> mine(Notebook book, long now) {
        Config c = PaivaPack.config();
        List<Wait> all = new ArrayList<>();
        String garden = "Garden";
        if (c.clocks) ForgeClock.all(book).forEach(e -> all.add(new Wait(e.getKey(), t("Forja", "Forge"), e.getValue(), "warp forge")));
        if (c.katReminder) PetSitter.all(book).forEach(e -> all.add(new Wait(e.getKey(), "Kat", e.getValue(), "warp hub")));
        if (c.greenhouse && book.get("greenhouse") > 0) all.add(new Wait(t("Próxima fase da estufa", "Next greenhouse stage"), garden, book.get("greenhouse"), "warp garden"));
        if (c.sprays) book.under("spray.").forEach((plot, at) -> all.add(new Wait(t("Spray do lote ", "Spray on plot ") + plot, garden, at, "warp garden")));
        if (c.forestPlants && book.get("forest.hive") > 0) all.add(new Wait(t("Colmeias do Torrhus", "Torrhus Honeyhives"), t("Floresta", "Forest"), book.get("forest.hive"), ""));
        if (c.winter && book.get("jyrre") > now) all.add(new Wait(t("Garrafa de Jyrre acaba", "Jyrre bottle runs out"), t("Bônus", "Buff"), book.get("jyrre"), ""));
        if (c.smallTimers) book.under("timer.").forEach((name, at) -> { if (at > now) all.add(new Wait(name, t("Espera", "Cooldown"), at, "")); });
        if (c.eggHunt) for (int meal = 0; meal < Eggs.MEALS.length; meal++) {
            if (Eggs.ready(meal, book.get("egg." + meal), now)) all.add(new Wait(Eggs.MEALS[meal], t("Ovo da Hoppity", "Hoppity egg"), 0, ""));
        }
        for (Alarm a : c.alarms) all.add(new Wait(a.text.isEmpty() ? t("Lembrete", "Reminder") : a.text, t("Lembrete", "Reminder"), a.at, ""));
        all.sort(Comparator.comparingLong(Wait::at));
        return all;
    }

    /** Os eventos do servidor, que são iguais para todos. */
    public static List<Wait> events(long now) {
        List<Wait> all = new ArrayList<>(List.of(
                new Wait("Dark Auction", "", now + SkyTime.darkAuctionIn(now), "warp da"),
                new Wait(t("Disputa de colheita", "Farming contest"), "", now + SkyTime.contestIn(now), "warp garden"),
                new Wait(t("Culto da Fallen Star", "Fallen Star Cult"), "", now + SkyTime.cultIn(now), "warp mines"),
                new Wait(t("Novo prefeito", "New mayor"), "", now + Election.changeIn(now), "")));
        all.sort(Comparator.comparingLong(Wait::at));
        return all;
    }

    /** Para o menu principal: até duas coisas do jogador e, no que sobrar, os próximos eventos. */
    public static List<Wait> front(long now, int most) {
        List<Wait> all = new ArrayList<>(mine(Notes.latest(), now).stream().limit(2).toList());
        events(now).stream().limit(most - all.size()).forEach(all::add);
        return all;
    }

    private static List<Row> rows() {
        long now = System.currentTimeMillis();
        return mine(now).stream().limit(LISTED).map(w -> w.ready(now) ? Row.of(w.name, t("pronto", "ready"), Colors.READY) : Row.of(w.name, SkyTime.clock(w.at - now))).toList();
    }
}
