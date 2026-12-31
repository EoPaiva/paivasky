package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.BossOwners;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.Possession;
import com.exemplo.paivapack.core.SlayerSigns;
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
import java.util.function.ToDoubleFunction;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/**
 * Sven Packmaster: os filhotes que protegem o boss até o nível 4 e, no 5, em qual lobo ele entrou. As pistas do lobo possuído são do
 * WolfSlayerFeatures do SkyHanni (LGPL-2.1).
 */
final class PackmasterHelp implements SlayerTactic {
    private static final int WOLF = 0xFFD58A;
    private static final int POSSESSED = 0xFF9ECF;
    /** Por quantos ticks o boss está invisível antes de um movimento valer como pista. */
    private static final int HIDDEN = 7;
    private static final int STACKS = 5;

    /** Cada lobo deste jogador e o tipo dele. */
    private final Map<LivingEntity, String> pack = new HashMap<>();
    private final Map<LivingEntity, Vec3> before = new HashMap<>();
    private final Possession spirit = new Possession();
    private final List<Long> spits = new ArrayList<>();
    private Scene scene;
    private ArmorStand tag;
    private LivingEntity possessed;
    private int hidden;
    private boolean jumped;
    private int trail = -1;
    private long trailAt;
    private int stacks;
    private int open = -1;
    private boolean warned;
    private boolean called;

    PackmasterHelp() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (scene != null && mc.level != null && SlayerHelp.running(this)) tick(); });
        Particles.listen(this::soul);
        Sounds.listen(this::heard);
    }

    @Override
    public boolean on(Config c) { return c.slayerWolf; }

    @Override
    public void clear() {
        pack.clear();
        before.clear();
        spirit.clear();
        spits.clear();
        scene = null;
        tag = null;
        possessed = null;
        hidden = stacks = 0;
        trail = open = -1;
        warned = called = jumped = false;
    }

    private boolean soulFight() { return scene != null && (scene.quest().endsWith(" V") || scene.quest().contains("Packmaster Soul")); }

    @Override
    public void read(Scene s, long now) {
        scene = s;
        pack.keySet().removeIf(e -> !e.isAlive() || e.isRemoved());
        before.keySet().retainAll(pack.keySet());
        boolean pups = false;
        int was = open;
        open = -1;
        for (ArmorStand sign : s.signs()) {
            String text = Texts.plain(sign.getCustomName());
            String kind = SlayerSigns.wolf(text);
            if (kind != null && !strange(sign, s) && SlayerHelp.mob(sign, e -> e instanceof Wolf && !s.bosses().contains(e)) instanceof LivingEntity wolf) pack.putIfAbsent(wolf, kind);
            if (!s.above(sign) && (tag == null || SlayerHelp.flat(sign, tag) > 1)) continue; // possuindo um lobo, a pilha de placas anda com ele
            if (text.contains("Packmaster Soul")) tag = sign;
            pups |= text.contains("Calling the pups!");
            open = Math.max(open, SlayerSigns.open(text));
            int count = SlayerSigns.frenzy(text);
            if (count >= 0) stacks = count;
        }
        if (pups && !called) Alerts.show(t("Filhotes: mate antes do boss", "Pups: kill them first"), WOLF);
        called = pups;
        if (!soulFight()) return;
        if (open >= 0 && was < 0) Alerts.show(t("Boss vulnerável: bata nele", "Boss vulnerable: hit it"), Colors.READY);
        if (stacks >= STACKS && !warned) Alerts.show("Bloodfrenzy " + stacks + t(": clique direito no boss", ": right click the boss"), Colors.DANGER);
        warned = stacks >= STACKS;
    }

    /** Um lobo com a placa de outra pessoa, ou longe demais, não é desta luta. */
    private boolean strange(ArmorStand sign, Scene s) {
        for (ArmorStand o : s.signs()) {
            String owner = BossOwners.owner(Texts.plain(o.getCustomName()));
            if (owner != null && SlayerHelp.flat(o, sign) < 1 && Math.abs(o.getY() - sign.getY()) < 2) return !owner.equals(SlayerHelp.owner()) && (soulFight() || !SlayerHelp.ally(owner));
        }
        return !s.ours(sign.position(), 20);
    }

    private static boolean stunned(LivingEntity e) { return e.getHealth() <= 1; }

    private void tick() {
        LivingEntity boss = scene.boss();
        if (!soulFight() || boss == null) {
            possessed = null;
            return;
        }
        hidden = boss.isInvisible() ? hidden + 1 : 0;
        for (LivingEntity e : pack.keySet()) {
            Vec3 now = e.position();
            Vec3 old = before.put(e, now);
            // Um pulo que o golpe do jogador não explica
            if (hidden > HIDDEN && old != null && e.hurtTime == 0 && old.subtract(now).horizontalDistance() > 0.4) spirit.acted(e.getId());
        }
        if (hidden == 0) {
            spirit.clear();
            spits.clear();
            jumped = false;
            possessed = null;
            return;
        }
        spirit.tick();
        if (trail >= 0 && System.currentTimeMillis() - trailAt < 1000) spirit.acted(trail);
        trail = -1;
        if (tag != null && tag.isAlive()) clue(1.5, 1.5, e -> e.position().subtract(tag.position()).horizontalDistance());
        Set<Integer> able = new HashSet<>();
        for (LivingEntity e : pack.keySet()) if (e.isAlive() && !stunned(e)) able.add(e.getId());
        Integer id = spirit.pick(able);
        possessed = null;
        if (id != null) for (LivingEntity e : pack.keySet()) if (e.getId() == id) possessed = e;
    }

    private void clue(double amount, double range, ToDoubleFunction<LivingEntity> distance) {
        LivingEntity best = null;
        for (LivingEntity e : pack.keySet()) {
            if (stunned(e) || spirit.ruledOut(e.getId()) || distance.applyAsDouble(e) > range) continue;
            if (best == null || distance.applyAsDouble(e) < distance.applyAsDouble(best)) best = e;
        }
        if (best != null) spirit.clue(best.getId(), amount);
    }

    private void soul(ClientboundLevelParticlesPacket p) {
        if (scene == null || !soulFight() || !SlayerHelp.running(this) || p.getParticle().getType() != ParticleTypes.SOUL || p.getCount() != 2) return;
        Vec3 at = new Vec3(p.getX(), p.getY(), p.getZ());
        if (hidden > 0) {
            clue(4, 2, e -> e.position().add(0, 0.5, 0).distanceTo(at));
            return;
        }
        // Ainda à vista, ele deixa um rastro até o lobo em que vai entrar
        for (LivingEntity e : pack.keySet()) if (!stunned(e) && e.position().add(0, 0.5, 0).distanceTo(at) <= 1) {
            trail = e.getId();
            trailAt = System.currentTimeMillis();
            return;
        }
    }

    private void heard(ClientboundSoundPacket p) {
        if (scene == null || hidden <= HIDDEN || !soulFight() || !SlayerHelp.running(this)) return;
        Vec3 at = new Vec3(p.getX(), p.getY(), p.getZ());
        if (at.distanceToSqr(scene.last()) > 32 * 32) return;
        long now = System.currentTimeMillis();
        switch (Sounds.name(p)) {
            case "entity.evoker_fangs.attack" -> acted("Howling");
            case "entity.llama.spit" -> {
                spits.removeIf(x -> now - x > 2000);
                spits.add(now);
                if (spits.size() >= 3) acted("Ranger");
            }
            case "entity.enderman.teleport" -> {
                jumped = true;
                acted("Explosive");
            }
            case "entity.generic.explode" -> {
                // Explodir sem ter se teleportado é o que o lobo comum faz
                if (!jumped) pack.forEach((e, kind) -> { if (kind.equals("Explosive") && e.position().distanceTo(at) < 4) spirit.not(e.getId()); });
            }
            default -> { }
        }
    }

    private void acted(String kind) { pack.forEach((e, k) -> { if (k.equals(kind)) spirit.acted(e.getId()); }); }

    /** O lobo certo, para o teste. */
    LivingEntity possessed() { return possessed; }

    @Override
    public void draw(Vec3 aim, long now) {
        if (!soulFight()) {
            for (LivingEntity e : pack.keySet()) if (e.isAlive() && Entities.visible(e)) Draw.visible(Kind.SLAYER, Entities.box(e).inflate(0.05), WOLF);
            return;
        }
        if (possessed == null || !possessed.isAlive() || !Entities.visible(possessed)) return;
        var box = Entities.box(possessed);
        Draw.visible(Kind.SLAYER, box.inflate(0.08), POSSESSED);
        Draw.sight(Kind.SLAYER_LINE, aim, box.getCenter(), POSSESSED, 1);
        Labels.note(new Vec3(box.getCenter().x, box.maxY + 1.1, box.getCenter().z), t("possuído: bata neste", "possessed: hit this one"), POSSESSED);
        Labels.arrow(box.getCenter(), POSSESSED, 1);
    }

    @Override
    public void rows(List<Row> rows, long now) {
        if (!soulFight()) {
            if (!pack.isEmpty()) rows.add(Row.of(t("Filhotes vivos", "Pups alive"), "" + pack.size(), WOLF));
            return;
        }
        if (open >= 0) rows.add(Row.big(t("Vulnerável", "Vulnerable"), open + "s", Colors.READY));
        else if (possessed != null) rows.add(Row.of(t("Possuído", "Possessed"), pack.getOrDefault(possessed, "Wolf") + " Wolf", POSSESSED));
        if (stacks > 0) rows.add(Row.of("Bloodfrenzy", "" + stacks, stacks >= STACKS ? Colors.DANGER : Colors.WHITE));
    }
}
