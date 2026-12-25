package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Menus;
import com.exemplo.paivapack.core.PetRing;
import com.exemplo.paivapack.hud.Curtain;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** O menu de pets em roda. Clicar em um, ou apertar 1 a 9, é um clique naquele pet do menu do Hypixel. */
public final class PetWheel extends Screen implements Curtain {
    private static final float RADIUS = 250;
    private static final float ICON = 72;
    /** No meio nenhum pet está escolhido. */
    private static final float QUIET = 120;
    private static final long PAUSE = 300;
    private static final int NEXT = 53;
    private static final int BACK = 45;
    private static ContainerScreen next;
    /** O jogador pediu o menu normal: vale até ele fechar. */
    private static boolean plain;

    private final ContainerScreen menu;
    private final Ink ink = new Ink();
    private final Ink above = new Ink();
    private final long opened = System.currentTimeMillis();
    private final float[] glow = new float[PetRing.MOST];
    private List<Slot> pets = List.of();
    private int page;
    private int over = -1;
    private long pressed;
    private boolean leaving;
    private float[] button = new float[4];

    private PetWheel(ContainerScreen menu) {
        super(menu.getTitle());
        this.menu = menu;
        read();
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (PaivaPack.config().petWheel && !plain && SkyBlock.active() && screen instanceof ContainerScreen chest && Menus.kind(Texts.plain(chest.getTitle()).strip()) == Menus.Kind.PETS) next = chest;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (plain && mc.gui.screen() == null) plain = false;
            if (next == null) return;
            if (mc.gui.screen() == next) mc.gui.setScreen(new PetWheel(next));
            next = null;
        });
    }

    /** Os pets chegam um pouco depois de o menu abrir. */
    private void read() {
        List<Slot> now = new ArrayList<>();
        for (Slot s : menu.getMenu().slots) if (s.index < menu.getMenu().getRowCount() * 9 && PetRing.holds(s.index) && Menus.petLevel(name(s.getItem())) != null) now.add(s);
        pets = now;
        page = Math.min(page, PetRing.pages(pets.size()) - 1);
    }

    private static String name(ItemStack item) { return item.isEmpty() ? "" : Texts.plain(item.getHoverName()); }

    private List<Slot> shown() { return pets.subList(page * PetRing.MOST, Math.min(pets.size(), (page + 1) * PetRing.MOST)); }

    private ItemStack arrow(int slot) {
        if (menu.getMenu().getRowCount() < 6) return ItemStack.EMPTY;
        ItemStack item = menu.getMenu().getSlot(slot).getItem();
        return name(item).strip().equals(slot == NEXT ? "Next Page" : "Previous Page") ? item : ItemStack.EMPTY;
    }

    @Override
    public boolean closed() { return true; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        var window = minecraft.getWindow();
        float gui = window.getGuiScale();
        float s = Ink.screens();
        float w = window.getWidth();
        float h = window.getHeight();
        float cx = w / 2;
        float cy = h / 2;
        float reach = Math.min(RADIUS * s, h / 2 - ICON * s);
        List<Slot> all = shown();
        boolean onButton = in(mouseX * gui, mouseY * gui);
        over = onButton ? -1 : PetRing.at(mouseX * gui - cx, mouseY * gui - cy, all.size(), QUIET * s * reach / (RADIUS * s));
        float in = Ease.expoOut(Math.min(1, (System.currentTimeMillis() - opened) / 260F));
        ink.start();
        ink.rect(0, 0, w, h, Colors.argb(0.55 * in, Colors.BLACK));
        ink.fade(in);
        Slot active = all.stream().filter(p -> Gear.inUse(p.getItem())).findFirst().orElse(null);
        float[][] at = new float[all.size()][];
        for (int i = 0; i < all.size(); i++) {
            glow[i] = Ease.follow(glow[i], i == over ? 1 : 0, 0.016F, 18);
            double a = 2 * Math.PI * i / all.size();
            float far = reach * (0.9F + 0.1F * in);
            float size = ICON * s * (1 + 0.16F * glow[i]);
            float x = cx + (float) Math.sin(a) * far;
            float y = cy - (float) Math.cos(a) * far;
            at[i] = new float[] {x, y, size};
            float round = size * 1.28F;
            ink.round(x - round / 2, y - round / 2, round, round, round / 2, Colors.argb(0.08 + 0.14 * glow[i], Colors.WHITE));
            if (all.get(i) == active) ink.ring(x - round / 2, y - round / 2, round, round, round / 2, Math.max(2, Math.round(2 * s)), Colors.argb(1, Colors.READY));
            else if (i == over) ink.ring(x - round / 2, y - round / 2, round, round, round / 2, Math.max(1, Math.round(1.5F * s)), 0xFFFFFFFF);
        }
        middle(all, active, cx, cy, reach, s);
        bottom(w, h, s, onButton);
        ink.show(g);
        for (int i = 0; i < all.size(); i++) {
            float size = at[i][2] * 0.8F;
            g.pose().pushMatrix();
            g.pose().translate((at[i][0] - size / 2) / gui, (at[i][1] - size / 2) / gui);
            g.pose().scale(size / 16 / gui);
            g.item(all.get(i).getItem(), 0, 0);
            g.pose().popMatrix();
        }
        above.start();
        above.fade(in);
        Type small = Style.LABEL.at(s);
        for (int i = 0; i < all.size(); i++) {
            String key = "" + (i + 1);
            double a = 2 * Math.PI * i / all.size();
            // Do lado de fora da roda, para não cair em cima do pet
            float x = at[i][0] + (float) Math.sin(a) * at[i][2] * 0.86F;
            float y = at[i][1] - (float) Math.cos(a) * at[i][2] * 0.86F;
            above.shaded(small, key, x - small.width(key) / 2, y + 5 * s, Colors.argb(i == over ? 1 : 0.6, Colors.WHITE));
        }
        above.show(g);
    }

    /** O pet na mira, ou o que está com o jogador. */
    private void middle(List<Slot> all, Slot active, float cx, float cy, float reach, float s) {
        Slot one = over >= 0 && over < all.size() ? all.get(over) : active;
        float room = (reach - ICON * s * 0.75F) * 1.7F;
        Type big = Style.HERO.at(s);
        Type small = Style.DETAIL.at(s);
        if (all.isEmpty() || one == null) {
            String text = all.isEmpty() ? t("Nenhum pet aqui", "No pets here") : t("Nenhum pet com você", "No pet with you");
            center(small, text, cx, cy + 5 * s, room, Colors.argb(0.8, Colors.WHITE));
            return;
        }
        String full = name(one.getItem());
        String pet = Menus.petName(full);
        center(big, pet == null ? full : pet, cx, cy, room, 0xFFFFFFFF);
        String held = SkyBlockItem.lore(one.getItem()).stream().filter(l -> l.startsWith("Held Item: ")).map(l -> l.substring(11)).findFirst().orElse("");
        center(small, t("nível ", "level ") + Menus.petLevel(full) + (held.isEmpty() ? "" : "  " + held), cx, cy + 26 * s, room, Colors.argb(0.75, Colors.WHITE));
        if (one == active) center(small, t("com você; clicar guarda", "with you; click puts it away"), cx, cy + 48 * s, room, Colors.argb(1, Colors.READY));
    }

    private void center(Type type, String text, float x, float base, float room, int color) {
        String fit = type.fit(text, room);
        ink.text(type, fit, x - type.width(fit) / 2, base, color);
    }

    private void bottom(float w, float h, float s, boolean over) {
        Type type = Style.LABEL.at(s);
        String text = t("Menu normal", "Normal menu");
        float wide = type.width(text) + 32 * s;
        button = new float[] {w - wide - 28 * s, h - 58 * s, wide, 32 * s};
        if (over) ink.round(button[0], button[1], wide, button[3], button[3] / 2, 0xFFFFFFFF);
        else ink.ring(button[0], button[1], wide, button[3], button[3] / 2, Math.max(1, Math.round(s)), Colors.argb(0.4, Colors.WHITE));
        ink.text(type, text, button[0] + 16 * s, button[1] + 20.6F * s, over ? 0xFF000000 : 0xFFFFFFFF);
        int pages = PetRing.pages(pets.size());
        if (pages < 2 && arrow(NEXT).isEmpty() && arrow(BACK).isEmpty()) return;
        ink.text(type, (page + 1) + " / " + pages + "   " + t("role para ver mais", "scroll for more"), 28 * s, h - 37.4F * s, Colors.argb(0.65, Colors.WHITE));
    }

    private boolean in(double x, double y) { return x >= button[0] && x < button[0] + button[2] && y >= button[1] && y < button[1] + button[3]; }

    /** Um clique do jogador vira um clique, no mesmo menu. */
    private boolean click(int slot) {
        long now = System.currentTimeMillis();
        if (now - pressed < PAUSE || minecraft.player.containerMenu != menu.getMenu()) return false;
        pressed = now;
        minecraft.gameMode.handleContainerInput(menu.getMenu().containerId, slot, 0, ContainerInput.PICKUP, minecraft.player);
        return true;
    }

    private boolean pick(int i) {
        List<Slot> all = shown();
        return i >= 0 && i < all.size() && click(all.get(i).index);
    }

    /** Depois da última volta, a próxima página é a do servidor. */
    private void turn(int by) {
        int to = page + by;
        if (to >= 0 && to < PetRing.pages(pets.size())) page = to;
        else if (!arrow(by > 0 ? NEXT : BACK).isEmpty()) click(by > 0 ? NEXT : BACK);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return false;
        float gui = minecraft.getWindow().getGuiScale();
        if (!in(event.x() * gui, event.y() * gui)) return pick(over);
        plain = true;
        leaving = true;
        minecraft.gui.setScreen(menu);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (scrollY != 0) turn(scrollY < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int number = event.key() - GLFW.GLFW_KEY_1;
        if (number >= 0 && number < PetRing.MOST) return pick(number);
        if (event.key() == GLFW.GLFW_KEY_RIGHT || event.key() == GLFW.GLFW_KEY_LEFT) {
            turn(event.key() == GLFW.GLFW_KEY_RIGHT ? 1 : -1);
            return true;
        }
        if (!minecraft.options.keyInventory.matches(event)) return super.keyPressed(event);
        onClose();
        return true;
    }

    @Override
    public void tick() {
        // O servidor fechou o menu
        if (!leaving && minecraft.player.containerMenu != menu.getMenu()) super.onClose();
        else read();
    }

    @Override
    public void onClose() {
        leaving = true;
        minecraft.player.closeContainer();
        super.onClose();
    }

    /** Para o teste. */
    public List<String> names() { return shown().stream().map(p -> name(p.getItem())).toList(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
