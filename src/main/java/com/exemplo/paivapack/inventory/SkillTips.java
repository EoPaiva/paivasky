package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Roman;
import com.exemplo.paivapack.core.SkillOver;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Texts;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Escreve, no menu de skills, o nível de quem já passou do último do jogo. */
final class SkillTips {
    private SkillTips() { }

    static void write(List<Component> lines) {
        if (lines.size() < 3 || !(net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s) || !Texts.plain(s.getTitle()).contains("Skills")) return;
        List<String> plain = lines.stream().map(Texts::plain).toList();
        SkillOver.Sheet found = SkillOver.read(plain.getFirst(), plain.subList(1, plain.size()));
        if (found == null || found.level().over() <= 0) return;
        SkillOver.Level l = found.level();
        String level = PaivaPack.config().skillNumbers ? "" + l.level() : found.roman() ? Roman.write(l.level()) : "" + l.level();
        int at = found.xp() + 2;
        lines.add(at, Component.literal(t("Seria o nível ", "Would be level ")).withColor(Colors.DIM).append(Component.literal(level).withColor(Colors.READY)));
        lines.add(at + 1, Component.literal(t("Até o próximo: ", "To the next: ")).withColor(Colors.DIM).append(Component.literal(Words.whole(l.now()) + "/" + Words.whole(l.need())).withColor(Colors.WHITE)));
        lines.add(at + 2, Component.literal(t("Além do máximo: ", "Past the top: ")).withColor(Colors.DIM).append(Component.literal(Words.whole(l.over()) + " XP").withColor(Colors.WHITE)));
    }
}
