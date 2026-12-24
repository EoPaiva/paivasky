package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.MapShapes;
import com.exemplo.paivapack.core.Party;
import com.exemplo.paivapack.core.RoomProgress;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.MenuHelp;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;

/**
 * O mapa que o jogador carrega na dungeon, redesenhado sem fundo: salas, portas, sinais, secrets e o rosto de cada um.
 * Mostra só o que o servidor já pôs nele; sala que ninguém achou continua fora.
 */
public final class DungeonMap extends Panel {
    private static final int EVERY = 5;
    private static final int POINTS = 128;
    private static final float SIZE = 200;
    private static final float ABOVE = 6;
    private static final int SLOT = 8;
    private static final float DOOR = 6;
    private static final float FACE = 13;
    /** Com um destes na mão o jogador está escolhendo para quem pular. */
    private static final Set<String> LEAPS = Set.of("SPIRIT_LEAP", "INFINITE_SPIRIT_LEAP", "HAUNT_ABILITY");

    private record Mate(String name, int color, PlayerSkin skin) { }

    private final Ink over = new Ink();
    private final Map<DungeonRooms.Room, String> found = new HashMap<>();
    private DungeonGrid grid;
    private List<MapShapes.Shape> shapes = List.of();
    private List<Mate> mates = List.of();
    private int hash;
    private int known;
    private boolean changed;
    private int ticks;
    private final RoomProgress progress = new RoomProgress();
    private float x;
    private float y;
    private float unit;

    private DungeonMap() {
        super("mapa", "Mapa", "Map", Stack.Side.RIGHT, () -> PaivaPack.config().dungeonMap,
                () -> data() == null ? List.of() : List.of(Row.text(DungeonRooms.here() == null ? " " : DungeonRooms.here().name())),
                () -> List.of(Row.text("Altar-6")));
    }

    public static void register() {
        DungeonMap map = new DungeonMap();
        DungeonRooms.need(() -> PaivaPack.config().dungeonMap);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++map.ticks % EVERY == 0 && (PaivaPack.config().dungeonMap || PaivaPack.config().roomAlerts)) map.read(mc);
        });
        SkyBlock.onLeave(() -> {
            map.found.clear();
            map.progress.clear();
            map.mates = List.of();
            map.grid = null;
            map.shapes = List.of();
            map.hash = 0;
        });
        Hud.add(map);
    }

    private static MapItemSavedData data() {
        Minecraft mc = Minecraft.getInstance();
        if (!SkyBlock.inDungeon() || Dungeon.run.inBoss() || mc.player == null) return null;
        return MapItem.getSavedData(mc.player.getInventory().getItem(SLOT), mc.level);
    }

    @Override
    protected boolean moved() {
        boolean now = changed;
        changed = false;
        return now;
    }

    /** Quatro vezes por segundo, mesmo com o painel desligado: os avisos de sala também precisam. */
    private void read(Minecraft mc) {
        MapItemSavedData map = data();
        if (map == null) return;
        findMates();
        DungeonRooms.Room here = DungeonRooms.here();
        String secrets = Activity.roomSecrets();
        // O texto do jogo demora a trocar de sala: só vale se o total for o desta
        if (here != null && secrets.endsWith("/" + here.data.secrets())) found.put(here, secrets);
        int rooms = 31 * DungeonRooms.count() + found.hashCode();
        int next = Arrays.hashCode(map.colors);
        if (next == hash && rooms == known) {
            tell(mc, secrets);
            return;
        }
        if (next != hash) {
            grid = DungeonGrid.of(map.colors, POINTS);
            shapes = grid == null ? MapShapes.of(map.colors, POINTS) : List.of();
        }
        hash = next;
        known = rooms;
        changed = true;
        tell(mc, secrets);
    }

    private void tell(Minecraft mc, String secrets) {
        if (grid == null || !PaivaPack.config().roomAlerts) return;
        Cell here = DungeonGrid.cell(mc.player.getX(), mc.player.getZ());
        RoomProgress.News news = progress.map(grid, here, System.currentTimeMillis());
        if (progress.secrets(grid, here, secrets) != null) news = RoomProgress.News.SECRETS;
        if (news == RoomProgress.News.SECRETS) Alerts.show(t("Segredos completos", "Secrets complete"), Colors.READY);
        else if (news != null) Alerts.show(t("Sala limpa", "Room cleared"), Colors.WHITE);
    }

    /** O jogador e depois os outros, na ordem da lista do Tab, que é a ordem das marcas no mapa. */
    private void findMates() {
        Minecraft mc = Minecraft.getInstance();
        String me = mc.player.getGameProfile().name();
        List<Mate> now = new ArrayList<>();
        now.add(new Mate(me, Colors.WHITE, mc.player.getSkin()));
        for (Map.Entry<String, String> e : Party.classes(SkyBlock.tab().lines()).entrySet()) {
            int color = MenuHelp.color(e.getValue());
            if (e.getKey().equals(me)) {
                now.set(0, new Mate(me, color, mc.player.getSkin()));
                continue;
            }
            PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(e.getKey());
            now.add(new Mate(e.getKey(), color, info == null ? null : info.getSkin()));
        }
        mates = now;
    }

    @Override
    protected float extra() { return SIZE + ABOVE; }

    @Override
    protected void drawExtra(Ink ink, float left, float top, float u) {
        x = left;
        y = top + ABOVE * u;
        unit = SIZE * u / POINTS;
        for (MapShapes.Shape s : shapes) {
            block(ink, s.x(), s.y(), s.w(), s.h(), 0, Colors.argb(0.92, MapColor.getColorFromPackedId(s.color()) & 0xFFFFFF));
        }
        if (grid == null) return;
        int room = grid.room();
        int step = grid.step();
        for (DungeonGrid.Door d : grid.doors()) {
            float side = (room - DOOR) / 2F;
            float dx = grid.left() + d.from().col() * step + (d.down() ? side : room);
            float dy = grid.top() + d.from().row() * step + (d.down() ? room : side);
            block(ink, dx, dy, d.down() ? DOOR : step - room, d.down() ? step - room : DOOR, 0, Colors.argb(1, color(d.color())));
        }
        for (DungeonGrid.Room r : grid.rooms()) draw(ink, r, room, step);
        Type small = Style.LABEL.at(u);
        for (DungeonGrid.Room r : grid.rooms()) sign(ink, r, small);
    }

    private void draw(Ink ink, DungeonGrid.Room r, int room, int step) {
        int color = Colors.argb(1, color(r.color()));
        float round = 2.5F;
        int gap = step - room;
        for (Cell c : r.cells()) {
            float cx = grid.left() + c.col() * step;
            float cy = grid.top() + c.row() * step;
            block(ink, cx, cy, room, room, round, color);
            boolean right = r.cells().contains(new Cell(c.col() + 1, c.row()));
            boolean down = r.cells().contains(new Cell(c.col(), c.row() + 1));
            // Entra um pouco em cada quadrado, para cobrir os cantos redondos
            if (right) block(ink, cx + room - round, cy, gap + 2 * round, room, 0, color);
            if (down) block(ink, cx, cy + room - round, room, gap + 2 * round, 0, color);
            if (right && down && r.cells().contains(new Cell(c.col() + 1, c.row() + 1))) {
                block(ink, cx + room - round, cy + room - round, gap + 2 * round, gap + 2 * round, 0, color);
            }
        }
    }

    /** Medidas inteiras, para as partes de uma sala encostarem sem emenda. */
    private void block(Ink ink, float bx, float by, float w, float h, float round, int argb) {
        int left = Math.round(x + bx * unit);
        int top = Math.round(y + by * unit);
        int width = Math.round(x + (bx + w) * unit) - left;
        int height = Math.round(y + (by + h) * unit) - top;
        if (round > 0) ink.round(left, top, width, height, round * unit, argb);
        else ink.rect(left, top, width, height, argb);
    }

    private void sign(Ink ink, DungeonGrid.Room r, Type small) {
        if (r.color() == DungeonGrid.ENTRANCE || r.color() == DungeonGrid.BLOOD && r.mark() == Mark.NONE) return;
        float[] at = r.center();
        float cx = x + (grid.left() + at[0] * grid.step() + grid.room() / 2F) * unit;
        float cy = y + (grid.top() + at[1] * grid.step() + grid.room() / 2F) * unit;
        int color = switch (r.mark()) {
            case PERFECT -> Colors.argb(1, Colors.READY);
            case FAILED -> Colors.argb(1, Colors.DANGER);
            case DONE -> Colors.argb(1, Colors.WHITE);
            default -> Colors.argb(0.7, Colors.WHITE);
        };
        DungeonRooms.Room seen = null;
        for (Cell c : r.cells()) if (seen == null) seen = DungeonRooms.at(c.col(), c.row());
        String text = r.mark() == Mark.CLOSED ? "?" : "";
        if (seen != null && seen.data.secrets() > 0 && r.mark() != Mark.PERFECT && r.mark() != Mark.FAILED) {
            text = found.getOrDefault(seen, seen.data.secrets() + "");
        }
        if (!text.isEmpty()) {
            ink.shaded(small, text, cx - small.width(text) / 2, cy + 3 * unit, color);
            return;
        }
        float m = 3.2F * unit;
        float thick = Math.max(2, 1.5F * unit);
        if (r.mark() == Mark.FAILED) {
            ink.line(cx - m, cy - m, cx + m, cy + m, thick, color);
            ink.line(cx - m, cy + m, cx + m, cy - m, thick, color);
        } else if (r.mark() != Mark.NONE) {
            ink.line(cx - m * 1.1F, cy + m * 0.1F, cx - m * 0.25F, cy + m * 0.9F, thick, color);
            ink.line(cx - m * 0.25F, cy + m * 0.9F, cx + m * 1.2F, cy - m * 0.8F, thick, color);
        }
    }

    private static int color(byte map) {
        return switch (map) {
            case DungeonGrid.ENTRANCE -> 0x4FA877;
            case DungeonGrid.BLOOD -> 0xC24A55;
            case DungeonGrid.UNKNOWN -> 0x45434C;
            case DungeonGrid.WITHER -> 0x121116;
            case 63 -> 0x7A6252;
            case 82 -> 0xE59BC0;
            case 62 -> 0xD08548;
            case 74 -> 0xCDB64C;
            case 66 -> 0x9A66CF;
            default -> MapColor.getColorFromPackedId(map) & 0xFFFFFF;
        };
    }

    // ---- as pessoas andam a cada quadro; o resto do desenho fica pronto

    @Override
    protected void over(GuiGraphicsExtractor g) {
        MapItemSavedData map = data();
        if (map == null || unit == 0 || mates.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        boolean names = LEAPS.contains(SkyBlockItem.id(mc.player.getMainHandItem()));
        float u = unit * POINTS / SIZE;
        float face = Math.round(FACE * u);
        Type small = Style.LABEL.at(u);
        List<Face> faces = new ArrayList<>();
        over.start();
        int other = 1;
        for (MapDecoration d : map.getDecorations()) {
            boolean me = d.type().equals(MapDecorationTypes.FRAME);
            Mate mate = me ? mates.getFirst() : other < mates.size() ? mates.get(other++) : null;
            float px = d.x() / 2F + 64;
            float py = d.y() / 2F + 64;
            float turn = d.rot() * 22.5F;
            Player near = me ? mc.player : mate == null ? null : named(mc, mate.name);
            if (near != null && grid != null) { // o mapa atualiza aos saltos; quem está perto anda liso
                float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
                Vec3 at = near.getPosition(delta);
                float nx = grid.x(at.x);
                float ny = grid.y(at.z);
                if (Math.hypot(nx - px, ny - py) < 2 * grid.step()) {
                    px = nx;
                    py = ny;
                    turn = near.getViewYRot(delta);
                }
            }
            if (px < 0 || py < 0 || px > POINTS || py > POINTS) continue;
            float cx = x + px * unit;
            float cy = y + py * unit;
            int color = Colors.argb(1, mate == null ? Colors.WHITE : mate.color);
            double way = Math.toRadians(turn);
            float dx = -(float) Math.sin(way);
            float dy = (float) Math.cos(way);
            float edge = face * 0.62F;
            over.line(cx + dx * edge, cy + dy * edge, cx + dx * (edge + 5 * u), cy + dy * (edge + 5 * u), 3 * u, color);
            float rim = Math.max(1, Math.round(1.6F * u));
            over.round(cx - face / 2 - rim, cy - face / 2 - rim, face + 2 * rim, face + 2 * rim, 3 * u, color);
            if (mate != null && mate.skin != null) faces.add(new Face(mate.skin, Math.round(cx - face / 2), Math.round(cy - face / 2)));
            if (names && mate != null && !me) over.shaded(small, mate.name, cx - small.width(mate.name) / 2, cy + face / 2 + 12 * u, color);
        }
        over.show(g);
        float screen = 1F / mc.getWindow().getGuiScale();
        g.pose().pushMatrix();
        g.pose().scale(screen);
        for (Face f : faces) PlayerFaceExtractor.extractRenderState(g, f.skin, f.x, f.y, (int) face);
        g.pose().popMatrix();
    }

    private record Face(PlayerSkin skin, int x, int y) { }

    private static Player named(Minecraft mc, String name) {
        for (Player p : mc.level.players()) if (p.getGameProfile().name().equals(name)) return p;
        return null;
    }
}
