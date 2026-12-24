package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Tudo que o jogador escolheu no menu. */
public final class Config {
    /** Sete em cima e sete embaixo do inventário. */
    public static final int BUTTONS = 14;
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** "pt", "en" ou vazio para seguir o Minecraft. */
    public String language = "";
    /** Quanto o fundo dos painéis escurece o jogo, de 0 a 0,8. */
    public double panelBackground;

    public List<Shortcut> shortcuts = new ArrayList<>();
    public boolean keys = true;
    public boolean compactChat = true;
    public boolean search = true;
    public boolean buttons = true;
    public boolean equipment = true;
    public List<InventoryButton> inventory = defaultButtons();
    public boolean aliasesOn = true;
    public List<Alias> aliases = new ArrayList<>();
    public boolean storageSearch = true;
    public boolean chestValue = true;
    public boolean valueList;
    public boolean itemList = true;
    /** Clicar em um item da lista abre o Bazar ou a casa de leilões; desligado, abre a página do item. */
    public boolean itemListMarket = true;
    public boolean forgeProfit = true;
    public boolean bitsProfit = true;
    public boolean minionProfit = true;
    public boolean minionPanel = true;
    public boolean cooldowns = true;
    public boolean coords = true;
    /** Mostra um botão no chat; quem manda a mensagem é o clique do jogador. */
    public boolean bossCoords = true;
    public boolean otherBosses = true;

    public boolean profileViewer = true;
    /** O endereço do servidor de perfis. Vazio: usa o nosso; "off": não busca ninguém. */
    public String profileServer = "";
    public List<String> recentPlayers = new ArrayList<>();
    public boolean coflPrices = true;
    public boolean coflHistory = true;

    // Dungeon
    public boolean secretRoute = true;
    public boolean allSecrets = true;
    public boolean starredMobs = true;
    public boolean dungeonPanel = true;
    public boolean dungeonScore = true;
    public boolean dungeonTimes = true;
    public boolean puzzles = true;
    public boolean terminals = true;
    public boolean devices = true;
    public boolean bossHelp = true;
    public boolean bloodCamp = true;
    public boolean fireFreeze = true;
    public boolean breakerRoute = true;
    public boolean dungeonMap = true;
    public boolean roomAlerts = true;
    public boolean maskTimers = true;
    public boolean bossTimers = true;
    public boolean bossTitles = true;
    public boolean terminalPanel = true;
    public boolean leapCounter = true;
    public boolean leapMenu = true;
    public boolean relics = true;
    public boolean ragnarock = true;
    public boolean tactical = true;
    public boolean clickedSecrets = true;
    public boolean mageBeam = true;
    public boolean warpCooldown = true;
    public boolean rejoinTimer = true;
    public boolean endButtons = true;
    public boolean draftButton = true;
    public boolean classKeys = true;
    public boolean arrowPoison = true;
    public boolean kuudraSpots = true;
    public boolean kuudraMissing = true;
    public boolean kuudraBuild = true;
    public boolean kuudraPerks = true;
    public boolean petKeys = true;
    public boolean slotBinds = true;
    /** Um espaço do inventário e o da barra que troca com ele, com os números do menu do jogo. */
    public Map<Integer, Integer> slotPairs = new LinkedHashMap<>();
    public boolean gyro = true;
    public boolean terracottaTimer = true;
    public boolean dungeonChests = true;
    public boolean partyFinder = true;
    public boolean partyStats = true;
    public boolean partyFinderStats = true;
    public boolean partyButtons = true;
    public boolean loadoutKeys = true;
    public boolean experiments = true;
    public boolean sellHelp = true;

    // Itens e menus
    public boolean itemPrice = true;
    public boolean itemInfo = true;
    public boolean enchantColors = true;
    public boolean levels = true;
    public boolean duplicates = true;
    public boolean storagePreview = true;
    public boolean wardrobe = true;
    public boolean museum = true;
    public boolean petMarks = true;
    public boolean chocolate = true;
    /** O nome que o jogador deu a cada mochila, como "Backpack 3". */
    public Map<String, String> pageNames = new LinkedHashMap<>();

    // Pesca, segunda parte
    public boolean hotspots = true;
    public boolean hotspotAlerts = true;
    public boolean tikiMask;
    public boolean shareHotspot = true;
    public boolean trophyPity = true;
    public boolean trophyValue = true;
    public boolean fishingEffects = true;
    public boolean seaBosses = true;
    public boolean lootRange = true;
    public boolean rareLog = true;
    public boolean gearAlerts = true;
    public boolean bobberTimer = true;
    public boolean sulphurRange = true;
    public boolean lilypads = true;
    public boolean fishNews = true;
    public boolean shortCatches;
    public boolean fishSell = true;

    // Funções pequenas
    public boolean wheel = true;
    public boolean chatKey = true;
    public boolean itemCompare = true;
    public boolean missingEnchants = true;
    public boolean tooltipScroll = true;
    /** Passos a mais ou a menos no tamanho das descrições (Ctrl e a roda). */
    public int tooltipSize;
    public boolean keepCursor = true;
    public boolean priceWarning = true;
    public boolean protectorSummary = true;
    public boolean safari = true;
    public boolean scatha = true;
    public boolean smallTimers = true;
    public boolean sessionPanel;
    public boolean serverPanel;
    public boolean placeTitle = true;
    public boolean lowHealth = true;

    // Mousemat
    public boolean mousemat = true;

    // Rift
    public boolean riftPanel = true;
    public boolean crux = true;
    public boolean effigies = true;
    public boolean mirrorverse = true;
    public boolean riftWarnings = true;
    public boolean kloon = true;
    public boolean riftMobs = true;
    public boolean livingCave = true;
    public boolean agaricus = true;
    public boolean berberis = true;
    public boolean timite = true;
    public boolean sunGecko = true;
    public boolean splatterHearts = true;
    public boolean punchcard = true;
    public boolean motesPrice = true;
    public boolean motesOrbs = true;
    public boolean riftGuide = true;

    // Fairy Souls
    public boolean fairySouls;

    // Floresta e caça
    public boolean treeProgress = true;
    public boolean sweepLogs = true;
    public boolean forestPanel = true;
    public boolean beacon = true;
    public boolean forestPlants = true;
    public boolean forestPuzzles = true;
    public boolean forestSounds = true;
    public boolean cleanTrees = true;
    public boolean lasso = true;
    public boolean huntMobs = true;
    public boolean floorDrops = true;
    public boolean capsulePath = true;
    public boolean huntPanel = true;
    public boolean shardMenus = true;

    // Eventos, Garden e minas, parte 2
    public boolean eggHunt = true;
    public boolean eggLocator = true;
    public boolean carnival = true;
    public boolean halloween = true;
    public boolean winter = true;
    public boolean yearEvents = true;
    public boolean greenhouse = true;
    public boolean dnaHelp = true;
    public boolean phantomleaf = true;
    public boolean sprays = true;
    public boolean shopDeals = true;
    public boolean hotmCosts = true;
    public boolean pickobulus = true;
    public boolean flowstate = true;
    public boolean shaftPity = true;
    public boolean nucleusLoot = true;
    public boolean mineProfit = true;
    public boolean mallGoblin = true;
    /** O lucro usa o preço de quem espera a ordem de venda, e não o de vender na hora. */
    public boolean mineOrders;
    public boolean miningMobs = true;
    public boolean precision = true;
    public boolean kings = true;
    public boolean coldScreen = true;

    // Pragas
    public boolean pestLoot = true;

    // Tela, menus e lutas
    public boolean boardSoulflow = true;
    public boolean cleanTab = true;
    public boolean pickupLog = true;
    public boolean statsPanel;
    public boolean restartAlert = true;
    public boolean reminders = true;
    public boolean signSum = true;
    public boolean bazaarOrders = true;
    public boolean auctionMarks = true;
    public boolean guideMarks = true;
    public boolean harp = true;
    public boolean anvilHelp = true;
    public boolean accessories = true;
    public boolean fullSacks = true;
    public boolean dungeonMore = true;
    public boolean shadowAssassin = true;
    public boolean springBoots = true;
    public boolean secretChime = true;
    public boolean dragonTimers = true;
    public boolean arachne = true;
    public boolean ghosts = true;
    public boolean dragonFight = true;
    public boolean rngMeter = true;
    public boolean crimsonQuests = true;
    public boolean vanquisher = true;

    // Mineração
    public boolean commissions = true;
    public boolean commissionPlaces = true;
    public boolean powder = true;
    public boolean forge = true;
    public boolean hollows = true;
    public boolean metalDetector = true;
    public boolean mineSolvers = true;
    public boolean mineshaft = true;
    public boolean miningAlerts = true;
    public boolean toolPanel = true;
    public boolean chestLock = true;
    public boolean chestLoot = true;
    public boolean compass = true;
    public boolean titanium = true;
    public boolean fossil = true;
    public boolean hollowsMarks = true;
    public boolean breadcrumbs;
    public boolean robotParts = true;
    public boolean dwarvenMap;
    public boolean farmPanel = true;
    public boolean gardenPanel = true;
    public boolean gardenAlerts = true;
    public boolean visitors = true;
    public boolean trapper = true;
    public boolean barnHelp = true;
    public boolean wandPreview = true;
    public boolean bestiaryPanel;
    public boolean dungeonRuns = true;
    public boolean dungeonAlerts = true;
    public boolean deployables = true;
    public boolean nearCreatures = true;
    public boolean shareCreature = true;
    public boolean masterStars;
    public boolean petNames;
    public boolean hideBossBar;
    public boolean lavaAsWater;
    public boolean bigItems;
    public boolean bigHeads;
    public boolean bingo = true;

    // Pesca
    public boolean fishing = true;
    public boolean creatureAlert = true;
    public boolean trophies = true;
    public boolean goldenFish = true;
    public boolean hideHooks = true;

    // Slayer, skills e informação
    public boolean slayerPanel = true;
    public boolean diana = true;
    public boolean slayerHelp = true;
    public boolean minibosses = true;
    public boolean slayerAlerts = true;
    public boolean maddox;
    public boolean bossHealth = true;
    public boolean endPanel = true;
    public boolean enderNodes = true;
    public boolean crimson = true;
    public boolean kuudra = true;
    public boolean dojo = true;
    public boolean etherwarp = true;
    public boolean mobSounds;
    public boolean witherShield = true;
    /** Zealots mortos, os mortos desde o último olho e os olhos. */
    public long[] zealots = new long[3];
    /** Menor tempo de cada boss de slayer, em milissegundos. */
    public Map<String, Long> slayerBests = new LinkedHashMap<>();
    public boolean skillPanel = true;
    public boolean petPanel;
    public boolean eventPanel;
    public boolean dropAlert = true;
    public boolean statusPanel;
    public boolean statusAlerts = true;
    public boolean eventAlerts;
    /** Quando acaba o efeito dos bolos; zero se nenhum está valendo. */
    public long cakeUntil;

    // Visual e chat
    public boolean rarity = true;
    public boolean protectItems = true;
    /** O número único do item, ou o código dele quando empilha. */
    public List<String> protectedItems = new ArrayList<>();
    public boolean noFire = true;
    public boolean vitalBars = true;
    public boolean compactDamage = true;
    public boolean partyCommands = true;
    public boolean fullBright = true;
    public boolean noNausea = true;
    public boolean noBlindness = true;
    public boolean dungeonKeys = true;
    public boolean skyClock;
    public boolean darkMode;
    /** De 1 a 80, em porcentagem. */
    public int darkness = 25;
    public boolean blockOverlay = true;
    public int skyTime = 6000;
    public boolean noHypixelTextures;
    public boolean noMobFire = true;
    public boolean noFrontCamera = true;
    /** Desligado de fábrica: a câmera passa a ver o outro lado de uma parede, e a regra do Hypixel fala disso. */
    public boolean freeCamera;
    public boolean hideDamage = true;
    public boolean hideNormalHits;
    public boolean noHurt;
    public boolean hideArmor;
    public boolean smallHand;
    public boolean chatFilter;
    public boolean hideCombat;
    public boolean hideAds;
    public boolean hideBuffs;
    public boolean hideCoop;
    public boolean hideCreatures;
    public boolean scamNotice = true;
    public boolean chatCopy = true;
    public boolean timestamps;
    public boolean dropShare = true;
    public boolean dropShareAuto;
    public boolean spookHelp = true;
    /** O texto procurado e o que mostrar no aviso; vazio mostra a mensagem. */
    public boolean chatAlert = true;
    public List<Alias> chatAlerts = new ArrayList<>();
    /** Esconde a mensagem que tem este texto. */
    public boolean chatHide = true;
    public List<Alias> chatHidden = new ArrayList<>();
    /** A palavra e o que aparece no lugar. */
    public boolean chatSwap = true;
    public List<Alias> chatWords = new ArrayList<>();

    /** O melhor tempo de cada parte da dungeon, como "F7:blood". */
    public Map<String, Long> dungeonBests = new LinkedHashMap<>();

    /** Onde o jogador pôs cada painel. Quem não está aqui fica no lugar de fábrica. */
    public Map<String, Place> panels = new LinkedHashMap<>();

    // Modo desempenho
    public boolean lightVideo;
    public boolean fewerParticles;
    public boolean hidePlayers;
    public boolean hideEntities;
    public boolean hideDying = true;
    public boolean hideClutter = true;
    public boolean hideBlocks;
    public boolean noWeather;
    public boolean noGlint;
    public boolean saveInBackground;
    /** Sem mudança no visual: já vêm ligados. */
    public boolean skipBehindWalls = true;
    public boolean stillStands = true;
    public boolean lowWorld;
    public boolean tinyWorld;
    public boolean minVideo;
    public boolean noParticles;
    public boolean hideJerryRune = true;
    public boolean noAmbient;
    public boolean stillTextures;
    public boolean noSky;
    public boolean hideNames;
    public boolean plainPlayers;
    /** Opções de vídeo de antes do modo leve, para devolver ao desligar. */
    public Map<String, JsonElement> videoBackup = new LinkedHashMap<>();

    private transient Path file;
    /** Falso se o arquivo existe mas não pôde ser lido: gravar apagaria as teclas do jogador. */
    private transient boolean writable = true;

    public static List<InventoryButton> defaultButtons() {
        String[][] all = {
                {"diamond_sword", "/skills"}, {"painting", "/collection"}, {"bone", "/pets"}, {"armor", "/armor"},
                {"sacks", "/sacks"}, {"accessories", "/accessories"}, {"ender_chest", "/storage"},
                {"island", "/is"}, {"garden", "/warp garden"}, {"hub", "/hub"}, {"dungeon", "/warp dungeon_hub"},
                {"gold_block", "/ah"}, {"bazaar", "/bz"}, {"crafting_table", "/craft"}};
        List<InventoryButton> list = new ArrayList<>();
        for (String[] b : all) list.add(new InventoryButton(b[0], b[1]));
        return list;
    }

    /** @param oldChat arquivo do CompactChat separado, usado só enquanto não houver opções novas */
    public static Config load(Path file, Path oldChat) {
        Config config = null;
        boolean writable = true;
        if (Files.exists(file)) {
            try {
                config = GSON.fromJson(Files.readString(file), Config.class);
            } catch (JsonParseException | java.nio.charset.CharacterCodingException e) {
                writable = keepBroken(file);
            } catch (IOException e) {
                LOG.warn("Não consegui abrir as opções; nada será gravado por cima delas", e);
                writable = false;
            }
        }
        if (config == null) {
            config = new Config();
            config.compactChat = !turnedOff(oldChat);
        }
        config.file = file;
        config.writable = writable;
        config.fill();
        return config;
    }

    public void save() {
        if (!writable) return;
        try {
            SafeFile.write(file, GSON.toJson(this));
        } catch (IOException e) {
            LOG.warn("Não consegui salvar as opções", e);
        }
    }

    private static List<Alias> clean(List<Alias> list) {
        if (list == null) return new ArrayList<>();
        list.removeIf(Objects::isNull);
        for (Alias a : list) {
            if (a.name == null) a.name = "";
            if (a.command == null) a.command = "";
        }
        return list;
    }

    private void fill() {
        if (shortcuts == null) shortcuts = new ArrayList<>();
        shortcuts.removeIf(Objects::isNull);
        if (profileServer == null) profileServer = "";
        if (recentPlayers == null) recentPlayers = new ArrayList<>();
        recentPlayers.removeIf(Objects::isNull);
        for (Shortcut s : shortcuts) {
            if (s.key == null) s.key = "";
            if (s.command == null) s.command = "";
        }
        aliases = clean(aliases);
        chatAlerts = clean(chatAlerts);
        chatHidden = clean(chatHidden);
        chatWords = clean(chatWords);
        if (language == null) language = "";
        panelBackground = Double.isFinite(panelBackground) ? Math.clamp(panelBackground, 0, 0.8) : 0;
        if (panels == null) panels = new LinkedHashMap<>();
        panels.values().removeIf(p -> p == null || !(p.scale >= 0.5 && p.scale <= 2)); // arquivo editado à mão
        if (pageNames == null) pageNames = new LinkedHashMap<>();
        pageNames.values().removeIf(n -> n == null || n.isBlank());
        if (slotPairs == null) slotPairs = new LinkedHashMap<>();
        slotPairs.entrySet().removeIf(e -> e.getKey() < 5 || e.getKey() > 35 || e.getValue() == null || e.getValue() < 36 || e.getValue() > 44);
        if (dungeonBests == null) dungeonBests = new LinkedHashMap<>();
        dungeonBests.values().removeIf(b -> b == null || b <= 0);
        if (videoBackup == null) videoBackup = new LinkedHashMap<>();
        List<InventoryButton> defaults = defaultButtons();
        List<InventoryButton> mine = inventory == null ? List.of() : inventory;
        inventory = new ArrayList<>();
        for (int i = 0; i < BUTTONS; i++) {
            InventoryButton b = i < mine.size() ? mine.get(i) : null;
            if (b == null) b = defaults.get(i);
            if (b.command == null) b.command = "";
            if (b.icon == null || b.icon.isEmpty()) b.icon = defaults.get(i).icon;
            inventory.add(b);
        }
    }

    private static boolean keepBroken(Path file) {
        try {
            Files.move(file, file.resolveSibling(file.getFileName() + ".corrompido-" + System.currentTimeMillis()));
            LOG.warn("As opções estavam estragadas e foram guardadas com outro nome");
            return true;
        } catch (IOException e) {
            LOG.warn("As opções estão estragadas e não consegui guardá-las", e);
            return false;
        }
    }

    private static boolean turnedOff(Path oldChat) {
        try {
            return Files.exists(oldChat) && Files.readString(oldChat).strip().equals("desligado");
        } catch (IOException e) {
            return false;
        }
    }
}
