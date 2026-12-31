package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Compass;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.HollowsPlace;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MiningText;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ferramenta, baús de tesouro, Wishing Compass, titânio e o caminho feito nas Crystal Hollows. */
final class MiningTools {
    private static final int PICKONIMBUS = 2000;
    private static final double LOW = 0.1;
    private static final long LOCK_LIFE = 250;
    private static final int TRAIL = 150;
    private static final Map<String, String> PARTS = new java.util.TreeMap<>(Map.of("ELECTRON_TRANSMITTER", "Electron Transmitter", "FTX_3070", "FTX 3070",
            "ROBOTRON_REFLECTOR", "Robotron Reflector", "SUPERLITE_MOTOR", "Superlite Motor", "CONTROL_SWITCH", "Control Switch", "SYNTHETIC_HEART", "Synthetic Heart"));
    private static final int TITANIUM = 0xDDE6F0;

    private static final Map<Vec3, Long> locks = new HashMap<>();
    private static final Set<BlockPos> chests = new HashSet<>();
    private static final Set<BlockPos> titanium = new HashSet<>();
    private static final List<Vec3> trail = new ArrayList<>();
    private static final Map<String, Long> loot = new LinkedHashMap<>();
    private static final Rate opened = new Rate(180_000);
    private static final Compass compass = new Compass();
    private static BlockPos target;
    private static int uncovered;
    private static boolean looting;
    private static long titaniumTold;

    private static ItemStack held = ItemStack.EMPTY;
    private static Row tool;
    private static boolean low;

    private MiningTools() { }

    static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("ferramenta", "Ferramenta", "Tool", Stack.Side.LEFT, () -> c.toolPanel, () -> tool == null ? List.of() : List.of(tool),
                () -> List.of(Row.bar(t("Combustível", "Fuel"), "12.4k", Colors.WHITE, 0.6))));
        Hud.add(new Panel("tesouros", "Baús de tesouro", "Treasure chests", Stack.Side.LEFT, () -> c.chestLoot, MiningTools::lootRows, () -> List.of(
                Row.of(t("Abertos", "Opened"), "34"), Row.of("Flawed Ruby Gemstone", "12"), Row.of("Oil Barrel", "3"))));
        Hud.add(new Panel("pecas", "Peças que faltam", "Missing parts", Stack.Side.LEFT, () -> c.robotParts, MiningTools::partRows, () -> List.of(
                Row.text("FTX 3070"), Row.text("Synthetic Heart"))));
        SkyBlock.onLeave(() -> {
            locks.clear();
            chests.clear();
            titanium.clear();
            trail.clear();
            compass.reset();
            target = null;
            uncovered = 0;
        });
        SkyBlock.onRead(() -> {
            if (c.toolPanel) tool();
            if (c.breadcrumbs && Mining.inHollows()) step();
            if (!titanium.isEmpty()) {
                Vec3 me = Minecraft.getInstance().player.position();
                titanium.removeIf(p -> p.distToCenterSqr(me) > 900);
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) chat(c, Texts.plain(message)); });
        BlockChanges.listen(() -> c.chestLock && (uncovered > 0 || !chests.isEmpty()), MiningTools::chest);
        BlockChanges.listen(() -> c.titanium && SkyBlock.area().equals("Dwarven Mines"), MiningTools::shiny);
        Particles.listen(p -> { if (Mining.inHollows()) particle(c, p); });
        UseItemCallback.EVENT.register((player, level, hand) -> used(c, player.getItemInHand(hand), player));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> used(c, player.getItemInHand(hand), player));
        WorldDrawing.add(camera -> draw(c));
    }

    // ---- ferramenta na mão

    private static void tool() {
        ItemStack now = Minecraft.getInstance().player.getMainHandItem();
        if (now == held) return;
        held = now;
        tool = null;
        var tag = SkyBlockItem.tag(now);
        double part = 1;
        if (tag.contains("drill_fuel")) {
            double fuel = tag.getIntOr("drill_fuel", 0);
            double max = Math.max(fuel, MiningText.tank(SkyBlockItem.lore(now)));
            part = max <= 0 ? 0 : fuel / max;
            tool = Row.bar(t("Combustível", "Fuel"), SkyTime.number(fuel), part < LOW ? Colors.DANGER : Colors.WHITE, part);
        } else if (tag.contains("pickonimbus_durability")) {
            int left = tag.getIntOr("pickonimbus_durability", 0);
            part = left / (double) PICKONIMBUS;
            tool = Row.bar("Pickonimbus", "" + left, part < LOW ? Colors.DANGER : Colors.WHITE, part);
        }
        if (tool == null) return;
        if (part < LOW && !low) Alerts.show(t("Ferramenta quase no fim", "Tool almost empty"), Colors.DANGER);
        low = part < LOW;
    }

    // ---- baús de tesouro

    private static void chat(Config c, String text) {
        switch (text.strip()) {
            case "You uncovered a treasure chest!" -> {
                uncovered++;
                BlockChanges.check();
            }
            case "CHEST LOCKPICKED" -> {
                opened.add(1, System.currentTimeMillis());
                looting = true;
            }
            case "The Wishing Compass can't seem to locate anything!" -> compass.reset();
            default -> {
                if (!looting) return;
                Map.Entry<String, Integer> item = MiningText.loot(text);
                if (item != null) loot.merge(item.getKey(), (long) item.getValue(), Long::sum);
                else if (!text.isBlank()) looting = false;
            }
        }
    }

    private static void chest(BlockPos pos, BlockState state) {
        if (state.is(Blocks.CHEST) && uncovered > 0 && pos.distToCenterSqr(Minecraft.getInstance().player.position()) < 100) {
            uncovered--;
            chests.add(pos);
        } else if (state.isAir()) {
            chests.remove(pos);
        }
    }

    private static List<Row> lootRows() {
        long now = System.currentTimeMillis();
        if (opened.idle(now)) return List.of();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.of(t("Abertos", "Opened"), "" + (int) opened.total()));
        if (opened.time(now) > 60_000) rows.add(Row.of(t("Por hora", "Per hour"), SkyTime.number(opened.perHour(now))));
        loot.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(6)
                .forEach(e -> rows.add(Row.of(e.getKey(), SkyTime.number(e.getValue()))));
        return rows;
    }

    /** Só na cidade dos robôs: o que ainda não está no inventário. */
    private static List<Row> partRows() {
        if (!Mining.inHollows() || HollowsPlace.here(SkyBlock.board()) != HollowsPlace.CITY) return List.of();
        Set<String> have = new HashSet<>();
        for (ItemStack item : Minecraft.getInstance().player.getInventory().getNonEquipmentItems()) have.add(SkyBlockItem.id(item));
        List<Row> rows = new ArrayList<>();
        PARTS.forEach((id, name) -> { if (!have.contains(id)) rows.add(Row.text(name)); });
        return rows;
    }

    // ---- partículas

    private static void particle(Config c, ClientboundLevelParticlesPacket p) {
        var type = p.getParticle().getType();
        if (type == ParticleTypes.CRIT && c.chestLock && !chests.isEmpty()) {
            locks.put(new Vec3(p.getX(), p.getY(), p.getZ()), System.currentTimeMillis());
        } else if (type == ParticleTypes.HAPPY_VILLAGER && c.compass) {
            boolean before = compass.waiting();
            double[] found = compass.particle(p.getX(), p.getY(), p.getZ());
            if (found != null) {
                target = BlockPos.containing(found[0], found[1], found[2]);
                HollowsMap.compass(found[0], found[1], found[2]);
                Alerts.show(t("Lugar achado", "Place found"), Colors.READY);
            } else if (!before && compass.waiting()) {
                Alerts.quiet(t("Ande um pouco e use a bússola de novo", "Walk a bit and use the compass again"));
            }
        }
    }

    /** Só anota de onde a bússola foi usada; o uso segue normal. */
    private static InteractionResult used(Config c, ItemStack item, Player player) {
        if (c.compass && player == Minecraft.getInstance().player && Mining.inHollows() && SkyBlockItem.id(item).equals("WISHING_COMPASS")) {
            Vec3 eye = player.position().add(0, 1.62, 0);
            if (!compass.use(eye.x, eye.y, eye.z)) Alerts.quiet(t("Ande um pouco mais antes de usar", "Walk a bit more before using it"));
        }
        return InteractionResult.PASS;
    }

    // ---- titânio e caminho

    private static void shiny(BlockPos pos, BlockState state) {
        if (!state.is(Blocks.POLISHED_DIORITE)) {
            titanium.remove(pos);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (pos.distToCenterSqr(mc.player.position()) > 144) return;
        var hit = mc.level.clip(new ClipContext(mc.player.getEyePosition(), Vec3.atCenterOf(pos), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        if (!hit.getBlockPos().equals(pos)) return;
        titanium.add(pos);
        long now = System.currentTimeMillis();
        if (now - titaniumTold > 5000) Alerts.show(t("Titânio", "Titanium"), TITANIUM);
        titaniumTold = now;
    }

    private static void step() {
        Vec3 now = Minecraft.getInstance().player.position().add(0, 0.2, 0);
        if (!trail.isEmpty() && trail.getLast().distanceToSqr(now) < 9) return;
        trail.add(now);
        if (trail.size() > TRAIL) trail.removeFirst();
    }

    private static void draw(Config c) {
        if (c.titanium) for (BlockPos p : titanium) Draw.visible(Kind.MINE_PLACE, new AABB(p).inflate(0.005), TITANIUM);
        if (!Mining.inHollows()) return;
        if (c.compass && target != null) Draw.place(Kind.MINE_PLACE, target, Colors.READY, "Wishing Compass");
        if (c.breadcrumbs) for (int i = 1; i < trail.size(); i++) Draw.line(Kind.WAY, trail.get(i - 1), trail.get(i), Colors.MOON, 1.5F);
        if (!c.chestLock || chests.isEmpty()) return;
        long now = System.currentTimeMillis();
        locks.values().removeIf(at -> now - at > LOCK_LIFE);
        for (BlockPos chest : chests) {
            Vec3 middle = Vec3.atCenterOf(chest);
            Vec3 sum = Vec3.ZERO;
            int count = 0;
            for (Vec3 p : locks.keySet()) {
                if (!p.closerThan(middle, 0.8)) continue;
                sum = sum.add(p);
                count++;
            }
            Draw.visible(Kind.MINE_PLACE, new AABB(chest).deflate(0.05), 0xFFD58A);
            if (count > 0) Draw.visible(Kind.MINE_PLACE, AABB.ofSize(sum.scale(1.0 / count), 0.12, 0.12, 0.12), Colors.READY);
        }
    }
}
