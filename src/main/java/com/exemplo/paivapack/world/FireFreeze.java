package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Cooldowns;
import com.exemplo.paivapack.core.FreezeClock;
import com.exemplo.paivapack.core.FreezeClock.State;
import com.exemplo.paivapack.core.FreezeClock.Step;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Countdown;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.hud.Sheet;
import com.exemplo.paivapack.paint.Colors;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Fire Freeze Staff: a hora de usar no Professor, quanto falta para o círculo congelar e quanto dura o gelo. */
final class FireFreeze extends Panel {
    private static final String ABILITY = "Fire Freeze";
    /** O som do gelo: a bigorna, neste volume e neste tom. */
    private static final float RING_VOLUME = 0.6F;
    private static final float RING_PITCH = 0.4920635F;
    private static final FreezeClock clock = new FreezeClock();
    private static State now;

    private FireFreeze() {
        super("gelo", "Fire Freeze", "Fire Freeze", Stack.Side.RIGHT, () -> PaivaPack.config().fireFreeze, FireFreeze::lines,
                () -> List.of(Row.of(t("Congela em", "Freezes in"), "3.2s", Colors.MOON)));
    }

    static void register() {
        Hud.add(new FireFreeze());
        SkyBlock.onLeave(() -> {
            clock.clear();
            now = null;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!PaivaPack.config().fireFreeze || !SkyBlock.active()) return;
            String text = Texts.plain(message);
            if (!overlay) clock.hear(text, ServerClock.now());
            else if (ABILITY.equals(Cooldowns.used(text))) clock.used(ServerClock.now());
        });
        Sounds.listen(p -> {
            if (Sounds.name(p).equals("block.anvil.land") && p.getVolume() == RING_VOLUME && Math.abs(p.getPitch() - RING_PITCH) < 0.001) clock.rang(ServerClock.now());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            State before = now;
            now = PaivaPack.config().fireFreeze && SkyBlock.active() ? clock.at(ServerClock.now(), Math.round(PaivaPack.config().fireFreezeWait * 20)) : null;
            if (now == null) return;
            boolean fresh = before == null || before.step() != now.step();
            if (now.step() == Step.USE && fresh) beep(2);
            else if (now.step() == Step.WAIT && (fresh || (before.left() - 1) / 20 != (now.left() - 1) / 20)) beep(1);
            else if (now.step() == Step.FROZEN && fresh) Alerts.show(t("Congelou!", "Frozen!"), Colors.MOON);
        });
        Countdown.source(() -> now == null ? null : switch (now.step()) {
            case WAIT -> new Countdown.Beat(t("Fire Freeze em", "Fire Freeze in"), now.seconds(), Colors.WHITE, part());
            case USE -> new Countdown.Beat("Fire Freeze", t("Use agora", "Use now"), Colors.READY, part());
            case CHARGE -> new Countdown.Beat(t("Congela em", "Freezes in"), now.seconds(), Colors.MOON, part());
            case FROZEN -> null;
        });
    }

    private static float part() { return (float) now.left() / now.all(); }

    private static void beep(float pitch) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, pitch)); }

    private static List<Row> lines() {
        if (now == null) return List.of();
        return switch (now.step()) {
            case WAIT, USE -> List.of(); // isso está no meio da tela
            case CHARGE -> List.of(Row.of(t("Congela em", "Freezes in"), now.seconds(), Colors.MOON));
            case FROZEN -> List.of(Row.of(t("Congelado por", "Frozen for"), now.seconds(), Colors.READY));
        };
    }

    @Override
    protected void settings(Sheet to) {
        var c = PaivaPack.config();
        to.head("Professor").slider(t("Usar depois da fala", "Use after his line"), 0.5, 8, 0.1, () -> c.fireFreezeWait, v -> c.fireFreezeWait = v, v -> Sheet.number(v) + "s");
    }

    @Override
    protected void forget() { PaivaPack.config().fireFreezeWait = new com.exemplo.paivapack.core.Config().fireFreezeWait; }
}
