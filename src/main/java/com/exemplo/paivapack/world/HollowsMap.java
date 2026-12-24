package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Hollows;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Mapa das Crystal Hollows: as quatro regiões fixas, o jogador e, numerados, os lugares por onde ele já passou neste mapa. */
public final class HollowsMap extends MapPanel {
    /** Mais perto que isto, a marca só atrapalharia. */
    private static final double NEAR = 40;
    private static final Map<String, double[]> found = new LinkedHashMap<>();

    private HollowsMap() {
        super("hollows", "Crystal Hollows", () -> PaivaPack.config().hollows, HollowsMap::list,
                () -> List.of(Row.text("1  Goblin Queen's Den")));
    }

    static void register() {
        Hud.add(new HollowsMap());
        WorldDrawing.add(camera -> {
            if (!PaivaPack.config().hollowsMarks || !Mining.inHollows()) return;
            found.forEach((name, p) -> {
                if (camera.distanceToSqr(p[2], p[3], p[4]) > NEAR * NEAR) Draw.place(BlockPos.containing(p[2], p[3], p[4]), Colors.MOON, name);
            });
        });
        SkyBlock.onLeave(found::clear);
        SkyBlock.onRead(() -> { if (Mining.inHollows()) remember(Hollows.place(SkyBlock.board())); });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && Mining.inHollows()) remember(Hollows.placeFromChat(Texts.plain(message)));
        });
    }

    private static void remember(String place) {
        if (place == null) return;
        Vec3 at = Minecraft.getInstance().player.position();
        found.putIfAbsent(place, new double[] {Hollows.map(at.x), Hollows.map(at.z), at.x, at.y, at.z});
    }

    private static List<Row> list() {
        if (!Mining.inHollows()) return List.of();
        if (found.isEmpty()) return List.of(Row.text(t("Os lugares aparecem ao andar", "Places appear as you explore")));
        int[] i = {0};
        return found.keySet().stream().map(name -> Row.text(++i[0] + "  " + name)).toList();
    }

    @Override
    boolean here() { return Mining.inHollows(); }

    @Override
    double across(double x) { return Hollows.map(x); }

    @Override
    double down(double z) { return Hollows.map(z); }

    @Override
    Iterable<double[]> points() { return found.values(); }

    @Override
    void ground(Ink ink, float x, float y, float size) {
        ink.rect(x + size / 2, y, 1, size, Colors.argb(0.2, Colors.WHITE));
        ink.rect(x, y + size / 2, size, 1, Colors.argb(0.2, Colors.WHITE));
        float core = size / 8;
        ink.round(x + size / 2 - core / 2, y + size / 2 - core / 2, core, core, core, Colors.argb(0.35, Colors.MOON));
    }
}
