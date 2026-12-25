package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.ItemCooldowns;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Quanto falta para cada coisa que salva da morte voltar: Bonzo's Mask, Spirit Mask e Phoenix. E a recarga da Gyro. */
final class SecondLives {
    /** @param item parte do código do item, ou vazio se não é um item @param safe quanto tempo o jogador fica imune */
    private record Save(String name, String item, Pattern text, long lasts, long safe) { }

    private record Used(long at, long lasts, long safe) { }

    private static final List<Save> SAVES = List.of(
            new Save("Bonzo's Mask", "BONZO_MASK", Pattern.compile("Your (?:⚚ )?Bonzo's Mask saved your life!"), 180_000, 3000),
            new Save("Spirit Mask", "SPIRIT_MASK", Pattern.compile("Second Wind Activated! Your Spirit Mask saved your life!"), 30_000, 3000),
            new Save("Phoenix", "", Pattern.compile("Your Phoenix Pet saved you from certain death!"), 60_000, 4000));
    private static final Pattern COOLDOWN = Pattern.compile("Cooldown: ([\\d.]+)s");
    private static final long SHOW_READY = 8000;
    private static final Map<String, Used> used = new LinkedHashMap<>();

    private SecondLives() { }

    private static boolean on() { return PaivaPack.config().maskTimers; }

    static void register() {
        Hud.add(new Panel("mascaras", "Recargas", "Cooldowns", Stack.Side.RIGHT, () -> on() || PaivaPack.config().gyro, SecondLives::rows,
                () -> List.of(Row.of("Bonzo's Mask", "2:41"), Row.of("Spirit Mask", t("Pronta", "Ready"), Colors.READY))));
        SkyBlock.onLeave(used::clear);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !on() || !SkyBlock.active()) return;
            String text = Texts.plain(message).strip();
            for (Save s : SAVES) if (s.text.matcher(text).matches()) used.put(s.name, new Used(System.currentTimeMillis(), lasts(s), s.safe));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (used.isEmpty()) return;
            long now = System.currentTimeMillis();
            used.entrySet().removeIf(e -> now > e.getValue().at + e.getValue().lasts + SHOW_READY);
            for (Map.Entry<String, Used> e : used.entrySet()) {
                Used u = e.getValue();
                if (now < u.at + u.lasts || u.safe < 0) continue;
                e.setValue(new Used(u.at, u.lasts, -1));
                if (on()) Alerts.show(e.getKey() + t(" voltou", " is back"), Colors.READY);
            }
        });
    }

    /** O nível de Catacombs diminui a espera; a descrição da máscara já vem com o tempo certo. */
    private static long lasts(Save s) {
        Player player = Minecraft.getInstance().player;
        if (s.item.isEmpty() || player == null) return s.lasts;
        long worn = read(player.getItemBySlot(EquipmentSlot.HEAD), s);
        for (int i = 0; worn < 0 && i < 36; i++) worn = read(player.getInventory().getItem(i), s);
        return worn < 0 ? s.lasts : worn;
    }

    private static long read(ItemStack item, Save s) {
        if (!SkyBlockItem.id(item).endsWith(s.item)) return -1;
        for (String line : SkyBlockItem.lore(item)) {
            Matcher m = COOLDOWN.matcher(line);
            if (m.find()) return Math.round(Digits.real(m.group(1)) * 1000);
        }
        return -1;
    }

    /** O que já salvou da morte há pouco e ainda não voltou: "Bonzo's Mask 1:12". */
    static List<String> waiting(long now) {
        return used.entrySet().stream().filter(e -> e.getValue().at + e.getValue().lasts > now)
                .map(e -> e.getKey() + " " + SkyTime.clock(e.getValue().at + e.getValue().lasts - now)).toList();
    }

    private static List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        long now = System.currentTimeMillis();
        if (on()) {
            for (Map.Entry<String, Used> e : used.entrySet()) {
                Used u = e.getValue();
                long safe = u.at + u.safe - now;
                long left = u.at + u.lasts - now;
                if (safe > 0) rows.add(Row.of(e.getKey(), t("imune ", "immune ") + (safe / 1000 + 1) + "s", Colors.MOON));
                else if (left > 0) rows.add(Row.of(e.getKey(), SkyTime.clock(left)));
                else rows.add(Row.of(e.getKey(), t("Pronta", "Ready"), Colors.READY));
            }
        }
        if (PaivaPack.config().gyro) {
            for (String ability : Gyro.ABILITIES) {
                double left = ItemCooldowns.left(ability);
                if (left > 0) rows.add(Row.of(ability, SkyTime.clock(Math.round(left * 1000))));
            }
        }
        return rows;
    }
}
