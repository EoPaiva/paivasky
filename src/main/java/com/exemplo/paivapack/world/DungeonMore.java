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
    private enum Statue {
        POWER("Power", 27, 14, 59, 0xFF8A8A), FLAME("Flame", 85, 14, 56, 0xFFC08A), APEX("Apex", 27, 14, 94, 0x9BE8BF),
        ICE("Ice", 84, 14, 94, 0xA6D8FF), SOUL("Soul", 56, 14, 125, 0xC9B8FF);

        private final String name;
        private final BlockPos at;
        private final int color;

        Statue(String name, int x, int y, int z, int color) {
            this.name = name;
            this.at = new BlockPos(x, y, z);
            this.color = color;
        }
    }

    private static final int JUMP = 10_000;
    private static final int PLINGS = 5;
    private static final long DRAGON_IN = 5000;
    private static final Map<Statue, Long> dragons = new EnumMap<>(Statue.class);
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
        Hud.add(new Panel("dragoes", "Dragões", "Dragons", Stack.Side.TOP, () -> c.dragonTimers, DungeonMore::dragonRows, () -> List.of(
                Row.big("Power", "4.2", Statue.POWER.color))));
        SkyBlock.onLeave(() -> {
            dragons.clear();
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
            dragons.values().removeIf(at -> System.currentTimeMillis() > at);
        });
        Sounds.listen(p -> {
            if (!c.springBoots || !Dungeon.boss('7')) return;
            String name = Sounds.name(p);
            if (name.equals("entity.firework_rocket.launch") || name.equals("entity.generic.eat")) plings = 0;
            if (!name.equals("block.note_block.pling") || Minecraft.getInstance().player == null || !Minecraft.getInstance().player.isShiftKeyDown() || !wearing()) return;
            if (++plings == PLINGS) Alerts.show(t("Spring Boots prontas!", "Spring Boots ready!"), Colors.READY);
        });
        Particles.listen(p -> {
            if (!c.dragonTimers || p.getParticle().getType() != ParticleTypes.FLAME || !Dungeon.boss('7') || p.getY() < 14 || p.getY() > 19) return;
            for (Statue s : Statue.values()) {
                if (Math.abs(p.getX() - s.at.getX()) > 3 || Math.abs(p.getZ() - s.at.getZ()) > 3 || dragons.containsKey(s)) continue;
                dragons.put(s, System.currentTimeMillis() + DRAGON_IN);
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!SkyBlock.inDungeon()) return;
            String text = Texts.plain(message);
            if (overlay) {
                String now = DungeonText.secrets(text);
                if (c.secretChime && now != null && more(found, now)) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F));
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
        WorldDrawing.add(camera -> {
            if (!c.dragonTimers) return;
            long now = System.currentTimeMillis();
            dragons.forEach((s, at) -> { if (at > now) Draw.place(s.at, s.color, s.name + " " + SlayerHelp.seconds(at - now)); });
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

    private static List<Row> dragonRows() {
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        dragons.forEach((s, at) -> { if (at > now) rows.add(Row.big(s.name, SlayerHelp.seconds(at - now), s.color)); });
        return rows;
    }
}
