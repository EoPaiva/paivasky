package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Door;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.DungeonGrid.Room;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Uma dungeon para assistir depois: o mapa em cada momento e por onde cada um andou, até a porta do boss. */
public final class Replay {
    /** @param color a cor da classe */
    public record Person(String name, int color) { }

    /** O mapa a partir deste momento, em ms de corrida. */
    public record Scene(int at, DungeonGrid grid) { }

    /** Uma sala que ficou pronta, e quem estava nela. */
    public record Clear(int at, Room room, List<Integer> who) { }

    /**
     * @param rooms quantas salas ficaram prontas com a pessoa dentro
     * @param alone quantas dessas ela fez sem ninguém
     * @param idle  os ms que ela passou em salas que já estavam prontas
     */
    public record Share(int rooms, int alone, int idle) { }

    /** De quanto em quanto tempo as posições são anotadas. */
    public static final int STEP = 500;
    private static final int MOST_FRAMES = 60 * 60 * 1000 / STEP;
    private static final int MOST_SCENES = 2000;
    private static final int MOST_PEOPLE = 5;
    private static final int GRID = 6;
    /** O mapa demora a mudar: quem acabou de sair também limpou a sala. */
    private static final int LATE = 4000;
    private static final int FORMAT = 1;

    private final List<Person> people = new ArrayList<>();
    private final List<Scene> scenes = new ArrayList<>();
    /** Para cada momento, o ponto do mapa de cada pessoa em meios pontos; 0 e 0 é quem não apareceu. */
    private final List<byte[]> frames = new ArrayList<>();
    private final Map<Cell, String> names = new HashMap<>();

    public List<Person> people() { return people; }

    public List<Scene> scenes() { return scenes; }

    /** O nome da sala que está neste quadrado, ou nulo se o jogador não chegou perto dela. */
    public String name(Cell cell) { return names.get(cell); }

    public void name(Cell cell, String name) { names.put(cell, name); }

    public boolean empty() { return scenes.isEmpty() || frames.size() < 2; }

    /** Quanto tempo há para assistir, em ms. */
    public int length() { return Math.max(0, (frames.size() - 1) * STEP); }

    public void scene(long at, DungeonGrid grid) {
        if (scenes.size() < MOST_SCENES) scenes.add(new Scene((int) Math.min(at, MOST_FRAMES * (long) STEP), grid));
    }

    /**
     * Anota onde estão as pessoas. Pode ser chamado a qualquer hora: guarda uma posição por passo e repete a última no que faltou.
     *
     * @param now    as pessoas de agora, na ordem dos pontos
     * @param points o x e o y de cada uma no mapa, ou nulo
     */
    public void frame(long at, List<Person> now, List<float[]> points) {
        int index = (int) Math.min(at / STEP, MOST_FRAMES);
        if (index < frames.size() || index >= MOST_FRAMES) return;
        byte[] spots = new byte[MOST_PEOPLE * 2];
        for (int i = 0; i < now.size(); i++) {
            float[] p = i < points.size() ? points.get(i) : null;
            int who = who(now.get(i));
            if (who < 0 || p == null) continue;
            spots[who * 2] = (byte) Math.clamp(Math.round(p[0] * 2), 1, 255);
            spots[who * 2 + 1] = (byte) Math.clamp(Math.round(p[1] * 2), 1, 255);
        }
        byte[] fill = frames.isEmpty() ? spots : frames.getLast();
        while (frames.size() < index) frames.add(fill);
        frames.add(spots);
    }

    /** A classe só aparece um pouco depois do nome. */
    private int who(Person p) {
        for (int i = 0; i < people.size(); i++) {
            if (!people.get(i).name.equals(p.name)) continue;
            people.set(i, p);
            return i;
        }
        if (people.size() == MOST_PEOPLE) return -1;
        people.add(p);
        return people.size() - 1;
    }

    /** Onde a pessoa estava, em pontos do mapa; nulo se ela não aparecia. */
    public float[] at(int who, double ms) {
        if (frames.isEmpty()) return null;
        double place = Math.clamp(ms / STEP, 0, frames.size() - 1);
        int i = (int) place;
        float[] a = point(frames.get(i), who);
        float[] b = point(frames.get(Math.min(i + 1, frames.size() - 1)), who);
        if (a == null || b == null) return a;
        float part = (float) (place - i);
        return new float[] {a[0] + (b[0] - a[0]) * part, a[1] + (b[1] - a[1]) * part};
    }

    private static float[] point(byte[] frame, int who) {
        int x = frame[who * 2] & 0xFF;
        int y = frame[who * 2 + 1] & 0xFF;
        return x == 0 && y == 0 ? null : new float[] {x / 2F, y / 2F};
    }

    /** O mapa deste momento, ou nulo antes do primeiro. */
    public DungeonGrid grid(double ms) {
        DungeonGrid now = scenes.isEmpty() ? null : scenes.getFirst().grid;
        for (Scene s : scenes) {
            if (s.at > ms) break;
            now = s.grid;
        }
        return now;
    }

    /** Quantas salas estavam prontas neste momento. */
    public int done(double ms) {
        DungeonGrid grid = grid(ms);
        return grid == null ? 0 : (int) grid.rooms().stream().filter(Replay::done).count();
    }

    private static boolean done(Room r) { return r.mark() == Mark.DONE || r.mark() == Mark.PERFECT; }

    private static Room room(DungeonGrid grid, float[] p) {
        if (grid == null || p == null) return null;
        Cell cell = grid.at(p[0], p[1]);
        for (Room r : grid.rooms()) if (r.cells().contains(cell)) return r;
        return null;
    }

    /** As salas na ordem em que ficaram prontas. */
    public List<Clear> clears() {
        List<Clear> all = new ArrayList<>();
        Set<Cell> told = new HashSet<>();
        for (int n = 0; n < scenes.size(); n++) {
            Scene s = scenes.get(n);
            for (Room r : s.grid.rooms()) {
                if (!done(r) || r.cells().stream().anyMatch(told::contains)) continue;
                told.addAll(r.cells());
                if (n == 0) continue; // já estava pronta quando a gravação começou
                List<Integer> who = new ArrayList<>();
                for (int p = 0; p < people.size(); p++) {
                    for (int at = s.at; at >= Math.max(0, s.at - LATE) && !who.contains(p); at -= STEP) {
                        float[] spot = at(p, at);
                        if (spot != null && r.cells().contains(s.grid.at(spot[0], spot[1]))) who.add(p);
                    }
                }
                all.add(new Clear(s.at, r, who));
            }
        }
        return all;
    }

    /** A parte de cada pessoa, na ordem de {@link #people}. */
    public List<Share> shares() {
        List<Clear> clears = clears();
        int[] idle = new int[people.size()];
        int scene = 0;
        for (int i = 0; i < frames.size(); i++) {
            while (scene + 1 < scenes.size() && scenes.get(scene + 1).at <= i * STEP) scene++;
            for (int p = 0; p < people.size(); p++) {
                Room r = scenes.isEmpty() ? null : room(scenes.get(scene).grid, point(frames.get(i), p));
                if (r != null && done(r)) idle[p] += STEP;
            }
        }
        List<Share> all = new ArrayList<>();
        for (int p = 0; p < people.size(); p++) {
            int who = p;
            all.add(new Share((int) clears.stream().filter(c -> c.who.contains(who)).count(), (int) clears.stream().filter(c -> c.who.equals(List.of(who))).count(), idle[p]));
        }
        return all;
    }

    // ---- o arquivo

    public void save(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(bytes))) {
            out.writeByte(FORMAT);
            out.writeByte(people.size());
            for (Person p : people) {
                out.writeUTF(p.name);
                out.writeInt(p.color);
            }
            out.writeShort(names.size());
            for (Map.Entry<Cell, String> e : names.entrySet()) {
                cell(out, e.getKey());
                out.writeUTF(e.getValue());
            }
            out.writeShort(scenes.size());
            for (Scene s : scenes) scene(out, s);
            out.writeInt(frames.size());
            for (byte[] f : frames) out.write(f);
        }
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        Files.write(temp, bytes.toByteArray());
        Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void cell(DataOutputStream out, Cell c) throws IOException { out.writeByte(c.row() * GRID + c.col()); }

    private static Cell cell(DataInputStream in) throws IOException {
        int at = in.readUnsignedByte();
        if (at >= GRID * GRID) throw new IOException("quadrado " + at);
        return new Cell(at % GRID, at / GRID);
    }

    private static void scene(DataOutputStream out, Scene s) throws IOException {
        out.writeInt(s.at);
        out.writeByte(s.grid.left());
        out.writeByte(s.grid.top());
        out.writeByte(s.grid.room());
        out.writeByte(s.grid.rooms().size());
        for (Room r : s.grid.rooms()) {
            out.writeByte(r.color());
            out.writeByte(r.mark().ordinal());
            out.writeByte(r.cells().size());
            for (Cell c : r.cells()) cell(out, c);
        }
        out.writeByte(s.grid.doors().size());
        for (Door d : s.grid.doors()) {
            cell(out, d.from());
            out.writeBoolean(d.down());
            out.writeByte(d.color());
        }
    }

    private static Scene scene(DataInputStream in) throws IOException {
        int at = in.readInt();
        int left = in.readUnsignedByte();
        int top = in.readUnsignedByte();
        int room = in.readUnsignedByte();
        List<Room> rooms = new ArrayList<>();
        for (int n = in.readUnsignedByte(); n > 0; n--) {
            byte color = in.readByte();
            Mark mark = Mark.values()[in.readUnsignedByte()];
            List<Cell> cells = new ArrayList<>();
            for (int c = in.readUnsignedByte(); c > 0; c--) cells.add(cell(in));
            rooms.add(new Room(color, cells, mark));
        }
        List<Door> doors = new ArrayList<>();
        for (int n = in.readUnsignedByte(); n > 0; n--) doors.add(new Door(cell(in), in.readBoolean(), in.readByte()));
        return new Scene(at, new DungeonGrid(left, top, room, rooms, doors));
    }

    /** Nulo se não há arquivo ou se ele está estragado. */
    public static Replay load(Path path) {
        if (!Files.exists(path)) return null;
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(Files.newInputStream(path)))) {
            if (in.readByte() != FORMAT) return null;
            Replay all = new Replay();
            int people = in.readUnsignedByte();
            if (people > MOST_PEOPLE) return null;
            for (int i = 0; i < people; i++) all.people.add(new Person(in.readUTF(), in.readInt()));
            for (int n = in.readUnsignedShort(); n > 0; n--) all.names.put(cell(in), in.readUTF());
            int scenes = in.readUnsignedShort();
            if (scenes > MOST_SCENES) return null;
            for (int i = 0; i < scenes; i++) all.scenes.add(scene(in));
            int frames = in.readInt();
            if (frames < 0 || frames > MOST_FRAMES) return null;
            for (int i = 0; i < frames; i++) {
                byte[] spots = new byte[MOST_PEOPLE * 2];
                in.readFully(spots);
                all.frames.add(spots);
            }
            return all.empty() ? null : all;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
