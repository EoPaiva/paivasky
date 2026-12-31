package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.LeapList;
import com.exemplo.paivapack.core.Party;
import com.exemplo.paivapack.hud.Curtain;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.DungeonDoors;
import com.exemplo.paivapack.world.DungeonMap;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.lwjgl.glfw.GLFW;

/** O menu do Spirit Leap com quatro cartões grandes. Clicar em um, ou apertar 1 a 4, é um clique na cabeça daquele jogador. */
public final class LeapMenu extends Screen implements Curtain {
    private static final Set<String> TITLES = Set.of("Spirit Leap", "Teleport to Player");
    private static final float ENTER = 160;
    private static final long PAUSE = 400;
    private static final int FACE = 32;
    private static final long HIDE = 3000;
    private static ContainerScreen next;
    private static long hidden;

    private final ContainerScreen menu;
    private final Ink ink = new Ink();
    private final Ink above = new Ink();
    private final long opened = System.currentTimeMillis();
    private List<LeapList.Mate> mates = List.of();
    private Map<String, DungeonMap.Where> places = Map.of();
    private long pressed;
    private boolean leaving;

    private LeapMenu(ContainerScreen menu) {
        super(menu.getTitle());
        this.menu = menu;
        read();
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (PaivaPack.config().leapMenu && SkyBlock.inDungeon() && screen instanceof ContainerScreen chest && TITLES.contains(Texts.plain(chest.getTitle()).strip())) next = chest;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (next == null) return;
            if (mc.gui.screen() == next) mc.gui.setScreen(new LeapMenu(next));
            next = null;
        });
    }

    /** As cabeças chegam um pouco depois de o menu abrir. */
    private void read() {
        List<LeapList.Head> heads = new ArrayList<>();
        for (Slot s : menu.getMenu().slots) {
            if (s.container instanceof Inventory || !s.getItem().is(Items.PLAYER_HEAD)) continue;
            heads.add(new LeapList.Head(s.index, Texts.plain(s.getItem().getHoverName())));
        }
        mates = LeapList.of(heads, Party.classes(SkyBlock.tab().lines()));
        places = PaivaPack.config().leapAdvice ? DungeonMap.leaps() : Map.of();
    }

    @Override
    public boolean closed() { return true; }

    private static float size() { return (float) PaivaPack.config().size(Size.CARDS); }

    private float cardWidth() { return Math.min(Math.min(width * 0.36F, 210) * size(), width * 0.46F); }

    private float cardHeight() { return Math.min(Math.min(height * 0.24F, 74) * size(), height * 0.4F); }

    private float gap() { return cardHeight() * 0.32F; }

    private float cardX(int i) { return width / 2F + (i % 2 == 0 ? -gap() / 2 - cardWidth() : gap() / 2); }

    private float cardY(int i) { return height / 2F + (i < 2 ? -gap() / 2 - cardHeight() : gap() / 2); }

    /** O quarto da tela em que o mouse está: não precisa acertar o cartão. */
    private int at(double x, double y) {
        int i = (x < width / 2.0 ? 0 : 1) + (y < height / 2.0 ? 0 : 2);
        return i < mates.size() ? i : -1;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        float in = Math.min(1, (System.currentTimeMillis() - opened) / ENTER);
        int gui = minecraft.getWindow().getGuiScale();
        float u = Ink.scale(Size.CARDS);
        int over = at(mouseX, mouseY);
        ink.start();
        ink.rect(0, 0, minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight(), Colors.argb(0.45 * in, Colors.BLACK));
        ink.fade(in);
        for (int i = 0; i < mates.size(); i++) {
            float x = cardX(i) * gui;
            float y = cardY(i) * gui;
            int color = color(mates.get(i));
            if (Kit.themed()) Kit.card(ink, x, y, cardWidth() * gui, cardHeight() * gui, 14 * u, i == over ? 0.95 : 0.8);
            else ink.round(x, y, cardWidth() * gui, cardHeight() * gui, 14 * u, Colors.argb(i == over ? 0.92 : 0.74, 0x121116));
            DungeonMap.Where where = places.get(mates.get(i).name());
            if (i != over && where != null && where.best() && !mates.get(i).dead()) ink.ring(x, y, cardWidth() * gui, cardHeight() * gui, 14 * u, Math.max(1, Math.round(1.5F * u)), Colors.argb(0.9, Colors.READY));
            if (i == over) ink.ring(x, y, cardWidth() * gui, cardHeight() * gui, 14 * u, Math.max(2, Math.round(2 * u)), Colors.argb(1, color));
        }
        ink.show(g);

        above.start();
        above.fade(in);
        Type small = Style.DETAIL.at(u);
        for (int i = 0; i < mates.size(); i++) {
            LeapList.Mate m = mates.get(i);
            PlayerInfo info = minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(m.name());
            int face = (int) Math.min(FACE * size(), cardHeight() * 0.5F);
            int fx = Math.round(cardX(i) + cardHeight() * 0.25F);
            int fy = Math.round(cardY(i) + (cardHeight() - face) / 2);
            // O rosto vem da própria cabeça do menu; o Tab só serve de reserva
            ResolvableProfile head = menu.getMenu().getSlot(m.slot()).getItem().get(DataComponents.PROFILE);
            if (head != null) PlayerFaceExtractor.extractRenderState(g, head, fx, fy, face);
            else if (info != null) PlayerFaceExtractor.extractRenderState(g, info.getSkin(), fx, fy, face);
            else {
                Type letter = Style.HERO.at(u);
                String first = m.name().substring(0, 1);
                above.round(fx * gui, fy * gui, face * gui, face * gui, 4 * u, Colors.argb(0.1, Colors.WHITE));
                above.text(letter, first, fx * gui + (face * gui - letter.width(first)) / 2, (fy + face / 2F) * gui + 13 * u, Colors.argb(0.4, Colors.WHITE));
            }
            float x = (fx + face + cardHeight() * 0.18F) * gui;
            float edge = (cardX(i) + cardWidth() - cardHeight() * 0.25F) * gui; // a mesma margem do rosto
            float room = edge - x - 26 * u;
            float middle = (cardY(i) + cardHeight() / 2) * gui;
            Type big = Style.HERO.at(u);
            above.text(big, big.fit(m.name(), room), x, middle + 2 * u, Colors.argb(m.dead() ? 0.45 : 1, Colors.WHITE));
            String role = m.dead() ? t("morto", "dead") : m.role();
            above.text(small, role, x, middle + 26 * u, Colors.argb(m.dead() ? 0.6 : 1, color(m)));
            DungeonMap.Where where = m.dead() ? null : places.get(m.name());
            float after = x + small.width(role) + 12 * u;
            if (PaivaPack.config().leapDoor && !m.dead() && m.name().equals(DungeonDoors.opener())) {
                above.text(small, small.fit(t("abriu a porta", "opened the door"), edge - after), after, middle + 26 * u, Colors.argb(1, 0xC9B8FF));
            } else if (where != null) {
                String free = where.best() ? where.doors() <= 1 ? t("ao lado de uma sala livre", "next to a free room") : where.doors() + t(" portas até uma sala livre", " doors to a free room") : where.room();
                if (free != null) above.text(small, small.fit(free, edge - after), after, middle + 26 * u, Colors.argb(where.best() ? 1 : 0.6, where.best() ? Colors.READY : Colors.WHITE));
            }
            String number = "" + (i + 1);
            above.text(small, number, edge - small.width(number), middle + 5 * u, Colors.argb(0.55, Colors.WHITE));
        }
        if (mates.isEmpty()) {
            String none = t("Ninguém para onde pular", "Nobody to leap to");
            above.text(small, none, (minecraft.getWindow().getWidth() - small.width(none)) / 2, minecraft.getWindow().getHeight() / 2F, Colors.argb(0.8, Colors.WHITE));
        }
        above.show(g);
    }

    private static int color(LeapList.Mate m) { return m.dead() ? Colors.DANGER : MenuHelp.color(m.role()); }

    private boolean pick(int i) {
        long now = System.currentTimeMillis();
        if (i < 0 || i >= mates.size() || mates.get(i).dead() || now - pressed < PAUSE) return false;
        pressed = now;
        hidden = now + HIDE;
        if (PaivaPack.config().leapTell) KeyCommands.send(Brand.party(t("Pulando para ", "Leaping to ") + mates.get(i).name()));
        minecraft.gameMode.handleContainerInput(menu.getMenu().containerId, mates.get(i).slot(), 0, ContainerInput.PICKUP, minecraft.player);
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { return event.button() == 0 && pick(at(event.x(), event.y())); }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int number = event.key() - GLFW.GLFW_KEY_1;
        if (number >= 0 && number < LeapList.MOST) return pick(number);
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

    /** Logo depois de um pulo, os outros somem para não tapar a frente. */
    public static boolean hides(Entity e) {
        return System.currentTimeMillis() < hidden && PaivaPack.config().leapHide && SkyBlock.inDungeon()
                && e instanceof Player && e != Minecraft.getInstance().player && e.getUUID().version() == 4;
    }

    /** Para o teste. */
    public List<String> names() { return mates.stream().map(m -> m.name() + " " + m.role()).toList(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
