package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Tempos e alvos dos testes do dojo. A mira e o golpe são do jogador. */
final class Dojo {
    private static final long ZOMBIE = 10_100;
    private static final long WOOL = 6_550;
    private static final double ARROW = 60;
    private static final Map<String, String> SWORDS = Map.of("WOOD_SWORD", "Wood", "IRON_SWORD", "Iron", "GOLD_SWORD", "Gold", "DIAMOND_SWORD", "Diamond");

    private static final Map<Entity, Long> zombies = new HashMap<>();
    private static final Map<Entity, Integer> targets = new HashMap<>();
    private static final Map<BlockPos, Long> wool = new LinkedHashMap<>();
    private static BlockPos step;
    private static String test = "";

    private Dojo() { }

    static boolean running() { return !test.isEmpty(); }

    static void register() {
        SkyBlock.onLeave(Dojo::stop);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !PaivaPack.config().dojo || !Crimson.here()) return;
            String text = Texts.plain(message).replaceAll("§.", "");
            if (CombatText.dojoOver(text)) stop();
            String next = CombatText.dojo(text);
            if (next == null) return;
            stop();
            test = next;
            BlockChanges.check();
        });
        BlockChanges.listen(Dojo::running, (pos, state) -> {
            if (state.is(Blocks.WOOL.lime())) {
                if (test.equals("Swiftness")) step = pos;
                if (test.equals("Mastery")) wool.put(pos, System.currentTimeMillis() + WOOL);
            } else if (state.isAir()) {
                wool.remove(pos);
            }
        });
        AttackEntityCallback.EVENT.register((player, level, hand, target, at) -> {
            zombies.computeIfPresent(target, (e, end) -> System.currentTimeMillis() + ZOMBIE); // o golpe recomeça o tempo
            return InteractionResult.PASS;
        });
        Entities.watch(Dojo::running, () -> {
            targets.clear();
            zombies.keySet().removeIf(e -> !e.isAlive());
        }, Dojo::look);
        WorldDrawing.add(camera -> { if (running()) draw(); });
    }

    private static void stop() {
        test = "";
        zombies.clear();
        targets.clear();
        wool.clear();
        step = null;
    }

    private static void look(Entity e) {
        if (test.equals("Force") && e instanceof Zombie) zombies.putIfAbsent(e, System.currentTimeMillis() + ZOMBIE);
        if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
        String name = Texts.plain(e.getCustomName()).strip();
        boolean wanted = false;
        int color = Colors.READY;
        if (test.equals("Force")) {
            wanted = name.contains("-"); // tira pontos
            color = Colors.DANGER;
        } else if (test.equals("Discipline")) {
            String held = SWORDS.get(SkyBlockItem.id(Minecraft.getInstance().player.getMainHandItem()));
            wanted = held != null && name.endsWith(held);
        }
        Entity mob = wanted ? StarredMobs.under(e) : null;
        if (mob != null && Entities.visible(mob)) targets.put(mob, color);
    }

    private static void draw() {
        long now = System.currentTimeMillis();
        targets.forEach((e, color) -> { if (e.isAlive()) Draw.visible(Kind.GAMES, Entities.box(e).inflate(0.05), color); });
        zombies.forEach((e, end) -> {
            if (e.isAlive() && Entities.visible(e)) label(Entities.box(e).getCenter().add(0, 1.4, 0), end - now);
        });
        if (step != null) Draw.visible(Kind.GAMES, new AABB(step).inflate(0.01), Colors.READY);
        BlockPos before = null;
        for (var w : wool.entrySet()) {
            Vec3 at = Vec3.atCenterOf(w.getKey());
            long flight = Math.round(Minecraft.getInstance().player.position().distanceTo(at) / ARROW * 1000);
            label(at.add(0, 1, 0), w.getValue() - flight - now);
            if (before == null) Draw.visible(Kind.GAMES, new AABB(w.getKey()).inflate(0.01), Colors.READY);
            before = w.getKey();
        }
    }

    private static void label(Vec3 at, long left) {
        Labels.add(at, SlayerHelp.seconds(left), left > 1000 ? Colors.READY : Colors.DANGER, false);
    }
}
