package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.MapShapes;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import java.util.Arrays;
import java.util.List;
import java.util.stream.StreamSupport;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** O mapa que o jogador carrega na dungeon, desenhado sem fundo. Mostra só o que o servidor já pôs nele. */
public final class DungeonMap extends Panel {
    private static final int POINTS = 128;
    private static final float SIZE = 200;
    private static final int SLOT = 8;
    private List<MapShapes.Shape> shapes = List.of();
    private List<MapDecoration> people = List.of();
    private int hash;

    private DungeonMap() {
        super("mapa", "Mapa", "Map", Stack.Side.RIGHT, () -> PaivaPack.config().dungeonMap,
                () -> data() == null ? List.of() : List.of(Row.text(DungeonRooms.here() == null ? " " : DungeonRooms.here().name())),
                () -> List.of(Row.text("Altar-6")));
    }

    public static void register() { Hud.add(new DungeonMap()); }

    private static MapItemSavedData data() {
        Minecraft mc = Minecraft.getInstance();
        if (!SkyBlock.inDungeon() || Dungeon.run.inBoss() || mc.player == null) return null;
        return MapItem.getSavedData(mc.player.getInventory().getItem(SLOT), mc.level);
    }

    @Override
    protected boolean moved() {
        MapItemSavedData map = data();
        if (map == null) return false;
        List<MapDecoration> now = StreamSupport.stream(map.getDecorations().spliterator(), false).toList();
        int next = Arrays.hashCode(map.colors);
        if (next == hash && now.equals(people)) return false;
        if (next != hash) shapes = MapShapes.of(map.colors, POINTS);
        hash = next;
        people = now;
        return true;
    }

    @Override
    protected float extra() { return SIZE + 6; }

    @Override
    protected void drawExtra(Ink ink, float x, float y, float u) {
        float unit = SIZE * u / POINTS;
        float top = y + 6 * u;
        for (MapShapes.Shape s : shapes) {
            // Medidas inteiras, para as salas encostarem sem emenda
            int left = Math.round(x + s.x() * unit);
            int up = Math.round(top + s.y() * unit);
            ink.rect(left, up, Math.round(x + (s.x() + s.w()) * unit) - left, Math.round(top + (s.y() + s.h()) * unit) - up,
                    Colors.argb(0.92, MapColor.getColorFromPackedId(s.color()) & 0xFFFFFF));
        }
        for (MapDecoration d : people) {
            boolean me = d.type().equals(MapDecorationTypes.FRAME);
            float px = x + (d.x() / 2F + 64) * unit;
            float py = top + (d.y() / 2F + 64) * unit;
            double turn = Math.toRadians(d.rot() * 22.5);
            float size = (me ? 9 : 7) * u;
            int color = Colors.argb(1, me ? Colors.READY : Colors.WHITE);
            ink.round(px - size / 2 - 1, py - size / 2 - 1, size + 2, size + 2, size, 0xB0000000);
            ink.line(px, py, px - (float) Math.sin(turn) * 11 * u, py + (float) Math.cos(turn) * 11 * u, 2 * u, color);
            ink.round(px - size / 2, py - size / 2, size, size, size, color);
        }
    }
}
