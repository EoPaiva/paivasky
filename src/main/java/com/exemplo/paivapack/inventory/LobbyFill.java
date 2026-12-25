package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.hud.SignHelp;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.inventory.Slot;

/** No seletor de Hub, quantas pessoas há em cada lobby: verde é vazio, vermelho é cheio. */
public final class LobbyFill {
    private static final Pattern PLAYERS = Pattern.compile("Players: (\\d+)/(\\d+)");

    private static final Pattern MISSING = Pattern.compile("from ([\\d,]+)x missing items");

    private LobbyFill() { }

    public static void register() {
        SlotMarks.add(title -> title.contains("Hub Selector") ? LobbyFill::look : null);
        SlotMarks.add(title -> title.equals("Order options") ? new Cancelled() : null);
    }

    /** O clique que cancela uma ordem de compra: o que faltava vira uma quantidade pronta na próxima. */
    private static final class Cancelled implements SlotMarks.Source {
        private List<Slot> slots = List.of();

        @Override public List<Mark> look(List<Slot> now) {
            slots = now;
            return List.of();
        }

        @Override public void clicked(int slot) {
            if (slot < 0 || slot >= slots.size()) return;
            Matcher m = MISSING.matcher(String.join(" ", SkyBlockItem.lore(slots.get(slot).getItem())));
            if (m.find()) SignHelp.missing(Digits.whole(m.group(1)));
        }
    }

    private static List<Mark> look(List<Slot> slots) {
        List<Mark> marks = new ArrayList<>();
        if (!PaivaPack.config().lobbyFill) return marks;
        for (int i = 0; i < slots.size() - 36; i++) {
            if (!slots.get(i).hasItem()) continue;
            for (String line : SkyBlockItem.lore(slots.get(i).getItem())) {
                Matcher m = PLAYERS.matcher(line);
                if (!m.find()) continue;
                double full = Digits.whole(m.group(1)) / (double) Math.max(1, Digits.whole(m.group(2)));
                marks.add(new Mark(i, "", m.group(1), full < 0.4 ? Colors.READY : full < 0.75 ? 0xFFD58A : Colors.DANGER, 0.45, null));
            }
        }
        return marks;
    }
}
