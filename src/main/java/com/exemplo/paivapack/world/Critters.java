package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.chat.PartyChat;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.FloorDrops;
import com.exemplo.paivapack.core.HideyhoName;
import com.exemplo.paivapack.core.Litterbugs;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.SafariBook;
import com.exemplo.paivapack.core.SafariList;
import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariList.Critter;
import com.exemplo.paivapack.core.SafariRun;
import com.exemplo.paivapack.core.SafariRun.Mode;
import com.exemplo.paivapack.core.SafariSites;
import com.exemplo.paivapack.core.SafariText;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.Tree;
import com.exemplo.paivapack.core.SafariStyle.Best;
import com.exemplo.paivapack.core.SafariStyle.Notice;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.FeastShow;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.player.PlayerSource;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.exemplo.paivapack.core.CritterNames;
import com.exemplo.paivapack.core.CritterMarks;
import com.exemplo.paivapack.core.DeathLoss;
import com.exemplo.paivapack.core.SafariReady;
import net.minecraft.world.item.ItemStack;
import java.util.function.Consumer;
import java.util.EnumSet;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * O Critter Safari no jogo: reconhece as criaturas, conta o que falta e mostra nos painéis. As regras estão em {@link SafariRun}. Como
 * reconhecer cada criatura foi conferido no Sparkling Mutuals (LGPL-2.1), que o tirou do Nebulune (BSD-3).
 */
public final class Critters {
    /** Criaturas que o jogo desenha com um animal comum. */
    private static final Map<String, String> ANIMALS = Map.ofEntries(Map.entry("silverfish", "Rockmite"), Map.entry("armadillo", "Scrappy"), Map.entry("sniffer", "Snoozle"), Map.entry("vex", "Gemzie"),
            Map.entry("fox", "Foxtrot"), Map.entry("bee", "Honeybug"), Map.entry("frog", "Treefrog"), Map.entry("creaking", "Woodchucker"), Map.entry("panda", "Fluffling"),
            Map.entry("cave_spider", "Areita"), Map.entry("bat", "Bloodbat"), Map.entry("endermite", "Litterbug"), Map.entry("phantom", "Solsnatcher"), Map.entry("warden", "Doomspiral"),
            Map.entry("snow_golem", "Strongarm"), Map.entry("polar_bear", "Polaris"), Map.entry("glow_squid", "Shuddersquid"), Map.entry("goat", "Billygoat"), Map.entry("dolphin", "Nozzlenose"),
            Map.entry("ravager", "Wumpa"));
    /** As que são uma cabeça parada no ar. */
    private static final Map<String, String> HEADS = Map.of("a89a76deedd42b410344100df2fa79b6eeac7e6f287745d656179368340ffade", "Flitter", "b4287b8a0a642dac535a6ee29459efd17d5cee1eb359e436bc8e7abba3da14b7", "Shyworm",
            "f4c4f8e5fce1ec2d299cb8a395792ecddc497a1d8af86faaa5e20373016c7225", "Driftling", "fc63cd0d480971a7beae5fd503e5d51658cd906330843cbad92018f5b98b4fe5", "Chuckwalla",
            "407b3c3d2c3fe259d69207a14ca5cd99713c7096ba122bb40326f3489e5d0d6c", "Gazer", "8b329e108ac28b0bec8d47b7cdce253df1db80b46052b5915d963e1bcbab0db4", "Gimmiegold",
            "9924c105aa431dabd47952dc1dddd6f751f883423f4db1487d9bacc2cfe99c7a", "Mantis Shrimp", "53de4135a3b19a2187029c86a0020e58c907c7bdd4e37b7643f120e16a0aa9ab", "Troodon");
    private static final String HIDEYHO = "3504f1f2327a5110e643bb8667082512815fa434a29ed37f4ca83bb16d2db533";
    private static final String MOUND = "5dbaab74d1acd0abe9d04abe9928725de5d4495fcb63b647228caf6944c20800";
    /** A casa do comedouro em que fica a comida. */
    private static final int FEEDER = 22;
    private static final List<String> FOOD = List.of("Bag of Seeds", "Wriggleworm", "Yogi Berry");
    private static final String COIN = "Shining Coin";
    /** A cabeça fica depois da captura; o nome some com a criatura. Daqui para longe, o nome pode só não ter chegado. */
    private static final double NAMED = 32;
    private static final double TAG = 3;
    private static final double SITE = 48;
    private static final long GEMZIE = 5_000;
    private static final long OPENING = 3_000;
    private static final long SUMMON = 60_000;
    private static final long LAST = 120_000;
    private static final long AGAIN = 60_000;
    private static final int MARK = 0xC9B8FF;
    private static final int INCENSE = 4;
    private static final int SCRAPPY = 3;

    /** Uma criatura solta. @param model é uma cabeça ou um bloco, e não um animal do jogo */
    private record Found(Entity body, String name, boolean model) { }

    private record Tag(UUID id, String name, Vec3 at) { }

    private static final FloorDrops floor = new FloorDrops();
    private static final List<Found> found = new ArrayList<>();
    private static final List<Tag> tags = new ArrayList<>();
    private static final List<Vec3> boxes = new ArrayList<>();
    private static final List<FloorDrops.Piece> pieces = new ArrayList<>();
    private static final Set<BlockPos> hit = new HashSet<>();
    private static final Set<BlockPos> hives = new HashSet<>();
    private static final Set<BlockPos> nests = new HashSet<>();
    private static final Map<BlockPos, Boolean> walls = new HashMap<>();
    private static final Set<BlockPos> mounds = new HashSet<>();
    /** Lugares de monte já vistos sem nada. */
    private static final Set<BlockPos> seenAway = new HashSet<>();
    /** Tempos já comparados com o recorde. */
    private static final Set<String> told = new HashSet<>();
    private static final Set<String> gems = new HashSet<>();
    private static final Map<String, PlayerSource.Lookup> profiles = new HashMap<>();
    private static final Map<String, Long> askedAt = new HashMap<>();
    /** Brilhantes capturadas com o grupo desde que o jogo abriu: o perfil ainda não as mostra. */
    private static final Set<String> justFound = new HashSet<>();
    private static List<Found> marked = List.of();
    /** Os recursos que ainda servem para o que falta. */
    private static Set<String> useful = Set.of();
    /** As que são só um desenho, sem corpo de bicho. */
    private static List<Found> models = List.of();
    private static List<FloorDrops.Drop> drops = List.of();
    private static final List<String> GEMS = List.of("Purple Gem", "Lime Gem", "Orange Gem");
    private static Set<String> wanted;
    private static Set<String> pretended;
    private static SafariRun run;
    private static boolean fair;
    private static boolean saw;
    private static long arrived;
    private static long ended;
    private static long summoned;
    private static long rumble;
    private static int startFood;
    /** O que já estava com o jogador quando a partida abriu, e o que está agora. */
    private static final Map<String, Integer> starting = new HashMap<>();
    private static Map<String, Integer> bagged = Map.of();
    /** O máximo de Soothing Incense que esteve com você ao mesmo tempo nesta partida. */
    private static int incense;
    private static Biome hotspot;
    private static int ticks;
    private static Consumer<String> open = page -> { };
    private static final DeathLoss death = new DeathLoss();
    private static final SafariReady ready = new SafariReady();
    /** Os golpes que cada monte já levou. */
    private static final Map<BlockPos, Integer> cracks = new HashMap<>();
    /** Quem ganhou o contorno no último quadro, e os nomes do servidor que o nosso substitui. */
    private static final Map<Entity, Integer> glowing = new java.util.IdentityHashMap<>();
    private static final Set<UUID> covered = new HashSet<>();
    private static final List<Entity> piles = new ArrayList<>();
    private static final Litterbugs bugs = new Litterbugs();
    private static final HideyhoName hideyho = new HideyhoName();
    /** Quem já foi capturado some das lembranças de quem se escondeu. */
    private static final double CLOSE = 1.5;
    private static Set<String> paid = Set.of();

    private Critters() { }

    /** Quem abre a tela do histórico. */
    public static void screen(Consumer<String> opener) { open = opener; }

    static void register() {
        Config c = PaivaPack.config();
        SafariPanels.register(c);
        Hud.add(new Panel("safaribrilho", "Sparklings por perto", "Sparklings nearby", Stack.Side.RIGHT, () -> c.safariSparkPanel, SparkleWatch::rows, () -> List.of(
                Row.of("Foxtrot", "18 m", SparkleWatch.GOLD), Row.of("Macaw", "41 m", SparkleWatch.GOLD))));
        SafariKeeper.register();
        Haunted.register();
        SafariView.register();
        SafariHints.register();
        SafariParty.register();
        SafariExtra.register();
        SkyBlock.onLeave(Critters::end);
        SkyBlock.onRead(() -> {
            boolean here = Forest.safari();
            if (here && !saw) begin(System.currentTimeMillis() - summoned > SUMMON);
            if (here) saw = true;
        });
        Entities.watch(() -> on(c) && Forest.safari(), Critters::clear, Critters::look, Critters::read);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) for (String line : Texts.plain(message).split("\n")) heard(c, line.strip()); });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> punched(level, pos));
        UseBlockCallback.EVENT.register((player, level, hand, at) -> punched(level, at.getBlockPos()));
        WorldDrawing.add(camera -> {
            draw(c);
            SparkleWatch.draw(c);
            SafariView.draw();
            if (live() && Forest.safari()) {
                Haunted.draw(c);
                SafariHints.draw(c);
                SafariExtra.draw(c);
            }
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(ClientCommands.literal("safari")
                .executes(x -> choose(Mode.values()[(mode().ordinal() + 1) % Mode.values().length]))
                .then(ClientCommands.argument("modo", StringArgumentType.word()).suggests((x, b) -> {
                    for (String s : new String[] {"unique", "full", "sparkling", t("historico", "history"), t("ajustes", "settings"), t("marcas", "marks"), t("avisos", "alerts"), t("festa", "celebration"), t("importar", "import"), t("grupo", "party")}) if (s.startsWith(b.getRemainingLowerCase())) b.suggest(s);
                    return b.buildFuture();
                }).executes(x -> {
                    if (List.of("historico", "histórico", "history", "h").contains(StringArgumentType.getString(x, "modo").toLowerCase(Locale.ROOT))) {
                        if (!c.safariBook) return 0;
                        open.accept("RUNS");
                        return 1;
                    }
                    if (List.of("importar", "import").contains(StringArgumentType.getString(x, "modo").toLowerCase(Locale.ROOT))) return load(c, "");
                    if (List.of("grupo", "party").contains(StringArgumentType.getString(x, "modo").toLowerCase(Locale.ROOT))) {
                        open.accept("GROUP");
                        return 1;
                    }
                    if (List.of("avisos", "alerts").contains(StringArgumentType.getString(x, "modo").toLowerCase(Locale.ROOT))) {
                        open.accept("NOTICES");
                        return 1;
                    }
                    if (List.of("festa", "celebration").contains(StringArgumentType.getString(x, "modo").toLowerCase(Locale.ROOT))) {
                        open.accept("FEAST");
                        return 1;
                    }
                    if (List.of("marcas", "marks").contains(StringArgumentType.getString(x, "modo").toLowerCase(Locale.ROOT))) {
                        open.accept("MARKS");
                        return 1;
                    }
                    if (List.of("ajustes", "settings").contains(StringArgumentType.getString(x, "modo").toLowerCase(Locale.ROOT))) {
                        open.accept("GENERAL");
                        return 1;
                    }
                    Mode m = read(StringArgumentType.getString(x, "modo"));
                    if (m != null) return choose(m);
                    Offer.say(t("Os modos são unique, full e sparkling.", "The modes are unique, full and sparkling."), Colors.DIM);
                    return 0;
                }).then(ClientCommands.argument("pasta", StringArgumentType.greedyString()).executes(x -> List.of("importar", "import").contains(StringArgumentType.getString(x, "modo").toLowerCase(Locale.ROOT))
                        ? load(c, StringArgumentType.getString(x, "pasta")) : 0)))));
    }

    /** Partidas antigas, dos logs desta instância ou de outra pasta: a tela mostra a prévia. */
    private static int load(Config c, String folder) {
        if (!c.safariBook) return 0;
        String plain = folder.strip().replaceAll("^\"|\"$", "");
        try {
            SafariKeeper.read(plain.isEmpty() ? List.of() : List.of(java.nio.file.Path.of(plain)));
        } catch (java.nio.file.InvalidPathException e) {
            Offer.say(t("Esse caminho não existe.", "That path does not exist."), Colors.DIM);
            return 0;
        }
        open.accept("RUNS");
        return 1;
    }

    private static boolean on(Config c) { return c.safariBook || c.safariNotices || c.safariFeast || c.safariBests || c.safariRecatch || c.safariScrappy || c.safariPaid || c.safariStartTell || c.safariDoneTell || c.safariHotspot || c.safariHotspotTell || c.safariInvite || c.safari || c.safariMissing || c.safariGoals || c.safariCaptures || c.safariSplits || c.safariMarks || c.safariEsp || c.safariSpark || c.safariSparkPanel || c.safariSparkTell || c.doomThrow || c.doomReel || c.hideyhoSpot || c.capsulePath || c.shywormPath || c.safariTries || c.safariPlaces || c.safariReady; }

    // ---- modo

    static Mode mode() { return Mode.values()[Math.clamp(PaivaPack.config().safariMode, 0, Mode.values().length - 1)]; }

    private static Mode read(String word) {
        return switch (word.toLowerCase(Locale.ROOT)) {
            case "unique", "unico", "único", "u" -> Mode.UNIQUE;
            case "full", "fullclear", "completo", "f" -> Mode.FULL;
            case "sparkling", "shiny", "brilhante", "s" -> Mode.SPARKLING;
            default -> null;
        };
    }

    private static String name(Mode m) { return switch (m) { case UNIQUE -> "Unique"; case FULL -> "Full Clear"; case SPARKLING -> "Sparkling"; }; }

    private static int choose(Mode m) {
        PaivaPack.config().safariMode = m.ordinal();
        PaivaPack.config().save();
        Offer.say("Safari: " + name(m) + ". " + switch (m) {
            case UNIQUE -> t("Uma de cada criatura.", "One of each critter.");
            case FULL -> t("Todas as que existem na partida.", "Every critter in the run.");
            case SPARKLING -> t("Olhar todas as que o grupo ainda não tem brilhantes.", "Check every one your party has not found sparkling yet.");
        }, Colors.WHITE);
        return 1;
    }

    // ---- a partida

    private static void begin(boolean counts) {
        long now = System.currentTimeMillis();
        if (live()) SafariKeeper.end(run, saw, hotspot, mode(), now); // foi de uma partida para outra sem sair do Safari
        run = new SafariRun(now);
        SafariKeeper.begin(run, now);
        SparkleWatch.begin();
        SafariParty.begin(now);
        SafariExtra.begin(counts);
        Haunted.clear();
        SafariHints.clear();
        incense = 0;
        arrived = System.currentTimeMillis();
        fair = counts;
        ended = rumble = 0;
        startFood = 0;
        starting.clear();
        bagged = Map.of();
        hotspot = null;
        marked = models = List.of();
        drops = List.of();
        floor.clear();
        for (Collection<?> all : List.of(hit, hives, nests, mounds, seenAway, gems)) all.clear();
        walls.clear();
        cracks.clear();
        ready.clear();
    }

    private static void end() {
        boolean real = saw;
        saw = false;
        if (run != null && !run.over()) {
            ended = System.currentTimeMillis();
            run.finish(ended);
            SafariKeeper.end(run, real, hotspot, mode(), ended);
        }
        marked = models = List.of();
        drops = List.of();
        Haunted.clear();
        SafariHints.clear();
    }

    static boolean playing() { return live(); }

    /** Há quanto tempo a partida corre; fora dela, tempo demais. */
    static long time() { return live() ? run.time(System.currentTimeMillis()) : Long.MAX_VALUE; }

    private static boolean live() { return run != null && !run.over(); }

    /** Aberta, ou acabada há pouco. */
    private static boolean shown() { return run != null && (!run.over() || System.currentTimeMillis() - ended < LAST); }

    private static void heard(Config c, String text) {
        long now = System.currentTimeMillis();
        if (SafariText.player(text)) {
            Biome done = SafariText.done(text);
            if (done != null && live()) {
                run.report(done, now);
                records();
            }
            return;
        }
        if (text.startsWith("Party Leader, ") && text.endsWith(" summoned you to their server.")) summoned = now;
        String who = SafariText.entered(text);
        if (who != null && who.equalsIgnoreCase(Minecraft.getInstance().getUser().getName()) && (!live() || run.time(now) > OPENING * 2)) begin(true);
        SafariText.Catch caught = SafariText.caught(text);
        if (caught != null) {
            if (!live() && now - ended > AGAIN) begin(false);
            if (live()) run.caught(caught, now);
            SafariExtra.caught(caught.critter().name(), now);
            if (caught.sparkling() && feast(c, caught)) FeastShow.start(c.safariStyle.feast, "Sparkling " + called(c, caught.critter().name()), Rarity.soft(caught.critter().tier()), false);
            if (caught.sparkling()) justFound.add(caught.critter().key());
            if (live() && !caught.own()) seenBy(c, caught, now);
            if (live() && caught.own()) {
                encounter(caught.critter().name(), now);
                int tries = run.tries(caught.critter().name());
                if (c.safariTries && tries > 1) Offer.say(caught.critter().name() + t(" na " + tries + "ª cápsula.", ": capsule number " + tries + "."), Colors.DIM);
                if (caught.critter().name().equals("Shyworm")) SafariHints.heard(text, true);
                var me = Minecraft.getInstance().player;
                if (caught.critter().name().equals("Litterbug") && me != null) bugs.caught(me.getX(), me.getZ());
            }
        }
        SafariKeeper.heard(text, live() ? caught : null);
        if (caught != null) records();
        if (!live()) return;
        Haunted.heard(c, text, body("Hideyho"));
        Entity seeker = body("Hideyho");
        hideyho.heard(text, seeker == null ? null : (Long) seeker.blockPosition().asLong());
        Biome spot = SafariText.hotspot(text);
        if (spot != null) {
            hotspot = spot;
            SafariParty.spot(spot);
        }
        if (SafariText.thrown(text)) {
            Critter thrown = SafariText.target(text);
            run.thrown(thrown);
            String target = thrown == null ? null : thrown.name();
            var player = Minecraft.getInstance().player;
            if (c.safariRecatch && target != null && player != null) found.stream().filter(f -> f.name.equals(target) && !f.body.isRemoved()).min(Comparator.comparingDouble(f -> f.body.distanceToSqr(player)))
                    .ifPresent(f -> SafariExtra.thrown(f.model ? box(f) : Entities.box(f.body), target));
        }
        SafariHints.heard(text, false);
        if (SafariText.escaped(text)) {
            run.escaped();
            SafariExtra.escaped();
        }
        var drop = SafariText.drop(text);
        if (drop != null && drop.getKey().equals(COIN)) run.coinPicked(drop.getValue());
        if (drop != null && FOOD.contains(drop.getKey())) run.foodPicked(drop.getKey(), drop.getValue());
        Boolean mound = SafariText.mound(text);
        if (mound != null) run.mound(mound);
        String bird = SafariText.bird(text);
        if (bird != null) {
            run.bird(bird);
            if (!(Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?>)) run.eaten();
        }
        int hits = SafariText.cracks(text);
        if (hits > 0) mounds.stream().min(Comparator.comparingDouble(m -> m.distToCenterSqr(Minecraft.getInstance().player.position()))).ifPresent(m -> cracks.put(m, hits));
        if (text.equals("The Wumpa has awoken.")) run.wumpaAwake();
        if (text.startsWith("A Gimmiegold appeared out of nowhere and gobbled up your ")) run.coinSpent();
        if (text.startsWith("A rumbling sound can be heard, and the door at the back of the chamber opens")) rumble = now;
        if (text.startsWith("You placed the ") && text.endsWith(" Gem on its podium!")) gems.add(text);
    }

    /** Guarda o melhor tempo de cada bioma. Só vale partida vista desde o começo, sem ter sido puxado para dentro dela. */
    private static void records() {
        if (!fair || !live()) return;
        for (Biome b : Biome.values()) {
            record("solo", b.label, run.mine(b), SafariBook.LEAST, t("sozinho", "solo"));
            record("unique", b.label, run.split(b, Mode.UNIQUE), SafariBook.LEAST, "Unique");
            record("full", b.label, run.split(b, Mode.FULL), SafariBook.LEAST, "Full Clear");
        }
        record("todas", "todas", SafariKeeper.full(), SafariBook.LEAST, t("as 37 criaturas", "all 37 critters"));
    }

    /** A Wumpa e o Doomspiral têm recorde próprio. Sozinho: as outras oito do gelo, ou os quatro incensos, foram todos seus. */
    private static void encounter(String name, long now) {
        if (!fair) return;
        boolean alone;
        if (name.equals("Doomspiral")) alone = incense >= INCENSE;
        else if (name.equals("Wumpa")) alone = Biome.ICY.critters().stream().allMatch(c -> c.name().equals("Wumpa") || run.own(c.name()) > 0);
        else return;
        record(alone ? "solo" : "duo", name, run.time(now), name.equals("Doomspiral") ? SafariBook.LEAST_DOOM : SafariBook.LEAST, alone ? t("sozinho", "solo") : "duo");
    }

    /** A Wumpa e o Doomspiral de outra pessoa do grupo: o tempo dela, com o recorde dela. */
    private static void seenBy(Config c, SafariText.Catch caught, long now) {
        String name = caught.critter().name();
        if (!fair || !name.equals("Wumpa") && !name.equals("Doomspiral")) return;
        boolean alone = name.equals("Wumpa") && run.aloneInIcy(caught.by());
        long time = run.time(now);
        String key = "safari.visto." + (alone ? "solo." : "duo.") + (name + "." + caught.by()).toLowerCase(Locale.ROOT);
        long old = Notes.book().get(key);
        if (time < (name.equals("Doomspiral") ? SafariBook.LEAST_DOOM : SafariBook.LEAST)) return;
        if (old == 0 || time < old) Notes.book().set(key, time);
        say(c, Best.of(name, alone, true), caught.by() + t(" pegou ", " caught ") + called(c, name), time, alone ? t("sozinho", "solo") : "duo", old);
    }

    private static void record(String kind, String where, Long time, long least, String words) {
        if (time == null || time < least || !told.add(arrived + kind + where)) return;
        String key = "safari.melhor." + kind + "." + where.toLowerCase(Locale.ROOT);
        long old = Notes.book().get(key);
        Config c = PaivaPack.config();
        boolean critter = SafariList.named(where) != null;
        Best type = critter ? Best.of(where, kind.equals("solo"), false) : kind.equals("solo") ? Best.UNIQUE : kind.equals("full") ? Best.FULL : Best.PARTY;
        // Sozinho, o tempo do grupo é o mesmo que o seu
        if (type != Best.PARTY || PartyChat.names().size() > 1 || kind.equals(where)) say(c, type, kind.equals(where) ? "Safari" : called(c, where), time, words, old);
        if (old > 0 && old <= time) return;
        Notes.book().set(key, time);
    }

    private static void say(Config c, Best type, String what, long time, String words, long old) {
        if (!c.safariBests || c.safariStyle.noBests.contains(type)) return;
        String end = old == 0 ? t(". Primeiro tempo guardado.", ". First time saved.") : time < old ? t(". Recorde novo, antes era ", ". New best, it was ") + c.safariStyle.clock(old) + "."
                : t(". O recorde é ", ". The best is ") + c.safariStyle.clock(old) + ".";
        Offer.say(what + t(" em ", " in ") + c.safariStyle.clock(time) + ", " + words + end, old == 0 || time < old ? Colors.READY : Colors.DIM);
    }

    /** Comemora a sua que é nova, ou todas se o jogador quiser. */
    private static boolean feast(Config c, SafariText.Catch caught) {
        if (!c.safariFeast) return false;
        if (c.safariStyle.feastAlways) return true;
        var stats = SafariKeeper.stats();
        String key = caught.critter().key();
        return caught.own() && !justFound.contains(key) && (stats == null || !stats.found().contains(caught.critter().name()));
    }

    // ---- o que está à vista

    private static void clear() {
        found.clear();
        tags.clear();
        boxes.clear();
        piles.clear();
        pieces.clear();
        SparkleWatch.clear();
    }

    private static void look(Entity e) {
        String label = e instanceof Display.TextDisplay d && d.textRenderState() != null ? Texts.plain(d.textRenderState().text()) : e.hasCustomName() ? Texts.plain(e.getCustomName()) : "";
        if (!label.isEmpty()) {
            Critter c = SafariList.named(label.strip().replaceFirst("(?i)^SPARKLING ", ""));
            if (c != null) tags.add(new Tag(e.getUUID(), c.name(), e.position()));
        }
        SparkleWatch.look(e, label, skin(e));
        String type = EntityType.getKey(e.getType()).getPath();
        String name = null;
        boolean model = false;
        if (e instanceof Display.ItemDisplay d) {
            if (d.itemRenderState() == null) return;
            var stack = d.itemRenderState().itemStack();
            if (stack.is(Items.STRING)) pieces.add(new FloorDrops.Piece(e.getId(), e.getX(), e.getY(), e.getZ()));
            String skin = Skins.of(stack);
            if (skin.equals(MOUND)) {
                boxes.add(e.position());
                piles.add(e);
            }
            name = skin.isEmpty() ? shell(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()) : HEADS.get(skin);
            model = true;
        } else if (e instanceof Display.BlockDisplay d) {
            if (d.blockRenderState() == null) return;
            name = shell(BuiltInRegistries.BLOCK.getKey(d.blockRenderState().blockState().getBlock()).getPath());
            model = true;
        } else if (e instanceof ArmorStand a) {
            name = HEADS.get(Skins.of(a.getItemBySlot(EquipmentSlot.HEAD)));
            model = true;
        } else if (type.equals("interaction")) {
            boxes.add(e.position());
            name = "Duplico";
            model = true;
        } else if (e instanceof AbstractClientPlayer p) {
            name = p != Minecraft.getInstance().player && HIDEYHO.equals(Skins.of(p.getGameProfile())) ? "Hideyho" : null;
        } else if (e instanceof TropicalFish f) {
            name = f.getPattern() == TropicalFish.Pattern.CLAYFISH && f.getBaseColor() == DyeColor.GRAY && f.getPatternColor() == DyeColor.BROWN ? "Cavernfish"
                    : f.getPattern() == TropicalFish.Pattern.SNOOPER && f.getBaseColor() == DyeColor.WHITE && f.getPatternColor() == DyeColor.WHITE ? "Tepid" : null;
        } else if (e instanceof Parrot p) {
            name = switch (p.getVariant()) { case BLUE -> "Bluebird"; case GREEN -> "Parakeet"; case RED_BLUE -> "Macaw"; default -> null; };
        } else if (e instanceof Shulker s) {
            name = s.getColor() == DyeColor.GREEN ? "Hideonfloor" : s.getColor() == DyeColor.PURPLE ? "Hideonwall" : null;
        } else {
            name = ANIMALS.get(type);
            if (type.equals("silverfish") && (e.isInvisible() || !e.getPassengers().isEmpty())) name = null;
        }
        if (name != null && e.isAlive()) found.add(new Found(e, name, model));
    }

    private static String skin(Entity e) {
        if (e instanceof Display.ItemDisplay d) return d.itemRenderState() == null ? "" : Skins.of(d.itemRenderState().itemStack());
        if (e instanceof ArmorStand a) return Skins.of(a.getItemBySlot(EquipmentSlot.HEAD));
        return e instanceof AbstractClientPlayer p ? Skins.of(p.getGameProfile()) : "";
    }

    private static String shell(String box) { return switch (box) { case "green_shulker_box" -> "Hideonfloor"; case "purple_shulker_box" -> "Hideonwall"; default -> null; }; }

    private static void read() {
        var player = Minecraft.getInstance().player;
        if (player == null || !live()) return;
        long now = System.currentTimeMillis();
        run.enter(SafariList.at(player.getX(), player.getY(), player.getZ()));
        Map<String, Set<UUID>> alive = new HashMap<>();
        Set<String> doubt = new HashSet<>();
        List<Found> real = new ArrayList<>();
        for (Found f : found) {
            if (!f.model) {
                alive.computeIfAbsent(f.name, k -> new HashSet<>()).add(f.body.getUUID());
                real.add(f);
                continue;
            }
            Tag tag = tag(f);
            if (tag != null) {
                // Uma criatura pode ter mais de um desenho: quem conta é o nome
                if (alive.computeIfAbsent(f.name, k -> new HashSet<>()).add(tag.id)) real.add(f);
            } else if (!f.name.equals("Duplico") && f.body.distanceTo(player) > NAMED) doubt.add(f.name);
        }
        run.check(PaivaPack.config().safariStyle.checks);
        run.scan(player.getX(), player.getZ(), alive, doubt, now);
        if (rumble > 0 && now - rumble > GEMZIE) run.gemziesSeen();
        if (++ticks % 5 == 0) {
            bag(player, now);
            wanted = mode() != Mode.SPARKLING && !(mode() == Mode.UNIQUE && PaivaPack.config().safariExtra) ? null : pretended != null ? pretended : lookUp(now);
            if (mode() == Mode.SPARKLING && PaivaPack.config().safariStyle.scanAll) wanted = CritterMarks.scanned(wanted);
        }
        sites(player);
        drops = floor.scan(pieces);
        records();
        SparkleWatch.read(PaivaPack.config());
        Haunted.read(PaivaPack.config(), body("Hideyho"), run.count("Hideyho") > 0, run.count("Doomspiral") > 0);
        if (tags.stream().anyMatch(g -> g.name.equals("Doomspiral"))) Haunted.named(SparkleWatch.near("Doomspiral"));
        for (Found f : real) if (f.name.equals("Shyworm")) SafariHints.read(f.body);
        bugs.pass();
        if (esp(PaivaPack.config())) for (Found f : found) if (f.name.equals("Litterbug")) bugs.seen(f.body.getUUID(), f.body.getX(), f.body.getY(), f.body.getZ(), now);
        models = real.stream().filter(f -> f.model).toList();
        Config c = PaivaPack.config();
        if (ticks % 40 == 0) paid = c.critterWhich == CritterMarks.PAID || c.critterWhich == CritterMarks.NEEDED_AND_PAID ? Set.copyOf(CritterMarks.best(SafariKeeper::worth, SafariKeeper.worth("essence"))) : Set.of();
        marked = real.stream().filter(f -> !SparkleWatch.owns(f.body) && wants(c, f.name)).toList();
        useful = c.safariPlaces ? useful() : Set.of();
        if (c.safariScrappy) SafariExtra.scrappies(c, found.stream().filter(f -> f.name.equals("Scrappy")).map(Found::body).toList(), run.here() == Biome.CAVERN ? around() : List.of(), run.count("Scrappy") >= SCRAPPY);
    }

    /** O filtro, a escolha para esta criatura, o bioma e o modo. */
    private static boolean wants(Config c, String name) {
        Critter critter = SafariList.named(name);
        return CritterMarks.shown(CritterMarks.pick(c, name), c.critterWhich, needed(critter), paid.contains(name) && !c.safariStyle.notPaid.contains(name) && !c.safariStyle.noPaid.contains(mode())) && placed(c, critter);
    }

    static boolean esp(Config c) { return Edition.FULL && c.safariEsp; }

    private static List<Integer> around() {
        List<Integer> ids = new ArrayList<>();
        for (Entity e : Minecraft.getInstance().level.entitiesForRendering()) ids.add(e.getId());
        return ids;
    }

    /** O bioma e o modo em que o jogador quer ver marcas. */
    private static boolean placed(Config c, Critter critter) {
        var style = c.safariStyle;
        return !style.skip.contains(critter.biome()) && !style.noCritters.contains(mode()) && (!style.onlyHere || run.here() == null || critter.biome() == run.here());
    }

    static Biome here() { return live() ? run.here() : null; }

    /** O que falta neste bioma, no modo de agora. */
    static List<Critter> left(Biome b) { return !live() || mode() == Mode.SPARKLING && wanted == null ? List.of() : run.missing(b, mode(), wanted); }

    static String called(Config c, String name) { return c.safariNames ? CritterNames.called(c.critterNames, name) : name; }

    static int color(Config c, Critter critter) {
        return c.critterColors.getOrDefault(critter.name(), switch (c.critterPaint) {
            case 1 -> Colors.soft(c.safariStyle.tint(critter.biome(), critter.biome().color));
            case 2 -> CritterMarks.own(critter.name());
            default -> Rarity.soft(critter.tier());
        });
    }

    private static Entity body(String name) { return found.stream().filter(f -> f.name.equals(name) && !f.body.isRemoved()).map(Found::body).findFirst().orElse(null); }

    /** O desenho de um suporte de armadura é só a cabeça: o corpo costuma estar enterrado. */
    private static AABB box(Found f) { return AABB.ofSize(f.body.position().add(0, f.body instanceof ArmorStand a ? a.getEyeHeight() - 0.05 : 0.4, 0), 0.9, 0.9, 0.9); }

    static void models(List<AABB> out) { for (Found f : models) if (!f.body.isRemoved()) out.add(box(f)); }

    private static Tag tag(Found f) {
        for (Tag g : tags) if (g.name.equals(f.name) && g.at.distanceTo(f.body.position()) <= TAG) return g;
        return null;
    }

    private static boolean needed(Critter c) {
        Mode m = mode();
        return m == Mode.SPARKLING ? wanted != null && run.missing(c.biome(), m, wanted).contains(c) : run.pending(c, m) || m == Mode.UNIQUE && run.extra(c, wanted);
    }

    private static void bag(Player player, long now) {
        Map<String, Integer> has = new HashMap<>();
        for (var stack : player.getInventory()) put(has, stack);
        put(has, player.containerMenu.getCarried()); // o que está no cursor ainda é seu
        int food = FOOD.stream().mapToInt(f -> has.getOrDefault(f, 0)).sum();
        int coins = has.getOrDefault(COIN, 0);
        int calm = has.getOrDefault("Soothing Incense", 0);
        Map<String, Integer> lost = death.read(player.isAlive(), has, now);
        if (!lost.isEmpty()) run.lost(FOOD.stream().mapToInt(f -> lost.getOrDefault(f, 0)).sum(), lost.getOrDefault(COIN, 0));
        if (now - arrived < OPENING && food > startFood) run.startFood(startFood = food);
        if (now - arrived < OPENING) for (String item : CritterMarks.DROPS.keySet()) if (has.containsKey(item)) starting.merge(item, has.get(item), Math::max);
        bagged = has;
        incense = Math.max(incense, calm);
        run.food(food);
        run.food(FOOD.stream().filter(has::containsKey).collect(Collectors.toMap(f -> f, has::get)));
        feeder();
        long lying = drops.stream().filter(d -> SafariList.at(d.x(), d.y(), d.z()) == Biome.HAUNTED && !d.name().equals("Soothing Incense")).count();
        run.coins(coins, (int) lying);
        Set<SafariReady.Thing> full = EnumSet.noneOf(SafariReady.Thing.class);
        if (run.foodFound()) full.add(SafariReady.Thing.FOOD);
        if (rumble == 0 && GEMS.stream().allMatch(g -> has.containsKey(g) || gems.contains("You placed the " + g + " on its podium!"))) full.add(SafariReady.Thing.GEMS);
        if (run.lake(mode())) full.add(SafariReady.Thing.LAKE);
        if (run.coinsFound()) full.add(SafariReady.Thing.COINS);
        if (calm >= INCENSE) full.add(SafariReady.Thing.INCENSE);
        for (SafariReady.Thing thing : ready.read(run.here(), full)) if (PaivaPack.config().safariReady) Alerts.safari(switch (thing) {
            case FOOD -> Notice.FOOD;
            case GEMS -> Notice.GEMS;
            case LAKE -> Notice.LAKE;
            case COINS -> Notice.COINS;
            case INCENSE -> Notice.INCENSE;
        }, "", Colors.READY, Map.of());
        Mode m = mode();
        Map<Biome, List<Critter>> left = new java.util.EnumMap<>(Biome.class);
        if (m != Mode.SPARKLING || wanted != null) for (Biome b : Biome.values()) left.put(b, run.missing(b, m, wanted));
        SafariExtra.read(PaivaPack.config(), run.here(), left, has, food, wanted, b -> run.split(b, m));
    }

    /** O comedouro aberto: o que está nele fica na casa do meio. */
    private static void feeder() {
        if (!(Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> s) || !s.getTitle().getString().equals("Birdfeeder") || s.getMenu().slots.size() <= FEEDER) return;
        ItemStack in = s.getMenu().getSlot(FEEDER).getItem();
        String name = in.isEmpty() ? "" : Texts.plain(in.getHoverName()).strip();
        run.feeder(FOOD.contains(name) ? name : "", FOOD.contains(name) ? in.getCount() : 0);
    }

    private static void put(Map<String, Integer> has, ItemStack stack) { if (!stack.isEmpty()) has.merge(Texts.plain(stack.getHoverName()).strip(), stack.getCount(), Integer::sum); }

    /** Ninhos, paredes e montes: lugares fixos. O que não foi visto de perto continua desconhecido. */
    private static void sites(Player player) {
        Level level = player.level();
        for (int[] s : SafariSites.NESTS) {
            BlockPos at = new BlockPos(s[0], s[1], s[2]);
            if (!level.isLoaded(at)) continue;
            if (level.getBlockState(at).is(Blocks.BEE_NEST)) {
                nests.add(at);
                hives.remove(at);
            } else if (!nests.contains(at)) hives.add(at);
        }
        boolean all = nests.size() + hives.size() == SafariSites.NESTS.length;
        run.nests(nests.size(), all ? (int) nests.stream().filter(n -> !hit.contains(n)).count() : SafariRun.UNKNOWN);
        int left = 0;
        for (int[] s : SafariSites.WALLS) {
            BlockPos at = new BlockPos(s[0], s[1], s[2]);
            if (level.isLoaded(at)) walls.put(at, !level.getBlockState(at).isAir());
            if (walls.getOrDefault(at, false)) left++;
        }
        run.walls(walls.size() < SafariSites.WALLS.length ? SafariRun.UNKNOWN : left);
        int unseen = 0;
        for (int[] s : SafariSites.MOUNDS) {
            Vec3 at = new Vec3(s[0] + 0.5, s[1], s[2] + 0.5);
            BlockPos pos = new BlockPos(s[0], s[1], s[2]);
            if (boxes.stream().anyMatch(b -> Math.abs(b.x - at.x) < 0.6 && Math.abs(b.z - at.z) < 0.6 && Math.abs(b.y - at.y) < 1.6)) {
                mounds.add(pos);
                seenAway.remove(pos);
            } else if (at.distanceTo(player.position()) <= SITE && level.isLoaded(pos)) {
                mounds.remove(pos);
                seenAway.add(pos);
            }
            if (!mounds.contains(pos) && !seenAway.contains(pos)) unseen++;
        }
        run.mounds(mounds.isEmpty() && unseen > 0 ? SafariRun.UNKNOWN : mounds.size());
    }

    private static InteractionResult punched(Level level, BlockPos pos) {
        if (level.isClientSide() && live() && Forest.safari() && level.getBlockState(pos).is(Blocks.BEE_NEST)) hit.add(pos.immutable());
        return InteractionResult.PASS;
    }

    // ---- as brilhantes do grupo

    /** As que alguém do grupo ainda não tem; nulo enquanto falta o perfil de alguém. */
    private static Set<String> lookUp(long now) {
        Set<String> people = new HashSet<>(PartyChat.names());
        people.add(Minecraft.getInstance().getUser().getName());
        profiles.keySet().retainAll(people);
        List<Set<String>> has = new ArrayList<>();
        for (String who : people) {
            var l = profiles.get(who);
            if (l == null || l.state() != PlayerSource.State.READY && l.state() != PlayerSource.State.LOADING && now - askedAt.getOrDefault(who, 0L) > AGAIN) {
                profiles.put(who, l = PlayerSource.find(who));
                askedAt.put(who, now);
            }
            has.add(l.state() != PlayerSource.State.READY || !l.member().exists() ? null
                    : l.member().list("safari.discovered_sparkling_critters").stream().map(Tree::text).collect(Collectors.toSet()));
        }
        return SafariRun.needed(has, justFound);
    }

    // ---- painéis

    static SafariRun run() { return run; }

    static Set<String> wanted() { return wanted; }

    static Biome hotspot() { return hotspot; }

    /** As gemas já postas: o nome delas. */
    static Set<String> placed() { return gems.stream().map(g -> g.substring("You placed the ".length(), g.length() - " on its podium!".length())).collect(Collectors.toSet()); }

    /** A câmara das Gemzies já abriu. */
    static boolean chamber() { return rumble != 0; }

    static int loose(String bird) { return (int) found.stream().filter(f -> f.name.equals(bird) && !f.body.isRemoved()).count(); }

    /** Trouxe de fora algo que se usa neste bioma e ainda não usou. @param left o que ainda falta nele */
    static boolean unused(Biome b, Set<String> left) {
        for (var e : starting.entrySet()) if (Math.min(e.getValue(), bagged.getOrDefault(e.getKey(), 0)) > 0)
            for (String use : CritterMarks.DROPS.getOrDefault(e.getKey(), List.of())) if (left.contains(use) && SafariList.named(use).biome() == b) return true;
        return false;
    }

    /** O que falta agora, para o grupo; nulo fora de uma partida. */
    static String left() {
        if (!live() || run.here() == null || mode() == Mode.SPARKLING && wanted == null) return null;
        List<Critter> left = run.missing(run.here(), mode(), wanted);
        return run.here().label + ": " + (left.isEmpty() ? t("completo", "done") : left.stream().map(Critter::name).collect(Collectors.joining(", ")));
    }

    // ---- marcas

    /** O contorno em volta do corpo desta, ou nulo. */
    static Integer glow(Entity e) { return !Edition.FULL || glowing.isEmpty() && !SparkleWatch.any() || !live() || !Forest.safari() ? null : SparkleWatch.owns(e) ? SparkleWatch.glow(e) : glowing.get(e); }

    /** Verdadeiro se o nome que o servidor escreveu sai, por já haver um nosso. */
    public static boolean covers(Entity e) { return !covered.isEmpty() && covered.contains(e.getUUID()); }

    /** O nosso nome entra no lugar do que o servidor escreveu para esta criatura. */
    static void cover(Config c, String name, Entity body) {
        if (c.safariStyle.server()) return;
        covered.add(body.getUUID());
        for (Tag g : tags) if (g.name.equals(name) && g.at.distanceTo(body.position()) <= TAG) covered.add(g.id);
    }

    private static void draw(Config c) {
        glowing.clear();
        covered.clear();
        if (!live() || !Forest.safari() || !Hud.visible()) return;
        boolean esp = esp(c);
        if (c.safariPlaces) places(c, esp);
        if (!c.safariMarks && !esp) return;
        var style = c.safariStyle;
        for (Found f : marked) {
            if (f.body.isRemoved()) continue;
            boolean glows = !style.noGlow.contains(f.name), framed = style.boxed.contains(f.name) || glows && !Edition.FULL;
            if (!glows && !framed) continue;
            AABB box = f.model ? box(f) : Entities.box(f.body);
            Double lifted = !esp ? null : f.name.equals("Litterbug") ? bugs.lifted(f.body.getUUID()) : f.name.equals("Shyworm") ? SafariHints.lifted(f.body) : null;
            if (lifted != null) box = box.move(0, lifted - f.body.getY(), 0);
            if (!esp && !Entities.sees(box.getCenter())) continue;
            Critter critter = SafariList.named(f.name);
            var food = f.name.equals("Scrappy") ? SafariExtra.food(c, f.body) : null;
            Integer meal = food == null || c.critterColors.containsKey(f.name) ? null : CritterMarks.foodColor(food);
            int color = meal != null ? meal : color(c, critter);
            if (glows && Edition.FULL) {
                glowing.put(f.body, color);
                // Os outros desenhos da mesma criatura
                if (f.model) for (Found g : found) if (g.model && g.name.equals(f.name) && g.body.distanceTo(f.body) <= CLOSE) glowing.put(g.body, color);
            }
            if (framed || lifted != null && f.name.equals("Shyworm")) frame(box, color, esp);
            String end = f.name.equals("Hideyho") ? hideyho.suffix(f.body.blockPosition().asLong()) : "";
            if (style.nameless.contains(f.name) || end == null) continue;
            if (style.marker()) {
                String name = food != null ? food.label() : c.safariNames ? style.label(critter, called(c, f.name), run.triesNow(f.name)) + end : f.name + end;
                Draw.tag(Kind.CRITTER, above(box, 0.4), name, c.safariNames && meal == null ? style.nameColor(critter, color, run.count(f.name) > 0) : color, false, 1);
            }
            cover(c, f.name, f.body);
        }
        if (esp) hidden(c);
    }

    private static void frame(AABB box, int color, boolean esp) {
        if (esp) Draw.through(Kind.CRITTER, box, color);
        else Draw.visible(Kind.CRITTER, box, color);
    }

    private static Vec3 above(AABB box, double up) { return new Vec3(box.getCenter().x, box.maxY + up, box.getCenter().z); }

    /** Quem se escondeu: quanto falta para sair e, fora do alcance, onde foi visto. */
    private static void hidden(Config c) {
        var style = c.safariStyle;
        long now = System.currentTimeMillis();
        boolean left = (!style.noGlow.contains("Litterbug") || style.boxed.contains("Litterbug")) && wants(c, "Litterbug");
        if (left) for (Litterbugs.Spot s : bugs.spots(now)) {
            AABB box = new AABB(s.x() - 0.4, s.y(), s.z() - 0.4, s.x() + 0.4, s.y() + 0.8, s.z() + 0.4);
            if (s.away() && style.boxed.contains("Litterbug")) frame(box, color(c, SafariList.named("Litterbug")), true);
            Draw.tag(Kind.CRITTER, above(box, 0.2), s.text(), s.color(), false, 1);
        }
        if (mode() == Mode.SPARKLING || style.noGlow.contains("Shyworm") && !style.boxed.contains("Shyworm") || !wants(c, "Shyworm")) return;
        int color = color(c, SafariList.named("Shyworm"));
        Set<UUID> here = new HashSet<>();
        for (Found f : found) if (f.name.equals("Shyworm")) {
            here.add(f.body.getUUID());
            var timer = SafariHints.timer(f.body, now);
            Double lifted = SafariHints.lifted(f.body);
            if (timer != null) Draw.tag(Kind.CRITTER, above(Entities.box(f.body).move(0, lifted == null ? 0 : lifted - f.body.getY(), 0), 0.2), timer.getKey(), timer.getValue(), false, 1);
        }
        for (double[] at : SafariHints.away(here)) {
            AABB box = new AABB(at[0] - 0.3, at[1] + 1.35, at[2] - 0.3, at[0] + 0.3, at[1] + 1.95, at[2] + 0.3);
            if (style.boxed.contains("Shyworm")) frame(box, color, true);
            Draw.tag(Kind.CRITTER, above(box, 0.2), called(c, "Shyworm") + t(" (visto aqui)", " (last seen)"), color, false, 1);
        }
    }

    /** O recurso some daqui assim que deixa de servir para o que falta, ou é usado. */
    private static Set<String> useful() {
        Config c = PaivaPack.config();
        if (run.here() == null) return Set.of();
        Set<String> left = mode() == Mode.SPARKLING && wanted == null ? Set.of() : run.missing(run.here(), mode(), wanted).stream().map(Critter::name).collect(Collectors.toSet());
        if (mode() == Mode.UNIQUE) for (Critter x : run.here().critters()) if (run.extra(x, wanted)) left.add(x.name());
        Set<String> all = new HashSet<>();
        for (String place : CritterMarks.PLACES) {
            if (place.equals("floor")) continue;
            Set<String> uses = switch (place) {
                case "nest" -> Set.of("Honeybug");
                case "wall" -> Set.of("Snoozle");
                default -> Set.of("Rockmite");
            };
            boolean needed = uses.stream().anyMatch(left::contains), pays = uses.stream().anyMatch(paid::contains);
            if (CritterMarks.shown(CritterMarks.pick(c, place), c.critterWhich, needed, pays)) all.add(place);
        }
        if (c.safariStyle.noDrops.contains(mode())) return all;
        CritterMarks.DROPS.forEach((item, uses) -> {
            int own = c.critterShow.getOrDefault(item, c.critterShow.getOrDefault("floor", CritterMarks.FILTER));
            if (CritterMarks.shown(own, c.critterWhich, uses.stream().anyMatch(left::contains), uses.stream().anyMatch(paid::contains))) all.add(item);
        });
        if (all.stream().anyMatch(CritterMarks.DROPS::containsKey)) all.add("floor");
        if (CritterMarks.pick(c, CritterMarks.REWARD) == CritterMarks.ALWAYS) all.add(CritterMarks.REWARD);
        return all;
    }

    private static void places(Config c, boolean esp) {
        Level level = Minecraft.getInstance().level;
        if (useful.contains("nest")) for (int[] s : SafariSites.NESTS) {
            BlockPos at = new BlockPos(s[0], s[1], s[2]);
            if (hit.contains(at) || hives.contains(at)) continue;
            boolean loaded = level.isLoaded(at);
            if (loaded && nests.contains(at)) place(c, esp, "nest", at, t("Ninho", "Nest"), true);
            else if (!loaded && esp) place(at, 0xAAAAAA, t("Ninho (carregar a área)", "Nest (load area)"), true);
        }
        if (useful.contains("wall")) walls.forEach((at, there) -> { if (there) place(c, esp, "wall", at, t("Parede do Snoozle", "Snoozle wall"), true); });
        if (useful.contains("mound")) {
            boolean glow = Edition.FULL && c.safariStyle.moundGlow;
            if (glow) for (Entity e : piles) if (!e.isRemoved() && (esp || Entities.sees(e.position().add(0, 0.5, 0)))) glowing.put(e, c.critterColors.getOrDefault("mound", CritterMarks.placeColor("mound")));
            for (BlockPos at : mounds) {
                int hits = cracks.getOrDefault(at, 0);
                place(c, esp, "mound", at, c.safariStyle.pity ? hits + "/5" : "", !glow);
            }
        }
        if (c.floorDrops) for (FloorDrops.Drop d : drops) {
            String kind = d.name().isEmpty() ? CritterMarks.REWARD : d.name();
            if (!useful.contains(kind) || CritterMarks.local(kind) && SafariList.at(d.x(), d.y(), d.z()) != run.here()) continue;
            double high = Math.floor(d.y()) + 1;
            if (!esp && !Entities.sees(new Vec3(d.x(), high + 0.2, d.z()))) continue;
            int color = c.critterColors.getOrDefault(kind, c.critterColors.getOrDefault("floor", CritterMarks.dropColor(kind)));
            Draw.flat(Kind.SAFARI_PLACE, Math.floor(d.x()), Math.floor(d.z()), Math.floor(d.x()) + 1, Math.floor(d.z()) + 1, high, color, esp);
            Draw.tag(Kind.SAFARI_PLACE, new Vec3(d.x(), d.y() + 1.2, d.z()), d.name().isEmpty() ? "XP / Essence / Shard" : d.name(), color, false, d.name().isEmpty() ? 0.75 : 1);
        }
    }

    private static void place(Config c, boolean esp, String place, BlockPos at, String name, boolean box) {
        if (!esp && !Entities.sees(at)) return;
        int color = c.critterColors.getOrDefault(place, CritterMarks.placeColor(place));
        AABB block = new AABB(at).inflate(0.005);
        if (box && esp) Draw.through(Kind.SAFARI_PLACE, block, color);
        else if (box) Draw.visible(Kind.SAFARI_PLACE, block, color);
        if (!name.isEmpty()) Draw.tag(Kind.SAFARI_PLACE, above(block, 0.4), name, color, false, 1);
    }

    private static void place(BlockPos at, int color, String name, boolean box) {
        if (box) Draw.through(Kind.SAFARI_PLACE, new AABB(at).inflate(0.005), color);
        Draw.tag(Kind.SAFARI_PLACE, above(new AABB(at), 0.4), name, color, false, 1);
    }

    /** Para os testes: a cor do contorno de cada um que brilha agora, em ordem. */
    public static List<String> glows() { return glowing.entrySet().stream().filter(e -> !e.getKey().isRemoved()).map(e -> EntityType.getKey(e.getKey().getType()).getPath() + "=" + String.format(Locale.ROOT, "%06X", e.getValue())).sorted().toList(); }

    /** Para os testes: os recursos que estão marcados. */
    public static Set<String> usefulNow() { return useful; }

    /** Para os testes: as marcas que estão valendo. */
    public static List<String> marked() { return marked.stream().map(Found::name).sorted().toList(); }

    /** Para os testes: no Sparkling, o que o grupo ainda não tem, sem buscar perfil nenhum. */
    public static void pretend(Set<String> missing) { pretended = missing; }
}
