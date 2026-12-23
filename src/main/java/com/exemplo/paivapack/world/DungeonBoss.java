package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ajuda nos bosses: o Livid certo, onde caem os mobs do Watcher, vida dos guardiões e dragões e o tempo das máscaras. */
public final class DungeonBoss {
    private record Save(String name, Pattern text, long lasts) { }

    /** @param from onde o mob estava quando apareceu */
    private record Fall(Vec3 from, Vec3 to) { }

    private static final List<Save> SAVES = List.of(
            new Save("Bonzo's Mask", Pattern.compile("Your (?:⚚ )?Bonzo's Mask saved your life!"), 180_000),
            new Save("Spirit Mask", Pattern.compile("Second Wind Activated! Your Spirit Mask saved your life!"), 30_000),
            new Save("Phoenix", Pattern.compile("Your Phoenix Pet saved you from certain death!"), 60_000));
    private static final long SHOW_READY = 8000;
    private static final String FREEZE = "[BOSS] The Professor: Oh? You found my Guardians' one weakness?";
    private static final long FREEZE_IN = 5700;
    private static final BlockPos LIVID_WOOL = new BlockPos(5, 110, 42);
    private static final long LIVID_WAIT = 2000;
    private static final Pattern GUARDIAN = Pattern.compile("(?:﴾ )?(The Professor|\\w+ Guardian) ([\\d.,]+[kKMB]?)❤.*");
    /** Os mobs do Watcher caem mais longe na primeira leva. */
    private static final double FIRST_FALL = 16.1;
    private static final double NEXT_FALL = 11.9;
    private static final int FIRST_WAVE = 4;

    private static final Map<String, Long> saved = new LinkedHashMap<>();
    private static final Map<String, String> health = new LinkedHashMap<>();
    private static final Map<Entity, Fall> falls = new HashMap<>();
    private static long freezeAt;
    private static long blindSince;
    private static Entity livid;
    private static int fallen;

    private DungeonBoss() { }

    private static boolean on() { return PaivaPack.config().bossHelp && SkyBlock.inDungeon(); }

    public static void register() {
        Hud.add(new Panel("boss", "Boss", "Boss", Stack.Side.RIGHT, () -> PaivaPack.config().bossHelp, DungeonBoss::rows,
                () -> List.of(Row.of("Bonzo's Mask", "2:41"))));
        SkyBlock.onLeave(() -> {
            saved.clear();
            health.clear();
            falls.clear();
            freezeAt = blindSince = 0;
            livid = null;
            fallen = 0;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !on()) return;
            String text = message.getString().strip();
            long now = System.currentTimeMillis();
            for (Save s : SAVES) if (s.text.matcher(text).find()) saved.put(s.name, now + s.lasts);
            if (text.equals(FREEZE)) freezeAt = now + FREEZE_IN;
            if (text.equals("A Spirit Bear has appeared!")) Alerts.show(t("Spirit Bear nasceu!", "Spirit Bear is up!"), Colors.READY);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!on() || mc.player == null) return;
            long now = System.currentTimeMillis();
            if (freezeAt > 0 && now >= freezeAt) {
                freezeAt = 0;
                Alerts.show(t("Fire Freeze agora!", "Fire Freeze now!"), Colors.MOON);
            }
            if (livid == null && Dungeon.boss('5')) findLivid(mc, now);
        });
        Entities.watch(DungeonBoss::on, () -> {
            health.clear();
            falls.keySet().removeIf(e -> !e.isAlive());
        }, DungeonBoss::look);
        WorldDrawing.add(camera -> {
            if (!on()) return;
            if (livid != null && livid.isAlive() && Entities.visible(livid)) Draw.visible(Entities.box(livid).inflate(0.1), Colors.READY);
            for (Fall f : falls.values()) {
                if (f.to == null) continue;
                Draw.visible(new AABB(f.to.x - 0.5, f.to.y + 2, f.to.z - 0.5, f.to.x + 0.5, f.to.y + 4, f.to.z + 0.5), 0xFFC08A);
            }
        });
    }

    // ---- Livid: a cor da lã no teto é a do verdadeiro, depois que a cegueira do começo passa

    private static void findLivid(Minecraft mc, long now) {
        if (blindSince == 0) {
            if (mc.player.hasEffect(MobEffects.BLINDNESS)) blindSince = now;
            return;
        }
        if (now - blindSince < LIVID_WAIT) return;
        String name = lividName(mc.level.getBlockState(LIVID_WOOL).getBlock());
        if (name == null) return;
        for (Player p : mc.level.players()) {
            if (!p.getName().getString().equals(name + " Livid")) continue;
            livid = p;
            Alerts.show(t("Livid certo: ", "Right Livid: ") + name, Colors.READY);
            return;
        }
    }

    private static String lividName(Block wool) {
        if (wool == Blocks.WOOL.red()) return "Hockey";
        if (wool == Blocks.WOOL.yellow()) return "Arcade";
        if (wool == Blocks.WOOL.lime()) return "Smile";
        if (wool == Blocks.WOOL.green()) return "Frog";
        if (wool == Blocks.WOOL.blue()) return "Scream";
        if (wool == Blocks.WOOL.magenta()) return "Crossed";
        if (wool == Blocks.WOOL.purple()) return "Purple";
        if (wool == Blocks.WOOL.gray()) return "Doctor";
        return wool == Blocks.WOOL.white() ? "Vendetta" : null;
    }

    // ---- entidades

    private static void look(Entity e) {
        if (e instanceof Zombie z && z.isBaby() && !z.isAlive() && Dungeon.run.mimicFloor() && bare(z)) Dungeon.run.killedMimic();
        if (e instanceof EnderDragon d && Dungeon.run.floor().equals("M7") && d.isAlive()) {
            health.put(dragon(d.position()), Math.round(d.getHealth() / d.getMaxHealth() * 100) + "%");
        }
        if (!(e instanceof ArmorStand stand)) return;
        if (Dungeon.boss('3') && stand.hasCustomName()) {
            Matcher m = GUARDIAN.matcher(stand.getCustomName().getString());
            if (m.matches()) health.put(m.group(1).replace("The ", ""), m.group(2));
        }
        if (Dungeon.run.phase().equals("watcher")) fall(stand);
    }

    /** O mimic não usa armadura; os outros zumbis pequenos usam. */
    private static boolean bare(Zombie z) {
        for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (z.hasItemInSlot(s)) return false;
        }
        return true;
    }

    /** O dragão tem o nome da estátua mais perto. */
    private static String dragon(Vec3 at) {
        String[] names = {"Power", "Apex", "Soul", "Ice", "Flame"};
        double[][] statues = {{27, 59}, {27, 94}, {56, 125}, {84, 94}, {85, 56}};
        int best = 0;
        for (int i = 1; i < names.length; i++) {
            if (Math.hypot(at.x - statues[i][0], at.z - statues[i][1]) < Math.hypot(at.x - statues[best][0], at.z - statues[best][1])) best = i;
        }
        return names[best];
    }

    /** Uma cabeça que sai de perto do Watcher anda reto até o lugar em que o mob nasce. */
    private static void fall(ArmorStand stand) {
        if (!stand.hasItemInSlot(EquipmentSlot.HEAD)) return;
        Fall f = falls.get(stand);
        if (f == null) {
            boolean watcher = !stand.level().getEntitiesOfClass(Zombie.class, stand.getBoundingBox().inflate(2.5),
                    z -> !z.isBaby() && z.hasItemInSlot(EquipmentSlot.HEAD)).isEmpty();
            if (watcher) falls.put(stand, new Fall(stand.position(), null));
        } else if (f.to == null && stand.position().distanceToSqr(f.from) > 1) {
            Vec3 way = stand.position().subtract(f.from).normalize();
            falls.put(stand, new Fall(f.from, f.from.add(way.scale(fallen++ < FIRST_WAVE ? FIRST_FALL : NEXT_FALL))));
        }
    }

    // ---- painel

    private static List<Row> rows() {
        if (!SkyBlock.inDungeon()) return List.of();
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        saved.values().removeIf(until -> now > until + SHOW_READY);
        saved.forEach((name, until) -> rows.add(now < until ? Row.of(name, SkyTime.clock(until - now))
                : Row.of(name, t("pronta", "ready"), Colors.READY)));
        if (freezeAt > 0) rows.add(Row.of("Fire Freeze", SkyTime.clock(freezeAt - now)));
        health.forEach((name, left) -> rows.add(Row.of(name, left)));
        return rows;
    }
}
