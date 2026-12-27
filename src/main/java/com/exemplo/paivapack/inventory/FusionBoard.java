package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Fusion.Answer;
import com.exemplo.paivapack.core.Fusion.Step;
import com.exemplo.paivapack.core.ShardStock.Pin;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.ui.FusionScreen;
import com.exemplo.paivapack.world.ShardKeeper;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Ao lado da Hunting Box, do Attribute Menu e da Fusion Machine: o plano atual, e um clique para planejar o shard em que o mouse parou. */
final class FusionBoard {
    /** Quantas leituras seguidas o mouse fica no mesmo shard: só passar por cima, a caminho do painel, não escolhe. */
    private static final int REST = 3;

    private FusionBoard() { }

    static Supplier<Board> of(ContainerScreen chest) {
        String[] seen = {null, null};
        int[] same = {0};
        return () -> {
            String now = under(chest);
            same[0] = now != null && now.equals(seen[0]) ? same[0] + 1 : 0;
            seen[0] = now;
            if (same[0] >= REST) seen[1] = now;
            return board(seen[1]);
        };
    }

    private static String under(ContainerScreen chest) {
        Slot slot = ((ContainerScreenAccessor) chest).paivapack$hovered();
        if (slot == null || !slot.hasItem() || slot.container instanceof Inventory) return null;
        Attributes.Held h = Attributes.held(Texts.plain(slot.getItem().getHoverName()), SkyBlockItem.lore(slot.getItem()));
        return h == null || !ShardKeeper.table().byId().containsKey(h.shard().id()) ? null : h.shard().id();
    }

    private static Board board(String picked) {
        if (!ShardKeeper.BOOK.ready()) return null;
        var book = ShardKeeper.BOOK.get();
        var all = ShardKeeper.table().shards();
        Pin p = book.pin;
        Integer at = p == null ? null : ShardKeeper.table().byId().get(p.id);
        List<Board.Line> lines = new ArrayList<>();
        if (at != null) {
            long want = ShardKeeper.want(p);
            lines.add(Board.Line.plain(all.get(at).name(), book.own(p.id) + "/" + want, book.own(p.id) >= want ? Colors.READY : Colors.WHITE));
            Answer a = ShardKeeper.fresh() ? ShardKeeper.answer() : null;
            if (a == null) lines.add(Board.Line.plain(t("Calculando", "Working it out"), "", Colors.DIM));
            else if (a.need() > 0 && a.best() == null) lines.add(Board.Line.plain(t("Sem caminho", "No way to get it"), "", Colors.DANGER));
            else if (a.need() > 0) {
                if (!Trade.alone()) lines.add(Board.Line.plain(t("Falta gastar", "Left to spend"), SkyTime.number(a.best().paid()), Colors.WHITE));
                Step s = ShardKeeper.step();
                if (s != null) lines.add(Board.Line.plain(t("Fundir ", "Fuse ") + all.get(s.a()).name() + " + " + all.get(s.b()).name(), s.times() + "x", Colors.READY));
                else for (var e : a.best().buy().entrySet()) lines.add(Board.Line.plain((Trade.alone() ? t("Caçar ", "Hunt ") : t("Comprar ", "Buy ")) + all.get(e.getKey()).name(), "" + e.getValue(), Colors.WHITE));
            }
        }
        if (picked != null && (p == null || !picked.equals(p.id))) {
            String name = all.get(ShardKeeper.table().byId().get(picked)).name();
            lines.add(new Board.Line(null, t("Planejar ", "Plan ") + name, Colors.READY, "", "+", Colors.READY, List.of(), null, null, () -> plan(picked)));
        } else if (at == null) lines.add(Board.Line.plain(t("Pare o mouse em um shard", "Rest the mouse on a shard"), "", Colors.DIM));
        return new Board(t("Fusão de shards", "Shard fusion"), t("Abrir o plano", "Open the plan"), FusionBoard::open, lines);
    }

    /** A meta começa no próximo nível do atributo, ou em mais um quando o nível não foi visto; o resto se ajusta na tela do plano. */
    private static void plan(String id) {
        ShardKeeper.BOOK.change(b -> {
            Pin p = new Pin();
            p.id = id;
            Integer level = b.level.get(id);
            if (level != null && level < 10) p.level = level + 1;
            else p.count = b.own(id) + 1;
            b.pin = p;
        });
        ShardKeeper.think();
    }

    private static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.closeContainer(); // o servidor precisa saber que o menu fechou
        mc.gui.setScreen(new FusionScreen());
    }
}
