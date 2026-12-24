package com.exemplo.paivapack.test;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Alias;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.DungeonData;
import com.exemplo.paivapack.core.InventoryButton;
import com.exemplo.paivapack.core.PlayerPages;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.RoomPrint;
import com.exemplo.paivapack.core.Shortcut;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.HudEditor;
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
        ctx.runOnClient(mc -> PaivaPack.config().profileServer = "off"); // nenhum teste chama o servidor de verdade sem querer
        if (System.getProperty("paivapack.parte", "").equals("R")) {
            realRooms();
            return;
        }
        try (TestSingleplayerContext w = context.worldBuilder().adjustSettings(s -> s.setAllowCommands(true)).create()) {
            start(w);
            // Os comandos do próprio mod passam por aqui, mas não chegam ao servidor
            ClientSendMessageEvents.COMMAND.register(c -> {
                if (!c.equals("coords") && !c.startsWith("paivamarcar") && !c.equals("paivaboss")) sent.add(c);
            });
            String part = System.getProperty("paivapack.parte", "ABC");
            if (part.contains("A")) {
                chat();
                menu();
                keys();
            }
            if (part.contains("C")) {
                brand("Hypixel BungeeCord (teste)");
                aliases();
                coords();
                boss();
                performance();
            }
            if (part.contains("B")) {
                brand("Hypixel BungeeCord (teste)");
                inventory();
                gear();
                search();
                storage();
                value();
                cooldowns();
            }
            if (part.contains("D")) {
                brand("Hypixel BungeeCord (teste)");
                dungeon();
                mobs();
                mining();
            }
            if (part.contains("F")) {
                brand("Hypixel BungeeCord (teste)");
                puzzles();
            }
            if (part.contains("G")) {
                brand("Hypixel BungeeCord (teste)");
                run();
                floorSeven();
                menus();
            }
            if (part.contains("H")) {
                brand("Hypixel BungeeCord (teste)");
                items();
            }
            if (part.contains("I")) {
                brand("Hypixel BungeeCord (teste)");
                wardrobe();
            }
            if (part.contains("J")) {
                brand("Hypixel BungeeCord (teste)");
                messages();
            }
            if (part.contains("K")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                tab("Area: Hub");
                ctx.waitTicks(20);
                vitals();
            }
            if (part.contains("L")) {
                brand("Hypixel BungeeCord (teste)");
                slayer();
            }
            if (part.contains("S")) {
                brand("Hypixel BungeeCord (teste)");
                viewer();
            }
            if (part.contains("2")) {
                brand("Hypixel BungeeCord (teste)");
                realPlayers();
            }
            if (part.contains("T")) {
                brand("Hypixel BungeeCord (teste)");
                itemPages();
            }
            if (part.contains("U")) {
                brand("Hypixel BungeeCord (teste)");
                sea();
            }
            if (part.contains("V")) {
                brand("Hypixel BungeeCord (teste)");
                small();
            }
            if (part.contains("4")) {
                brand("Hypixel BungeeCord (teste)");
                cuts();
            }
            if (part.contains("5")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::protect, this::gyro, this::lives, this::blood, this::map);
            }
            if (part.contains("6")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                party();
            }
            if (part.contains("7")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::seventh, this::leaping, this::elle, this::bound);
            }
            if (part.contains("3")) {
                brand("Hypixel BungeeCord (teste)");
                itemList();
                mineProfit();
                profits();
            }
            if (part.contains("Z")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::season, this::carnival, this::greenhouse, this::deeper);
            }
            if (part.contains("1")) {
                brand("Hypixel BungeeCord (teste)");
                each(this::cleanScreen, this::pickups, this::marketMenus, this::signSum, this::dungeonMore, this::fights, this::crimsonMore, this::stored);
            }
            if (part.contains("Y")) {
                brand("Hypixel BungeeCord (teste)");
                forest();
            }
            if (part.contains("X")) {
                brand("Hypixel BungeeCord (teste)");
                rift();
            }
            if (part.contains("W")) {
                brand("Hypixel BungeeCord (teste)");
                weight();
            }
            if (part.contains("Q")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                server("time set noon");
                server("tp @a 0.5 -60 0.5 0 10");
                around();
                looks();
            }
            if (part.contains("O")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                server("time set noon");
                server("tp @a 0.5 -60 0.5 0 10");
                digging();
            }
            if (part.contains("P")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                server("time set noon");
                server("tp @a 0.5 -60 0.5 0 10");
                garden();
                notes();
            }
            if (part.contains("N")) {
                brand("Hypixel BungeeCord (teste)");
                board("Hub");
                server("time set noon");
                server("tp @a 0.5 -60 0.5 0 0");
                nether();
            }
            if (part.contains("M")) {
                brand("Hypixel BungeeCord (teste)");
                diana();
                etherwarp();
            }
            if (part.contains("E")) {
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
        spot("reset");
        spot("reset");
        check(is(mc -> cfg().inventory.get(3).icon.equals("armor")), "não voltou ao padrão");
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
        tell("[MVP+] Ana: vem aqui 60 -50 90 rapido");
        check(is(mc -> Waypoints.count() == 0), "marcou sem clique");
        ctx.getInput().pressKey(o -> o.keyChat);
        ctx.waitTicks(3);
        ctx.takeScreenshot("coordenada-no-chat");
        int[] at = ctx.computeOnClient(mc -> new int[] {
                6 + mc.font.width("[MVP+] Ana: vem aqui 60"), mc.getWindow().getGuiScaledHeight() - 45});
        clickAt(at[0], at[1], GLFW.GLFW_MOUSE_BUTTON_LEFT);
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
        ok("coordenadas");
    }

    private void boss() {
        server("team add t");
        server("team modify t prefix \"Slay the \"");
        server("team modify t suffix \"boss!\"");
        server("team join t linha");
        ctx.waitTicks(15);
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
        expect(Items.EMERALD, 1, "botões desligados mandaram comando");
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
        bar("100/100❤   1/3 Secrets   50/100✎");
        ctx.waitTicks(10);
        check(pixels("rota", 0xC9B8FF) > 200, "o caminho da rota não apareceu na tela");
        ctx.runOnClient(mc -> cfg().dungeonPanel = false); // o painel usa o mesmo verde
        int seen = pixels("rota-secret", 0x9BE8BF);
        check(seen > 100, "o secret não apareceu na tela: " + seen);
        server("fill 6 70 9 14 76 9 stone");
        ctx.waitTicks(5);
        int behind = pixels("rota-atras-da-parede", 0x9BE8BF);
        check(behind > 100, "o secret sumiu atrás da parede: " + behind);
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
        ok("rota da dungeon");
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

        puzzle("Trivia-Room");
        tell("                 What is the status of Livid?");
        tell("     ⓐ Professor");
        tell("     ⓑ Master Necromancer");
        tell("     ⓒ Stalker");
        green("enigma-perguntas", 60);
        tell("PUZZLE SOLVED! Ana wasn't fooled by Oruo! Good job!");
        ctx.waitTicks(5);
        check(is(mc -> !Puzzles.solving()), "o enigma resolvido continua na tela");

        puzzle("Boxes-Room");
        // Uma fileira inteira de caixas na linha 3
        for (int c = 0; c < 7; c++) server("setblock " + (16 - 3 * c) + " 65 7 birch_planks");
        server("fill -8 69 -8 22 69 22 air");
        server("fill -8 64 -8 22 64 22 smooth_stone");
        server("tp @a 7.5 74 -4.5 0 45");
        green("enigma-caixas", 60);

        puzzle("Ice-Silverfish-Room", "fill -8 66 -8 22 66 22 packed_ice", "setblock 7 66 7 air", "summon silverfish 7.5 67 2.5 {NoAI:1b}");
        server("fill -8 69 -8 22 69 22 air");
        server("tp @a 7.5 76 -4.5 0 45");
        green("enigma-silverfish", 60);

        puzzle("Blaze-Room-1-High");
        int[] life = {900, 300, 600};
        for (int i = 0; i < 3; i++) {
            server("summon blaze " + (3 + 4 * i) + ".5 71 8.5 {NoAI:1b,Silent:1b}");
            server("summon armor_stand " + (3 + 4 * i) + ".5 71.2 8.5 {CustomName:'[Lv15] Blaze " + life[i] + "/" + life[i] + "❤',CustomNameVisible:1b,NoGravity:1b,Invisible:1b,Marker:1b}");
        }
        server("tp @a 7.5 71 -2.5 0 0");
        green("enigma-blaze", 60);

        puzzle("Creeper-Room", "setblock 7 74 9 sea_lantern", "setblock 2 71 9 sea_lantern", "setblock 12 80 9 sea_lantern",
                "summon creeper 7.5 75 9.5 {NoAI:1b}", "tp @a 7.5 74 -5.5 0 0");
        seen("enigma-creeper", 0x5FD0E6, 60);

        puzzle("Teleport-Pad-Room");
        server("tp @a 7.5 70 4.5 0 40");
        ctx.waitTicks(5);
        server("tp @a 2.5 70 14.5 180 40");
        seen("enigma-teleporte", 0xFF8A8A, 60);

        // O quadro da água, variante 1, com três portas fechadas
        puzzle("Water Puzzle", "setblock 6 77 19 gold_block", "setblock 8 77 19 terracotta", "setblock 7 57 11 purple_wool",
                "setblock 7 57 10 orange_wool", "setblock 7 57 9 blue_wool", "tp @a 7.5 62 -3.5 0 0");
        server("fill -8 69 -8 22 69 22 air");
        green("enigma-agua", 20);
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

    private void items() {
        board("Hub");
        tab("Area: Hub");
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> {
            Market.set(Prices.parse("""
                    {"products":{"RECOMBOBULATOR_3000":{"quick_status":{"sellPrice":6000000,"buyPrice":7000000}},
                    "ENCHANTMENT_SHARPNESS_7":{"quick_status":{"sellPrice":50000000,"buyPrice":60000000}},"ENCHANTMENT_SMITE_7":{"quick_status":{"sellPrice":1,"buyPrice":2}},
                    "ENCHANTED_DIAMOND":{"quick_status":{"sellPrice":1200,"buyPrice":1300}}}}""", "{\"HYPERION\":900000000}"));
            ItemDrawer.set(Catalog.fromText("ENCHANTED_DIAMOND\tEnchanted Diamond\tDIAMOND\t0\t\t-1\t1\tUNCOMMON\t\t1280\t0"));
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
        ctx.runOnClient(mc -> ItemDrawer.set(Catalog.fromText("ENCHANTED_DIAMOND\tEnchanted Diamond\tDIAMOND\t0\t\t-1\t1\tUNCOMMON\t\t1280\t0\t")));
        chest("Large Chest", Map.of(10, sword, 11, real(Items.DIAMOND, "Enchanted Diamond", "ENCHANTED_DIAMOND", 64), 12, named(Items.PLAYER_HEAD, "Cobblestone Minion XI"),
                13, named(Items.PLAYER_HEAD, "[Lvl 87] Mole"), 14, lore(real(Items.ENCHANTED_BOOK, "Enchanted Book", "ENCHANTED_BOOK", 1), "Growth VI")));
        hovered("descricao-espada", 10);
        String text = tooltip(10);
        for (String part : new String[] {"Qualidade  50/50 M7", "Obtido em  12/03/2024", "Menor leilão  900M", "Com tudo que foi posto  967M"}) {
            check(text.contains(part), "a descrição não diz \"" + part + "\": " + text);
        }
        check(is(mc -> net.minecraft.client.gui.screens.Screen.getTooltipFromItem(mc, slot(mc, 10)).stream().anyMatch(l -> l.toFlatList().stream()
                .anyMatch(c -> c.getString().startsWith("Sharpness VII") && !c.getString().contains("Smite") && c.getStyle().getColor() != null
                        && c.getStyle().getColor().getValue() == 0xFFD58A))), "o encantamento no máximo não ficou dourado");
        text = tooltip(11);
        check(text.contains("Vender no Bazar  76.8k") && text.contains("Cada um  1.2k / 1.3k") && text.contains("NPC paga mais  81.9k"), "preço do diamante: " + text);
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
            for (int p = 0; p < 4; p++) if (i < 4) sets.put(i + 9 * p, real(armors[i][p], "Peça", "PECA_" + i + p, 1));
            sets.put(36 + i, named(i == 1 ? Items.DYE.lime() : i < 7 ? Items.DYE.gray() : Items.DYE.red(), "Slot " + (i + 1)));
        }
        world.getServer().runOnServer(s -> {
            SimpleContainer content = new SimpleContainer(54);
            sets.forEach(content::setItem);
            s.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.sixRows(id, inv, content), Component.literal("(1/2) Armor Sets")));
        });
        ctx.waitTicks(20);
        check(is(mc -> mc.gui.screen() instanceof Wardrobe w && w.state().equals(List.of("free", "worn", "free", "free", "free", "free", "free", "locked", "locked"))), "guarda-roupa: "
                + ctx.computeOnClient(mc -> mc.gui.screen() instanceof Wardrobe w ? w.state().toString() : "" + mc.gui.screen()));
        ctx.waitTicks(10);
        shots("guarda-roupa");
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
        server("kill @e[tag=alvo]");
        tell("A special Zealot has spawned nearby!");
        alert("Zealot especial");
        tell("NICE! SLAYER BOSS SLAIN!");
        board("Hub");
        ok("slayer e End");
    }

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
                f.setBoolean(cfg(), !light.contains(f.getName()) && (mode == 2 || mode == 1 && f.getBoolean(factory)));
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
        tell("      RAFFLE STARTED!");
        alert("Raffle começou");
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
        tell("Oh! You dug out a Minos Inquisitor!");
        alert("Minos Inquisitor!");
        ctx.waitTicks(10);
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
        ctx.runOnClient(mc -> cfg().timestamps = true);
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
        command("/ps");
        open(MenuScreen.class);
        spot("tab:CHAT");
        settle(900);
        shots("menu-chat");
        esc();
        ok("chat");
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
        marked("[10:20k, 11:150k]");
        esc();
        chest("Bedrock Chest", Map.of(11, named(Items.PLAYER_HEAD, "Wither Essence x100"), 31, lore(named(Items.CHEST, "Open Reward Chest"), "Cost", "50,000 Coins")));
        check(is(mc -> ChestValue.shown().equals("Lucro 150k")), "lucro: " + ctx.computeOnClient(mc -> ChestValue.shown()));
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
    private void realRooms() {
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
            rooms.forEach((name, at) -> {
                server("tp @a " + at[0] + ".5 75 " + at[1] + ".5 0 30");
                for (int i = 0; i < 20 && !is(mc -> name.equals(DungeonRoute.room())); i++) ctx.waitTicks(10);
                check(is(mc -> name.equals(DungeonRoute.room())), name + " foi lida como " + ctx.computeOnClient(mc -> DungeonRoute.room()));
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
            for (String c : new String[] {"setblock -69 69 -61 chest", "tp @a -82.5 69 -55.5 -112 12"}) server(c);
            ctx.waitTicks(30);
            check(pixels("sala-gravel", 0xC9B8FF) > 200, "a rota não apareceu em Gravel-6");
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
        int one = pixels("estrela-uma-atras-da-parede", 0xFFC08A);
        check(one > 200, "o contorno não apareceu na tela: " + one);
        server("fill 12 70 6 18 76 6 air");
        ctx.waitTicks(15);
        check(is(mc -> StarredMobs.count() == 2), "sem a parede: " + ctx.computeOnClient(mc -> StarredMobs.count()));
        int both = pixels("estrelas-duas", 0xFFC08A);
        check(both > one * 1.3, "o segundo contorno não apareceu: " + one + " e " + both);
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
        board("⏣ Jungle Temple");
        ctx.waitTicks(25);
        check(is(mc -> Hud.rows("hollows").getFirst().label().endsWith("Jungle Temple")), "lugares: " + rows("hollows"));
        shots("hollows");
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
        Minecraft mc = Minecraft.getInstance();
        ItemStack item = new ItemStack(Items.PAPER);
        if (model != null) item.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.parse(model));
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
        check(glued < 2 && free > 3.5, "F5 na parede: " + glued + " e " + free);
        check(drawn() >= 160, "com a câmera na parede, sumiu gente: " + drawn());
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
        check(is(mc -> modelOf("hypixel_skyblock:item/power_stones/mandraa").equals(modelOf(null))), "a textura do Hypixel continua");
        ctx.runOnClient(mc -> cfg().noHypixelTextures = false);
        check(is(mc -> !modelOf("hypixel_skyblock:item/power_stones/mandraa").equals(modelOf(null))), "a textura do Hypixel devia aparecer");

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
        tell("Party > Ana: !dt");
        alert("Ana quer uma pausa");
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
        String head = "equipment:{head:{id:\"minecraft:player_head\",count:1}}";
        server("summon zombie 0.5 -60 12.5 {NoAI:1b,Silent:1b," + head + "}");
        server("summon armor_stand 1.5 -60 12.5 {NoGravity:1b,Invisible:1b,Tags:[\"sangue\"]," + head + "}");
        ctx.waitTicks(10);
        check(rows("sangue").contains("Matar em"), "a espera da sala do sangue: " + rows("sangue"));
        for (int i = 1; i < 12; i++) {
            server("tp @e[tag=sangue] " + (1.5 + i * 0.2) + " -60 " + (12.5 - i * 0.1));
            ctx.waitTicks(1);
        }
        check(ctx.computeOnClient(mc -> spawns()) == 1, "o lugar em que o mob nasce não foi achado");
        server("tp @a 6.5 -60 0.5 -30 10");
        ctx.waitTicks(4);
        shots("sangue");
        seen("sangue-lugar", 0xFFC08A, 60);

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

    /** Quantos lugares da sala do sangue já têm direção certa. */
    private static int spawns() {
        try {
            var all = Class.forName("com.exemplo.paivapack.world.BloodCamp").getDeclaredField("falls");
            all.setAccessible(true);
            int n = 0;
            for (Object f : ((Map<?, ?>) all.get(null)).values()) {
                var to = f.getClass().getDeclaredField("to");
                to.setAccessible(true);
                if (to.get(f) != null) n++;
            }
            return n;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void map() {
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
        ctx.runOnClient(mc -> {
            var self = net.minecraft.world.level.saveddata.maps.MapDecorationTypes.FRAME;
            var other = net.minecraft.world.level.saveddata.maps.MapDecorationTypes.BLUE_MARKER;
            mc.getConnection().handleMapItemData(new net.minecraft.network.protocol.game.ClientboundMapItemDataPacket(new net.minecraft.world.level.saveddata.maps.MapId(777), (byte) 0, true,
                    List.of(new net.minecraft.world.level.saveddata.maps.MapDecoration(self, (byte) -62, (byte) -72, (byte) 0, java.util.Optional.empty()),
                            new net.minecraft.world.level.saveddata.maps.MapDecoration(other, (byte) 18, (byte) -40, (byte) 6, java.util.Optional.empty()),
                            new net.minecraft.world.level.saveddata.maps.MapDecoration(other, (byte) -100, (byte) 40, (byte) 12, java.util.Optional.empty())),
                    new net.minecraft.world.level.saveddata.maps.MapItemSavedData.MapPatch(0, 0, 128, 128, map)));
        });
        for (int i = 0; i < 20 && !is(mc -> "Sala-Teste".equals(DungeonRoute.room())); i++) ctx.waitTicks(5);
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

    /** Uma lista de mentira, com nomes de verdade e materiais do jogo antigo. */
    private void fakeItems() {
        StringBuilder all = new StringBuilder();
        String[] tiers = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"};
        String[] things = {"DIAMOND", "EMERALD", "COAL", "IRON_SWORD", "BOW", "GOLD_INGOT", "BLAZE_ROD", "ENDER_PEARL", "BOOK", "BONE", "SLIME_BALL", "DIAMOND_PICKAXE", "GOLDEN_APPLE", "FEATHER"};
        for (int i = 0; i < 900; i++) all.append("TESTE_" + i + "\tCoisa " + (1000 + i) + "\t" + things[i % things.length] + "\t0\t\t-1\t\t" + tiers[i % 6] + "\t\t0\t0\t\n");
        String[][] real = {{"MITHRIL_ORE", "Mithril", "PRISMARINE_CRYSTALS", "COMMON", "8"}, {"TITANIUM_ORE", "Titanium", "IRON_INGOT", "RARE", "12"},
                {"FINE_RUBY_GEM", "❤ Fine Ruby Gemstone", "REDSTONE", "RARE", "19200"}, {"ENCHANTED_MITHRIL", "Enchanted Mithril", "PRISMARINE_CRYSTALS", "UNCOMMON", "1280"},
                {"UMBER_KEY", "Umber Key", "TRIPWIRE_HOOK", "RARE", "0"}, {"HYPERION", "Hyperion", "IRON_SWORD", "LEGENDARY", "0"}};
        for (String[] r : real) all.append(r[0] + "\t" + r[1] + "\t" + r[2] + "\t0\t\t-1\t\t" + r[3] + "\t\t" + r[4] + "\t0\t\n");
        ctx.runOnClient(mc -> {
            ItemDrawer.set(Catalog.fromText(all.toString()));
            Market.set(Prices.parse("""
                    {"products":{"MITHRIL_ORE":{"quick_status":{"sellPrice":10,"buyPrice":14}},"TITANIUM_ORE":{"quick_status":{"sellPrice":2000,"buyPrice":2600}},
                    "FINE_RUBY_GEM":{"quick_status":{"sellPrice":41000,"buyPrice":52000}},"UMBER_KEY":{"quick_status":{"sellPrice":90000,"buyPrice":120000}}}}""", "{\"HYPERION\":900000000}"));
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

    private void mineProfit() {
        server("clear @a");
        tab("Area: Dwarven Mines", "Powders:", " Mithril: 1,000", " Gemstone: 45,000");
        board("⏣ The Mist", "Purse: 1,234,567");
        tab("Area: Dwarven Mines", "Soulflow: 45,120", "Powders:", " Mithril: 1,000", " Gemstone: 45,000");
        ctx.waitTicks(30);
        List<String> side = ctx.computeOnClient(mc -> {
            var scores = mc.level.getScoreboard();
            var shown = com.exemplo.paivapack.world.SkyBlock.sidebar(scores.listPlayerScores(scores.getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR)));
            return shown.stream().filter(l -> l.display() != null).map(l -> l.display().getString()).toList();
        });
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
        tab("Area: Crystal Hollows", "Powders:", " Mithril: 3,500", " Gemstone: 45,000");
        ctx.waitTicks(30);
        tell("  CHEST LOCKPICKED");
        sacks("+40 ❤ Fine Ruby Gemstone (Gemstone Sack)", "-5 Coal (Mining Sack)");
        ctx.waitTicks(25);
        row("lucromina", "Total", "1.8M");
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
        expectLast("Seu bolo de ano novo está esperando. [Pegar]");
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
        tell("WOW! You found a Glacite Mineshaft portal!");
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
        chest("Heart of the Mountain", Map.of(13, lore(Items.EMERALD, "Mining Speed", "Level 3/50", "", "Grants +60 Mining Speed")));
        check(tooltip(13).contains("Pó já gasto  35"), "montanha: " + tooltip(13));
        hovered("montanha", 13);
        esc();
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
        chest("Your Bazaar Orders", Map.of(10, tagged(lore(real(Items.DIAMOND, "SELL Enchanted Diamond", "ENCHANTED_DIAMOND", 1), "Filled: 500/1,000 (50%)", "Price per unit: 1,500 coins"), t -> { }),
                11, lore(real(Items.DIAMOND, "SELL Enchanted Diamond", "ENCHANTED_DIAMOND", 1), "Filled: 1k/1k (100%)!", "Price per unit: 1,200 coins", "Click to claim!"),
                12, lore(real(Items.DIAMOND, "BUY Enchanted Diamond", "ENCHANTED_DIAMOND", 1), "Price per unit: 1,000 coins", "Expired!")));
        marked("[10:50%, 11:, 12:]");
        hovered("ordens", 10);
        esc();
        chest("Manage Auctions", Map.of(10, lore(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), "Status: Sold!"), 11, lore(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), "Status: Expired!"),
                12, lore(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), "Buy it now: 990,000,000 coins"), 13, lore(real(Items.IRON_SWORD, "Hyperion", "HYPERION", 1), "Buy it now: 890,000,000 coins")));
        marked("[10:, 11:, 12:]");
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
            ItemDrawer.set(Catalog.fromText("WOLF_TALISMAN\tWolf Talisman\tPAPER\t0\t\t-1\t0\tCOMMON\tACCESSORY\t0\t0\nWOLF_RING\tWolf Ring\tPAPER\t0\t\t-1\t0\tUNCOMMON\tACCESSORY\t0\t0\nSEA_CREATURE_TALISMAN\tSea Creature Talisman\tPAPER\t0\t\t-1\t0\tCOMMON\tACCESSORY\t0\t0\nSPEED_TALISMAN\tSpeed Talisman\tPAPER\t0\t\t-1\t0\tCOMMON\tACCESSORY\t0\t0\nSPEED_RING\tSpeed Ring\tPAPER\t0\t\t-1\t0\tUNCOMMON\tACCESSORY\t0\t0\nSCARF_GRIMOIRE\tScarf's Grimoire\tPAPER\t0\t\t-1\t0\tLEGENDARY\tACCESSORY\t0\t0\nTREASURE_TALISMAN\tTreasure Talisman\tPAPER\t0\t\t-1\t0\tRARE\tACCESSORY\t0\t0".replace("\n", "\t\n") + "\t"));
            Market.set(Prices.parse("{\"products\":{}}", "{\"WOLF_TALISMAN\":5000,\"WOLF_RING\":60000,\"SEA_CREATURE_TALISMAN\":90000,\"SPEED_TALISMAN\":2000,\"SPEED_RING\":21000,\"SCARF_GRIMOIRE\":8400000,\"TREASURE_TALISMAN\":1900000}"));
        });
        chest("Accessory Bag (1/2)", Map.of(10, real(Items.PAPER, "Speed Talisman", "SPEED_TALISMAN", 1)));
        ctx.waitTicks(10);
        String wanted = ctx.computeOnClient(mc -> com.exemplo.paivapack.inventory.AccessoryList.names());
        check(wanted.equals("[Wolf Talisman, Speed Ring, Sea Creature Talisman, Treasure Talisman, Scarf's Grimoire]"), "acessórios: " + wanted);
        shots("acessorios");
        esc();
        ok("menus do bazar, leilão, guia, harpa, sack e bigorna");
    }

    private static ItemStack book(int level) {
        return tagged(real(Items.ENCHANTED_BOOK, "Enchanted Book", "ENCHANTED_BOOK", 1), t -> {
            CompoundTag all = new CompoundTag();
            all.putInt("sharpness", level);
            t.put("enchantments", all);
        });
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
        check(rows("eventos").contains("Dark Auction"), "eventos: " + rows("eventos"));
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
        check(is(mc -> cfg().panels.get("dourado").scale == 1.1), "a roda do mouse não mudou o tamanho");
        ctx.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        ctx.waitTicks(3);
        check(is(mc -> mc.gui.screen() instanceof MenuScreen), "o editor não voltou ao menu");
        esc();
        command("/paineis");
        check(is(mc -> mc.gui.screen() instanceof HudEditor), "/paineis não abriu");
        esc();
        ok("painéis");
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
            ItemDrawer.set(Catalog.fromText("MANDRAA\tMandraa\tPAPER\t0\t\t-1\t\tRARE\t\t1\t0\thypixel_skyblock:item/power_stones/mandraa\n"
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
        ctx.runOnClient(mc -> ItemDrawer.set(Catalog.fromText(ItemDrawer.catalog().toText() + "HASTE_ARTIFACT\tHaste Artifact\tSUGAR\t0\t\t-1\t\tEPIC\tACCESSORY\t0\t0\t\n")));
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
            tell("Party Finder > Novato joined the dungeon group! (Mage Level 42)");
            settle(1500);
            ctx.getInput().resizeWindow(1920, 1080);
            ctx.waitTicks(3);
            ctx.takeScreenshot("entrou-no-grupo");
            check(paths.contains("/v1/account/Novato"), "não buscou quem entrou: " + paths);
            check(paths.contains("/v1/rank/idAmigo") && paths.stream().noneMatch(x -> x.contains("sem nome")), "pedidos: " + paths);
            check(paths.stream().noneMatch(x -> x.startsWith("/v1/rank/idNovato") || x.contains("/museum")), "pediu o que ninguém ia ver: " + paths);
            check(paths.stream().distinct().count() == paths.size(), "perguntou duas vezes: " + paths);
            check(paths.contains("/v1/profile/idNovato/p1/bag/armor"), "não buscou a armadura de quem entrou: " + paths);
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
        throw new java.io.IOException("sem internet no teste");
    }

    private void itemPages() {
        ctx.runOnClient(mc -> Market.set(Prices.parse("{\"products\":{\"ENCHANTED_GOLD\":{\"quick_status\":{\"sellPrice\":900,\"buyPrice\":1000}},\"ENCHANTED_DIAMOND\":{\"quick_status\":{\"sellPrice\":1275,\"buyPrice\":1326}}}}",
                "{\"HYPERION\":497000000,\"NECRON_HANDLE\":420000000}")));
        ItemStack sword = real(Items.IRON_SWORD, "Heroic Hyperion", "HYPERION", 1);
        CustomData.update(DataComponents.CUSTOM_DATA, sword, t -> t.putString("uuid", "a652c225-7ac4-489d-a806-186ffcbe38f1"));
        chest("Baú", Map.of(0, sword));
        asked.clear();
        tooltip(0);
        settle(500);
        tooltip(0); // parado em cima há tempo bastante: agora pergunta
        settle(1200);
        String text = tooltip(0);
        check(text.contains("Mediana de venda  1.1B") && text.contains("contra a mediana  -") && text.contains("540M"), "faltou o preço do SkyCofl: " + text);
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
        world.getServer().runOnServer(s -> {
            SimpleContainer content = new SimpleContainer(54);
            items.forEach(content::setItem);
            s.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> ChestMenu.sixRows(id, inv, content), Component.literal(title)));
        });
        ctx.waitTicks(15);
        check(is(mc -> mc.gui.screen() instanceof ContainerScreen), "o baú não abriu");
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

    private static void ok(String what) { System.out.println("[TESTE] OK: " + what); }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError("[TESTE] FALHOU: " + message);
    }
}
