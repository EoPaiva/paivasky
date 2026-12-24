package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.ForestText;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Caçar shards: o laço, as criaturas à vista, o que está no chão, a curva da cápsula e a sessão. */
final class Hunting {
    private static final long BUG = 500;
    private static final long DROP = 5_000;
    private static final int BAR = 20;
    private static final int MOB = 0xFFD58A;
    private static final Set<String> CAPSULES = Set.of("CRITTER_CAPSULE", "MASTERFUL_CRITTER_CAPSULE");

    private static final List<Entity> mobs = new ArrayList<>();
    private static final List<Entity> targets = new ArrayList<>();
    private static final Map<Vec3, Long> bugs = new HashMap<>();
    private static final Map<BlockPos, Long> drops = new HashMap<>();
    private static final List<ArmorStand> names = new ArrayList<>();
    private static Entity caught;
    private static double lasso = -1;
    private static boolean reel;
    private static final Rate shards = new Rate(180_000);
    private static final Rate coins = new Rate(180_000);
    private static int catches;
    private static ForestText.Shard fused;
    private static int fusedSum;
    private static int pure;
    private static long fusedAt;

    private Hunting() { }

    static void register(Config c) {
        Hud.add(new Panel("laco", "Laço", "Lasso", Stack.Side.TOP, () -> c.lasso, Hunting::lassoRows, () -> List.of(
                Row.big(t("agora", "now"), t("Puxe", "Reel"), Colors.READY))));
        Hud.add(new Panel("caca", "Caça", "Hunting", Stack.Side.RIGHT, () -> c.huntPanel, Hunting::rows, () -> List.of(
                Row.big(t("por hora", "per hour"), "+2.1M", Colors.READY), Row.of("Shards", "64"), Row.of(t("Shards por hora", "Shards per hour"), "118"))));
        SkyBlock.onLeave(() -> {
            mobs.clear();
            targets.clear();
            bugs.clear();
            drops.clear();
            names.clear();
            caught = null;
            lasso = -1;
            reel = false;
        });
        Entities.watch(() -> c.lasso && Rift.held().contains("LASSO"), () -> {
            names.clear();
            caught = null;
        }, e -> {
            if (e instanceof Leashable l && l.getLeashHolder() == Minecraft.getInstance().player) caught = e;
            if (e instanceof ArmorStand a && a.hasCustomName()) names.add(a);
        }, Hunting::readLasso);
        Entities.watch(() -> c.huntMobs && (Forest.galatea() || Forest.torrhus()), mobs::clear, e -> {
            if (e instanceof Shulker) mobs.add(e);
            else if (e instanceof LivingEntity && Texts.plain(e.getName()).contains("Birries")) mobs.add(e);
        });
        Entities.watch(() -> c.capsulePath && Forest.safari(), targets::clear, e -> {
            if (e instanceof LivingEntity && !(e instanceof Player) && !(e instanceof ArmorStand)) targets.add(e);
        });
        Particles.listen(p -> particle(c, p));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) heard(Texts.plain(message)); });
        WorldDrawing.add(camera -> draw(c));
    }

    // ---- o laço

    private static void readLasso() {
        lasso = -1;
        reel = false;
        if (caught == null) return;
        for (ArmorStand a : names) {
            if (a.distanceToSqr(caught) > 16) continue;
            String text = Texts.plain(a.getCustomName());
            if (text.strip().equals("REEL")) reel = true;
            else if (text.length() == BAR && text.isBlank()) lasso = first(a.getCustomName()) / (double) BAR;
        }
    }

    /** A barra é um texto riscado de duas cores: o tamanho da primeira é quanto falta. */
    private static int first(Component bar) {
        return bar.visit((style, text) -> text.isEmpty() ? Optional.empty() : Optional.of(text.length()), Style.EMPTY).orElse(0);
    }

    private static List<Row> lassoRows() {
        if (caught == null) return List.of();
        if (reel) return List.of(Row.big(t("agora", "now"), t("Puxe", "Reel"), Colors.READY));
        return lasso < 0 ? List.of() : List.of(Row.bar(t("Espere", "Wait"), Math.round((1 - lasso) * 100) + "%", Colors.WHITE, 1 - lasso));
    }

    // ---- no mundo

    private static void particle(Config c, ClientboundLevelParticlesPacket p) {
        var type = p.getParticle().getType();
        var level = Minecraft.getInstance().level;
        long now = System.currentTimeMillis();
        if (type == ParticleTypes.CRIT && c.huntMobs && Forest.galatea()) {
            Vec3 at = new Vec3(p.getX(), p.getY(), p.getZ());
            // Perto de um bicho ou de um pet, a faísca é de um golpe
            if (!level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 1, 1, 1)).isEmpty()) return;
            ArmorStand near = null;
            for (ArmorStand a : level.getEntitiesOfClass(ArmorStand.class, AABB.ofSize(at, 10, 10, 10))) if (near == null || a.distanceToSqr(at) < near.distanceToSqr(at)) near = a;
            if (near != null && (near.hasCustomName() || near.hasItemInSlot(EquipmentSlot.MAINHAND))) return;
            bugs.keySet().removeIf(b -> b.distanceToSqr(at) <= 1);
            bugs.put(at, now);
        } else if (type == ParticleTypes.HAPPY_VILLAGER && c.floorDrops && (Forest.galatea() || Forest.torrhus() || Forest.safari())) {
            BlockPos at = BlockPos.containing(p.getX(), p.getY() - 1, p.getZ());
            if (strings(at)) drops.put(at, now);
        }
    }

    /** O que está no chão são três fios desenhados no mesmo bloco. */
    private static boolean strings(BlockPos at) {
        return Minecraft.getInstance().level.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(at),
                d -> d.itemRenderState() != null && d.itemRenderState().itemStack().is(Items.STRING)).size() == 3;
    }

    private static void draw(Config c) {
        long now = System.currentTimeMillis();
        for (Entity e : mobs) if (e.isAlive() && Entities.visible(e)) Draw.visible(Entities.box(e), MOB);
        for (Iterator<Map.Entry<Vec3, Long>> i = bugs.entrySet().iterator(); i.hasNext();) {
            var e = i.next();
            if (now - e.getValue() > BUG) i.remove();
            else Draw.visible(AABB.ofSize(e.getKey(), 0.6, 0.6, 0.6), MOB);
        }
        for (Iterator<Map.Entry<BlockPos, Long>> i = drops.entrySet().iterator(); i.hasNext();) {
            var e = i.next();
            if (now - e.getValue() > DROP) i.remove();
            else Draw.visible(new AABB(e.getKey()).setMaxY(e.getKey().getY() + 0.3), Colors.READY);
        }
        if (c.capsulePath && Forest.safari() && CAPSULES.contains(Rift.held())) capsule();
    }

    /** O caminho da cápsula. Curva medida pelo Skyblocker (LGPL). */
    private static void capsule() {
        Minecraft mc = Minecraft.getInstance();
        float part = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 from = mc.player.getEyePosition(part);
        Vec3 look = mc.player.getViewVector(part);
        Vec3 last = from;
        for (int i = 0; i < 50; i++) {
            double fall = -0.85614 * Math.exp(-0.29696 * 0.093157 * i) * Math.sin(0.093157 * Math.sqrt(1 - 0.29696 * 0.29696) * i + 3.6507)
                    - 36.584 + 35.962 * Math.sin(-0.027059 * i + 14.087);
            Vec3 at = from.add(look.scale(i)).add(0, fall, 0);
            if (i > 1) Draw.line(last, at, Colors.WHITE, 2);
            for (Entity e : targets) {
                if (e.isAlive() && e.getBoundingBox().inflate(0.05).clip(last, at).isPresent()) {
                    Draw.visible(Entities.box(e), Colors.READY);
                    return;
                }
            }
            BlockPos block = BlockPos.containing(at);
            var state = mc.level.getBlockState(block);
            if (i > 1 && !state.isAir() && state.getFluidState().isEmpty()) {
                Draw.visible(new AABB(block).inflate(0.005), Colors.WHITE);
                return;
            }
            last = at;
        }
    }

    // ---- a sessão

    private static void heard(String text) {
        long now = System.currentTimeMillis();
        if (text.startsWith("PURE REPTILE")) pure++;
        ForestText.Shard made = ForestText.fused(text);
        if (made != null) {
            if (fused == null || !fused.name().equals(made.name())) {
                fusedSum = 0;
                pure = 0;
            }
            fused = made;
            fusedSum += made.count();
            fusedAt = now;
            return;
        }
        ForestText.Shard got = ForestText.shard(text);
        if (got == null) return;
        catches++;
        shards.add(got.count(), now);
        Attributes.Shard known = Attributes.named(got.name());
        if (known != null) coins.add(MenuNotes.worth(known.id()) * got.count(), now);
    }

    private static List<Row> rows() {
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        if (catches > 0 && !shards.idle(now)) {
            if (coins.steady(now) > 0) rows.add(Row.big(t("por hora", "per hour"), "+" + SkyTime.number(coins.steady(now)), Colors.READY));
            rows.add(Row.of("Shards", SkyTime.number(shards.total())));
            if (shards.steady(now) > 0) rows.add(Row.of(t("Shards por hora", "Shards per hour"), SkyTime.number(shards.steady(now))));
            if (coins.total() > 0) rows.add(Row.of(t("Valem", "Worth"), SkyTime.number(coins.total())));
        }
        if (fused != null && now - fusedAt < 120_000) {
            rows.add(Row.of(t("Fusão  ", "Fused  ") + fused.name(), "" + fusedSum));
            if (pure > 0) rows.add(Row.of("Pure Reptile", "" + pure));
        }
        return rows;
    }
}
