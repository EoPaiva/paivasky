package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Boards;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.Quiz;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Water;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.DungeonRooms.Room;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Um enigma da dungeon. Calcula e mostra a resposta; quem anda e clica é o jogador. As posições das salas vêm do Skyblocker (LGPL-3.0). */
abstract class Puzzle {
    static final int NEXT = Colors.READY;
    static final int LATER = Colors.WHITE;

    final Room room;
    private boolean whole;

    Puzzle(Room room) { this.room = room; }

    /** O enigma desta sala, ou nulo. */
    static Puzzle of(Room room) {
        String name = room.name();
        if (name.startsWith("Boxes-Room")) return new Boulder(room);
        if (name.startsWith("Creeper-Room")) return new Beams(room);
        if (name.startsWith("Blaze-Room")) return new Blazes(room);
        if (name.startsWith("Ice-Silverfish")) return new Slide(room);
        if (name.startsWith("Ice-Path")) return new Ice(room);
        if (name.startsWith("Trivia")) return new Trivia(room);
        if (name.startsWith("Teleport-Pad")) return new Pads(room);
        if (name.startsWith("Three-Chests")) return new Chests(room);
        if (name.startsWith("Tic-Tac-Toe")) return new TicTacToe(room);
        return name.startsWith("Water") ? new Board(room) : null;
    }

    /** Cinco vezes por segundo, só com o jogador na sala. */
    void look(Minecraft mc) { }

    abstract void draw();

    void message(String line) { }

    /** O jogador clicou em um bloco. */
    void clicked(int[] at) { }

    /** Verdadeiro quando todos os blocos da sala já chegaram do servidor. */
    final boolean whole(ClientLevel level) {
        if (whole) return true;
        for (int x = 0; x <= 30; x += 15) {
            for (int z = 0; z <= 30; z += 15) {
                BlockPos p = room.world(x, 0, z);
                if (!level.hasChunk(p.getX() >> 4, p.getZ() >> 4)) return false;
            }
        }
        return whole = true;
    }

    final BlockState block(int x, int y, int z) { return Minecraft.getInstance().level.getBlockState(room.world(x, y, z)); }

    final Vec3 middle(int x, int y, int z) { return Vec3.atCenterOf(room.world(x, y, z)); }

    /** Onde o jogador está, dentro da sala. */
    final int[] player() { return room.inside(Minecraft.getInstance().player.blockPosition()); }

    final <T extends Entity> List<T> all(Class<T> type) {
        return Minecraft.getInstance().level.getEntitiesOfClass(type,
                new AABB(room.world(0, 60, 0)).minmax(new AABB(room.world(30, 130, 30))));
    }

    /** Um caminho no chão, a partir do ponto em que o jogador está nele. */
    final void path(List<Vec3> points) {
        if (points.isEmpty()) return;
        Vec3 player = Minecraft.getInstance().player.position();
        int from = 0;
        for (int i = 1; i < points.size(); i++) {
            if (points.get(i).distanceToSqr(player) < points.get(from).distanceToSqr(player)) from = i;
        }
        if (points.get(from).distanceToSqr(player) > 2) from = 0;
        for (int i = from + 1; i < points.size(); i++) Draw.line(points.get(i - 1), points.get(i), i == from + 1 ? NEXT : LATER, i == from + 1 ? 7 : 4);
    }

    // ---- caixas

    private static final class Boulder extends Puzzle {
        private static final int SIZE = 7;
        private boolean[][] seen;
        private int[] from = {-1, -1};
        private List<int[]> way = List.of();
        private BlockPos button;

        Boulder(Room room) { super(room); }

        private BlockPos at(int row, int column) { return room.world(24 - 3 * column, 65, 24 - 3 * row); }

        @Override
        void look(Minecraft mc) {
            if (!whole(mc.level)) return;
            boolean[][] box = new boolean[SIZE][SIZE];
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    BlockState state = mc.level.getBlockState(at(r, c));
                    box[r][c] = state.is(Blocks.BIRCH_PLANKS) || state.is(Blocks.JUNGLE_PLANKS);
                }
            }
            int[] p = player();
            int[] cell = {Math.round((24 - p[2]) / 3F), Math.round((24 - p[0]) / 3F)};
            if (cell[0] < 0 || cell[0] >= SIZE || cell[1] < 0 || cell[1] >= SIZE || p[1] > 68) cell = new int[] {-1, -1};
            if (Arrays.deepEquals(box, seen) && Arrays.equals(cell, from)) return;
            seen = box;
            from = cell;
            way = Boards.boxes(box, cell[0], cell[1]);
            button = null;
            for (int i = 1; i < way.size() && button == null; i++) {
                int[] a = way.get(i - 1);
                int[] b = way.get(i);
                if (!box[b[0]][b[1]]) continue;
                // O botão fica na face da caixa, do lado de quem empurra
                BlockPos start = at(a[0], a[1]);
                BlockPos step = at(b[0], b[1]).subtract(start);
                BlockPos face = start.offset(step.getX() / 3, 0, step.getZ() / 3);
                for (int y = -1; y <= 1 && button == null; y++) {
                    if (mc.level.getBlockState(face.above(y)).is(Blocks.STONE_BUTTON)) button = face.above(y);
                }
                if (button == null) button = at(b[0], b[1]);
            }
        }

        @Override
        void draw() {
            path(way.stream().map(p -> Vec3.atCenterOf(at(p[0], p[1])).add(0, -0.4, 0)).toList());
            if (button != null) Draw.place(button, NEXT, t("clicar", "click"));
        }
    }

    // ---- creeper

    private static final class Beams extends Puzzle {
        private static final int[] COLORS = {0x5FD0E6, 0xFFC08A, 0xF5B3EC, 0xC9B8FF, 0x9BE8BF};
        private List<BlockPos[]> pairs;

        Beams(Room room) { super(room); }

        private static boolean lamp(ClientLevel level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            return state.is(Blocks.SEA_LANTERN) || state.is(Blocks.PRISMARINE);
        }

        @Override
        void look(Minecraft mc) {
            if (pairs != null || !whole(mc.level)) return;
            for (Creeper c : all(Creeper.class)) {
                BlockPos base = new BlockPos(c.getBlockX(), 74, c.getBlockZ());
                if (!lamp(mc.level, base)) continue;
                List<int[]> lamps = new ArrayList<>();
                for (BlockPos p : BlockPos.betweenClosed(base.offset(-15, -6, -15), base.offset(15, 12, 15))) {
                    if (!p.equals(base) && lamp(mc.level, p)) lamps.add(new int[] {p.getX(), p.getY(), p.getZ()});
                }
                pairs = new ArrayList<>();
                for (int[] pair : Boards.beams(new double[] {base.getX() + 0.5, 75.75, base.getZ() + 0.5}, lamps)) {
                    int[] a = lamps.get(pair[0]);
                    int[] b = lamps.get(pair[1]);
                    pairs.add(new BlockPos[] {new BlockPos(a[0], a[1], a[2]), new BlockPos(b[0], b[1], b[2])});
                }
                return;
            }
        }

        @Override
        void draw() {
            if (pairs == null) return;
            ClientLevel level = Minecraft.getInstance().level;
            for (int i = 0; i < pairs.size(); i++) {
                BlockPos[] p = pairs.get(i);
                if (level.getBlockState(p[0]).is(Blocks.PRISMARINE) && level.getBlockState(p[1]).is(Blocks.PRISMARINE)) continue;
                Draw.place(p[0], COLORS[i], null);
                Draw.place(p[1], COLORS[i], null);
                Draw.line(Vec3.atCenterOf(p[0]), Vec3.atCenterOf(p[1]), COLORS[i], 3);
            }
        }
    }

    // ---- blazes

    private static final class Blazes extends Puzzle {
        private static final Pattern NAME = Pattern.compile(".*Blaze.* [\\d,.]+/([\\d,.]+)❤.*");
        private record Mob(Entity body, long health) { }
        private List<Mob> order = List.of();

        Blazes(Room room) { super(room); }

        @Override
        void look(Minecraft mc) {
            List<Mob> found = new ArrayList<>();
            for (ArmorStand s : all(ArmorStand.class)) {
                Matcher m = s.hasCustomName() ? NAME.matcher(Texts.plain(s.getCustomName())) : null;
                Entity body = m != null && m.matches() ? StarredMobs.under(s) : null;
                if (body != null) found.add(new Mob(body, Digits.large(m.group(1).replaceAll("\\D", ""))));
            }
            found.sort((a, b) -> Long.compare(a.health, b.health));
            // Na sala de baixo começa pelo de mais vida
            order = !found.isEmpty() && found.getFirst().body.getY() < 69 ? found.reversed() : found;
        }

        @Override
        void draw() {
            for (int i = 0; i < Math.min(2, order.size()); i++) {
                Entity e = order.get(i).body;
                if (e.isAlive() && Entities.visible(e)) Draw.visible(Entities.box(e).inflate(0.1), i == 0 ? NEXT : LATER);
            }
            if (order.size() < 2 || !Entities.visible(order.get(0).body) || !Entities.visible(order.get(1).body)) return;
            Draw.line(Entities.box(order.get(0).body).getCenter(), Entities.box(order.get(1).body).getCenter(), LATER, 2);
        }
    }

    // ---- silverfish

    private static final class Slide extends Puzzle {
        private static final int SIZE = 17;
        private boolean[][] wall;
        private int[] at = {-1, -1};
        private List<int[]> way = List.of();

        Slide(Room room) { super(room); }

        @Override
        void look(Minecraft mc) {
            if (!whole(mc.level)) return;
            if (wall == null) {
                wall = new boolean[SIZE][SIZE];
                for (int r = 0; r < SIZE; r++) for (int c = 0; c < SIZE; c++) wall[r][c] = !block(23 - c, 67, 24 - r).isAir();
            }
            List<Silverfish> fish = all(Silverfish.class);
            if (fish.isEmpty()) return;
            int[] p = room.inside(fish.getFirst().blockPosition());
            int[] now = {24 - p[2], 23 - p[0]};
            if (Arrays.equals(now, at)) return;
            at = now;
            way = now[0] < 0 || now[1] < 0 || now[0] >= SIZE || now[1] >= SIZE ? List.of() : Boards.slide(wall, now[0], now[1]);
        }

        @Override
        void draw() {
            for (int i = 1; i < way.size(); i++) {
                int[] a = way.get(i - 1);
                int[] b = way.get(i);
                Draw.line(middle(23 - a[1], 67, 24 - a[0]), middle(23 - b[1], 67, 24 - b[0]), i == 1 ? NEXT : LATER, i == 1 ? 7 : 4);
            }
        }
    }

    // ---- gelo

    private static final class Ice extends Puzzle {
        private static final int[][] CORNERS = {{16, 70, 9, 3}, {17, 71, 16, 5}, {18, 72, 25, 7}};
        private CompletableFuture<List<List<Vec3>>> solving;

        Ice(Room room) { super(room); }

        @Override
        void look(Minecraft mc) {
            if (solving != null || !whole(mc.level)) return;
            List<boolean[][]> walls = new ArrayList<>();
            for (int[] c : CORNERS) {
                boolean[][] wall = new boolean[c[3]][c[3]];
                for (int i = 0; i < c[3] * c[3]; i++) wall[i / c[3]][i % c[3]] = !block(c[0] - i % c[3], c[1], c[2] - i / c[3]).isAir();
                walls.add(wall);
            }
            solving = CompletableFuture.supplyAsync(() -> {
                List<List<Vec3>> ways = new ArrayList<>();
                for (int k = 0; k < CORNERS.length; k++) {
                    int[] c = CORNERS[k];
                    ways.add(Boards.iceFill(walls.get(k)).stream()
                            .map(p -> Vec3.atBottomCenterOf(room.world(c[0] - p[1], c[1], c[2] - p[0])).add(0, 0.08, 0)).toList());
                }
                return ways;
            });
        }

        @Override
        void draw() {
            if (solving == null || !solving.isDone() || solving.isCompletedExceptionally()) return;
            int z = player()[2];
            for (int k = 0; k < CORNERS.length; k++) {
                if (z > CORNERS[k][2]) continue; // já passou deste
                path(solving.join().get(k));
                return;
            }
        }
    }

    // ---- perguntas

    private static final class Trivia extends Puzzle {
        private static final Map<Character, int[]> PLACES = Map.of('ⓐ', new int[] {20, 70, 6}, 'ⓑ', new int[] {15, 70, 9}, 'ⓒ', new int[] {10, 70, 6});
        private final Quiz quiz = new Quiz();

        Trivia(Room room) { super(room); }

        @Override
        void message(String line) { quiz.message(line, SkyTime.year(System.currentTimeMillis())); }

        @Override
        void draw() {
            int[] at = PLACES.get(quiz.choice());
            if (at != null) Draw.place(room.world(at), NEXT, t("resposta", "answer"));
        }
    }

    // ---- teleportes

    private static final class Pads extends Puzzle {
        private final Set<BlockPos> left = new HashSet<>();
        private final Set<BlockPos> used = new HashSet<>();
        private final BlockPos start;
        private BlockPos before;

        Pads(Room room) {
            super(room);
            for (int x : new int[] {4, 10, 20, 26}) for (int z : new int[] {6, 12, 14, 20, 22, 28}) left.add(room.world(x, 69, z));
            for (int x : new int[] {12, 18}) for (int z : new int[] {22, 28}) left.add(room.world(x, 69, z));
            start = room.world(15, 69, 12);
        }

        /** Chamado a cada tick: o teleporte é um salto de uma placa para perto de outra. */
        void step(BlockPos now) {
            BlockPos at = new BlockPos(now.getX(), 69, now.getZ());
            if (before != null && before.distSqr(at) > 9) {
                BlockPos from = nearest(before);
                BlockPos to = nearest(at);
                if (from != null && to != null && !from.equals(to)) {
                    use(from);
                    use(to);
                }
            }
            before = at;
        }

        private void use(BlockPos pad) { if (left.remove(pad)) used.add(pad); }

        private BlockPos nearest(BlockPos at) {
            if (at.distSqr(start) <= 4) return start;
            for (Set<BlockPos> pads : List.of(left, used)) for (BlockPos p : pads) if (p.distSqr(at) <= 4) return p;
            return null;
        }

        @Override
        void draw() {
            for (BlockPos p : used) Draw.place(p, Colors.DANGER, null);
            if (left.size() == 1) Draw.place(left.iterator().next(), NEXT, t("esta", "this one"));
        }
    }

    // ---- três baús

    private static final class Chests extends Puzzle {
        private static final int[][] PEOPLE = {{13, 69, 24}, {15, 69, 25}, {17, 69, 24}};
        private BlockPos chest;

        Chests(Room room) { super(room); }

        @Override
        void message(String line) {
            String owner = Quiz.rewardOwner(line);
            if (owner == null) return;
            for (int[] p : PEOPLE) {
                AABB near = new AABB(room.world(p)).inflate(0.6, 3, 0.6);
                boolean here = !Minecraft.getInstance().level.getEntitiesOfClass(ArmorStand.class, near,
                        s -> s.hasCustomName() && Texts.plain(s.getCustomName()).contains(owner)).isEmpty();
                if (here) chest = room.world(p[0] + 1, p[1], p[2]);
            }
        }

        @Override
        void draw() { if (chest != null) Draw.place(chest, NEXT, t("este", "this one")); }
    }

    // ---- jogo da velha

    private static final class TicTacToe extends Puzzle {
        /** Um ponto do desenho em que o X e o O têm cores diferentes. */
        private static final int PIXEL = 8256;
        private int[] move;

        TicTacToe(Room room) { super(room); }

        @Override
        void look(Minecraft mc) {
            char[][] board = new char[3][3];
            int count = 0;
            for (ItemFrame f : all(ItemFrame.class)) {
                int[] p = room.inside(f.blockPosition());
                int row = 72 - p[1];
                int column = 17 - p[2];
                var map = MapItem.getSavedData(f.getItem(), mc.level);
                if (row < 0 || row > 2 || column < 0 || column > 2 || map == null) continue;
                byte color = map.colors[PIXEL];
                if (color != 114 && color != 33) continue;
                board[row][column] = color == 114 ? 'X' : 'O';
                count++;
            }
            move = count % 2 == 1 && count < 9 ? Boards.ticTacToe(board) : null; // o X começa; número ímpar é a vez do jogador
        }

        @Override
        void draw() { if (move != null) Draw.place(room.world(8, 72 - move[0], 17 - move[1]), NEXT, t("jogar", "play")); }
    }

    // ---- água

    private static final class Board extends Puzzle {
        private static final Map<Water.Lever, Block> BLOCKS = Map.of(Water.Lever.COAL, Blocks.COAL_BLOCK, Water.Lever.GOLD, Blocks.GOLD_BLOCK,
                Water.Lever.QUARTZ, Blocks.QUARTZ_BLOCK, Water.Lever.DIAMOND, Blocks.DIAMOND_BLOCK, Water.Lever.EMERALD, Blocks.EMERALD_BLOCK,
                Water.Lever.TERRACOTTA, Blocks.TERRACOTTA);
        private Water plan;
        private final Map<Water.Lever, Integer> line = new HashMap<>();

        Board(Room room) { super(room); }

        @Override
        void look(Minecraft mc) {
            if (plan != null || !whole(mc.level)) return;
            String doors = doors();
            int variant = variant();
            if (doors.length() != 3 || variant == 0 || wet()) return;
            List<Water.Lever> pulled = new ArrayList<>();
            for (Water.Lever l : Water.Lever.values()) {
                BlockState state = block(l.x, l.y, l.z);
                if (l != Water.Lever.WATER && state.hasProperty(LeverBlock.POWERED) && state.getValue(LeverBlock.POWERED)) pulled.add(l);
            }
            plan = Water.of(table(), variant, doors, pulled);
        }

        private String doors() {
            StringBuilder closed = new StringBuilder();
            for (int i = 0; i < 5; i++) if (!block(15, 57, 19 - i).isAir()) closed.append(i);
            return closed.toString();
        }

        /** São quatro quadros; os dois blocos logo abaixo da entrada da água dizem qual é. */
        private int variant() {
            Set<Water.Lever> first = new HashSet<>();
            for (int x = 14; x <= 16; x++) for (int y = 77; y <= 78; y++) for (int z = 26; z <= 27; z++) {
                BlockState state = block(x, y, z);
                BLOCKS.forEach((lever, block) -> { if (state.is(block)) first.add(lever); });
            }
            if (first.contains(Water.Lever.GOLD)) return first.contains(Water.Lever.TERRACOTTA) ? 1 : first.contains(Water.Lever.QUARTZ) ? 4 : 0;
            if (first.contains(Water.Lever.QUARTZ)) return first.contains(Water.Lever.EMERALD) ? 2 : first.contains(Water.Lever.DIAMOND) ? 3 : 0;
            return 0;
        }

        private boolean wet() {
            for (int x = 6; x <= 24; x++) for (int y = 58; y <= 81; y++) if (block(x, y, 26).is(Blocks.WATER)) return true;
            return false;
        }

        private static String table() {
            try (InputStream in = Puzzle.class.getResourceAsStream("/assets/paivapack/dados/agua.json")) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        void clicked(int[] at) {
            if (plan == null) return;
            for (Water.Lever l : Water.Lever.values()) if (at[0] == l.x && at[1] == l.y && at[2] == l.z) plan.pulled(l, System.currentTimeMillis());
        }

        @Override
        void draw() {
            if (plan == null) return;
            List<Water.Pull> next = plan.next(System.currentTimeMillis());
            line.clear();
            for (int i = 0; i < next.size(); i++) {
                Water.Pull p = next.get(i);
                Water.Lever l = p.lever();
                boolean now = p.in() <= 0;
                boolean turn = i == 0 && now;
                int row = line.merge(l, 1, Integer::sum) - 1;
                String text = !now ? String.format(Locale.ROOT, "%.1f s", p.in() / 1000.0)
                        : l == Water.Lever.WATER && i > 0 ? t("por último", "last") : t("puxar", "pull");
                name(l, row, text, turn ? NEXT : LATER);
                if (i == 0) Draw.place(room.world(l.x, l.y, l.z), now ? NEXT : 0xFFD58A, null);
            }
            if (next.size() > 1 && next.get(0).lever() != next.get(1).lever()) {
                Water.Lever a = next.get(0).lever();
                Water.Lever b = next.get(1).lever();
                Draw.line(middle(a.x, a.y, a.z), middle(b.x, b.y, b.z), LATER, 2);
            }
        }

        private void name(Water.Lever l, int row, String text, int color) {
            Labels.add(middle(l.x, l.y, l.z).add(0, 0.8 + row * 0.5, 0), text, color, false);
        }
    }

    /** O labirinto de teleportes precisa de cada passo do jogador. */
    static void step(Puzzle puzzle, BlockPos at) { if (puzzle instanceof Pads pads) pads.step(at); }
}
