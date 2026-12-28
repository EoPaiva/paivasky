package com.exemplo.paivapack.test;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.ChatView;
import com.exemplo.paivapack.core.Alias;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DungeonData;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.InventoryButton;
import com.exemplo.paivapack.core.PlayerPages;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.RoomPrint;
import com.exemplo.paivapack.core.Shortcut;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.HudEditor;
import com.exemplo.paivapack.hud.MarksScreen;
import com.exemplo.paivapack.hud.VitalBars;
import com.exemplo.paivapack.inventory.ChestValue;
import com.exemplo.paivapack.inventory.Gear;
import com.exemplo.paivapack.inventory.ItemCooldowns;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.inventory.ItemSearch;
import com.exemplo.paivapack.inventory.CoflPrices;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.RarityBack;
import com.exemplo.paivapack.inventory.SlotMarks;
import com.exemplo.paivapack.inventory.Wardrobe;
import com.exemplo.paivapack.performance.Performance;
import com.exemplo.paivapack.player.PlayerSource;
import com.exemplo.paivapack.ui.InkScreen;
import com.exemplo.paivapack.ui.ItemScreen;
import com.exemplo.paivapack.ui.MenuScreen;
import com.exemplo.paivapack.ui.PlayerScreen;
import com.exemplo.paivapack.world.Dungeon;
import com.exemplo.paivapack.world.DungeonRooms;
import com.exemplo.paivapack.world.DungeonRoute;
import com.exemplo.paivapack.world.EnderNodes;
import com.exemplo.paivapack.world.Mining;
import com.exemplo.paivapack.world.Puzzles;
import com.exemplo.paivapack.world.StarredMobs;
import com.exemplo.paivapack.world.Waypoints;
import com.mojang.authlib.GameProfile;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.zip.ZipFile;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.GameType;
import org.lwjgl.glfw.GLFW;

public class PaivaPackGameTest implements FabricClientGameTest {
    private static final int G = GLFW.GLFW_KEY_G;
    /** Falhas que não impedem as próximas etapas. */
    private final List<String> failed = new ArrayList<>();
    private static final List<String> asked = new CopyOnWriteArrayList<>();
    private final List<String> sent = new CopyOnWriteArrayList<>();
    private ClientGameTestContext ctx;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext context) {
        ctx = context;
        ctx.runOnClient(mc -> {
            PaivaPack.config().profileServer = "off"; // nenhum teste chama o servidor de verdade sem querer
            PaivaPack.config().storageBoard = false; // os testes de baú clicam no lugar de sempre; ela tem o seu
            PaivaPack.config().gamePt = PaivaPack.config().gamePtBoard = PaivaPack.config().gamePtChat = PaivaPack.config().gamePtTitle = PaivaPack.config().gamePtTab = false; // os outros conferem o texto do jogo; ele tem o seu
            PaivaPack.config().eggHunt = false; // na primavera do SkyBlock, que vem pela hora de verdade, o aviso dos ovos entraria no meio dos outros
        });
        if (System.getProperty("paivapack.parte", "").equals("R")) {
            realRooms();
            return;
        }
        if (System.getProperty("paivapack.parte", "").startsWith("fotos")) {
            photos();
            return;
        }
        if (System.getProperty("paivapack.parte", "").equals("inicio")) {
            opening();
            return;
        }
        if (System.getProperty("paivapack.parte", "").equals("abrir")) {
            allOnFromTheStart();
            return;
        }
        try (TestSingleplayerContext w = context.worldBuilder().adjustSettings(s -> s.setAllowCommands(true)).create()) {
            start(w);
            // Os comandos do próprio mod passam por aqui, mas não chegam ao servidor
            ClientSendMessageEvents.COMMAND.register(c -> {
                if (!c.equals("coords") && !c.startsWith("paivamarcar") && !c.equals("paivaboss")) sent.add(c);
            });
            String part = System.getProperty("paivapack.parte", "A");
            if (part.equals("A")) {
                chat();
                menu();
                keys();
            }
            if (part.equals("C")) {
                brand("Hypixel BungeeCord (teste)");
                aliases();
                coords();
                boss();
                performance();
            }
            if (part.equals("B")) {
                brand("Hypixel BungeeCord (teste)");
                inventory();
                gear();
                search();
                storage();
                value();
                cooldowns();
            }
            if (part.equals("D")) {
                brand("Hypixel BungeeCord (teste)");
                dungeon();
                mobs();
                mining();
            }
            if (part.equals("F")) {
                brand("Hypixel BungeeCord (teste)");
                puzzles();
            }
            if (part.equals("#")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::livid, this::rename, this::sweep);
            }
            if (part.equals("G")) {
                brand("Hypixel BungeeCord (teste)");
                run();
                floorSeven();
                menus();
            }
            if (part.equals("H")) {
                brand("Hypixel BungeeCord (teste)");
                items();
                bazaarIcons();
            }
            if (part.equals("I")) {
                brand("Hypixel BungeeCord (teste)");
                wardrobe();
            }
            if (part.equals("J")) {
                brand("Hypixel BungeeCord (teste)");
                messages();
            }
            if (part.equals("K")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                tab("Area: Hub");
                ctx.waitTicks(20);
                vitals();
            }
            if (part.equals("L")) {
                brand("Hypixel BungeeCord (teste)");
                slayer();
            }
            if (part.equals("S")) {
                brand("Hypixel BungeeCord (teste)");
                viewer();
            }
            if (part.equals("2")) {
                brand("Hypixel BungeeCord (teste)");
                realPlayers();
            }
            if (part.equals("T")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::itemPages, this::mapOptions, this::estimate);
            }
            if (part.equals("U")) {
                brand("Hypixel BungeeCord (teste)");
                sea();
            }
            if (part.equals("V")) {
                brand("Hypixel BungeeCord (teste)");
                small();
            }
            if (part.equals("4")) {
                brand("Hypixel BungeeCord (teste)");
                cuts();
            }
            if (part.equals("5")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::protect, this::gyro, this::lives, this::blood, this::map);
            }
            if (part.equals("@")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::dying, this::quickChest, this::chestSums, this::sheets);
            }
            if (part.equals("6")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                party();
            }
            if (part.equals("8")) {
                brand("Hypixel BungeeCord (teste)");
                newChat();
            }
            if (part.equals("c")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::translator, this::commandMenu);
            }
            if (part.equals("f")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::lobbyDay, this::longChat, this::f3);
            }
            if (part.equals("flip")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::flipList, this::flipKeys, this::flipOrders);
            }
            if (part.equals("metas")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::hub, this::zoom, this::lockedSlots, this::refill, this::coinGoals, this::coach);
            }
            if (part.equals("mes")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::katFlips, this::paidItem, this::cheapOrDear, this::nextTier, this::outside, this::sameRoom, this::month);
            }
            if (part.equals("novas")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::whileAway, this::whenToBuy, this::colorSight, this::canIWin, this::nags);
            }
            if (part.equals("passos")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::nextStep, this::beginner, this::wallet, this::souls, this::areaMusic);
            }
            if (part.equals("tempo")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::ownTime, this::bestPartner, this::beforeLeaving);
            }
            if (part.equals("amigos")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::loans, this::slang, this::bestHours);
            }
            if (part.equals("compras")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::visitorList);
            }
            if (part.equals("roleta")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::reel);
            }
            if (part.equals("rng")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::rngChannel);
            }
            if (part.equals("baus")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::storageBoard, this::chestLook);
            }
            if (part.equals("portugues")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::gameInPortuguese);
            }
            if (part.equals("achar")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::islandChests, this::savedPlaceAlert, this::barelySells, this::whyItFroze, this::collectionProgress);
            }
            if (part.equals("config")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::configMove);
            }
            if (part.equals("nodes")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::enderNodes);
            }
            if (part.equals("croesus")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::croesusPlan);
            }
            if (part.equals("garden")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::gardenPlan);
            }
            if (part.equals("pescaria")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::fishingTrip);
            }
            if (part.equals("fusao")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::shardFusion);
            }
            if (part.equals("hotm")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::hotmBuild);
            }
            if (part.equals("slayers")) {
                brand("Hypixel BungeeCord (teste)");
                server("time set noon");
                server("tp @a 0.5 -60 0.5 0 0");
                each(this::voidgloom, this::demonlord, this::broodfather, this::packmaster, this::revenant, this::bloodfiend, this::friendBoss, this::carried);
            }
            if (part.equals("mesa")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::drought);
            }
            if (part.equals("azar")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::luck);
            }
            if (part.equals("textura")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::oldLooks);
            }
            if (part.equals("destaques")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::moments, this::clips);
            }
            if (part.equals("mineshaft")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::mineshaftVisit, this::tunnels, this::hollowsTracker, this::shaftWarp);
            }
            if (part.equals("minerio")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::bestBlock, this::shaftCall);
            }
            if (part.equals("lugares")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::savedPlaces);
            }
            if (part.equals("lista")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::dropList);
            }
            if (part.equals("recados")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::idle, this::reserve, this::memos, this::dangerBoss);
            }
            if (part.equals("dias")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::races, this::challenges, this::fortune);
            }
            if (part.equals("up")) {
                brand("Hypixel BungeeCord (teste)");
                upgrade();
            }
            if (part.equals("mao")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::hand, this::fade, this::partyPanel, this::goodItems);
            }
            if (part.equals("sons")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::sounds, this::petWheel, this::auctionPrice);
            }
            if (part.equals("sete")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::glass, this::bossNumbers, this::partyTells, this::wrongClicks); // o vidro das portas só existe antes do boss
            }
            if (part.equals("reis")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::spirit, this::dragons, this::targetsAndGate);
            }
            if (part.equals("extra")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::searchSums, this::manners, this::guides, this::mouseLock, this::signSearch, this::optionCopy, this::lobbyFill);
            }
            if (part.equals("d")) {
                brand("Hypixel BungeeCord (teste)");
                mineEvents();
            }
            if (part.equals("9")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::zealots, this::runScreens, this::runHistory, this::training, this::wholeRun, this::roomNotes);
            }
            if (part.equals("0")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::travel, this::craftPlan, this::clocks, this::missingShift);
            }
            if (part.equals("_")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::trades, this::carries, this::ledger);
            }
            if (part.equals("+")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::classes, this::death, this::dungeonMeter, this::today, this::salvageLine);
            }
            if (part.equals("=")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::floorMoney, this::priceAlert, this::clothes, this::starCost, this::people, this::roomStudy, this::reroll, this::askPrice);
            }
            if (part.equals("-")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::drops, this::mayor, this::fullBag, this::reforge, this::peek);
            }
            if (part.equals("7")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::seventh, this::leaping, this::elle, this::bound);
            }
            if (part.equals("3")) {
                brand("Hypixel BungeeCord (teste)");
                itemList();
                mineProfit();
                profits();
            }
            if (part.equals("Z")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::season, this::carnival, this::greenhouse, this::deeper, this::mines);
            }
            if (part.equals("1")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::cleanScreen, this::pickups, this::marketMenus, this::signSum, this::dungeonMore, this::fights, this::crimsonMore, this::stored);
            }
            if (part.equals("Y")) {
                brand("Hypixel BungeeCord (teste)");
                forest();
            }
            if (part.equals("X")) {
                brand("Hypixel BungeeCord (teste)");
                rift();
            }
            if (part.equals("W")) {
                brand("Hypixel BungeeCord (teste)");
                weight();
            }
            if (part.equals("Q")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                server("time set noon");
                server("tp @a 0.5 -60 0.5 0 10");
                around();
                looks();
            }
            if (part.equals("O")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                server("time set noon");
                server("tp @a 0.5 -60 0.5 0 10");
                digging();
            }
            if (part.equals("P")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                server("time set noon");
                server("tp @a 0.5 -60 0.5 0 10");
                garden();
                notes();
            }
            if (part.equals("N")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                server("time set noon");
                server("tp @a 0.5 -60 0.5 0 0");
                nether();
            }
            if (part.equals("M")) {
                brand("Hypixel BungeeCord (teste)");
                diana();
                etherwarp();
            }
            if (part.equals("~")) {
                brand("Hypixel BungeeCord (teste)");
                frozen();
                crimsonLong(false);
            }
            if (part.equals("%")) {
                brand("Hypixel BungeeCord (teste)");
                crimsonLong(true);
            }
            if (part.equals("E")) {
                brand("Hypixel BungeeCord (teste)");
                ctx.runOnClient(mc -> cfg().eventPanel = cfg().petPanel = true);
                fishing();
                activity();
                look();
                panels();
            }
            check(failed.isEmpty(), String.join("; ", failed));
            System.out.println("[TESTE] OK: tudo");
        }
    }

    private void start(TestSingleplayerContext w) {
        world = w;
        ctx.waitTicks(40);
        CoflPrices.source = PaivaPackGameTest::cofl;
        com.exemplo.paivapack.chat.Translator.source = PaivaPackGameTest::translated;
        com.exemplo.paivapack.world.Mayor.source = () -> { throw new java.io.IOException("sem internet no teste"); };
        ctx.runOnClient(mc -> {
            cfg().language = "pt";
            catalog();
        }); // o Minecraft do teste abre em inglês
        server("gamemode survival @a");
        server("gamerule minecraft:advance_time false");
        server("scoreboard objectives add sb dummy \"SKYBLOCK\"");
        server("scoreboard objectives setdisplay sidebar sb");
        ctx.waitTicks(10);
    }

    // ---- etapas

    private void chat() {
        say("limpo", "oi", "oi", "oi", "outra", "oi", "-----", "-----", "outra");
        expectChat("limpo", "oi [3x]", "-----", "-----", "outra [1x]");
        command("/compactchat");
        say("oi", "oi");
        expectChat("oi", "oi");
        command("/compactchat");
        say("oi", "oi");
        expectChat("oi [1x]");
        ok("chat compacto");
    }

    /** Dungeon > Estilo de jogo: cada um com a sua página, e usar um tira o outro. */
    private void playStyles() {
        spot("tab:DUNGEON");
        look("menu-dungeon");
        spot("style:BLOOD");
        spot("feature:style:BLOOD");
        look("menu-estilo-blood");
        check(is(mc -> cfg().bloodRusher && !cfg().clearFirst), "Blood Rusher não ficou em uso");
        spot("style:CLEAR");
        check(is(mc -> cfg().bloodRusher), "só abrir a página não pode trocar o estilo");
        spot("feature:style:CLEAR");
        look("menu-estilo-clear");
        check(is(mc -> cfg().clearFirst && !cfg().bloodRusher), "Clear não tomou o lugar do Blood Rusher");
        spot("feature:quickRoute");
        check(is(mc -> !cfg().quickRoute), "a função não respondeu na página do estilo");
        spot("feature:quickRoute");
        spot("style:SECRETS");
        spot("feature:style:SECRETS");
        look("menu-estilo-secrets");
        check(is(mc -> cfg().secretRoute && !cfg().clearFirst && !cfg().clearMode && !cfg().bloodRusher), "Secrets não ficou em uso");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE); // volta para a categoria inteira
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof MenuScreen m && m.spot("feature:style:SECRETS") == null), "Esc não voltou para Dungeon");
    }

    private void menu() {
        command("/ps");
        check(is(mc -> mc.gui.screen() instanceof MenuScreen), "/ps não abriu o menu");
        esc();
        command("/paiva");
        check(is(mc -> mc.gui.screen() instanceof MenuScreen), "/paiva não abriu o menu");
        look("menu-teclas-vazio");
        spot("lang:en");
        look("menu-ingles");
        check(is(mc -> Words.english() && cfg().language.equals("en")), "o menu não mudou para inglês");
        spot("lang:pt");
        check(is(mc -> !Words.english()), "o menu não voltou para português");
        spot("tab:CHAT");
        look("menu-chat");
        for (int i = 0; i < 2; i++) {
            spot("feature:compactChat");
            spot("feature:coords");
            boolean on = i == 1;
            check(is(mc -> cfg().compactChat == on && cfg().coords == on), "a linha não trocou a opção");
        }
        spot("tab:INVENTORY");
        look("menu-inventario");
        spot("feature:buttons"); // está embaixo: precisa rolar
        check(is(mc -> !cfg().buttons), "rolar não achou a linha de baixo");
        spot("feature:buttons");
        spot("edit");
        look("menu-botoes");
        spot("button:3");
        spot("icon:bone");
        check(is(mc -> cfg().inventory.get(3).icon.equals("bone")), "não trocou o ícone");
        check(is(mc -> com.exemplo.paivapack.inventory.Icons.ALL.stream().noneMatch(i -> com.exemplo.paivapack.inventory.Icons.get(i).is(Items.BARRIER))), "ícone que o jogo não tem");
        spot("new");
        ctx.getInput().typeChars("/warp end");
        ctx.waitTicks(2);
        spot("icon:ender_pearl");
        check(is(mc -> cfg().inventory.size() == 15 && cfg().inventory.getLast().command.equals("/warp end") && cfg().inventory.getLast().icon.equals("ender_pearl")), "não criou o botão");
        look("menu-botao-novo");
        spot("new");
        ctx.getInput().typeChars("/warp mines");
        ctx.waitTicks(2);
        spot("button:14");
        spot("delete");
        check(is(mc -> cfg().inventory.size() == 15 && cfg().inventory.getLast().command.equals("/warp mines")), "apagou o botão errado");
        ctx.getInput().scroll(20);
        settle(400);
        spot("button:3");
        check(is(mc -> ((MenuScreen) mc.gui.screen()).spot("delete") == null), "um botão de lugar fixo não se apaga");
        for (int i = 0; i < 11; i++) spot("new");
        check(is(mc -> cfg().inventory.size() == 26 && ((MenuScreen) mc.gui.screen()).spot("new") == null), "passou do limite de criados");
        look("menu-botoes-cheio");
        spot("reset");
        spot("reset");
        check(is(mc -> cfg().inventory.get(3).icon.equals("armor") && cfg().inventory.size() == 14), "não voltou ao padrão");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE); // sai só da página dos botões
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof MenuScreen), "Esc na página dos botões fechou o menu");

        ctx.getInput().typeChars("fishing"); // começar a digitar já pesquisa, nos dois idiomas
        look("menu-pesquisa");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_DOWN);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(2);
        check(is(mc -> !cfg().fishing), "a pesquisa e o teclado não acharam o painel de pesca");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(2);
        check(is(mc -> cfg().fishing), "Enter não ligou de volta");
        playStyles();
        spot("tab:KEYS");

        spot("add:/warp garden");
        look("teclas-aperte");
        ctx.getInput().pressKey(G);
        ctx.waitTicks(2);
        check(is(mc -> cfg().shortcuts.size() == 1 && cfg().shortcuts.getFirst().key.equals("key.keyboard.g")
                && cfg().shortcuts.getFirst().command.equals("/warp garden")), "a tecla G não foi escolhida");
        spot("key:0"); // trocar para Ctrl+1
        ctx.getInput().holdControl();
        ctx.getInput().pressKey(GLFW.GLFW_KEY_1);
        ctx.getInput().releaseControl();
        ctx.waitTicks(2);
        check(is(mc -> cfg().shortcuts.getFirst().ctrl), "Ctrl+1 não foi escolhido");
        spot("key:0"); // Esc só cancela
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(2);
        check(is(mc -> mc.gui.screen() instanceof MenuScreen && cfg().shortcuts.getFirst().ctrl), "Esc não cancelou");
        spot("command");
        ctx.getInput().typeChars("x");
        ctx.waitTicks(2);
        check(is(mc -> cfg().shortcuts.getFirst().command.equals("/warp gardenx")), "não digitou no comando");
        ctx.runOnClient(mc -> {
            for (String c : new String[] {"/pets", "/ec", "/bz", "/is", "/hub", "/sacks"}) {
                cfg().shortcuts.add(new Shortcut("key.keyboard." + (c.equals("/ec") ? "p" : c.charAt(1)),
                        false, false, false, c));
            }
        });
        spot("tab:KEYS");
        look("teclas-repetida");
        spot("add:/g = /warp garden");
        look("menu-curtos");
        check(is(mc -> cfg().aliases.size() == 1 && cfg().aliases.getFirst().command.equals("/warp garden")), "não criou /g");
        double before = ctx.computeOnClient(mc -> cfg().panelBackground);
        spot("slider");
        check(is(mc -> cfg().panelBackground > before + 0.2), "o fundo dos painéis não mudou");
        ctx.runOnClient(mc -> cfg().panelBackground = 0);
        esc();
        ok("menu");
    }

    private void aliases() {
        ctx.runOnClient(mc -> {
            cfg().aliases.clear();
            cfg().aliases.add(new Alias("/dd", "/give @s diamond"));
        });
        int before = ctx.computeOnClient(mc -> mc.player.getInventory().countItem(Items.DIAMOND));
        command("/dd 5");
        expect(Items.DIAMOND, before + 5, "o comando curto não foi trocado");
        ctx.runOnClient(mc -> cfg().aliasesOn = false);
        command("/dd 5");
        expect(Items.DIAMOND, before + 5, "desligado, trocou o comando");
        ctx.runOnClient(mc -> cfg().aliasesOn = true);
        ok("comandos curtos");
    }

    private void coords() {
        sent.clear();
        command("/coords");
        check(sent.size() == 1 && sent.getFirst().matches("pc x: -?\\d+, y: -?\\d+, z: -?\\d+"), "/coords mandou " + sent);
        // Um aviso do jogo não marca sozinho, mas dá para clicar
        tell("[NPC] Jacob: olhe em 60 -50 90");
        check(is(mc -> Waypoints.count() == 0), "um NPC marcou sem clique");
        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(3);
        ctx.takeScreenshot("coordenada-no-chat");
        chatPiece("60 -50 90");
        ctx.waitTicks(3);
        check(is(mc -> Waypoints.count() == 1), "o clique não marcou");
        check(sent.size() == 1, "o clique mandou algo ao servidor: " + sent);
        if (is(mc -> mc.gui.screen() != null)) esc();
        tell("Party > [MVP+] Bia: x: 5, y: -58, z: 40 | Slayer boss");
        check(is(mc -> Waypoints.count() == 2), "a coordenada do grupo não marcou");
        String me = ctx.computeOnClient(mc -> mc.player.getGameProfile().name());
        tell("Party > " + me + ": x: 7, y: -58, z: 7");
        check(is(mc -> Waypoints.count() == 2), "marcou a minha própria coordenada");
        server("tp @a 0 -60 0 0 0");
        ctx.waitTicks(10);
        shots("marcas");
        server("tp @a 5 -60 39");
        ctx.waitTicks(10);
        check(is(mc -> Waypoints.count() == 1), "a marca não sumiu ao chegar");
        server("tp @a 0 -60 0 0 0");
        tell("Party > Bia: x: 20, y: -58, z: 40");
        tell("Party > Bia: x: -20, y: -58, z: 40 e x: 0, y: -50, z: 60");
        check(is(mc -> Waypoints.count() == 4), "várias marcas da mesma pessoa: " + ctx.computeOnClient(mc -> Waypoints.count()));
        shots("varias-marcas");
        // Sem x, y e z, como cada um escreve
        tell("Party > [MVP+] Bia: 123 439 -111");
        check(is(mc -> Waypoints.count() == 5), "três números no grupo não marcaram");
        tell("Party > Bia: vem 140/71/-95.");
        tell("Party > Bia: X90 Y70 Z-80, rapido");
        check(is(mc -> Waypoints.count() == 7), "coordenada bagunçada: " + ctx.computeOnClient(mc -> Waypoints.count()));
        tell("[312] [MVP+] Ana: vem aqui 200 70 -90");
        tell("Guild > [VIP] Caio [Officer]: 210, 70, -90");
        tell("From [MVP+] Duda: 220 70 -90");
        check(is(mc -> Waypoints.count() == 10), "chat geral, guilda e privado: " + ctx.computeOnClient(mc -> Waypoints.count()));
        tell("To [MVP+] Duda: 230 70 -90");
        tell("Party > Bia: 3 2 1");
        tell("Party > Bia: vendi por 512,106,623");
        check(is(mc -> Waypoints.count() == 10), "contagem, dinheiro ou mensagem minha virou marca");
        shots("marcas-bagunca");
        ok("coordenadas");
    }

    private void boss() {
        server("team add t");
        server("team modify t prefix \"Slay the \"");
        server("team modify t suffix \"boss!\"");
        server("team join t linha");
        ctx.waitTicks(15);
        // No grupo, o lugar sai sozinho, uma vez, e sem o botão
        tell("[VIP] Ana joined the party.");
        sent.clear();
        server("scoreboard players set linha sb 1");
        ctx.waitTicks(45);
        check(sent.size() == 1 && sent.getFirst().startsWith("pc x: ") && sent.getFirst().endsWith("| Slayer boss"), "o boss que nasceu: " + sent);
        check(!lastChat().contains("Seu boss nasceu"), "mandou e ainda ofereceu o botão: " + lastChat());
        server("scoreboard players reset linha sb");
        ctx.waitTicks(25);
        // Sem grupo, só o botão
        tell("You left the party.");
        sent.clear();
        server("scoreboard players set linha sb 1");
        ctx.waitTicks(25);
        check(sent.isEmpty(), "mandou o boss sozinho: " + sent);
        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(3);
        ctx.takeScreenshot("boss-botao");
        int[] at = ctx.computeOnClient(mc -> new int[] {
                6 + mc.font.width("Seu boss nasceu. [Mandar"), mc.getWindow().getGuiScaledHeight() - 45});
        clickAt(at[0], at[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
        if (is(mc -> mc.gui.screen() != null)) esc();
        check(sent.size() == 1 && sent.getFirst().startsWith("pc x: ") && sent.getFirst().endsWith("| Slayer boss"),
                "o clique do boss mandou: " + sent);
        command("/paivaboss");
        check(sent.size() == 1, "o mesmo boss foi mandado duas vezes: " + sent);
        server("scoreboard players reset linha sb");

        int marks = ctx.computeOnClient(mc -> Waypoints.count());
        sent.clear();
        String me = ctx.computeOnClient(mc -> mc.player.getGameProfile().name());
        server("tp @a 0 -60 0 0 0");
        for (String stand : new String[] {"8 -58 18 {CustomName:\"Spawned by: Caio\"", "-8 -58 18 {CustomName:\"Spawned by: Duda\"",
                "0 -58 18 {CustomName:\"Spawned by: " + me + "\""}) {
            server("summon minecraft:armor_stand " + stand + ",CustomNameVisible:1b,NoGravity:1b,Tags:[\"boss\"]}");
        }
        ctx.waitTicks(30);
        check(is(mc -> Waypoints.count() == marks + 2), "bosses dos outros: " + (ctx.computeOnClient(mc -> Waypoints.count()) - marks));
        check(sent.isEmpty(), "marcar o boss dos outros mandou " + sent);
        shots("boss-dos-outros");
        server("kill @e[tag=boss]");
        ctx.waitFor(mc -> Waypoints.count() <= marks, 4000);
        ok("boss de slayer");
    }

    private void performance() {
        int distance = ctx.computeOnClient(mc -> {
            mc.options.renderDistance().set(9);
            return mc.options.renderDistance().get();
        });
        command("/paiva");
        spot("tab:PERFORMANCE");
        spot("feature:");
        look("menu-desempenho");
        check(is(mc -> cfg().lightVideo && cfg().fewerParticles && cfg().hidePlayers && cfg().hideEntities
                && cfg().hideBlocks && cfg().noWeather && cfg().noGlint && cfg().saveInBackground), "faltou ligar algo");
        check(is(mc -> mc.options.renderDistance().get() == 4 && !mc.options.entityShadows().get()), "o vídeo não ficou leve");
        esc();
        server("weather thunder");
        server("setblock 0 -58 6 minecraft:chest");
        server("summon minecraft:lightning_bolt 3 -60 6");
        server("summon minecraft:item 0 -60 30 {Item:{id:\"minecraft:dirt\",count:1}}");
        server("particle minecraft:crit 0 -58 3 1 1 1 0 50");
        ctx.waitTicks(30);
        ctx.takeScreenshot("desempenho-ligado");
        check(is(mc -> Performance.hides(ParticleTypes.DUST)), "com tudo ligado, nenhuma partícula devia sobrar");
        ctx.runOnClient(mc -> cfg().noParticles = false);
        check(is(mc -> Performance.hides(ParticleTypes.CRIT) && !Performance.hides(ParticleTypes.DUST)), "partículas erradas");
        ctx.runOnClient(mc -> cfg().fewerParticles = false);
        check(is(mc -> Performance.drops(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, Items.VILLAGER_SPAWN_EGG))
                && !Performance.drops(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, Items.DIAMOND))), "a Jerry Rune não sumiu, ou levou outra junto");
        ctx.runOnClient(mc -> cfg().noParticles = cfg().fewerParticles = true);
        check(is(mc -> {
            for (var e : mc.level.entitiesForRendering()) {
                if (e instanceof ItemEntity) return Performance.hides(e, 0, -60, 0) && !Performance.hides(e, 0, -60, 25);
            }
            return false;
        }), "não escondeu o item longe");
        command("/paiva");
        spot("tab:PERFORMANCE");
        spot("feature:");
        check(is(mc -> !cfg().lightVideo && !cfg().noWeather && mc.options.renderDistance().get() == distance),
                "desligar não devolveu as opções de vídeo");
        esc();
        ok("desempenho");
    }

    private void storage() {
        ctx.runOnClient(mc -> cfg().search = true);
        chest("Ender Chest (2/9)", Map.of(9, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 32),
                0, named(Items.ARROW, "Enchanted Diamond")));
        esc();
        chest("Jumbo Backpack (Slot #5)", Map.of(9, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 64),
                10, real(Items.DIAMOND_BLOCK, "Enchanted Diamond Block", "ENCHANTED_DIAMOND_BLOCK", 3)));
        esc();
        open(InventoryScreen.class);
        clickSearch(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.getInput().typeChars("diamond");
        ctx.waitTicks(3);
        shots("outros-baus");
        sent.clear();
        int left = ctx.computeOnClient(mc -> ((com.exemplo.paivapack.mixin.ContainerScreenAccessor) mc.gui.screen()).paivapack$left());
        container(30 - left, 34); // segunda linha: Mochila 5, à esquerda porque a lista de itens está à direita
        check(sent.equals(List.of("backpack 5")), "clicar na mochila mandou " + sent);
        clickSearch(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        esc();
        ok("achar em outros baús");
    }

    private void value() {
        ctx.runOnClient(mc -> Market.set(Prices.parse(
                "{\"products\":{\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1000}}}}", "{\"HYPERION\":9e8}")));
        chest("Ender Chest (1/9)", Map.of(9, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 64),
                10, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1)));
        shots("valor");
        check(is(mc -> ChestValue.shown().equals("Vale 900.1M")), "valor: " + ctx.computeOnClient(mc -> ChestValue.shown()));
        esc();
        chest("Pets", Map.of(9, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1)));
        check(is(mc -> ChestValue.shown().isEmpty()), "somou um menu que não é baú");
        esc();
        ok("valor do baú");
    }

    private void cooldowns() {
        world.getServer().runOnServer(s -> {
            ItemStack wand = real(Items.BLAZE_ROD, "Ice Spray Wand", "ICE_SPRAY_WAND", 1);
            wand.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Ability: Ice Spray  RIGHT CLICK"),
                    Component.literal("Cooldown: 5s"))));
            s.getPlayerList().getPlayers().getFirst().getInventory().setItem(0, wand);
        });
        ctx.waitTicks(5);
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().sendSystemMessage(
                Component.literal("100/100❤     -50 Mana (Ice Spray)     50/100✎ Mana"), true));
        ctx.waitTicks(15);
        shots("habilidade");
        double left = ctx.computeOnClient(mc -> ItemCooldowns.left("Ice Spray"));
        check(left > 0 && left < 5, "o tempo ficou em " + left);
        tell("This ability is on cooldown for 42s.");
        check(is(mc -> ItemCooldowns.left("Ice Spray") > 38), "o aviso do servidor não corrigiu o tempo");
        ok("tempo das habilidades");
    }

    private void keys() {
        ctx.runOnClient(mc -> {
            cfg().shortcuts.clear();
            cfg().shortcuts.add(new Shortcut("key.keyboard.g", false, false, false, "/give @s diamond 1"));
            cfg().shortcuts.add(new Shortcut("key.keyboard.3", false, true, false, "/give @s diamond 10"));
        });
        press(G);
        expect(Items.DIAMOND, 0, "fora do Hypixel mandou o comando");
        brand("Hypixel BungeeCord (teste)");
        press(G);
        expect(Items.DIAMOND, 1, "G não mandou um comando");
        ctx.getInput().holdKey(G);
        ctx.waitTicks(5);
        ctx.runOnClient(mc -> { for (int i = 0; i < 10; i++) repeat(mc, G); });
        ctx.waitTicks(10);
        ctx.getInput().releaseKey(G);
        expect(Items.DIAMOND, 2, "segurar a tecla repetiu o comando");
        // Soltar a tecla com um menu já aberto não pode travar o atalho
        ctx.getInput().holdKey(G);
        ctx.waitTicks(3);
        chest("Menu", Map.of());
        ctx.getInput().releaseKey(G);
        ctx.waitTicks(2);
        esc();
        ctx.runOnClient(mc -> cfg().shortcuts.getFirst().command = "give @s diamond 1");
        press(G);
        server("clear @a diamond 2");
        ctx.waitTicks(3);
        expect(Items.DIAMOND, 2, "a tecla travou depois de abrir um menu");
        ctx.getInput().holdShift();
        press(G);
        ctx.getInput().releaseShift();
        expect(Items.DIAMOND, 3, "agachado a tecla não funcionou");
        ctx.getInput().holdControl();
        press(GLFW.GLFW_KEY_3);
        ctx.getInput().releaseControl();
        expect(Items.DIAMOND, 13, "Ctrl+3 não funcionou");
        check(is(mc -> mc.player.getInventory().getSelectedSlot() == 0), "Ctrl+3 trocou o item da mão");
        press(GLFW.GLFW_KEY_3);
        check(is(mc -> mc.player.getInventory().getSelectedSlot() == 2), "3 sozinho deixou de trocar o item");
        press(GLFW.GLFW_KEY_1);
        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(2);
        press(G);
        esc();
        expect(Items.DIAMOND, 13, "mandou comando com o chat aberto");
        ctx.runOnClient(mc -> cfg().keys = false);
        press(G);
        expect(Items.DIAMOND, 13, "desligado mandou comando");
        ctx.runOnClient(mc -> cfg().keys = true);
        ok("teclas");
    }

    private void inventory() {
        ctx.runOnClient(mc -> cfg().inventory.set(0, new InventoryButton("diamond_sword", "/give @s emerald 1")));
        open(InventoryScreen.class);
        shots("inventario");
        container(12, -12);
        expect(Items.EMERALD, 1, "o botão não mandou o comando");
        ctx.runOnClient(mc -> mc.player.containerMenu.setCarried(new ItemStack(Items.DIRT)));
        container(12, -12);
        expect(Items.EMERALD, 1, "mandou comando com item na mão");
        check(is(mc -> mc.player.containerMenu.getCarried().is(Items.DIRT)), "o clique largou o item da mão");
        ctx.runOnClient(mc -> mc.player.containerMenu.setCarried(ItemStack.EMPTY));
        esc();
        String[] own = {"ender_pearl", "bow", "clock", "wheat", "book", "tnt", "cod"};
        ctx.runOnClient(mc -> {
            for (int i = 0; i < own.length; i++) cfg().inventory.add(new InventoryButton(own[i], i == 5 ? "/give @s emerald 1" : "/pets"));
        });
        open(InventoryScreen.class);
        shots("inventario-criados");
        container(190, 9 + 5 * 25 + 11);
        expect(Items.EMERALD, 2, "o botão criado não mandou o comando");
        container(112, 69);
        ctx.waitTicks(3);
        shots("inventario-criados-livro");
        container(112, 69);
        esc();
        ctx.runOnClient(mc -> cfg().inventory.subList(14, cfg().inventory.size()).clear());
        open(InventoryScreen.class);
        container(112, 69); // livro de receitas
        ctx.waitTicks(3);
        shots("inventario-livro");
        check(is(mc -> !box(mc).visible), "a barra ficou espremida ao lado do livro");
        container(112, 69);
        check(is(mc -> box(mc).visible), "a barra não voltou ao fechar o livro");
        esc();
        ctx.runOnClient(mc -> cfg().buttons = cfg().equipment = false);
        open(InventoryScreen.class);
        container(12, -12);
        expect(Items.EMERALD, 2, "botões desligados mandaram comando");
        ctx.takeScreenshot("inventario-desligado");
        esc();
        ctx.runOnClient(mc -> cfg().buttons = cfg().equipment = true);
        ok("botões do inventário");
    }

    private void gear() {
        brand("outro servidor");
        ItemStack fake = named(Items.DIRT, "[Lvl 1] Falso");
        fake.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Click to despawn!"))));
        chest("Pets", Map.of(10, fake));
        esc();
        check(is(mc -> Gear.pet().isEmpty()), "leu o pet fora do Hypixel");
        brand("Hypixel BungeeCord (teste)");
        server("tellraw @a \"Profile ID: 0a1b2c3d-1111-2222-3333-444455556666\"");
        ctx.waitTicks(5);
        Map<Integer, ItemStack> menu = new LinkedHashMap<>();
        for (int i = 0; i < 54; i++) menu.put(i, named(Items.STAINED_GLASS_PANE.black(), " "));
        menu.put(10, named(Items.GOLD_NUGGET, "Molten Necklace"));
        menu.put(19, named(Items.STAINED_GLASS_PANE.gray(), "Empty Cloak Slot"));
        menu.put(28, named(Items.BLAZE_POWDER, "Molten Belt"));
        menu.put(37, named(Items.MAGMA_CREAM, "Molten Bracelet"));
        chest("Stats & Equipment", menu);
        esc();
        check(is(mc -> Gear.equipment(0).is(Items.GOLD_NUGGET) && Gear.equipment(1).isEmpty()
                && Gear.equipment(3).is(Items.MAGMA_CREAM)), "não leu o equipamento");

        ItemStack active = named(Items.BONE, "[Lvl 81] Scatha");
        active.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Click to despawn!"))));
        chest("(1/2) Pets", Map.of(10, active, 11, named(Items.HONEYCOMB, "[Lvl 100] Bee")));
        esc();
        check(is(mc -> Gear.pet().is(Items.BONE)), "não leu o pet");
        open(InventoryScreen.class);
        container(-10, 16);
        ctx.waitTicks(2);
        shots("equipamentos");
        esc();
        server("tellraw @a \"Autopet equipped your [Lvl 100] Bee! VIEW RULE\"");
        ctx.waitTicks(5);
        check(is(mc -> Gear.pet().is(Items.HONEYCOMB)), "o autopet não trocou o pet");
        server("tellraw @a \"Profile ID: ffffffff-1111-2222-3333-444455556666\"");
        ctx.waitTicks(5);
        check(is(mc -> Gear.pet().isEmpty() && Gear.equipment(0).isEmpty()), "misturou dois perfis");
        server("tellraw @a \"Profile ID: 0a1b2c3d-1111-2222-3333-444455556666\"");
        ctx.waitTicks(5);
        check(is(mc -> Gear.pet().is(Items.HONEYCOMB) && Gear.equipment(0).is(Items.GOLD_NUGGET)),
                "não lembrou do equipamento salvo");
        ok("equipamentos e pet");
    }

    private void search() {
        Item[] items = {Items.DIAMOND, Items.EMERALD, Items.ENDER_PEARL, Items.DIAMOND_BLOCK, Items.GOLD_INGOT};
        String[] names = {"Enchanted Diamond", "Enchanted Emerald", "Enchanted Ender Pearl",
                "Enchanted Diamond Block", "Enchanted Gold"};
        Map<Integer, ItemStack> content = new LinkedHashMap<>();
        for (int i = 0; i < 45; i += 2) content.put(i, named(items[i / 2 % 5], names[i / 2 % 5]));
        chest("Ender Chest (1/9)", content);
        clickSearch(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        for (char c : "diamond enq".toCharArray()) { // e fecha baús e q joga itens fora
            ctx.getInput().typeChar(c);
            ctx.getInput().pressKey(GLFW.GLFW_KEY_A + (c == ' ' ? 0 : c - 'a'));
        }
        ctx.getInput().pressKey(GLFW.GLFW_KEY_BACKSPACE);
        ctx.waitTicks(2);
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen), "digitar fechou o baú");
        check(is(mc -> text(mc).equals("diamond en")), "a pesquisa ficou: " + ctx.computeOnClient(this::text));
        check(is(mc -> ItemSearch.found(slot(mc, 0)) && !ItemSearch.found(slot(mc, 2)) && ItemSearch.found(slot(mc, 6))),
                "destacou os itens errados");
        shots("pesquisa");
        esc();
        open(InventoryScreen.class);
        check(is(mc -> text(mc).equals("diamond en")), "a pesquisa sumiu ao trocar de tela");
        clickSearch(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        check(is(mc -> text(mc).isEmpty()), "o botão direito não limpou");
        ctx.getInput().typeChars("dia");
        shots("pesquisa-inventario");
        clickSearch(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        ctx.getInput().pressKey(o -> o.keyInventory);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() == null), "E não fecha mais o inventário");
        ctx.runOnClient(mc -> cfg().search = false);
        open(InventoryScreen.class);
        check(is(mc -> box(mc) == null), "a barra apareceu desligada");
        esc();
        ctx.runOnClient(mc -> cfg().search = true);
        ok("pesquisa");
    }

    // ---- o novo SBE

    /** Uma sala de mentira no lugar em que a grade da dungeon põe uma: centro 7,7 e canto -8,-8. */
    private void dungeon() {
        for (String c : new String[] {"fill -8 69 -8 22 69 22 stone", "fill -8 90 -8 22 90 22 glass",
                "setblock -8 90 -8 blue_terracotta", "setblock 10 70 12 chest[facing=north]", "tp @a 7.5 70 -1.5 0 15"}) server(c);
        int core = RoomPrint.hash(90, y -> y == 90 ? "minecraft:glass" : y == 69 ? "minecraft:stone" : "minecraft:air");
        String route = """
                {"rooms":[{"name":"Sala-Teste","cores":[%d],"secrets":3}],"secrets":{},"routes":{"sala-teste":[[
                {"path":[[15,70,7],[15,70,12],[18,70,17]],"ether":[[12,69,14]],"mine":[[6,70,15],[6,71,15]],"type":"interact","at":[18,70,20]},
                {"path":[[18,70,17],[23,70,8]],"tnt":[[22,70,14]],"pearl":[[20.5,70,10.5,-20,0]],"type":"item","at":[23,70,8]},
                {"type":"bat","at":[10,72,20]}]]}}""".formatted(core);
        ctx.runOnClient(mc -> DungeonRooms.use(DungeonData.load(new StringReader(route))));
        tab("Dungeon: Catacombs", " Time Elapsed: 05m 12s", " Secrets Found: 12", " Crypts: 3", "Team Deaths: 1", " Completed Rooms: 10");
        ctx.waitTicks(40);
        check(is(mc -> "Sala-Teste".equals(DungeonRoute.room())), "sala: " + ctx.computeOnClient(mc -> DungeonRoute.room()));
        check(is(mc -> "1/3".equals(DungeonRoute.progress())), "rota: " + ctx.computeOnClient(mc -> DungeonRoute.progress()));
        // A rota começa pelo que está mais perto do jogador, e não pelo primeiro que foi gravado
        check(is(mc -> new net.minecraft.core.BlockPos(15, 70, 0).equals(DungeonRoute.target())), "a rota devia começar pelo item ao lado: " + ctx.computeOnClient(mc -> "" + DungeonRoute.target()));
        server("fill 10 69 -8 10 74 6 stone");
        server("tp @a 7.5 70 -1.5 -80 15");
        ctx.waitTicks(30);
        int around = pixels("rota-em-volta-da-parede", 0xC9B8FF);
        check(around > 200, "o caminho em volta da parede não apareceu: " + around);
        server("fill 10 70 -8 10 74 6 air");
        ctx.runOnClient(mc -> {
            cfg().routeBest = false; // daqui em diante, a ordem gravada
            DungeonRooms.use(DungeonData.load(new StringReader(route)));
        });
        server("tp @a 7.5 70 -1.5 0 15");
        ctx.waitTicks(40);
        bar("100/100❤   1/3 Secrets   50/100✎");
        ctx.waitTicks(10);
        check(pixels("rota", 0xC9B8FF) > 200, "o caminho da rota não apareceu na tela");
        ctx.runOnClient(mc -> cfg().dungeonPanel = false); // o painel usa o mesmo verde
        int seen = pixels("rota-secret", 0x9BE8BF);
        check(seen > 100, "o secret não apareceu na tela: " + seen);
        server("fill 6 70 9 14 76 9 stone");
        ctx.waitTicks(5);
        int behind = pixels("rota-atras-da-parede", 0x9BE8BF);
        // Na edição do Modrinth a parede tapa a marca: sobra só o nome do lugar. A skin sorteada pode ter o mesmo verde: vale a diferença
        if (Edition.FULL) check(seen - behind < 250, "o secret sumiu atrás da parede: " + seen + " e " + behind);
        else check(seen - behind > 250, "a marca atravessou a parede: " + seen + " e " + behind);
        server("fill 6 70 9 14 76 9 air");
        server("fill -2 70 7 -2 71 7 stone");
        world.getServer().runOnServer(s -> {
            ItemStack breaker = real(Items.DIAMOND_PICKAXE, "Dungeonbreaker", "DUNGEONBREAKER", 1);
            breaker.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Charges: 14/20⸕"))));
            s.getPlayerList().getPlayers().getFirst().getInventory().setItem(4, breaker);
        });
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(4));
        ctx.waitTicks(10);
        seen("rota-dungeonbreaker", 0xFFD58A, 60);
        server("clear @a");
        server("fill -2 70 7 -2 71 7 air");
        ctx.runOnClient(mc -> {
            mc.player.getInventory().setSelectedSlot(0);
            cfg().dungeonPanel = true;
        });
        ctx.waitTicks(10);
        server("tp @a 10.5 70 9.5 0 30");
        ctx.waitTicks(8);
        ctx.getInput().pressKey(o -> o.keyUse);
        ctx.waitTicks(10);
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen), "o clique da rota não abriu o baú");
        esc();
        check(is(mc -> "2/3".equals(DungeonRoute.progress())), "abrir o baú não avançou: " + ctx.computeOnClient(mc -> DungeonRoute.progress()));
        server("tp @a 7.5 70 -4.5 -20 15");
        ctx.waitTicks(8);
        check(pixels("rota-perola", 0x5FD0E6) > 200, "a pérola não apareceu na tela");
        server("tp @a 15.5 70 0.5 0 0");
        ctx.waitTicks(15);
        check(is(mc -> "3/3".equals(DungeonRoute.progress())), "passar no item não avançou: " + ctx.computeOnClient(mc -> DungeonRoute.progress()));
        press(GLFW.GLFW_KEY_RIGHT);
        check(is(mc -> DungeonRoute.finished()), "a tecla não pulou o secret");
        press(GLFW.GLFW_KEY_LEFT);
        check(is(mc -> "3/3".equals(DungeonRoute.progress())), "a tecla não voltou o secret");
        ctx.waitTicks(10);
        row("dungeon", "Sala", "Sala-Teste");
        row("dungeon", "Mortes", "1");
        row("dungeon", "Tempo", "05m 12s");
        command("/salas");
        settle(400);
        var shape = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.RoomScan.load("Sala-Teste"));
        check(shape != null && shape.solid(0, 69, 0) && shape.solid(30, 69, 30) && !shape.solid(5, 70, 5), "a sala não foi guardada");
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("room:Sala-Teste") != null), "a sala atual não abriu");
        shots("sala-visitada");
        esc();
        ok("rota da dungeon");
        ownRoute();
        secretsTaken(core);
    }

    /** O que some do mapa sem clique: item pego, morcego morto, baú aberto por outro. E a alavanca vem antes do baú dela. Na sala, x e z são 8 a mais. */
    private void secretsTaken(int core) {
        String route = """
                {"rooms":[{"name":"Sala-Teste","cores":[%d],"secrets":4}],"routes":{"sala-teste":[[
                {"path":[[15,70,7]],"type":"interact","at":[18,70,20]},{"type":"item","at":[25,70,4]},{"type":"bat","at":[4,72,20]},{"type":"interact","at":[26,70,20]}]]},
                "secrets":{"sala-teste":[["chest",18,70,20,2],["item",25,70,4,4],["bat",12,75,24,8],["lever",4,71,4,16],["chest",26,70,20,16]]}}""".formatted(core);
        server("clear @a");
        server("setblock 18 70 12 chest[facing=north]");
        server("setblock -4 71 -4 lever[face=floor]");
        server("tp @a 17.5 70 9.5 0 30");
        ctx.runOnClient(mc -> {
            cfg().routeBest = cfg().secretRoute = cfg().allSecrets = true;
            DungeonRooms.use(DungeonData.load(new StringReader(route)));
        });
        ctx.waitTicks(30);
        check(is(mc -> "1/4".equals(DungeonRoute.progress())), "a alavanca contou como secret: " + ctx.computeOnClient(mc -> DungeonRoute.progress() + " faltam " + DungeonRoute.left() + ", agora " + DungeonRoute.target() + ", jogador " + mc.player.position()));
        server("setblock -4 71 -4 lever[face=floor,powered=true]"); // um companheiro puxou
        ctx.waitTicks(12);
        check(is(mc -> !DungeonRoute.left().contains("lever")), "a alavanca puxada continua marcada: " + ctx.computeOnClient(mc -> DungeonRoute.left()));
        // Alguém pega o item a 3 blocos do lugar marcado
        server("summon item 15.5 70 -4.5 {Item:{id:\"minecraft:diamond\"},PickupDelay:0s,Tags:[\"solto\"]}");
        ctx.waitTicks(5);
        server("tp @a 15.5 70 -4.5 0 30");
        ctx.waitTicks(12);
        check(is(mc -> !DungeonRoute.left().contains("item")), "o item pego continua marcado: " + ctx.computeOnClient(mc -> DungeonRoute.left()));
        // O morcego morre longe dos dois lugares marcados
        server("summon bat 7.5 72 3.5 {NoAI:1b,Silent:1b,Health:100f,attributes:[{id:\"minecraft:max_health\",base:100}],Tags:[\"segredo\"]}");
        ctx.waitTicks(12);
        server("kill @e[tag=segredo]");
        ctx.waitTicks(30);
        check(is(mc -> !DungeonRoute.left().contains("bat")), "o morcego morto continua marcado: " + ctx.computeOnClient(mc -> DungeonRoute.left()));
        // Um companheiro abre o primeiro baú: a tampa sobe
        ctx.runOnClient(mc -> mc.level.blockEvent(new net.minecraft.core.BlockPos(10, 70, 12), net.minecraft.world.level.block.Blocks.CHEST, 1, 1));
        ctx.waitTicks(12);
        String left = ctx.computeOnClient(mc -> DungeonRoute.left());
        check(left.equals("chest"), "só o último baú devia faltar: " + left);
        // Saindo da sala, nem a rota nem o fantasma continuam
        check(is(mc -> DungeonRoute.target() != null), "a rota sumiu com um baú por pegar");
        server("tp @a 40.5 120 7.5 90 30");
        ctx.waitTicks(4);
        check(is(mc -> DungeonRoute.target() == null && DungeonRoute.room() == null), "a rota continua fora da sala");
        shots("fora-da-sala");
        server("tp @a 17.5 70 9.5 0 30");
        server("setblock 18 70 12 air");
        server("setblock -4 71 -4 air");
        ctx.waitTicks(10);
        ok("secrets pegos");
    }

    /** O jogador faz a sala do jeito dele e a rota gravada passa a valer. Dentro da sala, x e z são 8 a mais que no mundo. */
    private void ownRoute() {
        ctx.getInput().resizeWindow(1920, 1080);
        String clipboard = ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard());
        try {
            bar("100/100❤   0/3 Secrets   50/100✎");
            server("setblock 6 71 2 slime_block");
            server("tp @a 6.5 70 -0.5 0 10");
            ctx.waitTicks(10);
            command("/rota gravar");
            check(lastChat().contains("Gravando"), "a gravação não começou: " + lastChat());
            ctx.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            ctx.waitTicks(3);
            ctx.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            server("setblock 6 71 2 air");
            ctx.waitTicks(25);
            server("setblock 6 71 1 slime_block");
            ctx.waitTicks(5);
            ctx.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            ctx.waitTicks(3);
            ctx.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            server("setblock 6 71 1 air"); // sem isto, o mesmo bloco de novo não é uma mudança
            server("setblock 6 71 1 slime_block"); // o servidor devolve: não pode ir para a rota
            ctx.waitTicks(25);
            for (double[] p : new double[][] {{6.5, 2.5}, {8.5, 4.5}, {10.5, 6.5}, {10.5, 9.5}}) {
                server("tp @a " + p[0] + " 70 " + p[1] + " 0 30");
                ctx.waitTicks(6);
            }
            ctx.getInput().pressKey(o -> o.keyUse);
            ctx.waitTicks(10);
            esc();
            bar("100/100❤   1/3 Secrets   50/100✎");
            check(is(mc -> com.exemplo.paivapack.world.RouteRecorder.recorded() == 1), "o baú contou " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.RouteRecorder.recorded()) + " vezes");
            row("dungeon", "Gravando rota", "1 secret");
            ctx.runOnClient(mc -> {
                ItemStack shovel = real(Items.DIAMOND_SHOVEL, "Aspect of the Void", "ASPECT_OF_THE_VOID", 1);
                net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA, shovel, tag -> tag.putInt("ethermerge", 1));
                mc.player.getInventory().setItem(0, shovel);
                mc.player.getInventory().setSelectedSlot(0);
            });
            ctx.getInput().holdKey(o -> o.keyShift);
            ctx.waitTicks(6);
            server("tp @a 0.5 70 0.5 -30 20");
            ctx.waitTicks(6);
            ctx.getInput().releaseKey(o -> o.keyShift);
            settle(2600); // depois disto, o número que sobe já não é o do baú
            bar("100/100❤   2/3 Secrets   50/100✎");
            check(is(mc -> com.exemplo.paivapack.world.RouteRecorder.recorded() == 2), "o item não foi gravado");
            seen("rota-gravando", 0xC9B8FF, 200);
            command("/rota salvar");
            check(lastChat().contains("Rota salva") && lastChat().contains("2 passos"), "a rota não foi salva: " + lastChat());
            ctx.runOnClient(mc -> {
                var own = com.exemplo.paivapack.world.RouteRecorder.of("Sala-Teste");
                var chest = own.getFirst();
                check(chest.type().equals("interact") && java.util.Arrays.equals(chest.at(), new int[] {18, 70, 20}), "o baú foi gravado em " + java.util.Arrays.toString(chest.at()));
                check(chest.mine() != null && chest.mine().length == 1 && java.util.Arrays.equals(chest.mine()[0], new int[] {14, 71, 10}), "o bloco quebrado: " + java.util.Arrays.deepToString(chest.mine()));
                var item = own.getLast();
                check(item.type().equals("item") && item.ether() != null && java.util.Arrays.equals(item.ether()[0], new int[] {8, 69, 8}), "o Etherwarp: " + item.type() + " " + java.util.Arrays.deepToString(item.ether()));
            });
            server("tp @a 6.5 70 -1.5 0 15");
            ctx.waitTicks(20);
            // O jogador salvou a rota em cima do item, que já conta como pego: falta o baú
            check(is(mc -> "2/2".equals(DungeonRoute.progress()) && new net.minecraft.core.BlockPos(10, 70, 12).equals(DungeonRoute.target())), "a rota gravada não vale: " + ctx.computeOnClient(mc -> DungeonRoute.progress() + " " + DungeonRoute.target()));
            server("setblock 6 71 1 air"); // sobrou da gravação e fica na frente do outro
            server("setblock 6 71 2 slime_block");
            seen("rota-propria", 0xC9B8FF, 200);
            seen("rota-propria-bloco", 0xFFD58A, 60);
            command("/salas");
            settle(500);
            shots("sala-rota-propria");
            ctx.getInput().resizeWindow(1920, 1080);
            ctx.waitTicks(3);
            esc();
            command("/rota copiar");
            command("/rota apagar");
            check(is(mc -> com.exemplo.paivapack.world.RouteRecorder.of("Sala-Teste") == null), "a rota não foi apagada");
            command("/rota colar");
            check(lastChat().contains("Rota recebida"), "a rota do amigo não entrou: " + lastChat());
            check(is(mc -> com.exemplo.paivapack.world.RouteRecorder.of("Sala-Teste").size() == 2), "a rota colada mudou");
            ctx.runOnClient(mc -> mc.keyboardHandler.setClipboard("oi"));
            command("/rota colar");
            check(lastChat().contains("não é um código"), "aceitou um código ruim: " + lastChat());
            command("/rota apagar");
        } finally {
            ctx.runOnClient(mc -> mc.keyboardHandler.setClipboard(clipboard)); // o texto copiado é da pessoa que usa o computador
            server("setblock 6 71 2 air");
            server("setblock 6 71 1 air");
            ctx.runOnClient(mc -> mc.player.getInventory().setItem(0, ItemStack.EMPTY));
        }
        ok("rota gravada pelo jogador");
        ghost();
    }

    /** Uma passagem inteira pela sala, sempre do mesmo ponto. */
    private void pass(int wait) {
        int core = RoomPrint.hash(90, y -> y == 90 ? "minecraft:glass" : y == 69 ? "minecraft:stone" : "minecraft:air");
        String data = "{\"rooms\":[{\"name\":\"Sala-Fantasma\",\"cores\":[" + core + "],\"secrets\":3}],\"secrets\":{\"sala-fantasma\":[[\"chest\",18,70,20]]},\"routes\":{}}";
        server("tp @a 7.5 70 -1.5 0 15");
        ctx.runOnClient(mc -> DungeonRooms.use(DungeonData.load(new StringReader(data))));
        ctx.waitTicks(wait);
        bar("100/100❤   0/3 Secrets   50/100✎");
    }

    /** Na segunda vez na mesma sala, a primeira passagem corre junto. */
    private void ghost() {
        server("setblock 6 71 1 air");
        pass(150); // a sala do teste anterior ainda conta por cinco segundos
        for (int i = 1; i <= 3; i++) {
            for (int step = 0; step < 8; step++) {
                server("tp @a 7.5 70 " + (-1.5 + (i - 1) * 2.4 + step * 0.3) + " 0 15");
                ctx.waitTicks(3);
            }
            bar("100/100❤   " + i + "/3 Secrets   50/100✎");
        }
        ctx.waitTicks(3);
        check(is(mc -> com.exemplo.paivapack.hud.Alerts.last().startsWith("Sala em ")), "a primeira passagem não acabou: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.Alerts.last()));
        command("/fantasma");
        check(lastChat().contains("na sua melhor passagem"), "o fantasma não foi guardado: " + lastChat());
        command("/salas");
        settle(1500);
        shots("sala-passagem");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ctx.runOnClient(mc -> cfg().secretRoute = false);
        pass(30);
        bar("100/100❤   1/3 Secrets   50/100✎");
        ctx.waitTicks(8);
        check(rows("dungeon").contains("na frente"), "o painel não comparou: " + rows("dungeon"));
        server("tp @a 9.5 70 -5.5 0 15");
        ctx.waitTicks(4);
        ctx.runOnClient(mc -> cfg().dungeonPanel = false);
        // Na primeira passagem o jogador ficou parado um tempo, que muda com a cena de antes
        int seen = 0;
        for (int i = 0; i < 12 && seen <= 20; i++) {
            ctx.waitTicks(12);
            seen = pixels("fantasma", 0xC9B8FF);
        }
        ctx.runOnClient(mc -> cfg().dungeonPanel = true);
        int most = seen;
        check(most > 20, "o fantasma não apareceu na tela: " + most);
        bar("100/100❤   3/3 Secrets   50/100✎");
        ctx.waitTicks(3);
        check(is(mc -> com.exemplo.paivapack.hud.Alerts.last().endsWith("na frente")), "a segunda passagem: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.Alerts.last()));
        pass(30);
        bar("100/100❤   1/3 Secrets   50/100✎");
        command("/fantasma apagar");
        check(lastChat().contains("apagado"), "o fantasma não foi apagado: " + lastChat());
        ctx.runOnClient(mc -> cfg().secretRoute = cfg().routeBest = true);
        ok("fantasma da sala");
    }

    /** A mesma sala de mentira, com o nome de um enigma. Dentro dela, x e z são 8 a mais que no mundo. */
    private void puzzle(String name, String... setup) {
        int core = RoomPrint.hash(90, y -> y == 90 ? "minecraft:glass" : y == 69 ? "minecraft:stone" : "minecraft:air");
        server("fill -8 60 -8 22 89 22 air");
        server("fill -8 69 -8 22 69 22 smooth_stone");
        server("fill 7 60 7 7 89 7 air");
        server("setblock 7 69 7 stone");
        server("kill @e[type=!player]");
        for (String c : setup) server(c);
        tab();
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> DungeonRooms.use(DungeonData.load(new StringReader(
                "{\"rooms\":[{\"name\":\"%s\",\"cores\":[%d],\"secrets\":0}],\"secrets\":{},\"routes\":{}}".formatted(name, core)))));
        tab("Dungeon: Catacombs");
        for (int i = 0; i < 20 && !is(mc -> name.equals(DungeonRoute.room())); i++) ctx.waitTicks(5);
        check(is(mc -> name.equals(DungeonRoute.room())), name + " foi lida como " + ctx.computeOnClient(mc -> DungeonRoute.room()));
    }

    /** Os painéis usam o mesmo verde das marcas do mundo. */
    private void noPanels() {
        ctx.runOnClient(mc -> cfg().dungeonPanel = cfg().dungeonScore = cfg().dungeonTimes = cfg().bossHelp = false);
    }

    private void blazes(String order, String why) {
        String now = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Puzzles.answer());
        if (!now.equals(order)) failed.add("blazes, " + why + ": " + now);
    }

    private boolean shotStops() {
        return is(mc -> net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback.EVENT.invoker().onClientPlayerPreAttack(mc, mc.player, 1));
    }

    private void green(String name, int least) { seen(name, 0x9BE8BF, least); }

    private void seen(String name, int color, int least) {
        ctx.waitTicks(20);
        int seen = pixels(name, color);
        if (seen <= least) failed.add(name + " não apareceu na tela: " + seen);
    }

    private void roof() {
        for (String c : new String[] {"gamemode spectator @a", "fill -8 90 -8 22 90 22 glass", "setblock -8 90 -8 blue_terracotta", "fill -8 69 -8 22 69 22 stone",
                "tp @a 7.5 74 -4.5 0 35"}) server(c);
        ctx.waitTicks(10);
    }

    /** O tabuleiro são mapas em molduras: o X do jogo em cima, o O no meio, e falta fechar a linha de cima. */
    private void ticTacToe() {
        puzzle("Tic-Tac-Toe-1", "fill -1 70 7 -1 72 9 stone", "tp @a 7.5 71 8.5 90 0");
        ctx.runOnClient(mc -> cfg().wrongPuzzle = true);
        board(0, 'X');
        board(1, 'X');
        board(4, 'O');
        server("setblock 0 72 7 stone_button[face=wall,facing=east]");
        server("setblock 0 70 9 stone_button[face=wall,facing=east]");
        green("enigma-velha", 30);
        check(!stops(0, 72, 7) && stops(0, 70, 9), "a jogada certa era a que fecha a linha de cima");
        // Uma casa cujo desenho ainda não chegou: melhor calar do que errar
        server("summon item_frame 0 70 8 {Facing:5b,Item:{id:\"minecraft:filled_map\",count:1,components:{\"minecraft:map_id\":9999}}}");
        ctx.waitTicks(20);
        check(!stops(0, 70, 9), "respondeu com o tabuleiro pela metade");
    }

    private void board(int at, char who) {
        server("summon item_frame 0 " + (72 - at / 3) + " " + (9 - at % 3) + " {Facing:5b,Tags:[\"casa" + at + "\"]}");
        world.getServer().runOnServer(s -> {
            var level = s.overworld();
            var id = level.getFreeMapId();
            var data = net.minecraft.world.level.saveddata.maps.MapItemSavedData.createFresh(0, 0, (byte) 0, false, false, level.dimension());
            data.setColor(64, 64, (byte) (who == 'X' ? 114 : 33));
            level.setMapData(id, data);
            ItemStack map = new ItemStack(Items.FILLED_MAP);
            map.set(DataComponents.MAP_ID, id);
            for (var e : level.getAllEntities()) if (e instanceof net.minecraft.world.entity.decoration.ItemFrame f && f.entityTags().contains("casa" + at)) f.setItem(map);
        });
    }

    private void puzzles() {
        noPanels();
        roof();
        puzzle("Ice-Path", "setblock 6 70 1 stone", "setblock 8 70 -1 stone", "tp @a 7.5 76 -5.5 0 40");
        ctx.waitTicks(30);
        green("enigma-gelo", 100);

        puzzle("Three-Chests");
        server("setblock 6 69 16 chest");
        server("summon armor_stand 5.5 69 16.5 {CustomName:'Baxter',CustomNameVisible:1b,NoGravity:1b}");
        ctx.waitTicks(10);
        tell("[NPC] Baxter: My chest has the reward and I'm telling the truth!");
        green("enigma-tres-baus", 60);
        check(!stops(6, 69, 16) && !stops(8, 69, 17), "desligada, a trava não segura nada");
        ctx.runOnClient(mc -> cfg().wrongPuzzle = true);
        check(!stops(6, 69, 16), "a trava segurou o baú certo");
        check(stops(8, 69, 17) && stops(10, 69, 16), "a trava deixou passar um baú errado");

        // A fala chega antes de a sala ser reconhecida e de o nome de quem falou aparecer
        puzzle("Sala-Teste");
        tell("[NPC] Hope: The reward is not in my chest!");
        ctx.runOnClient(mc -> cfg().wrongPuzzle = false);
        puzzle("Three-Chests", "setblock 8 69 17 chest");
        server("summon armor_stand 7.5 69 17.5 {CustomName:'Hope',CustomNameVisible:1b,NoGravity:1b}");
        green("enigma-tres-baus-antes", 60);
        ctx.runOnClient(mc -> cfg().wrongPuzzle = true);
        check(!stops(8, 69, 17) && stops(6, 69, 16), "a fala de antes não valeu nos três baús");

        ticTacToe();

        // Uma sala sem rota gravada, com um baú atrás de uma parede de superboom
        puzzle("Sala-Sem-Rota");
        int core = RoomPrint.hash(90, y -> y == 90 ? "minecraft:glass" : y == 69 ? "minecraft:stone" : "minecraft:air");
        ctx.runOnClient(mc -> DungeonRooms.use(DungeonData.load(new StringReader(("{\"rooms\":[{\"name\":\"Sem-Rota-1\",\"cores\":[%d],\"secrets\":1}],"
                + "\"secrets\":{\"sem-rota-1\":[[\"superboom\",15,70,20,2],[\"chest\",15,70,24,2]]},\"routes\":{}}").formatted(core)))));
        for (int i = 0; i < 20 && !is(mc -> "Sem-Rota-1".equals(DungeonRoute.room())); i++) ctx.waitTicks(5);
        ctx.waitTicks(20);
        check(is(mc -> DungeonRoute.progress() != null), "a sala sem rota gravada ficou sem rota");
        server("fill -8 69 12 22 74 12 stone"); // a parede, com o baú do outro lado
        server("tp @a 7.5 78 -4.5 0 35");
        ctx.waitTicks(30);
        int line = pixels("rota-completada", 0xC9B8FF);
        int boom = pixels("rota-completada-superboom", 0xFF8A8A);
        ctx.runOnClient(mc -> cfg().secretRoute = false);
        ctx.waitTicks(10);
        int none = pixels("rota-completada-desligada", 0xC9B8FF);
        ctx.runOnClient(mc -> cfg().secretRoute = true);
        if (line < none + 200) failed.add("a rota completada não aparece: " + line + ", desligada " + none);
        if (boom < 60) failed.add("a parede do superboom não aparece: " + boom);
        // Aberta com a Dungeonbreaker, por um bloco ao lado: some, e não volta quando o bloco volta
        check(is(mc -> DungeonRoute.booms() == 1), "a parede devia estar marcada");
        server("setblock 8 70 12 air");
        ctx.waitTicks(15);
        check(is(mc -> DungeonRoute.booms() == 0), "a parede aberta continua marcada");
        int gone = pixels("superboom-aberto", 0xFF8A8A);
        if (gone > 20) failed.add("o aviso do superboom ficou na tela: " + gone);
        server("setblock 8 70 12 stone");
        ctx.waitTicks(15);
        check(is(mc -> DungeonRoute.booms() == 0), "o bloco voltou e o aviso voltou junto");
        // Com a parede inteira, mas o secret pego por outro lado
        puzzle("Sala-Teste");
        for (String c : new String[] {"fill -8 69 12 22 74 12 stone", "setblock 7 70 16 chest"}) server(c);
        ctx.runOnClient(mc -> DungeonRooms.use(DungeonData.load(new StringReader(("{\"rooms\":[{\"name\":\"Sem-Rota-2\",\"cores\":[%d],\"secrets\":2}],"
                + "\"secrets\":{\"sem-rota-2\":[[\"superboom\",15,70,20,2],[\"chest\",15,70,24,2],[\"chest\",2,70,2,4]]},\"routes\":{}}").formatted(core)))));
        for (int i = 0; i < 20 && !is(mc -> "Sem-Rota-2".equals(DungeonRoute.room())); i++) ctx.waitTicks(5);
        ctx.waitTicks(20);
        check(is(mc -> DungeonRoute.booms() == 1), "a segunda parede devia estar marcada");
        server("setblock 7 70 16 air");
        ctx.waitTicks(20);
        check(is(mc -> DungeonRoute.booms() == 0 && !DungeonRoute.left().isEmpty()), "peguei o secret dela e o aviso ficou: " + ctx.computeOnClient(mc -> DungeonRoute.left()));

        // A pergunta chega antes de a sala ser reconhecida
        puzzle("Sala-Teste");
        tell("                 What is the status of Livid?");
        tell("     ⓐ Professor");
        tell("     ⓑ Master Necromancer");
        tell("     ⓒ Stalker");
        ctx.waitTicks(5);
        check(lastChat().contains("Quiz: B, Master Necromancer"), "a resposta do Quiz não foi para o chat: " + lastChat());
        puzzle("Trivia-Room");
        green("enigma-perguntas", 60);
        check(beat().contains("B") && beat().contains("Master Necromancer"), "a resposta do Quiz não está grande na tela: " + beat());
        ctx.runOnClient(mc -> cfg().draftButton = true);
        tell("[STATUE] Oruo the Omniscient: " + ctx.computeOnClient(mc -> mc.getUser().getName()) + " answered Question #1 correctly!");
        ctx.waitTicks(5);
        check(!lastChat().contains("errou"), "acertou e o mod disse que errou: " + lastChat());
        check(beat().isEmpty(), "a resposta antiga ficou na tela: " + beat());
        tell("                 How many total Fairy Souls are there?");
        tell("     ⓐ 1 Fairy Souls");
        tell("     ⓑ 2 Fairy Souls");
        tell("     ⓒ 3 Fairy Souls");
        ctx.waitTicks(5);
        check(lastChat().contains("não conheço"), "o Quiz não avisou que não sabe: " + lastChat());
        tell("PUZZLE SOLVED! Ana wasn't fooled by Baxter! Good job!");
        ctx.waitTicks(5);
        check(is(mc -> Puzzles.solving()), "alguém resolveu o de outra sala e este sumiu");
        tab("Dungeon: Catacombs", "Puzzles: (2)", " Three Weirdos: [✔] (Ana)", " Quiz: [✔] (Ana)");
        ctx.waitTicks(25);
        check(is(mc -> !Puzzles.solving()), "o enigma resolvido continua na tela");

        puzzle("Boxes-Room");
        // Uma fileira inteira de caixas na linha 3
        for (int c = 0; c < 7; c++) server("setblock " + (16 - 3 * c) + " 65 7 birch_planks");
        server("fill -8 69 -8 22 69 22 air");
        server("fill -8 64 -8 22 64 22 smooth_stone");
        server("tp @a 7.5 74 -4.5 0 45");
        green("enigma-caixas", 60);

        // Um dos oito desenhos de verdade: o botão certo é o de dentro da sala em 23, 18
        puzzle("Boxes-Room");
        server("fill -8 69 -8 22 69 22 air");
        server("fill -8 64 -8 22 64 22 smooth_stone");
        String layout = "000000010101110101010011010000010100000000";
        for (int i = 0; i < layout.length(); i++) if (layout.charAt(i) == '1') server("setblock " + (16 - i % 7 * 3) + " 66 " + (16 - i / 7 * 3) + " birch_planks");
        server("setblock 15 65 10 stone_button[face=floor]");
        server("tp @a 7.5 74 -4.5 0 45");
        green("enigma-caixas-conhecido", 60);
        server("setblock 15 65 10 air");
        ctx.waitTicks(15);
        int after = pixels("enigma-caixas-clicado", 0x9BE8BF);
        if (after > 20) failed.add("a caixa já andou e o botão continua marcado: " + after);

        puzzle("Ice-Silverfish-Room", "fill -8 66 -8 22 66 22 packed_ice", "setblock 7 66 7 air", "setblock 6 67 2 packed_ice", "summon silverfish 7.5 67 2.5 {NoAI:1b}");
        server("fill -8 69 -8 22 69 22 air");
        server("tp @a 7.5 76 -4.5 0 45");
        green("enigma-silverfish", 60);
        // Desliza para o lado e para em outro lugar: a rota acompanha; e uma parede que chega depois muda o caminho
        server("tp @e[type=silverfish] 10.5 67 2.5");
        green("enigma-silverfish-parou", 60);
        server("fill -1 67 16 15 67 16 packed_ice");
        ctx.waitTicks(20);
        int left = pixels("enigma-silverfish-sem-saida", 0x9BE8BF);
        if (left > 20) failed.add("o tabuleiro mudou e a rota antiga ficou: " + left);

        puzzle("Blaze-Room-1-Low");
        int[] life = {900, 300, 600};
        for (int i = 0; i < 3; i++) {
            server("summon blaze " + (3 + 4 * i) + ".5 71 8.5 {NoAI:1b,Silent:1b}");
            server("summon armor_stand " + (3 + 4 * i) + ".5 71.2 8.5 {CustomName:'[Lv15] Blaze " + life[i] + "/" + life[i] + "❤',CustomNameVisible:1b,NoGravity:1b,Invisible:1b,Marker:1b}");
        }
        server("tp @a 7.5 71 -2.5 0 0");
        green("enigma-blaze", 60);
        blazes("[300, 600, 900]", "na torre, primeiro o de menos vida");
        // Com a trava ligada, o tiro no errado não sai: o de 900 está em x 3,5 e o de 300 em 7,5
        server("tp @a 7.5 71 -2.5 0 0");
        ctx.waitTicks(10);
        check(!shotStops(), "a trava segurou o tiro no blaze certo");
        server("tp @a 3.5 71 -2.5 0 0");
        ctx.waitTicks(10);
        check(shotStops(), "o tiro no blaze errado passou");
        ctx.runOnClient(mc -> cfg().wrongPuzzle = false);
        check(!shotStops(), "desligada, a trava não segura tiro");
        ctx.runOnClient(mc -> cfg().wrongPuzzle = true);
        // Os do poço ficam muito abaixo das outras salas
        puzzle("Blaze-Room-1-High");
        server("fill -8 20 -8 22 68 22 air");
        for (int i = 0; i < 3; i++) {
            server("summon blaze " + (3 + 4 * i) + ".5 " + (25 + 15 * i) + " 8.5 {NoAI:1b,Silent:1b}");
            server("summon armor_stand " + (3 + 4 * i) + ".5 " + (25 + 15 * i) + ".2 8.5 {CustomName:'[Lv15] Blaze " + life[i] + "/" + life[i] + "❤',CustomNameVisible:1b,NoGravity:1b,Invisible:1b,Marker:1b}");
        }
        server("fill 0 69 5 15 69 12 air");
        server("tp @a 7.5 72 3.5 0 70");
        green("enigma-blaze-escondido", 10); // tapado pelo chão: só a palavra em cima do nome dele
        server("tp @a 7.5 73 8.5 0 90");
        green("enigma-blaze-poco", 60);
        blazes("[900, 600, 300]", "no poço, primeiro o de mais vida");
        server("kill @e[type=blaze,x=3.5,y=25,z=8.5,distance=..2]");
        ctx.waitTicks(10);
        blazes("[600, 300]", "o morto não segura a vez");

        puzzle("Creeper-Room", "setblock 7 74 9 sea_lantern", "setblock 2 71 9 sea_lantern", "setblock 12 80 9 sea_lantern",
                "summon creeper 7.5 75 9.5 {NoAI:1b}", "tp @a 7.5 74 -5.5 0 0");
        green("enigma-creeper", 60);
        // Os pares de verdade: a lanterna de baixo do creeper é de um deles
        String[] lamps = {"7 84 5", "7 78 -5", "7 76 19", "14 80 14", "-4 72 0", "17 78 13", "-4 75 1"};
        List<String> room = new ArrayList<>();
        for (String l : lamps) room.add("setblock " + l + " sea_lantern");
        room.add("summon creeper 7.5 75 7.5 {NoAI:1b}");
        room.add("tp @a 7.5 74 -7.5 0 0");
        puzzle("Creeper-Room", room.toArray(String[]::new));
        server("setblock 7 74 7 sea_lantern"); // fica na coluna que diz qual é a sala
        ctx.waitTicks(10);
        green("enigma-creeper-pares", 60);

        puzzle("Teleport-Pad-Room");
        server("tp @a 7.5 70 4.5 0 40");
        ctx.waitTicks(5);
        // Dentro da sala a placa certa é a 26, 22. Chega ao lado da 4, 6 e depois da 20, 6, sempre virado para ela
        server(String.format(java.util.Locale.ROOT, "tp @a -2.5 70 -0.5 %.3f 40", Math.toDegrees(Math.atan2(15, 21)) - 90));
        ctx.waitTicks(5);
        server("tp @a -2.5 70 -0.5 135 50"); // só vira a cabeça, para a placa usada atrás dele
        seen("enigma-teleporte-1", 0xFF8A8A, 40);
        // Anda até a outra placa da cela: passos curtos não são teleporte
        for (String at : new String[] {"-2.8 70 1.2", "-3.2 70 2.8", "-3.5 70 4.5"}) {
            server("tp @a " + at + " 0 40");
            ctx.waitTicks(4);
        }
        server(String.format(java.util.Locale.ROOT, "tp @a 13.5 70 -0.5 %.3f 25", Math.toDegrees(Math.atan2(15, 5)) - 90));
        green("enigma-teleporte-2", 60);

        // O quadro da água, variante 1, com três portas fechadas
        puzzle("Water Puzzle", "setblock 8 77 18 gold_block", "setblock 6 77 19 terracotta", "setblock 7 76 18 coal_block", "setblock 8 74 19 quartz_block",
                "setblock 7 73 19 diamond_block", "setblock 6 68 19 emerald_block", "setblock 7 57 11 purple_wool",
                "setblock 7 57 10 orange_wool", "setblock 7 57 9 blue_wool", "tp @a 7.5 62 -3.5 0 0");
        server("fill -8 69 -8 22 69 22 air");
        green("enigma-agua", 20);
        shots("agua-antes");
        if (!beat().contains("puxe")) failed.add("a água não diz a primeira alavanca: " + beat());
        // As cinco alavancas do começo, puxadas por qualquer pessoa: o bloco de cada uma sai do lugar. Depois falta só a água
        for (String at : new String[] {"8 77 18", "6 77 19", "8 74 19", "7 73 19"}) server("setblock " + at + " air");
        green("enigma-agua-so-falta-abrir", 20);
        if (!beat().startsWith("Água")) failed.add("faltava só abrir a água: " + beat());
        server("setblock 7 74 18 water");
        ctx.waitTicks(12);
        if (!beat().matches("(?s).*\\d\\.\\d.*")) failed.add("sem contagem depois da água: " + beat());
        shots("agua-correndo");
        // A água acabou sem abrir as portas: o plano recomeça sozinho
        server("setblock 7 74 18 air");
        for (String b : new String[] {"8 77 18 gold_block", "6 77 19 terracotta", "8 74 19 quartz_block", "7 73 19 diamond_block"}) server("setblock " + b);
        for (int i = 0; i < 40 && !beat().contains("puxe"); i++) ctx.waitTicks(10); // a água do teste demora a secar
        if (!beat().contains("puxe")) failed.add("a água não recomeçou: " + beat());
        ok("enigmas da dungeon");
        server("gamemode survival @a");
    }

    /** Uma corrida do andar 7, com pontuação, tempos, máscara e mapa. */
    private void run() {
        roof();
        puzzle("Sala-Teste");
        server("tp @a 7.5 70 -1.5 0 15");
        board("The Catacombs (F7)", "Cleared: 50% (150)");
        tab("Dungeon: Catacombs", "Team Deaths: 0", " Secrets Found: 100.0%", " Crypts: 5", " Completed Rooms: 18", "Puzzles: (0)");
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        ctx.waitTicks(25);
        check(is(mc -> Dungeon.run().started()), "a corrida não começou");
        check(is(mc -> Dungeon.run().floor().equals("F7")), "andar: " + ctx.computeOnClient(mc -> Dungeon.run().floor()));
        row("pontos", "Criptas", "5/5");
        tell("Your Bonzo's Mask saved your life!");
        ctx.waitTicks(10);
        check(is(mc -> Hud.rows("mascaras").stream().anyMatch(r -> r.label().equals("Bonzo's Mask"))), "painel das máscaras: " + rows("mascaras"));
        world.getServer().runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            ItemStack map = net.minecraft.world.item.MapItem.create(player.level(), 7, 7, (byte) 0, true, false);
            var data = net.minecraft.world.item.MapItem.getSavedData(map, player.level());
            for (int x = 20; x < 100; x++) for (int y = 30; y < 90; y++) if ((x / 20 + y / 20) % 2 == 0) data.setColor(x, y, (byte) (x < 60 ? 74 : 34));
            player.getInventory().setItem(8, map);
        });
        ctx.waitTicks(30);
        shots("corrida");
        check(!rows("mapa").equals("[]"), "o mapa não apareceu");
        ok("corrida da dungeon");
    }

    private void floorSeven() {
        for (String line : new String[] {"[BOSS] The Watcher: Congratulations, you made it through the Entrance.", "[BOSS] The Watcher: You have proven yourself. You may pass.",
                "[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!"}) tell(line);
        ctx.waitTicks(10);
        noPanels();
        check(is(mc -> Dungeon.run().inBoss()), "não entrou no boss: " + ctx.computeOnClient(mc -> Dungeon.run().phase()));
        for (String c : new String[] {"gamemode spectator @a", "tp @a 107.5 121 93.5 -90 0"}) server(c);
        ctx.waitTicks(30);
        server("fill 111 120 92 111 123 95 obsidian");
        server("setblock 110 121 91 stone_button[face=wall,facing=west]");
        for (String at : new String[] {"111 121 93", "111 122 94"}) {
            server("setblock " + at + " sea_lantern");
            ctx.waitTicks(6);
            server("setblock " + at + " obsidian");
            ctx.waitTicks(6);
        }
        server("fill 110 120 92 110 123 95 stone_button[face=wall,facing=west]");
        green("simon", 60);
        for (String c : new String[] {"tp @a 1.5 122 77.5 90 0", "fill -3 118 73 -3 126 81 stone"}) server(c);
        ctx.waitTicks(30);
        String[] grid = {"aaae", "a", "s"};
        String[] items = {"minecraft:arrow", "minecraft:lime_wool", "minecraft:red_wool"};
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < grid[r].length(); c++) {
                String item = items["ase".indexOf(grid[r].charAt(c))];
                server("summon item_frame -2 " + (124 - r) + " " + (79 - c) + " {Facing:5b,Item:{id:\"" + item + "\",count:1},ItemRotation:0b}");
            }
        }
        green("setas", 20);
        tell("[BOSS] Storm: I should have known that I stood no chance.");
        server("tp @a 100.5 116 60.5 0 0");
        ctx.waitTicks(30);
        shots("terminais-lugares");
        ok("aparelhos do andar 7");
        ctx.runOnClient(mc -> cfg().dungeonPanel = cfg().dungeonScore = cfg().dungeonTimes = cfg().bossHelp = true);
        server("tp @a 7.5 70 -1.5 0 15");
        server("gamemode survival @a");
        ctx.waitTicks(20);
    }

    /** Deixa o mouse em cima de um espaço do menu aberto. */
    private void hover(int index) {
        double[] at = ctx.computeOnClient(mc -> {
            var slot = mc.player.containerMenu.getSlot(index);
            double gui = mc.getWindow().getGuiScale();
            return new double[] {(field(mc, "leftPos") + slot.x + 8) * gui, (field(mc, "topPos") + slot.y + 8) * gui};
        });
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.waitTicks(3);
    }

    /** Uma foto de cada tamanho, com o mouse no mesmo espaço. */
    private void hovered(String name, int index) {
        for (int[] size : new int[][] {{1920, 1080}, {854, 480}}) {
            ctx.getInput().resizeWindow(size[0], size[1]);
            ctx.waitTicks(3);
            hover(index);
            ctx.takeScreenshot(name + "-" + size[1]);
        }
    }

    /** Onde sai uma descrição destas medidas; nulo quando o jogo desenha sozinho. */
    private com.exemplo.paivapack.inventory.ItemHover.Place placed(int width, int height) {
        return ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ItemHover.place((AbstractContainerScreen<?>) mc.gui.screen(),
                net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner.INSTANCE, 100, 100, width, height));
    }

    private String tooltip(int index) {
        return ctx.computeOnClient(mc -> {
            ItemStack item = slot(mc, index);
            String text = net.minecraft.client.gui.screens.Screen.getTooltipFromItem(mc, item).stream().map(Component::getString).toList().toString();
            return text + com.exemplo.paivapack.inventory.Tooltips.foot(item).stream().map(r -> r.label() + "  " + r.value()).toList();
        });
    }

    /** Os ícones do Bazar não têm código nenhum: o preço sai do nome. */
    private void bazaarIcons() {
        ctx.runOnClient(mc -> {
            Market.set(Prices.parse("""
                    {"products":{"SHARD_GROVE":{"quick_status":{"sellPrice":10000,"buyPrice":12000}},"ENCHANTED_DIAMOND":{"quick_status":{"sellPrice":1200,"buyPrice":1300}},
                    "ESSENCE_WITHER":{"quick_status":{"sellPrice":3000,"buyPrice":3500}},"ENCHANTMENT_SHARPNESS_6":{"quick_status":{"sellPrice":2000000,"buyPrice":2400000}}}}""", "{\"RUNE-BITE-2\":45000}", "{}"));
            ItemDrawer.set(items("ENCHANTED_DIAMOND\tEnchanted Diamond\tDIAMOND\t0\t\t-1\t1\tUNCOMMON\t\t1280\t0"));
        });
        CompoundTag nature = new CompoundTag();
        nature.putInt("nature_elemental", 1);
        CompoundTag bite = new CompoundTag();
        bite.putInt("BITE", 2);
        chest("Bazaar ➜ Hunting", Map.of(10, lore(named(Items.PLAYER_HEAD, "Grove Shard"), "Buy price: 12,000 coins", "Sell price: 10,000 coins", "", "Click to view product!"), 11, named(Items.DIAMOND, "Enchanted Diamond"),
                12, named(Items.ENCHANTED_BOOK, "Sharpness VI"), 13, named(Items.PLAYER_HEAD, "Wither Essence"), 14, named(Items.ARROW, "Go Back"),
                15, tagged(real(Items.PLAYER_HEAD, "Grove Shard", "ATTRIBUTE_SHARD", 1), t -> t.put("attributes", nature)), 16, tagged(real(Items.PLAYER_HEAD, "Bite Rune II", "RUNE", 1), t -> t.put("runes", bite)),
                17, real(Items.PAPER, "Raro Demais", "RARO_DEMAIS", 1)));
        hovered("preco-de-shard", 10);
        String[] expected = {"Comprar agora  12k", "Comprar agora  1.3k", "Comprar agora  2.4M", "Comprar agora  3.5k", "", "Comprar agora  12k", "Menor leilão  45k", "Ninguém vendendo agora"};
        for (int i = 0; i < expected.length; i++) {
            hover(10 + i);
            String text = tooltip(10 + i);
            check(expected[i].isEmpty() ? text.endsWith("[]") : text.contains(expected[i]), "preço do item " + (10 + i) + ": " + text);
        }
        esc();
        ok("preço em todos os itens");
    }

    private void items() {
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> {
            Market.set(Prices.parse("""
                    {"products":{"RECOMBOBULATOR_3000":{"quick_status":{"sellPrice":6000000,"buyPrice":7000000}},
                    "ENCHANTMENT_SHARPNESS_7":{"quick_status":{"sellPrice":50000000,"buyPrice":60000000}},"ENCHANTMENT_SMITE_7":{"quick_status":{"sellPrice":1,"buyPrice":2}},
                    "ENCHANTMENT_CRITICAL_7":{"quick_status":{"sellPrice":1,"buyPrice":42000000}},"ENCHANTMENT_LOOTING_5":{"quick_status":{"sellPrice":1,"buyPrice":3000000}},
                    "GIANT_FRAGMENT_LASER":{"quick_status":{"sellPrice":1900000,"buyPrice":2170000}},"WITHER_CATALYST":{"quick_status":{"sellPrice":1900000,"buyPrice":2030000}},
                    "DIAMOND":{"quick_status":{"sellPrice":5,"buyPrice":7}},
                    "ENCHANTED_DIAMOND":{"quick_status":{"sellPrice":1200,"buyPrice":1300}}}}""", "{\"HYPERION\":900000000,\"NECRON_HANDLE\":405000000}",
                    "{\"HYPERION\":850000000,\"ENCHANTED_DIAMOND\":1350}"));
            ItemDrawer.set(items("ENCHANTED_DIAMOND\tEnchanted Diamond\tDIAMOND\t0\t\t-1\t1\tUNCOMMON\t\t1280\t0"));
        });
        ItemStack sword = lore(real(Items.IRON_SWORD, "Heroic Hyperion ✪✪✪✪✪", "HYPERION", 1), "Damage: +260", "", "Sharpness VII, Smite VI", "", "LEGENDARY DUNGEON SWORD");
        CompoundTag tag = sword.get(DataComponents.CUSTOM_DATA).copyTag();
        tag.putInt("rarity_upgrades", 1);
        tag.putInt("baseStatBoostPercentage", 50);
        tag.putInt("item_tier", 10);
        tag.putLong("timestamp", 1710244800000L);
        CompoundTag enchants = new CompoundTag();
        enchants.putInt("sharpness", 7);
        enchants.putInt("smite", 6);
        tag.put("enchantments", enchants);
        CustomData.set(DataComponents.CUSTOM_DATA, sword, tag);
        ctx.runOnClient(mc -> ItemDrawer.set(items("ENCHANTED_DIAMOND\tEnchanted Diamond\tDIAMOND\t0\t\t-1\t1\tUNCOMMON\t\t1280\t0\t")));
        chest("Large Chest", Map.of(10, sword, 11, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 64), 12, named(Items.PLAYER_HEAD, "Cobblestone Minion XI"),
                13, named(Items.PLAYER_HEAD, "[Lvl 87] Mole"), 14, lore(real(Items.ENCHANTED_BOOK, "Enchanted Book", "ENCHANTED_BOOK", 1), "Growth VI")));
        ctx.runOnClient(mc -> cfg().itemEstimate = false); // sem o painel ao lado, o total vai para o rodapé
        hovered("descricao-espada", 10);
        String text = tooltip(10);
        for (String part : new String[] {"Qualidade  50/50 M7", "Obtido em  12/03/2024", "Menor leilão  900M", "Média 3 dias  850M", "agora 5.9% acima",
                "Craft  471.1M", "economiza 428.9M", "Com tudo que foi posto  967M", "Encantamentos  1 de 2 no máximo", "Faltam  "}) {
            check(text.contains(part), "a descrição não diz \"" + part + "\": " + text);
        }
        ctx.runOnClient(mc -> cfg().itemEstimate = true);
        check(is(mc -> net.minecraft.client.gui.screens.Screen.getTooltipFromItem(mc, slot(mc, 10)).stream().anyMatch(l -> l.toFlatList().stream()
                .anyMatch(c -> c.getString().equals("Smite VI") && c.getStyle().getColor() != null && c.getStyle().getColor().getValue() == 0xFFD58A))), "o encantamento a um nível do máximo não ficou dourado");
        java.util.function.Supplier<List<Integer>> rainbow = () -> ctx.computeOnClient(mc -> net.minecraft.client.gui.screens.Screen.getTooltipFromItem(mc, slot(mc, 10)).stream()
                .filter(l -> l.getString().startsWith("Sharpness VII")).flatMap(l -> l.toFlatList().stream()).limit(13)
                .map(c -> c.getStyle().getColor() == null ? 0 : c.getStyle().getColor().getValue()).toList());
        List<Integer> colours = rainbow.get();
        check(java.util.Set.copyOf(colours).size() > 8, "o encantamento no máximo não ficou em arco-íris: " + colours);
        ctx.waitTicks(10);
        check(!rainbow.get().equals(colours), "o arco-íris não anda");
        ctx.runOnClient(mc -> cfg().enchantMotion = false);
        colours = rainbow.get();
        ctx.waitTicks(10);
        check(rainbow.get().equals(colours), "sem movimento, o arco-íris tem que ficar parado");
        ctx.runOnClient(mc -> cfg().enchantMotion = true);
        ctx.getInput().holdKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        hovered("descricao-espada-shift", 10);
        text = tooltip(10);
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        for (String part : new String[] {"Materiais do craft  471.080.000", "1x Necron Handle  405M", "24x Wither Catalyst  48.7M", "Smite VI → VII  2", "Looting V  3M"}) {
            check(text.contains(part), "com Shift faltou \"" + part + "\": " + text);
        }
        text = tooltip(11);
        check(text.contains("Vender agora  76.8k") && text.contains("1.2k cada") && text.contains("Comprar agora  83.2k") && text.contains("NPC paga mais  81.9k")
                && text.contains("Craft  71.7k") && text.contains("economiza 11.5k"), "preço do diamante: " + text);
        hovered("descricao-diamante", 11);
        marked("[12:11, 13:87, 14:6]");
        esc();
        ok("descrição dos itens");

        chest("Jumbo Backpack (Slot #3)", Map.of(9, sword, 10, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 64), 30, named(Items.PLAYER_HEAD, "Algo")));
        esc();
        command("/mochila 3 Espadas");
        ctx.waitTicks(5);
        chest("Storage", Map.of(9, named(Items.ENDER_CHEST, "Ender Chest Page 1"), 29, named(Items.PLAYER_HEAD, "Backpack Slot 3")));
        hovered("dentro-da-mochila", 29);
        marked("[29:Espadas]");
        esc();
        ok("ver dentro da mochila");

        chest("Pets", Map.of(10, lore(named(Items.PLAYER_HEAD, "[Lvl 100] Tiger"), "Click to despawn!"), 11, named(Items.PLAYER_HEAD, "⭐ [Lvl 40] Bee")));
        shots("menu-de-pets");
        marked("[11:40, 10:, 11:]");
        esc();
        chest("Accessory Bag (1/2)", Map.of(0, real(Items.PLAYER_HEAD, "Speed Talisman", "SPEED_TALISMAN", 1), 5, real(Items.PLAYER_HEAD, "Speed Talisman", "SPEED_TALISMAN", 1)));
        marked("[5:]");
        esc();
        chest("Chocolate Factory", Map.of(4, named(Items.PLAYER_HEAD, "CLICK ME!"), 13, named(Items.PLAYER_HEAD, "5,000 Chocolate"),
                28, lore(named(Items.PLAYER_HEAD, "Rabbit Bro"), "+10 Chocolate per second", "+11 Chocolate per second", "Cost", "4,000 Chocolate"),
                29, lore(named(Items.PLAYER_HEAD, "Rabbit Cousin"), "+20 Chocolate per second", "+22 Chocolate per second", "Cost", "6,000 Chocolate"),
                45, lore(named(Items.COCOA_BEANS, "Chocolate Production"), "100 Chocolate per second", "Total Multiplier: 1x")));
        shots("chocolate");
        marked("[4:, 29:0:10, 28:]");
        esc();
        chest("Museum ➜ Weapons", Map.of(10, named(Items.DYE.gray(), "Hyperion"), 11, real(Items.IRON_SWORD, "Livid Dagger", "LIVID_DAGGER", 1)));
        esc();
        chest("Large Chest", Map.of(10, sword));
        check(tooltip(10).contains("Falta doar ao museu"), "museu: " + tooltip(10));
        esc();
        ok("marcas nos menus de itens");
    }

    private void wardrobe() {
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        Map<Integer, ItemStack> sets = new java.util.HashMap<>();
        Item[][] armors = {{Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS},
                {Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS},
                {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS},
                {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS}};
        for (int i = 0; i < 9; i++) {
            for (int p = 0; p < 4; p++) {
                // O quarto conjunto vem sem o id do SkyBlock; os vazios têm um vidro em cada lugar
                sets.put(i + 9 * p, i < 3 ? real(armors[i][p], "Peça", "PECA_" + i + p, 1) : i == 3 ? named(armors[i][p], "Peça") : named(Items.STAINED_GLASS_PANE.gray(), "Slot"));
            }
            sets.put(36 + i, named(i == 1 ? Items.DYE.lime() : i < 7 ? Items.DYE.gray() : Items.DYE.red(), "Slot " + (i + 1)));
        }
        Runnable open = () -> world.getServer().runOnServer(s -> {
            SimpleContainer content = new SimpleContainer(54);
            sets.forEach(content::setItem);
            s.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.sixRows(id, inv, content), Component.literal("(1/2) Armor Sets")));
        });
        open.run();
        ctx.waitTicks(20);
        check(is(mc -> mc.gui.screen() instanceof Wardrobe w && w.state().equals(List.of("free", "worn", "free", "free", "free", "free", "free", "locked", "locked"))), "guarda-roupa: "
                + ctx.computeOnClient(mc -> mc.gui.screen() instanceof Wardrobe w ? w.state().toString() : "" + mc.gui.screen()));
        ctx.waitTicks(10);
        shots("guarda-roupa");
        check(is(mc -> mc.gui.screen() instanceof Wardrobe w && w.pieces(0) == 4 && w.pieces(3) == 4 && w.pieces(4) == 0),
                "peças: " + ctx.computeOnClient(mc -> mc.gui.screen() instanceof Wardrobe w ? w.pieces(0) + " " + w.pieces(3) + " " + w.pieces(4) : ""));
        // Uma conta de verdade tem id da versão 4, e "Jogadores simples" despia o boneco dela
        ctx.runOnClient(mc -> cfg().plainPlayers = true);
        check(is(mc -> {
            var doll = new com.exemplo.paivapack.inventory.Figure(mc.level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "Real"), -7300);
            doll.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            return mc.getEntityRenderDispatcher().extractEntity(doll, 1) instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState s && !s.chestEquipment.isEmpty();
        }), "o boneco do guarda-roupa está sem armadura");
        ctx.runOnClient(mc -> cfg().plainPlayers = false);
        double[] edit = ctx.computeOnClient(mc -> ((Wardrobe) mc.gui.screen()).editAt());
        ctx.getInput().setCursorPos(edit[0], edit[1]);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(10);
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen && mc.player.containerMenu.getSlot(0).hasItem()), "Editar não abriu o menu do jogo: " + ctx.computeOnClient(mc -> "" + mc.gui.screen()));
        shots("guarda-roupa-editar");
        esc();
        ctx.waitTicks(20);
        open.run();
        ctx.waitTicks(20);
        check(is(mc -> mc.gui.screen() instanceof Wardrobe), "depois de editar, o guarda-roupa não voltou");
        press(GLFW.GLFW_KEY_3);
        ctx.waitTicks(5);
        check(is(mc -> !mc.player.containerMenu.getCarried().isEmpty()), "a tecla 3 não clicou no conjunto");
        esc();
        ctx.waitTicks(5);
        check(is(mc -> mc.gui.screen() == null && mc.player.containerMenu == mc.player.inventoryMenu), "o guarda-roupa não fechou");
        ok("guarda-roupa");
    }

    private static String sign(String at, String name) {
        return "summon armor_stand " + at + " {Invisible:1b,Marker:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:\"" + name + "\",Tags:[\"alvo\"]}";
    }

    /** Um miniboss do jogador nasce, com a mensagem do servidor, e morre. */
    private void killMini(String z, boolean born) {
        sent.clear();
        tell("SLAYER MINI-BOSS Voidcrazed Maniac has spawned!");
        server("summon enderman 3.5 -60 " + z + " {NoAI:1b,Silent:1b,Tags:[\"alvo\",\"mini\"]}");
        server(sign("3.5 -57 " + z, "Voidcrazed Maniac 12M❤"));
        ctx.waitTicks(20);
        check(born ? sent.size() == 1 && sent.getFirst().startsWith("pc x: 3, y: -60, z: ") && sent.getFirst().endsWith(" | Voidcrazed Maniac") : sent.isEmpty(), "o miniboss que nasceu: " + sent);
        boolean marks = is(mc -> cfg().slayerMarks);
        check(is(mc -> Waypoints.own().contains("Voidcrazed Maniac")) == marks, "a marca do miniboss vivo: " + ctx.computeOnClient(mc -> Waypoints.own()));
        if (born) {
            server("tp @a 3.5 -60 -9.5 0 0");
            ctx.waitTicks(10);
            shots("miniboss-marcado");
            server("tp @a 0.5 -60 0.5 0 0");
            ctx.waitTicks(5);
        }
        sent.clear();
        server("kill @e[tag=mini]");
        ctx.waitTicks(45);
        server("kill @e[tag=alvo]");
        ctx.waitTicks(5);
        check(is(mc -> !Waypoints.own().contains("Voidcrazed Maniac") && Waypoints.own().contains("Voidcrazed Maniac morto") == cfg().slayerMarks),
                "a marca do miniboss morto: " + ctx.computeOnClient(mc -> Waypoints.own()));
    }

    private void slayer() {
        String me = ctx.computeOnClient(mc -> mc.player.getGameProfile().name());
        server("time set noon");
        server("tp @a 0.5 -60 0.5 0 0");
        board("Voidgloom Seraph IV", "(950/1,000) Combat XP");
        tab("Area: The End");
        ctx.waitTicks(30);
        alert("Boss chegando");
        board("Voidgloom Seraph IV", "Slay the boss!");
        server("summon enderman 0.5 -60 6.5 {NoAI:1b,Silent:1b,Tags:[\"alvo\",\"boss\"],carriedBlockState:{Name:\"minecraft:beacon\"}}");
        server(sign("0.5 -57 6.5", "☠ Voidgloom Seraph IV 142M❤"));
        server(sign("0.5 -57.3 6.5", "Spawned by: " + me));
        server("summon enderman 3.5 -60 7.5 {NoAI:1b,Silent:1b,Tags:[\"alvo\"]}");
        server(sign("3.5 -57 7.5", "Voidcrazed Maniac 12M❤"));
        ctx.waitTicks(30);
        check(rows("vida").contains("Voidgloom Seraph"), "vida do boss: " + rows("vida"));
        seen("miniboss", 0x5FD0E6, 200);
        server("data remove entity @e[tag=boss,limit=1] carriedBlockState");
        server("setblock -2 -60 5 beacon");
        ctx.waitTicks(8);
        alert("Beacon lançado");
        ctx.waitTicks(6);
        shots("voidgloom");
        server("setblock -2 -60 5 air");
        // Sem saber se há grupo, tenta uma vez; depois que o servidor diz que não há, fica quieto
        sent.clear();
        server("kill @e[tag=alvo]");
        ctx.waitTicks(30);
        check(sent.isEmpty(), "o miniboss de outra pessoa foi para o grupo: " + sent);
        tell("You are not in a party right now.");
        killMini("8.5", false);
        check(sent.isEmpty(), "falou sem grupo: " + sent);
        tell("[VIP] Ana joined the party.");
        killMini("9.5", true);
        check(sent.equals(List.of("pc x: 3, y: -60, z: 9 | Voidcrazed Maniac morto")), "o miniboss morto: " + sent);
        ctx.runOnClient(mc -> {
            cfg().miniKillShare = cfg().miniBornShare = cfg().slayerMarks = false;
            Waypoints.forgetOwn();
        });
        killMini("10.5", false);
        check(sent.isEmpty(), "a opção desligada mandou o miniboss: " + sent);
        ctx.runOnClient(mc -> cfg().miniKillShare = cfg().miniBornShare = cfg().slayerMarks = true);
        tell("A special Zealot has spawned nearby!");
        alert("Zealot especial");
        tell("YOU COCOONED YOUR SLAYER BOSS");
        alert("Boss no casulo");
        ctx.waitTicks(5);
        check(rows("slayertempos").contains("Casulo"), "tempo do casulo: " + rows("slayertempos"));
        sent.clear();
        tell("NICE! SLAYER BOSS SLAIN!");
        ctx.waitTicks(5);
        check(sent.equals(List.of("pc x: 0, y: -60, z: 6 | Voidgloom Seraph IV morto")), "o boss morto: " + sent);
        // O corpo e a placa ficam um instante depois da mensagem
        server(sign("0.5 -57.3 6.5", "Spawned by: " + me));
        ctx.waitTicks(12);
        server("kill @e[tag=alvo]");
        check(is(mc -> Waypoints.own().equals(List.of("Voidgloom Seraph IV morto"))), "só a última morte fica marcada: " + ctx.computeOnClient(mc -> Waypoints.own()));
        sent.clear();
        ctx.waitTicks(50);
        check(sent.isEmpty(), "ligou sem ter telefone: " + sent);
        ctx.runOnClient(mc -> mc.player.getInventory().setItem(20, real(Items.PLAYER_HEAD, "Abiphone X Plus", "ABIPHONE_X_PLUS", 1)));
        tell("NICE! SLAYER BOSS SLAIN!");
        ctx.waitTicks(55);
        check(sent.stream().filter("call slayer"::equals).count() == 1, "a ligação para o Maddox: " + sent);
        sent.clear();
        tell("NICE! SLAYER BOSS SLAIN!");
        tell("  SLAYER QUEST STARTED!");
        ctx.waitTicks(55);
        check(!sent.contains("call slayer"), "ligou com outra missão já começada: " + sent);
        ctx.runOnClient(mc -> mc.player.getInventory().setItem(20, net.minecraft.world.item.ItemStack.EMPTY));
        int marks = ctx.computeOnClient(mc -> Waypoints.count());
        tell("Party > [MVP+] Ana: x: 30, y: -58, z: 40 | Slayer boss");
        tell("Party > [MVP+] Ana: x: 31, y: -58, z: 41 | Sven Alpha morto");
        tell("Party > [MVP+] Ana: x: 32, y: -58, z: 42 | Sven Packmaster IV dead");
        check(is(mc -> Waypoints.count() == marks + 1), "só a última morte de cada pessoa fica marcada: " + ctx.computeOnClient(mc -> Waypoints.count()));
        check(rows("slayertempos").equals("[]"), "o casulo ficou depois do boss: " + rows("slayertempos"));

        board("Inferno Demonlord IV", "Slay the boss!");
        tab("Area: Crimson Isle");
        ctx.runOnClient(mc -> mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), real(Items.GOLDEN_SWORD, "Burstfire Dagger", "BURSTFIRE_DAGGER", 1)));
        server("summon blaze 0.5 -60 6.5 {NoAI:1b,Silent:1b,Tags:[\"alvo\"]}");
        server(sign("0.5 -57 6.5", "☠ Inferno Demonlord IV 100M❤"));
        server(sign("0.5 -57.3 6.5", "Spawned by: " + me));
        server(sign("0.5 -57.6 6.5", "ASHEN ♨7"));
        ctx.waitTicks(40);
        check(rows("slayertempos").contains("Vengeance"), "tempo da Vengeance: " + rows("slayertempos"));
        ctx.takeScreenshot("slayer-tempos");
        server("kill @e[tag=alvo]");
        tell("NICE! SLAYER BOSS SLAIN!");
        board("Hub");
        tab("Area: Hub");

        tell("[NPC] Kat: I'll get your Wolf upgraded to Epic in no time!");
        tell("[NPC] Kat: Come back in 1 day to pick it up!");
        check(is(mc -> com.exemplo.paivapack.world.Clocks.mine(System.currentTimeMillis()).stream().anyMatch(e -> e.name().equals("Wolf Epic"))), "o pet na Kat não entrou nos tempos");
        tell("[NPC] Kat: A flower? For me? How sweet!");
        ctx.waitTicks(30);
        alert("Pet pronto na Kat");
        tell("[NPC] Kat: I was able to upgrade your pet Wolf to Epic.");
        check(is(mc -> com.exemplo.paivapack.world.Clocks.mine(System.currentTimeMillis()).stream().noneMatch(e -> e.name().equals("Wolf Epic"))), "o pet entregue ficou na lista");
        ok("slayer e End");
    }

    private static final String FIGHT = "slayertempos";

    private static final String NUKEKUBI = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWIwNzU5NGUyZGYyNzM5MjFhNzdjMTAxZDBiZmRmYTExMTVhYmVkNWI5YjIwMjllYjQ5NmNlYmE5YmRiYjRiMyJ9fX0=";
    private static final String SPRING_HEAD = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNzdmN2E3YmM4YWM4NmYyM2NhN2JmOThhZmViNzY5NjAyMjdlMTgzMmZlMjA5YTMwMjZmNmNlYjhiZGU3NGY1NCJ9fX0=";
    private static final String ICHOR_HEAD = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYzAzNDA5MjNhNmRlNDgyNWExNzY4MTNkMTMzNTAzZWZmMTg2ZGIwODk2ZTMyYjY3MDQ5MjhjMmEyYmY2ODQyMiJ9fX0=";

    private String me() { return ctx.computeOnClient(mc -> mc.player.getGameProfile().name()); }

    /** Um aviso que pode demorar algumas leituras. */
    private void alerted(String text) {
        for (int i = 0; i < 15 && !is(mc -> Alerts.last().equals(text)); i++) ctx.waitTicks(2);
        alert(text);
    }

    /** Sai do painel, que é refeito algumas vezes por segundo, e não volta. */
    private void lacks(String text) {
        for (int i = 0; i < 15 && rows(FIGHT).contains(text); i++) ctx.waitTicks(2);
        ctx.waitTicks(8);
        check(!rows(FIGHT).contains(text), "o painel da luta ainda mostra " + text + ": " + rows(FIGHT));
    }

    private static String tagged(String type, String at, String tag, String more) {
        return "summon " + type + " " + at + " {NoAI:1b,Silent:1b,NoGravity:1b,Tags:[\"alvo\",\"" + tag + "\"]" + more + "}";
    }

    private static String mark(String at, String name, String tag) { return sign(at, name).replace("[\"alvo\"]", "[\"alvo\",\"" + tag + "\"]"); }

    private static String headed(String at, String item, String tag) {
        return "summon armor_stand " + at + " {Invisible:1b,Marker:1b,NoGravity:1b,Tags:[\"alvo\",\"" + tag + "\"],equipment:{head:" + item + "}}";
    }

    private static String skin(String value) { return "{id:\"minecraft:player_head\",components:{\"minecraft:profile\":{properties:[{name:\"textures\",value:\"" + value + "\"}]}}}"; }

    private void fightOver() {
        server("kill @e[tag=alvo]");
        board("Hub");
        ctx.waitTicks(30);
        check(rows(FIGHT).equals("[]"), "a ajuda ficou depois da luta: " + rows(FIGHT));
    }

    private void boss(String quest, String area, String type, String name) {
        board(quest, "Slay the boss!");
        tab("Area: " + area);
        server(tagged(type, "0.5 -60 6.5", "boss", ""));
        server(mark("0.5 -57.4 6.5", name, "placa"));
        server(mark("0.5 -57.1 6.5", "Spawned by: " + me(), "dono"));
        ctx.waitTicks(25);
    }

    private void voidgloom() {
        // O boss de outra pessoa ao lado, também com beacon
        server("summon enderman 9.5 -60 10.5 {NoAI:1b,Silent:1b,Tags:[\"alvo\"]}");
        server(sign("9.5 -57.1 10.5", "Spawned by: Fulano"));
        boss("Voidgloom Seraph IV", "The End", "enderman", "☠ Voidgloom Seraph IV 94 Hits");
        shows(FIGHT, "94 golpes");
        server("setblock 9 -60 9 beacon");
        lacks("Beacon");
        server("data merge entity @e[tag=boss,limit=1] {carriedBlockState:{Name:\"minecraft:beacon\"}}");
        shows(FIGHT, "na mão dele");
        server("data remove entity @e[tag=boss,limit=1] carriedBlockState");
        server(headed("-1.5 -59.5 6.5", "{id:\"minecraft:beacon\"}", "voo"));
        alerted("Beacon lançado");
        shows(FIGHT, "no ar");
        seen("slayer-beacon-no-ar", 0xFF8A8A, 150);
        server("kill @e[tag=voo]");
        server("setblock -2 -60 5 beacon");
        ctx.waitTicks(8);
        check(rows(FIGHT).contains("Beacon") && !rows(FIGHT).contains("no ar"), "o beacon no chão: " + rows(FIGHT));
        seen("slayer-beacon-no-chao", 0xFF8A8A, 150);
        server("setblock -2 -60 5 air");
        server("setblock 9 -60 9 air");
        lacks("Beacon");
        // Duas vezes: o teleporte chega depois e antes de ele soltar o beacon. Lança e se teleporta para longe na mesma hora: o beacon no ar fica mais perto do boss de outra pessoa, e ainda é o dele
        for (boolean antes : new boolean[] {false, true}) {
            server("data merge entity @e[tag=boss,limit=1] {carriedBlockState:{Name:\"minecraft:beacon\"}}");
            shows(FIGHT, "na mão dele");
            if (antes) server("tp @e[tag=boss] 0.5 -60 -14.5");
            if (antes) ctx.waitTicks(3);
            server("data remove entity @e[tag=boss,limit=1] carriedBlockState");
            if (!antes) server("tp @e[tag=boss] 0.5 -60 -14.5");
            server(headed("5.5 -59.5 8.5", "{id:\"minecraft:beacon\"}", "voo"));
            shows(FIGHT, "no ar");
            server("kill @e[tag=voo]");
            server("setblock 5 -60 8 beacon");
            ctx.waitTicks(8);
            check(rows(FIGHT).contains("Beacon") && !rows(FIGHT).contains("no ar"), "o beacon lançado antes do teleporte: " + rows(FIGHT));
            server("setblock 5 -60 8 air");
            server("tp @e[tag=boss] 0.5 -60 6.5");
            ctx.waitTicks(10);
        }
        // O da outra luta, no ar e depois no chão, sem o dele ter lançado
        ctx.waitTicks(40);
        server(headed("9.5 -59.5 9.5", "{id:\"minecraft:beacon\"}", "voo"));
        lacks("Beacon");
        server("setblock 8 -60 9 beacon");
        lacks("Beacon");
        server("setblock 8 -60 9 air");
        server("kill @e[tag=voo]");
        // A placa atrasada em cima de outro enderman por meio segundo
        server("data merge entity @e[tag=boss,limit=1] {carriedBlockState:{Name:\"minecraft:beacon\"}}");
        shows(FIGHT, "na mão dele");
        server("tp @e[tag=boss] -6.5 -60 6.5");
        server(tagged("enderman", "0.5 -60 6.5", "isca", ""));
        for (int i = 0; i < 5; i++) {
            ctx.waitTicks(2);
            check(rows(FIGHT).contains("na mão dele"), "trocou de boss com a placa atrasada: " + rows(FIGHT));
        }
        server("kill @e[tag=isca]");
        server("tp @e[tag=boss] 0.5 -60 6.5");
        // Um voo que ninguém viu: caiu com o beacon ainda na mão, para este jogo
        server("setblock -2 -60 5 beacon");
        ctx.waitTicks(8);
        check(rows(FIGHT).contains("label=Beacon") && !rows(FIGHT).contains("na mão dele"), "o beacon que caiu sem ser visto: " + rows(FIGHT));
        server("setblock -2 -60 5 air");
        server("data remove entity @e[tag=boss,limit=1] carriedBlockState");
        ctx.waitTicks(10);
        server("data merge entity @e[tag=placa,limit=1] {CustomName:\"☠ Voidgloom Seraph IV 60M❤\"}");
        server(headed("2.5 -60 4.5", skin(NUKEKUBI), "cabeca"));
        server(headed("-2.5 -60 4.5", skin(NUKEKUBI), "cabeca"));
        server(headed("0.5 -60 -5.5", skin(NUKEKUBI), "cabeca"));
        server(headed("6.5 -60 8.5", skin(NUKEKUBI), "cabeca")); // a do boss de outra pessoa
        shows(FIGHT, "Cabeças para olhar");
        check(rows(FIGHT).contains("value=3"), "quantas cabeças: " + rows(FIGHT));
        lacks("golpes");
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.Labels.arrowsShown()) >= 1, "sem seta para a cabeça atrás do jogador");
        seen("slayer-cabecas", 0xFFD58A, 150);
        server("kill @e[tag=cabeca]");
        server(tagged("armor_stand", "0.5 -60 6.5", "banco", ",Invisible:1b"));
        server("ride @e[tag=boss,limit=1] mount @e[tag=banco,limit=1]");
        alerted("Laser em 2 segundos");
        shows(FIGHT, "Laser");
        ctx.waitTicks(45);
        ctx.takeScreenshot("slayer-laser");
        check(rows(FIGHT).contains("label=Laser,"), "os raios começaram: " + rows(FIGHT));
        ctx.runOnClient(mc -> cfg().slayerEnder = false);
        lacks("Laser");
        ctx.runOnClient(mc -> cfg().slayerEnder = true);
        fightOver();
        ok("luta: Voidgloom");
    }

    private void dagger(String id, int mode) {
        ctx.runOnClient(mc -> {
            ItemStack item = real(Items.GOLDEN_SWORD, "Dagger", id, 1);
            net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, item, x -> x.putInt("td_attune_mode", mode));
            mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), item);
        });
    }

    private void demonlord() {
        boss("Inferno Demonlord IV", "Crimson Isle", "blaze", "☠ Inferno Demonlord IV 150M❤");
        server(mark("0.5 -57.7 6.5", "ASHEN ♨5 03:20", "tom"));
        dagger("HEARTFIRE_DAGGER", 0);
        shows(FIGHT, "label=ASHEN, value=bata");
        check(rows(FIGHT).contains("5 golpes") && rows(FIGHT).contains("SPIRIT"), "quantos golpes e o que vem depois: " + rows(FIGHT));
        dagger("HEARTFIRE_DAGGER", 1);
        shows(FIGHT, "value=clique direito");
        // O clique vale na hora; se o servidor não responde, a dica volta
        ctx.runOnClient(mc -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
        shows(FIGHT, "value=bata");
        ctx.waitTicks(24);
        check(rows(FIGHT).contains("value=clique direito"), "o clique sem resposta: " + rows(FIGHT));
        dagger("HEARTFIRE_DAGGER", 0);
        shows(FIGHT, "value=bata");
        server("title @a title \"✦ AURIC ✦\"");
        shows(FIGHT, "value=clique direito");
        dagger("HEARTFIRE_DAGGER", 1);
        ctx.waitTicks(4);
        dagger("HEARTFIRE_DAGGER", 0);
        shows(FIGHT, "value=bata");
        // Outro Blaze quase no mesmo lugar, com outra sintonia: a dica não pode piscar
        server(tagged("blaze", "1.3 -60 6.5", "vizinho", ""));
        server(mark("1.3 -57.7 6.5", "CRYSTAL ♨2", "vizinho"));
        server(mark("1.3 -57.1 6.5", "Spawned by: Fulano", "vizinho"));
        for (int i = 0; i < 12; i++) {
            ctx.waitTicks(2);
            check(rows(FIGHT).contains("label=ASHEN"), "a sintonia do Blaze vizinho: " + rows(FIGHT));
        }
        server("kill @e[tag=vizinho]");
        dagger("HEARTMAW_DAGGER", 2);
        shows(FIGHT, "value=falta a Firedust");
        ctx.runOnClient(mc -> {
            ItemStack other = real(Items.GOLDEN_SWORD, "Dagger", "BURSTFIRE_DAGGER", 1);
            net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, other, x -> x.putInt("td_attune_mode", 1));
            mc.player.getInventory().setItem(4, other);
        });
        shows(FIGHT, "value=Kindlebane (5) + clique direito");
        server("title @a clear");
        ctx.waitTicks(4);
        shots("slayer-adaga");
        server(sign("3.5 -57 8.5", "7s 8 hits"));
        alerted("Pilar de fogo: 8 golpes");
        shows(FIGHT, "label=Pilar, value=7s");
        server("data merge entity @e[tag=placa,limit=1] {CustomName:\"☠ Inferno Demonlord IV 49M❤\"}");
        alerted("Poços de fogo: saia do laranja");
        // Ele se divide: some, e os dois demônios lutam no lugar dele
        // Ao lado já lutam os demônios de outra pessoa
        server(tagged("wither_skeleton", "6.5 -60 8.5", "velho", ""));
        server(mark("6.5 -57.4 8.5", "ⓆⓊⒶⓏⒾⒾ 9M❤", "velho"));
        server(mark("6.5 -57.7 8.5", "CRYSTAL ♨3", "velho"));
        ctx.waitTicks(60);
        server("kill @e[tag=alvo,tag=!velho]");
        ctx.waitTicks(10);
        lacks("CRYSTAL");
        server(tagged("wither_skeleton", "2.5 -60 6.5", "quazii", ""));
        server(mark("2.5 -57.4 6.5", "ⓆⓊⒶⓏⒾⒾ 10M❤", "q"));
        server(mark("2.5 -57.7 6.5", "SPIRIT ♨8", "qt"));
        server(tagged("zombified_piglin", "-2.5 -60 6.5", "typhoeus", ""));
        server(mark("-2.5 -57.8 6.5", "ⓉⓎⓅⒽⓄⒺⓊⓈ 10M❤", "t"));
        server(mark("-2.5 -58.1 6.5", "IMMUNE", "tt"));
        shows(FIGHT, "label=SPIRIT, value=bata");
        seen("slayer-demonios", 0xFFFFFF, 100);
        server("data merge entity @e[tag=qt,limit=1] {CustomName:\"IMMUNE\"}");
        server("data merge entity @e[tag=tt,limit=1] {CustomName:\"AURIC ♨8\"}");
        shows(FIGHT, "label=AURIC, value=Kindlebane (5)");
        lacks("CRYSTAL");
        ctx.runOnClient(mc -> {
            mc.player.getInventory().setItem(mc.player.getInventory().getSelectedSlot(), ItemStack.EMPTY);
            mc.player.getInventory().setItem(4, ItemStack.EMPTY);
        });
        fightOver();
        ok("luta: Inferno Demonlord");
    }

    private void broodfather() {
        boss("Tarantula Broodfather V", "Spider's Den", "spider", "☠ Tarantula Broodfather V 6M❤");
        server(sign("1.5 -57 6.5", "9s 2/9"));
        server(sign("1.5 -56.7 6.5", "SHOOT ME!"));
        server(sign("-1.5 -57 6.5", "3s 5/9"));
        server(sign("-1.5 -56.7 6.5", "SHOOT ME!"));
        server(sign("-6.5 -57 6.5", "5s 1/3")); // sem o pedido de atirar, não é um ovo
        alerted("Atire nos Egg Sacs");
        shows(FIGHT, "label=2 Egg Sacs, value=abre em 3s");
        seen("slayer-ovos", 0xFFD58A, 60);
        tell("You need to kill the Broodfather's hatchlings before it can be damaged again!");
        alerted("Boss imune: mate os Hatchlings");
        shows(FIGHT, "imune");
        server("data merge entity @e[tag=placa,limit=1] {CustomName:\"☠ Conjoined Brood 20M❤\"}");
        alerted("Segunda vida: Conjoined Brood");
        fightOver();
        ok("luta: Tarantula");
    }

    private void packmaster() {
        boss("Sven Packmaster V", "The Park", "wolf", "☠ Packmaster Soul");
        String[] kinds = {"Warrior", "Ranger", "Howling", "Explosive"};
        for (int i = 0; i < 4; i++) {
            double x = -4.5 + 3 * i;
            server(tagged("wolf", x + " -60 9.5", "lobo" + i, ""));
            server(sign(x + " -58.9 9.5", "☠ " + kinds[i] + " Wolf 1M❤"));
            server(sign(x + " -58.6 9.5", "Spawned by: " + me()));
        }
        ctx.waitTicks(20);
        lacks("Possuído");
        // Invisível, com a pilha de placas em cima do Howling
        server("effect give @e[tag=boss] invisibility infinite 0 true");
        server("tp @e[tag=placa] 1.5 -58.2 9.5");
        server("tp @e[tag=dono] 1.5 -57.9 9.5");
        shows(FIGHT, "value=Howling Wolf");
        seen("slayer-possuido", 0xFF9ECF, 100);
        server("tp @e[tag=placa] -4.5 -58.2 9.5");
        server("tp @e[tag=dono] -4.5 -57.9 9.5");
        shows(FIGHT, "value=Warrior Wolf");
        server("effect clear @e[tag=boss]");
        server("tp @e[tag=placa] 0.5 -57.4 6.5");
        server("tp @e[tag=dono] 0.5 -57.1 6.5");
        server(mark("0.5 -57.7 6.5", "Vulnerable (4s) 6 03:18", "relogio"));
        shows(FIGHT, "label=Vulnerável, value=4s");
        check(rows(FIGHT).contains("label=Bloodfrenzy, value=6"), "as cargas: " + rows(FIGHT));
        lacks("Possuído");
        fightOver();
        boss("Sven Packmaster IV", "The Park", "wolf", "☠ Sven Packmaster IV 5M❤");
        server(tagged("wolf", "3.5 -60 7.5", "filhote", ""));
        server(sign("3.5 -58.9 7.5", "☠ Warrior Wolf 1M❤"));
        shows(FIGHT, "label=Filhotes vivos, value=1");
        fightOver();
        ok("luta: Sven");
    }

    private void revenant() {
        boss("Revenant Horror V", "Hub", "zombie", "☠ Atoned Horror 8M❤");
        server(mark("0.5 -57.7 6.5", "Boom!", "bum"));
        alerted("Explosão: afaste 7 blocos");
        shows(FIGHT, "Afaste-se");
        server("tp @a 0.5 -60 -2.5 0 0");
        shows(FIGHT, "Longe o bastante");
        ctx.takeScreenshot("slayer-explosao");
        server("tp @a 0.5 -60 0.5 0 0");
        server("kill @e[tag=bum]");
        lacks("Afaste-se");
        fightOver();
        ok("luta: Revenant");
    }

    private void bloodfiend() {
        boss("Riftstalker Bloodfiend V", "The Rift", "mannequin", "Bloodfiend V 1,500/3,000❤");
        shows(FIGHT, "label=Até a estaca, value=900");
        server(mark("0.5 -57.7 6.5", "TWINCLAWS 1.2s", "garras"));
        alerted("Gelo sagrado agora");
        server("kill @e[tag=garras]");
        server(headed("3.5 -60 5.5", skin(SPRING_HEAD), "mola"));
        server(headed("3.5 -59 5.5", skin(SPRING_HEAD), "mola"));
        alerted("Killer Spring: esquerdo, direito");
        shows(FIGHT, "label=Killer Spring");
        check(rows(FIGHT).split("Killer Spring", -1).length == 2, "a pilha é uma Spring só: " + rows(FIGHT));
        server(headed("-3.5 -60 5.5", skin(ICHOR_HEAD), "sangue"));
        alerted("Blood Ichor: leve as garras até ele");
        shots("slayer-vampiro");
        server("kill @e[tag=mola]");
        server("kill @e[tag=sangue]");
        lacks("Spring");
        server("fill 2 -61 3 3 -61 4 green_terracotta");
        server(mark("0.5 -57.7 6.5", "MANIA", "mania"));
        alerted("Mania: pise no verde");
        shows(FIGHT, "vá ao verde");
        seen("slayer-verde", 0x9BE8BF, 100);
        server("tp @a 2.5 -60 3.5 0 0");
        shows(FIGHT, "no verde");
        server("kill @e[tag=mania]");
        server("tp @a 0.5 -60 0.5 0 0");
        server("fill 2 -61 3 3 -61 4 grass_block");
        server("data merge entity @e[tag=placa,limit=1] {CustomName:\"Bloodfiend V 550/3,000❤ ҉\"}");
        alerted("Estaca agora");
        seen("slayer-estaca", 0x9BE8BF, 100);
        fightOver();
        ok("luta: Bloodfiend");
    }

    private void client(String name, int asked) { ctx.runOnClient(mc -> cfg().carries.add(new com.exemplo.paivapack.core.Carry(name, asked, 0))); }

    private void clientBoss(String type, String x, String z, String name, String owner) {
        server(tagged(type, x + " -60 " + z, owner, ",Invulnerable:1b"));
        server(mark(x + " -57.4 " + z, name, owner));
        server(mark(x + " -57.1 " + z, "Spawned by: " + owner, owner));
    }

    private void hit(String at) {
        ctx.runOnClient(mc -> {
            for (var e : mc.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.monster.EnderMan && Math.abs(e.getX() - Double.parseDouble(at)) < 0.3) mc.gameMode.attack(mc.player, e);
        });
    }

    /** O boss de quem está no /carry vale como o do jogador, sem precisar bater. */
    private void carried() {
        board("Hub");
        tab("Area: The End");
        client("Fulano", 5);
        client("Bia", 2);
        clientBoss("enderman", "0.5", "3.3", "☠ Voidgloom Seraph III 42 Hits", "Fulano");
        shows(FIGHT, "42 golpes");
        // Dois clientes juntos: o beacon da outra também mata
        clientBoss("enderman", "-7.5", "9.5", "☠ Voidgloom Seraph IV 88 Hits", "Bia");
        ctx.waitTicks(12);
        check(rows(FIGHT).contains("42 golpes"), "trocou sozinho de cliente: " + rows(FIGHT));
        server("data merge entity @e[tag=Bia,type=enderman,limit=1] {carriedBlockState:{Name:\"minecraft:beacon\"}}");
        shows(FIGHT, "na mão dele");
        server("data remove entity @e[tag=Bia,type=enderman,limit=1] carriedBlockState");
        server(headed("-6.5 -59.5 8.5", "{id:\"minecraft:beacon\"}", "voo"));
        alerted("Beacon lançado");
        shows(FIGHT, "no ar");
        server("kill @e[tag=voo]");
        server("setblock -7 -60 7 beacon");
        ctx.waitTicks(8);
        check(rows(FIGHT).contains("label=Beacon") && !rows(FIGHT).contains("no ar"), "o beacon da segunda cliente: " + rows(FIGHT));
        seen("slayer-carry", 0xFF8A8A, 150);
        server("setblock -7 -60 7 air");
        // O dele nasce junto: a ajuda vai para o dele, e o beacon do cliente continua valendo, também depois de ele matar o seu
        board("Voidgloom Seraph IV", "Slay the boss!");
        server(tagged("enderman", "3.5 -60 2.5", "meu", ",Invulnerable:1b"));
        server(mark("3.5 -57.4 2.5", "☠ Voidgloom Seraph IV 71 Hits", "meu"));
        server(mark("3.5 -57.1 2.5", "Spawned by: " + me(), "meu"));
        for (int i = 0; i < 10 && !rows(FIGHT).contains("71 golpes"); i++) ctx.waitTicks(5);
        check(rows(FIGHT).contains("71 golpes"), "o boss dele vem primeiro: " + rows(FIGHT));
        server(headed("-6.5 -59.5 8.5", "{id:\"minecraft:beacon\"}", "voo"));
        shows(FIGHT, "no ar");
        server("kill @e[tag=voo]");
        server("setblock -7 -60 7 beacon");
        ctx.waitTicks(8);
        hit("0.5");
        shows(FIGHT, "42 golpes");
        check(rows(FIGHT).contains("label=Beacon"), "trocar de boss esqueceu o beacon: " + rows(FIGHT));
        hit("3.5");
        shows(FIGHT, "71 golpes");
        server("kill @e[tag=meu]");
        tell("NICE! SLAYER BOSS SLAIN!");
        ctx.waitTicks(6);
        check(rows(FIGHT).contains("label=Beacon"), "matar o dele esqueceu o beacon do cliente: " + rows(FIGHT));
        server("setblock -7 -60 7 air");
        board("Hub");
        for (int i = 0; i < 10 && !rows(FIGHT).contains("42 golpes"); i++) ctx.waitTicks(5);
        check(rows(FIGHT).contains("42 golpes"), "não voltou ao cliente: " + rows(FIGHT));
        // Desligada a opção, ou com o carry terminado, volta a ser o boss de outra pessoa
        ctx.runOnClient(mc -> cfg().slayerCarry = false);
        lacks("golpes");
        for (int i = 0; i < 24 && !rows(FIGHT).equals("[]"); i++) ctx.waitTicks(10);
        ctx.runOnClient(mc -> cfg().slayerCarry = true);
        shows(FIGHT, "42 golpes");
        ctx.runOnClient(mc -> cfg().carries.forEach(k -> k.done = k.asked));
        ctx.waitTicks(30);
        check(!rows(FIGHT).contains("golpes"), "carry terminado: " + rows(FIGHT));
        server("kill @e[tag=alvo]");
        // Blaze: a dica é a do que está mais perto, e os demônios de cada um valem
        ctx.runOnClient(mc -> cfg().carries.forEach(k -> k.done = 0));
        tab("Area: Crimson Isle");
        clientBoss("blaze", "0.5", "8.5", "☠ Inferno Demonlord III 45M❤", "Fulano");
        server(mark("0.5 -57.7 8.5", "ASHEN ♨5", "Fulano"));
        shows(FIGHT, "label=ASHEN");
        clientBoss("blaze", "2.5", "3.5", "☠ Inferno Demonlord III 45M❤", "Bia");
        server(mark("2.5 -57.7 3.5", "CRYSTAL ♨4", "Bia"));
        shows(FIGHT, "label=CRYSTAL");
        server("kill @e[tag=Bia]");
        server(tagged("wither_skeleton", "2.5 -60 4.5", "quazii", ""));
        server(mark("2.5 -57.4 4.5", "ⓆⓊⒶⓏⒾⒾ 10M❤", "quazii"));
        server(mark("2.5 -57.7 4.5", "SPIRIT ♨8", "quazii"));
        shows(FIGHT, "label=SPIRIT");
        ctx.runOnClient(mc -> cfg().carries.clear());
        fightOver();
        ok("luta: os bosses do carry");
    }

    /** Sem missão nenhuma, bater no boss de outra pessoa liga a ajuda nele. */
    private void friendBoss() {
        board("Hub");
        tab("Area: The End");
        server(tagged("enderman", "0.5 -60 3", "boss", ",Invulnerable:1b"));
        server(sign("0.5 -57.4 3", "☠ Voidgloom Seraph III 42 Hits"));
        server(sign("0.5 -57.1 3", "Spawned by: Fulano"));
        ctx.waitTicks(20);
        check(rows(FIGHT).equals("[]"), "ajudou sem o jogador ter batido: " + rows(FIGHT));
        ctx.runOnClient(mc -> { for (var e : mc.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.monster.EnderMan) mc.gameMode.attack(mc.player, e); });
        shows(FIGHT, "42 golpes");
        ctx.runOnClient(mc -> cfg().slayerHelp = false);
        lacks("golpes");
        ctx.runOnClient(mc -> cfg().slayerHelp = true);
        board("Voidgloom Seraph IV", "Slay the boss!");
        ctx.waitTicks(30);
        for (int i = 0; i < 9; i++) lacks("42 golpes"); // o dele nasceu: o do amigo deixa de valer, também depois do tempo do /nick
        // Com /nick a placa tem outro nome: vale o boss que nasceu junto com a luta
        board("Hub");
        ctx.waitTicks(30);
        board("Voidgloom Seraph IV", "Slay the boss!");
        server(tagged("enderman", "0.5 -60 7", "apelido", ""));
        server(sign("0.5 -57.4 7", "☠ Voidgloom Seraph IV 77 Hits"));
        server(sign("0.5 -57.1 7", "Spawned by: Apelido"));
        for (int i = 0; i < 20 && !rows(FIGHT).contains("77 golpes"); i++) ctx.waitTicks(5);
        check(rows(FIGHT).contains("77 golpes"), "o boss de quem usa /nick: " + rows(FIGHT));
        fightOver();
        ok("luta: o boss de um amigo");
    }

    /** Congela o jogo de propósito: o vigia tem de anotar em que função ele parou, no arquivo e sem o jogo andar. */
    private void frozen() {
        var file = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("logs/paivasky-travou.txt");
        java.util.function.Supplier<String> read = () -> {
            try { return java.nio.file.Files.exists(file) ? java.nio.file.Files.readString(file) : ""; } catch (java.io.IOException e) { throw new AssertionError(e); }
        };
        check(!read.get().contains("congelado"), "anotou sem o jogo congelar: " + read.get());
        String during = ctx.computeOnClient(mc -> {
            stuckOnPurpose();
            return read.get();
        });
        check(during.contains("O jogo está congelado há") && during.contains("stuckOnPurpose") && during.contains("Mods: "), "o vigia não anotou enquanto o jogo estava preso: " + during);
        ctx.waitTicks(30);
        check(read.get().contains("O jogo voltou depois de"), "não anotou a volta");
        int size = read.get().length();
        ctx.runOnClient(mc -> cfg().freezeReport = false);
        ctx.runOnClient(mc -> stuckOnPurpose());
        ctx.waitTicks(30);
        ctx.runOnClient(mc -> cfg().freezeReport = true);
        ctx.waitTicks(30);
        check(read.get().length() == size, "desligado, o vigia ainda anotou: " + read.get().substring(size));
        ok("vigia de congelamento");
    }

    private static void stuckOnPurpose() {
        try { Thread.sleep(8000); } catch (InterruptedException e) { throw new AssertionError(e); }
    }

    /** Uma sessão na Crimson Isle, com as mensagens de um jogo que parou lá: tudo junto, por mais de um minuto, sem o jogo prender. */
    private void crimsonLong(boolean all) {
        var last = new java.util.concurrent.atomic.AtomicLong(System.nanoTime());
        var worst = new java.util.concurrent.atomic.AtomicLong();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> last.set(System.nanoTime()));
        Thread render = ctx.computeOnClient(mc -> Thread.currentThread());
        Thread guard = new Thread(() -> {
            while (true) {
                try { Thread.sleep(250); } catch (InterruptedException e) { return; }
                long gap = (System.nanoTime() - last.get()) / 1_000_000;
                if (gap > worst.get()) worst.set(gap);
                if (gap > 2500) {
                    StringBuilder where = new StringBuilder("[TESTE] PRESO há " + gap + " ms:");
                    for (StackTraceElement e : render.getStackTrace()) where.append("\n    ").append(e);
                    System.out.println(where);
                }
            }
        }, "vigia");
        guard.setDaemon(true);
        guard.start();
        {
            if (all) ctx.runOnClient(mc -> {
                try {
                    for (var f : com.exemplo.paivapack.core.Config.class.getFields()) if (f.getType() == boolean.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) f.setBoolean(cfg(), true);
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
                mc.levelExtractor.allChanged();
            });
            board("⏣ Stronghold", "Purse: 1,234,567");
            tab("Area: Crimson Isle", "Faction Quests:", " ✖ Bladesoul", " ✖ Barbarian Duke X", " ✔ Lavahorse x3");
            server("fill -20 -61 4 20 -61 44 lava");
            server("fill -6 -61 6 6 -61 14 netherrack");
            server("setblock 3 -60 9 fire");
            server("time set night");
            for (int round = 0; round < 8; round++) {
                server("summon wither_skeleton 0 -60 9 {Tags:[\"alvo\"],Glowing:1b,CustomNameVisible:1b,CustomName:\"Bladesoul 50M❤\"}");
                server("summon pillager 3 -60 10 {Tags:[\"alvo\"],CustomNameVisible:1b,CustomName:\"Barbarian Duke X 70M❤\"}");
                for (int i = 0; i < 6; i++) {
                    server("summon blaze " + (i * 2 - 5) + " -59 12 {Tags:[\"alvo\"]}");
                    server("summon magma_cube " + (i * 2 - 5) + " -60 13 {Tags:[\"alvo\"],Size:" + i + "}");
                    server("summon armor_stand " + (i * 2 - 5) + " -59 11 {Tags:[\"alvo\"],Invisible:1b,CustomNameVisible:1b,CustomName:\"✧1,234,567✧\"}");
                }
                for (String line : CRIMSON_CHAT) tell(line);
                for (String p : List.of("flame", "lava", "large_smoke", "enchanted_hit", "crit", "explosion")) server("particle " + p + " 0 -58 10 3 2 3 0.1 300 force");
                server("playsound entity.wither.death master @a 0 -60 9");
                ctx.waitTicks(20);
                server("damage @e[tag=alvo,type=wither_skeleton,limit=1] 1");
                server("kill @e[tag=alvo]");
                ctx.waitTicks(25);
            }
            System.out.println("[TESTE] Crimson, " + (all ? "tudo ligado" : "padrão") + ": maior parada " + worst.get() + " ms");
            check(worst.get() < 2500, "o jogo prendeu por " + worst.get() + " ms");
        }
        ok("sessão longa na Crimson Isle");
    }

    private static final List<String> CRIMSON_CHAT = List.of(
            "Click here to view them!",
            "Click here to view them!",
            "HAPPY HOLIDAYS FROM HYPIXEL\nYou may claim today's Advent Calendar reward!\nClick here to claim!\n",
            "  ➤ You have reached your Hype limit! Add Hype to Prototype Lobby minigames by right-clicking with the Hype Diamond!",
            "[SbPv] New version found! (1.10.0 -> 1.10.1)",
            "[SbPv] Click to download.",
            "Your radio is weak. Find another enjoyer to boost it.",
            "HOLIDAYS! Temporarily earn 30% more skill AND dungeon experience!",
            "                  You have 1 unclaimed event reward!",
            "                     >>> CLICK HERE to claim! <<<",
            "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬",
            "                            BLADESOUL DOWN!",
            "                [VIP] Jogador13 dealt the final blow.",
            "          1st Damager - [VIP] Jogador13 - 50,133,144",
            "                 Your Damage: 50,133,144 (Position #1)",
            "                           Runecrafting: +404 XP",
            "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬",
            "Your flare disappeared because you were too far away!",
            " ☠ Jogador10 was eaten by Aranya with help from Jogador8.",
            " ☠ Jogador10 was killed by Ragnarok.",
            " ☠ Jogador9 was killed by Ragnarok.",
            " ☠ Jogador8 was eaten by Aranya with help from Jogador10.",
            "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬",
            "                       BARBARIAN DUKE X DOWN!",
            "                [VIP] Jogador13 dealt the final blow.",
            "          1st Damager - [VIP] Jogador13 - 66,811,307",
            "                 Your Damage: 66,811,307 (Position #1)",
            "                           Runecrafting: +445 XP",
            "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬",
            "Your flare disappeared because you were too far away!",
            "Your radio signal is strong!",
            "Your radio is weak. Find another enjoyer to boost it.",
            " ☠ Jogador9 was killed by Ragnarok.",
            " ☠ Jogador9 was killed by Ragnarok.",
            "New day! Your Sky Mall buff changed!",
            "New buff: Gain +15% more Powder while mining.",
            "You can disable this messaging by toggling Sky Mall in your /hotm!");

    private void nether() {
        tab("Area: Crimson Isle");
        ctx.waitTicks(20);
        tell("BLADESOUL DOWN!");
        ctx.waitTicks(12);
        check(rows("crimson").contains("Bladesoul"), "minibosses: " + rows("crimson"));
        tell("     Test of Mastery OBJECTIVES");
        server("setblock 0 -58 7 lime_wool");
        seen("dojo", 0x9BE8BF, 200);
        tell("     CHALLENGE COMPLETED");
        server("setblock 0 -58 7 air");
        tab("Area: Kuudra");
        ctx.waitTicks(20);
        server("setblock 0 -61 0 yellow_terracotta");
        ctx.waitTicks(10);
        alert("Saia daí");
        server("setblock 0 -61 0 grass_block");
        ok("Crimson Isle, dojo e Kuudra");
    }

    private static ItemStack tagged(ItemStack item, java.util.function.Consumer<CompoundTag> change) {
        net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA, item, change);
        return item;
    }

    private void hold(ItemStack item) {
        ctx.runOnClient(mc -> {
            mc.player.getInventory().setItem(0, item);
            mc.player.getInventory().setSelectedSlot(0);
        });
        ctx.waitTicks(16);
    }

    private static long tickAt;
    private static final List<Long> frames = new ArrayList<>();

    /** Quanto tempo do processador o pacote gasta por quadro: a mesma cena com tudo desligado, como sai de fábrica e com tudo ligado. */
    private void weight() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(mc -> tickAt = System.nanoTime());
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(net.minecraft.resources.Identifier.parse("paivapack-test:relogio"), (g, d) -> {
            if (tickAt != 0) frames.add(System.nanoTime() - tickAt);
            tickAt = 0;
        });
        server("time set noon");
        server("tp @a 0.5 -60 0.5 0 5");
        for (int i = 0; i < 60; i++) {
            server("summon zombie " + (i % 12 - 6) + ".5 -60 " + (i / 12 * 2 + 5) + ".5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"peso\"]}");
            server(sign((i % 12 - 6) + ".5 -58 " + (i / 12 * 2 + 5) + ".5", (i % 3 == 0 ? "✯ " : "") + "Zombie Knight 1,000/1,000❤"));
        }
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(true));
        scene("masmorra", () -> {
            board("The Catacombs (F7)", "Cleared: 50% (150)");
            tab("Dungeon: Catacombs", " Time Elapsed: 05m 12s", "Team Deaths: 0", " Secrets Found: 40.0%", " Crypts: 5", " Completed Rooms: 18", "Puzzles: (0)");
        });
        scene("minas", () -> {
            board("Dwarven Mines");
            tab("Area: Dwarven Mines", "Commissions:", " Royal Mines Titanium: 40%", " Goblin Slayer: 10%", "Powders:", " Mithril: 1,234,567", " Gemstone: 1,234");
        });
        ok("peso medido");
    }

    private void scene(String name, Runnable setup) {
        setup.run();
        ctx.waitTicks(40);
        String[] modes = {"desligado", "fabrica", "tudo"};
        List<List<Long>> times = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (int round = 0; round < 4; round++) for (int k = 0; k < 3; k++) {
            int mode = (k + round) % 3;
            ctx.runOnClient(mc -> options(mode));
            ctx.waitTicks(20);
            ctx.runOnClient(mc -> frames.clear());
            ctx.waitTicks(30);
            ctx.runOnClient(mc -> times.get(mode).addAll(frames));
        }
        for (int mode = 0; mode < 3; mode++) {
            List<Long> t = times.get(mode).stream().sorted().toList();
            System.out.printf(java.util.Locale.ROOT, "[TESTE] PESO %s %s: %d quadros, mediana %.3f ms, p95 %.3f ms%n", name, modes[mode], t.size(),
                    t.get(t.size() / 2) / 1e6, t.get(t.size() * 95 / 100) / 1e6);
        }
    }

    private boolean headShown() {
        return is(mc -> {
            var state = mc.getEntityRenderDispatcher().getRenderer(mc.player).createRenderState(mc.player, 1);
            return ((net.minecraft.client.renderer.entity.state.LivingEntityRenderState) state).wornHeadType != null;
        });
    }

    /** O modo desempenho fica desligado nos três: ele tira trabalho do jogo e esconderia o custo do resto. */
    private static void options(int mode) {
        Config factory = new Config();
        java.util.Set<String> light = java.util.Set.of("lightVideo", "fewerParticles", "hidePlayers", "hideEntities", "hideBlocks", "noWeather", "noGlint", "saveInBackground", "skipBehindWalls", "stillStands", "lowWorld", "tinyWorld",
                "minVideo", "noParticles", "noAmbient", "stillTextures", "noSky", "hideNames", "plainPlayers", "hideDamage", "skyClock", "noHypixelTextures", "darkMode");
        for (java.lang.reflect.Field f : Config.class.getFields()) {
            if (f.getType() != boolean.class || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            try {
                f.setBoolean(cfg(), !light.contains(f.getName()) && (mode == 2 || mode == 1 && f.getBoolean(factory) && !f.getName().equals("eggHunt")));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private void around() {
        tab("Area: The Park", "Rain: 4m 10s");
        server(sign("2.5 -59 4.5", "Overflux 24s"));
        server(sign("-2.5 -59 4.5", "Remaining: 1m 30s"));
        ctx.waitTicks(20);
        row("efeitos", "Overflux", "0:24");
        row("efeitos", "Totem of Corruption", "1:30");
        tell("A massive Titanoboa surfaces. It's body stretches as far as the eye can see.");
        check(lastChat().contains("[Chamar o grupo]"), "chamar o grupo: " + lastChat());
        for (int i = 0; i < 10; i++) server(sign((i - 5) + ".5 -58 8.5", "[Lv4] Sea Walker 1,500/1,500❤"));
        ctx.waitTicks(20);
        alert("10 criaturas por perto");
        check(rows("pesca").contains("Por perto") && rows("pesca").contains("4m 10s"), "pesca: " + rows("pesca"));
        shots("pesca-por-perto");
        server("kill @e[type=armor_stand]");
        ctx.runOnClient(mc -> cfg().dwarvenMap = true);
        tab("Area: Dwarven Mines");
        server("tp @a 60.5 -60 -14.5 90 10");
        ctx.waitTicks(25);
        check(rows("dwarven").contains("Royal Mines"), "mapa das Dwarven: " + rows("dwarven"));
        shots("mapa-dwarven");
        tab("Area: Crystal Hollows");
        board("⏣ Lost Precursor City");
        ctx.runOnClient(mc -> mc.player.getInventory().setItem(4, real(Items.PLAYER_HEAD, "FTX 3070", "FTX_3070", 1)));
        ctx.waitTicks(25);
        check(rows("pecas").contains("Synthetic Heart") && !rows("pecas").contains("FTX 3070"), "peças: " + rows("pecas"));
        board("The Catacombs (F7)", "Cleared: 50% (150)");
        tab("Dungeon: Catacombs");
        ctx.waitTicks(25);
        tell("RIGHT CLICK on a WITHER door to open it. This key can only be used to open 1 door!");
        alert("Chave: abra a próxima porta");
        ok("orbe, criaturas, mapas, peças e avisos da dungeon");
    }

    private void looks() {
        board("Hub");
        tab("Area: Hub");
        server("tp @a 0.5 -60 0.5 0 20");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"COAL\":{\"quick_status\":{\"sellPrice\":2}}}}", "{}")));
        chest("Mining Sack", Map.of(10, lore(real(Items.COAL, "Coal", "COAL", 1), "Stored: 28,183/60.5k")));
        check(is(mc -> com.exemplo.paivapack.inventory.ChestValue.shown().equals("Vale 56.4k")), "saco: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ChestValue.shown()));
        esc();
        server("fill -3 -61 4 3 -61 8 lava");
        server("summon item 0.5 -59 3.5 {Item:{id:diamond},CustomName:\"Gema\",CustomNameVisible:1b,NoGravity:1b,PickupDelay:32767,Motion:[0d,0d,0d]}");
        server(sign("2.5 -59 3.5", "[Lv100] Ana's Bat"));
        server("bossbar add topo \"Objetivo\"");
        server("bossbar set topo players @a");
        ctx.waitTicks(20);
        int before = pixels("aparencia-antes", 0xFFFFFF);
        ctx.runOnClient(mc -> {
            Config c = cfg();
            c.lavaAsWater = c.bigItems = c.bigHeads = c.hideBossBar = c.petNames = c.masterStars = true;
            c.chatWords.add(new Alias("Ana", "&6Bia"));
            mc.levelExtractor.allChanged();
        });
        ctx.waitTicks(40);
        check(is(mc -> {
            for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
                if (e.hasCustomName() && e.getCustomName().getString().contains("Bat")) return com.exemplo.paivapack.world.PetTags.hides(e);
            }
            return false;
        }), "o nome do pet não foi escondido");
        pixels("aparencia-depois", 0xFFFFFF);
        tell("oi Ana, tudo bem?");
        shots("cores-no-chat");
        chest("Large Chest", Map.of(10, named(Items.PLAYER_HEAD, "Cabeça"), 11, lore(named(Items.IRON_SWORD, "Heroic Hyperion ✪✪✪✪✪➌"), "Damage: +260", "(3/10) Pet Candy Used")));
        check(!tooltip(11).contains("➌") && tooltip(11).contains("✪✪✪✪✪") && !tooltip(11).contains("Candy"), "estrelas: " + tooltip(11));
        shots("cabecas");
        esc();
        server("item replace entity @a armor.head with player_head");
        ctx.waitTicks(10);
        check(headShown(), "o teste precisa de um capacete à vista");
        ctx.runOnClient(mc -> cfg().hideArmor = true);
        check(!headShown(), "o capacete continuou aparecendo");
        server("bossbar remove topo");
        ok("aparência");
    }

    private void digging() {
        tab("Area: Crystal Hollows");
        hold(lore(tagged(real(Items.PRISMARINE_SHARD, "Ruby Drill TX-15", "GEMSTONE_DRILL_1", 1), t -> t.putInt("drill_fuel", 1800)), "Fuel: 1,800/3k"));
        row("ferramenta", "Combustível", "1.8k");
        tell("You uncovered a treasure chest!");
        server("setblock 0 -60 4 chest");
        ctx.waitTicks(10);
        for (int i = 0; i < 6; i++) {
            sparks(net.minecraft.core.particles.ParticleTypes.CRIT, 0.7, -59.4, 4.0, 1, 0, 0, 0, 0);
            ctx.waitTick();
        }
        int dot = pixels("ponto-da-trava", 0x9BE8BF);
        check(dot > 5, "o ponto da trava não apareceu: " + dot);
        seen("trava-do-bau", 0xFFD58A, 200);
        tell("  CHEST LOCKPICKED ");
        tell("    ❤ Flawed Ruby Gemstone x4");
        tell("    Oil Barrel x2");
        ctx.waitTicks(10);
        row("tesouros", "Flawed Ruby Gemstone", "4");
        server("setblock 0 -60 4 air");
        // Duas linhas que se cruzam no bloco 20 -50 40
        hold(real(Items.COMPASS, "Wishing Compass", "WISHING_COMPASS", 1));
        compassFrom(0.5, 0.5);
        compassFrom(-15.5, 5.5);
        alert("Lugar achado");
        shots("wishing-compass");
        tab("Area: Dwarven Mines");
        server("tp @a 0.5 -60 0.5 0 10");
        ctx.waitTicks(25);
        server("setblock 1 -59 4 polished_diorite");
        ctx.waitTicks(10);
        alert("Titânio");
        seen("titanio", 0xDDE6F0, 150);
        server("setblock 1 -59 4 air");
        ctx.runOnClient(mc -> cfg().mineEventRoute = false); // a linha até ele traz outro aviso logo em seguida
        tell("      RAFFLE STARTED!");
        tell("            Go to Royal Palace (or talk to Garry)"); // o aviso espera o lugar
        ctx.waitTicks(12);
        alert("Raffle começou");
        ctx.runOnClient(mc -> cfg().mineEventRoute = true);
        ItemStack bone = named(Items.STAINED_GLASS_PANE.white(), "Fossil");
        ItemStack dirt = lore(named(Items.STAINED_GLASS_PANE.brown(), "Dirt"), "Chisel Charges Remaining: 9", "Fossil Excavation Progress: 12.5%");
        Map<Integer, ItemStack> dig = new HashMap<>();
        for (int i = 0; i < 54; i++) dig.put(i, dirt);
        dig.put(22, bone);
        chest("Fossil Excavator", dig);
        check(is(mc -> "Tusk".equals(com.exemplo.paivapack.inventory.MenuNotes.fossil())), "fóssil: " + marks());
        shots("fossil");
        esc();
        ok("mineração");
    }

    private void compassFrom(double x, double z) {
        server("tp @a " + x + " -60 " + z + " 0 -20");
        ctx.waitTicks(6);
        ctx.getInput().pressKey(o -> o.keyUse);
        ctx.waitTicks(3);
        double[] from = {x, -58.38, z};
        double[] way = {20.5 - x, -49.5 + 58.38, 40.5 - z};
        double far = Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]);
        for (int i = 1; i <= 25; i++) {
            double d = i * 0.6 / far;
            sparks(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, from[0] + way[0] * d, from[1] + way[1] * d, from[2] + way[2] * d, 1, 0, 0, 0, 0);
            if (i % 5 == 0) ctx.waitTick();
        }
        ctx.waitTicks(5);
    }

    private void garden() {
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"CARROT_ITEM\":{\"quick_status\":{\"sellPrice\":5}},\"ENCHANTED_POTATO\":{\"quick_status\":{\"sellPrice\":500}},"
                + "\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1200}},\"COBBLESTONE\":{\"quick_status\":{\"sellPrice\":3}}}}", "{\"HYPERION\":900000000}")));
        tab("Area: Garden", "Visitors: (2)", " Librarian", " Jack", "Pests:", " Alive: 1", " Plots: 4", " Cooldown: 1m 20s", "Composter:", " Time Left: 3h 2m");
        for (int i = 0; i < 9; i++) {
            long count = 10_000 + i * 60L;
            ctx.runOnClient(mc -> mc.player.getInventory().setItem(0, tagged(real(Items.GOLDEN_HOE, "Carrot Hoe", "THEORETICAL_HOE_CARROT_3", 1), t -> t.putLong("farmed_cultivating", count))));
            ctx.waitTicks(16);
        }
        check(rows("colheita").contains("Moedas por hora"), "colheita: " + rows("colheita"));
        row("garden", "Pragas", "1  lote 4");
        tell("GROSS! A ൠ Pest has appeared in Plot - 4!");
        alert("Praga no lote 4");
        chest("Librarian", Map.of(13, lore(named(Items.PLAYER_HEAD, "Librarian"), "Times Visited: 3"),
                29, lore(named(Items.EMERALD, "Accept Offer"), "Items Required:", " Enchanted Potato x12", "", "Rewards:")));
        esc();
        ctx.waitTicks(10);
        row("visitantes", "Enchanted Potato", "0/12");
        row("visitantes", "Falta comprar", "6k");
        shots("garden");
        tell("[NPC] Trevor: You can find your ENDANGERED animal near the Desert Settlement.");
        server("summon rabbit 0.5 -60 6.5 {NoAI:1b,Silent:1b,Tags:[\"alvo\"]}");
        server(sign("0.5 -59 6.5", "[Lv10] Endangered Rabbit 1,000/1,000❤"));
        seen("trapper", 0x9BE8BF, 100);
        server("kill @e[tag=alvo]");
        tell("[NPC] Treasure Hunter: I saw some treasure by a cow skull near the village.");
        server("fill 3 -60 5 5 -60 5 stone");
        server("tp @a 4.5 -60 1.5 0 17");
        hold(real(Items.BLAZE_ROD, "Builder's Wand", "BUILDERS_WAND", 1));
        seen("varinha", 0x9BE8BF, 100);
        server("fill 3 -60 5 5 -60 5 air");
        ok("fazenda");
    }

    private void notes() {
        tab("Area: The Mist", "Bestiary:", " Ghost 21: 29,614/40,000", " Bat 5: MAX");
        ctx.runOnClient(mc -> {
            cfg().bestiaryPanel = true;
            cfg().valueList = true;
        });
        ctx.waitTicks(20);
        row("bestiario", "Ghost 21", "10.3k faltam");
        board("Bingo");
        ctx.waitTicks(15);
        chest("Bingo Card", Map.of(10, lore(named(Items.PAPER, "Reach Combat 12"), "Personal Goal", "", "Reach level 12"),
                11, lore(named(Items.PAPER, "Collect Wheat"), "Community Goal", "", "Collect", "  Top 5%"),
                12, lore(named(Items.PAPER, "Feito"), "Personal Goal", "", "GOAL REACHED")));
        shots("cartela");
        esc();
        ctx.waitTicks(10);
        check(rows("bingo").contains("Reach Combat 12") && rows("bingo").contains("Top 5%") && !rows("bingo").contains("Feito"), "bingo: " + rows("bingo"));
        board("Hub");
        chest("Large Chest", Map.of(9, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 64), 10, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1)));
        check(is(mc -> com.exemplo.paivapack.inventory.ChestValue.top().equals("Hyperion")), "lista de valores");
        shots("lista-de-valores");
        esc();
        check(!is(mc -> com.exemplo.paivapack.inventory.ChestValue.listing()), "com o baú fechado, a lista ainda escondia os painéis");
        ctx.takeScreenshot("paineis-de-volta");
        chest("Cobblestone Minion XI", Map.of(19, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), 21, real(Items.COBBLESTONE, "Cobblestone", "COBBLESTONE", 64)));
        check(is(mc -> com.exemplo.paivapack.inventory.ChestValue.shown().equals("Vale 192")), "minion: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ChestValue.shown()));
        esc();
        hold(tagged(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), t -> {
            var scrolls = new net.minecraft.nbt.ListTag();
            scrolls.add(net.minecraft.nbt.StringTag.valueOf("WITHER_SHIELD_SCROLL"));
            t.put("ability_scroll", scrolls);
        }));
        ctx.getInput().pressKey(o -> o.keyUse);
        ctx.waitTicks(8);
        check(rows("shield").contains("Wither Shield"), "Wither Shield: " + rows("shield"));
        ok("bestiário, bingo, valores e Wither Shield");
    }

    private void sparks(net.minecraft.core.particles.ParticleOptions what, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        world.getServer().runOnServer(s -> s.overworld().sendParticles(what, x, y, z, count, dx, dy, dz, speed));
    }

    private void diana() {
        var types = net.minecraft.core.particles.ParticleTypes.CRIT;
        server("time set noon");
        server("tp @a 0.5 -60 0.5 0 10");
        board("Hub");
        tab("Area: Hub");
        ctx.runOnClient(mc -> mc.player.getInventory().setItem(0, real(Items.GOLDEN_SHOVEL, "Ancestral Spade", "ANCESTRAL_SPADE", 1)));
        ctx.waitTicks(20);
        sparks(types, 2.5, -60, 6.5, 3, 0.5, 0.1, 0.5, 0.01);
        sparks(net.minecraft.core.particles.ParticleTypes.ENCHANT, 2.5, -60, 6.5, 5, 0.5, 0.4, 0.5, 0.05);
        seen("diana-buraco", 0xFF8A8A, 200);
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
        ctx.getInput().pressKey(o -> o.keyUse);
        ctx.waitTicks(2);
        // Olhar reto: o primeiro ponto de controle fica a 5 blocos, um pouco para cima; o fim da curva é o bloco 6 -61 24
        double[][] p = {{0.5, -58, 0.5}, {0.5, -55, 4.5}, {6.5, -40, 24.5}, {6.5, -60, 24.5}};
        for (int i = 0; i < 10; i++) {
            double t = i / 30.0;
            double u = 1 - t;
            double[] at = new double[3];
            for (int a = 0; a < 3; a++) at[a] = u * u * u * p[0][a] + 3 * u * u * t * p[1][a] + 3 * u * t * t * p[2][a] + t * t * t * p[3][a];
            sparks(net.minecraft.core.particles.ParticleTypes.DRIPPING_LAVA, at[0], at[1], at[2], 2, 0, 0, 0, -0.5);
            ctx.waitTick();
        }
        seen("diana-proximo", 0xFFD58A, 60);
        shots("diana");
        tell("You dug out a Griffin Burrow! (1/8)");
        tell("Wow! You dug out 5,000 coins!");
        tell("Which of these is NOT a pet?");
        tell("   A) Bee");
        tell("   B) Slime");
        check(lastChat().contains("Esfinge: Slime") && lastChat().contains("[Responder B]"), "Esfinge: " + lastChat());
        tell("Oh! You dug out a Minos Inquisitor!");
        alert("Minos Inquisitor!");
        ctx.waitTicks(10);
        check(rows("diana").contains("Lucro") && rows("diana").contains("5k"), "lucro da Diana: " + rows("diana"));
        ctx.takeScreenshot("diana-painel");
        check(rows("diana").contains("Buracos"), "painel da Diana: " + rows("diana"));
        ok("Diana");
    }

    private void etherwarp() {
        ctx.runOnClient(mc -> {
            ItemStack sword = real(Items.DIAMOND_SHOVEL, "Aspect of the Void", "ASPECT_OF_THE_VOID", 1);
            net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, sword, tag -> tag.putInt("ethermerge", 1));
            mc.player.getInventory().setItem(0, sword);
        });
        server("tp @a 0.5 -60 0.5 0 25");
        ctx.getInput().holdKey(o -> o.keyShift);
        ctx.waitTicks(10);
        seen("etherwarp", 0x9BE8BF, 100);
        ctx.getInput().releaseKey(o -> o.keyShift);
        ok("Etherwarp");
    }

    /** Mensagens coloridas, como as do servidor. */
    private void told(String... texts) {
        world.getServer().runOnServer(s -> {
            for (String text : texts) for (var p : s.getPlayerList().getPlayers()) p.sendSystemMessage(com.exemplo.paivapack.world.Texts.clean(Component.literal(text.replace('&', '§'))));
        });
        ctx.waitTicks(4);
    }

    private void chatAt(double[] at, String what) {
        check(at != null, "não achei no chat: " + what);
        double scale = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        ctx.getInput().setCursorPos(at[0] * scale, at[1] * scale);
        ctx.waitTicks(2);
    }

    private void chatTap(String name) {
        ctx.waitTicks(2);
        chatAt(ctx.computeOnClient(mc -> ChatView.spot(name)), name);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
    }

    /** Clica no trecho de uma mensagem do chat aberto. */
    private void chatPiece(String text) {
        ctx.waitTicks(2);
        chatAt(ctx.computeOnClient(mc -> ChatView.piece(text)), text);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
    }

    private void seesInChat(String... texts) {
        ctx.waitTicks(2);
        List<String> now = ctx.computeOnClient(mc -> ChatView.visible());
        check(now.equals(List.of(texts)), "no chat: " + now);
    }

    private void newChat() {
        board("Hub");
        tab("Area: Hub");
        server("time set noon");
        ctx.waitTicks(20);
        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        // Um contador grande demais, vindo de fora, é só texto
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().forEach(p -> p.sendSystemMessage(Component.literal("oi")
                .append(Component.literal(" [99999999999999999999x]").withColor(0xC77DFF)))));
        ctx.waitTicks(4);
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(3);
        chatTap("tab:PRIVATE");
        ctx.getInput().typeChars("segredo");
        press(GLFW.GLFW_KEY_ENTER);
        check(ctx.computeOnClient(mc -> stored(mc)).indexOf("segredo") < 0, "sem ninguém escolhido, a mensagem privada foi para o chat público");
        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(3);
        chatTap("tab:ALL");
        press(GLFW.GLFW_KEY_ESCAPE);
        told("&9▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬", "                           &6&lBem-vindo ao Hub", "&9▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬",
                "&8[&e235&8] &b[MVP&c+&b] Marina&f: alguém animado para uma F7 agora? falta mago e tanque", "&8[&a88&8] &a[VIP] Tobias&f: eu vou",
                "&9Party &8> &b[MVP&c+&b] Marina&f: entra aí", "&9Party &8> &b[MVP&c+&b] Marina&f: já abri a dungeon", "&9Party &8> &7" + me + "&f: tô indo",
                "&2Guild &8> &6[MVP&2++&6] Corvo &e[Oficial]&f: quem tem Hyperion ✪✪✪✪✪ pra emprestar? ❤ ☠",
                "&dFrom &b[MVP&c+&b] Marina&7: &7" + me + ", trouxe as pérolas?", "&6&lRARE DROP! &9Warden Heart &b(+254% ✯ Magic Find)");
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().forEach(p -> p.sendSystemMessage(Component.literal("Tobias convidou você para a party. ").withStyle(net.minecraft.ChatFormatting.YELLOW)
                .append(Component.literal("[Entrar]").withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(net.minecraft.ChatFormatting.GREEN).withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand("/list")))))));
        ctx.waitTicks(4);
        told("&aAviso repetido", "&aAviso repetido", "&aAviso repetido");
        settle(500);
        shots("chat-novo-fechado");

        ctx.getInput().resizeWindow(1920, 1080);
        ctx.getInput().pressKey(o -> o.keyChat);
        settle(600);
        ctx.getInput().setCursorPos(1500, 200);
        shots("chat-novo-aberto");
        ctx.getInput().resizeWindow(1920, 1080);
        sent.clear();
        chatPiece("[Entrar]");
        ctx.waitTicks(5);
        // O jogo manda o comando de um clique por outro caminho, que o teste não escuta: vale a resposta do servidor
        check(ctx.computeOnClient(mc -> heard(mc).getFirst()).contains(me), "o botão da mensagem não rodou o comando: " + ctx.computeOnClient(mc -> heard(mc).getFirst()));
        if (is(mc -> mc.gui.screen() == null)) ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(3);
        // Onde o chat do jogo teria o botão não há nada para clicar
        String kept = ctx.computeOnClient(mc -> stored(mc));
        for (int y = 40; y < 200; y += 4) for (int x = 330; x < 460; x += 60) {
            int down = y;
            int right = x;
            int[] at = ctx.computeOnClient(mc -> new int[] {right - 120, mc.getWindow().getGuiScaledHeight() - down});
            if (is(mc -> ChatView.idle(at[0], at[1]))) clickAt(at[0], at[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
        }
        ctx.waitTicks(5);
        check(ctx.computeOnClient(mc -> stored(mc)).equals(kept), "um clique no vazio rodou um comando");

        if (is(mc -> mc.gui.screen() == null)) ctx.getInput().pressKey(o -> o.keyChat);
        chatTap("tab:PARTY");
        seesInChat("Party > " + me + ": tô indo", "Party > [MVP+] Marina: já abri a dungeon", "Party > [MVP+] Marina: entra aí");
        ctx.getInput().typeChars("cheguei");
        shots("chat-novo-party");
        ctx.getInput().resizeWindow(1920, 1080);
        sent.clear();
        press(GLFW.GLFW_KEY_ENTER);
        check(sent.equals(List.of("pc cheguei")), "a aba da party mandou " + sent);

        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(3);
        chatTap("tab:PRIVATE");
        ctx.getInput().typeChars("sim");
        sent.clear();
        press(GLFW.GLFW_KEY_ENTER);
        check(sent.equals(List.of("msg Marina sim")), "a aba privada mandou " + sent);

        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(3);
        chatTap("tab:ALL");
        ctx.getInput().holdControl();
        ctx.getInput().pressKey(GLFW.GLFW_KEY_F);
        ctx.getInput().releaseControl();
        ctx.getInput().typeChars("f7");
        seesInChat("[235] [MVP+] Marina: alguém animado para uma F7 agora? falta mago e tanque");
        chatAt(ctx.computeOnClient(mc -> ChatView.line("animado")), "animado");
        shots("chat-novo-busca");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(4);
        chatAt(ctx.computeOnClient(mc -> ChatView.line("animado")), "animado");
        chatTap("copy");
        check(is(mc -> mc.keyboardHandler.getClipboard().equals("alguém animado para uma F7 agora? falta mago e tanque")), "copiou: " + ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard()));
        press(GLFW.GLFW_KEY_ESCAPE);
        check(is(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen), "Esc na busca fechou o chat inteiro");

        // Com outra mensagem em cima, os botões não podem fugir do mouse
        chatAt(ctx.computeOnClient(mc -> ChatView.line("já abri a dungeon")), "já abri a dungeon");
        chatTap("copy");
        check(is(mc -> mc.keyboardHandler.getClipboard().equals("já abri a dungeon")), "os botões fugiram: " + ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard()));

        String[] many = new String[60];
        for (int i = 0; i < many.length; i++) many[i] = "&7linha número " + i;
        told(many);
        for (int i = 0; i < 6; i++) ctx.getInput().scroll(1);
        settle(300);
        told("&achegou outra");
        settle(200);
        check(is(mc -> ChatView.spot("late") != null), "lendo mais acima, faltou o aviso de mensagem nova");
        shots("chat-novo-rolado");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(4);
        chatTap("late");
        settle(500);
        check(is(mc -> ChatView.spot("late") == null), "o aviso de mensagem nova não levou ao fim");

        int wide = ctx.computeOnClient(mc -> cfg().chatWide);
        chatAt(ctx.computeOnClient(mc -> ChatView.spot("size")), "size");
        ctx.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTick();
        ctx.getInput().setCursorPos(860, 300);
        ctx.waitTicks(2);
        ctx.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(2);
        check(is(mc -> cfg().chatWide > wide), "arrastar o canto não mudou o tamanho: " + ctx.computeOnClient(mc -> cfg().chatWide));
        ctx.getInput().typeChars("/ga");
        settle(300);
        press(GLFW.GLFW_KEY_TAB);
        check(is(mc -> ChatView.spot("suggestion:0") != null), "as sugestões de comando não apareceram");
        ctx.takeScreenshot("chat-novo-comando-1080"); // mudar o tamanho da janela fecha as sugestões
        chatTap("suggestion:1");
        String typed = ctx.computeOnClient(mc -> ((com.exemplo.paivapack.chat.ChatTyping) mc.gui.screen()).paivapack$input().getValue());
        check(typed.startsWith("/gamerule"), "clicar na sugestão escreveu " + typed);
        ctx.getInput().setCursorPos(300, 700);
        ctx.waitTicks(3);
        ctx.getInput().holdControl();
        for (int i = 0; i < 5; i++) ctx.getInput().scroll(1);
        ctx.getInput().releaseControl();
        ctx.waitTicks(3);
        check(is(mc -> cfg().chatSize == 1.6), "Ctrl e a roda não mudaram a letra: " + ctx.computeOnClient(mc -> cfg().chatSize));
        shots("chat-novo-letra-grande");
        ctx.runOnClient(mc -> cfg().chatSize = 1.1);
        press(GLFW.GLFW_KEY_ESCAPE);
        if (is(mc -> mc.gui.screen() != null)) esc();
        ctx.runOnClient(mc -> {
            cfg().chatWide = 620;
            cfg().chatTall = 460;
        });
        // Com a imagem das letras cheia, o chat parado não pode ficar com letras faltando
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        StringBuilder all = new StringBuilder();
        for (char c = '!'; c < 0x17F; c++) if (Character.isLetterOrDigit(c) || c < 127 && c != '&') all.append(c).append(c % 20 == 0 ? " " : "");
        String letters = all.toString();
        int images = ctx.computeOnClient(mc -> com.exemplo.paivapack.paint.Atlas.generation());
        for (int size = 8; size <= 20; size++) {
            double next = size / 10.0;
            ctx.runOnClient(mc -> cfg().chatSize = next);
            told("&f" + letters + size, "&l" + letters + size);
            for (int i = 0; i < 6; i++) {
                ctx.waitTick();
            }
            int broken = ctx.computeOnClient(mc -> com.exemplo.paivapack.paint.Atlas.broken());
            check(broken == 0, "letras de uma imagem já limpa, " + broken + " vezes, no tamanho " + next);
        }
        shots("chat-novo-letras");
        ctx.runOnClient(mc -> cfg().chatSize = 1.1);
        check(is(mc -> com.exemplo.paivapack.paint.Atlas.generation() > images), "a imagem das letras não encheu: o teste não prova nada");
        ok("chat novo");
    }

    private void zealots() {
        board("The End");
        tab("Area: The End", "Protector: Disturbed");
        ctx.waitTicks(25);
        alert("Protector: fase 3 de 5");
        for (int i = 0; i < 3; i++) {
            server("summon enderman " + (i * 2) + ".5 -60 8.5 {NoAI:1b,Silent:1b,Tags:[\"z" + i + "\"]}");
            server(sign(i * 2 + ".5 -57 8.5", "[Lv55] Zealot 13,000/13,000❤"));
        }
        ctx.waitTicks(15);
        server("kill @e[tag=z0]");
        bar("+40 Combat (1,040/50,000)");
        ctx.waitTicks(40);
        row("end", "Zealots", "1");
        row("end", "Sua parte no Protector", "1/100");
        server("kill @e[tag=z1]");
        ctx.waitTicks(60);
        row("end", "Zealots", "1"); // sem XP, foi de outro jogador
        server("kill @e[tag=z2]");
        bar("+40 Combat (1,080/50,000)");
        ctx.waitTicks(40);
        row("end", "Zealots", "2");
        shots("zealots");
        tab("Area: The End", "Protector: Awakening");
        ctx.waitTicks(20);
        alert("Protector: fase 4 de 5");
        server("kill @e[tag=!fica,type=armor_stand]");
        ok("zealots e fase do Protector");
    }

    private void runScreens() {
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(15);
        command("/corrida");
        settle(600);
        shots("corrida-vazia");
        esc();
        ctx.runOnClient(mc -> {
            var log = com.exemplo.paivapack.world.RunCoach.log();
            long when = System.currentTimeMillis() - 8 * 3_600_000L;
            int[] times = {412, 398, 431, 377, 385, 362, 390, 371};
            for (int i = 0; i < times.length; i++) {
                var run = new com.exemplo.paivapack.core.RunLog.Run();
                run.floor = i == 2 ? "M5" : "F7";
                run.when = when + i * 700_000L;
                run.time = times[i] * 1000L;
                run.score = i % 3 == 0 ? 296 : 305;
                run.skill = i % 3 == 0 ? 91 : 100;
                run.explore = 100;
                run.speed = 98;
                run.bonus = 7;
                run.deaths = i % 3 == 0 ? 2 : 0;
                run.crypts = 5;
                run.secrets = i % 3 == 0 ? 92 : 100;
                run.xp = 28_400;
                long left = run.time;
                for (String part : new String[] {"blood", "portal", "maxor", "storm", "goldor", "end"}) {
                    long took = left / 4;
                    run.parts.put(part, took + i * 1300L);
                    left -= took;
                }
                run.rooms.add(new com.exemplo.paivapack.core.RunLog.Visit("Admin-4", 52_000, 3, 4));
                run.rooms.add(new com.exemplo.paivapack.core.RunLog.Visit("Waterfall-7", 38_000, 7, 7));
                run.rooms.add(new com.exemplo.paivapack.core.RunLog.Visit("Mines-6", 21_000, 4, 6));
                if (i % 3 == 0) run.falls.add(new com.exemplo.paivapack.core.RunLog.Fall(mc.getUser().getName(), "Shadow Assassin", 95_000));
                log.add(run);
            }
            com.exemplo.paivapack.Notes.book().set("cata.xp", 210_000_000L);
        });
        command("/corrida");
        settle(700);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.RunScreen), "o /corrida não abriu");
        shots("corrida-ultima");
        for (String page : new String[] {"1", "2", "3", "4"}) {
            tap("page:" + page);
            settle(700);
            shots("corrida-" + page);
        }
        esc();
        ok("raio-x da corrida");
    }

    /** Um baú aberto pelo Croesus entra na corrida certa, um Kuudra vira uma corrida, e as telas mostram os dois. */
    private void runHistory() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Dungeon Hub");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"ESSENCE_WITHER\":{\"quick_status\":{\"sellPrice\":3000,\"buyPrice\":3200}},\"KISMET_FEATHER\":{\"quick_status\":{\"sellPrice\":900000,\"buyPrice\":1000000}},\"ENCHANTED_RED_SAND\":{\"quick_status\":{\"sellPrice\":900,\"buyPrice\":1000}}}}",
                "{\"NECRON_HANDLE\":420000000,\"RECOMBOBULATOR_3000\":7000000}")));
        var log = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.RunCoach.log());
        long ago = 40 * 60_000L;
        ctx.runOnClient(mc -> {
            for (int i = 0; i < 2; i++) {
                var run = new com.exemplo.paivapack.core.RunLog.Run();
                run.floor = "M7";
                run.when = System.currentTimeMillis() - ago - 30_000 + i * 20 * 60_000L;
                run.time = 330_000 - i * 12_000;
                run.score = 302;
                run.secrets = 100;
                run.parts.put("blood", 60_000L);
                run.parts.put("end", 270_000L);
                for (String who : new String[] {"Ana", mc.getUser().getName()}) {
                    var part = new com.exemplo.paivapack.core.TeamRun.Part();
                    part.name = who;
                    part.alone = 4;
                    part.shared = 2;
                    part.secrets = who.equals("Ana") ? 3 : 12 + i;
                    run.team.add(part);
                }
                run.deaths = i;
                log.add(run);
            }
        });
        ItemStack open = lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "2,000,000 Coins");
        chest("Croesus", Map.of(10, lore(named(Items.PLAYER_HEAD, "Master Mode Catacombs - Floor VII"), "Players:", "Ana: Mage (41)", "Score: 302 (S+)", "Completed: 40 minutes ago", "", "No chests opened yet!")));
        clickSlot(10);
        chest("Obsidian Chest", Map.of(11, real(Items.STICK, "Necron's Handle", "NECRON_HANDLE", 1), 12, named(Items.PLAYER_HEAD, "Wither Essence x100"), 31, open, 32, lore(named(Items.FEATHER, "Reroll Chest"), "Click to reroll")));
        clickSlot(32); // o baú já é ótimo: a guarda segura este clique e o segundo passa
        clickSlot(32);
        clickSlot(31);
        esc();
        double gain = ctx.computeOnClient(mc -> log.runs("M7").getFirst().profit());
        check(Math.abs(gain - (420_000_000 * 0.965 + 300_000 * 0.9875 - 3_000_000)) < 2, "o baú do Croesus não entrou na corrida certa: " + gain + " e a outra " + ctx.computeOnClient(mc -> log.runs("M7").getLast().profit()));
        check(is(mc -> log.runs("M7").getFirst().chests.getFirst().items.getFirst().name().equals("Necron's Handle")), "os itens do baú não ficaram");

        board("⏣ Kuudra's Hollow (T5)");
        tab("Area: Kuudra");
        ctx.waitTicks(25);
        for (String line : new String[] {"[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!", "[NPC] Elle: OMG! Great work collecting my supplies!",
                "[NPC] Elle: Phew! The Ballista is finally ready! It should be strong enough to tank Kuudra's blows now!", "KUUDRA DOWN!"}) {
            tell(line);
            settle(250);
        }
        check(is(mc -> log.last().floor.equals("K5") && log.last().parts.size() == 3), "o Kuudra não virou uma corrida: " + ctx.computeOnClient(mc -> log.last().floor));
        chest("Paid Chest", Map.of(11, real(Items.NETHER_STAR, "Recombobulator 3000", "RECOMBOBULATOR_3000", 1), 31, lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "Infernal Kuudra Key")));
        clickSlot(31);
        esc();
        double kuudra = ctx.computeOnClient(mc -> log.last().profit());
        check(Math.abs(kuudra - (7_000_000 * 0.98 - 3_080_000)) < 2, "o lucro do Kuudra: " + kuudra);

        board("Hub");
        tab("Area: Dungeon Hub");
        ctx.waitTicks(25);
        ctx.takeScreenshot("runs-painel");
        check(rows("runs").contains("Lucro"), "painel da sessão: " + rows("runs"));
        java.nio.file.Path theirs = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("drt").resolve("drt.json");
        try {
            java.nio.file.Files.createDirectories(theirs.getParent());
            java.nio.file.Files.writeString(theirs, "{\"runCompletions\":[{\"runSessionId\":\"a\",\"floor\":\"F6\",\"completedAtEpochMillis\":1700000000000,\"runTimeMs\":240000,\"score\":302}],\"runHistory\":"
                    + "[{\"runSessionId\":\"a\",\"chestTitle\":\"Bedrock\",\"timestampEpochMillis\":1700000001000,\"chestValueCoins\":900000,\"chestProfitCoins\":-100000,\"lootEntries\":[]}]}");
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        command("/runs");
        settle(500);
        tap("floor:");
        tap("bring");
        check(ctx.computeOnClient(mc -> log.runs("F6").size()) == 1 && ctx.computeOnClient(mc -> log.runs("F6").getFirst().profit()) == -100_000, "o histórico do Dungeon Run Tracker não veio");
        tap("bring");
        check(ctx.computeOnClient(mc -> log.runs("F6").size()) == 1, "o histórico veio repetido");
        look("runs-todas");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("order:SECRETS");
        settle(300);
        ctx.takeScreenshot("runs-secrets");
        check(is(mc -> log.runs("M7").getFirst().about(mc.getUser().getName()).equals("12 secrets, 6 salas")), "o que eu fiz: " + ctx.computeOnClient(mc -> log.runs("M7").getFirst().about(mc.getUser().getName())));
        check(is(mc -> log.runs("M7").getFirst().good().getFirst().key().equals("NECRON_HANDLE")), "o drop bom não foi reconhecido");
        tap("order:PROFIT");
        tap("span:1");
        settle(500);
        tap("page:0");
        look("runs-kuudra");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("page:3");
        look("runs-baus");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("loot:item");
        tap("loot");
        ctx.getInput().typeChars("necron");
        settle(300);
        ctx.takeScreenshot("runs-itens");
        esc2();
        java.nio.file.Path sheet = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.RunCoach.export());
        check(sheet != null && java.nio.file.Files.exists(sheet), "a planilha não foi escrita");
        ok("histórico com baús e Kuudra");
    }

    /** Uma dungeon do começo ao fim, com as corridas do teste das telas como histórico. */
    private void wholeRun() {
        var log = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.RunCoach.log());
        int before = ctx.computeOnClient(mc -> log.runs("F7").size());
        ctx.runOnClient(mc -> { for (int i = 0; i < 10; i++) log.kit(Map.of("SPIRIT_LEAP", 16)); });
        roof();
        puzzle("Sala-Teste");
        server("tp @a 7.5 70 -1.5 0 15");
        board("The Catacombs (F7)", "Cleared: 0% (0)");
        settle(4000);
        ctx.waitTicks(80);
        check(is(mc -> Alerts.last().contains("Leap")), "não avisou do item esquecido: " + ctx.computeOnClient(mc -> Alerts.last()));
        tab("Dungeon: Catacombs", "Team Deaths: 0", " Secrets Found: 100.0%", " Crypts: 5", " Completed Rooms: 18", "Puzzles: (0)", "[312] Ana (Mage XLII)", "[45] Beto (Healer IX)");
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        bar("§a3/7 Secrets");
        ctx.waitTicks(40);
        tell("[BOSS] The Watcher: You have proven yourself. You may pass.");
        ctx.waitTicks(25);
        check(rows("tempos").contains("Deve acabar em"), "sem o ritmo contra o recorde: " + rows("tempos"));
        shots("ritmo-ao-vivo");
        tell(" ☠ Ana was killed by Shadow Assassin and became a ghost.");
        for (String said : new String[] {"[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!", "[BOSS] Storm: Pathetic Maxor, just like expected.", "[BOSS] Goldor: Who dares trespass into my domain?",
                "The Core entrance is opening!", "[BOSS] Necron: You went further than any human before, congratulations."}) {
            tell(said);
            ctx.waitTicks(4);
        }
        tell("                          Team Score: 307 (S+)");
        tell("              ☠ Defeated Maxor, Storm, Goldor, and Necron in 5m 40s");
        tell("+31,450.5 Catacombs Experience");
        ctx.waitTicks(10);
        check(ctx.computeOnClient(mc -> log.runs("F7").size()) == before + 1, "a corrida não ficou guardada");
        var last = ctx.computeOnClient(mc -> log.last());
        System.out.println("[TESTE] o time guardado: " + ctx.computeOnClient(mc -> last.team.stream().map(p -> p.name + " " + p.secrets).toList()));
        check(last.score == 307 && last.crypts == 5 && last.xp == 31450.5, "guardou: " + last.score + ", " + last.crypts + ", " + last.xp);
        check(last.parts.size() >= 5, "partes guardadas: " + last.parts);
        String met = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Teammates.people().list("").stream().map(p -> p.name + " " + p.runs + " " + p.deaths + " " + p.scoreEach()).toList().toString());
        check(met.contains("Ana 1 1 307") && met.contains("Beto 1 0 307") && !met.contains(ctx.computeOnClient(mc -> mc.getUser().getName())), "memória de jogadores: " + met);
        check(last.rooms.stream().anyMatch(v -> v.room().equals("Sala-Teste")), "salas guardadas: " + last.rooms);
        command("/corrida");
        settle(600);
        tap("page:3");
        settle(500);
        shots("corrida-salas");
        esc();
        ctx.runOnClient(mc -> {
            var kept = com.exemplo.paivapack.world.RunCoach.log();
            for (int i = 0; i < 2; i++) kept.add(kept.last());
            kept.last().lag = 12_000;
            com.exemplo.paivapack.world.RunCoach.session(System.currentTimeMillis() + 60_000);
        });
        ctx.waitTicks(5);
        check(!lastChat().contains("Sua sessão"), "resumiu cedo demais: " + lastChat());
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.RunCoach.session(System.currentTimeMillis() + 700_000));
        ctx.waitTicks(5);
        check(lastChat().contains("Sua sessão: ") && lastChat().contains(" dungeons em ") && lastChat().contains("[Mandar na party]"), "o resumo: " + lastChat());
        command("/corrida");
        settle(600);
        tap("page:0");
        settle(500);
        shots("corrida-atraso");
        esc();
        ok("dungeon do começo ao fim");
    }

    private void craftPlan() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            try {
                ItemDrawer.set(Catalog.parse(new StringReader("""
                    {"items":[{"id":"VALKYRIE","name":"Valkyrie","material":"IRON_SWORD","tier":"LEGENDARY","category":"SWORD","obtainment":"Crafted using a Necron's Blade"},
                    {"id":"NECRON_BLADE","name":"Necron's Blade (Unrefined)","material":"IRON_SWORD","tier":"LEGENDARY","category":"SWORD","obtainment":"Crafted using a handle"},
                    {"id":"NECRON_HANDLE","name":"Necron's Handle","material":"STICK","tier":"EPIC"},
                    {"id":"WITHER_CATALYST","name":"Wither Catalyst","material":"NETHER_STAR","tier":"RARE"},
                    {"id":"GIANT_FRAGMENT_BIGFOOT","name":"Bigfoot's Lasso","material":"LEASH","tier":"EPIC"}]}""")));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            Market.set(Prices.parse("{\"products\":{\"WITHER_CATALYST\":{\"quick_status\":{\"sellPrice\":1100000,\"buyPrice\":1200000}}}}",
                    "{\"VALKYRIE\":480000000,\"NECRON_HANDLE\":420000000,\"GIANT_FRAGMENT_BIGFOOT\":1100000}"));
        });
        command("/montar");
        settle(600);
        shots("montar-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        // Uma parte em cada lugar: com o jogador, na mochila e no sack
        server("clear @a");
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(20, real(Items.LEAD, "Bigfoot's Lasso", "GIANT_FRAGMENT_BIGFOOT", 2)));
        chest("Large Backpack (Slot #1)", Map.of(9, real(Items.LEAD, "Bigfoot's Lasso", "GIANT_FRAGMENT_BIGFOOT", 3), 12, real(Items.NETHER_STAR, "Wither Catalyst", "WITHER_CATALYST", 10)));
        esc();
        chest("Combat Sack", Map.of(10, lore(real(Items.NETHER_STAR, "Wither Catalyst", "WITHER_CATALYST", 1), "Stored: 6/20.1k")));
        esc();
        check(is(mc -> com.exemplo.paivapack.inventory.Stash.inSacks("WITHER_CATALYST") == 6), "não leu o sack");
        ctx.runOnClient(mc -> mc.gui.setScreen(new ItemScreen(null, "VALKYRIE", ItemStack.EMPTY)));
        settle(900);
        shots("montar-no-item");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("plan");
        settle(2600);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.CraftScreen), "o botão não abriu o plano");
        String missing = missing();
        check(missing.equals("{GIANT_FRAGMENT_BIGFOOT=3, WITHER_CATALYST=8, NECRON_HANDLE=1}"), "a conta do que falta está errada: " + missing);
        shots("montar");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        sent.clear();
        tap("do:2");
        ctx.waitTicks(3);
        check(sent.equals(List.of("gfs WITHER_CATALYST 6")), "pegar do sack mandou " + sent);
        sent.clear();
        tap("do:3");
        ctx.waitTicks(3);
        check(sent.equals(List.of("ahs Necron's Handle")), "comprar mandou " + sent);
        tap("part:1"); // comprar a lâmina pronta em vez de fabricar
        settle(700);
        check(missing().equals("{GIANT_FRAGMENT_BIGFOOT=3, NECRON_BLADE=1}"), "o clique não trocou para comprar: " + missing());
        tap("part:1");
        tap("more");
        settle(700);
        check(missing().equals("{GIANT_FRAGMENT_BIGFOOT=11, WITHER_CATALYST=32, NECRON_HANDLE=2}"), "a quantidade não entrou na conta: " + missing());
        tap("less");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof ItemScreen), "Esc não voltou ao item");
        esc();
        board("Hub");
        tab("Area: Hub");
        settle(1500);
        shots("montar-painel");
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"WITHER_CATALYST\":{\"quick_status\":{\"sellPrice\":1100000,\"buyPrice\":1200000}}}}", "{\"NECRON_HANDLE\":420000000}")));
        settle(1500);
        check(is(mc -> com.exemplo.paivapack.inventory.Crafting.left(com.exemplo.paivapack.inventory.Crafting.plan(cfg().crafts.getFirst(), com.exemplo.paivapack.inventory.Stash.all())).equals("Falta (1 sem preço)")), "não disse que um preço ficou de fora");
        // A descrição diz quanto já tem destino: a Valkyrie usa 8 dos 16 catalisadores
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(24, real(Items.NETHER_STAR, "Wither Catalyst", "WITHER_CATALYST", 16)));
        ctx.waitTicks(25);
        String keeps = ctx.computeOnClient(mc -> {
            var share = com.exemplo.paivapack.inventory.Crafting.share(com.exemplo.paivapack.inventory.Stash.all());
            return share.kept("WITHER_CATALYST") + " " + share.free("WITHER_CATALYST") + " " + share.partial();
        });
        check(keeps.equals("24 8 false"), "a divisão dos catalisadores: " + keeps);
        open(InventoryScreen.class);
        settle(1200);
        hover(24);
        settle(700);
        String foot = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.Tooltips.foot(mc.player.getInventory().getItem(24)).toString());
        check(foot.contains("Separado para montar") && foot.contains("24 (Valkyrie)") && foot.contains("8 de 32"), "a descrição não disse o que está separado: " + foot);
        hovered("montar-separado", 24);
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(24, ItemStack.EMPTY));
        command("/montar");
        settle(1500);
        shots("montar-sem-preco");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        world.getServer().runOnServer(s -> {
            var bag = s.getPlayerList().getPlayers().getFirst().getInventory();
            bag.setItem(21, real(Items.LEAD, "Bigfoot's Lasso", "GIANT_FRAGMENT_BIGFOOT", 3));
            bag.setItem(22, real(Items.NETHER_STAR, "Wither Catalyst", "WITHER_CATALYST", 8));
            bag.setItem(23, real(Items.STICK, "Necron's Handle", "NECRON_HANDLE", 1));
        });
        settle(1500);
        check(missing().equals("{}"), "com tudo na mão ainda falta " + missing());
        settle(1500);
        check(is(mc -> String.valueOf(com.exemplo.paivapack.hud.Alerts.last()).contains("Valkyrie")), "não avisou que ficou pronto: " + ctx.computeOnClient(mc -> String.valueOf(com.exemplo.paivapack.hud.Alerts.last())));
        shots("montar-pronto");
        ctx.runOnClient(mc -> cfg().crafts.clear());
        server("clear @a");
        ok("montar um item");
    }

    /** Cada perfil com os seus replays: os de antes vão para o perfil certo, e jogar em outro não apaga nada. */
    private void replayShelves() {
        var last = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.RunCoach.log().last());
        check(is(mc -> com.exemplo.paivapack.world.RunReplays.has(last)), "a última corrida perdeu o replay");
        server("tellraw @a \"Profile ID: 11111111-1111-2222-3333-444455556666\"");
        ctx.waitTicks(10);
        check(is(mc -> com.exemplo.paivapack.world.RunReplays.of(last) != null), "o replay não veio para o perfil dele");
        server("tellraw @a \"Profile ID: 22222222-1111-2222-3333-444455556666\"");
        ctx.waitTicks(10);
        check(!is(mc -> com.exemplo.paivapack.world.RunReplays.has(last)), "o outro perfil vê o replay do primeiro");
        server("tellraw @a \"Profile ID: 11111111-1111-2222-3333-444455556666\"");
        ctx.waitTicks(10);
        check(is(mc -> com.exemplo.paivapack.world.RunReplays.of(last) != null), "o replay sumiu ao voltar");
        ok("replays de cada perfil");
    }

    private String missing() {
        return ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.Crafting.plan(cfg().crafts.getFirst(), com.exemplo.paivapack.inventory.Stash.all()).missing().toString());
    }

    private void hub() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        press(GLFW.GLFW_KEY_K);
        settle(700);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.HubScreen), "a K não abriu os menus");
        shots("menus");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        for (var door : com.exemplo.paivapack.core.Hub.all()) {
            String line = door.command().line();
            check(is(mc -> ((com.exemplo.paivapack.ui.InkScreen) mc.gui.screen()).spot("open:" + line) != null), "falta no menu: " + line);
            if (List.of("pv", "proximo", "comparar").contains(line)) { // pergunta ao servidor de perfis
                continue;
            }
            tap("open:" + line);
            ctx.waitTicks(4);
            check(is(mc -> mc.gui.screen() != null && !(mc.gui.screen() instanceof com.exemplo.paivapack.ui.HubScreen)), "/" + line + " não abriu tela nenhuma");
            ctx.runOnClient(mc -> mc.gui.setScreen(null));
            ctx.waitTicks(2);
            press(GLFW.GLFW_KEY_K);
        }
        settle(500);
        shots("menus-usados");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        ctx.getInput().typeChars("/flips");
        settle(300);
        ctx.takeScreenshot("menus-busca");
        press(GLFW.GLFW_KEY_ENTER);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.FlipScreen), "digitar e Enter não abriu os flips");
        esc();
        ctx.runOnClient(mc -> cfg().bazaarFlip = false);
        press(GLFW.GLFW_KEY_K);
        settle(500);
        tap("open:flip");
        ctx.waitTicks(4);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.MenuScreen), "o que está desligado devia levar às opções");
        ctx.runOnClient(mc -> {
            cfg().bazaarFlip = true;
            mc.gui.setScreen(null);
        });
        ctx.waitTicks(3);
        ok("menus da tecla K");
    }

    private float fov() { return ctx.computeOnClient(mc -> mc.gameRenderer.mainCamera().getFov()); }

    private void zoom() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        server("tp @a 0.5 -60 0.5 0 10");
        ctx.runOnClient(mc -> {
            mc.player.getInventory().setSelectedSlot(4);
            cfg().zoomTimes = 4;
        });
        ctx.waitTicks(25);
        float normal = fov();
        ctx.takeScreenshot("zoom-antes");
        ctx.getInput().holdKey(GLFW.GLFW_KEY_C);
        settle(700);
        float near = fov();
        check(near < normal / 3, "o zoom não aproximou: " + normal + " e " + near);
        ctx.takeScreenshot("zoom-perto");
        ctx.getInput().scroll(1);
        settle(500);
        check(fov() < near && is(mc -> cfg().zoomTimes > 4), "a roda não aproximou mais: " + fov());
        check(is(mc -> mc.player.getInventory().getSelectedSlot() == 4), "a roda trocou o item da mão com o zoom aberto");
        float yaw = ctx.computeOnClient(mc -> mc.player.getYRot());
        turn();
        float slow = Math.abs(ctx.computeOnClient(mc -> mc.player.getYRot()) - yaw);
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_C);
        settle(900);
        check(Math.abs(fov() - normal) < 0.01, "a imagem não voltou: " + fov());
        yaw = ctx.computeOnClient(mc -> mc.player.getYRot());
        turn();
        float fast = Math.abs(ctx.computeOnClient(mc -> mc.player.getYRot()) - yaw);
        check(slow > 0 && slow < fast / 3, "o mouse devia andar menos de perto: " + slow + " e " + fast);
        ctx.getInput().scroll(1);
        ctx.waitTicks(3);
        check(is(mc -> mc.player.getInventory().getSelectedSlot() != 4), "a roda parou de trocar o item sem o zoom");
        ctx.runOnClient(mc -> cfg().zoom = false);
        ctx.getInput().holdKey(GLFW.GLFW_KEY_C);
        settle(500);
        check(Math.abs(fov() - normal) < 0.01, "desligado, o zoom ainda funciona");
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_C);
        ctx.runOnClient(mc -> cfg().zoom = true);
        ok("zoom");
    }

    private void lockedSlots() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        server("clear @a");
        server("gamemode survival @a");
        ctx.waitTicks(25);
        server("item replace entity @a hotbar.0 with diamond");
        server("item replace entity @a inventory.0 with emerald");
        ctx.waitTicks(5);
        open(InventoryScreen.class);
        point(36);
        press(GLFW.GLFW_KEY_B);
        press(GLFW.GLFW_KEY_B);
        check(is(mc -> cfg().lockedSlots.equals(List.of(0)) && cfg().slotPairs.isEmpty()), "o espaço não trancou: " + ctx.computeOnClient(mc -> cfg().lockedSlots + " " + cfg().slotPairs));
        ctx.getInput().pressMouse(0);
        ctx.waitTicks(5);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty() && slot(mc, 36).is(Items.DIAMOND)), "o clique tirou o item do espaço trancado");
        ctx.takeScreenshot("espaco-trancado");
        ctx.getInput().pressKey(o -> o.keyDrop);
        ctx.waitTicks(5);
        check(held(0), "a tecla de largar tirou o item do espaço trancado");
        point(9);
        press(GLFW.GLFW_KEY_1);
        check(is(mc -> slot(mc, 9).is(Items.EMERALD) && slot(mc, 36).is(Items.DIAMOND)), "o número 1 trocou o item trancado");
        press(GLFW.GLFW_KEY_2);
        check(is(mc -> slot(mc, 37).is(Items.EMERALD)), "os outros espaços pararam de funcionar");
        esc();
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
        ctx.waitTicks(3);
        ctx.getInput().pressKey(o -> o.keyDrop);
        ctx.waitTicks(5);
        check(held(0), "no mundo, a tecla de largar soltou o item trancado");
        ctx.getInput().pressKey(o -> o.keySwapOffhand);
        ctx.waitTicks(5);
        check(held(0) && !held(40), "no mundo, a tecla de trocar de mão tirou o item trancado");
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
        ctx.waitTicks(3);
        ctx.getInput().pressKey(o -> o.keySwapOffhand);
        ctx.waitTicks(5);
        check(held(40) && !held(1), "a troca de mão parou nos espaços livres");
        ctx.getInput().pressKey(o -> o.keySwapOffhand);
        ctx.waitTicks(5);
        ItemStack all = lore(named(Items.HOPPER, "Sell Inventory Now"), "Instantly sell anything in", "your inventory.", "", " 1x Diamond for 10 coins");
        chest("Bazaar ➜ Teste", Map.of(47, all));
        check(is(mc -> com.exemplo.paivapack.inventory.SlotLocks.keeps((net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen(), mc.player.containerMenu.getSlot(47), 0, net.minecraft.world.inventory.ContainerInput.PICKUP)),
                "o botão de vender tudo levaria o item trancado");
        esc();
        open(InventoryScreen.class);
        point(36);
        press(GLFW.GLFW_KEY_B);
        check(is(mc -> cfg().lockedSlots.isEmpty()), "a tecla não soltou o espaço");
        ctx.getInput().pressMouse(0);
        ctx.waitTicks(5);
        check(is(mc -> !mc.player.containerMenu.getCarried().isEmpty()), "solto, o clique devia funcionar");
        ctx.getInput().pressMouse(0);
        ctx.waitTicks(5);
        esc();
        ok("espaços trancados");
    }

    private void refill() {
        server("clear @a");
        ctx.waitTicks(3);
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(3, real(Items.ENDER_PEARL, "Ender Pearl", "ENDER_PEARL", 4)));
        ctx.waitTicks(8);
        sent.clear();
        command("/abastecer");
        check(lastChat().contains("tem 0, faltam 64") && lastChat().contains("[Pegar do sack]"), "o que falta: " + lastChat());
        check(sent.stream().noneMatch(c -> c.startsWith("gfs")), "só mostrar não devia pedir nada: " + sent);
        command("/perolas");
        check(sent.stream().filter(c -> c.startsWith("gfs")).toList().equals(List.of("gfs ENDER_PEARL 12")), "as pérolas: " + sent);
        sent.clear();
        tell("Your Bee leveled up to level 100!");
        alert("Bee no nível máximo");
        ok("abastecer pelos sacks");
    }

    /** O pet comprado, deixado na Kat e vendido um nível acima. */
    private void katFlips() {
        ctx.getInput().resizeWindow(1920, 1080);
        flipStart();
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{" + product("ENCHANTED_COOKED_FISH", 1000, 1200, 9e6, 7e6) + "}}",
                "{\"PET-BLUE_WHALE-EPIC\":5000000,\"PET-BLUE_WHALE-LEGENDARY\":40000000,\"PET-TIGER-EPIC\":1000000,\"PET-TIGER-LEGENDARY\":900000000}", "{\"PET-BLUE_WHALE-LEGENDARY\":42000000}")));
        command("/flip");
        settle(600);
        tap("page:KAT");
        settle(600);
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("flip:PET-BLUE_WHALE-LEGENDARY") != null), "a baleia não apareceu na aba da Kat");
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("flip:PET-TIGER-LEGENDARY") == null), "um leilão sozinho, sem média, virou flip");
        tap("flip:PET-BLUE_WHALE-LEGENDARY");
        settle(300);
        shots("flip-kat");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        sent.clear();
        tap("part:PET-BLUE_WHALE-EPIC");
        ctx.waitTicks(3);
        check(sent.equals(List.of("ahs Blue Whale")), "o clique no pet mandou " + sent);
        ctx.runOnClient(mc -> mc.gui.setScreen(null));
        ctx.waitTicks(3);
        ok("flips da Kat");
    }

    private static ItemStack unique(ItemStack item, String uuid) {
        CustomData.update(DataComponents.CUSTOM_DATA, item, t -> t.putString("uuid", uuid));
        return item;
    }

    /** O que foi pago volta na descrição e ao pôr à venda. */
    private void paidItem() {
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{}}", "{\"HYPERION\":900000000}", "{\"HYPERION\":900000000}")));
        ItemStack sword = unique(real(Items.IRON_SWORD, "Heroic Hyperion", "HYPERION", 1), "prova-1");
        chest("BIN Auction View", Map.of(13, sword.copy()));
        ctx.waitTicks(5);
        esc();
        tell("Amigo: You purchased Heroic Hyperion for 1 coins!");
        tell("You purchased Outra Espada for 7 coins!");
        chest("Bau", Map.of(10, sword.copy()));
        check(!tooltip(10).contains("Você pagou"), "outra compra virou o preço deste item");
        esc();
        tell("You purchased Heroic Hyperion for 800,000,000 coins!");
        ctx.waitTicks(3);
        chest("Bau", Map.of(10, sword.copy(), 11, unique(real(Items.IRON_SWORD, "Heroic Hyperion", "HYPERION", 1), "prova-2")));
        hover(10);
        ctx.waitTicks(3);
        String text = tooltip(10);
        check(text.contains("Você pagou") && text.contains("800M") && text.contains("Vendendo agora") && text.contains("+"), "o preço pago: " + text);
        check(!tooltip(11).contains("Você pagou"), "outra Hyperion herdou o preço");
        ctx.takeScreenshot("quanto-pagou");
        esc();
        chest("Create BIN Auction", Map.of(13, sword.copy(), 31, named(Items.GOLD_INGOT, "Item price: 500 coins")));
        ctx.waitTicks(5);
        List<String> help = ctx.computeOnClient(mc -> ranking());
        check(help.stream().anyMatch(l -> l.contains("você pagou 800M")), "a linha de não perder: " + help);
        shots("vender-sem-perder");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ok("quanto você pagou");
    }

    private void cheapOrDear() {
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{}}", "{\"HYPERION\":900000000,\"TERMINATOR\":5000000000,\"ASPECT_OF_THE_END\":100000}",
                "{\"HYPERION\":900000000,\"TERMINATOR\":600000000,\"ASPECT_OF_THE_END\":100000}")));
        var stock = Map.of(10, lore(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), "Buy it now: 600,000,000 coins"),
                11, lore(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), "Buy it now: 890,000,000 coins"),
                12, lore(real(Items.BOW, "Terminator", "TERMINATOR", 1), "Buy it now: 1,200,000,000 coins"),
                13, lore(real(Items.DIAMOND_SWORD, "Aspect of the End", "ASPECT_OF_THE_END", 1), "Starting bid: 100 coins"),
                14, lore(real(Items.DIAMOND_SWORD, "Aspect of the End", "ASPECT_OF_THE_END", 1), "Buy it now: 900,000 coins"));
        chest("Auctions Browser", stock);
        ctx.waitTicks(5);
        marked("[10:-33%, 12:+100%, 14:9x]");
        shots("ah-barato-caro");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        chest("Auctions: \"hype\"", stock);
        ctx.waitTicks(5);
        check(marks().contains("10:-33%"), "na busca: " + marks());
        esc();
        ctx.runOnClient(mc -> cfg().auctionDeals = false);
        chest("Auctions Browser", stock);
        ctx.waitTicks(5);
        check(!marks().contains("%"), "desligado, ainda marcou: " + marks());
        esc();
        ctx.runOnClient(mc -> cfg().auctionDeals = true);
        ok("barato ou caro na AH");
    }

    /** O nível seguinte do minion: o que custa e quando se paga. */
    private void nextTier() {
        ctx.runOnClient(mc -> {
            ItemDrawer.set(items("SNOW_GENERATOR_6\tSnow Minion VI\tSKULL_ITEM\t3\t\t-1\t0\tRARE\t\t0\t0\nSNOW_GENERATOR_7\tSnow Minion VII\tSKULL_ITEM\t3\t\t-1\t0\tRARE\t\t0\t0\nSNOW_GENERATOR_12\tSnow Minion XII\tSKULL_ITEM\t3\t\t-1\t0\tRARE\t\t0\t0"));
            Market.set(Prices.parse("{\"products\":{" + product("SNOW_BALL", 3, 4, 9e6, 9e6) + "," + product("SNOW_BLOCK", 12, 15, 9e6, 9e6) + "," + product("ENCHANTED_SNOW_BLOCK", 600, 640, 9e6, 9e6) + "}}", "{}"));
        });
        tab("Area: Private Island");
        board("⏣ Your Island");
        ctx.waitTicks(20);
        chest("Snow Minion V", Map.of(4, lore(named(Items.PLAYER_HEAD, "Snow Minion V"), "Time Between Actions: 11s", "Max Storage: 384")));
        ctx.waitTicks(5);
        List<String> snow = ctx.computeOnClient(mc -> ranking());
        check(snow.stream().anyMatch(l -> l.startsWith("Subir para o nível 7")) && snow.stream().anyMatch(l -> l.startsWith("Custa")) && snow.stream().anyMatch(l -> l.startsWith("Se paga em")), "o nível seguinte: " + snow);
        shots("minion-proximo");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        chest("Snow Minion XII", Map.of(4, lore(named(Items.PLAYER_HEAD, "Snow Minion XII"), "Time Between Actions: 5s", "Max Storage: 960")));
        ctx.waitTicks(5);
        List<String> last = ctx.computeOnClient(mc -> ranking());
        check(!last.isEmpty() && last.stream().noneMatch(l -> l.startsWith("Subir para")), "o último nível não sobe: " + last);
        esc();
        ok("próximo nível do minion");
    }

    private int calls() { return ctx.computeOnClient(mc -> com.exemplo.paivapack.performance.Outside.calls()); }

    private void focus(boolean on) {
        ctx.runOnClient(mc -> {
            try {
                var f = com.mojang.blaze3d.platform.Window.class.getDeclaredField("focused");
                f.setAccessible(true);
                f.setBoolean(mc.getWindow(), on);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            mc.options.pauseOnLostFocus = false;
        });
    }

    /** Chama só com o jogo em segundo plano, e uma vez de cada vez. */
    private void outside() {
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        focus(true);
        int before = calls();
        tell("From [MVP+] Bia: vem");
        check(calls() == before, "chamou com o jogo na frente");
        focus(false);
        tell("[MVP+] Bia: From Leo: oi");
        check(calls() == before, "uma conversa comum chamou");
        tell("From [MVP+] Bia: vem");
        tell("From [MVP+] Bia: vem logo");
        check(calls() == before + 1, "devia chamar uma vez: " + (calls() - before));
        ctx.waitTicks(110);
        ctx.runOnClient(mc -> Alerts.show("Aviso de prova", 0xFFFFFF));
        check(calls() == before + 2, "o aviso do mod não chamou");
        focus(true);
        ok("chamar fora do jogo");
    }

    private void sameRoom() {
        board("The Catacombs (F7)", "Cleared: 10% (30)");
        tab("Area: Catacombs");
        ctx.waitTicks(25);
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        ctx.waitTicks(5);
        var here = new com.exemplo.paivapack.core.DungeonGrid.Cell(1, 1);
        var grid = new com.exemplo.paivapack.core.DungeonGrid(0, 0, 16, List.of(new com.exemplo.paivapack.core.DungeonGrid.Room((byte) 63, List.of(here), com.exemplo.paivapack.core.DungeonGrid.Mark.NONE)), List.of());
        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        ctx.runOnClient(mc -> cfg().runTeam = false); // sem perguntar nada a servidor nenhum
        try {
            var map = com.exemplo.paivapack.world.RunTeam.class.getDeclaredMethod("map", com.exemplo.paivapack.core.DungeonGrid.class, Map.class, Map.class);
            map.setAccessible(true);
            long start = System.currentTimeMillis();
            while (System.currentTimeMillis() - start < 20_000 && !is(mc -> Alerts.last().equals("Dois na mesma sala"))) {
                ctx.runOnClient(mc -> {
                    try {
                        map.invoke(null, grid, Map.of(me, here, "Bia", here), Map.of());
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                });
                ctx.waitTicks(5);
            }
            long took = System.currentTimeMillis() - start;
            alert("Dois na mesma sala");
            check(took >= 11_500, "avisou cedo demais: " + took + " ms");
            // Com "O que cada um fez" desligado, o histórico ainda guarda o que o jogador fez, e só isso
            var run = new com.exemplo.paivapack.core.RunLog.Run();
            var finish = com.exemplo.paivapack.world.RunTeam.class.getDeclaredMethod("finish", com.exemplo.paivapack.core.RunLog.Run.class, Runnable.class);
            finish.setAccessible(true);
            ctx.runOnClient(mc -> {
                mc.gui.hud.getChat().clearMessages(false);
                try {
                    finish.invoke(null, run, (Runnable) () -> { });
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
            settle(1500);
            check(run.team.size() == 1 && run.team.getFirst().name.equals(me), "o histórico guardou: " + run.team.stream().map(p -> p.name).toList());
            check(!written().contains("Mandar o resumo"), "desligado, o resumo do time saiu no chat: " + written());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        String under = ctx.computeOnClient(mc -> Alerts.detail());
        check(under.equals("Bia também está aqui"), "embaixo do aviso: " + under);
        shots("mesma-sala");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().runTeam = true);
        ok("dois na mesma sala");
    }

    private void whileAway() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        server("clear @a");
        String profile = "0a1b2c3d-9999-2222-3333-444455556666";
        long gone = System.currentTimeMillis() - 30 * 3_600_000L;
        java.nio.file.Path file = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("paivapack/ausencia/" + profile + ".txt");
        try {
            java.nio.file.Files.createDirectories(file.getParent());
            java.nio.file.Files.writeString(file, "quando\t" + gone + "\nENCHANTED_DIAMOND\t64\t1000\nHYPERION\t1\t800000000\nTERMINATOR\t1\t700000000\n");
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        long today = java.time.LocalDate.now().toEpochDay();
        ctx.runOnClient(mc -> {
            ItemDrawer.set(items("ENCHANTED_DIAMOND\tEnchanted Diamond\tDIAMOND\t0\t\t-1\t\tUNCOMMON\t\t1280\t0\nHYPERION\tHyperion\tIRON_SWORD\t0\t\t-1\t\tLEGENDARY\tSWORD\t0\t0\nTERMINATOR\tTerminator\tBOW\t0\t\t-1\t\tLEGENDARY\tBOW\t0\t0"));
            Market.set(Prices.parse("{\"products\":{\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":5000,\"buyPrice\":5200}}}}", "{\"HYPERION\":900000000,\"TERMINATOR\":620000000}"));
            com.exemplo.paivapack.inventory.Away.set(List.of(new com.exemplo.paivapack.core.ItemChange(today, "TERMINATOR", "Terminator", "DAMAGE", "310", "300"),
                    new com.exemplo.paivapack.core.ItemChange(today, "HYPERION", "Hyperion", "DAMAGE", "260", "275"), new com.exemplo.paivapack.core.ItemChange(today - 3, "HYPERION", "Hyperion", "npc", "10", "4")));
        });
        hold(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1));
        tell("Profile ID: " + profile);
        for (int i = 0; i < 25 && !lastChat().contains("Enquanto"); i++) ctx.waitTicks(20);
        check(lastChat().equals("Enquanto você esteve fora, o que você tem subiu 20.3M e o Hypixel mexeu em 1 item seu. [Ver]"), "o aviso de quem voltou: " + lastChat());
        ctx.waitTicks(20);
        try {
            String kept = java.nio.file.Files.readString(file);
            check(kept.contains("HYPERION\t1\t9.0E8") && !kept.contains("TERMINATOR") && !kept.contains("" + gone), "não guardou o que ele tem agora: " + kept);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        command("/novidades");
        settle(900);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.AwayScreen), "/novidades não abriu");
        shots("novidades");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("move:HYPERION");
        ctx.waitTicks(4);
        check(is(mc -> mc.gui.screen() instanceof ItemScreen), "clicar no item não abriu o preço");
        esc2();
        ctx.runOnClient(mc -> {
            com.exemplo.paivapack.inventory.Away.set((com.exemplo.paivapack.core.AwayBook) null);
            com.exemplo.paivapack.inventory.Away.set(List.of());
        });
        command("/whatsnew");
        settle(700);
        shots("novidades-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ok("enquanto você esteve fora");
    }

    private void whenToBuy() {
        ctx.getInput().resizeWindow(1920, 1080);
        StringBuilder days = new StringBuilder("[");
        java.time.LocalDate first = java.time.LocalDate.now().minusDays(180);
        for (int d = 0; d < 180; d++) {
            double sum = 0;
            for (int hour = 0; hour < 24; hour++) sum += switch (com.exemplo.paivapack.core.SkyTime.month(first.plusDays(d).atTime(hour, 0).toInstant(java.time.ZoneOffset.UTC).toEpochMilli())) { case 0, 1, 2 -> 0.8; case 9, 10 -> 1.2; default -> 1; };
            double price = 100_000 * sum / 24;
            days.append(d == 0 ? "" : ",").append("{\"min\":" + price + ",\"max\":" + price + ",\"avg\":" + price + ",\"volume\":50,\"time\":\"" + first.plusDays(d) + "T00:00:00\"}");
        }
        String history = days.append("]").toString();
        CoflPrices.source = url -> url.endsWith("WHITE_GIFT/history/full") ? history : cofl(url);
        ctx.runOnClient(mc -> {
            ItemDrawer.set(items("WHITE_GIFT\tWhite Gift\tPAPER\t0\t\t-1\t\tCOMMON\t\t0\t0\nHYPERION\tHyperion\tIRON_SWORD\t0\t\t-1\t\tLEGENDARY\tSWORD\t0\t0"));
            Market.set(Prices.parse("{\"products\":{\"WHITE_GIFT\":{\"quick_status\":{\"sellPrice\":95000,\"buyPrice\":101000}}}}", "{\"HYPERION\":900000000}"));
            mc.gui.setScreen(new ItemScreen(null, "WHITE_GIFT", ItemStack.EMPTY));
        });
        settle(2500);
        var best = ctx.computeOnClient(mc -> (com.exemplo.paivapack.core.SeasonPrice.Best) hidden(mc.gui.screen(), "season"));
        check(best != null && best.cheap() <= 2, "a época do presente: " + best);
        shots("hora-de-comprar");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        ctx.runOnClient(mc -> mc.gui.setScreen(new ItemScreen(null, "HYPERION", ItemStack.EMPTY)));
        settle(1500);
        check(ctx.computeOnClient(mc -> hidden(mc.gui.screen(), "season") == null), "inventou época sem histórico");
        ctx.runOnClient(mc -> mc.gui.setScreen(null));
        CoflPrices.source = PaivaPackGameTest::cofl;
        ok("hora de comprar");
    }

    private static Object hidden(Object of, String name) {
        try {
            var f = of.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(of);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void colorSight() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        String[] tiers = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE", "SPECIAL"};
        Map<Integer, ItemStack> all = new java.util.HashMap<>();
        for (int i = 0; i < tiers.length; i++) all.put(10 + i % 7 + i / 7 * 9, lore(real(Items.IRON_SWORD, tiers[i], "TESTE_" + tiers[i], 1), "", tiers[i] + " SWORD"));
        chest("Baú", all);
        for (String mode : new String[] {"normal", "verde", "azul"}) {
            ctx.runOnClient(mc -> {
                cfg().rarityLetters = !mode.equals("normal");
                cfg().colorBlindRed = mode.equals("verde");
                cfg().colorBlindBlue = mode.equals("azul");
            });
            check(is(mc -> com.exemplo.paivapack.paint.Ink.see(0x9BE8BF) == 0x9BE8BF) == mode.equals("normal"), "a cor não trocou: " + mode);
            ctx.waitTicks(5);
            ctx.takeScreenshot("cores-" + mode);
        }
        esc();
        ctx.runOnClient(mc -> cfg().rarityLetters = cfg().colorBlindRed = cfg().colorBlindBlue = false);
        ok("cores para daltônicos");
    }

    private static ItemStack boss(String name, String health, String hit) {
        return lore(named(Items.ROTTEN_FLESH, name), "Hard", "", "Health: " + health + "❤", "Damage: " + hit + " per second", "", "Click to slay!");
    }

    private void canIWin() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        command("/pronto");
        settle(700);
        shots("pronto-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        Map<Integer, ItemStack> menu = Map.of(11, boss("Revenant Horror III", "400,000", "120"), 12, boss("Revenant Horror IV", "1,500,000", "400"), 13, boss("Revenant Horror V", "900M", "3k"));
        chest("Revenant Horror", menu);
        esc();
        check(is(mc -> com.exemplo.paivapack.world.ReadyWatch.health("Revenant Horror V") == 900_000_000), "não leu a vida no menu");
        board("Revenant Horror IV", "Slay the boss!");
        ctx.waitTicks(40);
        tell("  NICE! SLAYER BOSS SLAIN!");
        board("Hub");
        var easy = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.ReadyWatch.fight("Revenant Horror IV"));
        var hard = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.ReadyWatch.fight("Revenant Horror V"));
        check(easy.verdict() == com.exemplo.paivapack.core.Ready.Verdict.EASY && hard.verdict() == com.exemplo.paivapack.core.Ready.Verdict.NOT_YET, "a conta do slayer: " + easy + " " + hard);
        chest("Revenant Horror", menu);
        ctx.waitTicks(5);
        ctx.takeScreenshot("pronto-no-menu");
        esc();
        ctx.runOnClient(mc -> {
            var log = com.exemplo.paivapack.world.RunCoach.log();
            for (int i = 0; i < 8; i++) {
                var run = new com.exemplo.paivapack.core.RunLog.Run();
                run.floor = i < 4 ? "F6" : "F7";
                run.when = System.currentTimeMillis() - (8 - i) * 600_000L;
                run.score = i < 4 ? 301 : 240;
                run.time = 360_000;
                if (i >= 4) for (int d = 0; d < 2; d++) run.falls.add(new com.exemplo.paivapack.core.RunLog.Fall(mc.getUser().getName(), "Necron", 200_000));
                log.add(run);
            }
        });
        command("/caniwin");
        settle(900);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.ReadyScreen), "/caniwin não abriu");
        shots("pronto");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ok("dá para passar");
    }

    private void nags() {
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        String text = "You have 1,250 unclaimed Bits! Click here to claim them.";
        int key = com.exemplo.paivapack.core.Nag.key(text);
        ctx.runOnClient(mc -> {
            try {
                var f = com.exemplo.paivapack.chat.ChatHelp.class.getDeclaredField("nags");
                f.setAccessible(true);
                var nags = (com.exemplo.paivapack.core.Nag) f.get(null);
                for (int ago : new int[] {600_000, 300_000}) nags.tires(key, System.currentTimeMillis() - ago);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
        tell(text);
        ctx.waitTicks(5);
        check(lastChat().equals("Este lembrete se repete. [Calar hoje]"), "faltou o botão de calar: " + lastChat());
        command("/calar " + key);
        ctx.waitTicks(5);
        tell("You have 900 unclaimed Bits! Click here to claim them.");
        check(!written().contains("900 unclaimed"), "o lembrete calado apareceu");
        tell("[MVP+] Leo: You have 800 unclaimed Bits! Click here to claim them.");
        check(written().contains("800 unclaimed"), "calou um jogador");
        ctx.runOnClient(mc -> cfg().snoozeNags = false);
        tell("You have 700 unclaimed Bits! Click here to claim them.");
        check(written().contains("700 unclaimed"), "desligado, o lembrete devia aparecer");
        ctx.runOnClient(mc -> cfg().snoozeNags = true);
        ok("lembretes calados");
    }

    private void nextStep() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            catalog();
            Market.set(Prices.parse(resource("precos_bazar.json"), resource("precos_leilao.json")));
        });
        String before = cfg().profileServer;
        List<String> paths = new CopyOnWriteArrayList<>();
        try {
            var server = fakeServer(paths);
            command("/proximo");
            for (int i = 0; i < 60 && ctx.computeOnClient(mc -> ((com.exemplo.paivapack.ui.NextScreen) mc.gui.screen()).steps().isEmpty()); i++) settle(250);
            settle(1200);
            var steps = ctx.computeOnClient(mc -> ((com.exemplo.paivapack.ui.NextScreen) mc.gui.screen()).steps());
            check(steps.size() >= 3, "os passos: " + steps);
            System.out.println("[TESTE] passos: " + steps);
            shots("proximo");
            ctx.getInput().resizeWindow(1920, 1080);
            ctx.waitTicks(3);
            var go = steps.stream().limit(3).filter(p -> !p.command().isEmpty()).findFirst();
            if (go.isPresent()) {
                sent.clear();
                tap("go:" + go.get().key());
                check(sent.equals(List.of(go.get().command())), "o botão mandou " + sent + " em vez de " + go.get().command());
            } else esc();
            command("/comparar Amigo");
            ready("quem compara");
            settle(800);
            check(is(mc -> hidden(mc.gui.screen(), "compared").toString().startsWith("[Group[title=Dano")), "a comparação não abriu com o dano: "
                    + ctx.computeOnClient(mc -> hidden(mc.gui.screen(), "compared").toString()));
            shots("comparar-dano");
            ctx.getInput().resizeWindow(1920, 1080);
            ctx.waitTicks(3);
            esc();
            server.stop(0);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        } finally {
            ctx.runOnClient(mc -> cfg().profileServer = "off");
        }
        ctx.runOnClient(mc -> mc.gui.setScreen(new com.exemplo.paivapack.ui.NextScreen("SemServidor")));
        settle(700);
        shots("proximo-desligado");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ctx.runOnClient(mc -> cfg().profileServer = before);
        ok("próximo passo e comparar");
    }

    private void beginner() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.runOnClient(mc -> {
            ItemDrawer.set(items("ENCHANTED_DIAMOND\tEnchanted Diamond\tDIAMOND\t0\t\t-1\t\tUNCOMMON\t\t1280\t0"));
            Market.set(Prices.parse("{\"products\":{\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1300,\"buyPrice\":1400}}}}", "{}"));
        });
        chest("Baú", Map.of(0, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 5)));
        check(!tooltip(0).contains("Vem de"), "as dicas deviam vir desligadas");
        ctx.runOnClient(mc -> {
            cfg().beginnerTips = true;
            com.exemplo.paivapack.inventory.Tooltips.forget();
        });
        String text = tooltip(0);
        check(text.contains("Vem de  Bazar") && text.contains("Fabrica  ") && text.contains("Dica  guarde se for fabricar"), "as dicas de iniciante: " + text);
        hovered("iniciante", 0);
        esc();
        ctx.runOnClient(mc -> {
            cfg().beginnerTips = false;
            com.exemplo.paivapack.inventory.Tooltips.forget();
        });
        ok("dicas de iniciante");
    }

    private void wallet() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("⏣ The Garden");
        tab("Area: Garden", " Brass: 1,240");
        ctx.waitTicks(25);
        row("carteira", "Brass", "1,240");
        chest("SkyMart", Map.of(4, lore(named(Items.GOLD_INGOT, "SkyMart"), "Spend your Copper here", "", "Copper: 8,421")));
        esc();
        row("carteira", "Copper", "~8,421");
        tab("Area: Garden");
        ctx.waitTicks(25);
        row("carteira", "Brass", "~1,240");
        shots("carteira");
        ctx.getInput().resizeWindow(1920, 1080);
        board("⏣ The Garden", "Copper: 8,421");
        ctx.waitTicks(25);
        check(!rows("carteira").toString().contains("Copper"), "repetiu o que o placar mostra: " + rows("carteira"));
        tab("Area: Hub");
        board("Hub");
        for (int i = 0; i < 20 && !rows("carteira").equals("[]"); i++) ctx.waitTicks(5);
        check(rows("carteira").equals("[]"), "fora da ilha o painel devia sumir: " + rows("carteira"));
        ok("moedas da ilha");
    }

    private void souls() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        Map<Integer, ItemStack> list = Map.of(11, named(Items.PLAYER_HEAD, "Soul of Zombie Knight"), 12, named(Items.PLAYER_HEAD, "Soul of Skeleton Master"));
        chest("Souls", list);
        clickSlot(11);
        check(ctx.computeOnClient(mc -> mc.player.containerMenu.getCarried().getHoverName().getString()).contains("Zombie"), "sem a foice, o baú é um baú qualquer");
        esc();
        hold(real(Items.DIAMOND_HOE, "Reaper Scythe", "REAPER_SCYTHE", 1));
        ctx.waitTicks(10);
        ctx.getInput().holdKey(o -> o.keyShift);
        ctx.waitTicks(5);
        ctx.getInput().pressKey(o -> o.keyUse);
        ctx.waitTicks(3);
        ctx.getInput().releaseKey(o -> o.keyShift);
        chest("Souls", list);
        clickSlot(11);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "o primeiro clique apagou a alma");
        alert("Apagar esta alma?");
        ctx.takeScreenshot("almas");
        clickSlot(12);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "outra alma também pede dois cliques");
        clickSlot(12);
        check(ctx.computeOnClient(mc -> mc.player.containerMenu.getCarried().getHoverName().getString()).contains("Skeleton"), "o segundo clique devia passar");
        esc();
        server("clear @a");
        ok("almas da foice");
    }

    private void areaMusic() {
        board("Hub");
        tab("Area: Hub");
        java.nio.file.Path folder = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("paivapack/musica");
        String from = ctx.computeOnClient(mc -> {
            try {
                java.nio.file.Files.createDirectories(folder);
                var found = mc.getResourceManager().listResources("sounds/music/game", id -> id.getPath().endsWith(".ogg"));
                if (found.isEmpty()) found = mc.getResourceManager().listResources("sounds", id -> id.getPath().endsWith(".ogg"));
                var one = found.entrySet().iterator().next();
                try (var in = one.getValue().open()) {
                    java.nio.file.Files.write(folder.resolve("Hub.ogg"), in.readAllBytes());
                }
                java.nio.file.Files.writeString(folder.resolve("Garden.ogg"), "ID3 isto é um mp3 com o nome trocado");
                mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.01);
                mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(0.01);
                com.exemplo.paivapack.world.AreaMusic.look();
                cfg().areaMusic = true;
                return one.getKey().toString();
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        });
        ctx.waitTicks(120);
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.world.AreaMusic.playing()).equals("Hub.ogg"), "a música da ilha não tocou: " + from);
        boolean heard = ctx.computeOnClient(mc -> mc.getSoundManager().isActive((net.minecraft.client.resources.sounds.SoundInstance) song()));
        check(heard, "a música foi escolhida, mas o som não começou: " + from);
        tab("Area: Garden");
        ctx.waitTicks(120);
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.world.AreaMusic.playing()).isEmpty(), "tocou um arquivo que não é Ogg, ou a música da outra ilha seguiu");
        ctx.runOnClient(mc -> cfg().areaMusic = false);
        ok("música por ilha");
    }

    private static Object song() {
        try {
            var f = com.exemplo.paivapack.world.AreaMusic.class.getDeclaredField("song");
            f.setAccessible(true);
            return f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void month() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub", "Purse: 1,000,000");
        tab("Area: Hub");
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> com.exemplo.paivapack.Notes.book().under("").keySet().stream().filter(k -> k.startsWith("tempo.") || k.startsWith("extrato.")).toList().forEach(com.exemplo.paivapack.Notes.book()::remove));
        command("/mes");
        settle(700);
        shots("mes-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ctx.runOnClient(mc -> {
            var book = com.exemplo.paivapack.Notes.book();
            java.time.YearMonth now = java.time.YearMonth.now();
            for (java.time.YearMonth m : List.of(now.minusMonths(1), now)) {
                for (int d = 1; d <= m.lengthOfMonth(); d++) {
                    if (d % 5 == 0) continue;
                    long day = m.atDay(d).toEpochDay();
                    book.set("tempo." + day, 20 + d * 37 % 260);
                    book.set("extrato." + day + (d % 7 == 0 ? ".SHOP.out" : ".PLAY.in"), 1_000_000L * (3 + d * 13 % 40));
                }
                String[] floors = {"F7", "F7", "F7", "M4", "M4", "F5"};
                for (int i = 0; i < floors.length; i++) {
                    var r = new com.exemplo.paivapack.core.RunLog.Run();
                    r.floor = floors[i];
                    r.when = m.atDay(2 + i * 3).atTime(20, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                    r.time = 420_000 - i * 17_000L;
                    com.exemplo.paivapack.world.RunCoach.log().add(r);
                }
                String[][] drops = {{"Necron's Handle", "LEGENDARY", "420000000"}, {"Warden Heart", "LEGENDARY", "54000000"}, {"Baby Yeti", "EPIC", "2400000"}, {"Baby Yeti", "EPIC", "2400000"}, {"Judgement Core", "LEGENDARY", "180000000"}};
                for (int i = 0; i < drops.length; i++) {
                    var d = new com.exemplo.paivapack.core.DropLog.Drop();
                    d.name = drops[i][0];
                    d.tier = drops[i][1];
                    d.worth = Long.parseLong(drops[i][2]);
                    d.when = m.atDay(3 + i * 4).atTime(21, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                    com.exemplo.paivapack.world.Drops.log().add(d);
                }
            }
        });
        command("/month");
        settle(900);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.MonthScreen), "/month não abriu");
        shots("mes");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("before");
        settle(700);
        shots("mes-anterior");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ok("retrospectiva do mês");
    }

    private void coinGoals() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            var book = com.exemplo.paivapack.Notes.book();
            book.under("extrato.").keySet().forEach(k -> book.remove("extrato." + k));
            long today = com.exemplo.paivapack.world.Purse.today();
            book.set("extrato." + (today - 1) + ".PLAY.in", 40_000_000);
            book.set("extrato." + today + ".PLAY.in", 40_000_000);
            Market.set(Prices.parse("{\"products\":{\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1000,\"buyPrice\":1200}}}}", "{\"HYPERION\":900000000,\"TERMINATOR\":620000000}"));
        });
        command("/metas");
        settle(600);
        shots("metas-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        tab("Area: Hub");
        board("Hub", "Purse: 120,000,000");
        ctx.waitTicks(25);
        tell("You have deposited 1,000,000 coins! You now have 400M coins in your account!");
        ctx.runOnClient(mc -> mc.gui.setScreen(new ItemScreen(null, "HYPERION", ItemStack.EMPTY)));
        settle(900);
        shots("metas-no-item");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("goal");
        settle(600);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.GoalScreen && cfg().goals.size() == 1), "o botão não criou a meta");
        tap("coins");
        ctx.getInput().typeChars("50m");
        press(GLFW.GLFW_KEY_ENTER);
        check(is(mc -> cfg().goals.size() == 2 && cfg().goals.getFirst().coins == 50_000_000), "a quantia não virou meta");
        ctx.runOnClient(mc -> com.exemplo.paivapack.inventory.Goals.start(new com.exemplo.paivapack.core.Goal("TERMINATOR", 1)));
        tap("goal:2");
        check(is(mc -> cfg().goals.getFirst().id.equals("HYPERION")), "clicar não pôs a meta no painel");
        shots("metas");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("more:0");
        check(is(mc -> cfg().goals.getFirst().amount == 2), "o + não aumentou a quantidade");
        tap("less:0");
        tap("remove:1");
        check(is(mc -> cfg().goals.size() == 2 && cfg().goals.getFirst().amount == 1), "o - ou o Tirar falhou");
        esc2();
        row("metas", "Falta", "380M");
        row("metas", "No seu ritmo", "10 dias");
        settle(6100); // depois do banco, espera a bolsa
        board("Hub", "Purse: 520,000,000");
        ctx.waitTicks(25);
        alert("Já dá: Hyperion");
        // Guardar tudo: o banco sobe antes de a bolsa descer, e o zero é de verdade
        ctx.runOnClient(mc -> com.exemplo.paivapack.inventory.Goals.start(new com.exemplo.paivapack.core.Goal("", 1_000_000_000)));
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> Alerts.show("teste", 0xFFFFFF));
        tell("You have deposited 520,000,000 coins! You now have 920M coins in your account!");
        ctx.waitTicks(25);
        check(!is(mc -> Alerts.last().contains("Já dá")), "contou as moedas duas vezes: " + ctx.computeOnClient(mc -> Alerts.last()));
        board("Hub", "Purse: 0");
        ctx.waitTicks(25);
        check(is(mc -> com.exemplo.paivapack.inventory.Goals.purse() == 520_000_000), "um zero de um instante apagou a bolsa");
        settle(5500);
        ctx.waitTicks(25);
        check(is(mc -> com.exemplo.paivapack.inventory.Goals.coins() == 920_000_000), "guardou tudo e a conta ficou em " + ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.Goals.coins()));
        check(!is(mc -> Alerts.last().contains("Já dá")), "avisou uma meta que não dá");
        board("Hub");
        ok("metas de moedas");
    }

    private void coach() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            var log = com.exemplo.paivapack.world.RunCoach.log();
            String me = mc.getUser().getName();
            for (int i = 0; i < 12; i++) {
                var run = new com.exemplo.paivapack.core.RunLog.Run();
                run.floor = "F7";
                run.when = System.currentTimeMillis() - (12 - i) * 600_000L;
                run.score = i % 4 == 0 ? 285 : 304;
                run.skill = i % 4 == 0 ? 86 : 100;
                run.explore = i % 3 == 0 ? 92 : 100;
                run.speed = 100;
                run.parts.put("blood", 62_000L - i * 500);
                run.parts.put("watcher", 48_000L + i % 3 * 4000);
                run.parts.put("portal", 41_000L + i % 5 * 3000);
                run.parts.put("maxor", 33_000L);
                run.parts.put("storm", 52_000L + i % 4 * 2000);
                run.parts.put("terminals", i == 3 ? 48_000L : 86_000L - i * 1000);
                run.parts.put("goldor", 14_000L);
                run.parts.put("end", 61_000L + i % 2 * 5000);
                run.time = run.parts.values().stream().mapToLong(p -> p).sum() + 2000;
                if (i % 4 == 0) run.falls.add(new com.exemplo.paivapack.core.RunLog.Fall(me, "Goldor", 200_000));
                log.add(run);
            }
        });
        command("/treinador");
        settle(700);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.RunScreen), "o /treinador não abriu");
        shots("treinador");
        esc();
        ok("treinador");
    }

    /** Uma troca aberta, com o que cada lado pôs. */
    private void trade(Map<Integer, ItemStack> first, Map<Integer, ItemStack> then) {
        SimpleContainer content = new SimpleContainer(45);
        first.forEach(content::setItem);
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x5, id, inv, content, 5), Component.literal("You                  Bia"))));
        ctx.waitTicks(20);
        if (then == null) return;
        world.getServer().runOnServer(s -> then.forEach(content::setItem));
        ctx.waitTicks(12);
    }

    private static ItemStack own(String name, String id, String uuid) {
        return tagged(real(Items.IRON_SWORD, name, id, 1), t -> t.putString("uuid", uuid));
    }

    private void trades() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1000,\"buyPrice\":1200}}}}", "{\"HYPERION\":900000000,\"ASPECT_OF_THE_END\":120000}")));
        ItemStack coins = lore(named(Items.PLAYER_HEAD, "850M coins"), "Lump-sum amount", "", "(850,000,000)");
        Map<Integer, ItemStack> fair = Map.of(0, coins, 5, own("Hyperion", "HYPERION", "aaa"), 6, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 64));
        trade(fair, null);
        List<String> seen = ctx.computeOnClient(mc -> ranking());
        check(seen.stream().anyMatch(l -> l.startsWith("Moedas") && l.endsWith("850M")), "moedas da troca: " + seen);
        check(seen.stream().anyMatch(l -> l.startsWith("Você ganha") && l.endsWith("50.1M")), "saldo da troca: " + seen);
        check(seen.stream().anyMatch(l -> l.startsWith("-10%") && l.endsWith("810.1M")) && seen.stream().anyMatch(l -> l.startsWith("Sua oferta") && l.endsWith("-6%")), "quanto oferecer: " + seen);
        shots("troca");
        esc();
        ctx.getInput().resizeWindow(1920, 1080);
        trade(fair, Map.of(5, own("Hyperion", "ASPECT_OF_THE_END", "bbb")));
        seen = ctx.computeOnClient(mc -> ranking());
        check(seen.stream().anyMatch(l -> l.startsWith("Hyperion") && l.endsWith("tirou")), "o golpe da troca passou: " + seen);
        check(seen.getFirst().startsWith("Você perde") && seen.get(2).startsWith("Hyperion"), "o saldo e o aviso não estão no topo: " + seen);
        alert("Bia tirou Hyperion");
        shots("troca-golpe");
        seen = ctx.computeOnClient(mc -> ranking());
        check(seen.stream().anyMatch(l -> l.startsWith("Hyperion") && l.endsWith("tirou")), "mudar o tamanho da janela apagou o aviso: " + seen);
        esc();
        ctx.getInput().resizeWindow(1920, 1080);
        // Um livro com o mesmo nome e outro encanto dentro, sem número próprio
        ItemStack good = tagged(real(Items.ENCHANTED_BOOK, "Enchanted Book", "ENCHANTED_BOOK", 1), t -> t.putInt("ultimate_x", 5));
        ItemStack bad = tagged(real(Items.ENCHANTED_BOOK, "Enchanted Book", "ENCHANTED_BOOK", 1), t -> t.putInt("ultimate_x", 1));
        trade(Map.of(5, good), Map.of(5, bad));
        seen = ctx.computeOnClient(mc -> ranking());
        check(seen.stream().anyMatch(l -> l.startsWith("Enchanted Book") && l.endsWith("tirou")), "a troca do livro passou: " + seen);
        esc();
        tell("[Auction] MrBaiacu outbid you by 59,083 coins for Firedust Dagger CLICK");
        alert("Cobriram seu lance: Firedust Dagger +59.1k");
        tell("[Auction] EuropaPlus bought Atmospheric Filter for 2,650,000 coins CLICK");
        check(is(mc -> String.valueOf(com.exemplo.paivapack.hud.Alerts.last()).startsWith("Atmospheric Filter vendido por 2.")), "o aviso da venda não veio");
        ok("troca protegida");
    }

    private void carries() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().carries.clear());
        server("kill @e[type=!player]");
        server("tp @a 0.5 -60 0.5 0 0");
        board("Hub");
        tab("Area: Hub");
        command("/carry");
        settle(700);
        shots("carry-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("add");
        ctx.getInput().typeChars("Leo 3");
        press(GLFW.GLFW_KEY_ENTER);
        check(is(mc -> cfg().carries.size() == 1), "o campo não anotou o cliente");
        esc();
        command("/carry Bia 2 1.2m");
        for (int n = 1; n <= 2; n++) {
            server("summon enderman 0.5 -60 6.5 {NoAI:1b,Silent:1b,Tags:[\"alvo\"]}");
            server(sign("0.5 -57.3 6.5", "Spawned by: Bia"));
            ctx.waitTicks(30);
            int before = n - 1;
            check(is(mc -> cfg().carries.getLast().done == before), "contou antes de morrer");
            server("kill @e[type=enderman]");
            server("kill @e[type=armor_stand]");
            ctx.waitTicks(30);
            int now = n;
            check(is(mc -> cfg().carries.getLast().done == now), "o boss de Bia não contou, vez " + n + ": " + ctx.computeOnClient(mc -> cfg().carries.getLast().done));
            check(lastChat().contains("Bia " + n + "/2"), "faltou o botão do grupo: " + lastChat());
            if (n == 1) settle(3000);
        }
        alert("Carry pronto: Bia");
        tell("Trade completed with [MVP+] Bia!");
        tell(" + 2M coins");
        ctx.waitTicks(3);
        check(lastChat().contains("faltam 400k"), "o pagamento: " + lastChat());
        tab("Area: Catacombs", "[120] Leo (Mage XLII)");
        ctx.waitTicks(25);
        tell("                  ☠ Defeated Necron in 05m 20s");
        ctx.waitTicks(5);
        check(is(mc -> cfg().carries.getFirst().done == 1 && cfg().carries.getLast().done == 2), "a dungeon contou errado");
        settle(1200);
        shots("carry-painel");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        command("/carry");
        settle(800);
        shots("carry");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        sent.clear();
        tap("tell:1");
        ctx.waitTicks(3);
        check(sent.equals(List.of("pc Bia 2/2, falta pagar 400k")), "avisar mandou " + sent);
        tap("more:0");
        check(is(mc -> cfg().carries.getFirst().done == 2), "o mais não somou");
        tap("remove:1");
        check(is(mc -> cfg().carries.size() == 1), "não tirou o cliente");
        esc();
        ctx.runOnClient(mc -> cfg().carries.clear());
        ok("contador de carry");
    }

    private void ledger() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> com.exemplo.paivapack.Notes.book().under("extrato.").keySet().forEach(k -> com.exemplo.paivapack.Notes.book().remove("extrato." + k)));
        tab("Area: Hub");
        board("Hub", "Bits: 10");
        ctx.waitTicks(25);
        command("/extrato");
        settle(700);
        shots("extrato-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        board("Hub", "Purse: 10,000,000");
        ctx.waitTicks(30);
        board("Hub", "Purse: 6,200,000");
        ctx.waitTicks(10);
        tell("You purchased Wither Leggings for 3,800,000 coins!");
        ctx.waitTicks(20);
        settle(6000);
        board("Hub", "Purse: 6,250,000 (+50,000)");
        ctx.waitTicks(25);
        settle(5000);
        ctx.waitTicks(25);
        String kept = ctx.computeOnClient(mc -> com.exemplo.paivapack.Notes.book().under("extrato.").toString().replaceAll("\\d+\\.(?=[A-Z])", ""));
        check(kept.equals("{AUCTION.out=3800000, PLAY.in=50000}"), "o extrato anotou errado: " + kept);
        ctx.runOnClient(mc -> {
            long today = com.exemplo.paivapack.world.Purse.today();
            long[] nets = {4, -9, 12, 7, 0, -3, 15, 22, -14, 6, 9, 3, 18, -6, 11, 5, 0, 26, -20, 8, 13, 2, 7, -4, 16, 9, -11, 21, 6};
            for (int i = 0; i < nets.length; i++) {
                String day = "extrato." + (today - 1 - i) + ".";
                com.exemplo.paivapack.Notes.book().set(day + "BAZAAR." + (nets[i] < 0 ? "out" : "in"), Math.abs(nets[i]) * 1_000_000);
                com.exemplo.paivapack.Notes.book().set(day + "PLAY.in", 1_300_000);
                if (i % 5 == 0) com.exemplo.paivapack.Notes.book().set(day + "DEATH.out", 120_000);
                if (i % 7 == 0) com.exemplo.paivapack.Notes.book().set(day + "BANK.in", 20_000_000);
            }
        });
        command("/extrato");
        settle(900);
        shots("extrato-hoje");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("span:30");
        settle(1200);
        shots("extrato-mes");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("span:7");
        settle(900);
        shots("extrato-semana");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        ok("extrato");
    }

    private void drops() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Crimson Isle");
        tab("Area: Crimson Isle");
        ctx.waitTicks(25);
        command("/drops");
        settle(700);
        shots("drops-vazio");
        esc();
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{}}", "{\"WARDEN_HEART\":54000000,\"PET-BABY_YETI-EPIC\":2400000,\"NECRON_HANDLE\":420000000}")));
        ctx.runOnClient(mc -> cfg().dropReel = false);
        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        tell("§5§lINSANE DROP! §7(§6Warden Heart§7) §b(+§b312% §b✯ Magic Find§b)");
        ctx.waitTicks(3);
        alert("Warden Heart [+54m]");
        ctx.runOnClient(mc -> com.exemplo.paivapack.Notes.book().set("dry.Baby Yeti", 311));
        tell("§6§lPET DROP! §r§5Baby Yeti §r§b(+§r§b168% §r§b✯ Magic Find§r§b)");
        ctx.waitTicks(3);
        alert("Baby Yeti [+2.4m] depois de 311");
        tell("§d§lWOW! §b[MVP§c+§b] Outro§f §6found a §5Byzantium Dye §8#12§6!");
        tell("§d§lWOW! §b[MVP§c+§b] " + me + "§f §6found a §5Byzantium Dye §8#13§6!");
        tell("§6§lRARE DROP! §fNada Conhecido");
        ctx.waitTicks(5);
        String kept = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Drops.log().since(0).stream().map(d -> d.name + "|" + d.tier + "|" + d.worth + "|" + d.find + "|" + d.place).toList().toString());
        check(kept.equals("[Byzantium Dye||0|0|Crimson Isle, Baby Yeti|EPIC|2400000|168|Crimson Isle, Warden Heart||54000000|312|Crimson Isle]"), "os drops guardados: " + kept);
        ctx.runOnClient(mc -> {
            String[] names = {"Necron's Handle", "Judgement Core", "Warden Heart", "Summoning Eye", "Shadow Fury", "Overflux Capacitor", "Giant's Sword", "Dark Claymore", "Volta", "Implosion"};
            long[] worth = {420_000_000, 210_000_000, 53_000_000, 1_400_000, 38_000_000, 27_000_000, 160_000_000, 230_000_000, 900_000, 130_000_000};
            for (int i = 0; i < 40; i++) {
                int at = i * 7 % names.length;
                var d = new com.exemplo.paivapack.core.DropLog.Drop();
                d.name = names[at];
                d.id = java.util.Objects.requireNonNullElse(com.exemplo.paivapack.inventory.ItemDrawer.id(d.name), "");
                d.worth = worth[at];
                d.find = 120 + i * 5;
                d.place = i % 3 == 0 ? "The End" : "Catacombs";
                d.when = System.currentTimeMillis() - (40 - i) * 19L * 3_600_000;
                com.exemplo.paivapack.world.Drops.log().add(d);
            }
        });
        command("/drops");
        settle(900);
        shots("drops");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("item:0");
        settle(500);
        shots("drops-item");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("span:1");
        settle(500);
        check(is(mc -> ((com.exemplo.paivapack.ui.InkScreen) mc.gui.screen()).spot("item:0") != null), "sem os drops de hoje");
        esc();
        ok("historico de drops");
    }

    private void mayor() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(25);
        command("/prefeito");
        settle(500);
        shots("prefeito-sem-resposta");
        esc();
        ctx.getInput().resizeWindow(1920, 1080);
        long now = System.currentTimeMillis();
        int year = com.exemplo.paivapack.core.SkyTime.year(now) - (com.exemplo.paivapack.core.Election.changeIn(now) <= 88 * 1_200_000L ? 2 : 1);
        com.exemplo.paivapack.world.Mayor.source = () -> resource("eleicao.json").replaceFirst("\"year\": ?532", "\"year\":" + year);
        ctx.runOnClient(mc -> {
            com.exemplo.paivapack.Notes.book().set("prefeito.ano", year - 1);
            com.exemplo.paivapack.world.Mayor.forget();
        });
        ctx.waitTicks(30);
        settle(500);
        ctx.waitTicks(30);
        check(lastChat().contains("Novo prefeito: Paul (Marauder, EZPZ, Benediction)"), "não avisou do prefeito novo: " + lastChat());
        command("/prefeito");
        settle(900);
        shots("prefeito");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("vote:Finnegan");
        settle(400);
        shots("prefeito-candidato");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        board("The Catacombs (F7)", "Cleared: 50% (150)");
        tab("Dungeon: Catacombs", "Team Deaths: 0", " Secrets Found: 50.0%", " Crypts: 2", " Completed Rooms: 18", "Puzzles: (0)");
        ctx.waitTicks(25);
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        ctx.waitTicks(30);
        int bonus = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Dungeon.run().points().bonus());
        check(bonus == 12, "com o Paul, 2 criptas dão 12 de bônus, e deu " + bonus);
        com.exemplo.paivapack.world.Mayor.source = () -> { throw new java.io.IOException("sem internet no teste"); };
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.Mayor.forget());
        ok("prefeito");
    }

    private static ItemStack rolled(String name, String modifier) {
        return tagged(lore(real(Items.IRON_SWORD, name, "HYPERION", 1), "Damage: +260", "", "LEGENDARY DUNGEON SWORD"), t -> {
            t.putString("uuid", "aaa");
            t.putString("modifier", modifier);
        });
    }

    private void reforge() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(25);
        SimpleContainer content = new SimpleContainer(45);
        content.setItem(13, rolled("Spicy Hyperion", "spicy"));
        content.setItem(22, lore(named(Items.ANVIL, "Reforge Item"), "Cost", "500 Coins", "", "Click to reforge!"));
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x5, id, inv, content, 5), Component.literal("Reforge Item"))));
        ctx.waitTicks(20);
        List<String> seen = ctx.computeOnClient(mc -> ranking());
        check(seen.size() == 9 && seen.contains("Spicy |  | 80 CD, 10 Atk Speed"), "lista de reforges: " + seen);
        shots("reforge");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(5);
        double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        int heroic = seen.indexOf(seen.stream().filter(l -> l.startsWith("Heroic")).findFirst().orElseThrow());
        int[] at = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ProfitPanel.at(heroic));
        ctx.getInput().setCursorPos(at[0] * gui, at[1] * gui);
        ctx.waitTicks(3);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        shots("reforge-escolhida");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        boolean[] kept = ctx.computeOnClient(mc -> {
            var chest = (net.minecraft.client.gui.screens.inventory.ContainerScreen) mc.gui.screen();
            var button = chest.getMenu().getSlot(22);
            return new boolean[] {com.exemplo.paivapack.inventory.ReforgeGuard.keeps(chest, button), com.exemplo.paivapack.inventory.ReforgeGuard.keeps(chest, button),
                    com.exemplo.paivapack.inventory.ReforgeGuard.keeps(chest, chest.getMenu().getSlot(13))};
        });
        check(!kept[0] && kept[1] && !kept[2], "o primeiro clique passa, o apressado espera, e os outros lugares seguem livres: " + java.util.Arrays.toString(kept));
        tell("You reforged your Spicy Hyperion into a Fair Hyperion!");
        world.getServer().runOnServer(s -> content.setItem(13, rolled("Fair Hyperion", "fair")));
        ctx.waitTicks(10);
        check(!is(mc -> com.exemplo.paivapack.inventory.ReforgeGuard.keeps((net.minecraft.client.gui.screens.inventory.ContainerScreen) mc.gui.screen(),
                ((net.minecraft.client.gui.screens.inventory.ContainerScreen) mc.gui.screen()).getMenu().getSlot(22))), "o segundo clique não passou");
        world.getServer().runOnServer(s -> content.setItem(13, rolled("Heroic Hyperion", "heroic")));
        ctx.waitTicks(12);
        alert("Saiu Heroic");
        int[] slot = ctx.computeOnClient(mc -> {
            var chest = (net.minecraft.client.gui.screens.inventory.ContainerScreen) mc.gui.screen();
            var where = (com.exemplo.paivapack.mixin.ContainerScreenAccessor) chest;
            var button = chest.getMenu().getSlot(22);
            return new int[] {where.paivapack$left() + button.x + 8, where.paivapack$top() + button.y + 8};
        });
        ctx.getInput().setCursorPos(slot[0] * gui, slot[1] * gui);
        ctx.waitTicks(3);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "o clique passou com a reforge certa no item");
        shots("reforge-saiu");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        ok("reforge certa");
    }

    private void peek() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        for (int i = 1; i <= 60; i++) tell("Party > [MVP+] Bia: mensagem numero " + i);
        tell("[NPC] Mort: a ultima de todas");
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x5, id, inv, new SimpleContainer(45), 5), Component.literal("Chest"))));
        ctx.waitTicks(25);
        ctx.getInput().holdKey(GLFW.GLFW_KEY_Z);
        settle(500);
        ctx.takeScreenshot("espiar-1080");
        ctx.getInput().scroll(10);
        settle(500);
        ctx.takeScreenshot("espiar-roda-1080");
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_Z);
        ctx.waitTicks(5);
        ctx.takeScreenshot("espiar-solto-1080");
        check(is(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen), "espiar fechou o menu");
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(5);
        ctx.getInput().holdKey(GLFW.GLFW_KEY_Z);
        settle(500);
        ctx.takeScreenshot("espiar-480");
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_Z);
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        ok("espiar o chat");
    }

    private void classes() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("The Catacombs (F7)", "Cleared: 0% (0)");
        tab("Dungeon: Catacombs", "[312] Ana (Mage XLII)", "[45] [MVP+] Bia (Mage IX)", "[200] Caio (Tank XX)", "[201] Davi (Archer XX)", "[202] Edu (Berserk XX)");
        ctx.waitTicks(25);
        settle(4500);
        ctx.waitTicks(25);
        alert("2 Mage: Ana e Bia. Falta Healer");
        tell("Caio is now ready!");
        ctx.waitTicks(10);
        row("classes", "Healer", "falta");
        row("classes", "Mage", "Ana, Bia");
        shots("classes");
        ctx.getInput().resizeWindow(1920, 1080);
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        ctx.waitTicks(25);
        check(rows("classes").equals("[]") || rows("classes").isEmpty(), "as classes ficaram na tela com a corrida andando: " + rows("classes"));
        ok("classes do grupo");
    }

    private void death() {
        command("/morte");
        settle(500);
        shots("morte-vazia");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        tell("Your Bonzo's Mask saved your life!");
        long[][] life = {{24_800, 900}, {24_800, 600}, {19_300, 700}, {20_100, 500}, {17_400, 600}, {5_100, 400}, {6_000, 300}};
        for (long[] l : life) {
            bar("§c" + l[0] + "/24800❤     §a1200§a❈ Defense     §b900/900✎ Mana");
            settle((int) l[1]);
        }
        tell(" ☠ You were killed by Shadow Assassin and became a ghost.");
        ctx.waitTicks(10);
        check(lastChat().startsWith("Shadow Assassin: 24.8k de vida em ") && lastChat().contains("Maior golpe: 12.3k. Em recarga: Bonzo's Mask 2:"), "resumo da morte: " + lastChat());
        command("/morte");
        settle(800);
        shots("morte");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        ctx.getInput().setCursorPos(700, 600);
        settle(200);
        ctx.takeScreenshot("morte-mouse");
        esc();
        tell(" ☠ You fell into the void.");
        ctx.waitTicks(5);
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Deaths.all().size()) == 2, "a segunda morte não entrou");
        command("/morte");
        settle(500);
        tap("older");
        settle(500);
        esc();
        ok("como voce morreu");
    }

    /** O centro de um espaço do baú, para clicar de verdade nele. */
    private void clickSlot(int slot) { container(16 + 18 * (slot % 9), 26 + 18 * (slot / 9)); }

    private void floorMoney() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Dungeon Hub");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> {
            Market.set(Prices.parse("{\"products\":{\"ESSENCE_WITHER\":{\"quick_status\":{\"sellPrice\":20000}}}}", "{}"));
            var log = com.exemplo.paivapack.world.RunCoach.log();
            long from = System.currentTimeMillis() - 7_200_000;
            for (int i = 0; i < 8; i++) {
                var run = new com.exemplo.paivapack.core.RunLog.Run();
                run.floor = i < 5 ? "F7" : "M5";
                run.when = from + i * 420_000L;
                run.time = 330_000 - i * 4000L;
                run.score = 300;
                run.xp = i < 5 ? 28_400 : 45_000;
                log.add(run);
            }
        });
        ctx.runOnClient(mc -> cfg().chestFees = false);
        ItemStack bedrock = lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "50,000 Coins");
        Map<Integer, ItemStack> runs = Map.of(10, lore(named(Items.PLAYER_HEAD, "Master Mode The Catacombs"), "Floor V", "", "No chests opened yet!"),
                11, lore(named(Items.PLAYER_HEAD, "The Catacombs"), "Floor VII", "", "Opened Chest: Wood"));
        for (int run : new int[] {10, 11}) {
            chest("Croesus", runs);
            clickSlot(run);
            esc();
            chest("Bedrock Chest", Map.of(11, named(Items.PLAYER_HEAD, "Wither Essence x100"), 31, bedrock.copy()));
            clickSlot(31);
            esc();
        }
        String kept = ctx.computeOnClient(mc -> com.exemplo.paivapack.Notes.book().under("baus.").toString());
        check(kept.contains("M5=1950000") && kept.contains("F7=1950000") && kept.contains("vezes.M5=1") && !kept.contains("vezes.F7"), "lucro por andar: " + kept);
        ctx.runOnClient(mc -> {
            com.exemplo.paivapack.core.FloorMoney.add(com.exemplo.paivapack.Notes.book(), "F7", 3_100_000, true);
            com.exemplo.paivapack.Notes.book().set("cata.xp", 210_000_000L);
        });
        command("/corrida");
        settle(600);
        tap("page:5");
        settle(500);
        tap("gain:1");
        settle(300);
        shots("moedas-por-andar");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("gain:0");
        tap("page:2");
        settle(500);
        shots("historico-com-lucro");
        esc();
        ctx.runOnClient(mc -> {
            var seen = new com.exemplo.paivapack.core.Reroll();
            var book = com.exemplo.paivapack.Notes.book();
            for (int i = 0; i < 12; i++) {
                seen.saw(book, "F7", "Bedrock", "b" + i, i == 5 ? 41_000_000 : i % 3 == 0 ? -800_000 : 2_600_000);
                seen.saw(book, "F7", "Obsidian", "o" + i, i % 2 == 0 ? 1_400_000 : -300_000);
                if (i < 7) seen.saw(book, "F7", "Emerald", "e" + i, 380_000);
                if (i < 3) seen.saw(book, "F7", "Wood", "w" + i, 90_000);
                if (i < 2) seen.saw(book, "F7", "Diamond", "d" + i, -100_000);
            }
        });
        command("/baus");
        settle(600);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.ChestScreen), "o /baus não abriu");
        tap("floor:F7");
        settle(500);
        shots("baus-por-andar");
        esc();
        ctx.runOnClient(mc -> { // a cena da Kismet conta os baús dela do zero
            var book = com.exemplo.paivapack.Notes.book();
            List.copyOf(book.under("sorteio.").keySet()).forEach(k -> book.remove("sorteio." + k));
        });
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            var book = com.exemplo.paivapack.Notes.book();
            for (String f : new String[] {"M5", "F7"}) com.exemplo.paivapack.core.FloorMoney.add(book, f, 2_000_000, true);
        });
        chest("Croesus", Map.of(10, runs.get(10).copy(), 11, runs.get(10).copy(), 12, lore(named(Items.PLAYER_HEAD, "The Catacombs"), "Floor VII", "", "No chests opened yet!"),
                13, runs.get(11).copy(), 14, lore(named(Items.PLAYER_HEAD, "The Catacombs"), "Floor I", "", "No chests opened yet!")));
        String waiting = ctx.computeOnClient(PaivaPackGameTest::sums);
        check(waiting.startsWith("4 corridas para abrir ~") && waiting.contains("\nM5  2x ~") && waiting.contains("\nF7 ~") && waiting.contains("\nF1 sem média"), "o que o Croesus guarda: " + waiting);
        hovered("croesus-por-abrir", 10);
        esc();
        ok("lucro por andar");
    }

    private void priceAlert() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            try {
                ItemDrawer.set(Catalog.parse(new StringReader("{\"items\":[{\"id\":\"VALKYRIE\",\"name\":\"Valkyrie\",\"material\":\"IRON_SWORD\",\"tier\":\"LEGENDARY\",\"category\":\"SWORD\"}]}")));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            Market.set(Prices.parse("{\"products\":{}}", "{\"VALKYRIE\":480000000}"));
            mc.gui.setScreen(new ItemScreen(null, "VALKYRIE", ItemStack.EMPTY));
        });
        settle(900);
        shots("aviso-de-preco");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("watch");
        ctx.getInput().typeChars("450m");
        press(GLFW.GLFW_KEY_ENTER);
        check(is(mc -> cfg().priceWatches.size() == 1 && !cfg().priceWatches.getFirst().up), "o aviso não foi guardado");
        settle(300);
        shots("aviso-de-preco-marcado");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("unwatch");
        check(is(mc -> cfg().priceWatches.isEmpty()), "o aviso não saiu");
        esc();
        command("/avisarpreco 450m valkyrie");
        ctx.waitTicks(30);
        check(is(mc -> cfg().priceWatches.size() == 1), "avisou cedo demais, ou não guardou");
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{}}", "{\"VALKYRIE\":449000000}")));
        ctx.waitTicks(30);
        alert("Valkyrie caiu para 449M");
        check(is(mc -> cfg().priceWatches.isEmpty()), "o aviso ficou depois de avisar");
        ok("aviso de preço");
    }

    private void clothes() {
        server("item replace entity @a armor.chest with diamond_chestplate[custom_data={id:\"DIVAN_CHESTPLATE\"}]");
        ctx.runOnClient(mc -> { for (int i = 0; i < 4; i++) com.exemplo.paivapack.world.RunCoach.log().wore(List.of("-head", "STORM_CHESTPLATE", "-legs", "-feet")); });
        board("The Catacombs (F7)", "Cleared: 0% (0)");
        tab("Dungeon: Catacombs", "Team Deaths: 0");
        ctx.waitTicks(25);
        settle(2600);
        ctx.waitTicks(30);
        String said = ctx.computeOnClient(mc -> Alerts.last());
        check(said.startsWith("Fora do costume: ") && said.contains("Divan") && !said.contains("sem"), "não avisou da roupa: " + said);
        shots("roupa-errada");
        server("clear @a");
        ok("roupa errada");
    }

    private void today() {
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(25);
        tell("[NPC] Fetchur: thanks thats probably what i needed");
        tell("You claimed the Superpairs rewards!");
        tell("MITHRIL MINER Commission Complete! Visit the King to claim your rewards!");
        ctx.waitTicks(10);
        command("/hoje");
        settle(600);
        tap("add");
        ctx.getInput().typeChars("Regar a fazenda");
        press(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(5);
        check(is(mc -> cfg().dailyTasks.contains("Regar a fazenda")), "a tarefa não entrou na lista");
        shots("hoje");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("task:meu.Regar a fazenda");
        ctx.waitTicks(5);
        int left = ctx.computeOnClient(mc -> (int) com.exemplo.paivapack.core.Daily.tasks(com.exemplo.paivapack.Notes.book(), cfg().dailyTasks, System.currentTimeMillis()).stream().filter(com.exemplo.paivapack.core.Daily.Task::ready).count());
        check(left == 4, "faltavam 4 tarefas, e ficaram " + left);
        shots("hoje-marcada");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("remove:Regar a fazenda");
        ctx.waitTicks(5);
        check(is(mc -> cfg().dailyTasks.isEmpty()), "a tarefa não saiu");
        esc();
        ok("o que falta hoje");
    }

    private void salvageLine() {
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"ESSENCE_DRAGON\":{\"quick_status\":{\"sellPrice\":3000,\"buyPrice\":3200}}}}", "{\"STRONG_DRAGON_CHESTPLATE\":50000}")));
        ctx.waitTicks(10);
        ItemStack armor = tagged(real(Items.LEATHER_CHESTPLATE, "Strong Dragon Chestplate", "STRONG_DRAGON_CHESTPLATE", 1), t -> t.putInt("baseStatBoostPercentage", 50));
        List<String> foot = ctx.computeOnClient(mc -> {
            var chest = new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player);
            mc.gui.setScreen(chest);
            armor.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player, net.minecraft.world.item.TooltipFlag.NORMAL);
            return com.exemplo.paivapack.inventory.Tooltips.foot(armor).stream().map(r -> r.label() + "=" + r.value()).toList();
        });
        check(foot.stream().anyMatch(l -> l.startsWith("Desmanchar=50 Dragon (1")), "sem o valor de desmanchar: " + foot);
        esc();
        ok("vender ou desmanchar");
    }

    private void people() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            var p = com.exemplo.paivapack.world.Teammates.people();
            long now = System.currentTimeMillis();
            for (int i = 0; i < 14; i++) p.met(List.of("Jogador" + i), i % 3 == 0 ? Map.of("Jogador" + i, 2) : Map.of(), i % 2 == 0 ? "F7" : "M5", 285 + i, now - (i + 2) * 86_400_000L);
            for (int i = 0; i < 5; i++) p.met(List.of("Ana", "Beto"), Map.of("Beto", 2), "F7", 304, now - 86_400_000L);
        });
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(25);
        command("/gente Ana bom de Healer");
        tell("Party Finder > Ana joined the dungeon group! (Healer Level 42)");
        ctx.waitTicks(10);
        String said = lastChat();
        check(said.contains("Ana: 5 dungeons com você, nunca morreu, média 304. Sua nota: bom de Healer"), "a apresentação: " + said);
        tell("[MVP+] Desconhecido joined the party.");
        ctx.waitTicks(10);
        check(!lastChat().contains("Desconhecido: "), "apresentou quem nunca viu");
        command("/gente Beto");
        settle(600);
        shots("gente");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("note");
        ctx.getInput().typeChars("morre muito");
        settle(200);
        shots("gente-nota");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        press(GLFW.GLFW_KEY_ENTER);
        check(is(mc -> com.exemplo.paivapack.world.Teammates.people().get("Beto").note.equals("morre muito")), "a nota não ficou");
        tap("find");
        ctx.getInput().typeChars("healer");
        ctx.waitTicks(5);
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("person:Ana") != null && ((InkScreen) mc.gui.screen()).spot("person:Beto") == null), "a busca pela nota não filtrou");
        check(is(mc -> com.exemplo.paivapack.world.Teammates.people().get("Beto").note.equals("morre muito")), "a busca mexeu na nota");
        press(GLFW.GLFW_KEY_ENTER);
        tap("person:Ana");
        tap("forget");
        check(is(mc -> com.exemplo.paivapack.world.Teammates.people().get("Ana") == null), "não esqueceu");
        esc();
        ok("memória de jogadores");
    }

    /** As salas de verdade. O chão desta é inventado em volta da rota: aqui não há dungeon para visitar. */
    private void roomStudy() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            var data = DungeonData.load();
            var shape = new com.exemplo.paivapack.core.RoomShape(2);
            for (var step : data.routes("Altar-6").getFirst()) {
                if (step.path() != null) for (int[] p : step.path()) {
                    for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) if (Math.abs(x) + Math.abs(z) < 10) shape.set(p[0] + x, p[1] - 1, p[2] + z);
                }
            }
            try {
                shape.save(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("paivapack/salas/Altar-6.sala"));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            var secret = data.secrets("Altar-6").get(1);
            var book = com.exemplo.paivapack.world.RunCoach.book();
            for (int i = 0; i < 3; i++) {
                book.visit(new com.exemplo.paivapack.core.RunLog.Visit("Altar-6", 41_000, 5, 6));
                book.visit(new com.exemplo.paivapack.core.RunLog.Visit("Andesite-2", 22_000, 2, 2));
                book.missed("Altar-6", com.exemplo.paivapack.world.RunCoach.place(secret));
            }
        });
        command("/salas altar");
        for (int i = 0; i < 100 && is(mc -> !(mc.gui.screen() instanceof InkScreen k) || k.spot("next") == null); i++) ctx.waitTicks(2);
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("next") != null), "a sala não abriu com a rota");
        settle(900);
        shots("salas");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        press(GLFW.GLFW_KEY_RIGHT);
        press(GLFW.GLFW_KEY_RIGHT);
        ctx.getInput().setCursorPos(1200, 500);
        ctx.waitTicks(2);
        ctx.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(2);
        ctx.getInput().setCursorPos(1100, 580);
        ctx.waitTicks(2);
        ctx.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.getInput().scroll(0, 2);
        settle(500);
        shots("salas-girada");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("room:Andesite-2");
        settle(300);
        shots("salas-sem-chao");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("find");
        ctx.getInput().typeChars("lava");
        ctx.waitTicks(5);
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("room:Lava-Ravine-6") != null && ((InkScreen) mc.gui.screen()).spot("room:Altar-6") == null), "a busca não filtrou as salas");
        press(GLFW.GLFW_KEY_ESCAPE); // o primeiro só sai da busca
        esc();
        ok("estudo de sala");
    }

    /** Ao criar um BIN: o preço, as taxas e a faixa em que pedir menos rende mais. */
    private void askPrice() {
        ctx.getInput().resizeWindow(1920, 1080);
        String clipboard = ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard());
        try {
            ctx.runOnClient(mc -> com.exemplo.paivapack.inventory.Market.set(Prices.parse("{\"products\":{}}", "{\"TESTE_LEILAO\":10050000}")));
            chest("Create BIN Auction", Map.of(13, real(Items.DIAMOND_SWORD, "Espada de Teste", "TESTE_LEILAO", 1)));
            settle(1200);
            String shown = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ProfitPanel.shown().toString());
            for (String part : new String[] {"Pedir |  | 10,049,999", "Pedir |  | 9,999,999", "Taxas |  | -301.5k", "Taxas |  | -200k", "Sobra, sem a do tempo |  | 9.8M"}) {
                check(shown.contains(part), "quanto pedir sem \"" + part + "\": " + shown);
            }
            shots("quanto-pedir");
            ctx.getInput().resizeWindow(1920, 1080);
            ctx.waitTicks(5);
            int[] at = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ProfitPanel.at(2));
            double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
            ctx.getInput().setCursorPos(at[0] * gui, at[1] * gui);
            ctx.waitTicks(3);
            ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            ctx.waitTicks(5);
            check(is(mc -> mc.keyboardHandler.getClipboard().equals("10049999")), "o clique não copiou: " + ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard()));
        } finally {
            ctx.runOnClient(mc -> mc.keyboardHandler.setClipboard(clipboard)); // o texto copiado é da pessoa que usa o computador
        }
        esc();
        ok("quanto pedir no leilão");
    }

    private void reroll() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Dungeon Hub");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"ESSENCE_WITHER\":{\"quick_status\":{\"sellPrice\":20000}},\"KISMET_FEATHER\":{\"quick_status\":{\"sellPrice\":900000,\"buyPrice\":900000}},\"DUNGEON_CHEST_KEY\":{\"quick_status\":{\"sellPrice\":300000,\"buyPrice\":300000}}}}", "{}")));
        ItemStack open = lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "50,000 Coins");
        ItemStack again = lore(named(Items.FEATHER, "Reroll Chest"), "Click to reroll!");
        for (int i = 0; i < 10; i++) { // dez corridas no Croesus, com a lista de baús de cada uma
            chest("Croesus", Map.of(10, lore(named(Items.PLAYER_HEAD, "The Catacombs"), "Floor VII", "", "No chests opened yet!")));
            clickSlot(10);
            esc();
            chest("Catacombs - Floor VII", Map.of(11, lore(named(Items.PLAYER_HEAD, "Obsidian Chest"), "Contents", "Wither Essence x" + (20 + i), "", "Cost", "50,000 Coins"),
                    12, lore(named(Items.PLAYER_HEAD, "Bedrock Chest"), "Contents", "Wither Essence x" + (150 + i), "", "Cost", "50,000 Coins")));
            ctx.waitTicks(3);
            if (i == 9) shots("segundo-bau");
            esc();
            if (i == 4) {
                chest("Bedrock Chest", Map.of(11, named(Items.PLAYER_HEAD, "Wither Essence x40"), 31, open.copy(), 50, again.copy()));
                ctx.waitTicks(12);
                String few = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ChestValue.answer());
                check(few.equals("Kismet: Bedrock no F7 5 de 10 baús vistos"), "poucos baús: " + few);
                esc();
            }
        }
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        chest("Bedrock Chest", Map.of(11, named(Items.PLAYER_HEAD, "Wither Essence x40"), 31, open.copy(), 50, again.copy()));
        ctx.waitTicks(12);
        String good = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ChestValue.answer());
        check(good.equals("Vale sortear de novo +1.4M"), "a conta da Kismet: " + good);
        shots("kismet");
        esc();
        chest("Bedrock Chest", Map.of(11, named(Items.PLAYER_HEAD, "Wither Essence x400"), 31, open.copy(), 50, again.copy()));
        ctx.waitTicks(12);
        String bad = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ChestValue.answer());
        check(bad.startsWith("Melhor não usar a Kismet -"), "um baú bom: " + bad);
        esc();
        chest("Bedrock Chest", Map.of(11, named(Items.PLAYER_HEAD, "Wither Essence x40"), 31, open.copy(), 50, lore(named(Items.FEATHER, "Reroll Chest"), "You already rerolled a chest!")));
        ctx.waitTicks(12);
        check(is(mc -> com.exemplo.paivapack.inventory.ChestValue.answer().isEmpty()), "a pena já foi usada e a conta continuou");
        esc();
        ok("kismet e segundo baú");
    }

    private void starCost() {
        ItemStack sword = tagged(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), t -> t.putInt("upgrade_level", 3));
        List<String> foot = ctx.computeOnClient(mc -> {
            try {
                ItemDrawer.set(Catalog.parse(new StringReader("{\"items\":[{\"id\":\"HYPERION\",\"name\":\"Hyperion\",\"material\":\"IRON_SWORD\",\"upgrade_costs\":["
                        + java.util.stream.Stream.of(150, 300, 500, 900, 1500).map(n -> "[{\"type\":\"ESSENCE\",\"essence_type\":\"WITHER\",\"amount\":" + n + "}]").collect(java.util.stream.Collectors.joining(",")) + "]}]}")));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            Market.set(Prices.parse("{\"products\":{\"ESSENCE_WITHER\":{\"quick_status\":{\"sellPrice\":3000,\"buyPrice\":4000}}}}", "{}"));
            mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            sword.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player, net.minecraft.world.item.TooltipFlag.NORMAL);
            return com.exemplo.paivapack.inventory.Tooltips.foot(sword).stream().map(r -> r.label() + "=" + r.value()).toList();
        });
        check(foot.contains("Próxima estrela=900 Wither (3.6M)") && foot.stream().anyMatch(l -> l.startsWith("As 2 que faltam=") && l.endsWith(" Wither (9.6M)")), "custo das estrelas: " + foot);
        esc();
        ok("custo das estrelas");
    }

    private void dungeonMeter() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(20);
        chest("Catacombs (F7) RNG Meter", Map.of(10, lore(real(Items.STICK, "Necron's Handle", "NECRON_HANDLE", 1), "Dungeon Score: 48,985/75,000", "", "SELECTED")));
        ctx.waitTicks(10);
        esc();
        tell("                      Team Score: 305 (S+)");
        ctx.waitTicks(10);
        check(lastChat().equals("Necron's Handle: 65%. Garantido em mais 85 corridas."), "medidor da dungeon: " + lastChat());
        tell("                      Team Score: 250 (A)");
        ctx.waitTicks(10);
        check(lastChat().equals("Necron's Handle: 65%. Esta corrida não somou."), "corrida ruim somou: " + lastChat());
        ok("medidor da dungeon");
    }

    private void fullBag() {
        board("Hub");
        tab("Area: Hub");
        server("clear @a");
        ctx.waitTicks(30);
        server("give @a minecraft:stone 2240");
        ctx.waitTicks(30);
        settle(2000);
        ctx.waitTicks(30);
        check(!is(mc -> "Inventário cheio".equals(com.exemplo.paivapack.hud.Alerts.last())), "avisou com um espaço livre");
        server("give @a minecraft:dirt 64");
        ctx.waitTicks(30);
        settle(2000);
        ctx.waitTicks(30);
        alert("Inventário cheio");
        server("clear @a");
        ctx.waitTicks(10);
        ok("inventario cheio");
    }

    private void clocks() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.runOnClient(mc -> com.exemplo.paivapack.Notes.book().remove("timer.Warp"));
        command("/tempos");
        settle(700);
        shots("tempos-vazio");
        esc();
        ctx.getInput().resizeWindow(1920, 1080);
        board("Dwarven Mines");
        tab("Area: Dwarven Mines", "Forges:", " 1) Refined Diamond: 2h 3m", " 2) Drill Motor: 1d 4h", " 3) Mithril Plate: 12s", " 4) EMPTY");
        ctx.waitTicks(30);
        board("Hub");
        tab("Area: Hub"); // longe das minas, a forja continua contando
        ctx.waitTicks(20); // o Tab da outra ilha precisa chegar antes de a forja acabar
        settle(13000);
        ctx.waitTicks(30);
        check(is(mc -> String.valueOf(com.exemplo.paivapack.hud.Alerts.last()).contains("Mithril Plate")), "a forja não avisou longe das minas");
        check(lastChat().contains("Mithril Plate"), "faltou o botão para ir à forja: " + lastChat());
        command("/lembrar 25m pegar os minions");
        ctx.waitTicks(3);
        ctx.runOnClient(mc -> com.exemplo.paivapack.Notes.book().set("greenhouse", System.currentTimeMillis() + 42 * 60_000));
        ctx.runOnClient(mc -> cfg().clockPanel = true);
        settle(1200);
        shots("tempos-painel");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        command("/tempos");
        sent.clear();
        settle(700);
        shots("tempos");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("mine:0");
        ctx.waitTicks(3);
        check(sent.equals(List.of("warp forge")), "o clique não foi para a forja: " + sent);
        check(is(mc -> cfg().alarms.size() == 1), "o lembrete não ficou guardado");
        ctx.runOnClient(mc -> {
            cfg().clockPanel = false;
            cfg().alarms.clear();
        });
        ok("central de tempos");
    }

    /** Dentro do /ps: a página de comandos, a pesquisa e o atalho escrito. */
    private void commandsInsideMenu() {
        String missing = ctx.computeOnClient(mc -> {
            var listed = new java.util.HashSet<String>();
            for (var c : com.exemplo.paivapack.core.Commands.all()) if (c.group() == com.exemplo.paivapack.core.Commands.Group.MOD) {
                listed.add(c.line().strip().split(" ")[0]);
                listed.addAll(List.of(c.also().split(" ")));
            }
            return net.fabricmc.fabric.api.client.command.v2.ClientCommands.getActiveDispatcher().getRoot().getChildren().stream().map(n -> n.getName())
                    .filter(n -> !listed.contains(n)).sorted().collect(java.util.stream.Collectors.joining(" "));
        });
        // Estes só existem para os botões do chat, e o último par é da Fabric
        String extra = java.util.Arrays.stream(missing.split(" ")).filter(n -> !java.util.Set.of("paivaboss", "paivamarcar", "paivapontos", "calar", "hush", "fcc", "fabric-command-api-v2:client").contains(n))
                .collect(java.util.stream.Collectors.joining(" "));
        check(extra.isEmpty(), "comandos do mod que não estão no /ps: " + extra);
        command("/ps");
        spot("tab:COMMANDS");
        settle(700);
        shots("ps-comandos");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        spot("command:mes");
        ctx.waitTicks(4);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.MonthScreen), "o comando clicado no /ps não abriu a tela dele");
        esc();
        command("/ps drops");
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.DropScreen), "/ps drops não abriu os drops");
        esc();
        sent.clear();
        command("/ps warp hub");
        check(sent.equals(List.of("ps warp hub", "warp hub")), "/ps warp hub não foi para o servidor: " + sent);
        command("/ps lembrar");
        check(is(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen), "/ps lembrar não abriu o chat para completar");
        esc();
        command("/ps retrospectiva do m");
        check(is(mc -> mc.gui.screen() instanceof MenuScreen), "o que não é comando não abriu a pesquisa");
        settle(500);
        look("ps-pesquisa");
        press(GLFW.GLFW_KEY_ESCAPE); // o primeiro só limpa a pesquisa
        esc();
        ctx.runOnClient(mc -> cfg().monthRecap = false);
        command("/ps");
        spot("tab:COMMANDS");
        spot("command:mes");
        settle(400);
        look("ps-comando-desligado");
        check(is(mc -> mc.gui.screen() instanceof MenuScreen), "um comando desligado não pode ir para o servidor");
        ctx.runOnClient(mc -> cfg().monthRecap = true);
        spot("tab:KEYS");
        esc();
        ok("comandos dentro do /ps");
    }

    private void commandMenu() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        commandsInsideMenu();
        command("/comandos");
        settle(900);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.CommandScreen), "/comandos não abriu a tela");
        shots("comandos");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        // O assunto leva até a parte dele
        tap("group:MOD");
        settle(700);
        check(is(mc -> ((com.exemplo.paivapack.ui.InkScreen) mc.gui.screen()).spot("run:ps") != null), "o assunto PaivaSky não rolou até os comandos dele");
        shots("comandos-paivasky");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("group:DUNGEON");
        settle(700);
        check(is(mc -> ((com.exemplo.paivapack.ui.InkScreen) mc.gui.screen()).spot("run:showextrastats") != null), "o assunto da dungeon não apareceu");
        shots("comandos-dungeon");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);

        // Digitar e Enter usa o primeiro
        tap("search");
        ctx.getInput().typeChars("bigorna");
        settle(300);
        shots("comandos-busca");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        sent.clear();
        press(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(3);
        check(sent.equals(List.of("av")), "Enter mandou " + sent);
        check(is(mc -> mc.gui.screen() == null), "a tela não fechou depois do comando");

        // O que pede um nome abre o chat começado, e o que não tem volta espera o Enter
        sent.clear();
        command("/cmds");
        sent.clear();
        settle(400);
        check(is(mc -> ((com.exemplo.paivapack.ui.InkScreen) mc.gui.screen()).spot("fav:av") != null), "faltou nos mais usados");
        ctx.getInput().typeChars("/bz item");
        press(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(4);
        check(typing().equals("/bz "), "o chat abriu com " + typing());
        press(GLFW.GLFW_KEY_ESCAPE);
        command("/cmds");
        sent.clear();
        settle(300);
        ctx.getInput().typeChars("clearstash");
        press(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(4);
        check(sent.isEmpty() && typing().equals("/clearstash"), "apagar o stash foi sem confirmar: " + sent);
        press(GLFW.GLFW_KEY_ESCAPE);

        // Um comando do próprio mod abre a tela dele
        command("/cmds");
        settle(300);
        ctx.getInput().typeChars("viagem");
        press(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(5);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.TravelScreen), "o comando do mod não abriu a tela: " + ctx.computeOnClient(mc -> "" + mc.gui.screen()));
        press(GLFW.GLFW_KEY_ESCAPE);
        ctx.runOnClient(mc -> cfg().commandMenu = false);
        ctx.waitTicks(2);
        ctx.runOnClient(mc -> cfg().commandMenu = true);
    }

    private void travel() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        // Só conta quando chega: um comando que não leva a lugar nenhum não entra na lista
        sent.clear();
        ctx.runOnClient(mc -> com.exemplo.paivapack.KeyCommands.send("warp forge"));
        ctx.waitTicks(5);
        check(sent.equals(List.of("warp forge")), "o comando não saiu: " + sent);
        check(!is(mc -> com.exemplo.paivapack.Notes.book().has("viagem.vezes.forge")), "contou sem ter chegado");
        server("tp @a 40.5 -60 40.5");
        ctx.waitTicks(10);
        check(is(mc -> com.exemplo.paivapack.Notes.book().get("viagem.vezes.forge") == 1), "chegar não contou");
        ctx.runOnClient(mc -> com.exemplo.paivapack.KeyCommands.send("warp lugar_novo"));
        ctx.waitTicks(3);
        server("tp @a 0.5 -60 0.5");
        ctx.waitTicks(10);
        check(is(mc -> com.exemplo.paivapack.world.Traveler.travel().places().stream().anyMatch(p -> p.id().equals("lugar_novo"))), "não aprendeu o lugar digitado");
        ctx.runOnClient(mc -> com.exemplo.paivapack.KeyCommands.send("warp void"));
        ctx.waitTicks(3);
        server("tellraw @a {\"text\":\"You haven't unlocked this fast travel destination!\",\"color\":\"red\"}");
        ctx.waitTicks(5);
        check(is(mc -> com.exemplo.paivapack.Notes.book().has("viagem.fechado.void")), "não marcou o lugar fechado");
        for (int i = 0; i < 3; i++) ctx.runOnClient(mc -> com.exemplo.paivapack.world.Traveler.travel().arrived("dungeon_hub"));

        command("/viagem");
        sent.clear();
        settle(700);
        shots("viagem");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        ctx.getInput().typeChars("cry");
        settle(300);
        shots("viagem-busca");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(3);
        check(sent.equals(List.of("warp crypt")) || sent.equals(List.of("warp crystals")), "Enter não levou ao primeiro: " + sent);
        check(is(mc -> mc.gui.screen() == null), "a tela não fechou depois de viajar");
        command("/viagem");
        sent.clear();
        settle(300);
        ctx.getInput().typeChars("1");
        ctx.waitTicks(3);
        check(sent.equals(List.of("warp dungeon_hub")), "o número não levou ao mais usado: " + sent);
        command("/viagem");
        sent.clear();
        settle(700);
        tap("go:island");
        ctx.waitTicks(3);
        check(sent.equals(List.of("is")), "o clique não levou à ilha: " + sent);
        command("/viagem");
        settle(300);
        esc();
        check(is(mc -> mc.gui.screen() == null), "Esc não fechou a viagem");
        ok("menu de viagem");
    }

    private void training() {
        ctx.getInput().resizeWindow(1920, 1080);
        command("/treino");
        settle(500);
        ctx.runOnClient(mc -> com.exemplo.paivapack.Notes.book().set("treino.x", 1));
        tap("ping:0");
        shots("treino-vidros");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        for (int i = 0; i < 60; i++) {
            double[] at = ctx.computeOnClient(mc -> {
                var screen = (com.exemplo.paivapack.ui.TrainScreen) mc.gui.screen();
                var hints = screen.game().hints();
                return screen.game().done() || hints.isEmpty() ? null : screen.slot(hints.getFirst().slot());
            });
            if (at == null) break;
            clickAt((int) at[0], (int) at[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
        }
        ctx.waitTicks(3);
        check(is(mc -> ((com.exemplo.paivapack.ui.TrainScreen) mc.gui.screen()).game().done()), "seguir as marcas não terminou o terminal");
        shots("treino-feito");
        for (var kind : com.exemplo.paivapack.core.TerminalGame.Kind.values()) {
            tap("kind:" + kind);
            settle(200);
            shots("treino-" + kind.name().toLowerCase(java.util.Locale.ROOT));
        }
        esc();
        ok("treino de terminais");
    }

    private void roomNotes() {
        ctx.getInput().resizeWindow(1920, 1080);
        // Outra corrida: no jogo a troca de mundo apaga a anterior, que acabou no boss
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        roof();
        puzzle("Sala-Teste");
        server("tp @a 7.5 70 -1.5 0 15");
        ctx.waitTicks(30);
        command("/nota alavanca atrás do baú");
        ctx.waitTicks(10);
        shots("nota-da-sala");
        check(is(mc -> cfg().roomNotes.toString().contains("alavanca")), "a nota não ficou guardada: " + ctx.computeOnClient(mc -> cfg().roomNotes.toString()));
        ok("notas da sala");
    }

    private String lastChat() {
        return ctx.computeOnClient(mc -> {
            List<?> all = chatList(mc, "allMessages");
            return all.isEmpty() ? "" : ((net.minecraft.client.multiplayer.chat.GuiMessage) all.getFirst()).content().getString();
        });
    }

    private void messages() {
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> {
            cfg().hideCombat = cfg().hideAds = cfg().hideCoop = true;
            cfg().chatHidden.add(new Alias("banana", ""));
            cfg().chatAlerts.add(new Alias("dark auction", "Leilão!"));
            cfg().chatWords.add(new Alias("Ana", "Bia"));
        });
        tell("fica");
        for (String gone : new String[] {"There are blocks in the way!", "[12] [VIP] Beto: selling hyperion", "Co-op > Beto: oi", "eu tenho uma BANANA"}) {
            tell(gone);
            check(lastChat().equals("fica"), "não escondeu: " + gone + " / " + lastChat());
        }
        tell("[12] Ana: oi");
        check(lastChat().equals("[12] Bia: oi"), "troca de palavra: " + lastChat());
        tell("The Dark Auction starts now");
        alert("Leilão!");
        tell("INSANE DROP! (Judgement Core) (+200 Magic Find)");
        check(lastChat().equals("Judgement Core [Contar ao grupo]"), "botão do drop: " + lastChat());
        tell("QUICK MATHS! Solve: 3x(4+5)");
        check(lastChat().equals("A resposta é 27 [Responder]"), "conta: " + lastChat());
        tell("From [MVP+] Beto: join discord.gg/abc");
        check(lastChat().startsWith("Cuidado"), "golpe: " + lastChat());
        // O chat do jogo continua inteiro para quem desligar o novo
        ctx.runOnClient(mc -> {
            cfg().newChat = false;
            cfg().timestamps = true;
        });
        tell("copie esta mensagem");
        check(lastChat().matches("\\d\\d:\\d\\d  copie esta mensagem"), "hora: " + lastChat());
        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(3);
        int[] at = ctx.computeOnClient(mc -> new int[] {20, mc.getWindow().getGuiScaledHeight() - 44});
        ctx.getInput().holdControl();
        clickAt(at[0], at[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.getInput().releaseControl();
        check(is(mc -> mc.keyboardHandler.getClipboard().endsWith("copie esta mensagem")), "não copiou a mensagem: " + ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard()));
        shots("chat");
        esc();
        ctx.runOnClient(mc -> {
            cfg().newChat = true;
            cfg().timestamps = false;
        });
        command("/ps");
        open(MenuScreen.class);
        spot("tab:CHAT");
        settle(900);
        shots("menu-chat");
        everythingOff();
        esc();
        ok("chat");
    }

    private void everythingOff() {
        java.util.Set<String> before = ctx.computeOnClient(mc -> switches());
        spot("alloff");
        settle(500);
        java.util.Set<String> off = ctx.computeOnClient(mc -> switches());
        check(before.size() > 100 && off.size() < 40 && !off.contains("newChat") && !off.contains("chestValue"), "não desligou tudo: " + off);
        shots("menu-tudo-desligado");
        spot("allback");
        settle(500);
        java.util.Set<String> back = ctx.computeOnClient(mc -> switches());
        check(back.equals(before), "não voltou como estava: " + before.stream().filter(n -> !back.contains(n)).toList() + " " + back.stream().filter(n -> !before.contains(n)).toList());
        check(is(mc -> cfg().turnedOff.isEmpty()), "guardou a lista depois de voltar");
    }

    /** As opções ligadas agora. */
    private static java.util.Set<String> switches() {
        java.util.Set<String> on = new java.util.TreeSet<>();
        for (var f : com.exemplo.paivapack.core.Config.class.getFields()) {
            try {
                if (f.getType() == boolean.class && f.getBoolean(cfg())) on.add(f.getName());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return on;
    }

    private void vitals() {
        server("title @a times 0 200 0");
        bar("1,234/2,000❤     500❈ Defense     300/800✎ Mana     5/9 Secrets");
        ctx.waitTicks(20);
        bar("1,234/2,000❤     500❈ Defense     300/800✎ Mana     5/9 Secrets");
        ctx.waitTicks(2);
        check(is(mc -> VitalBars.now() != null && VitalBars.now().health() == 1234), "não leu a vida");
        shots("vida-e-mana");
        ctx.runOnClient(mc -> cfg().hideDamage = false);
        server("summon armor_stand ~ ~1 ~3 {Invisible:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:\"✧1,234,567✧\",Tags:[\"dano\"]}");
        ctx.waitTicks(10);
        check(is(mc -> java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                .anyMatch(e -> e.hasCustomName() && e.getCustomName().getString().equals("✧1.2M✧"))), "o dano não ficou curto");
        ctx.runOnClient(mc -> cfg().statusPanel = true);
        tell("Yum! You gain +10❤ Health for 48 hours!");
        ctx.waitTicks(20);
        check(rows("estado").contains("Bolos"), "bônus: " + rows("estado"));
        shots("bonus");
        ctx.runOnClient(mc -> cfg().hideDamage = true);
        server("summon armor_stand ~ ~1 ~3 {Invisible:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:\"✧7,654,321✧\"}");
        server("summon armor_stand ~ ~1 ~4 {Invisible:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:\"Ana\"}");
        ctx.waitTicks(10);
        check(is(mc -> java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).noneMatch(e -> e.hasCustomName()
                && e.getCustomName().getString().contains("7,654,321") && e.isCustomNameVisible())), "o número de dano continua aparecendo");
        check(is(mc -> java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false).anyMatch(e -> e.hasCustomName()
                && e.getCustomName().getString().equals("Ana") && e.isCustomNameVisible())), "um nome comum sumiu junto com o dano");
        ok("vida, dano e bônus");
    }

    private static ItemStack lore(ItemStack item, String... lines) {
        item.set(DataComponents.LORE, new ItemLore(java.util.Arrays.stream(lines).map(l -> (Component) Component.literal(l)).toList()));
        return item;
    }

    private static ItemStack count(Item item, String name, int count) {
        ItemStack stack = named(item, name);
        stack.setCount(count);
        return stack;
    }

    private String marks() {
        return ctx.computeOnClient(mc -> SlotMarks.marks().stream().map(m -> m.slot() + ":" + m.text() + m.below()).toList().toString());
    }

    private void marked(String expected) { check(marks().equals(expected), "marcas " + marks() + " em vez de " + expected); }

    private void menus() {
        chest("Click in order!", Map.of(10, count(Items.STAINED_GLASS_PANE.red(), "3", 3), 11, count(Items.STAINED_GLASS_PANE.red(), "2", 2),
                12, count(Items.STAINED_GLASS_PANE.lime(), "1", 1)));
        shots("terminal");
        marked("[11:, 10:]");
        esc();
        ItemStack bedrock = lore(named(Items.PLAYER_HEAD, "Bedrock"), "Contents", "Wither Essence x100", "", "Cost", "50,000 Coins");
        ItemStack wood = lore(named(Items.PLAYER_HEAD, "Wood"), "Contents", "Wither Essence x10", "", "Cost", "FREE");
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"ESSENCE_WITHER\":{\"quick_status\":{\"sellPrice\":2000}}}}", "{}")));
        chest("Catacombs - Floor VII", Map.of(11, bedrock, 10, wood));
        shots("lucro-dos-baus");
        marked("[10:19.8k, 11:147.5k]");
        esc();
        chest("Bedrock Chest", Map.of(11, named(Items.PLAYER_HEAD, "Wither Essence x100"), 31, lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "50,000 Coins")));
        check(is(mc -> ChestValue.shown().equals("Lucro 147.5k")), "lucro: " + ctx.computeOnClient(mc -> ChestValue.shown()));
        esc();
        chest("Party Finder", Map.of(10, lore(named(Items.PLAYER_HEAD, "Ana's Party"), "Members: ", " Ana: Mage (42)", " Beto: Tank (30)", "", "Click to join!")));
        shots("procurar-grupo");
        marked("[10:2]");
        esc();
        tab("Dungeon: Catacombs", "[312] Ana (Mage XLII)", "[45] Beto (Healer IX)");
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> cfg().leapMenu = false); // as letras de classe ficam para quem prefere o menu do jogo
        chest("Spirit Leap", Map.of(11, named(Items.PLAYER_HEAD, "Ana"), 15, named(Items.PLAYER_HEAD, "Beto")));
        shots("spirit-leap");
        marked("[11:MAna, 15:HBeto]");
        esc();
        ok("marcas nos menus");
    }

    /** Salas verdadeiras, do mapa do simulador strad-dev/m7. O mapa não vai no projeto: passe com -Pmapa=world.zip. */
    private boolean keysMissing() { return is(mc -> com.exemplo.paivapack.world.DungeonMap.keysToBlood() < 0); }

    /** O mapa inteiro de uma dungeon de verdade, sem o mapa do jogo e sem abrir porta nenhuma. */
    private void aheadOfDoors() {
        check(is(mc -> com.exemplo.paivapack.world.DungeonMap.doors() == null), "desligado, não pode procurar nada");
        if (!Edition.FULL) return;
        server("tp @a -120.5 75 -120.5 0 30");
        command("/esp");
        ctx.waitTicks(5);
        check(lastChat().contains("pode dar ban"), "faltou o aviso do risco: " + lastChat());
        check(is(mc -> cfg().mobsThroughWalls && cfg().batsThroughWalls && cfg().dungeonAhead && cfg().doorsAhead), "/esp não ligou tudo");
        for (int i = 0; i < 40 && is(mc -> com.exemplo.paivapack.world.DungeonMap.doors() == null || com.exemplo.paivapack.world.DungeonMap.doors().rooms().stream().mapToInt(r -> r.cells().size()).sum() < 35); i++) ctx.waitTicks(10);
        String found = ctx.computeOnClient(mc -> {
            var g = com.exemplo.paivapack.world.DungeonMap.doors();
            if (g == null) return "nada";
            Map<Byte, Integer> doors = new java.util.TreeMap<>();
            g.doors().forEach(d -> doors.merge(d.color(), 1, Integer::sum));
            Map<Byte, Integer> rooms = new java.util.TreeMap<>();
            g.rooms().forEach(r -> rooms.merge(r.color(), 1, Integer::sum));
            return g.rooms().stream().mapToInt(r -> r.cells().size()).sum() + " quadrados, salas " + rooms + ", portas " + doors;
        });
        System.out.println("[TESTE] mapa inteiro: " + found);
        settle(600);
        for (int i = 0; i < 20 && is(mc -> com.exemplo.paivapack.world.DungeonMap.keysToBlood() < 0); i++) ctx.waitTicks(10);
        if (keysMissing()) System.out.println("[TESTE] portas: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.DungeonMap.doors().doors() + " em " + mc.player.position() + " " + com.exemplo.paivapack.world.DungeonMap.doors().rooms()));
        int keys = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.DungeonMap.keysToBlood());
        System.out.println("[TESTE] chaves até o sangue: " + keys);
        check(keys >= 1, "o caminho até o sangue não apareceu: " + keys);
        shots("mapa-inteiro");
        ctx.runOnClient(mc -> cfg().bloodWay = false);
        ctx.waitTicks(8);
        check(is(mc -> com.exemplo.paivapack.world.DungeonMap.keysToBlood() < 0), "desligado, o caminho até o sangue ficou");
        ctx.runOnClient(mc -> cfg().bloodWay = true);
        ctx.runOnClient(mc -> {
            cfg().map.size = 2.2;
            cfg().map.roomNames = true;
            Hud.touch();
        });
        settle(600);
        shots("mapa-inteiro-grande");
        ctx.runOnClient(mc -> cfg().doorRooms = true);
        ctx.waitTicks(45);
        List<String> beyond = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.DungeonDoors.beyond());
        System.out.println("[TESTE] salas atrás das portas: " + beyond + " " + ctx.computeOnClient(mc -> {
            var g = com.exemplo.paivapack.world.DungeonMap.doors();
            return g == null ? "sem mapa" : g.doors().size() + " portas; " + g.doors().stream().filter(d -> d.locked()).map(d -> d + " -> " + g.beyond(d, com.exemplo.paivapack.core.DungeonGrid.cell(mc.player.getX(), mc.player.getZ())) + " de " + mc.player.position() + " " + mc.level.getBlockState(new net.minecraft.core.BlockPos(d.corner()[0] + 1, 70, d.corner()[1] + 1)) + " " + g.rooms().stream().filter(r -> r.cells().contains(d.from()) || r.cells().contains(d.to())).toList()).toList();
        }));
        check(!beyond.isEmpty() && beyond.stream().allMatch(n -> n.startsWith(": ") && n.length() > 3), "o nome da sala atrás da porta: " + beyond);
        pixels("portas-nao-descobertas", 0xC9B8FF);
        check(found.startsWith("35 quadrados"), "o mapa inteiro: " + found);
        ctx.runOnClient(mc -> cfg().map = new com.exemplo.paivapack.core.MapLook());
        command("/esp");
        ctx.waitTicks(10);
        check(is(mc -> !cfg().mobsThroughWalls && !cfg().dungeonAhead && com.exemplo.paivapack.world.DungeonMap.doors() == null), "/esp não desligou");
        ok("mapa inteiro antes de abrir");
    }

    /** Tudo ligado desde o menu do jogo, onde não há mundo nem jogador: é assim que ele abre para quem ligou uma opção ontem. */
    /** O meio de um botão do menu principal, e o mouse em cima dele. */
    private void point(String text) {
        double[] at = ctx.computeOnClient(mc -> {
            var b = com.exemplo.paivapack.ui.Opening.button(text);
            double gui = mc.getWindow().getGuiScale();
            return b == null ? null : new double[] {(b.getX() + b.getWidth() / 2D) * gui, (b.getY() + b.getHeight() / 2D) * gui};
        });
        check(at != null, "falta no menu: " + text + "; há " + com.exemplo.paivapack.ui.Opening.shown());
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.waitTicks(4);
    }

    private void press(String text) {
        point(text);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(4);
    }

    private String screenNow() { return ctx.computeOnClient(mc -> mc.gui.screen() == null ? "" : mc.gui.screen().getClass().getSimpleName()); }

    private void toTitle() {
        ctx.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen()));
        ctx.waitTicks(4);
    }

    /** As telas do jogo com os botões do mod: rolagem, controle deslizante, campo de texto e a opção desligada. */
    private void gameButtons() {
        ctx.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.options.VideoSettingsScreen(mc.gui.screen(), mc, mc.options)));
        settle(400);
        double[] middle = {960, 600};
        ctx.getInput().setCursorPos(middle[0], middle[1]);
        ctx.getInput().scroll(-1.5);
        settle(200);
        ctx.takeScreenshot("inicio-video");
        ctx.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.options.SoundOptionsScreen(mc.gui.screen(), mc.options)));
        settle(300);
        ctx.takeScreenshot("inicio-sons");
        ctx.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(new net.minecraft.client.gui.screens.TitleScreen())));
        settle(600);
        ctx.takeScreenshot("inicio-servidores");
        check(is(mc -> com.exemplo.paivapack.ui.GameButtons.on()), "a tela de servidores não tem os botões do mod");
        ctx.runOnClient(mc -> cfg().ownButtons = false);
        ctx.waitTicks(3);
        ctx.takeScreenshot("inicio-servidores-jogo");
        check(is(mc -> !com.exemplo.paivapack.ui.GameButtons.on()), "desligados, os botões ainda são do mod");
        ctx.runOnClient(mc -> cfg().ownButtons = true);
        ok("botões das telas do jogo");
    }

    /** O menu principal e a abertura. */
    private void opening() {
        String other = "Outro mod";
        int[] pressed = {0};
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (!(screen instanceof net.minecraft.client.gui.screens.TitleScreen)) return;
            var widgets = net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen);
            widgets.add(net.minecraft.client.gui.components.Button.builder(Component.literal(other), b -> pressed[0]++).bounds(5, 5, 98, 20).build());
            widgets.add(net.minecraft.client.gui.components.Button.builder(Component.empty(), b -> pressed[0] += 100).bounds(w - 25, 5, 20, 20).build());
        });
        try { // o que o jogador deixou esperando da última vez
            var folder = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("paivapack/anotacoes");
            Files.createDirectories(folder);
            Files.writeString(folder.resolve("teste.json"), "{\"forja.1.Refined Diamond\":1000}");
            var last = com.exemplo.paivapack.Notes.class.getDeclaredField("last");
            last.setAccessible(true);
            last.set(null, null);
        } catch (java.io.IOException | ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        ctx.getInput().resizeWindow(1920, 1080);
        toTitle();
        settle(1200);
        List<String> shown = com.exemplo.paivapack.ui.Opening.shown();
        ctx.takeScreenshot("inicio-menu");
        check(shown.size() >= 9 && shown.getFirst().startsWith("MAIN"), "botões do menu: " + shown);
        check(shown.contains("SMALL " + other), "o botão do outro mod sumiu: " + shown);
        check(com.exemplo.paivapack.ui.Opening.waiting().stream().anyMatch(x -> x.name().equals("Refined Diamond")), "a forja pronta não está no menu: " + com.exemplo.paivapack.ui.Opening.waiting());
        ok("menu principal desenhado");

        String single = ctx.computeOnClient(mc -> com.exemplo.paivapack.core.TitleList.label(Component.translatable("menu.singleplayer").getString()));
        String multi = ctx.computeOnClient(mc -> com.exemplo.paivapack.core.TitleList.label(Component.translatable("menu.multiplayer").getString()));
        String options = ctx.computeOnClient(mc -> com.exemplo.paivapack.core.TitleList.label(Component.translatable("menu.options").getString()));
        point(single);
        settle(300);
        ctx.takeScreenshot("inicio-mouse");
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.ui.Opening.button(single).isHovered()), "o mouse em cima não acende");
        press(other);
        check(pressed[0] == 1, "o clique não chegou ao botão do outro mod: " + pressed[0]);
        double[] corner = ctx.computeOnClient(mc -> new double[] {mc.getWindow().getWidth() - 15D * mc.getWindow().getGuiScale(), 15D * mc.getWindow().getGuiScale()});
        ctx.getInput().setCursorPos(corner[0], corner[1]);
        ctx.waitTicks(2);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(2);
        check(pressed[0] == 101, "o botão só com desenho saiu do lugar: " + pressed[0]);
        press(options);
        check(screenNow().equals("OptionsScreen"), "Opções abriu " + screenNow());
        settle(400);
        ctx.takeScreenshot("inicio-opcoes");
        gameButtons();
        toTitle();
        press(single);
        check(!screenNow().equals("TitleScreen"), "Um jogador não abriu nada");
        ctx.takeScreenshot("inicio-mundos");
        toTitle();
        boolean skip = ctx.computeOnClient(mc -> mc.options.skipMultiplayerWarning);
        ctx.runOnClient(mc -> mc.options.skipMultiplayerWarning = false);
        press(multi);
        check(screenNow().equals("SafetyScreen"), "Vários jogadores abriu " + screenNow());
        toTitle();
        press(ctx.computeOnClient(mc -> com.exemplo.paivapack.core.Words.t("Entrar no Hypixel", "Join Hypixel")));
        check(screenNow().equals("SafetyScreen"), "Entrar no Hypixel abriu " + screenNow()); // com o aviso do jogo pendente, ele vem antes
        ctx.runOnClient(mc -> mc.options.skipMultiplayerWarning = skip);
        toTitle();
        ctx.getInput().setCursorPos(2, 540);
        for (int i = 0; i < 2; i++) ctx.getInput().pressKey(GLFW.GLFW_KEY_TAB);
        ctx.waitTicks(2);
        check(ctx.computeOnClient(mc -> mc.gui.screen().getFocused() != null), "o teclado não anda pelo menu");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(4);
        check(!screenNow().equals("TitleScreen"), "o Enter não abriu nada");
        ok("mouse, teclado e botões de outros mods");

        for (int[] size : new int[][] {{854, 480}, {1280, 720}, {2560, 1080}}) {
            ctx.getInput().resizeWindow(size[0], size[1]);
            toTitle();
            settle(900);
            ctx.takeScreenshot("inicio-" + size[0]);
            String wrong = ctx.computeOnClient(mc -> {
                List<net.minecraft.client.gui.components.AbstractWidget> all = com.exemplo.paivapack.ui.Opening.shown().stream()
                        .map(x -> com.exemplo.paivapack.ui.Opening.button(x.split(" ", 2)[1])).toList();
                for (var a : all) {
                    if (a.getX() < 0 || a.getY() < 0 || a.getRight() > mc.gui.screen().width + 1 || a.getBottom() > mc.gui.screen().height + 1) return "fora da tela: " + a.getMessage().getString();
                    for (var b : all) if (a != b && a.getX() + 1 < b.getRight() - 1 && b.getX() + 1 < a.getRight() - 1 && a.getY() + 1 < b.getBottom() - 1 && b.getY() + 1 < a.getBottom() - 1) return a.getMessage().getString() + " em cima de " + b.getMessage().getString();
                }
                return "";
            });
            check(wrong.isEmpty(), size[0] + ": " + wrong);
        }
        ctx.getInput().resizeWindow(1920, 1080);
        ok("menu em todos os tamanhos");

        ctx.runOnClient(mc -> cfg().ownTitle = false);
        toTitle();
        settle(300);
        ctx.takeScreenshot("inicio-desligado");
        check(com.exemplo.paivapack.ui.Opening.shown().isEmpty(), "desligado, o menu ainda é do mod");
        ctx.runOnClient(mc -> cfg().ownTitle = true);
        toTitle();
        ok("o menu do jogo volta ao desligar");

        for (boolean own : new boolean[] {true, false}) {
            ctx.runOnClient(mc -> cfg().ownLoading = own);
            for (float part : own ? new float[] {0.05F, 0.4F, 0.8F, 1} : new float[] {0.4F}) {
                ctx.runOnClient(mc -> mc.gui.setOverlay(new net.minecraft.client.gui.screens.LoadingOverlay(mc, new net.minecraft.server.packs.resources.ReloadInstance() {
                    @Override public java.util.concurrent.CompletableFuture<?> done() { return new java.util.concurrent.CompletableFuture<>(); }
                    @Override public float getActualProgress() { return part; }
                }, e -> { }, false)));
                settle(1500);
                ctx.takeScreenshot("inicio-carga-" + (own ? "" : "jogo-") + Math.round(part * 100));
                ctx.runOnClient(mc -> mc.gui.setOverlay(null));
            }
        }
        ctx.runOnClient(mc -> cfg().ownLoading = true);
        ctx.waitTicks(5);
        var reload = ctx.computeOnClient(net.minecraft.client.Minecraft::reloadResourcePacks);
        ctx.waitFor(mc -> reload.isDone() && mc.gui.overlay() == null, 1200);
        ctx.waitTicks(5);
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.ui.Opening.showing()), "o menu não voltou depois de recarregar as texturas");
        ok("tela de abertura");

        // Outro mod que interrompe o desenho no meio: nada pode ficar escondido, e o menu do jogo volta
        ctx.runOnClient(mc -> {
            com.exemplo.paivapack.ui.Opening.begin((net.minecraft.client.gui.screens.TitleScreen) mc.gui.screen());
            com.exemplo.paivapack.ui.Opening.hide();
        });
        ctx.waitTicks(5);
        check(ctx.computeOnClient(mc -> !com.exemplo.paivapack.ui.Opening.showing()), "interrompido, o mod insistiu no menu");
        List<String> gone = ctx.computeOnClient(mc -> net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(mc.gui.screen()).stream().filter(b -> !b.visible).map(b -> b.getMessage().getString()).toList());
        String join = ctx.computeOnClient(mc -> com.exemplo.paivapack.core.Words.t("Entrar no Hypixel", "Join Hypixel"));
        check(gone.isEmpty() || gone.equals(List.of(join)), "escondidos: " + gone);
        check(ctx.computeOnClient(mc -> net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(mc.gui.screen()).stream().noneMatch(b -> b.visible && b.getMessage().getString().equals(join))), "o botão do Hypixel ficou solto no menu do jogo");
        settle(300);
        ctx.takeScreenshot("inicio-interrompido");
        ok("menu interrompido por outro mod");
        System.out.println("[TESTE] OK: tudo");
    }

    private void allOnFromTheStart() {
        ctx.runOnClient(mc -> {
            for (var f : com.exemplo.paivapack.core.Config.class.getFields()) {
                if (f.getType() != boolean.class || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                try {
                    f.setBoolean(cfg(), true);
                } catch (IllegalAccessException e) {
                    throw new AssertionError(e);
                }
            }
        });
        ctx.waitTicks(100);
        ok("menu do jogo com tudo ligado");
        for (int i = 0; i < 2; i++) {
            try (TestSingleplayerContext w = ctx.worldBuilder().adjustSettings(s -> s.setAllowCommands(true)).create()) {
                start(w);
                ctx.waitTicks(20);
                brand("Hypixel BungeeCord (teste)");
                for (String area : new String[] {"Area: Hub", "Dungeon: Catacombs", "Area: Dwarven Mines", "Area: Crystal Hollows", "Area: Crimson Isle", "Area: The End", "Area: Garden", "Area: The Rift", "Area: Galatea", "Dungeon: Catacombs"}) {
                    tab(area);
                    board(area.substring(area.indexOf(' ') + 1));
                    ctx.waitTicks(25);
                }
            }
            ctx.waitTicks(60);
            ok("entrou e saiu com tudo ligado, vez " + (i + 1));
        }
        System.out.println("[TESTE] OK: tudo");
    }

    private TestWorldSave realWorld() {
        String map = System.getProperty("paivapack.mapa", "");
        check(!map.isEmpty(), "falta o mapa: use -Pmapa=caminho/world.zip");
        TestWorldSave save;
        try (TestSingleplayerContext w = ctx.worldBuilder().adjustSettings(s -> s.setAllowCommands(true)).create()) {
            save = w.getWorldSave();
        }
        String region = "dimensions/minecraft/overworld/region/r.-1.-1.mca";
        try (ZipFile zip = new ZipFile(map); var in = zip.getInputStream(zip.getEntry("world/" + region))) {
            Files.copy(in, save.getSaveDirectory().resolve(region), StandardCopyOption.REPLACE_EXISTING);
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        return save;
    }

    private void realRooms() {
        TestWorldSave save = realWorld();
        Map<String, int[]> rooms = new LinkedHashMap<>();
        rooms.put("Entrance Room", new int[] {-121, -185});
        rooms.put("Fairy Room", new int[] {-121, -121});
        rooms.put("Deathmite-6", new int[] {-57, -89});
        rooms.put("Dino-Dig-Site-4", new int[] {-25, -89});
        rooms.put("Gravel-6", new int[] {-57, -57});
        rooms.put("Hallway-3", new int[] {-89, -25});
        rooms.put("Market-5", new int[] {-153, -57});
        rooms.put("Museum-5", new int[] {-153, -121});
        rooms.put("Red-Blue-4", new int[] {-121, -153});
        try (TestSingleplayerContext w = save.open()) {
            start(w);
            brand("Hypixel BungeeCord (teste)");
            server("gamemode spectator @a");
            server("effect give @a night_vision infinite 0 true");
            tab("Dungeon: Catacombs");
            ctx.runOnClient(mc -> { for (int i = 0; i < 3; i++) com.exemplo.paivapack.core.Danger.died(com.exemplo.paivapack.Notes.book(), "Gravel", "Shadow Assassin"); });
            rooms.forEach((name, at) -> {
                server("tp @a " + at[0] + ".5 75 " + at[1] + ".5 0 30");
                for (int i = 0; i < 20 && !is(mc -> name.equals(DungeonRoute.room())); i++) ctx.waitTicks(10);
                check(is(mc -> name.equals(DungeonRoute.room())), name + " foi lida como " + ctx.computeOnClient(mc -> DungeonRoute.room()));
                if (name.equals("Gravel-6")) {
                    ctx.waitTicks(25);
                    alert("Cuidado aqui");
                }
                boolean route = !name.endsWith("Room");
                check(is(mc -> route == (DungeonRoute.progress() != null)), name + ", rota: " + ctx.computeOnClient(mc -> DungeonRoute.progress()));
            });
            ok(rooms.size() + " salas reais");
            // Quadrado que falta na lista pública: vale a sala vizinha, e só se o teto for contínuo
            Map<int[], String> missing = Map.of(new int[] {-185, -25}, "Market-5", new int[] {-185, -153}, "Red-Blue-4", new int[] {-57, -153}, "");
            missing.forEach((at, name) -> {
                server("tp @a " + at[0] + ".5 75 " + at[1] + ".5 0 30");
                ctx.waitTicks(60);
                String read = ctx.computeOnClient(mc -> String.valueOf(DungeonRoute.room()));
                check(read.equals(name.isEmpty() ? "null" : name), at[0] + ", " + at[1] + " foi lida como " + read);
            });
            ok("quadrados que faltam na lista");
            aheadOfDoors();
            for (String c : new String[] {"setblock -69 69 -61 chest", "tp @a -82.5 69 -55.5 -112 12"}) server(c);
            ctx.waitTicks(30);
            check(pixels("sala-gravel", 0xC9B8FF) > 200, "a rota não apareceu em Gravel-6");
            // O mesmo baú, agora com armadilha: é o Mimic. O outro, fora do lugar de um secret, é enfeite
            board("The Catacombs (F7)", "Cleared: 10% (30)");
            server("setblock -69 69 -61 trapped_chest");
            server("setblock -74 69 -58 trapped_chest");
            server("tp @a -71.5 69 -60.5 -100 10");
            ctx.waitTicks(50);
            check(!is(mc -> com.exemplo.paivapack.hud.Alerts.last().contains("Mimic")), "o Mimic apareceu antes de o jogador ver o baú");
            server("fill -71 69 -61 -70 71 -60 air");
            server("tp @a -70.5 69 -60.5 -100 30");
            ctx.waitTicks(50);
            check(is(mc -> com.exemplo.paivapack.hud.Alerts.last().equals("Baú do Mimic encontrado")), "o Mimic: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.Alerts.last()));
            check(pixels("bau-do-mimic", 0xFF8A8A) > 60, "a marca do Mimic não apareceu");
            server("tp @a -183.5 69 -37.5 10 -20");
            ctx.waitTicks(40);
            check(pixels("sala-market", 0xC9B8FF) > 200, "a rota não apareceu em Market-5");
            server("setblock -186 62 -80 chest");
            server("tp @a -186.5 69 -85.5 -35 25");
            ctx.waitTicks(40);
            check(pixels("sala-museum", 0xC9B8FF) > 200, "a rota não apareceu em Museum-5");
            ctx.runOnClient(mc -> cfg().secretRoute = false);
            int every = pixels("sala-todos-os-secrets", 0x9BE8BF);
            check(every > 60, "os secrets da sala não apareceram sem a rota: " + every);
            ctx.runOnClient(mc -> cfg().allSecrets = false);
            int none = pixels("sala-sem-secrets", 0x9BE8BF);
            check(none < every / 4, "os secrets continuam na tela com tudo desligado: " + none + " de " + every);
            ctx.runOnClient(mc -> cfg().secretRoute = cfg().allSecrets = true);
            ok("rota em salas reais");
        }
        System.out.println("[TESTE] OK: tudo");
    }

    /**
     * As imagens para divulgar o mod, nas salas reais. O roteiro fica em ferramentas/fotos.txt, uma ordem por linha: assim dá para mudar o ângulo sem
     * mexer no código. O começo vale para todas; depois de "== 1", só para a parte fotos1. O que aparece na tela é o mod de verdade; só o placar, a lista de jogadores e os mobs são montados.
     */
    private void photos() {
        List<String> script;
        try {
            script = Files.readAllLines(java.nio.file.Path.of(System.getProperty("paivapack.mapa")).resolveSibling("fotos.txt"));
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        try (TestSingleplayerContext w = realWorld().open()) {
            start(w);
            brand("Hypixel BungeeCord (teste)");
            server("gamerule minecraft:send_command_feedback false");
            server("scoreboard objectives modify sb displayname {\"text\":\"SKYBLOCK\",\"color\":\"yellow\",\"bold\":true}");
            server("scoreboard objectives modify sb numberformat blank");
            String mine = "== " + System.getProperty("paivapack.parte").replace("fotos", "");
            String section = "";
            for (String line : script) {
                if (line.startsWith("==")) section = line.strip();
                if (line.isBlank() || line.startsWith("#") || line.startsWith("==") || !section.isEmpty() && !section.equals(mine)) continue;
                String[] part = line.split(" ", 2);
                String rest = part.length > 1 ? part[1] : "";
                try {
                    direct(part[0], rest);
                } catch (Throwable e) {
                    System.out.println("[TESTE] foto: \"" + line + "\" não deu: " + e);
                }
            }
        }
        System.out.println("[TESTE] OK: tudo");
    }

    private void direct(String order, String rest) throws ReflectiveOperationException {
        switch (order) {
            case "foto" -> pixels(rest, 0);
            case "espera" -> ctx.waitTicks(Integer.parseInt(rest));
            case "pausa" -> settle(Integer.parseInt(rest));
            case "diz" -> tell(rest);
            case "barra" -> bar(rest);
            case "comando" -> command(rest);
            case "lista" -> tab(rest.replace("$eu", ctx.computeOnClient(mc -> mc.getUser().getName())).split("\\|"));
            case "tamanho" -> ctx.runOnClient(mc -> { mc.options.guiScale().set(Integer.parseInt(rest)); mc.options.vignette().set(false); mc.resizeGui(); });
            case "agacha" -> { if (rest.equals("sim")) ctx.getInput().holdKey(o -> o.keyShift); else ctx.getInput().releaseKey(o -> o.keyShift); ctx.waitTicks(5); }
            case "placar" -> {
                String[] lines = rest.split("\\|", -1);
                for (int i = 0; i < 12; i++) {
                    server("scoreboard players reset §" + Integer.toHexString(i) + " sb");
                    if (i >= lines.length) continue;
                    server("team add placar" + i);
                    server("team modify placar" + i + " prefix \"" + lines[i] + "\"");
                    server("team join placar" + i + " §" + Integer.toHexString(i));
                    server("scoreboard players set §" + Integer.toHexString(i) + " sb " + (12 - i));
                }
            }
            case "opcao" -> {
                String[] to = rest.split(" ");
                ctx.runOnClient(mc -> {
                    try {
                        Object where = to[0].startsWith("map.") ? cfg().map : cfg();
                        var f = where.getClass().getField(to[0].replace("map.", ""));
                        f.set(where, f.getType() == boolean.class ? (Object) Boolean.valueOf(to[1]) : f.getType() == double.class ? (Object) Double.valueOf(to[1]) : f.getType() == int.class ? (Object) Integer.valueOf(to[1]) : to[1]);
                        Hud.touch();
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalArgumentException(e);
                    }
                });
            }
            case "mao" -> { // "espaço id nome": um item do SkyBlock na barra
                String[] item = rest.split(" ", 4);
                world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(Integer.parseInt(item[0]), tagged(real(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(item[1])), item[3], item[2], 1), t -> {
                    t.putInt("ethermerge", 1);
                    t.putInt("tuned_transmission", 4);
                })));
                ctx.waitTicks(5);
            }
            case "sala" -> {
                for (int i = 0; i < 30 && !is(mc -> rest.equals(DungeonRoute.room())); i++) ctx.waitTicks(10);
                if (!is(mc -> rest.equals(DungeonRoute.room()))) throw new IllegalStateException("aqui é " + ctx.computeOnClient(mc -> DungeonRoute.room()));
            }
            case "mapa" -> drawnMap(rest.split(" "));
            case "conta" -> System.out.println("[TESTE] foto: em " + ctx.computeOnClient(mc -> mc.player.position() + ", mobs " + StarredMobs.count() + ", aviso " + com.exemplo.paivapack.hud.Alerts.last() + ", portas " + com.exemplo.paivapack.world.DungeonMap.doors()));
            default -> server((order + " " + rest).strip().substring(1));
        }
    }

    /** O mapa do jogo, com a planta de verdade desta dungeon. @param done as salas limpas, como "0,1", com um "+" no fim quando os secrets também acabaram */
    private void drawnMap(String[] done) {
        boolean ahead = ctx.computeOnClient(mc -> cfg().doorsAhead);
        ctx.runOnClient(mc -> cfg().doorsAhead = true);
        for (int i = 0; i < 40 && is(mc -> com.exemplo.paivapack.world.DungeonMap.doors() == null || com.exemplo.paivapack.world.DungeonMap.doors().rooms().stream().mapToInt(r -> r.cells().size()).sum() < 35); i++) ctx.waitTicks(10);
        for (int i = 0; i < 40 && is(mc -> com.exemplo.paivapack.world.DungeonMap.doors().rooms().size() > 20); i++) ctx.waitTicks(10); // os quadrados de uma sala só se juntam quando o nome chega
        var grid = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.DungeonMap.doors());
        ctx.runOnClient(mc -> cfg().doorsAhead = ahead);
        byte[] map = new byte[128 * 128];
        for (var room : grid.rooms()) {
            for (var c : room.cells()) {
                boolean right = room.cells().contains(new com.exemplo.paivapack.core.DungeonGrid.Cell(c.col() + 1, c.row()));
                boolean down = room.cells().contains(new com.exemplo.paivapack.core.DungeonGrid.Cell(c.col(), c.row() + 1));
                paint(map, 5 + c.col() * 20, 5 + c.row() * 20, right ? 20 : 16, down ? 20 : 16, room.color());
            }
        }
        for (var d : grid.doors()) paint(map, 5 + d.from().col() * 20 + (d.down() ? 5 : 16), 5 + d.from().row() * 20 + (d.down() ? 16 : 5), d.down() ? 6 : 4, d.down() ? 4 : 6, d.color());
        for (String s : done) {
            if (s.isBlank()) continue;
            String[] at = s.replace("+", "").split(",");
            paint(map, 10 + Integer.parseInt(at[0]) * 20, 10 + Integer.parseInt(at[1]) * 20, 6, 6, s.endsWith("+") ? 30 : 34);
        }
        world.getServer().runOnServer(s -> {
            ItemStack item = new ItemStack(Items.FILLED_MAP);
            item.set(DataComponents.MAP_ID, new net.minecraft.world.level.saveddata.maps.MapId(777));
            s.getPlayerList().getPlayers().getFirst().getInventory().setItem(8, item);
        });
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> {
            var other = net.minecraft.world.level.saveddata.maps.MapDecorationTypes.BLUE_MARKER;
            List<net.minecraft.world.level.saveddata.maps.MapDecoration> heads = new ArrayList<>();
            heads.add(head(net.minecraft.world.level.saveddata.maps.MapDecorationTypes.FRAME, mc.player.getX(), mc.player.getZ(), 0));
            heads.add(head(other, -57, -57, 6));
            heads.add(head(other, -153, -89, 12));
            heads.add(head(other, -89, -25, 3));
            mc.getConnection().handleMapItemData(new net.minecraft.network.protocol.game.ClientboundMapItemDataPacket(new net.minecraft.world.level.saveddata.maps.MapId(777), (byte) 0, true, heads,
                    new net.minecraft.world.level.saveddata.maps.MapItemSavedData.MapPatch(0, 0, 128, 128, map)));
        });
        ctx.waitTicks(20);
    }

    private static net.minecraft.world.level.saveddata.maps.MapDecoration head(net.minecraft.core.Holder<net.minecraft.world.level.saveddata.maps.MapDecorationType> type, double x, double z, int turn) {
        return new net.minecraft.world.level.saveddata.maps.MapDecoration(type, (byte) ((5 + (x + 200) * 20 / 32) * 2 - 128), (byte) ((5 + (z + 200) * 20 / 32) * 2 - 128), (byte) turn, java.util.Optional.empty());
    }

    private static void paint(byte[] map, int left, int top, int wide, int tall, int color) {
        for (int y = top; y < top + tall; y++) for (int x = left; x < left + wide; x++) map[y * 128 + x] = (byte) color;
    }

    /** Edição do Modrinth: nem com as opções escritas à mão no arquivo algo atravessa a parede. */
    private void sealed(int one) {
        ctx.runOnClient(mc -> cfg().mobsThroughWalls = cfg().batsThroughWalls = cfg().matesThroughWalls = cfg().dungeonAhead = cfg().doorsAhead = cfg().batLines = true);
        server("summon bat 17.5 73 9.5 {NoAI:1b,Silent:1b,Tags:[\"alvo\"]}");
        server("summon armor_stand 14.5 69 10.5 {Invisible:1b,NoGravity:1b,CustomName:\"Wither Key\",Tags:[\"alvo\"]}");
        ctx.waitTicks(40);
        check(is(mc -> StarredMobs.count() == 1), "algo atravessou a parede: " + ctx.computeOnClient(mc -> StarredMobs.count()));
        int now = pixels("modrinth-parede", 0xFF8A1F);
        check(now < one * 1.3, "o mob de trás da parede apareceu: " + one + " e " + now);
        check(pixels("modrinth-morcego", 0x3D8BFF) < 20, "o morcego de trás da parede apareceu");
        check(is(mc -> com.exemplo.paivapack.world.DungeonKeys.count() == 0), "a chave de trás da parede foi marcada"); // a cor dela é quase a do céu
        check(is(mc -> com.exemplo.paivapack.world.DungeonMap.doors() == null), "procurou salas que ninguém abriu");
        check(is(mc -> com.exemplo.paivapack.core.Commands.all().stream().noneMatch(c -> c.line().equals("esp") || c.line().equals("/esp"))), "o /esp ainda está na lista");
        ctx.runOnClient(mc -> cfg().mobsThroughWalls = cfg().batsThroughWalls = cfg().matesThroughWalls = cfg().dungeonAhead = cfg().doorsAhead = false);
        server("kill @e[tag=alvo]");
        ok("nada através da parede");
    }

    /** Dois mobs iguais: um à vista e um atrás da parede. Só o primeiro pode ganhar contorno. */
    private void mobs() {
        server("time set noon"); // o céu do fim da tarde tem a cor do contorno
        server("tp @a 7.5 70 -1.5 0 5");
        server("fill 12 70 6 18 76 6 stone");
        for (String at : new String[] {"5.5 70 6.5", "15.5 70 9.5"}) {
            server("summon husk " + at + " {NoAI:1b,Silent:1b,Tags:[\"alvo\"]}");
            server("summon armor_stand " + at + " {Invisible:1b,Marker:1b,CustomName:\"✯ Husk 10k❤\",CustomNameVisible:1b,Tags:[\"alvo\"]}");
        }
        ctx.waitTicks(20);
        check(is(mc -> StarredMobs.count() == 1), "mobs marcados: " + ctx.computeOnClient(mc -> StarredMobs.count()));
        int one = pixels("estrela-uma-atras-da-parede", 0xFF8A1F);
        check(is(mc -> StarredMobs.lost().isEmpty()), "marcou um mob que nunca apareceu");
        check(one > 200, "o contorno não apareceu na tela: " + one);
        if (!Edition.FULL) {
            sealed(one);
            return;
        }
        // Desligado por padrão; ligado, o de trás da parede aparece também
        check(is(mc -> !cfg().mobsThroughWalls), "ver através da parede tem que vir desligado");
        ctx.runOnClient(mc -> cfg().mobsThroughWalls = true);
        server("summon enderman 13.5 70 9.5 {NoAI:1b,Silent:1b,CustomName:\"Dinnerbone\",Tags:[\"alvo\"]}");
        server("summon bat 17.5 73 9.5 {NoAI:1b,Silent:1b,Tags:[\"alvo\"]}");
        server("summon armor_stand 14.5 69 10.5 {Invisible:1b,NoGravity:1b,CustomName:\"Wither Key\",Tags:[\"alvo\"]}");
        ctx.waitTicks(20);
        check(is(mc -> StarredMobs.count() == 4), "através da parede: " + ctx.computeOnClient(mc -> StarredMobs.count()));
        int hidden = pixels("estrela-atraves-da-parede", 0xFF8A1F);
        check(hidden > 500, "o mob atrás da parede não apareceu: " + one + " e " + hidden);
        check(pixels("morcego-atraves-da-parede", 0x3D8BFF) > 20, "o morcego atrás da parede não apareceu");
        check(pixels("chave-atraves-da-parede", 0xC9B8FF) > 20, "a chave atrás da parede não apareceu");
        check(is(mc -> com.exemplo.paivapack.world.DungeonKeys.count() == 1), "a chave atrás da parede não foi marcada"); // o céu tem quase a cor dela
        // Em um pedaço do mapa todo tapado, que o Sodium nem manda desenhar
        server("fill 31 79 -49 48 96 -32 stone hollow");
        server("tp @a 7.5 70 -1.5 -139 -13"); // longe dos outros mobs, que têm a mesma cor
        ctx.waitTicks(40);
        int before = pixels("quarto-fechado-vazio", 0xFF8A1F);
        server("summon husk 40.5 84 -39.5 {NoAI:1b,NoGravity:1b,Silent:1b,Tags:[\"longe\"]}");
        server("summon armor_stand 40.5 84 -39.5 {Invisible:1b,Marker:1b,CustomName:\"✯ Husk 10k❤\",CustomNameVisible:1b,Tags:[\"longe\"]}");
        ctx.waitTicks(40);
        check(is(mc -> StarredMobs.count() == 5), "o mob do quarto fechado não foi achado: " + ctx.computeOnClient(mc -> StarredMobs.count()));
        int sealed = pixels("estrela-em-quarto-fechado", 0xFF8A1F);
        check(sealed > before + 15, "o mob do quarto fechado não apareceu: " + before + " e " + sealed);
        server("kill @e[tag=longe]");
        server("fill 31 79 -49 48 96 -32 air");
        server("tp @a 7.5 70 -1.5 0 5");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> cfg().batLines = false);
        int noLine = pixels("morcego-sem-linha", 0x3D8BFF);
        // Só o morcego: os outros de trás da parede somem, e a linha sai da mira
        ctx.runOnClient(mc -> {
            cfg().mobsThroughWalls = false;
            cfg().batsThroughWalls = cfg().batLines = true;
        });
        ctx.waitTicks(20);
        check(is(mc -> StarredMobs.count() == 2), "só o morcego através da parede: " + ctx.computeOnClient(mc -> StarredMobs.count()));
        int withLine = pixels("morcego-com-linha", 0x3D8BFF);
        check(withLine > noLine + 100, "a linha até o morcego não apareceu: " + noLine + " e " + withLine);
        ctx.runOnClient(mc -> cfg().starredMobs = false);
        ctx.waitTicks(20);
        check(is(mc -> StarredMobs.count() == 1), "o morcego tem que funcionar sem os mobs com estrela: " + ctx.computeOnClient(mc -> StarredMobs.count()));
        ctx.runOnClient(mc -> {
            cfg().starredMobs = true;
            cfg().batsThroughWalls = false;
        });
        ctx.waitTicks(20);
        check(is(mc -> StarredMobs.count() == 1), "o morcego tem que vir desligado: " + ctx.computeOnClient(mc -> StarredMobs.count()));
        // Um companheiro atrás da mesma parede, na cor da classe
        tab("Dungeon: Catacombs", "[312] Ana (Mage XLII)");
        ctx.runOnClient(mc -> {
            var body = new net.minecraft.client.player.RemotePlayer(mc.level, new GameProfile(new UUID(0x4000, 0x8000000000000009L), "Ana"));
            body.setId(992_000);
            body.setPos(17.5, 70, 12.5);
            mc.level.addEntity(body);
        });
        ctx.waitTicks(25);
        int alone = pixels("companheiro-desligado", 0x5FD0E6);
        ctx.runOnClient(mc -> cfg().matesThroughWalls = true);
        ctx.waitTicks(40);
        int mate = pixels("companheiro-atras-da-parede", 0x5FD0E6);
        check(mate > alone + 60, "o companheiro não apareceu: " + alone + " e " + mate);
        ctx.runOnClient(mc -> {
            cfg().matesThroughWalls = false;
            mc.level.removeEntity(992_000, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        });
        server("kill @e[type=enderman]");
        server("kill @e[type=bat]");
        server("kill @e[type=armor_stand,name=\"Wither Key\"]");
        ctx.waitTicks(25);
        check(is(mc -> StarredMobs.count() == 1), "desligado, o de trás da parede ficou: " + ctx.computeOnClient(mc -> StarredMobs.count()));
        server("fill 12 70 6 18 76 6 air");
        ctx.waitTicks(15);
        check(is(mc -> StarredMobs.count() == 2), "sem a parede: " + ctx.computeOnClient(mc -> StarredMobs.count()));
        int both = pixels("estrelas-duas", 0xFF8A1F);
        check(both > one * 1.3, "o segundo contorno não apareceu: " + one + " e " + both);
        ctx.runOnClient(mc -> cfg().strongOutline = false);
        check(pixels("estrelas-contorno-fino", 0xFFC08A) > 200, "o contorno fino não voltou");
        ctx.runOnClient(mc -> cfg().strongOutline = true);
        // Some atrás da parede e anda: a marca fica onde ele foi visto
        server("fill 12 70 6 18 76 6 stone");
        ctx.waitTicks(4);
        server("execute as @e[type=husk,tag=alvo,x=15,y=70,z=9,distance=..2] at @s run tp @s 17.5 70 12.5");
        ctx.waitTicks(20);
        check(is(mc -> StarredMobs.count() == 1 && StarredMobs.lost().size() == 1 && Math.abs(StarredMobs.lost().getFirst().x() - 15.5) < 0.1
                && Math.abs(StarredMobs.lost().getFirst().z() - 9.5) < 0.1), "última posição: " + ctx.computeOnClient(mc -> StarredMobs.lost()));
        check(is(mc -> Labels.arrowsShown() == 0), "seta com o lugar à vista");
        int with = pixels("estrela-ultima-posicao", 0xFF8A1F);
        ctx.runOnClient(mc -> cfg().lastSeen = false);
        int without = pixels("estrela-sem-ultima-posicao", 0xFF8A1F);
        check(with > without + 40, "o quadro no chão não apareceu: " + with + " e " + without);
        ctx.runOnClient(mc -> cfg().lastSeen = true);
        server("tp @a 7.5 70 -1.5 180 5");
        ctx.waitTicks(10);
        check(is(mc -> Labels.arrowsShown() > 0), "a seta não apareceu de costas");
        shots("estrela-seta");
        ctx.waitTicks(180);
        check(is(mc -> StarredMobs.lost().isEmpty() && Labels.arrowsShown() == 0), "a marca não sumiu: " + ctx.computeOnClient(mc -> StarredMobs.lost()));
        tab("Area: Hub");
        ctx.runOnClient(mc -> cfg().starredMobs = false);
        ctx.waitTicks(15);
        server("kill @e[tag=alvo]");
        ctx.runOnClient(mc -> cfg().starredMobs = true);
        ok("mobs com estrela");
    }

    private void mining() {
        tab("Area: Dwarven Mines", "Commissions:", " Mithril Miner: 36%", " Upper Mines Titanium: DONE", "Powders:",
                " Mithril: 1,234,567", " Gemstone: 45,000", "Forges:", " 1) Refined Diamond: 2h 3m", " 2) Drill Motor: Ready!");
        ctx.waitTicks(25);
        row("comissoes", "Mithril Miner", "36%");
        row("comissoes", "Upper Mines Titanium", "pronta");
        row("po", "Mithril", "1.2M");
        row("forja", "Drill Motor", "pronto");
        shots("mineracao");
        tab("Area: Dwarven Mines", "Forges:", " 1) Refined Diamond: Ready!");
        ctx.waitTicks(25);
        alert("Forja pronta: Refined Diamond");
        tell("A Golden Goblin has spawned!");
        alert("Goblin dourado!");
        shots("aviso");
        tell("[NPC] Fetchur: theyre red and soft");
        expectLast("Fetchur quer: Lã vermelha (Red Wool)");
        tab("Area: Mineshaft", "Frozen Corpses:", " Lapis: NOT LOOTED", " Umber: LOOTED");
        board("Cold: -72");
        ctx.waitTicks(25);
        row("mineshaft", "Frio", "72");
        row("mineshaft", "Umber", "saqueado");
        alert("Muito frio!");
        board();
        tab("Area: Crystal Hollows");
        // Dentro da ilha de verdade: fora dela o mapa não aceita lugar nenhum
        server("effect give @a slow_falling 60 0 true");
        server("tp @a 300.5 150 300.5");
        board("⏣ Jungle Temple");
        ctx.waitTicks(25);
        check(is(mc -> Hud.rows("hollows").getFirst().label().endsWith("Jungle Temple")), "lugares: " + rows("hollows"));
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(10);
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(2);
        check(is(mc -> Hud.bounds("hollows")[0] < 60), "depois de mudar a janela, o mapa ficou longe da borda");
        shots("hollows");
        server("effect clear @a slow_falling");
        // O Keeper of Gold põe o centro em 3,-33 a partir dele; o baú do teste é o primeiro da lista
        server("summon armor_stand 0.5 70 0.5 {CustomName:\"Keeper of Gold\",CustomNameVisible:1b,NoGravity:1b,Tags:[\"alvo\"]}");
        ctx.waitTicks(10);
        for (int[] at : new int[][] {{7, 2}, {12, 15}, {2, 18}}) {
            server("tp @a " + at[0] + ".0 70 " + at[1] + ".0");
            ctx.waitTicks(8);
            double d = Math.sqrt(Math.pow(3 - 38 - at[0], 2) + Math.pow(70 - 22 + 1 - 70, 2) + Math.pow(-33 + 26 - at[1], 2));
            for (int i = 0; i < 3; i++) bar("TREASURE: %.1fm".formatted(d).replace(',', '.'));
        }
        check(is(mc -> Mining.treasures().size() == 1 && Mining.treasures().getFirst()[0] == -35 && Mining.treasures().getFirst()[2] == -7),
                "tesouro: " + ctx.computeOnClient(mc -> Mining.treasures().stream().map(java.util.Arrays::toString).toList()));
        tell("You found 2 Jade Crystals with your Metal Detector!");
        check(is(mc -> Mining.treasures().isEmpty()), "achar o baú não limpou a marca");
        server("kill @e[tag=alvo]");
        board();
        ok("mineração");
    }

    /** A rota das minas segue as passagens de verdade e só chama a atenção quando vale a pena. */
    private void mines() {
        board("Dwarven Mines");
        tab("Area: Dwarven Mines", "Commissions:", " Mithril Miner: 10%", " Upper Mines Titanium: 40%");
        server("gamemode creative @a");
        server("tp @a -48.5 200 -121.5 90 15");
        ctx.waitTicks(10);
        server("fill -90 199 -150 -40 199 -100 stone");
        server("tp @a -48.5 200 -121.5 90 15");
        ctx.waitTicks(30);
        java.util.function.Supplier<String> to = () -> ctx.computeOnClient(mc -> com.exemplo.paivapack.world.MineRoute.to());
        check(to.get().equals("Upper Mines Titanium"), "rota das minas: " + to.get());
        double[] ends = ctx.computeOnClient(mc -> {
            var way = com.exemplo.paivapack.world.MineRoute.way();
            double longest = 0;
            for (int i = 1; i < way.size(); i++) longest = Math.max(longest, way.get(i).distanceTo(way.get(i - 1)));
            return new double[] {way.size(), way.getFirst().distanceTo(mc.player.position()), way.getFirst().distanceTo(way.getLast()), longest};
        });
        check(ends[0] > 8 && ends[1] < 1 && ends[2] > 20 && ends[2] < 110 && ends[3] < 25, "linha das minas: " + java.util.Arrays.toString(ends));
        shots("rota-das-minas");
        tab("Area: Dwarven Mines", "Commissions:", " Mithril Miner: 10%", " Umber Collector: 40%");
        for (int i = 0; i < 12 && !to.get().equals("Umber Collector"); i++) ctx.waitTicks(5); // refeito a cada 10, mas o jogo pode engasgar
        check(to.get().equals("Umber Collector"), "a comissão nova: " + to.get());
        ctx.waitTicks(2);
        System.out.println("[rota] " + to.get() + " | " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.SkyBlock.tab().commissions() + " " + mc.player.position()));
        alert("Mais perto por /warp base");
        tab("Area: Dwarven Mines", "Commissions:", " Mithril Miner: DONE", " Upper Mines Titanium: 40%");
        ctx.waitTicks(30);
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.world.MineRoute.to()).contains("Emissary"), "não foi entregar: " + to.get());
        server("give @a paper[custom_data={id:\"ROYAL_PIGEON\"}]");
        ctx.waitTicks(130);
        check(to.get().equals("Upper Mines Titanium"), "com o pombo ainda foi até o emissário: " + to.get());
        server("clear @a");
        tab("Area: Hub");
        ctx.waitTicks(25);
        check(to.get().isEmpty(), "a rota das minas continua fora delas: " + to.get());
        server("tp @a 0.5 70 0.5 0 10");
        board();
        ok("rota das minas");
    }

    /** O dia do lobby: em todo lugar o número; nas Crystal Hollows, quanto falta, e um aviso só. O céu escolhido não muda a conta. */
    private void lobbyDay() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("⏣ Village");
        tab("Area: Hub");
        server("time set 290000");
        settle(1500);
        System.out.println("[lobby] " + rows("lobby"));
        check(rows("lobby").contains("12") && !rows("lobby").contains("Tranca"), "o dia no Hub: " + rows("lobby"));
        cfg().skyClock = true;
        settle(500);
        check(rows("lobby").contains("12"), "o céu escolhido mudou o dia: " + rows("lobby"));
        cfg().skyClock = false;
        tab("Area: Crystal Hollows");
        board("⏣ Jungle");
        server("time set 450000");
        settle(1500);
        System.out.println("[lobby] " + rows("lobby") + " / " + ctx.computeOnClient(mc -> Alerts.last()));
        check(rows("lobby").contains("18") && rows("lobby").contains("Tranca em"), "perto de trancar: " + rows("lobby"));
        check(ctx.computeOnClient(mc -> Alerts.last()).contains("trancar"), "faltou avisar que vai trancar: " + ctx.computeOnClient(mc -> Alerts.last()));
        ctx.takeScreenshot("lobby-trancando");
        server("time set 836000");
        settle(1500);
        System.out.println("[lobby] " + rows("lobby") + " / " + ctx.computeOnClient(mc -> Alerts.last()));
        check(rows("lobby").contains("Trancado") && rows("lobby").contains("Fecha em"), "perto de fechar: " + rows("lobby"));
        check(ctx.computeOnClient(mc -> Alerts.last()).contains("fechando"), "faltou avisar que vai fechar: " + ctx.computeOnClient(mc -> Alerts.last()));
        ctx.takeScreenshot("lobby-fechando");
        server("time set 1000");
        ok("dia do lobby");
    }

    /** O F3 do pacote: cada parte no lugar, nada repetido a cada quadro, sozinho na tela, e os ajustes valendo. */
    private void f3() {
        java.util.function.Consumer<Boolean> open = on -> ctx.runOnClient(mc -> mc.debugEntries.setOverlayVisible(on));
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            mc.player.setXRot(60);
        });
        open.accept(true);
        settle(700);
        ctx.takeScreenshot("f3-1080");
        String place = ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.DebugPanel.text(com.exemplo.paivapack.core.DebugText.Part.PLACE));
        for (com.exemplo.paivapack.core.DebugText.Part p : com.exemplo.paivapack.core.DebugText.Part.values()) {
            System.out.println("[f3] " + p + ": " + ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.DebugPanel.text(p)).replace('\n', '|'));
        }
        check(place.contains("Posição") && place.contains("Olhando para"), "o F3 sem o lugar: " + place);
        cfg().f3 = false;
        settle(200);
        ctx.takeScreenshot("f3-original");
        cfg().f3 = true;
        for (net.minecraft.resources.Identifier id : ctx.computeOnClient(mc -> List.copyOf(net.minecraft.client.gui.components.debug.DebugScreenEntries.allEntries().keySet()))) {
            if (id.getNamespace().equals("minecraft") && !id.getPath().startsWith("visualize") && !id.getPath().startsWith("chunk_section") && !id.getPath().contains("borders") && !id.getPath().contains("hitboxes")) {
                ctx.runOnClient(mc -> mc.debugEntries.setStatus(id, net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.IN_OVERLAY));
            }
        }
        settle(300);
        ctx.takeScreenshot("f3-tudo-1080");
        ctx.getInput().resizeWindow(854, 480);
        settle(300);
        ctx.takeScreenshot("f3-tudo-480");
        ctx.runOnClient(mc -> mc.debugEntries.loadProfile(net.minecraft.client.gui.components.debug.DebugScreenProfile.DEFAULT));
        open.accept(false);
        settle(400);
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.DebugPanel.drawnAgo()) > 200, "o F3 não fechou");
        command("/f3");
        settle(700);
        ctx.takeScreenshot("f3-ajustes-480");
        ctx.getInput().resizeWindow(1920, 1080);
        settle(300);
        tap("right:place");
        tap("tone:place");
        tap("off:drawing");
        tap("back+");
        tap("size+");
        settle(200);
        ctx.takeScreenshot("f3-ajustes-1080");
        com.exemplo.paivapack.core.DebugLook look = cfg().debug;
        check(look.places.stream().anyMatch(p -> p.part == com.exemplo.paivapack.core.DebugText.Part.PLACE && p.right && p.color != -1), "o lugar não foi para a direita");
        check(look.places.stream().anyMatch(p -> p.part == com.exemplo.paivapack.core.DebugText.Part.DRAWING && !p.on), "o desenho não saiu");
        press(GLFW.GLFW_KEY_ESCAPE);
        open.accept(true);
        settle(700);
        ctx.takeScreenshot("f3-ajustado");
        open.accept(false);
        cfg().debug = new com.exemplo.paivapack.core.DebugLook().fix();
        cfg().sizes.remove(com.exemplo.paivapack.core.Size.DEBUG);
        ok("F3");
    }

    /** O histórico longo: guarda, não pesa, sobrevive à troca de servidor e a barra volta até o começo. */
    private void longChat() {
        java.util.function.Supplier<Integer> kept = () -> ctx.computeOnClient(mc -> ((com.exemplo.paivapack.chat.ChatLines) mc.gui.hud.getChat()).paivapack$all().size());
        ctx.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            for (int i = 0; i < 10_050; i++) mc.gui.hud.getChat().addClientSystemMessage(net.minecraft.network.chat.Component.literal("Mensagem número " + i + (i == 9_000 ? " do tesouro" : "")));
        });
        ctx.waitTicks(5);
        check(kept.get() == 10_000, "guardou " + kept.get());
        double[] cost = ctx.computeOnClient(mc -> {
            long from = System.nanoTime();
            for (int i = 0; i < 200; i++) mc.gui.hud.getChat().addClientSystemMessage(net.minecraft.network.chat.Component.literal("Outra " + i));
            long added = System.nanoTime();
            mc.gui.hud.getChat().rescaleChat();
            return new double[] {(added - from) / 200e6, (System.nanoTime() - added) / 1e6};
        });
        System.out.println("[histórico] ms por mensagem e ao mudar a janela: " + java.util.Arrays.toString(cost));
        check(cost[0] < 1, "cada mensagem custa " + cost[0] + " ms");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.getInput().pressKey(o -> o.keyChat);
        settle(600);
        double[] rail = ctx.computeOnClient(mc -> ChatView.spot("rail"));
        check(rail != null, "faltou a barra do histórico");
        double scale = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        ctx.getInput().setCursorPos(rail[0] * scale, rail[1] * scale);
        ctx.waitTicks(2);
        ctx.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        for (int i = 0; i < 60; i++) {
            ctx.getInput().setCursorPos(rail[0] * scale, 300);
            ctx.waitTicks(1);
        }
        ctx.takeScreenshot("historico-subindo");
        ctx.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        check(is(mc -> ChatView.line("Outra 199")[1] > mc.getWindow().getGuiScaledHeight() * 2), "a barra não subiu");
        press(GLFW.GLFW_KEY_ESCAPE);
        // Um botão de outro servidor não pode mandar comando depois que você entra neste
        ctx.runOnClient(mc -> {
            var style = net.minecraft.network.chat.Style.EMPTY;
            mc.gui.hud.getChat().addClientSystemMessage(Component.literal("Prêmio: ").append(Component.literal("[RESGATAR]")
                    .withStyle(style.withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand("/coopadd Fulano")).withInsertion("/coopadd Fulano"))));
            mc.gui.hud.getChat().addClientSystemMessage(Component.translatable("chat.square_brackets", Component.literal("dentro")
                    .withStyle(style.withClickEvent(new net.minecraft.network.chat.ClickEvent.SuggestCommand("/coopadd Fulano")))));
            mc.gui.hud.getChat().addClientSystemMessage(Component.literal("site")
                    .withStyle(style.withClickEvent(new net.minecraft.network.chat.ClickEvent.OpenUrl(java.net.URI.create("https://hypixel.net")))));
        });
        int before = kept.get();
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(true));
        check(kept.get() == before, "trocar de servidor apagou o histórico");
        List<String> clicks = ctx.computeOnClient(mc -> {
            List<String> all = new ArrayList<>();
            for (var m : ((com.exemplo.paivapack.chat.ChatLines) mc.gui.hud.getChat()).paivapack$all()) m.content().visit((s, text) -> {
                if (s.getClickEvent() != null || s.getInsertion() != null) all.add(text);
                return java.util.Optional.empty();
            }, net.minecraft.network.chat.Style.EMPTY);
            return all;
        });
        check(clicks.equals(List.of("site")), "botões de outro servidor continuam valendo: " + clicks);
        check(is(mc -> ((com.exemplo.paivapack.chat.ChatLines) mc.gui.hud.getChat()).paivapack$all().get(2).content().getString().equals("Prêmio: [RESGATAR]")), "o texto do botão sumiu");
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        check(kept.get() == 0, "o F3+D não limpou: " + kept.get());
        ok("histórico longo");
    }

    /** Os eventos das minas: painel, avisos, rota e a tela dos guias. */
    private void mineEvents() {
        java.util.function.Supplier<String> to = () -> ctx.computeOnClient(mc -> com.exemplo.paivapack.world.MineRoute.to());
        board("⏣ Dwarven Village");
        tab("Area: Dwarven Mines", "Commissions:", " Upper Mines Titanium: 40%");
        server("gamemode creative @a");
        server("tp @a -48.5 200 -121.5 90 15");
        ctx.waitTicks(10);
        server("fill -90 199 -150 -40 199 -100 stone");
        server("tp @a -48.5 200 -121.5 90 15");
        ctx.waitTicks(30);
        check(to.get().equals("Upper Mines Titanium"), "sem evento a rota é da comissão: " + to.get());

        tell("⚑ The Raffle event starts in 20 seconds!\nClick here to teleport to Garry and prepare!");
        alert("Raffle");
        server("bossbar add evento \"EVENT RAFFLE ACTIVE IN ROYAL PALACE for 02:10\"");
        server("bossbar set evento players @a");
        server("give @a name_tag[custom_data={id:\"MINING_RAFFLE_TICKET\"}] 3");
        board("⏣ Dwarven Village", "Event: RAFFLE", "Tickets: 8 (4.1%)", "Pool: 291");
        ctx.waitTicks(40);
        row("eventominas", "Onde", "Royal Palace");
        row("eventominas", "Entregues", "8/10");
        row("eventominas", "Com você", "3");
        check(to.get().equals("Old Man Garry"), "com o Garry perto, a rota é por ele: " + to.get());
        shots("evento-raffle");
        ctx.getInput().resizeWindow(1920, 1080);
        server("summon item -50.5 200.2 -121.5 {Item:{id:\"minecraft:name_tag\",count:1,components:{\"minecraft:custom_data\":{id:\"MINING_RAFFLE_TICKET\"}}},PickupDelay:32767,NoGravity:1b}");
        ctx.waitTicks(15);
        seen("evento-bilhete", 0xFFD58A, 20);
        server("kill @e[type=item]");

        tell("✯ A Fallen Star has crashed at Royal Mines! Nearby ore and Powder drops are amplified!");
        ctx.waitTicks(15);
        check(rows("eventominas").contains("Royal Mines"), "faltou a estrela: " + rows("eventominas"));
        server("bossbar remove evento");
        tell("                    RAFFLE ENDED!");
        ctx.waitTicks(20);
        check(to.get().equals("Upper Mines Titanium"), "o evento acabou e a rota não voltou: " + to.get());

        // Com o Don Expresso indo embora, a linha vai entregar
        server("clear @a");
        server("give @a prismarine_crystals[custom_data={id:\"MITHRIL_GOURMAND\"}] 40");
        server("bossbar add evento \"EVENT MITHRIL GOURMAND ACTIVE IN UPPER MINES for 00:20\"");
        server("bossbar set evento players @a");
        board("⏣ Dwarven Village", "Remaining: 1,204", "Your Tasty Mithril: 12");
        ctx.waitTicks(30);
        alert("Entregue ao Don Expresso");
        check(to.get().equals("Don Expresso"), "a rota não foi entregar: " + to.get());
        shots("evento-gourmand");
        ctx.getInput().resizeWindow(1920, 1080);

        command("/minas");
        settle(900);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.MineEventScreen), "a tela dos guias não abriu");
        look("minas-gourmand");
        for (String page : List.of("raid", "raffle", "powder", "together", "star", "ghast", "weather", "cult")) {
            tap("page:" + page);
            settle(700);
            look("minas-" + page);
        }
        tap("page:star");
        settle(200);
        tap("go:Royal Mines");
        check(is(mc -> com.exemplo.paivapack.world.MineEventWatch.following().equals("Royal Mines")), "não traçou a rota");
        ctx.getInput().resizeWindow(854, 480);
        for (String page : List.of("raffle", "star", "weather")) {
            tap("page:" + page);
            settle(700);
            look("minas-pequena-" + page);
        }
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        press(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(15);
        check(to.get().equals("Royal Mines"), "a linha escolhida no guia: " + to.get());
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.MineEventWatch.follow("Royal Mines"));
        ctx.runOnClient(mc -> cfg().mineEvents = false);
        ctx.waitTicks(15);
        check(!to.get().equals("Don Expresso"), "a rota ficou com a opção desligada: " + to.get());
        ctx.runOnClient(mc -> cfg().mineEvents = true);
        server("bossbar remove evento");
        server("clear @a");
        tab("Area: Hub");
        ctx.waitTicks(25);
        server("tp @a 0.5 70 0.5 0 10");
        board();
        ok("eventos das minas");
    }

    private void fishing() {
        tab("Area: Crimson Isle");
        ctx.waitTicks(15);
        String[] messages = ctx.computeOnClient(mc -> creatureMessages());
        tell(messages[0]);
        tell("Double Hook!");
        tell(messages[0]);
        ctx.waitTicks(10);
        row("pesca", "Criaturas", "3");
        row("pesca", "Sem rara há", "3");
        tell(messages[1]);
        ctx.waitTicks(10);
        alert("Thunder!");
        row("pesca", "Desde Thunder", "0");
        tell("TROPHY FISH! You caught a Lava Horse BRONZE!");
        ctx.waitTicks(10);
        check(rows("trofeus").contains("Lava Horse"), "troféus: " + rows("trofeus"));
        tell("You spot a Golden Fish surface from beneath the lava!");
        ctx.waitTicks(10);
        check(rows("dourado").contains("apareceu!"), "peixe dourado: " + rows("dourado"));
        shots("pesca");
        ok("pesca");
    }

    /** O que a pesca do Riccio tem: hotspot, chefes, garantia dos troféus, efeitos, drops e equipamento. */
    private void sea() {
        tab("Area: Crimson Isle", "Pet:", " [Lvl 100] Slug");
        server("fill -8 -61 3 8 -61 18 water");
        server("time set noon");
        server("tp @a 0.5 -60 0.5 0 12");
        ItemStack rod = real(Items.FISHING_ROD, "Hellfire Rod", "HELL_ROD", 1);
        rod.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("ථ Hook NONE"))));
        ItemStack bait = named(Items.NETHER_STAR, "Whale Bait");
        bait.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Bait Remaining: 184"))));
        world.getServer().runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            player.getInventory().setItem(0, rod);
            player.getInventory().setItem(8, bait);
            player.getInventory().setSelectedSlot(0);
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket(0));
            // Os dois textos do hotspot vêm com números seguidos
            for (String text : new String[] {"HOTSPOT", "+15 Sea Creature Chance"}) {
                var stand = new net.minecraft.world.entity.decoration.ArmorStand(player.level(), 0.5, text.equals("HOTSPOT") ? -58.6 : -58.9, 8.5);
                stand.setCustomName(Component.literal(text));
                stand.setCustomNameVisible(true);
                stand.setInvisible(true);
                stand.setNoGravity(true);
                player.level().addFreshEntity(stand);
            }
        });
        ctx.waitTicks(20);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            server("particle minecraft:dust{color:[1.0,0.4117,0.7059],scale:1.0} " + (0.5 + 3 * Math.sin(a)) + " -59.9 " + (8.5 + 3 * Math.cos(a)) + " 0 0 0 0 1");
        }
        ctx.waitTicks(10);
        check(ctx.computeOnClient(mc -> chatList(mc, "allMessages").toString()).contains("Sea Creature Chance"), "o hotspot não foi oferecido ao grupo");

        tell("You consumed a Moby-Duck and gained +10☯ Fishing Wisdom for 60m!");
        ctx.waitTicks(10);
        check(rows("tempopesca").contains("Moby-Duck"), "efeitos: " + rows("tempopesca"));
        tell("SALT: Your Hot Salt has expired!");
        alert("Hot Salt acabou");

        String[] messages = ctx.computeOnClient(mc -> creatureMessages());
        ctx.runOnClient(mc -> cfg().shortCatches = true);
        tell(messages[1]);
        check(is(mc -> chatList(mc, "allMessages").stream().anyMatch(m -> ((GuiMessage) m).content().getString().equals("Thunder"))), "a mensagem da criatura não encurtou");
        tell(messages[1]);
        ctx.waitTicks(10);
        row("raras", "Flash I", "2");
        tell("INSANE DROP! (Enchanted Book (Flash I)) (+300% ✯ Magic Find)");
        alert("Flash I depois de 2");
        for (String tier : new String[] {"BRONZE", "SILVER"}) tell("TROPHY FISH! You caught a Vanille " + tier + "!");
        ctx.waitTicks(10);
        row("trofeus", "Ouro de Vanille", "2/100");
        row("tempopesca", "Iscas", "184");

        ctx.getInput().pressKey(o -> o.keyUse);
        ctx.waitTicks(45);
        check(is(mc -> mc.player.fishing != null), "a vara não arremessou");
        server("summon ravager 6.5 -60 12.5 {NoAI:1b,Silent:1b,Rotation:[150f,0f],Tags:[\"chefe\"]}");
        server("summon armor_stand 6.5 -57.6 12.5 {Invisible:1b,Marker:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:\"[Lv600] Lord Jawbus 61M/100M❤\",Tags:[\"chefe\"]}");
        ctx.waitTicks(15);
        check(rows("chefesmar").contains("Lord Jawbus"), "chefes: " + rows("chefesmar"));
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        shots("mar");
        pixels("mar", 0x5FD0D0);
        server("kill @e[tag=chefe]");
        ctx.waitTicks(10);
        check(rows("chefesmar").equals("[]"), "o chefe continuou no painel: " + rows("chefesmar"));

        ItemStack fish = named(Items.TROPICAL_FISH, "Vanille");
        fish.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Progress to GOLD: 41/100"), Component.literal("Progress to DIAMOND: 310/600"))));
        chest("Trophy Fishing", Map.of(13, fish));
        esc();
        ctx.waitTicks(10);
        row("trofeus", "Ouro de Vanille", "41/100");
        row("trofeus", "Diamante", "310/600");
        ok("mar");
    }

    /** Funções dos mods menores: roda, comparação, preços, Scatha, Safari, tempos, lugar e vida. */
    /** Um retrato do desenho que o jogo escolhe para um papel com este modelo. */
    private static String modelOf(String model) {
        ItemStack item = new ItemStack(Items.PAPER);
        if (model != null) item.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.parse(model));
        return modelOf(item);
    }

    /** Um item como o Hypixel manda hoje: papel, com o desenho do pacote por cima. */
    private static ItemStack packed(String id, String model, String name) {
        ItemStack item = named(Items.PAPER, name);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("id", id);
        item.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
        item.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("hypixel_skyblock", "item/" + model));
        item.set(DataComponents.TOOLTIP_STYLE, net.minecraft.resources.Identifier.fromNamespaceAndPath("hypixel_skyblock", "legendary"));
        return item;
    }

    /** O pacote de verdade, se quem roda a prova apontar um; ele não pode ir junto com o mod. Sem ele, um pequeno com os mesmos nomes. */
    private static void serverPack(java.nio.file.Path to) throws java.io.IOException {
        String real = System.getenv("PAIVASKY_PACOTE");
        if (real != null) {
            java.nio.file.Files.createDirectories(to.getParent());
            java.nio.file.Files.copy(java.nio.file.Path.of(real), to, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return;
        }
        java.nio.file.Files.createDirectories(to.getParent());
        try (var zip = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(to))) {
            Map<String, String> files = new HashMap<>(Map.of("pack.mcmeta", "{\"pack\":{\"pack_format\":88,\"min_format\":88,\"max_format\":88,\"description\":\"prova\"}}"));
            for (String m : List.of("uncategorized/hyperion", "uncategorized/day_crystal", "power_stones/diamond_flesh")) files.put("assets/hypixel_skyblock/items/item/" + m + ".json", "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"minecraft:item/apple\"}}");
            for (var f : files.entrySet()) {
                zip.putNextEntry(new java.util.zip.ZipEntry(f.getKey()));
                zip.write(f.getValue().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                zip.closeEntry();
            }
            for (String f : List.of("tooltip/background", "tooltip/frame")) {
                zip.putNextEntry(new java.util.zip.ZipEntry("assets/minecraft/textures/gui/sprites/" + f + ".png"));
                java.awt.image.BufferedImage red = new java.awt.image.BufferedImage(100, 100, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                for (int i = 0; i < 10_000; i++) red.setRGB(i % 100, i / 100, 0xFFFF0000);
                javax.imageio.ImageIO.write(red, "png", zip);
                zip.closeEntry();
            }
        }
    }

    /** Se este arquivo do Minecraft está vindo do pacote do servidor. */
    private static boolean fromPack(String folder, String path) {
        var found = Minecraft.getInstance().getResourceManager().listResources(folder, id -> id.getNamespace().equals("minecraft") && id.getPath().equals(path));
        return found.values().stream().anyMatch(r -> r.sourcePackId().contains("prova-pacote"));
    }

    /** Os itens que o Hypixel manda como papel voltam ao desenho que tinham. */
    private void oldLooks() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub", "Purse: 1,000");
        java.nio.file.Path pack = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("resourcepacks/prova-pacote.zip");
        try {
            serverPack(pack);
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        ctx.runOnClient(mc -> {
            var packs = mc.getResourcePackRepository();
            packs.reload();
            packs.addPack("file/prova-pacote.zip");
            mc.reloadResourcePacks();
        });
        play(8000);
        check(is(mc -> fromPack("textures/gui/sprites", "textures/gui/sprites/tooltip/frame.png")), "o pacote da prova não carregou");
        ItemStack sword = packed("HYPERION", "uncategorized/hyperion", "§6Heroic Hyperion");
        ItemStack crystal = packed("DAY_CRYSTAL", "uncategorized/day_crystal", "§9Day Crystal");
        ItemStack fresh = packed("DIAMOND_FLESH", "power_stones/diamond_flesh", "§9Diamond Flesh");
        ItemStack bare = packed("", "uncategorized/hyperion", "§fEnfeite");
        Map<Integer, ItemStack> all = new HashMap<>(Map.of(10, sword, 11, crystal, 12, fresh, 13, packed("KISMET_FEATHER", "community_center/bits_shop/kismet_feather", "§5Kismet Feather"),
                14, packed("WITHER_CLOAK", "uncategorized/wither_cloak_sword", "§5Wither Cloak Sword"), 15, packed("VOIDEDGE_KATANA", "slayer/enderman/weapons/katanas/voidedge_katana", "§9Voidedge Katana"), 16, bare));
        String theirs = ctx.computeOnClient(mc -> modelOf(sword));
        check(!theirs.equals(ctx.computeOnClient(mc -> modelOf(new ItemStack(Items.IRON_SWORD)))), "desligada, a opção não pode mudar nada");
        chest("Chest", all);
        hover(10);
        look("textura-pacote");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();

        ctx.runOnClient(mc -> cfg().noHypixelTextures = true);
        check(is(mc -> modelOf(sword).equals(modelOf(new ItemStack(Items.IRON_SWORD)))), "a Hyperion devia ser uma espada de ferro, e não um papel");
        check(is(mc -> modelOf(crystal).startsWith("[") && !modelOf(crystal).equals(modelOf((String) null)) && modelOf(crystal).split(",")[0].equals(modelOf(new ItemStack(Items.PLAYER_HEAD)).split(",")[0].replace("]", ""))), "o cristal devia ser uma cabeça: " + ctx.computeOnClient(mc -> modelOf(crystal)));
        check(is(mc -> com.exemplo.paivapack.inventory.PlainLook.head(crystal, null) != null), "a cabeça ficou sem rosto");
        check(is(mc -> modelOf(fresh).equals(modelOf("hypixel_skyblock:item/power_stones/diamond_flesh")) && !modelOf(fresh).equals(modelOf((String) null))), "quem nunca teve outro desenho não pode virar papel");
        check(is(mc -> modelOf(bare).equals(theirs)), "um enfeite sem código fica como veio");
        play(9000); // as dicas e as cores só mudam lendo as texturas de novo
        check(!is(mc -> fromPack("textures/gui/sprites", "textures/gui/sprites/tooltip/frame.png")), "a moldura da dica continua a do pacote");
        check(is(mc -> mc.getResourceManager().getResource(net.minecraft.resources.Identifier.withDefaultNamespace("textures/gui/sprites/tooltip/frame.png")).isPresent()), "a moldura do jogo sumiu");
        chest("Chest", all);
        hover(10);
        look("textura-antiga");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();

        ctx.runOnClient(mc -> cfg().noHypixelTextures = false);
        play(9000);
        check(is(mc -> modelOf(sword).equals(modelOf("hypixel_skyblock:item/uncategorized/hyperion")) && fromPack("textures/gui/sprites", "textures/gui/sprites/tooltip/frame.png")), "desligar devia trazer o pacote de volta");
        ok("textura");
    }

    private static String modelOf(ItemStack item) {
        Minecraft mc = Minecraft.getInstance();
        List<Object> layers = new ArrayList<>();
        mc.getItemModelResolver().appendItemLayers(new net.minecraft.client.renderer.item.ItemStackRenderState() {
            @Override public void appendModelIdentityElement(Object element) { layers.add(element.getClass().getSimpleName() + System.identityHashCode(element)); }
        }, item, net.minecraft.world.item.ItemDisplayContext.GUI, mc.level, null, 0);
        return layers.toString();
    }

    /** O que vai para o desenho de um mob: fogo e nome. */
    private String seen(String name) {
        return ctx.computeOnClient(mc -> {
            for (var e : mc.level.entitiesForRendering()) {
                if (!e.hasCustomName() || !e.getCustomName().getString().equals(name)) continue;
                var state = mc.getEntityRenderDispatcher().extractEntity(e, 1);
                return ((state.displayFireAnimation ? "fogo " : "") + (state.nameTag != null ? "nome" : "")).strip();
            }
            return "sumiu";
        });
    }

    /** A claridade média da tela, de 0 a 255. */
    private double light(String name) {
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false)); // o chat tapa meia tela
        try {
            var image = javax.imageio.ImageIO.read(ctx.takeScreenshot(name).toFile());
            long sum = 0;
            int n = 0;
            // Só o gramado do lado direito: a lava, a mão e o chat têm brilho próprio
            for (int y = image.getHeight() * 47 / 100; y < image.getHeight() * 58 / 100; y += 5) {
                for (int x = image.getWidth() * 9 / 10; x < image.getWidth(); x += 5, n++) sum += image.getRGB(x, y) >> 8 & 255;
            }
            return sum / (double) n;
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** A distância da câmera até os olhos. */
    private double back() {
        return ctx.computeOnClient(mc -> mc.gameRenderer.mainCamera().position().distanceTo(mc.player.getEyePosition()));
    }

    private int drawn() {
        ctx.waitTicks(4);
        return ctx.computeOnClient(mc -> {
            int n = 0;
            var eye = mc.gameRenderer.mainCamera().position();
            for (var e : mc.level.entitiesForRendering()) if (e != mc.player && !com.exemplo.paivapack.performance.Performance.hides(e, eye.x, eye.y, eye.z)) n++;
            return n;
        });
    }

    /** O tempo da CPU e da placa de vídeo por quadro, com a placa terminando o trabalho antes de cada medida. */
    private String cost(int rounds) {
        List<Long> t = new ArrayList<>();
        for (int i = 0; i < rounds; i++) {
            ctx.waitTick();
            t.add(ctx.computeOnClient(mc -> {
                org.lwjgl.opengl.GL11.glFinish();
                long from = System.nanoTime();
                mc.gameRenderer.update(mc.getDeltaTracker());
                mc.gameRenderer.extract(mc.getDeltaTracker(), true);
                mc.gameRenderer.render(mc.getDeltaTracker(), true);
                org.lwjgl.opengl.GL11.glFinish();
                return System.nanoTime() - from;
            }));
        }
        t.sort(null);
        return String.format(java.util.Locale.ROOT, "%.2f ms (p95 %.2f)", t.get(t.size() / 2) / 1e6, t.get(t.size() * 95 / 100) / 1e6);
    }

    private void cuts() {
        board("Hub");
        tab("Area: Hub");
        server("time set noon");
        server("tp @a 0.5 -60 0.5 0 5");
        ctx.runOnClient(mc -> {
            options(0);
            cfg().chatWords.clear();
        });
        for (int i = 0; i < 160; i++) {
            server("summon armor_stand " + (i % 16 - 7.5) + " -60 " + (i / 16 * 2 + 9.5) + " {NoGravity:1b,Tags:[\"corte\"],equipment:{head:{id:\"minecraft:diamond_helmet\",count:1},chest:{id:\"minecraft:golden_chestplate\",count:1},legs:{id:\"minecraft:iron_leggings\",count:1}}}");
        }
        server("fill -12 -60 6 12 -57 6 stone");
        server("setblock 3 -60 4 lava");
        ctx.waitTicks(50);
        ctx.getInput().resizeWindow(1920, 1080);
        check(drawn() == 160, "sem o corte, todos deviam ser desenhados: " + drawn());
        System.out.println("[TESTE] CUSTO atrás da parede, sem corte: " + cost(60));
        ctx.runOnClient(mc -> cfg().skipBehindWalls = true);
        check(drawn() == 0, "atrás da parede ainda desenha: " + drawn());
        // Ao entrar em um servidor, a primeira imagem pode sair antes do primeiro tick: aqui o jogo fechava
        ctx.runOnClient(mc -> {
            try {
                var level = Class.forName("com.exemplo.paivapack.performance.Walls").getDeclaredField("level");
                level.setAccessible(true);
                level.set(null, null);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
            var eye = mc.gameRenderer.mainCamera().position();
            int hidden = 0;
            for (var e : mc.level.entitiesForRendering()) if (com.exemplo.paivapack.performance.Performance.hides(e, eye.x, eye.y, eye.z)) hidden++;
            check(hidden > 0, "sem o primeiro tick, a parede devia continuar escondendo");
        });
        System.out.println("[TESTE] CUSTO atrás da parede, com corte: " + cost(60));
        server("setblock 0 -59 6 air");
        ctx.waitTicks(20);
        int hole = drawn();
        check(hole > 0 && hole < 160, "por um buraco deviam aparecer alguns: " + hole);
        server("fill -12 -60 6 12 -57 6 glass");
        ctx.waitTicks(20);
        check(drawn() == 160, "vidro não esconde: " + drawn());
        server("fill -12 -60 6 12 -57 6 air");
        ctx.waitTicks(20);
        check(drawn() == 160, "sem parede, todos aparecem: " + drawn());
        check(visited(3) >= 160, "sem a opção, os suportes seguem normais");
        ctx.runOnClient(mc -> cfg().stillStands = true);
        ctx.waitTicks(30);
        // O servidor repete a posição de todos de tempos em tempos, e aí eles acordam por três ticks: vale a janela mais quieta
        int awake = visited(3);
        for (int i = 0; i < 4 && awake > 60; i++) awake = visited(3);
        check(awake <= 60, "os suportes parados continuam gastando: " + awake);
        check(ctx.computeOnClient(mc -> stands(mc).stream().mapToInt(e -> e.tickCount).min().orElse(0)) > 30, "a idade dos suportes parou");
        server("execute as @e[tag=corte,limit=1,sort=nearest,x=0.5,y=-60,z=0.5] at @s run tp @s ~ ~3 ~");
        ctx.waitTicks(20);
        check(is(mc -> {
            for (var e : mc.level.entitiesForRendering()) if (e != mc.player && Math.abs(e.getY() + 57) < 0.01 && e.yo == e.getY()) return true;
            return false;
        }), "um suporte que se mexe parou no caminho");
        server("summon zombie 0.5 -60 5.5 {NoAI:1b,Glowing:1b,Silent:1b}");
        ctx.waitTicks(20);
        for (String[] mode : new String[][] {{"cheio", ""}, {"70", "lowWorld"}, {"50", "tinyWorld"}}) {
            ctx.runOnClient(mc -> {
                cfg().lowWorld = mode[1].equals("lowWorld");
                cfg().tinyWorld = mode[1].equals("tinyWorld");
            });
            ctx.waitTicks(4);
            ctx.takeScreenshot("mundo-" + mode[0]);
            ctx.getInput().resizeWindow(3840, 2160);
            ctx.waitTicks(4);
            System.out.println("[TESTE] CUSTO mundo " + mode[0] + " em 4K: " + cost(60));
            ctx.getInput().resizeWindow(1920, 1080);
            ctx.waitTicks(4);
        }
        ctx.runOnClient(mc -> cfg().tinyWorld = false);
        System.out.println("[TESTE] CUSTO sem nada ligado: " + cost(60));
        int chunks = ctx.computeOnClient(mc -> mc.options.renderDistance().get());
        boolean bob = is(mc -> mc.options.bobView().get());
        ctx.runOnClient(mc -> {
            com.exemplo.paivapack.performance.Performance.setVideo(true, false);
            com.exemplo.paivapack.performance.Performance.setVideo(true, true);
            cfg().noParticles = cfg().noAmbient = cfg().stillTextures = cfg().noSky = cfg().hideNames = cfg().plainPlayers = cfg().tinyWorld = true;
            cfg().fewerParticles = cfg().hidePlayers = cfg().hideEntities = cfg().hideBlocks = cfg().noWeather = cfg().noGlint = true;
        });
        ctx.waitTicks(30);
        ctx.takeScreenshot("tudo-ligado");
        System.out.println("[TESTE] CUSTO com tudo ligado: " + cost(60));
        // O fogo de artifício mexe na partícula que acabou de criar: sem ela o jogo fechava
        server("summon firework_rocket 3 -58 6 {LifeTime:2,FireworksItem:{id:\"minecraft:firework_rocket\",count:1,components:{\"minecraft:fireworks\":{explosions:[{shape:\"small_ball\",colors:[I;16711680]}]}}}}");
        ctx.waitTicks(30);
        // O céu nasce de novo ao recarregar as texturas, já com o mundo menor; depois a tela menor deixa de existir
        ctx.runOnClient(mc -> cfg().noSky = false);
        var reload = ctx.computeOnClient(mc -> mc.reloadResourcePacks());
        ctx.waitFor(mc -> reload.isDone() && mc.gui.overlay() == null, 1200);
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> cfg().tinyWorld = false);
        ctx.waitTicks(10);
        ctx.takeScreenshot("ceu-depois-do-mundo-menor");
        check(is(mc -> mc.options.renderDistance().get() <= 4 && !mc.options.bobView().get()), "o vídeo no mínimo não aplicou");
        ctx.runOnClient(mc -> {
            com.exemplo.paivapack.performance.Performance.setVideo(false, true);
            com.exemplo.paivapack.performance.Performance.setVideo(false, false);
        });
        check(is(mc -> mc.options.renderDistance().get() == chunks && mc.options.bobView().get() == bob), "desligar não devolveu as opções de vídeo");
        ctx.runOnClient(mc -> options(1));
        ctx.runOnClient(mc -> {
            cfg().dropAlert = true;
            cfg().dropReel = cfg().dropShow = false;
            Market.set(Prices.parse(resource("precos_bazar.json"), "{\"WARDEN_HEART\": 54000000, \"FOUL_FLESH\": 20000}"));
        });
        tell("INSANE DROP! (Warden Heart) (+300% ✯ Magic Find)");
        alert("Warden Heart [+54m]");
        settle(500);
        ctx.takeScreenshot("drop");
        tell("RARE DROP! (2x Foul Flesh) (+120% ✯ Magic Find)");
        alert("Warden Heart [+54m]");
        server("fill -3 -60 -1 3 -56 -1 stone");
        ctx.runOnClient(mc -> {
            options(1);
            cfg().freeCamera = false;
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        });
        ctx.waitTicks(20);
        double glued = back();
        ctx.takeScreenshot("f5-normal");
        ctx.runOnClient(mc -> cfg().freeCamera = true);
        ctx.waitTicks(5);
        double free = back();
        ctx.takeScreenshot("f5-livre");
        check(glued < 2 && (Edition.FULL ? free > 3.5 : free < 2), "F5 na parede: " + glued + " e " + free);
        check(!Edition.FULL || drawn() >= 160, "com a câmera na parede, sumiu gente: " + drawn());
        ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        check(is(mc -> net.minecraft.client.CameraType.THIRD_PERSON_BACK.cycle() == net.minecraft.client.CameraType.FIRST_PERSON), "o F5 ainda passa pela câmera da frente");
        check(is(mc -> !cfg().noFrontCamera || net.minecraft.client.CameraType.FIRST_PERSON.cycle() == net.minecraft.client.CameraType.THIRD_PERSON_BACK), "o F5 deixou de ir para as costas");

        server("kill @e[type=zombie]");
        server("summon zombie 0.5 -60 5.5 {NoAI:1b,Silent:1b,Fire:2000s,HasVisualFire:1b,CustomName:\"Queimado\",CustomNameVisible:1b}");
        server("summon zombie 0.5 -60 34.5 {NoAI:1b,Silent:1b,HasVisualFire:1b,CustomName:\"Longe\",CustomNameVisible:1b}");
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> {
            cfg().noMobFire = false;
            cfg().hideNames = false;
        });
        check(seen("Queimado").equals("fogo nome") && seen("Longe").equals("fogo nome"), "o mundo de teste devia ter fogo e nomes: " + seen("Queimado") + "/" + seen("Longe"));
        ctx.runOnClient(mc -> {
            cfg().noMobFire = true;
            cfg().hideNames = true;
        });
        check(seen("Queimado").equals("nome"), "fogo no mob: " + seen("Queimado"));
        check(seen("Longe").isEmpty(), "nome longe: " + seen("Longe"));

        server("time set midnight");
        ctx.runOnClient(mc -> cfg().fullBright = false);
        ctx.waitTicks(10);
        double dark = light("noite-escura");
        ctx.runOnClient(mc -> cfg().fullBright = true);
        ctx.waitTicks(10);
        double bright = light("noite-clara");
        check(bright > dark * 1.8, "tudo claro: de " + dark + " para " + bright);

        command("/escuro 60");
        ctx.waitTicks(3);
        double dim = light("modo-escuro");
        check(dim < bright * 0.75, "modo escuro: de " + bright + " para " + dim);
        command("/escuro");
        ctx.waitTicks(3);
        check(is(mc -> !cfg().darkMode && cfg().darkness == 60), "/escuro sozinho devia desligar");
        server("tp @a 0.5 -60 0.5 0 60");
        server("setblock 0 -60 2 oak_stairs");
        server("time set noon");
        ctx.waitTicks(10);
        seen("bloco-na-mira", 0xC9B8FF, 60);
        server("setblock 0 -60 2 air");
        server("tp @a 0.5 -60 0.5 0 5");

        command("/ceu meia-noite");
        ctx.waitTicks(3);
        check(is(mc -> cfg().skyClock && cfg().skyTime == 18000 && mc.level.getOverworldClockTime() == 18000), "a hora do céu não mudou");
        command("/ceu normal");
        ctx.waitTicks(3);
        check(is(mc -> !cfg().skyClock), "o céu não voltou");

        server("effect give @a nausea 60 0 true");
        server("effect give @a blindness 60 0 true");
        ctx.waitTicks(165);
        ctx.runOnClient(mc -> cfg().noNausea = cfg().noBlindness = false);
        ctx.waitTicks(3);
        check(is(mc -> mc.player.getEffectBlendFactor(net.minecraft.world.effect.MobEffects.NAUSEA, 1) > 0.5), "o teste devia ter náusea");
        double blind = light("cego");
        ctx.runOnClient(mc -> cfg().noNausea = cfg().noBlindness = true);
        ctx.waitTicks(3);
        check(is(mc -> mc.player.getEffectBlendFactor(net.minecraft.world.effect.MobEffects.NAUSEA, 1) == 0 && mc.player.portalEffectIntensity == 0), "a tela ainda gira");
        double sees = light("sem-cegueira");
        check(sees > blind * 1.5, "sem cegueira: de " + blind + " para " + sees);
        server("effect clear @a");

        ctx.runOnClient(mc -> cfg().noHypixelTextures = true);
        check(is(mc -> modelOf("hypixel_skyblock:item/power_stones/mandraa").equals(modelOf("hypixel_skyblock:item/power_stones/mandraa"))), "sem código, o desenho fica como veio");
        ctx.runOnClient(mc -> cfg().noHypixelTextures = false);
        check(is(mc -> !modelOf("hypixel_skyblock:item/power_stones/mandraa").equals(modelOf((String) null))), "a textura do Hypixel devia aparecer");

        tab("Area: Catacombs");
        board("The Catacombs (F7)");
        server("tp @a 0.5 -60 0.5 0 5");
        server("fill -3 -60 3 3 -56 3 stone");
        server("summon armor_stand 0.5 -60 5.5 {Invisible:1b,NoGravity:1b,CustomName:\"Wither Key\",CustomNameVisible:1b,equipment:{head:{id:\"minecraft:diamond_block\",count:1}}}");
        ctx.waitTicks(25);
        check(!is(mc -> com.exemplo.paivapack.hud.Alerts.last().contains("Chave")), "a chave foi marcada atrás da parede");
        server("fill -3 -60 3 3 -56 3 air");
        ctx.waitTicks(25);
        alert("Chave do Wither!");
        ctx.takeScreenshot("chave");
        tab("Area: Hub");
        board("Hub");

        ctx.runOnClient(mc -> cfg().partyAuto = false);
        tell("You have joined [MVP+] Ana's party!");
        tell("Party > [MVP+] Ana: !warp");
        check(!lastChat().contains("[Levar"), "quem não é líder não leva: " + lastChat());
        tell("The party was transferred to " + ctx.computeOnClient(mc -> mc.getUser().getName()) + " by [MVP+] Ana");
        tell("Party > [MVP+] Ana: !warp");
        check(lastChat().equals("Ana: !warp [Levar o grupo]"), "pedido de warp: " + lastChat());
        tell("Party > Ana: !coords");
        check(lastChat().equals("Ana: !coords [Responder]"), "pedido de coordenadas: " + lastChat());
        tell("Party > Ana: !m7");
        check(lastChat().equals("Ana: !m7 [Entrar na M7]"), "pedido de dungeon: " + lastChat());
        ctx.takeScreenshot("pedidos-do-grupo");

        // Sozinho: o líder cumpre na hora, sem clique
        ctx.runOnClient(mc -> cfg().partyAuto = true);
        sent.clear();
        ctx.waitTicks(70); // o mesmo pedido não vale duas vezes seguidas
        tell("Party > [MVP+] Ana: !warp");
        ctx.waitTicks(3);
        check(sent.equals(List.of("p warp")), "o warp sozinho: " + sent);
        tell("Party > Ana: !coords");
        check(lastChat().contains("[Responder]"), "um de cada vez: " + lastChat());
        ctx.waitTicks(25);
        tell("Party Finder > Zeca joined the dungeon group! (Mage Level 32)");
        tell("Party > Zeca: !kick Bia");
        check(lastChat().contains("[Expulsar Bia]") && sent.size() == 1, "um desconhecido não expulsa ninguém sem o clique: " + lastChat() + sent);
        tell("Party > Ana: !pt");
        ctx.waitTicks(3);
        check(sent.equals(List.of("p warp", "p transfer Ana")), "passar a liderança: " + sent);
        ctx.waitTicks(25);
        tell("Party > [MVP+] " + ctx.computeOnClient(mc -> mc.getUser().getName()) + ": !f1");
        ctx.waitTicks(3);
        check(sent.getLast().equals("joininstance CATACOMBS_FLOOR_ONE"), "o líder pedindo para si: " + sent);
        sent.removeLast();
        tell("The party was transferred to Ana by " + ctx.computeOnClient(mc -> mc.getUser().getName()));
        ctx.waitTicks(70);
        tell("Party > Bia: !warp");
        ctx.waitTicks(3);
        check(sent.size() == 2, "quem não é líder não leva ninguém: " + sent);
        tell("Party > Ana: !dt");
        alert("Ana quer uma pausa");
        // Refazer o grupo: pergunta quem está nele, desfaz e chama um por um
        sent.clear();
        command("/rp");
        ctx.waitTicks(3);
        sent.remove("rp"); // o que se digita também passa por aqui
        check(sent.equals(List.of("p list")), "o /rp começa pela lista: " + sent);
        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        tell("Party Leader: " + me + " ●");
        tell("Party Members: [VIP] Bia ● Caio ●");
        ctx.waitTicks(60);
        check(sent.equals(List.of("p list", "p disband", "p invite Bia", "p invite Caio")), "refazer o grupo: " + sent);
        sent.clear();
        tell("[MVP+] Ana has disbanded the party!");
        tell("-----\n[MVP+] Zeca has invited you to join their party!\nYou have 60 seconds to accept. Click here to join!\n-----");
        ctx.waitTicks(3);
        check(sent.isEmpty(), "aceitou o convite de outra pessoa: " + sent);
        tell("-----\n[MVP+] Ana has invited you to join their party!\nYou have 60 seconds to accept. Click here to join!\n-----");
        ctx.waitTicks(3);
        check(sent.equals(List.of("p accept Ana")), "voltar ao grupo refeito: " + sent);
        // Grupo de desconhecidos: desfazer e chamar de novo não pode virar confiança
        sent.clear();
        tell("You have joined [MVP+] Duda's party!");
        tell("Party Finder > " + me + " joined the dungeon group! (Mage Level 32)");
        tell("[MVP+] Duda has disbanded the party!");
        tell("-----\n[MVP+] Duda has invited you to join their party!\nYou have 60 seconds to accept. Click here to join!\n-----");
        ctx.waitTicks(3);
        check(sent.isEmpty(), "aceitou sozinho o convite de um desconhecido: " + sent);
        ok("cortes de desempenho");
    }

    private void protect() {
        board("Hub");
        tab("Area: Hub");
        server("clear @a");
        world.getServer().runOnServer(s -> {
            var bag = s.getPlayerList().getPlayers().getFirst().getInventory();
            bag.setItem(0, tagged(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), t -> t.putString("uuid", "meu-hyperion")));
            bag.setItem(1, tagged(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), t -> t.putString("uuid", "outro-hyperion")));
            bag.setItem(2, new ItemStack(Items.DIRT));
        });
        ctx.runOnClient(mc -> {
            options(1);
            cfg().protectedItems.clear();
            mc.player.getInventory().setSelectedSlot(2);
        });
        ctx.waitTicks(25);
        command("/protectitem");
        check(lastChat().startsWith("Segure um item"), "terra não tem o que proteger: " + lastChat());
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
        ctx.waitTicks(3);
        command("/protectitem");
        check(lastChat().startsWith("Hyperion está protegido"), "proteger: " + lastChat());
        ctx.getInput().pressKey(o -> o.keyDrop);
        ctx.waitTicks(5);
        alert("Protegido: Hyperion");
        check(held(0) && is(mc -> !mc.player.getMainHandItem().isEmpty()), "a tecla jogou fora o item protegido");
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
        ctx.waitTicks(3);
        ctx.getInput().pressKey(o -> o.keyDrop);
        ctx.waitTicks(5);
        check(!held(1), "outro item igual, sem proteção, devia cair");
        server("kill @e[type=item]");
        chest("Weaponsmith", Map.of(49, named(Items.HOPPER, "Sell Item")));
        hover(81);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        check(held(0) && is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "o clique na loja pegou o item protegido");
        shots("protegido");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        hover(81);
        press(GLFW.GLFW_KEY_L);
        check(is(mc -> cfg().protectedItems.isEmpty()) && is(mc -> Alerts.last().equals("Hyperion solto")), "o L não soltou o item: " + ctx.computeOnClient(mc -> Alerts.last()));
        press(GLFW.GLFW_KEY_L);
        check(is(mc -> cfg().protectedItems.size() == 1 && cfg().protectedItems.contains("meu-hyperion")), "o L não protegeu o item embaixo do mouse");
        ctx.waitTicks(10);
        ctx.takeScreenshot("protegido-com-l");
        hover(49);
        press(GLFW.GLFW_KEY_L);
        check(is(mc -> cfg().protectedItems.size() == 1), "o L protegeu um botão do menu");
        esc();
        chest("Large Chest", Map.of(0, named(Items.HOPPER, "Coisa")));
        hover(81);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        check(is(mc -> !mc.player.containerMenu.getCarried().isEmpty()), "em um baú comum o clique tem que funcionar");
        double[] outside = ctx.computeOnClient(mc -> new double[] {(field(mc, "leftPos") - 60) * (double) mc.getWindow().getGuiScale(), mc.getWindow().getHeight() / 2.0});
        ctx.getInput().setCursorPos(outside[0], outside[1]);
        ctx.waitTicks(3);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        check(is(mc -> !mc.player.containerMenu.getCarried().isEmpty()), "clicar fora jogou o item protegido");
        hover(81);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        esc();
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
        ctx.waitTicks(3);
        command("/proteger");
        check(lastChat().startsWith("Hyperion não está"), "soltar: " + lastChat());
        ctx.getInput().pressKey(o -> o.keyDrop);
        ctx.waitTicks(5);
        check(!held(0), "sem proteção o item devia cair");
        ok("itens protegidos");
    }

    /** Pelo servidor: o jogador ainda tem o item neste espaço. */
    private boolean held(int slot) {
        return world.getServer().computeOnServer(s -> !s.getPlayerList().getPlayers().getFirst().getInventory().getItem(slot).isEmpty());
    }

    private void gyro() {
        server("clear @a");
        server("kill @e[type=item]");
        server("time set noon");
        server("tp @a 0.5 -52 0.5 0 40");
        server("setblock 0 -53 0 glass");
        ctx.runOnClient(mc -> options(1));
        world.getServer().runOnServer(s -> {
            ItemStack wand = real(Items.BLAZE_ROD, "Gyrokinetic Wand", "GYROKINETIC_WAND", 1);
            wand.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Ability: Gravity Storm  LEFT CLICK"), Component.literal("Cooldown: 30s"),
                    Component.literal("Ability: Cells Alignment  RIGHT CLICK"), Component.literal("Cooldown: 10s"))));
            s.getPlayerList().getPlayers().getFirst().getInventory().setItem(0, wand);
        });
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
        ctx.waitTicks(20);
        seen("gyro-pronta", 0x9BE8BF, 300);
        bar("100/100❤     -1200 Mana (Gravity Storm)     50/100✎ Mana");
        ctx.waitTicks(12);
        check(rows("mascaras").contains("Gravity Storm"), "painel da Gyro: " + rows("mascaras"));
        seen("gyro-esperando", 0xFF8A8A, 300);
        server("setblock 0 -53 0 air");
        ok("Gyrokinetic Wand");
    }

    private void lives() {
        world.getServer().runOnServer(s -> {
            ItemStack mask = real(Items.PLAYER_HEAD, "Bonzo's Mask", "STARRED_BONZO_MASK", 1);
            mask.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Ability: Clownin' Around"), Component.literal("Cooldown: 162s"))));
            ItemStack spirit = real(Items.PLAYER_HEAD, "Spirit Mask", "SPIRIT_MASK", 1);
            spirit.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Ability: Second Wind"), Component.literal("Cooldown: 5s"))));
            var bag = s.getPlayerList().getPlayers().getFirst().getInventory();
            bag.setItem(1, mask);
            bag.setItem(2, spirit);
        });
        ctx.waitTicks(10);
        tell("Your ⚚ Bonzo's Mask saved your life!");
        tell("Second Wind Activated! Your Spirit Mask saved your life!");
        tell("Your Phoenix Pet saved you from certain death!");
        ctx.waitTicks(8);
        check(rows("mascaras").contains("imune"), "a máscara devia mostrar que está imune: " + rows("mascaras"));
        ctx.waitTicks(80);
        check(rows("mascaras").contains("2:3"), "a Bonzo devia usar o tempo da descrição: " + rows("mascaras"));
        check(rows("mascaras").contains("0:5"), "o Phoenix leva um minuto: " + rows("mascaras"));
        ctx.waitTicks(30);
        alert("Spirit Mask voltou");
        shots("mascaras");
        ok("máscaras e Phoenix");
    }

    private void blood() {
        server("clear @a");
        server("kill @e[type=!player]");
        server("tp @a 0.5 -60 0.5 0 10");
        tab("Dungeon: Catacombs");
        board("The Catacombs (F7)", "Cleared: 50% (150)");
        ctx.waitTicks(25);
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        tell("The BLOOD DOOR has been opened!");
        ctx.waitTicks(10);
        check(rows("sangue").equals("[]"), "a conta começa na fala dele, e não na porta: " + rows("sangue"));
        tell("[BOSS] The Watcher: Oh.. hello?");
        String head = "equipment:{head:{id:\"minecraft:player_head\",count:1}}";
        server("summon zombie 0.5 -60 12.5 {NoAI:1b,Silent:1b,Tags:[\"watcher\"]," + head + "}");
        server("summon armor_stand 1.5 -60 12.5 {NoGravity:1b,Invisible:1b,Tags:[\"sangue\"]," + head + "}");
        // Um mob que já nasceu também usa cabeça, e o que está perto dele não é do Watcher
        server("summon zombie -9.5 -60 12.5 {NoAI:1b,Silent:1b," + head + "}");
        server("summon armor_stand -9.5 -60 13.5 {NoGravity:1b,Invisible:1b,Tags:[\"outra\"]," + head + "}");
        ctx.waitTicks(10);
        check(rows("sangue").contains("cerca de"), "a espera da sala do sangue: " + rows("sangue"));
        server("tp @e[tag=sangue] 1.7 -60 12.5"); // ele ajeita a cabeça na mão, e espera
        ctx.waitTicks(20);
        check(spots().isEmpty(), "a cabeça ainda está na mão dele: " + spots().size());
        throwHead(0.2, -0.1, 12);
        List<double[]> spots = spots();
        check(spots.size() == 1, "o lugar em que o mob nasce: " + spots.size());
        double[] to = spots.getFirst();
        check(Math.hypot(to[0] - (1.7 + 16.1 * 0.8944), to[2] - (12.5 - 16.1 * 0.4472)) < 0.4, "nasce em " + to[0] + ", " + to[2]);
        check(Math.abs(to[3] - (78 - 12)) <= 4, "faltam " + to[3] + " ticks");
        server("tp @a 6.5 -60 -6.5 -30 5");
        throwHead(0.2, -0.1, 16); // a foto é em pleno voo
        int drawn = pixels("sangue-lugar", 0xFFC08A);
        check(drawn > 60, "o lugar não apareceu na tela: " + drawn);
        shots("sangue");

        // A segunda leva: mais rápida, e a fala dela diz a hora de matar a primeira
        server("kill @e[tag=sangue]");
        ctx.waitTicks(3);
        tell("[BOSS] The Watcher: Let's see how you can handle this.");
        ctx.waitTicks(10);
        check(rows("sangue").contains("Matar em") && !rows("sangue").contains("cerca de"), "a hora certa: " + rows("sangue"));
        server("tp @a 0.5 -60 0.5 0 10");
        server("summon armor_stand 0.5 -60 12.5 {NoGravity:1b,Invisible:1b,Tags:[\"sangue\"]," + head + "}");
        ctx.waitTicks(6);
        throwHead(0, -0.31, 10);
        spots = spots();
        check(spots.size() == 1 && Math.abs(spots.getFirst()[2] - 0.6) < 0.4 && Math.abs(spots.getFirst()[3] - 28) <= 4, "a segunda leva: " + (spots.isEmpty() ? "nada" : java.util.Arrays.toString(spots.getFirst())));
        server("tp @a 0.5 -60 -5.5 0 0");
        throwHead(0, -0.31, 27);
        for (int i = 0; i < 40 && spots().stream().anyMatch(x -> x[3] > -2); i++) ctx.waitTick();
        drawn = pixels("sangue-bata", 0x9BE8BF);
        check(drawn > 60, "a hora de bater não apareceu na tela: " + drawn);
        ctx.waitTicks(20);
        check(spots().isEmpty(), "o mob já nasceu e a marca ficou");
        throwHead(0.3, 0, 4);
        check(spots().isEmpty(), "a mesma cabeça valeu duas vezes");
        for (int i = 0; i < 400 && beat().isEmpty(); i++) ctx.waitTick();
        check(beat().startsWith("Mate os mobs em"), "a contagem para matar: " + beat() + rows("sangue"));
        for (int i = 0; i < 80 && !beat().isEmpty(); i++) ctx.waitTick();
        ctx.waitTicks(3);
        alert("Mate os mobs!");
        tell("[BOSS] The Watcher: You have proven yourself. You may pass.");
        ctx.waitTicks(5);
        check(rows("sangue").equals("[]"), "o Watcher já foi: " + rows("sangue"));

        server("summon item 2.5 -59 6.5 {NoGravity:1b,Item:{id:\"minecraft:bone_meal\",count:1},PickupDelay:32767}");
        ctx.waitTicks(10);
        check(is(mc -> hidden(mc, e -> e instanceof net.minecraft.world.entity.item.ItemEntity)), "a farinha do arqueiro devia sumir");
        server("kill @e[type=zombie]");
        ctx.waitTicks(4);
        check(is(mc -> hidden(mc, e -> e instanceof net.minecraft.world.entity.LivingEntity l && l.deathTime > 0)), "o mob morto devia sumir na hora");

        bar("100/100❤     -500 Mana (Fire Freeze)     50/100✎ Mana");
        ctx.waitTicks(10);
        check(rows("gelo").contains("Congela em"), "Fire Freeze: " + rows("gelo"));
        for (int i = 0; i < 14; i++) {
            bar("100/100❤     50/100✎ Mana");
            ctx.waitTicks(8);
        }
        alert("Congelou!");
        check(rows("gelo").contains("Congelado por"), "Fire Freeze: " + rows("gelo"));
        server("kill @e[type=!player]");
        tab("Area: Hub");
        board("Hub");
        ctx.waitTicks(30);
        ok("sala do sangue, Fire Freeze e enfeites");
    }

    private static boolean hidden(net.minecraft.client.Minecraft mc, java.util.function.Predicate<net.minecraft.world.entity.Entity> which) {
        for (var e : mc.level.entitiesForRendering()) if (which.test(e)) return com.exemplo.paivapack.world.Clutter.hides(e);
        return false;
    }

    /** Anda com a cabeça do Watcher um pouco por tick, como ele joga. */
    private void throwHead(double x, double z, int times) {
        for (int i = 0; i < times; i++) {
            server("execute as @e[tag=sangue] at @s run tp @s ~" + x + " ~ ~" + z);
            ctx.waitTicks(1);
        }
    }

    /** Onde nascem os mobs da sala do sangue, e em quantos ticks. */
    private List<double[]> spots() {
        return ctx.computeOnClient(mc -> {
            try {
                var all = Class.forName("com.exemplo.paivapack.world.BloodCamp").getDeclaredMethod("spots");
                all.setAccessible(true);
                @SuppressWarnings("unchecked") List<double[]> now = (List<double[]>) all.invoke(null);
                return now;
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
    }

    // ---- 1.19

    /** O nome fica no suporte criado logo depois do mob, como no Hypixel. */
    private void dying() {
        board("The Catacombs (F7)", "Cleared: 10% (30)");
        server("gamemode creative @a");
        server("time set noon");
        server("tp @a 0.5 -60 0.5 0 0");
        server("kill @e[type=!player]");
        ctx.waitTicks(30);
        server("summon zombie 0.5 -60 4.5 {NoAI:1b,Silent:1b,Tags:[morre]}");
        server("summon armor_stand 0.5 -58 4.5 {CustomName:'Zumbi 1.200❤',CustomNameVisible:1b,NoGravity:1b,Invisible:1b,Marker:1b}");
        server("summon zombie 2.5 -60 4.5 {NoAI:1b,Silent:1b}");
        server("summon armor_stand 2.5 -58 4.5 {CustomName:'Vivo 1.200❤',CustomNameVisible:1b,NoGravity:1b,Invisible:1b,Marker:1b}");
        server("summon armor_stand -2.5 -58 4.5 {CustomName:'Esqueleto 0/900❤',CustomNameVisible:1b,NoGravity:1b,Invisible:1b,Marker:1b}");
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> {
            cfg().hideDying = true;
            for (int i = 0; i < 2; i++) { // o NPC do Hypixel tem um id da versão 2; o de gente, da 4
                var id = new UUID(i == 0 ? 0x2000 : 0x4000, 0x8000000000000000L + i);
                var body = new net.minecraft.client.player.RemotePlayer(mc.level, new GameProfile(id, i == 0 ? "Mob" : "Gente"));
                body.setId(990_000 + i * 10);
                body.setPos(-4.5 - i, -60, 4.5);
                mc.level.addEntity(body);
            }
        });
        ctx.waitTicks(6);
        String all = hidden();
        check(all.equals("Esqueleto 0/900❤ "), "com todos vivos, só o nome com 0 de vida some: " + all);
        server("damage @e[tag=morre,limit=1] 1000");
        ctx.runOnClient(mc -> { for (int i = 0; i < 2; i++) ((net.minecraft.world.entity.LivingEntity) mc.level.getEntity(990_000 + i * 10)).setHealth(0); });
        ctx.waitTicks(2);
        all = hidden();
        check(all.equals("Esqueleto 0/900❤ Mob Zumbi Zumbi 1.200❤ "), "sumiram os errados: " + all);
        ctx.runOnClient(mc -> cfg().hideDying = false);
        check(hidden().isEmpty(), "desligado, ainda some: " + hidden());
        ctx.runOnClient(mc -> {
            cfg().hideDying = true;
            for (int i = 0; i < 2; i++) mc.level.removeEntity(990_000 + i * 10, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        });
        server("kill @e[type=!player]");
        ok("mobs morrendo");
    }

    private String hidden() {
        return ctx.computeOnClient(mc -> {
            var names = new java.util.TreeSet<String>();
            var eye = mc.gameRenderer.mainCamera().position();
            for (var e : mc.level.entitiesForRendering()) {
                if (e != mc.player && com.exemplo.paivapack.performance.Performance.hides(e, eye.x, eye.y, eye.z)) names.add(e instanceof net.minecraft.world.entity.monster.zombie.Zombie ? "Zumbi" : e.getName().getString());
            }
            return names.isEmpty() ? "" : String.join(" ", names) + " ";
        });
    }

    /** Shift e clique apertados, passando por cima: vai tudo para o inventário, e em menu nada anda. */
    private void sweep() {
        board("Hub");
        server("clear @a");
        ctx.waitTicks(25);
        Map<Integer, ItemStack> six = new java.util.HashMap<>();
        for (int i = 0; i < 6; i++) six.put(i, real(Items.COBBLESTONE, "Item " + i, "ITEM_" + i, 5));
        six.put(8, named(Items.ARROW, "Next Page"));
        chest("Large Chest", six);
        drag(0, 8);
        check(ctx.computeOnClient(mc -> bag(mc)) == 30, "arrastar com shift levou " + ctx.computeOnClient(mc -> bag(mc)));
        check(is(mc -> mc.player.containerMenu.getSlot(8).hasItem()), "um botão de menu não pode ir junto");
        ctx.runOnClient(mc -> mc.player.closeContainer());
        server("clear @a");
        ctx.runOnClient(mc -> cfg().shiftSweep = false);
        chest("Large Chest", six);
        drag(0, 5);
        check(ctx.computeOnClient(mc -> bag(mc)) == 5, "desligado, só o primeiro vai: " + ctx.computeOnClient(mc -> bag(mc)));
        ctx.runOnClient(mc -> cfg().shiftSweep = true);
        ctx.runOnClient(mc -> mc.player.closeContainer());
        server("clear @a");
        chest("Co-op Auction House", six);
        drag(0, 5);
        check(ctx.computeOnClient(mc -> bag(mc)) == 5, "em um menu, só o clique de verdade: " + ctx.computeOnClient(mc -> bag(mc)));
        ctx.runOnClient(mc -> mc.player.closeContainer());
        server("clear @a");
        ctx.waitTicks(5);
        ok("shift arrastando");
    }

    private static int bag(net.minecraft.client.Minecraft mc) {
        int n = 0;
        for (int i = 0; i < 36; i++) n += mc.player.getInventory().getItem(i).getCount();
        return n;
    }

    /** Aperta no primeiro espaço e solta no último, em um movimento só. */
    private void drag(int from, int to) {
        double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        double[] a = slotAt(from);
        double[] b = slotAt(to);
        ctx.getInput().setCursorPos(a[0] * gui, a[1] * gui);
        ctx.waitTick();
        ctx.getInput().holdShift();
        button(1);
        ctx.waitTicks(2);
        ctx.getInput().setCursorPos(b[0] * gui, b[1] * gui);
        ctx.waitTicks(3);
        button(0);
        ctx.getInput().releaseShift();
        ctx.waitTicks(12);
    }

    /** O clique da biblioteca de teste nunca diz que o Shift está apertado; no jogo de verdade, o sistema diz. */
    private void button(int action) {
        ctx.runOnClient(mc -> {
            try {
                var on = net.minecraft.client.MouseHandler.class.getDeclaredMethod("onButton", long.class, net.minecraft.client.input.MouseButtonInfo.class, int.class);
                on.setAccessible(true);
                on.invoke(mc.mouseHandler, mc.getWindow().handle(), new net.minecraft.client.input.MouseButtonInfo(0, GLFW.GLFW_MOD_SHIFT), action);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
    }

    private double[] slotAt(int slot) {
        return ctx.computeOnClient(mc -> {
            var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen();
            var place = (com.exemplo.paivapack.mixin.ContainerScreenAccessor) screen;
            var s = screen.getMenu().getSlot(slot);
            return new double[] {place.paivapack$left() + s.x + 8, place.paivapack$top() + s.y + 8};
        });
    }

    private void quickChest() {
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{}}", "{}"))); // com preços, os baús de recompensa entram na lista da corrida
        board("The Catacombs (F7)", "Cleared: 10% (30)");
        tab("Dungeon: Catacombs");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> cfg().closeSecretChest = true);
        var loot = Map.of(13, named(Items.DIAMOND, "Spirit Leap"));
        chest("Chest", loot);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_W);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() == null && mc.player.containerMenu == mc.player.inventoryMenu), "andar não fechou o baú");
        chest("Large Chest", loot);
        ctx.getInput().setCursorPos(960, 540);
        ctx.waitTick();
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() == null), "clicar não fechou o baú");
        chest("Wood Chest", loot);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_W);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen), "o baú de recompensa não pode fechar sozinho");
        esc();
        ctx.runOnClient(mc -> cfg().closeSecretChest = false);
        chest("Chest", loot);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_W);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen), "desligado, a tecla fechou o baú");
        esc();
        ctx.runOnClient(mc -> cfg().closeSecretChest = true);
        tab("Area: Hub");
        board("Hub");
        ctx.waitTicks(25);
        chest("Chest", loot);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_W);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen), "fora da dungeon o baú fica aberto");
        esc();
        ok("baú de secret");
    }

    /** Os dois itens das fotos que o jogador mandou: o painel ao lado diz cada parte e o total, e sai quando o mouse sai. */
    private void estimate() {
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> {
            cfg().itemEstimate = true;
            Market.set(Prices.parse("{\"products\":{}}", "{\"AURORA_BOOTS\":299000,\"NECROMANCER_BROOCH\":6000,\"RECOMBOBULATOR_3000\":10100000,\"KUUDRA_TEETH\":5200,\"ESSENCE_CRIMSON\":1108,\"HEAVY_PEARL\":347000,"
                    + "\"HOT_POTATO_BOOK\":40800,\"FUMING_POTATO_BOOK\":1320000,\"ENCHANTMENT_ULTIMATE_WISDOM_5\":2200000,\"ENCHANTMENT_SUGAR_RUSH_3\":1300000,\"ENCHANTMENT_REJUVENATE_5\":414000,"
                    + "\"HYPERION\":496000000,\"SAPPHIRE_POWER_SCROLL\":1400000,\"BOOK_OF_STATS\":5500000,\"ESSENCE_WITHER\":1820,\"IMPLOSION_SCROLL\":175000000,\"WITHER_SHIELD_SCROLL\":170000000,"
                    + "\"SHADOW_WARP_SCROLL\":170000000,\"ENDSTONE_IDOL\":23000000,\"SEVERED_HAND\":9800000,\"ENCHANTMENT_CHAMPION_1\":4300000,\"FATEFUL_STINGER\":3100000,\"ENCHANTMENT_VAMPIRISM_6\":1200000,"
                    + "\"ENCHANTMENT_SHARPNESS_6\":1000000,\"ENCHANTMENT_GIANT_KILLER_6\":650000,\"ENCHANTMENT_SMITE_6\":400000,\"ENCHANTMENT_ENDER_SLAYER_6\":300000,\"ENCHANTMENT_VENOMOUS_6\":200000,"
                    + "\"ENCHANTMENT_LOOTING_4\":90000,\"ENCHANTMENT_CUBISM_5\":80000,\"ENCHANTMENT_EXECUTE_5\":70000,\"ENCHANTMENT_LETHALITY_6\":60000,\"ENCHANTMENT_SCAVENGER_5\":50000,\"ENCHANTMENT_EXPERIENCE_4\":40000,\"NECRON_HELMET\":15000000,\"DYE_FLAME\":90000000,\"RUNE-MUSIC-3\":4000000}"));
        });
        ctx.runOnClient(mc -> {
            cfg().clockPanel = true; // um painel do lado esquerdo, onde o valor aparece
            com.exemplo.paivapack.Notes.book().set("greenhouse", System.currentTimeMillis() + 42 * 60_000);
        });
        ctx.waitTicks(20);
        ItemStack boots = lore(tagged(real(Items.LEATHER_BOOTS, "Necrotic Burning Aurora Boots", "BURNING_AURORA_BOOTS", 1), n -> {
            n.putString("modifier", "necrotic");
            n.putInt("rarity_upgrades", 1);
            n.putInt("upgrade_level", 6);
            n.putInt("hot_potato_count", 10);
            n.put("enchantments", levels("ultimate_wisdom", 5, "sugar_rush", 3, "rejuvenate", 5));
        }), "Intelligence: +200", "", "MYTHIC BOOTS");
        ItemStack hyperion = lore(tagged(real(Items.IRON_SWORD, "Heroic Hyperion", "HYPERION", 1), n -> {
            n.putInt("rarity_upgrades", 1);
            n.putInt("upgrade_level", 5);
            n.putInt("hot_potato_count", 15);
            n.putInt("stats_book", 4321);
            n.putString("power_ability_scroll", "SAPPHIRE_POWER_SCROLL");
            var scrolls = new net.minecraft.nbt.ListTag();
            for (String s : List.of("IMPLOSION_SCROLL", "WITHER_SHIELD_SCROLL", "SHADOW_WARP_SCROLL")) scrolls.add(net.minecraft.nbt.StringTag.valueOf(s));
            n.put("ability_scroll", scrolls);
            n.put("enchantments", levels("smite", 7, "ender_slayer", 7, "champion", 10, "venomous", 7, "vampirism", 6, "sharpness", 6, "giant_killer", 6, "looting", 4, "cubism", 5, "execute", 5,
                    "lethality", 6, "scavenger", 5, "experience", 4));
        }), "Damage: +260", "", "MYTHIC DUNGEON SWORD");
        chest("Large Chest", Map.of(10, boots, 11, hyperion, 12, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 64), 13, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), 14, tagged(real(Items.IRON_HELMET, "Necron's Helmet", "NECRON_HELMET", 1), n -> {
            n.putString("dye_item", "DYE_FLAME");
            n.put("runes", levels("MUSIC", 3));
        })));
        hover(10);
        String first = estimated();
        for (String l : List.of("Aurora Boots | 299k", "Reforge  Necrotic | 106k", "Prestígio  Burning | 8.2M", "  30x Kuudra Teeth | 156k", "  950x Crimson Essence | 1.1M", "Estrelas  26/55 | ", "  11,005x Crimson Essence | 12.2M",
                "  21x Heavy Pearl | 7.3M", "Hot Potato Book  10/10 | 408k", "Encantamentos | 3.9M", "  Wisdom V | 2.2M")) check(first.contains(l), "faltou " + l + ": " + first);
        check(first.startsWith("46."), "o total da foto era 46.9M: " + first);
        check(is(mc -> com.exemplo.paivapack.hud.Hud.waiting() > 0), "um painel da tela ficou embaixo do valor estimado");
        hovered("valor-estimado-bota", 10);
        hover(11);
        String second = estimated();
        for (String l : List.of("Hyperion | 496M", "Sapphire Power Scroll | 1.4M", "Estrelas  5/5 | 6.1M", "Fuming Potato Book  5/5 | 6.6M", "Pergaminhos | 515M", "  Severed Hand | 9.8M", "Encantamentos | ")) check(second.contains(l), "faltou " + l + ": " + second);
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        hover(11);
        second = estimated();
        check(second.contains("Experience IV") && !second.contains("mais "), "na tela grande cabem todos os encantamentos: " + second);
        ctx.takeScreenshot("valor-estimado-hyperion-1080");
        check(feet(11).isEmpty() || !feet(11).contains("Com tudo que foi posto"), "a conta apareceu duas vezes: " + feet(11));
        hover(12);
        check(estimated().isEmpty(), "um item comum abriu o painel: " + estimated());
        check(is(mc -> com.exemplo.paivapack.hud.Hud.waiting() == 0), "os painéis da tela não voltaram");
        hover(13);
        check(estimated().isEmpty(), "um item limpo abriu o painel: " + estimated());
        hover(14);
        check(estimated().contains("Flame Dye | 90M") && estimated().contains("Runa: Music Rune III | 4M"), "tinta e runa: " + estimated());
        hover(11);
        ctx.runOnClient(mc -> cfg().itemEstimate = false);
        ctx.waitTicks(3);
        check(estimated().isEmpty(), "desligado, ainda aparecia");
        ctx.runOnClient(mc -> cfg().itemEstimate = true);
        esc();
        check(estimated().isEmpty(), "com o baú fechado, ainda aparecia");
        // No inventário, a coluna de equipamento fica no meio: o painel vem depois dela
        ctx.runOnClient(mc -> mc.player.getInventory().setItem(9, hyperion.copy()));
        ctx.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        ctx.waitTicks(5);
        point(9);
        check(estimated().contains("Pergaminhos | 515M"), "no inventário: " + estimated());
        ctx.takeScreenshot("valor-estimado-inventario");
        esc();
        server("clear @a");
        ctx.runOnClient(mc -> {
            cfg().clockPanel = false;
            com.exemplo.paivapack.Notes.book().remove("greenhouse");
        });
        ok("valor estimado do item");
    }

    private String estimated() { return ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.EstimatePanel.shown()); }

    private static CompoundTag levels(Object... pairs) {
        var all = new CompoundTag();
        for (int i = 0; i < pairs.length; i += 2) all.putInt((String) pairs[i], (Integer) pairs[i + 1]);
        return all;
    }

    /** Segurar Shift com o mouse já em cima do item mostra quais são. */
    private void missingShift() {
        board("Hub");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> cfg().missingEnchants = true);
        ItemStack sword = lore(tagged(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), n -> {
            var has = new CompoundTag();
            has.putInt("sharpness", 5);
            n.put("enchantments", has);
        }), "Sharpness V", "", "LEGENDARY SWORD");
        chest("Bau", Map.of(10, sword));
        hover(10);
        String before = feet();
        check(before.contains("Shift: ") && before.contains("encantamentos"), "sem o Shift: " + before);
        ctx.getInput().holdKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        ctx.waitTicks(4);
        String during = feet();
        ctx.takeScreenshot("encantamentos-que-faltam");
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        ctx.waitTicks(4);
        check(during.contains("Critical") && !during.contains("Shift:"), "com o Shift apertado depois: " + during);
        check(feet().contains("Shift:"), "ao soltar, a lista não fechou: " + feet());
        esc();
        String[] long_ = java.util.stream.Stream.concat(java.util.stream.IntStream.range(0, 60).mapToObj(i -> "Linha " + i), java.util.stream.Stream.of("LEGENDARY SWORD")).toArray(String[]::new);
        chest("Bau", Map.of(10, lore(sword.copy(), long_)));
        hover(10);
        ctx.waitTicks(2);
        float top = placed(60, 910).y();
        ctx.getInput().holdKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        ctx.waitTicks(4);
        float list = placed(60, 910).y();
        ctx.takeScreenshot("encantamentos-descricao-comprida");
        ctx.getInput().scroll(3);
        ctx.waitTicks(2);
        float up = placed(60, 910).y();
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        ctx.waitTicks(4);
        check(top == 6 && list < top, "o Shift devia pular para a lista: " + top + " " + list);
        check(up > list, "com o Shift a roda devia subir e descer: " + list + " " + up);
        check(placed(60, 910).y() == 6, "ao soltar o Shift devia voltar ao ponto de antes: " + placed(60, 910));
        esc();
        ok("Shift nos encantamentos que faltam");
    }

    private String feet() { return feet(10); }

    private String feet(int at) {
        return ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.Tooltips.foot(slot(mc, at)).stream().map(r -> r.label() + " " + r.value()).toList().toString());
    }

    private static String sums(Minecraft mc) { return ChestValue.lines(); }

    private static String chestStory() { return com.exemplo.paivapack.inventory.Croesus.story(); }

    private ItemStack savedRun(String name, String floor, String player, int score, String ago, String state) {
        return lore(named(Items.PLAYER_HEAD, name), floor, "", "Players:", player + ": Mage (41)", "", "Score: " + score + " (S+)", "Completed: " + ago + " ago", "", state);
    }

    private ItemStack paidChest(String name, int essence, String cost) { return lore(named(Items.PLAYER_HEAD, name), "Contents", "Wither Essence x" + essence, "", "Cost", cost); }

    /** O plano do Croesus: aprende o que o jogador olha, respeita a bolsa, a reserva e as chaves, e só conta a compra confirmada. */
    private void croesusPlan() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(12);
        tell("Profile ID: 0a1b2c3d-1111-2222-3333-444455556666");
        board("Hub", "Purse: 55,000,000");
        tab("Area: Dungeon Hub");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> {
            cfg().chestFees = false;
            cfg().coinReserve = true;
            cfg().reserve = 5_000_000;
            Market.set(Prices.parse("{\"products\":{\"ESSENCE_WITHER\":{\"quick_status\":{\"sellPrice\":10000,\"buyPrice\":10100}},\"DUNGEON_CHEST_KEY\":{\"quick_status\":{\"sellPrice\":900000,\"buyPrice\":1000000}}}}", "{\"SPIRIT_DECOY\":10}"));
        });
        String fresh = "No chests opened yet!";
        Map<Integer, ItemStack> runs = new HashMap<>(Map.of(10, savedRun("Master Mode The Catacombs", "Floor VI", "Ana", 301, "9 minutes", fresh),
                11, savedRun("The Catacombs", "Floor VII", "Ana", 305, "2 hours", fresh), 12, savedRun("Master Mode The Catacombs", "Floor V", "Bia", 300, "3 hours", fresh)));
        chest("(1/2) Croesus", runs);
        ctx.waitTicks(15);
        String none = ctx.computeOnClient(PaivaPackGameTest::sums);
        check(none.startsWith("3 corridas para abrir") && none.endsWith("Abra uma corrida para montar o plano"), "antes de olhar os baús: " + none);
        check(!is(mc -> none.contains("compensa")), "sem olhar, não dá para dizer que nada compensa");
        look("croesus-sem-olhar");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(12);

        String[] titles = {"Master Mode The Catacombs - Floor VI", "The Catacombs - Floor VII", "Master Mode The Catacombs - Floor V"};
        int[] worth = {5000, 4100, 4000};
        String[] cost = {"30,000,000 Coins", "25,000,000 Coins", "25,000,000 Coins"};
        for (int i = 0; i < 3; i++) {
            chest("(1/2) Croesus", runs);
            ctx.waitTicks(4);
            clickSlot(10 + i);
            chest(titles[i], Map.of(11, paidChest("Bedrock Chest", worth[i], cost[i])));
            ctx.waitTicks(15);
        }
        look("croesus-uma-corrida");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(12);
        check(ctx.computeOnClient(PaivaPackGameTest::sums).contains("No plano geral: Bedrock +15M"), "dentro da corrida: " + ctx.computeOnClient(PaivaPackGameTest::sums));
        chest("(1/2) Croesus", runs);
        ctx.waitTicks(15);
        check(ctx.computeOnClient(mc -> chestStory()).equals("F7 Bedrock 16000000|M5 Bedrock 15000000"), "com 50M livres: " + ctx.computeOnClient(mc -> chestStory()));
        String plan = ctx.computeOnClient(PaivaPackGameTest::sums);
        check(plan.startsWith("Abrindo o que compensa +31M\n1  F7 Bedrock +16M\n2  M5 Bedrock +15M\nCusta 50M\nLivre para gastar 50M\nReserva 5M\nCorridas na conta 3 de 3\nPáginas vistas 1 de 2"), "o painel: " + plan);
        check(ctx.computeOnClient(mc -> SlotMarks.marks().stream().map(m -> m.slot() + ":" + m.text() + m.below()).toList().toString()).equals("[10:, 11:1+16M, 12:2+15M]"), "as marcas: " + ctx.computeOnClient(mc -> "" + SlotMarks.marks()));
        shots("croesus-plano");
        hovered("croesus-corrida-do-plano", 11);
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(12);
        hover(10);
        ctx.waitTicks(12);
        String out = ctx.computeOnClient(PaivaPackGameTest::sums);
        check(out.startsWith("M6 · 301 · fora do plano\nO dinheiro rende mais em outras\nBedrock Chest\nWither Essence x5000 50M\nPreço -30M\nSobra 20M"), "a que ficou de fora: " + out);

        // Mais dinheiro muda a resposta, com o menu aberto
        board("Hub", "Purse: 60,000,000");
        ctx.waitTicks(45);
        check(ctx.computeOnClient(mc -> chestStory()).equals("M6 Bedrock 20000000|F7 Bedrock 16000000"), "com 55M livres: " + ctx.computeOnClient(mc -> chestStory()));

        // Só clicar não compra: o plano muda quando o jogo confirma
        clickSlot(11);
        chest(titles[1], Map.of(11, paidChest("Bedrock Chest", 4100, cost[1])));
        ctx.waitTicks(6);
        chest("Bedrock Chest", Map.of(11, named(Items.PLAYER_HEAD, "Wither Essence x4100"), 31, lore(named(Items.CHEST, "Open Reward Chest"), "Cost", cost[1])));
        ctx.waitTicks(6);
        clickSlot(31);
        esc();
        chest("(1/2) Croesus", runs);
        ctx.waitTicks(15);
        check(ctx.computeOnClient(mc -> chestStory()).contains("F7 Bedrock"), "um clique sozinho não é uma compra");
        tell("  BEDROCK CHEST REWARDS");
        runs.put(11, savedRun("The Catacombs", "Floor VII", "Ana", 305, "2 hours", "Opened Chest: Bedrock"));
        chest("(1/2) Croesus", runs);
        ctx.waitTicks(15);
        String paid = ctx.computeOnClient(PaivaPackGameTest::sums);
        check(paid.contains("Livre para gastar 30M") && paid.contains("Aguardando o saldo mudar"), "a compra antes de a bolsa mudar: " + paid);
        board("Hub", "Purse: 35,000,000");
        ctx.waitTicks(45);
        paid = ctx.computeOnClient(PaivaPackGameTest::sums);
        check(paid.contains("Livre para gastar 30M") && !paid.contains("Aguardando"), "descontou duas vezes: " + paid);
        check(ctx.computeOnClient(mc -> chestStory()).equals("M6 Bedrock 20000000"), "depois da compra: " + ctx.computeOnClient(mc -> chestStory()));

        // Sem bolsa que chegue, diz quanto falta
        board("Hub", "Purse: 25,000,000");
        ctx.waitTicks(45);
        String poor = ctx.computeOnClient(PaivaPackGameTest::sums);
        check(poor.startsWith("Falta dinheiro para o que compensa\nFaltam 5M\nLivre para gastar 20M"), "sem dinheiro: " + poor);
        look("croesus-sem-dinheiro");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(12);

        // Duas iguais, sem ter visto a página 1 nesta visita, ficam de fora; outra visita não esquece o que foi olhado
        board("Hub", "Purse: 60,000,000");
        esc();
        ItemStack twin = savedRun("The Catacombs", "Floor I", "Caio", 300, "5 hours", fresh);
        chest("(2/2) Croesus", Map.of(10, twin.copy(), 11, twin.copy()));
        ctx.waitTicks(15);
        String both = ctx.computeOnClient(PaivaPackGameTest::sums);
        check(both.contains("3 de 5") && both.contains("Páginas vistas") == false, "as duas páginas: " + both);
        esc();
        ctx.runOnClient(mc -> cfg().croesusPlan = false);
        chest("(1/2) Croesus", runs);
        ctx.waitTicks(15);
        check(!ctx.computeOnClient(PaivaPackGameTest::sums).contains("compensa"), "desligado, volta a lista simples");
        esc();
        ctx.runOnClient(mc -> {
            cfg().croesusPlan = true;
            cfg().reserve = 0;
        });
        board("Hub");
        ok("plano do Croesus");
    }

    private static com.exemplo.paivapack.core.LuckBook.Look lucky(String item) {
        var book = com.exemplo.paivapack.world.LuckKeeper.book();
        return book.look(book.target(item), 0, false);
    }

    private void slain(String... drops) {
        tell("  NICE! SLAYER BOSS SLAIN!");
        for (String d : drops) tell(d);
    }

    /** O /azar: cada boss e cada baú contam uma vez, o drop atrasado conserta a seca e a lacuna não vira erro. */
    private static com.exemplo.paivapack.core.GardenBook plot() { return com.exemplo.paivapack.world.Garden.BOOK.get(); }

    private static ItemStack accept(String... more) {
        List<String> all = new ArrayList<>(List.of("Items Required:"));
        all.addAll(List.of(more));
        return lore(named(Items.EMERALD, "Accept Offer"), all.toArray(new String[0]));
    }

    private void offer(String name, ItemStack accept) {
        chest(name, Map.of(13, lore(named(Items.PLAYER_HEAD, name), "Times Visited: 3"), 29, accept, 33, named(Items.REDSTONE, "Refuse Offer")));
        ctx.waitTicks(6);
    }

    private static ItemStack prize(String stake, String stakes, String pairs, String... more) {
        List<String> lore = new ArrayList<>(List.of("Experiment over", "", "Stakes: " + stake, "", "Clicks used: 24", "Pairs found: 5", "", "Rewards:", " +" + stakes + " Enchanting Exp (Stakes)", " +" + pairs + " Enchanting Exp (Pairs)"));
        for (String m : more) lore.add(" + " + m);
        lore.add("");
        lore.add("Click to claim rewards!");
        return lore(named(Items.EXPERIENCE_BOTTLE, "Superpairs"), lore.toArray(String[]::new));
    }

    private static Map<Integer, ItemStack> cards(Map<Integer, ItemStack> shown) {
        Map<Integer, ItemStack> all = new HashMap<>();
        for (int row = 1; row < 5; row++) for (int i = 1; i < 8; i++) all.put(row * 9 + i, named(Items.STAINED_GLASS.pick(net.minecraft.world.item.DyeColor.CYAN), "Click any button!"));
        all.put(4, named(Items.BOOKSHELF, "Remaining Clicks: 24"));
        all.putAll(shown);
        return all;
    }

    private void superpairs(String stake, Map<Integer, ItemStack> shown, ItemStack result, String xp, String... got) {
        chest("Superpairs (" + stake + ")", cards(shown));
        ctx.waitTicks(8);
        if (result == null) {
            esc();
            return;
        }
        chest("Superpairs Rewards", Map.of(11, result));
        ctx.waitTicks(8);
        esc();
        tell("You claimed the Superpairs rewards!");
        tell(" +" + xp + " Enchanting Exp");
        for (String g : got) tell(" +" + g);
        ctx.waitTicks(6);
    }

    private static com.exemplo.paivapack.core.Superpairs.Report table() { return com.exemplo.paivapack.inventory.TableLog.report(); }

    /** A mesa de experimentos: três falhas, uma com o raro à vista, uma que acaba a seca e uma conexão que caiu. */
    private static com.exemplo.paivapack.core.ShardStock.Book shardBook() { return com.exemplo.paivapack.world.ShardKeeper.BOOK.get(); }

    private static com.exemplo.paivapack.core.Fusion.Answer fusion() { return com.exemplo.paivapack.world.ShardKeeper.answer(); }

    private String fusionText() { return ctx.computeOnClient(mc -> fusion() + " " + shardBook().own); }

    private static ItemStack shard(String name, int owned) { return lore(Items.PLAYER_HEAD, name, "Atributo de teste", "", "Owned: " + owned + (owned == 1 ? " Shard" : " Shards"), "Required to fuse: 5"); }

    /** /fusao: a conta, o estoque lido, as marcas na Fusion Machine, a fusão do chat e o que fica guardado. */
    private void shardFusion() {
        ctx.getInput().resizeWindow(1920, 1080);
        tell("Profile ID: 0a1b2c3d-6666-aaaa-9999-444455556666");
        board("Galatea", "Purse: 60,000,000");
        tab("Area: Galatea");
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"SHARD_GROVE\":{\"quick_status\":{\"sellPrice\":40000,\"buyPrice\":45000}},\"SHARD_PHANPYRE\":{\"quick_status\":{\"sellPrice\":7000,\"buyPrice\":8000}},"
                + "\"SHARD_BRAMBLE\":{\"quick_status\":{\"sellPrice\":18000,\"buyPrice\":20000}}}}", "{}")));
        ctx.waitTicks(40);
        command("/fusao");
        ctx.waitTicks(10);
        look("fusao-vazia");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("search");
        ctx.getInput().typeChars("gro");
        ctx.waitTicks(6);
        ctx.takeScreenshot("fusao-busca");
        tap("shard:SHARD_GROVE");
        ctx.waitTicks(4);
        tap("count");
        press(GLFW.GLFW_KEY_END);
        press(GLFW.GLFW_KEY_BACKSPACE);
        ctx.getInput().typeChars("3");
        press(GLFW.GLFW_KEY_ENTER);
        play(2500);
        check(is(mc -> fusion() != null && fusion().need() == 3 && Math.abs(fusion().best().paid() - 125_000) < 1 && fusion().best().fusions() == 1 && Math.abs(fusion().ready().paid() - 135_000) < 1
                && Math.abs(fusion().fused().paid() - 160_000) < 1 && fusion().best().proven()), "uma fusão e uma compra: " + fusionText());
        look("fusao-plano");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("view:tree");
        ctx.waitTicks(4);
        look("fusao-arvore");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("view:steps");
        esc();
        // A Hunting Box: os shards que já são do jogador
        chest("Hunting Box", Map.of(10, shard("Phanpyre", 7), 11, shard("Bramble", 4), 12, shard("Mist", 3)));
        ctx.waitTicks(10);
        check(is(mc -> ranking().stream().noneMatch(l -> l.contains("Planejar"))), "escolheu sem o mouse parar: " + ctx.computeOnClient(mc -> ranking()));
        hover(12);
        ctx.waitTicks(20);
        String offered = ctx.computeOnClient(mc -> "" + ranking());
        check(offered.contains("Grove") && offered.contains("Planejar Mist"), "o shard em que o mouse parou: " + offered);
        ctx.takeScreenshot("fusao-caixa");
        overLine(ctx.computeOnClient(mc -> ranking().size() - 1));
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(8);
        check(is(mc -> shardBook().pin.id.equals("SHARD_MIST") && shardBook().pin.count == 4), "não virou a meta");
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.ShardKeeper.BOOK.change(b -> {
            b.pin.id = "SHARD_GROVE";
            b.pin.count = 3;
        }));
        hover(40);
        esc();
        play(2500);
        check(is(mc -> shardBook().own("SHARD_PHANPYRE") == 7 && Math.abs(fusion().best().paid() - 24_000) < 1 && com.exemplo.paivapack.world.ShardKeeper.step() != null), "com o estoque: " + fusionText());
        chest("(1/3) Fusion Box", Map.of(10, shard("Mist", 3), 11, shard("Phanpyre", 7), 12, shard("Bramble", 4)));
        ctx.waitTicks(6);
        String first = marks();
        check(first.contains("11:1") && first.contains("12:2") && !first.contains("10:1"), "as entradas: " + first);
        ctx.takeScreenshot("fusao-maquina");
        esc();
        chest("Shard Fusion", Map.of(10, shard("Phanpyre", 7), 11, shard("Bramble", 4), 14, shard("Grove", 0), 15, shard("Mist", 3)));
        ctx.waitTicks(6);
        check(marks().contains("14:3") && !marks().contains("15:"), "a saída: " + marks());
        esc();
        chest("Confirm Fusion", Map.of(10, shard("Phanpyre", 7), 16, shard("Bramble", 4), 13, shard("Grove", 0)));
        ctx.waitTicks(6);
        esc();
        tell("FUSION! You obtained Grove Shard x2!");
        play(2500);
        check(is(mc -> shardBook().own("SHARD_GROVE") == 2 && shardBook().own("SHARD_PHANPYRE") == 2 && shardBook().own("SHARD_BRAMBLE") == 2 && fusion().need() == 1), "depois da fusão: " + fusionText());
        String shown = rows("fusao");
        check(shown.contains("2/3") && shown.contains("Comprar") && shown.contains("3 Phanpyre"), "o painel: " + shown);
        ctx.takeScreenshot("fusao-painel");
        // O que não gastar, e o caçado
        command("/fusion");
        ctx.waitTicks(10);
        tap("page:stock");
        ctx.waitTicks(6);
        tap("keep:SHARD_PHANPYRE");
        ctx.getInput().typeChars("2");
        press(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(4);
        check(is(mc -> shardBook().kept.equals(Map.of("SHARD_PHANPYRE", 2L))), "o guardado: " + ctx.computeOnClient(mc -> "" + shardBook().kept));
        look("fusao-estoque");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("page:plan");
        tap("goal:level");
        ctx.waitTicks(4);
        tap("level");
        press(GLFW.GLFW_KEY_END);
        press(GLFW.GLFW_KEY_BACKSPACE);
        ctx.getInput().typeChars("5");
        press(GLFW.GLFW_KEY_ENTER);
        tap("worth:on");
        ctx.runOnClient(mc -> cfg().language = "en");
        play(2500);
        check(is(mc -> shardBook().pin.level == 5 && com.exemplo.paivapack.world.ShardKeeper.want(shardBook().pin) == 22 && fusion().need() == 20 && shardBook().worth), "a meta de nível: " + fusionText());
        look("fusao-ingles");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().language = "pt");
        esc();
        tell("You caught x3 Phanpyre Shards!");
        ctx.waitTicks(4);
        check(is(mc -> shardBook().own("SHARD_PHANPYRE") == 5 && shardBook().hunts.containsKey("SHARD_PHANPYRE")), "o caçado: " + fusionText());
        tell("+2 Nature Elemental Attribute (Level 2) - 2 more to upgrade!");
        play(1500);
        check(is(mc -> shardBook().own("SHARD_GROVE") == 0 && shardBook().level.get("SHARD_GROVE") == 2 && com.exemplo.paivapack.world.ShardKeeper.want(shardBook().pin) == 15), "subiu de nível: " + fusionText() + ctx.computeOnClient(mc -> "" + com.exemplo.paivapack.world.ShardKeeper.want(shardBook().pin)));
        // Ironman não compra
        board("Galatea", "Purse: 60,000,000", "Ironman");
        play(2500);
        check(is(mc -> fusion() != null && fusion().best() != null && fusion().best().paid() == 0 && fusion().best().hunted() > 0 && fusion().ready() == null), "Ironman: " + fusionText());
        command("/fusao");
        play(1500);
        look("fusao-ironman");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        tell("Profile ID: 0a1b2c3d-6666-bbbb-9999-444455556666");
        ctx.waitTicks(40);
        check(is(mc -> com.exemplo.paivapack.world.ShardKeeper.BOOK.ready() && shardBook().own.isEmpty() && shardBook().pin == null), "o outro perfil herdou os shards");
        tell("Profile ID: 0a1b2c3d-6666-aaaa-9999-444455556666");
        ctx.waitTicks(40);
        check(is(mc -> shardBook().own("SHARD_PHANPYRE") == 5 && shardBook().pin != null), "o estoque sumiu ao voltar de perfil");
        ok("fusao");
    }

    private static com.exemplo.paivapack.core.Hotm.Book mountain() { return com.exemplo.paivapack.world.HotmKeeper.BOOK.get(); }

    private static com.exemplo.paivapack.core.Hotm.Plan mountainPlan(boolean reset) {
        return com.exemplo.paivapack.core.Hotm.plan(com.exemplo.paivapack.world.HotmKeeper.TREE, com.exemplo.paivapack.world.HotmKeeper.state(), mountain().main(), reset);
    }

    /** /planohotm: o menu lido, a build na árvore, o prazo, o reset simulado e o painel. */
    private void hotmBuild() {
        ctx.getInput().resizeWindow(1920, 1080);
        tell("Profile ID: 0a1b2c3d-7777-aaaa-9999-444455556666");
        board("Dwarven Village", "Purse: 60,000,000");
        tab("Area: Dwarven Mines", "Powders:", " Mithril: 1,000", " Gemstone: 45,000", " Glacite: 0");
        ctx.waitTicks(40);
        command("/planohotm");
        ctx.waitTicks(10);
        look("hotm-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        Map<Integer, ItemStack> menu = new HashMap<>();
        menu.put(0, lore(named(Items.EMERALD, "Tier 5"), "You have unlocked this tier.", "", "UNLOCKED"));
        menu.put(9, lore(named(Items.GOLD_INGOT, "Tier 6"), "Progress: 40%"));
        menu.put(4, lore(named(Items.DIAMOND, "Mining Speed"), "Level 50", "", "Grants +1,000 Mining Speed.", "", "ENABLED"));
        menu.put(13, lore(named(Items.EMERALD, "Mining Fortune"), "Level 10/50", "", "Grants +20 Mining Fortune.", "", "Cost", String.format(java.util.Locale.US, "%,d Mithril Powder", 1956), "", "ENABLED"));
        menu.put(22, lore(named(Items.EMERALD, "Efficient Miner"), "Level 1/100", "", "Cost", "17 Mithril Powder", "", "DISABLED"));
        menu.put(31, lore(named(Items.EMERALD, "Mole"), "Level 1/200", "", "Cost", "10 Gemstone Powder", "", "ENABLED"));
        menu.put(32, lore(named(Items.COAL, "Gem Lover"), "Level 1/20", "", "Cost", "1 Token of the Mountain", "", "Requires Tier 4"));
        menu.put(40, lore(named(Items.REDSTONE_BLOCK, "Core of the Mountain"), "Level 4/10", "", "Cost", "300,000 Gemstone Powder"));
        menu.put(49, lore(named(Items.PLAYER_HEAD, "Heart of the Mountain"), "Token of the Mountain: 2", "", "Mithril Powder: 1,000", "Gemstone Powder: 45,000", "Glacite Powder: 0"));
        menu.put(53, lore(named(Items.BARRIER, "Reset Heart of the Mountain"), "You will be reimbursed with:", "  - 4 Token of the Mountain", "  - 1,770,000 Mithril Powder", "  - 0 Gemstone Powder", "  - 0 Glacite Powder"));
        chest("Heart of the Mountain", menu);
        ctx.waitTicks(20);
        esc();
        check(is(mc -> mountain().seen.level.get("Mining Fortune") == 10 && mountain().seen.level.get("Gem Lover") == 0 && mountain().seen.level.get("Core of the Mountain") == 4 && mountain().seen.tokens == 2
                && mountain().seen.tier == 5 && mountain().seen.off.contains("Efficient Miner") && mountain().seen.odd.isEmpty() && mountain().seen.backTokens == 4), "o menu: " + ctx.computeOnClient(mc -> mountain().seen.level + " " + mountain().seen.odd));
        command("/hotmplan");
        ctx.waitTicks(10);
        tap("perk:Gem Lover");
        ctx.waitTicks(4);
        tap("max");
        tap("perk:Mining Fortune");
        ctx.waitTicks(4);
        tap("step:+1");
        ctx.waitTicks(2);
        tap("step:+1");
        tap("perk:Blockhead");
        ctx.waitTicks(4);
        tap("target");
        ctx.getInput().typeChars("1");
        press(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(30);
        check(is(mc -> mountain().main() != null && mountain().main().want.equals(Map.of("Gem Lover", 20, "Mining Fortune", 12, "Blockhead", 1))), "a build: " + ctx.computeOnClient(mc -> "" + mountain().main().want));
        check(is(mc -> mountainPlan(false).missing().get("Gemstone") == 917130 - 45_000 && mountainPlan(false).cost().get("Mithril") == 4453 && mountainPlan(false).tier() == 6 && mountainPlan(false).tokens() > 2),
                "a conta: " + ctx.computeOnClient(mc -> "" + mountainPlan(false)));
        look("hotm-arvore");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("reset:on");
        ctx.waitTicks(30);
        check(is(mc -> mountainPlan(true).have().get("Mithril") == 1_771_000 && mountainPlan(true).spare() == 6), "o reset: " + ctx.computeOnClient(mc -> "" + mountainPlan(true)));
        look("hotm-reset");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("reset:off");
        esc();
        // O saldo do Tab anda: o primeiro ganho abre o relógio, o segundo conta, e o mesmo ganho no chat não soma de novo
        tab("Area: Dwarven Mines", "Powders:", " Mithril: 1,100", " Gemstone: 45,000", " Glacite: 0");
        ctx.waitTicks(45);
        server("tellraw @a \"    Gemstone Powder x300\"");
        tab("Area: Dwarven Mines", "Powders:", " Mithril: 1,100", " Gemstone: 45,300", " Glacite: 0");
        ctx.waitTicks(45);
        check(is(mc -> mountain().sessions.size() == 1 && mountain().sessions.getFirst().got.equals(Map.of("Gemstone", 300L))), "o ritmo: " + ctx.computeOnClient(mc -> mountain().sessions.stream().map(x -> x.place + x.got).toList().toString()));
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.HotmKeeper.BOOK.change(b -> {
            b.sessions.clear();
            for (int i = 1; i <= 3; i++) {
                var x = new com.exemplo.paivapack.core.PowderPace.Session();
                x.place = "hollows";
                x.time = 3_600_000;
                x.got.put("Gemstone", 100_000L * i);
                b.sessions.add(x);
                var z = new com.exemplo.paivapack.core.PowderPace.Session();
                z.place = "dwarven";
                z.time = 1_800_000;
                z.got.put("Mithril", 40_000L);
                b.sessions.add(z);
            }
        }));
        ctx.waitTicks(60);
        String shown = rows("hotm");
        check(shown.contains("Gemstone") && shown.contains("faltam 871.8k") && shown.contains("4 h 2") && shown.contains("Falta o tier"), "o painel: " + shown);
        ctx.takeScreenshot("hotm-painel");
        command("/planohotm");
        ctx.waitTicks(30);
        tap("page:time");
        ctx.waitTicks(20);
        look("hotm-prazo");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("page:builds");
        tap("copy");
        ctx.waitTicks(4);
        tap("perk:Mole");
        ctx.waitTicks(4);
        tap("step:+10");
        tap("page:builds");
        ctx.waitTicks(30);
        check(is(mc -> mountain().builds.size() == 2 && mountain().pinned == 0 && mountain().builds.get(1).want.get("Mole") == 11 && !mountain().builds.get(0).want.containsKey("Mole")), "a cópia mexeu na primeira");
        look("hotm-builds");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("delete:1");
        check(is(mc -> mountain().builds.size() == 2), "um clique só já apagou");
        tap("delete:1");
        ctx.waitTicks(4);
        check(is(mc -> mountain().builds.size() == 1 && mountain().pinned == 0), "apagar a cópia");
        ctx.runOnClient(mc -> cfg().language = "en");
        tap("page:tree");
        tap("perk:Core of the Mountain");
        ctx.waitTicks(30);
        look("hotm-ingles");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().language = "pt");
        esc();
        tell("Reset your Heart of the Mountain! Your Perks and Abilities have been reset.");
        ctx.waitTicks(10);
        check(is(mc -> mountain().seen.level.get("Mining Speed") == 0 && mountain().seen.level.get("Core of the Mountain") == 4 && mountain().seen.tokens == 6), "depois do reset: " + ctx.computeOnClient(mc -> "" + mountain().seen.level));
        tell("Profile ID: 0a1b2c3d-7777-bbbb-9999-444455556666");
        ctx.waitTicks(40);
        check(is(mc -> com.exemplo.paivapack.world.HotmKeeper.BOOK.ready() && mountain().builds.isEmpty()), "o outro perfil herdou a build");
        tell("Profile ID: 0a1b2c3d-7777-aaaa-9999-444455556666");
        ctx.waitTicks(40);
        check(is(mc -> mountain().builds.size() == 1 && mountain().main() != null), "a build sumiu ao voltar de perfil");
        ok("hotm");
    }

    private void drought() {
        ctx.getInput().resizeWindow(1920, 1080);
        tell("Profile ID: 0a1b2c3d-8888-aaaa-9999-444455556666");
        board("Your Island", "Purse: 60,000,000");
        tab("Area: Private Island");
        ctx.waitTicks(40);
        command("/mesa");
        ctx.waitTicks(6);
        look("mesa-vazia");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        ItemStack growth = lore(named(Items.ENCHANTED_BOOK, "Enchanted Book"), "Item Reward", "", "Growth VI");
        ItemStack rare = lore(named(Items.ENCHANTED_BOOK, "Enchanted Book"), "ULTRA-RARE BOOK!", "", "Growth VII");
        chest("Chronomatron (Metaphysical)", Map.of(4, named(Items.BOOKSHELF, "Round: 1")));
        esc();
        superpairs("Metaphysical", Map.of(10, growth), prize("Metaphysical", "100,000", "20,000", "Growth VI"), "120k", "Growth VI");
        superpairs("Metaphysical", Map.of(10, growth), prize("Metaphysical", "100,000", "80,000"), "180k");
        check(is(mc -> table().now().misses() == 2 && table().now().xp() == 300_000), "duas falhas: " + ctx.computeOnClient(mc -> "" + table().now()));
        superpairs("Metaphysical", Map.of(10, growth, 14, rare), prize("Metaphysical", "80,000", "20,000"), "100k");
        check(is(mc -> table().now().misses() == 3 && table().now().xp() == 400_000 && table().now().unseen() == 0 && table().got() == null), "visto e não obtido: " + ctx.computeOnClient(mc -> "" + table().now()));
        superpairs("Grand", Map.of(10, growth), prize("Grand", "50,000", "20,000"), "70k");
        check(is(mc -> table().now().misses() == 3), "uma dificuldade que não conta");
        chest("Experimentation Table", Map.of(22, lore(named(Items.ENCHANTING_TABLE, "Superpairs"), "Main Experiment"), 48, lore(named(Items.PAINTING, "Experimentation Table RNG Meter"), "Your Experimentation Table RNG", "", "Selected Drop", "Nadeshiko Dye", "", "Progress: 40%", "                    1M/2.5M", "", "Click to view!")));
        ctx.waitTicks(12);
        String beside = ctx.computeOnClient(mc -> "" + ranking());
        check(beside.contains("Rodadas sem obter |  | 3") && beside.contains("400k") && beside.contains("Nadeshiko Dye |  | 40"), "ao lado da mesa: " + beside);
        shots("mesa-menu");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        command("/superpairs");
        ctx.waitTicks(20);
        look("mesa-seca");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        superpairs("Transcendent", Map.of(10, growth), prize("Transcendent", "150,000", "50,000", "Severed Hand"), "200k", "Severed Hand");
        check(is(mc -> table().ends().size() == 1 && table().ends().getFirst().misses() == 3 && table().ends().getFirst().xp() == 400_000 && table().xp() == 600_000 && table().now().misses() == 0), "a seca acabou: " + ctx.computeOnClient(mc -> "" + table()));
        check(is(mc -> com.exemplo.paivapack.world.Highlights.book().all().stream().filter(m -> m.what.equals("Severed Hand")).count() == 1), "o destaque da mesa");
        superpairs("Metaphysical", Map.of(10, growth), null, "");
        chest("Ultrasequencer (Metaphysical)", Map.of(4, named(Items.BOOKSHELF, "Round: 1")));
        esc();
        superpairs("Supreme", Map.of(10, growth), prize("Supreme", "60,000", "20,000"), "80k");
        check(is(mc -> table().now().misses() == 1 && table().now().gaps() == 1 && table().mostMisses() == 3), "a rodada perdida: " + ctx.computeOnClient(mc -> "" + table().now()));
        command("/mesa");
        ctx.waitTicks(20);
        look("mesa-depois");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("page:rounds");
        ctx.waitTicks(20);
        look("mesa-rodadas");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("page:now");
        tap("target");
        ctx.getInput().typeChars("growth");
        ctx.waitTicks(4);
        ctx.takeScreenshot("mesa-busca");
        press(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(20);
        look("mesa-um-raro");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("any");
        tap("reset");
        check(is(mc -> table().now().misses() == 1), "um clique só já recomeçou");
        ctx.takeScreenshot("mesa-confirmar");
        tap("reset");
        ctx.waitTicks(4);
        check(is(mc -> table().now().misses() == 0 && table().mostMisses() == 3), "recomeçar");
        ctx.runOnClient(mc -> cfg().language = "en");
        ctx.waitTicks(20);
        look("mesa-ingles");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().language = "pt");
        esc();
        tell("Profile ID: 0a1b2c3d-8888-bbbb-9999-444455556666");
        ctx.waitTicks(40);
        check(is(mc -> com.exemplo.paivapack.inventory.TableLog.BOOK.ready() && table().attempts() == 0), "o outro perfil herdou a mesa");
        tell("Profile ID: 0a1b2c3d-8888-aaaa-9999-444455556666");
        ctx.waitTicks(40);
        check(is(mc -> com.exemplo.paivapack.inventory.TableLog.BOOK.ready() && table().attempts() == 5), "o perfil não voltou: " + ctx.computeOnClient(mc -> "" + table().attempts()));
        ok("a seca da Experimentation Table");
    }

    private static com.exemplo.paivapack.core.FishTrips.Leg leg() {
        var trip = com.exemplo.paivapack.core.FishTrips.open(com.exemplo.paivapack.world.FishKeeper.BOOK.get());
        return trip == null || trip.legs.isEmpty() ? null : trip.legs.getLast();
    }

    private static String legStory() {
        var l = leg();
        return l == null ? "nenhum" : l.where + " " + l.lava + " " + l.rod + " tempo " + l.time + " arremessos " + l.casts + " capturas " + l.catches + " itens " + l.items + " iscas " + l.baits + " moedas " + l.coins;
    }

    private void bag(int slot, ItemStack item) {
        world.getServer().runOnServer(x -> x.getPlayerList().getPlayers().getFirst().getInventory().setItem(slot, item));
        ctx.waitTicks(12);
    }

    /** Uma pescaria de verdade, com a vara do jogo na água: o que entra, as iscas gastas e o que não é lucro. */
    private void fishingTrip() {
        ctx.getInput().resizeWindow(1920, 1080);
        platform(60, 74, 60, 30);
        server("fill 51 71 61 69 73 75 stone");
        server("fill 52 72 62 68 73 74 water");
        tell("Profile ID: 0a1b2c3d-7777-aaaa-9999-444455556666");
        board("Backwater Bayou", "Purse: 60,000,000");
        tab("Area: Backwater Bayou");
        ctx.runOnClient(mc -> {
            Market.set(Prices.parse("{\"products\":{\"WHALE_BAIT\":{\"quick_status\":{\"sellPrice\":40000,\"buyPrice\":42000}},\"SHARK_FIN\":{\"quick_status\":{\"sellPrice\":20000,\"buyPrice\":21000}}}}", "{\"GREAT_WHITE_SHARK_TOOTH\":2000000}"));
            ItemDrawer.set(items("WHALE_BAIT\tWhale Bait\tBUCKET\t0\t\t-1\t0\tRARE\tBAIT\t1\t0\t\nSHARK_FIN\tShark Fin\tPRISMARINE_SHARD\t0\t\t-1\t0\tRARE\t\t1\t0\t\nHELL_ROD\tHellfire Rod\tFISHING_ROD\t0\t\t-1\t0\tEPIC\tFISHING_ROD\t1\t0\t\nGREAT_WHITE_SHARK_TOOTH\tGreat White Shark Tooth\tGHAST_TEAR\t0\t\t-1\t0\tLEGENDARY\t\t1\t0\t"));
            cfg().fishingNpc = false;
        });
        server("clear @a");
        ctx.waitTicks(60);
        command("/pesca");
        ctx.waitTicks(6);
        look("pescaria-vazia");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        bag(0, real(Items.FISHING_ROD, "Hellfire Rod", "HELL_ROD", 1));
        bag(5, real(Items.BUCKET, "Whale Bait", "WHALE_BAIT", 10));
        server("tp @a 60 74 60 0 30");
        ctx.waitTicks(10);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_1);
        ctx.waitTicks(5);
        ctx.getInput().pressKey(o -> o.keyUse);
        play(4000);
        String cast = ctx.computeOnClient(mc -> legStory());
        check(is(mc -> leg() != null && leg().casts == 1 && leg().where.equals("Backwater Bayou") && !leg().lava && leg().rod.equals("HELL_ROD") && leg().time > 1500), "o arremesso: " + cast);

        // Uma isca some do inventário: gasta. Um item entra, vai para o sack e continua sendo um só
        bag(5, real(Items.BUCKET, "Whale Bait", "WHALE_BAIT", 9));
        tell("⛃ GREAT CATCH! You caught 133,431 Coins!");
        bag(6, real(Items.PRISMARINE_SHARD, "Shark Fin", "SHARK_FIN", 4));
        bag(7, real(Items.GHAST_TEAR, "Great White Shark Tooth", "GREAT_WHITE_SHARK_TOOTH", 1));
        String got = ctx.computeOnClient(mc -> legStory());
        check(is(mc -> leg().baits.equals(Map.of("WHALE_BAIT", 1L)) && leg().items.equals(Map.of("SHARK_FIN", 4L, "GREAT_WHITE_SHARK_TOOTH", 1L)) && leg().coins == 133_431 && leg().catches == 1), "o que veio: " + got);
        open(InventoryScreen.class);
        ctx.waitTicks(8);
        bag(6, ItemStack.EMPTY);
        esc();
        sacks("+4 Shark Fin (Fishing Sack)", "-2 Whale Bait (Bait Sack)");
        ctx.waitTicks(30);
        String after = ctx.computeOnClient(mc -> legStory());
        check(is(mc -> leg().items.get("SHARK_FIN") == 4 && leg().baits.get("WHALE_BAIT") == 3), "o sack contou de novo ou não viu a isca: " + after);
        play(2000);
        ctx.takeScreenshot("pescaria-painel");

        // Um tempo de pesca de mentira, para a hora fazer sentido nas fotos
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.FishKeeper.BOOK.change(b -> b.trips.getLast().legs.getLast().time += 1_700_000));
        play(1500);
        ctx.takeScreenshot("pescaria-painel-hora");
        command("/fishing");
        ctx.waitTicks(20);
        look("pescaria-agora");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("cost");
        ctx.getInput().typeChars("100k gelo");
        press(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(20);
        check(is(mc -> com.exemplo.paivapack.world.FishKeeper.now().expenses.size() == 1), "a despesa entrou " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.FishKeeper.now().expenses.size()) + " vezes");
        double margin = ctx.computeOnClient(mc -> com.exemplo.paivapack.core.FishTrips.money(com.exemplo.paivapack.world.FishKeeper.now(), com.exemplo.paivapack.world.FishKeeper.rates()).margin());
        check(margin > 1_800_000 && margin < 2_100_000, "a margem: " + margin);
        look("pescaria-despesa");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("npc");
        check(is(mc -> cfg().fishingNpc), "o modo NPC");
        tap("market");
        tap("page:compare");
        ctx.waitTicks(20);
        look("pescaria-comparar");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("page:now");
        ctx.waitTicks(20);
        tap("end");
        ctx.waitTicks(20);
        check(is(mc -> com.exemplo.paivapack.world.FishKeeper.now() == null && com.exemplo.paivapack.world.FishKeeper.BOOK.get().trips.size() == 1), "encerrar");
        look("pescaria-historico");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().language = "en");
        tap("trip:0");
        ctx.waitTicks(20);
        look("pescaria-ingles");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().language = "pt");
        press(GLFW.GLFW_KEY_ESCAPE);
        esc();
        ctx.getInput().pressKey(o -> o.keyUse);
        ctx.waitTicks(5);
        ok("a pescaria");
    }

    /** Visitantes, Composter e concurso, do primeiro menu à troca de perfil. */
    private void gardenPlan() {
        ctx.getInput().resizeWindow(1920, 1080);
        platform(60, 74, 60, 30);
        tell("Profile ID: 0a1b2c3d-7777-8888-9999-444455556666");
        board("The Garden", "Purse: 60,000,000");
        String[] machine = {"Composter:", " Organic Matter: 12k", " Fuel: 4k", " Time Left: INACTIVE", " Stored Compost: 4"};
        String[] three = {"Area: Garden", "Visitors: (3)", " Librarian", " Jack", " Maeve"};
        tab(both(three, machine));
        ctx.runOnClient(mc -> {
            Market.set(Prices.parse("{\"products\":{\"ENCHANTED_POTATO\":{\"quick_status\":{\"sellPrice\":500,\"buyPrice\":520}},\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1200,\"buyPrice\":1250}},"
                    + "\"BIOFUEL\":{\"quick_status\":{\"sellPrice\":9000,\"buyPrice\":9100}},\"COMPOST\":{\"quick_status\":{\"sellPrice\":40000,\"buyPrice\":42000}},\"ENCHANTED_WHEAT\":{\"quick_status\":{\"sellPrice\":900,\"buyPrice\":950}}}}", "{}"));
            ItemDrawer.set(items("ENCHANTED_DIAMOND\tEnchanted Diamond\tDIAMOND\t0\t\t-1\t1\tUNCOMMON\t\t1280\t0\t\nENCHANTED_POTATO\tEnchanted Potato\tPOTATO\t0\t\t-1\t1\tUNCOMMON\t\t1\t0\t\nBIOFUEL\tBiofuel\tSLIME_BALL\t0\t\t-1\t0\tUNCOMMON\t\t1\t0\t\nENCHANTED_WHEAT\tEnchanted Wheat\tWHEAT\t0\t\t-1\t1\tUNCOMMON\t\t1\t0\t"));
            mc.player.getInventory().clearContent();
        });
        ctx.waitTicks(40);
        check(is(mc -> com.exemplo.paivapack.world.Garden.BOOK.ready() && plot().visits.isEmpty()), "o livro do perfil não abriu vazio");
        command("/visitantes");
        ctx.waitTicks(6);
        look("garden-sem-visitas");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();

        // Oito batatas não atendem a dois pedidos de seis
        world.getServer().runOnServer(x -> x.getPlayerList().getPlayers().getFirst().getInventory().setItem(3, real(Items.POTATO, "Enchanted Potato", "ENCHANTED_POTATO", 8)));
        ctx.waitTicks(5);
        offer("Librarian", accept(" Enchanted Potato x6", "", "Rewards:", " +10k Farming XP", " +20 Garden Experience", " +30 Brass"));
        String side = ctx.computeOnClient(mc -> "" + ranking());
        check(side.contains("Por Brass, recebe 30") && side.contains("De todos"), "ao lado da oferta: " + side);
        shots("garden-oferta");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        offer("Jack", accept(" Enchanted Potato x6", " Enchanted Diamond x20", "", "Rewards:", " +5k Farming XP", " +10 Brass", " Overgrown Grass"));
        esc();
        offer("Maeve", accept(" Enchanted Diamond x2", "", "Rewards:", " +2k Farming XP", " +15 Copper"));
        esc();
        command("/ps visitantes");
        ctx.waitTicks(6);
        var plan = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.Visitors.plan(com.exemplo.paivapack.inventory.Visitors.offers()));
        check(plan.size() == 3 && plan.get(0).parts().getFirst().left() == 0 && plan.get(1).parts().getFirst().left() == 4, "a mesma batata serviu a dois: " + plan);
        look("garden-fila");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("sort:ratio");
        double[] jack = ctx.computeOnClient(mc -> ((InkScreen) mc.gui.screen()).spot("visitor:Jack"));
        double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        ctx.getInput().setCursorPos(jack[0] * gui, jack[1] * gui);
        settle(400);
        ctx.takeScreenshot("garden-fila-nota");
        esc();

        // A mesma confirmação vale uma vez; recusar não é entregar
        tell("OFFER ACCEPTED with Librarian (UNCOMMON)");
        tell("OFFER ACCEPTED with Librarian (UNCOMMON)");
        check(is(mc -> plot().visits.size() == 1 && plot().visits.getFirst().coin == 30 && plot().visits.getFirst().state == com.exemplo.paivapack.core.Visits.State.ACCEPTED), "a entrega: " + ctx.computeOnClient(mc -> "" + plot().visits.size()));
        offer("Jack", accept(" Enchanted Potato x6", " Enchanted Diamond x20", "", "Rewards:", " +5k Farming XP", " +10 Brass", " Overgrown Grass"));
        clickSlot(33);
        esc();
        tab(both(new String[] {"Area: Garden", "Visitors: (1)", " Maeve"}, machine));
        play(7000);
        check(is(mc -> plot().visits.size() == 2 && plot().visits.getLast().state == com.exemplo.paivapack.core.Visits.State.REFUSED), "a recusa: " + ctx.computeOnClient(mc -> plot().visits.stream().map(v -> v.name + v.state).toList().toString()));
        command("/visitors");
        ctx.waitTicks(6);
        tap("past");
        look("garden-historico");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();

        // O Composter: C2 com os números do documento
        Map<Integer, ItemStack> inside = Map.of(10, lore(named(Items.WHEAT, "Organic Matter"), "", " 12,000/40k"), 16, lore(named(Items.SLIME_BALL, "Fuel"), "", " 4,000/100k"),
                13, lore(named(Items.PLAYER_HEAD, "Collect Compost"), "Compost Available: 4"));
        chest("Composter", inside);
        ctx.waitTicks(30);
        var seen = ctx.computeOnClient(mc -> plot().machine);
        check(Math.abs(seen.matter() - 12_000) < 1 && Math.abs(seen.fuel() - 4_000) < 1 && Math.abs(seen.lasts() - 1_200_000) < 60_000 && plot().ready == 4, "a máquina: " + seen);
        String fill = ctx.computeOnClient(mc -> "" + ranking());
        check(fill.contains("Biofuel") && fill.contains("Acaba primeiro"), "o que pôr, ao lado do menu: " + fill);
        shots("garden-composter-menu");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        Map<Integer, ItemStack> levels = new HashMap<>();
        String[] names = {"Composter Speed II", "Multi Drop III", "Fuel Cap I", "Organic Matter Cap", "Cost Reduction V"};
        for (int i = 0; i < 5; i++) levels.put(20 + i, lore(named(Items.HOPPER, names[i]), "Current Tier: 1", "", "Upgrade Cost:", "Enchanted Wheat x" + 64 * (i + 1), (i + 1) * 100 + " Brass", "", "Click to upgrade!"));
        chest("Composter Upgrades", levels);
        ctx.waitTicks(10);
        esc();
        check(is(mc -> plot().levels && plot().steps.size() == 5 && plot().machine.speed() == 2 && plot().machine.multi() == 3 && plot().machine.saving() == 5), "as melhorias: " + ctx.computeOnClient(mc -> plot().machine + " " + plot().steps.keySet()));
        command("/compostagem");
        ctx.waitTicks(30);
        look("garden-composter");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("away");
        for (int i = 0; i < 6; i++) press(GLFW.GLFW_KEY_BACKSPACE);
        ctx.getInput().typeChars("1h10");
        press(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(30);
        check(is(mc -> plot().away.equals("1h10") && com.exemplo.paivapack.inventory.Composters.plan().asked() == 4_200_000), "o tempo escrito: " + ctx.computeOnClient(mc -> plot().away));
        check(is(mc -> !com.exemplo.paivapack.inventory.Composters.plan().falls()), "não dura uma hora e dez");
        tap("full");
        ctx.waitTicks(30);
        ctx.takeScreenshot("garden-composter-cheio");
        esc();

        // O concurso: seis cortes vistos, e o ritmo medido por mais de trinta segundos
        Map<Integer, ItemStack> past = new HashMap<>();
        for (int i = 0; i < 6; i++) past.put(10 + i, lore(named(Items.WHEAT, "Spring " + (4 + 3 * i) + "th, Year 494"), "Wheat Contest", "", "Your score: 45,000 collected!", "You placed in the GOLD bracket!", "",
                "GOLD (Top 10%): " + (100 + i) + ",000", "SILVER (Top 30%): 50,000"));
        chest("Your Contests", past);
        ctx.waitTicks(10);
        esc();
        check(is(mc -> plot().contests.size() == 6), "os concursos do menu: " + ctx.computeOnClient(mc -> "" + plot().contests.size()));
        command("/concurso");
        ctx.waitTicks(6);
        look("garden-concurso-antes");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        tab("Area: Garden", "Farming Fortune: ☘600", "Jacob's Contest:", " ○ Wheat ◆ Top 12.4%", " ○ Cactus", " ○ Melon");
        long began = System.currentTimeMillis();
        for (int i = 0; System.currentTimeMillis() - began < 36_000; i++) {
            board("Jacob's Contest", "○ Wheat 5m0s", "Collected " + String.format(java.util.Locale.US, "%,d", 60_000 + (System.currentTimeMillis() - began) * 7 / 60));
            play(1500);
        }
        var now = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Garden.now());
        check(now != null && now.pace() > 5_500 && now.pace() < 8_500 && now.goal() == 102_500 && now.have() == 600, "o concurso de agora: " + now);
        ctx.takeScreenshot("garden-concurso-painel");
        command("/contest");
        ctx.waitTicks(4);
        look("garden-concurso");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        ctx.runOnClient(mc -> cfg().language = "en");
        command("/contest");
        look("garden-concurso-ingles");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("page:composter");
        ctx.waitTicks(30);
        look("garden-composter-ingles");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        ctx.runOnClient(mc -> cfg().language = "pt");

        // Outro perfil começa vazio; o de antes volta inteiro do disco
        board("The Garden", "Purse: 60,000,000");
        tab("Area: Garden");
        ctx.waitTicks(25);
        tell("Profile ID: 0a1b2c3d-7777-8888-aaaa-444455556666");
        ctx.waitTicks(40);
        check(is(mc -> com.exemplo.paivapack.world.Garden.BOOK.ready() && plot().visits.isEmpty() && plot().contests.isEmpty() && plot().machine == null), "o outro perfil herdou dados");
        tell("Profile ID: 0a1b2c3d-7777-8888-9999-444455556666");
        ctx.waitTicks(40);
        check(is(mc -> com.exemplo.paivapack.world.Garden.BOOK.ready() && plot().visits.size() == 2 && plot().contests.size() == 6 && plot().away.equals("1h10") && plot().steps.size() == 5), "o perfil não voltou: " + ctx.computeOnClient(mc -> plot().visits.size() + " " + plot().contests.size()));
        ok("Garden: visitantes, Composter e concurso");
    }

    private static String[] both(String[] a, String[] b) { return java.util.stream.Stream.concat(java.util.Arrays.stream(a), java.util.Arrays.stream(b)).toArray(String[]::new); }

    private void luck() {
        ctx.getInput().resizeWindow(1920, 1080);
        tell("Profile ID: 0a1b2c3d-5555-6666-7777-444455556666");
        board("Revenant Horror V", "Slay the boss!", "Purse: 55,000,000");
        tab("Area: Hub");
        ctx.waitTicks(40);
        check(is(mc -> com.exemplo.paivapack.world.LuckKeeper.ready()), "o caderno do perfil não abriu");
        command("/azar");
        ctx.waitTicks(10);
        look("azar-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("search");
        ctx.getInput().typeChars("warden");
        ctx.waitTicks(5);
        look("azar-busca");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("add:Warden Heart");
        ctx.waitTicks(3);
        esc();
        slain();
        slain();
        ctx.waitTicks(80);
        slain("RARE DROP! (Scythe Blade) (+212% ✯ Magic Find)");
        ctx.waitTicks(80);
        check(is(mc -> lucky("Warden Heart").tries() == 3 && lucky("Warden Heart").now() == 3), "três bosses sem o coração: " + ctx.computeOnClient(mc -> "" + lucky("Warden Heart")));
        tell("INSANE DROP! (Warden Heart) (+212% ✯ Magic Find)");
        check(is(mc -> lucky("Warden Heart").tries() == 3 && lucky("Warden Heart").now() == 0 && lucky("Warden Heart").hits() == 1), "o drop atrasado devia trocar o último: " + ctx.computeOnClient(mc -> "" + lucky("Warden Heart")));

        // Um baú conta uma vez, olhado de fora, por dentro ou outra vez
        ctx.runOnClient(mc -> {
            var book = com.exemplo.paivapack.world.LuckKeeper.book();
            book.follow("Necron's Handle", System.currentTimeMillis());
            for (int i = 0; i < 212; i++) book.add("chest/F7/Bedrock", System.currentTimeMillis() - (400 - i) * 3_600_000L, Map.of("Wither Blood", 1));
            for (int i = 0; i < 37; i++) book.add("chest/M7/Bedrock", System.currentTimeMillis() - (180 - i) * 3_600_000L, i == 0 ? Map.of("Necron's Handle", 1) : Map.of("Wither Blood", 1));
            Market.set(Prices.parse("{\"products\":{\"ESSENCE_WITHER\":{\"quick_status\":{\"sellPrice\":10000,\"buyPrice\":10100}}}}", "{\"SPIRIT_DECOY\":10,\"WITHER_BLOOD\":1000000,\"NECRON_HANDLE\":500000000}"));
        });
        tab("Area: Dungeon Hub");
        ctx.waitTicks(25);
        Map<Integer, ItemStack> runs = Map.of(11, savedRun("The Catacombs", "Floor VII", "Ana", 305, "2 hours", "No chests opened yet!"));
        ItemStack bedrock = lore(named(Items.PLAYER_HEAD, "Bedrock Chest"), "Contents", "Wither Blood", "", "Cost", "2,000,000 Coins");
        for (int i = 0; i < 2; i++) {
            chest("Croesus", runs);
            clickSlot(11);
            chest("The Catacombs - Floor VII", Map.of(11, bedrock));
        }
        check(is(mc -> lucky("Necron's Handle").now() == 37), "o mesmo baú contou de novo: " + ctx.computeOnClient(mc -> "" + lucky("Necron's Handle")));
        clickSlot(11);
        ItemStack blood = real(Items.REDSTONE, "Wither Blood", "WITHER_BLOOD", 1);
        chest("Bedrock Chest", Map.of(11, blood, 31, lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "2,000,000 Coins"), 50, lore(named(Items.FEATHER, "Reroll Chest"), "Kismet Feather")));
        check(is(mc -> lucky("Necron's Handle").now() == 37), "por dentro é o mesmo baú");
        clickSlot(50);
        ctx.waitTicks(8);
        check(is(mc -> lucky("Necron's Handle").now() == 37), "pedir a Kismet ainda não é outro sorteio");
        chest("Bedrock Chest", Map.of(11, blood, 31, lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "2,000,000 Coins"), 50, lore(named(Items.FEATHER, "Reroll Chest"), "You already rerolled a chest!")));
        String rolled = ctx.computeOnClient(mc -> "" + lucky("Necron's Handle"));
        check(is(mc -> lucky("Necron's Handle").now() == 38), "a Kismet confirmada é outra chance, com os mesmos itens: " + rolled);
        esc();

        command("/luck");
        ctx.waitTicks(10);
        look("azar-alvos");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("target:Necron's Handle");
        ctx.waitTicks(3);
        look("azar-detalhe");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("use");
        ctx.waitTicks(3);
        tap("chance");
        for (int i = 0; i < 12; i++) press(GLFW.GLFW_KEY_BACKSPACE);
        ctx.getInput().typeChars("1 em 100");
        press(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(3);
        check(is(mc -> com.exemplo.paivapack.world.LuckKeeper.book().scenario().chance.equals("1 em 100")), "a chance do simulador");
        check(is(mc -> lucky("Necron's Handle").now() == 38), "simular mexeu no histórico");
        look("azar-simular");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().language = "en");
        ctx.waitTicks(5);
        tap("page:targets");
        tap("target:Warden Heart");
        ctx.waitTicks(3);
        look("azar-ingles");
        ctx.runOnClient(mc -> cfg().language = "pt");
        ctx.waitTicks(5);
        esc();

        // Outro perfil não vê nada deste, e a volta traz tudo do disco
        tell("Profile ID: 0a1b2c3d-5555-6666-7777-999999999999");
        ctx.waitTicks(20);
        check(is(mc -> com.exemplo.paivapack.world.LuckKeeper.book().targets().isEmpty() && com.exemplo.paivapack.world.LuckKeeper.book().tries().isEmpty()), "um perfil viu a sorte do outro");
        tell("Profile ID: 0a1b2c3d-5555-6666-7777-444455556666");
        ctx.waitTicks(20);
        check(is(mc -> lucky("Necron's Handle").now() == 38 && lucky("Warden Heart").hits() == 1), "a volta ao perfil perdeu algo: " + ctx.computeOnClient(mc -> "" + lucky("Necron's Handle")));
        command("/ps azar");
        ctx.waitTicks(6);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.LuckScreen), "/ps azar não abriu a tela");
        esc();
        command("/telas");
        ctx.waitTicks(10);
        look("menu-momentos");
        esc();
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        ok("sorte e azar");
    }

    private static List<com.exemplo.paivapack.core.Moments.Moment> kept() { return com.exemplo.paivapack.world.Highlights.book().all(); }

    private static String keptStory() { return kept().stream().map(m -> m.kind + " " + m.what + " " + m.seals + (m.clip.isEmpty() ? "" : " vídeo" + (m.partial ? " parcial" : ""))).toList().toString(); }

    private static boolean filming() { return Thread.getAllStackTraces().keySet().stream().anyMatch(t -> t.getName().equals("PaivaSky-video")); }

    /** Os destaques sem vídeo: um feito é um card só, com os avisos desligados e sem nada do gravador ligado. */
    private void moments() {
        ctx.getInput().resizeWindow(1920, 1080);
        tell("Profile ID: 0a1b2c3d-6666-6666-7777-444455556666");
        board("Hub", "Purse: 55,000,000");
        tab("Area: Hub");
        ctx.waitTicks(40);
        check(is(mc -> com.exemplo.paivapack.world.Highlights.ready() && kept().isEmpty()), "o perfil devia começar vazio");
        command("/destaques");
        ctx.waitTicks(10);
        look("destaques-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        ctx.runOnClient(mc -> {
            cfg().momentNotice = false;
            cfg().dropReel = cfg().dropShow = false;
            Market.set(Prices.parse("{\"products\":{\"ESSENCE_WITHER\":{\"quick_status\":{\"sellPrice\":10000,\"buyPrice\":10100}}}}", "{\"WARDEN_HEART\":54000000,\"WITHER_BLOOD\":1000000,\"NECRON_HANDLE\":500000000}"));
            var luck = com.exemplo.paivapack.world.LuckKeeper.book();
            luck.follow("Necron's Handle", System.currentTimeMillis());
            for (int i = 0; i < 30; i++) luck.add("chest/F7/Bedrock", System.currentTimeMillis() - (400 - i) * 3_600_000L, Map.of("Wither Blood", 1));
        });
        slain("INSANE DROP! (Warden Heart) (+212% ✯ Magic Find)");
        ctx.waitTicks(10);
        String one = ctx.computeOnClient(mc -> keptStory());
        check(one.equals("[drop Warden Heart [drop]]"), "um drop, um destaque: " + one);
        check(!filming() && is(mc -> !com.exemplo.paivapack.video.Recorder.recording()), "com o vídeo desligado não pode haver gravador");

        // O mesmo item visto, comprado, confirmado no chat e anunciado é um feito só
        tab("Area: Dungeon Hub");
        ctx.waitTicks(25);
        Map<Integer, ItemStack> runs = new HashMap<>(Map.of(11, savedRun("The Catacombs", "Floor VII", "Ana", 305, "2 hours", "No chests opened yet!")));
        ItemStack handle = real(Items.STICK, "Necron's Handle", "NECRON_HANDLE", 1);
        chest("Croesus", runs);
        clickSlot(11);
        chest("The Catacombs - Floor VII", Map.of(11, lore(named(Items.PLAYER_HEAD, "Bedrock Chest"), "Contents", "Necron's Handle", "", "Cost", "14,000,000 Coins")));
        ctx.waitTicks(6);
        chest("Bedrock Chest", Map.of(11, handle, 31, lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "14,000,000 Coins")));
        ctx.waitTicks(6);
        clickSlot(31);
        esc();
        ctx.waitTicks(10);
        String before = ctx.computeOnClient(mc -> keptStory());
        check(!before.contains("Necron"), "um clique sozinho virou destaque: " + before);
        tell("  BEDROCK CHEST REWARDS");
        tell("INSANE DROP! (Necron's Handle) (+212% ✯ Magic Find)");
        ctx.waitTicks(10);
        runs.put(11, savedRun("The Catacombs", "Floor VII", "Ana", 305, "2 hours", "Opened Chest: Bedrock"));
        chest("Croesus", runs);
        ctx.waitTicks(15);
        esc();
        String both = ctx.computeOnClient(mc -> keptStory());
        check(is(mc -> kept().stream().filter(m -> m.what.equals("Necron's Handle")).count() == 1), "o punho devia ser um destaque só: " + both);
        check(is(mc -> kept().stream().anyMatch(m -> m.what.equals("Necron's Handle") && m.seals.containsAll(List.of("chest", "dry")) && m.get("cost") == 14_000_000 && m.get("misses") == 30)), "os dois selos no mesmo card: " + both);
        check(is(mc -> lucky("Necron's Handle").tries() == 31 && lucky("Necron's Handle").hits() == 1), "uma tentativa só: " + ctx.computeOnClient(mc -> "" + lucky("Necron's Handle")));

        ctx.runOnClient(mc -> com.exemplo.paivapack.world.Highlights.hand());
        ctx.runOnClient(mc -> {
            var book = com.exemplo.paivapack.world.Highlights.book();
            long day = 86_400_000L;
            long now = System.currentTimeMillis();
            var run = new com.exemplo.paivapack.core.Moments.Moment("record", "F7", now - 9 * day, "x1").num("time", 272_000).num("before", 291_000).num("score", 307);
            run.mode = "dungeon";
            run.floor = "F7";
            book.add(run);
            book.add(new com.exemplo.paivapack.core.Moments.Moment("goal", "Hyperion", now - 41 * day, "x2").num("price", 1_050_000_000).num("days", 63));
            com.exemplo.paivapack.world.Highlights.changed();
        });
        command("/highlights");
        ctx.waitTicks(10);
        look("destaques-lista");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("kind:record");
        ctx.waitTicks(3);
        check(ctx.computeOnClient(mc -> ((InkScreen) mc.gui.screen()).spot("moment:" + kept().stream().filter(m -> m.what.equals("Warden Heart")).findFirst().orElseThrow().id)) == null, "o filtro de recordes mostrou um drop");
        tap("kind:all");
        tap("moment:" + ctx.computeOnClient(mc -> kept().stream().filter(m -> m.what.equals("Necron's Handle")).findFirst().orElseThrow().id));
        ctx.waitTicks(3);
        look("destaques-detalhe");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("card");
        settle(2500);
        java.nio.file.Path out = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("PaivaSky");
        java.nio.file.Path card = only(out, ".png");
        try {
            var image = javax.imageio.ImageIO.read(card.toFile());
            check(image.getWidth() == 1200 && image.getHeight() == 675, "o tamanho do card");
            java.nio.file.attribute.FileTime first = java.nio.file.Files.getLastModifiedTime(card);
            tap("card");
            settle(1200);
            check(first.equals(java.nio.file.Files.getLastModifiedTime(card)), "trocou o card sem perguntar");
            look("destaques-trocar-card");
            ctx.getInput().resizeWindow(1920, 1080);
            tap("card");
            settle(1500);
            check(!first.equals(java.nio.file.Files.getLastModifiedTime(card)), "o segundo clique devia trocar");
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        tap("page:settings");
        ctx.waitTicks(3);
        look("destaques-ajustes");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().language = "en");
        look("destaques-ajustes-ingles");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("page:list");
        look("destaques-ingles");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().language = "pt");
        esc();

        // Outro perfil não vê nada, e a volta lê do disco; o que foi excluído não volta
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.Highlights.remove(kept().stream().filter(m -> m.what.equals("Hyperion")).findFirst().orElseThrow()));
        int all = ctx.computeOnClient(mc -> kept().size());
        tell("Profile ID: 0a1b2c3d-6666-6666-7777-999999999999");
        ctx.waitTicks(20);
        check(is(mc -> kept().isEmpty()), "um perfil viu os destaques do outro");
        tell("Profile ID: 0a1b2c3d-6666-6666-7777-444455556666");
        ctx.waitTicks(20);
        check(is(mc -> kept().size() == all && kept().stream().noneMatch(m -> m.what.equals("Hyperion"))), "a volta ao perfil: " + ctx.computeOnClient(mc -> keptStory()));
        ok("destaques");
    }

    private static java.nio.file.Path only(java.nio.file.Path folder, String end) {
        try (var files = java.nio.file.Files.list(folder)) {
            var all = files.filter(f -> f.toString().endsWith(end)).toList();
            check(all.size() == 1, "devia haver um arquivo " + end + ": " + all);
            return all.getFirst();
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    /** A gravação: dois feitos perto dividem o vídeo, o que é cortado sai parcial e a falta de espaço não atrapalha o jogo. */
    private void clips() {
        ctx.getInput().resizeWindow(1920, 1080);
        java.nio.file.Path videos = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Highlights.videos());
        ctx.runOnClient(mc -> {
            com.exemplo.paivapack.video.Recorder.focused = () -> true;
            cfg().clipBefore = 5;
            cfg().clipAfter = 5;
            cfg().clipVideo = true;
        });
        play(1000);
        check(!filming(), "ligar a opção sem o ok não pode gravar");
        command("/destaques");
        tap("page:settings");
        tap("allow");
        esc();
        play(8000);
        check(filming() && is(mc -> com.exemplo.paivapack.video.Recorder.recording()), "devia gravar: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.video.Recorder.why()));
        shots("destaques-gravando");
        ctx.getInput().resizeWindow(1920, 1080);
        play(7000);
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.Highlights.hand());
        play(2000);
        slain("INSANE DROP! (Warden Heart) (+300% ✯ Magic Find)");
        play(9000);
        String story = ctx.computeOnClient(mc -> keptStory());
        List<String> clip = ctx.computeOnClient(mc -> kept().stream().map(m -> m.clip).filter(c -> !c.isEmpty()).toList());
        check(clip.size() == 2 && clip.getFirst().equals(clip.getLast()), "dois feitos, um vídeo: " + story);
        try {
            var film = com.exemplo.paivapack.core.Mp4.read(videos.resolve(clip.getFirst()));
            check(film.length() > 10_500 && film.length() < 15_500, "a duração: " + film.length());
            System.out.println("[PROVA] vídeo " + film.width() + "x" + film.height() + ", " + film.length() + " ms, " + film.samples().size() + " quadros, " + java.nio.file.Files.size(videos.resolve(clip.getFirst())) / 1024 + " KiB");
            check(java.nio.file.Files.exists(videos.resolve(clip.getFirst().replace(".mp4", ".png"))), "falta a foto do momento");
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        command("/destaques");
        ctx.waitTicks(10);
        look("destaques-com-video");
        ctx.getInput().resizeWindow(1920, 1080);
        tap("moment:" + ctx.computeOnClient(mc -> kept().stream().filter(m -> !m.clip.isEmpty()).findFirst().orElseThrow().id));
        play(1500);
        for (int i = 0; i < 3; i++) tap("cut:from+");
        tap("export");
        look("destaques-video");
        ctx.getInput().resizeWindow(1920, 1080);
        java.nio.file.Path out = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("PaivaSky");
        tap("export");
        play(1500);
        try {
            var cut = com.exemplo.paivapack.core.Mp4.read(only(out, ".mp4"));
            var whole = com.exemplo.paivapack.core.Mp4.read(videos.resolve(clip.getFirst()));
            check(cut.length() < whole.length() - 1500, "o recorte: " + cut.length() + " de " + whole.length());
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        esc();

        // Tirar o vídeo de um não tira do outro
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.Highlights.unclip(kept().stream().filter(m -> !m.clip.isEmpty()).findFirst().orElseThrow()));
        settle(800);
        check(java.nio.file.Files.exists(videos.resolve(clip.getFirst())), "o outro destaque ainda usa o vídeo");
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.Highlights.unclip(kept().stream().filter(m -> !m.clip.isEmpty()).findFirst().orElseThrow()));
        settle(800);
        check(!java.nio.file.Files.exists(videos.resolve(clip.getFirst())), "ninguém mais usa o vídeo");

        // Trocar de perfil logo depois do feito: o vídeo sai cortado e fica com quem gravou
        play(5000);
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.Highlights.hand());
        play(1200);
        tell("Profile ID: 0a1b2c3d-6666-6666-7777-999999999999");
        play(4000);
        check(is(mc -> kept().isEmpty()), "o vídeo foi parar em outro perfil: " + ctx.computeOnClient(mc -> keptStory()));
        tell("Profile ID: 0a1b2c3d-6666-6666-7777-444455556666");
        play(3000);
        String part = ctx.computeOnClient(mc -> keptStory());
        check(is(mc -> kept().stream().filter(m -> m.partial && !m.clip.isEmpty()).count() == 1), "o vídeo parcial: " + part);

        // Sem espaço: o card fica, o jogo segue e o aviso ajuda
        int all = ctx.computeOnClient(mc -> kept().size());
        ctx.runOnClient(mc -> {
            cfg().clipQuota = 0;
            com.exemplo.paivapack.video.Recorder.again();
        });
        play(4000);
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.Highlights.hand());
        play(9000);
        check(is(mc -> kept().size() == all + 1 && kept().stream().filter(m -> !m.clip.isEmpty()).count() == 1), "sem espaço: " + ctx.computeOnClient(mc -> keptStory()));
        check(is(mc -> com.exemplo.paivapack.video.Recorder.why().equals("sem espaço")), "o motivo: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.video.Recorder.why()));
        shots("destaques-sem-espaco");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            cfg().clipQuota = 2048;
            com.exemplo.paivapack.world.Highlights.allow(false);
        });
        play(1500);
        check(!filming(), "desligar devia soltar o gravador");
        board("Hub");
        ok("vídeo dos destaques");
    }

    /** A conta de cada baú de recompensa, no Croesus e no fim da dungeon. */
    private void chestSums() {
        board("Hub");
        tab("Area: Dungeon Hub", " Unclaimed chests: 57");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(25);
        alert("Croesus quase cheio: 57 de 60");
        ctx.runOnClient(mc -> {
            for (String f : new String[] {"chestItems", "chestEssence", "runChests", "rerollGuard", "dungeonChests", "secondChest"}) {
                try {
                    Config.class.getField(f).setBoolean(cfg(), true);
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError(e);
                }
            }
            cfg().chestFees = false;
            Market.set(Prices.parse("{\"products\":{\"ESSENCE_WITHER\":{\"quick_status\":{\"sellPrice\":4000}},\"ENCHANTMENT_ULTIMATE_REND_1\":{\"quick_status\":{\"sellPrice\":2500000}},"
                    + "\"DUNGEON_CHEST_KEY\":{\"quick_status\":{\"sellPrice\":300000,\"buyPrice\":300000}},\"KISMET_FEATHER\":{\"quick_status\":{\"sellPrice\":900000,\"buyPrice\":900000}}}}",
                    "{\"PET-SPIRIT-LEGENDARY\":9000000,\"PET-SPIRIT-EPIC\":1000000,\"SPIRIT_DECOY\":10}"));
        });
        ItemStack bedrock = named(Items.PLAYER_HEAD, "Bedrock Chest");
        bedrock.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(Component.literal("Contents"), Component.literal("Enchanted Book (Rend I)"),
                Component.literal("[Lvl 1] ").withColor(0xAAAAAA).append(Component.literal("Spirit").withColor(0xFFAA00)), Component.literal("Wither Essence x50"), Component.literal("Coisa Nova"),
                Component.empty(), Component.literal("Cost"), Component.literal("2,000,000 Coins"))));
        Map<Integer, ItemStack> run = Map.of(10, lore(named(Items.PLAYER_HEAD, "Wood Chest"), "Contents", "Wither Essence x5", "", "Cost", "FREE"),
                12, lore(named(Items.PLAYER_HEAD, "Obsidian Chest"), "Contents", "Wither Essence x500", "Spirit Stone", "", "Cost", "1,000,000 Coins"),
                13, bedrock, 11, lore(named(Items.PLAYER_HEAD, "Emerald Chest"), "Contents", "Spirit Stone", "", "Cost", "500,000 Coins"));
        chest("Catacombs - Floor IV", run);
        String all = ctx.computeOnClient(PaivaPackGameTest::sums);
        check(all.startsWith("Abra o Bedrock Chest 9.7M\nBedrock 9.7M\nObsidian 1M\nWood 20k\nEmerald -500k\nOs 2 melhores + chave 10.4M\nBedrock Chest\n[Lvl 1] Spirit 9M\nEnchanted Book (Rend I) 2.5M\nWither Essence x50 200k\nCoisa Nova sem preço\nPreço -2M\nSobra 9.7M"),
                "a conta do Croesus: " + all);
        hovered("calculadora-croesus", 12);
        ctx.waitTicks(3);
        all = ctx.computeOnClient(PaivaPackGameTest::sums);
        check(all.contains("\nObsidian Chest\nWither Essence x500 2M\n") && all.endsWith("Sobra 1M"), "com o mouse no Obsidian: " + all);
        ctx.runOnClient(mc -> cfg().chestFees = true);
        ctx.waitTicks(3);
        all = ctx.computeOnClient(PaivaPackGameTest::sums);
        check(all.contains("\nWither Essence x500 1.98M\n") || all.contains("\nWither Essence x500 2M\n") && all.endsWith("Sobra 975k"), "sem a taxa do bazar: " + all);
        ctx.runOnClient(mc -> cfg().chestFees = false);
        esc();
        ctx.getInput().resizeWindow(1920, 1080);
        board("The Catacombs (F4)", "Cleared: 100% (300)");
        tab("Dungeon: Catacombs");
        ctx.waitTicks(25);
        ItemStack open = lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "2,000,000 Coins");
        ItemStack again = lore(named(Items.FEATHER, "Reroll Chest"), "Click to reroll this chest!");
        chest("Obsidian Chest", Map.of(11, named(Items.PLAYER_HEAD, "Wither Essence x100"), 31, open.copy()));
        ctx.waitTicks(12);
        esc();
        chest("Bedrock Chest", Map.of(11, named(Items.PLAYER_HEAD, "Wither Essence x3000"), 31, open.copy(), 50, again));
        ctx.waitTicks(12);
        hovered("calculadora-bau", 11);
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(12);
        String rows = ctx.computeOnClient(mc -> ChestValue.run().stream().map(r -> r.label() + "=" + r.value()).toList().toString());
        check(rows.equals("[Bedrock=10M, Wood=0, Obsidian=-1.6M]"), "os baús desta corrida: " + rows);
        check(guarded() && !guarded(), "a Kismet: o primeiro clique devia parar e o segundo passar");
        esc();
        board("Hub");
        ctx.waitTicks(25);
        ok("calculadora dos baús");
    }

    private boolean guarded() { return is(mc -> ChestValue.keeps((ContainerScreen) mc.gui.screen(), mc.player.containerMenu.getSlot(50))); }

    private com.exemplo.paivapack.hud.Sheet sheet(Minecraft mc) { return mc.gui.screen() instanceof com.exemplo.paivapack.hud.HandScreen f ? f.sheet() : mc.gui.screen() instanceof com.exemplo.paivapack.hud.SoundScreen f ? f.sheet() : mc.gui.screen() instanceof MarksScreen m ? m.sheet() : ((HudEditor) mc.gui.screen()).sheet(); }

    // ---- a mão, os sons, o grupo e os pets

    private static int seenSounds;
    private static final List<String> played = new CopyOnWriteArrayList<>();

    /** Os sons que começaram a tocar, com o volume. */
    private void listenSounds() {
        if (seenSounds++ > 0) return;
        ctx.runOnClient(mc -> mc.getSoundManager().addListener((sound, event, range) -> {
            if (!sound.getIdentifier().getPath().startsWith("music.")) played.add(sound.getIdentifier().getPath()); // a música do jogo começa quando quer
        }));
    }

    private com.exemplo.paivapack.core.HandLook handLook() { return cfg().hand; }

    /** Onde está na tela o bloco que o jogador segura, sem a barra de itens: {esquerda, alto, direita, baixo}; nulo sem mudança. */
    private int[] handBox(String name) {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(4);
        try {
            var image = javax.imageio.ImageIO.read(ctx.takeScreenshot(name).toFile());
            int[] box = {image.getWidth(), image.getHeight(), 0, 0};
            for (int y = 0; y < image.getHeight(); y += 2) {
                for (int x = 0; x < image.getWidth(); x += 2) {
                    int p = image.getRGB(x, y);
                    // O bloco na mão é de lã rosa: nada mais no mundo do teste tem esta cor
                    int r = p >> 16 & 255;
                    int g = p >> 8 & 255;
                    int b = p & 255;
                    if (r < 90 || r - g < 45 || b - g < 15) continue;
                    if (y < image.getHeight() * 0.15 || y > image.getHeight() * 0.85 && x < image.getWidth() * 0.76) continue; // o aviso de receita nova e a barra de itens
                    box[0] = Math.min(box[0], x);
                    box[1] = Math.min(box[1], y);
                    box[2] = Math.max(box[2], x);
                    box[3] = Math.max(box[3], y);
                }
            }
            return box[2] == 0 ? null : box;
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private void hand() {
        board("Hub");
        tab("Area: Hub");
        server("gamemode survival @a");
        server("time set noon");
        server("tp @a 0.5 -60 0.5 0 0");
        server("clear @a");
        ctx.runOnClient(mc -> {
            options(0);
            cfg().hand = new com.exemplo.paivapack.core.HandLook();
        });
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(0, new ItemStack(Items.WOOL.pink())));
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
        ctx.waitTicks(30);
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        int[] normal = handBox("mao-normal");
        check(normal != null, "não achei a lã na mão");
        ctx.runOnClient(mc -> {
            cfg().handLook = true;
            handLook().size = 0.5;
        });
        int[] small = handBox("mao-menor");
        check(small != null && (small[2] - small[0]) < (normal[2] - normal[0]) * 0.75, "metade do tamanho: " + java.util.Arrays.toString(normal) + " " + java.util.Arrays.toString(small));
        ctx.runOnClient(mc -> {
            handLook().size = 1;
            handLook().x = -0.4;
            handLook().y = 0.2;
        });
        int[] moved = handBox("mao-no-meio");
        check(moved != null && moved[0] < normal[0] - 100 && moved[1] < normal[1] - 50, "para dentro e para cima: " + java.util.Arrays.toString(normal) + " " + java.util.Arrays.toString(moved));
        ctx.runOnClient(mc -> cfg().handLook = false);
        int[] back = handBox("mao-de-volta");
        check(back != null && Math.abs(back[0] - normal[0]) < 12 && Math.abs(back[1] - normal[1]) < 12, "desligada, a mão volta: " + java.util.Arrays.toString(back));
        // O golpe: quanto dura e se aparece
        int plain = swingTicks();
        ctx.runOnClient(mc -> {
            cfg().hand = new com.exemplo.paivapack.core.HandLook();
            cfg().handLook = true;
            handLook().speed = 0.5;
        });
        int slow = swingTicks();
        check(slow >= plain * 2 - 2, "metade da velocidade: " + plain + " e " + slow + " ticks");
        ctx.runOnClient(mc -> {
            handLook().swing = com.exemplo.paivapack.core.HandLook.NO_SWING;
        });
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.HandView.swing(0.5F, mc.player.getMainHandItem())) == 0, "o golpe devia sumir");
        ItemStack bow = lore(real(Items.BOW, "Terminator", "TERMINATOR", 1), "Damage: +310", "Shortbow: Instantly shoots!");
        ItemStack old = lore(real(Items.BOW, "Runaan's Bow", "RUNAANS_BOW", 1), "Damage: +160");
        ctx.runOnClient(mc -> {
            handLook().swing = com.exemplo.paivapack.core.HandLook.NO_SHORTBOW;
            cfg().noBowPull = true;
        });
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.HandView.swing(0.5F, bow)) == 0 && ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.HandView.swing(0.5F, old)) == 0.5F, "só o arco curto perde o golpe");
        check(is(mc -> com.exemplo.paivapack.hud.HandView.rests(bow) && !com.exemplo.paivapack.hud.HandView.rests(old)), "só o arco curto fica sem puxar");
        ctx.runOnClient(mc -> cfg().hand = new com.exemplo.paivapack.core.HandLook());
        command("/mao");
        settle(700);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.hud.HandScreen), "/mao não abriu");
        shots("mao-ajuste");
        adjust("Tamanho", 0.999);
        check(is(mc -> handLook().size == 2.5 && cfg().handLook), "o tamanho não mudou: " + handLook().size);
        adjust("Mostrar:2", 0.5);
        check(is(mc -> handLook().swing == com.exemplo.paivapack.core.HandLook.NO_SWING), "o golpe não mudou");
        shots("mao-maior");
        if (com.exemplo.paivapack.core.Edition.FULL) {
            adjust("Distância no F5", 0.999);
            check(is(mc -> cfg().cameraDistance == 12 && cfg().cameraLook && !mc.options.getCameraType().isFirstPerson()), "a distância não mudou: " + cfg().cameraDistance);
            settle(300);
            double far = ctx.computeOnClient(mc -> mc.gameRenderer.mainCamera().position().distanceTo(mc.player.getEyePosition()));
            check(far > 10, "a câmera ficou a " + far + " blocos");
            shots("camera-longe");
            adjust("Campo de visão", 0.999);
            check(is(mc -> cfg().cameraFov == 150), "o campo de visão não mudou: " + cfg().cameraFov);
        } else check(is(mc -> ((com.exemplo.paivapack.hud.HandScreen) mc.gui.screen()).sheet().spot("Distância no F5") == null), "a edição do Modrinth não tem ajuste de câmera");
        adjust("Mão ao normal", 0.5);
        check(is(mc -> handLook().size == 1 && !cfg().handLook), "a mão não voltou ao normal");
        esc();
        ctx.waitTicks(3);
        check(is(mc -> mc.options.getCameraType().isFirstPerson()), "ao sair, a câmera devia voltar para a frente");
        ctx.runOnClient(mc -> {
            cfg().cameraLook = cfg().noWater = false;
            cfg().cameraFov = 0;
            cfg().cameraDistance = 4;
        });
        ok("mão e câmera");
    }

    /** Quantos ticks a animação do golpe leva; o servidor não fica sabendo. */
    private int swingTicks() {
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, false));
        int n = 0;
        for (; n < 60 && is(mc -> mc.player.swinging); n++) ctx.waitTick();
        return n;
    }

    private void sound(String id, double pitch) {
        server("execute as @a at @s run playsound minecraft:" + id + " master @s ~ ~ ~ 1 " + pitch);
        ctx.waitTicks(6);
    }

    private void sounds() {
        listenSounds();
        board("Hub");
        tab("Area: Hub");
        server("gamemode survival @a");
        server("tp @a 0.5 -60 0.5 0 25");
        ctx.runOnClient(mc -> {
            options(0);
            cfg().soundVolumes.clear();
            cfg().ownSounds.clear();
        });
        ctx.waitTicks(25);
        played.clear();
        sound("entity.arrow.hit_player", 1);
        check(played.contains("entity.arrow.hit_player") && !played.contains("block.note_block.harp"), "desligado, o som é o do jogo: " + played);
        ctx.runOnClient(mc -> cfg().arrowSound = cfg().etherSound = cfg().etherEarly = cfg().secretSound = true);
        played.clear();
        sound("entity.arrow.hit_player", 1);
        check(played.equals(List.of("block.note_block.harp")), "o som da flecha: " + played);
        // O mesmo som escolhido não chama a si mesmo
        ctx.runOnClient(mc -> cfg().own(com.exemplo.paivapack.core.OwnSound.ARROW).sound = "minecraft:entity.arrow.hit_player");
        played.clear();
        sound("entity.arrow.hit_player", 1);
        check(played.equals(List.of("entity.arrow.hit_player")), "trocar um som por ele mesmo: " + played);
        played.clear();
        sound("entity.ender_dragon.hurt", 1);
        check(played.equals(List.of("entity.ender_dragon.hurt")), "outro tom não é o Etherwarp: " + played);
        played.clear();
        sound("entity.ender_dragon.hurt", 0.53968257);
        check(played.equals(List.of("entity.experience_orb.pickup")), "o som do Etherwarp: " + played);
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(0, tagged(real(Items.DIAMOND_SHOVEL, "Aspect of the Void", "ASPECT_OF_THE_VOID", 1), t -> t.putInt("ethermerge", 1))));
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
        ctx.waitTicks(5);
        ctx.getInput().holdKey(o -> o.keyShift);
        ctx.waitTicks(5);
        played.clear();
        ctx.getInput().pressKey(o -> o.keyUse);
        ctx.waitTicks(2);
        check(played.stream().filter(p -> p.equals("entity.experience_orb.pickup")).count() == 1, "o som devia sair no clique, uma vez: " + played);
        sound("entity.ender_dragon.hurt", 0.53968257);
        check(played.stream().filter(p -> p.equals("entity.experience_orb.pickup")).count() == 1 && !played.contains("entity.ender_dragon.hurt"), "a resposta do servidor não toca de novo: " + played);
        ctx.getInput().releaseKey(o -> o.keyShift);
        ctx.waitTicks(3);
        // O contador de secrets
        tab("Dungeon: Catacombs");
        board("The Catacombs (F7)", "Cleared: 50% (150)");
        ctx.waitTicks(25);
        for (int i = 0; i < 6; i++) {
            bar("100/100❤     1/5 Secrets     50/50✎ Mana");
            ctx.waitTicks(5);
        }
        played.clear();
        bar("100/100❤     2/5 Secrets     50/50✎ Mana");
        check(played.contains("block.note_block.pling"), "o som do secret: " + played);
        played.clear();
        bar("100/100❤     2/5 Secrets     50/50✎ Mana");
        check(!played.contains("block.note_block.pling"), "o mesmo número tocou de novo: " + played);
        ctx.runOnClient(mc -> cfg().monoSound = true);
        sound("block.anvil.land", 1);
        ctx.runOnClient(mc -> cfg().monoSound = false);
        ctx.waitTicks(5);

        command("/sons");
        settle(700);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.hud.SoundScreen), "/sons não abriu");
        List<String> recent = ctx.computeOnClient(mc -> ((com.exemplo.paivapack.hud.SoundScreen) mc.gui.screen()).shown());
        check(recent.getFirst().equals("minecraft:block.anvil.land"), "o último som devia ser o primeiro: " + recent);
        shots("sons");
        double[] at = ctx.computeOnClient(mc -> ((InkScreen) mc.gui.screen()).spot("volume:minecraft:block.anvil.land"));
        check(at != null, "o controle do primeiro som não está à vista");
        double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        ctx.getInput().setCursorPos(at[0] * gui - 400, at[1] * gui); // longe: fora do controle nada muda
        ctx.waitTicks(2);
        ctx.getInput().setCursorPos(at[0] * gui, at[1] * gui);
        ctx.waitTicks(2);
        ctx.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(2);
        ctx.getInput().setCursorPos(at[0] * gui - 500, at[1] * gui); // arrastar até passar do começo é mudo
        ctx.waitTicks(2);
        ctx.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(2);
        check(is(mc -> cfg().soundVolumes.getOrDefault("minecraft:block.anvil.land", 1.0) == 0), "arrastar até o fim devia deixar mudo: " + cfg().soundVolumes);
        tap("tab:all");
        check(ctx.computeOnClient(mc -> ((com.exemplo.paivapack.hud.SoundScreen) mc.gui.screen()).shown()).size() > 1000, "a lista inteira");
        adjust("ETHERWARP:pick", 0.5);
        tap("search");
        ctx.getInput().typeChars("anvil land");
        settle(400);
        shots("sons-escolha");
        tap("sound:minecraft:block.anvil.land");
        check(is(mc -> cfg().own(com.exemplo.paivapack.core.OwnSound.ETHERWARP).sound.equals("minecraft:block.anvil.land")), "o som escolhido na lista não ficou");
        adjust("ETHERWARP:volume", 0.25);
        check(is(mc -> cfg().own(com.exemplo.paivapack.core.OwnSound.ETHERWARP).volume == 0.5), "o volume do som escolhido: " + cfg().own(com.exemplo.paivapack.core.OwnSound.ETHERWARP).volume);
        esc();
        if (!is(mc -> mc.gui.screen() == null)) esc();
        played.clear();
        sound("block.anvil.land", 1);
        ctx.runOnClient(mc -> {
            check(com.exemplo.paivapack.world.OwnSounds.volume(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.ANVIL_LAND, 1), 1) == 0, "mudo devia zerar o volume");
            cfg().soundVolumes.clear();
            cfg().ownSounds.clear();
        });
        ok("sons");
    }

    private void partyPanel() {
        board("Hub");
        tab("Area: Hub");
        ctx.runOnClient(mc -> {
            options(0);
            cfg().partyPanel = cfg().hourPanel = cfg().hourSeconds = cfg().clicksPanel = true;
        });
        server("gamemode survival @a");
        server("tp @a 0.5 -60 0.5 0 60");
        ctx.waitTicks(25);
        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        tell("You left the party.");
        check(rows("grupo").equals("[]"), "sem grupo, sem painel: " + rows("grupo"));
        tell("[VIP] Ana joined the party.");
        row("grupo", me, "líder");
        row("grupo", "Pessoas", "2");
        tell("[MVP+] " + me + " invited Beto to the party! They have 60 seconds to accept.");
        row("grupo", "Beto", "convite");
        tell("The party was transferred to [VIP] Ana by " + me);
        row("grupo", "Ana", "líder");
        tell("[VIP] Ana has disconnected, they have 5 minutes to rejoin before they are removed from the party.");
        row("grupo", "Ana", "caiu");
        String hour = rows("relogio");
        check(hour.matches(".*\\d\\d:\\d\\d:\\d\\d.*"), "o relógio com segundos: " + hour);
        ctx.runOnClient(mc -> cfg().hourTwelve = true);
        ctx.waitTicks(25);
        check(rows("relogio").matches(".*\\d{1,2}:\\d\\d:\\d\\d [AP]M.*"), "o relógio de 12 horas: " + rows("relogio"));
        for (int i = 0; i < 5; i++) {
            ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            ctx.waitTick();
        }
        shows("cliques", "5  |  0");
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        shots("grupo-e-relogio");
        tell("You left the party.");
        ctx.waitTicks(20);
        check(rows("grupo").equals("[]"), "o painel ficou depois do fim do grupo: " + rows("grupo"));
        ok("grupo, relógio e cliques");
    }

    /** Um jogador em cima da câmera fica como um companheiro invisível, sem armadura; um NPC e quem está longe não mudam. */
    private void fade() {
        board("Hub");
        tab("Area: Hub");
        server("tp @a 0.5 -60 0.5 0 0");
        ctx.runOnClient(mc -> {
            options(0);
            cfg().fadePlayers = true;
        });
        ctx.waitTicks(25);
        List<String> got = ctx.computeOnClient(mc -> {
            List<String> all = new ArrayList<>();
            Object[][] people = {{"Perto", 0x4000L, 2.0}, {"Longe", 0x4000L, 9.0}, {"Boneco", 0x2000L, 2.0}};
            for (Object[] p : people) {
                var body = new net.minecraft.client.player.RemotePlayer(mc.level, new GameProfile(new UUID((long) p[1], 0x8000000000000021L), (String) p[0]));
                body.setId(-9100 - all.size());
                body.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ() + (double) p[2]);
                body.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                var state = (net.minecraft.client.renderer.entity.state.AvatarRenderState) mc.getEntityRenderDispatcher().extractEntity(body, 1);
                all.add(p[0] + ":" + state.isInvisible + ":" + state.isInvisibleToPlayer + ":" + state.chestEquipment.isEmpty());
            }
            return all;
        });
        check(got.equals(List.of("Perto:true:false:true", "Longe:false:false:false", "Boneco:false:false:false")), "jogadores transparentes: " + got);
        ok("jogadores transparentes");
    }

    private void petWheel() {
        board("Hub");
        tab("Area: Hub");
        ctx.runOnClient(mc -> {
            options(0);
            cfg().petWheel = true;
        });
        ctx.waitTicks(25);
        Map<Integer, ItemStack> pets = new java.util.HashMap<>();
        String[] names = {"Golden Dragon", "Ender Dragon", "Scatha", "Black Cat", "Blue Whale", "Lion", "Tiger", "Wither Skeleton", "Bal", "Bee", "Rabbit"};
        for (int i = 0; i < names.length; i++) {
            pets.put(10 + i + i / 7 * 2, lore(named(i % 2 == 0 ? Items.DRAGON_HEAD : Items.PLAYER_HEAD, "[Lvl " + (100 - i) + "] " + names[i]), "Held Item: Minos Relic", "", i == 2 ? "Click to despawn!" : "Left-click to summon!"));
        }
        pets.put(53, named(Items.ARROW, "Next Page"));
        openChest("(1/2) Pets", pets);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.inventory.PetWheel), "a roda não abriu: " + ctx.computeOnClient(mc -> "" + mc.gui.screen()));
        List<String> shown = ctx.computeOnClient(mc -> ((com.exemplo.paivapack.inventory.PetWheel) mc.gui.screen()).names());
        check(shown.size() == 9 && shown.getFirst().equals("[Lvl 100] Golden Dragon"), "os pets da roda: " + shown);
        settle(500);
        shots("pets-roda");
        double[] middle = ctx.computeOnClient(mc -> new double[] {mc.getWindow().getWidth() / 2.0, mc.getWindow().getHeight() / 2.0});
        ctx.getInput().setCursorPos(middle[0] + 5, middle[1] - middle[1] * 0.7);
        settle(400);
        shots("pets-roda-mira");
        ctx.getInput().scroll(0, -1);
        ctx.waitTicks(4);
        check(ctx.computeOnClient(mc -> ((com.exemplo.paivapack.inventory.PetWheel) mc.gui.screen()).names()).equals(List.of("[Lvl 91] Bee", "[Lvl 90] Rabbit")), "a segunda volta");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_2);
        ctx.waitTicks(5);
        check(is(mc -> mc.player.containerMenu.getCarried().getHoverName().getString().contains("Rabbit")), "a tecla 2 não clicou no Rabbit: " + ctx.computeOnClient(mc -> mc.player.containerMenu.getCarried().getHoverName().getString()));
        esc();
        ctx.waitTicks(5);
        check(is(mc -> mc.gui.screen() == null && mc.player.containerMenu == mc.player.inventoryMenu), "sair da roda não fechou o menu");
        openChest("Pets", pets);
        float[] size = ctx.computeOnClient(mc -> new float[] {mc.getWindow().getWidth(), mc.getWindow().getHeight()});
        click(size[0] - 60, size[1] - 32);
        ctx.waitTicks(5);
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen && mc.player.containerMenu != mc.player.inventoryMenu), "o menu normal não abriu: " + ctx.computeOnClient(mc -> "" + mc.gui.screen()));
        esc();
        ctx.waitTicks(5);
        openChest("Pets", pets);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.inventory.PetWheel), "na próxima vez, a roda volta");
        esc();
        openChest("Large Chest", pets);
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen), "a roda abriu em um baú comum");
        esc();
        ok("pets em roda");
    }

    private void goodItems() {
        board("Hub");
        tab("Area: Hub");
        server("clear @a");
        server("gamemode survival @a");
        world.getServer().runOnServer(s -> {
            var bag = s.getPlayerList().getPlayers().getFirst().getInventory();
            bag.setItem(0, tagged(real(Items.IRON_SWORD, "Livid Dagger", "LIVID_DAGGER", 1), t -> t.putInt("upgrade_level", 5)));
            bag.setItem(1, tagged(real(Items.IRON_SWORD, "Aspect of the End", "ASPECT_OF_THE_END", 1), t -> t.putInt("rarity_upgrades", 1)));
            bag.setItem(2, real(Items.IRON_SWORD, "Rogue Sword", "ROGUE_SWORD", 1));
        });
        ctx.runOnClient(mc -> {
            options(0);
            cfg().protectedItems.clear();
            cfg().protectItems = cfg().protectStars = true;
            mc.player.getInventory().setSelectedSlot(0);
        });
        ctx.waitTicks(25);
        ctx.getInput().pressKey(o -> o.keyDrop);
        ctx.waitTicks(5);
        check(held(0), "o item com estrela caiu");
        alert("Protegido: Livid Dagger");
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(2));
        ctx.waitTicks(3);
        ctx.getInput().pressKey(o -> o.keyDrop);
        ctx.waitTicks(5);
        check(!held(2), "um item comum devia cair");
        chest("Salvage Items", Map.of(31, named(Items.ANVIL, "Salvage Items")));
        hover(81);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "o item com estrela foi para o desmonte");
        hover(82);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        check(is(mc -> !mc.player.containerMenu.getCarried().isEmpty()), "o recombobulado, com a opção desligada, devia passar");
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        ctx.runOnClient(mc -> cfg().protectRecomb = true);
        hover(82);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "o recombobulado foi para o desmonte");
        esc();
        chest("Create BIN Auction", Map.of(13, named(Items.GLASS, "Click an item")));
        hover(81);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        check(is(mc -> !mc.player.containerMenu.getCarried().isEmpty()), "vender na AH um item com estrela é o normal");
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        esc();
        server("clear @a");
        ok("proteção de estrelas e recombobulados");
    }

    private void auctionPrice() {
        board("Hub");
        tab("Area: Hub");
        ctx.runOnClient(mc -> {
            options(0);
            cfg().signAuction = true;
            cfg().signAuctionFill = true;
            Market.set(Prices.parse("{\"products\":{}}", "{\"HYPERION\":900000000}", "{\"HYPERION\":912345678.4}"));
        });
        platform(60, 74, 60, 30);
        server("setblock 60 74 62 oak_sign");
        ctx.waitTicks(25);
        chest("Create BIN Auction", Map.of(13, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), 31, named(Items.GOLD_INGOT, "Item price: 500 coins")));
        esc();
        openSign("", "^^^^^^^^^^^^^^^", "Your auction", "starting bid");
        settle(300);
        check(signLine(0).equals("899999999"), "a placa não abriu com 1 a menos que o menor: " + signLine(0));
        ctx.getInput().typeChars("7");
        ctx.waitTicks(2);
        check(signLine(0).equals("7"), "digitar não trocou o preço: " + signLine(0));
        press(GLFW.GLFW_KEY_BACKSPACE);
        settle(200);
        check(signLine(0).isEmpty(), "o preço voltou depois de apagado: " + signLine(0));
        esc();
        ctx.runOnClient(mc -> cfg().signAuctionFill = false);
        openSign("", "^^^^^^^^^^^^^^^", "Your auction", "starting bid");
        settle(200);
        check(signLine(0).isEmpty(), "desligado e mesmo assim escreveu: " + signLine(0));
        esc();
        ctx.runOnClient(mc -> cfg().signAuctionFill = true);
        openSign("300", "^^^^^^^^^^^^^^^", "Your auction", "starting bid");
        settle(200);
        check(signLine(0).equals("300"), "trocou o que já estava escrito: " + signLine(0));
        esc();
        chest("Create Auction", Map.of(13, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1)));
        esc();
        openSign("", "^^^^^^^^^^^^^^^", "Your auction", "starting bid");
        settle(200);
        check(signLine(0).isEmpty(), "escreveu em um leilão com lances: " + signLine(0));
        esc();
        chest("Create BIN Auction", Map.of(13, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), 31, named(Items.GOLD_INGOT, "Item price: 500 coins")));
        esc();
        openSign("", "^^^^^^^^^^^^^^^", "Your auction", "starting bid");
        settle(200);
        shots("placa-leilao");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        var sign = ctx.computeOnClient(mc -> (com.exemplo.paivapack.hud.SignText) mc.gui.screen());
        press(GLFW.GLFW_KEY_TAB);
        check(signLine(0).equals("fechada"), "escolher o preço não fechou a placa");
        String line = ctx.computeOnClient(mc -> sign.paivapack$line(0));
        check(line.equals("899999999"), "um a menos que o menor: " + line);
        openSign("", "^^^^^^^^^^^^^^^", "Your auction", "starting bid");
        var again = ctx.computeOnClient(mc -> (com.exemplo.paivapack.hud.SignText) mc.gui.screen());
        for (int i = 0; i < 3; i++) press(GLFW.GLFW_KEY_DOWN);
        press(GLFW.GLFW_KEY_ENTER);
        line = ctx.computeOnClient(mc -> again.paivapack$line(0));
        check(line.equals("912345678"), "a média de 3 dias: " + line);
        pricedByLikes();
        server("gamemode survival @a");
        server("tp @a 0.5 -60 0.5 0 10");
        ok("preço do leilão");
    }

    /** Item com melhorias e pet: o preço do item limpo daria prejuízo. */
    private void pricedByLikes() {
        var before = com.exemplo.paivapack.inventory.CoflPrices.source;
        List<String> asked = java.util.Collections.synchronizedList(new ArrayList<>());
        String[] answer = {""};
        ctx.runOnClient(mc -> {
            cfg().coflPrices = true;
            Market.set(Prices.parse("{\"products\":{}}", "{\"HYPERION\":900000000,\"RECOMBOBULATOR_3000\":100000000,\"PET-TIGER-LEGENDARY\":5000000}"));
            com.exemplo.paivapack.inventory.CoflPrices.source = url -> {
                asked.add(url);
                return answer[0];
            };
        });
        String listing = "{\"startingBid\":%d,\"tag\":\"HYPERION\",\"itemName\":\"%s\",\"auctioneerId\":\"x\",\"enchantments\":[],\"reforge\":\"None\",\"tier\":\"MYTHIC\",\"flatNbt\":{%s}}";
        answer[0] = "[" + listing.formatted(901_000_000, "Hyperion", "") + "," + listing.formatted(980_000_000, "Hyperion", "\\\"rarity_upgrades\\\":\\\"1\\\"".replace("\\", "")) + "]";
        server("item replace entity @a hotbar.6 with minecraft:iron_sword[custom_data={id:\"HYPERION\",rarity_upgrades:1}]");
        ctx.waitTicks(10);
        ItemStack rich = ctx.computeOnClient(mc -> mc.player.getInventory().getItem(6).copy());
        chest("Create BIN Auction", Map.of(13, rich));
        ctx.waitTicks(30);
        esc();
        openSign("", "^^^^^^^^^^^^^^^", "Your auction", "starting bid");
        settle(400);
        check(signLine(0).equals("979999999"), "1 a menos que o parecido: " + signLine(0) + " " + asked);
        check(asked.stream().anyMatch(u -> u.contains("Recombobulated=true")), "a pergunta: " + asked);
        shots("placa-parecido");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        answer[0] = "[]";
        server("item replace entity @a hotbar.6 with minecraft:bone[custom_name={text:\"[Lvl 100] Tiger\"},custom_data={id:\"PET\",petInfo:'{\"type\":\"TIGER\",\"tier\":\"LEGENDARY\",\"exp\":1}'}]");
        ctx.waitTicks(10);
        ItemStack pet = ctx.computeOnClient(mc -> mc.player.getInventory().getItem(6).copy());
        chest("Create BIN Auction", Map.of(13, pet));
        ctx.waitTicks(30);
        esc();
        openSign("", "^^^^^^^^^^^^^^^", "Your auction", "starting bid");
        settle(400);
        check(signLine(0).isEmpty(), "escreveu o preço de um pet nível 1 em um nível 100: " + signLine(0));
        check(asked.stream().anyMatch(u -> u.contains("PetLevel=100-200")), "a pergunta do pet: " + asked);
        ctx.takeScreenshot("placa-pet");
        esc();
        server("clear @a");
        ctx.runOnClient(mc -> com.exemplo.paivapack.inventory.CoflPrices.source = before);
        ok("preço pelos parecidos");
    }

    // ---- o que veio por último no andar 7

    private void floor(String floor) {
        tab("Area: Hub"); // sai da dungeon de antes
        board("Hub");
        ctx.waitTicks(25);
        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        tab("Dungeon: Catacombs", "Team Deaths: 0", " Completed Rooms: 18", "[300] " + me + " (Archer L)", "[210] Ana (Healer XL)");
        board("The Catacombs (" + floor + ")", "Cleared: 100% (300)");
        ctx.waitTicks(25);
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        ctx.waitTicks(10);
        noPanels();
    }

    /** As barras que o jogo vai desenhar no topo. */
    private String bars() {
        return ctx.computeOnClient(mc -> String.join(", ", com.exemplo.paivapack.world.BossBars.alive(((com.exemplo.paivapack.mixin.BossBarAccessor) mc.gui.hud.getBossOverlay()).paivapack$events().values()).stream().map(b -> b.getName().getString()).toList()));
    }

    private void bossNumbers() {
        ctx.runOnClient(mc -> options(1));
        floor("F7");
        String[][] all = {{"Maxor", "50M/100M"}, {"Storm", "200M/400M"}, {"The Watcher", "8/15"}, {"Desconhecido", ""}};
        ctx.runOnClient(mc -> cfg().bossBarHealth = true);
        for (String[] one : all) {
            String text = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.BossBars.name(Component.literal(one[0]), Component.literal(one[0]), 0.5F).getString());
            check(text.equals(one[1].isEmpty() ? one[0] : one[0] + "  " + one[1]), "a vida na barra: " + text);
        }
        server("bossbar add paiva:boss \"Maxor\"");
        server("bossbar set paiva:boss players @a");
        server("bossbar set paiva:boss value 50");
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        shots("barra-do-boss");
        server("bossbar remove paiva:boss");
        ok("vida na barra do boss");
        // A barra que o servidor esqueceu na tela
        server("bossbar add paiva:drag \"Strong Dragon\"");
        server("bossbar set paiva:drag players @a");
        server("bossbar set paiva:drag value 7");
        server("bossbar add paiva:meta \"Objetivo\"");
        server("bossbar set paiva:meta players @a");
        ctx.waitTicks(10);
        check(bars().equals("Strong Dragon, Objetivo"), "antes: " + bars());
        shots("barra-dragao-vivo");
        tell("[MVP+] Bia: STRONG DRAGON DOWN!");
        ctx.waitTicks(5);
        check(bars().equals("Strong Dragon, Objetivo"), "a fala de um jogador tirou a barra: " + bars());
        tell("                    STRONG DRAGON DOWN!");
        ctx.waitTicks(5);
        check(bars().equals("Objetivo"), "o dragão morreu e a barra ficou: " + bars());
        shots("barra-dragao-morto");
        ctx.runOnClient(mc -> cfg().deadBossBar = false);
        check(bars().equals("Strong Dragon, Objetivo"), "desligada, não mexe: " + bars());
        ctx.runOnClient(mc -> cfg().deadBossBar = true);
        server("bossbar set paiva:drag value 100");
        ctx.waitTicks(10);
        check(bars().equals("Strong Dragon, Objetivo"), "o próximo dragão na mesma barra: " + bars());
        server("bossbar set paiva:drag value 0");
        for (int i = 0; i < 60 && !bars().equals("Objetivo"); i++) ctx.waitTicks(2);
        check(bars().equals("Objetivo"), "vazia há 3 segundos: " + bars());
        server("bossbar remove paiva:drag");
        server("bossbar remove paiva:meta");
        ctx.waitTicks(5);
        ok("barra do boss morto");
    }

    private void partyTells() {
        ctx.runOnClient(mc -> {
            options(1);
            cfg().scoreTell = cfg().mimicTell = cfg().melodyTell = cfg().melodyShow = cfg().simonTell = cfg().simonAlert = cfg().leapTell = cfg().leapHide = cfg().leapDoor = true;
        });
        floor("F7");
        sent.clear();
        tell("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
        ctx.waitTicks(10);
        tell("Party > [MVP+] Ana: melody 3/4");
        ctx.waitTicks(4);
        String next = ctx.computeOnClient(mc -> "" + com.exemplo.paivapack.hud.Countdown.shown());
        check(next.contains("Melody de Ana") && next.contains("3/4"), "o Melody dos outros: " + next);
        Map<Integer, ItemStack> panes = new java.util.HashMap<>();
        for (int r = 0; r < 4; r++) panes.put(16 + 9 * r, new ItemStack(r == 0 ? Items.DYED_TERRACOTTA.lime() : Items.DYED_TERRACOTTA.red()));
        openChest("Click the button on time!", panes);
        check(sent.contains("pc Melody 0/4"), "o começo do Melody: " + sent);
        Map<Integer, ItemStack> second = new java.util.HashMap<>(panes);
        second.put(16, new ItemStack(Items.DYED_TERRACOTTA.red()));
        second.put(25, new ItemStack(Items.DYED_TERRACOTTA.lime()));
        openChest("Click the button on time!", second);
        check(sent.contains("pc Melody 1/4"), "a segunda linha do Melody: " + sent);
        check(sent.stream().filter(c -> c.equals("pc Melody 0/4")).count() == 1, "contou a mesma linha duas vezes: " + sent);
        esc();
        // Quem pula conta, e os outros somem por um instante
        sent.clear();
        tell("Ana opened a WITHER door!");
        Map<Integer, ItemStack> heads = Map.of(11, named(Items.PLAYER_HEAD, "Ana"));
        openChest("Spirit Leap", heads);
        settle(400);
        shots("pulo-porta");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_1);
        ctx.waitTicks(4);
        check(sent.contains("pc Pulando para Ana"), "contar o pulo: " + sent);
        check(is(mc -> com.exemplo.paivapack.inventory.LeapMenu.hides(new net.minecraft.client.player.RemotePlayer(mc.level, new GameProfile(new UUID(0x4000, 0x8000000000000031L), "Bia")))), "depois do pulo, os outros deviam sumir");
        ctx.runOnClient(mc -> mc.player.closeContainer());
        ctx.waitTicks(5);
        // Simon Says que para no meio
        sent.clear();
        tell("[BOSS] Storm: I should have known that I stood no chance.");
        for (String c : new String[] {"gamemode spectator @a", "tp @a 107.5 121 93.5 -90 0"}) server(c);
        ctx.waitTicks(30);
        server("fill 111 120 92 111 123 95 obsidian");
        server("fill 110 120 92 110 123 95 stone_button[face=wall,facing=west]");
        ctx.waitTicks(10);
        server("setblock 111 121 93 sea_lantern");
        ctx.waitTicks(4);
        server("fill 110 120 92 110 123 95 air");
        server("setblock 111 121 93 obsidian");
        for (int i = 0; i < 40 && sent.isEmpty(); i++) ctx.waitTicks(5);
        check(sent.stream().anyMatch(c -> c.startsWith("pc Simon Says")), "o Simon que quebrou: " + sent + " " + ctx.computeOnClient(mc -> Alerts.last()));
        ok("avisos ao grupo");
    }

    /** O clique que é erro com certeza não sai; agachado ou com Shift, sai. */
    private void wrongClicks() {
        ctx.runOnClient(mc -> {
            options(1);
            cfg().wrongTerminal = cfg().wrongDevice = cfg().wrongPuzzle = true;
        });
        server("gamemode survival @a"); // no modo espectador o jogo não deixa clicar
        server("tp @a 0.5 -60 0.5 0 0");
        floor("F7");
        tell("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
        ctx.waitTicks(10);
        chest("Click in order!", Map.of(10, new ItemStack(Items.STAINED_GLASS_PANE.red(), 1), 11, new ItemStack(Items.STAINED_GLASS_PANE.red(), 2)));
        hover(11);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "o 2 antes do 1 devia ser segurado");
        hover(10);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        check(is(mc -> !mc.player.containerMenu.getCarried().isEmpty()), "o clique certo foi segurado");
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
        esc();
        for (String c : new String[] {"gamemode spectator @a", "tp @a 107.5 121 93.5 -90 0"}) server(c);
        ctx.waitTicks(30);
        server("fill 111 120 92 111 123 95 obsidian");
        server("fill 110 120 92 110 123 95 air");
        ctx.waitTicks(6);
        for (String at : new String[] {"111 121 93", "111 122 94"}) {
            server("setblock " + at + " sea_lantern");
            ctx.waitTicks(6);
            server("setblock " + at + " obsidian");
            ctx.waitTicks(6);
        }
        server("fill 110 120 92 110 123 95 stone_button[face=wall,facing=west]");
        ctx.waitTicks(6);
        check(stops(110, 122, 94), "o segundo botão antes do primeiro devia ser segurado");
        check(!stops(110, 121, 93), "o primeiro botão foi segurado");
        check(!stops(110, 122, 94), "depois do primeiro, o segundo é o certo");
        ok("trava de clique errado");
    }

    /** O mod segura o clique neste bloco? Pergunta a quem escuta o clique, sem mandar nada ao servidor. */
    private boolean stops(int x, int y, int z) {
        return ctx.computeOnClient(mc -> {
            var at = new net.minecraft.core.BlockPos(x, y, z);
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), net.minecraft.core.Direction.WEST, at, false);
            return net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(mc.player, mc.level, net.minecraft.world.InteractionHand.MAIN_HAND, hit)
                    == net.minecraft.world.InteractionResult.FAIL;
        });
    }

    /** Para onde mirar depois do alvo aceso, e o portão da seção. */
    private void targetsAndGate() {
        ctx.runOnClient(mc -> {
            options(1);
            cfg().targetGuess = cfg().gateMark = true;
        });
        server("time set noon");
        floor("F7");
        tell("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
        for (String c : new String[] {"gamemode spectator @a", "tp @a 63.5 127 36.5 -10 0"}) server(c);
        ctx.waitTicks(30);
        server("fill 64 126 50 68 130 50 blue_terracotta");
        server("setblock 63 126 35 stone");
        server("setblock 63 127 35 light_weighted_pressure_plate[power=1]");
        server("setblock 68 130 50 emerald_block");
        ctx.waitTicks(8);
        seen("alvo-seguinte", 0xFFD58A, 40);
        server("setblock 63 127 35 air");
        ctx.runOnClient(mc -> cfg().targetGuess = false);
        tell("[BOSS] Goldor: Who dares trespass into my domain?");
        server("tp @a 100.5 120 100.5 0 0");
        ctx.waitTicks(30);
        server("fill 95 114 123 106 134 123 cracked_stone_bricks");
        seen("portao", 0xFFD58A, 100);
        server("fill 95 114 123 106 134 123 air");
        ctx.waitTicks(10);
        int gone = pixels("portao-aberto", 0xFFD58A);
        check(gone < 60, "o portão continua marcado depois de cair: " + gone);
        ok("alvo seguinte e portão");
    }

    private void spirit() {
        ctx.runOnClient(mc -> {
            options(1);
            cfg().spiritMarks = true;
        });
        server("kill @e[type=!player]");
        server("time set noon");
        server("gamemode spectator @a");
        server("fill -12 -61 -4 12 -61 20 stone");
        server("tp @a 0.5 -58 0.5 0 10");
        floor("F4");
        tell("[BOSS] Thorn: Welcome Adventurers! I am Thorn, the Spirit! And host of the Vegan Trials!");
        ctx.waitTicks(10);
        check(is(mc -> Dungeon.run().inBoss()), "não entrou no boss do F4: " + ctx.computeOnClient(mc -> Dungeon.run().phase()));
        server("summon ghast 0 -58 14 {NoAI:1b,Silent:1b}");
        server("summon armor_stand -5 -60 7 {Invisible:1b,NoGravity:1b,equipment:{mainhand:{id:\"minecraft:bow\",components:{\"minecraft:custom_name\":\"Bow\"}}}}");
        int thorn = ctx.computeOnClient(mc -> com.exemplo.paivapack.core.MarkStyle.Kind.THORN.sample);
        int bow = ctx.computeOnClient(mc -> com.exemplo.paivapack.core.MarkStyle.Kind.SPIRIT_BOW.sample);
        seen("thorn", thorn, 60);
        seen("spirit-bow", bow, 20);
        server("fill -8 -60 4 8 -45 4 stone");
        ctx.waitTicks(20);
        int hidden = pixels("thorn-atras", thorn);
        check(hidden < 60, "sem a opção de ver através, a parede tapa o Thorn: " + hidden);
        server("fill -8 -60 4 8 -45 4 air");
        server("kill @e[type=!player]");
        ok("Thorn e o arco");
    }

    private void dragons() {
        ctx.runOnClient(mc -> {
            options(1);
            cfg().dragonTarget = cfg().dragonLine = cfg().dragonHealth = cfg().dragonAreas = cfg().dragonReport = true;
        });
        server("time set noon");
        server("gamemode spectator @a");
        floor("M7");
        tell("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
        tell("[BOSS] Wither King: You... again?");
        server("tp @a 54.5 30 95.5 90 25");
        ctx.waitTicks(30);
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        // As chamas de onde o dragão vermelho nasce
        for (int i = 0; i < 6; i++) {
            server("particle minecraft:flame 27.5 16 59.5 1 1 1 0 20 force");
            ctx.waitTicks(2);
        }
        check(rows("dragoes").contains("Power"), "o painel dos dragões: " + rows("dragoes"));
        alert("Vá no Power");
        shots("dragoes");
        server("summon ender_dragon 27 16 59 {Silent:1b,NoAI:1b}");
        ctx.waitTicks(30);
        shots("dragao-vivo");
        server("data merge entity @e[type=ender_dragon,limit=1] {Health:0f}"); // o /kill o apaga sem ele morrer
        ctx.waitTicks(30);
        List<String> chat = ctx.computeOnClient(mc -> heard(mc));
        check(chat.stream().anyMatch(l -> l.contains("Power  ")), "como foi o dragão: " + chat);
        // Longe demais ele some do mundo, mas o placar da direita ainda diz que ele está vivo
        server("kill @e[type=ender_dragon]");
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        server("summon ender_dragon 84 16 94 {Silent:1b,NoAI:1b}");
        ctx.waitTicks(20);
        board("The Catacombs (M7)", "Ice Dragon 850M");
        ctx.waitTicks(25);
        server("kill @e[type=ender_dragon]");
        ctx.waitTicks(80);
        check(ctx.computeOnClient(mc -> heard(mc)).stream().noneMatch(l -> l.contains("Ice  ")), "deu como morto um dragão que está no placar");
        board("The Catacombs (M7)", "Cleared: 100% (300)");
        ctx.waitTicks(80);
        check(ctx.computeOnClient(mc -> heard(mc)).stream().anyMatch(l -> l.contains("Ice  ")), "saiu do placar e não contou: " + ctx.computeOnClient(mc -> heard(mc)));
        server("kill @e[type=!player]");
        ok("dragões do M7");
    }

    /** O bloco do mundo não muda; só o desenho vira vidro. */
    private void glass() {
        ctx.runOnClient(mc -> {
            options(1);
            cfg().glassDoors = cfg().glassPillars = true;
        });
        floor("F7");
        ctx.waitTicks(10);
        var coal = net.minecraft.world.level.block.Blocks.COAL_BLOCK.defaultBlockState();
        var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        boolean door = is(mc -> com.exemplo.paivapack.world.Glass.of(-169, 70, -185, coal) != coal);
        check(door == com.exemplo.paivapack.core.Edition.FULL, "a porta de vidro existe só na Completa: " + door);
        check(is(mc -> com.exemplo.paivapack.world.Glass.of(-169, 70, -185, stone) == stone && com.exemplo.paivapack.world.Glass.of(-169, 90, -185, coal) == coal), "só a porta muda");
        tell("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
        ctx.waitTicks(10);
        var diorite = net.minecraft.world.level.block.Blocks.DIORITE.defaultBlockState();
        boolean pillar = is(mc -> com.exemplo.paivapack.world.Glass.of(46, 180, 41, diorite) != diorite);
        check(pillar == com.exemplo.paivapack.core.Edition.FULL, "o pilar de vidro existe só na Completa: " + pillar);
        ctx.runOnClient(mc -> cfg().glassDoors = cfg().glassPillars = false);
        ctx.waitTicks(3);
        check(is(mc -> com.exemplo.paivapack.world.Glass.of(46, 180, 41, diorite) == diorite), "desligado, o pilar volta");
        boolean reveals = is(mc -> {
            cfg().hiddenMobs = true;
            var assassin = new net.minecraft.client.player.RemotePlayer(mc.level, new GameProfile(new UUID(0x2000, 0x8000000000000041L), "Shadow Assassin"));
            assassin.setInvisible(true);
            var person = new net.minecraft.client.player.RemotePlayer(mc.level, new GameProfile(new UUID(0x4000, 0x8000000000000042L), "Gente"));
            person.setInvisible(true);
            check(!com.exemplo.paivapack.world.StarredMobs.reveals(person), "uma pessoa invisível não pode aparecer");
            return com.exemplo.paivapack.world.StarredMobs.reveals(assassin);
        });
        System.out.println("[TESTE] revela invisíveis nesta edição: " + reveals);
        check(reveals == com.exemplo.paivapack.core.Edition.FULL, "revelar invisíveis existe só na Completa: " + reveals);
        ok("vidro e invisíveis");
    }

    /** Clica em algo da folha de ajustes. @param part onde, da esquerda (0) para a direita (1) */
    private void adjust(String name, double part) {
        ctx.runOnClient(mc -> sheet(mc).reveal(name));
        ctx.waitTicks(3);
        float[] at = ctx.computeOnClient(mc -> sheet(mc).spot(name));
        check(at != null, "a folha não tem: " + name);
        ctx.getInput().setCursorPos(at[0] + at[2] * part, at[1] + at[3] / 2);
        ctx.waitTick();
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
    }

    private void click(float x, float y) {
        ctx.getInput().setCursorPos(x, y);
        ctx.waitTick();
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
    }

    /** Renomear item: o nome muda na descrição e na barra, e as contas seguem com o de verdade. */
    private void rename() {
        board("Hub");
        server("clear @a");
        ctx.waitTicks(25);
        world.getServer().runOnServer(s -> {
            var bag = s.getPlayerList().getPlayers().getFirst().getInventory();
            var gold = own("x", "HYPERION", "renome-1");
            gold.set(DataComponents.CUSTOM_NAME, Component.literal("Heroic Hyperion").withColor(0xFFAA00).withStyle(st -> st.withItalic(false)));
            bag.setItem(0, gold);
            bag.setItem(1, own("Juju Shortbow", "JUJU_SHORTBOW", "renome-2"));
            bag.setItem(2, real(Items.COBBLESTONE, "Cobblestone", "COBBLESTONE", 12));
            bag.setItem(20, own("Terminator", "TERMINATOR", "renome-3"));
        });
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
        ctx.waitTicks(10);
        command("/renomear");
        settle(700);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.RenameScreen), "a tela de renomear não abriu");
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("item:2") != null && ((InkScreen) mc.gui.screen()).spot("item:3") == null), "só entram os itens que guardam nome");
        shots("renomear");

        // Escreve no lugar do nome todo; a cor do original continua
        ctx.runOnClient(mc -> mc.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(GLFW.GLFW_KEY_A, 0, GLFW.GLFW_MOD_CONTROL)));
        ctx.getInput().typeChars("Espada do Paiva");
        ctx.waitTicks(3);
        check(title(0).equals("Espada do Paiva"), "o nome na descrição: " + title(0));
        check(ctx.computeOnClient(mc -> cfg().itemNames.get("renome-1")).equals("§#ffaa00Espada do Paiva"), "a cor sumiu: " + ctx.computeOnClient(mc -> cfg().itemNames.get("renome-1")));

        // Só as seis primeiras letras
        ctx.runOnClient(mc -> {
            var screen = mc.gui.screen();
            screen.keyPressed(new net.minecraft.client.input.KeyEvent(GLFW.GLFW_KEY_HOME, 0, 0));
            for (int i = 0; i < 6; i++) screen.keyPressed(new net.minecraft.client.input.KeyEvent(GLFW.GLFW_KEY_RIGHT, 0, GLFW.GLFW_MOD_SHIFT));
        });
        tap("cor:b");
        tap("estilo:1");
        String saved = ctx.computeOnClient(mc -> cfg().itemNames.get("renome-1"));
        check(saved.equals("§#55ffff§lEspada§#ffaa00 do Paiva"), "as letras escolhidas: " + saved);
        settle(200);
        shots("renomear-letras");

        // Clicar no nome tira a escolha, e o degradê vale para tudo
        tap("nome");
        tap("degrade");
        tap("ponta:1");
        tap("cor:d");
        saved = ctx.computeOnClient(mc -> cfg().itemNames.get("renome-1"));
        check(saved.startsWith("§#55ffff") && saved.contains("§#ff55ff") && com.exemplo.paivapack.core.FancyName.read(saved).runs().size() > 10, "o degradê: " + saved);
        tap("codigo:1");
        ctx.runOnClient(mc -> mc.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(GLFW.GLFW_KEY_A, 0, GLFW.GLFW_MOD_CONTROL)));
        ctx.getInput().typeChars("#00FF88");
        ctx.waitTicks(2);
        check(ctx.computeOnClient(mc -> cfg().itemNames.get("renome-1")).contains("§#00ff88"), "a cor escrita: " + ctx.computeOnClient(mc -> cfg().itemNames.get("renome-1")));
        settle(200);
        shots("renomear-degrade");

        // Arrastar em cima do nome escolhe letras
        double[] name = ctx.computeOnClient(mc -> ((InkScreen) mc.gui.screen()).spot("nome"));
        double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        ctx.getInput().setCursorPos(name[0] * gui - 170, name[1] * gui);
        ctx.waitTick();
        ctx.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(2);
        ctx.getInput().setCursorPos(name[0] * gui - 100, name[1] * gui);
        ctx.waitTicks(3);
        ctx.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(2);
        tap("estilo:4");
        String under = ctx.computeOnClient(mc -> cfg().itemNames.get("renome-1"));
        long lines = under.chars().filter(c -> c == 'n').count();
        check(lines > 0 && lines < 12, "arrastar não escolheu letras: " + under);
        esc();

        // O nome que aparece ao trocar de item na barra
        noPanels();
        server("time set midnight");
        ctx.runOnClient(mc -> cfg().itemNames.put("renome-2", "§#00ff00Arco Verde"));
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
        ctx.waitTicks(6);
        int green = pixels("nome-na-barra", 0x00FF00);
        check(green > 30, "o nome novo não apareceu na barra: " + green);
        command("/renomear &dArco &lRosa");
        check(ctx.computeOnClient(mc -> cfg().itemNames.get("renome-2")).equals("§#ff55ffArco §#ff55ff§lRosa"), "pelo comando: " + ctx.computeOnClient(mc -> cfg().itemNames.get("renome-2")));
        check(is(mc -> mc.player.getInventory().getItem(1).getHoverName().getString().equals("Juju Shortbow")), "o nome de verdade mudou");
        ctx.runOnClient(mc -> cfg().renameItems = false);
        check(title(1).equals("Juju Shortbow"), "desligado, o nome é o do jogo: " + title(1));
        ctx.runOnClient(mc -> cfg().renameItems = true);
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(2));
        ctx.waitTicks(3);
        command("/renomear Pedra");
        check(ctx.computeOnClient(mc -> cfg().itemNames.size()) == 2, "material não guarda nome");

        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
        ctx.waitTicks(3);
        command("/renomear");
        settle(300);
        tap("original");
        check(ctx.computeOnClient(mc -> cfg().itemNames.get("renome-2")) == null, "não voltou ao original");
        tap("item:1");
        esc();
        server("clear @a");
        ctx.runOnClient(mc -> cfg().itemNames.clear());
        ctx.waitTicks(10);
        ok("renomear item");
    }

    private String title(int slot) {
        return ctx.computeOnClient(mc -> mc.player.getInventory().getItem(slot)
                .getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, net.minecraft.world.item.TooltipFlag.NORMAL).getFirst().getString());
    }

    /** Clicar em um painel abre tudo dele; "Tamanhos" abre o que vale para o resto. */
    /** A tela do visual de cada marca do mundo. */
    private void marksScreen() {
        ctx.runOnClient(mc -> cfg().marks.clear());
        command("/marcas");
        settle(600);
        check(is(mc -> mc.gui.screen() instanceof MarksScreen), "/marcas não abriu");
        shots("marcas-mobs");
        mark("KEY");
        settle(500);
        shots("marcas-caixa");
        adjust("Grossura da linha", 0.999);
        check(is(mc -> cfg().mark(com.exemplo.paivapack.core.MarkStyle.Kind.KEY).width == 4), "a grossura não mudou");
        adjust("Formato:1", 0.5);
        adjust("Cor", 0.5);
        adjust("Cor:=4", 0.5);
        check(is(mc -> cfg().mark(com.exemplo.paivapack.core.MarkStyle.Kind.KEY).color == 0x9BEFBE), "a cor não mudou");
        settle(300);
        shots("marcas-mudada");
        mark("g1");
        settle(400);
        shots("marcas-portas");
        check(is(mc -> cfg().mark(com.exemplo.paivapack.core.MarkStyle.Kind.WITHER_DOOR).width == 1), "mexer em uma mudou outra");
        mark("g2");
        settle(400);
        shots("marcas-rota");
        adjust("Usar em todas as marcas", 0.5);
        check(is(mc -> cfg().mark(com.exemplo.paivapack.core.MarkStyle.Kind.KEY).width == 1), "usar em todas não levou a grossura");
        mark("reset");
        esc();
        ctx.waitTicks(3);
        check(is(mc -> cfg().marks.isEmpty()), "sobraram marcas guardadas: " + ctx.computeOnClient(mc -> cfg().marks.keySet()));
    }

    private void mark(String name) {
        float[] at = ctx.computeOnClient(mc -> ((MarksScreen) mc.gui.screen()).spot(name));
        check(at != null, "não achei na tela de marcas: " + name);
        click(at[0], at[1]);
        ctx.waitTicks(2);
    }

    private void sheets() {
        marksScreen();
        board("Hub");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> {
            options(1);
            cfg().looks.clear();
            cfg().sizes.clear();
        });
        command("/paineis");
        settle(500);
        float[] fishing = ctx.computeOnClient(mc -> ((HudEditor) mc.gui.screen()).word("FISHING"));
        click(fishing[0], fishing[1]);
        int[] at = ctx.computeOnClient(mc -> Hud.bounds("dourado"));
        click(at[0] + at[2] / 2F, at[1] + at[3] / 2F);
        check(is(mc -> sheet(mc) != null), "clicar no painel não abriu os ajustes");
        settle(500);
        shots("ajustes-painel");
        adjust("Tamanho de tudo", 0.999);
        check(is(mc -> cfg().look("dourado").size == 3), "o tamanho não foi ao máximo: " + ctx.computeOnClient(mc -> cfg().look("dourado").size + " folha " + (sheet(mc) == null ? "fechada" : java.util.Arrays.toString(sheet(mc).spot("Tamanho de tudo")))
                + " mouse " + mc.mouseHandler.xpos() + "," + mc.mouseHandler.ypos() + " janela " + mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight() + " guardados " + cfg().looks.keySet()));
        ctx.takeScreenshot("depois-do-clique");
        int[] big = ctx.computeOnClient(mc -> Hud.bounds("dourado"));
        check(big[3] > at[3] * 1.6, "o painel não cresceu: " + at[3] + " > " + big[3]);
        adjust("Título", 0.5);
        check(is(mc -> !cfg().look("dourado").title), "o título não saiu");
        adjust("Cor dos números", 0.5);
        adjust("Cor dos números:=4", 0.5);
        check(is(mc -> cfg().look("dourado").valueColor == 0x9BEFBE), "a cor não mudou: " + ctx.computeOnClient(mc -> Integer.toHexString(cfg().look("dourado").valueColor)));
        settle(300);
        shots("ajustes-cor");
        adjust("Tamanho das letras", 0.9);
        adjust("Tamanho do título", 0.9);
        adjust("Linha em volta", 0.6);
        adjust("Cor do fundo", 0.5);
        adjust("Cor do fundo:=5", 0.5);
        adjust("Fundo", 0.7);
        check(is(mc -> cfg().look("dourado").letters > 1.4 && cfg().look("dourado").rim > 0.4 && cfg().look("dourado").backColor >= 0), "letras, linha e cor do fundo");
        settle(300);
        shots("ajustes-letras-borda");
        adjust("Voltar ao normal", 0.5);
        check(is(mc -> cfg().look("dourado").size == 1 && cfg().look("dourado").title && cfg().look("dourado").valueColor < 0), "não voltou ao normal");
        adjust("close", 0.5);
        check(is(mc -> sheet(mc) == null), "Fechar não fechou");
        float[] sizes = ctx.computeOnClient(mc -> ((HudEditor) mc.gui.screen()).word("SIZES"));
        click(sizes[0], sizes[1]);
        check(is(mc -> sheet(mc) != null), "a palavra Tamanhos não abriu");
        settle(500);
        shots("ajustes-tamanhos");
        adjust("Letras e linhas", 0.5);
        adjust("Letras e linhas:=9", 0.5);
        adjust("LABELS fade", 0.1);
        check(is(mc -> cfg().tints.size() == 1 && cfg().fade(com.exemplo.paivapack.core.Size.LABELS) < 0.4), "as cores do mod não mudaram");
        settle(300);
        shots("ajustes-cores-do-mod");
        ctx.runOnClient(mc -> {
            cfg().tints.put(com.exemplo.paivapack.core.Tint.GOOD, 0x8FC0FF);
            cfg().menuDark = 0.6;
        });
        ctx.runOnClient(mc -> {
            for (var k : com.exemplo.paivapack.core.Size.values()) cfg().sizes.put(k, 1.5);
        });
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(2);
        esc();
        command("/ps");
        settle(700);
        shots("menu-grande");
        esc();
        command("/corrida");
        settle(700);
        shots("corrida-grande");
        esc();
        chest("Bau", Map.of(10, named(Items.DIAMOND, "Diamante")));
        settle(400);
        shots("bau-grande");
        esc();
        ctx.runOnClient(mc -> {
            cfg().sizes.clear();
            cfg().looks.clear();
            cfg().tints.clear();
            cfg().fades.clear();
            cfg().menuDark = 0.87;
        });
        ok("ajustes dos painéis");
    }

    /** Todas as opções do mapa, as marcas das portas e o que cada um fez na corrida. */
    private void mapOptions() {
        var secrets = new java.util.concurrent.ConcurrentHashMap<String, Integer>();
        String ana = "0000000000004000" + "8000000000000001";
        String bia = "0000000000004000" + "8000000000000002";
        secrets.put(ana, 100);
        secrets.put(bia, 2000);
        com.sun.net.httpserver.HttpServer api;
        try {
            api = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        api.createContext("/v1/rank/", e -> {
            try (e) {
                byte[] body = ("{\"secrets\":" + secrets.getOrDefault(e.getRequestURI().getPath().substring(9), 0) + "}").getBytes(java.nio.charset.StandardCharsets.UTF_8);
                e.sendResponseHeaders(200, body.length);
                e.getResponseBody().write(body);
            }
        });
        api.start();
        String before = ctx.computeOnClient(mc -> {
            com.exemplo.paivapack.world.RunTeam.kept = 0;
            String old = cfg().profileServer;
            cfg().profileServer = "http://127.0.0.1:" + api.getAddress().getPort();
            return old;
        });
        try {
            byte[] map = dungeonMap();
            players(List.of(new GameProfile(new UUID(0x4000, 0x8000000000000001L), "Ana"), new GameProfile(new UUID(0x4000, 0x8000000000000002L), "Bia")));
            tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
            ctx.waitTicks(30);
            roomNews(map);
            freeze();
            doors(); // antes do fim da corrida: depois dele o mapa não vale mais
            team(map, secrets, ana, bia);
            mapSheet();
        } finally {
            api.stop(0);
            ctx.runOnClient(mc -> cfg().profileServer = before);
        }
        ok("mapa configurável, portas e o que cada um fez");
    }

    private void players(List<GameProfile> all) {
        ctx.runOnClient(mc -> {
            List<ClientboundPlayerInfoUpdatePacket.Entry> entries = new ArrayList<>();
            for (GameProfile p : all) entries.add(new ClientboundPlayerInfoUpdatePacket.Entry(p.id(), p, false, 0, GameType.SURVIVAL, null, true, 0, null));
            show(mc, entries);
        });
    }

    /** O aviso de sala: na hora, com o nome e o que falta, e certo ao trocar de sala. */
    private void roomNews(byte[] map) {
        server("tp @a -153.5 74 -160.5 0 20");
        byte[] open = map.clone();
        for (int y = 30; y < 36; y++) for (int x = 30; x < 36; x++) open[y * 128 + x] = 63; // ainda sem o sinal de limpa
        send(open);
        ctx.runOnClient(mc -> cfg().roomAlerts = true);
        server("summon armor_stand -153.5 70 -150.5 {CustomName:'✯ Zombie 100❤',NoGravity:1b,Tags:[\"estrela\"]}");
        bar("100/100❤   3/5 Secrets   50/100✎");
        ctx.waitTicks(20);
        server("kill @e[tag=estrela]");
        ctx.waitTicks(10);
        board("The Catacombs (F7)", "Cleared: 53% (160)");
        for (int i = 0; i < 12 && !is(mc -> Alerts.last().equals("Sala limpa")); i++) ctx.waitTicks(3);
        alert("Sala limpa");
        String under = ctx.computeOnClient(mc -> Alerts.detail());
        check(under.equals("Sala Teste, faltam 2 secrets"), "embaixo de sala limpa: " + under);
        shots("aviso-sala");
        bar("100/100❤   5/5 Secrets   50/100✎");
        ctx.waitTicks(2);
        alert("Segredos completos");
        under = ctx.computeOnClient(mc -> Alerts.detail());
        check(under.equals("Sala Teste, tudo pronto"), "embaixo de segredos completos: " + under);
        shots("aviso-secrets");
        board("The Catacombs (F7)", "Cleared: 50% (150)");
        send(map);
        ctx.waitTicks(25);
    }

    /** O Professor: a contagem no meio da tela, a hora de usar e o gelo. */
    private void freeze() {
        ctx.runOnClient(mc -> cfg().fireFreeze = true);
        tell("[BOSS] The Professor: Oh? You found my Guardians' one weakness?");
        ctx.waitTicks(8);
        String now = beat();
        check(now.startsWith("Fire Freeze em 2."), "a contagem do Professor: " + now);
        shots("gelo-espera");
        for (int i = 0; i < 80 && !beat().endsWith("Use agora"); i++) ctx.waitTick();
        check(beat().equals("Fire Freeze Use agora"), "a hora de usar: " + beat());
        shots("gelo-agora");
        bar("100/100❤     -500 Mana (Fire Freeze)     50/100✎ Mana");
        ctx.waitTicks(3);
        check(beat().startsWith("Congela em 4."), "depois de usar: " + beat());
        for (int i = 0; i < 120 && !beat().isEmpty(); i++) ctx.waitTick();
        alert("Congelou!");
        ctx.waitTicks(15); // o painel é refeito algumas vezes por segundo
        check(rows("gelo").contains("Congelado por"), "o gelo no painel: " + rows("gelo"));
    }

    private static final String[] SHADOWS = {"Hockey", "Arcade", "Smile", "Frog", "Scream", "Crossed", "Purple", "Doctor", "Vendetta"};

    private void shadow(int i, double x, double z) {
        ctx.runOnClient(mc -> {
            var body = new net.minecraft.client.player.RemotePlayer(mc.level, new GameProfile(new UUID(0x2000, 0x8000000000000100L + i), SHADOWS[i] + " Livid"));
            body.setId(991_000 + i);
            body.setPos(x, -60, z);
            mc.level.addEntity(body);
        });
    }

    /** O boss do andar 5: a lã do teto diz qual é o certo, e o jogador nunca fica cego neste teste. */
    private void livid() {
        server("time set midnight");
        server("fill -2 -61 0 8 -61 12 stone");
        server("forceload add 0 32 15 47");
        server("setblock 5 110 42 red_wool");
        server("setblock 5 108 43 red_wool");
        server("tp @a 0.5 -60 0.5 0 10");
        board("The Catacombs (F5)", "Cleared: 100% (300)");
        tab("Dungeon: Catacombs", "Team Deaths: 0", " Completed Rooms: 18", "Puzzles: (0)");
        ctx.waitTicks(25);
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        ctx.waitTicks(25);
        noPanels();
        ctx.runOnClient(mc -> {
            cfg().bossHelp = true;
            cfg().hideLivids = false;
        });
        for (String line : new String[] {"[BOSS] The Watcher: Congratulations, you made it through the Entrance.", "[BOSS] The Watcher: You have proven yourself. You may pass.",
                "[BOSS] Livid: Welcome, you've arrived right on time. I am Livid, the Master of Shadows."}) tell(line);
        ctx.waitTicks(25);
        check(is(mc -> Dungeon.run().inBoss()), "não entrou no boss: " + ctx.computeOnClient(mc -> Dungeon.run().phase()));
        double safe = ctx.computeOnClient(mc -> Hud.rows("boss").stream().filter(x -> x.label().equals("Sem tomar dano")).mapToDouble(x -> Double.parseDouble(x.value())).findFirst().orElse(0));
        check(safe > 12 && safe < 17, "o tempo sem dano, em segundos: " + safe);
        for (int i = 0; i < 9; i++) shadow(i, -3.5 + i, 6.5);
        ctx.waitTicks(20);
        check(!rows("boss").contains("Hockey"), "a lã ainda não mudou, e os falsos acabaram de chegar: " + rows("boss"));
        ctx.waitTicks(70);
        alert("Livid certo: Hockey");
        // A luta de verdade muda a lã
        server("setblock 5 108 43 blue_wool");
        ctx.waitTicks(12);
        alert("Livid certo: Scream");
        check(ctx.computeOnClient(mc -> Alerts.detail()).equals("o azul"), "embaixo do aviso: " + ctx.computeOnClient(mc -> Alerts.detail()));
        check(rows("boss").contains("Scream"), "o certo no painel: " + rows("boss"));
        shots("livid");
        green("livid-marca", 60);
        check(!hidden().contains("Livid"), "sem a opção, ninguém some: " + hidden());
        ctx.runOnClient(mc -> cfg().hideLivids = true);
        ctx.waitTicks(6);
        String gone = hidden();
        check(!gone.contains("Scream") && gone.contains("Hockey Livid") && gone.contains("Vendetta Livid"), "os falsos: " + gone);
        shots("livid-so-o-certo");
        // Ele some e volta com outro corpo
        ctx.runOnClient(mc -> mc.level.removeEntity(991_004, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED));
        ctx.waitTicks(8);
        check(!hidden().contains("Livid"), "sem o certo por perto, nenhum some: " + hidden());
        shadow(4, 2.5, 4.5);
        ctx.waitTicks(8);
        check(hidden().contains("Hockey Livid"), "ele voltou e não foi achado");
        green("livid-voltou", 60);
        for (int i = 0; i < 200 && beat().isEmpty() && rows("boss").contains("Sem tomar dano"); i++) ctx.waitTick();
        check(beat().startsWith("Livid toma dano em"), "a contagem: " + beat() + rows("boss"));
        shots("livid-contagem");
        ctx.runOnClient(mc -> cfg().lividHealth = cfg().lividSpray = true);
        for (int i = 0; i < 200 && !is(mc -> Alerts.last().equals("Ice Spray no Livid!")); i++) ctx.waitTick();
        alert("Ice Spray no Livid!");
        green("livid-vida", 60);
        ctx.runOnClient(mc -> {
            cfg().hideLivids = false;
            for (int i = 0; i < 9; i++) mc.level.removeEntity(991_000 + i, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        });
        ok("Livid");
    }

    private String beat() {
        return ctx.computeOnClient(mc -> String.join(" ", com.exemplo.paivapack.hud.Countdown.shown().stream().map(b -> b.label() + " " + b.value()).toList()));
    }

    private void doors() {
        settle(3600); // "Congelou!" tem a mesma cor
        server("time set midnight"); // o céu de dia tem quase a cor da marca
        server("tp @a -150.5 71 -152.5 -90 0");
        server("fill -138 69 -154 -136 72 -152 coal_block");
        ctx.runOnClient(mc -> {
            cfg().dungeonDoors = cfg().doorRoute = true;
            cfg().runChests = false; // o painel tem o mesmo verde
            cfg().dungeonMap = false; // o mapa usa as mesmas cores
        });
        ctx.runOnClient(mc -> cfg().dungeonDoors = false);
        ctx.waitTicks(25);
        int off = pixels("porta-desligada", 0xC9B8FF);
        check(off < 60, "desligada, a porta tem marca: " + off);
        ctx.runOnClient(mc -> cfg().dungeonDoors = true);
        seen("porta-wither", 0xC9B8FF, 100);
        server("fill -141 69 -156 -141 75 -148 stone");
        behind("porta-atras-da-parede", 0xC9B8FF, 100);
        server("fill -141 69 -156 -141 75 -148 air");
        // A sala ao lado, com um muro no meio e uma passagem só para a sala da porta
        server("fill -168 69 -200 -138 69 -169 stone");
        server("fill -168 70 -170 -138 76 -169 stone");
        server("fill -154 70 -170 -152 73 -168 air");
        server("fill -168 70 -178 -146 74 -178 stone");
        server("tp @a -153.5 73 -190.5 0 20"); // longe da porta
        ctx.waitTicks(15);
        int none = pixels("sem-a-chave", 0x9BE8BF);
        rusher(none);
        tell("RIGHT CLICK on a WITHER door to open it. This key can only be used to open 1 door!");
        String walk = trail(false, "a rota da porta");
        check(walk.startsWith("a pé"), "a rota devia ser toda a pé: " + walk);
        int route = pixels("rota-da-porta", 0x9BE8BF);
        check(route > none + 300, "com a chave, não apareceu a rota: " + none + " > " + route);
        ctx.runOnClient(mc -> cfg().dungeonMap = true);
        settle(300);
        ctx.takeScreenshot("rota-no-mapa");
        ctx.runOnClient(mc -> cfg().dungeonMap = false);
        // O chão some em um pedaço: a pé não dá mais
        server("fill -168 69 -176 -138 69 -173 air");
        server("fill -168 77 -170 -138 110 -169 stone"); // sem jeito de passar por cima
        server("tp @a -146.5 71 -186.5 35 15");
        String warp = "";
        for (int i = 0; i < 12 && !warp.contains("etherwarp"); i++) {
            ctx.waitTicks(20);
            warp = trail(false, "a rota com o buraco");
        }
        check(warp.contains("etherwarp"), "sem chão, a rota não pediu etherwarp: " + warp);
        behind("rota-etherwarp", 0x8FB8FF, 60);
        ctx.takeScreenshot("rota-etherwarp");
        server("fill -168 69 -176 -138 69 -173 stone");
        server("fill -168 77 -170 -138 110 -169 air");
        ok("rota da porta sem atravessar parede");
        server("tp @a -150.5 71 -152.5 -90 0");
        server("fill -138 69 -154 -136 72 -152 air");
        ctx.waitTicks(25);
        int open = pixels("porta-aberta", 0xC9B8FF) + pixels("porta-aberta", 0x9BE8BF);
        check(open < 60, "a porta aberta ainda tem a marca: " + open);
        server("time set noon");
        ctx.runOnClient(mc -> cfg().dungeonMap = true);
    }

    /** Espera a rota e confere, ponto por ponto, que ela não entra em bloco nenhum. @return como ela vai */
    private String trail(boolean rush, String name) {
        java.util.function.Supplier<List<com.exemplo.paivapack.core.Trail.Leg>> now = rush ? com.exemplo.paivapack.world.BloodRush::trail : com.exemplo.paivapack.world.DungeonDoors::trail;
        for (int i = 0; i < 40 && is(mc -> now.get().isEmpty()); i++) ctx.waitTicks(5);
        String how = ctx.computeOnClient(mc -> {
            StringBuilder all = new StringBuilder();
            for (var leg : now.get()) {
                all.append(leg.warp() ? "etherwarp " : leg.hop() ? "teleporte " : "a pé ");
                for (int i = 1; i < leg.points().size(); i++) {
                    double[] a = leg.points().get(i - 1);
                    double[] b = leg.points().get(i);
                    var end = net.minecraft.core.BlockPos.containing(b[0], b[1], b[2]);
                    for (int k = 0; k <= 100; k++) {
                        var at = net.minecraft.core.BlockPos.containing(a[0] + (b[0] - a[0]) * k / 100, a[1] + (b[1] - a[1]) * k / 100, a[2] + (b[2] - a[2]) * k / 100);
                        if (!mc.level.getBlockState(at).getCollisionShape(mc.level, at).isEmpty() && !(leg.warp() && at.equals(end))) return "PAREDE em " + at + " " + mc.level.getBlockState(at);
                    }
                }
            }
            return all.toString();
        });
        check(!how.isEmpty(), name + " não apareceu");
        check(!how.startsWith("PAREDE"), name + " atravessa: " + how);
        return how;
    }

    /** Sem chave nenhuma: a linha vai aos mobs com estrela da sala e depois à porta trancada, até o sangue abrir. */
    private void rusher(int none) {
        command("/bloodrush");
        trail(true, "a rota do Blood rusher");
        check(is(mc -> com.exemplo.paivapack.world.BloodRush.active() && com.exemplo.paivapack.world.BloodRush.door() != null), "o Blood rusher não achou a porta");
        int door = pixels("bloodrush-porta", 0x9BE8BF);
        check(door > none + 300, "a rota do Blood rusher não apareceu: " + none + " > " + door);
        // O mais longe da porta primeiro não: a ordem que anda menos termina na porta
        for (String at : new String[] {"-149.5 70 -181.5", "-157.5 70 -186.5"}) {
            server("summon husk " + at + " {NoAI:1b,Silent:1b,Tags:[\"corre\"]}");
            server("summon armor_stand " + at + " {Invisible:1b,Marker:1b,CustomName:'✯ Husk 10k❤',CustomNameVisible:1b,Tags:[\"corre\"]}");
        }
        ctx.waitTicks(20);
        String mobs = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.BloodRush.order().stream().map(p -> "" + (int) p.x).toList().toString());
        check(mobs.equals("[-157, -149]"), "a ordem dos mobs: " + mobs);
        ctx.waitTicks(20);
        trail(true, "a rota pelos mobs");
        shots("bloodrush-mobs");
        // Com 32 mobs na sala, a porta era o 33º lugar da conta e o jogo fechava
        for (int i = 0; i < 38; i++) {
            String at = (-164.5 + i % 10 * 2.5) + " 70 " + (-197.5 + i / 10 * 3);
            server("summon husk " + at + " {NoAI:1b,Silent:1b,Tags:[\"corre\"]}");
            server("summon armor_stand " + at + " {Invisible:1b,Marker:1b,CustomName:'✯ Husk 10k❤',CustomNameVisible:1b,Tags:[\"corre\"]}");
        }
        ctx.waitTicks(40);
        int many = ctx.computeOnClient(mc -> (int) com.exemplo.paivapack.world.BloodRush.order().stream().distinct().count());
        check(many == 40, "a sala cheia: " + many + " mobs na ordem");
        trail(true, "a rota na sala cheia");
        pixels("bloodrush-sala-cheia", 0x9BE8BF);
        server("kill @e[tag=corre]");
        ctx.waitTicks(40);
        check(is(mc -> com.exemplo.paivapack.world.BloodRush.order().isEmpty()), "o mob morto continua na rota");
        tell("The BLOOD DOOR has been opened!");
        ctx.waitTicks(3);
        check(is(mc -> !com.exemplo.paivapack.world.BloodRush.active()), "com o sangue aberto, a rota devia parar");
        // Só limpar: vale mesmo com o sangue aberto; leva aos mobs e, com a sala limpa, à porta da próxima
        command("/limpar");
        check(is(mc -> cfg().clearMode && com.exemplo.paivapack.world.BloodRush.active()), "/limpar não ligou");
        server("summon husk -157.5 70 -186.5 {NoAI:1b,Silent:1b,Tags:[\"corre\"]}");
        server("summon armor_stand -157.5 70 -186.5 {Invisible:1b,Marker:1b,CustomName:'✯ Husk 10k❤',CustomNameVisible:1b,Tags:[\"corre\"]}");
        ctx.waitTicks(20);
        check(is(mc -> com.exemplo.paivapack.world.BloodRush.order().size() == 1), "o mob da sala não entrou na rota de limpar");
        server("kill @e[tag=corre]");
        ctx.waitTicks(40);
        check(is(mc -> com.exemplo.paivapack.world.BloodRush.door() == null), "a sala ainda não está limpa: a linha devia esperar");
        command("/limpar");
        check(is(mc -> !cfg().clearMode && !com.exemplo.paivapack.world.BloodRush.active()), "/limpar não desligou");
        // Limpar primeiro: a sala ainda tem mobs, então os secrets esperam. Sem nenhum à vista, a rota passa pelos cantos
        command("/limpar primeiro");
        ctx.waitTicks(50);
        check(is(mc -> cfg().clearFirst && com.exemplo.paivapack.world.BloodRush.active()), "limpar primeiro não ligou na sala por limpar");
        check(is(mc -> !com.exemplo.paivapack.world.BloodRush.corners().isEmpty()), "sem mob à vista, faltou dizer onde procurar");
        trail(true, "a rota pelos cantos");
        pixels("limpar-primeiro-cantos", 0xC9B8FF);
        command("/limpar primeiro");
        ctx.waitTicks(10);
        check(is(mc -> !com.exemplo.paivapack.world.BloodRush.active() && com.exemplo.paivapack.world.BloodRush.corners().isEmpty()), "limpar primeiro não desligou");
        command("/bloodrush");
        ctx.waitTicks(10);
        ok("Blood rusher");
    }

    /** Com a sala limpa, o modo de só limpar leva à próxima; aqui, a porta trancada. */
    private void clearRooms() {
        server("time set midnight");
        server("fill -138 69 -154 -136 72 -152 coal_block"); // a porta de volta
        ctx.waitTicks(30);
        command("/limpar");
        ctx.waitTicks(20);
        String next = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.BloodRush.door() + "");
        check(next.startsWith("Door[from=Cell[col=1, row=1], down=false"), "com a sala limpa, a próxima porta: " + next);
        trail(true, "a rota até a próxima sala");
        int seen = pixels("so-limpar", 0x9BE8BF);
        check(seen > 300, "a rota até a próxima sala não apareceu: " + seen);
        // Com a Aspect of the Void na barra, a mesma rota mostra os teleportes
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(0, tagged(real(Items.DIAMOND_SHOVEL, "Aspect of the Void", "ASPECT_OF_THE_VOID", 1), t -> t.putInt("tuned_transmission", 2))));
        String quick = "";
        for (int i = 0; i < 20 && !quick.contains("teleporte"); i++) {
            ctx.waitTicks(10);
            quick = trail(true, "a rota com teleporte");
        }
        check(quick.contains("teleporte"), "a rota não usou o teleporte: " + quick);
        int hops = pixels("limpar-teleporte", 0x5FD0E6);
        check(hops > 200, "o teleporte não está desenhado: " + hops);
        ctx.runOnClient(mc -> cfg().quickRoute = false);
        ctx.waitTicks(40);
        check(!trail(true, "a rota sem teleporte").contains("teleporte"), "desligada, a rota ainda usa o teleporte");
        ctx.runOnClient(mc -> cfg().quickRoute = true);
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(0, ItemStack.EMPTY));
        command("/limpar");
        ctx.waitTicks(10);
        check(is(mc -> !cfg().clearMode && com.exemplo.paivapack.world.BloodRush.door() == null), "/limpar não desligou");
        // Aqui as que sobram são dos outros ou estão trancadas: é a hora dos secrets
        command("/limpar primeiro");
        ctx.waitTicks(20);
        check(is(mc -> cfg().clearFirst && !com.exemplo.paivapack.world.BloodRush.active()), "tudo limpo por perto, e os secrets não voltaram");
        command("/limpar primeiro");
        server("fill -138 69 -154 -136 72 -152 air");
        server("time set noon");
        ctx.waitTicks(10);
        ok("só limpar salas");
    }

    private void team(byte[] map, Map<String, Integer> secrets, String ana, String bia) {
        server("tp @a -153.5 74 -190.5 0 20");
        ctx.waitTicks(15);
        byte[] now = map.clone();
        for (int[] m : new int[][] {{30, 10}, {10, 70}}) for (int y = m[1]; y < m[1] + 6; y++) for (int x = m[0]; x < m[0] + 6; x++) now[y * 128 + x] = 34;
        check(is(mc -> !com.exemplo.paivapack.world.DungeonMap.cleared(1, 0)), "a sala ainda tem mobs, e a rota já apareceria");
        send(now);
        ctx.waitTicks(15);
        check(is(mc -> com.exemplo.paivapack.world.DungeonMap.cleared(1, 0)), "a sala limpa não libera a rota");
        clearRooms();
        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        ctx.runOnClient(mc -> cfg().dungeonPanel = true);
        for (int total : new int[] {2, 8}) {
            tab("Dungeon: Catacombs", " Secrets Found: " + total, "[300] " + me + " (Mage L)", "[210] Ana (Healer XL)", "[150] Bia (Archer XXX)");
            settle(5500); // o total do time e o contador da sala esperam um pelo outro
        }
        check(rows("dungeon").contains("Você fez") && rows("dungeon").contains("1 sala, 2 secrets"), "as minhas salas e secrets no painel: " + rows("dungeon"));
        shots("painel-voce-fez");
        ctx.runOnClient(mc -> cfg().myRun = false);
        ctx.waitTicks(15);
        check(!rows("dungeon").contains("Você fez"), "desligado, a linha continua: " + rows("dungeon"));
        ctx.runOnClient(mc -> { cfg().myRun = true; cfg().dungeonPanel = false; });
        secrets.put(ana, 107);
        secrets.put(bia, 0); // o servidor falhou com Bia: fica a estimativa
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        tell("              ☠ Defeated Maxor, Storm, Goldor, and Necron in 5m 40s");
        ctx.waitTicks(10);
        settle(3000);
        for (int i = 0; i < 20 && !written().contains("Bia"); i++) ctx.waitTicks(5);
        String all = written();
        check(all.contains(me + "  1 sala, 2 secrets\n") && all.contains("Ana  0 salas, 7 secrets") && all.contains("Bia  1 sala, ~3 secrets") && all.contains("~ é uma estimativa"), "o fim da corrida não disse quem fez o quê: " + all);
        shots("fim-da-corrida");
        tell("                             Secrets Found: 9");
        command("/corrida");
        settle(700);
        shots("corrida-do-time");
        check(is(mc -> com.exemplo.paivapack.world.RunCoach.log().last().team.stream().anyMatch(p -> p.name.equals(me) && p.secrets == 9)), "os meus secrets não foram guardados");
        check(is(mc -> com.exemplo.paivapack.world.RunCoach.log().last().about(me).startsWith("9 secrets, 1 sala")), "o /runs não diz o que eu fiz: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.RunCoach.log().last().about(me)));
        esc();
    }

    private String written() {
        return ctx.computeOnClient(mc -> {
            StringBuilder all = new StringBuilder();
            for (Object m : chatList(mc, "allMessages")) all.append(((GuiMessage) m).content().getString()).append('\n');
            return all.toString();
        });
    }

    private void mapSheet() {
        server("tp @a -153.5 74 -160.5 40 20");
        ctx.runOnClient(mc -> {
            cfg().map = new com.exemplo.paivapack.core.MapLook();
        });
        ctx.waitTicks(10);
        command("/mapa");
        check(is(mc -> mc.gui.screen() instanceof HudEditor && sheet(mc) != null), "/mapa não abriu os ajustes do mapa");
        settle(500);
        shots("ajustes-mapa");
        ctx.getInput().resizeWindow(1920, 1080); // na janela pequena o mapa não tem para onde crescer
        ctx.waitTicks(5);
        int[] small = ctx.computeOnClient(mc -> Hud.bounds("mapa"));
        adjust("Tamanho do mapa", 0.6);
        int[] large = ctx.computeOnClient(mc -> Hud.bounds("mapa"));
        check(large[3] > small[3] * 1.4, "o mapa não cresceu: " + small[3] + " > " + large[3]); // a largura já começa igual à dos vizinhos
        adjust("Aproximação", 0.34);
        adjust("Girar com o jogador", 0.5);
        adjust("Jogador sempre no meio", 0.5);
        adjust("Nomes do time:2", 0.5);
        check(is(mc -> cfg().map.zoom > 1.8 && cfg().map.turn && cfg().map.follow), "os ajustes do mapa não valeram");
        settle(300);
        shots("mapa-girado");
        adjust("Aproximação", 0);
        adjust("Girar com o jogador", 0.5);
        adjust("Nome de cada sala", 0.5);
        adjust("Rosto (senão, um ponto)", 0.5);
        settle(300);
        shots("mapa-pontos");
        adjust("Voltar ao normal", 0.5);
        check(is(mc -> cfg().map.size == 1 && cfg().map.zoom == 1 && !cfg().map.turn && cfg().map.faces), "o mapa não voltou ao normal");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(2);
        esc();
    }

    /** Uma dungeon de mentira com o mapa na mão: o jogador no quadrado (1, 1), Ana na sala grande e Bia na sala em L. */
    private byte[] dungeonMap() {
        server("clear @a");
        server("gamemode spectator @a");
        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        for (String c : new String[] {"tp @a -153.5 74 -160.5 0 20", "forceload add -170 -170 -130 -130"}) server(c);
        ctx.waitTicks(40);
        for (String c : new String[] {"fill -168 90 -168 -138 90 -138 glass", "setblock -168 90 -168 blue_terracotta", "fill -168 69 -168 -138 69 -138 stone"}) server(c);
        int core = RoomPrint.hash(90, y -> y == 90 ? "minecraft:glass" : y == 69 ? "minecraft:stone" : "minecraft:air");
        ctx.runOnClient(mc -> {
            options(1);
            cfg().dungeonPanel = cfg().dungeonScore = cfg().dungeonTimes = false;
            DungeonRooms.use(DungeonData.load(new StringReader("{\"rooms\":[{\"name\":\"Sala-Teste\",\"cores\":[%d],\"secrets\":5}],\"secrets\":{},\"routes\":{}}".formatted(core))));
        });
        String[] team = {"Dungeon: Catacombs", "[300] " + me + " (Mage L)", "[210] Ana (Healer XL)", "[150] Bia (Archer XXX)"};
        tab(team);
        board("The Catacombs (F7)", "Cleared: 50% (150)");
        byte[] map = new byte[128 * 128];
        int[][] parts = {{5, 5, 16, 16, 30}, {21, 10, 4, 6, 63}, {25, 5, 36, 16, 63}, {61, 10, 4, 6, 66}, {65, 5, 16, 16, 66}, {70, 10, 6, 6, 18},
                {30, 21, 6, 4, 63}, {25, 25, 16, 16, 63}, {30, 30, 6, 6, 34}, {41, 30, 4, 6, 119}, {45, 25, 36, 36, 63}, {60, 40, 6, 6, 34}, {85, 5, 16, 56, 63}, {90, 30, 6, 6, 30},
                {30, 41, 6, 4, 82}, {25, 45, 16, 16, 82}, {10, 41, 6, 4, 62}, {5, 25, 16, 16, 63}, {5, 45, 16, 16, 62}, {5, 65, 56, 16, 63}, {5, 65, 16, 36, 63},
                {65, 65, 16, 16, 74}, {85, 65, 16, 16, 85}, {90, 70, 6, 6, 119}, {70, 61, 6, 4, 63}, {90, 61, 6, 4, 85}, {25, 85, 16, 16, 18}, {30, 81, 6, 4, 18}};
        for (int[] p : parts) for (int y = p[1]; y < p[1] + p[3]; y++) for (int x = p[0]; x < p[0] + p[2]; x++) map[y * 128 + x] = (byte) p[4];
        world.getServer().runOnServer(s -> {
            ItemStack item = new ItemStack(Items.FILLED_MAP);
            item.set(DataComponents.MAP_ID, new net.minecraft.world.level.saveddata.maps.MapId(777));
            s.getPlayerList().getPlayers().getFirst().getInventory().setItem(8, item);
        });
        ctx.waitTicks(10);
        send(map);
        for (int i = 0; i < 20 && !is(mc -> "Sala-Teste".equals(DungeonRoute.room())); i++) ctx.waitTicks(5);
        return map;
    }

    private void send(byte[] map) {
        ctx.runOnClient(mc -> {
            var self = net.minecraft.world.level.saveddata.maps.MapDecorationTypes.FRAME;
            var other = net.minecraft.world.level.saveddata.maps.MapDecorationTypes.BLUE_MARKER;
            mc.getConnection().handleMapItemData(new net.minecraft.network.protocol.game.ClientboundMapItemDataPacket(new net.minecraft.world.level.saveddata.maps.MapId(777), (byte) 0, true,
                    List.of(new net.minecraft.world.level.saveddata.maps.MapDecoration(self, (byte) -62, (byte) -72, (byte) 0, java.util.Optional.empty()),
                            new net.minecraft.world.level.saveddata.maps.MapDecoration(other, (byte) 18, (byte) -40, (byte) 6, java.util.Optional.empty()),
                            new net.minecraft.world.level.saveddata.maps.MapDecoration(other, (byte) -100, (byte) 40, (byte) 12, java.util.Optional.empty())),
                    new net.minecraft.world.level.saveddata.maps.MapItemSavedData.MapPatch(0, 0, 128, 128, map)));
        });
    }

    private void map() {
        byte[] map = dungeonMap();
        bar("100/100❤   2/5 Secrets   50/100✎");
        ctx.waitTicks(12);
        row("mapa", "Sala-Teste", "");
        bar("100/100❤   5/5 Secrets   50/100✎");
        ctx.waitTicks(12);
        alert("Segredos completos");
        bar("100/100❤   2/5 Secrets   50/100✎");
        ctx.waitTicks(12);
        shots("mapa-novo");
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(0, real(Items.PLAYER_HEAD, "Infinileap", "INFINITE_SPIRIT_LEAP", 1)));
        ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
        ctx.waitTicks(12);
        shots("mapa-nomes");

        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            mc.player.getInventory().setItem(0, ItemStack.EMPTY);
            cfg().dungeonPanel = true;
        });
        ctx.waitTicks(20);
        teamPlan(map);
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().dungeonPanel = false);
        leapAdvice(map.clone());
        replay(map);
        replayShelves();
        board("The Catacombs (M6)", "Cleared: 100% (250)");
        ctx.waitTicks(25);
        tell("[BOSS] Sadan: So you made it all the way here... Now you wish to defy me? Sadan?!");
        ctx.waitTicks(25);
        server("setblock -153 70 -153 flower_pot");
        ctx.waitTicks(10);
        long left = ctx.computeOnClient(mc -> potEnd()) - System.currentTimeMillis();
        check(left > 9000 && left < 12_000, "a Terracotta do modo Master volta em 12 segundos: " + left);
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        shots("terracotta");
        tell("[BOSS] Sadan: ENOUGH!");
        ctx.waitTicks(5);
        check(ctx.computeOnClient(mc -> potEnd()) == 0, "o tempo das Terracottas devia sumir");
        ok("mapa novo e Terracottas");
    }

    /** O plano dá salas diferentes a cada um; sem ele, vale a mais perto. */
    private void teamPlan(byte[] map) {
        ctx.runOnClient(mc -> cfg().teamPlan = false);
        ctx.waitTicks(12);
        row("dungeon", "Próxima sala", "sala aberta, 1 porta");
        check(!rows("dungeon").contains("Depois"), "sem o plano não há salas depois: " + rows("dungeon"));
        ctx.runOnClient(mc -> cfg().teamPlan = true);
        byte[] more = map.clone(); // mais uma porta: da fada para a armadilha, e dela para a sala de cima
        for (int y = 50; y < 56; y++) for (int x = 21; x < 25; x++) more[y * 128 + x] = 62;
        send(more);
        ctx.waitTicks(12);
        Map<String, String> all = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.DungeonMap.plans());
        System.out.println("[TESTE] plano: " + all + " painel: " + rows("dungeon"));
        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        check(all.keySet().equals(java.util.Set.of(me, "Ana", "Bia")) && !all.get(me).equals("livre"), "o plano do time: " + all);
        shows("dungeon", "Próxima sala");
        shows("dungeon", "Depois");
        shots("mapa-plano-do-time");
        ctx.getInput().resizeWindow(1920, 1080);
        command("/plano");
        ctx.waitTicks(10);
        check(written().contains("Ana  " + all.get("Ana")) && lastChat().contains("[Mandar na party]"), "o /plano: " + written());
        shots("plano-no-chat");
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        send(map);
        ctx.waitTicks(12);
        ok("plano do time");
    }

    /** Dezoito corridas: nove com a Ana, mais rápidas, e nove sem ela. */
    private void ownTime() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub", "Purse: 120,000,000");
        tab("Area: Hub");
        ctx.waitTicks(25);
        command("/tenho 30m");
        ctx.waitTicks(10);
        check(written().contains("Ainda não sei o que rende para você"), "sem histórico: " + written());
        ctx.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            long now = System.currentTimeMillis();
            String me = mc.getUser().getName();
            for (int i = 0; i < 18; i++) {
                boolean ana = i % 2 == 0;
                var r = new com.exemplo.paivapack.core.RunLog.Run();
                r.floor = "M7";
                r.when = now - (20 - i) * 360_000L;
                r.time = ana ? 300_000 : 338_000;
                r.score = ana ? 306 : 300;
                for (String name : new String[] {me, ana ? "Ana" : "Caio", "Bia"}) {
                    var p = new com.exemplo.paivapack.core.TeamRun.Part();
                    p.name = name;
                    r.team.add(p);
                }
                com.exemplo.paivapack.world.RunCoach.log().add(r);
                com.exemplo.paivapack.core.FloorMoney.add(com.exemplo.paivapack.Notes.book(), "M7", 2_200_000, true);
                com.exemplo.paivapack.world.Teammates.people().met(List.of(ana ? "Ana" : "Caio", "Bia"), Map.of(), "M7", r.score, r.when);
            }
            com.exemplo.paivapack.world.Paces.forget();
            Market.set(Prices.parse("{\"products\":{}}", "{\"HYPERION\":900000000,\"ASPECT_OF_THE_END\":100000}", "{}"));
        });
        command("/tenho 30m");
        ctx.waitTicks(10);
        check(written().contains("Em 30 min, pelo seu histórico:") && written().contains("5x M7  +11M  (uma a cada 6:00)"), "o que rende em 30 minutos: " + written());
        check(!written().contains("sem o "), "sem baú guardado não há sorte para separar: " + written());
        ctx.runOnClient(mc -> {
            var runs = com.exemplo.paivapack.world.RunCoach.log().runs("M7");
            for (int i = 0; i < 10; i++) {
                var l = new com.exemplo.paivapack.core.RunLog.Loot();
                l.chest = "Bedrock";
                l.floor = "M7";
                l.cost = i == 4 ? 100_000_000 : 1_000_000;
                l.value = i == 4 ? 500_000_000 : 2_000_000;
                l.items.add(new com.exemplo.paivapack.core.RunLog.Thing(i == 4 ? "Necron's Handle" : "Essence", "X", l.value));
                runs.get(i).chests.add(l);
            }
        });
        command("/tenho 30m");
        ctx.waitTicks(10);
        check(written().contains("sem o Necron's Handle de 500M: +900k por run, em 10 runs"), "o drop de sorte: " + written());
        shots("tenho-sem-sorte");
        ctx.getInput().resizeWindow(1920, 1080);
        command("/forjar 8h");
        ctx.waitTicks(40);
        String forged = written();
        check(forged.contains("Fica pronto em até 8 h") && forged.contains("Titanium Drill 2  +52.3M  30 s, custa 60.4M"), "o que forjar em 8 horas: " + forged);
        command("/forjar 10s");
        ctx.waitTicks(20);
        check(lastChat().contains("Nada que dê lucro fica pronto"), "em dez segundos: " + written());
        command("/forjar sei la");
        ctx.waitTicks(5);
        check(lastChat().contains("Diga quando você volta"), "hora sem sentido: " + lastChat());
        shots("forjar");
        ctx.getInput().resizeWindow(1920, 1080);
        command("/tenho 1h30");
        ctx.waitTicks(10);
        check(written().contains("Em 1 h 30 min") && written().contains("15x M7  +33M"), "o que rende em 1h30: " + written());
        command("/tenho 3");
        ctx.waitTicks(10);
        check(written().contains("Em 3 min não cabe nada"), "tempo curto demais: " + written());
        command("/tenho sei la");
        ctx.waitTicks(10);
        check(lastChat().contains("Diga quanto tempo você tem"), "tempo sem sentido: " + lastChat());
        shots("tenho-pouco-tempo");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);

        chest("Bau", Map.of(10, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), 11, real(Items.IRON_SWORD, "Aspect of the End", "ASPECT_OF_THE_END", 1)));
        hovered("preco-em-horas", 10);
        check(tooltip(10).contains("No seu ritmo  41 h de M7"), "o preço em horas: " + tooltip(10));
        check(!tooltip(11).contains("No seu ritmo"), "item barato não precisa de horas: " + tooltip(11));
        ctx.runOnClient(mc -> cfg().priceHours = false);
        check(!tooltip(10).contains("No seu ritmo"), "desligado, a linha some");
        ctx.runOnClient(mc -> cfg().priceHours = true);
        esc();
        ok("tempo e preço no seu ritmo");
    }

    private void loans() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(25);
        command("/emprestimo");
        settle(600);
        shots("emprestimos-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        var book = com.exemplo.paivapack.world.LoanWatch.loans();
        tell("Trade completed with [MVP+] Bia!");
        tell(" - 1x Heroic Hyperion");
        ctx.waitTicks(40);
        check(lastChat().equals("Foi um empréstimo para Bia? [Lembrar]"), "não perguntou: " + lastChat());
        check(is(mc -> book.all().isEmpty()), "anotou sem o jogador pedir");
        command("/emprestimo marcar 0");
        command("/emprestimo marcar 0");
        ctx.waitTicks(3);
        check(is(mc -> book.all().size() == 1) && lastChat().equals("Anotado. Bia está com Heroic Hyperion hoje."), "a anotação: " + lastChat());
        tell("Trade completed with Leo!");
        tell(" - 1x Enchanted Diamond");
        tell(" + 500k coins");
        ctx.waitTicks(40);
        check(!lastChat().contains("empréstimo"), "uma venda não é empréstimo: " + lastChat());
        command("/emprestimo devo Leo 5m");
        ctx.waitTicks(3);
        check(lastChat().equals("Você deve 5M de moedas hoje."), "anotar a mão: " + lastChat());
        tell("[MVP+] Bia joined the party.");
        check(lastChat().equals("Bia está com Heroic Hyperion hoje. [Empréstimos]"), "não lembrou: " + lastChat());
        command("/emprestimo");
        settle(700);
        shots("emprestimos");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("done:1");
        check(is(mc -> book.all().size() == 1), "Devolvido não tirou da lista");
        esc();
        tell("Trade completed with Bia!");
        tell(" + 1x Withered Hyperion");
        ctx.waitTicks(40);
        check(is(mc -> book.all().isEmpty()) && lastChat().equals("Bia devolveu Heroic Hyperion."), "não percebeu a devolução: " + lastChat());
        ctx.runOnClient(mc -> cfg().loanBook = false);
        tell("Trade completed with Bia!");
        tell(" - 1x Hyperion");
        ctx.waitTicks(40);
        check(!lastChat().contains("empréstimo"), "desligado, ainda perguntou: " + lastChat());
        ctx.runOnClient(mc -> cfg().loanBook = true);
        ok("empréstimos");
    }

    private void idle() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Village", "Purse: 60,000,000");
        tab("Area: Hub", "Profile: Apple");
        tell("Profile ID: 0a1b2c3d-7777-2222-3333-444455556666");
        ctx.waitTicks(25);
        command("/parados");
        settle(600);
        shots("parados-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1300,\"buyPrice\":1400}},\"RECOMBOBULATOR_3000\":{\"quick_status\":{\"sellPrice\":7000000,\"buyPrice\":7100000}}}}",
                "{\"HYPERION\":497000000,\"ASPECT_OF_THE_END\":120000}")));
        ItemStack bound = real(Items.BLAZE_ROD, "Bound Rod", "RECOMBOBULATOR_3000", 1);
        bound.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("* Co-op Soulbound *"))));
        chest("Ender Chest (1/9)", Map.of(12, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), 13, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 64)));
        esc();
        chest("Jumbo Backpack (Slot #3)", Map.of(10, real(Items.PLAYER_HEAD, "Recombobulator 3000", "RECOMBOBULATOR_3000", 2), 11, bound, 14, real(Items.DIAMOND_SWORD, "Aspect of the End", "ASPECT_OF_THE_END", 1)));
        esc();
        ctx.waitTicks(130); // olha de cinco em cinco segundos
        check(is(mc -> com.exemplo.paivapack.Notes.book().get("usado.HYPERION") == com.exemplo.paivapack.world.Purse.today()), "a conta não começou hoje");
        check(is(mc -> com.exemplo.paivapack.inventory.IdleWatch.list(7).isEmpty()), "um item visto hoje não está parado");
        ctx.runOnClient(mc -> {
            long today = com.exemplo.paivapack.world.Purse.today();
            for (String id : List.of("HYPERION", "ENCHANTED_DIAMOND", "ASPECT_OF_THE_END")) com.exemplo.paivapack.Notes.book().set("usado." + id, today - 21);
            com.exemplo.paivapack.Notes.book().set("usado.RECOMBOBULATOR_3000", today - 9);
            com.exemplo.paivapack.Notes.book().set("metas.bolsa", 60_000_000);
            com.exemplo.paivapack.inventory.Goals.start(new com.exemplo.paivapack.core.Goal("", 9e8));
        });
        String all = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.IdleWatch.list(7).stream().map(p -> p.idle().id() + " " + p.idle().count() + " " + p.idle().days() + " " + p.page()).toList().toString());
        check(all.equals("[HYPERION 1 21 Ender Chest 1, RECOMBOBULATOR_3000 2 9 Backpack 3]"), "parados: " + all);
        command("/parados");
        settle(700);
        shots("parados");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("span:14");
        settle(500);
        ctx.takeScreenshot("parados-14");
        sent.clear();
        tap("open:0");
        ctx.waitTicks(3);
        check(sent.equals(List.of("echest 1")), "Abrir mandou " + sent);
        server("item replace entity @a hotbar.4 with minecraft:iron_sword[custom_data={id:\"HYPERION\"}]");
        ctx.waitTicks(130);
        check(is(mc -> com.exemplo.paivapack.Notes.book().get("usado.HYPERION") == com.exemplo.paivapack.world.Purse.today()), "levar o item não zerou a conta");
        server("clear @a");
        command("/guardado");
        settle(500);
        ctx.takeScreenshot("guardado-parados");
        tap("idle");
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.IdleScreen), "Parados não abriu pelo guardado");
        esc();
        ok("itens parados");
    }

    private void reserve() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Village", "Purse: 60,000,000");
        tab("Area: Hub", "Profile: Apple");
        ctx.waitTicks(25);
        command("/reserva muito");
        ctx.waitTicks(3);
        check(lastChat().startsWith("Escreva quanto guardar."), "não explicou: " + lastChat());
        command("/reserva 50m");
        ctx.waitTicks(3);
        check(lastChat().equals("Reserva: 50M. Livre para gastar: 10M."), "a reserva: " + lastChat());
        ctx.runOnClient(mc -> {
            Market.set(Prices.parse("{\"products\":{}}", "{\"HYPERION\":30000000}"));
            var book = com.exemplo.paivapack.Notes.book();
            long today = com.exemplo.paivapack.world.Purse.today();
            book.under("extrato.").keySet().forEach(k -> book.remove("extrato." + k));
            book.set("extrato." + (today - 1) + ".PLAY.in", 20_000_000);
            book.set("extrato." + today + ".PLAY.in", 0);
            book.set("metas.bolsa", 60_000_000);
            com.exemplo.paivapack.inventory.Goals.start(new com.exemplo.paivapack.core.Goal("", 9e8));
        });
        ItemStack sword = real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1);
        ItemStack buy = named(Items.GOLD_NUGGET, "Buy Item Right Now");
        buy.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Price: 30,000,000 coins"))));
        chest("BIN Auction View", Map.of(13, sword, 31, buy));
        ctx.waitTicks(10);
        alert("Sobram só 30M, sua reserva é 50M");
        hover(13);
        ctx.waitTicks(3);
        String tip = tooltip(13);
        check(tip.contains("Atrasa sua meta  ") && tip.contains(" dia"), "o atraso da meta: " + tip);
        settle(400);
        ctx.takeScreenshot("reserva-leilao");
        esc();
        board("Village", "Purse: 30,000,000");
        ctx.waitTicks(80);
        alert("Sobram só 30M, sua reserva é 50M");
        board("Village", "Purse: 60,000,000");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> Alerts.show("limpo", 0xFFFFFF));
        tell("You have deposited 55M coins! You now have 100M coins in your account!");
        board("Village", "Purse: 5,000,000");
        ctx.waitTicks(80);
        alert("limpo");
        command("/reserva 0");
        ctx.waitTicks(3);
        check(lastChat().equals("Reserva desligada.") && is(mc -> cfg().reserve == 0), "não desligou: " + lastChat());
        ok("reserva e atraso da meta");
    }

    private void memos() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Village");
        tab("Area: Hub", "Profile: Apple");
        ctx.waitTicks(25);
        command("/recado");
        settle(600);
        shots("recados-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        command("/recado jardim: trocar o composter");
        ctx.waitTicks(3);
        check(lastChat().equals("Anotado: aparece quando você chegar em Garden."), "a anotação: " + lastChat());
        command("/recado terminar o F7 com a Bia");
        ctx.waitTicks(3);
        check(lastChat().equals("Anotado: aparece na próxima vez que você jogar."), "sem lugar: " + lastChat());
        command("/recado dungeon: levar Superboom");
        ctx.waitTicks(25);
        check(lastChat().equals("Anotado: aparece quando você chegar em uma dungeon."), "da dungeon: " + lastChat());
        tab("Area: Garden", "Profile: Apple");
        ctx.waitTicks(25);
        alert("trocar o composter");
        check(lastChat().equals("Seu recado: trocar o composter [Feito]"), "não lembrou: " + lastChat());
        settle(300);
        ctx.takeScreenshot("recado-aviso");
        command("/recado");
        settle(700);
        shots("recados");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("done:2");
        check(is(mc -> com.exemplo.paivapack.world.MemoWatch.memos().all().size() == 2), "Feito não tirou da lista");
        esc();
        long at = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.MemoWatch.memos().all().getFirst().at);
        command("/recado feito " + at);
        ctx.waitTicks(3);
        check(lastChat().equals("Feito.") && is(mc -> com.exemplo.paivapack.world.MemoWatch.memos().all().size() == 1), "o botão do chat: " + lastChat());
        ok("recados por lugar");
    }

    /** Anda em linha reta, sem passar do que conta como teletransporte. */
    private void walk(int from, int to, int y, int z) { // com calma, para dois passos não caírem no mesmo tique
        for (int x = from; from < to ? x <= to : x >= to; x += from < to ? 4 : -4) {
            server("tp @a " + x + " " + y + " " + z + " -90 20");
            ctx.waitTicks(2);
        }
    }

    /** A foto comum não inclui o que é desenhado no mundo: esta conta os pontos da cor na tela de verdade. */
    private void inWorld(String name, int color, int least) {
        int n = pixels(name, color);
        check(n >= least, name + ": só " + n + " pontos");
    }

    /** Como o Hypixel manda: uma mensagem do sistema por cima da barra de itens. */
    private void actionBar(String text) {
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().sendSystemMessage(Component.literal(text), true));
        ctx.waitTicks(4);
    }

    private void races() {
        ctx.getInput().resizeWindow(1920, 1080);
        server("gamemode spectator @a");
        board("Dungeon Hub", "Purse: 60,000,000");
        tab("Area: Dungeon Hub", "Profile: Apple");
        server("tp @a -20.5 86.1 0.5 0 20");
        ctx.waitTicks(25);
        noPanels();
        tell("PRECURSOR RUINS RACE Race started! Good luck!");
        ctx.waitTicks(20);
        inWorld("corrida-hub", 0xC9B8FF, 400);
        server("tp @a -22.5 95 34.5 -60 20");
        settle(400);
        inWorld("corrida-hub-meio", 0xC9B8FF, 400);
        tell("PRECURSOR RUINS RACE Race cancelled! You left the racing area!");
        ctx.waitTicks(5);

        board("Spruce Woods", "Purse: 60,000,000");
        tab("Area: The Park", "Profile: Apple");
        // A rota pronta, antes de o jogador ter um caminho dele
        server("tp @a -371.5 89.1 12.5 180 15");
        ctx.waitTicks(25);
        tell("WOODS RACING Race started! Good luck!");
        settle(400);
        inWorld("corrida-park-pronta", 0xC9B8FF, 400);
        tell("WOODS RACING Race cancelled!");
        server("tp @a 100 -55 0 -90 20");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> {
            var book = com.exemplo.paivapack.Notes.book();
            book.under("corrida.").keySet().forEach(k -> book.remove("corrida." + k));
            Alerts.show("limpo", 0xFFFFFF);
        });
        tell("WOODS RACING Race started! Good luck!");
        walk(100, 160, -55, 0);
        walk(160, 100, -55, 0);
        tell("WOODS RACING Race finished in 00:31.520!");
        ctx.waitTicks(3);
        alert("Corrida em 0:31.5");
        check(is(mc -> Alerts.detail().equals("O caminho ficou guardado para a próxima")), "o detalhe: " + ctx.computeOnClient(mc -> Alerts.detail()));
        tell("WOODS RACING Race started! Good luck!");
        walk(100, 128, -55, 0);
        inWorld("corrida-fantasma", 0xC9B8FF, 400);
        walk(128, 100, -55, 0);
        tell("WOODS RACING Race finished in 00:29.000! PERSONAL BEST!");
        ctx.waitTicks(3);
        alert("Corrida em 0:29.0");
        check(is(mc -> Alerts.detail().equals("2.5s mais rápido que o seu melhor")), "o detalhe: " + ctx.computeOnClient(mc -> Alerts.detail()));
        ctx.takeScreenshot("corrida-melhor");
        tell("WOODS RACING Race started! Good luck!");
        walk(100, 112, -55, 0);
        walk(112, 100, -55, 0);
        tell("WOODS RACING Race finished in 00:30.000!");
        ctx.waitTicks(3);
        check(is(mc -> Alerts.detail().equals("1.0s atrás do seu melhor")), "o detalhe: " + ctx.computeOnClient(mc -> Alerts.detail()));
        check(is(mc -> com.exemplo.paivapack.Notes.book().get("corrida.tempo.woods-1") == 29_000), "o melhor foi trocado por um pior");
        command("/corridas");
        ctx.waitTicks(5);
        ctx.takeScreenshot("corridas-comando");

        board("The End", "Purse: 60,000,000");
        tab("Area: The End", "Profile: Apple");
        server("tp @a -740 106 -299 90 10");
        ctx.waitTicks(25);
        tell("THE END RACE Race started! Good luck!");
        settle(500);
        inWorld("corrida-end", 0x9BE8BF, 60);
        server("tp @a -774 101 -299 -90 -5");
        settle(300);
        inWorld("corrida-end-volta", 0x9BE8BF, 5);
        tell("THE END RACE Race cancelled!");

        // O Rift, com a rota pronta
        board("West Village", "Motes: 1,000");
        tab("Area: The Rift", "Profile: Apple");
        server("tp @a -66.5 79.1 -80.5 180 10");
        ctx.waitTicks(25);
        tell("RIFT RACING Race started! Good luck!");
        settle(400);
        inWorld("corrida-rift", 0xC9B8FF, 400);
        tell("RIFT RACING Race cancelled! You left the racing area!");

        // A galinha do Jerry: cada argola é aprendida na passagem e aparece na tentativa seguinte
        board("Jerry's Workshop", "Purse: 60,000,000");
        tab("Area: Jerry's Workshop", "Profile: Apple");
        ctx.runOnClient(mc -> cfg().hoops.clear());
        server("tp @a 60 100 30 -90 0");
        ctx.waitTicks(25);
        actionBar("CHICKEN RACING 00:01.000     0/9   JUMP");
        for (int i = 1; i <= 3; i++) {
            server("tp @a " + (60 + i * 10) + " 100 30 -90 0");
            ctx.waitTicks(8);
            actionBar("CHICKEN RACING 00:0" + (1 + i * 2) + ".000     " + i + "/9   JUMP");
        }
        check(is(mc -> cfg().hoops.size() == 3 && Math.abs(cfg().hoops.get("0.2")[0] - 80) < 1), "as argolas aprendidas: " + ctx.computeOnClient(mc -> cfg().hoops.keySet().toString()));
        server("tp @a 60 100 30 -90 0");
        ctx.waitTicks(8);
        actionBar("CHICKEN RACING 00:00.500     0/9   JUMP");
        inWorld("corrida-galinha", 0x9BE8BF, 30);
        ctx.waitTicks(70);
        ctx.runOnClient(mc -> cfg().hoops.clear());
        server("gamemode survival @a");
        server("tp @a 0.5 -60 0.5 0 10");
        ctx.waitTicks(20);
        ok("corridas a pé");
    }

    /** O meio da linha {@code n} do painel ao lado, com o mouse em cima. */
    private void overLine(int n) {
        double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        int[] at = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ProfitPanel.at(n));
        ctx.getInput().setCursorPos(at[0] * gui, at[1] * gui);
        ctx.waitTicks(3);
    }

    private void visitorList() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().visitorBook = false); // aqui só a lista de compras; o custo tem prova própria
        platform(60, 74, 60, 30);
        server("setblock 60 74 62 oak_sign");
        board("The Garden", "Purse: 60,000,000");
        tab("Area: Garden", "Visitors: (2)", " Librarian", " Jack");
        ctx.runOnClient(mc -> {
            Market.set(Prices.parse("{\"products\":{\"ENCHANTED_POTATO\":{\"quick_status\":{\"sellPrice\":500,\"buyPrice\":520}},\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1200,\"buyPrice\":1250}}}}", "{}"));
            ItemDrawer.set(items("ENCHANTED_DIAMOND\tEnchanted Diamond\tDIAMOND\t0\t\t-1\t1\tUNCOMMON\t\t1280\t0\t"));
            mc.player.getInventory().clearContent();
        });
        ctx.waitTicks(25);
        open(InventoryScreen.class);
        ctx.waitTicks(6);
        check(ranking().isEmpty(), "sem visitante, a lista apareceu: " + ranking());
        esc();
        world.getServer().runOnServer(x -> x.getPlayerList().getPlayers().getFirst().getInventory().setItem(3, real(Items.POTATO, "Enchanted Potato", "ENCHANTED_POTATO", 10)));
        ctx.waitTicks(5);
        chest("Librarian", Map.of(13, lore(named(Items.PLAYER_HEAD, "Librarian"), "Times Visited: 3"),
                29, lore(named(Items.EMERALD, "Accept Offer"), "Items Required:", " Enchanted Potato x12", "", "Rewards:")));
        check(ctx.computeOnClient(mc -> ranking()).toString().contains("Enchanted Potato"), "ao lado do visitante: " + ranking());
        esc();
        chest("Jack", Map.of(13, lore(named(Items.PLAYER_HEAD, "Jack"), "Times Visited: 1"),
                29, lore(named(Items.EMERALD, "Accept Offer"), "Items Required:", " Enchanted Potato x30", " Enchanted Diamond x5", "", "Rewards:")));
        ctx.waitTicks(5);
        List<String> both = ctx.computeOnClient(mc -> ranking());
        check(both.size() == 2 && both.getFirst().startsWith("Enchanted Potato |") && both.getFirst().endsWith("| tem 10 de 42, 16.6k | 32") && both.get(1).endsWith("| 5"), "os dois visitantes: " + both);
        shots("compras-visitante");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        open(InventoryScreen.class);
        ctx.waitTicks(6);
        check(ctx.computeOnClient(mc -> ranking()).equals(both), "no inventário: " + ranking());
        overLine(0);
        shots("compras-inventario");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        overLine(0);
        ctx.takeScreenshot("compras-nota");
        sent.clear();
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        ctx.waitTicks(3);
        check(sent.equals(List.of("gfs ENCHANTED_POTATO 32")), "o botão direito mandou " + sent);
        sent.clear();
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
        check(sent.equals(List.of("bz Enchanted Potato")), "o clique mandou " + sent);
        esc();
        chest("Farming ➜ Enchanted Potato", Map.of(10, named(Items.HOPPER, "Buy Instantly")));
        check(ctx.computeOnClient(mc -> ranking()).equals(both), "no Bazar: " + ranking());
        ctx.takeScreenshot("compras-bazar");
        esc();
        chest("SkyMart", Map.of(10, named(Items.HOPPER, "Outra coisa")));
        check(ranking().isEmpty(), "em outro menu a lista não aparece: " + ranking());
        esc();
        openSign("", "^^^^^^^^^^^^^^^", "Enter amount", "to order");
        ctx.waitTicks(3);
        ctx.takeScreenshot("compras-placa");
        var sign = ctx.computeOnClient(mc -> (com.exemplo.paivapack.hud.SignText) mc.gui.screen());
        ctx.getInput().pressKey(GLFW.GLFW_KEY_TAB);
        ctx.waitTicks(3);
        String line = ctx.computeOnClient(mc -> sign.paivapack$line(0));
        check(line.equals("32") && is(mc -> mc.gui.screen() == null), "a placa sugeriu " + line);
        tell("OFFER ACCEPTED with Jack (UNCOMMON)");
        ctx.waitTicks(3);
        open(InventoryScreen.class);
        ctx.waitTicks(6);
        check(ranking().size() == 1 && ranking().getFirst().endsWith("| 2"), "depois de atender Jack: " + ranking());
        ctx.runOnClient(mc -> cfg().visitorList = false);
        esc();
        open(InventoryScreen.class);
        ctx.waitTicks(6);
        check(ranking().isEmpty(), "desligada, a lista apareceu");
        ctx.runOnClient(mc -> {
            cfg().visitorList = true;
            cfg().visitorBook = true;
        });
        esc();
        ok("compras dos visitantes");
    }

    private void savedPlaces() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Village", "Purse: 60,000,000");
        tab("Area: Hub", "Profile: Apple");
        server("tp @a 0 -60 0 0 0");
        ctx.runOnClient(mc -> cfg().places.clear());
        ctx.waitTicks(25);
        int before = ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.Labels.shown());
        command("/waypoint");
        settle(600);
        shots("lugares-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("where");
        ctx.getInput().typeChars("casa");
        tap("save");
        check(is(mc -> cfg().places.isEmpty()), "salvou sem coordenada");
        ctx.takeScreenshot("lugares-erro");
        tap("name");
        ctx.getInput().typeChars("Casa do Ferreiro");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_TAB);
        ctx.waitTicks(2);
        for (int i = 0; i < 4; i++) ctx.getInput().pressKey(GLFW.GLFW_KEY_BACKSPACE);
        ctx.getInput().typeChars("0/-50/60");
        ctx.takeScreenshot("lugares-escrito");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(3);
        check(is(mc -> cfg().places.size() == 1 && cfg().places.getFirst().name.equals("Casa do Ferreiro") && cfg().places.getFirst().at(0, -50, 60, "Hub")), "o lugar não foi salvo");
        tap("me");
        tap("save");
        check(is(mc -> cfg().places.size() == 2 && cfg().places.get(1).at(0, -60, 0, "Hub")), "usar onde estou");
        ctx.runOnClient(mc -> cfg().places.add(new com.exemplo.paivapack.core.SavedPlace("Árvore grande", -300, 82, -20, "The Park")));
        settle(400);
        shots("lugares");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ctx.waitTicks(5);
        int marked = ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.Labels.shown());
        check(marked > before, "o lugar salvo não apareceu no mundo: " + before + " e " + marked);
        ctx.takeScreenshot("lugares-mundo");
        // As marcas do chat saem com o comando; as salvas ficam
        tell("[MVP+] Ana: 40 -50 60");
        tell("Guild > Bia: -40 -50 60");
        check(is(mc -> Waypoints.count() == 2), "as do chat não marcaram");
        command("/limparwaypoints");
        ctx.waitTicks(3);
        check(is(mc -> Waypoints.count() == 0 && cfg().places.size() == 3), "limpar as do chat mexeu nas salvas");
        check(lastChat().contains("2 marcas do chat limpas"), "a resposta: " + lastChat());
        // Em outra ilha, o lugar não aparece
        tab("Area: Garden", "Profile: Apple");
        ctx.waitTicks(25);
        int away = ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.Labels.shown());
        check(away < marked, "o lugar do Hub apareceu no Garden: " + away);
        tab("Area: Hub", "Profile: Apple");
        ctx.waitTicks(25);
        command("/waypoint");
        settle(600);
        tap("delete:Casa do Ferreiro");
        check(is(mc -> cfg().places.size() == 2 && cfg().places.stream().noneMatch(p -> p.name.equals("Casa do Ferreiro"))), "excluir não tirou da lista");
        esc();
        ctx.runOnClient(mc -> cfg().places.clear());
        ok("lugares salvos");
    }

    private void dropList() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Village", "Purse: 60,000,000");
        tab("Area: Hub", "Profile: Apple");
        ctx.waitTicks(25);
        command("/listadrops");
        settle(600);
        shots("lista-vazia");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ctx.runOnClient(mc -> {
            long now = System.currentTimeMillis();
            String[][] fell = {{"Judgement Core", ""}, {"Judgement Core", ""}, {"Beheaded Horror", ""}, {"Warden Heart", ""}, {"Scatha", "EPIC"}, {"Enchanted Book (Chimera I)", ""}};
            for (int i = 0; i < fell.length; i++) {
                var d = new com.exemplo.paivapack.core.DropLog.Drop();
                d.name = fell[i][0];
                d.tier = fell[i][1];
                d.when = now - (fell.length - i) * 7_200_000L;
                com.exemplo.paivapack.world.Drops.log().add(d);
            }
            var chest = new com.exemplo.paivapack.core.RunLog.Loot();
            chest.floor = "F7";
            chest.when = now - 86_400_000L;
            chest.items.add(new com.exemplo.paivapack.core.RunLog.Thing("Necron's Handle", "NECRON_HANDLE", 0));
            com.exemplo.paivapack.world.RunCoach.log().loot(null, chest);
        });
        command("/drops");
        settle(600);
        shots("lista-botao");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("list");
        settle(600);
        tap("drop:2");
        check(is(mc -> com.exemplo.paivapack.Notes.book().has("drop/2")), "clicar marca à mão");
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("drop:22") == null), "o que caiu de verdade não se desmarca");
        shots("lista");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("copy");
        String mine = ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard());
        var read = com.exemplo.paivapack.core.DropList.read(mine);
        check(read != null && read.size() == 7, "o código leva os 7 drops: " + mine);
        ctx.runOnClient(mc -> mc.keyboardHandler.setClipboard("oi"));
        tap("compare");
        settle(300);
        shots("lista-sem-codigo");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        ctx.runOnClient(mc -> mc.keyboardHandler.setClipboard("Party > Amigo: " + com.exemplo.paivapack.core.DropList.code(com.exemplo.paivapack.core.DropList.all().subList(0, 40))));
        tap("compare");
        settle(300);
        shots("lista-amigo");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("show:MISSING");
        settle(600);
        shots("lista-faltam");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("drop:2") == null && ((InkScreen) mc.gui.screen()).spot("drop:3") != null), "Faltam esconde o que já veio");
        tap("show:MINE");
        settle(600);
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("drop:3") == null), "Tenho esconde o que falta");
        tap("drop:2");
        check(is(mc -> !com.exemplo.paivapack.Notes.book().has("drop/2")), "clicar de novo desmarca");
        esc();
        System.out.println("[TESTE] OK: lista de drops");
    }

    private void challenges() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Village", "Purse: 60,000,000");
        tab("Area: Hub", "Profile: Apple");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> {
            com.exemplo.paivapack.world.RunCoach.log().runs().clear();
            var book = com.exemplo.paivapack.Notes.book();
            book.under("extrato.").keySet().forEach(k -> book.remove("extrato." + k));
        });
        command("/desafios");
        settle(600);
        shots("desafios-vazio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ctx.runOnClient(mc -> {
            long now = System.currentTimeMillis();
            String me = mc.getUser().getName();
            for (int i = 10; i >= 0; i--) {
                var run = new com.exemplo.paivapack.core.RunLog.Run();
                run.floor = "F7";
                run.when = i == 0 ? now : now - 86_400_000L * 2 - i * 600_000L;
                run.time = i == 0 ? 340_000 : 350_000 + i * 2000;
                var part = new com.exemplo.paivapack.core.TeamRun.Part();
                part.name = me;
                part.secrets = i == 0 ? 7 : 8;
                run.team.add(part);
                if (i % 2 == 1) run.falls.add(new com.exemplo.paivapack.core.RunLog.Fall(me, "Necron", 1));
                com.exemplo.paivapack.world.RunCoach.log().add(run);
            }
            var book = com.exemplo.paivapack.Notes.book();
            long today = com.exemplo.paivapack.world.Purse.today();
            book.set("extrato." + (today - 1) + ".PLAY.in", 20_000_000);
            book.set("extrato." + today + ".PLAY.in", 9_000_000);
            book.set("desafio.ultimo", today - 1);
            book.set("desafio.seguidos", 4);
            book.set("desafio.recorde", 9);
        });
        for (int i = 0; i < 80 && !is(mc -> Alerts.last().equals("Desafio feito") && !Alerts.detail().isEmpty()); i++) ctx.waitTicks(2); // o aviso some em poucos segundos
        alert("Desafio feito");
        check(is(mc -> Alerts.detail().equals("Termine a F7 em menos de 5:50. 5 dias seguidos")), "o detalhe: " + ctx.computeOnClient(mc -> Alerts.detail()));
        ctx.takeScreenshot("desafio-feito");
        ctx.runOnClient(mc -> Alerts.show("limpo", 0xFFFFFF));
        ctx.waitTicks(130);
        alert("limpo");
        command("/desafios");
        settle(800);
        shots("desafios");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        command("/hoje");
        settle(500);
        ctx.takeScreenshot("hoje-desafios");
        tap("challenges");
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.ChallengeScreen), "Desafios não abriu pela lista de hoje");
        esc();
        ok("desafios do dia");
    }

    private void fortune() {
        ctx.getInput().resizeWindow(1920, 1080);
        tell("Profile ID: 0a1b2c3d-7777-2222-3333-444455556666");
        board("Village", "Purse: 60,000,000");
        tab("Area: Hub", "Profile: Apple");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> {
            Market.set(Prices.parse("{\"products\":{}}", "{\"HYPERION\":497000000}"));
            var book = com.exemplo.paivapack.Notes.book();
            book.set("metas.banco", 100_000_000);
            book.under("patrimonio.").keySet().forEach(k -> book.remove("patrimonio." + k));
        });
        server("item replace entity @a hotbar.4 with minecraft:iron_sword[custom_data={id:\"HYPERION\"}]");
        ctx.waitTicks(10);
        command("/patrimonio");
        settle(600);
        double[] now = ctx.computeOnClient(mc -> {
            var d = com.exemplo.paivapack.core.Fortune.days(com.exemplo.paivapack.Notes.book(), com.exemplo.paivapack.world.Purse.today(), 1).getFirst();
            return new double[] {d.coins(), d.items()};
        });
        check(now[0] == 160e6 && now[1] >= 497e6, "o patrimônio de hoje: " + now[0] + " e " + now[1]);
        shots("patrimonio-primeiro");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ctx.runOnClient(mc -> {
            long today = com.exemplo.paivapack.world.Purse.today();
            for (int i = 1; i < 28; i++) if (i % 6 != 0) com.exemplo.paivapack.core.Fortune.note(com.exemplo.paivapack.Notes.book(), today - i, 160e6 - i * 4e6 + (i % 4) * 15e6, 497e6 - (i > 12 ? 200e6 : 0));
        });
        command("/extrato");
        settle(400);
        ctx.takeScreenshot("extrato-patrimonio");
        tap("fortune");
        settle(800);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.FortuneScreen), "Patrimônio não abriu pelo extrato");
        shots("patrimonio");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        ctx.getInput().setCursorPos(1100, 700);
        settle(300);
        ctx.takeScreenshot("patrimonio-mouse");
        tap("span:7");
        settle(500);
        ctx.takeScreenshot("patrimonio-7");
        esc();
        server("clear @a");
        ok("patrimônio no tempo");
    }

    private void dangerBoss() {
        ctx.runOnClient(mc -> {
            var book = com.exemplo.paivapack.Notes.book();
            for (int i = 0; i < 3; i++) com.exemplo.paivapack.core.Danger.died(book, "Boss F6", "Sadan");
            com.exemplo.paivapack.core.Danger.died(book, "Boss F6", "Terracotta Warrior");
            for (int i = 0; i < 5; i++) com.exemplo.paivapack.core.Danger.died(book, "Gravel", "Shadow Assassin");
            com.exemplo.paivapack.core.Danger.died(book, "Museum", "Crypt Lurker");
        });
        board("The Catacombs (F6)", "Cleared: 0% (0)");
        tab("Dungeon: Catacombs", "Profile: Apple");
        ctx.waitTicks(25);
        for (String line : new String[] {"[NPC] Mort: Here, I found this map when I first entered the dungeon.", "The BLOOD DOOR has been opened!", "[BOSS] The Watcher: You have proven yourself. You may pass."}) tell(line);
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> Alerts.show("limpo", 0xFFFFFF));
        tell("[BOSS] Sadan: So you made it all the way here... Now you wish to defy me? Sadan?!");
        ctx.waitTicks(25);
        check(is(mc -> Dungeon.run().inBoss()), "não entrou no boss do F6: " + ctx.computeOnClient(mc -> Dungeon.run().phase()));
        alert("Cuidado aqui");
        check(is(mc -> Alerts.detail().equals("Você já morreu 4 vezes aqui. Quem mais mata: Sadan")), "o detalhe: " + ctx.computeOnClient(mc -> Alerts.detail()));
        settle(300);
        ctx.takeScreenshot("cuidado");
        ctx.runOnClient(mc -> Alerts.show("limpo", 0xFFFFFF));
        tell(" ☠ You were killed by Sadan and became a ghost.");
        ctx.waitTicks(25);
        check(is(mc -> com.exemplo.paivapack.core.Danger.places(com.exemplo.paivapack.Notes.book()).stream().anyMatch(p -> p.name().equals("Boss F6") && p.deaths() == 5)), "a morte não entrou na conta");
        alert("limpo");
        command("/morte");
        settle(500);
        shots("morte-com-lugares");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("places");
        settle(600);
        shots("morte-lugares");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        ok("onde você costuma morrer");
    }

    private void slang() {
        tell("§b[MVP+] Leo§f: §fwts hype at lbin");
        List<String> words = new ArrayList<>();
        ctx.runOnClient(mc -> ((net.minecraft.client.multiplayer.chat.GuiMessage) chatList(mc, "allMessages").getFirst()).content().visit((style, text) -> {
            if (style.getHoverEvent() instanceof net.minecraft.network.chat.HoverEvent.ShowText said) words.add(text.replaceAll("§.", "") + " = " + said.value().getString());
            return java.util.Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY));
        System.out.println("[TESTE] gírias: " + words);
        check(words.size() == 3 && words.getFirst().equals("wts = wts: quero vender (want to sell)"), "gírias: " + words);
        ctx.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.ChatScreen("", false)));
        settle(500);
        ctx.takeScreenshot("girias");
        esc();
        ctx.runOnClient(mc -> cfg().slangHints = false);
        tell("§b[MVP+] Leo§f: §fwtb term");
        check(is(mc -> !((net.minecraft.client.multiplayer.chat.GuiMessage) chatList(mc, "allMessages").getFirst()).content().toString().contains("ShowText")), "desligado, ainda explicou");
        ctx.runOnClient(mc -> cfg().slangHints = true);
        ok("gírias explicadas");
    }

    private void bestHours() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            long now = System.currentTimeMillis();
            for (int day = 4; day >= 0; day--) {
                for (int i = 0; i < 9; i++) {
                    var r = new com.exemplo.paivapack.core.RunLog.Run();
                    r.floor = "F7";
                    r.when = now - day * 86_400_000L - (9 - i) * 600_000L;
                    r.time = i < 6 ? 300_000 : 345_000;
                    r.score = 300;
                    com.exemplo.paivapack.world.RunCoach.log().add(r);
                }
            }
            com.exemplo.paivapack.world.RunCoach.tired();
            com.exemplo.paivapack.world.RunCoach.tired();
        });
        ctx.waitTicks(3);
        String said = "Suas 3 últimas corridas foram 0:45 mais lentas que as primeiras desta sessão.";
        check(written().split(java.util.regex.Pattern.quote(said), -1).length == 2, "o aviso devia vir uma vez: " + written());
        command("/treinador");
        settle(900);
        shots("treinador-quando-joga-melhor");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        ok("quando você joga melhor");
    }

    private void bestPartner() {
        ctx.getInput().resizeWindow(1920, 1080);
        command("/gente");
        settle(600);
        tap("sort:best");
        settle(600);
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("person:Ana") != null && ((InkScreen) mc.gui.screen()).spot("person:Bia") == null), "a Bia esteve em todas: não há com o que comparar");
        tap("person:Ana");
        settle(600);
        shots("gente-com-quem-vai-melhor");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("sort:recent");
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("person:Bia") != null), "os recentes sumiram");
        esc();
        ctx.runOnClient(mc -> cfg().bestPartner = false);
        command("/gente");
        settle(300);
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("sort:best") == null), "desligado, a escolha some");
        ctx.runOnClient(mc -> cfg().bestPartner = true);
        esc();
        ok("com quem você vai melhor");
    }

    private void beforeLeaving() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Dwarven Mines");
        tab("Area: Dwarven Mines", "Forges:", " 1) Drill Motor: Ready!", " 2) EMPTY", " 3) EMPTY", " 4) LOCKED");
        ctx.waitTicks(25);
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(25);
        press(GLFW.GLFW_KEY_ESCAPE);
        settle(300);
        check(is(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.PauseScreen), "o Esc não abriu o menu do jogo");
        List<String> all = ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.BeforeLeaving.shown().stream().map(l -> l.text()).toList());
        System.out.println("[TESTE] antes de sair: " + all);
        check(all.contains("2 forjas vazias") && all.stream().anyMatch(l -> l.startsWith("Falta hoje (")), "antes de sair: " + all);
        shots("antes-de-sair");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(5);
        double[] at = ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.BeforeLeaving.middle(all.size() - 1));
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.waitTicks(3);
        ctx.takeScreenshot("antes-de-sair-mouse");
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(10);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.TodayScreen), "o clique não abriu a lista do dia: " + ctx.computeOnClient(mc -> "" + mc.gui.screen()));
        esc();
        ctx.runOnClient(mc -> cfg().beforeLeaving = false);
        press(GLFW.GLFW_KEY_ESCAPE);
        settle(200);
        check(is(mc -> com.exemplo.paivapack.hud.BeforeLeaving.shown().isEmpty()), "desligada, a lista ainda aparece");
        ctx.runOnClient(mc -> cfg().beforeLeaving = true);
        esc();
        ok("antes de sair");
    }

    /** Minhas salas vizinhas estão prontas e a Ana está ao lado de uma livre. */
    private void leapAdvice(byte[] map) {
        int[][] parts = {{30, 10, 6, 6, 34}, {65, 41, 1, 4, 0}, {70, 41, 6, 4, 63}};
        for (int[] p : parts) for (int y = p[1]; y < p[1] + p[3]; y++) for (int x = p[0]; x < p[0] + p[2]; x++) map[y * 128 + x] = (byte) p[4];
        ctx.runOnClient(mc -> {
            cfg().leapMenu = cfg().leapAdvice = true;
            mc.getConnection().handleMapItemData(new net.minecraft.network.protocol.game.ClientboundMapItemDataPacket(new net.minecraft.world.level.saveddata.maps.MapId(777), (byte) 0, true,
                    java.util.Optional.empty(), java.util.Optional.of(new net.minecraft.world.level.saveddata.maps.MapItemSavedData.MapPatch(0, 0, 128, 128, map))));
        });
        ctx.waitTicks(12);
        var leaps = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.DungeonMap.leaps());
        check(leaps.size() == 2 && leaps.get("Ana").best() && leaps.get("Ana").doors() == 1 && !leaps.get("Bia").best(), "para quem pular: " + leaps);
        chest("Spirit Leap", Map.of(11, named(Items.PLAYER_HEAD, "Ana"), 15, named(Items.PLAYER_HEAD, "Bia")));
        settle(400);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.inventory.LeapMenu), "o menu de pulo não abriu");
        shots("pulo-com-dica");
        esc();
        ctx.waitTicks(5);
        ok("para quem pular");
    }

    /** O fim da corrida guarda o replay; a tela é vista com uma corrida de cinco minutos montada aqui. */
    private void replay(byte[] map) {
        ctx.waitTicks(30);
        tell("              ☠ Defeated Maxor, Storm, Goldor, and Necron in 5m 40s");
        ctx.waitTicks(10);
        var last = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.RunCoach.log().last());
        var real = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.RunReplays.of(last));
        check(real != null, "a corrida não guardou o replay");
        String names = real.people().stream().map(com.exemplo.paivapack.core.Replay.Person::name).toList().toString();
        check(names.contains("Ana") && names.contains("Bia") && real.at(0, 0) != null && real.at(1, 0) != null, "quem está no replay: " + names);

        var made = new com.exemplo.paivapack.core.Replay();
        var cells = new int[][] {{1, 0}, {2, 0}, {3, 0}, {4, 0}, {4, 1}, {4, 2}, {3, 1}, {2, 1}, {2, 2}, {1, 1}, {0, 1}, {0, 2}, {1, 2}, {3, 2}, {3, 3}, {2, 3}, {1, 3}, {0, 3}, {0, 4}, {1, 4}};
        int[][] marks = {{70, 30, 119}, {30, 10, 34}, {10, 30, 34}, {10, 50, 30}, {50, 70, 34}, {30, 90, 34}, {70, 70, 30}};
        byte[] now = map.clone();
        for (int step = 0; step <= marks.length; step++) {
            if (step > 0) {
                int[] m = marks[step - 1];
                for (int y = m[1]; y < m[1] + 6; y++) for (int x = m[0]; x < m[0] + 6; x++) now[y * 128 + x] = (byte) m[2];
            }
            made.scene(step * 36_000L, com.exemplo.paivapack.core.DungeonGrid.of(now, 128));
        }
        List<com.exemplo.paivapack.core.Replay.Person> team = List.of(new com.exemplo.paivapack.core.Replay.Person("Leo", 0x55C7F2), new com.exemplo.paivapack.core.Replay.Person("Ana", 0xF2A6E0),
                new com.exemplo.paivapack.core.Replay.Person("Bia", 0xFFB86B), new com.exemplo.paivapack.core.Replay.Person("Caio", 0xFF7A7A), new com.exemplo.paivapack.core.Replay.Person("Duda", 0xB99CFF));
        for (int ms = 0; ms <= 300_000; ms += 500) {
            List<float[]> at = new ArrayList<>();
            for (int p = 0; p < 5; p++) {
                double place = (p * 4 + ms / 15_000.0) % cells.length;
                int i = (int) place;
                float f = (float) Math.min(1, (place - i) * 2);
                int[] a = cells[i];
                int[] b = cells[(i + 1) % cells.length];
                at.add(new float[] {13 + 20 * (a[0] + (b[0] - a[0]) * f) + 3 * (float) Math.sin(ms / 900.0 + p), 13 + 20 * (a[1] + (b[1] - a[1]) * f) + 3 * (float) Math.cos(ms / 700.0 + p)});
            }
            made.frame(ms, team, at);
        }
        made.name(new com.exemplo.paivapack.core.DungeonGrid.Cell(1, 1), "Altar-6");
        made.name(new com.exemplo.paivapack.core.DungeonGrid.Cell(1, 0), "Long-Hall-6");
        ctx.runOnClient(mc -> {
            last.time = 340_000;
            last.falls.add(new com.exemplo.paivapack.core.RunLog.Fall("Caio", "Shadow Assassin", 140_000));
            com.exemplo.paivapack.world.RunReplays.save(last, made);
            mc.gui.hud.getChat().clearMessages(false);
        });
        command("/replay");
        settle(500);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.ReplayScreen), "o /replay não abriu");
        settle(5000);
        ctx.waitTicks(40);
        tap("play");
        settle(300);
        shots("replay");
        tap("who:1");
        settle(300);
        shots("replay-uma-pessoa");
        press(GLFW.GLFW_KEY_ESCAPE); // volta para a tela da corrida
        settle(500);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.RunScreen), "o Esc devia voltar para a corrida");
        shots("corrida-com-replay");
        tap("replay");
        settle(300);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.ReplayScreen), "o botão não abriu o replay");
        press(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(3);
        esc();
        ctx.runOnClient(mc -> cfg().dungeonPanel = true);
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        ctx.waitTicks(30);
        String pace = rows("dungeon").toString();
        check(pace.contains("Salas prontas") && pace.contains(", na melhor "), "sem as salas contra a melhor: " + pace);
        shots("salas-contra-a-melhor");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> cfg().dungeonPanel = false);
        ok("replay da corrida");
    }

    /** Quando volta a primeira Terracotta, ou zero. */
    private static long potEnd() {
        try {
            var f = Class.forName("com.exemplo.paivapack.world.Terracottas").getDeclaredField("back");
            f.setAccessible(true);
            return ((Map<?, ?>) f.get(null)).values().stream().mapToLong(v -> (Long) v).findFirst().orElse(0);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** Por quantos suportes o jogo passou neste tempo: ao passar, ele refaz a posição antiga que o teste estragou. */
    private int visited(int ticks) {
        ctx.runOnClient(mc -> stands(mc).forEach(e -> e.zOld = 1e6));
        ctx.waitTicks(ticks);
        return ctx.computeOnClient(mc -> {
            int n = 0;
            for (var e : stands(mc)) if (e.zOld != 1e6) n++;
            stands(mc).forEach(e -> e.zOld = e.getZ());
            return n;
        });
    }

    private static List<net.minecraft.world.entity.Entity> stands(Minecraft mc) {
        List<net.minecraft.world.entity.Entity> all = new ArrayList<>();
        for (var e : mc.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.decoration.ArmorStand) all.add(e);
        return all;
    }

    /** Uma lista de itens curta: as colunas que faltam no fim de cada linha ficam vazias. */
    private static Catalog items(String text) {
        return Catalog.fromText(text.lines().map(l -> l + "\t".repeat(Math.max(0, 15 - (int) l.chars().filter(c -> c == '\t').count()))).collect(java.util.stream.Collectors.joining("\n")));
    }

    /** Uma lista de mentira, com nomes de verdade e materiais do jogo antigo. */
    private void fakeItems() { fakeItems(""); }

    private void fakeItems(String more) {
        StringBuilder all = new StringBuilder();
        String[] tiers = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"};
        String[] things = {"DIAMOND", "EMERALD", "COAL", "IRON_SWORD", "BOW", "GOLD_INGOT", "BLAZE_ROD", "ENDER_PEARL", "BOOK", "BONE", "SLIME_BALL", "DIAMOND_PICKAXE", "GOLDEN_APPLE", "FEATHER"};
        for (int i = 0; i < 900; i++) all.append("TESTE_" + i + "\tCoisa " + (1000 + i) + "\t" + things[i % things.length] + "\t0\t\t-1\t\t" + tiers[i % 6] + "\t\t0\t0\t\n");
        String[][] real = {{"MITHRIL_ORE", "Mithril", "PRISMARINE_CRYSTALS", "COMMON", "8"}, {"TITANIUM_ORE", "Titanium", "IRON_INGOT", "RARE", "12"},
                {"FINE_RUBY_GEM", "❤ Fine Ruby Gemstone", "REDSTONE", "RARE", "19200"}, {"ENCHANTED_MITHRIL", "Enchanted Mithril", "PRISMARINE_CRYSTALS", "UNCOMMON", "1280"},
                {"UMBER_KEY", "Umber Key", "TRIPWIRE_HOOK", "RARE", "0"}, {"HYPERION", "Hyperion", "IRON_SWORD", "LEGENDARY", "0"}};
        for (String[] r : real) all.append(r[0] + "\t" + r[1] + "\t" + r[2] + "\t0\t\t-1\t\t" + r[3] + "\t\t" + r[4] + "\t0\t\n");
        all.append(more);
        ctx.runOnClient(mc -> {
            ItemDrawer.set(items(all.toString()));
            Market.set(Prices.parse("""
                    {"products":{"MITHRIL_ORE":{"quick_status":{"sellPrice":10,"buyPrice":14}},"TITANIUM_ORE":{"quick_status":{"sellPrice":2000,"buyPrice":2600}},
                    "FINE_RUBY_GEM":{"quick_status":{"sellPrice":41000,"buyPrice":52000}},"UMBER_KEY":{"quick_status":{"sellPrice":90000,"buyPrice":120000}}}}""", "{\"HYPERION\":900000000,\"SHADOW_ASSASSIN_CHESTPLATE\":7500000}"));
        });
    }

    private void itemList() {
        board("Hub");
        tab("Area: Hub");
        fakeItems();
        ctx.waitTicks(20);
        open(InventoryScreen.class);
        ctx.waitTicks(3);
        check(is(mc -> com.exemplo.paivapack.inventory.ItemList.showing() && com.exemplo.paivapack.inventory.ItemList.first()[0] == 906), "a lista não apareceu no inventário");
        shots("lista-ao-lado");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        int[] first = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ItemList.first());
        double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        ctx.getInput().setCursorPos(first[1] * gui, first[2] * gui);
        ctx.waitTicks(2);
        ctx.getInput().scroll(-3);
        ctx.waitTicks(2);
        ctx.takeScreenshot("lista-rolada");
        check(is(mc -> com.exemplo.paivapack.inventory.ItemList.page() == 1), "a roda não virou uma página");
        int[] arrow = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ItemList.next());
        ctx.getInput().setCursorPos(arrow[0] * gui, arrow[1] * gui);
        ctx.waitTicks(2);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(2);
        check(is(mc -> com.exemplo.paivapack.inventory.ItemList.page() == 2), "a seta não virou a página");
        esc();
        chest("Large Chest", Map.of(0, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1)));
        ctx.runOnClient(mc -> ((net.minecraft.client.gui.components.EditBox) mc.gui.screen().children().stream()
                .filter(w -> w instanceof net.minecraft.client.gui.components.EditBox).findFirst().orElseThrow()).setValue("fine ruby"));
        ctx.waitTicks(3);
        check(is(mc -> com.exemplo.paivapack.inventory.ItemList.first()[0] == 1), "a pesquisa não filtrou a lista");
        first = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ItemList.first());
        ctx.getInput().setCursorPos(first[1] * gui, first[2] * gui);
        ctx.waitTicks(2);
        ctx.takeScreenshot("lista-nota");
        sent.clear();
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
        check(sent.equals(List.of("bz Fine Ruby Gemstone")), "o clique na lista mandou " + sent);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof ItemScreen), "o botão direito não abriu o item");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen && com.exemplo.paivapack.inventory.ItemList.showing()), "fechar o item não voltou ao baú com a lista");
        ctx.runOnClient(mc -> ((net.minecraft.client.gui.components.EditBox) mc.gui.screen().children().stream()
                .filter(w -> w instanceof net.minecraft.client.gui.components.EditBox).findFirst().orElseThrow()).setValue(""));
        ctx.runOnClient(mc -> cfg().itemList = false);
        ctx.waitTicks(2);
        check(is(mc -> !com.exemplo.paivapack.inventory.ItemList.showing()), "a lista não desligou");
        ctx.runOnClient(mc -> cfg().itemList = true);
        esc();
        ok("lista de itens ao lado");
    }

    private static List<String> ranking() { return com.exemplo.paivapack.inventory.ProfitPanel.shown(); }

    /** O melhor da Forge, a loja de Bits e quanto rendem os minions, ao lado de cada menu. */
    private void profits() {
        ctx.runOnClient(mc -> {
            catalog();
            Market.set(Prices.parse(resource("precos_bazar.json"), resource("precos_leilao.json")));
        });
        tab("Area: Dwarven Mines");
        board("⏣ The Forge");
        ctx.waitTicks(20);
        chest("The Forge", Map.of(10, named(Items.FURNACE, "Forge Slot 1")));
        for (int i = 0; i < 20 && is(mc -> ranking().isEmpty()); i++) ctx.waitTicks(10);
        List<String> forge = ctx.computeOnClient(mc -> ranking());
        check(forge.size() > 5 && forge.getFirst().contains("HotM"), "forja: " + forge);
        shots("forja-lucro");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        int[] at = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ProfitPanel.at(0));
        ctx.getInput().setCursorPos(at[0] * gui, at[1] * gui);
        ctx.waitTicks(3);
        ctx.takeScreenshot("forja-nota");
        sent.clear();
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
        check(sent.size() == 1 && sent.getFirst().matches("(bz|ahs) .+"), "o clique na forja mandou " + sent);
        ctx.getInput().setCursorPos(at[0] * gui, (at[1] - 18) * gui); // a linha pequena do título
        ctx.waitTicks(2);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
        check(!ctx.computeOnClient(mc -> ranking()).equals(forge), "o clique no título não trocou a ordem");
        esc();
        check(!is(mc -> com.exemplo.paivapack.inventory.ProfitPanel.showing()), "com o menu fechado, o painel ainda escondia os outros");

        tab("Area: Hub");
        board("⏣ Community Center");
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> Market.set(Prices.parse(resource("precos_bazar.json"), "{\"KAT_FLOWER\":1400000,\"HEAT_CORE\":4100000,\"HOLOGRAM\":900000,\"DITTO_BLOB\":1100000,\"BUILDERS_WAND\":11000000,"
                + "\"BLOCK_ZAPPER\":4000000,\"RUNE_SACK\":9000000,\"KISMET_FEATHER\":1700000,\"PORTALIZER\":2500000,\"ENCHANTED_SNOW_BLOCK\":600}")));
        chest("Bits Shop", Map.of(10, lore(real(Items.POPPY, "Kat Flower", "KAT_FLOWER", 1), "Cost", "1 Bits")));
        ctx.waitTicks(5);
        List<String> bits = ctx.computeOnClient(mc -> ranking());
        check(bits.size() > 5 && bits.getFirst().contains(" | 1 Bits | 1.4M"), "bits, com o preço lido da loja: " + bits);
        shots("bits-lucro");
        esc();

        tab("Area: Private Island");
        board("⏣ Your Island");
        ctx.waitTicks(20);
        server("tp @a 0.5 -60 0.5");
        server("summon armor_stand 2.5 -60 2.5 {Small:1b,NoGravity:1b}");
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> {
            for (var e : mc.level.entitiesForRendering()) {
                if (e instanceof net.minecraft.world.entity.decoration.ArmorStand && e.blockPosition().equals(new net.minecraft.core.BlockPos(2, -60, 2))) {
                    net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(mc.player, mc.level, net.minecraft.world.InteractionHand.MAIN_HAND, e, null);
                }
            }
        });
        chest("Snow Minion XI", Map.of(4, lore(named(Items.PLAYER_HEAD, "Snow Minion XI"), "Time Between Actions: 5.2s", "Max Storage: 960"),
                19, real(Items.LAVA_BUCKET, "Enchanted Lava Bucket", "ENCHANTED_LAVA_BUCKET", 1), 37, real(Items.PISTON, "Super Compactor 3000", "SUPER_COMPACTOR_3000", 1),
                46, real(Items.DIAMOND, "Diamond Spreading", "DIAMOND_SPREADING", 1), 21, real(Items.SNOW_BLOCK, "Enchanted Snow Block", "ENCHANTED_SNOW_BLOCK", 32)));
        ctx.waitTicks(5);
        List<String> snow = ctx.computeOnClient(mc -> ranking());
        check(snow.stream().anyMatch(l -> l.startsWith("Enchanted Snow Block | 52 por dia | 31.2k")) && snow.contains("Ilha toda, 1 minion visto |  | "), "minion: " + snow);
        shots("minion-lucro");
        esc();
        ctx.waitTicks(15);
        row("minions", "Minions vistos", "1");
        shots("minions-painel");
        server("kill @e[type=armor_stand]");
        ctx.waitTicks(100);
        check(is(mc -> com.exemplo.paivapack.inventory.MinionMemory.book().places().isEmpty()), "o minion que saiu continua na conta");
        ok("lucro da forja, dos bits e dos minions");
    }

    private void sacks(String added, String removed) {
        server("tellraw @a [{\"text\":\"[Sacks] \"},{\"text\":\"+1 items\",\"hover_event\":{\"action\":\"show_text\",\"value\":\"Added items:\\n  " + added
                + "\\n\"}},{\"text\":\", -1 items\",\"hover_event\":{\"action\":\"show_text\",\"value\":\"Removed items:\\n  " + removed + "\\n\"}}]");
        ctx.waitTicks(8);
    }

    /** O NPC pergunta e o mod continua a conversa, menos quando a escolha é do jogador. */
    private void npcTalk() {
        List<String> clicks = new CopyOnWriteArrayList<>();
        ctx.runOnClient(mc -> {
            try {
                var f = net.minecraft.network.Connection.class.getDeclaredField("channel");
                f.setAccessible(true);
                ((io.netty.channel.Channel) f.get(mc.getConnection().getConnection())).pipeline().addLast("ouvinte", new io.netty.channel.ChannelOutboundHandlerAdapter() {
                    @Override
                    public void write(io.netty.channel.ChannelHandlerContext c, Object packet, io.netty.channel.ChannelPromise done) throws Exception {
                        if (packet instanceof net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket p) clicks.add(p.id().getPath());
                        super.write(c, packet, done);
                    }
                });
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
        sent.clear();
        says("[Who are you?]", "a", "[Bye]", "b");
        ctx.waitTicks(15);
        check(clicks.isEmpty(), "desligado, respondeu " + clicks);
        press(GLFW.GLFW_KEY_Y);
        check(clicks.isEmpty() && com.exemplo.paivapack.hud.Alerts.last().contains("[Who are you?]"), "a tecla devia mostrar a opção: " + com.exemplo.paivapack.hud.Alerts.last());
        press(GLFW.GLFW_KEY_Y);
        check(clicks.equals(List.of("a")), "a tecla não respondeu ao NPC: " + clicks);
        ctx.runOnClient(mc -> cfg().npcTalk = true);
        says("[Tell me more!]", "c", "[Bye]", "d");
        ctx.waitTicks(15);
        check(clicks.equals(List.of("a", "c")), "não continuou a conversa: " + clicks);
        check(lastChat().contains("Respondi: [Tell me more!]") && !com.exemplo.paivapack.hud.Alerts.last().contains("Respondi"), "não disse no chat o que respondeu: " + lastChat());
        ctx.takeScreenshot("conversa-npc");
        says("[Tell me more!]", "c", "[Bye]", "d");
        says("[Yes]", "e", "[No]", "f");
        ctx.waitTicks(15);
        says("[Buy tip]", "g", "[Bye]", "h");
        ctx.waitTicks(15);
        check(clicks.size() == 2, "respondeu o que era do jogador: " + clicks);
        ctx.getInput().holdKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        says("[And then?]", "i", "[Bye]", "j");
        ctx.waitTicks(15);
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        check(clicks.size() == 2, "com Shift quem responde é o jogador: " + clicks);
        server("tellraw @a [\"Select an option: \",{text:\"[Sure thing!]\",click_event:{action:\"run_command\",command:\"/selectnpcoption carnival r_2_1\"}}]");
        ctx.waitTicks(15);
        check(sent.equals(List.of("selectnpcoption carnival r_2_1")), "o botão antigo mandou " + sent);
        ctx.runOnClient(mc -> cfg().npcTalk = false);
        ok("conversa com NPC");
    }

    private void says(String first, String a, String second, String b) {
        server("tellraw @a [\"Select an option: \",{text:\"\\n  ➜ " + first + "\",click_event:{action:\"custom\",id:\"teste:" + a + "\"}},{text:\"\\n  ➜ " + second
                + "\",click_event:{action:\"custom\",id:\"teste:" + b + "\"}}]");
    }

    /** As linhas que o mod acrescenta no placar do jogo. */
    private List<String> side() {
        return ctx.computeOnClient(mc -> {
            var scores = mc.level.getScoreboard();
            var shown = com.exemplo.paivapack.world.SkyBlock.sidebar(scores.listPlayerScores(scores.getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR)));
            return shown.stream().filter(l -> l.display() != null).map(l -> l.display().getString()).toList();
        });
    }

    private void mineProfit() {
        server("clear @a");
        tab("Area: Dwarven Mines", "Powders:", " Mithril: 1,000", " Gemstone: 45,000");
        board("⏣ The Mist", "Purse: 1,234,567");
        tab("Area: Dwarven Mines", "Soulflow: 45,120", "Powders:", " Mithril: 1,000", " Gemstone: 45,000");
        ctx.waitTicks(30);
        List<String> side = side();
        check(side.equals(List.of("Soulflow: 45,120")), "o Soulflow não entrou no placar do jogo: " + side);
        shots("placar-do-jogo");
        row("lucromina", "Comece a minerar", "");
        ctx.waitTicks(55); // o inventário assenta em três segundos
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(3, real(Items.IRON_INGOT, "Titanium", "TITANIUM_ORE", 64)));
        ctx.waitTicks(12);
        sacks("+12,000 Mithril (Mining Sack)", "-5 Coal (Mining Sack)");
        tab("Area: Dwarven Mines", "Powders:", " Mithril: 3,500", " Gemstone: 45,000");
        tell("Mithril Miner Commission Complete! Visit the King to claim your rewards!");
        ctx.waitTicks(30);
        row("lucromina", "Comissões", "1");
        row("lucromina", "Total", "248k");
        row("lucromina", "Titanium  64", "128k");
        row("lucromina", "Mithril  12k", "120k");
        tell("New buff: Gain +100 Mining Speed.");
        check(!is(mc -> com.exemplo.paivapack.hud.Alerts.last().contains("Sky Mall")), "o Sky Mall comum não devia avisar");
        tell("New buff: 10x chance to find Golden and Diamond Goblins.");
        alert("10x Goblin no Sky Mall!");
        settle(600);
        shots("sky-mall");
        shots("lucro-painel");
        chest("Large Chest", Map.of(0, real(Items.IRON_INGOT, "Titanium", "TITANIUM_ORE", 64)));
        esc();
        ctx.waitTicks(12);
        row("lucromina", "Total", "248k");
        fakeItems("SHADOW_ASSASSIN_CHESTPLATE\tShadow Assassin Chestplate\tLEATHER_CHESTPLATE\t0\t\t-1\t\tEPIC\tCHESTPLATE\t0\t0\t\n");
        // Trocar de loadout: a armadura chega no corpo sem menu nenhum aberto, e a de antes cai no inventário
        check(is(mc -> com.exemplo.paivapack.core.MineLedger.gear("SHADOW_ASSASSIN_CHESTPLATE", com.exemplo.paivapack.inventory.ItemDrawer.catalog().get("SHADOW_ASSASSIN_CHESTPLATE").category())), "o catálogo não diz que é armadura");
        world.getServer().runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, real(Items.LEATHER_CHESTPLATE, "Shadow Assassin Chestplate", "SHADOW_ASSASSIN_CHESTPLATE", 1));
            player.getInventory().setItem(9, real(Items.LEATHER_CHESTPLATE, "Shadow Assassin Chestplate", "SHADOW_ASSASSIN_CHESTPLATE", 1));
        });
        ctx.waitTicks(30);
        check(is(mc -> !mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty()), "a armadura do teste não chegou");
        check(is(mc -> com.exemplo.paivapack.world.MineProfit.session().under("mina.").keySet().stream().noneMatch(k -> k.contains("SHADOW"))), "a troca de loadout virou lucro: " + rows("lucromina"));
        row("lucromina", "Total", "248k");
        tab("Area: Crystal Hollows", "Powders:", " Mithril: 3,500", " Gemstone: 45,000");
        ctx.waitTicks(30);
        tell("  CHEST LOCKPICKED");
        sacks("+40 ❤ Fine Ruby Gemstone (Gemstone Sack)", "-5 Coal (Mining Sack)");
        ctx.waitTicks(25);
        row("lucromina", "Total", "1.8M");
        // A Gold Mine virou Golemforge em dezembro de 2026
        tab("Area: Golemforge", "Powders:", " Mithril: 3,500", " Gemstone: 45,000");
        ctx.waitTicks(30);
        sacks("+10 ❤ Fine Ruby Gemstone (Gemstone Sack)", "-5 Coal (Mining Sack)");
        ctx.waitTicks(25);
        check(is(mc -> !com.exemplo.paivapack.world.MineProfit.session().under("mina.gold.item.").isEmpty()), "a Golemforge não entrou no lucro");
        shots("lucro-golemforge");
        tab("Area: Crystal Hollows", "Powders:", " Mithril: 3,500", " Gemstone: 45,000");
        ctx.waitTicks(30);
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.MineProfit.session().add("mina.dwarven.time", 1_500_000));
        ctx.waitTicks(25);
        shots("lucro-hora");
        command("/lucro");
        look("lucro");
        tap("place:hollows");
        look("lucro-lugar");
        tap("orders");
        ctx.waitTicks(25);
        check(is(mc -> cfg().mineOrders), "a ordem de venda não ligou");
        tap("instant");
        tap("restart");
        tap("restart");
        ctx.waitTicks(3);
        look("lucro-vazio");
        check(is(mc -> com.exemplo.paivapack.world.MineProfit.session().under("mina.").isEmpty()), "não zerou");
        esc();
        ok("lucro da mineração");
    }

    private void small() {
        ctx.runOnClient(mc -> {
            cfg().sessionPanel = cfg().serverPanel = true;
            cfg().shortcuts.clear();
            for (String c : new String[] {"warp hub", "bz", "pets", "wardrobe", "warp dungeon_hub", "storage"}) cfg().shortcuts.add(new com.exemplo.paivapack.core.Shortcut("", false, false, false, c));
        });
        tab("Area: Crystal Hollows");
        board("Purse: 1,000,000", "⏣ Magma Fields");
        ctx.waitTicks(25);
        check(is(mc -> com.exemplo.paivapack.hud.ScreenExtras.title().equals("Magma Fields")), "o lugar não apareceu");
        ctx.takeScreenshot("lugar");
        for (String name : new String[] {"[Lv5] Worm 5/5❤", "[Lv5] Worm 5/5❤", "[Lv10] Scatha 5/5❤"}) {
            server("summon armor_stand 0.5 -60 6.5 {Invisible:1b,Marker:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:\"" + name + "\",Tags:[\"alvo\"]}");
            ctx.waitTicks(8);
        }
        row("scatha", "Scathas", "1");
        row("scatha", "Minhocas", "2");
        server("kill @e[tag=alvo]");
        tell("You earned 1,500 Motes in this match!");
        tell("CAPTURE! You caught a Foxtrot and got 3x Foxtrot Shard!");
        tell("CAPTURE! You caught a Wumpa and got 1x Wumpa Shard!");
        alert("Wumpa");
        board("Purse: 1,250,000", "⏣ Magma Fields");
        ctx.waitTicks(15);
        check(rows("cronometros").contains("Ubik"), "tempos: " + rows("cronometros"));
        row("sessao", "Bolsa", "+250k");
        check(rows("safari").contains("1/9"), "safari: " + rows("safari"));
        check(rows("servidor").contains("FPS"), "servidor: " + rows("servidor"));
        bar("300/2000❤     350❈ Defense     900/1000✎ Mana");
        ctx.waitTicks(40);
        bar("300/2000❤     350❈ Defense     900/1000✎ Mana");
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        shots("pequenas");
        aligned("scatha", "safari", "cronometros", "sessao");

        // A roda: segura, aponta para cima e solta
        sent.clear();
        ctx.getInput().holdKey(GLFW.GLFW_KEY_V);
        ctx.waitTicks(10);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.WheelScreen), "a roda não abriu");
        ctx.getInput().setCursorPos(427, 100);
        ctx.waitTicks(10);
        ctx.takeScreenshot("roda");
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_V);
        ctx.waitTicks(5);
        check(sent.equals(List.of("warp hub")), "a roda mandou " + sent);
        check(is(mc -> mc.gui.screen() == null), "a roda não fechou");

        // O último botão do chat sai com uma tecla, uma vez só
        sent.clear();
        server("tellraw @a {text:\"Ana convidou você\",click_event:{action:\"run_command\",command:\"/party accept Ana\"}}");
        ctx.waitTicks(12);
        press(GLFW.GLFW_KEY_Y);
        check(sent.isEmpty() && com.exemplo.paivapack.hud.Alerts.last().contains("/party accept Ana"), "o primeiro aperto não mostrou o comando: " + com.exemplo.paivapack.hud.Alerts.last());
        press(GLFW.GLFW_KEY_Y);
        press(GLFW.GLFW_KEY_Y);
        check(sent.equals(List.of("party accept Ana")), "a tecla do botão mandou " + sent);
        npcTalk();

        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{}}", "{\"HYPERION\":497000000}")));
        ItemStack sword = real(Items.IRON_SWORD, "Heroic Hyperion", "HYPERION", 1);
        sword.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Damage: +260"), Component.literal("Strength: +150"), Component.literal("LEGENDARY DUNGEON SWORD"))));
        CustomData.update(DataComponents.CUSTOM_DATA, sword, t -> {
            CompoundTag e = new CompoundTag();
            e.putInt("sharpness", 6);
            t.put("enchantments", e);
        });
        ItemStack old = real(Items.STONE_SWORD, "Aspect of the End", "ASPECT_OF_THE_END", 1);
        old.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Damage: +100"), Component.literal("Strength: +100"), Component.literal("Intelligence: +50"), Component.literal("RARE SWORD"))));
        ItemStack buy = named(Items.GOLD_NUGGET, "Buy Item Right Now");
        buy.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Price: 900,000,000 coins"))));
        chest("BIN Auction View", Map.of(13, sword, 31, buy, 0, old));
        ctx.waitTicks(10);
        alert("Caro: vale 497M");
        hover(0);
        press(GLFW.GLFW_KEY_K);
        hover(13);
        ctx.waitTicks(3);
        check(tooltip(13).contains("Strength  +50"), "a comparação não apareceu");
        ctx.takeScreenshot("comparar");
        double[] at = ctx.computeOnClient(mc -> new double[] {mc.mouseHandler.xpos(), mc.mouseHandler.ypos()});
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().closeContainer());
        ctx.waitTicks(3);
        chest("Segundo", Map.of());
        double[] now = ctx.computeOnClient(mc -> new double[] {mc.mouseHandler.xpos(), mc.mouseHandler.ypos()});
        check(Math.abs(at[0] - now[0]) < 2 && Math.abs(at[1] - now[1]) < 2, "o mouse saiu do lugar: " + at[0] + "," + at[1] + " para " + now[0] + "," + now[1]);
        esc();

        ItemStack tall = named(Items.PAPER, "Descrição comprida");
        tall.set(DataComponents.LORE, new ItemLore(java.util.stream.IntStream.range(0, 90).mapToObj(i -> (Component) Component.literal("Linha " + i)).toList()));
        ItemStack wide = named(Items.BOOK, "Descrição larga");
        wide.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Uma linha que não acaba, ".repeat(12)))));
        chest("Rolar", Map.of(13, tall, 10, named(Items.STONE, "Curta"), 16, wide));
        hover(10);
        ctx.getInput().scroll(-4);
        ctx.waitTicks(3);
        check(placed(80, 40) == null, "mexeu em uma descrição que cabe");
        hover(13);
        check(placed(60, 910).y() == 6, "a comprida devia abrir pelo começo: " + placed(60, 910));
        ctx.takeScreenshot("rolar-comeco");
        ctx.getInput().scroll(-4);
        ctx.waitTicks(3);
        check(placed(60, 910).y() == 6 - 72, "a roda não desceu: " + placed(60, 910));
        ctx.getInput().scroll(-500);
        ctx.waitTicks(3);
        int bottom = ctx.computeOnClient(mc -> mc.gui.screen().height) - 6;
        check(placed(60, 910).y() + 910 == bottom, "o fim devia parar na margem: " + placed(60, 910));
        ctx.takeScreenshot("rolar-fim");
        hover(16);
        ctx.getInput().holdKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        ctx.getInput().scroll(-5);
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        ctx.waitTicks(3);
        check(placed(1500, 20).x() == 6 - 90, "Shift e a roda deviam ir para o lado: " + placed(1500, 20));
        ctx.takeScreenshot("rolar-lado");
        hover(13);
        check(placed(60, 910).y() == 6, "outro item devia começar do alto");
        ctx.getInput().holdKey(GLFW.GLFW_KEY_LEFT_CONTROL);
        ctx.getInput().scroll(-1);
        ctx.waitTicks(3);
        check(placed(60, 910).scale() < 1 && placed(60, 910).y() == 6, "Ctrl e a roda deviam diminuir: " + placed(60, 910));
        ctx.takeScreenshot("rolar-menor");
        hover(10);
        ctx.takeScreenshot("rolar-menor-curta");
        ctx.getInput().scroll(1);
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_CONTROL);
        ctx.waitTicks(3);
        check(placed(80, 40) == null, "o tamanho normal não voltou");
        esc();
        ok("funções pequenas");
    }

    /** Árvores, machado, farol, plantas, laço, shards no chão e os menus de shards. */
    private void forest() {
        server("time set noon");
        tab("Area: Moonglade Marsh", "Stats:", " Sweep: ∮42", "Moonglade Beacon:", " Cooldown: AVAILABLE");
        board("⏣ Fig Forest");
        server("tp @a 0.5 -60 0.5 0 0");
        server("fill 0 -60 3 0 -50 3 stripped_spruce_log");
        server("fill 3 -60 6 3 -60 6 flowering_azalea");
        server("setblock -2 -60 5 sea_pickle[pickles=4,waterlogged=false]");
        server("setblock -3 -60 5 sea_pickle[pickles=1,waterlogged=false]");
        server("summon armor_stand 1.5 -60 4.5 {Invisible:1b,NoGravity:1b,Tags:[\"alvo\"],CustomNameVisible:1b,CustomName:\"FIG TREE 64%\"}");
        hold(real(Items.STONE_AXE, "Figstone Splitter", "FIGSTONE_AXE", 1));
        ctx.waitTicks(40);
        alert("Farol pronto");
        row("arvore", "Fig", "64%");
        check(is(mc -> com.exemplo.paivapack.world.Checks.logs() == 8), "toras marcadas: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Checks.logs()));
        check(is(mc -> com.exemplo.paivapack.world.Checks.plants() == 2), "plantas: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Checks.plants()));
        tell("Sweep Details: 42∮ Sweep");
        tell("  Wrong Style: -50% Sweep 9.1 Logs Cut the trunk first!!");
        row("arvore", "Toras no golpe", "9.1");
        tell("                 You helped cut 100% of the Fig Tree.");
        server("tellraw @a [{text:\"+5 rewards gained!\",hover_event:{action:\"show_text\",value:\"Forest Whispers x40\"}}]");
        tell("          Enchanted Book (First Impression I) (0.4%)");
        row("floresta", "Whispers", "40");
        row("floresta", "Árvores", "1.0");
        tell("You caught x2 Bal Shards!");
        row("caca", "Shards", "2");
        tell("FUSION! You obtained Bolt Shard x2! NEW!");
        row("caca", "Fusão  Bolt", "2");
        check(pixels("real-floresta", 0x9BE8BF) > 300, "as toras não ganharam contorno");
        ctx.getInput().resizeWindow(854, 480);

        // De longe, a machadada arremessada pega metade
        server("tp @a 0.5 -60 -8.5 0 0");
        ctx.waitTicks(10);
        check(is(mc -> com.exemplo.paivapack.world.Checks.logs() == 4), "toras de longe: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Checks.logs()));

        // O laço
        server("tp @a 0.5 -60 0.5 0 0");
        hold(real(Items.LEAD, "Vinerip Lasso", "VINERIP_LASSO", 1));
        server("summon cow 3.5 -60 2.5 {NoAI:1b,Tags:[\"alvo\",\"vaca\"]}");
        server("summon armor_stand 3.5 -59 2.5 {Invisible:1b,NoGravity:1b,Tags:[\"alvo\",\"puxe\"],CustomNameVisible:1b,CustomName:[{text:\"     \",strikethrough:true,color:\"yellow\"},{text:\"               \",strikethrough:true,color:\"gray\"}]}");
        world.getServer().runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            for (var e : player.level().getAllEntities()) if (e instanceof net.minecraft.world.entity.animal.cow.Cow cow) cow.setLeashedTo(player, true);
        });
        ctx.waitTicks(10);
        row("laco", "Espere", "75%");
        server("data merge entity @e[tag=puxe,limit=1] {CustomName:\"REEL\"}");
        row("laco", "agora", "Puxe");
        ctx.waitTicks(3);
        shots("laco");
        server("kill @e[tag=alvo]");

        // O farol: cor certa a dois cliques, velocidade medida pelo passo da luz
        Map<Integer, ItemStack> menu = new HashMap<>();
        menu.put(10, new ItemStack(Items.STAINED_GLASS_PANE.magenta()));
        menu.put(28, new ItemStack(Items.STAINED_GLASS_PANE.white()));
        menu.put(46, lore(Items.DYE.white(), "Color", "Current color: White"));
        menu.put(48, lore(Items.REPEATER, "Speed", "Current speed: 2"));
        menu.put(50, lore(Items.NOTE_BLOCK, "Pitch", "Current pitch: Low"));
        chest("Tune Frequency", menu);
        for (int slot = 11; slot < 15; slot++) {
            int to = slot;
            world.getServer().runOnServer(s -> {
                var open = s.getPlayerList().getPlayers().getFirst().containerMenu;
                open.getSlot(to - 1).set(ItemStack.EMPTY);
                open.getSlot(to).set(new ItemStack(Items.STAINED_GLASS_PANE.magenta()));
            });
            ctx.waitTicks(12);
        }
        server("playsound minecraft:block.note_block.bass master @a ~ ~ ~ 1 1.4920635");
        ctx.waitTicks(5);
        check(marks().equals("[46:E2, 48:D2, 50:D1]"), "farol: " + marks());
        shots("farol");
        esc();

        // Os shards: um que já sobe, outro no máximo
        chest("(1/3) Hunting Box", Map.of(10, lore(Items.PLAYER_HEAD, "Grove", "Nature Elemental II (Forest)", "", "Owned: 9 Shards", "Syphon 5 shards to level up!"),
                11, lore(Items.PLAYER_HEAD, "Mist", "Fog Elemental X (Water)", "", "Owned: 3 Shards")));
        ctx.waitTicks(5);
        marked("[10:2, 11:10]");
        hover(10);
        ctx.waitTicks(3);
        ctx.takeScreenshot("shards");
        esc();
        ok("floresta e caça");
    }

    private void season() {
        server("time set noon");
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1200}},\"COBBLESTONE\":{\"quick_status\":{\"sellPrice\":3}},"
                + "\"GLACIAL_FRAGMENT\":{\"quick_status\":{\"sellPrice\":2000000}}}}", "{\"HYPERION\":900000000}")));
        tab("Area: Hub", "Stats:", " Fear: ☠20");
        board("New Year Event! 10m");
        server("tp @a 0.5 -60 0.5 0 0");
        ctx.waitTicks(30);
        // O aviso pode sair antes de o servidor contar no chat o resto do que montou a cena
        check(is(mc -> ((List<?>) chatList(mc, "allMessages")).stream().limit(8).anyMatch(m -> ((GuiMessage) m).content().getString().equals("Seu bolo de ano novo está esperando. [Pegar]"))), "o bolo não foi avisado");
        tell("SPOOKY! A Trick or Treat Chest has appeared!");
        alert("Trick or Treat Chest!");
        tell("FEAR. A Primal Fear has been summoned!");
        holds("halloween", "Primal Fear");
        tell("FROZEN TREASURE! You found a Glacial Fragment!");
        tell("FROZEN TREASURE! You found Enchanted Diamond x2!");
        row("presentes", "Glacial Fragment", "1");
        tell("You consumed a Refined Bottle of Jyrre and gained +300 Intelligence for 60m!");
        ctx.runOnClient(mc -> cfg().eventPanel = true);
        ctx.waitTicks(12);
        holds("eventos", "Garrafa de Jyrre");
        // O Egglocator: a trilha é uma curva que acaba no ovo
        hold(real(Items.COMPASS, "Egglocator", "EGGLOCATOR", 1));
        ctx.getInput().pressKey(o -> o.keyUse);
        ctx.waitTicks(3);
        for (int i = 0; i < 12; i++) {
            double d = 1 + i * 0.5;
            sparks(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, 0.5, -58.4 + d * 0.05, 0.5 + d, 1, 0, 0, 0, 0);
            if (i % 4 == 0) ctx.waitTick();
        }
        ctx.waitTicks(5);
        check(com.exemplo.paivapack.world.Checks.egg() != null, "o Egglocator não achou nada");
        shots("eventos");
        ok("eventos do ano");
    }

    private void carnival() {
        tab("Area: Hub");
        board("⏣ Carnival");
        platform(-109, 72, 15, 20);
        server("fill -112 71 19 -106 71 25 stone");
        server("fill -112 72 19 -106 72 25 sand");
        server("tp @a -109 74 16 0 35");
        ctx.waitTicks(10);
        tell("[NPC] Carnival Pirateman: Good luck, matey!");
        ctx.waitTicks(15);
        holds("frutas", "Chance de bomba");
        server("setblock -112 72 19 sandstone");
        server("summon armor_stand -111.5 72 19.5 {Invisible:1b,Marker:1b,NoGravity:1b,Tags:[\"alvo\"],CustomNameVisible:1b,CustomName:\"Apple (+100)\"}");
        tell("MINES! There are 3 bombs hidden nearby.");
        ctx.waitTicks(15);
        row("frutas", "escavações", "14");
        String pick = com.exemplo.paivapack.world.Checks.carnival();
        check(pick.contains("FRUITS Pick") && !pick.contains("row=0, column=1") && !pick.contains("row=1, column=0") && !pick.contains("row=1, column=1"), "escolha: " + pick);
        green("frutas", 200);
        tell("                               Fruit Digging");
        check(com.exemplo.paivapack.world.Checks.carnival().startsWith("NONE"), "a escavação não acabou");
        server("kill @e[tag=alvo]");
        tell("[NPC] Carnival Cowboy: Good luck, pal!");
        server("setblock -108 75 24 redstone_lamp[lit=true]");
        server("summon zombie -110 73 23 {NoAI:1b,Silent:1b,Tags:[\"alvo\"],equipment:{head:{id:\"minecraft:diamond_helmet\"}}}");
        server("summon zombie -107 73 23 {NoAI:1b,Silent:1b,Tags:[\"alvo\"],equipment:{head:{id:\"minecraft:leather_helmet\"}}}");
        ctx.waitTicks(10);
        seen("zumbis", 0x8FE3FF, 100);
        tell("                             Zombie Shootout");
        server("kill @e[tag=alvo]");
        chest("Carnival Goals", Map.of(10, lore(Items.PAPER, "Um", "", "COMPLETE"), 11, lore(Items.PAPER, "Dois", "", "INCOMPLETE")));
        marked("[10:, 11:]");
        esc();
        ok("carnaval");
    }

    private void greenhouse() {
        tab("Area: Garden", "Visitors: (2)", "Pests:", " Cooldown: READY");
        board("⏣ The Garden");
        platform(-60, 74, -60, 20);
        hold(tagged(real(Items.GOLDEN_HOE, "Carrot Hoe", "THEORETICAL_HOE_CARROT_3", 1), t -> t.putLong("farmed_cultivating", 5000)));
        tell("SPRAYONATOR! You sprayed Plot - 5 with 3 Honey Jar!");
        ctx.waitTicks(15);
        holds("garden", "Spray");
        holds("garden", "Cricket");
        tell("You received 7x Enchanted Diamond for killing a Locust!");
        tell("RARE DROP! Glacial Fragment (+134)");
        holds("pragas", "2M");
        chest("Stereo Harmony", Map.of(11, named(Items.MUSIC_DISC_CAT, "Cricket Choir Vinyl"), 12, lore(Items.MUSIC_DISC_FAR, "Pretty Fly Vinyl", "PLAYING"),
                4, lore(Items.JUKEBOX, "Stereo", "Now Playing: Pretty Fly (Fly)")));
        marked("[11:, 12:]");
        esc();
        chest("Crop Diagnostics", Map.of(20, lore(Items.CLOCK, "Growth", "Next Stage: 1h 40m 20s"), 24, lore(Items.BEACON, "Crop", "Status: Harvestable")));
        marked("[24:]");
        esc();
        holds("garden", "1h 40m");
        // O DNA: a terceira coluna tem duas cores trocadas
        int[] colors = {0xFF5555, 0xFFFF55, 0x5555FF, 0x55FF55};
        Map<Integer, ItemStack> dna = new HashMap<>();
        for (int column = 0; column < 9; column++) for (int row = 0; row < 4; row++) {
            int color = colors[column == 2 ? (row == 0 ? 2 : row == 2 ? 0 : row) : row];
            ItemStack cell = new ItemStack(Items.PAPER);
            cell.set(DataComponents.CUSTOM_NAME, Component.literal("DNA").withColor(color));
            dna.put(9 * (row + 1) + column, cell);
        }
        chest("Wheat DNA", dna);
        marked("[11:1, 29:]");
        shots("dna");
        esc();
        tell("Phantomleaf: Poof! Try and find me!");
        for (double[] at : new double[][] {{-60, -60}, {-56, -59}, {-58, -53}}) {
            server("tp @a " + at[0] + " 74 " + at[1] + " 0 20");
            ctx.waitTicks(12);
            double volume = 1 - Math.hypot(-54 - at[0], -50 - at[1]) / 30;
            for (int i = 0; i < 2; i++) {
                world.getServer().runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASEDRUM,
                            net.minecraft.sounds.SoundSource.RECORDS, player.getX(), player.getY(), player.getZ(), (float) volume, 0.61F, 1));
                });
                ctx.waitTicks(4);
            }
        }
        alert("Phantomleaf achado");
        server("tp @a -58 74 -56 -30 25");
        green("phantomleaf", 100);
        tell("Phantomleaf: You found me!");
        ok("estufa");
    }

    private void deeper() {
        tab("Area: Dwarven Mines", "Commissions:", " Goblin Slayer: 40%", "Pickaxe Ability:", " Pickobulus: Available", "Pity:", " Glacite Mineshafts: 842/2,000");
        board("⏣ Glacite Tunnels");
        platform(300, 80, 300, 10);
        server("fill 298 80 306 303 83 309 prismarine");
        server("setblock 300 81 306 polished_diorite");
        hold(lore(tagged(real(Items.DIAMOND_PICKAXE, "Pickonimbus", "TITANIUM_PICKAXE", 1), t -> {
            CompoundTag enchants = new CompoundTag();
            enchants.putInt("ultimate_flowstate", 3);
            t.put("enchantments", enchants);
        }), "Ability: Pickobulus  RIGHT CLICK"));
        server("tp @a 300.5 80 301.5 0 2");
        ctx.waitTicks(20);
        row("portal", "Garantido em", "842 / 2000");
        row("pickobulus", "Titanium", "1");
        seen("pickobulus", 0xB9E4FF, 200);
        server("tp @a 300.5 80 303.5 0 2");
        ctx.waitTicks(5);
        ctx.getInput().holdMouseFor(GLFW.GLFW_MOUSE_BUTTON_LEFT, 3);
        net.minecraft.core.BlockPos at = ctx.computeOnClient(mc -> mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult b ? b.getBlockPos() : null);
        server("setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " bedrock");
        row("flowstate", "Mining Speed", "+3");
        server("summon zombie 303 80 304 {NoAI:1b,Silent:1b,Tags:[\"alvo\"]}");
        server(sign("303 81 304", "[Lv25] Goblin 800/800❤"));
        ctx.waitTicks(10);
        server("tp @a 300.5 80 301.5 -40 5");
        seen("comissao-mob", 0x9BE8BF, 100);
        ctx.runOnClient(mc -> cfg().shaftShare = false); // o aviso na party tem a prova dele, e viria depois desta linha
        tell("WOW! You found a Glacite Mineshaft portal!");
        ctx.runOnClient(mc -> cfg().shaftShare = true);
        expectLast("Portal com 842 de 2000. Sua média é 842.");
        board("⏣ Royal Palace", "Cold: -80");
        platform(129.6, 196, 194, 10);
        ctx.waitTicks(30);
        holds("rei", "agora");
        shots("frio");
        chest("Commissions", Map.of(11, named(Items.WRITABLE_BOOK, "Commission #1")));
        ctx.waitTicks(20);
        esc();
        ctx.waitTicks(10);
        holds("rei", "1/7");
        check(!rows("rei").contains("agora"), "rei depois de falar: " + rows("rei"));
        tab("Area: Crystal Hollows");
        ctx.waitTicks(15);
        tell("  CRYSTAL NUCLEUS LOOT BUNDLE");
        tell("    Enchanted Diamond x8");
        tell("▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        row("nucleus", "Valor por vez", "10.2k");
        // O menu da montanha fica como o Hypixel mandou: outros mods leem o que está nele. Com outro título, o mod age
        boolean[] was = ctx.computeOnClient(mc -> new boolean[] {cfg().search, cfg().rarity, cfg().itemPrice});
        ctx.runOnClient(mc -> cfg().search = cfg().rarity = cfg().itemPrice = true);
        ItemStack gem = lore(real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 1), "Level 3/50", "UNCOMMON");
        for (boolean mountain : new boolean[] {false, true}) {
            chest(mountain ? "Heart of the Mountain" : "Fulano", Map.of(13, gem));
            ctx.waitTicks(5);
            boolean box = is(mc -> mc.gui.screen().children().stream().anyMatch(c -> c instanceof net.minecraft.client.gui.components.EditBox));
            check(box != mountain, (mountain ? "a busca entrou no menu da montanha" : "contraprova: faltou a busca"));
            boolean shiny = ctx.computeOnClient(mc -> {
                ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
                boolean before = cfg().noGlint;
                cfg().noGlint = true;
                boolean foil = book.hasFoil();
                cfg().noGlint = before;
                return foil;
            });
            check(shiny == mountain, "o brilho dos itens: " + shiny + (mountain ? " na montanha" : " na contraprova"));
            String said = tooltip(13);
            check(said.endsWith("UNCOMMON][]") == mountain, "a dica " + (mountain ? "da montanha mudou: " : "comum não ganhou nada: ") + said);
            hovered(mountain ? "montanha" : "montanha-contraprova", 13);
            esc();
        }
        ctx.runOnClient(mc -> { cfg().search = was[0]; cfg().rarity = was[1]; cfg().itemPrice = was[2]; });
        chest("SkyMart", Map.of(10, lore(real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 1), "Cost", "10 Copper", "", "Click to trade!"),
                11, lore(real(Items.COBBLESTONE, "Cobblestone", "COBBLESTONE", 64), "Cost", "2 Copper", "", "Click to trade!")));
        ctx.waitTicks(5);
        check(marks().startsWith("[1"), "loja: " + marks());
        check(tooltip(10).contains("Lucro por Copper  128"), "loja: " + tooltip(10));
        hovered("loja", 10);
        esc();
        ok("mais mineração e lojas");
    }

    private void cleanScreen() {
        String[] lines = {"12/23/26 m12AB", " ", "Late Winter 4th", "10:30pm", "Village", "  ", "Purse: 1,234,567", "Bits: 3,200", "www.hypixel.net"};
        for (int i = 0; i < lines.length; i++) {
            server("team add placar" + i);
            server("team modify placar" + i + " prefix {\"text\":\"" + lines[i] + "\",\"color\":\"" + (i == 4 ? "aqua" : i == 6 ? "gold" : "white") + "\"}");
            server("team join placar" + i + " placar" + i);
            server("scoreboard players set placar" + i + " sb " + (30 - i));
        }
        List<String> tab = new ArrayList<>(List.of("         Players (12)"));
        for (int i = 0; i < 12; i++) tab.add("[" + (400 - i * 23) + "] Jogador" + i);
        tab.addAll(List.of("               Info", "Area: Hub", " Server: mini12A", " Gems: 1,204", "", "Profile: Apple", " SB Level: [312] 45/100 XP", " Bank: 120M", " Interest: 12 Hours",
                "", "Stats:", " Speed: 400", " Strength: 812", " Crit Chance: 100", " Ferocity: 30", " Magic Find: 212", "", "Skills:", " Farming 60: MAX", " Mining 60: MAX", " Combat 54: 45.2%",
                "", "Event: Spooky Festival", " Starts In: 12h", "", "Party: No party", "", "Pet:", " [Lvl 100] Golden Dragon", " MAX LEVEL", "", "Daily Quests:", " Win 1 Minigame: 0/1"));
        tab(tab.toArray(String[]::new));
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> cfg().statsPanel = true);
        row("numeros", "Speed", "400");
        shots("placar");
        ctx.getInput().holdKey(o -> o.keyPlayerList);
        ctx.waitTicks(15);
        String columns = ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.TabPanel.tab());
        check(columns.contains("Jogador11") && columns.contains("Golden Dragon"), "tab: " + columns);
        shots("tab");
        ctx.getInput().releaseKey(o -> o.keyPlayerList);
        ctx.runOnClient(mc -> cfg().statsPanel = false);
        for (int i = 0; i < lines.length; i++) server("scoreboard players reset placar" + i + " sb");
        ok("placar e Tab");
    }

    private void pickups() {
        tab("Area: Hub");
        board("Village");
        server("clear @a");
        ctx.waitTicks(70);
        server("give @a diamond 5");
        ctx.waitTicks(12);
        row("itens", "Diamond", "+5");
        server("clear @a diamond 2");
        ctx.waitTicks(8);
        row("itens", "Diamond", "+3");
        server("tellraw @a {\"text\":\"[Sacks] +1,200 items. (Last 30s.)\",\"hover_event\":{\"action\":\"show_text\",\"value\":\"Added items:\\n  +1,200 Cobblestone (Mining Sack)\\n\"}}");
        ctx.waitTicks(8);
        row("itens", "Cobblestone", "+1200");
        shots("itens");
        board("Village", "Server closing: 0:45");
        ctx.waitTicks(15);
        alert("O servidor fecha em 0:45");
        board("Village");
        command("/lembrar 1s pegar minions");
        ctx.waitTicks(30);
        alert("pegar minions");
        ok("itens, servidor e lembrete");
    }

    private void marketMenus() {
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1000,\"buyPrice\":1200,\"sellVolume\":9,\"buyVolume\":9}},"
                + "\"HARDENED_WOOD\":{\"quick_status\":{\"sellPrice\":10,\"buyPrice\":12,\"sellVolume\":9,\"buyVolume\":9}}}}", "{\"HYPERION\":900000000,\"WOLF_TALISMAN\":5000,\"SEA_CREATURE_TALISMAN\":90000}")));
        chest("Your Bazaar Orders", Map.of(10, tagged(lore(real(Items.DIAMOND, "SELL Enchanted Diamond", "ENCHANTED_DIAMOND", 1), "Offer amount: 1,000x", "Filled: 500/1,000 (50%)", "Price per unit: 1,500 coins"), t -> { }),
                11, lore(real(Items.DIAMOND, "SELL Enchanted Diamond", "ENCHANTED_DIAMOND", 1), "Filled: 1k/1k (100%)!", "Price per unit: 1,200 coins", "You have 1,185,000 coins to claim!", "Click to claim!"),
                12, lore(real(Items.DIAMOND, "BUY Enchanted Diamond", "ENCHANTED_DIAMOND", 1), "Price per unit: 1,000 coins", "Expired!")));
        marked("[10:50%, 11:, 12:]");
        String sale = ctx.computeOnClient(mc -> ChestValue.lines());
        check(sale.equals("À venda no Bazar 750k\nEnchanted Diamond 750k\nPronto para pegar 1.2M\nSobra depois das taxas 1.9M"), "total do bazar: " + sale);
        hovered("ordens", 10);
        esc();
        chest("Manage Auctions", Map.of(10, lore(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), "Status: Sold!"), 11, lore(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), "Status: Expired!"),
                12, lore(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), "Buy it now: 990,000,000 coins"), 13, lore(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), "Buy it now: 890,000,000 coins")));
        marked("[10:, 11:, 12:]");
        String auctions = ctx.computeOnClient(mc -> ChestValue.lines());
        check(auctions.equals("À venda nos leilões 1.9B\nHyperion 990M\nHyperion 890M\nSobra depois das taxas 1.9B") && is(mc -> ChestValue.shown().equals("À venda 1.9B")), "total dos leilões: " + auctions);
        shots("total-dos-leiloes");
        esc();
        chest("Core ➜ Fast Travels Unlocked", Map.of(10, lore(Items.PAPER, "✖ Hub", ""), 11, lore(Items.PAPER, "✔ Barn", "")));
        marked("[10:]");
        esc();
        chest("Harp - Hymn to the Joy", Map.of(28, named(Items.WOOL.pink(), " "), 38, named(Items.QUARTZ_BLOCK, "| Click!"), 37, named(Items.DYED_TERRACOTTA.pink(), " ")));
        marked("[37:, 38:]");
        esc();
        chest("Mining Sack", Map.of(10, lore(Items.COAL, "Coal", "Stored: 20,160/20k"), 11, lore(Items.DIAMOND, "Diamond", "Stored: 12/20k")));
        check(marks().contains("10:"), "sack cheio: " + marks());
        esc();
        chest("Anvil", Map.of(29, book(5), 33, book(6)));
        marked("[13:]");
        esc();
        ctx.runOnClient(mc -> {
            ItemDrawer.set(items(String.join("\n", "WOLF_TALISMAN\tWolf Talisman\tPAPER\t0\t\t-1\t0\tCOMMON\tACCESSORY\t0\t0", "WOLF_RING\tWolf Ring\tPAPER\t0\t\t-1\t0\tUNCOMMON\tACCESSORY\t0\t0",
                    "SEA_CREATURE_TALISMAN\tSea Creature Talisman\tPAPER\t0\t\t-1\t0\tCOMMON\tACCESSORY\t0\t0", "SPEED_TALISMAN\tSpeed Talisman\tPAPER\t0\t\t-1\t0\tCOMMON\tACCESSORY\t0\t0",
                    "SPEED_RING\tSpeed Ring\tPAPER\t0\t\t-1\t0\tUNCOMMON\tACCESSORY\t0\t0\t\t\t1", "SCARF_GRIMOIRE\tScarf's Grimoire\tPAPER\t0\t\t-1\t0\tLEGENDARY\tACCESSORY\t0\t0",
                    "TREASURE_TALISMAN\tTreasure Talisman\tPAPER\t0\t\t-1\t0\tRARE\tACCESSORY\t0\t0\t\tslayer zombie 7\t", "HEALING_RING\tHealing Ring\tPAPER\t0\t\t-1\t0\tUNCOMMON\tACCESSORY\t0\t0\t\tslayer zombie 6\t1")));
            com.exemplo.paivapack.inventory.AccessoryList.know(com.exemplo.paivapack.core.Tree.parse("{\"stats\":{\"slayer\":{\"bosses\":{\"zombie\":{\"level\":6}}}}}"));
            Market.set(Prices.parse("{\"products\":{}}", "{\"WOLF_TALISMAN\":5000,\"WOLF_RING\":60000,\"SEA_CREATURE_TALISMAN\":90000,\"SPEED_TALISMAN\":2000,\"SPEED_RING\":21000,\"SCARF_GRIMOIRE\":8400000,\"TREASURE_TALISMAN\":1900000}"));
        });
        chest("Accessory Bag (1/2)", Map.of(10, real(Items.PAPER, "Speed Talisman", "SPEED_TALISMAN", 1)));
        ctx.waitTicks(10);
        String wanted = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.AccessoryList.names());
        check(wanted.equals("[Wolf Talisman, Speed Ring, Sea Creature Talisman, Treasure Talisman, Scarf's Grimoire]"), "acessórios: " + wanted);
        ctx.waitTicks(25);
        List<String> bag = ctx.computeOnClient(mc -> ranking());
        check(bag.contains("Treasure Talisman | Pede Zombie Slayer 7 | 1.9M"), "o que o jogador não pode usar: " + bag);
        check(bag.contains("Healing Ring | +5 AP | "), "o que só se fabrica: " + bag);
        shots("acessorios");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        abag(0, GLFW.GLFW_MOUSE_BUTTON_LEFT, "[ahs Wolf Talisman]");
        abag(1, GLFW.GLFW_MOUSE_BUTTON_LEFT, "[viewrecipe SPEED_RING]");
        abag(1, GLFW.GLFW_MOUSE_BUTTON_RIGHT, "[ahs Speed Ring]");
        abag(6, GLFW.GLFW_MOUSE_BUTTON_LEFT, "[viewrecipe HEALING_RING]");
        abag(6, GLFW.GLFW_MOUSE_BUTTON_RIGHT, "[]");
        ctx.takeScreenshot("acessorios-nota");
        esc();
        ok("menus do bazar, leilão, guia, harpa, sack e bigorna");
    }

    /** Clica em uma linha da lista ao lado da bolsa de acessórios e confere o que foi mandado. */
    private void abag(int line, int button, String wanted) {
        double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        int[] at = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ProfitPanel.at(line));
        ctx.getInput().setCursorPos(at[0] * gui, at[1] * gui);
        ctx.waitTicks(2);
        sent.clear();
        ctx.getInput().pressMouse(button);
        ctx.waitTicks(3);
        check(sent.toString().equals(wanted), "linha " + line + " da bolsa: " + sent);
    }

    private static ItemStack book(int level) {
        return tagged(real(Items.ENCHANTED_BOOK, "Enchanted Book", "ENCHANTED_BOOK", 1), t -> {
            CompoundTag all = new CompoundTag();
            all.putInt("sharpness", level);
            t.put("enchantments", all);
        });
    }

    private void searchSums() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        chest("Large Chest", Map.of(10, named(Items.DIAMOND, "Enchanted Diamond"), 11, named(Items.COAL, "Coal")));
        for (String[] sum : new String[][] {{"10x10=?", "100"}, {"64*1.2m", "76800000"}, {"10*1=?", "10"}}) {
            ctx.runOnClient(mc -> mc.gui.screen().children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.EditBox).findFirst().ifPresent(c -> mc.gui.screen().setFocused(c)));
            ctx.runOnClient(mc -> ((net.minecraft.client.gui.components.EditBox) mc.gui.screen().getFocused()).setValue(sum[0]));
            settle(300);
            check(is(mc -> ItemSearch.found(slot(mc, 10)) && ItemSearch.found(slot(mc, 11))), "a conta apagou os itens: " + sum[0]);
            press(GLFW.GLFW_KEY_ENTER);
            check(is(mc -> mc.keyboardHandler.getClipboard().equals(sum[1])), sum[0] + " copiou " + ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard()));
            if (sum[0].startsWith("64")) shots("conta-pesquisa");
        }
        ctx.runOnClient(mc -> ((net.minecraft.client.gui.components.EditBox) mc.gui.screen().getFocused()).setValue("coal"));
        settle(200);
        check(is(mc -> ItemSearch.found(slot(mc, 11)) && !ItemSearch.found(slot(mc, 10))), "a pesquisa normal parou");
        ctx.runOnClient(mc -> ((net.minecraft.client.gui.components.EditBox) mc.gui.screen().getFocused()).setValue(""));
        esc();
        ok("conta na pesquisa");
    }

    private void manners() {
        cfg().autoGg = false;
        tell("KUUDRA DOWN!");
        tell("1st Killer - [VIP] Ana - 12");
        check(!sent.contains("ac gg") && !sent.contains("pc gg"), "gg com a opção desligada");
        cfg().autoGg = true;
        tell("1st Killer - [VIP] Ana - 12");
        check(sent.contains("ac gg"), "faltou o gg: " + sent);
        cfg().autoGg = false;
        tell("Click the link to visit our website and claim your reward: https://rewards.hypixel.net/claim-reward/1a2b3c4d");
        alert("Recompensa diária pronta");
        check(lastChat().contains("[Abrir a página]"), "faltou o botão da recompensa: " + lastChat());
        tab("Area: Crystal Hollows");
        board("12/25/26 m11A", "Jungle");
        ctx.waitTicks(25);
        check(!ctx.computeOnClient(mc -> Alerts.last()).contains("lobby"), "lobby novo não é repetido");
        ok("gg, recompensa e lobby");
    }

    private com.exemplo.paivapack.core.Places.Spot relic(com.exemplo.paivapack.core.Places.Spot near) {
        return ctx.computeOnClient(mc -> {
            try {
                var head = Class.forName("com.exemplo.paivapack.world.Finds").getDeclaredMethod("head", net.minecraft.world.level.Level.class, com.exemplo.paivapack.core.Places.Spot.class);
                head.setAccessible(true);
                return (com.exemplo.paivapack.core.Places.Spot) head.invoke(null, mc.level, near);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
    }

    private void guides() {
        server("gamemode creative @a");
        server("fill -10 71 -30 30 71 30 stone");
        server("fill -10 72 -30 30 76 30 air");
        server("tp @a 10.5 72 -20.5 180 10");
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(25);
        command("/ir kat");
        ctx.waitTicks(20);
        check(ctx.computeOnClient(mc -> Alerts.last()).equals("Kat: siga a linha"), "ir até a Kat: " + ctx.computeOnClient(mc -> Alerts.last()));
        seen("ir-kat", 0xC9B8FF, 60);
        ctx.takeScreenshot("ir-kat");
        command("/ir fetchur");
        ctx.waitTicks(5);
        check(lastChat().contains("fica em Dwarven Mines") && lastChat().contains("[Ir para lá]"), "NPC de outra ilha: " + lastChat());
        command("/ir naoexiste");
        ctx.waitTicks(5);
        check(lastChat().contains("Não conheço"), "NPC inventado: " + lastChat());
        command("/ir");
        server("tp @a -342 122 -250 0 10");
        server("forceload add -342 -250"); // o chão só entra depois de o lugar carregar
        settle(1500);
        server("setblock -342 121 -250 stone");
        server("tp @a -342 122 -250 0 10");
        board("Spider's Den");
        tab("Area: Spider's Den");
        ctx.waitTicks(30);
        row("reliquias", "Relíquias", "0/28");
        var node = new com.exemplo.paivapack.core.Places.Spot(-343, 123, -253);
        check(relic(node).equals(node), "sem a relíquia por perto, a marca saiu do lugar: " + relic(node));
        server("setblock -342 122 -253 player_head");
        ctx.waitTicks(10);
        check(relic(node).key().equals("-342,122,-253"), "a marca não foi para a relíquia: " + relic(node));
        tell("+10,000 Coins! (1/28 Relics)");
        ctx.waitTicks(15);
        row("reliquias", "Relíquias", "1/28");
        tab("Area: The Rift");
        board("Rift");
        ctx.waitTicks(25);
        row("enigma", "Enigma Souls", "0/52");
        server("tp @a 0.5 80 0.5");
        ok("/ir, relíquias e Enigma Souls");
    }

    /** O mouse anda; a ferramenta de teste não prende o mouse, então a conta entra direto no jogo. */
    private void turn() {
        ctx.runOnClient(mc -> {
            try {
                var moved = net.minecraft.client.MouseHandler.class.getDeclaredField("accumulatedDX");
                moved.setAccessible(true);
                moved.setDouble(mc.mouseHandler, 200);
                var turn = net.minecraft.client.MouseHandler.class.getDeclaredMethod("turnPlayer", double.class);
                turn.setAccessible(true);
                turn.invoke(mc.mouseHandler, 0.05);
                moved.setDouble(mc.mouseHandler, 0);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
    }

    private void mouseLock() {
        java.util.function.Supplier<Float> yaw = () -> ctx.computeOnClient(mc -> mc.player.getYRot());
        float before = yaw.get();
        turn();
        check(yaw.get() != before, "o teste não vira a câmera");
        float held = yaw.get();
        command("/travarmouse");
        ctx.waitTicks(3);
        turn();
        check(yaw.get() == held, "a câmera virou com o mouse travado");
        row("mouse", "Mouse", "travado");
        command("/travarmouse");
        ctx.waitTicks(3);
        turn();
        check(yaw.get() != held, "a câmera ficou presa depois de soltar");
        ok("travar o mouse");
    }

    private void openSign(String... lines) {
        ctx.runOnClient(mc -> {
            var sign = (net.minecraft.world.level.block.entity.SignBlockEntity) mc.level.getBlockEntity(new net.minecraft.core.BlockPos(60, 74, 62));
            mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.SignEditScreen(sign, true, false));
            for (int i = 0; i < 4; i++) ((com.exemplo.paivapack.hud.SignText) mc.gui.screen()).paivapack$write(i, lines[i]);
        });
        ctx.waitTicks(3);
    }

    private String signLine(int line) { return ctx.computeOnClient(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.hud.SignText s ? s.paivapack$line(line) : "fechada"); }

    private static String product(String id, double bid, double ask, double sold, double bought) {
        return "\"" + id + "\":{\"quick_status\":{\"sellPrice\":" + bid + ",\"buyPrice\":" + ask + ",\"sellMovingWeek\":" + sold + ",\"buyMovingWeek\":" + bought + "},"
                + "\"sell_summary\":[{\"amount\":5000,\"pricePerUnit\":" + bid + ",\"orders\":2}],\"buy_summary\":[{\"amount\":5000,\"pricePerUnit\":" + ask + ",\"orders\":1}]}";
    }

    /** @param coal a melhor ordem de compra do carvão, que muda no meio do teste */
    private void flipMarket(double coal) {
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{" + String.join(",",
                product("ENCHANTED_COAL", coal, 1000, 9e6, 7e6), product("ENCHANTED_DIAMOND", 1300, 1500, 4e6, 3e6), product("COAL", 3, 4.5, 9e8, 9e8), product("DIAMOND", 7, 8, 9e8, 9e8),
                product("BOOSTER_COOKIE", 1.1e7, 1.16e7, 90_000, 80_000), product("GRIFFIN_FEATHER", 60_000, 61_500, 200_000, 150_000), product("SLUDGE_JUICE", 1000, 9000, 400_000, 300_000),
                product("ENCHANTMENT_SHARPNESS_6", 2e6, 2.3e6, 9000, 8000), product("ENCHANTMENT_SHARPNESS_7", 5.4e6, 6e6, 9000, 8000),
                product("ENCHANTMENT_ULTIMATE_WISE_1", 1e5, 1.2e5, 90_000, 80_000), product("ENCHANTMENT_ULTIMATE_WISE_5", 2.2e6, 2.6e6, 9000, 8000)) + "}}", "{}",
                "{\"ENCHANTED_COAL\":950,\"ENCHANTED_DIAMOND\":1450,\"SLUDGE_JUICE\":2000}")));
        ctx.waitTicks(3);
    }

    private static ItemStack gear(Item item, String name, String id, java.util.function.Consumer<CompoundTag> change, String... lore) { return tagged(lore(real(item, name, id, 1), lore), change); }

    private static com.exemplo.paivapack.inventory.Upgrader.Found upgrades() { return com.exemplo.paivapack.inventory.Upgrader.find(); }

    private String planned() { return ctx.computeOnClient(mc -> upgrades() == null ? "nada" : upgrades().plan().steps().stream().map(x -> x.times() + " " + x.upgrade().key()).toList().toString()); }

    private void upgrade() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub", "Purse: 60,000,000");
        tab("Area: Hub");
        Config c = cfg();
        c.upgradeGoal = 0;
        c.upgradeMode = 0;
        c.upgradeBudget = 0;
        ItemStack sword = gear(Items.IRON_SWORD, "Withered Hyperion", "HYPERION", t -> {
            t.putString("modifier", "withered");
            t.putInt("hot_potato_count", 10);
            t.putInt("upgrade_level", 3);
            CompoundTag books = new CompoundTag();
            books.putInt("critical", 5);
            t.put("enchantments", books);
            CompoundTag gems = new CompoundTag();
            gems.putString("COMBAT_0", "FINE");
            gems.putString("COMBAT_0_gem", "JASPER");
            t.put("gems", gems);
        }, "Damage: +260 (+20) (+676)", "Strength: +170 (+20) (+100) (+442)", "Crit Damage: +50% (+130%)", "Intelligence: +350 (+910)", "", "LEGENDARY DUNGEON SWORD");
        ItemStack boots = gear(Items.DIAMOND_BOOTS, "Necron's Boots", "POWER_WITHER_BOOTS", t -> t.putInt("rarity_upgrades", 1), "Health: +160 (+410)", "Defense: +80 (+205)", "Strength: +40 (+104)", "", "MYTHIC DUNGEON BOOTS");
        ItemStack belt = gear(Items.LEATHER, "Implosion Belt", "IMPLOSION_BELT", t -> { }, "Health: +50", "Intelligence: +70", "", "EPIC BELT");
        world.getServer().runOnServer(s -> {
            net.minecraft.server.level.ServerPlayer me = s.getPlayerList().getPlayers().getFirst();
            me.getInventory().clearContent();
            me.getInventory().setItem(0, sword);
            me.getInventory().setSelectedSlot(0);
            me.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, boots);
        });
        ctx.runOnClient(mc -> {
            mc.player.getInventory().setSelectedSlot(0);
            for (String start : new String[] {"acessorio.", "poder."}) com.exemplo.paivapack.Notes.book().under(start).keySet().forEach(k -> com.exemplo.paivapack.Notes.book().remove(start + k));
            com.exemplo.paivapack.inventory.AccessoryList.know(com.exemplo.paivapack.core.Tree.NOTHING);
            ItemDrawer.set(items(String.join("\n", "WOLF_TALISMAN\tWolf Talisman\tPAPER\t0\t\t-1\t0\tCOMMON\tACCESSORY\t0\t0", "SPEED_TALISMAN\tSpeed Talisman\tPAPER\t0\t\t-1\t0\tCOMMON\tACCESSORY\t0\t0",
                    "SPEED_RING\tSpeed Ring\tPAPER\t0\t\t-1\t0\tUNCOMMON\tACCESSORY\t0\t0\t\t\t1", "SCARF_GRIMOIRE\tScarf's Grimoire\tPAPER\t0\t\t-1\t0\tLEGENDARY\tACCESSORY\t0\t0",
                    "HYPERION\tHyperion\tIRON_SWORD\t0\t\t-1\t0\tLEGENDARY\tSWORD\t0\t0", "POWER_WITHER_BOOTS\tNecron's Boots\tDIAMOND_BOOTS\t0\t\t-1\t0\tLEGENDARY\tBOOTS\t0\t0",
                    "FUMING_POTATO_BOOK\tFuming Potato Book\tBOOK\t0\t\t-1\t1\tEPIC\t\t0\t0", "HOT_POTATO_BOOK\tHot Potato Book\tBOOK\t0\t\t-1\t1\tEPIC\t\t0\t0", "THE_ART_OF_WAR\tThe Art of War\tBOOK\t0\t\t-1\t1\tLEGENDARY\t\t0\t0",
                    "RECOMBOBULATOR_3000\tRecombobulator 3000\tDIAMOND\t0\t\t-1\t1\tLEGENDARY\t\t0\t0", "FLAWLESS_JASPER_GEM\tFlawless Jasper Gemstone\tQUARTZ\t0\t\t-1\t0\tEPIC\t\t0\t0",
                    "PERFECT_JASPER_GEM\tPerfect Jasper Gemstone\tQUARTZ\t0\t\t-1\t0\tLEGENDARY\t\t0\t0", "MANDRAA\tMandraa\tSLIME_BALL\t0\t\t-1\t0\tEPIC\t\t0\t0")));
            Market.set(Prices.parse("{\"products\":{" + String.join(",", product("HOT_POTATO_BOOK", 80_000, 90_000, 9e6, 7e6), product("FUMING_POTATO_BOOK", 1.1e6, 1.2e6, 9e5, 9e5), product("THE_ART_OF_WAR", 9e6, 1e7, 9e4, 9e4),
                    product("RECOMBOBULATOR_3000", 7e6, 7.4e6, 9e5, 9e5), product("FLAWLESS_JASPER_GEM", 9e6, 1e7, 9e4, 9e4), product("PERFECT_JASPER_GEM", 3.8e7, 4e7, 9e4, 9e4), product("MANDRAA", 2e5, 2.4e5, 9e4, 9e4),
                    product("ESSENCE_WITHER", 2800, 3000, 9e8, 9e8), product("ENCHANTMENT_CRITICAL_6", 2.4e6, 3e6, 9e4, 9e4)) + "}}", "{\"WOLF_TALISMAN\":5000,\"SPEED_RING\":21000,\"SCARF_GRIMOIRE\":8400000}"));
        });
        ctx.waitTicks(25);
        command("/upgrade");
        settle(700);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.UpgradeScreen), "/upgrade não abriu");
        check(is(mc -> !com.exemplo.paivapack.inventory.Upgrader.ready()), "sem ler nada, já dizia pronto");
        look("upgrade-ler");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        sent.clear();
        tap("read");
        check(sent.equals(List.of("stats")), "o botão mandou " + sent);
        openChest("Stats & Equipment", Map.of(28, belt, 14, lore(named(Items.DIAMOND_SWORD, "Combat Stats"), " \uE010 Health 2,345", " \uE011 Health Regen 150", " \uE008 Defense 1,012", " \uE00D Strength 512", " \uE02C Crit Chance 97%",
                " \uE007 Crit Damage 431%", " \uE003 Intelligence 1,204"), 48, named(Items.ARROW, "Go Back")));
        settle(900);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.UpgradeScreen), "depois do /stats não voltou para a tela");
        check(is(mc -> "Hyperion".equals(com.exemplo.paivapack.inventory.Upgrader.weapon())), "arma: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.Upgrader.weapon()));
        look("upgrade-sem-bolsa");
        esc();
        chest("Stats & Equipment", Map.of(14, lore(named(Items.DIAMOND_SWORD, "Combat Stats"), "Health 2,345", "Defense 1,012", "Strength 512", "Crit Chance 97%", "Crit Damage 431%", "Intelligence 1,204"), 28, belt));
        settle(400);
        check(is(mc -> !(mc.gui.screen() instanceof com.exemplo.paivapack.ui.UpgradeScreen)), "abrir o /stats por conta própria não pode trocar de tela");
        esc();
        chest("Accessory Bag (1/2)", Map.of(10, lore(real(Items.PAPER, "Speed Talisman", "SPEED_TALISMAN", 1), "Speed: +1", "", "COMMON ACCESSORY"), 11, lore(real(Items.PAPER, "Old Coin", "OLD_COIN", 1), "", "EPIC ACCESSORY")));
        ctx.waitTicks(10);
        esc();
        chest("Your Bags", Map.of(20, lore(named(Items.PAPER, "Accessory Bag"), "", "Accessory Power: 612", "Selected Power: Commando")));
        ctx.waitTicks(10);
        esc();
        check(is(mc -> com.exemplo.paivapack.inventory.Upgrader.power() == 612 && com.exemplo.paivapack.inventory.Upgrader.maxwell().equals("Commando")), "não leu o poder do Maxwell");
        ctx.getInput().resizeWindow(1920, 1080);
        command("/upgrade");
        settle(1200);
        check(!planned().contains("poder:"), "comparou um poder inicial, que não tem números: " + planned());
        look("upgrade-poder-inicial");
        ctx.getInput().resizeWindow(1920, 1080);
        esc();
        chest("Your Bags", Map.of(20, lore(named(Items.PAPER, "Accessory Bag"), "", "Accessory Power: 612", "Selected Power: Healthy")));
        ctx.waitTicks(10);
        esc();
        command("/upgrade");
        settle(1200);
        String plan = planned();
        for (String wanted : new String[] {"5 0:fumegante", "1 0:critical6", "acessorio:SPEED_RING", "acessorio:WOLF_TALISMAN", "poder:Strong"}) check(plan.contains(wanted), "faltou " + wanted + " no plano: " + plan);
        check(is(mc -> upgrades().plan().cost() <= 60_000_000 && upgrades().plan().gain() > 0.1), "o plano passou do dinheiro ou não ajuda");
        check(is(mc -> upgrades().list().stream().filter(u -> u.kind() == com.exemplo.paivapack.core.Upgrades.Kind.POWER).count() <= 2), "poderes demais na lista");
        look("upgrade-plano");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("all");
        settle(500);
        look("upgrade-tudo");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("mode:DUNGEON");
        settle(900);
        check(is(mc -> upgrades().list().stream().anyMatch(u -> u.key().equals("0:estrela4"))), "a próxima estrela não apareceu na dungeon");
        look("upgrade-dungeon");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("goal:LIFE");
        settle(900);
        check(is(mc -> upgrades().list().stream().noneMatch(u -> u.key().startsWith("0:critical")) && upgrades().list().stream().anyMatch(u -> u.key().equals("1:batata"))), "vida misturou com dano");
        look("upgrade-vida");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("up:1:batata");
        sent.clear();
        press(GLFW.GLFW_KEY_ENTER);
        check(sent.equals(List.of("bz Hot Potato Book")), "Enter mandou " + sent);
        tab("Area: Catacombs");
        board("⏣ The Catacombs (F7)");
        ctx.waitTicks(25);
        chest("Stats & Equipment", Map.of(14, lore(named(Items.DIAMOND_SWORD, "Combat Stats"), "Health 9,999", "Defense 9,999", "Strength 9,999", "Crit Chance 99%", "Crit Damage 999%", "Intelligence 9,999")));
        settle(300);
        esc();
        command("/upgrade");
        settle(900);
        check(is(mc -> upgrades().now().stat(com.exemplo.paivapack.core.WornItem.Stat.STR) < 2000), "leu os números aumentados da dungeon");
        c.upgradeGoal = 0;
        c.upgradeMode = 0;
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().clearContent());
        ctx.waitTicks(5);
        ok("próximo upgrade");
    }

    private void flipStart() {
        board("Hub", "Purse: 50,000,000");
        tab("Area: Hub");
        ctx.runOnClient(mc -> {
            com.exemplo.paivapack.Notes.book().under("flip.").keySet().forEach(k -> com.exemplo.paivapack.Notes.book().remove("flip." + k));
            ItemDrawer.set(items("ENCHANTED_COAL\tEnchanted Coal\tCOAL\t0\t\t-1\t1\tUNCOMMON\t\t320\t0\nENCHANTED_DIAMOND\tEnchanted Diamond\tDIAMOND\t0\t\t-1\t1\tUNCOMMON\t\t1280\t0\nCOAL\tCoal\tCOAL\t0\t\t-1\t0\tCOMMON\t\t2\t0"
                    + "\nDIAMOND\tDiamond\tDIAMOND\t0\t\t-1\t0\tCOMMON\t\t8\t0\nBOOSTER_COOKIE\tBooster Cookie\tCOOKIE\t0\t\t-1\t1\tLEGENDARY\t\t0\t0\nGRIFFIN_FEATHER\tGriffin Feather\tFEATHER\t0\t\t-1\t0\tRARE\t\t0\t0\nSLUDGE_JUICE\tSludge Juice\tSLIME_BALL\t0\t\t-1\t0\tUNCOMMON\t\t0\t0"));
        });
        Config c = cfg();
        c.flipBudget = 0;
        c.flipTurn = 1;
        c.flipSteady = true;
        c.flipFast = false;
        c.flipStars.clear();
        c.bazaarTax = 0.0125;
        flipMarket(800);
        ctx.waitTicks(20);
    }

    private void flipList() {
        ctx.getInput().resizeWindow(1920, 1080);
        flipStart();
        command("/flip");
        settle(900);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.FlipScreen), "/flip não abriu");
        look("flip-ordens");
        flipMarket(800);
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(5);
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("flip:SLUDGE_JUICE") == null), "o preço inflado apareceu com o filtro ligado");
        tap("steady");
        settle(400);
        check(is(mc -> ((InkScreen) mc.gui.screen()).spot("flip:SLUDGE_JUICE") != null), "sem o filtro, o inflado devia aparecer");
        tap("flip:SLUDGE_JUICE");
        look("flip-risco");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        tap("flip:ENCHANTED_COAL");
        press(GLFW.GLFW_KEY_C);
        check(is(mc -> mc.keyboardHandler.getClipboard().equals("800.1")), "C copiou " + ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard()));
        press(GLFW.GLFW_KEY_F);
        check(cfg().flipStars.equals(java.util.Set.of("ENCHANTED_COAL")), "favoritos: " + cfg().flipStars);
        flipMarket(800);
        for (String tab : new String[] {"CRAFT", "BOOK", "NPC", "SHOP"}) {
            tap("page:" + tab);
            settle(500);
            look("flip-" + tab.toLowerCase());
            ctx.getInput().resizeWindow(1920, 1080);
            ctx.waitTicks(3);
            flipMarket(800);
        }
        tap("page:ORDER");
        settle(400);
        tap("flip:ENCHANTED_COAL");
        sent.clear();
        press(GLFW.GLFW_KEY_ENTER);
        check(sent.equals(java.util.List.of("bz Enchanted Coal")), "Enter mandou " + sent);
        check(is(mc -> com.exemplo.paivapack.inventory.Flipper.plan() != null), "o flip escolhido não ficou guardado");
        ok("lista do flipper");
    }

    private void flipKeys() {
        platform(60, 74, 60, 30);
        server("setblock 60 74 62 oak_sign");
        ctx.waitTicks(20);
        flipMarket(800);
        Map<Integer, ItemStack> page = Map.of(10, lore(named(Items.GOLDEN_HORSE_ARMOR, "Buy Instantly"), "Price per unit: 1,000 coins"), 11, lore(named(Items.HOPPER, "Sell Instantly"), "Current tax: 1.1%"),
                13, named(Items.COAL, "Enchanted Coal"), 15, lore(named(Items.FILLED_MAP, "Create Buy Order"), "Click to setup Buy Order!"), 16, lore(named(Items.MAP, "Create Sell Offer"), "Current tax: 1.1%"), 48, named(Items.ARROW, "Go Back"));
        chest("Oddities ➜ Enchanted Coal", page);
        ctx.waitTicks(10);
        look("bazar-teclas");
        check(cfg().bazaarTax == 0.011, "taxa lida: " + cfg().bazaarTax);
        check(is(mc -> "ENCHANTED_COAL".equals(com.exemplo.paivapack.inventory.Flipper.product())), "o item aberto não foi reconhecido");
        press(GLFW.GLFW_KEY_3);
        check(is(mc -> mc.player.containerMenu.getCarried().getHoverName().getString().equals("Create Buy Order")), "a tecla 3 clicou em " + ctx.computeOnClient(mc -> mc.player.containerMenu.getCarried().getHoverName().getString()));
        esc();
        chest("Mining", Map.of(10, named(Items.COAL, "Buy Instantly")));
        press(GLFW.GLFW_KEY_1);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "a tecla clicou fora do Bazar");
        esc();
        chest("Confirm Buy Order", Map.of(13, lore(named(Items.COAL, "Buy Order"), "Click to submit order!"), 48, named(Items.ARROW, "Go Back")));
        settle(400);
        press(GLFW.GLFW_KEY_ENTER);
        check(is(mc -> mc.player.containerMenu.getCarried().getHoverName().getString().equals("Buy Order")), "Enter não confirmou");
        esc();
        chest("How many do you want?", Map.of(10, lore(named(Items.CHEST, "Buy only one!"), "Click to buy one!")));
        esc();
        openSign("", "^^^^^^^^^^^^^^^", "Enter amount", "to order");
        settle(300);
        shots("flip-placa-quantidade");
        esc();
        chest("How much do you want to pay?", Map.of(10, lore(named(Items.COAL, "Same as Top Order"), "Click to use this price!")));
        settle(400);
        esc();
        openSign("", "^^^^^^^^^^^^^^^", "Enter price", "per unit");
        settle(300);
        shots("flip-placa-preco");
        var sign = ctx.computeOnClient(mc -> (com.exemplo.paivapack.hud.SignText) mc.gui.screen());
        press(GLFW.GLFW_KEY_DOWN);
        press(GLFW.GLFW_KEY_ENTER);
        check(signLine(0).equals("fechada"), "escolher o preço não fechou a placa: " + signLine(0));
        String line = ctx.computeOnClient(mc -> sign.paivapack$line(0)); // o servidor do teste não abriu esta placa e recusa o texto
        check(line.equals("800.1"), "o preço na placa: " + line);
        cfg().bazaarKeys = false;
        chest("Oddities ➜ Enchanted Coal", page);
        settle(400);
        press(GLFW.GLFW_KEY_3);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "a tecla funcionou desligada");
        cfg().bazaarKeys = true;
        esc();
        ok("teclas e placas do Bazar");
    }

    private void flipOrders() {
        flipMarket(800);
        tell("[Bazaar] Buy Order Setup! 640x Enchanted Coal for 512,064 coins.");
        tell("[Bazaar] Sell Offer Setup! 100x Enchanted Diamond for 149,990 coins.");
        ctx.waitTicks(20);
        settle(30);
        flipMarket(800);
        ctx.waitTicks(25);
        check(rows("ordens").contains("Enchanted Coal") && rows("ordens").contains("na frente"), "painel: " + rows("ordens"));
        ctx.takeScreenshot("flip-painel");
        flipMarket(805);
        ctx.waitTicks(25);
        alert("Passaram a sua ordem");
        ctx.takeScreenshot("flip-passaram");
        chest("Your Bazaar Orders", Map.of(10, lore(named(Items.COAL, "BUY Enchanted Coal"), "Worth 512k coins", "", "Order amount: 640x", "Filled: 192/640 30%!", "", "Price per unit: 800.1 coins"),
                11, lore(named(Items.DIAMOND, "SELL Enchanted Diamond"), "Worth 149k coins", "", "Offer amount: 100x", "", "Price per unit: 1,499.9 coins"), 49, named(Items.BARRIER, "Close")));
        ctx.waitTicks(15);
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.Flipper.orders().getFirst().filled()) == 30, "quanto encheu: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.Flipper.orders()));
        esc();
        ctx.runOnClient(mc -> Alerts.quiet("marca"));
        flipMarket(806);
        ctx.waitTicks(25);
        check(ctx.computeOnClient(mc -> Alerts.last()).equals("marca"), "o aviso repetiu: " + ctx.computeOnClient(mc -> Alerts.last()));
        tell("[Bazaar] Your Buy Order for 640x Enchanted Coal was filled!");
        alert("Compra completa");
        command("/flip");
        settle(500);
        tap("page:MINE");
        look("flip-minhas");
        esc();
        tell("[Bazaar] Claimed 640x Enchanted Coal worth 512,064 coins bought for 800.1 each!");
        check(is(mc -> !com.exemplo.paivapack.Notes.book().under("flip.promessa.").isEmpty()), "escolher um flip na lista não guardou o que ele prometia");
        ctx.runOnClient(mc -> com.exemplo.paivapack.core.FlipLog.promise(com.exemplo.paivapack.Notes.book(), "ENCHANTED_COAL", 200, com.exemplo.paivapack.world.Purse.today()));
        tell("[Bazaar] Claimed 632,832 coins from selling 640x Enchanted Coal at 999.9 each!");
        check(written().contains("Lucro do flip: +120.8k (previsto +128k)"), "previsto e real: " + written());
        check(ctx.computeOnClient(mc -> Math.round(com.exemplo.paivapack.core.FlipLog.kept(com.exemplo.paivapack.Notes.book()) * 100)) == 94, "quanto do previsto veio");
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.core.FlipLog.total(com.exemplo.paivapack.Notes.book())) == 120_768, "lucro: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.core.FlipLog.total(com.exemplo.paivapack.Notes.book())));
        command("/flip");
        settle(500);
        tap("page:PROFIT");
        look("flip-lucro");
        esc();
        ctx.getInput().resizeWindow(1920, 1080);
        chest("Your Bazaar Orders", Map.of(10, named(Items.STICK, " "), 49, named(Items.BARRIER, "Close")));
        ctx.waitTicks(15);
        esc();
        ctx.waitTicks(25);
        check(rows("ordens").equals("[]"), "ordens que já acabaram ficaram no painel: " + rows("ordens"));
        ok("ordens do Bazar");
    }

    private void signSearch() {
        board("Hub");
        tab("Area: Hub");
        platform(60, 74, 60, 30);
        server("setblock 60 74 62 oak_sign");
        ctx.waitTicks(20);
        cfg().signHistory.clear();
        ctx.runOnClient(mc -> {
            Market.set(Prices.parse("{\"products\":{\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1000,\"buyPrice\":1200},\"buy_summary\":[{\"amount\":100,\"pricePerUnit\":1200,\"orders\":1}],\"sell_summary\":[{\"amount\":100,\"pricePerUnit\":1000,\"orders\":1}]}}}",
                    "{\"HYPERION\":900000000,\"ASPECT_OF_THE_DRAGON\":4000000}"));
            ItemDrawer.set(items("ENCHANTED_DIAMOND\tEnchanted Diamond\tDIAMOND\t0\t\t-1\t1\tUNCOMMON\t\t1280\t0\nHYPERION\tHyperion\tIRON_SWORD\t0\t\t-1\t0\tLEGENDARY\tSWORD\t0\t0\nASPECT_OF_THE_DRAGON\tAspect of the Dragons\tDIAMOND_SWORD\t0\t\t-1\t0\tLEGENDARY\tSWORD\t0\t0"));
        });
        chest("Auctions Browser", Map.of(48, named(Items.OAK_SIGN, "Search")));
        openSign("", "^^^^^^^^^^^^^^^", "Enter query", "");
        ctx.getInput().typeChars("asp");
        settle(300);
        shots("placa-pesquisa");
        press(GLFW.GLFW_KEY_TAB);
        check(signLine(0).equals("fechada"), "a placa não fechou");
        check(cfg().signHistory.equals(java.util.List.of("Aspect of the Dragons")), "histórico: " + cfg().signHistory);
        openSign("", "^^^^^^^^^^^^^^^", "Enter query", "");
        press(GLFW.GLFW_KEY_DOWN);
        ctx.takeScreenshot("placa-historico");
        esc();
        openSign("", "^^^^^^^^^^^^^^^", "Enter amount", "to order");
        settle(300);
        shots("placa-quantidade");
        double[] at = ctx.computeOnClient(mc -> new double[] {mc.getWindow().getWidth() * 0.7, mc.getWindow().getHeight() * 0.2 + (14 + 34 * 0.5) * com.exemplo.paivapack.paint.Ink.scale()});
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.waitTicks(2);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
        check(signLine(0).equals("fechada"), "o clique na quantidade não fechou: " + signLine(0));
        ctx.waitTicks(10);
        String line = ctx.computeOnClient(mc -> ((net.minecraft.world.level.block.entity.SignBlockEntity) mc.level.getBlockEntity(new net.minecraft.core.BlockPos(60, 74, 62))).getFrontText().getMessage(0, false).getString());
        System.out.println("[placa] " + line);
        openSign("", "", "Enter your", "auction bid");
        ctx.getInput().typeChars("asp");
        settle(200);
        press(GLFW.GLFW_KEY_ENTER);
        check(!signLine(0).equals("fechada"), "Enter fechou uma placa que não é de pesquisa");
        esc();
        ok("placas da AH e do Bazar");
    }

    private void optionCopy() {
        boolean before = cfg().fullBright;
        cfg().menuDark = 0.55;
        command("/copiaropcoes");
        ctx.waitTicks(3);
        String code = ctx.computeOnClient(mc -> mc.keyboardHandler.getClipboard());
        System.out.println("[opcoes] " + code.length() + " letras");
        check(code.startsWith("PAIVASKY1:") && code.length() < 12_000, "código: " + code.length());
        ctx.runOnClient(mc -> {
            cfg().fullBright = !before;
            cfg().menuDark = 0.9;
            cfg().autoTip = true;
            cfg().shiftSweep = cfg().shaftWarp = cfg().shaftTell = false;
            // um código feito à mão que tenta ligar o que age sozinho e desligar uma proteção
            cfg().scamNotice = cfg().reforgeHelp = cfg().priceWarning = cfg().slotLocks = cfg().protectStars = cfg().protectRecomb = true;
            mc.keyboardHandler.setClipboard(com.exemplo.paivapack.core.OptionCode.write(cfg(), Map.of("scamNotice", false, "reforgeHelp", false, "priceWarning", false, "slotLocks", false, "protectStars", false, "protectRecomb", false, "partyAutoStrangers", true, "fullBright", !before)));
        });
        boolean strangers = cfg().partyAutoStrangers;
        command("/colaropcoes");
        ctx.waitTicks(5);
        check(cfg().scamNotice && cfg().reforgeHelp && cfg().priceWarning && cfg().slotLocks && cfg().protectStars && cfg().protectRecomb && cfg().partyAutoStrangers == strangers, "o código mexeu no que protege ou no que age sozinho");
        ctx.runOnClient(mc -> mc.keyboardHandler.setClipboard(code));
        command("/colaropcoes");
        ctx.waitTicks(5);
        check(cfg().fullBright == before && cfg().menuDark == 0.55, "o código não valeu");
        check(cfg().autoTip, "uma opção de risco mudou pelo código");
        cfg().autoTip = false;
        command("/colaropcoes desfazer");
        ctx.waitTicks(5);
        check(cfg().fullBright != before && cfg().menuDark == 0.9, "não voltou como era");
        ctx.runOnClient(mc -> mc.keyboardHandler.setClipboard(com.exemplo.paivapack.core.OptionCode.write(cfg(), Map.of("shiftSweep", true, "shaftWarp", true, "shaftTell", true))));
        command("/colaropcoes");
        ctx.waitTicks(5);
        check(!cfg().shiftSweep && !cfg().shaftWarp && !cfg().shaftTell, "o código ligou o que age pelo jogador");
        cfg().shiftSweep = true;
        ctx.runOnClient(mc -> {
            cfg().fullBright = before;
            mc.keyboardHandler.setClipboard("nada");
        });
        command("/colaropcoes");
        ctx.waitTicks(5);
        check(lastChat().contains("Copie primeiro"), "texto que não é código: " + lastChat());
        ok("copiar e colar opções");
    }

    private void lobbyFill() {
        chest("SkyBlock Hub Selector", Map.of(10, lore(named(Items.QUARTZ_BLOCK, "SkyBlock Hub #1"), "Players: 12/80", "Server: m1A"), 11, lore(named(Items.QUARTZ_BLOCK, "SkyBlock Hub #2"), "Players: 50/80"),
                12, lore(named(Items.REDSTONE_BLOCK, "SkyBlock Hub #3"), "Players: 79/80")));
        settle(400);
        ctx.takeScreenshot("lotacao");
        esc();
        ok("lotação dos lobbies");
    }

    private void signSum() {
        platform(60, 74, 60, 30);
        server("setblock 60 74 62 oak_sign");
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.SignEditScreen(
                (net.minecraft.world.level.block.entity.SignBlockEntity) mc.level.getBlockEntity(new net.minecraft.core.BlockPos(60, 74, 62)), true, false)));
        ctx.waitTicks(3);
        ctx.getInput().typeChars("64*12");
        ctx.waitTicks(3);
        shots("placa");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_TAB);
        ctx.waitTicks(3);
        String line = ctx.computeOnClient(mc -> ((net.minecraft.world.level.block.entity.SignBlockEntity) mc.level.getBlockEntity(new net.minecraft.core.BlockPos(60, 74, 62))).getFrontText().getMessage(0, false).getString());
        check(line.equals("768"), "placa: " + line);
        esc();
        ok("conta na placa");
    }

    private void dungeonMore() {
        platform(27.5, 74, 48.5, 60);
        board("The Catacombs (M7)");
        tab("Dungeon: Catacombs");
        ctx.waitTicks(20);
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        tell("Tank Milestone ❸: You have tanked and dealt 180,000 Total Damage so far! 0m41s");
        alert("Marco 3: já conta para a run");
        row("marcos", "Marco", "3");
        bar("1,000/1,000❤     1/6 Secrets     100/100✎ Mana");
        bar("1,000/1,000❤     2/6 Secrets     100/100✎ Mana");
        server("worldborder warning time 10000");
        ctx.waitTicks(5);
        alert("Shadow Assassin pulando!");
        server("worldborder warning time 15");
        for (String text : new String[] {"The BLOOD DOOR has been opened!", "[BOSS] The Watcher: You have proven yourself. You may pass.", "[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!"}) tell(text);
        tell("Fulano activated a terminal! (3/7)");
        row("marcos", "Terminais", "3/7");
        server("fill 24 13 56 30 13 62 stone");
        server("fill 24 14 56 30 73 62 air");
        server("gamemode spectator @a");
        server("tp @a 27.5 17 51 0 5");
        ctx.waitTicks(15);
        sparks(net.minecraft.core.particles.ParticleTypes.FLAME, 27.5, 15, 59.5, 20, 0.3, 0.3, 0.3, 0);
        ctx.waitTicks(6);
        holds("dragoes", "Power");
        shots("dragoes");
        server("gamemode survival @a");
        ok("marcos, Shadow Assassin, terminais e dragões");
    }

    private void fights() {
        tab("Area: Spider's Den");
        board("Arachne's Sanctuary");
        platform(-283, 74, -190, 20);
        ctx.waitTicks(15);
        tell("☄ Fulano placed an Arachne's Calling! Something is awakening! (4/4)");
        holds("arachne", "até a Arachne");
        tell("[BOSS] Arachne: The Era of Spiders begins now.");
        ctx.waitTicks(10);
        check(!rows("arachne").contains("até"), "o tempo da Arachne não parou");
        tab("Area: Dwarven Mines", "Bestiary:", " Ghost 12: 1,000/2,500");
        board("The Mist");
        ctx.waitTicks(20);
        tab("Area: Dwarven Mines", "Bestiary:", " Ghost 12: 1,012/2,500");
        ctx.waitTicks(15);
        tell("RARE DROP! Volta (+212% ✯ Magic Find)");
        tell("The ghost's death materialized 1,000,000 coins from the mists!");
        row("fantasmas", "Mortos", "12");
        row("fantasmas", "Volta", "1");
        row("fantasmas", "Lucro", "1M");
        shots("fantasmas");
        tab("Area: The End");
        board("Dragon's Nest");
        ctx.waitTicks(20);
        tell("☬ You placed a Summoning Eye! (1/8)");
        tell("☬ The Superior Dragon has spawned!");
        alert("Superior Dragon");
        tell("SUPERIOR DRAGON DOWN!");
        tell("1st Damager - [MVP+] Fulano - 10,000,000");
        tell("Your Damage: 5,000,000 (Position #3)");
        expectLast("Dragão Superior: peso 300, olhos seus: 1");
        tab("Area: Hub");
        board("Slayer Quest", "Revenant Horror IV");
        ctx.waitTicks(20);
        chest("Revenant Horror RNG Meter", Map.of(10, lore(real(Items.PLAYER_HEAD, "Beheaded Horror", "BEHEADED_HORROR", 1), "SELECTED")));
        marked("[10:]");
        esc();
        tell("   RNG Meter - 100,000 Stored XP");
        tell("   RNG Meter - 101,500 Stored XP");
        row("medidor", "Garantido em", "266 bosses");
        shots("medidor");
        ok("Arachne, fantasmas, dragão e medidor");
    }

    private void crimsonMore() {
        tab("Area: Crimson Isle", "Faction Quests:", " ✖ Bladesoul", " ✔ Lavahorse x3", " ✖ Magmafish x20");
        board("Stronghold");
        ctx.waitTicks(20);
        row("pedidos", "Magmafish", "x20");
        check(!rows("pedidos").contains("Lavahorse"), "pedidos: " + rows("pedidos"));
        tell("A Vanquisher is spawning nearby!");
        alert("Vanquisher nascendo");
        tell("[NPC] Sirih: Oink.");
        expectLast("Sirih quer Sulphur [Pegar do sack]");
        shots("crimson");
        ok("pedidos, Vanquisher e NPCs");
    }

    private void stored() {
        tab("Area: Hub", "Profile: Apple");
        board("Village");
        ctx.waitTicks(20);
        chest("Ender Chest (1/9)", Map.of(12, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 40), 25, real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1)));
        esc();
        for (int i = 1; i <= 5; i++) {
            chest("Jumbo Backpack (Slot #" + i + ")", Map.of(10 + i, real(Items.GOLD_INGOT, "Enchanted Gold", "ENCHANTED_GOLD", 10 * i), 30, real(Items.COAL, "Enchanted Coal", "ENCHANTED_COAL", 64)));
            esc();
        }
        command("/guardado");
        ctx.waitTicks(30);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.StorageScreen), "a tela do guardado não abriu");
        shots("guardado");
        ctx.getInput().typeChars("hyper");
        ctx.waitTicks(8);
        shots("guardado-busca");
        esc2();
        ok("tudo o que está guardado");
    }

    /** O primeiro Esc sai do campo de texto. */
    private void esc2() {
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(2);
        esc();
    }

    /** Espera o painel ser refeito com este texto. */
    private void holds(String panel, String text) {
        for (int i = 0; i < 8 && !rows(panel).contains(text); i++) ctx.waitTicks(5);
        check(rows(panel).contains(text), "painel " + panel + " sem " + text + ": " + rows(panel));
    }

    /** Uma etapa que falha não esconde o resultado das outras. */
    private void each(Runnable... steps) {
        for (Runnable step : steps) try {
            step.run();
        } catch (AssertionError e) {
            failed.add(String.valueOf(e.getMessage()));
            System.out.println("" + e.getMessage());
            for (int i = 0; i < 3 && !is(mc -> mc.gui.screen() == null); i++) ctx.runOnClient(mc -> mc.player.closeContainer());
        }
    }

    /** Um bloco sozinho de um lado e nove juntos do outro: o melhor é sempre conhecido. */
    private void bestBlock() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("⏣ Royal Mines", "Purse: 60,000,000");
        String[] stats = {"Area: Dwarven Mines", "Stats:", " Mining Speed: ⸕2,000", " Mining Spread: ▚259", " Gemstone Spread: ▚50"};
        tab(stats);
        hold(lore(real(Items.DIAMOND_PICKAXE, "Titanium Pickaxe", "TITANIUM_PICKAXE", 1), "Breaking Power 6"));
        platform(420.5, 80, 420.5, 0);
        // As gemas usam o outro atributo
        server("setblock 418 81 423 red_stained_glass");
        server("fill 422 80 423 424 82 423 red_stained_glass_pane");
        server("tp @a 420.5 80 420.5 -34 5");
        ctx.waitTicks(20);
        check(picked().blocks() == 1.5 && picked().pos().getX() >= 422, "gema: " + picked());
        server("fill 418 80 423 424 82 423 air");
        ctx.waitTicks(10);
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.world.BlockPicker.pick()) == null, "sem minério ainda marca");
        // Mithril
        server("setblock 418 81 423 prismarine");
        server("fill 422 80 423 424 82 423 prismarine");
        ctx.waitTicks(20);
        server("tp @a 420.5 80 420.5 0 5");
        ctx.waitTicks(20);
        check(Math.abs(picked().blocks() - 3.59) < 0.001 && picked().pos().getX() >= 422 && picked().with().size() >= 3, "mithril: " + picked());
        inWorld("melhor-bloco", 0x9BE8BF, 300);
        inWorld("melhor-bloco-vizinhos", 0xFFFFFF, 200);
        long[] cost = ctx.computeOnClient(mc -> {
            try {
                var search = com.exemplo.paivapack.world.BlockPicker.class.getDeclaredMethod("search", Minecraft.class);
                search.setAccessible(true);
                for (int i = 0; i < 300; i++) search.invoke(null, mc);
                long start = System.nanoTime();
                for (int i = 0; i < 300; i++) search.invoke(null, mc);
                return new long[] {(System.nanoTime() - start) / 300_000};
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
        System.out.println("[minerio] cada busca leva " + cost[0] + " microssegundos");
        check(cost[0] < 2000, "a busca pesa: " + cost[0]);
        // Uma parede na frente dos nove: sobra o que dá para ver
        server("fill 421 80 421 425 84 421 stone");
        ctx.waitTicks(20);
        check(picked().pos().getX() == 418 && picked().blocks() == 1, "atrás da parede: " + picked());
        server("fill 421 80 421 425 84 421 air");
        ctx.waitTicks(20);
        check(picked().pos().getX() >= 422, "sem a parede: " + picked());
        // Titânio só passa na frente com a comissão aberta
        server("setblock 418 81 423 polished_diorite");
        ctx.waitTicks(20);
        check(picked().pos().getX() >= 422, "titânio sem comissão: " + picked());
        tab("Area: Dwarven Mines", "Commissions:", " Upper Mines Titanium: 40%");
        ctx.waitTicks(30);
        check(picked().pos().getX() == 418, "titânio com comissão: " + picked());
        tab("Area: Dwarven Mines", "Commissions:", " Upper Mines Titanium: DONE");
        ctx.waitTicks(30);
        check(picked().pos().getX() >= 422, "titânio com a comissão feita: " + picked());
        // Sem o atributo no Tab, ele é medido: cada batida leva mais dois
        ctx.runOnClient(mc -> com.exemplo.paivapack.Notes.book().set("minerar.Mining Spread", 0));
        server("setblock 418 81 423 air");
        server("tp @a 420.5 80 420.5 -40 5");
        for (int i = 0; i < 11; i++) {
            server("fill 422 80 423 424 82 423 prismarine");
            ctx.waitTicks(8);
            ctx.getInput().holdMouseFor(GLFW.GLFW_MOUSE_BUTTON_LEFT, 2);
            server("fill 422 81 423 424 81 423 bedrock");
            ctx.waitTicks(6);
        }
        double measured = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.BlockPicker.spread(false));
        check(measured == 200, "medido: " + measured);
        shows("melhorbloco", "~200");
        shots("melhor-bloco-painel");
        // Com a mão em outra coisa ou desligado, nada aparece
        server("fill 422 80 423 424 82 423 prismarine");
        hold(named(Items.STICK, "Stick"));
        ctx.waitTicks(10);
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.world.BlockPicker.pick()) == null, "marca sem a picareta");
        ok("melhor bloco");
    }

    /** Uma página como o Hypixel manda: a primeira linha são os botões, o resto é o que está guardado. */
    /** O jogo em português: descrição, menu, placar e chat, sem mexer no que o mod lê. */
    /** Um baú de verdade, aberto com o clique do jogador. */
    private void open(int x, int y, int z) {
        server("tp @a " + (x + 0.5) + " " + (y + 1) + " " + (z + 2.5));
        ctx.waitTicks(8);
        ctx.runOnClient(mc -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                new net.minecraft.world.phys.Vec3(x + 0.5, y + 1, z + 0.5), net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(x, y, z), false)));
        ctx.waitFor(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen, 60);
        ctx.waitTicks(25);
        esc();
    }

    private String kept(String query) {
        return ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.OtherChests.island(query).stream().map(h -> h.page() + "=" + h.count()).toList().toString());
    }

    /** Exportar, mudar tudo, importar e desfazer. */
    private void configMove() {
        java.nio.file.Path folder = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("paivapack/configuracoes");
        boolean bright = cfg().fullBright;
        ctx.runOnClient(mc -> {
            cfg().menuDark = 0.55;
            cfg().autoTip = false;
            cfg().scamNotice = true;
            cfg().aliases.clear();
            cfg().places.clear();
            cfg().aliases.add(new com.exemplo.paivapack.core.Alias("g", "warp garden"));
            cfg().chatHidden.clear();
            cfg().chatHidden.add(new com.exemplo.paivapack.core.Alias("cuidado com golpe", ""));
            cfg().aliases.add(new com.exemplo.paivapack.core.Alias("h", "warp hub §k§0 pay \u200bgolpista " + "9".repeat(180)));
            cfg().itemNames.put("TITANIUM_ORE", "§6Hyperion");
            cfg().inventory.add(new InventoryButton("bow", "/warp end"));
            cfg().places.add(new com.exemplo.paivapack.core.SavedPlace("Mina", 1, 2, 3, "Hub"));
        });
        command("/configuracao");
        settle(700);
        check(screenNow().equals("ConfigScreen"), "não abriu: " + screenNow());
        ctx.takeScreenshot("config-vazia");
        tap("save");
        settle(300);
        java.util.List<java.nio.file.Path> made;
        try (var all = Files.list(folder)) {
            made = all.toList();
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        check(made.size() == 1, "arquivos: " + made);
        ctx.takeScreenshot("config-salva");
        // Outra pessoa: tudo diferente, e uma opção que fala por ela
        ctx.runOnClient(mc -> {
            cfg().fullBright = !bright;
            cfg().menuDark = 0.9;
            cfg().autoTip = true;
            cfg().scamNotice = false;
            cfg().aliases.clear();
            cfg().chatHidden.clear();
            cfg().itemNames.clear();
            cfg().inventory.removeLast();
            cfg().places.clear();
        });
        java.nio.file.Path other;
        try {
            other = Files.writeString(folder.resolveSibling("de-um-amigo.json"), Files.readString(made.getFirst()).replace("\"scamNotice\": true", "\"scamNotice\": false").replace("\"autoTip\": false", "\"autoTip\": true"));
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        ctx.runOnClient(mc -> {
            cfg().autoTip = false;
            cfg().scamNotice = true;
            mc.gui.screen().onFilesDrop(List.of(other));
        });
        settle(700);
        check(is(mc -> cfg().menuDark == 0.9 && cfg().fullBright != bright), "mudou antes de confirmar");
        ctx.getInput().setCursorPos(5, 5);
        
        shots("config-previa");
        ctx.getInput().resizeWindow(1920, 1080);
        settle(300);
        tap("import");
        settle(300);
        check(is(mc -> cfg().menuDark == 0.55 && cfg().fullBright == bright), "as opções não vieram");
        check(is(mc -> !cfg().autoTip && cfg().scamNotice), "uma opção de cuidado mudou sem o jogador pedir");
        check(is(mc -> cfg().aliases.isEmpty() && cfg().places.isEmpty() && cfg().chatHidden.isEmpty() && cfg().itemNames.isEmpty() && cfg().inventory.size() == 14), "vieram comandos, lugares ou regras de chat sem pedir");
        ctx.takeScreenshot("config-pronta");
        tap("undo");
        settle(300);
        check(is(mc -> cfg().menuDark == 0.9 && cfg().fullBright != bright), "não desfez");
        // O próprio arquivo, inteiro
        tap("file:0");
        settle(500);
        tap("all");
        settle(300);
        check(is(mc -> cfg().menuDark == 0.55 && cfg().aliases.size() == 2 && cfg().inventory.getLast().command.equals("/warp end") && cfg().aliases.getFirst().command.equals("warp garden") && cfg().places.size() == 1 && cfg().places.getFirst().name.equals("Mina")), "trazer tudo não trouxe");
        check(is(mc -> !cfg().autoTip && cfg().scamNotice), "o arquivo próprio não valeu inteiro");
        tap("undo");
        settle(300);
        check(is(mc -> cfg().aliases.isEmpty() && cfg().places.isEmpty()), "desfazer não tirou os comandos");
        // Um arquivo qualquer não muda nada
        try {
            Files.writeString(other, "{\"oi\": 1}");
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        ctx.runOnClient(mc -> mc.gui.screen().onFilesDrop(List.of(other)));
        settle(300);
        ctx.takeScreenshot("config-errada");
        check(is(mc -> cfg().menuDark == 0.9), "um arquivo estranho mudou algo");
        // O código de um amigo, pela tela, também volta
        tap("copy");
        ctx.runOnClient(mc -> cfg().menuDark = 0.7);
        tap("paste");
        settle(300);
        check(is(mc -> cfg().menuDark == 0.9), "o código não valeu");
        tap("undo");
        settle(300);
        check(is(mc -> cfg().menuDark == 0.7), "o código não voltou");
        esc();
        ctx.runOnClient(mc -> cfg().fullBright = bright);
        command("/ps");
        settle(900);
        shots("config-menu");
        ctx.getInput().resizeWindow(1920, 1080);
        settle(300);
        double[] at = ctx.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).spot("config"));
        check(at != null, "falta o botão no menu");
        double scale = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        click((float) (at[0] * scale), (float) (at[1] * scale));
        settle(500);
        check(screenNow().equals("ConfigScreen"), "o botão do menu abriu: " + screenNow());
        press(GLFW.GLFW_KEY_ESCAPE);
        settle(300);
        check(screenNow().equals("MenuScreen"), "Esc não voltou ao menu: " + screenNow());
        esc();
        ok("importar e exportar");
    }

    /** O node é um bloco de terracota roxa: sem nenhuma partícula ele já tem que aparecer. */
    private void enderNodes() {
        for (String c : new String[] {"gamemode creative @a", "fill -4 -60 14 4 -57 14 end_stone", "setblock 0 -58 14 purple_terracotta",
                // Um atrás de um muro, no meio da Obsidian
                "fill 9 -60 8 21 -48 8 end_stone", "fill 14 -60 18 16 -58 20 obsidian", "setblock 15 -59 19 purple_terracotta",
                // Uma parede roxa do mapa não é node
                "fill -14 -60 14 -11 -58 14 purple_terracotta", "tp @a 0.5 -60 0.5 0 0"}) server(c);
        settle(20);
        check(is(mc -> EnderNodes.count() == 0), "marcou fora do The End");
        board("The End");
        tab("Area: The End");
        for (int i = 0; i < 60 && !is(mc -> EnderNodes.count() == 2); i++) ctx.waitTicks(5);
        check(is(mc -> EnderNodes.count() == 2), "nodes: " + ctx.computeOnClient(mc -> EnderNodes.count()));
        ctx.waitTicks(10);
        check(is(mc -> new BlockPos(0, -58, 14).equals(EnderNodes.nearest())), "o mais perto: " + ctx.computeOnClient(mc -> EnderNodes.nearest()));
        inWorld("node-perto", 0x5FD0E6, 60);
        // Só metade dele à vista, com o meio tapado: antes sumia
        server("setblock 0 -58 13 smooth_quartz_slab[type=bottom]");
        ctx.waitTicks(15);
        check(is(mc -> new BlockPos(0, -58, 14).equals(EnderNodes.nearest())), "sumiu com metade tapada");
        server("setblock 0 -58 13 air");
        // O de trás do muro não conta para quem não ligou o ESP
        server("tp @a 15.5 -60 0.5 0 0");
        ctx.waitTicks(15);
        int hidden = pixels("node-sem-esp", 0xD0A6FF);
        check(hidden < 20, "apareceu atrás do muro sem o ESP: " + hidden);
        check(is(mc -> !new BlockPos(15, -59, 19).equals(EnderNodes.nearest())), "deu o nome ao de trás do muro");
        if (Edition.FULL) {
            ctx.runOnClient(mc -> cfg().enderNodeEsp = cfg().enderNodeLine = true);
            ctx.waitTicks(15);
            check(is(mc -> new BlockPos(15, -59, 19).equals(EnderNodes.nearest())), "com o ESP: " + ctx.computeOnClient(mc -> EnderNodes.nearest()));
            inWorld("node-esp", 0xD0A6FF, 60);
            shots("nodes");
            ctx.runOnClient(mc -> cfg().enderNodeEsp = cfg().enderNodeLine = false);
        }
        // Quebrou: some na hora. Nasceu outro: aparece na hora, sem esperar a volta
        server("setblock 0 -58 14 bedrock");
        ctx.waitTicks(4);
        check(is(mc -> EnderNodes.count() == 1), "o quebrado ficou: " + ctx.computeOnClient(mc -> EnderNodes.count()));
        server("setblock 3 -58 14 purple_terracotta");
        ctx.waitTicks(4);
        check(is(mc -> EnderNodes.count() == 2), "o novo não apareceu: " + ctx.computeOnClient(mc -> EnderNodes.count()));
        ctx.runOnClient(mc -> cfg().enderNodes = false);
        ctx.waitTicks(4);
        check(is(mc -> EnderNodes.count() == 0), "desligado, continuou");
        ctx.runOnClient(mc -> cfg().enderNodes = true);
        ok("ender nodes");
    }

    private void islandChests() {
        board("Late Summer 11th", "Purse: 1,234,567");
        tab("Area: Private Island");
        settle(600);
        String gold = "minecraft:gold_ingot[custom_data={id:\"ENCHANTED_GOLD\"},custom_name=\"Enchanted Gold\"]";
        for (String c : new String[] {"gamemode creative @a", "setblock 40 -60 40 chest", "setblock 44 -60 40 chest[type=right,facing=south]", "setblock 45 -60 40 chest[type=left,facing=south]",
                "item replace block 40 -60 40 container.3 with " + gold + " 12", "item replace block 45 -60 40 container.1 with " + gold + " 30", "clear @a"}) server(c);
        open(40, -60, 40);
        open(45, -60, 40); // a outra metade do baú duplo
        check(kept("gold").equals("[Island 40 -60 40=12, Island 44 -60 40=30]"), "os baús da ilha: " + kept("gold"));
        open(44, -60, 40);
        check(kept("gold").equals("[Island 40 -60 40=12, Island 44 -60 40=30]"), "as duas metades são um baú só: " + kept("gold"));
        server("tp @a 80.5 -59 80.5"); // ao lado do baú a marca já some
        ctx.waitTicks(5);
        command("/achar gold");
        ctx.waitTicks(20);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.ui.StorageScreen), "/achar não abriu");
        ctx.takeScreenshot("achar");
        int marks = ctx.computeOnClient(mc -> Waypoints.count());
        sent.clear();
        tap("mark:Island 44 -60 40");
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() == null && Waypoints.count() == marks + 1) && sent.isEmpty(), "Marcar: " + sent);
        // Quebrado, o mod esquece; fora da ilha e na ilha dos outros, não aprende
        server("setblock 40 -60 40 air");
        server("tp @a 42.5 -59 43.5");
        ctx.waitTicks(50);
        check(kept("gold").equals("[Island 44 -60 40=30]"), "o baú quebrado continua na lista: " + kept("gold"));
        tab("Area: Hub");
        settle(600);
        server("setblock 40 -60 40 chest");
        server("item replace block 40 -60 40 container.3 with " + gold + " 9");
        open(40, -60, 40);
        check(kept("gold").equals("[Island 44 -60 40=30]"), "aprendeu um baú do Hub: " + kept("gold"));
        sent.clear();
        command("/achar gold");
        ctx.waitTicks(10);
        sent.clear();
        tap("mark:Island 44 -60 40");
        ctx.waitTicks(3);
        check(sent.equals(List.of("is")), "de fora da ilha, um clique leva até lá: " + sent);
        int before = ctx.computeOnClient(mc -> Waypoints.count());
        server("tp @a 80.5 -59 80.5");
        tab("Area: Private Island");
        settle(600);
        ctx.waitTicks(40);
        check(is(mc -> Waypoints.count() >= before && Waypoints.count() > 0), "chegando na ilha, a marca não apareceu");
        ctx.runOnClient(mc -> cfg().islandChests = false);
        open(40, -60, 40);
        check(kept("gold").equals("[Island 44 -60 40=30]"), "desligado, não guarda: " + kept("gold"));
        ctx.runOnClient(mc -> cfg().islandChests = true);
        tab();
        board();
        ok("baús da ilha");
    }

    private void savedPlaceAlert() {
        board("Purse: 1");
        tab("Area: Hub");
        settle(600);
        server("tp @a 0.5 -59 0.5");
        ctx.runOnClient(mc -> {
            cfg().places.clear();
            cfg().places.add(new com.exemplo.paivapack.core.SavedPlace("Pegar a isca", 30, -60, 0, "Hub"));
            cfg().places.add(new com.exemplo.paivapack.core.SavedPlace("Outra ilha", 60, -60, 0, "The Park"));
            cfg().placeAlert = true;
            Alerts.show("antes", 0xFFFFFF);
        });
        java.util.function.Supplier<String> last = () -> ctx.computeOnClient(mc -> Alerts.last());
        server("tp @a 28.5 -59 0.5");
        ctx.waitTicks(15);
        check(last.get().equals("Pegar a isca"), "chegando: " + last.get());
        ctx.runOnClient(mc -> Alerts.show("depois", 0xFFFFFF));
        server("tp @a 38.5 -59 0.5");
        ctx.waitTicks(15);
        server("tp @a 29.5 -59 0.5");
        ctx.waitTicks(15);
        check(last.get().equals("depois"), "repetiu sem ter saído: " + last.get());
        server("tp @a 60.5 -59 0.5");
        ctx.waitTicks(15);
        check(last.get().equals("depois"), "avisou o lugar de outra ilha: " + last.get());
        server("tp @a 30.5 -59 0.5");
        ctx.waitTicks(15);
        check(last.get().equals("Pegar a isca"), "a segunda chegada: " + last.get());
        ctx.runOnClient(mc -> {
            cfg().places.clear();
            cfg().placeAlert = false;
        });
        tab();
        board();
        ok("aviso ao chegar no lugar");
    }

    private void sacked(String line) {
        server("tellraw @a {\"text\":\"[Sacks] +1 items. (Last 30s.)\",\"hover_event\":{\"action\":\"show_text\",\"value\":\"Added items:\\n  " + line + " (Mining Sack)\"}}");
        ctx.waitTicks(4);
    }

    private void collectionProgress() {
        board("Purse: 1");
        tab("Area: Dwarven Mines");
        settle(600);
        ctx.runOnClient(mc -> ItemDrawer.set(items("COBBLESTONE\tCobblestone\tCOBBLESTONE\t0\t\t-1\t1\tCOMMON\t\t1\t0\nENCHANTED_COBBLESTONE\tEnchanted Cobblestone\tCOBBLESTONE\t0\t\t-1\t1\tCOMMON\t\t1\t0\nCOAL\tCoal\tCOAL\t0\t\t-1\t1\tCOMMON\t\t1\t0")));
        sacked("+500 Cobblestone");
        check(rows("colecao").equals("[]"), "sem ter visto o menu, não há o que mostrar: " + rows("colecao"));
        chest("Mining Collections", Map.of(10, lore(named(Items.COBBLESTONE, "Cobblestone VIII"), "View all your Cobblestone Collection", "progress!", "", "Progress to Cobblestone IX: 87.3%", "                     43,600/50k", "", "Click to view!"),
                11, lore(named(Items.COAL, "Coal X"), "Total Collected: 2,012,418", "", "Click to view!")));
        ctx.waitTicks(10);
        esc();
        sacked("+400 Cobblestone");
        sacked("+10 Enchanted Cobblestone");
        sacked("+900 Coal");
        ctx.waitTicks(10);
        String shown = rows("colecao");
        check(shown.contains("Cobblestone IX") && shown.contains("faltam 4.4k") && !shown.contains("Coal"), "a coleção: " + shown);
        shots("colecao");
        ctx.getInput().resizeWindow(1920, 1080);
        sacked("+100 Enchanted Cobblestone");
        ctx.waitTicks(5);
        check(rows("colecao").contains("chegou"), "chegou ao nível: " + rows("colecao"));
        tab();
        board();
        ok("coleção");
    }

    private void whyItFroze() {
        board("Purse: 1");
        tab("Area: Hub");
        settle(6000); // passa o tempo de carregar a ilha
        var hitches = com.exemplo.paivapack.performance.HitchWatch.hitches();
        long from = System.currentTimeMillis();
        ctx.runOnClient(mc -> {
            try {
                Thread.sleep(700);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        ctx.waitTicks(10);
        var worst = ctx.computeOnClient(mc -> hitches.worst(from, 1));
        boolean active = is(mc -> mc.isWindowActive());
        System.out.println("[TESTE] travada: " + worst + " janela na frente: " + active);
        check(!active || !worst.isEmpty() && worst.getFirst().took() >= 650 && worst.getFirst().took() < 2000 && worst.getFirst().cause() == com.exemplo.paivapack.core.Hitches.Cause.GAME, "a travada de 0,7 s: " + worst);
        check(!active || com.exemplo.paivapack.performance.HitchWatch.lost(from) >= 650, "a soma para o fim da run");
        ctx.runOnClient(mc -> hitches.server(System.currentTimeMillis() + 60_000, 90_000, "Hub"));
        command("/travadas");
        ctx.waitTicks(5);
        check(written().contains("1x servidor parado  90,0 s") && written().contains("Piores: 90,0 s às ") && lastChat().contains("Isso é do Hypixel ou da internet"), "/travadas: " + written());
        shots("travadas");
        board();
        ok("por que travou");
    }

    private void barelySells() {
        board("Purse: 1");
        settle(600);
        ctx.runOnClient(mc -> Market.set(Prices.parse("""
                {"products":{"ENCHANTED_GOLD":{"quick_status":{"sellPrice":1,"buyPrice":2,"sellMovingWeek":7000000,"buyMovingWeek":3500000}},
                "SPARE_PART":{"quick_status":{"sellPrice":1,"buyPrice":2,"sellMovingWeek":700,"buyMovingWeek":21}}}}""", "{}")));
        chest("Chest", Map.of(10, real(Items.GOLD_INGOT, "Enchanted Gold", "ENCHANTED_GOLD", 64), 11, real(Items.IRON_NUGGET, "Spare Part", "SPARE_PART", 1)));
        check(tooltip(11).contains("Quase não vende  ~3 por dia"), "o item parado: " + tooltip(11));
        check(!tooltip(10).contains("Quase não vende"), "o item que vende bem: " + tooltip(10));
        ctx.runOnClient(mc -> cfg().itemPrice = false);
        check(tooltip(11).contains("Quase não vende  ~3 por dia"), "sem o preço no item: " + tooltip(11));
        ctx.runOnClient(mc -> cfg().itemPrice = true);
        esc();
        board();
        ok("quase não vende");
    }

    private String big(String text) { return ctx.computeOnClient(mc -> com.exemplo.paivapack.world.GameText.big(Component.literal(text)).getString()); }

    private void gameInPortuguese() {
        ctx.runOnClient(mc -> cfg().gamePt = cfg().gamePtBoard = cfg().gamePtChat = cfg().gamePtTitle = cfg().gamePtTab = true);
        ItemStack sword = real(Items.DIAMOND_SWORD, "§6Aspect of the Dragons", "ASPECT_OF_THE_DRAGON", 1);
        sword.set(DataComponents.LORE, new ItemLore(java.util.stream.Stream.of("§7Damage: §c+225", "§7Strength: §c+100", "", "§6Ability: Dragon Rage §e§lRIGHT CLICK",
                "§7All Monsters in front of you take", "§a12,000 §7damage. Hit monsters take", "§7large knockback.", "§8Mana Cost: §3100", "",
                "§7Grants §c+30 ❁ Strength §7and §a+5 ❈ Defense§7.", "", "§6§lLEGENDARY SWORD").map(l -> (Component) Component.literal(l)).toList()));
        Map<Integer, ItemStack> menu = new java.util.HashMap<>();
        menu.put(10, sword);
        menu.put(12, lore(Items.PLAYER_HEAD, "§aYour Skills", "§7View your Skill progression and", "§7rewards.", "", "§eClick to view!"));
        menu.put(14, lore(Items.PAPER, "§aCoisa", "§7Some brand new sentence nobody wrote yet."));
        menu.put(49, named(Items.BARRIER, "§cClose"));
        chest("SkyBlock Menu", menu);
        tooltip(10); // a primeira vez só pede o dicionário
        ctx.waitFor(mc -> com.exemplo.paivapack.world.GameText.loaded(), 200);
        String said = tooltip(10);
        for (String one : new String[] {"Aspect of the Dragons", "Dano: ", "Força: ", "Habilidade: Dragon Rage", "Custo de Mana: ", "ESPADA LENDÁRIA", "e +5 ❈ Defesa"})
            check(said.replaceAll("§.", "").contains(one), "falta \"" + one + "\" em " + said);
        check(!said.contains("Strength") && !said.contains("LEGENDARY"), "sobrou inglês: " + said);
        check(said.contains(", Custo de Mana: ") || said.contains(", §8Custo de Mana"), "o custo tem a própria linha: " + said);
        String red = ctx.computeOnClient(mc -> net.minecraft.client.gui.screens.Screen.getTooltipFromItem(mc, slot(mc, 10)).stream().flatMap(l -> l.toFlatList().stream())
                .filter(c -> c.getString().contains("+225") || c.getString().contains("ESPADA")).map(c -> c.getString().strip() + "=" + c.getStyle().getColor()).toList().toString());
        check(red.contains("+225=red") && red.contains("ESPADA LENDÁRIA=gold"), "a cor mudou: " + red);
        check(tooltip(12).contains("Suas habilidades") && tooltip(12).contains("Clique para ver!"), "o botão do menu: " + tooltip(12));
        check(tooltip(14).contains("Some brand new sentence nobody wrote yet."), "a frase desconhecida mudou: " + tooltip(14));
        check(tooltip(49).contains("Fechar"), "o botão Close: " + tooltip(49));
        check(is(mc -> mc.gui.screen().getTitle().getString().equals("SkyBlock Menu")), "o título de verdade não pode mudar, os mods leem ele");
        check(is(mc -> slot(mc, 10).get(DataComponents.LORE).lines().getFirst().getString().contains("Damage")), "o item de verdade mudou");
        hovered("portugues-espada", 10);
        hovered("portugues-menu", 12);
        ctx.getInput().holdKey(GLFW.GLFW_KEY_LEFT_ALT);
        ctx.waitTicks(3);
        String english = tooltip(10);
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_ALT);
        check(english.contains("Strength"), "com Alt aparece o texto do jogo: " + english);
        ctx.runOnClient(mc -> {
            cfg().language = "en";
            com.exemplo.paivapack.core.Words.use("en", "en_us");
        });
        check(tooltip(10).contains("Strength"), "em inglês nada muda: " + tooltip(10));
        ctx.runOnClient(mc -> {
            cfg().language = "pt";
            com.exemplo.paivapack.core.Words.use("pt", "en_us");
        });
        // Quanto custa: o mesmo item a cada quadro, e um item novo
        long each = ctx.computeOnClient(mc -> {
            long t = System.nanoTime();
            for (int i = 0; i < 2000; i++) net.minecraft.client.gui.screens.Screen.getTooltipFromItem(mc, slot(mc, 10));
            return (System.nanoTime() - t) / 2000;
        });
        ctx.runOnClient(mc -> cfg().gamePt = false);
        long plain = ctx.computeOnClient(mc -> {
            long t = System.nanoTime();
            for (int i = 0; i < 2000; i++) net.minecraft.client.gui.screens.Screen.getTooltipFromItem(mc, slot(mc, 10));
            return (System.nanoTime() - t) / 2000;
        });
        ctx.runOnClient(mc -> cfg().gamePt = true);
        System.out.println("[TESTE] descrição: " + each / 1000 + " µs em português, " + plain / 1000 + " µs em inglês");
        check(each - plain < 200_000, "a tradução pesa " + (each - plain) / 1000 + " µs por quadro");
        esc();
        board("Late Summer 11th", "Purse: 1,234,567", "Slayer Quest");
        settle(600);
        String side = ctx.computeOnClient(mc -> {
            var scores = mc.level.getScoreboard();
            return scores.listPlayerScores(scores.getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR)).stream().map(e -> {
                var team = scores.getPlayersTeam(e.owner());
                return com.exemplo.paivapack.world.GameText.line(team, net.minecraft.world.scores.PlayerTeam.formatNameForTeam(team, e.ownerName())).getString().strip();
            }).sorted().toList().toString();
        });
        check(side.equals("[Bolsa: 1,234,567, Dia 11, fim do verão, Missão de slayer]"), "o placar: " + side);
        check(ctx.computeOnClient(mc -> {
            var team = new net.minecraft.world.scores.PlayerTeam(new net.minecraft.world.scores.Scoreboard(), "cor");
            team.setPlayerPrefix(Component.literal("Slayer Quest"));
            team.setColor(java.util.Optional.of(net.minecraft.world.scores.TeamColor.RED));
            var bare = net.minecraft.world.scores.PlayerTeam.formatNameForTeam(team, Component.empty());
            var made = com.exemplo.paivapack.world.GameText.line(team, bare);
            return made.getString().equals("Missão de slayer") && bare.getStyle().getColor() != null && bare.getStyle().getColor().equals(made.getStyle().getColor());
        }), "a cor do time continua na linha traduzida");
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.world.SkyBlock.board()).toString().contains("Purse: "), "o mod continua lendo o placar em inglês");
        ctx.takeScreenshot("portugues-placar");
        tell("§e[NPC] Banker§f: Hello there!");
        tell("§aYou have 3 items stashed away!");
        tell("§b[MVP+] Ana§f: Hello there!");
        tell("§6RARE DROP! §9Judgement Core");
        tell("§eYour Damage: §a1,234 §7(Position #5)");
        for (String who : new String[] {"Ana", "§9Party §8> §b[MVP+] Ana", "§dFrom §b[MVP+] Ana", "§dTo Ana"}) tell(who + "§f: Hello there!");
        tell("§7Ana ♲: DONE");
        tell("§b[MVP+] Ana §7♲§f: MAX");
        String chat = ctx.computeOnClient(PaivaPackGameTest::stored).replaceAll("§.", "");
        for (String one : new String[] {"[NPC] Banker: Oi!", "Você tem 3 itens no stash!", "[MVP+] Ana: Hello there!", "DROP RARO! Judgement Core", "Seu Dano: 1,234 (posição #5)", "Ana: Hello there!", "Party > [MVP+] Ana: Hello there!", "From [MVP+] Ana: Hello there!", "To Ana: Hello there!", "Ana ♲: DONE", "[MVP+] Ana ♲: MAX"})
            check(chat.contains(one), "falta \"" + one + "\" no chat: " + chat);
        press(GLFW.GLFW_KEY_T);
        ctx.waitTicks(8);
        ctx.takeScreenshot("portugues-chat");
        esc();
        // Os títulos: o que se desenha muda, o que os mods leem não
        ctx.runOnClient(mc -> {
            mc.gui.hud.setTimes(0, 100, 0);
            mc.gui.hud.setSubtitle(Component.literal("§eTalk to Maddox to claim your Wolf Slayer XP!"));
            mc.gui.hud.setTitle(Component.literal("§6§lNICE! SLAYER BOSS SLAIN!"));
            mc.gui.hud.setOverlayMessage(Component.literal("§cYou are too far away!"), false);
        });
        check(big("§6§lNICE! SLAYER BOSS SLAIN!").equals("BOA! BOSS DE SLAYER MORTO!"), "o título: " + big("§6§lNICE! SLAYER BOSS SLAIN!"));
        check(big("Vote for map 3 please").equals("Vote for map 3 please"), "um título desconhecido fica como veio");
        ctx.waitTicks(4);
        ctx.takeScreenshot("portugues-titulo");
        check(is(mc -> {
            Component t = Component.literal("§6§lNICE! SLAYER BOSS SLAIN!");
            int wide = mc.getWindow().getGuiScaledWidth();
            float fit = com.exemplo.paivapack.world.GameText.fit(t, 4, wide);
            return fit < 1 && mc.font.width(com.exemplo.paivapack.world.GameText.big(t)) * 4 * fit <= wide && com.exemplo.paivapack.world.GameText.fit(Component.literal("Vote for map 3 please, everyone, right now"), 4, wide) == 1;
        }), "o título traduzido passa da tela, ou o do jogo encolheu");
        ctx.runOnClient(mc -> mc.gui.hud.clearTitles());
        // O Tab, no nosso e no do jogo
        tab("      §3§lInfo", "§b§lArea: §7The Garden", " Server: §8mini12", " Gems: §a120", "§b§lPests:", " Alive: §c3", " Cooldown: §aREADY", "§a§lPlayers §f(2)", "§8[§e287§8] §bAna", "§8[§a12§8] §7Players");
        board("Purse: 1");
        settle(900);
        String[] lines = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.SkyBlock.tabText().stream().map(c -> com.exemplo.paivapack.world.GameText.tab(c).getString().strip()).toArray(String[]::new));
        String list = String.join(" / ", lines);
        for (String one : new String[] {"Informações", "Área: The Garden", "Servidor: mini12", "Pragas:", "Vivas: 3", "Espera: PRONTO", "Jogadores (2)", "[287] Ana", "[12] Players"})
            check(java.util.Arrays.asList(lines).contains(one), "falta \"" + one + "\" no Tab: " + list);
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.world.SkyBlock.tabText()).toString().contains("Alive: "), "o mod continua lendo o Tab em inglês");
        String foot = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.GameText.tabPage(Component.literal("\n§a§lActive Effects\n§7No effects active. Drink Potions or splash them on the\n§7ground to buff yourself!\n\n§d§lCookie Buff\n§7Something new\n")).getString());
        check(foot.equals("\nEfeitos ativos\nNenhum efeito ativo. Beba poções ou jogue no\nchão para ganhar bônus!\n\nBônus do cookie\nSomething new\n"), "embaixo do Tab: " + foot);
        boolean clean = ctx.computeOnClient(mc -> cfg().cleanTab);
        for (boolean ours : new boolean[] {true, false}) {
            ctx.runOnClient(mc -> cfg().cleanTab = ours);
            ctx.getInput().holdKey(GLFW.GLFW_KEY_TAB);
            ctx.waitTicks(25);
            ctx.takeScreenshot(ours ? "portugues-tab" : "portugues-tab-do-jogo");
            ctx.getInput().releaseKey(GLFW.GLFW_KEY_TAB);
            ctx.waitTicks(3);
        }
        ctx.runOnClient(mc -> cfg().cleanTab = clean);
        tab();
        board();
        ctx.runOnClient(mc -> cfg().gamePt = cfg().gamePtBoard = cfg().gamePtChat = cfg().gamePtTitle = cfg().gamePtTab = false);
        ok("portugues");
    }

    private static Map<Integer, ItemStack> page(int seed, int rows, int filled, boolean next) {
        Item[] kinds = {Items.DIAMOND_SWORD, Items.EMERALD, Items.GOLDEN_HELMET, Items.ENDER_PEARL, Items.BLAZE_ROD, Items.DIAMOND_CHESTPLATE, Items.BOOK, Items.BOW, Items.NETHER_STAR, Items.COAL};
        String[] tiers = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"};
        Map<Integer, ItemStack> all = new java.util.HashMap<>();
        for (int i = 0; i < 9; i++) all.put(i, named(Items.STAINED_GLASS_PANE.black(), " "));
        all.put(0, named(Items.ARROW, "Go Back"));
        if (next) all.put(8, named(Items.PLAYER_HEAD, "Next Page"));
        java.util.Random random = new java.util.Random(seed);
        for (int i = 0; i < filled; i++) {
            int kind = random.nextInt(kinds.length);
            all.put(9 + (i * 7 + seed) % (rows * 9), lore(count(kinds[kind], "Coisa " + seed + "-" + i, kinds[kind].getDefaultMaxStackSize() == 1 ? 1 : 1 + random.nextInt(64)), tiers[random.nextInt(6)]));
        }
        return all;
    }

    private void sized(String title, int rows, Map<Integer, ItemStack> items) {
        world.getServer().runOnServer(s -> {
            SimpleContainer content = new SimpleContainer(rows * 9);
            items.forEach((at, item) -> { if (at < rows * 9) content.setItem(at, item.copy()); });
            var type = switch (rows) { case 2 -> net.minecraft.world.inventory.MenuType.GENERIC_9x2; case 4 -> net.minecraft.world.inventory.MenuType.GENERIC_9x4; default -> net.minecraft.world.inventory.MenuType.GENERIC_9x6; };
            s.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inv, p) -> new ChestMenu(type, id, inv, content, rows), Component.literal(title)));
        });
        ctx.waitTicks(12);
    }

    private void pressAt(double[] at) {
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.waitTicks(2);
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(4);
    }

    /** Todas as páginas do Ender Chest e as mochilas na mesma tela, com a aberta funcionando como um baú comum. */
    private void storageBoard() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        board("Hub");
        tab("Area: Hub", "Profile: Apple");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> cfg().storageBoard = true);
        tell("Profile ID: 0a1b2c3d-1111-2222-3333-444455556666");
        java.util.function.Supplier<List<String>> pages = () -> ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.StorageBoard.pages());
        java.util.function.BiFunction<String, Integer, double[]> spot = (page, slot) -> ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.StorageBoard.middle(page, slot));
        sized("Ender Chest (1/4)", 6, page(1, 5, 30, true));
        check(pages.get().equals(List.of("Ender Chest 1", "Ender Chest 2", "Ender Chest 3", "Ender Chest 4")), "o título diz 4 páginas: " + pages.get());
        settle(300);
        shots("guardados-primeira-vez");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        for (int i = 2; i <= 4; i++) {
            sized("Ender Chest (" + i + "/4)", 6, page(i, 5, 12 + 9 * i, i < 4));
            esc();
        }
        sized("Jumbo Backpack (Slot #1)", 6, page(11, 5, 41, false));
        esc();
        sized("Greater Backpack (Slot #2)", 4, page(12, 3, 9, false));
        esc();
        sized("Small Backpack (Slot #5)", 2, page(13, 1, 4, false));
        esc();
        ctx.getInput().setCursorPos(5, 5);
        sized("Ender Chest (1/4)", 6, page(1, 5, 30, true));
        List<String> all = List.of("Ender Chest 1", "Ender Chest 2", "Ender Chest 3", "Ender Chest 4", "Backpack 1", "Backpack 2", "Backpack 5");
        check(pages.get().equals(all), "as páginas: " + pages.get());
        settle(500);
        check(is(mc -> mc.getWindow().getGuiScale() == 3), "as quatro páginas não couberam: escala " + ctx.computeOnClient(mc -> mc.getWindow().getGuiScale()));
        shots("guardados");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(5);
        // A aberta é um baú de verdade: pegar, não jogar fora ao clicar entre as páginas, guardar no lugar
        int slot = ctx.computeOnClient(mc -> { for (int i = 9; i < 54; i++) if (!slot(mc, i).isEmpty()) return i; return -1; });
        String name = ctx.computeOnClient(mc -> slot(mc, slot).getHoverName().getString());
        pressAt(spot.apply("Ender Chest 1", slot - 9));
        check(is(mc -> mc.player.containerMenu.getCarried().getHoverName().getString().equals(name)), "o clique na página aberta não pegou " + name);
        double[] gap = spot.apply("Ender Chest 1", 8);
        double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        pressAt(new double[] {gap[0] + 16 * gui, gap[1]});
        pressAt(new double[] {4, 500});
        check(is(mc -> mc.player.containerMenu.getCarried().getHoverName().getString().equals(name)), "o item da mão foi jogado fora");
        sent.clear();
        pressAt(spot.apply("Ender Chest 2", 3));
        check(sent.isEmpty(), "trocou de página com um item na mão: " + sent);
        pressAt(spot.apply("Ender Chest 1", slot - 9));
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty() && slot(mc, slot).getHoverName().getString().equals(name)), "não guardou de volta");
        settle(500); // dois cliques seguidos no mesmo espaço são um clique duplo
        // Do baú para o inventário: o espaço desenhado é o espaço que recebe
        pressAt(spot.apply("Ender Chest 1", slot - 9));
        settle(500);
        pressAt(ctx.computeOnClient(mc -> {
            var to = mc.player.containerMenu.getSlot(54 + 13);
            double g = mc.getWindow().getGuiScale();
            return new double[] {(field(mc, "leftPos") + to.x + 8) * g, (field(mc, "topPos") + to.y + 8) * g};
        }));
        check(is(mc -> slot(mc, slot).isEmpty() && mc.player.containerMenu.getCarried().isEmpty() && slot(mc, 54 + 13).getHoverName().getString().equals(name)), "o item não foi para o inventário");
        // Uma fechada: a descrição do item aparece, e um clique abre só ela, com um comando só
        double[] closed = spot.apply("Ender Chest 2", 9);
        ctx.getInput().setCursorPos(closed[0], closed[1]);
        settle(200);
        ctx.takeScreenshot("guardados-mouse");
        sent.clear();
        pressAt(closed);
        check(sent.equals(List.of("echest 2")), "o clique na página 2: " + sent);
        sized("Ender Chest (2/4)", 6, page(2, 5, 30, true));
        ctx.takeScreenshot("guardados-abriu");
        check(pages.get().equals(all), "depois de trocar: " + pages.get());
        // Rolar leva às mochilas; a aberta sai de vista sem deixar item solto na tela
        double[] middle = spot.apply("Ender Chest 2", 20);
        ctx.getInput().setCursorPos(middle[0], middle[1]);
        for (int i = 0; i < 12; i++) ctx.getInput().scroll(-1);
        settle(700);
        shots("guardados-fim");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(5);
        check(is(mc -> mc.player.containerMenu.slots.stream().allMatch(x -> x.y < -9000 || x.y >= 0 && x.y < field(mc, "imageHeight"))), "um espaço ficou para fora do quadro");
        sent.clear();
        pressAt(spot.apply("Backpack 5", 4));
        check(sent.equals(List.of("backpack 5")), "o clique na mochila 5: " + sent);
        // Pesquisar acende o item em todas
        ctx.runOnClient(mc -> box(mc).setValue("Coisa 11-4"));
        settle(400);
        ctx.takeScreenshot("guardados-pesquisa");
        ctx.runOnClient(mc -> box(mc).setValue(""));
        esc();
        // O menu Storage diz o que existe: a mochila 5 saiu, e a 7 nunca foi aberta
        Map<Integer, ItemStack> menu = new java.util.HashMap<>();
        for (int i = 1; i <= 4; i++) menu.put(8 + i, named(Items.ENDER_CHEST, "Ender Chest Page " + i));
        menu.put(13, named(Items.STAINED_GLASS_PANE.red(), "Ender Chest Page 5"));
        for (int i : new int[] {1, 2, 7}) menu.put(26 + i, named(Items.PLAYER_HEAD, "Backpack Slot " + i));
        menu.put(31, named(Items.STAINED_GLASS_PANE.brown(), "Empty Backpack Slot 5"));
        sized("Storage", 6, menu);
        esc();
        sized("Ender Chest (3/4)", 6, page(3, 5, 39, true));
        check(pages.get().equals(List.of("Ender Chest 1", "Ender Chest 2", "Ender Chest 3", "Ender Chest 4", "Backpack 1", "Backpack 2", "Backpack 7")), "depois do menu Storage: " + pages.get());
        esc();
        // Uma página nova, liberada depois do menu Storage: uma linha só, e ainda vazia
        sized("Ender Chest (2/5)", 6, page(2, 5, 30, true));
        check(pages.get().contains("Ender Chest 5"), "a página recém-liberada não apareceu: " + pages.get());
        esc();
        sized("Ender Chest (5/5)", 2, page(5, 1, 0, false));
        check(pages.get().contains("Ender Chest 5"), "a página aberta sumiu: " + pages.get());
        esc();
        sized("Ender Chest (2/5)", 6, page(2, 5, 30, true));
        settle(500);
        ctx.takeScreenshot("guardados-pagina-nova");
        int fresh = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.StoragePreview.all().getOrDefault("Ender Chest 5", List.of()).size());
        check(fresh == 9, "a página nova tem uma linha, e o quadro lembra " + fresh + " espaços");
        esc();
        check(is(mc -> mc.getWindow().getGuiScale() == mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode())), "a escala não voltou ao fechar");
        // Outro mod cuidando da textura do baú: três quadros sem ela, e a tela volta a ser a do jogo
        sized("Ender Chest (1/4)", 6, page(1, 5, 30, true));
        ctx.runOnClient(mc -> {
            try {
                var give = com.exemplo.paivapack.inventory.StorageBoard.class.getDeclaredMethod("giveUp", net.minecraft.client.gui.screens.inventory.ContainerScreen.class);
                give.setAccessible(true);
                give.invoke(null, mc.gui.screen());
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
        ctx.waitTicks(5);
        check(is(mc -> field(mc, "imageHeight") == 222 && mc.player.containerMenu.getSlot(0).x == 8 && mc.player.containerMenu.getSlot(0).y == 18 && mc.player.containerMenu.getSlot(54).x == 8
                && mc.getWindow().getGuiScale() == mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode())), "com outro mod no baú, os espaços ficaram fora do lugar");
        ctx.takeScreenshot("guardados-desistiu");
        esc();
        ctx.runOnClient(mc -> cfg().storageBoard = false);
        sized("Ender Chest (1/4)", 6, page(1, 5, 30, true));
        check(is(mc -> field(mc, "imageHeight") == 222 && mc.player.containerMenu.getSlot(0).x == 8), "desligada, o baú mudou de lugar");
        esc();
        ok("tudo em uma tela");
    }

    private void corpse(String helmet, double x, int y, double z) {
        server("summon armor_stand " + x + " " + y + " " + z + " {NoGravity:1b,Tags:[\"corpo\"],equipment:{head:{id:\"minecraft:diamond_helmet\",count:1,components:{\"minecraft:custom_data\":{id:\"" + helmet + "\"}}}}}");
    }

    /** Uma visita inteira ao Mineshaft: o tipo, os corpos vistos e os escondidos, a ordem, a chave que falta, o prêmio e o resumo. */
    private void mineshaftVisit() {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            cfg().dropReel = cfg().dropShow = false;
            Market.set(Prices.parse("{\"products\":{\"FINE_ONYX_GEM\":{\"quick_status\":{\"sellPrice\":50000,\"buyPrice\":51000}},\"UMBER_KEY\":{\"quick_status\":{\"sellPrice\":300000,\"buyPrice\":310000}},"
                    + "\"SUSPICIOUS_SCRAP\":{\"quick_status\":{\"sellPrice\":100000,\"buyPrice\":110000}}}}", "{}"));
        });
        // O lugar (-160, 4, -157) da lista fica 12 blocos à frente
        platform(-159.5, 5, -169.5, 8);
        server("kill @e[type=armor_stand]");
        server("clear @a");
        server("give @a tripwire_hook[custom_data={id:\"UMBER_KEY\"}]");
        corpse("LAPIS_ARMOR_HELMET", -156.5, 5, -163.5);
        corpse("ARMOR_OF_YOG_HELMET", -163.5, 5, -160.5);
        corpse("VANGUARD_HELMET", -153.5, 5, -166.5);
        // Atrás de um muro que vai até o teto da visão
        server("fill -170 5 -156 -150 12 -156 stone");
        corpse("LAPIS_ARMOR_HELMET", -157.5, 5, -153.5);
        tab("Area: Mineshaft", "Profile: Apple", "Frozen Corpses:", " Lapis: NOT LOOTED", " Lapis: NOT LOOTED", " Umber: NOT LOOTED", " Vanguard: NOT LOOTED", "Stats:", " Cold Resistance: 50");
        ctx.waitTicks(20); // o placar chega depois do Tab
        check(is(mc -> !Alerts.last().startsWith("Mineshaft")), "o resumo não esperou o placar: " + ctx.computeOnClient(mc -> Alerts.last()));
        board("12/26/26 m12AB TOPA_1", "Cold: -20❄");
        for (int i = 0; i < 40 && !is(mc -> Alerts.last().equals("Mineshaft Topaz 1")); i++) ctx.waitTicks(3);
        alert("Mineshaft Topaz 1");
        check(ctx.computeOnClient(mc -> Alerts.detail()).equals("Corpos: 2 Lapis, Umber, Vanguard. Sem a chave de Vanguard"), "resumo: " + ctx.computeOnClient(mc -> Alerts.detail()));
        ctx.takeScreenshot("mineshaft-entrada");
        ctx.waitTicks(80);
        row("mineshaft", "Tipo", "Topaz 1");
        row("mineshaft", "Frio", "20");
        check(is(mc -> Hud.rows("mineshaft").stream().anyMatch(r -> r.label().equals("Congela em") && r.value().matches("[6-9]:\\d\\d|10:\\d\\d"))), "tempo até congelar: " + rows("mineshaft"));
        check(is(mc -> Hud.rows("mineshaft").stream().anyMatch(r -> r.label().equals("Vanguard") && r.value().startsWith("sem chave  "))), "o Vanguard sem chave: " + rows("mineshaft"));
        check(is(mc -> Hud.rows("mineshaft").stream().filter(r -> r.label().equals("Lapis")).map(com.exemplo.paivapack.hud.Row::value).toList().getLast().equals("falta")), "o corpo atrás do muro já aparece: " + rows("mineshaft"));
        check(is(mc -> com.exemplo.paivapack.world.Shaft.route().size() == 2), "os que dá para abrir: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Shaft.route()));
        // O lugar à frente foi olhado e está vazio; os outros quatro não
        check(is(mc -> com.exemplo.paivapack.world.Shaft.unseen() == 4), "lugares ainda possíveis: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Shaft.unseen()));
        ctx.waitTicks(40);
        inWorld("mineshaft-1080", 0x7C9CFF, 200);
        shots("mineshaft");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        if (Edition.FULL) {
            ctx.runOnClient(mc -> cfg().shaftEsp = true);
            ctx.waitTicks(15);
            check(is(mc -> com.exemplo.paivapack.world.Shaft.route().size() == 3 && com.exemplo.paivapack.world.Shaft.unseen() == 0), "com o ESP: " + rows("mineshaft"));
            ctx.takeScreenshot("mineshaft-esp");
            ctx.runOnClient(mc -> cfg().shaftEsp = false);
        }
        // Abrir o Umber: a chave entra na conta, e ele sai da rota
        server("tp @a -163.5 5 -162.5");
        ctx.waitTicks(10);
        for (String line : new String[] {"▬▬▬▬▬▬▬▬▬▬", "  UMBER CORPSE LOOT! ", "  REWARDS", "    Fine Onyx Gemstone x20", "▬▬▬▬▬▬▬▬▬▬"}) tell(line);
        tab("Area: Mineshaft", "Profile: Apple", "Frozen Corpses:", " Lapis: NOT LOOTED", " Lapis: NOT LOOTED", " Umber: LOOTED", " Vanguard: NOT LOOTED");
        ctx.waitTicks(20);
        row("mineshaft", "Umber", "saqueado");
        row("mineshaft", "Rendeu", "700k");
        row("corpos", "Lucro", "700k");
        row("corpos", "Umber  1x", "700k");
        check(is(mc -> Hud.rows("corpos").stream().anyMatch(r -> r.label().equals("Chaves") && r.value().startsWith("-"))), "sem o gasto em chaves: " + rows("corpos"));
        check(is(mc -> Hud.rows("corpos").getLast().label().equals("Fine Onyx Gemstone  20x")), "o que mais rendeu: " + rows("corpos"));
        shots("corpos-lucro");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(5);
        check(is(mc -> com.exemplo.paivapack.world.Shaft.route().size() == (Edition.FULL ? 2 : 1)), "o corpo aberto continua na rota");
        // Quase congelando
        board("12/26/26 m12AB TOPA_1", "Cold: -97❄");
        ctx.waitTicks(20);
        check(is(mc -> Hud.rows("mineshaft").stream().anyMatch(r -> r.label().equals("Congela em") && r.value().startsWith("0:"))), "perto de congelar: " + rows("mineshaft"));
        check(is(mc -> List.of("Muito frio!", "Saia do Mineshaft!").contains(Alerts.last())), "sem aviso para sair: " + ctx.computeOnClient(mc -> Alerts.last()));
        ctx.takeScreenshot("mineshaft-frio");
        // Uma escavação, na outra ilha
        tell("  EXCAVATION COMPLETE ");
        tell("    Fine Onyx Gemstone x6");
        tell("▬▬▬▬▬▬▬▬▬▬");
        ctx.waitTicks(10);
        row("escavacao", "Lucro por vez", "200k");
        ctx.runOnClient(mc -> com.exemplo.paivapack.world.Shaft.end());
        ctx.waitTicks(4);
        expectLastStart("Mineshaft Topaz 1: 1 corpo, +700k em 0:");
        check(is(mc -> com.exemplo.paivapack.world.Shaft.log().visits().getLast().corpses.size() == 1), "a visita não foi guardada");
        server("kill @e[tag=corpo]");
        ok("visita ao mineshaft");
    }

    /** Entrar em um Mineshaft traz o grupo: uma vez, só do líder, e só com a opção ligada. */
    private void shaftWarp() {
        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        check(is(mc -> !cfg().shaftWarp), "o warp sozinho veio ligado");
        tell("The party was transferred to " + me + " by [VIP] Ana");
        check(enterShaft().isEmpty(), "levou a party com a opção desligada: " + sent);
        ctx.runOnClient(mc -> cfg().shaftWarp = true);
        check(enterShaft().equals(List.of("p warp")), "o líder entrou: " + sent);
        ctx.waitTicks(60);
        check(sent.size() == 1, "o warp saiu mais de uma vez: " + sent);
        tell("The party was transferred to [VIP] Ana by " + me);
        check(enterShaft().isEmpty(), "quem não lidera mandou o warp: " + sent);
        tell("[VIP] Ana has disbanded the party!");
        check(enterShaft().isEmpty(), "mandou o warp sem party: " + sent);
        ctx.runOnClient(mc -> cfg().shaftWarp = false);
        ok("warp do mineshaft");
    }

    /** Chega a um Mineshaft como em um mundo novo. @return o que o mod mandou */
    private List<String> enterShaft() {
        tab("Area: Hub");
        ctx.waitTicks(25);
        sent.clear();
        ctx.runOnClient(mc -> {
            com.exemplo.paivapack.world.Shaft.end();
            mc.player.tickCount = 0;
        });
        tab("Area: Mineshaft", "Frozen Corpses:", " Lapis: NOT LOOTED");
        ctx.waitTicks(65);
        return sent;
    }

    /** Os Glacite Tunnels: escolher um minério, ir de veio em veio, voltar quando esfria, e as telas. */
    private void tunnels() {
        ctx.getInput().resizeWindow(1920, 1080);
        tab("Area: Dwarven Mines");
        board("⏣ Glacite Tunnels", "Cold: -10❄");
        platform(0.5, 128, 200.5, 5);
        ctx.waitTicks(20);
        command("/tuneis");
        ctx.waitTicks(20);
        settle(700);
        shots("tuneis");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(5);
        tap("ore:Umber");
        settle(400);
        ctx.takeScreenshot("tuneis-umber");
        check(is(mc -> cfg().tunnelOre.equals("Umber")), "o clique não escolheu o Umber");
        esc();
        ctx.waitTicks(30);
        check(is(mc -> com.exemplo.paivapack.world.MineRoute.to().equals("Umber") && com.exemplo.paivapack.world.MineRoute.way().size() > 5), "sem linha até o Umber: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.MineRoute.to()));
        check(is(mc -> Hud.rows("tuneis").size() == 2 && Hud.rows("tuneis").getLast().value().equals("56 / 56")), "painel: " + rows("tuneis"));
        double yaw = ctx.computeOnClient(mc -> {
            var to = com.exemplo.paivapack.world.MineRoute.way().get(4).subtract(mc.player.position());
            return Math.toDegrees(Math.atan2(-to.x, to.z));
        });
        server("tp @a 0.5 128 200.5 " + yaw + " 15");
        ctx.waitTicks(10);
        inWorld("tuneis-linha", 0xE0A060, 300);
        // No veio: sem linha, e ele descansa. Saindo dali, o próximo é outro
        int first = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.Tunnels.vein());
        int[] at = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.MineRoute.map().floor(first));
        platform(at[0] + 0.5, at[1] + 1, at[2] + 0.5, 5);
        ctx.waitTicks(20);
        row("tuneis", "Umber", "aqui");
        check(is(mc -> !com.exemplo.paivapack.world.MineRoute.to().equals("Umber")), "minerando, a linha continua");
        // Longe do primeiro e de qualquer outro, para haver linha
        double[] away = ctx.computeOnClient(mc -> {
            var map = com.exemplo.paivapack.world.MineRoute.map();
            for (int far = 18; far < 60; far += 4) for (int i = 0; i < 8; i++) {
                double x = at[0] + 0.5 + far * Math.cos(i * Math.PI / 4), z = at[2] + 0.5 + far * Math.sin(i * Math.PI / 4);
                if (z > 200 && map.straight(map.veins("Umber"), x, at[1] + 1, z) > 14) return new double[] {x, z};
            }
            return null;
        });
        platform(away[0], at[1] + 1, away[1], 5);
        ctx.waitTicks(25);
        check(is(mc -> com.exemplo.paivapack.world.Tunnels.vein() != first && com.exemplo.paivapack.world.MineRoute.to().equals("Umber")), "não foi para o próximo veio: " + ctx.computeOnClient(mc -> first + " " + com.exemplo.paivapack.world.Tunnels.vein() + " " + com.exemplo.paivapack.world.MineRoute.to()) + rows("tuneis"));
        ctx.takeScreenshot("tuneis-proximo");
        // Frio demais: de volta ao acampamento
        board("⏣ Glacite Tunnels", "Cold: -84❄");
        ctx.waitTicks(20);
        alert("Volte para se aquecer");
        check(is(mc -> com.exemplo.paivapack.world.MineRoute.to().equals("Acampamento")), "com frio, a linha vai para " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.MineRoute.to()));
        board("⏣ Glacite Tunnels", "Cold: -10❄");
        ctx.waitTicks(20);
        check(is(mc -> com.exemplo.paivapack.world.MineRoute.to().equals("Umber")), "aquecido, a linha não voltou ao Umber");
        ctx.runOnClient(mc -> cfg().tunnelOre = "");
        command("/mineshaft");
        ctx.waitTicks(10);
        settle(700);
        shots("mineshaft-historico");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(5);
        tap("items");
        settle(500);
        ctx.takeScreenshot("mineshaft-itens");
        tap("session");
        settle(500);
        ctx.takeScreenshot("mineshaft-sessao");
        check(is(mc -> !com.exemplo.paivapack.world.Shaft.session().isEmpty()), "a sessão está vazia");
        tap("reset");
        settle(300);
        check(is(mc -> com.exemplo.paivapack.world.Shaft.session().isEmpty() && !com.exemplo.paivapack.world.Shaft.all().isEmpty()), "zerar a sessão não zerou, ou apagou o histórico");
        tap("all");
        esc();
        command("/menus");
        ctx.waitTicks(10);
        settle(700);
        shots("menus-cinco");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(5);
        esc();
        ok("túneis");
    }

    /** As Crystal Hollows: o placar, o chat, o nome das pessoas, os blocos, a tela, a linha, e a volta ao mesmo lobby. */
    private void hollowsTracker() {
        ctx.getInput().resizeWindow(1920, 1080);
        tab("Area: Crystal Hollows", "Crystals:", " Jade: ✖ Not Found", " Amber: ✖ Not Placed", " Topaz: ✔ Placed");
        board("12/26/26 m77CK", "⏣ Jungle Temple");
        platform(300.5, 100, 300.5, 5);
        ctx.waitTicks(30);
        check(is(mc -> Hud.rows("hollows").getFirst().label().equals("1  Jungle Temple")), "placar: " + rows("hollows"));
        tell("Party > Ana: divan 700 90 300 | queen 300 90 700");
        ctx.waitTicks(15);
        check(is(mc -> Hud.rows("hollows").size() == 3), "o que disseram no chat não entrou: " + rows("hollows"));
        alert("Achado: Goblin Queen's Den");
        tell("Party > Ana: xalx 700 90 300");
        ctx.waitTicks(15);
        check(is(mc -> Hud.rows("hollows").size() == 3), "aceitou um lugar do outro lado do mapa: " + rows("hollows"));
        // Atrás de um muro, o nome não conta; à vista, conta
        server("fill 296 100 306 305 106 306 stone");
        server("summon armor_stand 300.5 100 310.5 {CustomName:\"Odawa\",CustomNameVisible:1b,NoGravity:1b,Tags:[\"alvo\"]}");
        ctx.waitTicks(25);
        check(is(mc -> Hud.rows("hollows").size() == 3), "marcou alguém atrás do muro: " + rows("hollows"));
        server("fill 296 100 306 305 106 306 air");
        ctx.waitTicks(25);
        check(is(mc -> Hud.rows("hollows").getLast().label().equals("4  Odawa")), "não marcou quem está à vista: " + rows("hollows"));
        // Uma coluna do King Yolkar e uma Fairy Grotto nos blocos: só com a busca ligada
        platform(300.5, 100, 600.5, 5);
        server("setblock 310 101 610 red_wool");
        for (int i = 2; i < 5; i++) server("setblock 310 10" + i + " 610 dark_oak_stairs");
        server("setblock 292 101 612 magenta_stained_glass");
        ctx.waitTicks(40);
        check(is(mc -> Hud.rows("hollows").size() == 4), "leu os blocos com a busca desligada: " + rows("hollows"));
        ctx.runOnClient(mc -> cfg().hollowsScan = com.exemplo.paivapack.core.Edition.FULL);
        boolean full = is(mc -> com.exemplo.paivapack.core.Edition.FULL);
        for (int i = 0; i < 40 && full && !is(mc -> Hud.rows("hollows").size() == 6); i++) ctx.waitTicks(5);
        check(is(mc -> Hud.rows("hollows").size() == (com.exemplo.paivapack.core.Edition.FULL ? 6 : 4)), "a busca nos blocos: " + rows("hollows"));
        if (full) check(is(mc -> com.exemplo.paivapack.world.HollowsMap.finds().all().stream().anyMatch(f -> f.place() == com.exemplo.paivapack.core.HollowsPlace.KING && f.x() == 311.5 && f.y() == 100 && f.z() == 612.5)),
                "o ponto do King: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.HollowsMap.finds().all().toString()));
        command("/hollows");
        ctx.waitTicks(10);
        settle(700);
        shots("hollows-tela");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(5);
        tap("place:QUEEN");
        settle(300);
        ctx.takeScreenshot("hollows-escolhido");
        check(is(mc -> com.exemplo.paivapack.world.HollowsMap.goal() != null), "o clique não pôs a linha");
        esc();
        server("tp @a 300.5 100 600.5 0 5");
        ctx.waitTicks(15);
        inWorld("hollows-linha", 0xFFB35C, 60);
        // Outro lobby começa vazio; de volta ao primeiro, está tudo lá
        int known = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.HollowsMap.finds().all().size());
        ctx.runOnClient(mc -> cfg().hollowsScan = false);
        server("kill @e[tag=alvo]");
        tab("Area: Hub");
        ctx.waitTicks(30);
        board("12/26/26 m88AA", "⏣ Magma Fields");
        tab("Area: Crystal Hollows");
        ctx.waitTicks(30);
        check(is(mc -> com.exemplo.paivapack.world.HollowsMap.finds().all().isEmpty()), "o lobby novo já veio com lugares");
        tab("Area: Hub");
        ctx.waitTicks(30);
        board("12/26/26 m77CK", "⏣ Magma Fields");
        tab("Area: Crystal Hollows");
        ctx.waitTicks(30);
        check(is(mc -> com.exemplo.paivapack.world.HollowsMap.finds().all().size() == known), "de volta ao mesmo lobby, os lugares sumiram");
        ok("Crystal Hollows");
    }

    private void expectLastStart(String text) {
        String last = ctx.computeOnClient(mc -> ((GuiMessage) chatList(mc, "allMessages").getFirst()).content().getString());
        check(last.startsWith(text), "última mensagem: " + last);
    }

    /** Os baús com a cara do mod: a textura some, os espaços e o clique ficam, e o que é de outro mod ou do servidor não muda. */
    private void chestLook() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> cfg().ownChests = true);
        int stone = 0xC6C6C6;
        Map<Integer, ItemStack> menu = new java.util.HashMap<>();
        for (int i = 0; i < 54; i++) menu.put(i, named(Items.STAINED_GLASS_PANE.black(), " "));
        String[] names = {"Your Skills", "Collections", "Recipe Book", "SkyBlock Leveling", "Quests & Chapters", "Calendar and Events", "Storage"};
        Item[] kinds = {Items.DIAMOND_SWORD, Items.PAINTING, Items.BOOK, Items.NETHER_STAR, Items.WRITABLE_BOOK, Items.CLOCK, Items.ENDER_CHEST};
        for (int i = 0; i < 7; i++) menu.put(19 + i, lore(named(kinds[i], names[i]), "Click to view!"));
        menu.put(49, named(Items.BARRIER, "Close"));
        menu.put(50, named(Items.STAINED_GLASS_PANE.lime(), " "));
        menu.put(51, named(Items.STAINED_GLASS_PANE.black(), "Locked"));
        chest("SkyBlock Menu", menu);
        settle(400);
        int left = pixels("bau-menu", stone);
        check(left < 8000, "a textura do jogo ainda aparece: " + left);
        shots("bau-menu");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        check(is(mc -> com.exemplo.paivapack.inventory.ChestLook.on(mc.gui.screen())), "o menu ficou de fora");
        check(ctx.computeOnClient(mc -> ((net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen()).getMenu().slots.stream()
                .filter(x -> com.exemplo.paivapack.inventory.ChestLook.filler(mc.gui.screen(), x)).count()) == 54 - 10, "o vidro que some não é só o preto sem nome");
        esc();
        ctx.runOnClient(mc -> cfg().ownChestsGlass = false);
        chest("SkyBlock Menu", menu);
        settle(300);
        ctx.takeScreenshot("bau-com-vidro");
        esc();
        ctx.runOnClient(mc -> cfg().ownChestsGlass = true);
        // Um baú comum, cheio pela metade, e o clique nele
        Map<Integer, ItemStack> things = new java.util.HashMap<>();
        Item[] loot = {Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.ENDER_PEARL, Items.BLAZE_ROD, Items.DIAMOND_CHESTPLATE};
        for (int i = 0; i < 16; i++) things.put(i, lore(count(loot[i % 6], "Item " + i, i % 6 == 5 ? 1 : 1 + i * 4), i % 3 == 0 ? "LEGENDARY" : i % 3 == 1 ? "EPIC" : "RARE"));
        chest("Ender Chest (2/9)", things);
        settle(300);
        shots("bau-ender");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        clickSlot(1);
        ctx.waitTicks(4);
        check(is(mc -> !mc.player.containerMenu.getCarried().isEmpty()), "o clique no espaço não pegou o item");
        clickSlot(1);
        ctx.waitTicks(4);
        esc();
        // Cor, fundo e linhas escolhidos pela pessoa
        ctx.runOnClient(mc -> {
            cfg().chestColor = 0x2A1E4A;
            cfg().chestDark = 1;
            cfg().chestLines = 1;
        });
        chest("Ender Chest (2/9)", things);
        settle(300);
        int own = pixels("bau-cor", 0x2A1E4A);
        check(own > 20000, "a cor escolhida não apareceu: " + own);
        esc();
        ctx.runOnClient(mc -> {
            cfg().chestColor = -1;
            cfg().chestDark = Config.CHEST_DARK;
            cfg().chestLines = 0.5;
        });
        open(InventoryScreen.class);
        settle(300);
        int grey = pixels("inventario", stone);
        check(grey < 20000, "o inventário ficou com a textura do jogo: " + grey);
        shots("inventario");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        esc();
        // Os que não mudam: o que outros mods leem, um título desenhado pelo servidor, e tudo com a opção desligada
        for (String title : new String[] {"Heart of the Mountain", "\uE001\uE002"}) {
            chest(title, menu);
            settle(300);
            check(pixels("bau-fora", stone) > 20000, "este deveria ficar como veio: " + title);
            esc();
        }
        ctx.runOnClient(mc -> cfg().ownChests = false);
        chest("SkyBlock Menu", menu);
        settle(300);
        check(pixels("bau-desligado", stone) > 20000, "desligado e mudou");
        esc();
        ok("baus");
    }

    /** A fita de um drop raro para no item certo, só então o aviso sai, e nada fica preso na tela. */
    private void reel() {
        ctx.getInput().resizeWindow(1920, 1080);
        board("⏣ Crimson Isle");
        tab("Area: Crimson Isle");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> {
            String[] kinds = {"DIAMOND_SWORD", "NETHER_STAR", "GOLDEN_APPLE", "EYE_OF_ENDER", "BLAZE_ROD", "EMERALD", "BOOK", "DIAMOND_CHESTPLATE", "GHAST_TEAR", "MAGMA_CREAM"};
            String[] tiers = {"RARE", "EPIC", "LEGENDARY", "MYTHIC"};
            StringBuilder all = new StringBuilder();
            int n = 0;
            for (var section : com.exemplo.paivapack.core.DropList.sections()) for (var t : section.things()) if (!t.pet() && !t.book())
                all.append(t.name().toUpperCase().replaceAll("[^A-Z0-9]+", "_")).append('\t').append(t.name()).append('\t').append(kinds[n % kinds.length]).append("\t0\t\t-1\t0\t").append(tiers[n++ % 4]).append("\t\t0\t0\n");
            ItemDrawer.set(items(all.toString()));
            Market.set(Prices.parse("{\"products\":{}}", "{\"WARDEN_HEART\":54000000,\"NECRON_S_HANDLE\":420000000}"));
        });
        noPanels();
        tell("§5§lINSANE DROP! §7(§6Warden Heart§7) §b(+§b312% §b✯ Magic Find§b)");
        ctx.waitTicks(4);
        java.util.function.Supplier<String> showing = () -> ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.DropReel.showing());
        check(showing.get().equals("Warden Heart"), "a fita não começou: " + showing.get());
        check(!is(mc -> Alerts.last().contains("Warden Heart")), "o aviso contou antes da fita parar");
        settle(500);
        ctx.takeScreenshot("roleta-correndo");
        settle(700);
        ctx.takeScreenshot("roleta-freando");
        java.util.function.Supplier<String> center = () -> ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.DropShow.text());
        for (int i = 0; i < 100 && center.get().isEmpty(); i++) ctx.waitTicks(1);
        ctx.takeScreenshot("drop-centro-chegando");
        check(center.get().equals("Warden Heart [+54m]"), "o item não foi para o centro: " + center.get());
        check(!is(mc -> Alerts.last().contains("Warden Heart")), "o centro e o aviso escrito disseram a mesma coisa");
        settle(700);
        shots("drop-centro");
        ctx.getInput().resizeWindow(1920, 1080);
        settle(2200);
        check(center.get().isEmpty(), "o item ficou no centro: " + center.get());
        ctx.waitTicks(2);
        check(is(mc -> Alerts.last().equals("Guardado nos destaques: Warden Heart")), "o destaque não saiu depois do item: " + ctx.computeOnClient(mc -> Alerts.last()));
        check(showing.get().isEmpty(), "a fita ficou na tela: " + showing.get());
        // Um baú de dungeon com um item caro, com a tela dele aberta
        chest("Bedrock Chest", Map.of(11, real(Items.STICK, "Necron's Handle", "NECRON_S_HANDLE", 1), 31, lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "2,000,000 Coins")));
        clickSlot(31);
        ctx.waitTicks(4);
        check(showing.get().equals("Necron's Handle"), "o baú não fez a fita: " + showing.get());
        settle(900);
        ctx.takeScreenshot("roleta-bau");
        for (int i = 0; i < 100 && !is(mc -> Alerts.last().equals("Necron's Handle [+405.3m]")); i++) ctx.waitTicks(1);
        alert("Necron's Handle [+405.3m]"); // com o baú aberto, o aviso escrito
        check(center.get().isEmpty(), "o item cobriu o baú: " + center.get());
        ctx.takeScreenshot("roleta-bau-parou");
        esc();
        settle(2600);
        check(showing.get().isEmpty(), "a fita do baú ficou na tela");
        // Fechado antes de ela parar, o item vai para o centro
        chest("Bedrock Chest", Map.of(11, real(Items.STICK, "Necron's Handle", "NECRON_S_HANDLE", 1), 31, lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "2,000,000 Coins")));
        clickSlot(31);
        ctx.waitTicks(4);
        esc();
        for (int i = 0; i < 100 && center.get().isEmpty(); i++) ctx.waitTicks(1);
        check(center.get().equals("Necron's Handle [+405.3m]"), "o item do baú fechado: " + center.get());
        settle(3500);
        // Sem a fita, direto no centro; dois seguidos esperam a vez, e a pesca conta as tentativas
        ctx.runOnClient(mc -> {
            cfg().dropReel = false;
            com.exemplo.paivapack.Notes.book().set("dry.Baby Yeti", 311);
            Market.set(Prices.parse("{\"products\":{}}", "{\"WARDEN_HEART\":54000000,\"PET-BABY_YETI-EPIC\":2400000}"));
        });
        tell("§6§lPET DROP! §r§5Baby Yeti §r§b(+§r§b168% §r§b✯ Magic Find§r§b)");
        tell("§5§lINSANE DROP! §7(§6Warden Heart§7) §b(+§b312% §b✯ Magic Find§b)");
        ctx.waitTicks(2);
        ctx.takeScreenshot("drop-pet-nascendo");
        check(center.get().equals("Baby Yeti [+2.4m] depois de 311"), "o pet no centro: " + center.get());
        settle(900);
        shots("drop-pet");
        ctx.getInput().resizeWindow(1920, 1080);
        for (int i = 0; i < 80 && !center.get().startsWith("Warden"); i++) ctx.waitTicks(1);
        check(center.get().equals("Warden Heart [+54m]"), "o segundo não teve a vez: " + center.get());
        settle(3400);
        check(center.get().isEmpty(), "o segundo ficou no centro");
        // Tudo desligado, volta o aviso de sempre
        ctx.runOnClient(mc -> cfg().dropShow = false);
        tell("§5§lINSANE DROP! §7(§6Warden Heart§7) §b(+§b312% §b✯ Magic Find§b)");
        ctx.waitTicks(3);
        alert("Warden Heart [+54m]");
        check(showing.get().isEmpty(), "desligada e apareceu");
        ctx.runOnClient(mc -> cfg().dropReel = cfg().dropShow = true);
        ok("roleta");
    }

    /** Um drop raro só sai para o Discord depois do sim, com tudo o que o canal mostra. */
    private void rngChannel() {
        var got = new java.util.concurrent.CopyOnWriteArrayList<String>();
        com.sun.net.httpserver.HttpServer api;
        try {
            api = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        api.createContext("/", e -> {
            try (e) {
                if (e.getRequestMethod().equals("POST")) got.add(new String(e.getRequestBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                e.sendResponseHeaders(200, 0);
            }
        });
        api.start();
        ctx.getInput().resizeWindow(1920, 1080);
        board("⏣ Crimson Isle");
        tab("Area: Crimson Isle");
        ctx.waitTicks(25);
        String before = ctx.computeOnClient(mc -> {
            String old = cfg().profileServer;
            cfg().profileServer = "http://127.0.0.1:" + api.getAddress().getPort();
            cfg().dropReel = cfg().dropShow = cfg().rngPost = cfg().rngAsked = false;
            com.exemplo.paivapack.world.RngFeed.forget();
            Market.set(Prices.parse("{\"products\":{}}", "{\"WARDEN_HEART\":54000000,\"PET-BABY_YETI-EPIC\":2400000,\"PET-BABY_YETI-LEGENDARY\":90000000}"));
            com.exemplo.paivapack.Notes.book().set("dry.Baby Yeti", 311);
            return old;
        });
        try {
            noPanels();
            String heart = "§5§lINSANE DROP! §7(§6Warden Heart§7) §b(+§b312% §b✯ Magic Find§b)";
            tell(heart);
            ctx.waitTicks(30);
            check(got.isEmpty(), "mandou sem perguntar: " + got);
            check(is(mc -> com.exemplo.paivapack.world.RngFeed.waiting().equals("Warden Heart")), "não guardou o drop");
            shots("rng-pergunta");
            ctx.getInput().resizeWindow(1920, 1080);
            command("/canalrng sim");
            for (int i = 0; i < 100 && got.isEmpty(); i++) ctx.waitTicks(1);
            check(got.size() == 1, "o sim não mandou o drop guardado: " + got);
            String[] part = got.getFirst().split("\n", 3);
            var post = com.exemplo.paivapack.core.RngPost.parse(part[2]);
            check(part[0].equals(ctx.computeOnClient(mc -> mc.getUser().getName())) && part[1].matches("[0-9a-f]{32}"), "nick ou número: " + got);
            check(post != null && post.name().equals("Warden Heart") && post.worth() == 54_000_000 && post.find() == 312 && post.place().equals("Crimson Isle"), "drop: " + part[2]);
            tell("§6§lPET DROP! §r§6Baby Yeti §r§b(+§r§b168% §r§b✯ Magic Find§r§b)");
            for (int i = 0; i < 100 && got.size() < 2; i++) ctx.waitTicks(1);
            var pet = got.size() < 2 ? null : com.exemplo.paivapack.core.RngPost.parse(got.get(1).split("\n", 3)[2]);
            check(pet != null && pet.pet() && pet.tier().equals("LEGENDARY") && pet.tries() == 311, "pet: " + got);
            ctx.waitTicks(5);
            shots("rng-enviado");
            ctx.getInput().resizeWindow(1920, 1080);
            command("/canalrng nao");
            tell(heart);
            ctx.waitTicks(60);
            check(got.size() == 2, "mandou depois do não: " + got);
            check(is(mc -> com.exemplo.paivapack.world.RngFeed.waiting().isEmpty()), "perguntou de novo depois do não");
            // Um ultrarraro da mesa de experimentos, que o jogo não anuncia como drop: duas rodadas sem nada e ele na terceira
            command("/canalrng sim");
            board("Your Island", "Purse: 60,000,000");
            tab("Area: Private Island");
            tell("Profile ID: 0a1b2c3d-7777-aaaa-9999-444455556666");
            ctx.waitTicks(40);
            ctx.runOnClient(mc -> {
                cfg().dropShow = true;
                Market.set(Prices.parse("{\"products\":{\"ENCHANTMENT_PROSECUTE_6\":{\"quick_status\":{\"buyPrice\":98054008,\"sellPrice\":93105144,\"buyVolume\":10,\"sellVolume\":10}}}}", "{\"NADA\":1}"));
            });
            ItemStack common = lore(named(Items.ENCHANTED_BOOK, "Enchanted Book"), "Item Reward", "", "Growth VI");
            ItemStack ultra = lore(named(Items.ENCHANTED_BOOK, "Enchanted Book"), "ULTRA-RARE BOOK!", "", "Prosecute VI");
            superpairs("Metaphysical", Map.of(10, common), prize("Metaphysical", "100,000", "20,000", "Growth VI"), "120k", "Growth VI");
            superpairs("Metaphysical", Map.of(10, common, 14, ultra), prize("Metaphysical", "80,000", "20,000"), "100k");
            ctx.waitTicks(40);
            check(got.size() == 2, "mandou um livro comum, ou um que só apareceu na mesa: " + got);
            chest("Superpairs (Metaphysical)", cards(Map.of(10, common, 14, ultra, 15, ultra)));
            ctx.waitTicks(8);
            esc();
            tell("You claimed the Superpairs rewards!");
            tell(" +150k Enchanting Exp");
            tell(" +Prosecute VI");
            ctx.waitTicks(12);
            check(is(mc -> com.exemplo.paivapack.hud.DropShow.showing().equals("Prosecute VI")), "o livro não foi para o centro: " + ctx.computeOnClient(mc -> com.exemplo.paivapack.hud.DropShow.text()));
            for (int i = 0; i < 100 && got.size() < 3; i++) ctx.waitTicks(1);
            shots("rng-mesa");
            ctx.getInput().resizeWindow(1920, 1080);
            var book = got.size() < 3 ? null : com.exemplo.paivapack.core.RngPost.parse(got.get(2).split("\n", 3)[2]);
            check(book != null && book.name().equals("Prosecute VI") && book.worth() > 90_000_000 && book.tries() == 3 && book.nth() == 1 && book.place().equals("Experimentation Table (Metaphysical)"), "livro: " + got);
            System.out.println("[CANAL] " + got.get(2).replace("\n", " | "));
            // A página do resumo diz o mesmo que o chat: o outro livro conta uma vez só
            superpairs("Metaphysical", Map.of(10, common, 14, ultra, 15, ultra), prize("Metaphysical", "100,000", "20,000", "Prosecute VI"), "120k", "Prosecute VI");
            ctx.waitTicks(60);
            var second = got.size() != 4 ? null : com.exemplo.paivapack.core.RngPost.parse(got.get(3).split("\n", 3)[2]);
            check(second != null && second.tries() == 1 && second.nth() == 2 && second.last() > 0, "o segundo livro: " + got);
        } finally {
            api.stop(0);
            ctx.runOnClient(mc -> cfg().profileServer = before);
        }
        ok("canal rng");
    }

    /** Quem acha o portal conta ao grupo; quem recebe ganha a linha até ele. */
    private void shaftCall() {
        ctx.getInput().resizeWindow(1920, 1080);
        tab("Area: Dwarven Mines", "Commissions:", " Upper Mines Titanium: 40%");
        board("⏣ Glacite Tunnels", "Purse: 60,000,000");
        platform(91.5, 123, 397.5, 5);
        tell("[VIP] Ana joined the party.");
        sent.clear();
        tell("WOW! You found a Glacite Mineshaft portal!");
        ctx.waitTicks(10);
        check(sent.size() == 1 && sent.getFirst().equals("pc x: 91, y: 123, z: 397 | Mineshaft | /warp base > Jade > Umber > Peridot (260 m)"), "aviso do portal: " + sent);
        check(is(mc -> chatList(mc, "allMessages").stream().anyMatch(m -> ((GuiMessage) m).content().getString().equals("O grupo foi avisado do portal. [Trazer o grupo]"))), "faltou oferecer trazer o grupo");
        check(is(mc -> com.exemplo.paivapack.world.MineRoute.way().isEmpty() || !com.exemplo.paivapack.world.MineRoute.to().equals("Mineshaft")), "rota até o próprio portal");
        // Na base, o aviso de outra pessoa
        platform(0.5, 128, 200.5, 0);
        tell("Party > [VIP] Ana: x: 91, y: 123, z: 397 | Mineshaft | /warp base > Jade > Umber > Peridot (260 m)");
        alert("Mineshaft de Ana");
        ctx.waitTicks(20);
        check(is(mc -> com.exemplo.paivapack.world.MineRoute.to().equals("Mineshaft") && com.exemplo.paivapack.world.MineRoute.way().size() > 5), "sem rota até o portal: "
                + ctx.computeOnClient(mc -> com.exemplo.paivapack.world.MineRoute.to() + " " + com.exemplo.paivapack.world.MineRoute.way().size()));
        double yaw = ctx.computeOnClient(mc -> {
            var to = com.exemplo.paivapack.world.MineRoute.way().get(4).subtract(mc.player.position());
            return Math.toDegrees(Math.atan2(-to.x, to.z));
        });
        server("tp @a 0.5 128 200.5 " + yaw + " 15");
        ctx.waitTicks(10);
        inWorld("rota-mineshaft", 0x9BE8BF, 300);
        // Perto dele, a linha termina no portal, e na chegada a rota volta para a comissão
        platform(91.5, 123, 385.5, 5);
        ctx.waitTicks(20);
        check(is(mc -> com.exemplo.paivapack.world.MineRoute.way().getLast().distanceTo(new net.minecraft.world.phys.Vec3(91.5, 123, 397.5)) < 1), "a linha não chega no portal");
        inWorld("portal-mineshaft", 0x9BE8BF, 200);
        server("tp @a 91.5 123 396.5 0 5");
        ctx.waitTicks(30);
        check(is(mc -> !com.exemplo.paivapack.world.MineRoute.to().equals("Mineshaft")), "chegou e a rota continua");
        ok("mineshaft");
    }

    private com.exemplo.paivapack.world.BlockPicker.Pick picked() {
        var pick = ctx.computeOnClient(mc -> com.exemplo.paivapack.world.BlockPicker.pick());
        if (pick == null) throw new AssertionError("nenhum bloco marcado");
        return pick;
    }

    /** Um chão novo longe do começo do mundo. */
    private void platform(double x, int y, double z, int pitch) {
        server("gamemode spectator @a");
        server("tp @a " + x + " " + y + " " + z + " 0 " + pitch);
        ctx.waitTicks(20);
        int cx = (int) Math.floor(x);
        int cz = (int) Math.floor(z);
        server("fill " + (cx - 10) + " " + (y - 1) + " " + (cz - 10) + " " + (cx + 10) + " " + (y - 1) + " " + (cz + 14) + " stone");
        server("tp @a " + x + " " + y + " " + z + " 0 " + pitch);
        server("gamemode survival @a");
        ctx.waitTicks(10);
    }

    /** O Rift: tempo, Motes, efígies, Crux, Kloon, caverna viva, Vermin e as Fairy Souls. */
    private void rift() {
        ctx.runOnClient(mc -> cfg().fairySouls = true);
        tab("Area: The Rift");
        server("time set noon");
        platform(150.5, 78, 88.5, 5);
        board("⏣ Stillgore Château", "Effigies", "Motes: 137,242");
        server("team modify linha1 prefix [{text:\"Effigies: \"},{text:\"⧯\",color:\"gray\"},{text:\"⧯⧯⧯⧯\",color:\"red\"},{text:\"⧯\",color:\"gray\"}]");
        ItemStack talisman = real(Items.GHAST_TEAR, "Crux Talisman", "CRUX_TALISMAN_3", 1);
        talisman.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("  3 Shy: 88/100 kills"), Component.literal("  2 Volt: 6/10 kills"), Component.literal("  4 Puff: MAXED"))));
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(20, talisman));
        bar("12m 0s\uE020 Left");
        ctx.waitTicks(25);
        board("⏣ Stillgore Château", "Effigies", "Motes: 139,242");
        server("team modify linha1 prefix [{text:\"Effigies: \"},{text:\"⧯\",color:\"gray\"},{text:\"⧯⧯⧯⧯⧯\",color:\"red\"}]");
        bar("8m 24s\uE020 Left");
        ctx.waitTicks(25);
        row("rift", "Tempo", "8:24");
        row("rift", "Motes", "139.2k");
        row("rift", "Efígies de pé", "1");
        check(rows("rift").contains("Próxima volta em"), "rift: " + rows("rift"));
        check(rows("crux").contains("88/100") && !rows("crux").contains("Puff"), "crux: " + rows("crux"));
        tell("PUNCHCARD! You punched [VIP] Ana and both regained +25\uE020 Rift Time!");
        row("rift", "Punchcard", "1/20");
        for (int i = 0; i < 6; i++) {
            server("particle minecraft:heart 148 78 92 0 0 0 0 3 force");
            ctx.waitTicks(2);
        }
        check(pixels("real-rift", 0xFF8A8A) > 300, "a efígie não apareceu");
        ctx.getInput().resizeWindow(854, 480);
        tell("⚠ Get back in the arena or you will DIE!!! ⚠");
        alert("Volte para a arena  2.3s");
        bar("0m 55s\uE020 Left");
        alert("Falta um minuto de Rift");

        // Vermin à vista, com o aspirador na mão
        board("⏣ West Village");
        hold(real(Items.HOPPER, "Turbomax Vacuum", "TURBOMAX_VACUUM", 1));
        server("summon silverfish 150.5 78 92.5 {NoAI:1b,Tags:[\"alvo\"],attributes:[{id:\"minecraft:max_health\",base:8d}],Health:8f}");
        ctx.waitTicks(25);
        check(pixels("real-vermin", 0xFF8A8A) > 100, "o Vermin não ganhou contorno");
        ctx.getInput().resizeWindow(854, 480);
        server("kill @e[tag=alvo]");

        // O metal muda de lugar; a cobra cresce e depois para
        board("⏣ Living Cave");
        server("tp @a 0.5 -60 0.5 0 25");
        ctx.waitTicks(25); // o lugar é longe: sem esperar, o servidor recusa o bloco
        server("setblock 0 -60 3 lapis_ore");
        ctx.waitTicks(25);
        ctx.getInput().holdMouseFor(GLFW.GLFW_MOUSE_BUTTON_LEFT, 3);
        ctx.waitTicks(2);
        server("setblock 0 -60 3 stone");
        server("setblock 1 -60 3 lapis_ore");
        hold(real(Items.IRON_PICKAXE, "Eon Pickaxe", "EON_PICKAXE", 1));
        ctx.waitTicks(3);
        check(pixels("real-metal", 0x9BE8BF) > 300, "o Living Metal não ganhou marca");
        ctx.getInput().resizeWindow(854, 480);
        for (int i = 0; i < 5; i++) {
            server("setblock " + (-3 + i) + " -59 5 lapis_block");
            ctx.waitTicks(2);
        }
        ctx.waitTicks(3);
        server("setblock -3 -59 5 stone");
        ctx.waitTicks(8);
        check(pixels("real-caverna", 0x9BE8BF) > 300, "a caverna não ganhou marcas");
        ctx.getInput().resizeWindow(854, 480);

        // Terminal do Kloon: a primeira linha já está certa, a segunda não
        Map<Integer, ItemStack> menu = new HashMap<>();
        String[] names = {"aa", "bb", "cc", "dd", "ee"};
        for (int i = 0; i < 5; i++) menu.put(2 + i, named(Items.PAPER, names[i]));
        menu.put(11, named(Items.PAPER, "aa"));
        menu.put(21, named(Items.PAPER, "zz"));
        menu.put(23, named(Items.PAPER, "bb"));
        chest("Hacking", menu);
        ctx.waitTicks(4);
        check(marks().startsWith("[11:, 21:, 23:"), "Kloon: " + marks());
        ctx.takeScreenshot("kloon");
        esc();
        chest("Rift Guide", Map.of(40, lore(Items.ARROW, "Go Back", "To Rift Guide"), 10, lore(Items.PAPER, "Odonata", "✖ Not completed yet!"), 11, lore(Items.PAPER, "Volt", "✔ Completed!")));
        ctx.waitTicks(4);
        marked("[10:]");
        esc();

        // Fairy Souls: a do Hub em (-106, 85, -22) é encontrada e não volta
        tab("Area: Hub");
        board("⏣ Village");
        platform(-105.5, 83, -30.5, -5);
        ctx.waitTicks(25);
        row("almas", "Hub", "0/81");
        check(pixels("real-almas", 0xF5B3EC) > 60, "a Fairy Soul não apareceu");
        ctx.getInput().resizeWindow(854, 480);
        server("tp @a -105.5 83 -23.5 0 -5");
        ctx.waitTicks(5);
        tell("SOUL! You found a Fairy Soul!");
        row("almas", "Hub", "1/81");
        ok("rift e fairy souls");
    }

    private static ItemStack lore(Item item, String name, String... lines) {
        ItemStack stack = named(item, name);
        stack.set(DataComponents.LORE, new ItemLore(java.util.Arrays.stream(lines).map(l -> (Component) Component.literal(l)).toList()));
        return stack;
    }

    /** Uma criatura comum e o Thunder, com o texto que o jogo manda. */
    private static String[] creatureMessages() {
        try (var in = new java.io.InputStreamReader(PaivaPack.class.getResourceAsStream("/assets/paivapack/dados/criaturas.json"),
                java.nio.charset.StandardCharsets.UTF_8)) {
            String[] found = new String[2];
            for (String[] c : new com.google.gson.Gson().fromJson(in, String[][].class)) {
                if (c[2].equals("COMMON") && !c[1].contains("\"")) found[0] = c[1];
                if (c[0].equals("Thunder")) found[1] = c[1];
            }
            return found;
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    private void activity() {
        tab("Area: Hub", "Pet:", " [Lvl 87] Mole", " 1,234/5,000 XP (24.6%)");
        board("Slay the boss!");
        ctx.waitTicks(30);
        check(rows("slayer").contains("boss vivo"), "slayer: " + rows("slayer"));
        board();
        tell("  NICE! SLAYER BOSS SLAIN!");
        ctx.waitTicks(15);
        row("slayer", "Bosses", "1");
        bar("+10.5 Farming (1,000/5,000)");
        ctx.waitTicks(20);
        bar("+20 Farming (1,020/5,000)");
        ctx.waitTicks(10);
        row("skill", "Ganho", "+31");
        check(rows("pet").contains("[Lvl 87] Mole"), "pet: " + rows("pet"));
        for (String pet : new String[] {"Mole", "Golden Dragon", "Phoenix", "Black Cat"}) check(is(mc -> com.exemplo.paivapack.inventory.PetPanel.knows(pet)), "sem desenho: " + pet);
        shots("pet");
        check(rows("eventos").contains("Dark Auction"), "eventos: " + rows("eventos"));
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{}}", "{\"NADA\":1}"))); // sem depender do preço do dia
        tell("INSANE DROP! (Judgement Core) (+120% ✯ Magic Find)");
        alert("Judgement Core!");
        ctx.runOnClient(mc -> cfg().chatFilter = true);
        say();
        tell("Warping...");
        tell("oi pessoal");
        ctx.runOnClient(mc -> cfg().chatFilter = false);
        expectLast("oi pessoal");
        check(is(mc -> chatList(mc, "allMessages").size() == 1), "o filtro deixou passar o teleporte");
        shots("atividade");
        ok("slayer, skill, pet, eventos e filtro do chat");
    }

    private void look() {
        ItemStack sword = real(Items.DIAMOND_SWORD, "Hyperion", "HYPERION", 1);
        sword.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Damage: +260"), Component.literal("LEGENDARY DUNGEON SWORD"))));
        ItemStack bone = real(Items.BONE, "Boomerang", "BONE_BOOMERANG", 1);
        bone.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("EPIC BOW"))));
        check(is(mc -> RarityBack.color(sword) == 0xFFAA00 && RarityBack.color(bone) == 0xAA00AA
                && RarityBack.color(new ItemStack(Items.DIRT)) == -1), "raridade errada");
        world.getServer().runOnServer(s -> {
            var inventory = s.getPlayerList().getPlayers().getFirst().getInventory();
            inventory.setItem(0, sword);
            inventory.setItem(12, bone);
        });
        server("execute as @a run damage @s 1 minecraft:on_fire");
        ctx.runOnClient(mc -> mc.player.setRemainingFireTicks(200));
        ctx.waitTicks(5);
        ctx.takeScreenshot("fogo-desligado");
        open(InventoryScreen.class);
        shots("raridade");
        esc();
        ok("raridade e fogo");
    }

    /** Os painéis da direita têm a mesma largura e nenhum passa por cima do placar. */
    private void aligned(String... ids) {
        String wrong = ctx.computeOnClient(mc -> {
            int[] board = com.exemplo.paivapack.hud.Hud.board();
            int from = mc.getWindow().getWidth() - board[2];
            int wide = com.exemplo.paivapack.hud.Hud.bounds(ids[0])[2];
            StringBuilder bad = new StringBuilder();
            for (String id : ids) {
                int[] p = com.exemplo.paivapack.hud.Hud.bounds(id);
                if (p[2] != wide) bad.append(id + " tem largura " + p[2] + " e não " + wide + "; ");
                if (p[0] + p[2] > from && p[1] < board[1] && p[1] + p[3] > board[0]) bad.append(id + " cobre o placar; ");
            }
            return bad.toString();
        });
        check(wrong.isEmpty(), wrong);
    }

    private void panels() {
        command("/ps");
        for (String tab : new String[] {"DUNGEON", "COMBAT", "MINING", "FISHING", "PETS", "SCREEN"}) {
            spot("tab:" + tab);
            look("menu-" + tab.toLowerCase());
        }
        spot("move");
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof HudEditor), "o botão não abriu o editor de painéis");
        shots("editor");
        for (String group : new String[] {"DUNGEON", "MINING", "FISHING"}) {
            float[] word = ctx.computeOnClient(mc -> ((HudEditor) mc.gui.screen()).word(group));
            check(word != null, "o editor não tem o grupo " + group);
            ctx.getInput().setCursorPos(word[0], word[1]);
            ctx.waitTick();
            ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            ctx.waitTicks(3);
            shots("editor-" + group.toLowerCase());
            ctx.getInput().resizeWindow(854, 480);
            ctx.waitTicks(2);
            String covered = ctx.computeOnClient(mc -> ((HudEditor) mc.gui.screen()).covered());
            check(covered.isEmpty(), "painéis um por cima do outro em " + group + ": " + covered);
        }
        int[] at = ctx.computeOnClient(mc -> new int[] {mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()});
        double scale = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        int x = at[0] / 2;
        int y = (int) (at[1] * 0.08) + 6; // o painel do peixe dourado nasce no alto, no meio
        ctx.getInput().setCursorPos(x * scale, y * scale);
        ctx.waitTick();
        ctx.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTick();
        ctx.getInput().setCursorPos((x + 60) * scale, (y + 80) * scale);
        ctx.waitTicks(2);
        ctx.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTick();
        check(is(mc -> cfg().panels.get("dourado").x > 0.55 && cfg().panels.get("dourado").y > 0.2), "arrastar não moveu o painel");
        ctx.getInput().scroll(1);
        ctx.waitTick();
        check(is(mc -> cfg().look("dourado").size == 1.1), "a roda do mouse não mudou o tamanho: " + ctx.computeOnClient(mc -> {
            StringBuilder all = new StringBuilder("mouse " + (x + 60) * scale + "," + (y + 80) * scale);
            cfg().panels.forEach((id, p) -> all.append(" | ").append(id).append(" ").append(cfg().look(id).size).append(" ").append(java.util.Arrays.toString(Hud.bounds(id))));
            return all.toString();
        }));
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof MenuScreen), "o editor não voltou ao menu");
        esc();
        command("/paineis");
        check(is(mc -> mc.gui.screen() instanceof HudEditor), "/paineis não abriu");
        esc();
        ok("painéis");
    }

    private static void show(Minecraft mc, List<ClientboundPlayerInfoUpdatePacket.Entry> entries) {
        var packet = new ClientboundPlayerInfoUpdatePacket(EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,
                ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LISTED, ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME,
                ClientboundPlayerInfoUpdatePacket.Action.UPDATE_LIST_ORDER), List.of());
        try {
            var f = ClientboundPlayerInfoUpdatePacket.class.getDeclaredField("entries");
            f.setAccessible(true);
            f.set(packet, entries);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        mc.getConnection().handlePlayerInfoUpdate(packet);
    }

    /** Troca a lista do Tab, como o Hypixel faz: jogadores de mentira cujo nome é a linha. */
    private void tab(String... lines) {
        ctx.runOnClient(mc -> {
            List<UUID> old = new ArrayList<>();
            for (int i = 0; i < 60; i++) old.add(new UUID(7, i));
            mc.getConnection().handlePlayerInfoRemove(new ClientboundPlayerInfoRemovePacket(old));
            List<ClientboundPlayerInfoUpdatePacket.Entry> entries = new ArrayList<>();
            for (int i = 0; i < lines.length; i++) {
                UUID id = new UUID(7, i);
                entries.add(new ClientboundPlayerInfoUpdatePacket.Entry(id, new GameProfile(id, "!A-" + i), true, 0, GameType.SURVIVAL,
                        Component.literal(lines[i]), true, 100 - i, null));
            }
            show(mc, entries);
        });
    }

    /** O Hypixel manda as cores dentro do texto, grudadas nos números. */
    private static String painted(String text) {
        return "§7" + text.replaceAll("(?<![\\d§.,:])(?=\\d)", "§6").replace('❤', '\uE010').replace('❈', '\uE008').replace('✎', '\uE003').replace('⏣', '\uE067');
    }

    private void board(String... lines) {
        for (int i = 0; i < 3; i++) {
            server("scoreboard players reset linha" + i + " sb");
            if (i >= lines.length) continue;
            server("team add linha" + i);
            server("team modify linha" + i + " prefix \"" + painted(lines[i]) + " \"");
            server("team join linha" + i + " linha" + i);
            server("scoreboard players set linha" + i + " sb " + (9 - i));
        }
    }

    private void bar(String text) {
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().sendSystemMessage(Component.literal(painted(text)), true));
        ctx.waitTicks(3);
    }

    private String rows(String panel) { return ctx.computeOnClient(mc -> Hud.rows(panel).toString()); }

    /** Espera o painel, que é refeito algumas vezes por segundo. */
    private void shows(String panel, String text) {
        for (int i = 0; i < 8 && !rows(panel).contains(text); i++) ctx.waitTicks(2);
        check(rows(panel).contains(text), "painel " + panel + " sem " + text + ": " + rows(panel));
    }

    private void row(String panel, String label, String value) {
        // O painel é refeito algumas vezes por segundo, não a cada quadro
        for (int i = 0; i < 6 && !is(mc -> Hud.rows(panel).stream().anyMatch(r -> r.label().equals(label) && r.value().equals(value))); i++) ctx.waitTicks(5);
        check(is(mc -> Hud.rows(panel).stream().anyMatch(r -> r.label().equals(label) && r.value().equals(value))),
                "painel " + panel + " sem " + label + "=" + value + ": " + rows(panel));
    }

    private void alert(String text) {
        check(is(mc -> Alerts.last().equals(text)), "aviso: " + ctx.computeOnClient(mc -> Alerts.last()) + " em vez de " + text);
    }

    private void expectLast(String text) {
        String last = ctx.computeOnClient(mc -> ((GuiMessage) chatList(mc, "allMessages").getFirst()).content().getString());
        check(last.equals(text), "última mensagem: " + last);
    }

    // ---- apoio

    private static Config cfg() { return PaivaPack.config(); }

    private boolean is(Predicate<Minecraft> test) { return ctx.computeOnClient(test::test); }

    private void server(String command) { world.getServer().runCommand(command); }

    private void press(int key) {
        ctx.getInput().pressKey(key);
        ctx.waitTicks(5);
    }

    private void esc() {
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() == null), "Esc não fechou a tela");
    }

    private void open(Class<?> type) {
        ctx.getInput().pressKey(o -> o.keyInventory);
        ctx.waitTicks(4);
        check(is(mc -> type.isInstance(mc.gui.screen())), "não abriu " + type.getSimpleName());
    }

    private void command(String text) {
        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(2);
        ctx.getInput().typeChars(text);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        ctx.waitTicks(4);
    }

    /** Clica em algo do menu pelo nome, rolando a lista até ele aparecer. */
    private void spot(String name) {
        for (int i = 0; i < 40; i++) {
            ctx.waitTicks(2);
            double[] at = ctx.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).spot(name));
            if (at != null) {
                double scale = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
                ctx.getInput().setCursorPos(at[0] * scale, at[1] * scale);
                ctx.waitTick();
                ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
                ctx.waitTicks(2);
                return;
            }
            ctx.getInput().scroll(-1);
            settle(150);
        }
        check(false, "não achei no menu: " + name);
    }

    /** Clica em algo de uma das telas cheias pelo nome. */
    private void tap(String name) {
        ctx.waitTicks(3);
        double[] at = ctx.computeOnClient(mc -> ((InkScreen) mc.gui.screen()).spot(name));
        if (at == null) ctx.takeScreenshot("sem-" + name.replace(":", "-"));
        check(at != null, "não achei na tela: " + name);
        double scale = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        ctx.getInput().setCursorPos(at[0] * scale, at[1] * scale);
        ctx.waitTick();
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
    }

    private static String resource(String name) {
        try (var in = PaivaPackGameTest.class.getResourceAsStream("/" + name)) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static void catalog() {
        try {
            ItemDrawer.set(Catalog.parse(new StringReader(resource("itens.json"))));
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private void viewer() {
        String lost = ctx.computeOnClient(mc -> resource("materiais.txt").lines().filter(m -> {
            String[] parts = m.split(":");
            return ItemDrawer.modern("minecraft:" + Catalog.legacy(parts[0]), parts.length > 1 ? Integer.parseInt(parts[1]) : 0) == null;
        }).toList().toString());
        check(lost.equals("[]"), "materiais sem item: " + lost);
        ctx.runOnClient(mc -> {
            ItemDrawer.set(items("MANDRAA\tMandraa\tPAPER\t0\t\t-1\t\tRARE\t\t1\t0\thypixel_skyblock:item/power_stones/mandraa\n"
                    + "BOTROOT\tBotroot\tPAPER\t0\t\t-1\t\tRARE\t\t1\t0\tminecraft:weeping_vines\nFALTA\tFalta\tPAPER\t0\t\t-1\t\tRARE\t\t1\t0\thypixel_skyblock:item/nada\n"));
            check(("" + ItemDrawer.of("MANDRAA").get(DataComponents.ITEM_MODEL)).equals("hypixel_skyblock:item/power_stones/mandraa"), "o desenho do pacote do servidor não veio");
            check(("" + ItemDrawer.of("BOTROOT").get(DataComponents.ITEM_MODEL)).equals("minecraft:weeping_vines"), "o desenho do próprio jogo não veio");
            check(ItemDrawer.of("FALTA").get(DataComponents.ITEM_MODEL).equals(new ItemStack(Items.PAPER).get(DataComponents.ITEM_MODEL)), "sem o pacote devia ficar o papel");
        });
        ctx.runOnClient(mc -> catalog());
        command("/pv Fulano");
        check(is(mc -> mc.gui.screen() instanceof PlayerScreen p && p.lookup().state() == PlayerSource.State.OFF), "com off, nenhuma busca devia sair");
        look("perfil-desligado");
        ctx.runOnClient(mc -> Market.set(Prices.parse(resource("precos_bazar.json"), resource("precos_leilao.json"))));
        tap("sample");
        check(is(mc -> ((PlayerScreen) mc.gui.screen()).lookup().state() == PlayerSource.State.READY), "o exemplo não abriu");
        for (PlayerPages.Page p : PlayerPages.Page.values()) {
            tap("page:" + p.name());
            look("perfil-" + p.name().toLowerCase(java.util.Locale.ROOT));
        }
        tap("page:INVENTORY");
        tap("bag:ender_chest");
        settle(400);
        tap("page:IMPROVE");
        ctx.getInput().resizeWindow(1920, 1080);
        settle(400);
        ctx.runOnClient(mc -> Market.set(Prices.parse(resource("precos_bazar.json"), resource("precos_leilao.json").replaceFirst("\\{", "{\"HASTE_ARTIFACT\": 800000, "))));
        ctx.runOnClient(mc -> ItemDrawer.set(items(ItemDrawer.catalog().toText() + "HASTE_ARTIFACT\tHaste Artifact\tSUGAR\t0\t\t-1\t\tEPIC\tACCESSORY\t0\t0\t\n")));
        esc();
        ctx.runOnClient(mc -> mc.gui.setScreen(new PlayerScreen("Fulano")));
        ctx.waitTicks(3);
        tap("sample");
        tap("page:IMPROVE");
        settle(400);
        String missing = "Haste Artifact";
        sent.clear();
        double[] line = ctx.computeOnClient(mc -> ((InkScreen) mc.gui.screen()).spot("buy:" + missing));
        check(line != null, "o acessório que falta não tem clique: " + missing);
        double unit = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        ctx.getInput().setCursorPos(line[0] * unit, line[1] * unit);
        ctx.waitTicks(3);
        ctx.takeScreenshot("perfil-talisma");
        tap("buy:" + missing);
        check(sent.equals(List.of("ahs " + missing)), "o clique no talismã mandou: " + sent);
        ctx.runOnClient(mc -> mc.gui.setScreen(new PlayerScreen("Fulano")));
        ctx.waitTicks(3);
        tap("sample");
        tap("page:INVENTORY"); // a tela lembra a última página
        esc();
        check(is(mc -> mc.gui.screen() == null), "esc não fechou o perfil");
        served();
        ok("visualizador de perfil");
    }

    /** O painel do Party Finder, os botões do /pl e as teclas do /loadout. */
    private void party() {
        List<String> paths = new CopyOnWriteArrayList<>();
        com.sun.net.httpserver.HttpServer server;
        try {
            server = fakeServer(paths);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        chest("Party Finder", Map.of(10, lore(named(Items.PLAYER_HEAD, "Ana's Party"), "Dungeon: Master Mode The Catacombs", "Floor: Floor VII", "", "Members: ", " Ana: Mage (42)", " Beto: Tank (30)", " Empty", "", "Click to join!"),
                12, lore(named(Items.PLAYER_HEAD, "Caio's Party"), "Dungeon: The Catacombs", "Floor: Floor V", "", "Members: ", " Caio: Archer (20)", "", "Click to join!")));
        hover(12);
        ctx.waitTicks(4);
        hover(10); // passar por cima não busca ninguém
        for (int i = 0; i < 20 && is(mc -> ranking().stream().filter(l -> l.contains("Cata 44")).count() < 2); i++) ctx.waitTicks(10);
        List<String> members = ctx.computeOnClient(mc -> ranking());
        check(members.size() == 2 && members.getFirst().startsWith("Ana | Mage 42  S+ 6:29  18.3 secrets/run | Cata 44"), "grupo: " + members);
        check(paths.stream().noneMatch(p -> p.endsWith("/Caio")), "buscou um grupo só por passar o mouse: " + paths);
        double gui = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        int[] at = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.ProfitPanel.at(0));
        ctx.getInput().setCursorPos(at[0] * gui, at[1] * gui);
        ctx.waitTicks(6);
        ctx.takeScreenshot("quem-esta-no-grupo");
        check(ctx.computeOnClient(mc -> ranking()).equals(members), "o painel sumiu quando o mouse foi até ele");
        ctx.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(5);
        check(is(mc -> mc.gui.screen() instanceof PlayerScreen p && p.lookup().name.equals("Ana")), "o clique no nome não abriu o perfil");
        esc();

        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        String rule = "-----------------------------------------------------";
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        command("/pl");
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false)); // o servidor de teste não conhece o comando
        for (String line : List.of(rule, "Party Members (3)", "", "Party Leader: [MVP+] " + me + " ●", "", "Party Members: [VIP] Bia ● Caio_9 ●", rule)) tell(line);
        ctx.waitTicks(5);
        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(3);
        ctx.takeScreenshot("lista-do-grupo");
        List<String> chat = ctx.computeOnClient(mc -> heard(mc));
        check(chat.stream().anyMatch(l -> l.equals("Grupo 3  [Levar]  [Liberar convites]")) && chat.stream().anyMatch(l -> l.equals("  Bia  [Passar]  [Expulsar]"))
                && chat.stream().noneMatch(l -> l.startsWith("Party ") || l.startsWith("---")), "/pl: " + chat);
        esc();
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        command("/pl");
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        for (String line : List.of(rule, "You are not currently in a party.", rule)) tell(line);
        ctx.waitTicks(5);
        check(ctx.computeOnClient(mc -> heard(mc)).stream().filter(l -> l.startsWith("---") || l.startsWith("You are not")).count() >= 2, "uma resposta diferente sumiu: " + ctx.computeOnClient(mc -> heard(mc)));

        ItemStack ready = lore(named(Items.DIAMOND_CHESTPLATE, "Loadout 2"), "", "Left-click to equip!");
        chest("(1/2) Loadouts", Map.of(14, named(Items.BARRIER, "Loadout 1"), 15, ready));
        ctx.takeScreenshot("loadouts");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_1);
        ctx.waitTicks(3);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "a tecla clicou em um loadout que não dá para usar");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_2);
        ctx.waitTicks(5);
        check(is(mc -> !mc.player.containerMenu.getCarried().isEmpty()), "a tecla 2 não clicou no segundo loadout");
        ctx.runOnClient(mc -> mc.player.closeContainer());
        ctx.waitTicks(3);
        server.stop(0);
        ok("grupo");
    }

    /** O andar 7 do começo ao fim, pelas falas dos bosses. */
    private void seventh() {
        String me = ctx.computeOnClient(mc -> mc.getUser().getName());
        ctx.runOnClient(mc -> options(1));
        server("clear @a");
        server("time set noon");
        server("tp @a 0.5 -60 0.5 0 10");
        tab("Dungeon: Catacombs", "[300] " + me + " (Mage L)", "[210] Ana (Healer XL)", "[150] Bia (Archer XXX)");
        board("The Catacombs (M7)", "Cleared: 100% (300)");
        ctx.waitTicks(25);
        tell("[NPC] Mort: Here, I found this map when I first entered the dungeon.");
        tell("[BOSS] Maxor: WELL! WELL! WELL! LOOK WHO'S HERE!");
        shows("setimo", "Começa");
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(8, real(Items.END_CRYSTAL, "Energy Crystal", "ENERGY_CRYSTAL", 1)));
        ctx.waitTicks(8);
        shows("setimo", "coloque");
        server("clear @a");
        ctx.waitTicks(8);
        check(ctx.computeOnClient(mc -> heard(mc)).stream().anyMatch(l -> l.startsWith("Cristal colocado em 0.")), "o tempo do cristal: " + ctx.computeOnClient(mc -> heard(mc)));
        tell("[BOSS] Maxor: YOU TRICKED ME!");
        alert("Maxor parou");
        tell("[BOSS] Storm: Pathetic Maxor, just like expected.");
        shows("setimo", "Raio");
        shows("setimo", "Pad");
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        shots("andar7-storm");
        tell("[BOSS] Goldor: Who dares trespass into my domain?");
        chest("Click in order!", Map.of(10, named(Items.PAPER, "1")));
        ctx.runOnClient(mc -> mc.player.closeContainer());
        tell(me + " activated a terminal! (1/7)");
        check(ctx.computeOnClient(mc -> heard(mc)).stream().anyMatch(l -> l.startsWith("Terminal ") && l.endsWith("recorde")), "o tempo do terminal: " + ctx.computeOnClient(mc -> heard(mc)));
        tell("Ana completed a lever! (2/7)");
        tell("Ana completed a device! (3/7)");
        row("terminais", "Terminais", "1/4");
        row("terminais", "Alavancas", "1/2");
        row("terminais", "Aparelho", "pronto");
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        shots("andar7-terminais");
        tell("Bia activated a terminal! (7/7)");
        alert("Seção pronta");
        tell("The gate has been destroyed!");
        row("terminais", "Terminais", "0/5");
        tell("The Core entrance is opening!");
        alert("O núcleo abriu");
        List<String> chat = ctx.computeOnClient(mc -> heard(mc));
        check(chat.stream().anyMatch(l -> l.startsWith("Seções: ")) && chat.stream().anyMatch(l -> l.startsWith("  Ana  0 terminais  1 alavancas  1 aparelhos")), "o placar dos terminais: " + chat);
        tell("[BOSS] Necron: All this, for nothing...");
        shows("setimo", "Relíquias");
        server("tp @a 54.5 -60 36.5 0 -80");
        server("tp @a 54.5 4 36.5 0 0");
        server("setblock 54 3 36 glass");
        world.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setItem(8, real(Items.PLAYER_HEAD, "Corrupted Red Relic", "RED_KING_RELIC", 1)));
        ctx.waitTicks(10);
        seen("reliquia", 0xFF8A8A, 60);
        server("clear @a");
        ctx.waitTicks(8);
        check(is(mc -> cfg().dungeonBests.containsKey("M7:relic:RED")), "o recorde da relíquia");
        tell("Ragnarock was cancelled due to taking damage!");
        alert("Ragnarock cancelado");
        tell("PUZZLE FAIL! " + me + " killed a Blaze in the wrong order! Yikes!");
        ctx.waitTicks(3);
        check(ctx.computeOnClient(mc -> heard(mc)).stream().anyMatch(l -> l.contains("First Draft]")), "o botão do First Draft");
        tell("                             > EXTRA STATS <");
        ctx.waitTicks(3);
        check(ctx.computeOnClient(mc -> heard(mc)).stream().anyMatch(l -> l.contains("[Outra corrida]  [Números da corrida]")), "os botões do fim: " + ctx.computeOnClient(mc -> heard(mc)));
        server("setblock 54 3 36 air");
        ok("andar 7");
    }

    private void leaping() {
        tab("Dungeon: Catacombs", "[300] Ana (Healer XL)", "[210] Bia (Archer XXX)", "[150] Caio (Mage L)");
        board("The Catacombs (F7)", "Cleared: 50% (150)");
        server("tp @a 0.5 -60 0.5 0 10");
        ctx.waitTicks(25);
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        world.getServer().runOnServer(s -> {
            SimpleContainer content = new SimpleContainer(54);
            String[] names = {"[MVP+] Ana", "Bia", "[VIP] Caio", "Duda"};
            for (int i = 0; i < names.length; i++) {
                ItemStack head = named(Items.PLAYER_HEAD, names[i]);
                if (i < 3) head.set(DataComponents.PROFILE, net.minecraft.world.item.component.ResolvableProfile.createResolved(new GameProfile(new UUID(9, i), "Jogador" + i)));
                content.setItem(11 + i, head);
            }
            s.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.sixRows(id, inv, content), Component.literal("Spirit Leap")));
        });
        ctx.waitTicks(15);
        check(is(mc -> mc.gui.screen() instanceof com.exemplo.paivapack.inventory.LeapMenu), "o menu de pulo não abriu");
        List<String> names = ctx.computeOnClient(mc -> ((com.exemplo.paivapack.inventory.LeapMenu) mc.gui.screen()).names());
        check(names.equals(List.of("Bia Archer", "Ana Healer", "Caio Mage", "Duda ")), "os nomes do menu de pulo: " + names);
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(6);
        ctx.takeScreenshot("menu-de-pulo");
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(5);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_4);
        ctx.waitTicks(5);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "pulou para quem morreu");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_2);
        ctx.waitTicks(5);
        check(is(mc -> mc.player.containerMenu.getCarried().getHoverName().getString().contains("Ana")), "a tecla 2 não clicou na Ana");
        ctx.runOnClient(mc -> mc.player.closeContainer());
        ctx.waitTicks(5);
        ok("menu de pulo");
    }

    /** O Kuudra pelas falas da Elle, com o jogador no lugar do Triangle. */
    private void elle() {
        tab("Area: Kuudra");
        board("⏣ Kuudra's Hollow (T5)");
        server("forceload add -67 -122");
        ctx.waitTicks(10);
        server("setblock -67 76 -122 glass");
        server("tp @a -66.5 77 -121.5 55 0");
        ctx.waitTicks(30);
        tell("[NPC] Elle: Head over to the main platform, I will join you when I get a bite!");
        tell("[NPC] Elle: Not again!");
        ctx.waitTicks(3);
        check(ctx.computeOnClient(mc -> heard(mc)).stream().anyMatch(l -> l.equals("Não veio caixa em Triangle. [Avisar o grupo]")), "a caixa que faltou: " + ctx.computeOnClient(mc -> heard(mc)));
        alert("Puxe o Square, depois o Shop");
        tell("[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!");
        server(sign("-97.5 78 -111.5", "✓ SUPPLIES RECEIVED ✓"));
        ctx.waitTicks(20);
        shows("kuudra", "1/6");
        tell("[MVP+] Bia recovered one of Elle's supplies! (1/6)");
        ctx.waitTicks(3);
        check(ctx.computeOnClient(mc -> heard(mc)).stream().anyMatch(l -> l.startsWith("Bia entregou em ")), "o tempo da entrega");
        ctx.waitTicks(60); // o aviso no meio da tela tem a mesma cor
        seen("kuudra-entregas", 0xFFD58A, 60);
        seen("kuudra-perola", 0xC9B8FF, 30);
        tell("[NPC] Elle: OMG! Great work collecting my supplies!");
        server(sign("-66.5 78 -118.5", "Building Progress 94% (2 Players Helping)"));
        ctx.waitTicks(15);
        alert("Vá atordoar o Kuudra");
        row("kuudra", "Montando", "2");
        tell("Your Fresh Tools Perk bonus doubles your building speed for the next 10 seconds!");
        shows("kuudra", "Fresh ");
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        shots("kuudra-montagem");
        server("kill @e[type=armor_stand]");
        server("tp @a 0.5 -60 0.5 0 10");
        server("forceload remove all");
        chest("Perk Menu", Map.of(10, named(Items.STICK, "Bomberman III"), 11, named(Items.STICK, "Ballista Mechanic II")));
        check(ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.SlotMarks.marks().stream().map(m -> m.slot()).toList()).equals(List.of(10)), "os perks fracos");
        ctx.runOnClient(mc -> mc.player.closeContainer());
        ctx.waitTicks(3);
        ok("Kuudra completo");
    }

    /** Pets por tecla, dois espaços ligados e o tempo entre dungeons. */
    private void bound() {
        tab("Area: Hub");
        board("Hub");
        server("tp @a 0.5 -60 0.5 0 10");
        server("clear @a");
        ctx.waitTicks(25);
        chest("(1/2) Pets", Map.of(10, lore(named(Items.PLAYER_HEAD, "[Lvl 100] Bee"), "Click to despawn!"), 11, lore(named(Items.PLAYER_HEAD, "[Lvl 100] Sheep"), "Left-click to summon!")));
        ctx.getInput().pressKey(GLFW.GLFW_KEY_1);
        ctx.waitTicks(4);
        check(is(mc -> mc.player.containerMenu.getCarried().isEmpty()), "a tecla guardou o pet que já está fora");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_2);
        ctx.waitTicks(5);
        check(is(mc -> mc.player.containerMenu.getCarried().getHoverName().getString().contains("Sheep")), "a tecla 2 não chamou o segundo pet");
        ctx.runOnClient(mc -> mc.player.closeContainer());
        ctx.waitTicks(5);
        server("clear @a");
        ctx.waitTicks(3);
        server("item replace entity @a hotbar.2 with diamond");
        server("item replace entity @a inventory.0 with emerald");
        ctx.waitTicks(5);
        open(InventoryScreen.class);
        point(9);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_B);
        ctx.waitTicks(3);
        point(38);
        ctx.getInput().pressKey(GLFW.GLFW_KEY_B);
        ctx.waitTicks(3);
        check(is(mc -> cfg().slotPairs.equals(Map.of(9, 38))), "os espaços ligados: " + ctx.computeOnClient(mc -> cfg().slotPairs.toString()));
        check(is(mc -> slot(mc, 9).is(Items.EMERALD) && slot(mc, 38).is(Items.DIAMOND)), "ligar mexeu nos itens: " + ctx.computeOnClient(mc -> slot(mc, 9) + " " + slot(mc, 38)));
        ctx.waitTicks(10);
        ctx.takeScreenshot("espacos-ligados");
        ctx.getInput().holdKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        ctx.waitTicks(2);
        ctx.getInput().pressMouse(0);
        ctx.waitTicks(5);
        ctx.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        check(is(mc -> slot(mc, 9).is(Items.DIAMOND) && slot(mc, 38).is(Items.EMERALD)), "shift e clique não trocou os dois");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_B);
        ctx.waitTicks(3);
        check(is(mc -> cfg().slotPairs.isEmpty()), "a ligação não foi desfeita");
        esc();
        tell("[MVP+] Ana entered The Catacombs, Floor VII!");
        shows("cronometros", "Warp");
        ok("teclas de pet e espaços ligados");
    }

    /** Põe o mouse em cima de um espaço do menu aberto. */
    private void point(int slot) {
        double[] at = ctx.computeOnClient(mc -> {
            var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen();
            var corner = (com.exemplo.paivapack.mixin.ContainerScreenAccessor) screen;
            var s = screen.getMenu().getSlot(slot);
            double gui = mc.getWindow().getGuiScale();
            return new double[] {(corner.paivapack$left() + s.x + 8) * gui, (corner.paivapack$top() + s.y + 8) * gui};
        });
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.waitTicks(3);
    }

    /** O caminho inteiro por HTTP, com um servidor de mentira que conhece dois jogadores. */
    private com.sun.net.httpserver.HttpServer fakeServer(List<String> paths) throws java.io.IOException {
        String member = ctx.computeOnClient(mc -> {
            try (var in = PlayerSource.class.getResourceAsStream("/assets/paivapack/dados/perfil_exemplo.json")) {
                return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        });
        com.google.gson.JsonObject sample = com.google.gson.JsonParser.parseString(member).getAsJsonObject().getAsJsonObject("member");
        var server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", e -> {
            String path = e.getRequestURI().getPath();
            paths.add(path + (e.getRequestHeaders().getFirst("User-Agent").startsWith("PaivaSkyPack/") ? "" : " sem nome"));
            String name = path.substring(path.lastIndexOf('/') + 1);
            int status = name.equals("Ninguem") ? 404 : name.equals("Vencida") ? 503 : 200;
            byte[] out = (status != 200 ? "{\"message\":\"nada\"}" : path.startsWith("/v1/account/")
                    ? "{\"id\":\"id" + name + "\",\"name\":\"" + name + "\",\"profiles\":[{\"profileId\":\"p1\",\"profileName\":\"Mango\",\"selected\":true,\"members\":[{\"active\":true,\"username\":\"Colega\"}]}]}"
                    : path.startsWith("/v1/rank/") ? "{\"newPackageRank\":\"MVP_PLUS\",\"secrets\":12345,\"guildMember\":{\"guild\":{\"name\":\"Guilda\"}}}"
                    : path.contains("/bag/") ? com.google.gson.JsonParser.parseString(member).getAsJsonObject().getAsJsonObject("bags").get(name).toString()
                    : path.endsWith("/garden") || path.endsWith("/museum") ? sample.get(name).toString() : sample.toString()).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            e.sendResponseHeaders(status, out.length);
            e.getResponseBody().write(out);
            e.close();
        });
        server.start();
        ctx.runOnClient(mc -> PaivaPack.config().profileServer = "http://127.0.0.1:" + server.getAddress().getPort());
        return server;
    }

    private void served() {
        List<String> paths = new CopyOnWriteArrayList<>();
        try {
            var server = fakeServer(paths);
            command("/pv Amigo");
            ready("Amigo");
            tap("page:COMPARE");
            look("perfil-com-quem");
            tap("rival:Colega");
            settle(500);
            look("perfil-comparar-dois");
            esc();
            command("/pv Ninguem");
            settle(500);
            look("perfil-nao-achou");
            esc();
            command("/pv Vencida");
            settle(500);
            look("perfil-chave");
            check(is(mc -> ((PlayerScreen) mc.gui.screen()).lookup().state() == PlayerSource.State.CLOSED), "a chave vencida devia ter aviso próprio");
            esc();
            board("Hub");
            ctx.waitTicks(20);
            ctx.runOnClient(mc -> com.exemplo.paivapack.world.Teammates.people().met(List.of("Novato"), Map.of(), "F7", 301, System.currentTimeMillis() - 86_400_000L));
            // Alguém repete a frase antes de o cartão chegar: só a do Hypixel pode sair
            for (String who : new String[] {"", "Party > Bia: "}) server("tellraw @a \"" + who + "Party Finder > Novato joined the dungeon group! (Mage Level 42)\"");
            ctx.waitTicks(5);
            settle(1500);
            String chat = written();
            check(chat.contains("Bia: Party Finder > Novato joined"), "sumiu a mensagem de quem repetiu a frase: " + chat);
            check(chat.lines().noneMatch(l -> l.startsWith("Party Finder > Novato joined")), "a mensagem do Hypixel ficou junto com o cartão: " + chat);
            String card = lastChat();
            check(card.strip().startsWith("Novato   Mage ") && card.strip().endsWith("[Perfil]   [Expulsar]") && card.contains("Secrets   ") && card.contains("\nFalta   ") && card.startsWith(" \n") && card.endsWith("\n ") && card.contains("1 dungeon com você, nunca morreu, média 301")
                    && card.lines().count() >= 9, "o cartão de quem entrou: " + card);
            ctx.getInput().resizeWindow(1920, 1080);
            ctx.waitTicks(3);
            ctx.takeScreenshot("entrou-no-grupo");
            check(paths.contains("/v1/account/Novato"), "não buscou quem entrou: " + paths);
            check(paths.contains("/v1/rank/idAmigo") && paths.stream().noneMatch(x -> x.contains("sem nome")), "pedidos: " + paths);
            check(paths.stream().noneMatch(x -> x.startsWith("/v1/rank/idNovato") || x.contains("/museum")), "pediu o que ninguém ia ver: " + paths);
            check(paths.stream().distinct().count() == paths.size(), "perguntou duas vezes: " + paths);
            check(paths.contains("/v1/profile/idNovato/p1/bag/inventory") && !paths.contains("/v1/profile/idNovato/p1/bag/armor"), "só as armas são descritas no cartão: " + paths);
            // Sem o Soulflow no Tab, ele vem do perfil do próprio jogador
            tab("Area: Dwarven Mines");
            board("⏣ The Mist", "Purse: 1,234,567");
            for (int i = 0; i < 20 && side().isEmpty(); i++) ctx.waitTicks(20);
            check(side().equals(List.of("Soulflow: ~41,220")), "o Soulflow sem o Tab: " + side() + paths);
            server.stop(0);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private void ready(String name) {
        for (int i = 0; i < 60 && !is(mc -> ((PlayerScreen) mc.gui.screen()).lookup().state() == PlayerSource.State.READY); i++) settle(250);
        check(is(mc -> ((PlayerScreen) mc.gui.screen()).lookup().state() == PlayerSource.State.READY), "o perfil não chegou: " + name + " "
                + ctx.computeOnClient(mc -> ((PlayerScreen) mc.gui.screen()).lookup().state().name()));
        settle(1200);
    }

    /** Parte 2, só à mão: -Pjogadores=um,outro (e -Pservidor=http://127.0.0.1:8099; sem ele, o servidor no ar), com preços e jogadores de verdade. */
    private void realPlayers() {
        ctx.runOnClient(mc -> PaivaPack.config().profileServer = System.getProperty("paivapack.servidor", ""));
        String[] names = System.getProperty("paivapack.jogadores").split(",");
        ctx.runOnClient(mc -> {
            ItemDrawer.set(null); // a lista inteira, não a do teste
            ItemDrawer.catalog();
            Market.prices();
        });
        settle(6000);
        for (String name : names) {
            command("/pv " + name);
            ready(name);
            for (PlayerPages.Page p : PlayerPages.Page.values()) {
                String only = System.getProperty("paivapack.paginas", "");
                if (p == PlayerPages.Page.COMPARE || !only.isEmpty() && !List.of(only.split(",")).contains(p.name())) continue;
                tap("page:" + p.name());
                settle(p == PlayerPages.Page.IMPROVE || p == PlayerPages.Page.GARDEN || p == PlayerPages.Page.INVENTORY ? 2500 : 200);
                look("real-" + name + "-" + p.name().toLowerCase(java.util.Locale.ROOT));
            }
            tap("page:COMPARE");
            if (!name.equals(names[0])) {
                tap("rival:" + names[0]);
                settle(1500);
                look("real-comparar");
            }
            esc();
        }
        ok("jogadores de verdade");
    }

    /** Respostas de verdade do SkyCofl, gravadas; o que não foi gravado é recusado. */
    private static final List<String> translations = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static String translated(String url) throws java.io.IOException {
        String said = java.net.URLDecoder.decode(url.substring(url.indexOf("q=") + 2, url.indexOf("&langpair")), java.nio.charset.StandardCharsets.UTF_8);
        translations.add(url.substring(url.indexOf("langpair=") + 9) + " " + said);
        String made = switch (said) {
            case "Alguém quer fazer f7? preciso de healer" -> "Anyone want to do F7? I need a healer.";
            case "Anyone want to do F7? I need a healer." -> "Alguém quer fazer a F7? Eu preciso de um curandeiro.";
            case "Não entra agora" -> "Come in now";
            case "Come in now" -> "Entre agora";
            case "Anyone need a healer for the next run? we already have a mage, a tank and an archer waiting in the hub" -> "Alguém precisa de um curandeiro para a próxima corrida? Já temos um mago, um tanque e um arqueiro esperando no hub";
            case "Do you want to join us" -> "você quer se juntar a nós";
            case "Acabou o limite" -> throw new com.exemplo.paivapack.core.Web.Refused(429);
            default -> said;
        };
        return "{\"responseData\":{\"translatedText\":\"" + made + "\"},\"quotaFinished\":false,\"responseStatus\":200}";
    }

    private String typing() { return ctx.computeOnClient(mc -> ((com.exemplo.paivapack.chat.ChatTyping) mc.gui.screen()).paivapack$input().getValue()); }

    /** O tradutor: o que você escreve, o que os outros escrevem, e nada sai sem você pedir. */
    private void translator() {
        board("Hub");
        tab("Area: Hub");
        translations.clear();
        ctx.runOnClient(mc -> {
            cfg().translate = true;
            cfg().translateAll = false;
            mc.gui.hud.getChat().clearMessages(false);
        });
        String gringo = "anyone need a healer for the next run? we already have a mage, a tank and an archer waiting in the hub";
        told("&9Party &8> &b[MVP&c+&b] Marina&f: " + gringo, "&9Party &8> &b[MVP&c+&b] Marina&f: vou entrar agora");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.getInput().pressKey(o -> o.keyChat);
        settle(500);
        check(translations.isEmpty(), "traduziu sem ninguém pedir: " + translations);
        check(is(mc -> ChatView.spot("translate:typed") == null), "o botão apareceu com o campo vazio");
        ctx.getInput().typeChars("/pc alguém quer fazer f7? preciso de healer");
        settle(200);
        ctx.takeScreenshot("tradutor-escrevendo");
        chatTap("translate:typed");
        ctx.waitTicks(8);
        check(typing().equals("/pc Anyone want to do F7? I need a healer."), "o campo ficou com " + typing());
        check(is(mc -> "Alguém quer fazer a F7? Eu preciso de um Healer.".equals(ChatView.checked())), "a conferência: " + ctx.computeOnClient(mc -> ChatView.checked()));
        check(is(mc -> !ChatView.doubtful()), "desconfiou de uma tradução certa");
        shots("tradutor-escrito");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(4);
        chatTap("translate:typed");
        check(typing().equals("/pc alguém quer fazer f7? preciso de healer"), "desfazer deixou " + typing());
        ctx.getInput().holdControl();
        ctx.getInput().pressKey(GLFW.GLFW_KEY_T);
        ctx.getInput().releaseControl();
        ctx.waitTicks(5);
        check(typing().startsWith("/pc Anyone"), "Ctrl+T deixou " + typing());
        check(translations.equals(List.of("pt-br%7Cen Alguém quer fazer f7? preciso de healer", "en%7Cpt-br Anyone want to do F7? I need a healer.")), "perguntou de novo o que já sabia: " + translations);
        sent.clear();
        press(GLFW.GLFW_KEY_ENTER);
        check(sent.equals(List.of("pc Anyone want to do F7? I need a healer.")), "mandou " + sent);

        ctx.getInput().pressKey(o -> o.keyChat);
        settle(400);
        // Clicar na mensagem prende os botões nela, mesmo com o mouse saindo de cima
        chatAt(ctx.computeOnClient(mc -> ChatView.line("anyone need")), "anyone need");
        ctx.getInput().pressMouse(0);
        ctx.getInput().setCursorPos(1900, 20);
        settle(200);
        check(is(mc -> ChatView.spot("translate") != null), "os botões não ficaram na mensagem clicada");
        ctx.takeScreenshot("tradutor-clicada");
        chatTap("translate");
        settle(300);
        check(is(mc -> ChatView.translation("anyone need").startsWith("Alguém precisa de um Healer para a próxima run?")), "a tradução da mensagem: " + ctx.computeOnClient(mc -> ChatView.translation("anyone need")));
        shots("tradutor-mensagem");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(4);
        chatAt(ctx.computeOnClient(mc -> ChatView.line("anyone need")), "anyone need");
        chatTap("translate");
        check(is(mc -> ChatView.translation("anyone need") == null), "não tirou a tradução");

        // Sozinho: só o que está em outro idioma, e nunca o chat público
        translations.clear();
        ctx.runOnClient(mc -> cfg().translateAll = true);
        told("&dFrom &b[MVP&c+&b] Marina&7: do you want to join us", "&9Party &8> &b[MVP&c+&b] Marina&f: não tenho mago", "&8[&a88&8] &a[VIP] Tobias&f: do you have the time for this");
        settle(500);
        check(translations.equals(List.of("en%7Cpt-br Do you want to join us")), "traduziu sozinho: " + translations);
        check(is(mc -> "você quer se juntar a nós".equals(ChatView.translation("do you want to join"))), "faltou a tradução sozinha");
        press(GLFW.GLFW_KEY_ESCAPE);
        settle(200);
        shots("tradutor-fechado");
        ctx.getInput().resizeWindow(1920, 1080);

        // Gíria pronta não gasta tradução, e o que perdeu um "não" é apontado
        translations.clear();
        told("&9Party &8> &b[MVP&c+&b] Marina&f: tysm bro", "&9Party &8> &b[MVP&c+&b] Marina&f: omw");
        ctx.getInput().pressKey(o -> o.keyChat);
        settle(400);
        chatAt(ctx.computeOnClient(mc -> ChatView.line("omw")), "omw");
        chatTap("translate");
        ctx.waitTicks(3);
        check(is(mc -> "estou indo".equals(ChatView.translation("omw"))) && translations.isEmpty(), "gíria: " + translations);
        ctx.getInput().typeChars("n entra agr");
        chatTap("translate:typed");
        ctx.waitTicks(8);
        check(typing().equals("Come in now") && is(mc -> ChatView.doubtful()), "não apontou o não perdido: " + typing());
        shots("tradutor-duvida");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        press(GLFW.GLFW_KEY_ESCAPE);

        // Sem traduções sobrando, o texto fica como estava
        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(3);
        ctx.getInput().typeChars("acabou o limite");
        chatTap("translate:typed");
        ctx.waitTicks(5);
        check(typing().equals("acabou o limite"), "o erro mudou o texto: " + typing());
        ctx.runOnClient(mc -> cfg().translate = cfg().translateAll = false);
        ctx.waitTicks(3);
        check(is(mc -> ChatView.spot("translate:typed") == null), "o botão ficou com a opção desligada");
        ctx.runOnClient(mc -> cfg().translate = true);
        press(GLFW.GLFW_KEY_ESCAPE);
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
    }

    private static String cofl(String url) throws java.io.IOException {
        asked.add(url);
        if (url.endsWith("/item/price/HYPERION")) return resource("cofl/price_HYPERION.json");
        if (url.endsWith("/flip/forge")) return resource("cofl/forge.json");
        if (url.endsWith("HYPERION/history/week")) return resource("cofl/week_HYPERION.json");
        if (url.endsWith("HYPERION/history/month")) return resource("cofl/month_HYPERION.json");
        if (url.endsWith("186ffcbe38f1/sold")) return "[{\"highestBid\":540000000,\"timestamp\":\"2026-12-01T00:00:00\"}]";
        if (url.endsWith("HYPERION/active/bin")) {
            return "[" + java.util.stream.IntStream.range(0, 9).mapToObj(i -> "{\"startingBid\":" + (497 + i * 13) + "000000,\"itemName\":\"Heroic Hyperion\",\"tier\":\""
                    + (i % 3 == 0 ? "MYTHIC" : "LEGENDARY") + "\",\"end\":\"2027-01-06T09:07:44\"}").collect(java.util.stream.Collectors.joining(",")) + "]";
        }
        if (url.endsWith("/recipe/HYPERION")) {
            return "{\"A1\":\"ENCHANTED_GOLD:1\",\"A2\":\"ENCHANTED_GOLD:1\",\"A3\":\"ENCHANTED_GOLD:1\",\"B1\":\"ENCHANTED_GOLD:1\",\"B2\":\"NECRON_HANDLE:1\",\"B3\":\"ENCHANTED_DIAMOND:32\",\"C1\":\"ENCHANTED_GOLD:1\",\"C2\":\"ENCHANTED_GOLD:1\",\"C3\":\"ENCHANTED_GOLD:1\"}";
        }
        if (url.endsWith("/recipe/VALKYRIE")) {
            return "{\"A1\":\"GIANT_FRAGMENT_BIGFOOT:1\",\"A2\":\"GIANT_FRAGMENT_BIGFOOT:1\",\"A3\":\"GIANT_FRAGMENT_BIGFOOT:1\",\"B1\":\"GIANT_FRAGMENT_BIGFOOT:1\",\"B2\":\"NECRON_BLADE:1\",\"B3\":\"GIANT_FRAGMENT_BIGFOOT:1\",\"C1\":\"GIANT_FRAGMENT_BIGFOOT:1\",\"C2\":\"GIANT_FRAGMENT_BIGFOOT:1\",\"C3\":\"GIANT_FRAGMENT_BIGFOOT:1\"}";
        }
        if (url.endsWith("/recipe/NECRON_BLADE")) return "{\"A2\":\"WITHER_CATALYST:12\",\"B2\":\"WITHER_CATALYST:12\",\"C2\":\"NECRON_HANDLE:1\",\"count\":1}";
        throw new java.io.IOException("sem internet no teste");
    }

    private void itemPages() {
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"ENCHANTED_GOLD\":{\"quick_status\":{\"sellPrice\":900,\"buyPrice\":1000}},\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1275,\"buyPrice\":1326}},"
                + "\"GIANT_FRAGMENT_LASER\":{\"quick_status\":{\"sellPrice\":1900000,\"buyPrice\":2170000}},\"WITHER_CATALYST\":{\"quick_status\":{\"sellPrice\":1900000,\"buyPrice\":2030000}}}}",
                "{\"HYPERION\":497000000,\"NECRON_HANDLE\":420000000}", "{\"HYPERION\":512000000}")));
        ItemStack sword = real(Items.IRON_SWORD, "Heroic Hyperion", "HYPERION", 1);
        CustomData.update(DataComponents.CUSTOM_DATA, sword, t -> t.putString("uuid", "a652c225-7ac4-489d-a806-186ffcbe38f1"));
        chest("Baú", Map.of(0, sword));
        asked.clear();
        tooltip(0);
        settle(500);
        tooltip(0); // parado em cima há tempo bastante: agora pergunta
        settle(1200);
        String text = tooltip(0);
        check(text.contains("Mediana de venda  1.1B") && text.contains("Vendas por dia") && text.contains("540M"), "faltou o preço do SkyCofl: " + text);
        check(asked.stream().distinct().count() == asked.size(), "perguntou duas vezes: " + asked);
        hover(0);
        settle(300);
        ctx.takeScreenshot("cofl-item");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_H);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof ItemScreen), "H não abriu o item");
        settle(2500);
        look("item");
        tap("span:MONTH");
        settle(900);
        ctx.getInput().setCursorPos(500, 200);
        settle(300);
        ctx.takeScreenshot("item-mes-mouse");
        look("item-mes");
        tap("part:4");
        look("item-parte");
        tap("back");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(2);
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen), "fechar o item não voltou ao baú");
        esc();
        command("/itens");
        look("itens");
        ctx.getInput().typeChars("wise");
        settle(500);
        look("itens-busca");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
        settle(400);
        esc();
        ok("itens e preços do SkyCofl");
    }

    /** O movimento do menu segue o relógio, e o teste anda mais rápido que ele. */
    /** Espera com o jogo rodando. O settle para o jogo junto, porque o cliente espera a prova. */
    private void play(int ms) {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) ctx.waitTick();
    }

    private void settle(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        ctx.waitTicks(14);
    }

    private void look(String name) {
        ctx.getInput().setCursorPos(3, 3);
        settle(700);
        shots(name);
    }

    private void tell(String text) {
        server("tellraw @a \"" + text + "\"");
        ctx.waitTicks(5);
    }

    /** Item com o id do SkyBlock, como os do servidor. */
    private static ItemStack real(Item item, String name, String id, int count) {
        ItemStack stack = named(item, name);
        stack.setCount(count);
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        return stack;
    }

    private static ItemStack named(Item item, String name) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private void chest(String title, Map<Integer, ItemStack> items) {
        openChest(title, items);
        // O menu de pulo toma o lugar do baú assim que os nomes chegam
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen || mc.gui.screen() instanceof com.exemplo.paivapack.inventory.LeapMenu), "o baú não abriu: " + ctx.computeOnClient(mc -> "" + mc.gui.screen()));
    }

    /** Sem conferir a tela: o mod pode fechar o baú assim que o lê. */
    private void openChest(String title, Map<Integer, ItemStack> items) {
        world.getServer().runOnServer(s -> {
            SimpleContainer content = new SimpleContainer(54);
            items.forEach((at, item) -> content.setItem(at, item.copy()));
            s.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> ChestMenu.sixRows(id, inv, content), Component.literal(title)));
        });
        ctx.waitTicks(15);
    }

    private static ItemStack slot(Minecraft mc, int index) { return mc.player.containerMenu.getSlot(index).getItem(); }

    private static EditBox box(Minecraft mc) {
        return (EditBox) mc.gui.screen().children().stream().filter(c -> c instanceof EditBox).findFirst().orElse(null);
    }

    private String text(Minecraft mc) { return box(mc).getValue(); }

    private void clickSearch(int button) {
        int[] at = ctx.computeOnClient(mc -> new int[] {box(mc).getX() + 5, box(mc).getY() + 3});
        clickAt(at[0], at[1], button);
    }

    /** Coordenada contada do canto do baú ou inventário. */
    private void container(int x, int y) {
        int[] at = ctx.computeOnClient(mc -> new int[] {field(mc, "leftPos"), field(mc, "topPos")});
        clickAt(at[0] + x, at[1] + y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        ctx.waitTicks(4);
    }

    private static int field(Minecraft mc, String name) {
        try {
            var f = AbstractContainerScreen.class.getDeclaredField(name);
            f.setAccessible(true);
            return f.getInt(mc.gui.screen());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void clickAt(int x, int y, int button) {
        double scale = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        ctx.getInput().setCursorPos((x + 0.5) * scale, (y + 0.5) * scale);
        ctx.waitTick();
        ctx.getInput().pressMouse(button);
        ctx.waitTicks(2);
    }

    /** O sistema repete a tecla segurada; o teste imita isso chamando o mesmo método do jogo. */
    private static void repeat(Minecraft mc, int key) {
        try {
            var m = KeyboardHandler.class.getDeclaredMethod("keyPress", long.class, int.class, KeyEvent.class);
            m.setAccessible(true);
            m.invoke(mc.keyboardHandler, mc.getWindow().handle(), GLFW.GLFW_REPEAT, new KeyEvent(key, 0, 0));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void brand(String name) {
        ctx.runOnClient(mc -> {
            try {
                var f = ClientCommonPacketListenerImpl.class.getDeclaredField("serverBrand");
                f.setAccessible(true);
                f.set(mc.getConnection(), name);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
    }

    private void expect(Item item, int count, String message) {
        ctx.waitTicks(3);
        int have = ctx.computeOnClient(mc -> mc.player.getInventory().countItem(item));
        check(have == count, message + " (esperado " + count + ", veio " + have + ")");
    }

    private void say(String... messages) {
        ctx.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            for (String m : messages) mc.gui.hud.getChat().addServerSystemMessage(Component.literal(m));
        });
        ctx.waitTick();
    }

    /** Confere as mensagens guardadas e também as linhas desenhadas, da mais antiga à mais nova. */
    private void expectChat(String... expected) {
        ctx.runOnClient(mc -> {
            List<String> stored = new ArrayList<>();
            for (Object m : chatList(mc, "allMessages")) stored.addFirst(((GuiMessage) m).content().getString());
            List<String> drawn = new ArrayList<>();
            for (Object l : chatList(mc, "trimmedMessages")) {
                drawn.addFirst(((GuiMessage.Line) l).parent().content().getString());
            }
            check(stored.equals(List.of(expected)), "chat guardado: " + stored);
            check(drawn.equals(List.of(expected)), "chat desenhado: " + drawn);
        });
    }

    /** As mensagens guardadas, com o contador: um comando repetido muda o texto. */
    private static String stored(Minecraft mc) { return chatList(mc, "allMessages").stream().map(m -> ((GuiMessage) m).content().getString()).toList().toString(); }

    /** As mensagens guardadas, sem cor nem contador de repetição. */
    private static List<String> heard(Minecraft mc) {
        return chatList(mc, "allMessages").stream().map(m -> ((GuiMessage) m).content().getString().replaceFirst(" \\[\\d+x]$", "")).toList();
    }

    private static List<?> chatList(Minecraft mc, String name) {
        try {
            var f = ChatComponent.class.getDeclaredField(name);
            f.setAccessible(true);
            return (List<?>) f.get(mc.gui.hud.getChat());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void shots(String name) {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(3);
        ctx.takeScreenshot(name + "-1080");
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(3);
        ctx.takeScreenshot(name + "-480");
    }

    /**
     * Fotografa o último quadro de verdade e conta os pixels de uma cor. A foto da ferramenta de teste desenha um quadro à parte,
     * e nele os traços do mundo não entram.
     */
    /** Atrás de um bloco: a Completa mostra, a Básica não pode mostrar. */
    private void behind(String name, int color, int least) {
        if (Edition.FULL) { seen(name, color, least); return; }
        int n = pixels(name, color);
        check(n < 60, name + " apareceu através da parede na Básica: " + n);
    }

    private int pixels(String name, int color) {
        ctx.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false)); // o chat tapa meia tela
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(5);
        AtomicInteger count = new AtomicInteger(-1);
        ctx.runOnClient(mc -> Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image -> {
            int n = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int p = image.getPixel(x, y);
                    if (Math.abs((p >> 16 & 255) - (color >> 16 & 255)) + Math.abs((p >> 8 & 255) - (color >> 8 & 255))
                            + Math.abs((p & 255) - (color & 255)) < 60) n++;
                }
            }
            try {
                image.writeToFile(Files.createDirectories(mc.gameDirectory.toPath().resolve("screenshots")).resolve("real-" + name + ".png"));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            image.close();
            count.set(n);
        }));
        ctx.waitFor(mc -> count.get() >= 0, 100);
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(3);
        return count.get();
    }

    private static void ok(String what) {
        check(com.exemplo.paivapack.world.WorldDrawing.broken() == 0, "uma marca no mundo deu erro ao desenhar; veja o registro");
        System.out.println("[TESTE] OK: " + what);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError("[TESTE] FALHOU: " + message);
    }
}
