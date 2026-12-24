package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DnaBoard;
import com.exemplo.paivapack.core.GardenText;
import com.exemplo.paivapack.core.SeasonText;
import com.exemplo.paivapack.core.ShopDeal;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Greenhouse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Menus de eventos, da estufa e das lojas que não cobram em moedas. */
final class SeasonMenus {
    private static final Pattern PLAYING = Pattern.compile("Now Playing: (.+)");
    private static final int[] DNA = {0xFF5555, 0xFFFF55, 0x5555FF, 0x55FF55};
    private static final int GOLD = 0xFFD58A;
    private static final int BEST = 3;

    private SeasonMenus() { }

    static void register(Config c) {
        SlotMarks.add(title -> c.dnaHelp && title.endsWith(" DNA") ? SeasonMenus::dna : null);
        SlotMarks.add(title -> c.greenhouse && title.equals("Crop Diagnostics") ? SeasonMenus::diagnostics : null);
        SlotMarks.add(title -> c.sprays && title.equals("Stereo Harmony") ? SeasonMenus::vinyls : null);
        SlotMarks.add(title -> c.carnival && title.equals("Carnival Goals") ? SeasonMenus::goals : null);
        SlotMarks.add(title -> c.yearEvents && title.equals("Witches Stew") ? SeasonMenus::stews : null);
        SlotMarks.add(title -> c.shopDeals ? new Shop() : null);
    }

    private static boolean mine(Slot s) { return s.container instanceof Inventory; }

    private static String name(Slot s) { return Texts.plain(s.getItem().getHoverName()).strip(); }

    // ---- DNA

    private static int color(ItemStack item) {
        for (Component part : item.getHoverName().toFlatList()) {
            TextColor color = part.getStyle().getColor();
            for (int i = 0; color != null && i < DNA.length; i++) if (color.getValue() == DNA[i]) return i;
        }
        return -1;
    }

    /** Marca só a próxima troca; as outras vêm depois dela. */
    private static List<Mark> dna(List<Slot> slots) {
        int[][] board = new int[DnaBoard.COLUMNS][DnaBoard.ROWS];
        for (int column = 0; column < DnaBoard.COLUMNS; column++) for (int row = 0; row < DnaBoard.ROWS; row++) {
            Slot s = slots.get(9 * (row + 1) + column);
            board[column][row] = mine(s) || !name(s).equals("DNA") ? -1 : color(s.getItem());
        }
        List<int[]> swaps = DnaBoard.solve(board);
        if (swaps == null || swaps.isEmpty()) return List.of();
        int[] next = swaps.getFirst();
        String left = "" + swaps.size();
        return List.of(Mark.text(9 * (next[1] + 1) + next[0], left, Colors.READY, 0.9), Mark.of(9 * (next[2] + 1) + next[0], Colors.READY, 0.9));
    }

    // ---- estufa

    private static List<Mark> diagnostics(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (mine(s) || !s.hasItem()) continue;
            List<String> lore = SkyBlockItem.lore(s.getItem());
            long left = GardenText.stage(lore);
            if (left >= 0) Notes.book().set("greenhouse", System.currentTimeMillis() + left);
            for (String line : lore) {
                if (line.startsWith("Status: ")) marks.add(Mark.of(s.index, line.contains("Harvestable") ? Colors.READY : Colors.DANGER, 0.7));
                else if (line.startsWith("This crop has enough water") || line.startsWith("This crop doesn't need water")) marks.add(Mark.of(s.index, Colors.READY, 0.6));
                else if (line.startsWith("This crop needs") && line.contains("water")) marks.add(Mark.of(s.index, Colors.DANGER, 0.7));
            }
        }
        return marks;
    }

    /** O disco que chama a praga da planta que está sendo colhida; dourado se já toca. */
    private static List<Mark> vinyls(List<Slot> slots) {
        GardenText.Pest want = GardenText.pest(Greenhouse.crop() == null ? "" : Greenhouse.crop());
        String playing = "";
        for (Slot s : slots) if (!mine(s) && s.hasItem()) for (String line : SkyBlockItem.lore(s.getItem())) {
            Matcher m = PLAYING.matcher(line.strip());
            if (m.matches()) playing = m.group(1);
        }
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            GardenText.Pest pest = mine(s) || !s.hasItem() ? null : GardenText.vinyl(name(s));
            if (pest == null) continue;
            if (playing.startsWith(pest.vinyl())) marks.add(Mark.of(s.index, GOLD, 0.8));
            else if (pest.equals(want)) marks.add(Mark.of(s.index, Colors.READY, 0.8));
        }
        return marks;
    }

    // ---- eventos

    private static List<Mark> goals(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            List<String> lore = mine(s) || !s.hasItem() ? List.of() : SkyBlockItem.lore(s.getItem());
            if (lore.isEmpty()) continue;
            String last = lore.getLast().strip();
            if (last.equals("COMPLETE")) marks.add(Mark.of(s.index, Colors.READY, 0.5));
            else if (last.equals("INCOMPLETE")) marks.add(Mark.of(s.index, GOLD, 0.7));
        }
        return marks;
    }

    /** Verde quando o ingrediente já está no inventário. */
    private static List<Mark> stews(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            var need = mine(s) || !s.hasItem() ? null : SeasonText.stew(SkyBlockItem.lore(s.getItem()));
            if (need == null) continue;
            int have = MenuNotes.have(need.getKey());
            marks.add(Mark.text(s.index, have >= need.getValue() ? "" : have + "/" + need.getValue(), have >= need.getValue() ? Colors.READY : Colors.WHITE, have >= need.getValue() ? 0.8 : 0.3));
        }
        return marks;
    }

    // ---- lojas

    /** Quanto rende o que a loja vende, para a descrição e para as marcas. */
    static ShopDeal deal(ItemStack item) {
        List<String> lore = SkyBlockItem.lore(item);
        if (!lore.contains("Cost")) return null;
        String id = SkyBlockItem.priceKey(item);
        double sell = (id == null ? MenuNotes.named(Texts.plain(item.getHoverName())) : MenuNotes.worth(id)) * item.getCount();
        return ShopDeal.of(lore, sell, MenuNotes::named);
    }

    /** As três compras que mais rendem por unidade da moeda da loja. */
    private static final class Shop implements SlotMarks.Source {
        private final Map<ItemStack, Optional<ShopDeal>> known = new IdentityHashMap<>();
        private Object prices;

        @Override
        public List<Mark> look(List<Slot> slots) {
            Object now = Market.prices();
            if (now != prices || known.size() > 200) known.clear();
            prices = now;
            if (now == null) return List.of();
            Map<Integer, ShopDeal> deals = new HashMap<>();
            for (Slot s : slots) {
                if (mine(s)) break;
                if (s.hasItem()) known.computeIfAbsent(s.getItem(), i -> Optional.ofNullable(deal(i))).ifPresent(d -> { if (d.each() > 0) deals.put(s.index, d); });
            }
            if (deals.size() < 2) return List.of();
            List<Mark> marks = new ArrayList<>();
            List<Map.Entry<Integer, ShopDeal>> best = deals.entrySet().stream().sorted(Comparator.comparingDouble(e -> -e.getValue().each())).limit(BEST).toList();
            for (int i = 0; i < best.size(); i++) marks.add(new Mark(best.get(i).getKey(), "", "" + (i + 1), Colors.READY, i == 0 ? 0.8 : 0.35, null));
            return marks;
        }
    }
}
