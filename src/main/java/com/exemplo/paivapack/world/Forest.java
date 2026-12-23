package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.ForestText;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.ItemCooldowns;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Cortar árvores: quanto falta, quantas toras a machadada pega, a sessão, o farol e as colmeias. */
public final class Forest {
    private static final Set<String> AXES = Set.of("JUNGLE_AXE", "TREECAPITATOR_AXE", "FIG_AXE", "FIGSTONE_AXE", "HELIX_CHOPPER",
            "ROOKIE_AXE", "PROMISING_AXE", "SWEET_AXE", "EFFICIENT_AXE");
    private static final Set<String> THROWN = Set.of("JUNGLE_AXE", "TREECAPITATOR_AXE", "FIG_AXE", "FIGSTONE_AXE", "HELIX_CHOPPER");
    private static final int THROW = 50;
    private static final long CUT_LIFE = 8_000;
    private static final long HIVE = 3_600_000;
    private static final long BEACON_REST = 540_000;

    private static ForestText.Tree tree;
    private static ForestText.Tree nextTree;
    private static double nextAway;
    private static final Rate trees = new Rate(120_000);
    private static final Rate whispers = new Rate(120_000);
    private static int gifts;
    private static ForestText.Cut cut;
    private static long cutAt;
    private static boolean cutting;
    private static long beaconAt;
    private static String rare = "";
    private static BlockPos aimed;
    private static int aimedMost;
    private static List<AABB> logs = List.of();
    private static long lookedAt;

    private Forest() { }

    static boolean galatea() { return SkyBlock.active() && (SkyBlock.area().equals("Moonglade Marsh") || SkyBlock.area().equals("Galatea")); }

    static boolean torrhus() { return SkyBlock.active() && SkyBlock.area().equals("Torrhus Canyon"); }

    static boolean safari() { return SkyBlock.active() && SkyBlock.area().endsWith("Safari"); }

    static boolean here() { return galatea() || torrhus() || SkyBlock.active() && SkyBlock.area().equals("The Park"); }

    private static String held() { return SkyBlockItem.id(Minecraft.getInstance().player.getMainHandItem()); }

    static void register(Config c) {
        Hud.add(new Panel("arvore", "Árvore", "Tree", Stack.Side.TOP, () -> c.treeProgress, Forest::treeRows, () -> List.of(
                Row.bar("Fig", "64%", Colors.WHITE, 0.64), Row.of(t("Toras no golpe", "Logs per swing"), "18"))));
        Hud.add(new Panel("floresta", "Floresta", "Foraging", Stack.Side.RIGHT, () -> c.forestPanel, Forest::sessionRows, () -> List.of(
                Row.big(t("árvores por hora", "trees per hour"), "212", Colors.WHITE), Row.of(t("Árvores", "Trees"), "87.4"), Row.of("Whispers", "14.2k"))));
        SkyBlock.onLeave(() -> {
            tree = nextTree = null;
            cut = null;
            cutting = false;
            aimed = null;
            logs = List.of();
        });
        Entities.watch(() -> c.treeProgress && (galatea() || torrhus()), () -> {
            nextTree = null;
            nextAway = Double.MAX_VALUE;
        }, e -> {
            if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
            double away = e.distanceToSqr(Minecraft.getInstance().player);
            ForestText.Tree t = away < nextAway ? ForestText.tree(e.getCustomName().getString()) : null;
            if (t == null) return;
            nextTree = t;
            nextAway = away;
        }, () -> tree = nextTree);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && SkyBlock.active()) heard(c, message);
        });
        SkyBlock.onRead(() -> timers(c));
        WorldDrawing.add(camera -> { if (c.sweepLogs) sweep(); });
        Plants.register(c);
        ForestPuzzles.register(c);
        Hunting.register(c);
    }

    private static void heard(Config c, Component message) {
        String text = message.getString();
        if (text.contains("Sweep Details: ")) cutting = true;
        else if (cutting) {
            ForestText.Cut now = ForestText.cut(text);
            if (now == null) cutting = false;
            else {
                cut = now;
                cutAt = System.currentTimeMillis();
            }
        }
        if (text.startsWith("You stick your hand into the honeyhive")) {
            Notes.book().set("forest.hive", System.currentTimeMillis() + HIVE);
            return;
        }
        if (!here()) return;
        long now = System.currentTimeMillis();
        if (c.treeProgress && ForestText.felled(text)) Alerts.quiet(t("Árvore inteira cortada", "Whole tree felled"));
        String phantom = ForestText.phantom(text);
        if (phantom != null && c.forestPanel) Alerts.show(phantom + t(" caiu da árvore", " fell from the tree"), Colors.MYTHIC);
        if (text.startsWith("QUEEN BEE!") && c.forestPlants) Alerts.show(t("A colmeia encheu de novo", "The Honeyhive refilled"), 0xFFD58A);
        ForestText.Gift gift = ForestText.gift(text);
        if (gift != null) {
            gifts++;
            trees.add(gift.part(), now);
        }
        if (text.contains(" rewards gained!")) whispers.add(ForestText.whispers(hover(message)), now);
        String prize = gifts > 0 && text.startsWith("  ") ? ForestText.rare(text) : null;
        if (prize != null) rare = prize;
    }

    private static String hover(Component message) {
        StringBuilder all = new StringBuilder();
        for (Component part : message.toFlatList()) if (part.getStyle().getHoverEvent() instanceof HoverEvent.ShowText show && all.isEmpty()) all.append(show.value().getString());
        return all.toString();
    }

    private static void timers(Config c) {
        long now = System.currentTimeMillis();
        if (c.beacon && now - beaconAt > BEACON_REST && SkyBlock.tab().section("Moonglade Beacon").stream().anyMatch(l -> l.strip().equals("Cooldown: AVAILABLE"))) {
            beaconAt = now;
            Alerts.show(t("Farol pronto", "Beacon ready"), Colors.READY);
        }
        long hive = c.forestPlants ? Notes.book().get("forest.hive") : 0;
        if (hive > 0 && now > hive) {
            Notes.book().remove("forest.hive");
            Alerts.show(t("As colmeias do Torrhus encheram", "Torrhus Honeyhives are full"), 0xFFD58A);
        }
    }

    // ---- o golpe

    private static String kind(BlockState s) {
        if (galatea()) return s.is(Blocks.STRIPPED_SPRUCE_LOG) || s.is(Blocks.STRIPPED_SPRUCE_WOOD) ? "Fig" : s.is(Blocks.MANGROVE_LOG) || s.is(Blocks.MANGROVE_WOOD) ? "Mangrove" : null;
        if (torrhus()) return s.is(Blocks.STRIPPED_BIRCH_LOG) || s.is(Blocks.STRIPPED_BIRCH_WOOD) || s.is(Blocks.STRIPPED_MANGROVE_LOG) || s.is(Blocks.STRIPPED_MANGROVE_WOOD) ? "Helix" : null;
        return s.is(BlockTags.LOGS) ? "" : null;
    }

    /** As toras que o próximo golpe pega; de longe, as da machadada arremessada, que corta metade. */
    private static void sweep() {
        Minecraft mc = Minecraft.getInstance();
        if (!here() && !(SkyBlock.active() && SkyBlock.area().equals("Hub")) || !AXES.contains(held())) {
            logs = List.of();
            aimed = null;
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lookedAt > 50) {
            lookedAt = now;
            BlockPos hit = mc.hitResult instanceof BlockHitResult b && !mc.level.getBlockState(b.getBlockPos()).isAir() ? b.getBlockPos() : null;
            boolean thrown = hit == null && THROWN.contains(held()) && !ItemCooldowns.waiting(mc.player.getMainHandItem());
            if (thrown) hit = thrown(mc);
            BlockState state = hit == null ? null : mc.level.getBlockState(hit);
            String kind = state == null ? null : kind(state);
            int most = kind == null ? 0 : ForestText.logs(kind, ForestText.sweep(SkyBlock.tab().lines())) / (thrown ? 2 : 1);
            if (most == 0) {
                aimed = null;
                logs = List.of();
            } else if (!hit.equals(aimed) || most != aimedMost) {
                aimed = hit.immutable();
                aimedMost = most;
                logs = connected(mc.level, aimed, most);
            }
        }
        for (AABB b : logs) Draw.visible(b, Colors.READY);
    }

    private static boolean birch(BlockState s) { return s.is(Blocks.STRIPPED_BIRCH_LOG) || s.is(Blocks.STRIPPED_BIRCH_WOOD); }

    private static List<AABB> connected(Level level, BlockPos start, int most) {
        // As árvores Helix têm duas madeiras, e o golpe só pega uma
        boolean birch = birch(level.getBlockState(start));
        List<AABB> all = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(List.of(start));
        Queue<BlockPos> next = new ArrayDeque<>(seen);
        while (!next.isEmpty() && all.size() < most) {
            BlockPos at = next.poll();
            all.add(new AABB(at).inflate(0.005));
            for (BlockPos near : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                BlockState s = level.getBlockState(near);
                if (seen.contains(near) || kind(s) == null || torrhus() && birch(s) != birch) continue;
                seen.add(near.immutable());
                next.add(near.immutable());
            }
        }
        return all;
    }

    /** Onde o machado arremessado bate. Curva medida pelo Skyblocker (LGPL). */
    private static BlockPos thrown(Minecraft mc) {
        Vec3 from = mc.player.getEyePosition();
        Vec3 look = mc.player.getViewVector(1);
        double a = Math.abs(mc.player.getXRot() / 90);
        double fall = (1 - a) * (2.65 + 2.51827 * a - 2.43475 * a * a + 1.22748 * a * a * a) / 1000;
        for (int i = 0; i < THROW; i++) {
            BlockPos at = BlockPos.containing(from.add(look.scale(i)).subtract(0, fall * i * i, 0));
            if (kind(mc.level.getBlockState(at)) != null) return at;
        }
        return null;
    }

    static int marked() { return logs.size(); }

    // ---- som e limpeza da vista

    static boolean mutes(String sound) {
        if (sound.startsWith("entity.phantom.")) return galatea() || torrhus() || safari();
        // A máquina de fusão solta fogos no volume máximo
        if (sound.startsWith("entity.firework_rocket.")) return Minecraft.getInstance().gui.screen() instanceof ContainerScreen s && s.getTitle().getString().contains("Fusion");
        return sound.equals("entity.creaking.death") && (galatea() || torrhus());
    }

    /** Pedaços da árvore que voam ao ser cortada. */
    public static boolean flying(Entity e) {
        if (!(e instanceof Display.BlockDisplay d) || !galatea() && !torrhus() || d.blockRenderState() == null) return false;
        BlockState s = d.blockRenderState().blockState();
        return s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES);
    }

    // ---- painéis

    private static List<Row> treeRows() {
        List<Row> rows = new ArrayList<>();
        if (tree != null) rows.add(Row.bar(tree.name(), tree.percent() + "%", Colors.WHITE, tree.percent() / 100.0));
        if (cut != null && System.currentTimeMillis() - cutAt < CUT_LIFE) {
            rows.add(Row.of(t("Toras no golpe", "Logs per swing"), String.format(Locale.ROOT, "%.1f", cut.logs()), cut.tip().isEmpty() ? Colors.WHITE : Colors.DANGER));
            if (cut.tip().contains("trunk") || cut.tip().contains("branches")) {
                rows.add(Row.text(cut.tip().contains("branches") ? t("Corte os galhos e o tronco primeiro", "Cut branches and trunk first") : t("Corte o tronco primeiro", "Cut the trunk first"), Colors.DANGER));
            }
        }
        return rows;
    }

    private static List<Row> sessionRows() {
        if (gifts == 0 || !here()) return List.of();
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        if (trees.steady(now) > 0) rows.add(Row.big(t("árvores por hora", "trees per hour"), String.format(Locale.ROOT, "%.0f", trees.steady(now)), Colors.WHITE));
        rows.add(Row.of(t("Árvores", "Trees"), String.format(Locale.ROOT, "%.1f", trees.total())));
        if (whispers.total() > 0) {
            rows.add(Row.of("Whispers", SkyTime.number(whispers.total())));
            if (whispers.steady(now) > 0) rows.add(Row.of(t("Whispers por hora", "Whispers per hour"), SkyTime.number(whispers.steady(now))));
        }
        if (!rare.isEmpty()) rows.add(Row.text(rare, 0xFFD58A));
        return rows;
    }
}
