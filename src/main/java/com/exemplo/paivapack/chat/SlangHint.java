package com.exemplo.paivapack.chat;

import com.exemplo.paivapack.core.Slang;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Sublinha as gírias do SkyBlock nas mensagens dos outros; o mouse em cima mostra o que querem dizer. */
final class SlangHint {
    private SlangHint() { }

    static Component explain(Component message) {
        List<Style> styles = new ArrayList<>();
        List<String> parts = new ArrayList<>();
        message.visit((style, text) -> {
            styles.add(style);
            parts.add(text);
            return Optional.empty();
        }, Style.EMPTY);
        List<List<Slang.Piece>> cut = Slang.cut(parts, Minecraft.getInstance().getUser().getName());
        if (cut.isEmpty()) return message;
        MutableComponent all = Component.empty();
        for (int i = 0; i < cut.size(); i++) {
            Style style = styles.get(i);
            for (Slang.Piece p : cut.get(i)) {
                // O que o servidor já explica com o mouse continua dele
                boolean ours = p.word() != null && style.getHoverEvent() == null;
                all.append(Component.literal(p.text()).withStyle(!ours ? style
                        : style.withUnderlined(true).withHoverEvent(new HoverEvent.ShowText(Component.literal(p.word() + ": " + Slang.meaning(p.word()))))));
            }
        }
        return all;
    }
}
