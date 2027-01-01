package com.exemplo.paivapack.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Tudo que o jogador escolheu no menu. */
public final class Config {
    /** Sete em cima e sete embaixo do inventário. */
    /** Os lugares fixos, em cima e embaixo do inventário. */
    public static final int BUTTONS = 14;
    /** Os que o jogador cria, à direita do inventário. */
    public static final int OWN_BUTTONS = 12;
    public static final String OWN_ICON = "nether_star";
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** "pt", "en" ou vazio para seguir o Minecraft. */
    public String language = "";
    /** Quanto o fundo dos painéis escurece o jogo, de 0 a 0,8. */
    public double panelBackground;
    /** Os painéis no visual do menu: vidro roxo, cantos suaves e barras lilás. */
    public boolean panelFrame = true;
    public boolean panelIcons = true;
    /** Quanto o vidro cobre o mundo atrás dele. */
    public double panelGlass = 0.66;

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
    public boolean islandChests = true;
    public boolean chestValue = true;
    public boolean valueList;
    public boolean itemEstimate = true;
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
    /** Enquanto a sala tem mobs, a rota só atrapalha. */
    public boolean routeAfterClear = true;
    public boolean routeBest = true;
    public boolean allSecrets = true;
    public boolean starredMobs = true;
    /** Contra as regras do Hypixel: só liga quem quiser assumir o risco. */
    public boolean mobsThroughWalls = false;
    /** Fels no chão, só na sala do jogador. Não tem nada com as rotas nem com os mobs com estrela. */
    public boolean felEsp;
    /** Skeleton Masters da sala atual, com ou sem estrela. */
    public boolean grindMode;
    public boolean grindOnlyM7 = true;
    public boolean grindHealth = true;
    /** Em blocos. */
    public int grindRange = 48;
    /** O mesmo, só para os morcegos. */
    public boolean batsThroughWalls = false;
    /** As salas que ninguém abriu ainda, no mapa. */
    public boolean dungeonAhead = false;
    /** As portas que o mapa ainda não mostra. */
    public boolean doorsAhead = false;
    public boolean batLines = true;
    public boolean strongOutline = true;
    public boolean lastSeen = true;
    public boolean lastSeenArrow = true;
    public boolean dungeonPanel = true;
    public boolean dungeonScore = true;
    public boolean dungeonTimes = true;
    /** Um por solver, na ordem de {@link Solver}. */
    public boolean solveBoulder = true;
    public boolean solveBeams = true;
    public boolean solveBlaze = true;
    public boolean solveIcePath = true;
    public boolean solveIceFill = true;
    public boolean solveQuiz = true;
    public boolean solveMaze = true;
    public boolean solveWeirdos = true;
    public boolean solveTicTacToe = true;
    public boolean solveWater = true;
    public boolean solveOrder = true;
    public boolean solvePanes = true;
    public boolean solveStarts = true;
    public boolean solveColors = true;
    public boolean solveSame = true;
    public boolean solveSimon = true;
    public boolean solveArrows = true;
    public boolean solveTargets = true;
    public boolean solveLights = true;
    public boolean solveSpots = true;
    public boolean solveLivid = true;
    /** As chaves de antes, que ligavam vários de uma vez. Só lidas de um arquivo antigo; nulas depois. */
    private Boolean puzzles, terminals, devices;
    /** Só o que foi mudado em cada solver. */
    public Map<Solver, SolverLook> solvers = new EnumMap<>(Solver.class);
    public boolean waterCount = true;
    public boolean targetGuess = true;
    public boolean simonAlert = true;
    public boolean simonTell;
    public boolean wrongTerminal;
    public boolean wrongDevice;
    public boolean wrongPuzzle;
    public boolean melodyShow = true;
    public boolean melodyTell;
    public boolean gateMark = true;
    public boolean glassPillars;
    public boolean glassDoors;
    public boolean doorRooms;
    public boolean bossBarHealth = true;
    public boolean spiritMarks = true;
    public boolean hiddenMobs;
    public boolean leapDoor = true;
    public boolean leapTell;
    public boolean leapHide;
    public boolean lividHealth = true;
    public boolean lividSpray = true;
    public boolean scoreTell;
    public boolean mimicTell;
    public boolean dragonTarget = true;
    public boolean dragonLine = true;
    public boolean dragonHealth = true;
    public boolean dragonAreas;
    public boolean dragonReport = true;
    public boolean bossHelp = true;
    public boolean hideLivids = false;
    public boolean bloodCamp = true;
    public boolean fireFreeze = true;
    /** Segundos entre a fala do Professor e a hora de usar: assim ele congela ao sair. */
    public double fireFreezeWait = 3;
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
    public boolean slotLocks = true;
    /** Os espaços trancados, com os números do inventário do jogador. */
    public List<Integer> lockedSlots = new ArrayList<>();
    public boolean gyro = true;
    public boolean terracottaTimer = true;
    public boolean dungeonChests = true;
    public boolean rerollAdvice = true;
    public boolean secondChest = true;
    /** Quais baús abrir em todas as corridas do Croesus, com o dinheiro de agora. */
    public boolean croesusPlan = true;
    /** O máximo a gastar no Croesus; zero é sem limite. */
    public double croesusCap;
    public boolean partyFinder = true;
    public boolean partyStats = true;
    public boolean partyFinderStats = true;
    public boolean partyButtons = true;
    public boolean loadoutKeys = true;
    public boolean travelMenu = true;
    public boolean commandMenu = true;
    public boolean hubMenu = true;
    public boolean coinLedger = true;
    public boolean monthRecap = true;
    public boolean luckLog = true;
    /** Os melhores momentos, em /highlights. */
    public boolean momentLog = true;
    public boolean momentDrops = true;
    public boolean momentChests = true;
    public boolean momentRecords = true;
    public boolean momentGoals = true;
    public boolean momentDry = true;
    public boolean momentNotice = true;
    /** Um drop comum vira destaque a partir deste valor, e um baú, desta margem. */
    public double momentWorth = 5_000_000;
    public double momentMargin = 10_000_000;
    /** Gravar os segundos antes do destaque. Pede ainda o ok neste computador. */
    public boolean clipVideo;
    public boolean clipLight;
    public boolean clipClean;
    public boolean clipPanel = true;
    public int clipBefore = 15;
    public int clipAfter = 5;
    /** O que não sai nos cards e relatórios que o jogador exporta. */
    public boolean shareNoNick;
    public boolean shareNoMoney;
    public boolean shareNoDate;
    /** Em MiB, por perfil. */
    public long clipQuota = 2048;
    public boolean awayNews = true;
    public boolean buySeason = true;
    /** Verde e vermelho trocados por azul e laranja. */
    public boolean colorBlindRed;
    /** Azul e amarelo trocados por tons que se separam. */
    public boolean colorBlindBlue;
    public boolean rarityLetters;
    public boolean readyCheck = true;
    public boolean snoozeNags = true;
    public boolean beginnerTips;
    public boolean wallet = true;
    public boolean areaMusic;
    public double musicVolume = 0.6;
    public boolean soulGuard = true;
    public boolean nextStep = true;
    public boolean dropLog = true;
    public boolean mayorNews = true;
    public boolean fullBag = true;
    public boolean tradeGuard = true;
    public boolean tradeOffers = true;
    public boolean refill = true;
    public boolean reforgeHelp = true;
    public boolean auctionAlerts = true;
    public boolean carryCount = true;
    public List<Carry> carries = new ArrayList<>();
    public boolean clocks = true;
    public boolean katReminder = true;
    public boolean dailyList = true;
    public boolean beforeLeaving = true;
    /** As tarefas que o jogador criou no /hoje. */
    public List<String> dailyTasks = new ArrayList<>();
    public boolean placesOn = true;
    public boolean placeAlert;
    public List<SavedPlace> places = new ArrayList<>();
    public boolean clockPanel = false;
    public boolean partyPanel = true;
    public boolean petWheel;
    public boolean protectStars;
    public boolean protectRecomb;
    public boolean signAuction = true;
    public boolean signAuctionFill = true;
    public boolean hourPanel;
    public boolean hourSeconds;
    public boolean hourTwelve;
    public boolean clicksPanel;
    public boolean fadePlayers;
    public List<Alarm> alarms = new ArrayList<>();
    public boolean priceAlerts = true;
    public List<PriceWatch> priceWatches = new ArrayList<>();
    public boolean craftGoals = true;
    public boolean craftKeep = true;
    public List<CraftGoal> crafts = new ArrayList<>();
    public boolean coinGoals = true;
    public boolean timePlan = true;
    public boolean forgePlan = true;
    public boolean priceHours = true;
    public boolean idleItems = true;
    public boolean goalDelay = true;
    public boolean coinReserve = true;
    /** Quanto o jogador não quer ver a bolsa passar; zero é sem reserva. */
    public double reserve;
    public List<Goal> goals = new ArrayList<>();
    public boolean experiments = true;
    public boolean sellHelp = true;

    // Itens e menus
    public boolean itemPrice = true;
    public boolean itemInfo = true;
    public boolean salvageValue = true;
    public boolean starCost = true;
    /** A média de três dias ao lado do preço de agora. */
    public boolean averagePrice = true;
    public boolean craftCost = true;
    public boolean enchantColors = true;
    /** Sem isto, o encantamento no máximo fica com um arco-íris parado. */
    public boolean enchantMotion = true;
    public boolean levels = true;
    public boolean duplicates = true;
    public boolean storagePreview = true;
    public boolean storageBoard = true;
    public boolean storageBoardFit = true;
    public boolean wardrobe = true;
    public boolean museum = true;
    public boolean petMarks = true;
    public boolean petGrown = true;
    public boolean chocolate = true;
    /** O nome que o jogador deu a cada mochila, como "Backpack 3". */
    public Map<String, String> pageNames = new LinkedHashMap<>();
    public boolean renameItems = true;
    public boolean shiftSweep = true;
    /** O nome que a pessoa deu a cada item, pelo código dele. */
    public Map<String, String> itemNames = new LinkedHashMap<>();
    /** A textura, a cor e os enfeites que a pessoa deu a cada item, pelo código dele. */
    public Map<String, ItemLook> itemLooks = new LinkedHashMap<>();
    /** O pincel ao lado do boneco no inventário. */
    public boolean customizeButton = true;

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
    /** 0 só entre menus em sequência, 1 também ao reabrir o inventário. */
    public int cursorMode = CursorMemory.BAG_TOO;
    public boolean priceWarning = true;
    public boolean askPrice = true;
    public boolean paidPrice = true;
    public boolean auctionDeals = true;
    public boolean protectorSummary = true;
    /** Até que versão do Safari os valores deste arquivo já foram acertados; ausente em um arquivo antigo. */
    public int safariSince;
    public boolean safari = true;
    public boolean safariMissing = true;
    public boolean safariGoals = true;
    public boolean safariCaptures;
    public boolean safariSplits = true;
    public boolean safariMarks = true;
    /** Só na Completa. */
    public boolean safariEsp;
    public boolean hideyhoSpot;
    public boolean safariExtra = true;
    public boolean safariPlaces = true;
    public boolean safariReady = true;
    /** Quais criaturas marcar, em {@link CritterMarks}. */
    public int critterWhich = CritterMarks.NEEDED_AND_PAID;
    /** 0 pela raridade, 1 pelo bioma, 2 uma cor para cada criatura. */
    public int critterPaint = 2;
    /** Só o que foge do filtro: sempre ou nunca. */
    public Map<String, Integer> critterShow = new LinkedHashMap<>();
    public Map<String, Integer> critterColors = new LinkedHashMap<>();
    /** Avisos, marcas, cores, tempos e comemoração do Safari. O que esconde, troca nomes ou fala pelo jogador fica fora daqui: vindo de outra pessoa, cada um pede o seu sim. */
    public SafariStyle safariStyle = new SafariStyle();
    /** O nome que o jogador deu a cada criatura, pelo nome do jogo. */
    public Map<String, String> critterNames = new LinkedHashMap<>();
    /** Os tipos de mensagem do Safari que somem com a limpeza do chat ligada. */
    public Set<SafariChat> safariQuiet = SafariChat.usual();
    /** O que o mod escreve na party com o ticket garantido; vazio usa o de fábrica. */
    public String safariTicketText = "";
    public String safariTicketBest = "";
    public boolean safariNotices = true;
    public boolean safariChat = true;
    public boolean safariNames = true;
    public boolean safariBests = true;
    public boolean safariRecatch = true;
    public boolean safariWait = true;
    public boolean safariScrappy = true;
    public boolean safariPaid = true;
    public boolean safariFeast = true;
    public boolean safariDoneTell = true;
    public boolean safariStartTell;
    public boolean safariAwardTell;
    public boolean safariHotspotAll;
    public boolean safariTicketTell = true;
    public boolean safariJoin = true;
    public boolean safariGuard = true;
    /** Um "!dt" de alguém do grupo segura a entrada. */
    public boolean safariPause = true;
    /** O líder avisa que o concurso começou e espera o ticket de cada um. */
    public boolean safariContestHold = true;
    /** Escreve na party quantas vezes aquela sparkling já veio. */
    public boolean safariCountTell = true;
    public boolean safariInstant;
    public boolean skillOver = true;
    public boolean skillOverChat = true;
    public boolean skillNumbers;
    public boolean safariTries = true;
    public boolean safariMates;
    public boolean shywormPath = true;
    public boolean gazerBed = true;
    public boolean safariWater = true;
    public int waterForest = SafariWater.USUAL;
    public int waterCavern = SafariWater.USUAL;
    public int waterIcy = SafariWater.USUAL;
    public int waterHaunted = SafariWater.USUAL;
    public boolean safariFrost = true;
    public boolean safariDark = true;
    public boolean safariPaintings = true;
    public boolean safariGround = true;
    public boolean safariFlying = true;
    public double capsuleNear = 2;
    public boolean safariCandle = true;
    public boolean doomThrow = true;
    public boolean doomReel;
    public int doomDelay = DoomClock.EMERGES;
    public int doomLead = DoomClock.LEAD;
    public boolean safariSpark = true;
    public boolean safariSparkPanel = true;
    public boolean safariSparkTell = true;
    public boolean hives = true;
    /** As marcas delas descansam depois que o ticket do concurso está garantido. */
    public boolean hivesTicket = true;
    public boolean safariBook = true;
    public boolean safariAwards = true;
    public boolean safariAsk = true;
    /** Quem fica com qual hotspot. */
    public boolean safariHotspot = true;
    public boolean safariHotspotTell;
    public String hotspotOrder = HotspotPlan.USUAL;

    /** O assistente: com quem falar e o que ele pode ver. A chave nunca fica aqui. */
    public static final class Ai {
        public String site = "openai";
        public java.util.Map<String, String> models = new java.util.HashMap<>();
        /** Para um serviço que não está na lista. */
        public String address = "";
        /** O endereço que o jogador confirmou. */
        public String trusted = "";
        public boolean levels = true;
        public boolean stock = true;
        public boolean prices = true;
        public boolean safari = true;
        /** O tamanho máximo de cada resposta, em tokens. */
        public int most = 8000;

        void fill() {
            site = AiWire.Site.named(site).name().toLowerCase(java.util.Locale.ROOT);
            if (models == null) models = new java.util.HashMap<>();
            models.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || !AiWire.model(e.getValue()));
            if (address == null) address = "";
            if (trusted == null) trusted = "";
            most = Math.clamp(most, 1000, 32000);
        }
    }

    public Ai ai = new Ai();

    /** O que fazer com uma versão nova. O "nada" é o aviso desligado. */
    public static final class Update {
        /** 1 avisar, 2 baixar e perguntar, 3 instalar ao fechar. */
        public int mode = 1;
        /** O número da folha mais nova já vista: uma antiga não volta a valer. */
        public long seen;
        /** A versão que o jogador recusou ou desfez. */
        public String skip = "";

        void fill() {
            mode = Math.clamp(mode, 1, 3);
            seen = Math.max(0, seen);
            if (skip == null) skip = "";
        }
    }

    public Update update = new Update();
    /** A última versão com que ele jogou; vazio na primeira vez. */
    public String lastVersion = "";
    /** Não havia arquivo de opções: é a primeira vez. */
    private transient boolean fresh;
    public boolean safariInvite = true;
    public boolean miria = true;
    public boolean miriaAlerts = true;
    /** O alvo é o ticket de primeira classe, e não qualquer um. */
    public boolean miriaBest;
    /** 0 uma de cada, 1 todas, 2 as que o grupo não tem brilhantes. */
    public int safariMode;
    public boolean scatha = true;
    public boolean smallTimers = true;
    public boolean sessionPanel;
    public boolean serverPanel;
    public boolean lobbyDay = true;
    public boolean lobbyClose = true;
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
    public double capsuleWidth = 3;
    public boolean huntPanel = true;
    public boolean shardMenus = true;
    public boolean shardBudget = true;
    public boolean assistant = false;
    public boolean fusionPlan = true;
    public boolean fusionMarks = true;
    public boolean fusionPanel = true;
    public boolean boxValue = true;
    /** Estrela nos shards que compensam anunciar. */
    public boolean shardSell = true;
    public boolean shardSale = true;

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
    public boolean pickobulus = true;
    public boolean flowstate = true;
    public boolean bestBlock = true;
    public boolean bestBlockNear = true;
    public boolean bestBlockRate = true;
    public boolean shaftPity = true;
    public boolean shaftShare = true;
    public boolean shaftRoute = true;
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
    public boolean tabHeads = true;
    /** O que o servidor escreve em cima e embaixo da lista, como os efeitos ativos. */
    public boolean tabPages = true;
    public boolean cleanBoard = true;
    public boolean boardServer = true;
    public boolean boardAddress;
    public boolean pestMarks = true;
    public boolean pestLines = true;
    public boolean pestEsp;
    public boolean pickupLog = true;
    public boolean statsPanel;
    public boolean restartAlert = true;
    public boolean reminders = true;
    public boolean signSum = true;
    public boolean bazaarOrders = true;
    public boolean auctionMarks = true;
    public boolean sellingTotal = true;
    public boolean mineRoute = true;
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
    /** Mostra os corpos, o Littlefoot e o cristal antes de o jogador os ver. Só na Completa. */
    public boolean shaftEsp;
    public boolean shaftPlaces = true;
    public boolean shaftLine = true;
    public boolean shaftFossil = true;
    public boolean shaftExit = true;
    public boolean shaftIntro = true;
    public boolean shaftSummary = true;
    public boolean shaftTell;
    public boolean shaftWarp;
    public boolean excavationProfit = true;
    public boolean corpseProfit = true;
    public boolean tunnels = true;
    public boolean tunnelCamp = true;
    /** O minério escolhido em /tuneis, ou vazio. */
    public String tunnelOre = "";
    public boolean miningAlerts = true;
    public boolean mineEvents = true;
    public boolean mineEventRoute = true;
    public boolean mineEventItems = true;
    public boolean toolPanel = true;
    public boolean chestLock = true;
    public boolean chestLoot = true;
    public boolean compass = true;
    public boolean titanium = true;
    public boolean fossil = true;
    public boolean hollowsMarks = true;
    public boolean hollowsOthers = true;
    public boolean hollowsChat = true;
    public boolean hollowsTell;
    public boolean hollowsScan;
    public boolean breadcrumbs;
    public boolean robotParts = true;
    public boolean dwarvenMap;
    public boolean farmPanel = true;
    public boolean gardenPanel = true;
    public boolean gardenAlerts = true;
    public boolean visitors = true;
    public boolean visitorList = true;
    public boolean dryStreak = true;
    public boolean hotmPlan = true;
    public boolean hotmPanel = true;
    public boolean visitorBook = true;
    public boolean composterPlan = true;
    public boolean contestPanel = true;
    public boolean contestLog = true;
    public boolean trapper = true;
    public boolean barnHelp = true;
    public boolean wandPreview = true;
    public boolean bestiaryPanel;
    public boolean collectionPanel = true;
    public boolean dungeonRuns = true;
    public boolean runReport = true;
    public boolean runTrainer = true;
    /** Cada baú aberto fica guardado com a corrida dele. */
    public boolean runLoot = true;
    public boolean kuudraRuns = true;
    public boolean runPanel = true;
    public boolean lagLost = true;
    public boolean sessionStory = true;
    public boolean roomStudy = true;
    public boolean routeRecorder = true;
    public boolean roomGhost = true;
    public boolean raceGuide = true;
    /** Onde fica cada argola da corrida da galinha, aprendido pelo jogador. */
    public Map<String, double[]> hoops = new LinkedHashMap<>();
    public boolean raceGhost = true;
    public boolean nextRoom = true;
    public boolean teamPlan = true;
    public boolean secretHunt = true;
    public boolean runTeam = true;
    public boolean myRun = true;
    public boolean sameRoom = true;
    /** A conta, item por item, ao lado do baú de recompensa. */
    public boolean chestItems = true;
    public boolean chestEssence = true;
    public boolean chestFees = true;
    public boolean chestOrders;
    public boolean matesThroughWalls;
    public boolean mimicChest = true;
    public boolean bloodWay = true;
    /** Troca a rota dos secrets pela da próxima porta, até o sangue abrir. */
    public boolean bloodRusher;
    /** Troca a rota dos secrets pela dos mobs e da próxima sala por limpar, a dungeon inteira. */
    public boolean clearMode;
    /** O mesmo, mas os secrets voltam quando não há mais sala por limpar por perto. */
    public boolean clearFirst;
    /** As rotas entre salas usam o Etherwarp e o teleporte da Aspect of the Void sempre que poupam tempo. */
    public boolean quickRoute = true;
    public boolean partyBack = true;
    public boolean runChests = true;
    public boolean rerollGuard = true;
    public boolean croesusFull = true;
    public boolean closeSecretChest = true;
    public boolean roomPace = true;
    public boolean leapAdvice = true;
    public boolean runReplay = true;
    public boolean runPace = true;
    public boolean scorePlan = true;
    public boolean roomMemory = true;
    public boolean roomNotesOn = true;
    public boolean kitCheck = true;
    public boolean outfitCheck = true;
    public boolean classCheck = true;
    public boolean teammates = true;
    public boolean bestPartner = true;
    public boolean bestHours = true;
    public boolean breakHint = true;
    public boolean loanBook = true;
    public boolean memoBook = true;
    public boolean dailyChallenges = true;
    public boolean fortuneLog = true;
    public boolean dangerRooms = true;
    public boolean deathRecap = true;
    public boolean dungeonMeter = true;
    public boolean rareRooms = true;
    public boolean terminalTraining = true;
    public boolean quietSecrets = false;
    public boolean hideDrops = false;
    /** Recados por sala da dungeon. */
    public Map<String, List<RoomNote>> roomNotes = new LinkedHashMap<>();
    public boolean dungeonAlerts = true;
    public boolean deployables = true;
    public boolean nearCreatures = true;
    public boolean seaCap = true;
    public boolean seaCapRepeat;
    /** Com quantas criaturas suas ele apita. */
    public int seaCapAt = SeaCap.LIMIT;
    public boolean shareCreature = true;
    public boolean masterStars;
    public boolean petNames;
    public boolean hideBossBar;
    public boolean deadBossBar = true;
    public boolean lavaAsWater;
    public boolean bigItems;
    public boolean bigHeads;
    public boolean bingo = true;

    // Pesca
    public boolean fishing = true;
    public boolean creatureAlert = true;
    public boolean fishingTrips = true;
    public boolean fishingMoney = true;
    public boolean fishingNpc;
    public boolean trophies = true;
    public boolean goldenFish = true;
    public boolean hideHooks = true;
    public boolean fishingXp = true;
    /** O nível de Fishing que o jogador quer; zero é o último do jogo. */
    public int fishingGoal;
    public boolean islandRares = true;
    public boolean doubleHooks = true;
    public boolean festival = true;
    public boolean weatherAlerts = true;
    public boolean baitSack = true;
    public boolean fishGone = true;
    public boolean cocoons = true;
    public boolean lowAir = true;
    public boolean puddleJumper = true;
    /** Segundos entre fisgar o Puddle Jumper e o aviso: ele leva de 43 a 55 para parar. */
    public int puddleWait = 40;
    public boolean nessieWay = true;
    public boolean wormFish = true;
    public boolean fishSlots = true;
    public boolean hideTrophies;

    // Slayer, skills e informação
    public boolean slayerPanel = true;
    public boolean diana = true;
    public boolean slayerHelp = true;
    public boolean slayerOutline = true;
    public boolean slayerFriends = true;
    public boolean slayerCarry = true;
    public boolean slayerZombie = true;
    public boolean slayerSpider = true;
    public boolean slayerWolf = true;
    public boolean slayerEnder = true;
    public boolean slayerBlaze = true;
    public boolean slayerVampire = true;
    public boolean slayerTimers = true;
    public boolean minibosses = true;
    public boolean slayerMarks = true;
    /** Um feixe de beacon segue o boss até o primeiro golpe. */
    public boolean bossBeam = true;
    public boolean bossBornShare = true;
    public boolean bossKillShare = true;
    public boolean miniBornShare = true;
    public boolean miniKillShare = true;
    public boolean slayerAlerts = true;
    public boolean maddox;
    public boolean maddoxAuto = true;
    public boolean bossHealth = true;
    public boolean endPanel = true;
    public boolean zealotCount = true;
    /** O mesmo feixe do boss no Special Zealot. */
    public boolean zealotBeam = true;
    public boolean protectorPhase = true;
    public boolean enderNodes = true;
    /** Mostra os Ender Nodes atrás dos blocos. Só na Completa. */
    public boolean enderNodeEsp;
    public boolean enderNodeLine;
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
    /** Skeleton Master Chestplate perfeito conta como drop dos mais raros. */
    public boolean perfectDrop = true;
    public boolean dropAlert = true;
    public boolean dropReel = true;
    public boolean dropShow = true;
    public boolean dropReelChests = true;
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
    /** Responde aos NPCs sem clique: vem desligada, porque as regras não permitem automação. */
    public boolean npcTalk;
    /** O pedido é cumprido na hora, sem clique. */
    public boolean partyAuto = true;
    /** Também os que mudam o grupo, quando quem pede veio do Party Finder. */
    public boolean partyAutoStrangers;
    public boolean fullBright = true;
    public boolean noNausea = true;
    public boolean noBlindness = true;
    public boolean dungeonKeys = true;
    public boolean dungeonDoors = true;
    public boolean doorRoute = true;
    public boolean skyClock;
    public boolean searchSum = true;
    public boolean spiderRelics = true;
    public boolean enigmaSouls = true;
    public boolean npcGuide = true;
    public boolean mouseLock = true;
    public boolean lobbyFill = true;
    public boolean dianaWarp = true;
    public boolean dianaProfit = true;
    public boolean sphinxHelp = true;
    public boolean dianaMusic = true;
    public boolean signFind = true;
    /** O texto do item apontado na busca. */
    public boolean findInfo = true;
    public boolean signAmounts = true;
    /** O flipper do Bazar, o painel e os avisos das ordens, e as teclas nos menus dele. */
    public boolean bazaarFlip = true;
    /** /upgrade: o que comprar para ficar mais forte. */
    public boolean upgrades = true;
    /** 0 dano, 1 magia, 2 vida. */
    public int upgradeGoal;
    /** 0 fora, 1 dungeon, 2 Master Mode. */
    public int upgradeMode;
    /** Zero usa a bolsa. */
    public double upgradeBudget;
    public boolean orderWatch = true;
    public boolean bazaarKeys = true;
    /** Quanto usar em um flip; zero usa o que há na bolsa. */
    public double flipBudget;
    /** 0 dez minutos, 1 uma hora, 2 oito horas. */
    public int flipTurn = 1;
    public boolean flipFast;
    public boolean flipSteady = true;
    public Set<String> flipStars = new LinkedHashSet<>();
    /** A taxa que o jogo mostrou por último nos menus de venda. */
    public double bazaarTax = 0.0125;
    /** As últimas pesquisas na AH, da mais nova para a mais velha; embaixo, as do Bazar. */
    public List<String> signHistory = new ArrayList<>();
    public List<String> bazaarHistory = new ArrayList<>();
    public boolean autoGg;
    public boolean autoTip;
    public boolean dailyReward = true;
    public boolean lobbySeen = true;
    public boolean darkMode;
    /** De 1 a 80, em porcentagem. */
    public int darkness = 25;
    public boolean blockOverlay = true;
    public int skyTime = 6000;
    public boolean noHypixelTextures;
    public boolean noMobFire = true;
    public boolean noFrontCamera = true;
    /** O próprio nome em cima da cabeça na terceira pessoa. */
    public boolean ownName = false;
    /** Desligado de fábrica: a câmera passa a ver o outro lado de uma parede, e a regra do Hypixel fala disso. */
    public boolean freeCamera;
    public boolean hideDamage = true;
    public boolean hideNormalHits;
    public boolean noHurt;
    public boolean hideArmor;
    public boolean smallHand;
    /** O item na mão do jeito que está em {@link #hand}. */
    public boolean handLook;
    public HandLook hand = new HandLook();
    public boolean noBowPull;
    public boolean noWater;
    public boolean zoom = true;
    /** Quantas vezes maior, na última vez que a roda mudou. */
    public double zoomTimes = Zoom.USUAL;
    /** Desligado de fábrica: muda o que a câmera alcança, e a regra do Hypixel fala de perspectiva. */
    public boolean cameraLook;
    /** Em blocos, no F5. O normal do jogo é 4. */
    public double cameraDistance = 4;
    /** Em graus; zero é o que está nas opções do jogo, que vai de 30 a 110. */
    public int cameraFov;
    public boolean arrowSound;
    public boolean etherSound;
    /** O som do Etherwarp toca no clique, sem esperar o servidor. */
    public boolean etherEarly = true;
    public boolean secretSound;
    /** O drop raro toca o som escolhido em vez do de fábrica. */
    public boolean rngSound;
    /** Toca um som quando o Double Hook acontece. */
    public boolean doubleSound = true;
    /** A medalha e o ticket da Miria tocam o som escolhido em vez do de fábrica. */
    public boolean medalSound = true;
    public boolean monoSound;
    public Map<OwnSound, OwnSound.Pick> ownSounds = new EnumMap<>(OwnSound.class);
    /** Só os sons fora do volume normal: 0 é mudo, 2 é o dobro. */
    public Map<String, Double> soundVolumes = new LinkedHashMap<>();
    public boolean chatFilter;
    public boolean hideCombat;
    public boolean hideAutopet = true;
    public boolean hideAds;
    public boolean hideBuffs;
    public boolean hideCoop;
    public boolean hideCreatures;
    public boolean scamNotice = true;
    public boolean chatCopy = true;
    /** Do menor ao maior, em pontos de uma tela de 1080p. */
    public static final int[] CHAT_WIDE = {340, 1300};
    public static final int[] CHAT_TALL = {160, 860};
    public boolean newChat = true;
    public boolean chatPeek = true;
    public boolean chatFaces = true;
    public boolean chatRanks;
    public boolean chatMention = true;
    /** Dez mil mensagens em vez de cem, e elas continuam depois de trocar de servidor. */
    public boolean chatHistory = true;
    public boolean chatFind = true;
    public boolean translate = true;
    public boolean translateAll;
    /** O jogo em português, só com o dicionário do mod: nada sai do computador. */
    public boolean gamePt = true;
    public boolean gamePtBoard = true;
    public boolean gamePtChat = true;
    public boolean gamePtTitle = true;
    public boolean gamePtTab = true;
    /** Anota, em um arquivo daqui, o que o dicionário ainda não conhece. */
    public boolean gamePtMissing = true;
    public boolean slowSale = true;
    /** Esta manda a fala do NPC para o tradutor da internet, então nasce desligada. */
    public boolean translateNpc;
    /** O tamanho da letra do chat novo. */
    public double chatSize = 1.1;
    public int chatWide = 620;
    public int chatTall = 460;
    public boolean timestamps;
    public boolean dropShare = true;
    public boolean dropShareAuto;
    /** Manda os drops raros para o canal do Discord. Nada sai antes de o jogador ver o aviso. */
    public boolean rngPost = true;
    /** Se ele já decidiu; um não vale para sempre. */
    public boolean rngAsked;
    /** Se já viu o aviso de que ela está ligada. */
    public boolean rngNoted;
    /** O cartão do mod no perfil do Discord. Nada aparece antes de o jogador ver o aviso. */
    public boolean discordCard = true;
    public boolean discordPlace = true;
    public boolean discordButtons = true;
    /** Se já viu o aviso. */
    public boolean discordNoted;
    public boolean spookHelp = true;
    /** O texto procurado e o que mostrar no aviso; vazio mostra a mensagem. */
    public boolean chatAlert = true;
    public List<Alias> chatAlerts = new ArrayList<>();
    /** Esconde a mensagem que tem este texto. */
    public boolean chatHide = true;
    public List<Alias> chatHidden = new ArrayList<>();
    /** A palavra e o que aparece no lugar. */
    public boolean chatSwap = true;
    public boolean slangHints = true;
    public List<Alias> chatWords = new ArrayList<>();

    /** O melhor tempo de cada parte da dungeon, como "F7:blood". */
    public Map<String, Long> dungeonBests = new LinkedHashMap<>();

    /** Onde o jogador pôs cada painel. Quem não está aqui fica no lugar de fábrica. */
    public Map<String, Place> panels = new LinkedHashMap<>();
    /** O painel que cresce empurra o vizinho em vez de cobri-lo. */
    public boolean panelsApart = true;
    /** Só os painéis que o jogador ajustou. */
    public Map<String, PanelLook> looks = new LinkedHashMap<>();
    /** Os painéis que o jogador tirou da tela. A função de cada um segue ligada. */
    public Set<String> hiddenPanels = new LinkedHashSet<>();
    /** Os que não saem do lugar nem mudam de tamanho por engano. */
    public Set<String> lockedPanels = new LinkedHashSet<>();
    public boolean panelSnap = true;
    /** Os layouts guardados. O que está em uso é o que as quatro opções acima dizem, e o nome dele é {@link #layoutNow}. */
    public Map<String, Layouts.Layout> layouts = new LinkedHashMap<>();
    public String layoutNow = Layouts.GENERAL;
    /** As funções com estrela no menu. */
    public Set<String> favourites = new LinkedHashSet<>();
    /** As últimas funções ligadas ou desligadas pelo menu, da mais nova para a mais antiga. */
    public List<String> recentOptions = new ArrayList<>();
    public MapLook map = new MapLook();
    /** O F3 do pacote. */
    public boolean f3 = true;
    public boolean f3Always;
    public boolean f3Alone = true;
    public boolean f3Move = true;
    public DebugLook debug = new DebugLook().fix();
    /** Só as marcas do mundo que o jogador ajustou. */
    public Map<String, MarkStyle> marks = new LinkedHashMap<>();
    public Map<Size, Double> sizes = new EnumMap<>(Size.class);
    /** Quanto cada parte da tela aparece, de 0,2 a 1; sem nada, inteira. */
    public Map<Size, Double> fades = new EnumMap<>(Size.class);
    /** As cores do mod que o jogador trocou. */
    public Map<Tint, Integer> tints = new EnumMap<>(Tint.class);
    /** O escuro atrás das telas do mod. */
    public double menuDark = MENU_DARK;
    /** A sombra das letras por cima do jogo. */
    public double textShadow = 1;
    /** Quanto tempo os avisos ficam; 1 é o normal. */
    public double alertTime = 1;
    /** Onde os avisos começam, em relação à altura da tela. */
    public double alertHeight = ALERT_HEIGHT;
    public static final double ALERT_HEIGHT = 0.235;
    private static final PanelLook PLAIN = new PanelLook();
    public static final double MENU_DARK = 0.87;

    /** Para mudar; para só olhar, {@link #seen}. */
    public PanelLook look(String panel) { return looks.computeIfAbsent(panel, k -> new PanelLook()); }

    /** Tudo o que mostra o que está escondido na dungeon. @return como ficou */
    public boolean seeThrough() {
        boolean on = !(mobsThroughWalls && batsThroughWalls && matesThroughWalls && dungeonAhead && doorsAhead);
        mobsThroughWalls = batsThroughWalls = matesThroughWalls = dungeonAhead = doorsAhead = on;
        if (on) starredMobs = dungeonDoors = dungeonMap = dungeonKeys = true;
        return on;
    }

    public OwnSound.Pick own(OwnSound sound) { return ownSounds.computeIfAbsent(sound, k -> new OwnSound.Pick().fix(k)); }

    /** Para só olhar. */
    public MarkStyle mark(MarkStyle.Kind kind) {
        if (marks.isEmpty()) return kind.normal;
        MarkStyle own = marks.get(kind.name());
        return own == null ? usual(kind) : own;
    }

    /** Como ela fica sem um visual próprio. */
    public MarkStyle usual(MarkStyle.Kind kind) {
        MarkStyle from = kind.parent() == null ? null : marks.get(kind.parent().name());
        return from == null ? kind.normal : from;
    }

    /** Para mudar. */
    public MarkStyle markToChange(MarkStyle.Kind kind) { return marks.computeIfAbsent(kind.name(), k -> usual(kind).copy()); }

    public PanelLook seen(String panel) { return looks.getOrDefault(panel, PLAIN); }

    public double fade(Size of) { return fades.isEmpty() ? 1 : fades.getOrDefault(of, 1.0); }

    public double size(Size of) { return sizes.getOrDefault(of, 1.0); }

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
    /** Quadros por segundo com outra janela na frente. */
    public int backgroundFps = 15;
    public boolean quietBackground;
    public boolean outsideCall = true;
    /** Sem mudança no visual: já vêm ligados. */
    public boolean skipBehindWalls = true;
    public boolean stillStands = true;
    public boolean fastStart = true;
    /** O menu principal e a tela de abertura com a cara do mod. */
    public boolean ownTitle = true;
    public boolean ownLoading = true;
    public boolean ownButtons = true;
    public boolean ownChests;
    public boolean ownChestsGlass = true;
    public static final double CHEST_DARK = 0.86;
    /** O fundo, as linhas e a cor das janelas de baú. */
    public double chestDark = CHEST_DARK;
    public double chestLines = 0.5;
    /** Negativo é o preto de sempre. */
    public int chestColor = -1;
    public boolean titleJoin = true;
    public boolean updateNotice = true;
    public boolean titleSoon = true;
    public boolean lowWorld;
    public boolean tinyWorld;
    public boolean minVideo;
    public boolean noParticles;
    public boolean hideJerryRune = true;
    public boolean noAmbient;
    public boolean freezeReport = true;
    public boolean hitches = true;
    public boolean stillTextures;
    public boolean noSky;
    public boolean hideNames;
    public boolean plainPlayers;
    /** Opções de vídeo de antes do modo leve, para devolver ao desligar. */
    public Map<String, JsonElement> videoBackup = new LinkedHashMap<>();

    /** O que estava ligado quando o jogador desligou o mod inteiro, para poder voltar. */
    public List<String> turnedOff = new ArrayList<>();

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

    /** O arquivo é de quando uma chave valia por vários solvers, e a de ver mobs através da parede também marcava os Fels: quem escolheu continua com o que tinha. */
    private void old() {
        for (Solver s : Solver.values()) {
            Boolean was = s.puzzle() ? puzzles : s.menu() ? terminals : s == Solver.LIVID ? (Boolean) bossHelp : devices;
            if (was != null && !was) s.set(this, false);
        }
        felEsp |= starredMobs && mobsThroughWalls;
        puzzles = terminals = devices = null;
    }

    public SolverLook solver(Solver s) { return solvers.isEmpty() ? SolverLook.PLAIN : solvers.getOrDefault(s, SolverLook.PLAIN); }

    /** Para mudar: passa a guardar o visual deste. */
    public SolverLook solverToChange(Solver s) { return solvers.computeIfAbsent(s, k -> new SolverLook()); }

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
        config.fresh = !Files.exists(file);
        config.fill();
        return config;
    }

    public boolean firstTime() { return fresh; }

    public void firstTime(boolean yes) { fresh = yes; }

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

    /** O fundo de todos os painéis, no visual em uso. */
    public double panelBack() { return panelFrame ? panelGlass : panelBackground; }

    public void panelBack(double value) {
        if (panelFrame) panelGlass = value;
        else panelBackground = value;
    }

    private static final Set<String> SAFARI = Set.of("critterWhich", "critterPaint", "critterShow", "critterColors", "critterNames", "hotspotOrder", "shywormPath", "gazerBed", "waterForest", "waterCavern", "waterIcy", "waterHaunted", "capsuleNear",
            "capsulePath", "capsuleWidth", "doomThrow", "doomReel", "doomDelay", "doomLead", "hideyhoSpot", "hives", "hivesTicket", "miria", "miriaAlerts", "miriaBest");
    /** Uma preferência, e não uma função: desligar tudo não mexe nela. */
    private static final Set<String> TASTE = Set.of("miriaBest", "hivesTicket", "safariInstant");

    private static List<java.lang.reflect.Field> safariFields() {
        return java.util.Arrays.stream(Config.class.getFields()).filter(f -> !java.lang.reflect.Modifier.isStatic(f.getModifiers()) && !f.getName().equals("safariSince") && (f.getName().startsWith("safari") || SAFARI.contains(f.getName()))).toList();
    }

    /** As opções do Safari voltam ao que vem de fábrica; o histórico e o lugar dos painéis ficam. */
    public void restoreSafari() {
        Config usual = new Config();
        try {
            for (var f : safariFields()) f.set(this, f.get(usual));
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Desliga cada função do Safari. */
    public void quietSafari() {
        try {
            for (var f : safariFields()) if (f.getType() == boolean.class && !TASTE.contains(f.getName())) f.setBoolean(this, false);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Uma vez só: quem já usava o Safari recebe o que o original traz ligado. Quem desligou o painel principal fica como está. */
    private void likeOriginal() {
        if (safariSince >= 1) return;
        safariSince = 1;
        if (!safari) return;
        if (safariStyle != null && safariStyle.notices != null) safariStyle.quietFive();
        safariSplits = safariPaid = safariChat = safariPaintings = safariGround = true;
        safariDoneTell = safariTicketTell = safariSparkTell = true;
        safariGuard = safariAsk = true;
        if (critterPaint == 0) critterPaint = 2;
        if (critterWhich == CritterMarks.NEEDED) critterWhich = CritterMarks.NEEDED_AND_PAID;
        if (capsuleWidth == 2) capsuleWidth = 3;
    }

    void fill() {
        if (!rngAsked && !rngNoted) rngPost = true; // antes ela nascia desligada
        if (shortcuts == null) shortcuts = new ArrayList<>();
        shortcuts.removeIf(Objects::isNull);
        if (profileServer == null) profileServer = "";
        if (recentPlayers == null) recentPlayers = new ArrayList<>();
        if (turnedOff == null) turnedOff = new ArrayList<>();
        turnedOff.removeIf(Objects::isNull);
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
        fireFreezeWait = Double.isFinite(fireFreezeWait) ? Math.clamp(fireFreezeWait, 0.5, 8) : 3;
        chatSize = Double.isFinite(chatSize) ? Math.clamp(chatSize, 0.8, 2) : 1.1;
        chatWide = Math.clamp(chatWide, CHAT_WIDE[0], CHAT_WIDE[1]);
        chatTall = Math.clamp(chatTall, CHAT_TALL[0], CHAT_TALL[1]);
        panelBackground = Double.isFinite(panelBackground) ? Math.clamp(panelBackground, 0, 0.8) : 0;
        panelGlass = Double.isFinite(panelGlass) ? Math.clamp(panelGlass, 0, PanelLook.SOLID) : 0.66;
        if (!(reserve >= 0 && reserve < 1e13)) reserve = 0;
        if (!(croesusCap >= 0 && croesusCap < 1e13)) croesusCap = 0;
        if (carries == null) carries = new ArrayList<>();
        carries.removeIf(k -> k == null || !k.fix());
        if (signHistory == null) signHistory = new ArrayList<>();
        signHistory.removeIf(k -> k == null || k.isBlank());
        if (bazaarHistory == null) bazaarHistory = new ArrayList<>();
        bazaarHistory.removeIf(k -> k == null || k.isBlank());
        if (alarms == null) alarms = new ArrayList<>();
        alarms.removeIf(a -> a == null || a.text == null);
        if (priceWatches == null) priceWatches = new ArrayList<>();
        priceWatches.removeIf(w -> w == null || w.id == null || w.name == null || !(w.price > 0));
        places = SavedPlace.clean(places);
        if (hoops == null) hoops = new LinkedHashMap<>();
        hoops.values().removeIf(at -> at == null || at.length != 3);
        if (dailyTasks == null) dailyTasks = new ArrayList<>();
        dailyTasks.removeIf(k -> k == null || k.isBlank());
        if (crafts == null) crafts = new ArrayList<>();
        crafts.removeIf(g -> g == null || !g.fix());
        if (goals == null) goals = new ArrayList<>();
        goals.removeIf(g -> g == null || !g.fix());
        if (lockedSlots == null) lockedSlots = new ArrayList<>();
        LockedSlots.fix(lockedSlots);
        zoomTimes = HandLook.within(zoomTimes, Zoom.LEAST, Zoom.MOST, Zoom.USUAL);
        if (panels == null) panels = new LinkedHashMap<>();
        panels.values().removeIf(p -> p == null || !(p.scale >= 0.5 && p.scale <= 2)); // arquivo editado à mão
        panels.values().forEach(Place::fix);
        if (hiddenPanels == null) hiddenPanels = new LinkedHashSet<>();
        hiddenPanels.removeIf(Objects::isNull);
        if (lockedPanels == null) lockedPanels = new LinkedHashSet<>();
        lockedPanels.removeIf(Objects::isNull);
        if (favourites == null) favourites = new LinkedHashSet<>();
        favourites.removeIf(Objects::isNull);
        if (recentOptions == null) recentOptions = new ArrayList<>();
        recentOptions.removeIf(Objects::isNull);
        if (looks == null) looks = new LinkedHashMap<>();
        looks.values().removeIf(Objects::isNull);
        panels.forEach((id, p) -> { // antes, o tamanho era guardado junto do lugar
            if (p.scale != 1) look(id).size = p.scale;
            p.scale = 1;
        });
        looks.values().forEach(PanelLook::fix);
        Layouts.fix(this);
        map = (map == null ? new MapLook() : map).fix();
        debug = (debug == null ? new DebugLook() : debug).fix();
        hand = (hand == null ? new HandLook() : hand).fix();
        cameraDistance = HandLook.within(cameraDistance, 1, 12, 4);
        if (cameraFov != 0) cameraFov = Math.clamp(cameraFov, 30, 150);
        if (ownSounds == null) ownSounds = new EnumMap<>(OwnSound.class);
        for (OwnSound o : OwnSound.values()) own(o).fix(o);
        seaCapAt = Math.clamp(seaCapAt, 5, SeaCap.LIMIT);
        if (soundVolumes == null) soundVolumes = new LinkedHashMap<>();
        OwnSound.fixVolumes(soundVolumes);
        if (solvers == null) solvers = new EnumMap<>(Solver.class);
        solvers.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || e.getValue().fix().plain());
        if (puzzles != null || terminals != null || devices != null) old();
        if (marks == null) marks = new LinkedHashMap<>();
        marks.values().removeIf(Objects::isNull);
        for (MarkStyle.Kind k : MarkStyle.Kind.values()) if (marks.containsKey(k.name())) marks.get(k.name()).fix(k);
        if (sizes == null) sizes = new EnumMap<>(Size.class);
        sizes.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || !Double.isFinite(e.getValue()));
        sizes.replaceAll((k, v) -> Math.clamp(v, Size.LEAST, Size.MOST));
        if (fades == null) fades = new EnumMap<>(Size.class);
        fades.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || !Double.isFinite(e.getValue()));
        fades.replaceAll((k, v) -> Math.clamp(v, 0.2, 1));
        if (tints == null) tints = new EnumMap<>(Tint.class);
        tints.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null || e.getValue() < 0);
        tints.replaceAll((k, v) -> v & 0xFFFFFF);
        backgroundFps = Math.clamp(backgroundFps, 4, 60);
        grindRange = Math.clamp(grindRange, 8, 64);
        likeOriginal();
        CritterMarks.fix(this);
        if (safariStyle == null) safariStyle = new SafariStyle();
        safariStyle.fill();
        critterNames = CritterNames.fixed(critterNames);
        safariQuiet = safariQuiet == null ? SafariChat.usual() : SafariStyle.kept(SafariChat.class, safariQuiet);
        safariTicketText = SafariStyle.clean(safariTicketText, SafariStyle.TEXT);
        safariTicketBest = SafariStyle.clean(safariTicketBest, SafariStyle.TEXT);
        hotspotOrder = HotspotPlan.order(hotspotOrder);
        if (ai == null) ai = new Ai();
        ai.fill();
        if (update == null) update = new Update();
        update.fill();
        if (lastVersion == null) lastVersion = "";
        waterForest = Math.clamp(waterForest, 0, 100);
        waterCavern = Math.clamp(waterCavern, 0, 100);
        waterIcy = Math.clamp(waterIcy, 0, 100);
        waterHaunted = Math.clamp(waterHaunted, 0, 100);
        capsuleNear = HandLook.within(capsuleNear, 0.5, 6, 2);
        capsuleWidth = HandLook.within(capsuleWidth, 1, 5, 3);
        doomDelay = Math.clamp(doomDelay, 40, 200);
        fishingGoal = Math.clamp(fishingGoal, 0, 100);
        puddleWait = Math.clamp(puddleWait, 30, 55);
        doomLead = Math.clamp(doomLead, 0, 40);
        safariMode = Math.clamp(safariMode, 0, SafariRun.Mode.values().length - 1);
        menuDark = Double.isFinite(menuDark) ? Math.clamp(menuDark, 0.3, 1) : MENU_DARK;
        textShadow = PanelLook.within(textShadow, 0, 1);
        alertTime = PanelLook.within(alertTime, 0.4, 3);
        chestDark = Double.isFinite(chestDark) ? Math.clamp(chestDark, 0.2, 1) : CHEST_DARK;
        chestLines = Double.isFinite(chestLines) ? Math.clamp(chestLines, 0, 1) : 0.5;
        alertHeight = Double.isFinite(alertHeight) ? Math.clamp(alertHeight, 0.02, 0.85) : ALERT_HEIGHT;
        if (pageNames == null) pageNames = new LinkedHashMap<>();
        if (itemNames == null) itemNames = new LinkedHashMap<>();
        if (itemLooks == null) itemLooks = new LinkedHashMap<>();
        itemLooks.values().removeIf(l -> l == null || l.clean().empty());
        pageNames.values().removeIf(n -> n == null || n.isBlank());
        if (slotPairs == null) slotPairs = new LinkedHashMap<>();
        slotPairs.entrySet().removeIf(e -> e.getKey() < 5 || e.getKey() > 35 || e.getValue() == null || e.getValue() < 36 || e.getValue() > 44);
        if (dungeonBests == null) dungeonBests = new LinkedHashMap<>();
        dungeonBests.values().removeIf(b -> b == null || b <= 0);
        if (roomNotes == null) roomNotes = new LinkedHashMap<>();
        roomNotes.values().removeIf(l -> l == null || l.stream().anyMatch(n -> n == null || !n.valid()));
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
        for (int i = BUTTONS; i < mine.size() && inventory.size() < BUTTONS + OWN_BUTTONS; i++) {
            InventoryButton b = mine.get(i);
            if (b == null || b.command == null || b.command.isBlank()) continue; // criado e deixado vazio
            if (b.icon == null || b.icon.isEmpty()) b.icon = OWN_ICON;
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
