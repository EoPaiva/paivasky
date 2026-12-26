package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.OreMath;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.inventory.SlotMarks;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Destaca o bloco que mais rende agora, do minério que o jogador está quebrando. Só marca o que ele vê e alcança; quem mira e quebra é ele. */
public final class BlockPicker {
    /** Um minério do jogo. Os tipos do mesmo minério quebram juntos. */
    private record Ore(int id, String name, double strength, boolean gem) { }

    private static final Map<Block, Ore> ORES = new HashMap<>();
    private static final int TITANIUM;
    private static final int MITHRIL;

    static {
        int id = 0;
        MITHRIL = ++id;
        put(MITHRIL, "Mithril", 500, false, Blocks.WOOL.gray(), Blocks.DYED_TERRACOTTA.cyan(), Blocks.DYED_TERRACOTTA.gray());
        put(MITHRIL, "Mithril", 800, false, Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE);
        put(MITHRIL, "Mithril", 1500, false, Blocks.WOOL.lightBlue());
        TITANIUM = ++id;
        put(TITANIUM, "Titanium", 2000, false, Blocks.POLISHED_DIORITE);
        put(++id, "Umber", 5600, false, Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA.brown(), Blocks.SMOOTH_RED_SANDSTONE);
        put(++id, "Tungsten", 5600, false, Blocks.INFESTED_COBBLESTONE, Blocks.CLAY, Blocks.COBBLESTONE, Blocks.COBBLESTONE_SLAB, Blocks.COBBLESTONE_STAIRS);
        put(++id, "Glacite", 6000, false, Blocks.PACKED_ICE);
        put(++id, "Coal", 600, false, Blocks.COAL_BLOCK);
        put(id, "Coal", 30, false, Blocks.COAL_ORE);
        put(++id, "Iron", 600, false, Blocks.IRON_BLOCK);
        put(id, "Iron", 30, false, Blocks.IRON_ORE);
        put(++id, "Gold", 600, false, Blocks.GOLD_BLOCK);
        put(id, "Gold", 30, false, Blocks.GOLD_ORE);
        put(++id, "Lapis", 600, false, Blocks.LAPIS_BLOCK);
        put(id, "Lapis", 30, false, Blocks.LAPIS_ORE);
        put(++id, "Redstone", 600, false, Blocks.REDSTONE_BLOCK);
        put(id, "Redstone", 30, false, Blocks.REDSTONE_ORE);
        put(++id, "Emerald", 600, false, Blocks.EMERALD_BLOCK);
        put(id, "Emerald", 30, false, Blocks.EMERALD_ORE);
        put(++id, "Diamond", 600, false, Blocks.DIAMOND_BLOCK);
        put(id, "Diamond", 30, false, Blocks.DIAMOND_ORE);
        put(++id, "Quartz", 600, false, Blocks.QUARTZ_BLOCK);
        put(id, "Quartz", 30, false, Blocks.NETHER_QUARTZ_ORE);
        put(++id, "Ruby", 2300, true, Blocks.STAINED_GLASS.red(), Blocks.STAINED_GLASS_PANE.red());
        put(++id, "Amber", 3000, true, Blocks.STAINED_GLASS.orange(), Blocks.STAINED_GLASS_PANE.orange());
        put(++id, "Sapphire", 3000, true, Blocks.STAINED_GLASS.lightBlue(), Blocks.STAINED_GLASS_PANE.lightBlue());
        put(++id, "Jade", 3000, true, Blocks.STAINED_GLASS.lime(), Blocks.STAINED_GLASS_PANE.lime());
        put(++id, "Amethyst", 3000, true, Blocks.STAINED_GLASS.purple(), Blocks.STAINED_GLASS_PANE.purple());
        put(++id, "Opal", 3000, true, Blocks.STAINED_GLASS.white(), Blocks.STAINED_GLASS_PANE.white());
        put(++id, "Topaz", 3800, true, Blocks.STAINED_GLASS.yellow(), Blocks.STAINED_GLASS_PANE.yellow());
        put(++id, "Jasper", 4800, true, Blocks.STAINED_GLASS.pink(), Blocks.STAINED_GLASS_PANE.pink());
        put(++id, "Onyx", 5200, true, Blocks.STAINED_GLASS.black(), Blocks.STAINED_GLASS_PANE.black());
        put(++id, "Peridot", 5200, true, Blocks.STAINED_GLASS.green(), Blocks.STAINED_GLASS_PANE.green());
        put(++id, "Citrine", 5200, true, Blocks.STAINED_GLASS.brown(), Blocks.STAINED_GLASS_PANE.brown());
        put(++id, "Aquamarine", 5200, true, Blocks.STAINED_GLASS.blue(), Blocks.STAINED_GLASS_PANE.blue());
    }

    private static final int EVERY = 5;
    /** Sem quebrar nada por este tempo, vale o minério que ele está olhando. */
    private static final long REMEMBERS = 30_000;
    /** Quantos blocos podem ser testados com raios por vez. */
    private static final int RAYS = 24;
    /** Só troca de bloco por um bem melhor, para a marca não ficar pulando. */
    private static final double BETTER = 1.2;
    /** Tiques em que os vizinhos ainda são da mesma batida. */
    private static final int TOGETHER = 2;
    private static final int ENOUGH = 10;
    private static final double GUESS_SPREAD = 100;
    private static final double GUESS_SPEED = 2000;
    private static final int LARGEST = 10;
    private static final int SIDE = 2 * LARGEST + 1;
    private static final Pattern MENU = Pattern.compile("Stats & Equipment|Your Equipment and Stats|Your Stats.*|Mining Stats.*");
    private static final String SAVED = "minerar.";

    public record Pick(BlockPos pos, double blocks, double perHour, List<BlockPos> with) { }

    private record Gone(BlockPos pos, Ore ore, int tick) { }

    private record Hit(Gone main, int free) { }

    private static final Ore[] grid = new Ore[SIDE * SIDE * SIDE];
    private static final byte[] open = new byte[grid.length];
    private static BlockPos middle = BlockPos.ZERO;
    private static Pick pick;
    private static ItemStack held = ItemStack.EMPTY;
    private static boolean tool;
    private static int ticks;
    private static BlockPos aimed;
    private static int aimedAt;
    private static int mining;
    private static long minedAt;
    private static final List<Gone> gone = new ArrayList<>();
    private static final List<Hit> hits = new ArrayList<>();
    private static final Rate rate = new Rate(20_000);
    /** Batidas e blocos a mais medidos: primeiro os minérios, depois as gemas. */
    private static final int[] struck = new int[2];
    private static final int[] taken = new int[2];

    private BlockPicker() { }

    private static void put(int id, String name, double strength, boolean gem, Block... blocks) { for (Block b : blocks) ORES.put(b, new Ore(id, name, strength, gem)); }

    static void register(Config c) {
        Hud.add(new Panel("melhorbloco", "Blocos por hora", "Blocks per hour", Stack.Side.LEFT, () -> c.bestBlock && c.bestBlockRate, BlockPicker::rows, () -> List.of(
                Row.of(t("Blocos por hora", "Blocks per hour"), "21,400", Colors.READY), Row.of(t("Por batida", "Per break"), "3.4"), Row.of("Mining Spread", "259"))));
        BlockChanges.listen(() -> c.bestBlock && MiningMore.mines(), BlockPicker::changed);
        SkyBlock.onRead(() -> { if (c.bestBlock && MiningMore.mines()) SkyBlock.tab().lines().forEach(BlockPicker::learn); });
        SkyBlock.onLeave(() -> {
            pick = null;
            aimed = null;
            mining = 0;
            gone.clear();
            hits.clear();
        });
        SlotMarks.add(title -> c.bestBlock && MENU.matcher(title).matches() ? slots -> {
            if (tool(Minecraft.getInstance().player.getMainHandItem())) for (Slot s : slots) if (!(s.container instanceof Inventory) && s.hasItem()) SkyBlockItem.lore(s.getItem()).forEach(BlockPicker::learn);
            return List.of();
        } : null);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            ticks++;
            if (!c.bestBlock || mc.player == null || !MiningMore.mines() || !tool(mc.player.getMainHandItem())) {
                pick = null;
                return;
            }
            aim(mc);
            count();
            if (ticks % EVERY == 0 || pick != null && ore(mc.level, pick.pos) == null) search(mc);
        });
        WorldDrawing.add(camera -> {
            Pick now = pick;
            if (now == null || !c.bestBlock) return;
            if (c.bestBlockNear) for (BlockPos p : now.with) Draw.visible(Kind.NEAR_ORE, new AABB(p).inflate(0.003), Colors.WHITE);
            Draw.visible(Kind.BEST_ORE, new AABB(now.pos).inflate(0.006), Colors.READY);
            if (PaivaPack.config().mark(Kind.BEST_ORE).name) Labels.add(Vec3.atCenterOf(now.pos), String.format(Locale.ROOT, "%.1f", now.blocks), Colors.READY, false);
        });
    }

    public static Pick pick() { return pick; }

    // ---- os atributos do jogador

    private static void learn(String line) {
        for (String name : new String[] {"Mining Spread", "Gemstone Spread", "Mining Speed"}) {
            double v = OreMath.stat(line, name);
            if (v > 0) Notes.book().set(SAVED + name, Math.round(v * 10));
        }
    }

    private static double saved(String name) { return Notes.book().get(SAVED + name) / 10.0; }

    /** O atributo lido; sem ele, o que as batidas mostraram. */
    public static double spread(boolean gem) {
        double read = saved(gem ? "Gemstone Spread" : "Mining Spread");
        int i = gem ? 1 : 0;
        return read > 0 ? read : struck[i] >= ENOUGH ? taken[i] * 100.0 / struck[i] : GUESS_SPREAD;
    }

    private static double speed() {
        double read = saved("Mining Speed");
        return read > 0 ? read : GUESS_SPEED;
    }

    private static boolean tool(ItemStack now) {
        if (now != held) {
            held = now;
            tool = SkyBlockItem.lore(now).stream().anyMatch(l -> l.strip().startsWith("Breaking Power"));
        }
        return tool;
    }

    // ---- o que ele quebrou

    private static Ore ore(Level level, BlockPos p) { return ORES.get(level.getBlockState(p).getBlock()); }

    private static void aim(Minecraft mc) {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK || !mc.options.keyAttack.isDown() || ore(mc.level, hit.getBlockPos()) == null) return;
        aimed = hit.getBlockPos().immutable();
        aimedAt = ticks;
    }

    /** O bloco que saiu do lugar ainda está na última leitura da pedra em volta. */
    private static void changed(BlockPos pos, BlockState state) {
        Ore was = at(pos.getX(), pos.getY(), pos.getZ());
        if (was == null || ORES.containsKey(state.getBlock())) return;
        Gone one = new Gone(pos, was, ticks);
        gone.add(one);
        if (!pos.equals(aimed) || ticks - aimedAt > EVERY) return;
        int free = 0;
        for (var ring : OreMath.rings(ROCK, pos.getX(), pos.getY(), pos.getZ(), Minecraft.getInstance().player.getY())) free += ring.size();
        hits.add(new Hit(one, free));
        aimed = null;
        mining = was.id;
        minedAt = System.currentTimeMillis();
    }

    private static void count() {
        while (!hits.isEmpty() && ticks - hits.getFirst().main.tick > TOGETHER) {
            Hit hit = hits.removeFirst();
            Gone m = hit.main;
            int extra = 0;
            for (Gone g : gone) {
                if (g != m && g.ore.id == m.ore.id && Math.abs(g.tick - m.tick) <= TOGETHER && Math.abs(g.pos.getY() - m.pos.getY()) <= 1
                        && Math.max(Math.abs(g.pos.getX() - m.pos.getX()), Math.abs(g.pos.getZ() - m.pos.getZ())) <= OreMath.RINGS) extra++;
            }
            if (extra > hit.free) continue; // uma habilidade, ou outra pessoa por perto
            rate.add(1 + extra, System.currentTimeMillis());
            // Sem vizinhos de sobra, a batida não mostra o atributo inteiro
            if (extra == hit.free) continue;
            int i = m.ore.gem ? 1 : 0;
            struck[i]++;
            taken[i] += extra;
        }
        if (hits.isEmpty()) gone.removeIf(g -> ticks - g.tick > 2 * TOGETHER);
    }

    // ---- a pedra em volta

    private static int index(int x, int y, int z) {
        int dx = x - middle.getX() + LARGEST, dy = y - middle.getY() + LARGEST, dz = z - middle.getZ() + LARGEST;
        return dx < 0 || dy < 0 || dz < 0 || dx >= SIDE || dy >= SIDE || dz >= SIDE ? -1 : (dx * SIDE + dy) * SIDE + dz;
    }

    private static Ore at(int x, int y, int z) {
        int i = index(x, y, z);
        return i < 0 ? null : grid[i];
    }

    private static final OreMath.Rock ROCK = new OreMath.Rock() {
        @Override
        public int ore(int x, int y, int z) {
            Ore o = at(x, y, z);
            return o == null ? 0 : o.id;
        }

        @Override
        public boolean open(int x, int y, int z) {
            int i = index(x, y, z);
            if (i < 0) return false;
            if (open[i] == 0) open[i] = (byte) (touchesAir(new BlockPos(x, y, z)) ? 1 : 2);
            return open[i] == 1;
        }
    };

    private static boolean touchesAir(BlockPos p) {
        Level level = Minecraft.getInstance().level;
        for (Direction d : Direction.values()) if (level.getBlockState(p.relative(d)).isAir()) return true;
        return false;
    }

    // ---- a escolha

    private static void search(Minecraft mc) {
        var player = mc.player;
        Vec3 eye = player.getEyePosition();
        double reach = player.blockInteractionRange();
        int near = Math.min(LARGEST, Mth.ceil(reach) + OreMath.RINGS);
        middle = BlockPos.containing(eye);
        java.util.Arrays.fill(grid, null);
        java.util.Arrays.fill(open, (byte) 0);
        for (BlockPos p : BlockPos.betweenClosed(middle.offset(-near, -near, -near), middle.offset(near, near, near))) {
            Ore o = ore(mc.level, p);
            if (o != null) grid[index(p.getX(), p.getY(), p.getZ())] = o;
        }
        int want = wanted(mc);
        pick = want == 0 ? null : best(mc, eye, reach, want);
    }

    private static int wanted(Minecraft mc) {
        if (mining != 0 && System.currentTimeMillis() - minedAt < REMEMBERS) return mining;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return pick == null ? 0 : ROCK.ore(pick.pos.getX(), pick.pos.getY(), pick.pos.getZ());
        Ore o = ore(mc.level, hit.getBlockPos());
        return o != null ? o.id : pick == null ? 0 : ROCK.ore(pick.pos.getX(), pick.pos.getY(), pick.pos.getZ());
    }

    private static Pick best(Minecraft mc, Vec3 eye, double reach, int want) {
        Vec3 look = mc.player.getLookAngle();
        double feet = mc.player.getY();
        boolean metal = want == MITHRIL || want == TITANIUM; // o titânio nasce no meio do mithril
        List<Pick> all = new ArrayList<>();
        List<Pick> titanium = new ArrayList<>();
        int far = Mth.ceil(reach);
        for (BlockPos p : BlockPos.betweenClosed(middle.offset(-far, -far, -far), middle.offset(far, far, far))) {
            Ore o = at(p.getX(), p.getY(), p.getZ());
            if (o == null || o.id != want && !(metal && (o.id == MITHRIL || o.id == TITANIUM)) || !ROCK.open(p.getX(), p.getY(), p.getZ()) || new AABB(p).distanceToSqr(eye) > reach * reach) continue;
            Pick one = weigh(p.immutable(), o, eye, look, feet);
            all.add(one);
            if (o.id == TITANIUM) titanium.add(one);
        }
        // Com uma comissão de titânio aberta, ele vem antes de tudo
        if (metal && !titanium.isEmpty() && SkyBlock.tab().commissions().stream().anyMatch(q -> q.progress() < 1 && q.name().contains("Titanium"))) {
            Pick first = seen(mc, eye, titanium);
            if (first != null) return first;
        }
        return seen(mc, eye, all);
    }

    private static Pick weigh(BlockPos p, Ore o, Vec3 eye, Vec3 look, double feet) {
        var rings = OreMath.rings(ROCK, p.getX(), p.getY(), p.getZ(), feet);
        int free = 0;
        for (var ring : rings) free += ring.size();
        double spread = spread(o.gem);
        double blocks = 1 + OreMath.extra(spread, free);
        double turn = Math.acos(Math.clamp(Vec3.atCenterOf(p).subtract(eye).normalize().dot(look), -1, 1));
        return new Pick(p, blocks, OreMath.perHour(blocks, OreMath.ticks(o.strength, speed()), turn), OreMath.likely(rings, spread).stream().map(n -> new BlockPos(n[0], n[1], n[2])).toList());
    }

    /** O melhor que ele consegue mirar daqui, ficando no de antes enquanto a diferença for pequena. */
    private static Pick seen(Minecraft mc, Vec3 eye, List<Pick> all) {
        all.sort(Comparator.comparingDouble(Pick::perHour).reversed());
        Pick before = pick == null ? null : all.stream().filter(p -> p.pos.equals(pick.pos)).findFirst().orElse(null);
        int rays = 0;
        for (Pick p : all) {
            if (before != null && p.perHour < before.perHour * BETTER && visible(mc, eye, before.pos)) return before;
            if (rays++ >= RAYS) return null;
            if (visible(mc, eye, p.pos)) return p;
        }
        return null;
    }

    /** Pelo formato de verdade: as gemas são quase sempre painéis finos, que não enchem o bloco. */
    private static boolean visible(Minecraft mc, Vec3 eye, BlockPos p) {
        var shape = mc.level.getBlockState(p).getShape(mc.level, p);
        if (shape.isEmpty()) return false;
        AABB b = shape.bounds().move(p);
        Vec3 c = b.getCenter();
        for (Direction d : Direction.values()) {
            Vec3 face = c.add(d.getStepX() * b.getXsize() / 2, d.getStepY() * b.getYsize() / 2, d.getStepZ() * b.getZsize() / 2);
            if ((eye.x - face.x) * d.getStepX() + (eye.y - face.y) * d.getStepY() + (eye.z - face.z) * d.getStepZ() > 0 && mc.level.getBlockState(p.relative(d)).isAir() && reaches(mc, eye, face, p)) return true;
        }
        Vec3 nearest = shape.closestPointTo(eye.subtract(p.getX(), p.getY(), p.getZ())).orElse(null);
        return nearest != null && reaches(mc, eye, nearest.add(p.getX(), p.getY(), p.getZ()), p);
    }

    private static boolean reaches(Minecraft mc, Vec3 eye, Vec3 at, BlockPos p) {
        Vec3 past = at.add(at.subtract(eye).normalize().scale(0.05));
        BlockHitResult hit = mc.level.clip(new ClipContext(eye, past, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(p);
    }

    // ---- painel

    private static List<Row> rows() {
        long now = System.currentTimeMillis();
        if (rate.idle(now) || !MiningMore.mines()) return List.of();
        List<Row> rows = new ArrayList<>();
        double hour = rate.steady(now);
        rows.add(Row.of(t("Blocos por hora", "Blocks per hour"), hour > 0 ? SkyTime.number(hour) : t("medindo", "measuring"), Colors.READY));
        Pick p = pick;
        if (p != null) rows.add(Row.of(t("O marcado quebra", "The marked one breaks"), String.format(Locale.ROOT, "%.1f", p.blocks)));
        Ore o = p == null ? null : at(p.pos.getX(), p.pos.getY(), p.pos.getZ());
        if (o != null) {
            String name = o.gem ? "Gemstone Spread" : "Mining Spread";
            rows.add(Row.of(name, saved(name) > 0 ? SkyTime.number(saved(name)) : struck[o.gem ? 1 : 0] >= ENOUGH ? "~" + SkyTime.number(spread(o.gem)) : t("abra /stats", "open /stats")));
        }
        return rows;
    }
}
