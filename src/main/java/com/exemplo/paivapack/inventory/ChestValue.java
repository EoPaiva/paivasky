package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.DungeonChest;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Storage;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Soma o preço de tudo o que está no baú aberto. */
public final class ChestValue {
    private static final Set<String> CHESTS = Set.of("Chest", "Large Chest", "Personal Vault");
    private static final Pattern MINION = Pattern.compile(".+ Minion [IVX]+");
    /** Os lugares do menu do minion que não são o que ele guardou: combustível, melhorias e skin. */
    private static final Set<Integer> MINION_PARTS = Set.of(10, 19, 28, 37, 46);
    private static final int LISTED = 8;
    private static AbstractContainerScreen<?> screen;
    private static List<String[]> list = List.of();
    private static String text = "";
    private static final Ink ink = new Ink();

    private ChestValue() { }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, opened, width, height) -> {
            if (!(opened instanceof ContainerScreen chest) || !KeyCommands.onHypixel()) return;
            String title = Texts.plain(chest.getTitle());
            boolean reward = DungeonChest.is(title) && PaivaPack.config().dungeonChests;
            if (!reward && (!PaivaPack.config().chestValue || !CHESTS.contains(title) && Storage.page(title) == null && !MINION.matcher(title).matches() && !Storage.sack(title))) return;
            Market.prices(); // já vai buscando
            screen = chest;
            text = "";
            list = List.of();
            int[] ticks = {0};
            ScreenEvents.afterTick(opened).register(s -> {
                if (ticks[0]++ % 10 == 0) text = reward ? profitText(chest) : total(chest);
            });
            ScreenEvents.remove(opened).register(s -> {
                if (screen != s) return; // outro baú já tomou o lugar
                screen = null;
                list = List.of();
            });
        });
    }

    private static String total(ContainerScreen chest) {
        Prices now = Market.prices();
        if (now == null) return "";
        double sum = 0;
        boolean minion = MINION.matcher(Texts.plain(chest.getTitle())).matches();
        boolean sack = Storage.sack(Texts.plain(chest.getTitle()));
        boolean shards = Texts.plain(chest.getTitle()).endsWith("Hunting Box");
        Map<String, double[]> each = new HashMap<>();
        for (Slot slot : chest.getMenu().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem() || minion && MINION_PARTS.contains(slot.index)) continue;
            long amount = sack ? Storage.stored(SkyBlockItem.lore(slot.getItem())) : slot.getItem().getCount();
            double worth = now.of(SkyBlockItem.priceKey(slot.getItem())) * amount;
            if (shards) {
                Attributes.Held held = Attributes.held(Texts.plain(slot.getItem().getHoverName()), SkyBlockItem.lore(slot.getItem()));
                amount = held == null ? 0 : held.owned();
                worth = held == null ? 0 : now.of(held.shard().id()) * amount;
            }
            sum += worth;
            if (worth <= 0 || !PaivaPack.config().valueList || minion && PaivaPack.config().minionProfit) continue; // o painel do minion fica nesse lugar
            double[] all = each.computeIfAbsent(Texts.plain(slot.getItem().getHoverName()).strip(), k -> new double[2]);
            all[0] += amount;
            all[1] += worth;
        }
        list = each.entrySet().stream().sorted((a, b) -> Double.compare(b.getValue()[1], a.getValue()[1])).limit(LISTED)
                .map(e -> new String[] {(e.getValue()[0] > 1 ? (long) e.getValue()[0] + " " : "") + e.getKey(), Prices.format(e.getValue()[1])}).toList();
        return sum > 0 ? t("Vale ", "Worth ") + Prices.format(sum) : "";
    }

    /** Baú de fim de dungeon: o que ele vale menos o que custa abrir. */
    private static String profitText(ContainerScreen chest) {
        return Market.prices() == null ? "" : t("Lucro ", "Profit ") + MenuHelp.coins(profit(chest.getMenu().slots));
    }

    static double profit(List<Slot> slots) {
        Prices now = Market.prices();
        if (now == null) return 0;
        double sum = 0;
        for (Slot slot : slots) {
            if (slot.container instanceof Inventory || !slot.hasItem()) continue;
            String key = SkyBlockItem.priceKey(slot.getItem());
            String name = Texts.plain(slot.getItem().getHoverName());
            if (key != null) sum += now.of(key) * slot.getItem().getCount();
            else if (name.contains(" Essence")) sum += DungeonChest.worth(name, now);
            else if (name.equals("Open Reward Chest")) sum -= DungeonChest.cost(SkyBlockItem.lore(slot.getItem()));
        }
        return sum;
    }

    /** Na linha "Inventory", que tem espaço livre à direita. A origem é o canto do baú. */
    public static void draw(GuiGraphicsExtractor g, AbstractContainerScreen<?> drawn) {
        if (drawn != screen || text.isEmpty()) return;
        ContainerScreenAccessor at = (ContainerScreenAccessor) drawn;
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        Type type = Style.VALUE.at(Ink.scale());
        ink.start();
        ink.text(type, text, (at.paivapack$width() - 8) * gui - type.width(text), (at.paivapack$height() - 86) * gui, 0xFF2B2B2B);
        // A lista fica à esquerda do baú, sem fundo, com o valor colado nele
        float y = 14 * gui;
        for (String[] line : list) {
            float right = -10 * gui;
            ink.shaded(type, line[1], right - type.width(line[1]), y, Colors.argb(1, Colors.WHITE));
            right -= type.width(line[1]) + 10 * Ink.scale();
            ink.shaded(type, line[0], right - type.width(line[0]), y, Colors.argb(1, Colors.DIM));
            y += 22 * Ink.scale();
        }
        ink.show(g);
    }

    /** A lista está na tela, no lugar dos painéis da esquerda. */
    public static boolean listing() { return screen != null && !list.isEmpty() && Minecraft.getInstance().gui.screen() == screen; }

    /** O nome do que mais vale no baú, ou vazio. */
    public static String top() { return list.isEmpty() ? "" : list.getFirst()[0]; }

    /** O texto que está na tela. */
    public static String shown() { return screen == null ? "" : text; }
}
