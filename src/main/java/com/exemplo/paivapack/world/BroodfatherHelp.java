package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.core.SlayerSigns;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Labels;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Tarantula Broodfather: os Egg Sacs com o tempo de cada um, os Hatchlings que deixam o boss imune e a segunda vida dele. */
final class BroodfatherHelp implements SlayerTactic {
    private record Egg(ArmorStand sign, int seconds) { }

    private static final int EGG = 0xFFD58A;
    private static final double EGGS = 9;
    /** O servidor repete a mensagem a cada golpe perdido. */
    private static final long IMMUNE = 2500;

    private final List<Egg> eggs = new ArrayList<>();
    private final List<LivingEntity> hatched = new ArrayList<>();
    private long immuneAt;
    private boolean told;
    private boolean second;

    @Override
    public boolean on(Config c) { return c.slayerSpider; }

    @Override
    public void clear() {
        eggs.clear();
        hatched.clear();
        immuneAt = 0;
        told = second = false;
    }

    private boolean immune(long now) { return now - immuneAt < IMMUNE; }

    @Override
    public int color() { return immune(System.currentTimeMillis()) ? Colors.DANGER : BODY; }

    @Override
    public void chat(String text, long now) {
        if (!text.startsWith("You need to kill the Broodfather's hatchlings")) return;
        if (!immune(now)) Alerts.show(t("Boss imune: mate os Hatchlings", "Boss immune: kill the Hatchlings"), Colors.DANGER);
        immuneAt = now;
    }

    @Override
    public void read(Scene s, long now) {
        eggs.clear();
        hatched.clear();
        List<ArmorStand> shoot = new ArrayList<>();
        for (ArmorStand sign : s.signs()) if (Texts.plain(sign.getCustomName()).strip().equalsIgnoreCase("SHOOT ME!")) shoot.add(sign);
        for (ArmorStand sign : s.signs()) {
            String text = Texts.plain(sign.getCustomName());
            int seconds = SlayerSigns.egg(text);
            if (seconds >= 0 && s.ours(sign.position(), EGGS) && shoot.stream().anyMatch(x -> x.distanceToSqr(sign) < 6.25)) eggs.add(new Egg(sign, seconds));
            if (text.contains("Hatchling") && s.ours(sign.position(), 24) && SlayerHelp.mob(sign, e -> !s.bosses().contains(e)) instanceof LivingEntity mob) hatched.add(mob);
            if (second && s.above(sign) && text.contains("Tarantula Broodfather")) second = false; // o próximo boss
            if (!second && text.contains("Conjoined Brood") && s.above(sign)) {
                second = true;
                Alerts.show(t("Segunda vida: Conjoined Brood", "Second life: Conjoined Brood"), Colors.DANGER);
            }
        }
        if (!eggs.isEmpty() && !told) Alerts.show(t("Atire nos Egg Sacs", "Shoot the Egg Sacs"), EGG);
        told = !eggs.isEmpty();
    }

    @Override
    public void draw(Vec3 aim, long now) {
        for (Egg e : eggs) {
            Vec3 at = e.sign.position().add(0, -0.4, 0);
            if (!e.sign.isAlive() || !Entities.sees(at)) continue;
            Draw.visible(Kind.SLAYER, AABB.ofSize(at, 0.9, 0.9, 0.9), e.seconds <= 3 ? Colors.DANGER : EGG);
            Labels.arrow(at, EGG, 1);
        }
        for (LivingEntity e : hatched) if (e.isAlive() && Entities.visible(e)) Draw.visible(Kind.SLAYER, Entities.box(e).inflate(0.05), Colors.DANGER);
    }

    @Override
    public void rows(List<Row> rows, long now) {
        if (!eggs.isEmpty()) {
            int first = eggs.stream().mapToInt(Egg::seconds).min().orElse(0);
            rows.add(Row.of(eggs.size() + (eggs.size() == 1 ? " Egg Sac" : " Egg Sacs"), t("abre em ", "opens in ") + first + "s", first <= 3 ? Colors.DANGER : EGG));
        }
        if (immune(now)) rows.add(Row.of("Boss", t("imune", "immune"), Colors.DANGER));
        if (!hatched.isEmpty()) rows.add(Row.of("Hatchlings", "" + hatched.size(), Colors.DANGER));
    }
}
