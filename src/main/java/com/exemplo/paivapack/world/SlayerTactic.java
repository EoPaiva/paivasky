package com.exemplo.paivapack.world;

import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** A ajuda na luta contra um dos bosses de slayer. Só existe trabalho durante a luta. */
interface SlayerTactic {
    int BODY = 0xC9B8FF;

    /**
     * O que está em volta, lido 5 vezes por segundo.
     *
     * @param boss  nulo enquanto ele está sumido
     * @param last  onde ele foi visto por último; o lugar do jogador se ainda não foi
     * @param quest o boss e o nível, como no placar
     * @param signs as placas à volta
     * @param heads os suportes que vestem uma cabeça ou um bloco
     * @param bosses o boss e os dos clientes de carry que lutam junto, todos à vista
     * @param friends onde estão os dos clientes, também os que acabaram de sumir
     * @param rivals onde estão os bosses de outras pessoas
     */
    record Scene(LivingEntity boss, Vec3 last, String quest, List<ArmorStand> signs, List<ArmorStand> heads, List<LivingEntity> bosses, List<Vec3> friends, List<Vec3> rivals) {
        private double far(Vec3 at) {
            double far = at.distanceToSqr(last);
            for (Vec3 f : friends) far = Math.min(far, at.distanceToSqr(f));
            return far;
        }

        boolean near(Vec3 at, double range) { return far(at) <= range * range; }

        /** O boss, dele ou de um cliente, em cima do qual esta placa está. */
        LivingEntity under(ArmorStand sign) {
            for (LivingEntity e : bosses) if (over(sign, e)) return e;
            return null;
        }

        private static boolean over(ArmorStand sign, LivingEntity e) { return SlayerHelp.flat(sign, e) < 2.25 && Math.abs(sign.getY() - e.getY()) < 5; }

        /** Perto de um boss desta luta, e mais perto dele do que do boss de outra pessoa. */
        boolean ours(Vec3 at, double range) {
            double far = far(at);
            if (far > range * range) return false;
            for (Vec3 r : rivals) if (at.distanceToSqr(r) < far) return false;
            return true;
        }

        /** Se a placa está na pilha em cima do boss. */
        boolean above(ArmorStand sign) { return boss != null && over(sign, boss); }

        boolean high() { return quest.endsWith("III") || quest.endsWith("IV") || quest.endsWith(" V"); }
    }

    boolean on(Config c);

    void read(Scene s, long now);

    /** O que não pode esperar a próxima leitura. A cada tick, só durante a luta. */
    default void tick(long now) { }

    void draw(Vec3 aim, long now);

    void rows(List<Row> rows, long now);

    void clear();

    /** A cor do contorno do boss. */
    default int color() { return BODY; }

    default void chat(String text, long now) { }

    static int hurry(long left) { return left < 2000 ? Colors.DANGER : Colors.WHITE; }
}
