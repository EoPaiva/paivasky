package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.Dungeon;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import org.lwjgl.glfw.GLFW;

/** O baú de secret fecha com qualquer tecla ou clique, e não só com o Esc. Quem fecha é sempre o jogador: nada acontece sozinho. */
public final class SecretChest {
    private SecretChest() { }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (!(screen instanceof ContainerScreen chest) || !PaivaPack.config().closeSecretChest || !SkyBlock.inDungeon() || Dungeon.run().inBoss()) return;
            String title = Texts.plain(screen.getTitle());
            if (!title.equals("Chest") && !title.equals("Large Chest")) return;
            // Quem chegou correndo está com a tecla apertada, e ela se repete: só vale um toque novo
            Set<Integer> held = new HashSet<>();
            for (int key = GLFW.GLFW_KEY_SPACE; key <= GLFW.GLFW_KEY_LAST; key++) if (GLFW.glfwGetKey(mc.getWindow().handle(), key) == GLFW.GLFW_PRESS) held.add(key);
            ScreenKeyboardEvents.allowKeyRelease(screen).register((s, event) -> {
                held.remove(event.key());
                return true;
            });
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (held.contains(event.key())) return true;
                chest.onClose();
                return false;
            });
            Clicks.handle(screen, event -> {
                chest.onClose();
                return true;
            });
        });
    }
}
