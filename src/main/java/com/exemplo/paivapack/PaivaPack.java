package com.exemplo.paivapack;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.chat.ChatHelp;
import com.exemplo.paivapack.chat.ChatKey;
import com.exemplo.paivapack.core.Aliases;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.HudEditor;
import com.exemplo.paivapack.inventory.ChestValue;
import com.exemplo.paivapack.inventory.Gear;
import com.exemplo.paivapack.inventory.InventoryExtras;
import com.exemplo.paivapack.inventory.ItemCooldowns;
import com.exemplo.paivapack.inventory.ItemSearch;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.ItemList;
import com.exemplo.paivapack.inventory.MinionMemory;
import com.exemplo.paivapack.inventory.LeapMenu;
import com.exemplo.paivapack.inventory.MenuKeys;
import com.exemplo.paivapack.inventory.ProfitPanel;
import com.exemplo.paivapack.inventory.ItemHover;
import com.exemplo.paivapack.inventory.ItemKey;
import com.exemplo.paivapack.inventory.MenuHelp;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.inventory.Mousemat;
import com.exemplo.paivapack.inventory.MuseumMemory;
import com.exemplo.paivapack.inventory.OtherChests;
import com.exemplo.paivapack.inventory.Protect;
import com.exemplo.paivapack.inventory.SlotBinds;
import com.exemplo.paivapack.inventory.SlotMarks;
import com.exemplo.paivapack.inventory.StoragePreview;
import com.exemplo.paivapack.inventory.Tooltips;
import com.exemplo.paivapack.inventory.Wardrobe;
import com.exemplo.paivapack.ui.ItemScreen;
import com.exemplo.paivapack.performance.Performance;
import com.exemplo.paivapack.ui.MenuScreen;
import com.exemplo.paivapack.ui.MineScreen;
import com.exemplo.paivapack.ui.StorageScreen;
import com.exemplo.paivapack.ui.WheelScreen;
import com.exemplo.paivapack.player.PartyArrivals;
import com.exemplo.paivapack.ui.PlayerScreen;
import com.exemplo.paivapack.world.Activity;
import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.world.ClassKeys;
import com.exemplo.paivapack.world.Combat;
import com.exemplo.paivapack.world.Devices;
import com.exemplo.paivapack.world.Dungeon;
import com.exemplo.paivapack.world.DungeonBoss;
import com.exemplo.paivapack.world.DungeonMap;
import com.exemplo.paivapack.world.DungeonRooms;
import com.exemplo.paivapack.world.DungeonRoute;
import com.exemplo.paivapack.world.Entities;
import com.exemplo.paivapack.world.Fishing;
import com.exemplo.paivapack.world.Mining;
import com.exemplo.paivapack.world.Puzzles;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.BlockOverlay;
import com.exemplo.paivapack.world.SkyChanger;
import com.exemplo.paivapack.world.SlayerBoss;
import com.exemplo.paivapack.world.StarredMobs;
import com.exemplo.paivapack.world.Status;
import com.exemplo.paivapack.world.Waypoints;
import com.exemplo.paivapack.world.WorldDrawing;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.nio.file.Path;
import java.util.function.Supplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Pacote leve para o SkyBlock. Cada comando sai de um clique ou aperto do jogador, nunca sozinho. */
public class PaivaPack implements ClientModInitializer {
    private static Config config;
    private static Supplier<Screen> next;

    public static Config config() { return config; }

    @Override
    public void onInitializeClient() {
        Path folder = FabricLoader.getInstance().getConfigDir();
        config = Config.load(folder.resolve("paivapack/opcoes.json"), folder.resolve("compactchat.txt"));
        Notes.register(folder.resolve("paivapack/anotacoes"));
        Texts.register();
        Profile.register();
        Gear.register(folder.resolve("paivapack/equipamento"));
        InventoryExtras.register();
        ItemSearch.register();
        OtherChests.register(folder.resolve("paivapack/baus"));
        ChestValue.register();
        Performance.register();
        ItemList.register();
        ProfitPanel.register();
        MenuKeys.register();
        MinionMemory.register(folder.resolve("paivapack/minions"));
        SlotMarks.register();
        Protect.register();
        MenuHelp.register();
        MenuNotes.register();
        ItemDrawer.register(folder.resolve("paivapack"));
        Tooltips.register();
        Mousemat.register();
        MuseumMemory.register(folder.resolve("paivapack/museu"));
        StoragePreview.register(folder.resolve("paivapack/mochilas"));
        Wardrobe.register();
        LeapMenu.register();
        ItemCooldowns.register();
        SkyBlock.register();
        Entities.register();
        WorldDrawing.register();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("paivapack", "main"));
        ItemKey.register(category);
        ItemHover.register(category);
        SlotBinds.register(category);
        ClassKeys.register(category);
        ChatKey.register(category);
        KeyMapping wheel = Keys.add("roda", InputConstants.KEY_V, category);
        Waypoints.register();
        Activity.register();
        Status.register();
        Combat.register();
        SlayerBoss.register();
        DungeonRooms.register();
        DungeonRoute.register(category);
        Dungeon.register();
        DungeonBoss.register();
        DungeonMap.register();
        Puzzles.register();
        Devices.register();
        StarredMobs.register();
        SkyChanger.register();
        BlockOverlay.register();
        Mining.register();
        Fishing.register();
        Hud.register();
        ChatHelp.register();
        PartyArrivals.register();
        ClientSendMessageEvents.MODIFY_COMMAND.register(command ->
                config.aliasesOn && KeyCommands.onHypixel() ? Aliases.expand(config.aliases, command) : command);

        KeyMapping key = Keys.add("menu", InputConstants.UNKNOWN.getValue(), category);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) next = MenuScreen::new;
            while (wheel.consumeClick()) if (config.wheel && KeyCommands.onHypixel()) next = () -> new WheelScreen(wheel);
            if (next != null && mc.player != null) mc.gui.setScreen(next.get());
            next = null;
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"ps", "paiva", "teclas"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> {
                    if (name.equals("teclas")) MenuScreen.openKeysNext();
                    next = MenuScreen::new; // o chat ainda vai fechar; o menu abre no fim do tick
                    return 1;
                }));
            }
            dispatcher.register(ClientCommands.literal("pv").requires(c -> config.profileViewer)
                    .executes(c -> view(Minecraft.getInstance().getUser().getName()))
                    .then(ClientCommands.argument("jogador", StringArgumentType.word())
                            .suggests((c, all) -> SharedSuggestionProvider.suggest(c.getSource().getOnlinePlayerNames(), all))
                            .executes(c -> view(StringArgumentType.getString(c, "jogador")))));
            for (String name : new String[] {"itens", "items", "preco", "price"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.coflHistory)
                        .executes(c -> item(null))
                        .then(ClientCommands.argument("item", StringArgumentType.greedyString()).executes(c -> item(StringArgumentType.getString(c, "item")))));
            }
            for (String name : new String[] {"lucro", "profit"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.mineProfit).executes(c -> {
                    next = MineScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"guardado", "stored"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.storagePreview).executes(c -> {
                    next = StorageScreen::new;
                    return 1;
                }));
            }
            dispatcher.register(ClientCommands.literal("paineis").executes(c -> {
                next = () -> new HudEditor(null);
                return 1;
            }));
            for (String name : new String[] {"mochila", "backpackname"}) {
                dispatcher.register(ClientCommands.literal(name).then(ClientCommands.argument("n", IntegerArgumentType.integer(1, 18))
                        .executes(c -> rename(c.getSource(), IntegerArgumentType.getInteger(c, "n"), ""))
                        .then(ClientCommands.argument("nome", StringArgumentType.greedyString())
                                .executes(c -> rename(c.getSource(), IntegerArgumentType.getInteger(c, "n"), StringArgumentType.getString(c, "nome"))))));
            }
            dispatcher.register(ClientCommands.literal("compactchat").executes(c -> {
                config.compactChat = !config.compactChat;
                config.save();
                c.getSource().sendFeedback(Component.literal(
                        config.compactChat ? t("Chat compacto ligado", "Compact chat is on")
                                : t("Chat compacto desligado", "Compact chat is off")));
                return 1;
            }));
        });
    }

    private static int item(String name) {
        next = () -> name == null ? new ItemScreen(null, null, ItemStack.EMPTY) : ItemScreen.search(name);
        return 1;
    }

    private static int view(String player) {
        next = () -> new PlayerScreen(player);
        return 1;
    }

    /** Nome vazio devolve o original. */
    private static int rename(FabricClientCommandSource to, int number, String name) {
        String page = "Backpack " + number;
        if (name.isBlank()) config.pageNames.remove(page);
        else config.pageNames.put(page, name.strip());
        config.save();
        to.sendFeedback(Component.literal(t("Mochila ", "Backpack ") + number + ": " + (name.isBlank() ? t("sem nome", "no name") : name.strip())));
        return 1;
    }
}
