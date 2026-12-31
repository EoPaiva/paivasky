package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.DungeonData;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * O baú em que o Mimic se esconde nos andares 6 e 7: é o único secret que é um baú com armadilha.
 * Só aparece depois que o jogador o vê, a não ser que ele tenha ligado os mobs através da parede.
 */
final class MimicChest {
    private static final int EVERY = 20;
    /** Quantos chunks para cada lado do jogador. */
    private static final int AROUND = 4;
    private static final double REACH = 60;
    private static final Set<BlockPos> found = new HashSet<>();

    private MimicChest() { }

    static boolean on() { return PaivaPack.config().mimicChest && SkyBlock.inDungeon() && Dungeon.run.mimicFloor() && !Dungeon.run.mimic() && !Dungeon.run.inBoss(); }

    static void register() {
        SkyBlock.onLeave(found::clear);
        DungeonRooms.need(MimicChest::on);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null || mc.player == null || !on()) {
                found.clear();
                return;
            }
            if (mc.player.tickCount % EVERY == 0) look(mc);
        });
        WorldDrawing.add(camera -> { 
            for (BlockPos pos : found) { // por fora da marca de secret, que fica no mesmo baú
                Draw.wall(Kind.MIMIC, new AABB(pos).inflate(0.16), Colors.DANGER);
                Draw.name(Kind.MIMIC, Vec3.atCenterOf(pos).add(0, 1.5, 0), "Mimic", Colors.DANGER, false);
            }
        });
    }

    private static void look(Minecraft mc) {
        found.removeIf(pos -> mc.level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4) && !(mc.level.getBlockEntity(pos) instanceof TrappedChestBlockEntity));
        int cx = mc.player.blockPosition().getX() >> 4;
        int cz = mc.player.blockPosition().getZ() >> 4;
        for (int x = cx - AROUND; x <= cx + AROUND; x++) {
            for (int z = cz - AROUND; z <= cz + AROUND; z++) {
                if (!mc.level.getChunkSource().hasChunk(x, z)) continue;
                for (var e : mc.level.getChunk(x, z).getBlockEntities().entrySet()) {
                    BlockPos pos = e.getKey();
                    if (!(e.getValue() instanceof TrappedChestBlockEntity) || found.contains(pos) || !secret(pos) || !StarredMobs.through() && !sees(mc, pos)) continue;
                    if (found.isEmpty()) Alerts.quiet(t("Baú do Mimic encontrado", "Mimic chest found"));
                    found.add(pos.immutable());
                }
            }
        }
    }

    /** Algumas salas têm baú com armadilha de enfeite. Em sala conhecida, só vale o que está no lugar de um secret. */
    private static boolean secret(BlockPos pos) {
        DungeonGrid.Cell cell = DungeonGrid.cell(pos.getX(), pos.getZ());
        DungeonRooms.Room room = DungeonRooms.at(cell.col(), cell.row());
        DungeonData data = DungeonRooms.data();
        if (room == null || data == null) return StarredMobs.through();
        for (DungeonData.Secret s : data.secrets(room.name())) if (room.world(s.x(), s.y(), s.z()).equals(pos)) return true;
        return false;
    }

    private static boolean sees(Minecraft mc, BlockPos pos) {
        Vec3 eye = mc.player.getEyePosition();
        Vec3 to = Vec3.atCenterOf(pos);
        return eye.distanceToSqr(to) < REACH * REACH && mc.level.clip(new ClipContext(eye, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player)).getBlockPos().equals(pos);
    }
}
