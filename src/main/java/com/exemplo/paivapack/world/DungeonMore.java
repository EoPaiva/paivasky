package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.DungeonText;
import com.exemplo.paivapack.core.FightText;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.mixin.PlayerTabAccessor;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;

/** Marcos, bênçãos, terminais e os dragões do M7. */
final class DungeonMore {
    private static final int JUMP = 10_000;
    private static final int PLINGS = 5;
    private static final Map<String, String> blessings = new LinkedHashMap<>();
    private static int milestone;
    private static boolean jumping;
    private static int plings;
    private static String found = "";
    private static FightText.Step last;

    private DungeonMore() { }

    static void register(Config c) {
        Hud.add(new Panel("marcos", "Minha run", "My run", Stack.Side.LEFT, () -> c.dungeonMore, DungeonMore::rows, () -> List.of(
                Row.of(t("Marco", "Milestone"), "3", Colors.READY), Row.of(t("Bênçãos", "Blessings"), "Power 12  Time 5"))));
        Dragons.register(c);
        SkyBlock.onLeave(() -> {
            blessings.clear();
            milestone = plings = 0;
            jumping = false;
            found = "";
            last = null;
        });
        SkyBlock.onRead(() -> { if (c.dungeonMore && SkyBlock.inDungeon()) blessings(); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null || !SkyBlock.inDungeon()) return;
            boolean now = mc.level.getWorldBorder().getWarningTime() == JUMP && !Dungeon.boss('3');
            if (c.shadowAssassin && now && !jumping) Alerts.show(t("Shadow Assassin pulando!", "Shadow Assassin jumping!"), Colors.DANGER);
            jumping = now;
            if (mc.player != null && !mc.player.isShiftKeyDown()) plings = 0;
        });
        Sounds.listen(p -> {
            if (!c.springBoots || !Dungeon.boss('7')) return;
            String name = Sounds.name(p);
            if (name.equals("entity.firework_rocket.launch") || name.equals("entity.generic.eat")) plings = 0;
            if (!name.equals("block.note_block.pling") || Minecraft.getInstance().player == null || !Minecraft.getInstance().player.isShiftKeyDown() || !wearing()) return;
            if (++plings == PLINGS) Alerts.show(t("Spring Boots prontas!", "Spring Boots ready!"), Colors.READY);
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!SkyBlock.inDungeon()) return;
            String text = Texts.plain(message);
            if (overlay) {
                String now = DungeonText.secrets(text);
                if (now != null) RoomGhost.counted(now);
                boolean one = now != null && more(found, now);
                if (one) RouteRecorder.counted();
                if (c.secretChime && one) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F));
                found = now == null ? "" : now;
                return;
            }
            if (!c.dungeonMore) return;
            int mark = FightText.milestone(text);
            if (mark > 0) {
                milestone = mark;
                if (mark == 3) Alerts.show(t("Marco 3: já conta para a run", "Milestone 3 reached"), Colors.READY);
            }
            FightText.Step step = FightText.step(text);
            if (step != null) last = step.done() == step.all() ? null : step;
        });
    }

    /** Só vale se é a mesma sala: o total mudou, é outra. */
    private static boolean more(String before, String now) {
        String[] a = before.split("/");
        String[] b = now.split("/");
        return a.length == 2 && b.length == 2 && a[1].equals(b[1]) && Digits.whole(b[0]) > Digits.whole(a[0]);
    }

    private static boolean wearing() {
        return SkyBlockItem.id(Minecraft.getInstance().player.getItemBySlot(EquipmentSlot.FEET)).equals("SPRING_BOOTS");
    }

    private static void blessings() {
        Component footer = ((PlayerTabAccessor) Minecraft.getInstance().gui.hud.getTabList()).paivapack$footer();
        if (footer == null) return;
        for (String line : Texts.plain(footer).split("\n")) {
            String[] one = FightText.blessing(line);
            if (one != null) blessings.put(one[0], one[1]);
        }
    }

    private static List<Row> rows() {
        if (!SkyBlock.inDungeon()) return List.of();
        List<Row> rows = new ArrayList<>();
        if (milestone > 0) rows.add(Row.of(t("Marco", "Milestone"), "" + milestone, milestone >= 3 ? Colors.READY : Colors.DANGER));
        blessings.forEach((name, level) -> rows.add(Row.of(name, level)));
        if (last != null) rows.add(Row.of(switch (last.what()) {
            case "device" -> "Devices";
            case "lever" -> t("Alavancas", "Levers");
            default -> t("Terminais", "Terminals");
        }, last.done() + "/" + last.all()));
        return rows;
    }
}
