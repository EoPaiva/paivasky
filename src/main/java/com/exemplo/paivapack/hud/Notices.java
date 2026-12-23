package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.BoardView;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.PickupLog;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Reminders;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** O que entra e sai do inventário, o servidor que vai fechar, os lembretes e os números da luta. */
public final class Notices {
    private record Alarm(long at, String text) { }

    private static final Pattern CLOSING = Pattern.compile(".*Server closing: (\\d+):(\\d+).*");
    private static final Pattern STACKS = Pattern.compile("(?:^| )(\\d{1,2})[ᝐ⁑҉Ѫ⚶]");
    private static final int SKYBLOCK_MENU = 8;
    private static final int LISTED = 7;
    private static final long SETTLE = 3000;
    private static final PickupLog log = new PickupLog(5000);
    private static final List<Alarm> alarms = new ArrayList<>();
    private static long arrived;
    private static int told = -1;
    private static String stacks = "";
    private static int ticks;

    private Notices() { }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("itens", "Itens", "Items", Stack.Side.LEFT, () -> c.pickupLog, Notices::items, () -> List.of(
                Row.of("Enchanted Diamond", "+3", Colors.READY), Row.of("Cobblestone", "-64", Colors.DANGER))));
        Hud.add(new Panel("numeros", "Meus números", "My stats", Stack.Side.CORNER, () -> c.statsPanel, Notices::stats, () -> List.of(
                Row.of("Speed", "400"), Row.of("Ferocity", "30"), Row.of(t("Pilhas", "Stacks"), "8"))));
        SkyBlock.onLeave(() -> {
            log.clear();
            arrived = System.currentTimeMillis();
            told = -1;
            stacks = "";
        });
        SkyBlock.onRead(() -> { if (c.restartAlert) closing(); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            long now = System.currentTimeMillis();
            if (!alarms.isEmpty() && mc.player != null) alarms.removeIf(a -> {
                if (now < a.at) return false;
                Alerts.show(a.text.isEmpty() ? t("Lembrete", "Reminder") : a.text, Colors.MOON);
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME, 1));
                return true;
            });
            if (++ticks % 5 != 0 || !c.pickupLog || !SkyBlock.active() || mc.player == null || mc.gui.screen() != null) return;
            if (now - arrived < SETTLE) {
                log.rebase();
                return;
            }
            log.look(inventory(mc), now);
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!SkyBlock.active()) return;
            if (overlay) {
                Matcher m = STACKS.matcher(message.getString());
                stacks = m.find() ? m.group(1) : "";
            } else if (c.pickupLog && message.getString().startsWith("[Sacks]")) {
                for (Component part : message.toFlatList()) {
                    if (part.getStyle().getHoverEvent() instanceof HoverEvent.ShowText hover) {
                        log.sacks(hover.value().getString(), System.currentTimeMillis());
                        break;
                    }
                }
            }
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            for (String name : new String[] {"lembrar", "remind"}) {
                dispatcher.register(ClientCommands.literal(name).requires(s -> c.reminders).then(ClientCommands.argument("quando", StringArgumentType.greedyString())
                        .executes(s -> remind(StringArgumentType.getString(s, "quando")))));
            }
        });
    }

    private static int remind(String text) {
        Reminders.Asked asked = Reminders.read(text);
        if (asked == null) {
            Offer.say(t("Escreva o tempo primeiro. Exemplo: /lembrar 10m pegar minions", "Write the time first. Example: /remind 10m collect minions"), Colors.DANGER);
            return 0;
        }
        alarms.add(new Alarm(System.currentTimeMillis() + asked.after(), asked.text()));
        Offer.say(t("Aviso em ", "Reminder in ") + SkyTime.clock(asked.after()), Colors.READY);
        return 1;
    }

    private static Map<String, Integer> inventory(Minecraft mc) {
        Map<String, Integer> all = new HashMap<>();
        var inventory = mc.player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack item = inventory.getItem(i);
            if (i == SKYBLOCK_MENU || item.isEmpty()) continue;
            all.merge(item.getHoverName().getString().strip(), item.getCount(), Integer::sum);
        }
        return all;
    }

    private static List<Row> items() {
        if (!SkyBlock.active()) return List.of();
        return log.lines(System.currentTimeMillis()).stream().limit(LISTED)
                .map(l -> Row.of(l.name(), (l.amount() > 0 ? "+" : "-") + (Math.abs(l.amount()) < 10_000 ? "" + Math.abs(l.amount()) : Prices.format(Math.abs(l.amount()))), l.amount() > 0 ? Colors.READY : Colors.DANGER)).toList();
    }

    /** Avisa na hora em que aparece, com um minuto e nos dez segundos do fim. */
    private static void closing() {
        for (String line : SkyBlock.board()) {
            Matcher m = CLOSING.matcher(line);
            if (!m.matches()) continue;
            int left = Digits.whole(m.group(1)) * 60 + Digits.whole(m.group(2));
            int step = left > 60 ? 3 : left > 10 ? 2 : 1;
            if (step != told) Alerts.show(t("O servidor fecha em ", "Server closes in ") + SkyTime.clock(left * 1000L), Colors.DANGER);
            told = step;
            return;
        }
        told = -1;
    }

    private static List<Row> stats() {
        if (!SkyBlock.active()) return List.of();
        List<Row> rows = new ArrayList<>();
        for (String name : new String[] {"Speed", "Ferocity", "Magic Find"}) {
            String value = SkyBlock.tab().value(name);
            if (value != null) rows.add(Row.of(name, BoardView.clean(value)));
        }
        if (!stacks.isEmpty()) rows.add(Row.of(t("Pilhas", "Stacks"), stacks, stacks.equals("10") ? Colors.READY : Colors.WHITE));
        return rows;
    }
}
