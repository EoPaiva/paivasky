package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Ease;
import com.exemplo.paivapack.core.Legacy;
import com.exemplo.paivapack.core.StatusText;
import com.exemplo.paivapack.core.StatusText.Vitals;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.SkyBlock;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/** Vida e mana em duas linhas finas no lugar dos corações e da comida. Sem elas na barra de ação, volta o visual do jogo. */
public final class VitalBars {
    private static final long FRESH = 4000;
    private static final int HEALTH = 0xFF8A8A;
    private static final int MANA = 0x8FC0FF;
    /** Do meio da tela até a ponta da barra de itens, em pontos da interface. */
    private static final int HALF = 91;

    private static final Ink ink = new Ink();
    private static Vitals now;
    private static long at;
    private static float health;
    private static float mana;
    private static long frame;
    private static String healthText = "";
    private static String manaText = "";
    private static String defenseText = "";

    private VitalBars() { }

    public static Vitals now() { return now; }

    static boolean showing() {
        return PaivaPack.config().vitalBars && now != null && SkyBlock.active() && System.currentTimeMillis() - at < FRESH;
    }

    static void register() {
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            if (!overlay || !SkyBlock.active()) return message;
            String text = Legacy.signs(message.getString()); // o Hypixel troca ❤ por um símbolo só dele, do mesmo tamanho
            Vitals read = StatusText.vitals(text, now);
            if (read == null) return message;
            if (!read.equals(now)) write(read);
            now = read;
            at = System.currentTimeMillis();
            return PaivaPack.config().vitalBars ? without(message, StatusText.shown(text)) : message;
        });
        SkyBlock.onLeave(() -> now = null);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath("paivapack", "vitals"), (g, delta) -> {
            if (showing() && Hud.visible() && !(Minecraft.getInstance().gui.screen() instanceof Curtain)
                    && Minecraft.getInstance().gameMode.canHurtPlayer()) draw(g);
        });
    }

    private static void write(Vitals v) {
        healthText = format(v.health()) + " / " + format(v.maxHealth());
        manaText = format(v.mana()) + " / " + format(v.maxMana()) + (v.extra() > 0 ? "  +" + format(v.extra()) : "");
        defenseText = v.defense() > 0 ? format(v.defense()) : "";
    }

    private static String format(long n) { return String.format(Locale.ROOT, "%,d", n).replace(',', '.'); }

    /** A mensagem sem os trechos que os medidores já mostram, com as cores do resto. */
    private static Component without(Component message, List<int[]> cuts) {
        MutableComponent left = Component.empty();
        int[] place = {0};
        message.visit((style, text) -> {
            StringBuilder keep = new StringBuilder();
            for (int i = 0; i < text.length(); i++) {
                int p = place[0] + i;
                if (cuts.stream().anyMatch(c -> p >= c[0] && p < c[1])) continue;
                if (text.charAt(i) == ' ' && keep.isEmpty() && left.getSiblings().isEmpty()) continue; // o que sobra fica no meio
                keep.append(text.charAt(i));
            }
            place[0] += text.length();
            if (!keep.isEmpty()) left.append(Component.literal(keep.toString()).withStyle(style));
            return Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY);
        return left.getString().isBlank() ? Component.empty() : left;
    }

    private static void draw(GuiGraphicsExtractor g) {
        long time = System.nanoTime();
        float seconds = Math.min(0.1F, (time - frame) / 1e9F);
        frame = time;
        health = Ease.follow(health, part(now.health(), now.maxHealth()), seconds, 14);
        mana = Ease.follow(mana, part(now.mana(), now.maxMana()), seconds, 14);
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        float u = Ink.scale(Size.VITALS);
        float middle = g.guiWidth() / 2F * gui;
        float base = (g.guiHeight() - 32) * gui;
        float width = (HALF - 6) * gui;
        MarkStyle life = PaivaPack.config().mark(Kind.HEALTH), magic = PaivaPack.config().mark(Kind.MANA), guard = PaivaPack.config().mark(Kind.DEFENSE);
        Type type = Style.VALUE.at(u * (float) life.letters), blue = Style.VALUE.at(u * (float) magic.letters);
        ink.start(Size.VITALS);
        bar(middle - HALF * gui, base, width, u, health, life, HEALTH);
        bar(middle + 6 * gui, base, width, u, mana, magic, MANA);
        float text = base - 7 * u - Math.max(0, 3 * u * (float) (Math.max(life.width, magic.width) - 1));
        ink.shaded(type, healthText, middle - HALF * gui, text, Colors.argb(1, Colors.WHITE));
        ink.shaded(blue, manaText, middle + HALF * gui - blue.width(manaText), text, Colors.argb(1, Colors.WHITE));
        if (!defenseText.isEmpty()) {
            // Um número solto não diz o que é: sem espaço para o nome, a defesa não aparece
            Type small = Style.DETAIL.at(u * (float) guard.letters), number = Style.VALUE.at(u * (float) guard.letters);
            String name = t("defesa", "defense");
            float nameLeft = middle - 6 * gui - small.width(name);
            float left = nameLeft - 5 * u - number.width(defenseText);
            if (left > middle - HALF * gui + type.width(healthText) + 10 * u) {
                ink.shaded(number, defenseText, left, text, Colors.argb(guard.line, guard.color(Colors.READY)));
                ink.shaded(small, name, nameLeft, text, Colors.argb(0.75 * guard.line, Colors.WHITE));
            }
        }
        ink.show(g);
    }

    private static float part(long value, long max) { return max <= 0 ? 0 : Math.clamp((float) value / max, 0, 1); }

    /** Mais grossa, ela cresce para baixo só até onde a linha de itens deixa; o resto sobe. */
    private static void bar(float x, float base, float width, float u, float part, MarkStyle m, int color) {
        float thick = Math.max(1, Math.round(3 * u * (float) m.width));
        float y = base - Math.max(0, thick - Math.max(2, Math.round(3 * u)));
        ink.round(x, y, width, thick, thick / 2, Colors.argb(m.fill, Colors.BLACK));
        if (part > 0.01F) ink.round(x, y, Math.max(thick, width * part), thick, thick / 2, Colors.argb(m.line, m.color(color)));
    }
}
