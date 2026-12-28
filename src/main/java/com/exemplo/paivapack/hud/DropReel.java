package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.DropList;
import com.exemplo.paivapack.core.DropNews;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.Reel;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.inventory.ItemDrawer;
import com.exemplo.paivapack.inventory.PetPanel;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A animação de um drop raro: os itens correm no alto da tela e param no que caiu. Não cobre a mira nem segura clique nenhum. */
public final class DropReel {
    record Slot(String name, ItemStack icon, int color) {
        @Override
        public boolean equals(Object o) { return o instanceof Slot s && s.name.equals(name); }

        @Override
        public int hashCode() { return name.hashCode(); }
    }

    private static final long SPIN = 3000;
    private static final long SHOW = 1900;
    private static final long LEAVE = 260;
    private static final long PULSE = 700;
    private static final long TICK = 45;
    /** Quantos itens diferentes passam. */
    private static final int KINDS = 14;
    private static final int FEWEST = 3;
    /** Quantos lugares se veem de cada lado. */
    private static final double SIDE = 4;
    private static final float STEP = 80;
    private static final float ICON = 56;
    private static final Ink ink = new Ink();

    private static Reel<Slot> reel;
    private static DropNews news;
    /** O item já saiu daqui para o centro da tela: o resto só termina de sumir. */
    private static boolean gone;
    private static long from;
    private static boolean landed;
    private static int passed;
    private static long ticked;

    private DropReel() { }

    /** O item que está na fita agora, ou vazio. */
    public static String showing() { return reel == null ? "" : reel.winner().name; }

    /** Se ela já parou no item. */
    public static boolean stopped() { return reel != null && landed; }

    /**
     * Começa a animação; quando ela para, o item vai para o centro da tela, ou sai o aviso escrito.
     *
     * @param icon o desenho do item, se já se sabe
     * @return falso se não deu: outra ainda está na tela, ou a lista de itens não chegou
     */
    public static boolean start(DropNews said, ItemStack icon) {
        String name = said.name(), tier = said.tier();
        if (reel != null && !gone) return showing().equals(name);
        Slot winner = icon == null ? slot(name, tier, DropList.find(name, tier)) : new Slot(name, icon, color(name, tier));
        if (winner == null) return false;
        List<Slot> others = others(name, tier);
        if (others.size() < FEWEST) return false;
        reel = new Reel<>(winner, others, ThreadLocalRandom.current());
        news = said;
        gone = false;
        from = System.currentTimeMillis();
        landed = false;
        passed = 0;
        return true;
    }

    /** Completa o que será escrito quando ela parar. @return se é este o item que está nela */
    public static boolean join(String name, String end) {
        if (reel == null || landed || !showing().equals(name)) return false;
        news = news.with(end);
        return true;
    }

    /** Os que caem no mesmo lugar que ele; sem saber qual é, qualquer drop raro. */
    private static List<Slot> others(String name, String tier) {
        DropList.Thing mine = DropList.find(name, tier);
        List<DropList.Thing> pool = new ArrayList<>(mine == null ? DropList.all()
                : DropList.sections().stream().filter(s -> s.things().contains(mine)).findFirst().orElseThrow().things());
        Collections.shuffle(pool);
        List<Slot> made = new ArrayList<>();
        pool.removeIf(t -> !DropList.listed(t, java.util.Set.of(), java.util.Set.of()));
        for (DropList.Thing t : pool) {
            if (made.size() >= KINDS) break;
            Slot s = t.equals(mine) ? null : slot(t.name(), t.tier(), t);
            if (s != null) made.add(s);
        }
        return made;
    }

    static Slot slot(String name, String tier, DropList.Thing thing) {
        ItemStack icon;
        if (thing != null && thing.book()) icon = new ItemStack(Items.ENCHANTED_BOOK);
        else if (!tier.isEmpty()) icon = PetPanel.find(name);
        else {
            String id = ItemDrawer.id(name);
            // Um livro é anunciado só pelo encantamento
            icon = id != null ? ItemDrawer.of(id) : name.matches(".+ [IVX]+") ? new ItemStack(Items.ENCHANTED_BOOK) : ItemStack.EMPTY;
        }
        return icon.isEmpty() || icon.is(Items.BARRIER) ? null : new Slot(name, icon, color(name, tier));
    }

    private static int color(String name, String tier) {
        if (!tier.isEmpty()) return Rarity.soft(tier);
        String id = ItemDrawer.id(name);
        Catalog all = ItemDrawer.catalog();
        Catalog.Entry e = id == null || all == null ? null : all.get(id);
        return e == null || e.tier().isEmpty() ? Colors.WHITE : Rarity.soft(e.tier());
    }

    static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("paivapack", "reel"), (g, delta) -> {
            if (reel != null && !(Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen)) draw(g, false);
        });
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen instanceof AbstractContainerScreen) ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> { if (reel != null) draw(g, true); });
        });
    }

    private static void sound(net.minecraft.sounds.SoundEvent what, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(what, pitch, volume));
    }

    /** @param over com um baú aberto ela vai para o alto, em um fundo próprio, para não se misturar com os espaços */
    private static void draw(GuiGraphicsExtractor g, boolean over) {
        long now = System.currentTimeMillis();
        double time = PaivaPack.config().alertTime;
        long spin = Math.round(SPIN * time), age = now - from, after = age - spin;
        if (gone && after > LEAVE) {
            reel = null;
            return;
        }
        long show = gone ? LEAVE : Math.round(SHOW * time);
        double at = reel.at(age / (double) spin);
        if (!landed && (int) (at + 0.5) != passed && now - ticked > TICK) {
            passed = (int) (at + 0.5);
            ticked = now;
            sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.5F, 0.35F);
        }
        Minecraft mc = Minecraft.getInstance();
        var window = mc.getWindow();
        float s = Ink.scale(Size.ALERTS);
        float middle = window.getWidth() / 2F;
        // Embaixo de onde o nome vai aparecer
        float y = Math.max(window.getHeight() * (float) PaivaPack.config().alertHeight, Hud.busy() + 52 * s) + 78 * s;
        if (over) y = 108 * s;
        if (after >= 0 && !landed) {
            landed = true;
            gone = DropShow.start(news, reel.winner(), middle, y, ICON * 1.35F * s);
            if (gone) return;
            Alerts.drop(news.text());
        }
        if (after > show) {
            reel = null;
            return;
        }
        if (!Hud.visible()) return;
        float in = Ease.expoOut(age / 450F);
        float out = Math.clamp((show - after) / (float) LEAVE, 0, 1);
        float won = landed ? Ease.expoOut(after / 420F) : 0;
        ink.start(Size.ALERTS);
        ink.fade(in * out);
        if (over) {
            float half = (float) SIDE * STEP * s, tall = 104 * s;
            ink.round(middle - half, y - tall / 2, 2 * half, tall, tall / 2, Colors.argb(0.9, Colors.BLACK));
        }
        // O ponteiro: dois traços finos, em cima e embaixo do item do meio
        float thick = Math.max(1, Math.round(1.5F * s));
        float gap = (ICON * 0.5F + 16 + won * 14) * s;
        int color = landed ? reel.winner().color : Colors.WHITE;
        ink.rect(Math.round(middle - thick / 2), y - gap - 9 * s, thick, 9 * s, Colors.argb(0.9, color));
        ink.rect(Math.round(middle - thick / 2), y + gap, thick, 9 * s, Colors.argb(0.9, color));
        if (landed && !gone && after < PULSE) {
            float open = Ease.expoOut(after / (float) PULSE);
            float r = (34 + 70 * open) * s;
            ink.ring(middle - r, y - r, 2 * r, 2 * r, r, Math.max(1, Math.round(2 * s)), Colors.argb(0.7 * (1 - open), color));
        }
        List<Slot> all = reel.all();
        int first = Math.max(0, (int) Math.ceil(at - SIDE)), last = Math.min(all.size() - 1, (int) Math.floor(at + SIDE));
        float[] sizes = new float[last - first + 1];
        for (int i = first; i <= last; i++) {
            double off = Math.abs(i - at) / SIDE;
            float size = (float) (ICON * (1 - off * off) * (1 + 0.35 * Math.max(0, 1 - Math.abs(i - at)))) * s * in * out;
            sizes[i - first] = size * (i == Reel.BEFORE ? gone ? 0 : 1 + 0.45F * won : 1 - won);
            float x = middle + (float) (i - at) * STEP * s;
            float line = sizes[i - first] * 0.62F;
            if (line > 2) ink.rect(x - line / 2, y + sizes[i - first] / 2 + 5 * s, line, thick, Colors.argb(0.85 * (1 - off), all.get(i).color));
        }
        ink.show(g);
        float gui = window.getGuiScale();
        for (int i = first; i <= last; i++) {
            float size = sizes[i - first];
            if (size < 3) continue;
            g.pose().pushMatrix();
            g.pose().translate((middle + (float) (i - at) * STEP * s - size / 2) / gui, (y - size / 2) / gui);
            g.pose().scale(size / 16 / gui);
            g.item(all.get(i).icon, 0, 0);
            g.pose().popMatrix();
        }
    }
}
