package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.AuctionText;
import com.exemplo.paivapack.core.BossOwners;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.Carry;
import com.exemplo.paivapack.core.CarryBook;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Conta os carries sozinho: o boss do cliente morreu, a dungeon com ele acabou, a troca com ele pagou. */
public final class Carries {
    private static final CarryBook book = new CarryBook();
    /** O boss de cada cliente à vista. */
    private static final Map<LivingEntity, String> bosses = new HashMap<>();

    private Carries() { }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("carry", "Carry", "Carry", Stack.Side.LEFT, () -> c.carryCount, Carries::rows, () -> List.of(
                Row.of("Bia", "3/5"), Row.of("Leo", t("pronto", "done"), Colors.READY))));
        Entities.watch(() -> c.carryCount && !c.carries.isEmpty(), () -> { }, Carries::sign, Carries::dead);
        SkyBlock.onLeave(bosses::clear);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.active()) return;
            String text = Texts.plain(message);
            if (c.auctionAlerts) auction(text);
            if (!c.carryCount || c.carries.isEmpty()) return;
            Carry paid = book.chat(c.carries, text);
            if (paid != null) {
                c.save();
                Offer.say(paid.name + t(" pagou ", " paid ") + Prices.format(paid.paid) + (paid.owes() > 0 ? t(", faltam ", ", still owes ") + Prices.format(paid.owes()) : ""), Colors.READY);
            }
            if (text.strip().startsWith("☠ Defeated ") || text.strip().equals("KUUDRA DOWN!")) together();
        });
    }

    private static void auction(String text) {
        AuctionText.News news = AuctionText.read(text);
        if (news == null) return;
        if (news.sold()) Alerts.show(news.item() + t(" vendido por ", " sold for ") + Prices.format(news.coins()), Colors.READY);
        else Alerts.show(t("Cobriram seu lance: ", "You were outbid: ") + news.item() + " +" + Prices.format(news.coins()), Colors.DANGER);
    }

    private static void sign(Entity e) {
        String owner = e.hasCustomName() ? BossOwners.owner(Texts.plain(e.getCustomName())) : null;
        if (owner == null || CarryBook.find(PaivaPack.config().carries, owner) == null) return;
        if (StarredMobs.under(e) instanceof LivingEntity boss && !boss.isDeadOrDying()) bosses.put(boss, owner);
    }

    /** Quem só saiu de vista continua com vida; quem morreu, não. */
    private static void dead() {
        for (Map.Entry<LivingEntity, String> e : new ArrayList<>(bosses.entrySet())) {
            boolean died = e.getKey().isDeadOrDying();
            if (!died && !e.getKey().isRemoved()) continue;
            bosses.remove(e.getKey());
            if (died) did(e.getValue());
        }
    }

    /** O Tab de uma dungeon ou da Kuudra só tem quem está nela. */
    private static void together() {
        for (Carry carry : List.copyOf(PaivaPack.config().carries)) {
            Pattern name = Pattern.compile("\\b" + carry.name + "\\b", Pattern.CASE_INSENSITIVE);
            if (SkyBlock.tab().lines().stream().anyMatch(l -> name.matcher(l).find())) did(carry.name);
        }
    }

    private static void did(String name) {
        Config c = PaivaPack.config();
        Carry carry = book.did(c.carries, name, System.currentTimeMillis());
        if (carry == null) return;
        c.save();
        if (carry.finished()) Alerts.show(t("Carry pronto: ", "Carry done: ") + carry.name, Colors.READY);
        Offer.line(carry.name + " " + carry.done + "/" + carry.asked + ". ", t("[Avisar no grupo]", "[Tell the party]"), report(carry));
    }

    /** A mensagem que o botão manda ao grupo. */
    public static String report(Carry carry) {
        return Brand.party(carry.name + " " + carry.done + "/" + carry.asked + (carry.owes() > 0 ? t(", falta pagar ", ", still to pay ") + Prices.format(carry.owes()) : ""));
    }

    private static List<Row> rows() {
        return PaivaPack.config().carries.stream().map(k -> k.finished() && k.owes() > 0 ? Row.of(k.name, t("deve ", "owes ") + Prices.format(k.owes()))
                : k.finished() ? Row.of(k.name, t("pronto", "done"), Colors.READY)
                : Row.of(k.name, k.done + "/" + k.asked)).toList();
    }
}
