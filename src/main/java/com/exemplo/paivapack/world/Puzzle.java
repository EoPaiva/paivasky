package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.hud.Countdown;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BlazeOrder;
import com.exemplo.paivapack.core.BlazeWatch;
import com.exemplo.paivapack.core.Boards;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.PadMaze;
import com.exemplo.paivapack.core.PuzzleBook;
import com.exemplo.paivapack.core.Quiz;
import com.exemplo.paivapack.core.SlideRoute;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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

    /** A cada tick, só com o jogador na sala. */
    void tick() { }

    abstract void draw();

    /** A resposta em texto, para os testes. */
    String answer() { return ""; }

    /** O que não dá para perder de vista, grande no meio da tela; ou nulo. */
    Countdown.Beat beat() { return null; }

    // ---- as marcas dos enigmas: a cor diz se é agora, depois ou errado

    private static Kind kind(int color) { return color == LATER ? Kind.SOON : color == Colors.DANGER ? Kind.WRONG : Kind.NOW; }

    static void mark(BlockPos pos, int color, String text) { Draw.place(kind(color), pos, color, text); }

    static void hint(BlockPos pos, int color) { Draw.faint(kind(color), pos, color); }

    static void frame(AABB box, int color) { Draw.visible(kind(color), box, color); }

    static void line(Vec3 from, Vec3 to, int color, float width) { Draw.line(Kind.PUZZLE_LINE, from, to, color, width); }

    /** O que fazer agora: com uma seta na borda da tela se ficou fora da vista. */
    static void now(BlockPos pos, String text) {
        mark(pos, NEXT, text);
        Labels.arrow(Vec3.atCenterOf(pos), NEXT, 1);
    }

    void message(String line) { }

    /** Se clicar neste bloco é errar com certeza. Na dúvida, não é. */
    boolean wrong(BlockPos pos) { return false; }

    /** Se atirar agora acerta com certeza o alvo errado. */
    boolean wrongShot(Player player) { return false; }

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
        for (int i = from + 1; i < points.size(); i++) line(points.get(i - 1), points.get(i), i == from + 1 ? NEXT : LATER, i == from + 1 ? 7 : 4);
    }

    // ---- caixas

    private static final class Boulder extends Puzzle {
        private static final int SIZE = 7;
        private static final int FLOOR = 65;
        /** Os botões que faltam, na ordem; nulo enquanto o desenho não foi reconhecido. */
        private List<BlockPos> buttons;
        private final Set<BlockPos> ready = new HashSet<>();
        private boolean[][] seen;
        private int[] from = {-1, -1};
        private List<int[]> way = List.of();
        private BlockPos button;

        Boulder(Room room) { super(room); }

        private BlockPos at(int row, int column) { return room.world(24 - 3 * column, FLOOR, 24 - 3 * row); }

        @Override
        void look(Minecraft mc) {
            if (!whole(mc.level)) return;
            if (buttons == null) known();
            if (buttons == null) {
                guess(mc.level);
                return;
            }
            // O botão some do lugar quando a caixa anda, seja quem for que clicou
            buttons.removeIf(b -> {
                if (mc.level.getBlockState(b).is(Blocks.STONE_BUTTON)) ready.add(b);
                else return ready.contains(b);
                return false;
            });
        }

        private void known() {
            StringBuilder layout = new StringBuilder();
            for (int z = 24; z >= 9; z -= 3) for (int x = 24; x >= 6; x -= 3) layout.append(block(x, FLOOR + 1, z).isAir() ? '0' : '1');
            int[][] clicks = PuzzleBook.boxes(layout.toString());
            if (clicks == null) return;
            buttons = new ArrayList<>();
            for (int[] c : clicks) buttons.add(room.world(c[2], FLOOR, c[3]));
        }

        @Override
        boolean wrong(BlockPos pos) { return buttons != null && Minecraft.getInstance().level.getBlockState(pos).is(Blocks.STONE_BUTTON) && !buttons.contains(pos); }

        @Override
        void clicked(int[] at) { if (buttons != null) buttons.remove(room.world(at)); }

        /** Um desenho novo, ou já mexido: procura um caminho empurrando o mínimo. */
        private void guess(ClientLevel level) {
            boolean[][] box = new boolean[SIZE][SIZE];
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    BlockState state = level.getBlockState(at(r, c));
                    box[r][c] = state.is(Blocks.BIRCH_PLANKS) || state.is(Blocks.JUNGLE_PLANKS);
                }
            }
            int[] p = player();
            int[] cell = {Math.round((24 - p[2]) / 3F), Math.round((24 - p[0]) / 3F)};
            if (cell[0] < 0 || cell[0] >= SIZE || cell[1] < 0 || cell[1] >= SIZE || p[1] > 68) cell = new int[] {-1, -1};
            boolean same = Arrays.deepEquals(box, seen);
            if (same && (cell[0] < 0 || Arrays.equals(cell, from))) return;
            int[] here = cell;
            int on = -1;
            for (int i = 0; same && i < way.size(); i++) if (Arrays.equals(way.get(i), here)) on = i;
            seen = box;
            from = cell;
            way = on >= 0 ? way.subList(on, way.size()) : Boards.boxes(box, cell[0], cell[1]); // andando nele, o caminho é o mesmo
            button = null;
            for (int i = 1; i < way.size() && button == null; i++) {
                int[] a = way.get(i - 1);
                int[] b = way.get(i);
                if (!box[b[0]][b[1]]) continue;
                // O botão fica na face da caixa, do lado de quem empurra
                BlockPos start = at(a[0], a[1]);
                BlockPos step = at(b[0], b[1]).subtract(start);
                BlockPos face = start.offset(step.getX() / 3, 0, step.getZ() / 3);
                for (int y = -1; y <= 1 && button == null; y++) if (level.getBlockState(face.above(y)).is(Blocks.STONE_BUTTON)) button = face.above(y);
                if (button == null) button = at(b[0], b[1]);
            }
        }

        @Override
        void draw() {
            if (buttons == null) {
                path(way.stream().map(p -> Vec3.atCenterOf(at(p[0], p[1])).add(0, -0.4, 0)).toList());
                if (button != null) now(button, t("clicar", "click"));
                return;
            }
            for (int i = buttons.size() - 1; i >= 0; i--) {
                if (i == 0) now(buttons.get(0), t("clicar", "click"));
                else mark(buttons.get(i), LATER, String.valueOf(i + 1));
                if (i > 0) line(Vec3.atCenterOf(buttons.get(i - 1)), Vec3.atCenterOf(buttons.get(i)), LATER, 2);
            }
        }
    }

    // ---- creeper

    private static final class Beams extends Puzzle {
        private static final int[] COLORS = {0x5FD0E6, 0xFFC08A, 0xF5B3EC, 0xC9B8FF, 0xFFE59A};
        private List<BlockPos[]> pairs = List.of();

        Beams(Room room) { super(room); }

        private static boolean lamp(ClientLevel level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            return state.is(Blocks.SEA_LANTERN) || state.is(Blocks.PRISMARINE);
        }

        @Override
        void look(Minecraft mc) {
            if (!whole(mc.level)) return;
            List<BlockPos[]> found = new ArrayList<>();
            for (int[] p : PuzzleBook.BEAMS) {
                BlockPos a = room.world(p[0], p[1], p[2]);
                BlockPos b = room.world(p[3], p[4], p[5]);
                if (lamp(mc.level, a) && lamp(mc.level, b)) found.add(new BlockPos[] {a, b});
            }
            if (found.size() < 3 && pairs.size() < 3) found = guess(mc.level);
            if (found.size() > pairs.size()) pairs = found;
        }

        /** Sem os pares conhecidos: os que passam mais perto do creeper. A lanterna embaixo dele também faz par. */
        private List<BlockPos[]> guess(ClientLevel level) {
            List<BlockPos[]> found = new ArrayList<>();
            for (Creeper c : all(Creeper.class)) {
                BlockPos base = new BlockPos(c.getBlockX(), 74, c.getBlockZ());
                if (!lamp(level, base)) continue;
                double[] middle = {base.getX() + 0.5, 75.75, base.getZ() + 0.5};
                int[] low = {base.getX(), 74, base.getZ()};
                List<int[]> lamps = new ArrayList<>();
                for (BlockPos p : BlockPos.betweenClosed(base.offset(-15, -6, -15), base.offset(15, 12, 15))) {
                    if (p.equals(base) || !lamp(level, p)) continue;
                    int[] at = {p.getX(), p.getY(), p.getZ()};
                    if (Boards.away(middle, low, at) < 0.6) found.add(new BlockPos[] {base, p.immutable()});
                    else lamps.add(at);
                }
                for (int[] pair : Boards.beams(middle, lamps)) {
                    int[] a = lamps.get(pair[0]);
                    int[] b = lamps.get(pair[1]);
                    found.add(new BlockPos[] {new BlockPos(a[0], a[1], a[2]), new BlockPos(b[0], b[1], b[2])});
                }
                break;
            }
            return found;
        }

        @Override
        void draw() {
            ClientLevel level = Minecraft.getInstance().level;
            boolean first = true;
            for (int i = 0; i < pairs.size(); i++) {
                BlockPos[] p = pairs.get(i);
                if (level.getBlockState(p[0]).is(Blocks.PRISMARINE) && level.getBlockState(p[1]).is(Blocks.PRISMARINE)) continue;
                int color = first ? NEXT : COLORS[i % COLORS.length];
                for (BlockPos lamp : p) mark(lamp, color, String.valueOf(i + 1));
                line(Vec3.atCenterOf(p[0]), Vec3.atCenterOf(p[1]), color, first ? 6 : 2);
                first = false;
            }
        }
    }

    // ---- blazes

    private static final class Blazes extends Puzzle {
        /** A sala é um poço fundo ou uma torre: os blazes vão muito além da altura das outras. */
        private static final int BOTTOM = 0;
        private static final int TOP = 200;
        private static final int ALL = 10;
        private static final double REACH = 60;
        /** @param body nulo se só o nome chegou */
        private record Mob(ArmorStand name, Entity body) {
            AABB box() { return body != null ? Entities.box(body).inflate(0.1) : Entities.box(name).inflate(0.4, 0.9, 0.4).move(0, -1.1, 0); }

            boolean seen() { return body != null ? Entities.visible(body) : Entities.sight(name); }
        }
        private final BlazeWatch watch;
        /** Na ordem de matar. */
        private List<Mob> order = List.of();

        Blazes(Room room) {
            super(room);
            // Conferido com o Odin e com a construção: "High" é o poço, "Low" é a torre
            watch = new BlazeWatch(room.name().endsWith("High") ? Boolean.TRUE : room.name().endsWith("Low") ? Boolean.FALSE : null);
        }

        /** A cada batida: com quatro de atraso, quem atira rápido já estaria mirando no morto. */
        @Override
        void tick() {
            ClientLevel level = Minecraft.getInstance().level;
            Map<Integer, Mob> mobs = new HashMap<>();
            List<ArmorStand> alone = new ArrayList<>();
            Set<Entity> taken = new HashSet<>();
            for (ArmorStand s : level.getEntitiesOfClass(ArmorStand.class, new AABB(room.world(0, BOTTOM, 0)).minmax(new AABB(room.world(30, TOP, 30))))) {
                if (!s.hasCustomName() || BlazeOrder.health(Texts.plain(s.getCustomName())) < 0) continue;
                // O nome é sempre o seguinte ao mob
                if (level.getEntity(s.getId() - 1) instanceof Blaze b && b.distanceToSqr(s) < 16) {
                    mobs.put(s.getId(), new Mob(s, b));
                    taken.add(b);
                } else {
                    alone.add(s);
                }
            }
            for (ArmorStand s : alone) {
                // Um blaze que já tem nome não pode ser confundido com o deste
                Entity near = null;
                for (Blaze b : level.getEntitiesOfClass(Blaze.class, s.getBoundingBox().inflate(0.4, 0.5, 0.4).expandTowards(0, -2, 0))) {
                    if (!taken.contains(b) && (near == null || b.distanceToSqr(s) < near.distanceToSqr(s))) near = b;
                }
                if (near != null) taken.add(near);
                mobs.put(s.getId(), new Mob(s, near));
            }
            watch.look(mobs.values().stream().map(m -> new BlazeWatch.Seen(m.name.getId(), m.body == null ? 0 : m.body.getId(),
                    m.body == null || m.body.isAlive(), Texts.plain(m.name.getCustomName()), m.name.getY())).toList());
            order = watch.order().stream().map(mobs::get).toList();
        }

        @Override
        String answer() { return order.stream().map(m -> String.valueOf(watch.health(m.name.getId()))).toList().toString(); }

        /** O primeiro blaze na mira não é o da vez. */
        @Override
        boolean wrongShot(Player player) {
            if (!watch.settled()) return false;
            Vec3 eye = player.getEyePosition();
            Vec3 end = eye.add(player.getLookAngle().scale(REACH));
            Mob first = null;
            double least = Double.MAX_VALUE;
            for (Mob m : order) {
                var hit = m.box().clip(eye, end);
                if (hit.isEmpty() || hit.get().distanceToSqr(eye) >= least) continue;
                least = hit.get().distanceToSqr(eye);
                first = m;
            }
            return first != null && first != order.getFirst() && first.seen();
        }

        @Override
        void draw() {
            // Enquanto chegam mais blazes a ordem ainda pode mudar: apontar cedo é apontar errado
            if (!watch.settled()) return;
            Mob last = null;
            for (int i = 0; i < order.size(); i++) {
                Mob m = order.get(i);
                Vec3 top = m.box().getCenter().add(0, 1.9, 0);
                if (i == 0) {
                    // O jogo já mostra o nome dele por trás dos blocos: o da vez nunca fica sem marca
                    String text = order.size() == 1 && watch.seen() >= ALL ? t("o último", "the last one") : t("este", "this one");
                    Labels.add(top, watch.seen() >= ALL ? text : text + t(", vi ", ", seen ") + watch.seen() + t(" de ", " of ") + ALL, NEXT, false);
                    Labels.arrow(top, NEXT, 1);
                }
                boolean seen = m.seen();
                if (seen) {
                    // Um errado na frente do certo perde o enigma: todos os outros ficam marcados como tal
                    frame(m.box(), i == 0 ? NEXT : i == 1 ? LATER : Colors.DANGER);
                    if (i == 1) Labels.note(top, t("depois", "next"), LATER);
                    if (i == 1 && last != null) line(last.box().getCenter(), m.box().getCenter(), LATER, 4);
                }
                last = seen ? m : null;
            }
        }
    }

    // ---- silverfish

    private static final class Slide extends Puzzle {
        private static final int SIZE = 17;
        private final SlideRoute route = new SlideRoute();
        private boolean[][] wall;
        private List<int[]> way = List.of();

        Slide(Room room) { super(room); }

        @Override
        void look(Minecraft mc) {
            if (!whole(mc.level)) return;
            // Lido sempre: os blocos do tabuleiro podem chegar depois da sala
            wall = new boolean[SIZE][SIZE];
            for (int r = 0; r < SIZE; r++) for (int c = 0; c < SIZE; c++) wall[r][c] = !block(23 - c, 67, 24 - r).isAir();
            for (Silverfish fish : all(Silverfish.class)) {
                int[] p = room.inside(fish.blockPosition());
                int r = 24 - p[2];
                int c = 23 - p[0];
                if (!open(r, c) || Math.abs(p[1] - 67) > 1) continue; // não é o do tabuleiro
                way = route.look(wall, r, c);
                return;
            }
        }

        private boolean open(int r, int c) { return r >= 0 && c >= 0 && r < SIZE && c < SIZE && !wall[r][c]; }

        @Override
        void draw() {
            for (int i = way.size() - 1; i > 0; i--) {
                line(at(way.get(i - 1)), at(way.get(i)), i == 1 ? NEXT : LATER, i == 1 ? 7 : 3);
                if (i > 1) Labels.note(at(way.get(i - 1)).add(0, 0.5, 0), String.valueOf(i), LATER);
            }
            if (way.size() < 2) return;
            // Ele foge de quem bate: o lugar é do lado contrário
            int[] a = way.get(0);
            int r = a[0] - Integer.signum(way.get(1)[0] - a[0]);
            int c = a[1] - Integer.signum(way.get(1)[1] - a[1]);
            Vec3 from = middle(23 - c, open(r, c) ? 67 : 68, 24 - r);
            Draw.floor(Kind.NOW, from.add(0, -0.45, 0), NEXT, 1);
            Labels.add(from.add(0, 0.6, 0), t("bata daqui", "hit from here"), NEXT, false);
        }

        private Vec3 at(int[] cell) { return middle(23 - cell[1], 67, 24 - cell[0]); }
    }

    // ---- gelo

    private static final class Ice extends Puzzle {
        private static final int[][] CORNERS = {{16, 70, 9, 3}, {17, 71, 16, 5}, {18, 72, 25, 7}};
        private final boolean[][][] walls = new boolean[CORNERS.length][][];
        private final List<CompletableFuture<List<Vec3>>> ways = new ArrayList<>(Collections.nCopies(CORNERS.length, null));

        Ice(Room room) { super(room); }

        @Override
        void look(Minecraft mc) {
            if (!whole(mc.level)) return;
            for (int k = 0; k < CORNERS.length; k++) {
                boolean[][] now = read(CORNERS[k]);
                if (now == null || Arrays.deepEquals(now, walls[k])) continue;
                walls[k] = now;
                int[] c = CORNERS[k];
                ways.set(k, CompletableFuture.supplyAsync(() -> Boards.iceFill(now).stream()
                        .map(p -> Vec3.atBottomCenterOf(room.world(c[0] - p[1], c[1], c[2] - p[0])).add(0, 0.08, 0)).toList()));
            }
        }

        /** As paredes de um andar, ou nulo se o chão dele ainda não chegou. */
        private boolean[][] read(int[] c) {
            boolean[][] wall = new boolean[c[3]][c[3]];
            for (int i = 0; i < c[3] * c[3]; i++) {
                int x = c[0] - i % c[3];
                int z = c[2] - i / c[3];
                if (block(x, c[1] - 1, z).isAir()) return null;
                wall[i / c[3]][i % c[3]] = !block(x, c[1], z).isAir();
            }
            return wall;
        }

        @Override
        void draw() {
            int z = player()[2];
            for (int k = 0; k < CORNERS.length; k++) {
                if (z > CORNERS[k][2]) continue; // já passou deste
                var way = ways.get(k);
                if (way != null && way.isDone() && !way.isCompletedExceptionally()) path(way.join());
                return;
            }
        }
    }

    // ---- perguntas

    private static final class Trivia extends Puzzle {
        private static final Map<Character, int[]> PLACES = Map.of('ⓐ', new int[] {20, 70, 6}, 'ⓑ', new int[] {15, 70, 9}, 'ⓒ', new int[] {10, 70, 6});
        private static final Quiz quiz = Puzzles.quiz;

        Trivia(Room room) { super(room); }

        /** A letra grande no meio da tela enquanto a pergunta vale. */
        @Override
        Countdown.Beat beat() { return quiz.choice() == 0 ? null : new Countdown.Beat(quiz.answer(), Puzzles.letter(quiz.choice()), NEXT, 1); }

        /** Os botões ficam um pouco à frente de cada letra. */
        @Override
        boolean wrong(BlockPos pos) {
            int[] at = PLACES.get(quiz.choice());
            if (at == null || !Minecraft.getInstance().level.getBlockState(pos).is(Blocks.STONE_BUTTON)) return false;
            return PLACES.values().stream().min(java.util.Comparator.comparingDouble(p -> room.world(p).distSqr(pos))).orElse(at) != at;
        }

        @Override
        void draw() {
            int[] at = PLACES.get(quiz.choice());
            if (at == null) return;
            BlockPos pos = room.world(at);
            now(pos, Puzzles.letter(quiz.choice()) + ", " + quiz.answer());
            line(Vec3.atCenterOf(pos), Vec3.atCenterOf(pos.above(12)), NEXT, 6);
        }
    }

    // ---- teleportes

    private static final class Pads extends Puzzle {
        /** De quatro em quatro, uma cela por vez; as duas últimas são a entrada e o fim. */
        private static final int[][] CELLS = {{4, 6}, {4, 14}, {4, 22}, {12, 22}, {20, 22}, {20, 14}, {20, 6}};
        /** A cor das que podem ser a saída, a chance mínima para aparecer e quantas de uma vez. */
        private static final int MAYBE = 0xFFD58A;
        private static final double WORTH = 0.1;
        private static final double LIKELY = 0.6;
        private static final int MOST = 3;
        private final List<BlockPos> places = new ArrayList<>();
        private final PadMaze maze;

        Pads(Room room) {
            super(room);
            for (int[] c : CELLS) for (int i = 0; i < 4; i++) places.add(room.world(c[0] + i / 2 * 6, 69, c[1] + i % 2 * 6));
            maze = new PadMaze(places.stream().map(p -> new double[] {p.getX() + 0.5, p.getZ() + 0.5}).toList());
        }

        void moved(Vec3 from, Vec3 to, float yaw) {
            if (from.distanceToSqr(to) > 9) maze.moved(from.x, from.z, to.x, to.z, yaw);
        }

        @Override
        void draw() {
            // A que passa de longe das outras já aparece como saída, com a chance ao lado enquanto não for certeza
            List<Integer> maybe = maze.maybe();
            int exit = !maybe.isEmpty() && maze.chance(maybe.getFirst()) >= LIKELY ? maybe.getFirst() : -1;
            int next = exit >= 0 && here(exit) ? exit : maze.next();
            for (int i = 0; i < places.size(); i++) if (maze.used(i)) mark(places.get(i), Colors.DANGER, null);
            if (exit >= 0) {
                mark(places.get(exit), NEXT, t("saída", "exit") + (maze.exit() == exit ? "" : ", " + percent(exit)));
            }
            if (maze.exit() < 0) {
                int shown = 0;
                for (int i : maybe) {
                    if (maze.chance(i) < WORTH || shown++ == MOST) break;
                    if (i != next && i != exit) mark(places.get(i), MAYBE, percent(i));
                }
            }
            if (next < 0) return;
            if (next != exit) mark(places.get(next), LATER, t("pise nesta", "step here") + (maze.chance(next) < WORTH ? "" : ", " + percent(next)));
            Vec3 feet = Minecraft.getInstance().player.position();
            line(feet.add(0, 0.1, 0), Vec3.atCenterOf(places.get(next)), next == exit ? NEXT : LATER, 4);
        }

        private String percent(int pad) { return Math.round(maze.chance(pad) * 100) + "%"; }

        /** Está na mesma cela que o jogador: dá para ir andando. */
        private boolean here(int pad) {
            int[] p = player();
            int[] c = CELLS[pad / 4];
            return p[0] >= c[0] && p[0] <= c[0] + 6 && p[2] >= c[1] && p[2] <= c[1] + 6;
        }
    }

    // ---- três baús

    private static final class Chests extends Puzzle {
        private static final int[][] PEOPLE = {{13, 69, 24}, {15, 69, 25}, {17, 69, 24}};
        private final Set<Integer> wrong = new HashSet<>();
        private int right = -1;

        Chests(Room room) { super(room); }

        /** A fala pode chegar antes de a sala ser reconhecida, ou antes de o nome de quem falou aparecer. */
        @Override
        void look(Minecraft mc) { if (right < 0) for (String line : Puzzles.weirdos) learn(line); }

        private void learn(String line) {
            String owner = Quiz.rewardOwner(line);
            String empty = Quiz.emptyOwner(line);
            int person = owner != null ? person(owner) : empty != null ? person(empty) : -1;
            if (person < 0) return;
            if (owner != null) right = person;
            else wrong.add(person);
            if (right < 0 && wrong.size() == 2) for (int i = 0; i < PEOPLE.length; i++) if (!wrong.contains(i)) right = i;
        }

        /** Qual dos três lugares está mais perto de quem tem este nome. */
        private int person(String name) {
            for (ArmorStand s : all(ArmorStand.class)) {
                if (!s.hasCustomName() || !Texts.plain(s.getCustomName()).contains(name)) continue;
                int best = -1;
                for (int i = 0; i < PEOPLE.length; i++) {
                    if (best < 0 || far(s, i) < far(s, best)) best = i;
                }
                return best;
            }
            return -1;
        }

        private double far(ArmorStand s, int i) {
            Vec3 d = s.position().subtract(Vec3.atBottomCenterOf(room.world(PEOPLE[i])));
            return d.x * d.x + d.z * d.z;
        }

        private BlockPos chest(int i) { return room.world(PEOPLE[i][0] + 1, PEOPLE[i][1], PEOPLE[i][2]); }

        @Override
        boolean wrong(BlockPos pos) {
            for (int i = 0; i < PEOPLE.length; i++) if (chest(i).equals(pos)) return right >= 0 ? i != right : wrong.contains(i);
            return false;
        }

        @Override
        void draw() {
            for (int i : wrong) if (i != right) mark(chest(i), Colors.DANGER, null);
            if (right >= 0) now(chest(right), t("este", "this one"));
        }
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
            int mine = 0;
            for (ItemFrame f : all(ItemFrame.class)) {
                int[] p = room.inside(f.blockPosition());
                int row = 72 - p[1];
                int column = 17 - p[2];
                if (row < 0 || row > 2 || column < 0 || column > 2 || !(f.getItem().getItem() instanceof MapItem)) continue;
                var map = MapItem.getSavedData(f.getItem(), mc.level);
                if (map == null) { // o desenho desta casa ainda não chegou: com o tabuleiro pela metade a conta sairia errada
                    move = null;
                    return;
                }
                byte color = map.colors[PIXEL];
                if (color != 114 && color != 33) continue;
                board[row][column] = color == 114 ? 'X' : 'O';
                count++;
                if (color != 114) mine++;
            }
            move = count == 2 * mine + 1 && count < 9 && Boards.winner(board) == 0 ? Boards.ticTacToe(board) : null; // o X começa; número ímpar é a vez do jogador
        }

        @Override
        boolean wrong(BlockPos pos) {
            return move != null && Minecraft.getInstance().level.getBlockState(pos).is(Blocks.STONE_BUTTON) && !room.world(8, 72 - move[0], 17 - move[1]).equals(pos);
        }

        @Override
        void draw() { if (move != null) now(room.world(8, 72 - move[0], 17 - move[1]), t("jogar", "play")); }
    }

    // ---- água

    private static final class Board extends Puzzle {
        private static final Map<Water.Lever, Block> BLOCKS = Map.of(Water.Lever.COAL, Blocks.COAL_BLOCK, Water.Lever.GOLD, Blocks.GOLD_BLOCK,
                Water.Lever.QUARTZ, Blocks.QUARTZ_BLOCK, Water.Lever.DIAMOND, Blocks.DIAMOND_BLOCK, Water.Lever.EMERALD, Blocks.EMERALD_BLOCK,
                Water.Lever.TERRACOTTA, Blocks.TERRACOTTA);
        /** Onde fica o bloco de cada alavanca com ela solta, a partir da entrada da água, em cada quadro. A alavanca em si não diz se foi puxada. */
        private static final Map<Water.Lever, int[][]> LOOSE = Map.of(
                Water.Lever.COAL, new int[][] {{0, -2, 0}, {2, -1, 1}, null, {5, -1, 0}},
                Water.Lever.GOLD, new int[][] {{1, -1, 0}, {3, -2, 0}, {-4, -1, 1}, {1, 0, 0}},
                Water.Lever.QUARTZ, new int[][] {{1, -4, 1}, {-1, 0, 0}, {1, 0, 0}, {-1, 0, 1}},
                Water.Lever.DIAMOND, new int[][] {{0, -5, 1}, {-2, -1, 0}, {-1, 0, 1}, {-3, -4, 1}},
                Water.Lever.EMERALD, new int[][] {{-1, -10, 1}, {1, 0, 1}, {-6, 0, 0}, {1, -4, 0}},
                Water.Lever.TERRACOTTA, new int[][] {{-1, -1, 1}, {0, -3, 1}, null, {-4, -5, 1}});
        /** O bloco só anda quando o servidor responde: até lá a alavanca clicada não pede outro clique. */
        private static final long ANSWER = 10;
        /** A próxima, que ainda não é a hora de puxar. */
        private static final int SOON = 0xFFD58A;
        private Water plan;
        private boolean due;
        private int variant;
        private boolean flowing;
        private boolean done;
        /** Depois disto, a água que ia abrir uma porta já teria aberto: a mais demorada leva 16,6 segundos. */
        private static final long OVER = 400;
        /** A água não apareceu: o clique não valeu. */
        private static final long NOTHING = 80;
        /** Uma mudança na água logo depois do clique é do próprio clique. */
        private static final long MINE = 40;
        /** Vezes seguidas que o quadro precisa estar seco, cinco por segundo. */
        private static final int DRAINED = 10;
        private long started;
        private long waterAt;
        private boolean open;
        private boolean source;
        private boolean soaked;
        private int dry;
        private final Set<Water.Lever> pulled = new HashSet<>();
        private final Map<Water.Lever, Long> clicked = new HashMap<>();
        private final Map<Water.Lever, Integer> line = new HashMap<>();

        Board(Room room) { super(room); }

        /** Em tempo do servidor: se ele trava, a água trava junto. */
        private static long time() { return ServerClock.now() * 50; }

        @Override
        void look(Minecraft mc) {
            if (done || !whole(mc.level)) return;
            String doors = doors();
            if (plan != null) {
                boolean wet = wet();
                if (!flowing && wet) flow(); // outra pessoa abriu
                done = flowing && doors.isEmpty();
                if (flowing && !done) follow(wet);
                return;
            }
            variant = variant();
            if (doors.isEmpty() || variant == 0 || wet()) return;
            pulled.clear();
            for (Water.Lever l : LOOSE.keySet()) if (moved(l)) pulled.add(l);
            plan = Water.of(table(), variant, Water.doors(doors), List.copyOf(pulled));
        }

        /** Vê a água de quem quer que a tenha aberto ou fechado. Se ela acabou e sobrou porta, o plano recomeça de onde está. */
        private void follow(boolean wet) {
            long now = ServerClock.now();
            boolean top = false;
            for (int y = 78; y <= 81; y++) top |= block(15, y, 26).is(Blocks.WATER);
            if (top != source && top != open && now - waterAt > MINE) water();
            if (top && !open && now - waterAt > MINE) open = true;
            source = top;
            soaked |= wet;
            dry = wet ? 0 : dry + 1;
            if (soaked ? dry < DRAINED : now - started < NOTHING) return;
            plan = null;
            flowing = false;
        }

        private void water() {
            waterAt = ServerClock.now();
            open = !open;
            plan.pulled(Water.Lever.WATER, time());
        }

        @Override
        void tick() {
            if (plan == null || done) return;
            for (Water.Lever l : LOOSE.keySet()) {
                boolean now = moved(l);
                if (now == pulled.contains(l)) continue;
                if (now) pulled.add(l);
                else pulled.remove(l);
                clicked.remove(l);
                plan.pulled(l, time());
            }
            ring();
        }

        private boolean moved(Water.Lever l) {
            int[] at = LOOSE.get(l)[variant - 1];
            return at != null && !block(15 + at[0], 78 + at[1], 26 + at[2]).is(BLOCKS.get(l));
        }

        private void flow() {
            flowing = true;
            open = source = soaked = false;
            dry = 0;
            started = ServerClock.now();
            water();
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
            for (Water.Lever l : Water.Lever.values()) {
                if (at[0] != l.x || at[1] != l.y || at[2] != l.z) continue;
                if (l != Water.Lever.WATER) clicked.put(l, ServerClock.now());
                else if (!flowing) flow();
                else if (ServerClock.now() - waterAt > 4) water();
            }
        }

        private List<Water.Pull> left() {
            // A água passou e sobrou porta: fechar é o primeiro passo para tentar de novo
            if (flowing && ServerClock.now() - started > OVER) return open ? List.of(new Water.Pull(Water.Lever.WATER, 0)) : List.of();
            List<Water.Pull> next = new ArrayList<>(plan.next(time()));
            next.removeIf(p -> p.in() <= 0 && ServerClock.now() - clicked.getOrDefault(p.lever(), -ANSWER) < ANSWER);
            return next;
        }

        /** Antes da água, a alavanca e quantas faltam; depois, o tempo até a próxima. */
        @Override
        Countdown.Beat beat() {
            if (plan == null || done || !PaivaPack.config().waterCount) return null;
            List<Water.Pull> next = left();
            if (next.isEmpty()) return null;
            Water.Pull first = next.getFirst();
            boolean now = first.in() <= 0;
            if (!flowing) {
                long before = next.stream().filter(p -> p.in() <= 0).count();
                return new Countdown.Beat(first.lever().label(), t("puxe", "pull") + (before > 1 ? " · " + before : ""), NEXT, 1);
            }
            if (!now) return new Countdown.Beat(first.lever().label(), String.format(Locale.ROOT, "%.1f", first.in() / 1000.0), SOON, first.in() / 3000F);
            return new Countdown.Beat(first.lever().label(), t("puxe agora", "pull now"), NEXT, 1);
        }

        /** Um toque quando chega a hora, para quem está olhando para a alavanca. */
        private void ring() {
            List<Water.Pull> next = flowing ? left() : List.of();
            Water.Pull first = next.isEmpty() ? null : next.getFirst();
            boolean now = first != null && first.in() <= 0;
            if (now && !due && PaivaPack.config().waterCount) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.6F));
            }
            due = now;
        }

        @Override
        void draw() {
            if (plan == null || done) return;
            List<Water.Pull> next = left();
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
                if (i > 0) continue;
                mark(room.world(l.x, l.y, l.z), now ? NEXT : SOON, null);
                Labels.arrow(middle(l.x, l.y, l.z), now ? NEXT : SOON, 1);
                line(Minecraft.getInstance().player.position().add(0, 0.1, 0), middle(l.x, l.y, l.z), now ? NEXT : SOON, 4);
            }
            if (next.size() > 1 && next.get(0).lever() != next.get(1).lever()) {
                Water.Lever a = next.get(0).lever();
                Water.Lever b = next.get(1).lever();
                line(middle(a.x, a.y, a.z), middle(b.x, b.y, b.z), LATER, 2);
            }
        }

        private void name(Water.Lever l, int row, String text, int color) {
            Labels.add(middle(l.x, l.y, l.z).add(0, 0.8 + row * 0.5, 0), text, color, false);
        }
    }

    /** O servidor pôs o jogador em outro lugar. @param yaw para onde ele ficou virado */
    static void moved(Puzzle puzzle, Vec3 from, Vec3 to, float yaw) { if (puzzle instanceof Pads pads) pads.moved(from, to, yaw); }
}
