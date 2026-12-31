package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.LapisSnake;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.RiftText;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** O que o Rift marca no mundo: mobs à vista, cogumelos, Timite, Living Metal, cobras, corações e Berberis. */
final class RiftMarks {
    private static final Set<String> PICKAXES = Set.of("SELF_RECURSIVE_PICKAXE", "ANTI_SENTIENT_PICKAXE", "EON_PICKAXE", "CHRONO_PICKAXE");
    private static final Set<String> GUARDS = Set.of("Autonull", "Autocap", "Autochest", "Autopants", "Autoboots");
    private static final String PUNGI = "FROZEN_WATER_PUNGI";
    private static final long TIMITE = 31_000;
    private static final long TIMITE_SOON = 6_000;
    private static final long METAL = 4_000;
    private static final long HEARTS = 300;
    private static final long SPOT = 500;
    private static final double NEAR = 20;

    /** Uma fonte de partículas parada ou andando. */
    private static final class Spot {
        Vec3 at;
        long since;
        long last;
        int seen;
        boolean still;
    }

    private static final List<Entity> mobs = new ArrayList<>();
    private static final Map<BlockPos, Long> timite = new HashMap<>();
    private static final LapisSnake snakes = new LapisSnake();
    private static final List<BlockPos> guards = new ArrayList<>();
    private static final List<Spot> berberis = new ArrayList<>();
    private static final List<Spot> orbs = new ArrayList<>();
    private static List<Vec3> hearts = List.of();
    private static List<Vec3> newHearts = new ArrayList<>();
    private static long heartAt;
    private static BlockPos metalFrom;
    private static BlockPos metal;
    private static long metalAt;
    private static BlockPos mushroom;
    private static long mushroomAt;

    private RiftMarks() { }

    static void register(Config c) {
        SkyBlock.onLeave(() -> {
            mobs.clear();
            timite.clear();
            snakes.clear();
            guards.clear();
            berberis.clear();
            orbs.clear();
            hearts = List.of();
            metalFrom = metal = mushroom = null;
        });
        Entities.watch(() -> Rift.here() && (c.riftMobs || c.riftWarnings || c.punchcard), mobs::clear, e -> look(c, e));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            if (c.livingCave && Rift.here() && level.getBlockState(pos).is(Blocks.LAPIS_ORE)) metalFrom = pos.immutable();
            return InteractionResult.PASS;
        });
        BlockChanges.listen(() -> c.livingCave && Rift.in("Living Cave", "Living Stillness"), RiftMarks::caveChanged);
        BlockChanges.listen(() -> c.timite && Rift.onMountain(), (pos, state) -> {
            if (state.is(Blocks.STAINED_GLASS_PANE.blue())) timite.put(pos, System.currentTimeMillis());
            else timite.remove(pos);
        });
        Particles.listen(p -> { if (Rift.here()) particle(c, p); });
        WorldDrawing.add(camera -> { if (Rift.here()) draw(c); });
    }

    private static void look(Config c, Entity e) {
        String name = Texts.plain(e.getName()).strip();
        if (c.riftWarnings && RiftText.shy(name) && e.distanceToSqr(Minecraft.getInstance().player) < 64) Rift.shy();
        if (!(e instanceof LivingEntity mob) || mob == Minecraft.getInstance().player || !mob.isAlive()) return;
        boolean wanted = c.riftMobs && (name.equals("Blobbercyst")
                || e instanceof Silverfish && mob.getMaxHealth() == 8 && Rift.in("West Village", "Infested House") && Rift.held().equals("TURBOMAX_VACUUM"));
        // Só com a cartela na mão, e só quem o jogador já vê
        wanted |= c.punchcard && e instanceof Player && Rift.held().equals("PUNCHCARD_ARTIFACT") && e.getUUID().version() == 4
                && Rift.punches() < RiftText.PUNCHES && !Rift.punched(name);
        if (wanted) mobs.add(e);
    }

    private static void caveChanged(BlockPos pos, BlockState state) {
        long now = System.currentTimeMillis();
        LapisSnake.Block at = new LapisSnake.Block(pos.getX(), pos.getY(), pos.getZ());
        if (state.is(Blocks.LAPIS_BLOCK)) snakes.appeared(at, now);
        else snakes.vanished(at);
        if (state.is(Blocks.LAPIS_ORE)) {
            if (metalFrom != null && metalFrom.distSqr(pos) <= 4 && !metalFrom.equals(pos)) {
                metal = pos;
                metalAt = now;
            }
        } else if (pos.equals(metal)) metal = null;
        if (state.isAir()) guards.remove(pos);
        else if (state.is(Blocks.DIAMOND_BLOCK) || state.getBlock().getDescriptionId().endsWith("_stained_glass")) {
            var level = Minecraft.getInstance().level;
            boolean near = !level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(15), p -> GUARDS.contains(Texts.plain(p.getName()).strip())).isEmpty();
            if (near && !guards.contains(pos)) guards.add(pos);
        }
    }

    private static void particle(Config c, ClientboundLevelParticlesPacket p) {
        long now = System.currentTimeMillis();
        var type = p.getParticle().getType();
        Vec3 at = new Vec3(p.getX(), p.getY(), p.getZ());
        if (type == ParticleTypes.HEART && c.splatterHearts && p.getCount() == 3 && p.getMaxSpeed() == 0 && Rift.in("Stillgore Château", "Oubliette")) {
            if (now - heartAt > 50) {
                hearts = newHearts;
                newHearts = new ArrayList<>();
            }
            heartAt = now;
            newHearts.add(at);
        } else if (type == ParticleTypes.FIREWORK && c.berberis && Rift.in("Dreadfarm") && Rift.held().equals("FARMING_WAND")) {
            spot(berberis, at, 2.8, now);
        } else if (type == ParticleTypes.ENTITY_EFFECT && c.motesOrbs) spot(orbs, at, 3, now);
    }

    private static void spot(List<Spot> all, Vec3 at, double near, long now) {
        Spot s = null;
        for (Spot k : all) if (k.at.distanceTo(at) < near && (s == null || k.at.distanceTo(at) < s.at.distanceTo(at))) s = k;
        if (s == null) {
            if (all.size() > 40) return;
            s = new Spot();
            s.since = now;
            all.add(s);
        } else s.still = s.at.equals(at);
        s.at = at;
        s.last = now;
        s.seen++;
    }

    private static void draw(Config c) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        for (Entity e : mobs) if (e.isAlive() && Entities.visible(e)) Draw.visible(Kind.RIFT, Entities.box(e), e instanceof Player && !Texts.plain(e.getName()).startsWith("Blobbercyst") ? Colors.READY : Colors.DANGER);
        if (c.livingCave && Rift.in("Living Cave", "Living Stillness")) cave(now);
        for (Map.Entry<BlockPos, Long> e : timite.entrySet()) {
            long left = e.getValue() + TIMITE - now;
            if (left > 0 && left < TIMITE_SOON) Labels.note(Vec3.atCenterOf(e.getKey()), SkyTime.clock(left), Colors.DANGER);
        }
        if (now - heartAt < HEARTS) for (Vec3 h : hearts) Draw.visible(Kind.RIFT, new AABB(h.x - 0.5, h.y + 0.3, h.z - 0.5, h.x + 0.5, h.y + 1.3, h.z + 0.5), Colors.DANGER);
        if (c.agaricus && Rift.in("Dreadfarm", "West Village")) mushroom(mc, now);
        for (Iterator<Spot> i = berberis.iterator(); i.hasNext();) {
            Spot s = i.next();
            if (now - s.last > SPOT) i.remove();
            else if (s.at.distanceTo(mc.player.position()) < NEAR) Draw.visible(Kind.RIFT, new AABB(s.at.x - 0.4, s.at.y - 1, s.at.z - 0.4, s.at.x + 0.4, s.at.y, s.at.z + 0.4), s.still ? Colors.READY : Colors.WHITE);
        }
        for (Iterator<Spot> i = orbs.iterator(); i.hasNext();) {
            Spot s = i.next();
            if (now - s.last > SPOT) {
                i.remove();
                continue;
            }
            // Um orbe solta de 60 a 90 partículas por segundo; os outros efeitos, bem menos
            double each = s.seen * 1000.0 / Math.max(1, now - s.since);
            if (now - s.since > SPOT && each > 55 && each < 95) {
                Draw.visible(Kind.RIFT, new AABB(s.at.x - 0.4, s.at.y - 0.4, s.at.z - 0.4, s.at.x + 0.4, s.at.y + 0.4, s.at.z + 0.4), Colors.MYTHIC);
            }
        }
    }

    private static void cave(long now) {
        if (metal != null && now - metalAt < METAL) Draw.place(Kind.RIFT, metal, Colors.READY, "Living Metal");
        for (BlockPos b : guards) {
            Draw.visible(Kind.RIFT, new AABB(b).inflate(0.01), Colors.DANGER);
            Labels.note(Vec3.atCenterOf(b).add(0, 0.9, 0), t("Quebre", "Break"), Colors.DANGER);
        }
        String held = Rift.held();
        boolean breaks = PICKAXES.contains(held);
        if (!breaks && !held.equals(PUNGI)) return;
        for (LapisSnake.Snake s : snakes.all()) {
            boolean calm = s.calm(now);
            LapisSnake.Block b = calm && breaks ? s.tail() : s.head();
            Vec3 at = new Vec3(b.x(), b.y(), b.z());
            Draw.visible(Kind.RIFT, new AABB(at, at.add(1, 1, 1)).inflate(0.01), calm ? Colors.READY : 0xFFD58A);
            Labels.note(at.add(0.5, 1.4, 0.5), calm && breaks ? t("Quebre o rabo  ", "Break the tail  ") + s.size() : "" + s.size(), calm ? Colors.READY : 0xFFD58A);
        }
    }

    /** O Agaricus só vale depois que fica vermelho. */
    private static void mushroom(Minecraft mc, long now) {
        BlockPos at = Rift.held().equals("FARMING_WAND") && mc.hitResult instanceof BlockHitResult hit ? hit.getBlockPos() : null;
        BlockState state = at == null ? null : mc.level.getBlockState(at);
        if (state != null && state.is(Blocks.BROWN_MUSHROOM)) {
            if (!at.equals(mushroom)) {
                mushroom = at.immutable();
                mushroomAt = now;
            }
            Labels.note(Vec3.atCenterOf(at).add(0, 0.6, 0), String.format(Locale.ROOT, "%.1fs", (now - mushroomAt) / 1000.0), Colors.WHITE);
        } else if (state != null && state.is(Blocks.RED_MUSHROOM) && at.equals(mushroom)) {
            Labels.note(Vec3.atCenterOf(at).add(0, 0.6, 0), t("Clique", "Click"), Colors.READY);
        } else mushroom = null;
    }
}
