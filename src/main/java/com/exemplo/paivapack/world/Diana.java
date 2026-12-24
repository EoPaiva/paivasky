package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Burrows;
import com.exemplo.paivapack.core.Burrows.Kind;
import com.exemplo.paivapack.core.Burrows.Point;
import com.exemplo.paivapack.core.Burrows.Spot;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.Coords;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Evento da Diana: marca os buracos e calcula o próximo pelas partículas que o servidor já manda. O jogador vai e cava. */
public final class Diana {
    private static final Set<String> SPADES = Set.of("ANCESTRAL_SPADE", "ARCHAIC_SPADE", "DEIFIC_SPADE");
    private static final long CURVE = 3000;
    private static final double NEAR = 16;
    private static final int GUESS = 0xFFD58A;

    private static final Burrows burrows = new Burrows();
    /** O que saiu dos buracos nesta sessão. */
    private static final Map<String, Integer> creatures = new LinkedHashMap<>();
    private static int dug;
    /** Em que buraco da corrente se está, como "2/4". */
    private static String chain = "";
    private static long spadeAt;
    private static BlockPos touched;
    private static boolean holding;

    private Diana() { }

    static Burrows burrows() { return burrows; }

    public static void register() {
        Hud.add(new Panel("diana", "Diana", "Diana", Stack.Side.LEFT, () -> PaivaPack.config().diana, Diana::rows, () -> List.of(
                Row.of(t("Buracos", "Burrows"), "24"), Row.of("Minos Hunter", "9"), Row.of("Gaia Construct", "4"))));
        SkyBlock.onLeave(() -> {
            burrows.reset();
            touched = null;
            holding = false;
        });
        SkyBlock.onRead(() -> {
            holding = PaivaPack.config().diana && SkyBlock.area().equals("Hub") && spade();
            if (!holding) return;
            Vec3 me = Minecraft.getInstance().player.position();
            burrows.forget(System.currentTimeMillis(), s -> me.distanceToSqr(s.x(), s.y(), s.z()) < NEAR * NEAR);
        });
        Particles.listen(Diana::particle);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> touch(pos));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> touch(hit.getBlockPos()));
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (holding && SPADES.contains(SkyBlockItem.id(player.getItemInHand(hand)))) {
                spadeAt = System.currentTimeMillis();
                burrows.spade();
            }
            return InteractionResult.PASS;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && holding) chat(Texts.plain(message)); });
        WorldDrawing.add(camera -> {
            if (!holding) return;
            burrows.seen().forEach((spot, kind) -> Draw.place(pos(spot), color(kind), name(kind)));
            Spot guess = burrows.guess();
            if (guess == null || burrows.seen().containsKey(guess)) return;
            Draw.place(pos(guess), GUESS, null);
            Labels.add(Vec3.atCenterOf(pos(guess)).add(0, 1.2, 0), t("Próximo buraco", "Next burrow"), GUESS, true);
        });
    }

    private static boolean spade() {
        var inventory = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < 9; i++) if (SPADES.contains(SkyBlockItem.id(inventory.getItem(i)))) return true;
        return false;
    }

    private static InteractionResult touch(BlockPos pos) {
        if (holding) touched = pos.immutable();
        return InteractionResult.PASS;
    }

    private static void particle(ClientboundLevelParticlesPacket p) {
        if (!holding) return;
        ParticleType<?> type = p.getParticle().getType();
        long now = System.currentTimeMillis();
        if (type == ParticleTypes.DUST) {
            if (p.getCount() == 0 && Minecraft.getInstance().player.distanceToSqr(p.getX(), p.getY(), p.getZ()) < 36) arrow(p);
            return;
        }
        if (type == ParticleTypes.DRIPPING_LAVA && p.getCount() == 2 && p.getMaxSpeed() < 0) {
            if (now - spadeAt < CURVE) burrows.spark(new Point(p.getX(), p.getY(), p.getZ()));
            return;
        }
        Kind kind = null;
        if (type == ParticleTypes.ENCHANTED_HIT && p.getCount() == 4) kind = Kind.START;
        else if (type == ParticleTypes.CRIT && p.getCount() == 3) kind = Kind.MOB;
        else if (type == ParticleTypes.DRIPPING_LAVA && p.getCount() == 2) kind = Kind.TREASURE;
        else if (type != ParticleTypes.ENCHANT || p.getCount() != 5) return;
        BlockPos at = BlockPos.containing(p.getX(), p.getY(), p.getZ()).below();
        if (Minecraft.getInstance().level.getBlockState(at).is(Blocks.GRASS_BLOCK)) burrows.trace(spot(at), kind, now);
    }

    /** A cor da flecha, que vem no lugar do deslocamento, diz a distância. */
    private static void arrow(ClientboundLevelParticlesPacket p) {
        int near;
        int far;
        if (p.getXDist() < 1 && p.getYDist() > 100) {
            near = 0;
            far = 117;
        } else if (p.getXDist() > 200 && p.getYDist() > 200) {
            near = 112;
            far = 282;
        } else if (p.getXDist() > 200) {
            near = 281;
            far = 600;
        } else {
            return;
        }
        burrows.arrow(new Point(p.getX(), p.getY(), p.getZ()), near, far, Diana::ground);
    }

    /** Um lugar que ainda não carregou pode ser o certo. */
    private static boolean ground(Spot s) {
        var level = Minecraft.getInstance().level;
        BlockPos pos = pos(s);
        if (!level.hasChunkAt(pos)) return true;
        return level.getBlockState(pos).is(Blocks.GRASS_BLOCK) && !level.getBlockState(pos.above()).isCollisionShapeFullBlock(level, pos.above());
    }

    private static void chat(String text) {
        int[] step = CombatText.burrow(text);
        if (step != null) {
            chain = step[0] + "/" + step[1];
            dug++;
            if (touched != null) burrows.dug(spot(touched));
            return;
        }
        String creature = CombatText.creature(text);
        if (creature == null) return;
        creatures.merge(creature, 1, Integer::sum);
        if (CombatText.rareCreature(creature) == null) return;
        Alerts.show(creature + "!", Colors.MYTHIC);
        BlockPos me = Minecraft.getInstance().player.blockPosition();
        Offer.line(creature + " ", t("[Chamar o grupo]", "[Call the party]"), "pc " + Coords.format(me.getX(), me.getY(), me.getZ()) + " | " + creature);
    }

    private static List<Row> rows() {
        if (!holding || dug == 0) return List.of();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.of(t("Buracos", "Burrows"), "" + dug));
        if (!chain.isEmpty()) rows.add(Row.of(t("Corrente", "Chain"), chain));
        creatures.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(5)
                .forEach(e -> rows.add(Row.of(e.getKey(), "" + e.getValue())));
        return rows;
    }

    private static int color(Kind kind) { return kind == Kind.TREASURE ? GUESS : kind == Kind.MOB ? Colors.DANGER : Colors.READY; }

    private static String name(Kind kind) {
        return kind == Kind.TREASURE ? t("Tesouro", "Treasure") : kind == Kind.MOB ? "Mob" : t("Começo", "Start");
    }

    private static Spot spot(BlockPos p) { return new Spot(p.getX(), p.getY(), p.getZ()); }

    private static BlockPos pos(Spot s) { return new BlockPos(s.x(), s.y(), s.z()); }
}
