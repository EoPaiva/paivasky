package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

/** Em um menu de escolha, a tecla 1 é o mesmo que um clique no primeiro. Uma tecla, um clique. */
public final class MenuKeys {
    /** @param ready o que a descrição diz quando dá para escolher @param slots na ordem das teclas */
    private record Kind(BooleanSupplier on, Pattern title, Pattern ready, int... slots) {
        boolean fits(String text) { return title.matcher(text.strip()).matches(); }

        boolean ready(Slot s) { return SkyBlockItem.lore(s.getItem()).stream().anyMatch(l -> ready.matcher(l).find()); }
    }

    private static final List<Kind> KINDS = List.of(
            new Kind(() -> PaivaPack.config().loadoutKeys, Pattern.compile("(?:\\(\\d+/\\d+\\) )?Loadouts?"), Pattern.compile("Left-click to equip"),
                    14, 15, 16, 23, 24, 25, 32, 33, 34, 41, 42, 43),
            new Kind(() -> PaivaPack.config().petKeys, Pattern.compile("(?:\\(\\d+/\\d+\\) )?Pets"), Pattern.compile("(?i)click to summon"),
                    10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23));
    private static final List<String> NAMES = List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "-", "=");
    /** Dois toques sem querer não viram dois cliques. */
    private static final long PAUSE = 300;
    private static long last;

    private MenuKeys() { }

    public static void register() {
        for (Kind kind : KINDS) SlotMarks.add(title -> kind.on.getAsBoolean() && kind.fits(title) ? slots -> marks(kind, slots) : null);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof ContainerScreen chest)) return;
            Kind kind = KINDS.stream().filter(k -> k.fits(Texts.plain(chest.getTitle()))).findFirst().orElse(null);
            if (kind == null) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                int n = number(event.key());
                if (n < 0 || !kind.on.getAsBoolean() || !SkyBlock.active() || screen.getFocused() instanceof EditBox) return true;
                long now = System.currentTimeMillis();
                int slot = kind.slots[n];
                if (now - last >= PAUSE && slot < chest.getMenu().getRowCount() * 9 && kind.ready(chest.getMenu().getSlot(slot))) {
                    last = now;
                    mc.gameMode.handleContainerInput(chest.getMenu().containerId, slot, 0, ContainerInput.PICKUP, mc.player);
                }
                return false;
            });
        });
    }

    private static int number(int key) {
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_9) return key - GLFW.GLFW_KEY_1;
        if (key >= GLFW.GLFW_KEY_KP_1 && key <= GLFW.GLFW_KEY_KP_9) return key - GLFW.GLFW_KEY_KP_1;
        return key == GLFW.GLFW_KEY_0 || key == GLFW.GLFW_KEY_KP_0 ? 9 : key == GLFW.GLFW_KEY_MINUS ? 10 : key == GLFW.GLFW_KEY_EQUAL ? 11 : -1;
    }

    private static List<SlotMarks.Mark> marks(Kind kind, List<Slot> slots) {
        List<SlotMarks.Mark> all = new ArrayList<>();
        for (int i = 0; i < kind.slots.length && kind.slots[i] < slots.size(); i++) {
            if (kind.ready(slots.get(kind.slots[i]))) all.add(new SlotMarks.Mark(kind.slots[i], "", NAMES.get(i), Colors.WHITE, 0, null));
        }
        return all;
    }
}
