package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.hud.Curtain;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/**
 * O guarda-roupa com o seu personagem vestindo cada conjunto. Clicar em um, ou apertar o número dele, é o mesmo que um clique no
 * botão daquele conjunto no menu do jogo.
 */
public final class Wardrobe extends Screen implements Curtain {
    private static final Pattern TITLE = Pattern.compile("(?:\\((\\d+)/(\\d+)\\) )?(?:Armor Sets|Wardrobe(?: \\((\\d+)/(\\d+)\\))?)");
    private static final int SETS = 9;
    private static final int BUTTONS = 36;
    private static final EquipmentSlot[] PIECES = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final float ENTER = 260;
    private static final float EDIT_HEIGHT = 34;
    private static final float EDIT_PAD = 16;
    /** Entre uma página e outra o servidor pode fechar o menu por um instante. */
    private static final int BETWEEN = 10;
    private static ContainerScreen next;
    /** Maior que zero: o jogador pediu o menu do jogo, e ele fica até ser fechado. */
    private static int editing;

    private final ContainerScreen menu;
    private final Figure[] figures = new Figure[SETS];
    private final String pages;
    private final Ink ink = new Ink();
    private final Ink above = new Ink();
    private final long opened = System.currentTimeMillis();
    private boolean leaving;

    private Wardrobe(ContainerScreen menu) {
        super(menu.getTitle());
        this.menu = menu;
        Matcher m = TITLE.matcher(Texts.plain(menu.getTitle()).strip());
        pages = m.matches() && m.group(1) != null ? m.group(1) + "/" + m.group(2) : m.matches() && m.group(3) != null ? m.group(3) + "/" + m.group(4) : "";
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (editing == 0 && PaivaPack.config().wardrobe && com.exemplo.paivapack.world.SkyBlock.active() && menu(screen)) next = (ContainerScreen) screen;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (editing > 0) editing = menu(mc.gui.screen()) ? BETWEEN : editing - 1;
            if (next == null) return;
            // O menu do servidor continua aberto por baixo; só a tela que o mostra é outra
            if (mc.gui.screen() == next) mc.gui.setScreen(new Wardrobe(next));
            next = null;
        });
    }

    private static boolean menu(Screen screen) {
        return screen instanceof ContainerScreen chest && TITLE.matcher(Texts.plain(chest.getTitle()).strip()).matches();
    }

    @Override
    public boolean closed() { return true; }

    private Slot slot(int index) { return index < menu.getMenu().slots.size() ? menu.getMenu().getSlot(index) : null; }

    private ItemStack item(int index) {
        Slot s = slot(index);
        return s == null || s.container instanceof Inventory ? ItemStack.EMPTY : s.getItem();
    }

    /** Um lugar vazio ou bloqueado tem um vidro colorido. O resto é armadura, mesmo que venha sem os dados do SkyBlock. */
    private ItemStack piece(int set, int row) {
        ItemStack item = item(set + 9 * row);
        return SkyBlockItem.isReal(item) || !BuiltInRegistries.ITEM.getKey(item.getItem()).getPath().endsWith("glass_pane") ? item : ItemStack.EMPTY;
    }

    /** Quantas peças o conjunto tem. */
    public int pieces(int set) {
        int count = 0;
        for (int row = 0; row < PIECES.length; row++) if (!piece(set, row).isEmpty()) count++;
        return count;
    }

    /** Cinza troca, verde-limão é o que está vestido, vermelho é lugar bloqueado. */
    private boolean usable(int set) { return item(BUTTONS + set).is(Items.DYE.gray()) || worn(set); }

    private boolean worn(int set) { return item(BUTTONS + set).is(Items.DYE.lime()); }

    private Figure figure(int set) {
        if (figures[set] == null) {
            figures[set] = new Figure(minecraft.level, minecraft.player.getGameProfile(), -7000 - set);
        }
        for (int i = 0; i < PIECES.length; i++) figures[set].setItemSlot(PIECES[i], piece(set, i));
        return figures[set];
    }

    private static String edit() { return t("Editar", "Edit"); }

    private static float editWidth(float u) { return Style.DETAIL.at(u).width(edit()) + 2 * EDIT_PAD * u; }

    /** Em pontos da tela; os cliques chegam em pontos da interface. */
    private float editLeft(float u) { return (left() + cell() * SETS) * minecraft.getWindow().getGuiScale() - editWidth(u); }

    private boolean onEdit(double x, double y) {
        float u = Ink.scale(Size.CARDS);
        int gui = minecraft.getWindow().getGuiScale();
        double dx = x * gui - editLeft(u);
        double dy = y * gui - (minecraft.getWindow().getHeight() * 0.14F - 22 * u);
        return dx >= 0 && dx < editWidth(u) && dy >= 0 && dy < EDIT_HEIGHT * u;
    }

    /** O meio do botão em pontos da tela, para o teste. */
    public double[] editAt() {
        float u = Ink.scale(Size.CARDS);
        return new double[] {editLeft(u) + editWidth(u) / 2, minecraft.getWindow().getHeight() * 0.14F - 6 * u};
    }

    private float cell() { return Math.min(width / 10.5F, height * 0.24F); }

    private float left() { return (width - cell() * SETS) / 2; }

    private int at(double x, double y) {
        int set = (int) Math.floor((x - left()) / cell());
        return set < 0 || set >= SETS || y < height * 0.22 || y > height * 0.77 ? -1 : set;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        float in = Math.min(1, (System.currentTimeMillis() - opened) / ENTER);
        float eased = 1 - (1 - in) * (1 - in) * (1 - in);
        int gui = minecraft.getWindow().getGuiScale();
        float u = Ink.scale(Size.CARDS);
        int screenW = minecraft.getWindow().getWidth();
        int screenH = minecraft.getWindow().getHeight();
        ink.start();
        ink.rect(0, 0, screenW, screenH, Colors.argb(0.86 * eased, Colors.BLACK));
        ink.fade(eased);
        Type title = Style.TITLE_SMALL.at(u);
        ink.text(title, t("Guarda-roupa", "Wardrobe"), left() * gui, screenH * 0.14F, Colors.argb(1, Colors.WHITE));
        Type small = Style.DETAIL.at(u);
        if (!pages.isEmpty()) {
            String text = t("Página ", "Page ") + pages;
            ink.text(small, text, editLeft(u) - 18 * u - small.width(text), screenH * 0.14F, Colors.argb(0.7, Colors.WHITE));
        }
        ink.round(editLeft(u), screenH * 0.14F - 22 * u, editWidth(u), EDIT_HEIGHT * u, EDIT_HEIGHT * u / 2, Colors.argb(onEdit(mouseX, mouseY) ? 0.24 : 0.11, Colors.WHITE));
        ink.text(small, edit(), editLeft(u) + EDIT_PAD * u, screenH * 0.14F, Colors.argb(1, Colors.WHITE));
        int over = at(mouseX, mouseY);
        for (int i = 0; i < SETS; i++) {
            if (i == over && usable(i)) {
                ink.round((left() + cell() * i) * gui, screenH * 0.22F, cell() * gui, screenH * 0.55F, 18 * u, Colors.argb(0.09, Colors.WHITE));
            }
        }
        ink.show(g);

        above.start();
        above.fade(eased);
        Type number = Style.MARK.at(u);
        for (int i = 0; i < SETS; i++) {
            float middle = left() + cell() * (i + 0.5F);
            boolean any = pieces(i) > 0;
            if (any) {
                int size = Math.round(Math.min(cell() * 0.72F, height * 0.23F));
                InventoryScreen.extractEntityInInventoryFollowsMouse(g, Math.round(middle - cell() / 2), Math.round(height * 0.22F), Math.round(middle + cell() / 2),
                        Math.round(height * 0.7F), size, 0.0625F, mouseX, mouseY, figure(i));
            }
            String n = "" + (i + 1);
            int color = worn(i) ? Colors.READY : Colors.WHITE;
            above.text(number, n, middle * gui - number.width(n) / 2, screenH * 0.7F, Colors.argb(usable(i) ? any ? 1 : 0.45 : 0.18, color));
            String below = worn(i) ? t("vestido", "worn") : !usable(i) ? t("bloqueado", "locked") : any ? "" : t("vazio", "empty");
            above.text(small, below, middle * gui - small.width(below) / 2, screenH * 0.7F + 21 * u, Colors.argb(worn(i) ? 1 : 0.5, color));
        }
        String help = t("Clique em um conjunto ou aperte o número dele.   Setas mudam de página.", "Click a set or press its number.   Arrow keys change the page.");
        above.text(small, help, (screenW - small.width(help)) / 2, screenH * 0.9F, Colors.argb(0.62, Colors.WHITE));
        above.show(g);

        if (over >= 0) {
            int row = (int) ((mouseY - height * 0.24F) / (height * 0.115F));
            ItemStack piece = row >= 0 && row < 4 ? piece(over, row) : ItemStack.EMPTY;
            if (!piece.isEmpty() && minecraft.hasShiftDown()) g.setTooltipForNextFrame(font, piece, mouseX, mouseY);
        }
    }

    /** Um clique no mesmo lugar em que o jogador clicaria no menu do jogo. */
    private void press(int index) {
        minecraft.gameMode.handleContainerInput(menu.getMenu().containerId, index, 0, ContainerInput.PICKUP, minecraft.player);
    }

    private boolean pick(int set) {
        if (set < 0 || !usable(set)) return false;
        press(BUTTONS + set);
        return true;
    }

    private void turn(String name) {
        for (int i = 45; i < 54; i++) if (Texts.plain(item(i).getHoverName()).strip().equals(name)) press(i);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return false;
        if (!onEdit(event.x(), event.y())) return pick(at(event.x(), event.y()));
        editing = BETWEEN;
        minecraft.gui.setScreen(menu); // continua aberto no servidor: só volta a aparecer
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int number = event.key() - GLFW.GLFW_KEY_1;
        if (number >= 0 && number < SETS) return pick(number);
        if (event.key() == GLFW.GLFW_KEY_RIGHT) turn("Next Page");
        else if (event.key() == GLFW.GLFW_KEY_LEFT) turn("Previous Page");
        else if (minecraft.options.keyInventory.matches(event)) onClose();
        else return super.keyPressed(event);
        return true;
    }

    @Override
    public void tick() {
        // O servidor fechou o menu
        if (!leaving && minecraft.player.containerMenu != menu.getMenu()) super.onClose();
    }

    @Override
    public void onClose() {
        leaving = true;
        minecraft.player.closeContainer();
        super.onClose();
    }

    /** O que cada conjunto diz agora, para o teste. */
    public List<String> state() {
        return java.util.stream.IntStream.range(0, SETS).mapToObj(i -> worn(i) ? "worn" : usable(i) ? "free" : "locked").toList();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
