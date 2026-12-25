package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.PlayerAccount;
import com.exemplo.paivapack.core.PlayerBag;
import com.exemplo.paivapack.core.DamageGap;
import com.exemplo.paivapack.core.PlayerCompare;
import com.exemplo.paivapack.core.PlayerPages;
import com.exemplo.paivapack.core.PlayerPages.Block;
import com.exemplo.paivapack.core.PlayerPages.Line;
import com.exemplo.paivapack.core.PlayerPages.Page;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Tree;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.inventory.Figure;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.Market;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.player.PlayerSource;
import com.exemplo.paivapack.player.PlayerSource.Extra;
import com.exemplo.paivapack.player.PlayerSource.Lookup;
import com.exemplo.paivapack.player.PlayerSource.State;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToIntFunction;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import org.lwjgl.glfw.GLFW;

/** O visualizador de perfil, com as páginas do NEU antigo: o jogador à esquerda, as páginas ao lado dele e o conteúdo em colunas. */
public final class PlayerScreen extends InkScreen {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    private static final int RECENT = 6;
    private static final float ROW = 31;
    /** Segundos de espera antes de explicar a demora. */
    private static final int SLOW = 6;
    private static final int LOSER = 0x8A8A8A;
    private static Page page = Page.BASIC;
    private final Config config = PaivaPack.config();
    private final Map<Page, List<Block>> texts = new EnumMap<>(Page.class);
    private final Map<Integer, ItemStack> stacks = new HashMap<>();
    private Lookup lookup;
    private Tree shown;
    private boolean english;
    private Figure figure;
    private PlayerBag worn;
    private PlayerBag stacked;
    private String bag = "";
    private Prices prices;
    private Catalog catalog;
    private Lookup rival;
    private List<PlayerCompare.Group> compared = List.of();
    private Tree comparedTo;

    public PlayerScreen(String name) {
        super("PaivaSky", null);
        look(name);
    }

    public Lookup lookup() { return lookup; }

    /** Abre já na comparação. @param other nulo para escolher na tela */
    public static PlayerScreen versus(String me, String other) {
        page = Page.COMPARE;
        PlayerScreen screen = new PlayerScreen(me);
        if (other != null) screen.rival = PlayerSource.find(other);
        return screen;
    }

    public static void show(Page wanted) { page = wanted; }

    private void look(String name) {
        name = name.strip();
        if (name.isEmpty()) return;
        lookup = PlayerSource.find(name);
        figure = null;
        worn = null;
        stacked = null;
        bag = "";
        shown = null;
        comparedTo = null;
        enter();
    }

    private void against(String name) {
        name = name.strip();
        if (name.isEmpty()) return;
        rival = PlayerSource.find(name);
        comparedTo = null;
        enter();
    }

    /** O jogador existe: entra na lista dos últimos vistos. */
    private void remember() {
        if (lookup.sample || lookup.account() == null) return;
        String name = lookup.account().name();
        if (!config.recentPlayers.isEmpty() && config.recentPlayers.getFirst().equals(name)) return;
        config.recentPlayers.remove(name);
        config.recentPlayers.addFirst(name);
        while (config.recentPlayers.size() > RECENT) config.recentPlayers.removeLast();
        config.save();
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 44) * s;
        float left = (wide ? 300 : 210) * s;
        ink.fade(1);
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        boolean ready = lookup.state() == State.READY;
        if (ready) {
            lookup.want(Extra.RANK);
            if (page == Page.GARDEN) lookup.want(Extra.GARDEN);
            if (page == Page.MUSEUM || page == Page.IMPROVE) lookup.want(Extra.MUSEUM);
        }
        if (ready && (shown != lookup.member() || english != Words.english() || prices != Market.prices() || catalog != ItemDrawer.catalog())) {
            shown = lookup.member();
            english = Words.english();
            prices = Market.prices();
            catalog = ItemDrawer.catalog();
            comparedTo = null;
            texts.clear();
            remember();
        }
        float bottom = h - (tall ? 72 : 44) * s;
        person(g, margin, top + (tall ? 58 : 14) * s, left, bottom, ready, tall);
        credit(margin, h - (tall ? 40 : 18) * s);
        float tabs = margin + left + (wide ? 64 : 30) * s;
        if (!ready) {
            furthest = 0;
            message(tabs, tall);
            return;
        }
        float content = tabs + (wide ? 178 : 128) * s;
        pages(tabs, top + (tall ? 74 : 30) * s, tall);
        Style big = tall ? Style.TITLE : Style.TITLE_SMALL;
        float base = top + (tall ? 88 : 44) * s;
        title(big, page.label(), content, base, Colors.WHITE);
        float listTop = base + (tall ? 44 : 22) * s;
        float right = w - margin;
        if (page == Page.COMPARE) compare(content, listTop, right - content, bottom);
        else if (page == Page.INVENTORY) bags(content, listTop, right - content, bottom);
        else blocks(content, listTop, right - content, bottom);
    }

    private void person(GuiGraphicsExtractor g, float x, float y, float width, float bottom, boolean ready, boolean tall) {
        float base = y + 30 * s;
        PlayerAccount who = lookup.account();
        Type name = Style.TITLE_SMALL.at(s);
        String text = who == null ? lookup.name : who.name();
        if (name.width(text) > width) name = Style.MARK.at(s);
        ink.text(name, name.fit(text, width), x, base, 0xFFFFFFFF);
        Type small = Style.DETAIL.at(s);
        float at = x;
        if (who != null && !who.rank().isEmpty()) {
            at = ink.text(small, who.rank(), at, base + 26 * s, Colors.argb(1, who.rankColor()));
            at = ink.text(small, who.plus(), at, base + 26 * s, Colors.argb(1, who.plusColor())) + 10 * s;
        }
        if (who != null && !who.guild().isEmpty()) ink.text(small, small.fit(who.guild(), x + width - at), at, base + 26 * s, Colors.argb(1, Colors.DIM));
        float below = bottom - 40 * s;
        List<String> recent = config.recentPlayers.stream().filter(n -> who == null || !n.equals(who.name())).toList();
        if (tall) {
            for (int i = Math.min(recent.size(), RECENT) - 1; i >= 0; i--) {
                String n = recent.get(i);
                word("recent:" + n, n, x, below, false, () -> look(n));
                below -= 28 * s;
            }
            if (!recent.isEmpty()) {
                ink.text(small, t("Vistos há pouco", "Seen recently"), x, below, Colors.argb(0.6, Colors.DIM));
                below -= 30 * s;
            }
        }
        float field = below - 30 * s;
        // Só existe um campo por tela; ao escolher com quem comparar, ele fica junto da página
        if (!ready || page != Page.COMPARE || rival != null) field("find", "", t("Nome do jogador", "Player name"), x, field, width, 16, this::look);
        below = field - 16 * s;
        if (ready) below = saves(x, below, width);
        float room = below - (base + 40 * s);
        if (ready && room > 90 * s) {
            float gui = minecraft.getWindow().getGuiScale();
            float middle = x + width / 2;
            float size = Math.min(room * 0.46F, width * 0.62F);
            InventoryScreen.extractEntityInInventoryFollowsMouse(g, Math.round((middle - width / 2) / gui), Math.round((base + 40 * s) / gui),
                    Math.round((middle + width / 2) / gui), Math.round(below / gui), Math.round(size / gui), 0.0625F, mx / gui, my / gui, figure());
        }
    }

    /** Os perfis do jogador; clicar em outro troca tudo. */
    private float saves(float x, float below, float width) {
        List<PlayerAccount.Save> all = lookup.account().saves();
        Type small = Style.DETAIL.at(s);
        for (int i = Math.min(all.size(), 5) - 1; i >= 0; i--) {
            PlayerAccount.Save save = all.get(i);
            boolean on = save.id().equals(lookup.save().id());
            float end = word("save:" + save.name(), save.name(), x, below, on, () -> {
                PlayerSource.choose(lookup, save);
                bag = "";
                worn = null;
                enter();
            });
            String more = save.kind().isEmpty() ? "" : save.kind();
            if (save.members().size() > 1) more += (more.isEmpty() ? "" : ", ") + save.members().size() + t(" no co-op", " in co-op");
            ink.text(small, small.fit(more, x + width - end - 10 * s), end + 10 * s, below, Colors.argb(on ? 0.9 : 0.6, Colors.DIM));
            if (over(x, below - 19 * s, width, 27 * s) && save.members().size() > 1) tip(save.members());
            below -= 28 * s;
        }
        return below - 6 * s;
    }

    private Figure figure() {
        if (figure == null) {
            GameProfile profile = minecraft.player.getGameProfile();
            figure = new Figure(minecraft.level, profile, -7100);
            UUID id = lookup.sample ? null : lookup.account().uuid();
            if (id != null) {
                Figure mine = figure;
                minecraft.playerSkinRenderCache().lookup(ResolvableProfile.createUnresolved(id)).thenAccept(found -> found.ifPresent(f -> mine.skin = f.playerSkin()));
            }
        }
        PlayerBag armor = lookup.save() == null || !lookup.member().yes("api.inventories") ? null : lookup.bag("armor");
        if (armor != null && armor != worn) {
            worn = armor;
            for (int i = 0; i < ARMOR.length; i++) {
                PlayerBag.Thing piece = armor.things().get(i);
                figure.setItemSlot(ARMOR[i], piece == null ? ItemStack.EMPTY : ItemDrawer.of(piece));
            }
        }
        return figure;
    }

    private void pages(float x, float y, boolean tall) {
        float step = Math.min((tall ? 40 : 33) * s, (h - y - 60 * s) / Page.values().length);
        for (Page p : Page.values()) {
            word("page:" + p.name(), p.label(), x, y + 14 * s, p == page, () -> open(p));
            y += step;
        }
    }

    private void open(Page p) {
        page = p;
        enter();
    }

    private interface Painter<T> { void paint(T one, float x, float y, float width, float in); }

    private void blocks(float x, float top, float width, float bottom) {
        List<Block> all = texts.computeIfAbsent(page, p -> PlayerPages.of(p, lookup.member(), prices, catalog));
        if (all.isEmpty()) {
            furthest = 0;
            empty(x, top, nothing());
            return;
        }
        columns(all, b -> b.lines().size(), (b, bx, y, column, in) -> block(b, bx, y, column, in, top, bottom), x, top, width, bottom);
    }

    private String nothing() {
        Tree m = lookup.member();
        if (page == Page.WEALTH && prices == null) return t("Buscando os preços", "Fetching the prices");
        if (page == Page.GARDEN && !m.at("garden").exists() || page == Page.MUSEUM && !m.at("museum").exists()) return t("Buscando", "Fetching");
        return m.yes("api.skills") || m.yes("api.collections") ? t("Este perfil não tem nada aqui.", "This profile has nothing here.")
                : t("O jogador deixou estes dados fechados nas opções do SkyBlock.", "The player keeps this data hidden in the SkyBlock settings.");
    }

    /** Põe cada grupo na coluna mais curta. @param lines quantas linhas o grupo tem, sem o título */
    private <T> void columns(List<T> all, ToIntFunction<T> lines, Painter<T> painter, float x, float top, float width, float bottom) {
        float gap = 56 * s;
        int columns = Math.clamp((int) ((width + gap) / (290 * s + gap)), 1, 3);
        float column = (width - gap * (columns - 1)) / columns;
        float[] at = new float[columns];
        window(top, bottom);
        int order = 0;
        for (T b : all) {
            int c = 0;
            for (int i = 1; i < columns; i++) if (at[i] < at[c] - 1) c = i;
            int size = lines.applyAsInt(b);
            float in = arrive(order);
            float y = top + at[c] - scroll + (1 - in) * 14 * s;
            if (y < bottom && y + (size + 2) * ROW * s > top) painter.paint(b, x + c * (column + gap), y, column, in);
            at[c] += (size * ROW + 64) * s;
            order++;
        }
        noWindow();
        ink.fade(1);
        float content = 0;
        for (float end : at) content = Math.max(content, end);
        furthest = Math.max(0, content - (bottom - top));
        rail(x + width + 26 * s, top, bottom, content);
    }

    private void compare(float x, float top, float width, float bottom) {
        if (rival == null || rival.state() != State.READY) {
            furthest = 0;
            choose(x, top, width);
            return;
        }
        if (comparedTo != rival.member()) {
            comparedTo = rival.member();
            compared = PlayerCompare.of(lookup.member(), rival.member(), prices);
            PlayerCompare.Group damage = DamageGap.of(lookup.member(), rival.member(), lookup.account().name(), rival.account().name(), prices, catalog);
            if (damage != null) compared = java.util.stream.Stream.concat(java.util.stream.Stream.of(damage), compared.stream()).toList();
        }
        String other = t("Trocar", "Change");
        pill("rival:change", other, x, top, pillWidth(other), 32 * s, false, () -> {
            rival = null;
            enter();
        });
        float list = top + 58 * s;
        columns(compared, g -> g.rows().size(), (g, bx, y, column, in) -> {
            ink.fade(in);
            Type small = Style.DETAIL.at(s);
            float cell = Math.min(92 * s, column * 0.27F);
            Type head = Style.ROW.at(s);
            ink.text(head, head.fit(g.title(), column - cell * 2 - 8 * s), bx, y + 18 * s, 0xFFFFFFFF);
            right(small, small.fit(lookup.account().name(), cell - 10 * s), bx + column - cell, y + 18 * s, 0xBDBDBD);
            right(small, small.fit(rival.account().name(), cell - 10 * s), bx + column, y + 18 * s, 0xBDBDBD);
            float at = y + 34 * s;
            Type label = Style.BODY.at(s);
            Type value = Style.VALUE.at(s);
            for (PlayerCompare.Row r : g.rows()) {
                boolean over = over(bx, at, column, ROW * s);
                String name = r.left().isEmpty() ? value.fit(r.right(), column * 0.56F) : r.right();
                ink.text(label, label.fit(r.label(), column - 8 * s - (r.left().isEmpty() ? value.width(name) : cell * 2)), bx, at + 19 * s, Colors.argb(1, over ? Colors.WHITE : 0xA8A8A8));
                right(value, r.left(), bx + column - cell, at + 19 * s, r.winner() < 0 ? PlayerPages.GOLD : r.winner() == 0 ? Colors.WHITE : LOSER);
                right(value, name, bx + column, at + 19 * s, r.winner() > 0 ? PlayerPages.GOLD : r.winner() == 0 ? Colors.WHITE : LOSER);
                at += ROW * s;
            }
        }, x, list, width, bottom);
    }

    private void right(Type type, String text, float end, float base, int color) { ink.text(type, text, end - type.width(text), base, Colors.argb(1, color)); }

    /** Com quem comparar: você, alguém do co-op, quem foi visto há pouco ou um nome escrito. */
    private void choose(float x, float top, float width) {
        if (rival != null) {
            boolean waiting = rival.state() == State.LOADING;
            empty(x, top, waiting ? t("Buscando ", "Fetching ") + rival.name : first(rival) + ": " + rival.name);
            if (!waiting) {
                String again = t("Escolher outro", "Choose another");
                pill("rival:change", again, x, top + 46 * s, pillWidth(again), 32 * s, false, () -> rival = null);
            }
            return;
        }
        Set<String> names = new LinkedHashSet<>();
        names.add(minecraft.getUser().getName());
        names.addAll(lookup.save().members());
        names.addAll(config.recentPlayers);
        names.removeIf(n -> n.isEmpty() || n.equals(lookup.account().name()));
        empty(x, top, t("Com quem?", "With whom?"));
        float px = x;
        float py = top + 46 * s;
        for (String n : names) {
            String text = n.equals(minecraft.getUser().getName()) ? t("Você", "You") : n;
            float pw = pillWidth(text);
            if (px + pw > x + width) {
                px = x;
                py += 42 * s;
            }
            pill("rival:" + n, text, px, py, pw, 32 * s, false, () -> against(n));
            px += pw + 10 * s;
        }
        field("rival", "", t("Ou escreva um nome", "Or type a name"), x, py + 56 * s, Math.min(width, 300 * s), 16, this::against);
    }

    /** Fecha a tela antes: o jogo abre a AH por cima. */
    private void buy(String command) {
        minecraft.gui.setScreen(null);
        KeyCommands.send(command);
    }

    private void block(Block b, float x, float y, float width, float in, float top, float bottom) {
        ink.fade(in);
        ink.text(Style.ROW.at(s), b.title(), x, y + 18 * s, 0xFFFFFFFF);
        y += 34 * s;
        Type label = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        for (Line l : b.lines()) {
            if (y + ROW * s > top && y < bottom) {
                boolean buy = !l.command().isEmpty() && KeyCommands.onHypixel();
                boolean over = buy ? spot("buy:" + l.label(), x, y, width, ROW * s, () -> buy(l.command())) : over(x, y, width, ROW * s);
                float room = value.width(l.value());
                boolean colored = page == Page.PETS;
                ink.text(label, label.fit(l.label(), width - room - 16 * s), x, y + 19 * s,
                        Colors.argb(1, colored ? l.color() : over ? Colors.WHITE : 0xA8A8A8));
                ink.text(value, l.value(), x + width - room, y + 19 * s, Colors.argb(1, l.color()));
                if (l.part() >= 0) bar(x, y + 26 * s, width, l.part() * in, l.color(), over ? 1 : 0.75);
                if (over && buy) {
                    List<String> tip = new ArrayList<>(l.tip());
                    tip.add(l.command().startsWith("bz") ? t("Clique para procurar no Bazar", "Click to search the Bazaar") : t("Clique para procurar na AH", "Click to search the AH"));
                    tip(tip);
                } else if (over && !l.tip().isEmpty()) {
                    tip(l.tip());
                }
            }
            y += ROW * s;
        }
    }

    private void bags(float x, float top, float width, float bottom) {
        List<Tree> all = lookup.member().list("inventories");
        if (all.isEmpty()) {
            furthest = 0;
            empty(x, top, t("O jogador deixou os inventários fechados nas opções do SkyBlock.", "The player keeps inventories hidden in the SkyBlock settings."));
            return;
        }
        if (bag.isEmpty()) {
            bag = all.stream().map(i -> i.text("id")).filter(i -> i.toLowerCase(Locale.ROOT).startsWith("inv")).findFirst().orElse(all.getFirst().text("id"));
        }
        float px = x;
        float py = top;
        for (Tree i : all) {
            String id = i.text("id");
            String name = PlayerBag.title(id);
            float pw = pillWidth(name);
            if (px + pw > x + width) {
                px = x;
                py += 42 * s;
            }
            pill("bag:" + id, name, px, py, pw, 32 * s, id.equals(bag), () -> {
                bag = id;
                enter();
            });
            px += pw + 10 * s;
        }
        float gridTop = py + 58 * s;
        PlayerBag open = lookup.bag(bag);
        if (open == null) {
            furthest = 0;
            empty(x, gridTop, t("Buscando os itens", "Fetching the items"));
            return;
        }
        if (open != stacked) {
            stacked = open;
            stacks.clear();
            open.things().forEach((slot, thing) -> stacks.put(slot, ItemDrawer.of(thing)));
        }
        int columns = open.size() <= 4 ? 4 : 9;
        int rows = Math.max(1, (open.size() + columns - 1) / columns);
        float gap = 7 * s;
        float cell = Math.min(64 * s, (width - (columns - 1) * gap) / columns);
        window(gridTop, bottom);
        boolean pack = columns == 9 && open.size() == 36 && bag.toLowerCase(Locale.ROOT).startsWith("inv");
        for (int i = 0; i < open.size(); i++) {
            int row = pack ? (i / 9 + 3) % 4 : i / columns; // a barra rápida fica embaixo, como no jogo
            float in = arrive(row * 2);
            float cx = x + i % columns * (cell + gap);
            float cy = gridTop + row * (cell + gap) + (pack && row == 3 ? 10 * s : 0) - scroll + (1 - in) * 12 * s;
            ItemStack item = stacks.get(i);
            boolean over = over(cx, cy, cell, cell);
            ink.fade(in);
            ink.round(cx, cy, cell, cell, 10 * s, Colors.argb(over && item != null ? 0.16 : item == null ? 0.035 : 0.075, Colors.WHITE));
            if (item == null) continue;
            float size = cell * 0.66F;
            item(item, cx + (cell - size) / 2, cy + (cell - size) / 2, size, true);
            if (over) tip(item);
        }
        noWindow();
        ink.fade(1);
        float content = rows * (cell + gap) + 10 * s;
        furthest = Math.max(0, content - (bottom - gridTop));
        rail(x + width + 26 * s, gridTop, bottom, content);
    }

    private void empty(float x, float y, String text) { ink.text(Style.ROW.at(s), text, x, y + 22 * s, Colors.argb(1, Colors.DIM)); }

    static String first(Lookup l) {
        return switch (l.state()) {
            case LOADING -> t("Buscando o perfil", "Fetching the profile");
            case OFF -> t("Buscas desligadas", "Lookups are off");
            case NOT_FOUND -> t("Jogador não encontrado", "Player not found");
            case NO_SAVE -> t("Sem SkyBlock", "No SkyBlock");
            case BUSY -> t("Muitas buscas", "Too many lookups");
            case CLOSED -> t("Chave vencida", "Key expired");
            default -> t("O perfil não veio", "The profile did not arrive");
        };
    }

    /** O que fazer a respeito. */
    static String second(Lookup l) {
        return switch (l.state()) {
            case LOADING -> l.waiting() < SLOW ? "" : t("O servidor desliga quando ninguém usa. A primeira busca demora um pouco mais.",
                    "The server turns off when nobody uses it. The first lookup takes a little longer.");
            case OFF -> t("A busca de perfis está desligada no arquivo de opções do mod. Veja a tela com um jogador inventado.",
                    "Profile lookups are turned off in the mod's settings file. See the screen with an invented player.");
            case NOT_FOUND -> t("Confira o nome e tente de novo no campo à esquerda.", "Check the name and try again in the field on the left.");
            case NO_SAVE -> t("Este jogador ainda não tem um perfil no SkyBlock.", "This player has no SkyBlock profile yet.");
            case BUSY -> t("O servidor pediu uma pausa. Tente de novo em um minuto.", "The server asked for a pause. Try again in a minute.");
            case CLOSED -> t("O Hypixel recusou a chave do servidor. Quem cuida dele precisa colocar uma nova.", "Hypixel refused the server's key. Whoever runs it needs to set a new one.");
            default -> t("O servidor não respondeu. Tente de novo daqui a pouco.", "The server did not answer. Try again in a moment.");
        };
    }

    private void message(float x, boolean tall) {
        String first = first(lookup);
        String second = second(lookup);
        float y = h * 0.46F;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, first, x, y, Colors.WHITE);
        Type body = Style.ROW.at(s);
        for (String l : body.wrap(second, w - x - 60 * s)) {
            y += 34 * s;
            ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
        }
        if (lookup.state() != State.OFF) return;
        String see = t("Ver um exemplo", "See an example");
        pill("sample", see, x, y + 30 * s, pillWidth(see) + 12 * s, 38 * s, false, () -> look(PlayerSource.SAMPLE));
    }

    private void credit(float x, float y) {
        Type small = Style.LABEL.at(s);
        String text = lookup.sample ? t("Jogador inventado, só para mostrar a tela", "Invented player, only to show the screen")
                : t("Dados da API do Hypixel. Sem ligação com o Hypixel.", "Data from the Hypixel API. Not affiliated with Hypixel.");
        ink.text(small, text, x, y, Colors.argb(1, 0x7C7C7C));
    }

    @Override
    protected boolean key(int key) {
        if (key != GLFW.GLFW_KEY_LEFT && key != GLFW.GLFW_KEY_RIGHT && key != GLFW.GLFW_KEY_UP && key != GLFW.GLFW_KEY_DOWN) return false;
        int by = key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_UP ? -1 : 1;
        open(Page.values()[Math.floorMod(page.ordinal() + by, Page.values().length)]);
        return true;
    }
}
