package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.ShardSell;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Tuner;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Sounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** O farol da floresta e os menus de shards. */
final class ForestMenus {
    private static final Map<Item, Integer> PANES = new HashMap<>();
    private static Beacon open;

    private ForestMenus() { }

    static void register(Config c) {
        for (DyeColor color : DyeColor.values()) {
            int at = Tuner.COLORS.indexOf(color.getName().replace('_', ' '));
            if (at >= 0) PANES.put(Items.STAINED_GLASS_PANE.pick(color), at);
        }
        SlotMarks.add(title -> c.beacon && (title.equals("Tune Frequency") || title.equals("Upgrade Signal Strength")) ? open = new Beacon() : null);
        SlotMarks.add(title -> c.shardMenus && title.matches("(?:\\(\\d+/\\d+\\) )?(?:Hunting Box|Attribute Menu)") ? ForestMenus::shards : null);
        SlotMarks.add(title -> c.shardSell && title.matches("(?:\\(\\d+/\\d+\\) )?Hunting Box") ? ForestMenus::sales : null);
        Sounds.listen(p -> { if (open != null) open.heard(p); });
    }

    /** Um par de luzes: a de cima manda, a de baixo é a nossa. No menu de melhorar há dois pares, e um deles brilha. */
    private static final class Pair {
        int color = -1;
        int speed = -1;
        int tone = -1;
        int slot = -1;
        long moved;
        int ownSlot = -1;
        long ownMoved;
    }

    private static final class Beacon implements SlotMarks.Source {
        private final Pair[] pairs = {new Pair(), new Pair()};
        private boolean two;
        private int samples;

        @Override
        public List<Mark> look(List<Slot> slots) {
            long now = System.currentTimeMillis();
            List<Mark> marks = new ArrayList<>();
            for (Slot s : slots) {
                ItemStack item = s.getItem();
                if (item.isEmpty() || s.container instanceof Inventory) continue;
                Pair pair = pairs[item.hasFoil() ? 1 : 0];
                Integer pane = PANES.get(item.getItem());
                if (pane != null && s.index >= 10 && s.index <= 16) {
                    two |= item.hasFoil();
                    pair.color = pane;
                    if (pair.slot >= 0 && pair.slot != s.index) {
                        int speed = Tuner.speed((now - pair.moved) / 50.0);
                        if (pair.moved > 0 && speed >= 0) pair.speed = speed;
                        pair.moved = now;
                    }
                    pair.slot = s.index;
                } else if (pane != null && s.index >= 28 && s.index <= 34) {
                    if (pair.ownSlot >= 0 && pair.ownSlot != s.index) pair.ownMoved = now;
                    pair.ownSlot = s.index;
                }
            }
            for (Slot s : slots) {
                if (s.container instanceof Inventory || !s.hasItem() || s.index < 36) continue;
                Tuner.Now at = Tuner.now(SkyBlockItem.lore(s.getItem()));
                if (at == null) continue;
                Pair pair = pairs[s.getItem().hasFoil() ? 1 : 0];
                int want = at.what().equals("color") ? pair.color : at.what().equals("speed") ? pair.speed : pair.tone;
                if (want < 0) continue;
                int clicks = Tuner.clicks(at.value(), want, Tuner.size(at.what()));
                marks.add(clicks == 0 ? Mark.of(s.index, Colors.READY, 0.8)
                        : Mark.text(s.index, (clicks > 0 ? t("E", "L") : t("D", "R")) + Math.abs(clicks), Colors.WHITE, 0.5));
                if (at.what().equals("pitch")) own = at.value();
            }
            return marks;
        }

        private int own = -1;

        /** Os dois lados tocam; vale o som que chega junto com a luz de cima. */
        void heard(ClientboundSoundPacket p) {
            if (!p.getSound().value().location().getPath().equals("block.note_block.bass")) return;
            int tone = Tuner.tone(p.getPitch());
            if (tone < 0) return;
            if (!two) {
                // Tom diferente do nosso só pode ser o de cima; cinco iguais, os dois já estão certos
                if (tone != own) {
                    pairs[0].tone = tone;
                    samples = 0;
                } else if (++samples >= 5) pairs[0].tone = tone;
                return;
            }
            long now = System.currentTimeMillis();
            Pair best = null;
            for (Pair k : pairs) if (now - k.moved < 100 && now - k.ownMoved > 100 && (best == null || k.moved > best.moved)) best = k;
            if (best != null) best.tone = tone;
        }
    }

    /** Estrela: vale anunciar. Raio: venda na hora. Sem desenho: sem preço, ou é melhor virar essência. */
    private static List<Mark> sales(List<Slot> slots) {
        Prices now = Trade.alone() ? null : Market.prices();
        if (now == null) return List.of();
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            Attributes.Held held = Attributes.held(Texts.plain(s.getItem().getHoverName()), SkyBlockItem.lore(s.getItem()));
            ShardSell.Advice a = held == null ? null : ShardSell.of(now, held.shard().id(), held.shard().rarity(), held.owned());
            if (a == null || a.way() == ShardSell.Way.ESSENCE) continue;
            marks.add(new Mark(s.index, "", "", Colors.WHITE, 0, null, a.way() == ShardSell.Way.OFFER ? Kind.OFFER_BADGE : Kind.INSTANT_BADGE));
        }
        return marks;
    }

    /** Verde: já dá para subir de nível. Os outros mostram o nível. */
    private static List<Mark> shards(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            Attributes.Held held = Attributes.held(Texts.plain(s.getItem().getHoverName()), SkyBlockItem.lore(s.getItem()));
            if (held == null) continue;
            String level = held.level() > 0 ? "" + held.level() : "";
            if (held.ready()) marks.add(new Mark(s.index, "", level, Colors.READY, 0.7, null));
            else if (!level.isEmpty()) marks.add(new Mark(s.index, "", level, held.level() >= Attributes.MAX ? 0xFFD58A : Colors.WHITE, 0, null));
        }
        return marks;
    }
}
