package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.world.SkyBlock;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** "/protectitem": o item da mão não é jogado fora, vendido, desmontado, trocado nem leiloado por engano. */
public final class Protect {
    private static final int OUTSIDE = -999;
    /** O jogo cria outro objeto quando o item muda, então cada um é lido uma vez. */
    private static final Map<ItemStack, String> keys = new WeakHashMap<>();
    private static final int STARS = 1;
    private static final int RECOMB = 2;
    private static final Map<ItemStack, Integer> upgraded = new WeakHashMap<>();
    private static final Ink ink = new Ink();
    private static KeyMapping lock;

    private Protect() { }

    public static void register(KeyMapping.Category category) {
        lock = Keys.add("proteger", InputConstants.KEY_L, category);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?>) || Untouched.is(screen)) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!lock.matches(event) || !SkyBlock.active() || screen.getFocused() instanceof EditBox) return true;
                Slot slot = ((ContainerScreenAccessor) screen).paivapack$hovered();
                if (slot == null || !slot.hasItem()) return true;
                hovered(slot.getItem());
                return false;
            });
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"protectitem", "proteger"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> toggle(c.getSource().getPlayer().getMainHandItem())));
            }
        });
    }

    /** A tecla em cima do item: protege, e de novo solta. */
    private static void hovered(ItemStack item) {
        String key = key(item);
        if (!PaivaPack.config().protectItems) Alerts.quiet(t("\"Proteger itens\" está desligado no /paiva", "\"Protect items\" is off in /paiva"));
        else if (key.isEmpty()) Alerts.quiet(t("Isto não é um item do SkyBlock", "This is not a SkyBlock item"));
        else {
            String name = Texts.plain(item.getHoverName());
            Alerts.quiet(flip(key) ? name + t(" protegido. ", " protected. ") + lock.getTranslatedKeyMessage().getString() + t(" solta", " frees it") : name + t(" solto", " freed"));
        }
    }

    /** @return verdadeiro se ficou protegido */
    private static boolean flip(String key) {
        Config c = PaivaPack.config();
        boolean on = !c.protectedItems.remove(key);
        if (on) c.protectedItems.add(key);
        c.save();
        return on;
    }

    private static int toggle(ItemStack item) {
        Config c = PaivaPack.config();
        String key = key(item);
        if (key.isEmpty()) {
            Offer.say(t("Segure um item do SkyBlock e digite de novo.", "Hold a SkyBlock item and type it again."), Colors.DANGER);
            return 0;
        }
        boolean on = flip(key);
        String name = Texts.plain(item.getHoverName());
        Offer.say(on ? name + t(" está protegido. Repita o comando para soltar.", " is protected. Repeat the command to undo.")
                : name + t(" não está mais protegido.", " is no longer protected."), on ? Colors.READY : Colors.WHITE);
        if (on && !c.protectItems) Offer.say(t("A opção \"Proteger itens\" está desligada no menu.", "\"Protect items\" is off in the menu."), Colors.DANGER);
        return 1;
    }

    /** Cada arma ou armadura tem um número só dela; o que empilha é protegido pelo tipo. */
    private static String key(ItemStack item) {
        if (item.isEmpty()) return "";
        return keys.computeIfAbsent(item, i -> {
            String own = SkyBlockItem.tag(i).getStringOr("uuid", "");
            return own.isEmpty() ? SkyBlockItem.id(i) : own;
        });
    }

    private static boolean any() {
        Config c = PaivaPack.config();
        return c.protectItems && (!c.protectedItems.isEmpty() || c.protectStars || c.protectRecomb) && SkyBlock.active();
    }

    private static boolean has(ItemStack item) { return chosen(item) || good(item); }

    /** O jogador escolheu este com o comando. */
    private static boolean chosen(ItemStack item) {
        String key = key(item);
        return !key.isEmpty() && PaivaPack.config().protectedItems.contains(key);
    }

    /** Com estrela ou recombobulado, conforme as opções. */
    private static boolean good(ItemStack item) {
        Config c = PaivaPack.config();
        if (item.isEmpty() || !c.protectStars && !c.protectRecomb) return false;
        int upgrades = upgraded.computeIfAbsent(item, i -> {
            var tag = SkyBlockItem.tag(i);
            return (Math.max(tag.getIntOr("upgrade_level", 0), tag.getIntOr("dungeon_item_level", 0)) > 0 ? STARS : 0) | (tag.getIntOr("rarity_upgrades", 0) > 0 ? RECOMB : 0);
        });
        return c.protectStars && (upgrades & STARS) != 0 || c.protectRecomb && (upgrades & RECOMB) != 0;
    }

    /** Verdadeiro se jogar fora o item da mão deve ser ignorado. Na dungeon a mesma tecla usa a habilidade da classe. */
    public static boolean keepsHeld() {
        if (!any() || SkyBlock.inDungeon()) return false;
        return stop(Minecraft.getInstance().player.getMainHandItem());
    }

    /** Verdadeiro se este clique faria o jogador perder um item protegido. */
    public static boolean keeps(AbstractContainerScreen<?> screen, Slot slot, int id, int button, ContainerInput input) {
        if (SoulGuard.keeps(screen, slot)) return true;
        if (!any()) return false;
        if (id == OUTSIDE && input == ContainerInput.QUICK_CRAFT) return false; // repartir arrastando também usa este número
        if (id == OUTSIDE) return stop(screen.getMenu().getCarried());
        if (slot == null) return false;
        if (input == ContainerInput.THROW) return stop(slot.getItem());
        boolean fromBar = input == ContainerInput.SWAP && button >= 0 && button < 9;
        ItemStack bar = fromBar ? Minecraft.getInstance().player.getInventory().getItem(button) : ItemStack.EMPTY;
        ItemStack risk = has(slot.getItem()) ? slot.getItem() : has(bar) ? bar : has(screen.getMenu().getCarried()) ? screen.getMenu().getCarried() : null;
        // Vender na AH ou trocar um item bom é o normal: só o que o jogador escolheu fica preso também ali
        return risk != null && loses(screen, slot, chosen(risk)) && stop(risk);
    }

    private static boolean loses(AbstractContainerScreen<?> screen, Slot slot, boolean chosen) {
        String title = Texts.plain(screen.getTitle()).strip();
        if (title.equals("Salvage Items")) return true;
        if (chosen && (title.startsWith("You  ") || title.endsWith("Auction House")
                || title.equals("Create Auction") || title.equals("Create BIN Auction"))) return true;
        return !sells(slot) && screen.getMenu().slots.stream().anyMatch(Protect::sells);
    }

    /** O botão de vender que só aparece na loja de um NPC. */
    private static boolean sells(Slot slot) {
        ItemStack item = slot.getItem();
        if (item.isEmpty()) return false;
        String name = Texts.plain(item.getHoverName());
        return name.equals("Sell Item") || name.equals("Sell Inventory") || SkyBlockItem.lore(item).stream().anyMatch(l -> l.contains("buyback"));
    }

    private static boolean stop(ItemStack item) {
        if (!has(item)) return false;
        Alerts.show(t("Protegido: ", "Protected: ") + Texts.plain(item.getHoverName()), chosen(item) ? "" : t("A opção fica em Inventário, no /paiva", "The option is in Inventory, in /paiva"), Colors.READY, 1);
        return true;
    }

    /** Um cadeado pequeno no canto. Chamado com a origem no canto do baú. */
    public static void draw(GuiGraphicsExtractor g, AbstractContainerScreen<?> screen) {
        if (!any()) return;
        List<Slot> slots = screen.getMenu().slots;
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        ink.start();
        for (Slot slot : slots) {
            if (!slot.isActive() || !slot.hasItem() || !has(slot.getItem())) continue;
            lock(ink, slot.x * gui, slot.y * gui, gui, Colors.argb(1, Colors.READY));
        }
        ink.show(g);
    }

    static void lock(Ink ink, float x, float y, int gui, int color) {
        float w = Math.max(6, 5 * gui);
        ink.ring(x + w * 0.2F, y, w * 0.6F, w * 0.9F, w * 0.3F, Math.max(1, Math.round(gui * 0.8F)), 0xFFFFFFFF);
        ink.round(x, y + w * 0.45F, w, w * 0.75F, w * 0.18F, color);
    }
}
