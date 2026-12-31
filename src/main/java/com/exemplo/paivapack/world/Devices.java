package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Boards;
import com.exemplo.paivapack.core.Brand;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.NextTarget;
import com.exemplo.paivapack.core.SimonWatch;
import com.exemplo.paivapack.core.Solver;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.paint.Colors;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.WeightedPressurePlateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Os quatro aparelhos do andar 7 e os lugares da fase do Goldor. As posições vêm do Skyblocker (LGPL-3.0). */
public final class Devices {
    private record Spot(int phase, String kind, BlockPos pos) { }

    private static final BlockPos SIMON_START = new BlockPos(110, 121, 91);
    private static final BlockPos PLATE = new BlockPos(63, 127, 35);
    private static final BlockPos[] LEVERS = {new BlockPos(62, 136, 142), new BlockPos(58, 136, 142), new BlockPos(60, 135, 142),
            new BlockPos(60, 134, 142), new BlockPos(62, 133, 142), new BlockPos(58, 133, 142)};
    private static final BlockPos FRAMES = new BlockPos(-2, 124, 79);
    private static final double NEAR = 20;
    private static final Pattern DONE = Pattern.compile("(\\w+) (?:activated a (terminal|lever)|completed a (device))! \\((\\d)/(\\d)\\)");
    private static final String GOLDOR = "[BOSS] Storm: I should have known that I stood no chance.";
    private static final String CORE = "The Core entrance is opening!";

    private static final Set<BlockPos> simon = new LinkedHashSet<>();
    private static final Set<BlockPos> lit = new HashSet<>();
    private static final Set<BlockPos> hit = new HashSet<>();
    private static final Set<BlockPos> green = new HashSet<>();
    private static List<Spot> spots;
    private static final List<Spot> left = new ArrayList<>();
    private static int phase = -1;
    private static boolean pressed;
    private static List<ItemFrame> frames = List.of();
    private static int[][] turns;
    private static int ticks;
    private static final SimonWatch watch = new SimonWatch();
    private static final long AGAIN = 1500;
    private static long stopped;

    private Devices() { }

    private static boolean on() { return Dungeon.boss('7') && (Solvers.on(Solver.SIMON) || Solvers.on(Solver.ARROWS) || Solvers.on(Solver.TARGETS) || Solvers.on(Solver.LIGHTS) || Solvers.on(Solver.SPOTS)); }

    public static void register() {
        SkyBlock.onLeave(Devices::reset);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || !on()) return;
            // Desligado, o aparelho não é lido e o que ele já sabia é esquecido
            if (!Solvers.on(Solver.SIMON)) {
                simon.clear();
                lit.clear();
            }
            if (!Solvers.on(Solver.TARGETS)) {
                hit.clear();
                green.clear();
            }
            if (!Solvers.on(Solver.ARROWS)) {
                frames = List.of();
                turns = null;
            }
            Vec3 me = mc.player.position();
            if (Solvers.on(Solver.SIMON) && me.closerThan(Vec3.atCenterOf(SIMON_START), NEAR)) simon(mc);
            if (Solvers.on(Solver.TARGETS) && me.closerThan(Vec3.atCenterOf(PLATE), NEAR)) targets(mc);
            if (++ticks % 5 == 0 && Solvers.on(Solver.ARROWS)) arrows(mc, me);
        });
        UseBlockCallback.EVENT.register((player, level, hand, at) -> {
            if (level.isClientSide() && on()) {
                if (wrong(at.getBlockPos(), player)) return stop();
                if (at.getBlockPos().equals(SIMON_START)) simon.clear();
                else if (level.getBlockState(at.getBlockPos()).is(Blocks.STONE_BUTTON)) simon.remove(at.getBlockPos().east());
            }
            return InteractionResult.PASS; // só olha; o clique segue igual
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> level.isClientSide() && on() && wrong(pos, player) ? stop() : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> level.isClientSide() && on() && PaivaPack.config().wrongDevice && !player.isShiftKeyDown()
                && entity instanceof ItemFrame f && frames.contains(f) && turned(f) ? stop() : InteractionResult.PASS);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && on()) message(Texts.plain(message).strip());
        });
        WorldDrawing.add(camera -> { if (on()) draw(); });
    }

    /** O clique não sai, e o jogador fica sabendo por quê. */
    static InteractionResult stop() {
        long now = System.currentTimeMillis();
        if (now - stopped > AGAIN) Alerts.quiet(t("Clique errado segurado. Agache para clicar mesmo assim.", "Wrong click stopped. Sneak to click anyway."));
        stopped = now;
        return InteractionResult.FAIL;
    }

    /** Um botão do Simon Says que não é o da vez. */
    private static boolean wrong(BlockPos pos, Player player) {
        if (!PaivaPack.config().wrongDevice || player.isShiftKeyDown() || simon.isEmpty() || pos.getX() != SIMON_START.getX() || pos.equals(SIMON_START)) return false;
        return player.level().getBlockState(pos).is(Blocks.STONE_BUTTON) && !simon.iterator().next().equals(pos.east());
    }

    /** A seta que já está no lugar certo. */
    private static boolean turned(ItemFrame f) {
        int row = row(f);
        int column = column(f);
        return turns != null && row >= 0 && row <= 4 && column >= 0 && column <= 4 && turns[row][column] >= 0 && turns[row][column] == f.getRotation();
    }

    private static void reset() {
        watch.done();
        simon.clear();
        lit.clear();
        hit.clear();
        green.clear();
        left.clear();
        phase = -1;
        frames = List.of();
        turns = null;
    }

    // ---- Simon Says: cada lanterna que apaga entra na sequência

    private static void simon(Minecraft mc) {
        for (int y = 120; y <= 123; y++) {
            for (int z = 92; z <= 95; z++) {
                BlockPos pos = new BlockPos(111, y, z);
                BlockState state = mc.level.getBlockState(pos);
                if (state.is(Blocks.SEA_LANTERN)) {
                    if (lit.isEmpty() && pressed) { // começou outra rodada
                        simon.clear();
                        pressed = false;
                    }
                    lit.add(pos);
                } else if (lit.remove(pos)) {
                    simon.add(pos);
                }
            }
        }
        boolean buttons = mc.level.getBlockState(new BlockPos(110, 120, 92)).is(Blocks.STONE_BUTTON);
        if (buttons) pressed = true;
        Config c = PaivaPack.config();
        SimonWatch.News news = phase == 0 ? watch.look(!lit.isEmpty(), buttons, ServerClock.now()) : SimonWatch.News.NONE;
        if (news == SimonWatch.News.NONE || !c.simonAlert && !c.simonTell) return;
        boolean broke = news == SimonWatch.News.BROKE;
        String text = broke ? t("Simon Says quebrou", "Simon Says broke") : t("Simon Says de novo", "Simon Says again");
        if (c.simonAlert) Alerts.show(text, broke ? Colors.DANGER : Colors.READY);
        if (c.simonTell) KeyCommands.send(Brand.party(text));
    }

    // ---- alvos: o bloco de esmeralda que voltou a azul já foi

    private static void targets(Minecraft mc) {
        BlockState plate = mc.level.getBlockState(PLATE);
        if (!plate.is(Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE) || plate.getValue(WeightedPressurePlateBlock.POWER) == 0) {
            hit.clear();
            green.clear();
            return;
        }
        for (int x = 64; x <= 68; x += 2) {
            for (int y = 126; y <= 130; y += 2) {
                BlockPos pos = new BlockPos(x, y, 50);
                if (mc.level.getBlockState(pos).is(Blocks.EMERALD_BLOCK)) green.add(pos);
                else if (green.remove(pos)) hit.add(pos);
            }
        }
    }

    /** Onde mirar depois do que está aceso. */
    private static void guess() {
        if (!PaivaPack.config().targetGuess || green.size() != 1) return;
        Set<Integer> done = new HashSet<>();
        for (BlockPos p : hit) done.add(number(p));
        AABB aim = null;
        for (int i : NextTarget.after(number(green.iterator().next()), done)) {
            AABB one = new AABB(new BlockPos(68 - 2 * (i % 3), 130 - 2 * (i / 3), 50));
            aim = aim == null ? one : aim.minmax(one);
        }
        if (aim == null) return;
        Draw.visible(Kind.SOON, aim.inflate(0.02), 0xFFD58A);
        Draw.name(Kind.SOON, aim.getCenter().add(0, 0.9, 0), t("depois", "next"), 0xFFD58A, false);
    }

    /** De 0 a 8, linha por linha, como o jogador vê. */
    private static int number(BlockPos p) { return (130 - p.getY()) / 2 * 3 + (68 - p.getX()) / 2; }

    // ---- setas

    private static void arrows(Minecraft mc, Vec3 me) {
        if (!me.closerThan(Vec3.atCenterOf(FRAMES), NEAR)) {
            frames = List.of();
            return;
        }
        frames = mc.level.getEntitiesOfClass(ItemFrame.class, new AABB(FRAMES).minmax(new AABB(new BlockPos(-3, 120, 75))));
        char[][] grid = new char[5][5];
        for (ItemFrame f : frames) {
            int row = row(f);
            int column = column(f);
            if (row < 0 || row > 4 || column < 0 || column > 4) continue;
            grid[row][column] = f.getItem().is(Items.ARROW) ? 'a' : f.getItem().is(Items.WOOL.lime()) ? 's' : f.getItem().is(Items.WOOL.red()) ? 'e' : 0;
        }
        turns = Boards.arrows(grid);
    }

    private static int row(ItemFrame f) { return FRAMES.getY() - f.blockPosition().getY(); }

    private static int column(ItemFrame f) { return FRAMES.getZ() - f.blockPosition().getZ(); }

    // ---- fase do Goldor

    private static void message(String text) {
        if (text.equals(GOLDOR)) phase(0);
        else if (text.equals(CORE)) phase(-1);
        Matcher m = phase < 0 ? null : DONE.matcher(text);
        if (m == null || !m.matches()) return;
        if (m.group(4).equals(m.group(5))) {
            phase(phase + 1);
            return;
        }
        String kind = m.group(2) != null ? m.group(2) : m.group(3);
        if (kind.equals("device") && phase == 0) watch.done();
        for (Player p : Minecraft.getInstance().level.players()) {
            if (!p.getGameProfile().name().equals(m.group(1))) continue;
            left.stream().filter(s -> s.kind.equals(kind)).min((a, b) -> Double.compare(p.blockPosition().distSqr(a.pos), p.blockPosition().distSqr(b.pos)))
                    .ifPresent(left::remove);
        }
    }

    private static void phase(int next) {
        phase = next;
        left.clear();
        if (next < 0) return;
        if (spots == null) spots = load();
        for (Spot s : spots) if (s.phase == next) left.add(s);
    }

    private static List<Spot> load() {
        try (Reader in = new InputStreamReader(Devices.class.getResourceAsStream("/assets/paivapack/dados/goldor.json"), StandardCharsets.UTF_8)) {
            List<Spot> all = new ArrayList<>();
            for (JsonElement e : JsonParser.parseReader(in).getAsJsonArray()) {
                JsonArray a = e.getAsJsonArray();
                all.add(new Spot(a.get(0).getAsInt(), a.get(1).getAsString(), new BlockPos(a.get(2).getAsInt(), a.get(3).getAsInt(), a.get(4).getAsInt())));
            }
            return all;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ---- desenho

    private static void draw() {
        if (Solvers.on(Solver.SIMON)) Solvers.draw(Solver.SIMON, Devices::buttons);
        if (Solvers.on(Solver.TARGETS)) Solvers.draw(Solver.TARGETS, () -> {
            guess();
            for (BlockPos p : hit) Puzzle.frame(new AABB(p).inflate(0.01), Colors.DANGER);
        });
        if (Solvers.on(Solver.LIGHTS)) Solvers.draw(Solver.LIGHTS, Devices::lights);
        if (Solvers.on(Solver.ARROWS)) Solvers.draw(Solver.ARROWS, Devices::clicks);
        if (Solvers.on(Solver.SPOTS)) Solvers.draw(Solver.SPOTS, () -> { for (Spot s : left) spot(s); });
    }

    private static void buttons() {
        var level = Minecraft.getInstance().level;
        int i = 0;
        for (BlockPos lantern : simon) {
            BlockPos button = lantern.west();
            if (!level.getBlockState(button).is(Blocks.STONE_BUTTON)) break; // ainda está mostrando a sequência
            Puzzle.mark(button, i == 0 ? Colors.READY : Colors.WHITE, i == 0 ? t("agora", "now") : null);
            if (++i == 2) break;
        }
    }

    private static void lights() {
        for (BlockPos p : LEVERS) {
            BlockState state = Minecraft.getInstance().level.getBlockState(p);
            if (state.is(Blocks.LEVER) && !state.getValue(LeverBlock.POWERED)) Puzzle.frame(new AABB(p).deflate(0.15), Colors.READY);
        }
    }

    private static void clicks() {
        for (ItemFrame f : frames) {
            int row = row(f);
            int column = column(f);
            if (turns == null || !f.isAlive() || row < 0 || row > 4 || column < 0 || column > 4 || turns[row][column] < 0) continue;
            int clicks = (turns[row][column] + 8 - f.getRotation()) % 8;
            if (clicks > 0) Solvers.text(f.position().add(0.2, -0.1, 0), "" + clicks, Colors.READY);
        }
    }

    private static void spot(Spot s) {
        Puzzle.mark(s.pos, s.kind.equals("terminal") ? Colors.READY : s.kind.equals("lever") ? 0xFFD58A : Colors.MOON,
                switch (s.kind) {
                    case "lever" -> t("alavanca", "lever");
                    case "device" -> t("aparelho", "device");
                    default -> "terminal";
                });
    }
}
