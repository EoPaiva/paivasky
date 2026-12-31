package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Cooldowns;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Mostra em cima do item quanto falta para a habilidade voltar. */
public final class ItemCooldowns {
    private static final long RECENT_CLICK = 700;

    private static final Cooldowns cooldowns = new Cooldowns();
    /** Ler a descrição a cada quadro pesaria; ItemStack compara por identidade, então serve de chave. */
    private static final Map<ItemStack, List<Cooldowns.Ability>> known = new WeakHashMap<>();
    private static long lastClick;
    private static boolean active;

    private ItemCooldowns() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!PaivaPack.config().cooldowns) {
                active = false;
                return;
            }
            long now = System.currentTimeMillis();
            if (mc.gui.screen() == null && mc.options.keyUse.isDown()) lastClick = now;
            active = cooldowns.active(now);
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            Player player = Minecraft.getInstance().player;
            if (!PaivaPack.config().cooldowns || player == null || !KeyCommands.onHypixel()) return;
            long now = System.currentTimeMillis();
            String text = Texts.plain(message);
            if (overlay) {
                String name = Cooldowns.used(text);
                cooldowns.bar(name == null ? null : find(player, name), now, now - lastClick < RECENT_CLICK);
            } else {
                int wait = Cooldowns.wait(text);
                List<Cooldowns.Ability> held = abilities(player.getMainHandItem());
                if (wait >= 0 && !held.isEmpty()) cooldowns.sync(held.getFirst(), wait, now);
            }
        });
    }

    private static Cooldowns.Ability find(Player player, String name) {
        for (Cooldowns.Ability a : abilities(player.getMainHandItem())) if (a.name().equals(name)) return a;
        for (int i = 0; i < 9; i++) {
            for (Cooldowns.Ability a : abilities(player.getInventory().getItem(i))) if (a.name().equals(name)) return a;
        }
        return null;
    }

    private static List<Cooldowns.Ability> abilities(ItemStack item) {
        return known.computeIfAbsent(item, i -> Cooldowns.abilities(SkyBlockItem.lore(i)));
    }

    public static double left(String ability) { return cooldowns.left(ability, System.currentTimeMillis()); }

    /** Alguma habilidade do item ainda não voltou. */
    public static boolean waiting(ItemStack item) {
        for (Cooldowns.Ability a : abilities(item)) if (left(a.name()) > 0) return true;
        return false;
    }

    public static void draw(GuiGraphicsExtractor g, Font font, ItemStack item, int x, int y) {
        if (!active || item.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (Cooldowns.Ability a : abilities(item)) {
            double left = cooldowns.left(a.name(), now);
            if (left <= 0) continue;
            MarkStyle look = PaivaPack.config().mark(Kind.COOLDOWN_SLOT);
            int covered = (int) Math.ceil(16 * cooldowns.part(a.name(), now));
            g.fill(x, y + 16 - covered, x + 16, y + 16, Colors.argb(look.fill, look.color(Colors.BLACK)));
            String text = left >= 60 ? (int) Math.ceil(left / 60) + "m" : String.valueOf((int) Math.ceil(left));
            g.text(font, text, x + 9 - font.width(text) / 2, y + 4, 0xFFFFFFFF, true);
            return;
        }
    }
}
