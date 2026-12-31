package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.BeamLine;
import com.exemplo.paivapack.core.MarkStyle.Kind;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** O tiro do mago como uma linha fina, no lugar da nuvem de partículas. */
public final class MageBeam {
    private static final long LIFE = 700;
    private static final int MOST = 24;
    private static final List<BeamLine> beams = new ArrayList<>();

    private MageBeam() { }

    private static boolean on() { return PaivaPack.config().mageBeam && SkyBlock.inDungeon(); }

    public static boolean hides(ParticleType<?> type) { return type == ParticleTypes.FIREWORK && on(); }

    static void register() {
        SkyBlock.onLeave(beams::clear);
        Particles.listen(p -> {
            if (p.getParticle().getType() != ParticleTypes.FIREWORK || !on()) return;
            if (!beams.isEmpty() && beams.getLast().add(p.getX(), p.getY(), p.getZ())) return;
            if (beams.size() >= MOST) beams.removeFirst();
            beams.add(new BeamLine(p.getX(), p.getY(), p.getZ(), System.currentTimeMillis()));
        });
        WorldDrawing.add(camera -> {
            if (beams.isEmpty()) return;
            long now = System.currentTimeMillis();
            beams.removeIf(b -> now - b.at > LIFE);
            for (BeamLine b : beams) if (b.shown()) Draw.sight(Kind.BEAM, at(b.from), at(b.to), Colors.MOON, 1 - (now - b.at) / (float) LIFE);
        });
    }

    private static Vec3 at(double[] v) { return new Vec3(v[0], v[1], v[2]); }
}
