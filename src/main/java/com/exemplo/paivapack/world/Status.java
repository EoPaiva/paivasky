package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.StatusText;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.mixin.PlayerTabAccessor;
import com.exemplo.paivapack.paint.Colors;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Biscoito, poção, bolo e flechas do jogador, e os avisos de hora marcada. */
public final class Status {
    private static final long CAKE = Duration.ofHours(48).toMillis();
    private static final long JERRY = Duration.ofMinutes(6).toMillis();
    private static final long SOON = Duration.ofMinutes(1).toMillis();

    private static final int FEW = 32;

    private static String god;
    private static String cookie;
    private static StatusText.Arrows arrows;
    private static long jerryAt;
    /** O que já foi avisado, para cada aviso sair uma vez só. */
    private static long auctionTold;
    private static long contestTold;
    private static boolean cultTold;

    private Status() { }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("estado", "Meus bônus", "My buffs", Stack.Side.RIGHT, () -> c.statusPanel, Status::rows, () -> List.of(
                Row.of(t("Biscoito", "Cookie"), "3d 5h"), Row.of(t("Poção divina", "God potion"), "12h"), Row.of(t("Bolos", "Cakes"), "41h 10m"),
                Row.of("Flint Arrow", "2.880"))));
        SkyBlock.onRead(Status::read);
        SkyBlock.onLeave(() -> god = cookie = null);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.active()) return;
            String text = Texts.plain(message);
            if (StatusText.cake(text)) {
                c.cakeUntil = System.currentTimeMillis() + CAKE;
                c.save();
            }
            if (c.statusAlerts && StatusText.quiver(text)) Alerts.show(t("Poucas flechas", "Low on arrows"), Colors.DANGER);
            String pet = c.petGrown ? StatusText.grown(text) : null;
            if (pet != null) Alerts.show(pet + t(" no nível máximo", " is max level"), Colors.READY);
            if (StatusText.jerry(text)) jerryAt = System.currentTimeMillis() + JERRY;
        });
    }

    private static void read() {
        Config c = PaivaPack.config();
        long now = System.currentTimeMillis();
        Minecraft mc = Minecraft.getInstance();
        Component footer = ((PlayerTabAccessor) mc.gui.hud.getTabList()).paivapack$footer();
        List<String> lines = footer == null ? List.of() : Texts.plain(footer).lines().toList();
        String before = cookie;
        cookie = SkyBlock.tab().value("Cookie Buff") != null ? SkyBlock.tab().value("Cookie Buff") : StatusText.cookie(lines);
        god = SkyBlock.tab().value("God Potion") != null ? SkyBlock.tab().value("God Potion") : StatusText.godPotion(lines);
        arrows = StatusText.arrows(SkyBlockItem.lore(mc.player.getInventory().getItem(8)));
        if (c.statusAlerts) {
            if (before != null && !before.isEmpty() && "".equals(cookie)) Alerts.show(t("O biscoito acabou", "Your cookie ran out"), Colors.DANGER);
            if (c.cakeUntil > 0 && now > c.cakeUntil) {
                Alerts.show(t("Os bolos acabaram", "Your cakes ran out"), Colors.DANGER);
                c.cakeUntil = 0;
                c.save();
            }
        }
        if (c.eventAlerts) events(now);
    }

    private static void events(long now) {
        long auction = SkyTime.darkAuctionIn(now);
        if (auction <= SOON && now > auctionTold) {
            auctionTold = now + 2 * SOON;
            Alerts.show(t("Dark Auction em 1 minuto", "Dark Auction in 1 minute"), Colors.MOON);
        }
        long contest = SkyTime.contestIn(now);
        if (contest <= SOON && now > contestTold) {
            contestTold = now + 2 * SOON;
            Alerts.show(t("Concurso do Jacob em 1 minuto", "Jacob's contest in 1 minute"), 0xFFD58A);
        }
        boolean cult = SkyTime.cultIn(now) == 0;
        if (cult && !cultTold) Alerts.show(t("Culto da Estrela agora", "Star Cult now"), Colors.MOON);
        cultTold = cult;
        if (jerryAt > 0 && now >= jerryAt) {
            jerryAt = 0;
            Alerts.show(t("Já pode achar outro Jerry", "You can find another Jerry"), Colors.READY);
        }
    }

    /** O veneno que ainda resta nas mochilas do jogador, só de quem tem algum. */
    private static void poison(List<Row> rows) {
        int toxic = 0;
        int twilight = 0;
        for (ItemStack item : Minecraft.getInstance().player.getInventory().getNonEquipmentItems()) {
            if (item.isEmpty()) continue;
            String id = SkyBlockItem.id(item);
            if (id.equals("TOXIC_ARROW_POISON")) toxic += item.getCount();
            else if (id.equals("TWILIGHT_ARROW_POISON")) twilight += item.getCount();
        }
        if (toxic > 0) rows.add(Row.of("Toxic Poison", "" + toxic, toxic < FEW ? Colors.DANGER : Colors.WHITE));
        if (twilight > 0) rows.add(Row.of("Twilight Poison", "" + twilight, twilight < FEW ? Colors.DANGER : Colors.WHITE));
    }

    private static List<Row> rows() {
        long now = System.currentTimeMillis();
        long cake = PaivaPack.config().cakeUntil;
        List<Row> rows = new ArrayList<>();
        if (cookie != null) rows.add(cookie.isEmpty() ? Row.of(t("Biscoito", "Cookie"), t("sem", "none"), Colors.DANGER) : Row.of(t("Biscoito", "Cookie"), cookie));
        if (god != null) rows.add(Row.of(t("Poção divina", "God potion"), god));
        if (cake > now) rows.add(Row.of(t("Bolos", "Cakes"), SkyTime.clock(cake - now)));
        if (arrows != null) rows.add(Row.of(arrows.name(), "" + arrows.count(), arrows.count() < 100 ? Colors.DANGER : Colors.WHITE));
        if (PaivaPack.config().arrowPoison) poison(rows);
        if (jerryAt > now) rows.add(Row.of("Jerry", SkyTime.clock(jerryAt - now)));
        return rows;
    }
}
