package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Enchants;
import com.exemplo.paivapack.core.FishingText;
import com.exemplo.paivapack.core.HotmCost;
import com.exemplo.paivapack.core.ItemFacts;
import com.exemplo.paivapack.core.ItemNames;
import com.exemplo.paivapack.core.ItemValue;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.RiftText;
import com.exemplo.paivapack.core.Roman;
import com.exemplo.paivapack.core.ShopDeal;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Rift;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** Linhas a mais na descrição dos itens. O jogo pede a descrição a cada quadro, então a última fica guardada. */
public final class Tooltips {
    private static final int GOLD = 0xFFD58A;
    private static final String MASTER = "➊➋➌➍➎";
    /** Contadores que alguns encantamentos guardam no item. */
    private static final Map<String, String> COUNTERS = Map.of("farmed_cultivating", "Cultivating", "expertise_kills", "Expertise",
            "compact_blocks", "Compact", "champion_combat_xp", "Champion", "hecatomb_s_runs", "Hecatomb", "toxophilite_combat_xp", "Toxophilite");

    private static ItemStack known;
    private static int count;
    private static Prices with;
    private static boolean english;
    private static List<Row> more = List.of();
    /** O item da última descrição e o que vai no rodapé dela. */
    private static ItemStack footed = ItemStack.EMPTY;
    private static List<Row> foot = List.of();
    private static final ItemFooter footer = new ItemFooter();
    /** Na ordem em que aparecem. */
    private static List<Swap> swap = List.of();

    private record Swap(Component from, Component to) { }

    private Tooltips() { }

    public static void register() {
        ItemTooltipCallback.EVENT.register((item, context, type, lines) -> {
            Config c = PaivaPack.config();
            if (!SkyBlock.active() || item.isEmpty() || !(c.itemPrice || c.itemInfo || c.enchantColors || c.partyFinder || c.museum || c.masterStars || c.petNames || c.coflPrices || c.trophyValue || c.shopDeals || c.hotmCosts || c.itemCompare || c.missingEnchants)) return;
            Prices now = c.itemPrice || c.enchantColors ? Market.prices() : null;
            if (item != known || item.getCount() != count || now != with || english != com.exemplo.paivapack.core.Words.english()) {
                known = item;
                count = item.getCount();
                with = now;
                english = com.exemplo.paivapack.core.Words.english();
                more = more(item, now, c);
                swap = c.enchantColors && now != null ? swaps(item, now) : List.of();
            }
            recolor(lines);
            if (c.masterStars && !lines.isEmpty()) lines.set(0, stars(lines.getFirst()));
            if (c.petNames) lines.removeIf(l -> Texts.plain(l).endsWith("Pet Candy Used"));
            List<Row> rows = more;
            List<Row> cofl = c.coflPrices && SkyBlockItem.isReal(item) ? CoflPrices.lines(item) : List.of();
            if (!cofl.isEmpty()) {
                rows = new ArrayList<>(more);
                rows.addAll(cofl);
            }
            if (Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?>) {
                footed = item;
                foot = rows;
            } else {
                for (Row r : rows) lines.add(text(r)); // nas telas do mod a descrição é só texto
            }
        });
    }

    private static Component text(Row r) {
        if (r.value().isEmpty()) return Component.literal(r.label()).withColor(r.color());
        return Component.literal(r.label() + "  ").withColor(Colors.DIM).append(Component.literal(r.value()).withColor(r.color()));
    }

    /** O que o rodapé diz sobre este item. */
    public static List<Row> foot(ItemStack item) { return item == footed && SkyBlock.active() ? foot : List.of(); }

    /** O desenho do rodapé, ou nulo se não há nada a dizer. */
    public static ClientTooltipComponent footer(ItemStack item) {
        List<Row> rows = foot(item);
        return rows.isEmpty() ? null : footer.with(rows);
    }

    /** O jogo cria linhas novas a cada vez, então elas são achadas pelo conteúdo, só até a última trocada. */
    private static void recolor(List<Component> lines) {
        int at = 0;
        for (Swap s : swap) {
            while (at < lines.size() && !lines.get(at).equals(s.from)) at++;
            if (at == lines.size()) return;
            lines.set(at++, s.to);
        }
    }

    /** As estrelas mestre como eram antes: as primeiras em vermelho, no lugar do número do fim. */
    private static Component stars(Component name) {
        String text = Texts.plain(name);
        int master = MASTER.indexOf(text.isEmpty() ? ' ' : text.charAt(text.length() - 1)) + 1;
        if (master == 0) return name;
        MutableComponent fresh = Component.empty();
        int[] left = {master};
        name.visit((style, part) -> {
            for (String piece : part.replace("" + MASTER.charAt(master - 1), "").split("(?=✪)|(?<=✪)")) {
                boolean red = piece.equals("✪") && left[0]-- > 0;
                fresh.append(Component.literal(piece).withStyle(red ? style.withColor(ChatFormatting.RED) : style));
            }
            return Optional.empty();
        }, Style.EMPTY);
        return fresh;
    }

    /** Uma opção mudou: refaz na próxima vez. */
    public static void forget() { known = null; }

    private static List<Row> more(ItemStack item, Prices prices, Config c) {
        List<Row> rows = new ArrayList<>();
        CompoundTag tag = SkyBlockItem.tag(item);
        String id = tag.getStringOr("id", "");
        if (c.shopDeals && prices != null) deal(rows, item);
        if (id.isEmpty()) {
            if (c.hotmCosts) powder(rows, item);
            if (c.shardMenus) shard(rows, item, prices);
            String missing = c.partyFinder && Texts.plain(item.getHoverName()).endsWith("'s Party") ? MenuHelp.missing(SkyBlockItem.lore(item)) : null;
            if (missing != null) rows.add(Row.text(missing, GOLD));
            return rows;
        }
        if (c.itemInfo) facts(rows, item, tag);
        if (c.shardMenus) shard(rows, item, prices);
        int fillets = c.trophyValue ? FishingText.fillets(Texts.plain(item.getHoverName())) : 0;
        if (fillets > 0) rows.add(row("Magmafish", fillets * item.getCount() + "", GOLD));
        if (c.museum) {
            Boolean donated = MuseumMemory.donated(Texts.plain(item.getHoverName()));
            if (donated != null && !donated) rows.add(Row.text(t("Falta doar ao museu", "Not donated to the museum yet"), GOLD));
        }
        if (c.missingEnchants) missing(rows, item, tag);
        rows.addAll(ItemHover.changes(item));
        if (c.itemPrice && prices != null) prices(rows, item, tag, id, prices);
        return rows;
    }

    /** O que uma compra rende por unidade da moeda da loja. */
    private static void deal(List<Row> rows, ItemStack item) {
        ShopDeal deal = SeasonMenus.deal(item);
        if (deal == null) return;
        rows.add(row(t("Lucro por ", "Profit per ") + deal.currency(), Prices.format(deal.each()), deal.each() > 0 ? Colors.READY : Colors.DANGER));
    }

    /** O pó já gasto e o que falta em uma melhoria da montanha. */
    private static void powder(List<Row> rows, ItemStack item) {
        HotmCost.Cost cost = HotmCost.of(Texts.plain(item.getHoverName()), SkyBlockItem.lore(item));
        if (cost == null) return;
        if (cost.spent() > 0) rows.add(row(t("Pó já gasto", "Powder spent"), Prices.format(cost.spent()), Colors.WHITE));
        if (cost.left() > 0) rows.add(row(t("Até o nível ", "To level ") + cost.max(), Prices.format(cost.left()), GOLD));
        int ten = Math.min(cost.max(), cost.level() + 10);
        if (cost.level() + 10 < cost.max()) rows.add(row(t("Próximos 10 níveis", "Next 10 levels"), Prices.format(HotmCost.between(Texts.plain(item.getHoverName()).strip(), cost.level(), ten)), Colors.WHITE));
    }

    /** Quantos shards faltam para o atributo chegar ao máximo, e quanto custam. */
    private static void shard(List<Row> rows, ItemStack item, Prices prices) {
        Attributes.Held held = Attributes.held(Texts.plain(item.getHoverName()), SkyBlockItem.lore(item));
        int left = held == null ? 0 : Attributes.left(held);
        if (left == 0) return;
        double each = prices == null ? 0 : prices.buy(held.shard().id());
        rows.add(row(t("Até o nível 10", "To level 10"), left + " shards" + (each > 0 ? " (" + Prices.format(left * each) + ")" : ""), Colors.WHITE));
    }

    private static void facts(List<Row> rows, ItemStack item, CompoundTag tag) {
        int boost = tag.getIntOr("baseStatBoostPercentage", 0);
        if (boost > 0) {
            rows.add(row(t("Qualidade", "Quality"), ItemFacts.quality(boost, tag.contains("item_tier") ? tag.getIntOr("item_tier", 0) : -1),
                    boost >= 50 ? Colors.READY : Colors.WHITE));
        }
        COUNTERS.forEach((key, name) -> {
            double n = tag.getDoubleOr(key, 0);
            if (n > 0) rows.add(row(name, Prices.format(n), Colors.WHITE));
        });
        int endermen = tag.getIntOr("eman_kills", 0);
        if (endermen > 0) {
            int next = SmallText.nextKills(endermen);
            rows.add(row("Endermen", next == 0 ? "" + endermen : endermen + " / " + next, next == 0 ? Colors.READY : Colors.WHITE));
        }
        compactor(rows, tag);
        String day = ItemFacts.date(tag.getStringOr("timestamp", ""), tag.getLongOr("timestamp", 0));
        if (day != null) rows.add(row(t("Obtido em", "Obtained on"), day, Colors.WHITE));
    }

    private static void missing(List<Row> rows, ItemStack item, CompoundTag tag) {
        List<String> lore = SkyBlockItem.lore(item);
        if (lore.isEmpty()) return;
        String type = lore.getLast().replaceAll("^[a-z] | [a-z]$", "").strip().replaceFirst("^(?:VERY SPECIAL|[A-Z]+) ", "");
        List<String> left = Enchants.missing(type, tag.getCompoundOrEmpty("enchantments").keySet());
        if (left.isEmpty()) return;
        if (!Minecraft.getInstance().hasShiftDown()) {
            rows.add(row(t("Encantamentos que faltam (Shift)", "Missing enchantments (Shift)"), "" + left.size(), Colors.WHITE));
            return;
        }
        rows.add(Row.text(t("Encantamentos que faltam", "Missing enchantments"), Colors.DIM));
        StringBuilder line = new StringBuilder();
        for (String id : left) {
            String name = ItemNames.enchant(id);
            if (line.length() + name.length() > 44) {
                rows.add(Row.text(line.toString(), Colors.WHITE));
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : ", ").append(name);
        }
        rows.add(Row.text(line.toString(), Colors.WHITE));
    }

    /** O que um Personal Compactor ou Deletor está guardando. */
    private static void compactor(List<Row> rows, CompoundTag tag) {
        List<String> names = new ArrayList<>();
        for (String key : tag.keySet()) if (key.startsWith("personal_compact_") || key.startsWith("personal_deletor_")) names.add(ItemDrawer.name(tag.getStringOr(key, "")));
        if (!names.isEmpty()) rows.add(row(t("Dentro", "Inside"), String.join(", ", names), Colors.WHITE));
    }

    private static void prices(List<Row> rows, ItemStack item, CompoundTag tag, String id, Prices prices) {
        String key = SkyBlockItem.priceKey(item);
        int n = item.getCount();
        double sell = prices.of(key);
        double buy = prices.buy(key);
        if (prices.bazaar(key == null ? "" : key)) {
            rows.add(Row.big(t("Vender no Bazar", "Sell on Bazaar"), Prices.format(sell * n), Colors.WHITE));
            rows.add(Row.big(t("Comprar", "Buy"), Prices.format(buy * n), Colors.DIM));
            if (n > 1) rows.add(row(t("Cada um", "Each"), Prices.format(sell) + " / " + Prices.format(buy), Colors.WHITE));
        } else if (sell > 0) {
            rows.add(Row.big(t("Menor leilão", "Lowest BIN"), Prices.format(sell * n), Colors.WHITE));
            if (n > 1) rows.add(row(t("Cada um", "Each"), Prices.format(sell), Colors.WHITE));
        }
        double motes = Rift.here() && PaivaPack.config().motesPrice ? ItemDrawer.motes(id) : 0;
        if (motes > 0) rows.add(row("Motes", Prices.format(RiftText.price(motes, Notes.book().get("rift.burgers")) * n), Colors.MYTHIC));
        double npc = Market.npc(id);
        // O NPC só chama atenção se é por ali que se vende melhor
        if (npc > 0) rows.add(row(npc > sell && sell > 0 ? t("NPC paga mais", "NPC pays more") : "NPC", Prices.format(npc * n), npc > sell ? Colors.READY : Colors.WHITE));
        List<ItemValue.Part> parts = SkyBlockItem.parts(item, prices);
        double full = ItemValue.sum(parts);
        if (parts.size() > 1 && full > buy * 1.03) rows.add(row(t("Com tudo que foi posto", "With everything applied"), Prices.format(full), GOLD));
    }

    private static Row row(String label, String value, int color) { return Row.of(label, value, color); }

    /** O encantamento que já está no maior nível fica dourado. */
    private static List<Swap> swaps(ItemStack item, Prices prices) {
        ItemLore lore = item.get(DataComponents.LORE);
        CompoundTag enchants = SkyBlockItem.tag(item).getCompoundOrEmpty("enchantments");
        if (lore == null || enchants.isEmpty()) return List.of();
        List<String> maxed = new ArrayList<>();
        for (String name : enchants.keySet()) {
            int top = prices.highest(name);
            if (top > 1 && enchants.getIntOr(name, 0) >= top) maxed.add(name.replaceFirst("^ultimate_", "").replace('_', ' '));
        }
        if (maxed.isEmpty()) return List.of();
        List<Swap> swaps = new ArrayList<>();
        for (Component line : lore.styledLines()) {
            MutableComponent fresh = Component.empty().withStyle(line.getStyle());
            boolean[] changed = {false};
            line.visit((style, text) -> {
                for (String part : text.split("(?<=, )")) { // às vezes a linha inteira vem em um pedaço só
                    String clean = part.strip().replaceAll(",$", "");
                    int space = clean.lastIndexOf(' ');
                    boolean top = space > 0 && Roman.last(clean) > 0
                            && maxed.contains(clean.substring(0, space).toLowerCase(Locale.ROOT).replace("ultimate ", "").replace('-', ' '));
                    changed[0] |= top;
                    fresh.append(Component.literal(part).withStyle(top ? style.withColor(GOLD) : style));
                }
                return java.util.Optional.empty();
            }, net.minecraft.network.chat.Style.EMPTY);
            if (changed[0]) swaps.add(new Swap(line, fresh));
        }
        return swaps;
    }
}
