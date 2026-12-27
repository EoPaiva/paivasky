package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BossBarText;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.IdentityHashMap;
import java.util.Map;

/** O nome da barra do boss com a vida em número. */
public final class BossBars {
    private static final int MANY = 16;
    /** O último texto de cada barra na tela. */
    private static final Map<Component, Shown> shown = new IdentityHashMap<>();

    private record Shown(float part, Component text) { }

    private BossBars() { }

    /**
     * Chamado a cada quadro: só refaz o texto quando algo mudou.
     *
     * @param real o nome que o servidor mandou, em inglês
     * @param name o nome que aparece, que pode estar em português
     */
    public static Component name(Component real, Component name, float now) {
        if (!PaivaPack.config().bossBarHealth || !SkyBlock.inDungeon()) return name;
        Shown last = shown.get(name);
        if (last != null && last.part == now) return last.text;
        String health = BossBarText.health(Texts.plain(real), Dungeon.run.floor(), now);
        Component text = health == null ? name : name.copy().append(Component.literal("  " + health).withStyle(ChatFormatting.WHITE));
        if (shown.size() >= MANY) shown.clear(); // cada nome novo do servidor é outro objeto
        shown.put(name, new Shown(now, text));
        return text;
    }
}
