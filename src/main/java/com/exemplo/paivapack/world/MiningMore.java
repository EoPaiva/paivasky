package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.Kings;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.MiningText;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Rate;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.core.TabInfo;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.MenuNotes;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Reis, Pickobulus, Flowstate, sorte do Mineshaft, prêmios do Nucleus e mobs das comissões. */
public final class MiningMore {
    private static final Vec3 THRONE = new Vec3(129.6, 196.5, 194.1);
    private static final int REACH = 20;
    /** O que a explosão alcança para cada lado do ponto atingido. */
    private static final int SIZE = 4;
    private static final int DRAWN = 90;
    private static final int STREAK = 200;
    private static final long STREAK_LIFE = 10_000;
    private static final long HIT_LIFE = 600;
    private static final int GOLD = 0xFFD58A;
    private static final int BLUE = 0xB9E4FF;
    private static final Pattern PITY = Pattern.compile("Glacite Mineshafts: ([\\d,]+)/([\\d,]+)");
    /** Parte do nome da comissão e do nome em cima do mob. */
    private static final String[][] MOBS = {{"Goblin Slayer", "Goblin", "Weakling"}, {"Star Sentry Puncher", "Crystal Sentry"}, {"Glacite Walker Slayer", "Ice Walker", "Glacite Walker"},
            {"Golden Goblin", "Golden Goblin"}, {"Treasure Hoarder", "Treasure Hoarder", "Treasuer Hunter"}, {"Automaton", "Automaton"}, {"Team Treasurite", "Team Treasurite"},
            {"Yog", "Yog"}, {"Thyst", "Thyst"}, {"Sludge", "Sludge"}};

    private static ItemStack held = ItemStack.EMPTY;
    private static boolean bomb;
    private static int flow;
    private static List<AABB> blast = List.of();
    private static Map<String, Integer> drops = Map.of();
    private static BlockPos blastAt;

    private static BlockPos hit;
    private static long hitAt;
    private static int streak;
    private static long streakAt;
    private static Vec3 spot;
    private static long spotAt;

    private static final Rate runs = new Rate(1_800_000);
    private static final Map<String, Integer> loot = new LinkedHashMap<>();
    private static double profit;
    private static boolean looting;
    private static int pity = -1;
    private static final List<Entity> mobs = new ArrayList<>();
    private static List<String> names = List.of();

    private MiningMore() { }

    static void register(Config c) {
        Hud.add(new Panel("pickobulus", "Pickobulus", "Pickobulus", Stack.Side.TOP, () -> c.pickobulus, () -> drops.entrySet().stream()
                .map(e -> Row.of(e.getKey(), "" + e.getValue())).toList(), () -> List.of(Row.of("Titanium", "6"), Row.of("Mithril", "41"))));
        Hud.add(new Panel("flowstate", "Flowstate", "Flowstate", Stack.Side.TOP, () -> c.flowstate, MiningMore::flowRows, () -> List.of(
                Row.bar("Flowstate", "134", Colors.READY, 0.67))));
        Hud.add(new Panel("portal", "Portal do Mineshaft", "Mineshaft portal", Stack.Side.LEFT, () -> c.shaftPity, MiningMore::pityRows, () -> List.of(
                Row.bar(t("Garantido em", "Guaranteed at"), "842 / 2000", Colors.WHITE, 0.42))));
        Hud.add(new Panel("nucleus", "Crystal Nucleus", "Crystal Nucleus", Stack.Side.LEFT, () -> c.nucleusLoot, MiningMore::nucleusRows, () -> List.of(
                Row.of(t("Vezes", "Runs"), "4"), Row.of(t("Valor por vez", "Worth per run"), "2.8M", GOLD))));
        Hud.add(new Panel("rei", "Rei que falta", "King to meet", Stack.Side.LEFT, () -> c.kings, MiningMore::kingRows, () -> List.of(
                Row.of("Thormyr", t("agora", "now"), Colors.READY))));
        SkyBlock.onLeave(() -> {
            blast = List.of();
            drops = Map.of();
            blastAt = null;
            streak = 0;
            mobs.clear();
            names = List.of();
            looting = false;
            pity = -1;
        });
        SkyBlock.onRead(() -> read(c));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && SkyBlock.active()) chat(c, Texts.plain(message)); });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            hit = pos.immutable();
            hitAt = System.currentTimeMillis();
            return InteractionResult.PASS;
        });
        BlockChanges.listen(() -> c.flowstate && flow > 0, (pos, now) -> broken(pos));
        Particles.listen(p -> {
            if (!c.precision || !mines() || !(Minecraft.getInstance().hitResult instanceof BlockHitResult at) || !Minecraft.getInstance().options.keyAttack.isDown()) return;
            var type = p.getParticle().getType();
            if (type != ParticleTypes.CRIT && type != ParticleTypes.HAPPY_VILLAGER) return;
            Vec3 where = new Vec3(p.getX(), p.getY(), p.getZ());
            if (new AABB(at.getBlockPos()).inflate(0.2).contains(where)) {
                spot = where;
                spotAt = System.currentTimeMillis();
            }
        });
        Entities.watch(() -> c.miningMobs && !names.isEmpty(), mobs::clear, e -> {
            if (!(e instanceof ArmorStand) || !e.hasCustomName()) return;
            String name = Texts.plain(e.getCustomName());
            if (names.stream().noneMatch(name::contains)) return;
            Entity mob = StarredMobs.under(e);
            if (mob != null && Entities.visible(mob)) mobs.add(mob);
        });
        WorldDrawing.add(camera -> {
            if (c.pickobulus) aim();
            for (AABB box : blast) Draw.visible(Kind.MINE_PLACE, box, BLUE);
            if (c.miningMobs) for (Entity e : mobs) if (e.isAlive()) Draw.visible(Kind.MINE_PLACE, Entities.box(e).inflate(0.05), Colors.READY);
            if (spot != null && c.precision) {
                if (System.currentTimeMillis() - spotAt > HIT_LIFE) spot = null;
                else Draw.visible(Kind.MINE_PLACE, AABB.ofSize(spot, 0.12, 0.12, 0.12), GOLD);
            }
        });
    }

    static boolean mines() {
        String area = SkyBlock.area();
        return SkyBlock.active() && (area.equals("Dwarven Mines") || area.equals("Crystal Hollows") || area.equals("Mineshaft"));
    }

    static boolean glacite() {
        return SkyBlock.area().equals("Mineshaft") || SkyBlock.board().stream().anyMatch(l -> l.contains("Glacite Tunnels") || l.contains("Great Glacite Lake") || l.contains("Dwarven Base Camp"));
    }

    // ---- leitura, duas vezes por segundo

    private static void read(Config c) {
        ItemStack now = Minecraft.getInstance().player.getMainHandItem();
        if (now != held) {
            held = now;
            bomb = SkyBlockItem.lore(now).stream().anyMatch(l -> l.contains("Ability: Pickobulus"));
            flow = SkyBlockItem.tag(now).getCompoundOrEmpty("enchantments").getIntOr("ultimate_flowstate", 0);
            BlockChanges.check();
        }
        if (!mines()) return;
        if (c.shaftPity) {
            pity = -1;
            for (String line : SkyBlock.tab().lines()) {
                Matcher m = PITY.matcher(line.strip());
                if (m.matches()) pity = Digits.whole(m.group(1));
            }
        }
        if (c.miningMobs) names = wanted();
        if (c.kings && Minecraft.getInstance().gui.screen() instanceof ContainerScreen chest && Texts.plain(chest.getTitle()).equals("Commissions")
                && Minecraft.getInstance().player.position().distanceTo(THRONE) < 10) {
            Notes.book().set("kings", Notes.book().get("kings") | 1L << Kings.now(System.currentTimeMillis()));
        }
    }

    private static List<String> wanted() {
        List<String> all = new ArrayList<>();
        for (TabInfo.Commission commission : SkyBlock.tab().commissions()) {
            if (commission.done()) continue;
            for (String[] mob : MOBS) if (commission.name().contains(mob[0])) all.addAll(List.of(mob).subList(1, mob.length));
        }
        return all;
    }

    private static void chat(Config c, String raw) {
        String text = raw.strip();
        long now = System.currentTimeMillis();
        if (c.miningAlerts && text.startsWith("[NPC] Don Expresso: I DON'T FEEL SO GOOD") && has("MITHRIL_GOURMAND")) {
            Alerts.show(t("Leve o Mithril Gourmand ao Don Expresso", "Bring Don Expresso the Mithril Gourmand"), GOLD);
        }
        if (text.startsWith("You have received a King Talisman")) Notes.book().set("kings", 127);
        if (c.shaftPity && text.startsWith("WOW! You found a Glacite Mineshaft portal!")) {
            if (pity > 0) {
                long times = Notes.book().add("shaft.times", 1);
                long sum = Notes.book().add("shaft.sum", pity);
                Offer.say(t("Portal com ", "Portal at ") + pity + t(" de 2000. Sua média é ", " of 2000. Your average is ") + sum / times + ".", Colors.MOON);
            }
            Notes.book().set("shaft.at", now);
        }
        if (!c.nucleusLoot) return;
        if (raw.startsWith("  ") && text.startsWith("CRYSTAL NUCLEUS LOOT BUNDLE")) {
            looting = true;
            runs.add(1, now);
        } else if (looting && text.startsWith("▬")) {
            looting = false;
        } else if (looting) {
            Map.Entry<String, Integer> item = MiningText.loot(raw);
            if (item == null) return;
            loot.merge(item.getKey(), item.getValue(), Integer::sum);
            profit += MenuNotes.named(item.getKey()) * item.getValue();
        }
    }

    private static boolean has(String id) {
        for (ItemStack item : Minecraft.getInstance().player.getInventory().getNonEquipmentItems()) if (SkyBlockItem.id(item).equals(id)) return true;
        return false;
    }

    // ---- painéis

    private static List<Row> kingRows() {
        long seen = Notes.book().get("kings");
        if (!SkyBlock.active() || !SkyBlock.area().equals("Dwarven Mines") || glacite()) return List.of();
        long now = System.currentTimeMillis();
        long left = Kings.next(now, seen);
        if (left < 0) return List.of();
        return List.of(left == 0 ? Row.of(Kings.name(now), t("agora", "now"), Colors.READY) : Row.of(Kings.name(now + left), SkyTime.clock(left)),
                Row.of(t("Já falou com", "Talked to"), Long.bitCount(seen) + "/7"));
    }

    private static List<Row> pityRows() {
        if (pity < 0 || !mines() || !glacite() || SkyBlock.area().equals("Mineshaft")) return List.of();
        List<Row> rows = new ArrayList<>(List.of(Row.bar(t("Garantido em", "Guaranteed at"), pity + " / 2000", Colors.WHITE, pity / 2000.0)));
        long at = Notes.book().get("shaft.at");
        if (at > 0) rows.add(Row.of(t("Último portal", "Last portal"), SkyTime.clock(System.currentTimeMillis() - at)));
        return rows;
    }

    private static List<Row> nucleusRows() {
        if (runs.idle(System.currentTimeMillis()) || !Mining.inHollows()) return List.of();
        List<Row> rows = new ArrayList<>(List.of(Row.of(t("Vezes", "Runs"), "" + (int) runs.total())));
        if (profit > 0) rows.add(Row.of(t("Valor por vez", "Worth per run"), Prices.format(profit / runs.total()), GOLD));
        loot.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(4)
                .forEach(e -> rows.add(Row.of(e.getKey(), SkyTime.number(e.getValue()))));
        return rows;
    }

    // ---- Flowstate

    private static void broken(BlockPos pos) {
        long now = System.currentTimeMillis();
        if (!pos.equals(hit) || now - hitAt > HIT_LIFE && !Minecraft.getInstance().options.keyAttack.isDown()) return;
        hit = null;
        streak = now - streakAt > STREAK_LIFE ? 1 : Math.min(STREAK, streak + 1);
        streakAt = now;
    }

    private static List<Row> flowRows() {
        long left = STREAK_LIFE - (System.currentTimeMillis() - streakAt);
        if (flow == 0 || streak == 0 || left <= 0) return List.of();
        return List.of(Row.bar(t("Seguidos", "Streak"), "" + streak, streak == STREAK ? Colors.READY : Colors.WHITE, streak / (double) STREAK),
                Row.of("Mining Speed", "+" + streak * flow), Row.of(t("Zera em", "Resets in"), SkyTime.clock(left + 999), left < 3000 ? Colors.DANGER : Colors.WHITE));
    }

    // ---- Pickobulus

    /** O que a explosão pegaria se fosse jogada agora. Só refaz quando a mira muda de bloco. */
    private static void aim() {
        Minecraft mc = Minecraft.getInstance();
        BlockPos now = null;
        if (bomb && mines() && SkyBlock.tab().lines().stream().noneMatch(l -> l.contains("Pickobulus: ") && !l.contains("Available"))) {
            Vec3 eye = mc.player.getEyePosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
            BlockHitResult at = mc.level.clip(new ClipContext(eye, eye.add(mc.player.getLookAngle().scale(REACH)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
            if (at.getType() == HitResult.Type.BLOCK) now = at.getBlockPos();
        }
        if (now == null ? blastAt == null : now.equals(blastAt)) return;
        blastAt = now;
        blast = List.of();
        drops = Map.of();
        if (now != null) blow(mc.level, now);
    }

    private static void blow(Level level, BlockPos at) {
        Map<String, Integer> found = new LinkedHashMap<>();
        List<AABB> boxes = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(1 - SIZE, 1 - SIZE, 1 - SIZE), at.offset(SIZE - 2, SIZE - 2, SIZE - 2))) {
            String kind = ore(level.getBlockState(p));
            if (kind == null || !open(level, p)) continue;
            found.merge(kind, 1, Integer::sum);
            if (boxes.size() < DRAWN) boxes.add(new AABB(p).inflate(0.004));
        }
        drops = found;
        blast = boxes;
    }

    private static boolean open(Level level, BlockPos p) {
        for (Direction d : Direction.values()) if (level.getBlockState(p.relative(d)).isAir()) return true;
        return false;
    }

    /** O que sai deste bloco, ou nulo se a explosão não o quebra. */
    private static String ore(BlockState s) {
        if (s.is(Blocks.PRISMARINE) || s.is(Blocks.PRISMARINE_BRICKS) || s.is(Blocks.DARK_PRISMARINE) || s.is(Blocks.WOOL.lightBlue())
                || s.is(Blocks.WOOL.gray()) || s.is(Blocks.DYED_TERRACOTTA.cyan())) return "Mithril";
        if (s.is(Blocks.POLISHED_DIORITE)) return "Titanium";
        if (Blocks.STAINED_GLASS.asList().contains(s.getBlock())) return t("Pedras preciosas", "Gemstones");
        if (s.is(Blocks.PACKED_ICE)) return "Glacite";
        if (s.is(Blocks.DYED_TERRACOTTA.brown()) || s.is(Blocks.TERRACOTTA) || s.is(Blocks.SMOOTH_RED_SANDSTONE)) return "Umber";
        if (s.is(Blocks.INFESTED_COBBLESTONE) || s.is(Blocks.CLAY)) return "Tungsten";
        if (s.is(Blocks.STONE) || s.is(Blocks.INFESTED_STONE) || s.is(Blocks.COBBLESTONE)) return t("Pedra", "Hard Stone");
        return null;
    }
}
