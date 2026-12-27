package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Commands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Commands.Command;
import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Alias;
import com.exemplo.paivapack.core.Aliases;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Figures;
import com.exemplo.paivapack.core.Input;
import com.exemplo.paivapack.core.InventoryButton;
import com.exemplo.paivapack.core.PlayStyle;
import com.exemplo.paivapack.core.Search;
import com.exemplo.paivapack.core.Shortcut;
import com.exemplo.paivapack.core.Shortcuts;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.hud.Curtain;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.HudEditor;
import com.exemplo.paivapack.hud.MarksScreen;
import com.exemplo.paivapack.inventory.Icons;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** O menu do pacote: o jogo escurece e o conteúdo fica direto sobre ele. As medidas são do desenho para 1080p, vezes {@link #s}. */
public final class MenuScreen extends Screen implements Curtain {
    /** Algo em que se clica, no último quadro desenhado. */
    private record Spot(String name, float x, float y, float w, float h, Runnable action) {
        boolean has(double px, double py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }

    /** @param at onde ela está na lista inteira */
    private record Line(float at, float tall, Runnable action) { }

    private record Item(ItemStack stack, float x, float y, float size) { }

    /** O campo de texto que está recebendo as letras. */
    private record Field(Object owner, int part, Input input, Consumer<String> change) { }

    private static final int SEARCH_LIMIT = 40;
    private static final int TEXT_LIMIT = 200;
    private static final double MOST_DARK = 0.8;
    private static final float DEL = 44;
    private static final String[] KEY_PRESETS = {"/warp garden", "/warp hub", "/pets", "/armor", "/storage", "/ec", "/bz"};
    private static final String[] ALIAS_PRESETS = {"/g = /warp garden", "/h = /warp hub", "/d = /warp dungeon_hub"};

    private static Category category = Category.KEYS;
    /** A página de estilo aberta dentro de Dungeon, ou nulo para todas as funções. */
    private static PlayStyle style;

    private final Config config = PaivaPack.config();
    private final Ink ink = new Ink();
    private final List<Spot> spots = new ArrayList<>();
    private final List<Item> items = new ArrayList<>();
    private final Map<Object, Float> slides = new HashMap<>();
    private final Cloud cloud = new Cloud(config.lightVideo);
    private final long opened = System.nanoTime();
    /** Na página dos 14 botões, que fica dentro de Inventário. */
    private boolean editing;
    private boolean searching;
    private String query = "";
    private Field focus;
    private long entered = opened;
    private long lastFrame = opened;
    private float seconds;
    private float s;
    private float mx;
    private float my;
    private float margin;
    private float listTop;
    private float listBottom;
    private float listWidth;
    private float scroll;
    private float scrollTo;
    private float content;
    /** De 0 a 1: enquanto o fundo dos painéis é ajustado, o menu some para eles aparecerem. */
    private float peek;
    private boolean sliding;
    private float sliderX;
    private float sliderW;
    /** Linha escolhida com as setas, ou -1. */
    private int keyboardRow = -1;
    private int row;
    /** As linhas que o teclado alcança, na ordem da tela. */
    private final List<Line> lines = new ArrayList<>();
    private final Commands commands = new Commands(Notes.book());
    private final java.util.Set<Command> off = new java.util.HashSet<>();
    private Command warned;
    private float rim = 1;
    private Shortcut capturing;
    private int selected;
    private boolean resetArmed;

    public MenuScreen() { super(Component.literal("PaivaSky")); }

    /** Os painéis só aparecem enquanto o fundo deles é ajustado. */
    @Override
    public boolean closed() { return peek < 0.02F; }

    public static void openKeysNext() { category = Category.KEYS; }

    /** O menu já com a pesquisa feita. */
    public static MenuScreen looking(String text) {
        MenuScreen menu = new MenuScreen();
        menu.startSearch(text);
        return menu;
    }

    /** Onde clicar, em pontos da interface do jogo. Usado pelo teste. */
    public double[] spot(String name) {
        double gui = minecraft.getWindow().getGuiScale();
        return spots.stream().filter(p -> p.name.equals(name)).findFirst()
                .map(p -> new double[] {(p.x + p.w / 2) / gui, (p.y + p.h / 2) / gui}).orElse(null);
    }

    // ---- quadro

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        seconds = Math.min(0.1F, (now - lastFrame) / 1e9F);
        lastFrame = now;
        var window = minecraft.getWindow();
        s = Ink.screens();
        mx = (float) (minecraft.mouseHandler.xpos() * window.getWidth() / window.getScreenWidth());
        my = (float) (minecraft.mouseHandler.ypos() * window.getHeight() / window.getScreenHeight());
        float w = window.getWidth();
        float h = window.getHeight();
        boolean wide = w / s >= 1500;
        boolean tall = h / s >= 860;
        margin = (wide ? 112 : 48) * s;
        listWidth = Math.min(660 * s, wide ? w * 0.44F : w * 0.58F);
        listBottom = h - (tall ? 128 : 92) * s;
        peek = Ease.follow(peek, sliding ? 1 : 0, seconds, 14);
        spots.clear();
        items.clear();
        row = 0;
        lines.clear();

        ink.start();
        ink.rect(0, 0, w, h, Colors.argb((0.84 - 0.74 * peek) * Ease.expoOut(age(opened) / 0.45F), Colors.BLACK));
        fade(1);
        float figure = Math.min((w - margin - listWidth) * 0.36F, h * 0.29F);
        cloud.turnInto(searching ? Figures.Kind.ISLAND : category.figure);
        cloud.draw(ink, margin + listWidth + (w - margin - listWidth) * 0.52F, h * 0.53F, figure, s, seconds);
        float below = navigation(w, tall);
        listTop = title(below, tall);
        list();
        footer(h - (tall ? 72 : 52) * s);
        ink.show(g);
        for (Item i : items) item(g, i);
    }

    private static float age(long since) { return (System.nanoTime() - since) / 1e9F; }

    private void fade(float alpha) { ink.fade(alpha * (1 - peek) * rim); }

    private boolean spot(String name, float x, float y, float w, float h, Runnable action) {
        spots.add(new Spot(name, x, y, w, h, action));
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void item(GuiGraphicsExtractor g, Item i) {
        if (peek > 0.5F || i.y < listTop || i.y + i.size > listBottom) return;
        float gui = minecraft.getWindow().getGuiScale();
        g.pose().pushMatrix();
        g.pose().translate(i.x / gui, i.y / gui);
        g.pose().scale(i.size / 16 / gui);
        g.item(i.stack, 0, 0);
        g.pose().popMatrix();
    }

    // ---- topo

    /** @return onde o topo termina */
    private float navigation(float w, boolean tall) {
        float y = (tall ? 69 : 48) * s;
        Type mark = Style.MARK.at(s);
        Type nav = Style.NAV.at(s);
        Type small = Style.LABEL.at(s);
        ink.text(mark, "PaivaSky", margin, y, 0xFFFFFFFF);

        float x = w - margin - 88 * s;
        ink.ring(x, y - 26 * s, 88 * s, 34 * s, 17 * s, line(), Colors.argb(0.3, Colors.WHITE));
        for (String code : new String[] {"pt", "en"}) {
            boolean on = Words.english() == code.equals("en");
            boolean over = spot("lang:" + code, x, y - 26 * s, 44 * s, 34 * s, () -> language(code));
            if (on) ink.round(x + 3 * s, y - 23 * s, 38 * s, 28 * s, 14 * s, 0xFFFFFFFF);
            String name = code.toUpperCase(Locale.ROOT);
            ink.text(small, name, x + (44 * s - small.width(name)) / 2, y - 4 * s, on ? 0xFF000000 : Colors.argb(1, over ? Colors.WHITE : Colors.DIM));
            x += 44 * s;
        }
        String find = t("Pesquisar", "Search");
        float findX = w - margin - 88 * s - 28 * s - small.width(find);
        boolean overFind = spot("search", findX - 26 * s, y - 26 * s, small.width(find) + 34 * s, 34 * s, () -> startSearch(""));
        int findColor = Colors.argb(1, overFind || searching ? Colors.WHITE : Colors.DIM);
        ink.ring(findX - 22 * s, y - 14.5F * s, 11 * s, 11 * s, 6 * s, line(), findColor);
        ink.line(findX - 12.5F * s, y - 5 * s, findX - 9 * s, y - 1.5F * s, Math.max(1, 1.3F * s), findColor);
        ink.text(small, find, findX, y - 4 * s, findColor);

        List<Category> all = Arrays.stream(Category.values()).filter(c -> !empty(c)).toList();
        float tabs = 0;
        for (Category c : all) tabs += nav.width(c.label().toUpperCase(Locale.ROOT));
        float start = margin + mark.width("PaivaSky") + 56 * s;
        float gap = (findX - 60 * s - start - tabs) / Math.max(1, all.size() - 1);
        int lines = 1;
        if (gap < 16 * s) { // não cabem ao lado do nome: ganham linhas só delas
            while (lines < 4 && gap(all, tabs, lines, w - 2 * margin) < 14 * s) lines++;
            y += 44 * s;
            start = margin;
            gap = gap(all, tabs, lines, w - 2 * margin);
        }
        gap = Math.min(gap, 30 * s);
        int each = (all.size() + lines - 1) / lines;
        float from = start;
        for (int i = 0; i < all.size(); i++) {
            Category c = all.get(i);
            if (i > 0 && i % each == 0) {
                start = from;
                y += 30 * s;
            }
            String name = c.label().toUpperCase(Locale.ROOT);
            float width = nav.width(name);
            boolean over = spot("tab:" + c.name(), start - gap / 2, y - 22 * s, width + gap, 30 * s, () -> open(c));
            ink.text(nav, name, start, y - 4 * s, Colors.argb(1, over || c == category && !searching ? Colors.WHITE : Colors.DIM));
            start += width + gap;
        }
        return y;
    }

    /** O espaço entre as páginas quando elas ocupam essas linhas. */
    private static float gap(List<Category> all, float tabs, int lines, float room) {
        return (room - tabs / lines * 1.06F) / Math.max(1, (all.size() + lines - 1) / lines - 1);
    }

    private void language(String code) {
        config.language = code;
        Words.use(code, minecraft.options.languageCode);
        entered = System.nanoTime();
        Hud.touch();
    }

    /** Uma linha fina, nunca menor que um ponto da tela. */
    private int line() { return Math.max(1, Math.round(s)); }

    // ---- título

    private List<Feature> cards() {
        if (searching) return Feature.all().stream().filter(f -> Search.isEmpty(query) || f.matches(query)).toList();
        if (style() != null) return Feature.of(style());
        return Feature.all().stream().filter(f -> f.category() == category).toList();
    }

    private PlayStyle style() { return category == Category.DUNGEON && !searching && !editing ? style : null; }

    /** As duas linhas sobem de trás de um corte, uma depois da outra. @return onde a lista começa */
    private float title(float above, boolean tall) {
        Type type = (tall ? Style.TITLE : Style.TITLE_SMALL).at(s);
        float step = (tall ? 68 : 45) * s;
        float top = above + (tall ? 66 : 26) * s;
        String first = category.label();
        String second;
        if (editing) {
            first = t("Botões", "Buttons");
            second = t("em volta do inventário", "around the inventory");
        } else if (searching) {
            first = query;
            int found = cards().size();
            int uses = commands.search(query).size();
            second = found == 1 ? t("1 função", "1 feature") : found + t(" funções", " features");
            if (uses > 0) second += uses == 1 ? t(", 1 comando", ", 1 command") : ", " + uses + t(" comandos", " commands");
        } else if (category == Category.COMMANDS) {
            second = Commands.all().size() + t(" para usar", " to use");
        } else if (style() != null) {
            first = style.label;
            second = PlayStyle.of(config) == style ? t("estilo em uso", "style in use") : t("fora de uso", "not in use");
        } else {
            List<Feature> real = cards().stream().filter(f -> !f.option().isEmpty()).toList();
            second = t(real.stream().filter(Feature::on).count() + " de " + real.size() + " ligadas",
                    real.stream().filter(Feature::on).count() + " of " + real.size() + " on");
        }
        String[] lines = {first, second};
        for (int i = 0; i < 2; i++) {
            float y = top + i * step;
            float up = searching && i == 0 ? 1 : Ease.expoOut((age(entered) - i * 0.05F) / 0.6F);
            ink.clip(0, y, minecraft.getWindow().getWidth(), step * 1.2F);
            fade(1);
            float base = y + step * 0.88F + (1 - up) * step * 1.1F;
            if (searching && i == 0) searchLine(type, base, step);
            else ink.text(type, lines[i], margin, base, Colors.argb(1, i == 0 ? Colors.WHITE : Colors.DIM));
            ink.noClip();
        }
        if (!searching && !editing && category != Category.COMMANDS) everything(top + (step - 34 * s) / 2);
        float end = top + 2 * step + (tall ? 44 : 22) * s;
        if (category != Category.DUNGEON || searching || editing) return end;
        styles(top + 2 * step + (tall ? 26 : 14) * s);
        return end + (tall ? 50 : 44) * s;
    }

    /** Os estilos de jogo da dungeon. A bolinha mostra qual está em uso. */
    private void styles(float y) {
        fade(Ease.expoOut((age(entered) - 0.1F) / 0.6F));
        Type type = Style.LABEL.at(s);
        String name = t("Estilo de jogo", "Play style");
        ink.text(type, name, margin, y + 21.6F * s, Colors.argb(1, Colors.DIM));
        float x = margin + type.width(name) + 20 * s;
        x = style("style:all", t("Tudo", "All"), null, x, y);
        for (PlayStyle p : PlayStyle.values()) x = style("style:" + p.name(), p.label, p, x, y);
        fade(1);
    }

    private float style(String name, String text, PlayStyle p, float x, float y) {
        Type type = Style.LABEL.at(s);
        boolean used = p != null && PlayStyle.of(config) == p;
        float dot = used ? 14 * s : 0;
        float w = type.width(text) + dot + 32 * s;
        boolean over = spot(name, x, y, w, 34 * s, () -> {
            style = p;
            enterPage();
        });
        boolean here = style == p;
        if (here) ink.round(x, y, w, 34 * s, 17 * s, 0xFFFFFFFF);
        else ink.ring(x, y, w, 34 * s, 17 * s, line(), Colors.argb(over ? 1 : 0.34, Colors.WHITE));
        int color = here ? 0xFF000000 : Colors.argb(1, over || used ? Colors.WHITE : 0xD0D0D0);
        if (used) ink.round(x + 16 * s, y + 14 * s, 6 * s, 6 * s, 3 * s, color);
        ink.text(type, text, x + 16 * s + dot, y + 21.6F * s, color);
        return x + w + 10 * s;
    }

    /** Desligar o mod inteiro, para montar do zero, e voltar ao que era. */
    private void everything(float y) {
        Type type = Style.LABEL.at(s);
        float x = minecraft.getWindow().getWidth() - margin;
        if (Feature.anyOn()) {
            String off = t("Desligar tudo", "Turn everything off");
            float w = type.width(off) + 34 * s;
            x -= w;
            pill("alloff", off, x, y, w, 34 * s, false, () -> {
                Feature.allOff(config);
                Hud.touch();
            });
            x -= 12 * s;
        }
        String move = t("Importar e exportar", "Import and export");
        float wide = type.width(move) + 34 * s;
        x -= wide;
        pill("config", move, x, y, wide, 34 * s, false, () -> minecraft.gui.setScreen(new ConfigScreen(this)));
        x -= 12 * s;
        if (config.turnedOff.isEmpty()) return;
        String back = t("Voltar como estava", "Restore what was on");
        float w = type.width(back) + 34 * s;
        pill("allback", back, x - w, y, w, 34 * s, false, () -> {
            Feature.allBack(config);
            Hud.touch();
        });
    }

    private void searchLine(Type type, float base, float step) {
        float room = minecraft.getWindow().getWidth() * 0.55F;
        if (query.isEmpty()) ink.text(type, t("Digite o nome", "Type the name"), margin, base, Colors.argb(0.3, Colors.WHITE));
        String shown = query;
        while (type.width(shown) > room) shown = shown.substring(1);
        float end = margin + type.width(shown);
        if (focus != null && focus.owner == this && focus.input.from() != focus.input.to()) {
            ink.rect(margin, base - step * 0.72F, end - margin, step * 0.92F, Colors.argb(0.22, Colors.WHITE));
        }
        ink.text(type, shown, margin, base, 0xFFFFFFFF);
        if (focus != null && focus.owner == this && blink()) ink.rect(end + 4 * s, base - step * 0.68F, 2 * line(), step * 0.82F, 0xFFFFFFFF);
    }

    private static boolean blink() { return System.currentTimeMillis() % 1000 < 550; }

    // ---- lista

    private void list() {
        scroll = Ease.follow(scroll, scrollTo, seconds, 18);
        float y = listTop - scroll;
        ink.clip(0, listTop, minecraft.getWindow().getWidth(), listBottom - listTop);
        List<Feature> cards = editing ? List.of() : cards();
        if (editing) y = buttons(y);
        for (Feature f : cards) {
            y = feature(f, y);
            if (searching) continue;
            if (f.option().equals("keys")) y = keyRows(y);
            if (f.option().equals("aliasesOn")) y = aliasRows(y);
            if (f.option().equals("chatHide")) y = wordRows(config.chatHidden, t("texto", "text"), null, y);
            if (f.option().equals("chatAlert")) y = wordRows(config.chatAlerts, t("texto", "text"), t("o que mostrar (vazio mostra a mensagem)", "what to show (empty shows the message)"), y);
            if (f.option().equals("chatSwap")) y = wordRows(config.chatWords, t("palavra", "word"), t("o que aparece no lugar", "what shows instead"), y);
        }
        List<Command> uses = searching ? commands.search(query) : List.of();
        if (category == Category.COMMANDS && !searching && !editing) y = commandRows(y);
        else if (!uses.isEmpty()) {
            y = head(t("Comandos", "Commands"), y + (cards.isEmpty() ? 0 : 22 * s));
            for (Command c : uses) y = command(c, y);
        } else if (cards.isEmpty() && !editing) {
            fade(1);
            ink.text(Style.ROW.at(s), t("Nenhuma função ou comando com esse nome.", "No feature or command with that name."), margin, y + 28 * s, Colors.argb(1, Colors.WHITE));
            ink.text(Style.DETAIL.at(s), t("Tente uma palavra só, como pesca ou mapa.", "Try a single word, like fishing or map."),
                    margin, y + 52 * s, Colors.argb(1, Colors.DIM));
        }
        ink.noClip();
        fade(1);
        content = y + scroll - listTop;
        float seen = listBottom - listTop;
        scrollTo = Math.clamp(scrollTo, 0, Math.max(0, content - seen));
        if (content <= seen + 1) return;
        float bar = Math.max(30 * s, seen * seen / content);
        float x = margin + listWidth + 24 * s;
        ink.rect(x, listTop, line(), seen, Colors.argb(0.13, Colors.WHITE));
        ink.rect(x, listTop + (seen - bar) * scroll / (content - seen), line(), bar, Colors.argb(0.8, Colors.WHITE));
    }

    /** Cada linha entra um pouco depois da de cima. @param at onde ela começa; @param tall a altura dela; @return quanto ela ainda está abaixo do lugar */
    private float enter(float at, float tall) {
        float seen = (Math.min(at + tall, listBottom) - Math.max(at, listTop)) / tall;
        rim = Math.clamp((seen - 0.4F) / 0.6F, 0, 1); // cortada pela beirada da lista, ela some aos poucos
        float in = Ease.expoOut((age(entered) - 0.08F - Math.min(row, 14) * 0.022F) / 0.45F);
        fade(in);
        rim = 1;
        return (1 - in) * 12 * s;
    }

    /** Só o que está dentro da lista pode ser clicado. */
    private boolean listSpot(String name, float x, float y, float w, float h, Runnable action) {
        float top = Math.max(y, listTop);
        float bottom = Math.min(y + h, listBottom);
        return bottom > top && spot(name, x, top, w, bottom - top, action);
    }

    /** Os comandos por assunto, com os do mod primeiro e os mais usados no topo. */
    private float commandRows(float y) {
        List<Command> favorites = commands.favorites(5);
        if (!favorites.isEmpty()) {
            y = head(t("Mais usados", "Most used"), y);
            for (Command c : favorites) y = command(c, y);
            y += 22 * s;
        }
        var groups = new ArrayList<>(List.of(Commands.Group.values()));
        groups.addFirst(groups.removeLast());
        for (var g : groups) {
            y = head(Commands.name(g), y);
            for (Command c : Commands.all()) if (c.group() == g) y = command(c, y);
            y += 22 * s;
        }
        return y;
    }

    private float head(String text, float at) {
        float y = at + enter(at, 34 * s);
        ink.text(Style.LABEL.at(s), text, margin, y + 18 * s, Colors.argb(1, Colors.DIM));
        return at + 34 * s;
    }

    private float command(Command c, float at) {
        float h = 54 * s;
        if (at + h < listTop || at > listBottom) { // são muitos: o que está fora da tela não é desenhado
            lines.add(new Line(at + scroll - listTop, h, () -> use(c)));
            row++;
            return at + h;
        }
        float y = at + enter(at, h);
        int mine = row++;
        lines.add(new Line(at + scroll - listTop, h, () -> use(c)));
        boolean over = listSpot("command:" + c.line().strip() + (c.line().endsWith(" ") ? "+" : ""), margin, at, listWidth, h, () -> use(c)) || mine == keyboardRow;
        boolean closed = off.contains(c);
        ink.rect(margin, y, listWidth, line(), Colors.argb(over ? 0.55 : 0.13, Colors.WHITE));
        Type name = Style.ROW.at(s);
        Type detail = Style.DETAIL.at(s);
        String side = closed ? t("desligado", "off") : c.cookie() ? "Cookie" : "";
        float right = margin + listWidth - (side.isEmpty() ? 0 : detail.width(side) + 16 * s);
        if (!side.isEmpty()) ink.text(detail, side, right + 16 * s, y + 24 * s, Colors.argb(1, warned == c ? Colors.WHITE : Colors.DIM));
        String said = name.fit("/" + c.line(), right - margin);
        float end = ink.text(name, said, margin, y + 24 * s, Colors.argb(closed ? 0.5 : 1, over ? Colors.WHITE : 0xE0E0E0));
        String hint = Commands.hint(c);
        if (!hint.isEmpty() && right - end > 40 * s) ink.text(detail, detail.fit(hint, right - end), end, y + 24 * s, Colors.argb(1, 0x7C7C7C));
        String what = warned == c ? t("Ligue a função dele nas opções. Pesquise pelo nome.", "Turn its feature on in the options. Search for its name.") : c.what();
        ink.text(detail, detail.fit(what, listWidth), margin, y + 43 * s, Colors.argb(closed && warned != c ? 0.6 : 1, Colors.DIM));
        return at + h;
    }

    private void use(Command c) {
        if (KeyCommands.off(c)) {
            warned = c;
            off.add(c);
            return;
        }
        commands.used(c);
        onClose();
        KeyCommands.use(c);
    }

    private float feature(Feature f, float at) {
        float h = 66 * s;
        float y = at + enter(at, h);
        int mine = row++;
        lines.add(new Line(at + scroll - listTop, h, () -> toggle(f)));
        boolean over = listSpot("feature:" + f.option(), margin, at, listWidth, h, () -> toggle(f)) || mine == keyboardRow;
        boolean on = f.on();
        ink.rect(margin, y, listWidth, line(), Colors.argb(over ? 0.55 : 0.13, Colors.WHITE));
        float right = margin + listWidth;
        toggleShape(f, on, over, right - 42 * s, y + 21 * s);
        float room = listWidth - 70 * s;
        if (f.option().equals("buttons") && !searching) {
            String edit = t("Editar", "Edit");
            float w = Style.LABEL.at(s).width(edit) + 32 * s;
            pill("edit", edit, right - 42 * s - 18 * s - w, y + 17 * s, w, 32 * s, true, () -> {
                editing = true;
                enterPage();
            });
            room -= w + 18 * s;
        }
        if (f.option().equals("dungeonMap") && on) {
            String adjust = t("Ajustar", "Adjust");
            float w = Style.LABEL.at(s).width(adjust) + 32 * s;
            pill("map", adjust, right - 42 * s - 18 * s - w, y + 17 * s, w, 32 * s, true, () -> minecraft.gui.setScreen(new HudEditor(this, "mapa")));
            room -= w + 18 * s;
        }
        Type name = Style.ROW.at(s);
        Type detail = Style.DETAIL.at(s);
        ink.text(name, name.fit(f.name(), room), margin, y + 30 * s, Colors.argb(1, on || over ? Colors.WHITE : 0xBDBDBD));
        ink.text(detail, detail.fit(f.detail(), room), margin, y + 51 * s, Colors.argb(1, Colors.DIM));
        return at + h;
    }

    private void toggle(Feature f) {
        f.set(!f.on());
        Hud.touch();
    }

    /** Ligada: branca, com a bola preta à direita. Desligada: só o contorno, com a bola à esquerda. */
    private void toggleShape(Object key, boolean on, boolean over, float x, float y) {
        float t = Ease.follow(slides.getOrDefault(key, on ? 1F : 0F), on ? 1 : 0, seconds, 20);
        slides.put(key, t);
        ink.ring(x, y, 42 * s, 24 * s, 12 * s, Math.max(1, Math.round(1.5F * s)), Colors.argb(1, over ? Colors.WHITE : 0x6B6B6B));
        ink.round(x, y, 42 * s, 24 * s, 12 * s, Colors.argb(t, Colors.WHITE));
        int knob = Math.round(255 * (1 - t) * (over ? 1 : 0.55F));
        ink.round(x + (5 + 18 * t) * s, y + 5 * s, 14 * s, 14 * s, 7 * s, Colors.argb(1, knob << 16 | knob << 8 | knob));
    }

    private void pill(String name, String text, float x, float y, float w, float h, boolean inList, Runnable action) {
        boolean over = inList ? listSpot(name, x, y, w, h, action) : spot(name, x, y, w, h, action);
        ink.ring(x, y, w, h, h / 2, line(), Colors.argb(over ? 1 : 0.34, Colors.WHITE));
        Type type = Style.LABEL.at(s);
        ink.text(type, text, x + (w - type.width(text)) / 2, y + h / 2 + 4.6F * s, Colors.argb(1, over ? Colors.WHITE : 0xD0D0D0));
    }

    private void cross(String name, float x, float y, Runnable action) {
        boolean over = listSpot(name, x, y, DEL * s, 36 * s, action);
        float cx = x + DEL * s / 2;
        float cy = y + 18 * s;
        float r = 5 * s;
        int color = Colors.argb(1, over ? Colors.DANGER : Colors.DIM);
        ink.line(cx - r, cy - r, cx + r, cy + r, Math.max(1, 1.3F * s), color);
        ink.line(cx - r, cy + r, cx + r, cy - r, Math.max(1, 1.3F * s), color);
    }

    /** Campo de texto: só uma linha embaixo, que acende quando recebe as letras. */
    private void field(String name, Object owner, int part, String value, String empty, float x, float y, float w, boolean wrong, Consumer<String> change) {
        boolean mine = focus != null && focus.owner == owner && focus.part == part;
        Type type = Style.BODY.at(s);
        boolean over = listSpot(name, x, y, w, 36 * s, () -> {
            Input input = mine ? focus.input : new Input(value, TEXT_LIMIT);
            input.put(letterAt(type, input.text(), mx - x), false);
            focus = new Field(owner, part, input, change);
        });
        float base = y + 23 * s;
        ink.rect(x, y + 34 * s, w, line(), wrong ? Colors.argb(1, Colors.DANGER) : Colors.argb(mine ? 1 : over ? 0.55 : 0.2, Colors.WHITE));
        if (!mine) {
            ink.text(type, value.isEmpty() ? type.fit(empty, w) : type.fit(value, w), x, base, Colors.argb(1, value.isEmpty() ? 0x7C7C7C : Colors.WHITE));
            return;
        }
        Input input = focus.input;
        String shown = input.text();
        int skip = 0; // o começo sai pela esquerda para o cursor continuar à vista
        while (type.width(shown.substring(skip, Math.max(skip, input.cursor()))) > w - 4 * s) skip++;
        String rest = shown.substring(skip);
        if (input.from() != input.to()) {
            float a = type.width(shown.substring(skip, Math.max(skip, input.from())));
            float b = Math.min(w, type.width(shown.substring(skip, Math.max(skip, input.to()))));
            ink.rect(x + a, base - 15 * s, b - a, 20 * s, Colors.argb(0.28, Colors.WHITE));
        }
        while (type.width(rest) > w) rest = rest.substring(0, rest.length() - 1);
        ink.text(type, rest, x, base, 0xFFFFFFFF);
        if (blink()) ink.rect(x + type.width(shown.substring(skip, input.cursor())) + 1, base - 14 * s, line(), 18 * s, 0xFFFFFFFF);
    }

    private static int letterAt(Type type, String text, float x) {
        int i = 0;
        while (i < text.length() && type.width(text.substring(0, i + 1)) - type.width(text.substring(i, i + 1)) / 2 < x) i++;
        return i;
    }

    // ---- teclas e comandos curtos

    private float keyRows(float y) {
        for (Shortcut k : List.copyOf(config.shortcuts)) {
            float at = y + enter(y, 48 * s);
            row++;
            boolean wait = k == capturing;
            boolean twice = !wait && Shortcuts.duplicated(config.shortcuts, k);
            float w = 158 * s;
            boolean over = listSpot("key:" + config.shortcuts.indexOf(k), margin, at, w, 36 * s, () -> {
                capturing = k;
                focus = null; // a letra apertada não pode cair em um campo de texto
            });
            if (wait) ink.round(margin, at, w, 36 * s, 18 * s, 0xFFFFFFFF);
            else ink.ring(margin, at, w, 36 * s, 18 * s, line(), twice ? Colors.argb(1, Colors.DANGER) : Colors.argb(over ? 1 : 0.34, Colors.WHITE));
            Type type = Style.LABEL.at(s);
            String text = type.fit(wait ? t("Aperte a tecla", "Press the key") : keyName(k), w - 24 * s);
            ink.text(type, text, margin + (w - type.width(text)) / 2, at + 22.6F * s, wait ? 0xFF000000 : Colors.argb(1, k.key.isEmpty() ? Colors.DIM : Colors.WHITE));
            field("command", k, 0, k.command, t("/comando", "/command"), margin + w + 20 * s, at, listWidth - w - 20 * s - DEL * s, false, v -> k.command = v);
            cross("delete", margin + listWidth - DEL * s, at, () -> config.shortcuts.remove(k));
            y += 48 * s;
        }
        y = hint(keyHint(), config.shortcuts.stream().anyMatch(k -> Shortcuts.duplicated(config.shortcuts, k)), y);
        return chips(KEY_PRESETS, y, preset -> {
            Shortcut k = new Shortcut("", false, false, false, preset);
            config.shortcuts.add(k);
            capturing = k;
            focus = null;
        }, preset -> config.shortcuts.stream().anyMatch(k -> k.command.strip().equalsIgnoreCase(preset)));
    }

    private float aliasRows(float y) {
        for (Alias a : List.copyOf(config.aliases)) {
            float at = y + enter(y, 48 * s);
            row++;
            field("alias", a, 0, a.name, t("/curto", "/short"), margin, at, 158 * s, Aliases.duplicated(config.aliases, a), v -> a.name = v);
            field("command", a, 1, a.command, t("/comando inteiro", "/full command"), margin + 178 * s, at, listWidth - 178 * s - DEL * s, false, v -> a.command = v);
            cross("delete", margin + listWidth - DEL * s, at, () -> config.aliases.remove(a));
            y += 48 * s;
        }
        boolean twice = config.aliases.stream().anyMatch(a -> Aliases.duplicated(config.aliases, a));
        y = hint(twice ? t("Há dois iguais: só o primeiro vale.", "Two are the same: only the first one works.")
                : t("O que você escrever depois também é enviado.", "What you type after it is sent too."), twice, y);
        return chips(ALIAS_PRESETS, y, preset -> {
            String[] parts = preset.isEmpty() ? new String[] {"", ""} : preset.split(" = ");
            config.aliases.add(new Alias(parts[0], parts[1]));
        }, preset -> config.aliases.stream().anyMatch(a -> (a.name + " = " + a.command).equalsIgnoreCase(preset)));
    }

    /** @param second o texto do segundo campo vazio, ou nulo se só há um campo */
    private float wordRows(List<Alias> list, String first, String second, float y) {
        for (Alias a : List.copyOf(list)) {
            float at = y + enter(y, 48 * s);
            row++;
            float w = second == null ? listWidth - DEL * s - 20 * s : 158 * s;
            field("word", a, 0, a.name, first, margin, at, w, false, v -> a.name = v);
            if (second != null) {
                field("word2", a, 1, a.command, second, margin + 178 * s, at, listWidth - 178 * s - DEL * s, false, v -> a.command = v);
            }
            cross("delete", margin + listWidth - DEL * s, at, () -> list.remove(a));
            y += 48 * s;
        }
        String text = t("Adicionar", "Add");
        float w = Style.LABEL.at(s).width(text) + 30 * s;
        pill("add:" + System.identityHashCode(list), text, margin, y + enter(y, 48 * s), w, 34 * s, true, () -> {
            Alias a = new Alias("", "");
            list.add(a);
            focus = new Field(a, 0, new Input("", TEXT_LIMIT), v -> a.name = v);
            capturing = null;
        });
        return y + 60 * s;
    }

    private float hint(String text, boolean wrong, float y) {
        if (text.isEmpty()) return y + 4 * s;
        Type type = Style.DETAIL.at(s);
        ink.text(type, type.fit(text, listWidth), margin, y + enter(y, 30 * s) + 18 * s, Colors.argb(1, wrong ? Colors.DANGER : Colors.DIM));
        return y + 34 * s;
    }

    private interface Used { boolean test(String preset); }

    private float chips(String[] presets, float y, Consumer<String> add, Used used) {
        float shift = enter(listTop, 1);
        float x = margin;
        Type type = Style.LABEL.at(s);
        for (int i = 0; i <= presets.length; i++) {
            boolean other = i == presets.length;
            String preset = other ? "" : presets[i];
            if (!other && used.test(preset)) continue;
            String text = other ? t("Outro", "Other") : preset;
            float w = type.width(text) + 30 * s;
            if (x + w > margin + listWidth) {
                x = margin;
                y += 42 * s;
            }
            pill("add:" + preset, text, x, y + shift, w, 34 * s, true, () -> {
                add.accept(preset);
                resetArmed = false;
            });
            x += w + 8 * s;
        }
        return y + 60 * s;
    }

    private String keyHint() {
        if (capturing != null) return t("Tecla ou botão do mouse. Esc cancela.", "A key or a mouse button. Esc cancels.");
        if (config.shortcuts.isEmpty()) return t("Escolha um comando para começar.", "Pick a command to start.");
        for (Shortcut k : config.shortcuts) {
            if (Shortcuts.duplicated(config.shortcuts, k)) {
                return t("Há duas linhas com a mesma tecla: só a primeira vale.", "Two rows use the same key: only the first one works.");
            }
        }
        for (Shortcut k : config.shortcuts) {
            String used = k.shift || k.ctrl || k.alt ? null : usedByMinecraft(k.key);
            if (used != null) return keyName(k) + t(" no Minecraft é \"", " in Minecraft is \"") + used + t("\". Vale o atalho.", "\". The shortcut wins.");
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

    private static String keyName(Shortcut k) {
        if (k.key.isEmpty()) return t("Definir tecla", "Set key");
        String name;
        try {
            name = InputConstants.getKey(k.key).getDisplayName().getString();
        } catch (IllegalArgumentException e) { // arquivo editado à mão
            name = k.key;
        }
        if (name.length() == 1) name = name.toUpperCase(Locale.ROOT);
        return (k.ctrl ? "Ctrl + " : "") + (k.shift ? "Shift + " : "") + (k.alt ? "Alt + " : "") + name;
    }

    // ---- os botões do inventário: 14 de lugar fixo e os criados

    private float buttons(float y) {
        float shift = enter(listTop, 1);
        float cell = Math.min(60 * s, (listWidth - 6 * 8 * s) / 7);
        if (selected >= config.inventory.size()) selected = 0; // apagado ou trocado por uma importação
        for (int i = 0; i < config.inventory.size(); i++) {
            InventoryButton b = config.inventory.get(i);
            int index = i;
            float x = margin + i % 7 * (cell + 8 * s);
            float at = y + shift + i / 7 * (cell + 8 * s);
            cell("button:" + i, x, at, cell, i == selected, b.command.isBlank() ? null : b.icon, () -> {
                selected = index;
                focus = null;
            });
        }
        int size = config.inventory.size();
        int shown = size;
        if (size < Config.BUTTONS + Config.OWN_BUTTONS) {
            float x = margin + shown % 7 * (cell + 8 * s);
            float at = y + shift + shown / 7 * (cell + 8 * s);
            float below = at + cell + 66 * s - listBottom; // o campo do comando, logo embaixo desta linha
            cell("new", x, at, cell, false, null, () -> {
                InventoryButton b = new InventoryButton(Config.OWN_ICON, "");
                config.inventory.add(b);
                selected = size;
                focus = new Field(b, 0, new Input("", TEXT_LIMIT), v -> b.command = v);
                if (below > 0) scrollTo = scroll + below;
            });
            float half = cell * 0.16F, thick = Math.max(1, Math.round(2 * s));
            ink.rect(x + cell / 2 - half, at + cell / 2 - thick / 2, 2 * half, thick, 0xFFFFFFFF);
            ink.rect(x + cell / 2 - thick / 2, at + cell / 2 - half, thick, 2 * half, 0xFFFFFFFF);
            shown++;
            if (config.inventory.size() == Config.BUTTONS) ink.text(Style.DETAIL.at(s), t("Criar um botão", "Create a button"), x + cell + 14 * s, at + cell / 2 + 5 * s, Colors.argb(1, Colors.DIM));
        }
        y += (shown + 6) / 7 * (cell + 8 * s) + 10 * s;
        InventoryButton chosen = config.inventory.get(selected);
        field("command", chosen, 0, chosen.command, t("Vazio: este botão não aparece", "Empty: this button is not shown"),
                margin, y + shift, selected < Config.BUTTONS ? listWidth : listWidth - DEL * s, false, v -> chosen.command = v);
        if (selected >= Config.BUTTONS) cross("delete", margin + listWidth - DEL * s, y + shift, () -> {
            config.inventory.remove(chosen);
            selected = Math.max(0, selected - 1);
            focus = null;
        });
        y += 58 * s;
        int columns = 12;
        float small = Math.min(46 * s, (listWidth - (columns - 1) * 6 * s) / columns);
        for (int i = 0; i < Icons.ALL.size(); i++) {
            String icon = Icons.ALL.get(i);
            cell("icon:" + icon, margin + i % columns * (small + 6 * s), y + shift + i / columns * (small + 6 * s), small,
                    icon.equals(chosen.icon), icon, () -> chosen.icon = icon);
        }
        y += (Icons.ALL.size() + columns - 1) / columns * (small + 6 * s) + 16 * s;
        Type type = Style.LABEL.at(s);
        String reset = resetArmed ? t("Clique de novo para confirmar", "Click again to confirm") : t("Voltar ao padrão", "Restore defaults");
        pill("reset", reset, margin, y + shift, type.width(reset) + 34 * s, 36 * s, true, () -> {
            if (resetArmed) {
                config.inventory = Config.defaultButtons();
                selected = 0;
            }
            resetArmed = !resetArmed;
            focus = null;
        });
        return y + 50 * s;
    }

    private void cell(String name, float x, float y, float size, boolean on, String icon, Runnable action) {
        boolean over = listSpot(name, x, y, size, size, action);
        ink.round(x, y, size, size, 12 * s, Colors.argb(over ? 0.16 : 0.07, Colors.WHITE));
        if (on) ink.ring(x, y, size, size, 12 * s, Math.max(1, Math.round(1.5F * s)), 0xFFFFFFFF);
        float item = size * 0.62F;
        if (icon != null) items.add(new Item(Icons.get(icon), x + (size - item) / 2, y + (size - item) / 2, item));
    }

    // ---- rodapé

    private void footer(float y) {
        fade(Ease.expoOut((age(opened) - 0.15F) / 0.5F));
        Type value = Style.VALUE.at(s);
        String move = editing ? t("Voltar", "Back") : t("Configurar painéis", "Set up panels");
        float w = value.width(move) + 44 * s;
        boolean over = spot("move", margin, y - 22 * s, w, 44 * s, () -> {
            if (editing) leaveEditor();
            else minecraft.gui.setScreen(new HudEditor(this));
        });
        ink.round(margin, y - 22 * s, w, 44 * s, 22 * s, Colors.argb(1, over ? 0xD6D6D6 : Colors.WHITE));
        ink.text(value, move, margin + 22 * s, y + 5.4F * s, 0xFF000000);
        String marks = t("Marcas do mundo", "World marks");
        float marksX = margin + w + 12 * s;
        float marksW = value.width(marks) + 44 * s;
        boolean on = spot("marks", marksX, y - 22 * s, marksW, 44 * s, () -> minecraft.gui.setScreen(new MarksScreen(this)));
        if (on) ink.round(marksX, y - 22 * s, marksW, 44 * s, 22 * s, 0xFFFFFFFF);
        else ink.ring(marksX, y - 22 * s, marksW, 44 * s, 22 * s, Math.max(1, Math.round(s)), Colors.argb(0.6, Colors.WHITE));
        ink.text(value, marks, marksX + 22 * s, y + 5.4F * s, on ? 0xFF000000 : 0xFFFFFFFF);

        ink.fade(1); // o ajuste continua à vista enquanto o resto some
        Type label = Style.DETAIL.at(s);
        String name = t("Fundo dos painéis", "Panel background");
        float x = marksX + marksW + 36 * s;
        ink.shaded(label, name, x, y + 5 * s, Colors.argb(0.85, Colors.WHITE));
        sliderX = x + label.width(name) + 22 * s;
        sliderW = 150 * s;
        float part = (float) (config.panelBackground / MOST_DARK);
        spot("slider", sliderX - 10 * s, y - 16 * s, sliderW + 20 * s, 32 * s, () -> {
            sliding = true;
            slide();
        });
        ink.rect(sliderX, y - 1, sliderW, Math.max(2, 2 * s), Colors.argb(0.3, Colors.WHITE));
        ink.rect(sliderX, y - 1, sliderW * part, Math.max(2, 2 * s), 0xFFFFFFFF);
        ink.round(sliderX + sliderW * part - 7 * s, y - 7 * s, 14 * s, 14 * s, 7 * s, 0xFFFFFFFF);
        ink.shaded(label, Math.round(config.panelBackground * 100) + "%", sliderX + sliderW + 20 * s, y + 5 * s, 0xFFFFFFFF);
    }

    private void slide() {
        config.panelBackground = Math.round(Math.clamp((mx - sliderX) / sliderW, 0, 1) * MOST_DARK * 20) / 20.0;
        Hud.touch();
    }

    // ---- páginas

    private void open(Category next) {
        category = next;
        style = null;
        searching = editing = false;
        query = "";
        enterPage();
    }

    private void enterPage() {
        entered = System.nanoTime();
        warned = null;
        known();
        scroll = scrollTo = 0;
        keyboardRow = -1;
        capturing = null;
        focus = null;
        resetArmed = false;
    }

    /** Quais comandos do mod estão com a função desligada. */
    private void known() {
        off.clear();
        for (Command c : Commands.all()) if (KeyCommands.off(c)) off.add(c);
    }

    @Override
    protected void init() { known(); }

    private void leaveEditor() {
        editing = false;
        enterPage();
    }

    private void startSearch(String text) {
        if (!searching) {
            editing = false;
            searching = true;
            enterPage();
        }
        Input input = new Input(query, SEARCH_LIMIT);
        input.type(text);
        focus = new Field(this, 0, input, this::search);
        search(input.text());
    }

    private void search(String text) {
        query = text;
        scroll = scrollTo = 0;
        keyboardRow = -1;
    }

    private void stopSearch() {
        PlayStyle before = style;
        open(category);
        style = before;
    }

    // ---- mouse e teclado

    private void pointer(double x, double y) {
        double gui = minecraft.getWindow().getGuiScale();
        mx = (float) (x * gui);
        my = (float) (y * gui);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        pointer(event.x(), event.y());
        if (capturing != null) {
            Shortcut k = capturing;
            capturing = null;
            // Botão esquerdo e direito servem para jogar e para mexer no menu
            if (event.button() > 1) {
                bind(k, InputConstants.Type.MOUSE.getOrCreate(event.button()));
                return true;
            }
        }
        if (event.button() != 0) return false;
        for (Spot p : spots.reversed()) {
            if (!p.has(mx, my)) continue;
            if (!p.name.equals("reset")) resetArmed = false;
            p.action.run();
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        resetArmed = false;
        focus = null;
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!sliding) return false;
        pointer(event.x(), event.y());
        slide();
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        sliding = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scrollTo = Math.clamp(scrollTo - (float) scrollY * 96 * s, 0, Math.max(0, content - (listBottom - listTop)));
        return true;
    }

    private void bind(Shortcut k, InputConstants.Key key) {
        k.key = key.getName();
        k.shift = minecraft.hasShiftDown();
        k.ctrl = minecraft.hasControlDown();
        k.alt = minecraft.hasAltDown();
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (capturing != null) return true;
        if (focus == null) {
            if (editing || event.codepoint() == ' ') return true;
            startSearch(event.codepointAsString());
            return true;
        }
        edit(() -> focus.input.type(event.codepointAsString()));
        return true;
    }

    private void edit(Runnable change) {
        change.run();
        focus.change.accept(focus.input.text());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (capturing != null) {
            // Shift, Ctrl e Alt sozinhos: espera a tecla que vem com eles
            if (key >= GLFW.GLFW_KEY_LEFT_SHIFT && key <= GLFW.GLFW_KEY_RIGHT_SUPER) return true;
            Shortcut k = capturing;
            capturing = null;
            if (key != GLFW.GLFW_KEY_ESCAPE) bind(k, InputConstants.getKey(event));
            return true;
        }
        if (key == GLFW.GLFW_KEY_F && event.hasControlDown()) {
            startSearch("");
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (searching) stopSearch();
            else if (focus != null) focus = null;
            else if (editing) leaveEditor();
            else if (style() != null) {
                style = null;
                enterPage();
            } else onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            pick(key == GLFW.GLFW_KEY_UP ? -1 : 1);
            return true;
        }
        if (focus == null) return browse(event);
        type(event);
        return true;
    }

    private void type(KeyEvent event) {
        Input input = focus.input;
        boolean shift = event.hasShiftDown();
        if (event.isSelectAll()) input.selectAll();
        else if (event.isCopy()) copy(input);
        else if (event.isCut()) {
            copy(input);
            edit(() -> input.type(""));
        } else if (event.isPaste()) edit(() -> input.type(minecraft.keyboardHandler.getClipboard()));
        else switch (event.key()) {
            case GLFW.GLFW_KEY_BACKSPACE -> edit(() -> input.erase(-1));
            case GLFW.GLFW_KEY_DELETE -> edit(() -> input.erase(1));
            case GLFW.GLFW_KEY_LEFT -> input.move(-1, shift);
            case GLFW.GLFW_KEY_RIGHT -> input.move(1, shift);
            case GLFW.GLFW_KEY_HOME -> input.home(shift);
            case GLFW.GLFW_KEY_END -> input.end(shift);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                if (!searching || !press()) focus = null;
            }
            default -> { }
        }
    }

    private void copy(Input input) {
        if (!input.selected().isEmpty()) minecraft.keyboardHandler.setClipboard(input.selected());
    }

    /** Sem campo escolhido: setas trocam de página, Enter e espaço ligam a linha marcada. */
    private boolean browse(KeyEvent event) {
        int key = event.key();
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            List<Category> all = Arrays.asList(Category.values());
            int next = all.indexOf(category);
            do next = Math.floorMod(next + (key == GLFW.GLFW_KEY_LEFT ? -1 : 1), all.size());
            while (empty(all.get(next)));
            open(all.get(next));
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE) return press();
        return false;
    }

    private static boolean empty(Category c) { return c != Category.COMMANDS && Feature.all().stream().noneMatch(f -> f.category() == c); }

    /** Só nas páginas em que cada linha é uma função. */
    private boolean plain() { return !editing && (searching || category != Category.KEYS); }

    private void pick(int by) {
        if (!plain() || lines.isEmpty()) return;
        keyboardRow = Math.clamp(keyboardRow + by, 0, lines.size() - 1);
        Line now = lines.get(keyboardRow);
        float seen = listBottom - listTop;
        if (now.at < scrollTo) scrollTo = now.at;
        else if (now.at + now.tall > scrollTo + seen) scrollTo = now.at + now.tall - seen;
    }

    private boolean press() {
        if (!plain() || keyboardRow < 0 || keyboardRow >= lines.size()) return false;
        lines.get(keyboardRow).action.run();
        return true;
    }

    @Override
    public void removed() {
        config.shortcuts.removeIf(k -> k.key.isEmpty() && Shortcuts.command(k.command).isEmpty());
        config.aliases.removeIf(a -> Shortcuts.command(a.name).isEmpty() && Shortcuts.command(a.command).isEmpty());
        for (List<Alias> list : List.of(config.chatHidden, config.chatAlerts, config.chatWords)) list.removeIf(a -> a.name.isBlank());
        config.save();
        Hud.touch();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
