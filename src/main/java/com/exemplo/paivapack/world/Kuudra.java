package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.KuudraRun;
import com.exemplo.paivapack.core.KuudraRun.Spot;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.RunLog;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A luta do Kuudra: suprimentos à vista, onde entregar, pérolas, balista, chão perigoso e veneno de flecha. */
public final class Kuudra {
    private static final int POISON = 32;
    private static final int LAVA = 67;

    private static final List<BlockPos> supplies = new ArrayList<>();
    private static final List<BlockPos> builds = new ArrayList<>();
    private static CombatText.Kuudra phase = CombatText.Kuudra.NONE;
    private static int danger;
    private static final double PEARL_RANGE = 12;
    private static final KuudraRun run = new KuudraRun();
    private static String last;
    private static final Set<Spot> delivered = EnumSet.noneOf(Spot.class);

    private Kuudra() { }

    /** O tier da luta em que o jogador está, como "K5"; nulo fora dela. */
    public static String floor() {
        if (!here()) return null;
        int tier = KuudraRun.tier(SkyBlock.board());
        if (tier > 0) last = "K" + tier;
        return last;
    }

    static boolean here() { return SkyBlock.active() && SkyBlock.area().startsWith("Kuudra"); }

    static void register() {
        SkyBlock.onLeave(() -> {
            phase = CombatText.Kuudra.NONE;
            supplies.clear();
            builds.clear();
            danger = 0;
            run.leave();
            last = null;
            delivered.clear();
        });
        Config c = PaivaPack.config();
        Hud.add(new Panel("kuudra", "Kuudra", "Kuudra", Stack.Side.LEFT, () -> c.kuudraBuild, Kuudra::rows, () -> List.of(
                Row.bar(t("Balista", "Ballista"), "64%", Colors.WHITE, 0.64), Row.of(t("Montando", "Building"), "3"), Row.of("Fresh Ana", "7s", Colors.READY))));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay && here()) hear(c, Texts.plain(message)); });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !here()) return;
            CombatText.Kuudra next = CombatText.kuudra(Texts.plain(message).replaceAll("§.", ""));
            if (next == null) return;
            phase = next;
            if (phase == CombatText.Kuudra.FIGHT && PaivaPack.config().kuudra) poison();
        });
        Entities.watch(() -> (c.kuudra || c.kuudraBuild || c.kuudraSpots) && here(), () -> {
            supplies.clear();
            builds.clear();
            if (c.kuudra) ground();
        }, Kuudra::look);
        WorldDrawing.add(camera -> {
            if (!PaivaPack.config().kuudra || !here()) return;
            String name = phase == CombatText.Kuudra.FIGHT ? t("Combustível", "Fuel") : t("Suprimento", "Supply");
            for (BlockPos p : supplies) Draw.place(Kind.KUUDRA, p, 0xFFD58A, name);
            for (BlockPos p : builds) Draw.place(Kind.KUUDRA, p, Colors.READY, t("Montar", "Build"));
        });
        WorldDrawing.add(camera -> {
            if (!c.kuudraSpots || !here() || run.phase() != KuudraRun.Phase.SUPPLIES) return;
            for (Spot s : Spot.values()) {
                if (s.drop != null && !delivered.contains(s)) Draw.place(Kind.KUUDRA, at(s.drop), run.missing() == s ? Colors.READY : 0xFFD58A, s.title);
            }
            pearls();
        });
    }

    private static BlockPos at(int[] p) { return new BlockPos(p[0], p[1], p[2]); }

    /** Só a posição mais perto do jogador, para a tela não encher de marcas. */
    private static void pearls() {
        BlockPos me = Minecraft.getInstance().player.blockPosition();
        KuudraRun.Pearl best = null;
        double near = PEARL_RANGE * PEARL_RANGE;
        for (KuudraRun.Pearl p : KuudraRun.PEARLS) {
            for (int[] s : p.stand()) {
                double far = me.distSqr(at(s));
                if (far >= near) continue;
                near = far;
                best = p;
            }
        }
        if (best == null) return;
        for (int[] s : best.stand()) Draw.faint(Kind.KUUDRA, at(s), Colors.MOON);
        for (int[] s : run.aims(best)) Draw.place(Kind.KUUDRA, at(s), Colors.MOON, t("Pérola", "Pearl"));
    }

    private static void hear(Config c, String text) {
        Minecraft mc = Minecraft.getInstance();
        Spot before = run.missing();
        boolean over = run.phase() == KuudraRun.Phase.DOWN;
        KuudraRun.Supply one = run.hear(text, mc.getUser().getName(), mc.player.getX(), mc.player.getZ(), System.currentTimeMillis());
        String floor = floor();
        RunLog.Run done = over || floor == null ? null : run.finished(floor);
        if (done != null && c.kuudraRuns) RunCoach.kuudra(done);
        if (c.kuudraBuild && one != null && one.took() > 0) Offer.say(one.name() + t(" entregou em ", " delivered in ") + SkyTime.clock(one.took()) + "  " + one.done() + "/" + one.all(), Colors.DIM);
        if (!c.kuudraMissing) return;
        if (KuudraRun.boxes(text)) {
            List<double[]> found = new ArrayList<>();
            for (Entity e : mc.level.entitiesForRendering()) if (e instanceof Giant && e.getY() < LAVA) found.add(new double[] {e.getX(), e.getZ()});
            Spot no = run.check(found);
            // Sem a marca: os mods do grupo leem esta frase palavra por palavra
            if (no != null) Offer.line(t("Não veio caixa em ", "No supply at ") + no.title + ". ", t("[Avisar o grupo]", "[Tell the party]"), "pc No " + no.title + "!");
        }
        if (run.missing() != before && run.plan() != null) Alerts.show(run.plan(), 0xFFD58A);
    }

    private static List<Row> rows() {
        if (!here()) return List.of();
        long now = System.currentTimeMillis();
        List<Row> rows = new ArrayList<>();
        if (run.phase() == KuudraRun.Phase.SUPPLIES) rows.add(Row.of(t("Suprimentos", "Supplies"), delivered.size() + "/6  " + SkyTime.clock(run.time(now))));
        if (run.phase() != KuudraRun.Phase.BUILD) return rows;
        int color = run.percent() >= 75 ? Colors.READY : run.percent() >= 50 ? 0xFFD58A : Colors.WHITE;
        rows.add(Row.bar(t("Balista", "Ballista"), run.percent() + "%", color, run.percent() / 100.0));
        rows.add(Row.of(t("Montando", "Building"), "" + run.builders(), run.builders() >= 3 ? Colors.READY : Colors.DANGER));
        for (Map.Entry<String, Long> e : run.fresh(now).entrySet()) rows.add(Row.of("Fresh " + e.getKey(), e.getValue() / 1000 + 1 + "s", Colors.READY));
        return rows;
    }

    private static void look(Entity e) {
        if (e instanceof Giant && e.getY() < LAVA) {
            // O gigante invisível segura a caixa na mão, um pouco para o lado
            double turn = Math.toRadians(e.getYRot() + 115);
            Vec3 box = new Vec3(e.getX() + 4.5 * Math.cos(turn), 75.5, e.getZ() + 4.5 * Math.sin(turn));
            if (sees(box)) supplies.add(BlockPos.containing(box));
        } else if (e instanceof ArmorStand && e.hasCustomName()) {
            String sign = Texts.plain(e.getCustomName());
            if (sign.contains("SNEAK + PUNCH")) builds.add(e.blockPosition());
            else if (sign.contains("SUPPLIES RECEIVED")) {
                Spot done = KuudraRun.received(e.getX(), e.getZ());
                if (done != null) delivered.add(done);
            } else if (run.build(sign, KuudraRun.tier(SkyBlock.board())) && PaivaPack.config().kuudraBuild) {
                Alerts.show(t("Vá atordoar o Kuudra", "Go stun Kuudra"), Colors.READY);
            }
        }
    }

    private static boolean sees(Vec3 to) {
        Minecraft mc = Minecraft.getInstance();
        return mc.level.clip(new ClipContext(mc.player.getEyePosition(), to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player))
                .getType() == HitResult.Type.MISS;
    }

    /** O chão muda de verde a vermelho antes de o Kuudra bater ali. */
    private static void ground() {
        Minecraft mc = Minecraft.getInstance();
        int now = 0;
        for (int i = 1; i <= 5 && now == 0; i++) now = level(mc.level.getBlockState(mc.player.blockPosition().below(i)).getBlock());
        if (now >= 3 && now > danger) Alerts.show(t("Saia daí", "Get out of there"), now >= 4 ? Colors.DANGER : 0xFFD58A);
        danger = now;
    }

    private static int level(Block b) {
        var clay = Blocks.DYED_TERRACOTTA;
        if (b == clay.green()) return 1;
        if (b == clay.lime()) return 2;
        if (b == clay.yellow()) return 3;
        if (b == clay.orange()) return 4;
        return b == clay.red() || b == clay.pink() ? 5 : 0;
    }

    private static void poison() {
        var inventory = Minecraft.getInstance().player.getInventory();
        int count = 0;
        boolean bow = false;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var item = inventory.getItem(i);
            bow |= item.getItem() instanceof BowItem;
            if (SkyBlockItem.id(item).equals("TOXIC_ARROW_POISON")) count += item.getCount();
        }
        if (bow && count < POISON) Alerts.show(count == 0 ? t("Sem veneno de flecha", "No arrow poison") : t("Pouco veneno de flecha: ", "Low arrow poison: ") + count, Colors.DANGER);
    }
}
