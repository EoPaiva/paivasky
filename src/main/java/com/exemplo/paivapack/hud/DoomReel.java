package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** O sorteio do Doomspiral: três colunas que giram enquanto ele sai da terra e param no que o nome dele disser. Só mostra o que o servidor já decidiu. */
public final class DoomReel {
    static final int GOLD = 0xFFD75E;
    private static final int TEAL = 0x5EE6D8;
    /** Quando faltam estas batidas para ele sair, as colunas já podem parar. */
    private static final int SETTLE = 25;
    /** Sem a frase do servidor em tanto tempo, era outra coisa. */
    private static final long LOST = 15_000;
    private static final long END = 1_400;
    private static final long STOP = 320;
    private static final float CELL = 62;
    private static final List<Item> FACES = List.of(Items.WARDEN_SPAWN_EGG, Items.SCULK, Items.ECHO_SHARD, Items.SCULK_CATALYST);
    /** Os desenhos, feitos na primeira vez que aparecem: ao abrir o mod, o jogo ainda não tem os itens prontos. */
    private static final Map<Item, ItemStack> icons = new HashMap<>();
    private static final Ink ink = new Ink();

    private static IntSupplier left = () -> -1;
    private static long from;
    private static long settled;
    private static boolean counted;
    private static Boolean sparkling;

    private DoomReel() { }

    /** @param beats quantas batidas faltam para ele sair, ou -1 */
    public static void register(IntSupplier beats) {
        left = beats;
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("paivapack", "doom"), (g, delta) -> { if (from > 0) draw(g); });
    }

    /** Quantos segundos a prévia espera antes de parar. */
    private static final int TRIAL = 4;
    private static boolean trial;

    /** O mesmo desenho, sem Doomspiral nenhum. */
    static void preview() {
        if (from > 0) return;
        start();
        trial = true;
        sparkling = true;
    }

    private static int beats() { return trial ? (int) Math.max(0, TRIAL - (System.currentTimeMillis() - from) / 1000) : left.getAsInt(); }

    public static void start() {
        if (from > 0 && !trial) return;
        trial = false;
        from = System.currentTimeMillis();
        settled = 0;
        counted = false;
        sparkling = null;
    }

    public static void stop() { from = 0; }

    public static boolean running() { return from > 0; }

    /** O aviso desta espera a roleta acabar: contaria o resultado antes. */
    public static boolean holds(String name) { return from > 0 && name.equals("Doomspiral"); }

    /** O que está escrito embaixo dela, para os testes; vazio enquanto gira. */
    public static String said() { return from > 0 && settled > 0 ? text() : ""; }

    /** O nome dele já está à vista. Uma brilhante vista depois ainda vale; o contrário não. */
    public static void result(boolean shiny) { if (from > 0 && !Boolean.TRUE.equals(sparkling)) sparkling = shiny; }

    private static String text() { return trial ? t("Prévia", "Preview") : Boolean.TRUE.equals(sparkling) ? "SPARKLING DOOMSPIRAL" : t("Doomspiral comum", "Regular Doomspiral"); }

    private static void sound(net.minecraft.sounds.SoundEvent what, float pitch) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(what, pitch, 0.6F)); }

    private static void draw(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        int beats = beats();
        counted |= beats >= 0;
        if (settled == 0 && sparkling != null && counted && beats <= SETTLE) {
            settled = now;
            sound(sparkling ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.NOTE_BLOCK_BELL.value(), 1);
        }
        if (settled > 0 ? now - settled > (sparkling ? 2 * END : END) + 3 * STOP : !counted ? now - from > LOST : beats < 0) {
            stop();
            return;
        }
        if (!Hud.visible()) return;
        var window = Minecraft.getInstance().getWindow();
        float s = Ink.scale(Size.ALERTS), middle = window.getWidth() / 2F;
        float y = Math.max(window.getHeight() * (float) PaivaPack.config().alertHeight, Hud.busy() + 40 * s) + 20 * s;
        var type = Style.ROW.at(s * 1.05F);
        boolean said = settled > 0 && now - settled > 3 * STOP;
        String text = said ? text() : beats >= 0 ? t("Ele está saindo", "It is coming out") : t("O ritual começou", "The ritual has begun");
        // A largura já conta com o resultado mais comprido: a moldura não muda de tamanho no meio
        float wide = Math.max(3 * CELL * s, type.width("SPARKLING DOOMSPIRAL")) + 36 * s, tall = CELL * s + 58 * s, in = Ease.expoOut((now - from) / 450F);
        boolean shiny = Boolean.TRUE.equals(sparkling) && settled > 0;
        int color = shiny ? GOLD : TEAL;
        ink.start(Size.ALERTS);
        ink.fade(in);
        Kit.sheet(ink, middle - wide / 2, y, wide, tall, 9 * s, 0.8);
        ink.ring(middle - wide / 2, y, wide, tall, 9 * s, Math.max(1, Math.round(1.5F * s)), Colors.argb(0.8, color));
        for (int i = 0; i < 3; i++) ink.round(middle + (i - 1) * CELL * s - 27 * s, y + 14 * s, 54 * s, CELL * s, 6 * s, Colors.argb(0.35, Colors.BLACK));
        ink.text(type, text, middle - type.width(text) / 2, y + tall - 15 * s, Colors.argb(1, said ? color : Colors.WHITE));
        ink.show(g);
        float gui = window.getGuiScale(), size = 40 * s;
        for (int i = 0; i < 3; i++) {
            long since = settled == 0 ? -1 : now - settled - i * STOP;
            boolean still = since >= 0;
            int turn = (int) ((now - from) / 85) + i * 3;
            Item face = still ? shiny ? Items.NETHER_STAR : FACES.getFirst() : FACES.get(Math.floorMod(turn, FACES.size()));
            float slide = still ? 0 : ((now - from) % 85) / 85F - 0.5F;
            float big = size * (still ? 1 + 0.3F * (1 - Ease.expoOut(since / 260F)) : 0.9F - 0.25F * Math.abs(slide)) * in;
            g.pose().pushMatrix();
            g.pose().translate((middle + (i - 1) * CELL * s - big / 2) / gui, (y + 14 * s + CELL * s / 2 + slide * 16 * s - big / 2) / gui);
            g.pose().scale(big / 16 / gui);
            g.item(icons.computeIfAbsent(face, ItemStack::new), 0, 0);
            g.pose().popMatrix();
        }
    }
}
