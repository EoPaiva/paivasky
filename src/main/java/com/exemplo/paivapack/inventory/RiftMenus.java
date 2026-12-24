package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.RiftText;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Os menus do Rift: os terminais do Kloon e o guia. Só colore; quem clica é o jogador. */
final class RiftMenus {
    private static final double REACH = 8;
    private static final int GUIDE_BACK = 40;

    private RiftMenus() { }

    static void register(Config c) {
        SlotMarks.add(title -> c.kloon && (title.equals("Hacking") || title.equals("Hacking (As seen on CSI)")) ? new Hacking() : null);
        SlotMarks.add(title -> c.kloon && title.equals("Hacked Terminal Color Picker") ? RiftMenus::color : null);
        SlotMarks.add(title -> c.riftGuide ? RiftMenus::guide : null);
    }

    private static final class Hacking implements SlotMarks.Source {
        private List<String> answers = List.of();

        @Override
        public List<Mark> look(List<Slot> slots) {
            List<String> names = new ArrayList<>();
            for (Slot s : slots) if (!(s.container instanceof Inventory)) names.add(s.hasItem() ? Texts.plain(s.getItem().getHoverName()).strip() : "");
            if (names.size() < 9) return List.of();
            if (answers.isEmpty() && names.subList(2, 7).stream().noneMatch(String::isEmpty)) answers = List.copyOf(names.subList(2, 7));
            return RiftText.hack(names, answers).stream().map(m -> Mark.of(m[0], m[1] == 1 ? Colors.READY : m[1] == 0 ? Colors.DANGER : 0xFFD58A, m[1] == 0 ? 0.4 : 0.8)).toList();
        }
    }

    private static List<Mark> color(List<Slot> slots) {
        var me = Minecraft.getInstance().player;
        RiftText.Terminal near = RiftText.nearest(me.getX(), me.getY(), me.getZ(), REACH);
        if (near == null) return List.of();
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            if (!(s.container instanceof Inventory) && SkyBlockItem.lore(s.getItem()).stream().anyMatch(l -> l.contains(near.color()))) marks.add(Mark.of(s.index, Colors.READY, 0.8));
        }
        return marks;
    }

    private static List<Mark> guide(List<Slot> slots) {
        if (slots.size() <= GUIDE_BACK || SkyBlockItem.lore(slots.get(GUIDE_BACK).getItem()).stream().noneMatch(l -> l.startsWith("To Rift Guide"))) return List.of();
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            List<String> lore = SkyBlockItem.lore(s.getItem());
            if (!lore.isEmpty() && lore.getLast().strip().equals("✖ Not completed yet!")) marks.add(Mark.of(s.index, 0xFFD58A, 0.7));
        }
        return marks;
    }
}
