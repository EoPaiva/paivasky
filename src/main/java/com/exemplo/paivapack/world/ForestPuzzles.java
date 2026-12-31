package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SmallText;
import com.exemplo.paivapack.core.Tuner;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Os enigmas do Forest Temple e do Desert Temple. Posições e regra do Skyblocker (LGPL). */
final class ForestPuzzles {
    private static final int TOP_X = -633;
    private static final BlockPos FLOOR = new BlockPos(-612, 42, 227);
    private static final BlockPos DOOR = new BlockPos(-612, 47, 233);
    private static final Map<DyeColor, BlockPos> BUTTONS = Map.ofEntries(
            Map.entry(DyeColor.BROWN, new BlockPos(-611, 49, 232)), Map.entry(DyeColor.RED, new BlockPos(-612, 49, 232)),
            Map.entry(DyeColor.ORANGE, new BlockPos(-613, 49, 232)), Map.entry(DyeColor.YELLOW, new BlockPos(-614, 48, 232)),
            Map.entry(DyeColor.LIME, new BlockPos(-614, 47, 232)), Map.entry(DyeColor.GREEN, new BlockPos(-614, 46, 232)),
            Map.entry(DyeColor.CYAN, new BlockPos(-613, 45, 232)), Map.entry(DyeColor.LIGHT_BLUE, new BlockPos(-612, 45, 232)),
            Map.entry(DyeColor.BLUE, new BlockPos(-611, 45, 232)), Map.entry(DyeColor.PURPLE, new BlockPos(-610, 46, 232)),
            Map.entry(DyeColor.MAGENTA, new BlockPos(-610, 47, 232)), Map.entry(DyeColor.PINK, new BlockPos(-610, 48, 232)));
    /** De onde e para onde empurrar cada estátua: pássaro, cobra, sapo e mosca. */
    private static final BlockPos[][] STATUES = {
            {new BlockPos(-618, 46, 248), new BlockPos(-616, 46, 248)}, {new BlockPos(-607, 46, 249), new BlockPos(-607, 46, 247)},
            {new BlockPos(-606, 46, 240), new BlockPos(-608, 46, 240)}, {new BlockPos(-617, 46, 241), new BlockPos(-617, 46, 239)}};
    private static List<DyeColor> order = List.of();
    private static String place = "";
    private static long solvedAt;

    private ForestPuzzles() { }

    static void register(Config c) {
        SkyBlock.onLeave(() -> {
            place = "";
            order = List.of();
        });
        SkyBlock.onRead(() -> {
            if (!c.forestPuzzles || !Forest.galatea() && !Forest.torrhus()) return;
            place = SmallText.place(SkyBlock.board());
            long now = System.currentTimeMillis();
            if (desert() && now - solvedAt > 5_000) {
                solvedAt = now;
                order = order(Minecraft.getInstance().level);
            }
        });
        WorldDrawing.add(camera -> {
            if (!c.forestPuzzles || place.isEmpty()) return;
            Level level = Minecraft.getInstance().level;
            if (Forest.galatea() && place.equals("Forest Temple")) tiles(level);
            if (!desert()) return;
            if (!level.getBlockState(DOOR).isAir()) {
                for (int i = 0; i < order.size(); i++) {
                    BlockPos at = BUTTONS.get(order.get(i));
                    if (at != null) Labels.note(Vec3.atCenterOf(at), "" + (i + 1), Colors.WHITE);
                }
            }
            for (BlockPos[] s : STATUES) Draw.line(Kind.OTHER_LINE, Vec3.atCenterOf(s[0]), Vec3.atCenterOf(s[1]), Colors.READY, 3);
        });
    }

    private static boolean desert() { return Forest.torrhus() && (place.equals("Torrhus Springs") || place.equals("Desert Temple")); }

    /** As cores do chão, da que tem menos vidro para a que tem mais. */
    private static List<DyeColor> order(Level level) {
        Map<DyeColor, Integer> count = new EnumMap<>(DyeColor.class);
        Set<BlockPos> seen = new HashSet<>(List.of(FLOOR));
        Queue<BlockPos> next = new ArrayDeque<>(seen);
        while (!next.isEmpty() && seen.size() < 2000) {
            BlockPos at = next.poll();
            if (!(level.getBlockState(at).getBlock() instanceof StainedGlassBlock glass)) continue;
            count.merge(glass.getColor(), 1, Integer::sum);
            for (Direction d : Direction.Plane.HORIZONTAL) if (seen.add(at.relative(d))) next.add(at.relative(d));
        }
        return count.entrySet().stream().sorted(Comparator.comparingInt(Map.Entry::getValue)).map(Map.Entry::getKey).toList();
    }

    /** Cada peça do chão copia a da parede, virada um quarto de volta. */
    private static void tiles(Level level) {
        for (int i = 0; i < 16; i++) {
            Direction wall = facing(level.getBlockState(new BlockPos(TOP_X - i / 2, 66 - i % 2, 85)));
            BlockPos at = new BlockPos(TOP_X - i / 2, 59, 76 - i % 2);
            Direction floor = facing(level.getBlockState(at));
            if (wall == null || floor == null) continue;
            Direction want = switch (wall) {
                case NORTH -> Direction.WEST;
                case EAST -> Direction.SOUTH;
                case SOUTH -> Direction.EAST;
                default -> Direction.NORTH;
            };
            int turns = Tuner.clicks(floor.get2DDataValue(), want.get2DDataValue(), 4);
            if (turns != 0) Labels.note(Vec3.atCenterOf(at).add(0, 0.8, 0), "" + turns, Colors.WHITE);
        }
    }

    private static Direction facing(BlockState state) {
        return state.is(Blocks.GLAZED_TERRACOTTA.orange()) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : null;
    }
}
