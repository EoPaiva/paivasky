package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Calculator;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Flips;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Rivals;
import com.exemplo.paivapack.core.SignKind;
import com.exemplo.paivapack.inventory.AskQuote;
import com.exemplo.paivapack.inventory.Flipper;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Nas placas da AH e do Bazar: itens enquanto se digita, as últimas pesquisas e quantidades prontas. Um clique escreve e fecha, como o Pronto. */
public final class SignHelp {
    /** @param value o que vai para a placa */
    private record Choice(String text, String note, String value) { }

    private record Spot(float x, float y, float w, float h, Choice choice) { }

    private static final int MOST = 9;
    private static final int KEPT = 8;
    private static final int[] AMOUNTS = {64, 160, 256, 1024, 2304, 71_680};
    private static final Ink ink = new Ink();
    private static List<Spot> spots = List.of();
    private static List<Choice> choices = List.of();
    private static String made;
    private static Object madeIn;
    /** O título do último menu, que diz se a pesquisa é na AH ou no Bazar. */
    private static String from = "";
    /** O menu do leilão que está sendo criado; nulo fora dele. */
    private static AbstractContainerScreen<?> making;
    /** O que se sabe do preço do item que está sendo posto à venda. */
    private static Rivals.Quote quote;
    private static final String BIN = "Create BIN Auction";
    private static final int SELLING = 13;
    private static int picked;
    private static int ticks;
    private static int missing;
    /** De onde veio esse número. */
    private static String why = "";

    private SignHelp() { }

    static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen instanceof AbstractContainerScreen<?> menu) {
                from = Texts.plain(screen.getTitle());
                making = from.equals(BIN) || from.equals("Create Auction") ? menu : null;
            }
            // Pergunta pelos parecidos já aqui, para o preço estar pronto quando a placa abrir
            if (making == screen) ScreenEvents.afterTick(screen).register(s -> { if (PaivaPack.config().signAuction && SkyBlock.active() && ++ticks % 10 == 0) AskQuote.of(selling()); });
            if (!(screen instanceof AbstractSignEditScreen)) return;
            made = null;
            quote = null;
            picked = -1;
            spots = List.of();
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                float scale = (float) mc.getWindow().getGuiScale();
                double x = event.x() * scale;
                double y = event.y() * scale;
                for (Spot at : spots) {
                    if (event.button() != 0 || x < at.x || x > at.x + at.w || y < at.y || y > at.y + at.h) continue;
                    choose(s, at.choice.value);
                    return false;
                }
                return true;
            });
        });
    }

    /** Quanto faltava na ordem que o jogador acabou de cancelar. */
    public static void missing(int amount) { missing(amount, t("faltavam na ordem cancelada", "missing from the cancelled order")); }

    public static void missing(int amount, String reason) {
        missing = amount;
        why = reason;
    }

    private static SignKind kind(SignText sign) {
        if (!SkyBlock.active()) return SignKind.OTHER;
        SignKind kind = SignKind.of(sign.paivapack$line(2), sign.paivapack$line(3));
        Config c = PaivaPack.config();
        return kind == SignKind.SEARCH && !c.signFind || kind == SignKind.AUCTION && (!c.signAuction || making == null) || (kind == SignKind.AMOUNT || kind == SignKind.PRICE) && !c.signAmounts
                || kind == SignKind.PRICE && !buying() && !offering() ? SignKind.OTHER : kind;
    }

    private static boolean buying() { return from.equals("How much do you want to pay?"); }

    private static boolean offering() { return from.equals("At what price are you selling?"); }

    /** O preço para ficar na frente, e o para empatar. */
    private static List<Choice> prices() {
        Prices now = Market.prices();
        String id = Flipper.product();
        List<Choice> all = new ArrayList<>();
        if (now == null || id == null) return all;
        double best = buying() ? now.bid(id) : now.ask(id);
        if (best <= 0) return all;
        double first = Flips.tidy(buying() ? best + Prices.STEP : best - Prices.STEP);
        for (double price : new double[] {first, best}) {
            if (price <= 0) continue;
            all.add(new Choice(Flipper.coins(price), price == first ? t("fica na frente", "goes on top") : t("empata", "ties"), String.format(Locale.ROOT, "%.1f", price)));
        }
        return all;
    }

    /** O item já saiu para a placa, mas o menu ainda sabe qual era. */
    private static ItemStack selling() { return making == null || making.getMenu().slots.size() <= SELLING ? ItemStack.EMPTY : making.getMenu().getSlot(SELLING).getItem(); }

    private static List<Choice> auction() {
        Prices now = Market.prices();
        List<Choice> all = new ArrayList<>();
        ItemStack item = selling();
        String id = SkyBlockItem.price(item);
        quote = AskQuote.of(item);
        if (now == null || id == null || id.isEmpty()) return all;
        if (quote.special()) {
            if (quote.similar() > 1) all.add(coins(quote.similar() - 1, t("1 a menos que um parecido", "1 below a similar one")));
            if (quote.level() <= 1) all.add(coins(quote.full(), t("item mais o que há nele", "item plus what is on it")));
            if (quote.craft() > 0 && Math.abs(quote.craft() - quote.full()) > quote.full() * 0.02) all.add(coins(quote.craft(), t("custo de fabricar igual", "cost to craft the same")));
            if (quote.lowest() > 1) all.add(coins(quote.lowest(), quote.level() > 1 ? t("menor, de qualquer nível", "lowest, any level") : t("menor, sem melhorias", "lowest, no upgrades")));
            return all;
        }
        double usual = now.average(id) * item.getCount();
        if (quote.lowest() > 1) {
            all.add(coins(quote.lowest() - 1, t("1 a menos que o menor", "1 below the lowest")));
            all.add(coins(quote.lowest(), t("igual ao menor", "same as the lowest")));
        }
        if (usual > 0) all.add(coins(usual, t("média de 3 dias", "3-day average")));
        return all;
    }

    private static Choice coins(double price, String note) {
        long whole = (long) Math.floor(price);
        return new Choice(String.format(Locale.ROOT, "%,d", whole), note, "" + whole);
    }

    /** @return se a tecla foi usada aqui */
    public static boolean key(Screen screen, int key) {
        if (kind((SignText) screen) == SignKind.OTHER) return false;
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            choose(screen, picked >= 0 && picked < choices.size() ? choices.get(picked).value : ((SignText) screen).paivapack$line(0));
            return true;
        }
        if (choices.isEmpty()) return false;
        if (key == GLFW.GLFW_KEY_TAB) choose(screen, choices.get(Math.max(0, picked)).value);
        else if (key == GLFW.GLFW_KEY_DOWN) picked = Math.min(choices.size() - 1, picked + 1);
        else if (key == GLFW.GLFW_KEY_UP) picked = Math.max(-1, picked - 1);
        else return false;
        return true;
    }

    private static void choose(Screen screen, String value) {
        SignText sign = (SignText) screen;
        if (kind(sign) == SignKind.SEARCH) {
            String[] parts = SignKind.split(value);
            sign.paivapack$write(0, parts[0]);
            if (!parts[1].isEmpty()) {
                sign.paivapack$write(1, parts[1]);
                sign.paivapack$write(2, "");
                sign.paivapack$write(3, "");
            }
            remember(value.strip());
        } else {
            sign.paivapack$write(0, value);
            missing = 0; // vale só para a ordem que o jogador está refazendo
        }
        screen.onClose();
    }

    private static void remember(String search) {
        if (search.isEmpty()) return;
        Config c = PaivaPack.config();
        c.signHistory.removeIf(search::equalsIgnoreCase);
        c.signHistory.addFirst(search);
        while (c.signHistory.size() > KEPT) c.signHistory.removeLast();
        c.save();
    }

    private static List<Choice> find(String typed) {
        List<Choice> all = new ArrayList<>();
        Prices prices = Market.prices();
        if (typed.isBlank()) {
            for (String old : PaivaPack.config().signHistory) all.add(new Choice(old, "", old));
            return all;
        }
        Catalog catalog = ItemDrawer.catalog();
        if (catalog == null || prices == null) return all;
        boolean bazaar = from.contains("Bazaar");
        String low = typed.strip().toLowerCase(Locale.ROOT);
        catalog.find(typed).stream().filter(e -> bazaar ? prices.bazaar(e.id()) : !prices.bazaar(e.id()) && prices.buy(e.id()) > 0)
                .sorted(Comparator.comparing(e -> !e.name().toLowerCase(Locale.ROOT).startsWith(low))).limit(MOST)
                .forEach(e -> all.add(new Choice(e.name(), Prices.format(prices.buy(e.id())), e.name().replaceAll("[^\\p{ASCII}]", "").strip())));
        return all;
    }

    private static List<Choice> amounts() {
        List<Choice> all = new ArrayList<>();
        if (missing > 0) all.add(new Choice(String.format(Locale.ROOT, "%,d", missing), why, "" + missing));
        long planned = Flipper.planned();
        if (planned > 0) all.add(new Choice(String.format(Locale.ROOT, "%,d", planned), t("do seu flip", "from your flip"), "" + planned));
        for (int amount : AMOUNTS) all.add(new Choice(String.format(Locale.ROOT, "%,d", amount), amount % 64 == 0 ? amount / 64 + (amount == 64 ? " pack" : " packs") : "", "" + amount));
        return all;
    }

    public static void draw(GuiGraphicsExtractor g, Screen screen, double mouseX, double mouseY) {
        SignText sign = (SignText) screen;
        SignKind kind = kind(sign);
        if (kind == SignKind.OTHER) {
            spots = List.of();
            choices = List.of();
            return;
        }
        String typed = sign.paivapack$line(0);
        Object now = Market.prices();
        boolean late = kind == SignKind.AUCTION && quote != null && quote.waiting() && !AskQuote.of(selling()).waiting();
        if (!typed.equals(made) || madeIn != now || late) {
            made = typed;
            madeIn = now;
            picked = -1;
            choices = kind == SignKind.AMOUNT ? amounts() : kind == SignKind.PRICE ? prices() : kind == SignKind.AUCTION ? auction() : Calculator.started(typed) ? List.of() : find(typed);
        }
        // Em um leilão com lances o número é o lance inicial, e não o preço
        if (kind == SignKind.AUCTION && from.equals(BIN) && quote != null && quote.fill() > 0 && PaivaPack.config().signAuctionFill)
            sign.paivapack$suggest("" + (long) quote.fill());
        var window = Minecraft.getInstance().getWindow();
        float s = Ink.scale() * Math.clamp(window.getHeight() / 760F, 1, 1.35F); // a placa fica enorme em tela grande, e a letra acompanha
        float gui = (float) window.getGuiScale();
        float x = window.getWidth() * 0.68F;
        float w = Math.min(420 * s, window.getWidth() * 0.97F - x);
        float y = window.getHeight() * 0.2F;
        float row = 34 * s;
        Type label = Style.LABEL.at(s);
        Type name = Style.ROW.at(s);
        Type note = Style.DETAIL.at(s);
        List<Spot> placed = new ArrayList<>();
        ink.start();
        String title = kind == SignKind.AUCTION && quote != null && quote.waiting() ? t("Procurando itens parecidos", "Looking for similar items") : kind == SignKind.PRICE || kind == SignKind.AUCTION ? t("Preço de agora", "Price right now") : kind == SignKind.AMOUNT ? t("Quantidades prontas", "Quick amounts") : typed.isBlank() ? t("Últimas pesquisas", "Latest searches") : t("Tab escolhe a primeira", "Tab picks the first");
        if (!choices.isEmpty()) ink.shaded(label, title, x, y, Colors.argb(1, Colors.DIM));
        y += 14 * s;
        for (int i = 0; i < choices.size(); i++) {
            Choice c = choices.get(i);
            boolean over = mouseX * gui >= x - 8 * s && mouseX * gui <= x + w && mouseY * gui >= y && mouseY * gui < y + row;
            boolean strong = over || i == picked;
            float noted = c.note.isEmpty() ? 0 : note.width(c.note) + 14 * s;
            if (strong) ink.rect(x - 8 * s, y + 6 * s, 2 * s, row - 12 * s, 0xFFFFFFFF);
            ink.shaded(name, name.fit(c.text, w - noted), x, y + row * 0.66F, Colors.argb(strong ? 1 : 0.85, Colors.WHITE));
            if (noted > 0) ink.shaded(note, c.note, x + w - note.width(c.note), y + row * 0.66F, Colors.argb(1, kind == SignKind.SEARCH ? Colors.READY : Colors.DIM));
            placed.add(new Spot(x - 8 * s, y, w + 8 * s, row, c));
            y += row;
        }
        spots = placed;
        ink.show(g);
    }
}
