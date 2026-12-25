package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Legacy;
import java.util.Optional;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;

/** Todo texto do servidor passa por aqui antes de ser lido. */
public final class Texts {
    private static final Identifier FIRST = Identifier.fromNamespaceAndPath("paivapack", "texto");

    private static final int[] COLORS = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA, 0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555,
            0xFF55FF, 0xFFFF55, 0xFFFFFF};

    private Texts() { }

    /** As mensagens chegam às outras funções já com cor de verdade no lugar dos códigos. Na tela elas ficam iguais. */
    public static void register() {
        ClientReceiveMessageEvents.MODIFY_GAME.addPhaseOrdering(FIRST, Event.DEFAULT_PHASE);
        ClientReceiveMessageEvents.MODIFY_GAME.register(FIRST, (message, overlay) -> clean(message));
    }

    /** Só as letras, sem nenhum código de cor. */
    public static String plain(Component text) { return Legacy.strip(text.getString()); }

    /** O mesmo texto, com os códigos trocados por cor e negrito. */
    public static Component clean(Component text) {
        if (text.getString().indexOf(Legacy.MARK) < 0) return text;
        MutableComponent all = Component.empty();
        text.visit((style, part) -> {
            Style now = style;
            int from = 0;
            for (int i = part.indexOf(Legacy.MARK); i >= 0; i = part.indexOf(Legacy.MARK, from)) {
                if (i > from) all.append(Component.literal(part.substring(from, i)).withStyle(now));
                from = Math.min(part.length(), i + 2);
                ChatFormatting code = i + 1 < part.length() ? ChatFormatting.getByCode(part.charAt(i + 1)) : null;
                if (code == ChatFormatting.RESET) now = style;
                else if (code != null) now = now.applyLegacyFormat(code);
            }
            if (from < part.length()) all.append(Component.literal(part.substring(from)).withStyle(now));
            return Optional.empty();
        }, Style.EMPTY);
        return all;
    }

    /**
     * O mesmo texto sem nada que mande ou escreva um comando. Uma mensagem guardada de outro servidor não pode agir neste.
     * Só passam o endereço, que o jogo confirma antes de abrir, e o copiar.
     */
    public static Component inert(Component text) {
        boolean acts = text.visit((style, part) -> safe(style) ? Optional.empty() : Optional.of(true), Style.EMPTY).orElse(false);
        if (!acts) return text;
        MutableComponent all = Component.empty();
        text.visit((style, part) -> {
            all.append(Component.literal(part).withStyle(safe(style) ? style : style.withClickEvent(null).withInsertion(null)));
            return Optional.empty();
        }, Style.EMPTY);
        return all;
    }

    private static boolean safe(Style style) {
        ClickEvent click = style.getClickEvent();
        return style.getInsertion() == null && (click == null || click instanceof ClickEvent.OpenUrl || click instanceof ClickEvent.CopyToClipboard);
    }

    /** Ao contrário: a cor e o negrito viram códigos, que a letra dos painéis entende. Uma cor livre vira a mais parecida. */
    public static String coded(Component text) {
        StringBuilder all = new StringBuilder();
        String[] last = {""};
        text.visit((style, part) -> {
            String code = code(style);
            if (part.indexOf(Legacy.MARK) < 0 && !code.equals(last[0]) && !part.isBlank()) {
                all.append(code.isEmpty() ? "§r" : code);
                last[0] = code;
            }
            all.append(Legacy.signs(part));
            return Optional.empty();
        }, Style.EMPTY);
        return all.toString();
    }

    private static String code(Style style) {
        TextColor color = style.getColor();
        String best = style.isBold() ? "§r" : "";
        double least = Double.MAX_VALUE;
        if (color != null) for (int i = 0; i < COLORS.length; i++) {
            double far = 0;
            for (int shift = 0; shift <= 16; shift += 8) far += Math.pow((COLORS[i] >> shift & 255) - (color.getValue() >> shift & 255), 2);
            if (far >= least) continue;
            least = far;
            best = "§" + Character.forDigit(i, 16);
        }
        return best + (style.isBold() ? "§l" : "");
    }
}
