package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.SlayerSigns;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Riftstalker Bloodfiend: o verde mais perto na Mania, a hora do gelo e da estaca, a Killer Spring e o Blood Ichor. */
final class BloodfiendHelp implements SlayerTactic {
    private static final String ICHOR = "c0340923a6de4825a176813d133503eff186db0896e32b6704928c2a2bf68422";
    private static final String SPRING = "77f7a7bc8ac86f23ca7bf98afeb76960227e1832fe209a3026f6ceb8bde74f54";
    private static final int BLOOD = 0xFF8A8A;
    private static final int BLUE = 0x5FD0E6;
    private static final long SPRINGS = 15_000;
    private static final long ICHORS = 25_000;
    private static final int MANIA = 26 * 20;
    /** As garras saem um instante depois de o aviso aparecer: gelo cedo demais acaba antes delas. */
    private static final long ICE = 150;
    private static final int CIRCLE = 14;

    private record Thing(boolean spring, long at) { }

    private final Map<ArmorStand, Thing> things = new LinkedHashMap<>();
    private BlockPos green;
    private boolean safe;
    private boolean stake;
    private int mania;
    private double untilStake = -1;
    private long clawsAt;
    private boolean claws;

    @Override
    public boolean on(Config c) { return c.slayerVampire; }

    @Override
    public void clear() {
        things.clear();
        green = null;
        stake = claws = safe = false;
        mania = 0;
        untilStake = -1;
        clawsAt = 0;
    }

    @Override
    public int color() { return stake ? Colors.READY : BLOOD; }

    @Override
    public void read(Scene s, long now) {
        boolean sting = false;
        boolean claw = false;
        boolean spin = false;
        for (ArmorStand sign : s.signs()) {
            String text = Texts.plain(sign.getCustomName());
            if (s.above(sign)) {
                sting |= SlayerSigns.stake(text);
                spin |= text.contains("MANIA");
                var h = CombatText.health(text);
                if (h != null && h.max() > 0 && h.name().equals("Bloodfiend")) untilStake = h.now() - h.max() * 0.2;
            }
            claw |= SlayerSigns.claws(text) >= 0 && s.ours(sign.position(), 5);
        }
        if (sting && !stake) Alerts.show(t("Estaca agora", "Stake now"), Colors.READY);
        stake = sting;
        if (claw && !claws) clawsAt = now;
        claws = claw;
        if (clawsAt > 0 && now - clawsAt >= ICE) {
            clawsAt = 0;
            Alerts.show(t("Gelo sagrado agora", "Holy Ice now"), BLUE);
        }
        var seat = s.boss() == null ? null : s.boss().getVehicle();
        int left = seat != null && seat.tickCount > 40 ? Math.max(1, MANIA - seat.tickCount) : spin ? 1 : 0;
        if (left > 0) floor();
        else green = null;
        if (left > 0 && mania == 0) Alerts.show(t("Mania: pise no verde", "Mania: stand on green"), safe ? Colors.READY : Colors.DANGER);
        mania = left;
        things.keySet().removeIf(e -> !e.isAlive() || e.isRemoved());
        for (ArmorStand e : s.heads()) {
            if (things.containsKey(e) || !s.ours(e.position(), 20)) continue;
            String skin = Skins.of(e.getItemBySlot(EquipmentSlot.HEAD));
            if (skin.equals(SPRING) || skin.equals(ICHOR)) found(e, skin.equals(SPRING), now);
        }
    }

    /** A Spring é uma pilha de suportes: um aviso e uma marca para a pilha toda. */
    private void found(ArmorStand e, boolean spring, long now) {
        for (var old : things.entrySet()) {
            if (spring && old.getValue().spring && SlayerHelp.flat(old.getKey(), e) < 4) return;
        }
        things.put(e, new Thing(spring, now));
        if (spring) Alerts.show(t("Killer Spring: esquerdo, direito", "Killer Spring: left, right"), Colors.DANGER);
        else Alerts.show(t("Blood Ichor: leve as garras até ele", "Blood Ichor: lead the claws to it"), Colors.DANGER);
    }

    /** Procura no chão em que o jogador pisa o verde mais perto. */
    private void floor() {
        var mc = Minecraft.getInstance();
        BlockPos feet = mc.player.blockPosition().below();
        Block wanted = Blocks.DYED_TERRACOTTA.green();
        green = null;
        safe = mc.level.getBlockState(feet).is(wanted);
        if (safe) return;
        int best = Integer.MAX_VALUE;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 1; y >= -2; y--) for (int x = -CIRCLE; x <= CIRCLE; x++) for (int z = -CIRCLE; z <= CIRCLE; z++) {
            int far = x * x + z * z + y * y * 4;
            if (far >= best || !mc.level.getBlockState(at.setWithOffset(feet, x, y, z)).is(wanted)) continue;
            best = far;
            green = at.immutable();
        }
    }

    @Override
    public void draw(Vec3 aim, long now) {
        if (mania > 0 && green != null) {
            Draw.place(Kind.SLAYER, green, Colors.READY, t("Pise aqui", "Stand here"));
            Draw.line(Kind.SLAYER_LINE, aim, Vec3.atCenterOf(green), Colors.READY, 3);
        }
        things.forEach((e, thing) -> {
            long left = (thing.spring ? SPRINGS : ICHORS) - (now - thing.at);
            Vec3 at = SlayerHelp.head(e);
            if (left <= 0 || !e.isAlive() || !Entities.sees(at)) return;
            Draw.visible(Kind.SLAYER, AABB.ofSize(at, 0.9, 0.9, 0.9), Colors.DANGER);
            Labels.note(at.add(0, 0.9, 0), (thing.spring ? "Spring " : "Ichor ") + SlayerHelp.seconds(left), SlayerTactic.hurry(left));
            Labels.arrow(at, Colors.DANGER, 1);
        });
    }

    @Override
    public void rows(List<Row> rows, long now) {
        if (stake) rows.add(Row.text(t("Estaca agora", "Stake now"), Colors.READY));
        else if (untilStake > 0) rows.add(Row.of(t("Até a estaca", "Until the stake"), SkyTime.number(untilStake) + "❤"));
        if (mania > 0) rows.add(Row.of("Mania" + (mania > 1 ? " " + SlayerHelp.seconds(mania * 50L) : ""), safe ? t("no verde", "on green") : t("vá ao verde", "go to green"), safe ? Colors.READY : Colors.DANGER));
        if (claws) rows.add(Row.of("Twinclaws", t("use o gelo", "use the ice"), BLUE));
        things.forEach((e, thing) -> {
            long left = (thing.spring ? SPRINGS : ICHORS) - (now - thing.at);
            if (left > 0) rows.add(Row.of(thing.spring ? "Killer Spring" : "Blood Ichor", SlayerHelp.seconds(left), SlayerTactic.hurry(left)));
        });
    }

}
