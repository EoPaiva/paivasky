package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.M7Dragons;
import com.exemplo.paivapack.core.SeventhFloor;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Ajuda nos bosses: a vida dos guardiões e dragões. */
public final class DungeonBoss {
    private static final Pattern GUARDIAN = Pattern.compile("(?:﴾ )?(The Professor|\\w+ Guardian) ([\\d.,]+[kKMB]?)❤.*");

    private static final Map<String, String> health = new LinkedHashMap<>();
    /** As lanternas que acendem em volta da arena do Thorn, em x e z. Posições do NoammAddons (GPL-3.0). */
    private static final int LAMP_Y = 77;
    private static final Set<BlockPos> LAMPS = lamps(-3, 33, -9, 31, -16, 26, -20, 20, -23, 13, -24, 6, -24, 0, -22, -7, -18, -13, -12, -19, -5, -22, 1, -24, 8, -24,
            14, -23, 21, -19, 27, -14, 31, -8, 33, -1, 34, 5, 33, 12, 31, 19, 27, 25, 20, 30, 14, 33, 7, 34);
    private static final Set<BlockPos> MASTER_LAMPS = lamps(-2, 33, -7, 32, -13, 28, -17, 24, -21, 18, -23, 13, -24, 7, -24, 2, -23, -4, -21, -9, -17, -14, -12, -19, -6, -22,
            -1, -23, 5, -24, 10, -24, 16, -22, 21, -19, 27, -15, 30, -10, 32, -5, 34, 1, 34, 7, 33, 12, 31, 18, 28, 23,
            23, 28, 18, 31, 12, 33, 7, 34);
    private static final BlockPos LAST_LAMP = new BlockPos(7, LAMP_Y, 34);
    private static final int BEAR = 68;
    private static final Set<BlockPos> lit = new HashSet<>();
    private static long bearAt;

    private DungeonBoss() { }

    private static boolean on() { return PaivaPack.config().bossHelp && SkyBlock.inDungeon(); }

    public static void register() {
        Livid.register();
        SpiritBoss.register();
        Glass.register();
        Hud.add(new Panel("boss", "Boss", "Boss", Stack.Side.RIGHT, () -> PaivaPack.config().bossHelp, DungeonBoss::rows,
                () -> List.of(Row.of("Power", "84%"))));
        SkyBlock.onLeave(() -> {
            health.clear();
            lit.clear();
            bearAt = 0;
        });
        BlockChanges.listen(() -> on() && Dungeon.boss('4'), (pos, state) -> {
            if (pos.getY() != LAMP_Y || !lampsHere().contains(pos)) return;
            boolean on = state.is(Blocks.SEA_LANTERN);
            if (on) lit.add(pos);
            else lit.remove(pos);
            if (pos.equals(LAST_LAMP)) bearAt = on ? ServerClock.now() + BEAR : 0;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !on()) return;
            String text = Texts.plain(message).strip();
            if (text.equals("A Spirit Bear has appeared!")) Alerts.show(t("Spirit Bear nasceu!", "Spirit Bear is up!"), Colors.READY);
        });
        Entities.watch(DungeonBoss::on, health::clear, DungeonBoss::look);
    }

    private static Set<BlockPos> lamps(int... at) {
        Set<BlockPos> all = new HashSet<>();
        for (int i = 0; i < at.length; i += 2) all.add(new BlockPos(at[i], LAMP_Y, at[i + 1]));
        return all;
    }

    private static Set<BlockPos> lampsHere() { return Dungeon.run.master() ? MASTER_LAMPS : LAMPS; }

    // ---- entidades

    private static void look(Entity e) {
        if (e instanceof Zombie z && z.isBaby() && !z.isAlive() && Dungeon.run.mimicFloor() && bare(z)) Dungeon.run.killedMimic();
        if (e instanceof EnderDragon d && Dungeon.run.floor().equals("M7") && d.isAlive()) {
            health.put(M7Dragons.near(d.getX(), d.getZ()).label(), Math.round(d.getHealth() / d.getMaxHealth() * 100) + "%");
        }
        if (!(e instanceof ArmorStand stand)) return;
        if (Dungeon.boss('3') && stand.hasCustomName()) {
            Matcher m = GUARDIAN.matcher(Texts.plain(stand.getCustomName()));
            if (m.matches()) health.put(m.group(1).replace("The ", ""), m.group(2));
        }
    }

    /** O mimic não usa armadura; os outros zumbis pequenos usam. */
    private static boolean bare(Zombie z) {
        for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (z.hasItemInSlot(s)) return false;
        }
        return true;
    }

    // ---- painel

    private static List<Row> rows() {
        if (!SkyBlock.inDungeon()) return List.of();
        List<Row> rows = new ArrayList<>();
        long bear = bearAt - ServerClock.now();
        if (bear > 0) rows.add(Row.big("Spirit Bear", SeventhFloor.seconds(bear), 0xD0A6FF));
        else if (Dungeon.boss('4') && !lit.isEmpty()) rows.add(Row.of("Spirit Bear", lit.size() + "/" + lampsHere().size()));
        Livid.rows(rows);
        health.forEach((name, left) -> rows.add(Row.of(name, left)));
        return rows;
    }
}
