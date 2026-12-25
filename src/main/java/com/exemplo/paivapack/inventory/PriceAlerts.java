package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Improve;
import com.exemplo.paivapack.core.PriceWatch;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

/** Avisa quando um item chega ao preço que o jogador escolheu. Só avisa: comprar é com ele. */
public final class PriceAlerts {
    private static final int MOST = 30;
    private static Prices seen;

    private PriceAlerts() { }

    public static void register() {
        Config c = PaivaPack.config();
        SkyBlock.onRead(() -> { if (c.priceAlerts && !c.priceWatches.isEmpty()) look(c); });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"avisarpreco", "pricealert"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> c.priceAlerts).executes(s -> all(c))
                        .then(ClientCommands.argument("pedido", StringArgumentType.greedyString()).executes(s -> ask(StringArgumentType.getString(s, "pedido")))));
            }
        });
    }

    /** O preço de quem compra na hora: no bazar, ou o leilão mais barato. */
    private static double now(Prices prices, String id) { return prices.buy(id); }

    private static void look(Config c) {
        Prices prices = Market.prices();
        if (prices == null || prices == seen) return;
        seen = prices;
        List<PriceWatch> done = c.priceWatches.stream().filter(w -> w.reached(now(prices, w.id))).toList();
        if (done.isEmpty()) return;
        for (PriceWatch w : done) {
            String line = w.name + t(w.up ? " subiu para " : " caiu para ", w.up ? " rose to " : " fell to ") + Prices.format(now(prices, w.id));
            Alerts.show(line, Colors.READY);
            Offer.line(line + ". ", t("[Abrir]", "[Open]"), Improve.market(prices, w.id, w.name));
        }
        c.priceWatches.removeAll(done);
        c.save();
    }

    /** O aviso deste item, ou nulo. */
    public static PriceWatch of(String id) {
        return PaivaPack.config().priceWatches.stream().filter(w -> w.id.equals(id)).findFirst().orElse(null);
    }

    public static void remove(String id) {
        Config c = PaivaPack.config();
        c.priceWatches.removeIf(w -> w.id.equals(id));
        c.save();
    }

    /** @return se deu para guardar; quando não dá, o motivo vai para o chat */
    public static boolean add(String id, String name, String written) {
        double price = PriceWatch.read(written);
        if (price <= 0) return no(t("Escreva o valor assim: 450m", "Write the price like this: 450m"));
        Prices prices = Market.prices();
        double current = prices == null ? 0 : now(prices, id);
        if (current <= 0) return no(t("Ainda não sei o preço de " + name + ".", "I do not know the price of " + name + " yet."));
        Config c = PaivaPack.config();
        c.priceWatches.removeIf(w -> w.id.equals(id));
        if (c.priceWatches.size() >= MOST) return no(t("Já há " + MOST + " avisos de preço.", "There are already " + MOST + " price alerts."));
        PriceWatch w = new PriceWatch(id, name, price, current);
        c.priceWatches.add(w);
        c.save();
        Offer.say(t("Aviso quando " + name + (w.up ? " subir para " : " cair para "), "I will tell you when " + name + (w.up ? " rises to " : " falls to ")) + Prices.format(price)
                + t(". Agora: ", ". Now: ") + Prices.format(current), Colors.READY);
        return true;
    }

    private static boolean no(String why) {
        Offer.say(why, Colors.DANGER);
        return false;
    }

    private static int ask(String text) {
        String[] parts = text.strip().split("\\s+", 2);
        Catalog all = ItemDrawer.catalog();
        List<Catalog.Entry> found = parts.length < 2 || all == null ? new ArrayList<>() : all.find(parts[1]);
        if (found.isEmpty()) {
            no(parts.length < 2 ? t("Exemplo: /avisarpreco 450m valkyrie", "Example: /pricealert 450m valkyrie") : t("Nenhum item com esse nome.", "No item has that name."));
            return 0;
        }
        return add(found.getFirst().id(), found.getFirst().name(), parts[0]) ? 1 : 0;
    }

    private static int all(Config c) {
        if (c.priceWatches.isEmpty()) Offer.say(t("Nenhum aviso de preço. Exemplo: /avisarpreco 450m valkyrie", "No price alerts. Example: /pricealert 450m valkyrie"), Colors.DIM);
        for (PriceWatch w : c.priceWatches) Offer.say(w.name + ": " + Prices.format(w.price), Colors.WHITE);
        return 1;
    }
}
