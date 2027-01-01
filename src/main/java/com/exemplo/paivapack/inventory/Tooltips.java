package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.ShardSell;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stars;
import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.chat.ChatHelp;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.CraftShare;
import com.exemplo.paivapack.core.Enchants;
import com.exemplo.paivapack.core.FishingText;
import com.exemplo.paivapack.core.ItemFacts;
import com.exemplo.paivapack.core.PaidBook;
import com.exemplo.paivapack.core.Uses;
import com.exemplo.paivapack.core.Cofl;
import com.exemplo.paivapack.core.BinPrice;
import com.exemplo.paivapack.core.ItemNames;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.RawCost;
import com.exemplo.paivapack.core.Recipes;
import com.exemplo.paivapack.core.Salvage;
import com.exemplo.paivapack.core.RiftText;
import com.exemplo.paivapack.core.Roman;
import com.exemplo.paivapack.core.ShopDeal;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.ItemSheet.Cell;
import com.exemplo.paivapack.inventory.ItemSheet.Group;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Rift;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.ArrayList;
import java.util.HashMap;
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
    private static final String ESSENCE = "ESSENCE_";
    /** Mais que isto de materiais vira uma linha só. */
    private static final int MATERIALS = 9;
    private static final String MASTER = "➊➋➌➍➎";
    /** Contadores que alguns encantamentos guardam no item. */
    private static final Map<String, String> COUNTERS = Map.of("farmed_cultivating", "Cultivating", "expertise_kills", "Expertise",
            "compact_blocks", "Compact", "champion_combat_xp", "Champion", "hecatomb_s_runs", "Hecatomb", "toxophilite_combat_xp", "Toxophilite");

    private static ItemStack known;
    private static int count;
    private static Prices with;
    private static boolean english;
    /** Com Shift a descrição mostra mais: apertar com o mouse já em cima também conta. */
    private static boolean shift;
    private static ItemSheet sheet = ItemSheet.EMPTY;
    /** O que veio do SkyCofl já está dentro da folha. */
    private static List<Row> cofl = List.of();
    private static long minute;
    private static CraftShare share = CraftShare.NONE;
    private static boolean lists;
    /** O item da última descrição e o que vai no rodapé dela. */
    private static ItemStack footed = ItemStack.EMPTY;
    private static final ItemFooter footer = new ItemFooter();
    /** Na ordem em que aparecem. */
    private static List<Swap> swap = List.of();
    /** De quanto em quanto tempo o arco-íris anda, em milésimos de segundo. */
    private static final long STEP = 50;
    private static final long TURN = 3500;
    private static final float SPREAD = 0.028F;

    /** @param rainbow a cor deste pedaço muda letra por letra */
    private record Piece(String text, Style style, boolean rainbow) { }

    /** Uma linha da descrição e como ela fica pintada. */
    private static final class Swap {
        final Component from;
        final Style base;
        final List<Piece> pieces = new ArrayList<>();
        private Component to;
        private long at = -1;

        Swap(Component from) {
            this.from = from;
            this.base = from.getStyle();
        }

        Component to(long step) {
            if (step == at) return to;
            at = step;
            MutableComponent fresh = Component.empty().withStyle(base);
            int letter = 0;
            for (Piece p : pieces) {
                if (!p.rainbow) {
                    fresh.append(Component.literal(p.text).withStyle(p.style));
                    letter += p.text.length();
                    continue;
                }
                for (int i = 0; i < p.text.length(); i++, letter++) {
                    float hue = letter * SPREAD - step * STEP / (float) TURN;
                    fresh.append(Component.literal(p.text.substring(i, i + 1)).withStyle(p.style.withColor(java.awt.Color.HSBtoRGB(hue, 0.62F, 1) & 0xFFFFFF)));
                }
            }
            return to = fresh;
        }
    }

    private Tooltips() { }

    public static void register() {
        ItemTooltipCallback.EVENT.register((item, context, type, lines) -> {
            if (SkyBlock.active() && !item.isEmpty() && !lines.isEmpty()) {
                Config own = PaivaPack.config();
                if (own.safariNames && !own.critterNames.isEmpty()) lines.replaceAll(ChatHelp::named);
                if (own.skillOver) SkillTips.write(lines);
            }
            Config c = PaivaPack.config();
            if (!SkyBlock.active() || item.isEmpty() || Untouched.open() || !(c.shardSell || c.itemPrice || c.slowSale || c.priceHours || c.goalDelay || c.craftKeep || c.beginnerTips || c.paidPrice || c.salvageValue || c.starCost || c.itemInfo || c.enchantColors || c.partyFinder || c.museum || c.masterStars || c.petNames || c.coflPrices || c.trophyValue || c.shopDeals || c.itemCompare || c.missingEnchants || c.averagePrice || c.craftCost)) return;
            Prices now = c.itemPrice || c.slowSale || c.priceHours || c.goalDelay || c.averagePrice || c.craftCost || c.salvageValue || c.starCost || c.enchantColors || c.missingEnchants ? Market.prices() : null;
            boolean held = (c.missingEnchants || c.craftCost) && Minecraft.getInstance().hasShiftDown();
            List<Row> sales = c.coflPrices && SkyBlockItem.isReal(item) ? CoflPrices.lines(item) : List.of();
            long age = now == null ? 0 : Market.minutes();
            CraftShare kept = c.craftGoals && c.craftKeep ? Crafting.share() : CraftShare.NONE;
            if (kept != share || held != shift || item != known || item.getCount() != count || now != with || age != minute || sales != cofl || english != com.exemplo.paivapack.core.Words.english()) {
                known = item;
                shift = held;
                share = kept;
                count = item.getCount();
                with = now;
                minute = age;
                cofl = sales;
                english = com.exemplo.paivapack.core.Words.english();
                sheet = sheet(item, now, c);
                swap = c.enchantColors ? swaps(item, now) : List.of();
            }
            recolor(lines, c.enchantMotion ? System.currentTimeMillis() % TURN / STEP : 0);
            if (c.masterStars && !lines.isEmpty()) lines.set(0, stars(lines.getFirst()));
            if (c.petNames) lines.removeIf(l -> Texts.plain(l).endsWith("Pet Candy Used"));
            if (Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?>) footed = item;
            else for (Row r : sheet.rows()) lines.add(text(r)); // nas telas do mod a descrição é só texto
        });
    }

    private static Component text(Row r) {
        if (r.value().isEmpty()) return Component.literal(r.label()).withColor(r.color());
        return Component.literal(r.label() + "  ").withColor(Colors.DIM).append(Component.literal(r.value()).withColor(r.color()));
    }

    /** O que o rodapé diz sobre este item. */
    public static List<Row> foot(ItemStack item) { return item == footed && SkyBlock.active() ? sheet.rows() : List.of(); }

    /** Se o que está à vista são as listas que o Shift abre. */
    static boolean listing(ItemStack item) { return item == footed && lists; }

    /** A altura do rodapé, em medidas da interface. */
    static int footTall() { return footer.getHeight(null); }

    /** O desenho do rodapé, ou nulo se não há nada a dizer. */
    public static ClientTooltipComponent footer(ItemStack item) {
        return item != footed || !SkyBlock.active() || sheet.isEmpty() ? null : footer.with(sheet);
    }

    /** O jogo cria linhas novas a cada vez, então elas são achadas pelo conteúdo, só até a última trocada. */
    private static void recolor(List<Component> lines, long step) {
        int at = 0;
        for (Swap s : swap) {
            while (at < lines.size() && !lines.get(at).equals(s.from)) at++;
            if (at == lines.size()) return;
            lines.set(at++, s.to(step));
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

    private static ItemSheet sheet(ItemStack item, Prices prices, Config c) {
        lists = false;
        List<Cell> cells = new ArrayList<>();
        List<Group> groups = new ArrayList<>();
        List<Row> rows = new ArrayList<>();
        CompoundTag tag = SkyBlockItem.tag(item);
        String id = tag.getStringOr("id", "");
        if (c.shopDeals && prices != null) deal(rows, item);
        if (id.isEmpty()) {
            List<Row> worth = new ArrayList<>();
            String key = prices == null || !(Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen) ? null : SkyBlockItem.menuKey(item);
            if (key != null) {
                prices(cells, worth, rows, item, key, key, prices, c.craftCost ? Market.costs().of(key, item.getCount()) : null, c);
                if (!worth.isEmpty()) groups.add(Group.of(t("Mercado", "Market"), worth));
            }
            if (key != null) Crafting.kept(rows, key);
            if (c.shardSell) sell(rows, item);
        if (c.shardMenus) shard(rows, item, prices);
            String missing = c.partyFinder && Texts.plain(item.getHoverName()).endsWith("'s Party") ? MenuHelp.missing(SkyBlockItem.lore(item)) : null;
            if (missing != null) rows.add(Row.text(missing, GOLD));
            if (!rows.isEmpty()) groups.add(Group.of("", rows));
            return cells.isEmpty() && groups.isEmpty() ? ItemSheet.EMPTY : new ItemSheet(List.copyOf(cells), List.copyOf(groups), "", fresh(cells));
        }
        RawCost.Cost craft = null;
        List<Row> market = new ArrayList<>();
        if (prices != null) {
            craft = c.craftCost ? Market.costs().of(SkyBlockItem.priceKey(item), item.getCount()) : null;
            prices(cells, market, rows, item, id, SkyBlockItem.priceKey(item), prices, craft, c);
            if (c.itemPrice && cells.isEmpty() && market.isEmpty() && cofl.isEmpty() && !id.equals("SKYBLOCK_MENU") && SkyBlockItem.lore(item).stream().noneMatch(l -> l.contains("Soulbound"))) {
                market.add(Row.text(t("Ninguém vendendo agora", "Nobody is selling it now"), Colors.DIM));
            }
        }
        if (shift) { // com Shift ficam só as listas, para caberem na tela
            if (craft != null) groups.add(materials(craft));
            if (c.missingEnchants) enchants(groups, item, tag, prices);
            lists = !groups.isEmpty();
            if (lists) return new ItemSheet(List.copyOf(cells), List.copyOf(groups), "", "");
        }
        market.addAll(cofl);
        if (!market.isEmpty()) groups.add(Group.of(t("Mercado", "Market"), market));
        Crafting.kept(rows, id);
        if (c.starCost && prices != null) stars(rows, tag, id, prices);
        if (c.salvageValue && prices != null) salvage(rows, item, tag, id, prices);
        paid(rows, item, prices);
        if (c.beginnerTips) beginner(groups, item, id, prices);
        if (c.itemInfo) facts(rows, item, tag);
        if (c.shardSell) sell(rows, item);
        if (c.shardMenus) shard(rows, item, prices);
        int fillets = c.trophyValue ? FishingText.fillets(Texts.plain(item.getHoverName())) : 0;
        if (fillets > 0) rows.add(row("Magmafish", fillets * item.getCount() + "", GOLD));
        if (c.museum) {
            Boolean donated = MuseumMemory.donated(Texts.plain(item.getHoverName()));
            if (donated != null && !donated) rows.add(Row.text(t("Falta doar ao museu", "Not donated to the museum yet"), GOLD));
        }
        if (!rows.isEmpty()) groups.add(Group.of(t("Este item", "This item"), rows));
        List<Row> changes = ItemHover.changes(item);
        if (!changes.isEmpty()) groups.add(Group.of(changes.getFirst().label(), changes.subList(1, changes.size())));
        boolean more = c.missingEnchants && enchants(groups, item, tag, prices);
        String hint = !more && craft == null ? "" : "Shift: " + (!more ? t("materiais do craft", "craft materials")
                : craft == null ? t("lista de encantamentos", "enchantment list") : t("materiais e encantamentos", "materials and enchantments"));
        return new ItemSheet(List.copyOf(cells), List.copyOf(groups), hint, fresh(cells));
    }

    private static String fresh(List<Cell> cells) {
        return cells.isEmpty() ? "" : minute == 0 ? t("Preços de agora", "Prices from now") : t("Preços de " + minute + " min atrás", "Prices from " + minute + " min ago");
    }

    /** O que comprar para fabricar, do mais caro para o mais barato. */
    private static Group materials(RawCost.Cost craft) {
        List<Row> rows = new ArrayList<>();
        int listed = craft.parts().size() > MATERIALS ? MATERIALS - 1 : craft.parts().size();
        double rest = 0;
        for (int i = 0; i < craft.parts().size(); i++) {
            RawCost.Part p = craft.parts().get(i);
            if (i >= listed) rest += p.coins();
            else if (p.id().equals(Recipes.COIN)) rows.add(row(t("Moedas", "Coins"), Prices.format(p.coins()), Colors.WHITE));
            else rows.add(row(amount(p.amount()) + "x " + ItemDrawer.name(p.id()), p.coins() > 0 ? Prices.format(p.coins()) : t("sem preço", "no price"), p.coins() > 0 ? Colors.WHITE : Colors.DANGER));
        }
        int hidden = craft.parts().size() - listed;
        if (hidden > 0) rows.add(row(t("Mais " + hidden + " materiais", hidden + " more materials"), Prices.format(rest), Colors.WHITE));
        return new Group(craft.forge() ? t("Materiais da forja", "Forge materials") : t("Materiais do craft", "Craft materials"), full(craft.coins()), rows, 1);
    }

    private static String amount(double n) { return n == Math.rint(n) ? full(n) : String.format(Locale.ROOT, "%.2f", n); }

    /** O número inteiro, com separador: "471.010.249". */
    private static String full(double n) { return String.format(english ? Locale.US : Locale.GERMANY, "%,d", Math.round(n)); }

    private static void stars(List<Row> rows, CompoundTag tag, String id, Prices prices) {
        Catalog.Entry known = ItemDrawer.catalog() == null ? null : ItemDrawer.catalog().get(id);
        if (known == null || known.stars().isEmpty()) return;
        int have = tag.getIntOr("upgrade_level", tag.getIntOr("dungeon_item_level", 0));
        int most = Stars.most(known.stars());
        if (have >= most) return;
        rows.add(row(t("Próxima estrela", "Next star"), cost(Stars.between(known.stars(), have, have + 1), prices), Colors.WHITE));
        if (most - have > 1) rows.add(row(t("As " + (most - have) + " que faltam", "All " + (most - have) + " left"), cost(Stars.between(known.stars(), have, most), prices), Colors.WHITE));
    }

    /** "150 Wither, 2 Heavy Pearl (1.2M)". */
    private static String cost(Map<String, Integer> need, Prices prices) {
        List<String> parts = new ArrayList<>();
        need.forEach((id, count) -> parts.add(SkyTime.number(count) + " " + (id.startsWith(ESSENCE) ? ItemNames.of(id.substring(ESSENCE.length())) : ItemDrawer.name(id))));
        double coins = Stars.coins(need, prices);
        return String.join(", ", parts) + (coins > 0 ? " (" + Prices.format(coins) + ")" : "");
    }

    /** Quanto o item vale desmanchado, em verde quando rende mais que vender. */
    private static void salvage(List<Row> rows, ItemStack item, CompoundTag tag, String id, Prices prices) {
        Salvage.Essence essence = Salvage.of(ItemDrawer.name(id), tag.getIntOr("baseStatBoostPercentage", 0), Math.min(5, tag.getIntOr("upgrade_level", 0)));
        if (essence == null) return;
        double worth = prices.of(essence.id()) * essence.amount();
        double sale = prices.of(SkyBlockItem.priceKey(item));
        rows.add(row(t("Desmanchar", "Salvage"), essence.amount() + " " + essence.name() + (worth > 0 ? " (" + Prices.format(worth) + ")" : ""),
                worth > 0 && worth > sale ? Colors.READY : Colors.WHITE));
    }

    /** O que uma compra rende por unidade da moeda da loja. */
    private static void deal(List<Row> rows, ItemStack item) {
        ShopDeal deal = SeasonMenus.deal(item);
        if (deal == null) return;
        rows.add(row(t("Lucro por ", "Profit per ") + deal.currency(), Prices.format(deal.each()), deal.each() > 0 ? Colors.READY : Colors.DANGER));
    }

    /** O que compensa fazer com os shards guardados: anunciar, com a estrela, ou vender na hora. */
    private static void sell(List<Row> rows, ItemStack item) {
        Attributes.Held held = Attributes.held(Texts.plain(item.getHoverName()), SkyBlockItem.lore(item));
        ShardSell.Advice a = held == null || Trade.alone() ? null : ShardSell.of(Market.prices(), held.shard().id(), held.shard().rarity(), held.owned());
        if (a == null) return;
        boolean offer = a.way() == ShardSell.Way.OFFER, now = a.way() == ShardSell.Way.INSTANT;
        if (a.offer() > 0) rows.add(row((offer ? "★ " : "") + t("Sell offer", "Sell offer"), Prices.format(a.offer()) + (Double.isInfinite(a.hours()) ? t(" (ninguém comprando)", " (nobody buying)") : " (" + wait(a.hours()) + ")"), offer ? GOLD : Colors.WHITE));
        rows.add(row("Instasell", a.instant() > 0 ? Prices.format(a.instant()) : t("ninguém querendo", "no buyers"), now ? Colors.READY : Colors.WHITE));
        rows.add(row(t("Compensa", "Worth it"), offer ? "sell offer, +" + Prices.format(a.offer() - a.instant()) : now ? "instasell" : t("virar essência", "salvage"), offer ? GOLD : Colors.READY));
    }

    private static String wait(double hours) { return hours < 1 ? t("menos de 1 h", "under 1h") : t("cerca de ", "about ") + Math.round(hours) + " h"; }

    /** Quantos shards faltam para o atributo chegar ao máximo, e quanto custam. */
    private static void shard(List<Row> rows, ItemStack item, Prices prices) {
        Attributes.Held held = Attributes.held(Texts.plain(item.getHoverName()), SkyBlockItem.lore(item));
        int left = held == null ? 0 : Attributes.left(held);
        if (left == 0) return;
        double each = prices == null ? 0 : prices.buy(held.shard().id());
        rows.add(row(t("Até o nível 10", "To level 10"), left + " shards" + (each > 0 ? " (" + Prices.format(left * each) + ")" : ""), Colors.WHITE));
    }

    /** De onde vem, para que serve e se vale guardar. */
    private static void beginner(List<Group> groups, ItemStack item, String id, Prices prices) {
        com.exemplo.paivapack.core.Catalog all = ItemDrawer.catalog();
        com.exemplo.paivapack.core.Catalog.Entry e = all == null ? null : all.get(id);
        if (e == null || id.equals("SKYBLOCK_MENU")) return;
        String key = SkyBlockItem.priceKey(item);
        double each = prices == null ? 0 : prices.of(key);
        List<String> uses = Uses.of(id);
        List<Row> rows = new ArrayList<>(List.of(row(t("Vem de", "Comes from"), Uses.source(prices != null && prices.bazaar(id), each > 0 && !prices.bazaar(id), e.crafted()), Colors.WHITE)));
        if (!uses.isEmpty()) rows.add(row(t("Fabrica", "Crafts"), ItemDrawer.name(uses.getFirst()) + (uses.size() > 1 ? t(" e mais ", " and ") + (uses.size() - 1) + t("", " more") : ""), Colors.WHITE));
        rows.add(row(t("Dica", "Tip"), Uses.advice(each * item.getCount(), e.npc() * item.getCount(), uses.size()), Colors.WHITE));
        groups.add(Group.of(t("Para quem está começando", "For beginners"), rows));
    }

    /** O preço da compra e o que sobraria vendendo agora pelo menor preço à venda. */
    private static void paid(List<Row> rows, ItemStack item, Prices prices) {
        PaidBook.Paid paid = Paid.of(item);
        if (paid == null) return;
        rows.add(row(t("Você pagou", "You paid"), Prices.format(paid.coins()) + ", " + Cofl.ago(paid.when(), System.currentTimeMillis()), Colors.WHITE));
        double now = prices == null ? 0 : AuctionDeals.fair(item, prices);
        if (now <= 0) return;
        double gain = BinPrice.left(now, false) - paid.coins();
        rows.add(row(t("Vendendo agora", "Selling now"), (gain < 0 ? "-" : "+") + Prices.format(Math.abs(gain)), gain < 0 ? Colors.DANGER : Colors.READY));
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

    /** Um resumo dos encantamentos ou, com Shift, a lista do que sobe e do que falta. @return se há o que listar */
    private static boolean enchants(List<Group> groups, ItemStack item, CompoundTag tag, Prices prices) {
        List<String> lore = SkyBlockItem.lore(item);
        CompoundTag had = tag.getCompoundOrEmpty("enchantments");
        if (lore.isEmpty() || had.isEmpty()) return false;
        Map<String, Integer> has = new HashMap<>();
        for (String id : had.keySet()) has.put(id, had.getIntOr(id, 0));
        String type = lore.getLast().replaceAll("^[a-z] | [a-z]$", "").strip().replaceFirst("^(?:VERY SPECIAL|[A-Z]+) ", "");
        List<Enchants.Step> left = Enchants.lacking(type, has, prices);
        if (left.isEmpty()) return false; // um livro, ou um tipo de item que não se conhece
        List<Enchants.Step> up = Enchants.raise(has, prices);
        if (shift) {
            if (!up.isEmpty()) groups.add(steps(t("Dá para subir", "Can go up"), up));
            groups.add(steps(t("Faltam", "Missing"), left));
            return true;
        }
        long top = has.entrySet().stream().filter(e -> Enchants.grade(e.getKey(), e.getValue(), prices) == Enchants.Grade.MAX).count();
        List<Row> rows = new ArrayList<>();
        if (!up.isEmpty()) rows.add(row(t("Dá para subir", "Can go up"), summary(up), Colors.WHITE));
        rows.add(row(t("Faltam", "Missing"), summary(left), Colors.WHITE));
        groups.add(new Group(t("Encantamentos", "Enchantments"), t(top + " de " + has.size() + " no máximo", top + " of " + has.size() + " maxed"), rows, 2));
        return true;
    }

    private static Group steps(String title, List<Enchants.Step> all) {
        List<Row> rows = new ArrayList<>();
        for (Enchants.Step step : all) {
            String name = step.id().equals("ultimate") ? t("Um ultimate", "An ultimate") : Enchants.name(step.id());
            String level = step.to() < 1 ? "" : step.from() > 0 ? " " + Roman.write(step.from()) + " → " + Roman.write(step.to()) : " " + Roman.write(step.to());
            rows.add(row(name + level, step.coins() > 0 ? Prices.format(step.coins()) : "-", step.coins() > 0 ? Colors.WHITE : Colors.DIM));
        }
        return new Group(title, summary(all), rows, all.size() > 6 ? 2 : 1);
    }

    /** "27 por 412M", e um + no fim quando algum não tem preço. */
    private static String summary(List<Enchants.Step> all) {
        double coins = all.stream().mapToDouble(Enchants.Step::coins).sum();
        boolean open = all.stream().anyMatch(s -> s.coins() <= 0);
        return coins <= 0 ? "" + all.size() : all.size() + t(" por ", " for ") + Prices.format(coins) + (open ? "+" : "");
    }

    /** O que um Personal Compactor ou Deletor está guardando. */
    private static void compactor(List<Row> rows, CompoundTag tag) {
        List<String> names = new ArrayList<>();
        for (String key : tag.keySet()) if (key.startsWith("personal_compact_") || key.startsWith("personal_deletor_")) names.add(ItemDrawer.name(tag.getStringOr(key, "")));
        if (!names.isEmpty()) rows.add(row(t("Dentro", "Inside"), String.join(", ", names), Colors.WHITE));
    }

    private static void prices(List<Cell> cells, List<Row> market, List<Row> own, ItemStack item, String id, String key, Prices prices, RawCost.Cost craft, Config c) {
        int n = item.getCount();
        boolean bazaar = key != null && prices.bazaar(key);
        double sell = prices.sell(key, n);
        double buy = prices.buy(key, n);
        if (c.itemPrice && bazaar) {
            cells.add(new Cell(t("Comprar agora", "Buy now"), Prices.format(buy), Colors.WHITE, each(buy, n), Colors.DIM));
            cells.add(new Cell(t("Vender agora", "Sell now"), Prices.format(sell), Colors.WHITE, each(sell, n), Colors.DIM));
        } else if (c.itemPrice && buy > 0) {
            cells.add(new Cell(t("Menor leilão", "Lowest BIN"), Prices.format(buy), Colors.WHITE, each(buy, n), Colors.DIM));
        }
        double usual = c.averagePrice ? prices.average(key) * n : 0;
        if (usual > 0) {
            double off = buy <= 0 ? 0 : (buy / usual - 1) * 100;
            String by = Math.abs(off) < 10 ? String.format(Locale.ROOT, "%.1f", Math.abs(off)) : "" + Math.round(Math.abs(off));
            String note = buy <= 0 ? "" : by.equals("0.0") ? t("agora está igual", "same right now") : off < 0 ? t("agora " + by + "% abaixo", by + "% below now") : t("agora " + by + "% acima", by + "% above now");
            cells.add(new Cell(t("Média 3 dias", "3-day average"), Prices.format(usual), Colors.WHITE, note, Math.abs(off) < 1 ? Colors.DIM : off < 0 ? Colors.READY : Colors.DANGER));
        }
        if (craft != null) {
            double saved = buy - craft.coins();
            String note = craft.unknown() > 0 ? t(craft.unknown() + " sem preço", craft.unknown() + " without price")
                    : buy <= 0 ? "" : saved >= 0 ? t("economiza ", "saves ") + Prices.format(saved) : Prices.format(-saved) + t(" mais caro", " more");
            cells.add(new Cell(craft.forge() ? t("Forjar", "Forge cost") : t("Craft", "Raw craft"), Prices.format(craft.coins()) + (craft.unknown() > 0 ? "+" : ""), Colors.WHITE,
                    note, craft.unknown() == 0 && buy > 0 && saved > 0 ? Colors.READY : Colors.DIM));
        }
        String hours = !c.priceHours || buy <= 0 ? "" : com.exemplo.paivapack.world.Paces.hours(buy);
        if (!hours.isEmpty()) market.add(row(t("No seu ritmo", "At your pace"), hours, Colors.WHITE));
        int late = c.goalDelay && c.coinGoals && buy > 0 ? Goals.delay(id, buy) : 0;
        if (late > 0) market.add(row(t("Atrasa sua meta", "Delays your goal"), Goals.when(late), Colors.WHITE));
        double day = c.slowSale && bazaar ? prices.slow(key, n) : -1;
        if (day >= 0) market.add(row(t("Quase não vende", "Barely sells"), day < 1 ? t("menos de 1 por dia", "under 1 a day") : "~" + Prices.format(Math.round(day)) + t(" por dia", " a day"), Colors.DANGER));
        if (!c.itemPrice) return;
        double motes = Rift.here() && c.motesPrice ? ItemDrawer.motes(id) : 0;
        if (motes > 0) market.add(row("Motes", Prices.format(RiftText.price(motes, Notes.book().get("rift.burgers")) * n), Colors.MYTHIC));
        double npc = Market.npc(id) * n;
        // O NPC só chama atenção se é por ali que se vende melhor
        if (npc > 0) market.add(row(npc > sell && sell > 0 ? t("NPC paga mais", "NPC pays more") : "NPC", Prices.format(npc), npc > sell ? Colors.READY : Colors.WHITE));
        double full = c.itemEstimate ? 0 : EstimatePanel.worth(item, prices); // ligado, o painel ao lado já mostra a conta inteira
        if (full > prices.buy(key) * 1.03) own.add(row(t("Com tudo que foi posto", "With everything applied"), Prices.format(full), GOLD));
    }

    private static String each(double coins, int n) { return n < 2 ? "" : Prices.format(coins / n) + t(" cada", " each"); }

    private static Row row(String label, String value, int color) { return Row.of(label, value, color); }

    /** Arco-íris no encantamento que já está no maior nível, dourado no que está a um passo dele, e o resto como o jogo mostra. */
    private static List<Swap> swaps(ItemStack item, Prices prices) {
        ItemLore lore = item.get(DataComponents.LORE);
        CompoundTag enchants = SkyBlockItem.tag(item).getCompoundOrEmpty("enchantments");
        if (lore == null || enchants.isEmpty()) return List.of();
        Map<String, Enchants.Grade> grades = new HashMap<>();
        for (String id : enchants.keySet()) {
            Enchants.Grade grade = Enchants.grade(id, enchants.getIntOr(id, 0), prices);
            if (grade != Enchants.Grade.LOW) grades.put(bare(Enchants.name(id)), grade);
        }
        if (grades.isEmpty()) return List.of();
        List<Swap> swaps = new ArrayList<>();
        for (Component line : lore.styledLines()) {
            Swap swap = new Swap(line);
            boolean[] changed = {false};
            line.visit((style, text) -> {
                for (String part : text.split("(?<=, )")) { // às vezes a linha inteira vem em um pedaço só
                    String clean = part.strip().replaceAll(",$", "");
                    int space = clean.lastIndexOf(' ');
                    Enchants.Grade grade = space < 1 || Roman.last(clean) < 1 ? null : grades.get(bare(clean.substring(0, space)));
                    changed[0] |= grade != null;
                    int end = grade == null ? part.length() : part.indexOf(clean) + clean.length(); // a vírgula fica como estava
                    swap.pieces.add(new Piece(part.substring(0, end), grade == Enchants.Grade.NEAR ? style.withColor(GOLD) : style, grade == Enchants.Grade.MAX));
                    if (end < part.length()) swap.pieces.add(new Piece(part.substring(end), style, false));
                }
                return Optional.empty();
            }, Style.EMPTY);
            if (changed[0]) swaps.add(swap);
        }
        return swaps;
    }

    private static String bare(String name) { return name.toLowerCase(Locale.ROOT).replace("ultimate ", "").replace('-', ' ').replace("'", ""); }
}
