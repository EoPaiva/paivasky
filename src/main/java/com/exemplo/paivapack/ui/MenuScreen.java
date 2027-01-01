package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Alias;
import com.exemplo.paivapack.core.Aliases;
import com.exemplo.paivapack.core.Commands;
import com.exemplo.paivapack.core.Commands.Command;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Doubles;
import com.exemplo.paivapack.core.Finder;
import com.exemplo.paivapack.core.Input;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.InventoryButton;
import com.exemplo.paivapack.core.PlayStyle;
import com.exemplo.paivapack.core.Shortcut;
import com.exemplo.paivapack.core.Shortcuts;
import com.exemplo.paivapack.core.Solver;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.HudEditor;
import com.exemplo.paivapack.hud.MarksScreen;
import com.exemplo.paivapack.hud.PanelOwners;
import com.exemplo.paivapack.inventory.Icons;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Kit.Glyph;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** O menu do mod: as páginas à esquerda, as funções no meio e tudo sobre a escolhida à direita. A organização e o teclado vêm do sb-ui-kit (MIT, SB Mod Menu). */
public final class MenuScreen extends KitScreen {
    /** Uma linha do meio: um assunto, uma função ou um comando. */
    private record Row(String head, String icon, Object item) {
        float height() { return item == null ? 21 : 31; }
    }

    private static final Object ALL = "all";
    private static final Object FAVOURITES = "favourites";
    private static final Object DOUBLES = "doubles";
    /** De cada função que outro mod instalado também tem, os nomes deles. */
    private static final Map<String, String> TWICE = Doubles.all(FabricLoader.getInstance()::isModLoaded);
    private static final int SEARCH_LIMIT = 40;
    private static final int TEXT_LIMIT = 200;
    private static final int RECENT = 5;
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("paivapack", "icon.png");
    private static final int LOGO_DOTS = 32;
    private static final int UNDO = 50;
    /** A prévia de um painel não passa desta altura. */
    private static final float PREVIEW = 120;
    private static final String VERSION = FabricLoader.getInstance().getModContainer("paivapack").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
    /** Arrastar muda um número a cada quadro, mas o arquivo só é gravado depois que tudo para. */
    private static final long SAVE_AFTER = 600;
    private static final Pattern COMMAND = Pattern.compile("(?<![\\w/])/([\\p{L}\\d]+)");
    private static final String[] KEY_PRESETS = {"/warp garden", "/warp hub", "/pets", "/armor", "/storage", "/ec", "/bz"};
    private static final String[] ALIAS_PRESETS = {"/g = /warp garden", "/h = /warp hub", "/d = /warp dungeon_hub"};

    /** Todas, as favoritas ou uma página. Fica como estava até o jogo fechar. */
    private static Object view = ALL;
    /** O estilo aberto dentro de Dungeon, ou nulo para todas as funções. */
    private static PlayStyle style;
    /** 0 mostra todas da página, 1 só as ligadas e 2 só as desligadas. */
    private static int only;
    /** A função ou o comando que está à direita, ou nulo. */
    private static Object selected;

    /** As funções que têm uma marca só delas na tela de marcas. */
    private static final Map<String, Kind> MARKS = marks(Map.ofEntries(
            Map.entry(Kind.STAR, "starredMobs"),
            Map.entry(Kind.FEL, "felEsp"),
            Map.entry(Kind.SKELETON_MASTER, "grindMode"),
            Map.entry(Kind.BLOOD_MOB, "bloodCamp"),
            Map.entry(Kind.BAT, "batsThroughWalls"),
            Map.entry(Kind.MATE, "matesThroughWalls"),
            Map.entry(Kind.KEY, "dungeonKeys"),
            Map.entry(Kind.WITHER_DOOR, "dungeonDoors"),
            Map.entry(Kind.ROUTE, "secretRoute"),
            Map.entry(Kind.DRAGON, "dragonAreas"),
            Map.entry(Kind.DRAGON_LINE, "dragonLine"),
            Map.entry(Kind.DRAGON_TIME, "dragonTimers"),
            Map.entry(Kind.GATE, "gateMark"),
            Map.entry(Kind.CLICKED, "clickedSecrets"),
            Map.entry(Kind.DUNGEON_PLACE, "relics rejoinTimer"),
            Map.entry(Kind.BEST_ORE, "bestBlock"),
            Map.entry(Kind.NEAR_ORE, "bestBlockNear"),
            Map.entry(Kind.NODE, "enderNodes enderNodeEsp"),
            Map.entry(Kind.NODE_LINE, "enderNodeLine"),
            Map.entry(Kind.CAPSULE, "capsulePath"),
            Map.entry(Kind.CORPSE, "mineshaft shaftEsp"),
            Map.entry(Kind.MINE_PLACE, "hollows hollowsMarks mineEvents tunnels commissionPlaces metalDetector robotParts titanium breadcrumbs chestLock miningMobs"),
            Map.entry(Kind.WAY, "mineRoute shaftLine npcGuide mineEventRoute"),
            Map.entry(Kind.BLOCK, "blockOverlay"),
            Map.entry(Kind.AIM, "etherwarp"),
            Map.entry(Kind.WAND, "wandPreview"),
            Map.entry(Kind.RACE, "raceGuide"),
            Map.entry(Kind.GHOST, "roomGhost"),
            Map.entry(Kind.BEAM, "mageBeam"),
            Map.entry(Kind.SLAYER, "slayerHelp slayerZombie slayerSpider slayerWolf slayerEnder slayerBlaze slayerVampire slayerOutline minibosses arachne"),
            Map.entry(Kind.BOSS, "bossBeam"),
            Map.entry(Kind.ZEALOT, "zealotBeam"),
            Map.entry(Kind.END, "protectorPhase zealotCount"),
            Map.entry(Kind.KUUDRA, "kuudra kuudraSpots kuudraBuild kuudraMissing"),
            Map.entry(Kind.RIFT, "riftMobs effigies berberis splatterHearts livingCave motesOrbs agaricus timite"),
            Map.entry(Kind.HUNT, "huntMobs lasso floorDrops"),
            Map.entry(Kind.HIVE, "hives hivesTicket"),
            Map.entry(Kind.FISHING, "lilypads sulphurRange"),
            Map.entry(Kind.FARM, "greenhouse barnHelp pestLoot"),
            Map.entry(Kind.PEST, "pestMarks pestEsp"),
            Map.entry(Kind.PEST_LINE, "pestLines"),
            Map.entry(Kind.FOREST, "sweepLogs forestPlants"),
            Map.entry(Kind.OTHER_LINE, "forestPuzzles"),
            Map.entry(Kind.DIANA, "diana"),
            Map.entry(Kind.FINDS, "fairySouls enigmaSouls spiderRelics eggHunt"),
            Map.entry(Kind.GAMES, "dojo carnival"),
            Map.entry(Kind.GYRO, "gyro"),
            Map.entry(Kind.HOTSPOT, "hotspots"),
            Map.entry(Kind.LOOT_RANGE, "lootRange"),
            Map.entry(Kind.TRAPPER, "trapper"),
            Map.entry(Kind.WAYPOINT, "coords"),
            Map.entry(Kind.ALERT, "dropAlert"),
            Map.entry(Kind.DROP, "dropShow"),
            Map.entry(Kind.PLACE_TITLE, "placeTitle"),
            Map.entry(Kind.HEALTH, "vitalBars"),
            Map.entry(Kind.LOW_HEALTH, "lowHealth"),
            Map.entry(Kind.COLD, "coldScreen"),
            Map.entry(Kind.TAB, "cleanTab"),
            Map.entry(Kind.FOUND_SLOT, "search"),
            Map.entry(Kind.LOCKED_SLOT, "slotLocks"),
            Map.entry(Kind.BOUND_SLOT, "slotBinds"),
            Map.entry(Kind.RARITY_SLOT, "rarity"),
            Map.entry(Kind.COOLDOWN_SLOT, "cooldowns"),
            Map.entry(Kind.OFFER_BADGE, "shardSell")));

    private static Map<String, Kind> marks(Map<Kind, String> of) {
        Map<String, Kind> all = new java.util.HashMap<>();
        of.forEach((kind, options) -> { for (String o : options.split(" ")) all.put(o, kind); });
        return Map.copyOf(all);
    }

    private final Config config = PaivaPack.config();
    private final SolverSettings solverLook = new SolverSettings(this, this::changed);
    private final Commands commands = new Commands(Notes.book());
    private final Set<Command> off = new HashSet<>();
    private final Input search = new Input("", SEARCH_LIMIT);
    private final Scroller listScroll = new Scroller();
    private final Scroller detailScroll = new Scroller();
    private final Scroller railScroll = new Scroller();
    private final Deque<Map<String, Boolean>> undo = new ArrayDeque<>();
    private Finder<Feature> finder;
    private String finderFor = "";
    private List<Row> rows = List.of();
    private float[] offsets = {0};
    private Object rowsFor;
    private float listHeight = 200;
    private long touched;
    /** Quantas estão ligadas e quantas existem em cada página, contadas só quando algo muda. */
    private Map<Object, int[]> counts = Map.of();
    /** Onde está a marca da página aberta, na coluna da esquerda. */
    private float mark = Float.NaN;
    private Shortcut capturing;
    private final Map<String, Float> previews = new HashMap<>();
    private float railTop;
    private int button;
    private boolean resetArmed;

    public MenuScreen() { super("PaivaSky", null); }

    public static void openKeysNext() {
        view = Category.KEYS;
        selected = named("keys");
    }

    /** O menu já com a pesquisa feita. */
    public static MenuScreen looking(String text) {
        MenuScreen menu = new MenuScreen();
        menu.search.type(text);
        selected = null;
        return menu;
    }

    /** O menu já nesta função. */
    static MenuScreen on(String option) {
        MenuScreen menu = new MenuScreen();
        Feature f = named(option);
        view = f.category();
        style = null;
        only = 0;
        menu.select(f, false);
        return menu;
    }

    private static Feature named(String option) { return Feature.all().stream().filter(f -> f.option().equals(option)).findFirst().orElseThrow(); }

    @Override
    protected void init() {
        known();
        rowsFor = null;
        count();
        PanelOwners.learn(Feature.all().stream().filter(OptionCopy::shared).map(Feature::option).toList());
        if (selected != null) reveal();
    }

    /** Quais comandos do mod estão com a função desligada. */
    private void known() {
        off.clear();
        for (Command c : Commands.all()) if (KeyCommands.off(c)) off.add(c);
    }

    private void count() {
        counts = new HashMap<>();
        for (Feature f : Feature.all()) {
            if (f.option().isEmpty()) continue;
            for (Object where : new Object[] {ALL, f.category(), config.favourites.contains(f.option()) ? FAVOURITES : null, TWICE.containsKey(f.option()) ? DOUBLES : null}) {
                if (where == null) continue;
                int[] n = counts.computeIfAbsent(where, w -> new int[2]);
                if (f.on()) n[0]++;
                n[1]++;
            }
        }
    }

    // ---- o que a lista mostra

    private String query() { return search.text().strip(); }

    /** As linhas só mudam quando a pergunta muda, então nada some debaixo do mouse. */
    private void refresh() {
        Object question = List.of(view, query(), Words.english(), style() == null ? "" : style(), only, view == FAVOURITES ? config.favourites.size() : 0);
        if (question.equals(rowsFor)) return;
        rowsFor = question;
        rows = query().isEmpty() ? page() : found();
        offsets = new float[rows.size() + 1];
        for (int i = 0; i < rows.size(); i++) offsets[i + 1] = offsets[i] + rows.get(i).height();
        if (selected == null && (view != ALL || !query().isEmpty())) selected = rows.stream().map(Row::item).filter(i -> i != null).findFirst().orElse(null);
    }

    private PlayStyle style() { return view == Category.DUNGEON && query().isEmpty() ? style : null; }

    private static Row row(Object item) { return new Row(null, null, item); }

    private static List<Row> page() {
        List<Row> page = new ArrayList<>();
        if (view == Category.COMMANDS) {
            List<Command> most = new Commands(Notes.book()).favorites(5);
            if (!most.isEmpty()) page.add(new Row(t("Mais usados", "Most used"), null, null));
            for (Command c : most) page.add(row(c));
            var groups = new ArrayList<>(List.of(Commands.Group.values()));
            groups.addFirst(groups.removeLast()); // os do mod primeiro
            for (var g : groups) {
                page.add(new Row(Commands.name(g), null, null));
                for (Command c : Commands.all()) if (c.group() == g) page.add(row(c));
            }
        } else if (view == ALL) {
            for (Category c : pages()) {
                if (c == Category.COMMANDS) continue;
                List<Feature> here = Feature.all().stream().filter(f -> f.category() == c && fits(f)).toList();
                if (!here.isEmpty()) page.add(new Row(c.label(), c.icon, null));
                for (Feature f : here) page.add(row(f));
            }
        } else if (view == FAVOURITES) {
            for (Feature f : Feature.all()) if (PaivaPack.config().favourites.contains(f.option()) && fits(f)) page.add(row(f));
        } else if (view == DOUBLES) {
            for (Feature f : Feature.all()) if (TWICE.containsKey(f.option()) && fits(f)) page.add(row(f));
        } else if (view == Category.SOLVERS) {
            String head = "";
            for (Feature f : Feature.all()) {
                if (f.category() != view || !fits(f)) continue;
                Solver s = Solver.named(f.option());
                String now = s == null ? t("Ajuda dos solvers", "Solver extras") : s.group();
                if (!now.equals(head)) page.add(new Row(head = now, null, null));
                page.add(row(f));
            }
        } else {
            List<Feature> all = view == Category.DUNGEON && style != null ? Feature.of(style) : Feature.all().stream().filter(f -> f.category() == view).toList();
            for (Feature f : all) if (fits(f)) page.add(row(f));
        }
        return page;
    }

    private static boolean fits(Feature f) { return only == 0 || !f.option().isEmpty() && f.on() == (only == 1); }

    static Finder<Feature> finder(Config config) {
        return new Finder<>(Feature.all().stream().map(f -> new Finder.Doc<>(f, f.name(), List.of(f.portuguese(), f.english(), f.option(), switch (f.option()) { case "keepCursor" -> "No Cursor Reset"; case "freeCamera", "cameraLook", "noFrontCamera" -> "Camera Helper"; default -> f.option(); }), f.detailPt() + " " + f.detailEn(),
                Knob.of(f.option(), config).stream().map(Knob::label).toList(), List.of(f.category().label()), f::on)).toList());
    }

    private List<Row> found() {
        if (finder == null || !finderFor.equals(config.language + Words.english())) {
            finderFor = config.language + Words.english();
            finder = finder(config);
        }
        List<Feature> features = finder.search(query());
        List<Command> uses = commands.search(query());
        List<Row> found = new ArrayList<>();
        if (!features.isEmpty()) found.add(new Row(features.size() == 1 ? t("1 função", "1 feature") : features.size() + t(" funções", " features"), null, null));
        for (Feature f : features) found.add(row(f));
        if (!uses.isEmpty()) found.add(new Row(uses.size() == 1 ? t("1 comando", "1 command") : uses.size() + t(" comandos", " commands"), null, null));
        for (Command c : uses) found.add(row(c));
        return found;
    }

    private static List<Category> pages() {
        return Arrays.stream(Category.values()).filter(c -> c == Category.COMMANDS || Feature.all().stream().anyMatch(f -> f.category() == c)).toList();
    }

    // ---- mudar algo

    private Map<String, Boolean> states() {
        Map<String, Boolean> all = new LinkedHashMap<>();
        for (Feature f : Feature.all()) if (!f.option().isEmpty()) all.put(f.option(), f.on());
        return all;
    }

    /** Toda troca passa por aqui: guarda como estava para o Ctrl+Z e quem mudou por último. */
    private void change(Runnable act) {
        Map<String, Boolean> before = states();
        act.run();
        Map<String, Boolean> after = states();
        before.entrySet().removeIf(e -> e.getValue().equals(after.get(e.getKey())));
        if (!before.isEmpty()) {
            undo.push(before);
            if (undo.size() > UNDO) undo.removeLast();
            if (before.size() <= RECENT) for (String o : before.keySet()) {
                config.recentOptions.remove(o);
                config.recentOptions.addFirst(o);
            }
            while (config.recentOptions.size() > RECENT) config.recentOptions.removeLast();
        }
        changed();
    }

    private void changed() {
        touched = System.currentTimeMillis();
        count();
        known();
        Hud.touch();
    }

    /** Só os solvers: o que segura um clique ou fala na party continua como estava. O visual de cada um também. */
    private void solvers(boolean on) { change(() -> { for (Solver v : Solver.values()) v.set(config, on); }); }

    private void toggle(Feature f) { change(() -> f.set(!f.on())); }

    private void undo() {
        if (undo.isEmpty()) {
            toast(t("Nada para desfazer", "Nothing to undo"));
            return;
        }
        Map<String, Boolean> back = undo.pop();
        back.forEach((o, was) -> named(o).set(was));
        changed();
        String first = named(back.keySet().iterator().next()).name();
        toast(back.size() == 1 ? t("Desfeito: ", "Undone: ") + first : t("Desfeito: ", "Undone: ") + back.size() + t(" funções", " features"));
    }

    private void favourite(Feature f) {
        if (!config.favourites.remove(f.option())) config.favourites.add(f.option());
        count();
        touched = System.currentTimeMillis();
    }

    private void use(Command c) {
        if (KeyCommands.off(c)) {
            toast(t("Ligue a função dele nas opções. Pesquise pelo nome.", "Turn its feature on in the options. Search for its name."));
            return;
        }
        commands.used(c);
        onClose();
        KeyCommands.use(c);
    }

    // ---- andar pelo menu

    private void show(Object next) {
        search.selectAll();
        search.type("");
        view = next;
        style = null;
        only = 0;
        select(null, false);
        listScroll.jump(0);
        focus = "search";
    }

    private void select(Object item, boolean reveal) {
        if (item == null || !item.equals(selected)) {
            selected = item;
            capturing = null;
            resetArmed = false;
            edit = null;
            detailScroll.jump(0);
        }
        if (reveal) reveal();
    }

    private void reveal() {
        refresh();
        for (int i = 0; i < rows.size(); i++) {
            if (!selected.equals(rows.get(i).item)) continue;
            listScroll.room(offsets[rows.size()]);
            // o nome do assunto continua à vista com a primeira linha dele
            listScroll.reveal(i > 0 && rows.get(i - 1).item == null ? offsets[i - 1] : offsets[i], offsets[i + 1], listHeight);
            return;
        }
    }

    private void queried() {
        listScroll.jump(0);
        select(null, false);
        refresh();
    }

    private void move(int by) {
        keyboard = true;
        refresh();
        List<Object> all = rows.stream().map(Row::item).filter(i -> i != null).toList();
        if (all.isEmpty()) return;
        int now = all.indexOf(selected);
        select(all.get(now < 0 ? 0 : Math.clamp(now + by, 0, all.size() - 1)), true);
    }

    // ---- desenho

    @Override
    protected void paint() {
        refresh();
        k.box(0, 0, w, h, Kit.SCRIM);
        float margin = h < 360 ? 8 : 16;
        float wide = Math.min(w - margin * 2, 800), tall = Math.min(h - margin * 2, 470);
        float x = (float) Math.floor((w - wide) / 2);
        float y = (float) Math.floor((h - tall) / 2) + (1 - ease("open", 1, 0)) * 8;
        k.window(x, y, wide, tall, Kit.GLASS, 1);
        float rail = 128;
        float cx = x + rail, cw = wide - rail;
        header(cx, y, cw);
        float top = y + 42, room = tall - 49;
        float detail = (float) Math.floor(Math.clamp(cw * 0.48F, 230, 330));
        float listTop = top, listWide = cw - detail - 8;
        if (query().isEmpty() && view != Category.COMMANDS) listTop += banner(cx + 4, top, listWide - 6);
        if (view == Category.DUNGEON && query().isEmpty()) {
            styles(cx + 4, listTop, listWide - 6);
            listTop += 23;
        }
        if (view == Category.SOLVERS && query().isEmpty()) {
            boolean all = Arrays.stream(Solver.values()).allMatch(v -> v.on(config)), none = Arrays.stream(Solver.values()).noneMatch(v -> v.on(config));
            float at = cx + 14;
            if (!all) at += button("solvers:on", t("Ligar todos", "Enable all"), at, listTop, listWide, Zone.LIST, Tone.QUIET, () -> solvers(true)) + 5;
            if (!none) button("solvers:off", t("Desligar todos", "Disable all"), at, listTop, listWide, Zone.LIST, Tone.QUIET, () -> solvers(false));
            listTop += 23;
        }
        listHeight = top + room - listTop;
        list(cx + 4, listTop, listWide, listHeight);
        k.plate(cx + cw - detail, top, detail - 7, room, Kit.RECESS);
        detail(cx + cw - detail, top, detail - 7, room);
        rail(x, y, rail, tall);
        toastBar(cx, y + tall, cw);
        if (touched == 0 || System.currentTimeMillis() - touched < SAVE_AFTER) return;
        touched = 0;
        config.save();
    }

    /** O alto da página: o nome, quanto dela está ligado e o que a lista mostra. @return a altura */
    private float banner(float x, float y, float w) {
        boolean wide = w >= 280;
        int[] n = counts.getOrDefault(view, new int[2]);
        String name = view instanceof Category c ? c.label() : view == ALL ? t("Todas as funções", "All features") : view == DOUBLES ? t("Repetidas em outro mod", "Also in another mod") : t("Favoritas", "Favourites");
        String[] names = {t("Todas", "All"), t("Ligadas", "On"), t("Desligadas", "Off")};
        float choose = wide ? 150 : w - 10;
        String said = n[0] + t(" de ", " of ") + n[1] + (wide ? t(" ligadas", " on") : "");
        float side = wide ? choose : k.width(said, 8, false);
        k.label(name, x + 10, y + 2, w - side - 24, Kit.TEXT, 12.5F, true);
        if (wide) k.text(said, x + 10, y + 18.5F, Kit.FAINT, 8, false);
        else k.text(said, x + w - side, y + 5, Kit.FAINT, 8, false);
        chooser(new String[] {"show:all", "show:on", "show:off"}, names, only, -1, wide ? x + w - choose : x + 10, wide ? y + 6 : y + 19, choose, Zone.LIST, i -> {
            only = i;
            if (view != ALL) select(null, false);
            listScroll.jump(0);
        });
        float tall = wide ? 32 : 41;
        k.track(x + 10, y + tall, w - 10, ease("banner", n[1] == 0 ? 0 : n[0] / (float) n[1]), false, false);
        return tall + 9;
    }

    private void header(float x, float y, float w) {
        boolean wide = w >= 460;
        String pick = t("Apontar na tela", "Point on screen");
        float pickW = wide ? k.width(pick, 8.5F, false) + 30 : 24;
        float langW = 44;
        float fieldX = x + 8, fieldY = y + 10, fieldW = w - 15 - pickW - langW - 12;
        boolean typing = edit == null && (focus.equals("search") || focus.equals("list"));
        long all = Feature.all().stream().filter(f -> !f.option().isEmpty()).count();
        field("search", search, typing, t("Buscar em ", "Search ") + all + t(" funções", " features"), fieldX, fieldY, fieldW, 24, 24, search.text().isEmpty() ? 8 : 24, 10, Zone.SEARCH, false, () -> focus = "search");
        k.glyph(Glyph.SEARCH, fieldX + 13, fieldY + 12, typing ? Kit.ACCENT : Kit.FAINT);
        if (!search.text().isEmpty()) {
            boolean over = hit("search:clear", fieldX + fieldW - 20, fieldY + 4, 16, 16, null, this::clear);
            k.glyph(Glyph.CROSS, fieldX + fieldW - 12, fieldY + 12, over ? Kit.TEXT : Kit.FAINT);
        }
        float pickX = fieldX + fieldW + 6;
        float glow = ease("pick:hover", hit("pick", pickX, fieldY, pickW, 24, Zone.TOP, () -> minecraft.gui.setScreen(new PickScreen(this))) ? 1 : 0);
        k.plate(pickX, fieldY, pickW, 24, Kit.mix(Kit.CONTROL, Kit.CONTROL_HOVER, glow));
        k.glyph(Glyph.AIM, pickX + 12, fieldY + 12, Kit.mix(Kit.SOFT, Kit.ACCENT, glow));
        if (wide) k.text(pick, pickX + 22, fieldY + 7.75F, Kit.TEXT, 8.5F, false);
        ring("pick", pickX, fieldY, pickW, 24);
        float langX = pickX + pickW + 6;
        k.plate(langX, fieldY, langW, 24, Kit.FIELD);
        for (String code : new String[] {"pt", "en"}) {
            boolean here = Words.english() == code.equals("en");
            float at = code.equals("pt") ? langX : langX + langW / 2;
            boolean over = hit("lang:" + code, at, fieldY, langW / 2, 24, Zone.TOP, () -> language(code));
            if (here) k.plate(at + 2, fieldY + 2, langW / 2 - 4, 20, Kit.CONTROL_HOVER);
            String name = code.toUpperCase(Locale.ROOT);
            k.text(name, at + (langW / 2 - k.width(name, 8, here)) / 2, fieldY + 8, here || over ? Kit.TEXT : Kit.SOFT, 8, here);
            ring("lang:" + code, at + 2, fieldY + 2, langW / 2 - 4, 20);
        }
    }

    private void language(String code) {
        config.language = code;
        Words.use(code, minecraft.options.languageCode);
        changed();
    }

    private void clear() {
        search.selectAll();
        search.type("");
        queried();
    }

    private void rail(float x, float y, float w, float h) {
        k.box(x + w - k.block(), y + 10, k.block(), h - 20, Kit.LINE);
        float logo = picture(LOGO, x + 11, y + 11, 16, LOGO_DOTS) + 17;
        k.label("PaivaSky", x + logo, y + 12, w - logo - 6, Kit.TEXT, 10.5F, true);
        k.label(VERSION, x + logo, y + 24, w - logo - 6, Kit.FAINT, 7, false);
        // A marca da página aberta corre até a nova
        if (!Float.isNaN(mark) && query().isEmpty()) {
            float at = ease("mark", mark);
            k.plate(x + 5, y + at, w - 10, 16, Kit.SELECTED);
            k.plate(x + 5, y + at + 4, 2, 8, Kit.ACCENT);
        }
        railTop = y;
        float cy = y + 40;
        entry("all", t("Todas as funções", "All features"), ALL, "nether_star", x + 5, cy, w - 10, 21, 8.5F, () -> show(ALL));
        cy += 17;
        entry("favourites", t("Favoritas", "Favourites"), FAVOURITES, null, x + 5, cy, w - 10, 21, 8.5F, () -> show(FAVOURITES));
        k.glyph(Glyph.STAR, x + 17, cy + 8, Kit.GOLD);
        if (!TWICE.isEmpty()) {
            cy += 17;
            entry("doubles", t("Repetidas", "Doubled"), DOUBLES, "repeater", x + 5, cy, w - 10, 21, 8.5F, () -> show(DOUBLES));
        }
        cy += 22;
        k.box(x + 12, cy - 3, w - 24, k.block(), Kit.LINE);

        float foot = y + h - 97;
        float room = foot - 4 - cy;
        List<Category> pages = pages();
        // Baixo demais para uma coluna: viram duas, só com o nome
        int columns = room >= pages.size() * 14.5F ? 1 : 2;
        int each = (pages.size() + columns - 1) / columns;
        float pitch = Math.clamp(room / each, 14, 17);
        scrolling("rail", railScroll, x, cy, w - k.block(), room, Kit.GLASS, top -> {
            float left = x + (columns == 1 ? 5 : 8);
            float spare = 0;
            for (int n = 0; n < columns && columns > 1; n++) spare += widest(pages, n, each);
            spare = (w - 10 - spare) / columns;
            for (int n = 0; n < columns; n++) {
                float wide = columns == 1 ? w - 10 : widest(pages, n, each) + spare;
                for (int i = n * each; i < Math.min(pages.size(), (n + 1) * each); i++) {
                    Category c = pages.get(i);
                    entry("tab:" + c.name(), c.label(), c, columns == 1 ? c.icon : null, left, top + (i - n * each) * pitch, wide, columns == 1 ? 21 : 4, columns == 1 ? 8.5F : 8, () -> show(c));
                }
                left += wide;
            }
            return each * pitch;
        });

        k.box(x + 12, foot - 2, w - 24, k.block(), Kit.LINE);
        entry("move", t("Editar painéis", "Edit panels"), null, "brush", x + 5, foot + 2, w - 10, 21, 8.5F, () -> minecraft.gui.setScreen(new HudEditor(this)));
        entry("marks", t("Cores e linhas", "Colors and lines"), null, "compass", x + 5, foot + 19, w - 10, 21, 8.5F, () -> minecraft.gui.setScreen(new MarksScreen(this)));
        entry("config", t("Importar e exportar", "Import and export"), null, "paper", x + 5, foot + 36, w - 10, 21, 8.5F, () -> minecraft.gui.setScreen(new ConfigScreen(this)));
        entry("mods", "Mods", null, "knowledge_book", x + 5, foot + 53, w - 10, 21, 8.5F, () -> minecraft.gui.setScreen(new ModsScreen(this)));
        String join = t("Entrar no Discord", "Join the Discord");
        button("community", join, x + (w - buttonWidth(join, Tone.PRIMARY)) / 2, foot + 73, w - 17, Zone.RAIL, Tone.PRIMARY, () -> net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(this, com.exemplo.paivapack.core.DiscordCard.INVITE));
    }

    private float widest(List<Category> pages, int column, int each) {
        float most = 0;
        for (int i = column * each; i < Math.min(pages.size(), (column + 1) * each); i++) most = Math.max(most, k.width(pages.get(i).label(), 8, false));
        return most + 6;
    }

    private void entry(String id, String name, Object what, String icon, float x, float y, float w, float indent, float size, Runnable open) {
        boolean active = what != null && query().isEmpty() && view == what;
        boolean over = hit(id, x, y, w, 16, Zone.RAIL, open);
        boolean column = indent >= 21; // com duas colunas, a marca não corre
        k.plate(x, y, w, 16, Kit.faded(Kit.SELECTED, ease("rail:" + id, active && !column ? 1 : over && !active ? 0.45F : 0)));
        if (active) mark = column ? y - railTop : Float.NaN;
        if (active && !column) k.plate(x, y + 4, 2, 8, Kit.ACCENT);
        int[] n = what == null || what == ALL || !column ? null : counts.get(what);
        String said = n == null ? "" : n[0] + "/" + n[1];
        float side = n == null ? 0 : k.width(said, 7, false) + 6;
        if (n != null) k.text(said, x + w - side, y + 4.5F, active ? Kit.SOFT : Kit.faded(Kit.FAINT, 0.8F), 7, false);
        if (icon != null) item(Icons.get(icon), x + 12, y + 8, 11);
        k.label(name, x + indent, y + 8 - size / 2, w - indent - side - 1, active || over ? Kit.TEXT : Kit.SOFT, size, false);
        ring(id, x + 2, y + 2, w - 4, 12);
    }

    /** Os estilos de jogo da dungeon. O dourado é o que está em uso. */
    private void styles(float x, float y, float w) {
        PlayStyle[] all = PlayStyle.values();
        String[] ids = new String[all.length + 1], names = new String[all.length + 1];
        ids[0] = "style:all";
        names[0] = t("Tudo", "All");
        for (int i = 0; i < all.length; i++) {
            ids[i + 1] = "style:" + all[i].name();
            names[i + 1] = all[i].label;
        }
        PlayStyle used = PlayStyle.of(config);
        chooser(ids, names, style == null ? 0 : style.ordinal() + 1, used == null ? -1 : used.ordinal() + 1, x, y, w, Zone.LIST, i -> {
            style = i == 0 ? null : all[i - 1];
            select(null, false);
            listScroll.jump(0);
        });
    }

    private void list(float x, float y, float w, float h) {
        if (rows.isEmpty()) {
            boolean searching = !query().isEmpty();
            float used = k.paragraph(searching ? t("Nada com \"", "Nothing for \"") + query() + "\"" : only == 1 ? t("Nenhuma ligada aqui", "None on here") : only == 2 ? t("Nenhuma desligada aqui", "None off here") : t("Nenhuma favorita ainda", "No favourites yet"), x + 12, y + 20, w - 24, Kit.TEXT, 11, true);
            k.paragraph(searching ? t("Tente uma palavra só, como pesca ou mapa.", "Try a single word, like fishing or map.")
                    : only > 0 ? t("Escolha Todas para ver a página inteira.", "Pick All to see the whole page.") : t("Passe o mouse em uma função e clique na estrela ao lado do nome.", "Hover a feature and click the star next to its name."), x + 12, y + 24 + used, w - 24, Kit.SOFT, 8.5F, false);
            return;
        }
        hit("list", x, y, w, h, Zone.LIST, () -> { });
        scrolling("list", listScroll, x, y, w, h, Kit.GLASS, top -> {
            // Só o que está à vista é desenhado: centenas de linhas custam o mesmo que vinte
            int i = Arrays.binarySearch(offsets, y - top);
            for (i = Math.max(0, i < 0 ? -i - 2 : i); i < rows.size() && top + offsets[i] < y + h; i++) {
                Row r = rows.get(i);
                float at = top + offsets[i];
                if (r.item instanceof Feature f) feature(f, x, at, w - 6);
                else if (r.item instanceof Command c) command(c, x, at, w - 6);
                else {
                    if (r.icon != null) item(Icons.get(r.icon), x + 15, at + 12, 11);
                    float left = r.icon == null ? 10 : 24;
                    k.label(r.head.toUpperCase(Locale.ROOT), x + left, at + 8.25F, w - left - 10, Kit.SOFT, 7.5F, true);
                }
            }
            return offsets[rows.size()] + 4;
        });
    }

    /** @return se o mouse está em cima */
    private boolean ground(String id, Object item, float x, float y, float w) {
        boolean active = item.equals(selected);
        boolean over = hit(id, x, y, w, 30, null, () -> {
            select(item, false);
            focus = "list";
        });
        k.plate(x, y, w, 30, Kit.faded(Kit.SELECTED, ease(id, active ? 1 : over ? 0.55F : 0)));
        if (active) k.plate(x, y + 9, 2, 12, Kit.ACCENT);
        if (active && keyboard && (focus.equals("list") || focus.equals("search"))) k.border(x, y, w, 30, Kit.ACCENT);
        return over;
    }

    private void feature(Feature f, float x, float y, float w) {
        boolean over = ground("row:" + f.option(), f, x, y, w);
        String twice = f.on() ? TWICE.getOrDefault(f.option(), "") : "";
        String said = k.fit(twice, w * 0.3F, 8, false);
        float side = twice.isEmpty() ? 0 : k.width(said, 8, false) + 8;
        if (side > 0) k.text(said, x + w - 28 - side, y + 11, Kit.WARN, 8, false);
        float room = w - 48 - side;
        String name = k.fit(f.name(), room - 12, 9.5F, false);
        k.text(name, x + 10, y + 5.5F, Kit.TEXT, 9.5F, false);
        boolean starred = config.favourites.contains(f.option());
        if ((starred || over) && starrable(f)) star("star:" + f.option(), f, starred, x + 13 + k.width(name, 9.5F, false), y + 3, null);
        k.label(f.detail(), x + 10, y + 18, room, Kit.FAINT, 8, false);
        toggle("feature:" + f.option(), x + w - 28, y + 9.5F, f.on(), null, () -> toggle(f));
    }

    private static boolean starrable(Feature f) { return !f.option().isEmpty() && f.option().indexOf(':') < 0; }

    private void star(String id, Feature f, boolean starred, float x, float y, Zone zone) {
        boolean over = hit(id, x, y, 12, 13, zone, () -> favourite(f));
        k.glyph(Glyph.STAR, x + 6, y + 7, starred ? Kit.GOLD : over ? Kit.SOFT : Kit.faded(Kit.FAINT, 0.6F));
        ring(id, x, y, 12, 13);
    }

    private void command(Command c, float x, float y, float w) {
        ground("line:" + c.line().strip(), c, x, y, w);
        boolean closed = off.contains(c);
        String run = t("Usar", "Use");
        float side = buttonWidth(run, Tone.QUIET);
        float room = w - side - 28;
        String line = k.fit("/" + c.line(), room, 9.5F, false);
        float end = x + 10 + k.text(line, x + 10, y + 5.5F, closed ? Kit.FAINT : Kit.TEXT, 9.5F, false);
        String hint = Commands.hint(c);
        if (!hint.isEmpty() && x + 10 + room - end > 24) k.label(hint, end + 1, y + 6, x + 10 + room - end, Kit.FAINT, 8.5F, false);
        k.label(closed ? t("Desligado: ", "Off: ") + c.what() : c.what(), x + 10, y + 18, room, Kit.FAINT, 8, false);
        button("command:" + c.line().strip() + (c.line().endsWith(" ") ? "+" : ""), run, x + w - side - 8, y + 7.5F, side, null, Tone.QUIET, () -> use(c));
    }

    // ---- à direita

    private void detail(float x, float y, float w, float h) {
        float[] top = {0};
        scrolling("detail", detailScroll, x, y, w, h, Kit.PANE, at -> {
            top[0] = at;
            float left = x + 11, room = w - 22;
            float end = selected instanceof Feature f ? about(f, left, at + 11, room) : selected instanceof Command c ? about(c, left, at + 11, room) : view == ALL ? overview(left, at + 13, room) : at;
            return end - at + 10;
        });
        follow(detailScroll, top[0], h, Zone.DETAIL);
    }

    private float heading(String text, float x, float y, float w) {
        k.label(text.toUpperCase(Locale.ROOT), x, y, w, Kit.FAINT, 7, true);
        return y + 13;
    }

    /** Nada escolhido: quanto está ligado, o que mudou por último e o que dá para fazer com tudo de uma vez. */
    private float overview(float x, float y, float w) {
        List<Feature> all = Feature.all().stream().filter(f -> !f.option().isEmpty()).toList();
        k.label(t("Clique em uma função para ver tudo sobre ela", "Click a feature to see everything about it"), x, y, w, Kit.SOFT, 8.5F, false);
        y += 22;
        List<Feature> recent = config.recentOptions.stream().map(o -> all.stream().filter(f -> f.option().equals(o)).findFirst().orElse(null)).filter(f -> f != null).toList();
        if (!recent.isEmpty()) {
            if (!undo.isEmpty()) {
                String back = t("Desfazer", "Undo");
                float wide = buttonWidth(back, Tone.LINK);
                button("undo", back, x + w - wide, y - 4, wide, Zone.DETAIL, Tone.LINK, this::undo);
            }
            y = heading(t("Mudou por último", "Changed last"), x, y, w - 50);
            for (Feature f : recent) {
                String id = "recent:" + f.option();
                String said = f.on() ? t("ligada", "on") : t("desligada", "off");
                if (hit(id, x - 4, y, w + 8, 16, Zone.DETAIL, () -> select(f, true))) k.plate(x - 4, y, w + 8, 16, Kit.SELECTED);
                float side = k.width(said, 8, false);
                k.label(f.name(), x, y + 3.75F, w - side - 8, Kit.TEXT, 8.5F, false);
                k.text(said, x + w - side, y + 4, f.on() ? Kit.ACCENT : Kit.FAINT, 8, false);
                ring(id, x - 4, y, w + 8, 16);
                y += 16;
            }
            y += 10;
        }
        y = heading(t("O mod inteiro", "The whole mod"), x, y, w);
        float at = x;
        if (Feature.anyOn()) at += button("alloff", t("Desligar tudo", "Turn everything off"), at, y, w, Zone.DETAIL, Tone.QUIET, () -> change(() -> Feature.allOff(config))) + 5;
        if (!config.turnedOff.isEmpty()) {
            String back = t("Voltar como estava", "Restore what was on");
            if (at > x && at + buttonWidth(back, Tone.QUIET) > x + w) {
                at = x;
                y += 19;
            }
            button("allback", back, at, y, w, Zone.DETAIL, Tone.QUIET, () -> change(() -> Feature.allBack(config)));
        }
        y += 27;
        y = heading(t("No teclado", "On the keyboard"), x, y, w);
        String[][] keys = {{"Tab", t("passa pelas áreas", "goes through the areas")}, {"Shift Enter", t("liga e desliga", "turns on and off")}, {"Ctrl Z", t("desfaz", "undoes")}, {"Ctrl F", t("busca", "searches")}};
        for (String[] key : keys) {
            float wide = k.width(key[0], 7.5F, false) + 8;
            k.border(x, y, wide, 12, Kit.EDGE);
            k.text(key[0], x + 4, y + 2.25F, Kit.SOFT, 7.5F, false);
            k.label(key[1], x + wide + 6, y + 2, w - wide - 6, Kit.FAINT, 8, false);
            y += 16;
        }
        return y;
    }

    /** O desenho da página, o nome e onde fica. @return onde o resto começa */
    private float title(String name, String path, String icon, float x, float y, float w, float side) {
        k.plate(x, y, 24, 24, Kit.SELECTED);
        item(Icons.get(icon), x + 12, y + 12, 15);
        float tall = k.paragraph(name, x + 31, y, w - 31 - side, Kit.TEXT, 12.5F, true);
        k.label(path, x + 31, y + tall, w - 31 - side, Kit.FAINT, 7.5F, false);
        return y + Math.max(24, tall + 10) + 9;
    }

    private float about(Feature f, float x, float y, float w) {
        if (starrable(f)) star("d:star", f, config.favourites.contains(f.option()), x + w - 13, y, Zone.DETAIL);
        PlayStyle in = style();
        y = title(f.name(), f.category().label() + (in == null ? "" : " › " + in.label), f.category().icon, x, y, w, 18);
        y += k.paragraph(f.detail(), x, y, w, Kit.SOFT, 8.5F, false) + 9;
        card("d:switch", f.on() ? t("Ligada", "On") : t("Desligada", "Off"), f.on(), x, y, w, () -> toggle(f));
        y += 29;
        if (f.on() && TWICE.containsKey(f.option())) y += k.paragraph(t("Também existe em: ", "Also in: ") + TWICE.get(f.option()) + t(". Se estiver ligada lá, deixe em um só.", ". If it is on there, keep only one."), x, y, w, Kit.WARN, 8, false) + 6;
        for (PanelOwners.Owned p : PanelOwners.of(f.option())) y = panel(p, f.on(), x, y, w);
        y = screens(f, x, y, w);
        if (f.on() && com.exemplo.paivapack.hud.Preview.has(f.option()) && minecraft.level != null) {
            button("d:preview", t("Ver uma prévia", "See a preview"), x, y, w, Zone.DETAIL, Tone.QUIET, () -> {
                onClose();
                minecraft.gui.setScreen(null);
                com.exemplo.paivapack.hud.Preview.play(f.option());
            });
            y += 23;
        }
        Solver solver = Solver.named(f.option());
        if (solver != null && !solver.ownMark()) y = solverLook.draw(solver, x, heading(t("Visual só deste solver", "Look of this solver only"), x, rule(x, y, w) + 1, w) + 2, w);
        Kind kind = MARKS.get(f.option());
        if (kind != null) {
            button("d:mark", t("Cor, linha e tamanho", "Color, line and size"), x, y, w, Zone.DETAIL, Tone.QUIET, () -> minecraft.gui.setScreen(new MarksScreen(this, kind)));
            y += 23;
        }
        List<Knob> knobs = Knob.of(f.option(), config);
        if (!knobs.isEmpty()) y = rule(x, y, w);
        for (int i = 0; i < knobs.size(); i++) {
            Knob n = knobs.get(i);
            y += slider("d:knob:" + i, n.label(), n.least(), n.most(), n.step(), n.get().getAsDouble(), n.show(), x, y, w, v -> {
                if (v == n.get().getAsDouble()) return;
                n.set().accept(v);
                changed();
            }) + 7;
        }
        return switch (f.option()) {
            case "keys" -> keyRows(x, rule(x, y, w), w);
            case "aliasesOn" -> aliasRows(x, rule(x, y, w), w);
            case "buttons" -> buttons(x, rule(x, y, w), w);
            case "chatHide" -> wordRows(config.chatHidden, t("texto", "text"), null, x, rule(x, y, w), w);
            case "chatAlert" -> wordRows(config.chatAlerts, t("texto", "text"), t("o que mostrar", "what to show"), x, rule(x, y, w), w);
            case "chatSwap" -> wordRows(config.chatWords, t("palavra", "word"), t("o que aparece no lugar", "what shows instead"), x, rule(x, y, w), w);
            default -> y;
        };
    }

    private float rule(float x, float y, float w) {
        k.box(x, y + 2, w, k.block(), Kit.LINE);
        return y + 11;
    }

    private void card(String id, String text, boolean on, float x, float y, float w, Runnable act) {
        k.plate(x, y, w, 23, Kit.CONTROL);
        k.label(text, x + 9, y + 7.25F, w - 44, Kit.TEXT, 8.5F, false);
        toggle(id, x + w - 28, y + 6, on, Zone.DETAIL, act);
    }

    /** O painel desta função: como ele fica no jogo, aparecer ou não na tela, e ajustar o visual dele. */
    private float panel(PanelOwners.Owned p, boolean on, float x, float y, float w) {
        y = heading(t("No jogo fica assim", "This is how it looks"), x, y + 3, w);
        float u = k.unit();
        // A moldura vem antes do desenho e usa a altura do quadro anterior
        float tall = previews.getOrDefault(p.id(), 0F);
        if (tall > 0) k.plate(x, y, w, tall + 12, Kit.FIELD);
        tall = p.picture(k.ink, Math.round((x + 8) * u), Math.round((y + 6) * u), Math.round((w - 16) * u), Math.round(PREVIEW * u)) / u;
        previews.put(p.id(), tall);
        if (tall > 0) for (var m : p.marks()) item(m.stack(), (m.x() + m.size() / 2) / u, (m.y() + m.size() / 2) / u, m.size() / u);
        y += tall > 0 ? tall + 18 : 0;
        if (!on) return y;
        card("d:panel:" + p.id(), t("Painel na tela: ", "Panel on screen: ") + p.name(), p.shown(), x, y, w, () -> {
            p.show(!p.shown());
            touched = System.currentTimeMillis();
        });
        button("d:adjust:" + p.id(), t("Ajustar painel", "Adjust panel"), x, y + 27, w, Zone.DETAIL, Tone.QUIET, () -> minecraft.gui.setScreen(new HudEditor(this, p.id())));
        return y + 50;
    }

    /** As telas do mod que a descrição cita, a um clique. */
    private float screens(Feature f, float x, float y, float w) {
        float at = x;
        Set<Command> said = new java.util.LinkedHashSet<>();
        COMMAND.matcher(f.detail()).results().map(m -> Commands.named(m.group(1))).filter(c -> c != null && c.group() == Commands.Group.MOD).forEach(said::add);
        for (Command c : said) {
            String text = t("Abrir /", "Open /") + c.line().strip();
            float wide = buttonWidth(text, Tone.QUIET);
            if (at > x && at + wide > x + w) {
                at = x;
                y += 19;
            }
            at += button("d:open:" + c.line().strip(), text, at, y, w, Zone.DETAIL, Tone.QUIET, () -> use(c)) + 5;
        }
        return said.isEmpty() ? y : y + 23;
    }

    private float about(Command c, float x, float y, float w) {
        y = title("/" + c.line().strip(), t("Comandos", "Commands") + " › " + Commands.name(c.group()), Category.COMMANDS.icon, x, y, w, 0);
        y += k.paragraph(c.what(), x, y, w, Kit.SOFT, 8.5F, false) + 6;
        String hint = Commands.hint(c);
        if (!hint.isEmpty()) y += k.paragraph(t("Falta completar: ", "You complete: ") + hint, x, y, w, Kit.SOFT, 8.5F, false) + 6;
        if (!c.need().isEmpty()) y += k.paragraph(c.need(), x, y, w, Kit.SOFT, 8.5F, false) + 6;
        if (c.cookie()) y += k.paragraph(t("Precisa do Booster Cookie ativo.", "Needs an active Booster Cookie."), x, y, w, Kit.SOFT, 8.5F, false) + 6;
        if (off.contains(c)) y += k.paragraph(t("A função dele está desligada.", "Its feature is off."), x, y, w, Kit.WARN, 8.5F, false) + 6;
        button("d:use", c.how() == Commands.How.RUN ? t("Usar agora", "Use now") : t("Abrir no chat", "Open in chat"), x, y + 2, w, Zone.DETAIL, Tone.PRIMARY, () -> use(c));
        return y + 20;
    }

    // ---- teclas, comandos curtos e palavras do chat

    private void cross(String id, float x, float y, Runnable act) {
        boolean over = hit(id, x, y, 15, 15, Zone.DETAIL, () -> {
            edit = null;
            act.run();
            changed();
        });
        k.glyph(Glyph.CROSS, x + 7.5F, y + 7.5F, over ? Kit.WARN : Kit.FAINT);
        ring(id, x, y, 15, 15);
    }

    private float keyRows(float x, float y, float w) {
        boolean wrong = false;
        for (Shortcut s : List.copyOf(config.shortcuts)) {
            int n = config.shortcuts.indexOf(s);
            boolean wait = s == capturing;
            boolean twice = !wait && Shortcuts.duplicated(config.shortcuts, s);
            wrong |= twice;
            float side = Math.min(82, w * 0.38F);
            boolean over = hit("key:" + n, x, y, side, 15, Zone.DETAIL, () -> {
                capturing = s;
                edit = null; // a letra apertada não pode cair em um campo de texto
            });
            k.plate(x, y, side, 15, wait ? Kit.ACCENT : over ? Kit.CONTROL_HOVER : Kit.CONTROL);
            if (twice) k.border(x, y, side, 15, Kit.WARN);
            String text = k.fit(wait ? t("Aperte a tecla", "Press the key") : keyName(s), side - 8, 8, wait);
            k.text(text, x + (side - k.width(text, 8, wait)) / 2, y + 3.5F, wait ? Kit.ON_ACCENT : s.key.isEmpty() ? Kit.FAINT : Kit.TEXT, 8, wait);
            ring("key:" + n, x, y, side, 15);
            field(n == 0 ? "command" : "command:" + n, s.command, t("/comando", "/command"), x + side + 5, y, w - side - 22, Zone.DETAIL, false, TEXT_LIMIT, v -> {
                s.command = v;
                changed();
            });
            cross(n == 0 ? "delete" : "delete:" + n, x + w - 15, y, () -> config.shortcuts.remove(s));
            y += 19;
        }
        y = note(keyHint(), wrong, x, y, w);
        return chips(KEY_PRESETS, x, y, w, preset -> {
            Shortcut s = new Shortcut("", false, false, false, preset);
            config.shortcuts.add(s);
            capturing = s;
            edit = null;
        }, preset -> config.shortcuts.stream().anyMatch(s -> s.command.strip().equalsIgnoreCase(preset)));
    }

    private float aliasRows(float x, float y, float w) {
        for (Alias a : List.copyOf(config.aliases)) {
            int n = config.aliases.indexOf(a);
            float side = w * 0.34F;
            field("alias:" + n, a.name, t("/curto", "/short"), x, y, side, Zone.DETAIL, Aliases.duplicated(config.aliases, a), TEXT_LIMIT, v -> {
                a.name = v;
                changed();
            });
            field("full:" + n, a.command, t("/comando inteiro", "/full command"), x + side + 5, y, w - side - 22, Zone.DETAIL, false, TEXT_LIMIT, v -> {
                a.command = v;
                changed();
            });
            cross("delete:" + n, x + w - 15, y, () -> config.aliases.remove(a));
            y += 19;
        }
        boolean twice = config.aliases.stream().anyMatch(a -> Aliases.duplicated(config.aliases, a));
        y = note(twice ? t("Há dois iguais: só o primeiro vale.", "Two are the same: only the first one works.") : t("O que você escrever depois também é enviado.", "What you type after it is sent too."), twice, x, y, w);
        return chips(ALIAS_PRESETS, x, y, w, preset -> {
            String[] parts = preset.isEmpty() ? new String[] {"", ""} : preset.split(" = ");
            config.aliases.add(new Alias(parts[0], parts[1]));
        }, preset -> config.aliases.stream().anyMatch(a -> (a.name + " = " + a.command).equalsIgnoreCase(preset)));
    }

    /** @param second o texto do segundo campo vazio, ou nulo se só há um campo */
    private float wordRows(List<Alias> list, String first, String second, float x, float y, float w) {
        for (Alias a : List.copyOf(list)) {
            int n = list.indexOf(a);
            float side = second == null ? w - 17 : w * 0.38F;
            field("word:" + n, a.name, first, x, y, side, Zone.DETAIL, false, TEXT_LIMIT, v -> {
                a.name = v;
                changed();
            });
            if (second != null) field("other:" + n, a.command, second, x + side + 5, y, w - side - 22, Zone.DETAIL, false, TEXT_LIMIT, v -> {
                a.command = v;
                changed();
            });
            cross("delete:" + n, x + w - 15, y, () -> list.remove(a));
            y += 19;
        }
        button("add", t("Adicionar", "Add"), x, y + 2, w, Zone.DETAIL, Tone.QUIET, () -> {
            Alias a = new Alias("", "");
            list.add(a);
            edit = new Edit("word:" + (list.size() - 1), new Input("", TEXT_LIMIT), v -> {
                a.name = v;
                changed();
            });
        });
        return y + 20;
    }

    private float note(String text, boolean wrong, float x, float y, float w) { return text.isEmpty() ? y + 3 : y + 3 + k.paragraph(text, x, y + 2, w, wrong ? Kit.WARN : Kit.FAINT, 8, false) + 4; }

    private float chips(String[] presets, float x, float y, float w, Consumer<String> add, Predicate<String> used) {
        float at = x;
        for (int i = 0; i <= presets.length; i++) {
            String preset = i == presets.length ? "" : presets[i];
            if (!preset.isEmpty() && used.test(preset)) continue;
            String text = preset.isEmpty() ? t("Outro", "Other") : preset;
            float wide = buttonWidth(text, Tone.QUIET);
            if (at > x && at + wide > x + w) {
                at = x;
                y += 19;
            }
            at += button("add:" + preset, text, at, y, w, Zone.DETAIL, Tone.QUIET, () -> {
                add.accept(preset);
                changed();
            }) + 5;
        }
        return y + 19;
    }

    private String keyHint() {
        if (capturing != null) return t("Tecla ou botão do mouse. Esc cancela.", "A key or a mouse button. Esc cancels.");
        if (config.shortcuts.isEmpty()) return t("Escolha um comando para começar.", "Pick a command to start.");
        for (Shortcut s : config.shortcuts) {
            if (Shortcuts.duplicated(config.shortcuts, s)) return t("Há duas linhas com a mesma tecla: só a primeira vale.", "Two rows use the same key: only the first one works.");
        }
        for (Shortcut s : config.shortcuts) {
            String used = s.shift || s.ctrl || s.alt ? null : usedByMinecraft(s.key);
            if (used != null) return keyName(s) + t(" no Minecraft é \"", " in Minecraft is \"") + used + t("\". Vale o atalho.", "\". The shortcut wins.");
        }
        return KeyCommands.onHypixel() ? "" : t("Os atalhos só funcionam no Hypixel.", "Shortcuts only work on Hypixel.");
    }

    private String usedByMinecraft(String key) {
        if (key.isEmpty()) return null;
        for (KeyMapping mapping : minecraft.options.keyMappings) {
            if (!mapping.isUnbound() && mapping.saveString().equals(key)) return Component.translatable(mapping.getName()).getString();
        }
        return null;
    }

    private static String keyName(Shortcut s) {
        if (s.key.isEmpty()) return t("Definir tecla", "Set key");
        String name;
        try {
            name = InputConstants.getKey(s.key).getDisplayName().getString();
        } catch (IllegalArgumentException e) { // arquivo editado à mão
            name = s.key;
        }
        if (name.length() == 1) name = name.toUpperCase(Locale.ROOT);
        return (s.ctrl ? "Ctrl + " : "") + (s.shift ? "Shift + " : "") + (s.alt ? "Alt + " : "") + name;
    }

    // ---- os botões do inventário: 14 de lugar fixo e os criados

    private float buttons(float x, float y, float w) {
        List<InventoryButton> all = config.inventory;
        if (button >= all.size()) button = 0; // apagado ou trocado por uma importação
        float cell = Math.min(34, (w - 6 * 4) / 7);
        int size = all.size();
        for (int i = 0; i < size; i++) {
            int n = i;
            InventoryButton b = all.get(i);
            cell("button:" + i, x + i % 7 * (cell + 4), y + i / 7 * (cell + 4), cell, i == button, b.command.isBlank() ? null : b.icon, () -> {
                button = n;
                edit = null;
            });
        }
        int shown = size;
        if (size < Config.BUTTONS + Config.OWN_BUTTONS) {
            float left = x + size % 7 * (cell + 4), at = y + size / 7 * (cell + 4);
            cell("new", left, at, cell, false, null, () -> {
                InventoryButton b = new InventoryButton(Config.OWN_ICON, "");
                config.inventory.add(b);
                button = size;
                edit = new Edit("command", new Input("", TEXT_LIMIT), v -> {
                    b.command = v;
                    changed();
                });
                focusOn("command");
                changed();
            });
            k.glyph(Glyph.PLUS, left + cell / 2, at + cell / 2, Kit.TEXT);
            if (size == Config.BUTTONS) k.label(t("Criar um botão", "Create a button"), left + cell + 8, at + cell / 2 - 4, w - cell - 8, Kit.FAINT, 8, false);
            shown++;
        }
        y += (shown + 6) / 7 * (cell + 4) + 4;
        InventoryButton chosen = config.inventory.get(button);
        boolean own = button >= Config.BUTTONS;
        field("command", chosen.command, t("Vazio: este botão não aparece", "Empty: this button is not shown"), x, y, own ? w - 17 : w, Zone.DETAIL, false, TEXT_LIMIT, v -> {
            chosen.command = v;
            changed();
        });
        if (own) cross("delete", x + w - 15, y, () -> {
            config.inventory.remove(chosen);
            button = Math.max(0, button - 1);
        });
        y += 22;
        int columns = 9;
        float small = (w - (columns - 1) * 3) / columns;
        for (int i = 0; i < Icons.ALL.size(); i++) {
            String icon = Icons.ALL.get(i);
            cell("icon:" + icon, x + i % columns * (small + 3), y + i / columns * (small + 3), small, icon.equals(chosen.icon), icon, () -> {
                chosen.icon = icon;
                changed();
            });
        }
        y += (Icons.ALL.size() + columns - 1) / columns * (small + 3) + 5;
        button("reset", resetArmed ? t("Clique de novo para confirmar", "Click again to confirm") : t("Voltar ao padrão", "Restore defaults"), x, y, w, Zone.DETAIL, Tone.QUIET, () -> {
            if (resetArmed) {
                config.inventory = Config.defaultButtons();
                button = 0;
                changed();
            }
            resetArmed = !resetArmed;
            edit = null;
        });
        return y + 19;
    }

    private void cell(String id, float x, float y, float size, boolean on, String icon, Runnable act) {
        boolean over = hit(id, x, y, size, size, Zone.DETAIL, act);
        k.plate(x, y, size, size, over ? Kit.CONTROL_HOVER : Kit.CONTROL);
        if (on) k.border(x, y, size, size, Kit.ACCENT);
        if (icon != null) item(Icons.get(icon), x + size / 2, y + size / 2, size * 0.64F);
        ring(id, x, y, size, size);
    }

    // ---- mouse e teclado

    @Override
    protected Scroller main() { return listScroll; }

    @Override
    protected Input typing() {
        if (capturing != null) return null;
        return edit != null ? edit.input() : browsing() ? search : null;
    }

    @Override
    protected void typed() {
        if (edit != null) super.typed();
        else queried();
    }

    /** O teclado está na busca ou na lista, e não em um controle. */
    private boolean browsing() { return focus.equals("search") || focus.equals("list"); }

    @Override
    protected void pressed(String id) { if (!id.equals("reset")) resetArmed = false; }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (capturing != null) {
            Shortcut s = capturing;
            capturing = null;
            // Botão esquerdo e direito servem para jogar e para mexer no menu
            if (event.button() > 1) {
                bind(s, InputConstants.Type.MOUSE.getOrCreate(event.button()));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void bind(Shortcut s, InputConstants.Key key) {
        s.key = key.getName();
        s.shift = minecraft.hasShiftDown();
        s.ctrl = minecraft.hasControlDown();
        s.alt = minecraft.hasAltDown();
        changed();
    }

    /** Digitar já pesquisa, onde quer que o teclado esteja. */
    @Override
    public boolean charTyped(CharacterEvent event) {
        if (capturing != null) return true;
        if (edit == null) {
            if (event.codepoint() == ' ' && (!focus.equals("search") || search.text().isEmpty())) return true; // na lista e nos controles, o espaço aciona
            focus = "search";
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (capturing != null) {
            // Shift, Ctrl e Alt sozinhos: espera a tecla que vem com eles
            if (key >= GLFW.GLFW_KEY_LEFT_SHIFT && key <= GLFW.GLFW_KEY_RIGHT_SUPER) return true;
            Shortcut s = capturing;
            capturing = null;
            if (key != GLFW.GLFW_KEY_ESCAPE) bind(s, InputConstants.getKey(event));
            return true;
        }
        boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        if (key == GLFW.GLFW_KEY_F && minecraft.hasControlDown()) {
            edit = null;
            focus = "search";
            search.selectAll();
            return true;
        }
        if (key == GLFW.GLFW_KEY_Z && minecraft.hasControlDown()) {
            edit = null;
            undo();
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB) {
            edit = null;
            tab();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            back();
            return true;
        }
        if (edit != null) {
            if (enter) edit = null;
            else write(edit.input(), event);
            return true;
        }
        if (!browsing()) return control(event);
        int step = switch (key) {
            case GLFW.GLFW_KEY_UP -> -1;
            case GLFW.GLFW_KEY_DOWN -> 1;
            case GLFW.GLFW_KEY_PAGE_UP -> -8;
            case GLFW.GLFW_KEY_PAGE_DOWN -> 8;
            default -> 0;
        };
        if (step != 0) move(step);
        else if (enter) {
            if (selected instanceof Feature f && minecraft.hasShiftDown()) toggle(f);
            else if (selected == null) move(1);
            else if (exists("d:switch")) focusOn("d:switch"); // o que mais se quer mexer, e não a estrela
            else first(Zone.DETAIL);
            keyboard = true;
        } else if (key == GLFW.GLFW_KEY_SPACE && focus.equals("list") && selected instanceof Feature f) toggle(f);
        else return write(search, event);
        return true;
    }

    /** Sai de dentro para fora: o campo, o controle, a busca, o estilo e só então o menu. */
    private void back() {
        if (edit != null) edit = null;
        else if (keyboard && !browsing()) focus = "search";
        else if (!search.text().isEmpty()) clear();
        else if (style() != null) {
            style = null;
            select(null, false);
            listScroll.jump(0);
        } else onClose();
    }

    @Override
    public void removed() {
        config.shortcuts.removeIf(s -> s.key.isEmpty() && Shortcuts.command(s.command).isEmpty());
        config.aliases.removeIf(a -> Shortcuts.command(a.name).isEmpty() && Shortcuts.command(a.command).isEmpty());
        for (List<Alias> list : List.of(config.chatHidden, config.chatAlerts, config.chatWords)) list.removeIf(a -> a.name.isBlank());
        config.save();
        PanelOwners.forget();
        Hud.touch();
    }
}
