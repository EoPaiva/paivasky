package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Keys;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.PanelLook;
import com.exemplo.paivapack.core.PanelShelf;
import com.exemplo.paivapack.core.PanelShelf.Filter;
import com.exemplo.paivapack.core.Arrange;
import com.exemplo.paivapack.core.HudState;
import com.exemplo.paivapack.core.LayoutFile;
import com.exemplo.paivapack.core.Layouts;
import com.exemplo.paivapack.core.Place;
import com.exemplo.paivapack.core.Steps;
import com.exemplo.paivapack.core.Search;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.core.Tidy;
import com.exemplo.paivapack.core.Tint;
import com.exemplo.paivapack.inventory.Icons;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.ui.MenuScreen;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Arrastar os painéis, mudar o tamanho com a roda do mouse, devolver ao lugar com o botão direito e arrumar de uma vez os que ficaram tortos
 * ou por cima de outra coisa. Tudo em pontos reais da tela. A arrumação com comparar e manter vem do sb-ui-kit (MIT, SB Mod Menu).
 */
public final class HudEditor extends Screen {
    private static final float SNAP = 9;
    private static final float EDGE = 8;
    /** A diferença que a arrumação trata como erro de quem arrastou. */
    private static final float NEAR = 14;
    private static final int NIGHT = 0xFF070312;
    /** O que não é painel e também ocupa lugar. */
    private static final String BOARD = "*placar";
    private static final String TALK = "*chat";

    /** Solto a menos que isto de onde foi pego, foi só um clique. */
    private static final int STILL = 4;

    private final Screen back;
    /** O painel que já abre com os ajustes; vazio para nenhum. */
    private String first;
    private final Ink ink = new Ink();
    private final Ink paper = new Ink();
    private Sheet sheet;
    /** De quem são os ajustes abertos; nulo se são os tamanhos. */
    private Panel chosen;
    private boolean sheetRight;
    private boolean dragged;
    /** Algo da barra que se clica, em pontos da tela. */
    private record Word(String id, float x, float y, float w, float h, Runnable run) {
        boolean has(int px, int py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }

    private record Icon(String name, float x, float y, float size) { }

    private List<Panel> all = List.of();
    /** Os do grupo escolhido: só eles se movem. */
    private List<Panel> panels = List.of();
    private final List<Word> words = new ArrayList<>();
    private PanelGroup group;
    private Panel held;
    private int gripX;
    private int gripY;
    private int fromX;
    private int fromY;
    /** Onde riscar a linha do encaixe, ou -1. */
    private int guideX = -1;
    private int guideY = -1;
    private float dark;
    /** O que a lista de painéis mostra. */
    private Filter filter = Filter.ALL;
    /** O que foi digitado na lista. */
    private String query = "";
    private Steps<String> steps;
    /** Escolhidos com Shift e clique, ou com o retângulo: andam juntos. */
    private final Set<String> together = new java.util.LinkedHashSet<>();
    /** Onde estava cada um dos que andam agora, quando o arraste começou. */
    private Map<Panel, Arrange.Box> moving = Map.of();
    /** O canto em que o retângulo de escolher começou; nulo sem ele. */
    private int[] corner;
    private int[] pointer = new int[2];
    /** Como tudo estava no último tique. */
    private String now = "";
    /** O layout que falta confirmar para apagar. */
    private String sure = "";
    /** Um recado para a folha dos layouts, uma vez. */
    private String said = "";
    private final List<Icon> icons = new ArrayList<>();
    private final Kit k = new Kit(ink);
    /** Onde está a barra; vazia enquanto ela não aparece. */
    private float[] bar = new float[4];
    /** Onde a barra foi posta à mão; nulo enquanto ela escolhe sozinha. */
    private float[] moved;
    /** Por onde a barra está sendo arrastada, contado do canto dela. */
    private float[] grip;
    /** O que a arrumação propõe para o grupo aberto. */
    private Tidy.Plan plan = new Tidy.Plan(List.of(), List.of());
    private boolean tidying;
    /** Os que o jogador mandou deixar onde estão, só desta vez. */
    private final Set<String> kept = new HashSet<>();
    private String picked = "";
    /** A tela acabou de abrir ou de mudar de tamanho. */
    private boolean resized;
    private boolean comparing;
    /** De 0, como está, a 1, como fica. */
    private float shown;

    public HudEditor(Screen back) { this(back, ""); }

    /** @param panel o que já abre com os ajustes à vista */
    public HudEditor(Screen back, String panel) {
        super(Component.literal(t("Configurar painéis", "Set up panels")));
        this.back = back;
        first = panel;
    }

    /** A tecla abre o editor em qualquer lugar, e por cima de um baú sem fechá-lo no servidor. */
    public static void register(KeyMapping.Category category) {
        KeyMapping key = Keys.add("paineis", InputConstants.KEY_F7, category);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) if (mc.gui.screen() == null && mc.player != null) mc.gui.setScreen(new HudEditor(null));
        });
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?>)) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if (!key.matches(event) || screen.getFocused() instanceof EditBox) return true;
                mc.gui.setScreen(new HudEditor(screen));
                return false;
            });
        });
    }

    /** O baú que está atrás, se o servidor ainda o tem aberto. */
    private AbstractContainerScreen<?> chest() { return back instanceof AbstractContainerScreen<?> c && minecraft.player != null && minecraft.player.containerMenu == c.getMenu() ? c : null; }

    @Override
    public void resize(int width, int height) {
        if (chest() != null) chest().resize(width, height);
        super.resize(width, height);
    }

    private int px(double gui) { return (int) Math.round(gui * minecraft.getWindow().getGuiScale()); }

    private int screenW() { return minecraft.getWindow().getWidth(); }

    private int screenH() { return minecraft.getWindow().getHeight(); }

    @Override
    protected void init() {
        all = Hud.enabled();
        if (group == null) {
            // Abre no grupo que está na tela agora
            Map<PanelGroup, Integer> now = new EnumMap<>(PanelGroup.class);
            for (Panel p : all) if (!p.rows().isEmpty()) now.merge(PanelGroup.of(p.id), 1, Integer::sum);
            now.remove(PanelGroup.GENERAL);
            group = now.isEmpty() ? PanelGroup.GENERAL : Collections.max(now.entrySet(), Map.Entry.comparingByValue()).getKey();
        }
        for (Panel p : all) p.showSample();
        if (steps == null) steps = new Steps<>(now = state());
        resized = true;
        Panel asked = all.stream().filter(p -> p.id.equals(first)).findFirst().orElse(null);
        first = "";
        choose(asked == null ? group : PanelGroup.of(asked.id));
        if (asked != null) open(asked);
    }

    private void open(Panel p) {
        Config c = PaivaPack.config();
        PanelLook look = c.look(p.id);
        chosen = p;
        sheetRight = p.left() + p.width() / 2 < screenW() / 2;
        Sheet s = sheet = new Sheet(p.name(), this::remeasure, () -> sheet = null);
        s.toggle(t("Mostrar este painel", "Show this panel"), "shown", () -> !Hud.hidden(p), v -> away(p, !v));
        place(s, p);
        p.settings(s);
        s.head(t("Painel", "Panel"))
                .percent(t("Tamanho de tudo", "Overall size"), PanelLook.LEAST, PanelLook.MOST, () -> look.size, v -> look.size = v)
                .percent(t("Largura", "Width"), 0.5, 2, () -> look.width, v -> look.width = v)
                .percent(t("Espaço entre as linhas", "Line spacing"), 0.7, 1.6, () -> look.spacing, v -> look.spacing = v)
                .percent(t("Fundo", "Background"), 0, PanelLook.SOLID, () -> look.background < 0 ? c.panelBack() : look.background, v -> look.background = v)
                .toggle(t("Mesmo fundo dos outros", "Same background as the others"), () -> look.background < 0, v -> look.background = v ? PanelLook.NORMAL : c.panelBack())
                .percent(t("Opacidade", "Opacity"), 0.2, 1, () -> look.opacity, v -> look.opacity = v)
                .color(t("Cor do fundo", "Background color"), Colors.BLACK, () -> look.backColor, v -> look.backColor = v)
                .percent(t("Cantos redondos", "Round corners"), 0, 2, () -> look.corners, v -> look.corners = v)
                .percent(t("Linha em volta", "Border line"), 0, 1, () -> look.rim, v -> look.rim = v)
                .slider(t("Grossura da linha", "Border thickness"), 1, 5, 0.5, () -> look.thick, v -> look.thick = v, Sheet::number)
                .color(t("Cor da linha em volta", "Border color"), Colors.WHITE, () -> look.rimColor, v -> look.rimColor = v)
                .percent(t("Espaço por dentro", "Inner space"), 0.3, PanelLook.PAD, () -> look.pad, v -> look.pad = v)
                .percent(t("Tamanho das letras", "Text size"), 0.6, 1.8, () -> look.letters, v -> look.letters = v)
                .percent(t("Sombra das letras", "Text shadow"), 0, 1, () -> look.shade < 0 ? c.textShadow : look.shade, v -> look.shade = v)
                .toggle(t("Números curtos (1.2M)", "Short numbers (1.2M)"), "brief", () -> look.brief, v -> look.brief = v)
                .toggle(t("Título", "Title"), () -> look.title, v -> look.title = v)
                .percent(t("Tamanho do título", "Title size"), 0.6, 2.5, () -> look.head, v -> look.head = v)
                .choice(t("Texto", "Text"), List.of("Normal", t("Esquerda", "Left"), t("Meio", "Middle"), t("Direita", "Right")), () -> look.align, v -> look.align = v)
                .color(t("Cor do título", "Title color"), Colors.WHITE, () -> look.titleColor, v -> look.titleColor = v)
                .color(t("Cor dos nomes", "Name color"), Colors.WHITE, () -> look.nameColor, v -> look.nameColor = v)
                .color(t("Cor dos números", "Number color"), Colors.WHITE, () -> look.valueColor, v -> look.valueColor = v);
        List<String> rows = new ArrayList<>(p.named() ? p.rows().stream().map(Row::label).filter(k -> !k.isBlank()).distinct().toList() : List.of());
        for (String k : look.hidden) if (!rows.contains(k)) rows.add(k);
        if (p.indent() == 0 && c.panelIcons) s.toggle(t("Item em cada linha", "Item on each line"), "icons", () -> look.icons, v -> look.icons = v);
        s.button(t("Deixar compacto", "Make it compact"), () -> {
            look.title = look.icons = false;
            look.spacing = 0.85;
            look.pad = 0.6;
        });
        if (!rows.isEmpty()) s.head(t("Linhas: quais e em que ordem", "Lines: which and in what order"));
        List<String> now = look.sorted(rows, k -> k);
        for (String k : now) s.row(k, () -> !look.hidden.contains(k), v -> look.show(k, v), by -> {
            look.move(now, k, by);
            again(p);
        });
        if (!look.order.isEmpty()) s.button(t("Voltar à ordem de sempre", "Back to the usual order"), () -> {
            look.order = new ArrayList<>();
            again(p);
        });
        s.head("").button(t("Usar este visual em todos", "Use this look on all panels"), () -> {
            for (Panel other : all) {
                if (other == p) continue;
                PanelLook next = look.copy();
                next.hidden = c.look(other.id).hidden;
                next.order = c.look(other.id).order;
                c.looks.put(other.id, next);
            }
        }).button(t("Abrir a função", "Open the feature"), () -> minecraft.gui.setScreen(MenuScreen.looking(p.name()))).button(t("Devolver ao lugar", "Put it back in place"), p::goHome).button(t("Voltar ao tamanho normal", "Reset the size"), () -> look.size = 1).button(t("Voltar às cores e letras normais", "Reset colors and text"), () -> {
            PanelLook next = new PanelLook();
            next.size = look.size;
            next.width = look.width;
            next.hidden = look.hidden;
            next.order = look.order;
            c.looks.put(p.id, next);
            open(p);
        }).button(t("Voltar tudo ao normal", "Reset everything"), () -> {
            c.looks.remove(p.id);
            p.forget();
            open(p);
        });
    }

    /** Onde ele fica: em número, preso a um lado, no meio ou travado. */
    private void place(Sheet s, Panel p) {
        s.head(t("Lugar", "Place")).toggle(t("Travar no lugar", "Lock in place"), "locked", p::locked, v -> {
            var locked = PaivaPack.config().lockedPanels;
            if (v) locked.add(p.id);
            else locked.remove(p.id);
        });
        s.amount(p.across() == Place.END ? t("Distância da direita", "Distance from the right") : p.across() == Place.MIDDLE ? t("Distância do meio", "Distance from the middle") : "X", "x",
                () -> Place.far(p.across(), p.left(), screenW(), p.width()), v -> put(p, Place.near(p.across(), (int) v, screenW(), p.width()), p.top()));
        s.amount(p.down() == Place.END ? t("Distância de baixo", "Distance from the bottom") : p.down() == Place.MIDDLE ? t("Distância do meio, na altura", "Distance from the middle, up and down") : "Y", "y",
                () -> Place.far(p.down(), p.top(), screenH(), p.height()), v -> put(p, p.left(), Place.near(p.down(), (int) v, screenH(), p.height())));
        s.choice(t("Preso ao lado", "Held to the side"), List.of(t("Solto", "Free"), t("Esquerda", "Left"), t("Meio", "Middle"), t("Direita", "Right")), p::across, v -> hold(p, v, p.down()));
        s.choice(t("Preso na altura", "Held up or down"), List.of(t("Solto", "Free"), t("Topo", "Top"), t("Meio", "Middle"), t("Base", "Bottom")), p::down, v -> hold(p, p.across(), v));
        s.pair("centerX", t("Pôr no meio, de lado", "Center across"), () -> put(p, (screenW() - p.width()) / 2, p.top()), "centerY", t("No meio, na altura", "Center up and down"), () -> put(p, p.left(), (screenH() - p.height()) / 2));
    }

    private void hold(Panel p, int across, int down) {
        if (p.empty()) return;
        p.hold(across, down, screenW(), screenH());
        again(p);
    }

    /** A folha do mesmo painel, refeita sem sair de onde estava. */
    private void again(Panel p) {
        Sheet old = sheet;
        open(p);
        sheet.follow(old);
    }

    /** Põe onde foi pedido, sem sair da tela. O travado não se mexe. */
    private void put(Panel p, int x, int y) {
        if (p.empty() || p.locked()) return;
        p.moveTo(Math.clamp(x, 0, Math.max(0, screenW() - p.width())), Math.clamp(y, 0, Math.max(0, screenH() - p.height())), screenW(), screenH());
    }

    private void away(Panel p, boolean away) {
        var hidden = PaivaPack.config().hiddenPanels;
        if (hidden.contains(p.id) != away) change(() -> {
            if (away) hidden.add(p.id);
            else hidden.remove(p.id);
        });
    }

    private void change(Runnable next) {
        next.run();
        Hud.visibility();
    }

    // ---- desfazer e refazer

    private static String state() { return HudState.of(PaivaPack.config()); }

    @Override
    public void tick() {
        now = state();
        steps.see(now, held != null || sheet != null && sheet.busy());
    }

    private void undo() { back(steps.undo(state())); }

    private void redo() { back(steps.redo(state())); }

    private void back(String state) {
        if (state == null) return;
        HudState.back(PaivaPack.config(), state);
        now = state;
        kept.clear();
        Hud.visibility();
        remeasure();
        Sheet old = sheet;
        if (listed()) list();
        else if (sheet != null && chosen != null) {
            open(chosen);
            sheet.follow(old);
        }
    }

    // ---- vários juntos

    private List<Panel> chosenMany() { return panels.stream().filter(p -> together.contains(p.id) && here(p) && !p.empty()).toList(); }

    private static Arrange.Box box(Panel p) { return new Arrange.Box(p.left(), p.top(), p.width(), p.height()); }

    /** Os que vão andar: o que foi pego, ou todos os escolhidos se ele é um deles. Os travados ficam. */
    private Map<Panel, Arrange.Box> movers(Panel p) {
        Map<Panel, Arrange.Box> all = new HashMap<>();
        for (Panel o : together.contains(p.id) ? chosenMany() : List.of(p)) if (!o.locked()) all.put(o, box(o));
        return all;
    }

    private void shift(Map<Panel, Arrange.Box> from, int dx, int dy) {
        int[] by = Arrange.together(List.copyOf(from.values()), dx, dy, screenW(), screenH());
        from.forEach((p, b) -> p.moveTo(b.x() + by[0], b.y() + by[1], screenW(), screenH()));
    }

    private void align(Arrange.Side side) {
        List<Panel> many = chosenMany();
        List<Arrange.Box> boxes = many.stream().map(HudEditor::box).toList();
        for (Panel p : many) {
            Arrange.Box to = Arrange.line(box(p), boxes, side);
            put(p, to.x(), to.y());
        }
    }

    private void lockAll() {
        var locked = PaivaPack.config().lockedPanels;
        if (locked.containsAll(together)) locked.removeAll(together);
        else locked.addAll(together);
    }

    private boolean listed() { return sheet != null && sheet.title().equals(t("Lista de painéis", "Panel list")); }

    /** Todos os painéis, até os ocultos e os de função desligada: daqui qualquer um volta. */
    private void list() { list(false); }

    /** @param sure já pediu para voltar tudo ao de fábrica, e falta confirmar */
    private void list(boolean sure) {
        var hidden = PaivaPack.config().hiddenPanels;
        Sheet s = new Sheet(t("Lista de painéis", "Panel list"), this::remeasure, () -> sheet = null);
        if (listed()) s.follow(sheet);
        chosen = null;
        sheetRight = true;
        sheet = s;
        s.head(query.isEmpty() ? t("Digite para buscar pelo nome", "Type to search by name") : t("Busca: ", "Search: ") + query);
        s.choice(t("Mostrar na lista", "Show in the list"), List.of(t("Todos", "All"), t("Na tela", "On screen"), t("Ocultos", "Hidden"), t("Sem dados", "No data"), t("Desligados", "Off"), t("Travados", "Locked")),
                filter::ordinal, v -> {
                    filter = Filter.values()[v];
                    list();
                });
        boolean none = true;
        for (PanelGroup g : PanelGroup.values()) {
            List<Panel> here = Hud.registered().stream().filter(p -> PanelGroup.of(p.id) == g && filter.has(state(p)) && Search.matches(p.names(), query))
                    .sorted(Comparator.comparing(Panel::name)).toList();
            if (here.isEmpty()) continue;
            none = false;
            s.head(g.label());
            for (Panel p : here) {
                if (p.on.getAsBoolean()) s.entry(p.name(), p.id, () -> !Hud.hidden(p), v -> {
                    away(p, !v);
                    list();
                }, () -> {
                    choose(g);
                    open(p);
                });
                else s.entry(p.name() + t(" (função desligada)", " (feature off)"), p.id, () -> !Hud.hidden(p), v -> {
                    away(p, !v);
                    list();
                }, () -> minecraft.gui.setScreen(MenuScreen.looking(p.name())));
            }
            List<String> gone = here.stream().filter(Hud::hidden).map(p -> p.id).toList();
            if (gone.size() > 1) s.button(t("Mostrar os ocultos: ", "Show hidden: ") + g.label(), () -> {
                change(() -> hidden.removeAll(gone));
                list();
            });
        }
        if (none) s.head(t("Nenhum painel assim", "No panel like that"));
        s.head("");
        if (steps.canUndo(now)) s.button(t("Desfazer (Ctrl+Z)", "Undo (Ctrl+Z)"), this::undo);
        if (steps.canRedo()) s.button(t("Refazer (Ctrl+Y)", "Redo (Ctrl+Y)"), this::redo);
        s.button(sure ? t("Clique de novo para confirmar", "Click again to confirm") : t("Todos no lugar e no visual de fábrica", "All panels back to factory"), () -> {
            if (sure) {
                Config c = PaivaPack.config();
                c.panels.clear();
                c.looks.clear();
                c.lockedPanels.clear();
                c.hiddenPanels.clear();
                Hud.visibility();
            }
            list(!sure);
        });
        if (!hidden.isEmpty()) s.button(t("Mostrar todos os ocultos", "Show all hidden"), () -> {
            change(hidden::clear);
            list();
        });
    }

    // ---- os layouts

    private void layouts() {
        Config c = PaivaPack.config();
        Sheet old = sheet;
        Sheet s = sheet("Layouts");
        s.note(t("Um layout guarda o lugar e o visual de todos os painéis. Mexer em um não muda os outros.", "A layout keeps the place and look of every panel. Changing one leaves the others alone."), Kit.SOFT);
        s.toggle(t("Trocar sozinho pela atividade", "Switch by activity"), "auto", LayoutKeeper::auto, v -> {
            LayoutKeeper.auto(v);
            layouts();
        });
        if (LayoutKeeper.auto() && c.layouts.size() > 1) s.note(t("Escolher um aqui é para mexer nele. Ao sair, a atividade decide.", "Picking one here is for changing it. After you leave, the activity decides."), Kit.SOFT);
        s.head(t("Seus layouts", "Your layouts"));
        c.layouts.forEach((id, l) -> s.link(l.label(), "layout:" + id, id.equals(c.layoutNow) ? t("Em uso", "In use") : t("Usar", "Use"), () -> {
            if (!id.equals(c.layoutNow)) choose(id);
        }));
        String id = c.layoutNow;
        Layouts.Layout l = c.layouts.get(id);
        s.head(t("Em uso: ", "In use: ") + l.label());
        if (!id.equals(Layouts.GENERAL)) {
            s.text(t("Nome", "Name"), "name", () -> l.name, v -> {
                Layouts.rename(c, id, v);
                layouts();
            });
            s.head(t("Usar em", "Use in"));
            for (Layouts.Activity a : Layouts.Activity.values()) s.toggle(a.label(), "in:" + a, () -> l.where.contains(a), v -> Layouts.use(c, id, a, v));
        } else s.note(t("O Geral vale em todo lugar que não tem um layout só dele.", "General is used wherever no other layout is."), Kit.SOFT);
        s.head("").button(t("Fazer uma cópia para mexer", "Make a copy to change"), () -> fresh(l.label(), Layouts.state(c, id)));
        if (!id.equals(Layouts.GENERAL)) s.button(sure.equals(id) ? t("Clique de novo para apagar", "Click again to delete") : t("Apagar este", "Delete this one"), () -> {
            if (sure.equals(id)) {
                Layouts.remove(c, id);
                LayoutKeeper.forget(id);
                swapped();
            } else sure = id;
            layouts();
        });
        s.pair("copy", t("Copiar para enviar", "Copy to share"), () -> {
            minecraft.keyboardHandler.setClipboard(LayoutFile.write(l.label(), HudState.take(c).shared(Hud.fixedRows())));
            said = t("Copiado. É só colar no Discord.", "Copied. Just paste it anywhere.");
            layouts();
        }, "paste", t("Colar um recebido", "Paste one you got"), this::paste);
        if (!said.isEmpty()) s.note(said, Kit.ACCENT);
        said = "";
        if (old != null && old.title().equals(s.title())) s.follow(old);
    }

    private Sheet sheet(String title) {
        chosen = null;
        sheetRight = true;
        return sheet = new Sheet(title, this::remeasure, () -> sheet = null);
    }

    private void choose(String id) {
        LayoutKeeper.choose(id);
        swapped();
        layouts();
    }

    /** Outro layout está em uso: desfazer não pode misturar os dois. */
    private void swapped() {
        steps = new Steps<>(now = state());
        sure = "";
        kept.clear();
        together.clear();
        Hud.visibility();
        remeasure();
    }

    private void fresh(String name, HudState state) {
        String id = Layouts.add(PaivaPack.config(), name, state);
        if (id != null) choose(id);
        else {
            said = t("Já há muitos layouts. Apague um antes.", "Too many layouts. Delete one first.");
            layouts();
        }
    }

    /** O que veio de fora é mostrado antes, e nada muda até o jogador escolher. */
    private void paste() {
        Config c = PaivaPack.config();
        LayoutFile.Read got;
        try {
            got = LayoutFile.read(minecraft.keyboardHandler.getClipboard(), Hud.registered().stream().map(p -> p.id).toList());
        } catch (IllegalArgumentException e) {
            said = e.getMessage();
            layouts();
            return;
        }
        Sheet s = sheet(t("Layout recebido", "Layout you got"));
        int differs = got.state().differs(HudState.take(c)).size();
        s.head(got.name().isEmpty() ? "Layout" : got.name());
        s.note(differs == 0 ? t("É igual ao que está em uso.", "It is the same as the one in use.") : differs + t(" painéis ficam diferentes do que está em uso.", " panels differ from the one in use."), Kit.TEXT);
        if (!got.unknown().isEmpty()) s.note(t("Esta versão não tem, e ficam de fora: ", "This version does not have, and leaves out: ") + String.join(", ", got.unknown()), Kit.WARN);
        if (!got.ignored().isEmpty()) s.note(t("Não é visual, e foi ignorado: ", "Not visual, and ignored: ") + String.join(", ", got.ignored()), Kit.WARN);
        s.head("").button(t("Guardar como um novo", "Keep as a new one"), () -> fresh(got.name(), got.state()));
        s.button(t("Trocar o que está em uso", "Replace the one in use"), () -> {
            // o de antes fica guardado: trocar nunca perde nada
            if (Layouts.add(c, c.layouts.get(c.layoutNow).label() + t(" antes", " before"), HudState.take(c)) == null) said = t("Já há muitos layouts. Apague um antes.", "Too many layouts. Delete one first.");
            else {
                got.state().put(c);
                swapped();
            }
            layouts();
        });
        s.button(t("Cancelar", "Cancel"), this::layouts);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (sheet != null && sheet.type(event.codepointAsString())) return true;
        if (!listed()) return false;
        if (query.length() < 32) query += event.codepointAsString();
        list();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (sheet != null && sheet.typeKey(event.key())) return true;
        if (minecraft.hasControlDown() && (event.key() == GLFW.GLFW_KEY_Z || event.key() == GLFW.GLFW_KEY_Y)) {
            if (event.key() == GLFW.GLFW_KEY_Y || minecraft.hasShiftDown()) redo();
            else undo();
            return true;
        }
        int by = minecraft.hasShiftDown() ? 10 : 1;
        int dx = event.key() == GLFW.GLFW_KEY_LEFT ? -1 : event.key() == GLFW.GLFW_KEY_RIGHT ? 1 : 0;
        int dy = event.key() == GLFW.GLFW_KEY_UP ? -1 : event.key() == GLFW.GLFW_KEY_DOWN ? 1 : 0;
        if (dx != 0 || dy != 0) {
            if (tidying) step(dx + dy);
            else nudge(dx * by, dy * by);
            return true;
        }
        if (tidying && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) {
            apply();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_BACKSPACE && listed() && !query.isEmpty()) {
            query = query.substring(0, query.offsetByCodePoints(query.length(), -1));
            list();
            return true;
        }
        return super.keyPressed(event);
    }

    /** As setas movem o painel que está sendo ajustado ou os escolhidos, um ponto por vez, ou dez com Shift. */
    private void nudge(int dx, int dy) {
        if (sheet != null && chosen != null) put(chosen, chosen.left() + dx, chosen.top() + dy);
        else if (sheet == null && !together.isEmpty()) chosenMany().stream().findFirst().ifPresent(p -> shift(movers(p), dx, dy));
    }

    // ---- a arrumação

    /** O que propor para os do grupo, com tudo o mais que está na tela no caminho. */
    private void plan(List<Panel> visible, List<Panel> mine, int w, int h, float s) {
        List<Tidy.Box> boxes = new ArrayList<>();
        int[] board = Occupied.board();
        int[] talk = Occupied.chat();
        if (board != null) boxes.add(new Tidy.Box(BOARD, w - board[2], board[0], board[2], board[1] - board[0], false));
        if (talk != null) boxes.add(new Tidy.Box(TALK, 0, talk[0], talk[2], talk[1] - talk[0], false));
        for (Panel p : visible) if (!p.empty()) boxes.add(new Tidy.Box(p.id, p.left(), p.top(), p.width(), p.height(), p.placed() && !p.locked() && mine.contains(p)));
        plan = Tidy.of(boxes, w, h, Math.round(EDGE * s), Math.max(1, Math.round(2 * s)), Math.round(NEAR * s), kept);
    }

    private Tidy.Change change(String id) { return plan.changes().stream().filter(c -> c.id().equals(id)).findFirst().orElse(null); }

    /** O que vale a pena ver um a um: o que muda e o que o jogador mandou deixar. */
    private List<String> tour() {
        List<String> ids = new ArrayList<>(plan.changes().stream().map(Tidy.Change::id).toList());
        for (String id : kept) if (!ids.contains(id) && panels.stream().anyMatch(p -> p.id.equals(id))) ids.add(id);
        return ids;
    }

    private void step(int by) {
        List<String> ids = tour();
        if (!ids.isEmpty()) picked = ids.get(Math.floorMod(ids.indexOf(picked) + by, ids.size()));
    }

    private void tidy(boolean on) {
        tidying = on;
        sheet = null;
        kept.clear();
        shown = 0;
        picked = on && !plan.changes().isEmpty() ? plan.changes().getFirst().id() : "";
    }

    private void apply() {
        if (plan.changes().isEmpty()) return;
        for (Tidy.Change c : plan.changes()) {
            Panel p = named(c.id());
            put(p, c.x(), c.y());
        }
        tidying = false;
        kept.clear();
    }

    private Panel named(String id) { return all.stream().filter(p -> p.id.equals(id)).findFirst().orElseThrow(); }

    private String why(Tidy.Change c) {
        String other = c.other().equals(BOARD) ? t("o placar", "the scoreboard") : c.other().equals(TALK) ? t("o chat", "the chat") : c.other().isEmpty() ? "" : named(c.other()).name();
        return switch (c.why()) {
            case COVERS -> t("Está por cima de: ", "It covers: ") + other + t(". Vai para o lugar livre mais perto.", ". It goes to the nearest free spot.");
            case CROOKED -> t("Quase na mesma linha de: ", "Almost in line with: ") + other + t(". Fica alinhado.", ". It gets lined up.");
            case OUT -> t("Colado demais na borda. Ganha a margem dos outros.", "Too close to the edge. It gets the same margin as the others.");
        };
    }

    /** No editor, quem está vazio mostra um exemplo: isso não conta como ter dados. */
    private static PanelShelf.Panel state(Panel p) { return new PanelShelf.Panel(p.on.getAsBoolean(), Hud.hidden(p), p.live(), p.locked()); }

    /** Os ocultos não ocupam lugar, a não ser o que está sendo ajustado. */
    private boolean here(Panel p) { return p == chosen && sheet != null || !Hud.hidden(p); }

    /** Os tamanhos do que não é painel, e o que vale para todos eles. */
    private void sizes() {
        Config c = PaivaPack.config();
        chosen = null;
        sheetRight = true;
        Sheet s = sheet = new Sheet(t("Visual do mod", "Mod look"), this::remeasure, () -> sheet = null);
        s.head(t("Cores", "Colors"));
        for (Tint k : Tint.values()) s.color(k.label(), k.normal, () -> c.tints.getOrDefault(k, -1), v -> {
            if (v < 0) c.tints.remove(k);
            else c.tints.put(k, v);
        });
        s.percent(t("Sombra das letras", "Text shadow"), 0, 1, () -> c.textShadow, v -> c.textShadow = v);
        s.head(t("Painéis", "Panels"));
        size(s, Size.PANELS);
        s.toggle(t("Moldura colorida", "Colored frame"), () -> c.panelFrame, v -> c.panelFrame = v);
        s.toggle(t("Encaixe ao arrastar", "Snap while dragging"), () -> c.panelSnap, v -> c.panelSnap = v);
        s.toggle(t("Ícones nas linhas", "Icons in the lines"), () -> c.panelIcons, v -> c.panelIcons = v);
        s.percent(t("Fundo de todos", "Background of all"), 0, PanelLook.SOLID, c::panelBack, c::panelBack);
        s.head(t("Menus", "Menus"));
        for (Size k : new Size[] {Size.MENUS, Size.BOARDS, Size.ITEMS, Size.TOOLTIPS, Size.SLOTS, Size.CARDS}) size(s, k);
        s.head(t("Baús e inventário", "Chests and inventory")).percent(t("Fundo", "Background"), 0.2, 1, () -> c.chestDark, v -> c.chestDark = v);
        s.percent(t("Linhas dos espaços", "Slot lines"), 0, 1, () -> c.chestLines, v -> c.chestLines = v);
        s.color(t("Cor do fundo", "Background color"), Colors.BLACK, () -> c.chestColor, v -> c.chestColor = v);
        s.head(t("Na tela", "On screen"));
        for (Size k : new Size[] {Size.ALERTS, Size.VITALS, Size.LABELS, Size.TAB}) size(s, k);
        s.percent(t("Altura dos avisos", "Alert height"), 0.02, 0.85, () -> c.alertHeight, v -> {
            c.alertHeight = v;
            Alerts.quiet(t("Os avisos aparecem aqui", "Alerts show up here"));
        });
        s.percent(t("Tempo dos avisos", "Alert time"), 0.4, 3, () -> c.alertTime, v -> {
            c.alertTime = v;
            Alerts.quiet(t("Os avisos ficam este tempo", "Alerts stay this long"));
        });
        s.head(t("Opacidade", "Opacity")).percent(t("Escuro atrás das telas", "Dark behind the screens"), 0.3, 1, () -> c.menuDark, v -> c.menuDark = v);
        for (Size k : new Size[] {Size.BOARDS, Size.TOOLTIPS, Size.SLOTS, Size.ALERTS, Size.VITALS, Size.LABELS, Size.TAB}) {
            s.slider(k.label(), k.name() + " fade", 0.2, 1, 0.05, () -> c.fade(k), v -> c.fades.put(k, v), v -> Math.round(v * 100) + "%");
        }
        s.head("Chat").percent(t("Letras do chat", "Chat text"), 0.8, 2, () -> c.chatSize, v -> c.chatSize = v)
                .slider(t("Largura do chat", "Chat width"), Config.CHAT_WIDE[0], Config.CHAT_WIDE[1], 10, () -> c.chatWide, v -> c.chatWide = (int) v, Sheet::number)
                .slider(t("Altura do chat", "Chat height"), Config.CHAT_TALL[0], Config.CHAT_TALL[1], 10, () -> c.chatTall, v -> c.chatTall = (int) v, Sheet::number);
        s.head("").button(t("Voltar ao normal", "Reset to normal"), () -> {
            Config normal = new Config();
            c.sizes.clear();
            c.fades.clear();
            c.tints.clear();
            c.menuDark = normal.menuDark;
            c.chestDark = normal.chestDark;
            c.chestLines = normal.chestLines;
            c.chestColor = normal.chestColor;
            c.textShadow = normal.textShadow;
            c.alertTime = normal.alertTime;
            c.alertHeight = normal.alertHeight;
            c.panelBackground = normal.panelBackground;
            c.panelGlass = normal.panelGlass;
            c.panelFrame = normal.panelFrame;
            c.panelIcons = normal.panelIcons;
            c.chatSize = normal.chatSize;
            c.chatWide = normal.chatWide;
            c.chatTall = normal.chatTall;
        });
    }

    private void size(Sheet s, Size of) {
        Config c = PaivaPack.config();
        s.percent(of.label(), Size.LEAST, Size.MOST, () -> c.size(of), v -> {
            c.sizes.put(of, v);
            if (of == Size.ALERTS) Alerts.quiet(t("Os avisos ficam assim", "Alerts look like this"));
        });
    }

    private void remeasure() { for (Panel p : all) p.remeasure(); }

    /** Para os testes: a folha aberta, ou nulo. */
    public Sheet sheet() { return sheet; }

    private void choose(PanelGroup next) {
        if (group != next) {
            kept.clear();
            together.clear();
        }
        group = next;
        panels = new ArrayList<>(all.stream().filter(p -> PanelGroup.of(p.id) == next).toList());
    }

    /** Para os testes: o meio da palavra de um grupo, em pontos da tela. */
    public float[] word(String name) {
        return words.stream().filter(k -> k.id.equals(name)).findFirst().map(k -> new float[] {k.x + k.w / 2, k.y + k.h / 2}).orElse(null);
    }

    /** Para os testes: os pares de painéis do grupo em que um cobre o outro. */
    public String covered() {
        StringBuilder pairs = new StringBuilder();
        for (Panel a : panels) for (Panel b : panels) {
            if (a.id.compareTo(b.id) < 0 && a.stacked() && b.stacked() && a.left() < b.left() + b.width() && b.left() < a.left() + a.width()
                    && a.top() < b.top() + b.height() && b.top() < a.top() + a.height()) pairs.append(a.id).append('+').append(b.id).append(' ');
        }
        return pairs.toString();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (chest() != null) {
            chest().extractRenderStateWithTooltipAndSubtitles(g, -1000, -1000, delta);
            g.nextStratum();
        }
        float s = Ink.scale();
        int w = screenW();
        int h = screenH();
        dark = Math.min(tidying ? 0.62F : 0.45F, dark + delta * 0.09F);
        shown = Ease.follow(shown, comparing ? 0 : 1, delta / 20, 14);
        k.start(2 * s);
        icons.clear();
        ink.rect(0, 0, w, h, Kit.faded(NIGHT, dark));
        if (guideX >= 0) ink.rect(guideX, 0, 1, h, Kit.ACCENT);
        if (guideY >= 0) ink.rect(0, guideY, w, 1, Kit.ACCENT);
        List<Panel> mine = panels.stream().filter(this::here).toList();
        List<Panel> visible = all.stream().filter(p -> here(p) && (panels.contains(p) || PanelGroup.of(p.id) == PanelGroup.GENERAL)).toList();
        if (!Hud.layout(visible, w, h)) { // na tela pequena, os de outra categoria dão lugar aos que estão sendo arrumados
            visible = mine;
            Hud.layout(visible, w, h);
        }
        if (held == null) plan(visible, mine, w, h, s);
        // Em outro tamanho de tela, o que há para arrumar pode ser outro
        if (resized && tidying && change(picked) == null && !kept.contains(picked)) picked = plan.changes().isEmpty() ? "" : plan.changes().getFirst().id();
        resized = false;
        if (tidying) propose();
        for (Panel p : visible) if (!mine.contains(p)) p.draw(ink, 0.32F);
        int mx = px(mouseX), my = px(mouseY);
        boolean aside = sheet == null && held == null && corner == null;
        Panel over = held != null ? held : aside && inBar(mx, my) ? null : at(mx, my);
        for (Panel p : mine) {
            if (!p.empty()) frame(p, p == over, s);
            p.draw(ink, Hud.hidden(p) ? 0.4F : 1);
        }
        for (Panel p : mine) if (!p.empty()) tag(p, p == over);
        if (corner != null) {
            int[] r = marked();
            ink.rect(r[0], r[1], r[2] - r[0], r[3] - r[1], Kit.faded(Kit.ACCENT, 0.12F));
            ink.ring(r[0], r[1], r[2] - r[0], r[3] - r[1], 0, 1, Kit.ACCENT);
        }
        words.clear();
        bar = new float[4];
        if (aside) bar(mine, w, h, mx, my); // com os ajustes abertos, a tela fica livre
        ink.show(g);
        for (Panel p : mine) {
            if (p.empty()) continue;
            p.icons(g, minecraft.getWindow().getGuiScale(), bar);
            p.over(g);
        }
        for (Icon i : icons) Kit.item(g, Icons.get(i.name), i.x, i.y, i.size, minecraft.getWindow().getGuiScale());
        if (sheet == null) return;
        paper.start();
        sheet.draw(paper, sheetRight, w, h, s, mx, my);
        paper.show(g);
    }

    private boolean strong(Panel p, boolean over) { return tidying ? p.id.equals(picked) : over || sheet != null && p == chosen || sheet == null && together.contains(p.id); }

    private void frame(Panel p, boolean over, float s) {
        boolean strong = strong(p, over);
        boolean moves = tidying && change(p.id) != null;
        int color = strong ? Kit.ACCENT : moves ? Kit.faded(Kit.VIOLET, 0.8F) : plan.stuck().contains(p.id) ? Kit.faded(Kit.WARN, 0.7F) : Kit.faded(Kit.ACCENT, over ? 0.6F : 0.18F);
        ink.ring(p.left(), p.top(), p.width(), p.height(), Panel.RADIUS * s, strong ? Math.max(1, Math.round(1.5F * s)) : 1, color);
    }

    /** "travado" e "exemplo", por cima de todos os painéis: o vizinho não pode cobrir. */
    private void tag(Panel p, boolean over) {
        String word = String.join(", ", java.util.stream.Stream.of(p.locked() ? t("travado", "locked") : "", p.live() ? "" : t("exemplo", "sample")).filter(o -> !o.isEmpty()).toList());
        if (word.isEmpty() || !p.locked() && !strong(p, over)) return;
        float u = k.unit(), wide = k.width(word, 7, false) + 8, x = (p.left() + p.width()) / u - wide, y = p.top() / u - 5;
        k.plate(x, Math.max(0, y), wide, 10, Kit.CONTROL);
        k.text(word, x + 4, Math.max(0, y) + 1.75F, Kit.TEXT, 7, false);
    }

    /** Põe cada painel onde ele ficaria, com o rastro de onde o escolhido está agora. */
    private void propose() {
        for (Tidy.Change c : plan.changes()) {
            Panel p = named(c.id());
            int x = p.left(), y = p.top();
            p.put(Math.round(x + (c.x() - x) * shown), Math.round(y + (c.y() - y) * shown));
            if (!c.id().equals(picked)) continue;
            float s = Ink.scale();
            ink.ring(x, y, p.width(), p.height(), Panel.RADIUS * s, 1, Kit.faded(Kit.TEXT, 0.35F));
            float ax = x + p.width() / 2F, ay = y + p.height() / 2F, bx = c.x() + p.width() / 2F, by = c.y() + p.height() / 2F;
            int dots = Math.min(60, (int) (Math.hypot(bx - ax, by - ay) / (9 * s)));
            for (int i = 1; i < dots; i++) ink.round(ax + (bx - ax) * i / dots - 1.5F * s, ay + (by - ay) * i / dots - 1.5F * s, 3 * s, 3 * s, 1.5F * s, Kit.faded(Kit.ACCENT, 0.7F));
        }
    }

    // ---- a barra

    /** Para os testes: a barra, como esquerda, topo, largura e altura. */
    public float[] bar() { return bar.clone(); }

    private boolean inBar(int x, int y) { return x >= bar[0] && x < bar[0] + bar[2] && y >= bar[1] && y < bar[1] + bar[3]; }

    /** Os grupos, o que dá para fazer agora e as outras telas. */
    private void bar(List<Panel> mine, int w, int h, int mx, int my) {
        float u = k.unit();
        List<PanelGroup> groups = java.util.Arrays.stream(PanelGroup.values()).filter(g -> all.stream().anyMatch(p -> PanelGroup.of(p.id) == g)).toList();
        float needs = 42;
        for (PanelGroup g : groups) needs += 26 + k.width(g.label(), 8.5F, false);
        float wide = Math.min(w / u - 16, Math.max(520, needs)), inner = wide - 24;
        float[] tabX = new float[groups.size()], tabY = new float[groups.size()];
        float x = 0, y = 0;
        for (int i = 0; i < tabX.length; i++) {
            float tab = 24 + k.width(groups.get(i).label(), 8.5F, false);
            if (x > 0 && x + tab > inner - 18) {
                x = 0;
                y += 19;
            }
            tabX[i] = x;
            tabY[i] = y;
            x += tab + 2;
        }
        float tabs = groups.isEmpty() ? 0 : y + 18;
        List<String> lines = k.wrap(said(), inner - (tidying ? 56 : 0), 8.5F, false);
        float tall = 10 + tabs + 8 + lines.size() * 11 + 8 + 15 + 10;
        float[] at = spot(mine, w, h, wide * u, tall * u);
        float left = at[0] / u, top = at[1] / u;
        bar = new float[] {at[0], at[1], wide * u, tall * u};
        k.window(left, top, wide, tall, Kit.GLASS, 1);
        if (word("CLOSE", left + wide - 23, top + 9, 17, 17, mx, my, this::onClose)) k.glyph(Kit.Glyph.CROSS, left + wide - 14.5F, top + 17.5F, Kit.TEXT);
        else k.glyph(Kit.Glyph.CROSS, left + wide - 14.5F, top + 17.5F, Kit.FAINT);
        for (int i = 0; i < tabX.length; i++) {
            PanelGroup g = groups.get(i);
            float tx = left + 12 + tabX[i], ty = top + 9 + tabY[i], tab = 24 + k.width(g.label(), 8.5F, false);
            boolean over = word(g.name(), tx, ty, tab, 18, mx, my, () -> {
                choose(g);
                if (tidying) picked = "";
            });
            if (g == group || over) k.plate(tx, ty, tab, 18, g == group ? Kit.SELECTED : Kit.CONTROL);
            icons.add(new Icon(g.icon(), (tx + 5) * u, (ty + 3.5F) * u, 11 * u));
            k.text(g.label(), tx + 19, ty + 4.75F, g == group || over ? Kit.TEXT : Kit.SOFT, 8.5F, false);
        }
        float line = top + 9 + tabs + 8;
        List<String> tour = tour();
        if (tidying && tour.size() > 1) stepper(left + wide - 12, line - 2, tour, mx, my);
        for (String text : lines) {
            k.text(text, left + 12, line, Kit.SOFT, 8.5F, false);
            line += 11;
        }
        float foot = top + tall - 25, from = left + 12, right = left + wide - 12;
        if (steps.canUndo(now)) {
            String back = t("Desfazer", "Undo");
            float size = k.width(back, 8, false) + 14;
            press("UNDO", back, right -= size, foot, false, mx, my, this::undo);
            right -= 5;
        }
        if (steps.canRedo()) {
            String again = t("Refazer", "Redo");
            press("REDO", again, right - k.width(again, 8, false) - 14, foot, false, mx, my, this::redo);
        }
        int count = plan.changes().size();
        if (tidying) {
            if (count > 0) from += press("APPLY", count == 1 ? t("Aplicar 1 mudança", "Apply 1 change") : t("Aplicar ", "Apply ") + count + t(" mudanças", " changes"), from, foot, true, mx, my, this::apply) + 5;
            if (count > 0) from += press("COMPARE", t("Segure para comparar", "Hold to compare"), from, foot, false, mx, my, () -> comparing = true) + 5;
            if (kept.contains(picked)) from += press("KEEP", t("Arrumar este também", "Tidy this one too"), from, foot, false, mx, my, () -> kept.remove(picked)) + 5;
            else if (change(picked) != null) from += press("KEEP", t("Deixar onde está", "Leave it there"), from, foot, false, mx, my, () -> kept.add(picked)) + 5;
            press("BACK", t("Voltar", "Back"), from, foot, false, mx, my, () -> tidy(false));
            return;
        }
        if (!together.isEmpty()) {
            String[] names = {t("Esquerda", "Left"), t("Centro", "Center"), t("Direita", "Right"), t("Topo", "Top"), t("Base", "Bottom")};
            Arrange.Side[] sides = {Arrange.Side.LEFT, Arrange.Side.CENTER, Arrange.Side.RIGHT, Arrange.Side.TOP, Arrange.Side.BOTTOM};
            if (together.size() > 1) for (int i = 0; i < sides.length; i++) {
                Arrange.Side side = sides[i];
                from += press("ALIGN_" + side, names[i], from, foot, false, mx, my, () -> align(side)) + 4;
            }
            boolean all = PaivaPack.config().lockedPanels.containsAll(together);
            from += press("LOCK", all ? t("Destravar", "Unlock") : t("Travar", "Lock"), from, foot, false, mx, my, this::lockAll) + 4;
            press("NONE", t("Soltar", "Deselect"), from, foot, false, mx, my, together::clear);
            return;
        }
        if (count > 0) from += press("TIDY", t("Arrumar ", "Tidy ") + count, from, foot, true, mx, my, () -> tidy(true)) + 5;
        from += press("LIST", t("Lista de painéis", "Panel list"), from, foot, false, mx, my, this::list) + 5;
        from += press("LAYOUTS", "Layout: " + PaivaPack.config().layouts.get(PaivaPack.config().layoutNow).label(), from, foot, false, mx, my, this::layouts) + 5;
        from += press("SIZES", t("Visual do mod", "Mod look"), from, foot, false, mx, my, this::sizes) + 5;
        press("MARKS", t("Cores e linhas", "Colors and lines"), from, foot, false, mx, my, () -> minecraft.gui.setScreen(new MarksScreen(this)));
    }

    private String said() {
        if (all.isEmpty()) return t("Nenhum painel ligado. Ligue um no menu para ele aparecer aqui.", "No panel is on. Turn one on in the menu to see it here.");
        if (tidying) {
            Tidy.Change c = change(picked);
            if (c != null) return named(c.id()).name() + ". " + why(c);
            if (kept.contains(picked)) return named(picked).name() + ". " + t("Fica onde está.", "It stays where it is.");
            return plan.changes().isEmpty() ? t("Nada para arrumar aqui.", "Nothing to tidy here.") : t("As setas passam por cada painel que muda.", "The arrow keys go through each panel that changes.");
        }
        if (!together.isEmpty()) return (together.size() == 1 ? t("1 escolhido. ", "1 selected. ") : together.size() + t(" escolhidos. ", " selected. "))
                + t("Arraste um deles ou use as setas para mover todos. Os travados ficam onde estão.", "Drag one of them or use the arrows to move them all. Locked ones stay put.");
        String stuck = plan.stuck().isEmpty() ? "" : " " + named(plan.stuck().getFirst()).name() + t(" cobre outro e não há lugar livre: diminua ou oculte um.", " covers another one and there is no free spot: shrink or hide one.");
        return t("Clique em um painel para ajustar tudo nele. Arraste para mover. A roda muda o tamanho, e o botão direito devolve ao lugar. Shift e clique escolhe vários. Arraste esta barra se ela cobrir algum.",
                "Click a panel to adjust everything in it. Drag to move. The wheel changes the size, and right-click puts it back. Shift and click selects several. Drag this bar if it covers one.") + stuck;
    }

    private void stepper(float right, float y, List<String> tour, int mx, int my) {
        String place = (tour.indexOf(picked) + 1) + " / " + tour.size();
        float size = k.width(place, 8, false);
        k.glyph(Kit.Glyph.RIGHT, right - 4, y + 6.5F, word("NEXT", right - 12, y - 1, 15, 15, mx, my, () -> step(1)) ? Kit.TEXT : Kit.SOFT);
        k.text(place, right - 15 - size, y + 2.5F, Kit.SOFT, 8, false);
        k.glyph(Kit.Glyph.LEFT, right - 23 - size, y + 6.5F, word("PREVIOUS", right - 31 - size, y - 1, 15, 15, mx, my, () -> step(-1)) ? Kit.TEXT : Kit.SOFT);
    }

    /** @return a largura */
    private float press(String id, String text, float x, float y, boolean strong, int mx, int my, Runnable run) {
        float wide = k.width(text, 8, strong) + 14;
        boolean over = word(id, x, y, wide, 15, mx, my, run);
        k.plate(x, y, wide, 15, strong ? over ? Kit.TEXT : Kit.ACCENT : over ? Kit.CONTROL_HOVER : Kit.CONTROL);
        k.text(text, x + 7, y + 3.5F, strong ? Kit.ON_ACCENT : Kit.TEXT, 8, strong);
        return wide;
    }

    /** @return se o mouse está em cima */
    private boolean word(String id, float x, float y, float w, float h, int mx, int my, Runnable run) {
        float u = k.unit();
        Word next = new Word(id, x * u, y * u, w * u, h * u, run);
        words.add(next);
        return next.has(mx, my);
    }

    /** Onde a barra esconde menos do que está sendo arrumado. */
    private float[] spot(List<Panel> mine, int w, int h, float wide, float tall) {
        float x = (w - wide) / 2, gap = 8 * k.unit();
        if (moved != null) return new float[] {Math.clamp(moved[0], 0, Math.max(0, w - wide)), Math.clamp(moved[1], 0, Math.max(0, h - tall))};
        float[] best = null;
        double least = Double.MAX_VALUE;
        for (float y : new float[] {h * 0.62F - tall / 2, h - tall - gap, gap, h * 0.4F - tall / 2}) {
            double hidden = 0;
            for (Panel p : mine) {
                if (p.empty()) continue;
                double a = Math.min(x + wide, p.left() + p.width()) - Math.max(x, p.left()), b = Math.min(y + tall, p.top() + p.height()) - Math.max(y, p.top());
                if (a > 0 && b > 0) hidden += a * b * (p.id.equals(picked) ? 50 : 1);
            }
            if (hidden >= least) continue;
            least = hidden;
            best = new float[] {x, y};
        }
        return best;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        steps.close(state());
        if (sheet != null && sheet.covers(px(event.x()))) {
            if (event.button() == 0) sheet.press(px(event.x()), px(event.y()));
            return true;
        }
        if (sheet == null && inBar(px(event.x()), px(event.y()))) {
            for (Word k : words) {
                if (event.button() != 0 || !k.has(px(event.x()), px(event.y()))) continue;
                k.run.run();
                return true;
            }
            if (event.button() == 0) grip = new float[] {px(event.x()) - bar[0], px(event.y()) - bar[1]};
            return true;
        }
        Panel p = at(px(event.x()), px(event.y()));
        if (tidying) {
            if (p != null) picked = p.id;
            return true;
        }
        if (p == null) {
            if (sheet == null && event.button() == 0) {
                corner = new int[] {px(event.x()), px(event.y())};
                pointer = corner.clone();
                if (!minecraft.hasShiftDown()) together.clear();
            }
            sheet = null;
            return true;
        }
        dragged = false;
        if (event.button() == 0 && minecraft.hasShiftDown()) {
            sheet = null;
            if (!together.remove(p.id)) together.add(p.id);
        } else if (event.button() == 1) {
            if (!p.locked()) p.goHome();
        } else if (event.button() == 0) {
            held = p;
            panels.remove(p); // o que foi pego fica por cima dos outros
            panels.add(p);
            gripX = px(event.x()) - p.left();
            gripY = px(event.y()) - p.top();
            fromX = px(event.x());
            fromY = px(event.y());
            moving = movers(p);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (grip != null) {
            moved = new float[] {px(event.x()) - grip[0], px(event.y()) - grip[1]};
            return true;
        }
        if (sheet != null && sheet.drag(px(event.x()))) return true;
        if (corner != null) {
            pointer = new int[] {px(event.x()), px(event.y())};
            return true;
        }
        if (held == null) return false;
        if (!dragged && Math.hypot(px(event.x()) - fromX, px(event.y()) - fromY) < STILL) return true;
        if (!dragged) {
            for (Panel p : moving.keySet()) p.loosen(screenW(), screenH());
            moving = movers(held);
        }
        dragged = true;
        Arrange.Box from = moving.get(held);
        if (from == null) return true; // travado
        List<Panel> others = panels.stream().filter(p -> here(p) && !p.empty() && !moving.containsKey(p)).toList();
        float reach = PaivaPack.config().panelSnap ? SNAP * Ink.scale() : -1;
        int margin = Math.round(EDGE * Ink.scale());
        Arrange.Pull x = Arrange.pull(px(event.x()) - gripX, from.w(), screenW(), margin, reach, others.stream().map(p -> new int[] {p.left(), p.left() + p.width()}).toList());
        Arrange.Pull y = Arrange.pull(px(event.y()) - gripY, from.h(), screenH(), margin, reach, others.stream().map(p -> new int[] {p.top(), p.top() + p.height()}).toList());
        shift(moving, x.at() - from.x(), y.at() - from.y());
        guideX = x.guide();
        guideY = y.guide();
        return true;
    }

    /** O retângulo de escolher: esquerda, topo, direita e base. */
    private int[] marked() {
        return new int[] {Math.min(corner[0], pointer[0]), Math.min(corner[1], pointer[1]), Math.max(corner[0], pointer[0]), Math.max(corner[1], pointer[1])};
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        grip = null;
        if (sheet != null) sheet.release();
        comparing = false;
        if (held != null && !dragged) open(held);
        held = null;
        moving = Map.of();
        guideX = guideY = -1;
        if (corner != null) {
            int[] r = marked();
            corner = null;
            for (Panel p : panels) if (here(p) && !p.empty() && p.left() < r[2] && p.left() + p.width() > r[0] && p.top() < r[3] && p.top() + p.height() > r[1]) together.add(p.id);
        }
        steps.close(state());
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (scrollY == 0) return false;
        if (sheet != null && sheet.covers(px(x))) {
            sheet.scroll(scrollY);
            return true;
        }
        Panel p = sheet == null && inBar(px(x), px(y)) ? null : at(px(x), px(y));
        if (p == null || tidying || p.locked()) return false;
        PaivaPack.config().look(p.id).zoom(scrollY > 0 ? 1 : -1);
        remeasure();
        return true;
    }

    private Panel at(int x, int y) {
        for (Panel p : panels.reversed()) {
            if (here(p) && !p.empty() && x >= p.left() && x < p.left() + p.width() && y >= p.top() && y < p.top() + p.height()) return p;
        }
        return null;
    }

    @Override
    public void removed() {
        PaivaPack.config().looks.values().removeIf(PanelLook::plain);
        remeasure();
        PaivaPack.config().save();
        Hud.touch();
    }

    @Override
    public void onClose() {
        if (sheet != null) sheet = null; // primeiro fecha os ajustes
        else if (tidying) tidy(false);
        else if (!together.isEmpty()) together.clear();
        else minecraft.gui.setScreen(back instanceof AbstractContainerScreen<?> ? chest() : back);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
