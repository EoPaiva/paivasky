package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BossBarText;
import com.exemplo.paivapack.mixin.BossBarAccessor;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** O nome da barra do boss com a vida em número. */
public final class BossBars {
    private static final int MANY = 16;
    /** O último texto de cada barra na tela. */
    private static final Map<Component, Shown> shown = new IdentityHashMap<>();

    private record Shown(float part, Component text) { }

    /** Quanto a barra de um boss fica vazia antes de contar como morto: entre duas fases ela pode passar por zero. */
    private static final long EMPTY = 3000;
    private static final float BACK = 0.02F;
    private static final Map<LerpingBossEvent, Dead> dead = new IdentityHashMap<>();
    private static final Map<LerpingBossEvent, Long> empty = new IdentityHashMap<>();

    private record Dead(String name, float part) { }

    private BossBars() { }

    static void register() {
        SkyBlock.onLeave(() -> {
            dead.clear();
            empty.clear();
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !SkyBlock.active()) return;
            List<String> names = BossBarText.dead(Texts.plain(message));
            if (names.isEmpty()) return;
            for (LerpingBossEvent bar : ((BossBarAccessor) Minecraft.getInstance().gui.hud.getBossOverlay()).paivapack$events().values()) {
                String name = Texts.plain(bar.getName());
                if (names.stream().anyMatch(n -> BossBarText.of(name, n))) dead.put(bar, new Dead(name, bar.getProgress()));
            }
        });
    }

    /** As barras que ainda valem. As outras continuam no jogo, só não são desenhadas: o servidor ainda pode mexer nelas. Chamado a cada quadro. */
    public static Collection<LerpingBossEvent> alive(Collection<LerpingBossEvent> all) {
        if (!PaivaPack.config().deadBossBar || !SkyBlock.active()) return all;
        int gone = 0;
        for (LerpingBossEvent bar : all) if (gone(bar)) gone++;
        return gone == 0 ? all : all.stream().filter(b -> !dead.containsKey(b)).toList();
    }

    private static boolean gone(LerpingBossEvent bar) {
        float part = bar.getProgress();
        Dead was = dead.get(bar);
        if (was != null) {
            // Encheu ou mudou de nome: é outro boss na mesma barra
            if (part <= was.part + BACK && Texts.plain(bar.getName()).equals(was.name)) return true;
            dead.remove(bar);
        }
        if (part > 0) {
            if (!empty.isEmpty()) empty.remove(bar);
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - empty.computeIfAbsent(bar, b -> now) < EMPTY) return false;
        String name = Texts.plain(bar.getName());
        if (!BossBarText.boss(name)) {
            empty.put(bar, now); // pergunta de novo só daqui a pouco
            return false;
        }
        dead.put(bar, new Dead(name, part));
        return true;
    }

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
