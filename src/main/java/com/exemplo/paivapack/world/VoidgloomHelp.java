package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SlayerSigns;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Voidgloom Seraph: o beacon do ar até o chão, as cabeças para olhar, os golpes do escudo e o tempo do laser. */
final class VoidgloomHelp implements SlayerTactic {
    private static final String NUKEKUBI = "eb07594e2df273921a77c101d0bfdfa1115abed5b9b2029eb496ceba9bdbb4b3";
    private static final int GOLD = 0xFFD58A;
    private static final int BLUE = 0x5FD0E6;
    private static final long BEACON = 5000;
    /** O suporte em que ele senta existe por 8,2 segundos; os raios saem depois dos 2 primeiros. */
    private static final long LASER = 8200;
    private static final long BEAMS = 6200;
    /** Com o escudo ele se teleporta sem parar, e a placa chega atrasada. */
    private static final long BLINK = 700;
    /** As cabeças cercam quem elas atacam. */
    private static final double AROUND = 12;
    private static final double REACH = 4;
    private static final int TRAIL = 40;

    /** O beacon na mão de um boss. */
    private static final class Hand {
        boolean carried;
        long thrownAt;
        /** Por onde ele passou com o beacon. O teleporte pode chegar antes do aviso de que ele soltou, então não basta o último lugar. */
        final ArrayDeque<Vec3> trail = new ArrayDeque<>();

        boolean busy(long now, long time) { return carried || now - thrownAt < time; }
    }

    private final List<ArmorStand> flying = new ArrayList<>();
    /** Os beacons no ar das lutas dos outros. */
    private final List<ArmorStand> strange = new ArrayList<>();
    private final Map<BlockPos, Long> landed = new HashMap<>();
    private final List<ArmorStand> skulls = new ArrayList<>();
    private Scene scene;
    private final Map<LivingEntity, Hand> hands = new HashMap<>();
    private long laserAt;
    private int hits = -1;
    private long hitsAt;
    private int most;
    private double top;

    VoidgloomHelp() { BlockChanges.listen(() -> SlayerHelp.running(this), this::block); }

    @Override
    public boolean on(Config c) { return c.slayerEnder; }

    @Override
    public void clear() {
        flying.clear();
        strange.clear();
        landed.clear();
        skulls.clear();
        scene = null;
        hands.clear();
        laserAt = 0;
        hits = -1;
    }

    @Override
    public void read(Scene s, long now) {
        scene = s;
        for (ArmorStand sign : s.signs()) {
            String text = Texts.plain(sign.getCustomName());
            if (!s.above(sign) || SlayerSigns.Kind.of(text) != SlayerSigns.Kind.ENDERMAN) continue;
            hits = SlayerSigns.hits(text); // sem golpes na placa, o escudo já quebrou
            hitsAt = now;
        }
        if (now - hitsAt > BLINK) hits = -1;
        most = SlayerSigns.mostHits(s.quest());
        flying.removeIf(e -> !e.isAlive() || e.isRemoved());
        strange.removeIf(e -> !e.isAlive() || e.isRemoved());
        Vec3 me = Minecraft.getInstance().player.position();
        skulls.clear();
        for (ArmorStand e : s.heads()) {
            var head = e.getItemBySlot(EquipmentSlot.HEAD);
            if (head.is(Items.BEACON)) {
                // Sai da mão do boss: o que aparece longe dele é de outra luta
                if (flying.contains(e) || strange.contains(e)) continue;
                (mine(s, e.position(), now) ? flying : strange).add(e);
            } else if ((s.ours(e.position(), 24) || hunts(s, e.position(), me)) && NUKEKUBI.equals(Skins.of(head))) skulls.add(e);
        }
        landed.values().removeIf(at -> now - at > BEACON + 500);
        landed.keySet().removeIf(pos -> !Minecraft.getInstance().level.getBlockState(pos).is(Blocks.BEACON));
    }

    /** Um beacon que aparece agora. Logo depois do lançamento o boss já pode ter se teleportado: vale também o lugar de onde ele lançou. */
    private boolean mine(Scene s, Vec3 at, long now) {
        boolean busy = false;
        for (Hand h : hands.values()) {
            if (!h.busy(now, 1500)) continue;
            busy = true;
            if (h.trail.stream().anyMatch(p -> at.distanceToSqr(p) < 36)) return true;
        }
        return s.ours(at, busy ? 24 : 14);
    }

    /** Uma cabeça em volta do jogador, e não do boss de outra pessoa. */
    private static boolean hunts(Scene s, Vec3 at, Vec3 me) {
        double far = at.distanceToSqr(me);
        return far < AROUND * AROUND && s.rivals().stream().noneMatch(r -> r.distanceToSqr(at) < far);
    }

    @Override
    public void tick(long now) {
        if (scene == null) return;
        hands.entrySet().removeIf(h -> h.getKey().isRemoved() && !h.getValue().busy(now, BEACON));
        hands.values().forEach(h -> h.carried &= scene.bosses().stream().anyMatch(b -> hands.get(b) == h));
        for (LivingEntity b : scene.bosses()) holds(b, now);
        sits(scene.boss(), now);
    }

    private void holds(LivingEntity boss, long now) {
        if (!(boss instanceof EnderMan ender)) return;
        Hand hand = hands.computeIfAbsent(boss, k -> new Hand());
        boolean holds = ender.getCarriedBlock() != null && ender.getCarriedBlock().is(Blocks.BEACON);
        if (hand.carried && !holds) {
            hand.thrownAt = now;
            Alerts.show(t("Beacon lançado", "Beacon thrown"), Colors.DANGER);
        }
        hand.carried = holds;
        if (!hand.busy(now, 1500)) return;
        hand.trail.addLast(boss.position());
        if (hand.trail.size() > TRAIL) hand.trail.removeFirst();
    }

    private void sits(LivingEntity boss, long now) {
        var seat = boss == null ? null : boss.getVehicle();
        if (seat == null) {
            laserAt = 0;
            return;
        }
        top = SlayerHelp.top(boss);
        if (laserAt == 0) Alerts.show(t("Laser em 2 segundos", "Laser in 2 seconds"), BLUE);
        laserAt = now - seat.tickCount * 50L; // o suporte nasce junto com a fase
    }

    private void block(BlockPos pos, BlockState state) {
        if (!state.is(Blocks.BEACON)) {
            landed.remove(pos);
            return;
        }
        long now = System.currentTimeMillis();
        Vec3 at = Vec3.atCenterOf(pos);
        ArmorStand from = near(flying, at);
        ArmorStand other = near(strange, at);
        if (other != null && (from == null || far(other, at) < far(from, at))) {
            strange.remove(other);
            return;
        }
        // Um voo curto pode acabar antes de ser visto. Deixar passar um beacon mata: se o boss acabou de lançar e nenhum caiu ainda, é este
        boolean due = hands.values().stream().anyMatch(h -> h.busy(now, BEACON));
        if (from == null && (scene == null || !due || !scene.ours(at, 24) && (!landed.isEmpty() || !scene.near(at, 24)))) return;
        flying.remove(from);
        landed.put(pos, now);
    }

    private static double far(ArmorStand e, Vec3 at) { return SlayerHelp.head(e).distanceToSqr(at); }

    private static ArmorStand near(List<ArmorStand> all, Vec3 at) {
        ArmorStand best = null;
        for (ArmorStand e : all) if (far(e, at) < REACH * REACH && (best == null || far(e, at) < far(best, at))) best = e;
        return best;
    }

    @Override
    public void draw(Vec3 aim, long now) {
        landed.forEach((pos, at) -> {
            Draw.place(Kind.SLAYER, pos, Colors.DANGER, "Beacon " + SlayerHelp.seconds(BEACON - (now - at)));
            lead(aim, Vec3.atCenterOf(pos));
        });
        for (ArmorStand e : flying) {
            if (!e.isAlive()) continue;
            Vec3 at = SlayerHelp.head(e);
            if (!Entities.sees(at)) continue;
            Draw.visible(Kind.SLAYER, AABB.ofSize(at, 0.8, 0.8, 0.8), Colors.DANGER);
            lead(aim, at);
        }
        for (ArmorStand e : skulls) {
            Vec3 at = SlayerHelp.head(e);
            if (!e.isAlive() || !Entities.sees(at)) continue;
            Draw.visible(Kind.SLAYER, AABB.ofSize(at, 0.9, 0.9, 0.9), GOLD);
            Labels.arrow(at, GOLD, 1);
        }
        long left = LASER - (now - laserAt);
        LivingEntity boss = scene == null ? null : scene.boss();
        if (laserAt > 0 && left > 0 && boss != null && Entities.visible(boss)) {
            var box = Entities.box(boss);
            Labels.note(new Vec3(box.getCenter().x, box.minY + top, box.getCenter().z), left > BEAMS ? "Laser " + t("em ", "in ") + SlayerHelp.seconds(left - BEAMS) : "Laser " + SlayerHelp.seconds(left), BLUE);
        }
    }

    private static void lead(Vec3 aim, Vec3 to) {
        Draw.line(Kind.SLAYER_LINE, aim, to, Colors.DANGER, 3);
        Labels.arrow(to, Colors.DANGER, 1);
    }

    @Override
    public void rows(List<Row> rows, long now) {
        landed.values().stream().min(Long::compare).ifPresentOrElse(at -> rows.add(Row.big("Beacon", SlayerHelp.seconds(BEACON - (now - at)), Colors.DANGER)), () -> {
            if (!flying.isEmpty()) rows.add(Row.of("Beacon", t("no ar", "in the air"), Colors.DANGER));
            else if (hands.values().stream().anyMatch(h -> h.carried)) rows.add(Row.of("Beacon", t("na mão dele", "in its hands"), GOLD));
        });
        if (hits >= 0) rows.add(Row.bar(t("Escudo", "Shield"), hits + t(" golpes", " hits"), BODY, Math.min(1, hits / (double) most)));
        if (!skulls.isEmpty()) rows.add(Row.of(t("Cabeças para olhar", "Heads to look at"), "" + skulls.size(), GOLD));
        long left = LASER - (now - laserAt);
        if (laserAt > 0 && left > 0) rows.add(left > BEAMS ? Row.of(t("Laser em", "Laser in"), SlayerHelp.seconds(left - BEAMS), Colors.DANGER) : Row.of("Laser", SlayerHelp.seconds(left), BLUE));
    }

    /** Para o teste. */
    int beacons() { return landed.size(); }
}
