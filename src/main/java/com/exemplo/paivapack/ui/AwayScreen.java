package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.AwayBook;
import com.exemplo.paivapack.core.ItemChange;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.inventory.Away;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.Stash;
import com.exemplo.paivapack.paint.Colors;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** O que mudou enquanto o jogador esteve fora: o preço das coisas dele, à esquerda, e o que o Hypixel alterou nos itens, à direita. */
public final class AwayScreen extends PlainScreen {
    private final AwayBook before = Away.before();
    private final Set<String> have = Stash.all().keySet();
    private final List<ItemChange> changes;
    private Prices from;
    private List<AwayBook.Move> moves = List.of();
    private double total;

    public AwayScreen() {
        List<ItemChange> all = Away.all();
        // Os dele primeiro, cada parte na ordem em que veio
        changes = java.util.stream.Stream.concat(all.stream().filter(c -> have.contains(c.id())), all.stream().filter(c -> !have.contains(c.id()))).toList();
    }

    private static String signed(double coins) { return (coins < 0 ? "-" : "+") + Prices.format(Math.abs(coins)); }

    private static int color(double n) { return n > 0 ? Colors.READY : n < 0 ? Colors.DANGER : Colors.WHITE; }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        Prices prices = Market.prices();
        if (before != null && prices != null && prices != from) {
            from = prices;
            moves = before.moves(prices::of);
            total = before.total(prices::of);
        }
        float top = header(t("Novidades", "What's new"), before == null ? t("Você jogou há pouco tempo. Volte depois de seis horas fora para ver o que subiu e o que caiu.", "You played recently. Come back after six hours away to see what went up and down.")
                : t("Desde a última vez que você jogou, ", "Since you last played, ") + Away.since() + ".");
        float gap = 72 * s;
        float width = (w - 2 * margin - gap) / 2;
        float right = margin + width + gap;
        float start = head(t("O que você tem", "What you own"), before == null || prices == null ? "" : signed(total), color(total), margin, top, width);
        head(t("Mudanças do Hypixel nos itens", "Hypixel's item changes"), changes.isEmpty() ? "" : "" + changes.size(), Colors.WHITE, right, top, width);
        String left = before == null ? t("Nada para comparar ainda", "Nothing to compare yet") : prices == null ? t("Buscando os preços", "Fetching the prices")
                : moves.isEmpty() ? t("Nada mudou o bastante para contar", "Nothing changed enough to mention") : "";
        if (!left.isEmpty()) words(left, margin, start, width);
        if (changes.isEmpty()) words(t("Nenhuma mudança vista ainda. O mod compara cada lista nova de itens do Hypixel com a anterior.", "No changes seen yet. The mod compares each new Hypixel item list with the one before."), right, start, width);
        float open = start - 22 * s;
        window(open, bottom);
        float y = start - scroll;
        int order = 0;
        for (AwayBook.Move m : moves) {
            if (y > open - 30 * s && y < bottom + 30 * s) row("move:" + m.id(), (m.count() > 1 ? Prices.format(m.count()) + "x " : "") + ItemDrawer.name(m.id()), Colors.WHITE, signed(m.gain()) + "  " + Math.round(m.part() * 100) + "%", color(m.gain()),
                    List.of(ItemDrawer.name(m.id()), t("Antes: ", "Before: ") + Prices.format(m.before()), t("Agora: ", "Now: ") + Prices.format(m.now()), t("Clique para ver o preço", "Click to see the price")),
                    margin, y, width, order, () -> open(m.id()));
            y += 34 * s;
            order++;
        }
        float end = y;
        y = start - scroll;
        order = 0;
        long today = LocalDate.now().toEpochDay();
        for (ItemChange c : changes) {
            boolean mine = have.contains(c.id());
            if (y > open - 30 * s && y < bottom + 30 * s) row("change:" + c.id() + c.what() + c.day(), c.name() + (mine ? t("  (seu)", "  (yours)") : ""), mine ? Colors.WHITE : Colors.DIM, c.title() + (c.value().isEmpty() ? "" : ": " + c.value()), color(c.better()),
                    List.of(c.name(), c.title() + (c.value().isEmpty() ? "" : ": " + c.value()), today == c.day() ? t("Visto hoje", "Seen today") : t("Visto há ", "Seen ") + (today - c.day()) + (today - c.day() == 1 ? t(" dia", " day ago") : t(" dias", " days ago"))),
                    right, y, width, order, () -> open(c.id()));
            y += 34 * s;
            order++;
        }
        noWindow();
        float content = Math.max(end, y) + scroll - start;
        furthest = Math.max(0, content - (bottom - start));
        rail(w - margin + 14 * s, open, bottom, content);
    }

    private void open(String id) { minecraft.gui.setScreen(new ItemScreen(this, id, ItemStack.EMPTY)); }
}
