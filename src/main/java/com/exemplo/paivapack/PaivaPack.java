package com.exemplo.paivapack;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.chat.ChatHelp;
import com.exemplo.paivapack.chat.ChatKey;
import com.exemplo.paivapack.chat.ChatPeek;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Aliases;
import com.exemplo.paivapack.core.Carry;
import com.exemplo.paivapack.core.CarryBook;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.FancyName;
import com.exemplo.paivapack.custom.CustomizeScreen;
import com.exemplo.paivapack.custom.GuiEquipmentRenderer;
import com.exemplo.paivapack.hud.HandScreen;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.HudEditor;
import com.exemplo.paivapack.hud.MarksScreen;
import com.exemplo.paivapack.hud.SoundScreen;
import com.exemplo.paivapack.inventory.BazaarKeys;
import com.exemplo.paivapack.inventory.ChestValue;
import com.exemplo.paivapack.inventory.Crafting;
import com.exemplo.paivapack.inventory.Flipper;
import com.exemplo.paivapack.inventory.Gear;
import com.exemplo.paivapack.inventory.InventoryExtras;
import com.exemplo.paivapack.inventory.ItemCooldowns;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.ItemHover;
import com.exemplo.paivapack.inventory.ItemKey;
import com.exemplo.paivapack.inventory.ItemList;
import com.exemplo.paivapack.inventory.ItemNames;
import com.exemplo.paivapack.inventory.ItemSearch;
import com.exemplo.paivapack.inventory.LeapMenu;
import com.exemplo.paivapack.inventory.LobbyFill;
import com.exemplo.paivapack.inventory.MenuHelp;
import com.exemplo.paivapack.inventory.MenuKeys;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.inventory.MinionMemory;
import com.exemplo.paivapack.inventory.Mousemat;
import com.exemplo.paivapack.inventory.MuseumMemory;
import com.exemplo.paivapack.inventory.OtherChests;
import com.exemplo.paivapack.inventory.PetWheel;
import com.exemplo.paivapack.inventory.PriceAlerts;
import com.exemplo.paivapack.inventory.ProfitPanel;
import com.exemplo.paivapack.inventory.Protect;
import com.exemplo.paivapack.inventory.ReforgeGuard;
import com.exemplo.paivapack.inventory.SecretChest;
import com.exemplo.paivapack.inventory.ShiftSweep;
import com.exemplo.paivapack.inventory.SlotBinds;
import com.exemplo.paivapack.inventory.SlotMarks;
import com.exemplo.paivapack.inventory.Stash;
import com.exemplo.paivapack.inventory.StoragePreview;
import com.exemplo.paivapack.inventory.Tooltips;
import com.exemplo.paivapack.inventory.Wardrobe;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.performance.FreezeWatch;
import com.exemplo.paivapack.performance.Performance;
import com.exemplo.paivapack.performance.Startup;
import com.exemplo.paivapack.player.PartyArrivals;
import com.exemplo.paivapack.ui.AwayScreen;
import com.exemplo.paivapack.ui.CarryScreen;
import com.exemplo.paivapack.ui.ChestScreen;
import com.exemplo.paivapack.ui.ClockScreen;
import com.exemplo.paivapack.ui.CommandScreen;
import com.exemplo.paivapack.ui.CraftScreen;
import com.exemplo.paivapack.ui.DeathScreen;
import com.exemplo.paivapack.ui.DebugScreen;
import com.exemplo.paivapack.ui.DropListScreen;
import com.exemplo.paivapack.ui.DropScreen;
import com.exemplo.paivapack.ui.FindScreen;
import com.exemplo.paivapack.ui.FlipScreen;
import com.exemplo.paivapack.ui.ItemScreen;
import com.exemplo.paivapack.ui.LedgerScreen;
import com.exemplo.paivapack.ui.MayorScreen;
import com.exemplo.paivapack.ui.MenuScreen;
import com.exemplo.paivapack.ui.MineEventScreen;
import com.exemplo.paivapack.ui.MineScreen;
import com.exemplo.paivapack.ui.MonthScreen;
import com.exemplo.paivapack.ui.NextScreen;
import com.exemplo.paivapack.ui.PlaceScreen;
import com.exemplo.paivapack.ui.PlayerScreen;
import com.exemplo.paivapack.ui.ReadyScreen;
import com.exemplo.paivapack.ui.RoomScreen;
import com.exemplo.paivapack.ui.RunScreen;
import com.exemplo.paivapack.ui.StorageScreen;
import com.exemplo.paivapack.ui.TodayScreen;
import com.exemplo.paivapack.ui.TrainScreen;
import com.exemplo.paivapack.ui.TravelScreen;
import com.exemplo.paivapack.ui.WheelScreen;
import com.exemplo.paivapack.world.Activity;
import com.exemplo.paivapack.world.AreaMusic;
import com.exemplo.paivapack.world.BlockOverlay;
import com.exemplo.paivapack.world.Carries;
import com.exemplo.paivapack.world.ClassKeys;
import com.exemplo.paivapack.world.Clocks;
import com.exemplo.paivapack.world.Combat;
import com.exemplo.paivapack.world.Devices;
import com.exemplo.paivapack.world.Drops;
import com.exemplo.paivapack.world.Dungeon;
import com.exemplo.paivapack.world.DungeonBoss;
import com.exemplo.paivapack.world.DungeonMap;
import com.exemplo.paivapack.world.DungeonRooms;
import com.exemplo.paivapack.world.DungeonRoute;
import com.exemplo.paivapack.world.Entities;
import com.exemplo.paivapack.world.Fishing;
import com.exemplo.paivapack.world.FullBag;
import com.exemplo.paivapack.world.GameText;
import com.exemplo.paivapack.world.Mayor;
import com.exemplo.paivapack.world.Mining;
import com.exemplo.paivapack.world.PerfectWatch;
import com.exemplo.paivapack.world.Purse;
import com.exemplo.paivapack.world.Puzzles;
import com.exemplo.paivapack.world.RoomGhost;
import com.exemplo.paivapack.world.RoomScan;
import com.exemplo.paivapack.world.RouteRecorder;
import com.exemplo.paivapack.world.RunCoach;
import com.exemplo.paivapack.world.RunReplays;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.SkyChanger;
import com.exemplo.paivapack.world.SlayerBoss;
import com.exemplo.paivapack.world.StarredMobs;
import com.exemplo.paivapack.world.Status;
import com.exemplo.paivapack.world.Teammates;
import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.world.Traveler;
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
        config = Startup.config();
        Startup.register();
        com.exemplo.paivapack.ui.Opening.register();
        Notes.register(folder.resolve("paivapack/anotacoes"));
        Texts.register();
        com.exemplo.paivapack.inventory.PlainLook.register();
        Profile.register();
        Gear.register(folder.resolve("paivapack/equipamento"));
        InventoryExtras.register();
        ItemSearch.register();
        com.exemplo.paivapack.inventory.IslandChests.register();
        com.exemplo.paivapack.inventory.CollectionPanel.register();
        OtherChests.register(folder.resolve("paivapack/baus"));
        ChestValue.register();
        Performance.register();
        FreezeWatch.register();
        com.exemplo.paivapack.performance.HitchWatch.register();
        ItemList.register();
        Stash.register();
        Crafting.register();
        com.exemplo.paivapack.inventory.Goals.register();
        com.exemplo.paivapack.inventory.Reserve.register();
        com.exemplo.paivapack.inventory.IdleWatch.register();
        com.exemplo.paivapack.inventory.FortuneWatch.register();
        com.exemplo.paivapack.world.ChallengeWatch.register();
        com.exemplo.paivapack.inventory.Away.register(folder.resolve("paivapack"));
        com.exemplo.paivapack.inventory.StorageBoard.register();
        com.exemplo.paivapack.inventory.SoulGuard.register();
        AreaMusic.register(folder.resolve("paivapack/musica"));
        com.exemplo.paivapack.world.OwnAudio.register(folder.resolve("paivapack/sons"));
        com.exemplo.paivapack.inventory.Paid.register(folder.resolve("paivapack/pagos.txt"));
        com.exemplo.paivapack.inventory.Supplies.register();
        com.exemplo.paivapack.inventory.SlotLocks.register();
        PriceAlerts.register();
        ProfitPanel.register();
        SecretChest.register();
        ReforgeGuard.register();
        MenuKeys.register();
        BazaarKeys.register();
        MinionMemory.register(folder.resolve("paivapack/minions"));
        SlotMarks.register();
        MenuHelp.register();
        LobbyFill.register();
        MenuNotes.register();
        com.exemplo.paivapack.world.Vault.register(folder.resolve("paivapack/perfis"));
        com.exemplo.paivapack.world.Garden.register();
        com.exemplo.paivapack.inventory.Visitors.register();
        com.exemplo.paivapack.inventory.Composters.register();
        com.exemplo.paivapack.inventory.TableLog.register();
        com.exemplo.paivapack.world.HotmKeeper.register();
        com.exemplo.paivapack.world.ShardKeeper.register();
        com.exemplo.paivapack.hud.LayoutKeeper.register();
        com.exemplo.paivapack.inventory.Croesus.register(folder.resolve("paivapack/croesus"));
        ItemDrawer.register(folder.resolve("paivapack"));
        Tooltips.register();
        ItemNames.register();
        CustomizeScreen.register();
        GuiEquipmentRenderer.register();
        GameText.register();
        ShiftSweep.register();
        Mousemat.register();
        MuseumMemory.register(folder.resolve("paivapack/museu"));
        StoragePreview.register(folder.resolve("paivapack/mochilas"));
        Wardrobe.register();
        LeapMenu.register();
        PetWheel.register();
        ItemCooldowns.register();
        SkyBlock.register();
        Entities.register();
        WorldDrawing.register();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("paivapack", "main"));
        ItemKey.register(category);
        Protect.register(category);
        ItemHover.register(category);
        SlotBinds.register(category);
        ClassKeys.register(category);
        ChatKey.register(category);
        com.exemplo.paivapack.chat.NpcTalk.register();
        ChatPeek.register(category);
        com.exemplo.paivapack.world.MouseLock.register(category);
        com.exemplo.paivapack.world.CursorKeeper.register();
        com.exemplo.paivapack.world.ZoomKey.register(category);
        Flipper.register(category, () -> next = FlipScreen::new);
        com.exemplo.paivapack.inventory.Upgrader.register(() -> next = com.exemplo.paivapack.ui.UpgradeScreen::new);
        com.exemplo.paivapack.ui.OptionCopy.register(folder.resolve("paivapack/opcoes-antes.txt"));
        com.exemplo.paivapack.world.UntoldFile.register(folder.resolve("paivapack/falta-traduzir.txt"));
        com.exemplo.paivapack.ui.ConfigMove.register(folder.resolve("paivapack/configuracoes"), folder.resolve("paivapack/antes-de-importar.json"));
        KeyMapping wheel = Keys.add("roda", InputConstants.KEY_V, category);
        Waypoints.register();
        Activity.register();
        PerfectWatch.register();
        Traveler.register();
        Clocks.register();
        Carries.register();
        Purse.register();
        Drops.register(folder.resolve("paivapack/anotacoes"));
        com.exemplo.paivapack.world.RngFeed.register();
        com.exemplo.paivapack.world.DiscordPresence.register();
        com.exemplo.paivapack.world.Updates.register();
        com.exemplo.paivapack.world.Updater.register();
        com.exemplo.paivapack.world.Greeting.register();
        Mayor.register();
        FullBag.register();
        Status.register();
        Combat.register();
        SlayerBoss.register();
        DungeonRooms.register();
        DungeonRoute.register(category);
        Dungeon.register();
        com.exemplo.paivapack.world.Paces.register();
        RunCoach.register(folder.resolve("paivapack/anotacoes"));
        com.exemplo.paivapack.world.LuckKeeper.register(folder.resolve("paivapack/sorte"));
        com.exemplo.paivapack.world.Highlights.register(folder.resolve("paivapack/destaques"));
        com.exemplo.paivapack.video.Recorder.register();
        RoomGhost.register(folder.resolve("paivapack/passagens"));
        com.exemplo.paivapack.world.RaceGuide.register(folder.resolve("paivapack/corridas"));
        RunReplays.register(folder.resolve("paivapack/replays"));
        RouteRecorder.register(folder.resolve("paivapack/rotas.json"));
        RoomScan.register(folder.resolve("paivapack/salas"));
        com.exemplo.paivapack.world.MemoWatch.register(folder.resolve("paivapack/recados.json"), screen -> next = () -> screen);
        com.exemplo.paivapack.world.LoanWatch.register(folder.resolve("paivapack/emprestimos.json"), screen -> next = () -> screen);
        Teammates.register(folder.resolve("paivapack/pessoas.json"), screen -> next = () -> screen);
        DungeonBoss.register();
        DungeonMap.register();
        Puzzles.register();
        Devices.register();
        StarredMobs.register();
        SkyChanger.register();
        BlockOverlay.register();
        Mining.register();
        com.exemplo.paivapack.world.Shaft.register(folder.resolve("paivapack/anotacoes"));
        Fishing.register();
        Hud.register();
        ChatHelp.register();
        PartyArrivals.register();
        ClientSendMessageEvents.MODIFY_COMMAND.register(command ->
                config.aliasesOn && KeyCommands.onHypixel() ? Aliases.expand(config.aliases, command) : command);

        HudEditor.register(category);
        KeyMapping key = Keys.add("menu", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping hub = Keys.add("menus", InputConstants.KEY_K, category);
        KeyMapping trip = Keys.add("viagem", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping list = Keys.add("comandos", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping mines = Keys.add("minas", InputConstants.UNKNOWN.getValue(), category);
        KeyMapping moment = Keys.add("momento", InputConstants.UNKNOWN.getValue(), category);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (moment.consumeClick()) com.exemplo.paivapack.world.Highlights.hand();
            while (key.consumeClick()) next = MenuScreen::new;
            while (hub.consumeClick()) if (config.hubMenu && KeyCommands.onHypixel()) next = com.exemplo.paivapack.ui.HubScreen::new;
            while (mines.consumeClick()) if (config.mineEvents && KeyCommands.onHypixel()) next = MineEventScreen::new;
            while (list.consumeClick()) if (config.commandMenu && KeyCommands.onHypixel()) next = CommandScreen::new;
            while (trip.consumeClick()) if (config.travelMenu && KeyCommands.onHypixel()) next = TravelScreen::new;
            while (wheel.consumeClick()) if (config.wheel && KeyCommands.onHypixel()) next = () -> new WheelScreen(wheel);
            if (next != null && mc.player != null) mc.gui.setScreen(next.get());
            next = null;
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"ps", "paiva", "teclas"}) {
                var menu = ClientCommands.literal(name).executes(c -> {
                    if (name.equals("teclas")) MenuScreen.openKeysNext();
                    next = MenuScreen::new; // o chat ainda vai fechar; o menu abre no fim do tick
                    return 1;
                });
                if (!name.equals("teclas")) menu.then(ClientCommands.argument("comando", StringArgumentType.greedyString())
                        .suggests((c, all) -> SharedSuggestionProvider.suggest(com.exemplo.paivapack.core.Commands.all().stream().map(x -> x.line().strip()).distinct(), all))
                        .executes(c -> inside(StringArgumentType.getString(c, "comando"))));
                dispatcher.register(menu);
            }
            dispatcher.register(ClientCommands.literal("pv").requires(c -> config.profileViewer)
                    .executes(c -> view(Minecraft.getInstance().getUser().getName()))
                    .then(ClientCommands.argument("jogador", StringArgumentType.word())
                            .suggests((c, all) -> SharedSuggestionProvider.suggest(c.getSource().getOnlinePlayerNames(), all))
                            .executes(c -> view(StringArgumentType.getString(c, "jogador")))));
            for (String name : new String[] {"procurar", "market"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.signFind).executes(c -> {
                    next = () -> new FindScreen("");
                    return 1;
                }).then(ClientCommands.argument("item", StringArgumentType.greedyString()).executes(c -> {
                    String typed = StringArgumentType.getString(c, "item");
                    next = () -> new FindScreen(typed);
                    return 1;
                })));
            }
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
            for (String name : new String[] {"salas", "rooms"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.roomStudy).executes(c -> {
                    next = () -> new RoomScreen(null, DungeonRoute.room()); // na dungeon, abre a sala atual
                    return 1;
                }).then(ClientCommands.argument("sala", StringArgumentType.greedyString()).executes(c -> {
                    String room = StringArgumentType.getString(c, "sala");
                    next = () -> new RoomScreen(null, room);
                    return 1;
                })));
            }
            for (String name : new String[] {"corrida", "run"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.runReport).executes(c -> {
                    next = () -> new RunScreen(RunScreen.Page.RUN);
                    return 1;
                }));
            }
            for (String name : new String[] {"runs", "drt"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.runReport).executes(c -> {
                    next = () -> new RunScreen(RunScreen.Page.HISTORY);
                    return 1;
                }));
            }
            dispatcher.register(ClientCommands.literal("replay").requires(c -> config.runReplay).executes(c -> {
                next = RunScreen::replay;
                return 1;
            }));
            for (String name : new String[] {"metas", "goals"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.coinGoals).executes(c -> {
                    next = () -> new com.exemplo.paivapack.ui.GoalScreen(null);
                    return 1;
                }));
            }
            for (String name : new String[] {"treinador", "coach"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.runReport && config.runTrainer).executes(c -> {
                    next = () -> new RunScreen(RunScreen.Page.COACH);
                    return 1;
                }));
            }
            for (String name : new String[] {"montar", "craftplan"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.craftGoals).executes(c -> {
                    next = () -> new CraftScreen(null);
                    return 1;
                }));
            }
            dispatcher.register(ClientCommands.literal("carry").requires(c -> config.carryCount).executes(c -> {
                next = CarryScreen::new;
                return 1;
            }).then(ClientCommands.argument("quem", StringArgumentType.greedyString()).executes(c -> {
                Carry fresh = CarryBook.read(StringArgumentType.getString(c, "quem"));
                if (fresh == null) {
                    Offer.say(t("Escreva o nome, quantas e o preço. Exemplo: /carry Bia 5 1.2m", "Write the name, how many and the price. Example: /carry Bia 5 1.2m"), Colors.DANGER);
                    return 0;
                }
                Carry now = CarryBook.add(config.carries, fresh);
                config.save();
                Offer.say("Carry: " + now.name + " " + now.done + "/" + now.asked, Colors.READY);
                return 1;
            })));
            for (String name : new String[] {"extrato", "ledger"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.coinLedger).executes(c -> {
                    next = LedgerScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"novidades", "whatsnew"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.awayNews).executes(c -> {
                    next = AwayScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"pronto", "caniwin"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.readyCheck).executes(c -> {
                    next = ReadyScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"proximo", "nextstep"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.nextStep).executes(c -> {
                    next = () -> new NextScreen(Minecraft.getInstance().getUser().getName());
                    return 1;
                }));
            }
            for (String name : new String[] {"comparar", "compare"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.profileViewer)
                        .executes(c -> versus(null))
                        .then(ClientCommands.argument("jogador", StringArgumentType.word())
                                .suggests((c, all) -> SharedSuggestionProvider.suggest(c.getSource().getOnlinePlayerNames(), all))
                                .executes(c -> versus(StringArgumentType.getString(c, "jogador")))));
            }
            for (String name : new String[] {"calar", "hush"}) {
                dispatcher.register(ClientCommands.literal(name).then(ClientCommands.argument("lembrete", com.mojang.brigadier.arguments.IntegerArgumentType.integer())
                        .executes(c -> ChatHelp.hush(com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "lembrete")))));
            }
            for (String name : new String[] {"musica", "music"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> AreaMusic.open()));
            }
            for (String name : new String[] {"mes", "month"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.monthRecap).executes(c -> {
                    next = MonthScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"azar", "luck"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.luckLog).executes(c -> {
                    next = com.exemplo.paivapack.ui.LuckScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"mesa", "superpairs"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.dryStreak).executes(c -> {
                    next = com.exemplo.paivapack.ui.TableScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"planohotm", "hotmplan"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.hotmPlan).executes(c -> {
                    next = com.exemplo.paivapack.ui.HotmScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"orcamento", "budget"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.shardBudget).executes(c -> {
                    next = com.exemplo.paivapack.ui.BudgetScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"atualizar", "atualizacoes", "updates"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> {
                    next = () -> new com.exemplo.paivapack.ui.UpdateScreen(null);
                    return 1;
                }));
            }
            for (String name : new String[] {"ia", "assistente", "assistant"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> {
                    next = () -> new com.exemplo.paivapack.ui.AssistantScreen(null, "");
                    return 1;
                }));
            }
            for (String name : new String[] {"fusao", "fusion"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.fusionPlan).executes(c -> {
                    next = com.exemplo.paivapack.ui.FusionScreen::new;
                    return 1;
                }));
            }
            com.exemplo.paivapack.world.Critters.screen(page -> next = () -> new com.exemplo.paivapack.ui.SafariScreen(com.exemplo.paivapack.ui.SafariScreen.Page.valueOf(page)));
            for (String name : new String[] {"pesca", "fishing"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.fishingTrips).executes(c -> {
                    next = com.exemplo.paivapack.ui.FishScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"visitantes", "visitors"}) garden(dispatcher, name, com.exemplo.paivapack.ui.GardenScreen.Page.VISITORS, () -> config.visitors || config.visitorList || config.visitorBook);
            for (String name : new String[] {"compostagem", "composter"}) garden(dispatcher, name, com.exemplo.paivapack.ui.GardenScreen.Page.COMPOSTER, () -> config.composterPlan);
            for (String name : new String[] {"concurso", "contest"}) garden(dispatcher, name, com.exemplo.paivapack.ui.GardenScreen.Page.CONTEST, () -> config.contestPanel || config.contestLog);
            for (String name : new String[] {"destaques", "highlights"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.momentLog).executes(c -> {
                    next = com.exemplo.paivapack.ui.HighlightScreen::new;
                    return 1;
                }).then(ClientCommands.literal("ajustes").executes(c -> {
                    next = () -> new com.exemplo.paivapack.ui.HighlightScreen().settings();
                    return 1;
                })));
            }
            for (String name : new String[] {"baus", "chests"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.dungeonChests).executes(c -> {
                    next = ChestScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"desafios", "challenges"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.dailyChallenges).executes(c -> {
                    next = com.exemplo.paivapack.ui.ChallengeScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"patrimonio", "worth"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.fortuneLog).executes(c -> {
                    next = com.exemplo.paivapack.ui.FortuneScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"parados", "idle"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.idleItems).executes(c -> {
                    next = com.exemplo.paivapack.ui.IdleScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"morte", "deathrecap"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.deathRecap).executes(c -> {
                    next = DeathScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"drops", "drophistory"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.dropLog).executes(c -> {
                    next = DropScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"listadrops", "droplist"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.dropLog).executes(c -> {
                    next = DropListScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"prefeito", "mayor"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.mayorNews).executes(c -> {
                    next = MayorScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"hoje", "today"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.dailyList).executes(c -> {
                    next = TodayScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"tempos", "clocks"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.clocks).executes(c -> {
                    next = ClockScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"mineshaft", "shafts"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.mineshaft).executes(c -> {
                    next = com.exemplo.paivapack.ui.ShaftScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"hollows", "cristais", "crystals"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.hollows).executes(c -> {
                    next = com.exemplo.paivapack.ui.HollowsScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"tuneis", "tunnels"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.tunnels).executes(c -> {
                    next = com.exemplo.paivapack.ui.TunnelScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"minas", "mines"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.mineEvents).executes(c -> {
                    next = MineEventScreen::new;
                    return 1;
                }));
            }
            dispatcher.register(ClientCommands.literal("f3").requires(c -> config.f3).executes(c -> {
                next = DebugScreen::new;
                return 1;
            }));
            for (String name : new String[] {"menus", "telas"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.hubMenu).executes(c -> {
                    next = com.exemplo.paivapack.ui.HubScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"comandos", "cmds"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.commandMenu).executes(c -> {
                    next = CommandScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"viagem", "travel"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.travelMenu).executes(c -> {
                    next = TravelScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"treino", "training"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.terminalTraining).executes(c -> {
                    next = () -> new TrainScreen(null);
                    return 1;
                }));
            }
            for (String name : new String[] {"achar", "find"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.islandChests).executes(c -> {
                    next = () -> new StorageScreen("");
                    return 1;
                }).then(ClientCommands.argument("item", StringArgumentType.greedyString()).executes(c -> {
                    String item = StringArgumentType.getString(c, "item");
                    next = () -> new StorageScreen(item);
                    return 1;
                })));
            }
            for (String name : new String[] {"guardado", "stored"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.storagePreview).executes(c -> {
                    next = StorageScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"personalizar", "customitem"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.renameItems).executes(c -> {
                    next = () -> new CustomizeScreen(null, false);
                    return 1;
                }));
            }
            for (String name : new String[] {"renomear", "renameitem"}) {
                dispatcher.register(ClientCommands.literal(name).requires(c -> config.renameItems).executes(c -> {
                    next = () -> new CustomizeScreen(null, true);
                    return 1;
                }).then(ClientCommands.argument("nome", StringArgumentType.greedyString())
                        .executes(c -> renameItem(c.getSource(), StringArgumentType.getString(c, "nome")))));
            }
            dispatcher.register(ClientCommands.literal("paineis").executes(c -> {
                next = () -> new HudEditor(null);
                return 1;
            }));
            if (Edition.FULL) dispatcher.register(ClientCommands.literal("esp").executes(c -> {
                boolean on = config.seeThrough();
                config.save();
                Hud.touch();
                c.getSource().sendFeedback(Offer.marked(Component.literal(on
                        ? t("ESP da dungeon ligado: mobs, morcegos, time, portas e mapa inteiro. É contra as regras do Hypixel e pode dar ban.", "Dungeon ESP on: mobs, bats, team, doors and whole map. It is against Hypixel rules and can get you banned.")
                        : t("ESP da dungeon desligado.", "Dungeon ESP off.")).withColor(on ? Colors.DANGER : Colors.READY)));
                return 1;
            }));
            for (String name : new String[] {"semtraducao", "untranslated"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> {
                    int many = com.exemplo.paivapack.world.UntoldFile.save();
                    if (many > 0) net.minecraft.util.Util.getPlatform().openPath(com.exemplo.paivapack.world.UntoldFile.file().getParent());
                    Offer.say(many == 0 ? t("Nenhuma frase sem tradução ainda. Abra os menus do SkyBlock e tente de novo.", "No untranslated text yet. Open the SkyBlock menus and try again.")
                            : t("Frases ainda em inglês: " + many + ". Estão no arquivo falta-traduzir.txt, na pasta que abriu.", "Text still in English: " + many + ". It is in falta-traduzir.txt, in the folder that opened."), Colors.DIM);
                    return 1;
                }));
            }
            for (String name : new String[] {"sons", "sounds"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> {
                    next = SoundScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"mao", "hand"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> {
                    next = () -> new HandScreen(null);
                    return 1;
                }));
            }
            for (String name : new String[] {"configuracao", "psconfig"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> {
                    next = () -> new com.exemplo.paivapack.ui.ConfigScreen(null);
                    return 1;
                }));
            }
            for (String name : new String[] {"waypoint", "waypoints"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> {
                    next = PlaceScreen::new;
                    return 1;
                }));
            }
            for (String name : new String[] {"marcas", "marks"}) {
                dispatcher.register(ClientCommands.literal(name).executes(c -> {
                    next = () -> new MarksScreen(null);
                    return 1;
                }));
            }
            dispatcher.register(ClientCommands.literal("mapa").executes(c -> {
                next = () -> new HudEditor(null, "mapa");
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
                c.getSource().sendFeedback(Offer.marked(Component.literal(
                        config.compactChat ? t("Chat compacto ligado", "Compact chat is on")
                                : t("Chat compacto desligado", "Compact chat is off"))));
                return 1;
            }));
        });
    }

    private static int item(String name) {
        next = () -> name == null ? new ItemScreen(null, null, ItemStack.EMPTY) : ItemScreen.search(name);
        return 1;
    }

    private static int versus(String other) {
        next = () -> PlayerScreen.versus(Minecraft.getInstance().getUser().getName(), other);
        return 1;
    }

    /** "/ps mes" é o mesmo que "/mes". O que não é um comando vira uma pesquisa no menu. */
    private static int inside(String typed) {
        String text = typed.strip().replaceFirst("^/+", "");
        int cut = text.indexOf(' ');
        var command = com.exemplo.paivapack.core.Commands.named(cut < 0 ? text : text.substring(0, cut));
        if (command == null) next = () -> MenuScreen.looking(text);
        else if (cut < 0) {
            // O chat ainda vai fechar: o que ele abriria agora se perderia
            if (command.how() == com.exemplo.paivapack.core.Commands.How.RUN) KeyCommands.send(text);
            else next = () -> new net.minecraft.client.gui.screens.ChatScreen("/" + command.line(), false);
        } else KeyCommands.send(text);
        return 1;
    }

    private static int view(String player) {
        next = () -> new PlayerScreen(player);
        return 1;
    }

    /** O nome vale para o item da mão; aceita &6, &l e &#FFAA00. */
    private static int renameItem(FabricClientCommandSource to, String name) {
        ItemStack item = to.getPlayer().getMainHandItem();
        if (ItemNames.id(item).isEmpty()) {
            to.sendError(Component.literal(t("Segure um item que possa ter nome próprio. Materiais e pilhas não guardam.", "Hold an item that can have its own name. Materials and stacks cannot keep one.")));
            return 0;
        }
        ItemNames.set(item, FancyName.typed(name.strip()));
        config.save();
        to.sendFeedback(Offer.marked(Component.literal(t("Nome novo, só para você: ", "New name, only for you: ")).append(ItemNames.draw(ItemNames.now(item)))));
        return 1;
    }

    /** Nome vazio devolve o original. */
    private static int rename(FabricClientCommandSource to, int number, String name) {
        String page = "Backpack " + number;
        if (name.isBlank()) config.pageNames.remove(page);
        else config.pageNames.put(page, name.strip());
        config.save();
        to.sendFeedback(Offer.marked(Component.literal(t("Mochila ", "Backpack ") + number + ": " + (name.isBlank() ? t("sem nome", "no name") : name.strip()))));
        return 1;
    }

    private static void garden(com.mojang.brigadier.CommandDispatcher<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource> to, String name, com.exemplo.paivapack.ui.GardenScreen.Page page, java.util.function.BooleanSupplier on) {
        to.register(ClientCommands.literal(name).requires(c -> on.getAsBoolean()).executes(c -> {
            next = () -> new com.exemplo.paivapack.ui.GardenScreen(page);
            return 1;
        }));
    }
}
