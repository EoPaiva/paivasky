package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.CombatText;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SlayerSigns;
import com.exemplo.paivapack.core.SlayerSigns.Attunement;
import com.exemplo.paivapack.core.SlayerSigns.Dagger;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Inferno Demonlord: a adaga que cada escudo pede, inclusive o do Quazii e o do Typhoeus, o pilar de fogo e a hora dos poços. */
final class DemonlordHelp implements SlayerTactic {
    /** A placa e o mob ficam ligados: ele voa e é empurrado, e ela chega atrasada. */
    private record Target(LivingEntity mob, ArmorStand sign, Attunement shield) {
        boolean live() { return mob.isAlive() && !mob.isRemoved() && sign.isAlive() && !sign.isRemoved() && sign.distanceToSqr(mob) < 49; }
    }

    private static final double DEMONS = 14;
    private static final double PILLARS = 22;

    private final List<Target> targets = new ArrayList<>();
    /** Um Quazii e um Typhoeus por luta: o de cada tipo que aparece mais perto do boss fica valendo até morrer. Em um carry, todos. */
    private final Set<LivingEntity> demons = new HashSet<>();
    private String quest = "";
    private Target focus;
    private Vec3 pillarAt;
    private ArmorStand pillarSign;
    private int[] pillar;
    private long pillarSeen;
    private double most;
    private boolean pits;
    /** Quando o boss sumiu; zero com ele à vista. */
    private long splitAt;
    private boolean met;
    /** O que fazer agora, refeito uma vez por tick: ler a adaga a cada quadro pesaria. */
    private String order = "";
    private int shade;
    private double top;

    @Override
    public boolean on(Config c) { return c.slayerBlaze; }

    @Override
    public void clear() {
        targets.clear();
        demons.clear();
        focus = null;
        pillarAt = null;
        pillarSign = null;
        pillar = null;
        most = 0;
        pits = met = false;
        splitAt = 0;
    }

    @Override
    public void read(Scene s, long now) {
        demons.removeIf(e -> !e.isAlive() || e.isRemoved());
        if (!s.quest().equals(quest)) {
            quest = s.quest();
            most = 0;
            pits = false;
        }
        boolean all = s.boss() != null && s.bosses().size() > s.friends().size() && s.bosses().stream().noneMatch(LivingEntity::isInvisible);
        if (all) {
            met = true;
            splitAt = 0;
        } else {
            if (splitAt == 0) splitAt = now;
            split(s, now);
        }
        int[] before = pillar;
        if (now - pillarSeen > 700) pillar = null;
        ArmorStand fire = null;
        for (ArmorStand sign : s.signs()) {
            String text = Texts.plain(sign.getCustomName());
            if (s.above(sign)) health(s, text);
            if (SlayerSigns.pillar(text) != null && reach(s, sign) < PILLARS * PILLARS && (fire == null || reach(s, sign) < reach(s, fire))) fire = sign;
        }
        targets.removeIf(x -> !s.bosses().contains(x.mob) && !demons.contains(x.mob));
        s.bosses().forEach(e -> bind(s, e));
        demons.forEach(e -> bind(s, e));
        tick(now);
        if (fire == null) return;
        pillarSign = fire;
        pillarSeen = now;
        burn(before, now);
    }

    /** Liga o mob à placa de sintonia dele. Com duas placas no mesmo lugar fica a que já era, até a outra estar claramente mais perto. */
    private void bind(Scene s, LivingEntity mob) {
        ArmorStand best = null;
        for (ArmorStand sign : s.signs()) {
            if (SlayerHelp.flat(sign, mob) >= 2.25 || Math.abs(sign.getY() - mob.getY()) >= 5 || SlayerSigns.attunement(Texts.plain(sign.getCustomName())) == null) continue;
            if (best == null || SlayerHelp.worse(mob, sign) < SlayerHelp.worse(mob, best)) best = sign;
        }
        if (best == null) return;
        for (Target x : targets) {
            if (x.mob != mob) continue;
            if (x.sign == best || SlayerSigns.attunement(Texts.plain(x.sign.getName())) != null && SlayerHelp.flat(x.sign, mob) < SlayerHelp.flat(best, mob) + 1) return;
            targets.remove(x);
            break;
        }
        targets.add(new Target(mob, best, SlayerSigns.attunement(Texts.plain(best.getCustomName()))));
    }

    /** A placa muda a cada golpe, e com cliques rápidos a sintonia troca em menos de um segundo. */
    @Override
    public void tick(long now) {
        targets.replaceAll(x -> {
            Attunement shield = SlayerSigns.attunement(Texts.plain(x.sign.getName()));
            return shield == null || shield.equals(x.shield) ? x : new Target(x.mob, x.sign, shield);
        });
        targets.removeIf(x -> !x.live());
        var me = Minecraft.getInstance().player;
        focus = null;
        for (Target x : targets) if (!x.shield.immune() && !x.mob.isInvisible() && (focus == null || me.distanceToSqr(x.mob) < me.distanceToSqr(focus.mob))) focus = x;
        if (focus == null) return;
        String mode = focus.shield.mode();
        Dagger d = SlayerSigns.hint(DaggerMode.held(), mode);
        order = order(d, mode);
        top = SlayerHelp.top(focus.mob);
        shade = d == Dagger.RIGHT ? Colors.READY : Colors.DANGER;
    }

    /** O pilar mata todo mundo que está na luta: conta o que está perto do boss ou do jogador. */
    private static double reach(Scene s, ArmorStand sign) { return Math.min(sign.position().distanceToSqr(s.last()), sign.distanceToSqr(Minecraft.getInstance().player)); }

    private void burn(int[] before, long now) {
        pillar = SlayerSigns.pillar(Texts.plain(pillarSign.getCustomName()));
        pillarAt = pillarSign.position();
        if (before != null && before[0] == pillar[0]) return;
        if (before == null) Alerts.show(t("Pilar de fogo: " + pillar[1] + " golpes", "Fire pillar: " + pillar[1] + " hits"), Colors.DANGER);
        else if (pillar[0] <= 3 && pillar[0] < before[0]) Alerts.show(t("Pilar em ", "Pillar in ") + pillar[0], Colors.DANGER);
    }

    /** O boss sumiu: procura os dois demônios dele. Só mob de slayer tem sintonia; o nome em círculos também serve, para o nível 1. */
    private void split(Scene s, long now) {
        // Os dele nascem quando ele some; os que já estavam ali são de outra pessoa. Sem achar nenhum, vale o que houver
        long age = met && now - splitAt < 3000 ? (now - splitAt) / 50 + 30 : Long.MAX_VALUE;
        Map<Class<?>, ArmorStand> best = new HashMap<>();
        for (ArmorStand sign : s.signs()) {
            String text = Texts.plain(sign.getCustomName());
            if (SlayerSigns.demon(text) == null && SlayerSigns.attunement(text) == null || !s.ours(sign.position(), DEMONS)) continue;
            LivingEntity mob = SlayerHelp.mob(sign, DemonlordHelp::demon);
            if (mob == null || mob.tickCount > age || demons.contains(mob)) continue;
            if (!s.friends().isEmpty()) {
                demons.add(mob);
                continue;
            }
            if (demons.stream().anyMatch(d -> d.getClass() == mob.getClass())) continue;
            ArmorStand old = best.get(mob.getClass());
            if (old == null || sign.position().distanceToSqr(s.last()) < old.position().distanceToSqr(s.last())) best.put(mob.getClass(), sign);
        }
        best.forEach((type, sign) -> demons.add(SlayerHelp.mob(sign, DemonlordHelp::demon)));
    }

    private static boolean demon(LivingEntity e) { return e instanceof WitherSkeleton || e instanceof ZombifiedPiglin; }

    /** Os poços começam em um terço da vida, só nos níveis 3 e 4. */
    private void health(Scene s, String text) {
        var h = CombatText.health(text);
        if (h == null || !h.name().equals("Inferno Demonlord")) return;
        most = Math.max(Math.max(most, s.quest().endsWith("IV") ? 150e6 : 45e6), Math.max(h.now(), h.max())); // com a Derpy ele tem o dobro
        if (h.now() >= most * 0.9) pits = false; // outro boss da mesma missão
        if (pits || !s.high() || h.now() >= most * 0.34) return;
        pits = true;
        Alerts.show(t("Poços de fogo: saia do laranja", "Fire pits: leave the orange"), Colors.DANGER);
    }

    /** O que fazer para acertar esta sintonia, com a tecla da adaga. */
    private static String order(Dagger d, String mode) {
        if (d == Dagger.RIGHT) return t("bata", "hit it");
        if (d == Dagger.TURN) return t("clique direito", "right click");
        DaggerMode.Found f = DaggerMode.bar(mode);
        if (f == null) return t("falta a ", "missing the ") + SlayerSigns.family(mode);
        return f.name() + " (" + f.key() + ")" + (f.mode().equals(mode) ? "" : t(" + clique direito", " + right click"));
    }

    @Override
    public void draw(Vec3 aim, long now) {
        for (Target x : targets) {
            if (!x.mob.isAlive() || !Entities.visible(x.mob)) continue;
            Draw.visible(Kind.SLAYER, Entities.box(x.mob).inflate(0.05), CombatText.color(x.shield.mode()));
        }
        if (focus != null && focus.mob.isAlive() && Entities.visible(focus.mob)) {
            AABB box = Entities.box(focus.mob);
            Labels.note(new Vec3(box.getCenter().x, box.minY + top, box.getCenter().z), focus.shield.mode() + "  " + order, shade);
        }
        if (pillar == null || pillarAt == null) return;
        Draw.place(Kind.SLAYER, net.minecraft.core.BlockPos.containing(pillarAt), Colors.DANGER, t("Pilar ", "Pillar ") + pillar[0] + "s  " + pillar[1] + t(" golpes", " hits"));
        Draw.line(Kind.SLAYER_LINE, aim, pillarAt, Colors.DANGER, 3);
        Labels.arrow(pillarAt, Colors.DANGER, 1);
    }

    @Override
    public void rows(List<Row> rows, long now) {
        if (pillar != null) rows.add(Row.big(t("Pilar", "Pillar"), pillar[0] + "s", Colors.DANGER));
        if (focus == null) return;
        String mode = focus.shield.mode();
        rows.add(Row.of(mode, order, shade));
        if (focus.shield.left() > 0) rows.add(Row.bar(t("Até trocar", "Until it turns"), focus.shield.left() + t(" golpes", " hits"), CombatText.color(mode), focus.shield.left() / 8.0));
        if (focus.mob instanceof Blaze) rows.add(Row.of(t("Depois", "Next"), SlayerSigns.next(mode), CombatText.color(SlayerSigns.next(mode))));
    }

    /** O contorno do boss já vem da sintonia. */
    boolean paints(LivingEntity mob) { return targets.stream().anyMatch(x -> x.mob == mob); }
}
