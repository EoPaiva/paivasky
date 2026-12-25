package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.ui.FlipScreen;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

/** Teclas nos menus do Bazar. Cada aperto é um clique do jogador em um botão que está na tela, e nada mais. */
public final class BazaarKeys {
    private static final List<String> PAGE = List.of("Buy Instantly", "Sell Instantly", "Create Buy Order", "Create Sell Offer");
    private static final Pattern STEP = Pattern.compile("How many do you want\\?|How much do you want to pay\\?|At what price are you selling\\?|Order options|Confirm (?:Buy Order|Sell Offer|Instant Buy|Instant Sell)");
    private static final int MOST = 9;
    /** Dois toques sem querer não viram dois cliques. */
    private static final long PAUSE = 300;
    private static long last;

    private BazaarKeys() { }

    private static boolean fits(String title) { return title.contains("➜") || STEP.matcher(title).matches(); }

    public static void register() {
        SlotMarks.add(title -> PaivaPack.config().bazaarKeys && fits(title) ? slots -> {
            List<SlotMarks.Mark> marks = new ArrayList<>();
            List<Slot> picks = picks(slots, title);
            for (int i = 0; i < picks.size(); i++) marks.add(new SlotMarks.Mark(picks.get(i).index, "", "" + (i + 1), Colors.WHITE, 0, null));
            return marks;
        } : null);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof ContainerScreen chest)) return;
            String title = Texts.plain(chest.getTitle()).strip();
            boolean market = title.contains("Bazaar") || fits(title);
            if (!market) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!SkyBlock.active() || s.getFocused() instanceof EditBox) return true;
                if (Flipper.opens(event)) {
                    mc.player.closeContainer(); // o servidor precisa saber que o menu fechou
                    mc.gui.setScreen(new FlipScreen());
                    return false;
                }
                if (!PaivaPack.config().bazaarKeys || !fits(title)) return true;
                List<Slot> slots = chest.getMenu().slots;
                List<Slot> picks = picks(slots, title);
                int key = event.key();
                Slot target = null;
                if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_9) target = at(picks, key - GLFW.GLFW_KEY_1);
                else if (key >= GLFW.GLFW_KEY_KP_1 && key <= GLFW.GLFW_KEY_KP_9) target = at(picks, key - GLFW.GLFW_KEY_KP_1);
                else if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && title.startsWith("Confirm ")) target = at(picks, 0);
                else if (key == GLFW.GLFW_KEY_BACKSPACE) target = back(slots);
                else return true;
                long now = System.currentTimeMillis();
                if (target != null && now - last >= PAUSE) {
                    last = now;
                    mc.gameMode.handleContainerInput(chest.getMenu().containerId, target.index, 0, ContainerInput.PICKUP, mc.player);
                }
                return target == null; // sem um botão para essa tecla, ela continua fazendo o de sempre
            });
        });
    }

    private static Slot at(List<Slot> picks, int n) { return n < picks.size() ? picks.get(n) : null; }

    private static String name(Slot s) { return Texts.plain(s.getItem().getHoverName()).strip(); }

    private static Slot back(List<Slot> slots) {
        for (Slot s : slots) if (!(s.container instanceof Inventory) && s.hasItem() && name(s).equals("Go Back")) return s;
        return null;
    }

    /** Os botões desta tela, na ordem dos números. */
    private static List<Slot> picks(List<Slot> slots, String title) {
        List<Slot> all = new ArrayList<>();
        if (!STEP.matcher(title).matches()) {
            for (String wanted : PAGE) for (Slot s : slots) if (!(s.container instanceof Inventory) && s.hasItem() && name(s).equals(wanted)) all.add(s);
            return all.size() == PAGE.size() ? all : List.of(); // só na página de um item
        }
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem() || all.size() == MOST || name(s).equals("Go Back") || name(s).equals("Close")) continue;
            if (SkyBlockItem.lore(s.getItem()).stream().anyMatch(l -> l.strip().startsWith("Click to "))) all.add(s);
        }
        return all;
    }
}
