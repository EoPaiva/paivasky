package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.DungeonGrid;
import com.exemplo.paivapack.core.DungeonGrid.Cell;
import com.exemplo.paivapack.core.DungeonGrid.Mark;
import com.exemplo.paivapack.core.Replay;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.core.RunLog;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.GridPaint;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.glfw.GLFW;

/** A corrida de novo, no mapa: por onde cada um andou e quando cada sala ficou pronta. */
public final class ReplayScreen extends InkScreen {
    private static final int[] SPEEDS = {5, 15, 40};
    /** Quanto do caminho fica atrás de cada pessoa, em ms de corrida. */
    private static final int TRAIL = 12_000;
    /** Um passo maior do que isto, em pontos do mapa, é um pulo para outra pessoa. */
    private static final double LEAP = 24;
    private static final float ROW = 58;
    private static final float CLEAR = 46;
    private static int speed = 1;
    private final RunLog.Run run;
    private final Replay replay;
    private final List<Replay.Clear> clears;
    private final List<Replay.Share> shares;
    /** O canto e o tamanho da parte usada do mapa, em pontos. */
    private float minX = 128;
    private float minY = 128;
    private float wide;
    private float high;
    private double now;
    private boolean playing = true;
    private boolean pulling;
    /** Quem foi escolhido na lista, ou -1 para todos. */
    private int chosen = -1;
    private float barX;
    private float barW;
    private float barY;

    public ReplayScreen(Screen parent, RunLog.Run run, Replay replay) {
        super("PaivaSky", parent);
        this.run = run;
        this.replay = replay;
        clears = replay.clears();
        shares = replay.shares();
        DungeonGrid last = replay.scenes().getLast().grid();
        for (DungeonGrid.Room r : last.rooms()) for (Cell c : r.cells()) {
            float cx = last.left() + c.col() * last.step();
            float cy = last.top() + c.row() * last.step();
            minX = Math.min(minX, cx);
            minY = Math.min(minY, cy);
            wide = Math.max(wide, cx + last.room());
            high = Math.max(high, cy + last.room());
        }
        wide -= minX;
        high -= minY;
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        if (playing && !pulling) now = Math.min(replay.length(), now + seconds * 1000 * SPEEDS[speed]);
        boolean tall = h / s >= 860;
        boolean large = w / s >= 1500;
        float margin = (large ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        String back = t("Raio-X", "Report");
        word("back", back, w - margin - Style.BODY.at(s).width(back), top, false, this::onClose);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, run.floor + t(" em ", " in ") + SkyTime.clock(run.time), margin, base, Colors.WHITE);
        float from = base + (tall ? 62 : 34) * s;
        float foot = h - (tall ? 64 : 30) * s;
        float bottom = foot - (tall ? 86 : 62) * s;
        float side = (large ? 320 : 210) * s;
        people(margin, from, side);
        float right = w - margin;
        float list = (large ? 330 : 220) * s;
        clears(right - list, from, list, bottom);
        float gap = (large ? 90 : 36) * s;
        map(margin + side + gap, from - 14 * s, right - list - gap, bottom);
        time(margin, right, foot);
    }

    // ---- as pessoas

    private void people(float x, float from, float width) {
        Type body = Style.BODY.at(s);
        Type label = Style.LABEL.at(s);
        float y = from;
        for (int i = 0; i < replay.people().size(); i++) {
            Replay.Person p = replay.people().get(i);
            Replay.Share share = shares.get(i);
            int who = i;
            boolean over = spot("who:" + i, x, y - 20 * s, width, (ROW - 6) * s, () -> chosen = chosen == who ? -1 : who);
            double strong = chosen < 0 || chosen == i || over ? 1 : 0.4;
            ink.dot(x, y - 9 * s, 9 * s, Colors.argb(strong, p.color()));
            ink.text(body, body.fit(p.name(), width - 20 * s), x + 20 * s, y, Colors.argb(strong, Colors.WHITE));
            String rooms = share.rooms() + (share.rooms() == 1 ? t(" sala", " room") : t(" salas", " rooms")) + (share.alone() > 0 ? ", " + share.alone() + t(" só", " solo") : "");
            String idle = share.idle() >= 1000 ? ", " + SkyTime.clock(share.idle()) + t(" em sala pronta", " in done rooms") : "";
            ink.text(label, label.fit(rooms + idle, width - 20 * s), x + 20 * s, y + 20 * s, Colors.argb(strong, Colors.DIM));
            if (over) tip(List.of(p.name(), share.rooms() + t(" salas ficaram prontas com a pessoa dentro", " rooms were finished with them inside"),
                    share.alone() + t(" delas sem mais ninguém", " of them with nobody else"), SkyTime.clock(share.idle()) + t(" dentro de salas que já estavam prontas", " inside rooms that were already done")));
            y += ROW * s;
        }
    }

    // ---- as salas prontas

    private String name(DungeonGrid.Room room) {
        for (Cell c : room.cells()) if (replay.name(c) != null) return RoomBook.name(replay.name(c));
        return switch (room.color()) {
            case 66 -> t("Enigma", "Puzzle");
            case 62 -> t("Armadilha", "Trap");
            case 74 -> "Miniboss";
            case 82 -> t("Fada", "Fairy");
            case DungeonGrid.BLOOD -> t("Sala do sangue", "Blood room");
            default -> t("Sala", "Room");
        };
    }

    private void clears(float x, float from, float width, float bottom) {
        Type body = Style.BODY.at(s);
        Type label = Style.LABEL.at(s);
        float start = from - 20 * s;
        List<Replay.Clear> seen = clears.stream().filter(c -> chosen < 0 || c.who().contains(chosen)).toList();
        window(start, bottom);
        float y = start - scroll;
        for (Replay.Clear c : seen) {
            if (y < bottom && y + CLEAR * s > start) {
                boolean past = c.at() <= now;
                boolean over = spot("clear:" + clears.indexOf(c), x, y, width, CLEAR * s, () -> now = Math.max(0, c.at() - 3000));
                double strong = over ? 1 : past ? 0.95 : 0.4;
                String at = SkyTime.clock(c.at());
                ink.text(label, at, x + width - label.width(at), y + 20 * s, Colors.argb(strong, Colors.DIM));
                ink.text(body, body.fit(name(c.room()), width - label.width(at) - 14 * s), x, y + 20 * s, Colors.argb(strong, c.room().mark() == Mark.PERFECT ? Colors.READY : Colors.WHITE));
                String who = c.who().stream().map(i -> replay.people().get(i).name()).collect(Collectors.joining(", "));
                ink.text(label, label.fit(who, width), x, y + 37 * s, Colors.argb(strong, Colors.DIM));
            }
            y += CLEAR * s;
        }
        noWindow();
        float content = y + scroll - start;
        furthest = Math.max(0, content - (bottom - start));
        rail(x + width + 18 * s, start, bottom, content);
    }

    // ---- o mapa

    private void map(float x, float top, float right, float bottom) {
        DungeonGrid grid = replay.grid(now);
        float unit = Math.min((right - x) / wide, (bottom - top) / high);
        float left = x + (right - x - wide * unit) / 2 - minX * unit;
        float up = top + (bottom - top - high * unit) / 2 - minY * unit;
        GridPaint paint = new GridPaint(ink, left, up, unit, grid);
        paint.all(Style.LABEL.at(s), r -> r.mark() == Mark.CLOSED ? "?" : "");
        for (Replay.Clear c : clears) {
            double age = (now - c.at()) / (1000.0 * SPEEDS[speed]);
            if (age >= 0 && age < 0.9) paint.outline(c.room(), Math.max(1.5F, 2 * s), Colors.argb(1 - age / 0.9, Colors.WHITE));
        }
        for (int i = 0; i < replay.people().size(); i++) if (i != chosen) person(i, left, up, unit);
        if (chosen >= 0) person(chosen, left, up, unit);
        DungeonGrid.Room under = null;
        Cell at = grid.at((mx - left) / unit, (my - up) / unit);
        for (DungeonGrid.Room r : grid.rooms()) if (r.cells().contains(at)) under = r;
        if (under != null && over(x, top, right - x, bottom - top)) tip(List.of(name(under)));
    }

    private void person(int who, float left, float up, float unit) {
        double strong = chosen < 0 || chosen == who ? 1 : 0.25;
        int color = replay.people().get(who).color();
        // Quem foi escolhido mostra o caminho inteiro até aqui
        double from = chosen == who ? 0 : Math.max(0, now - TRAIL);
        float[] before = replay.at(who, from);
        for (double ms = from + Replay.STEP; ms <= now; ms += Replay.STEP) {
            float[] p = replay.at(who, ms);
            if (p != null && before != null && Math.hypot(p[0] - before[0], p[1] - before[1]) < LEAP) {
                double fade = chosen == who ? 0.75 : 0.8 * (1 - (now - ms) / TRAIL);
                ink.line(left + before[0] * unit, up + before[1] * unit, left + p[0] * unit, up + p[1] * unit, Math.max(1.5F, 2 * s), Colors.argb(strong * fade, color));
            }
            before = p;
        }
        float[] p = replay.at(who, now);
        if (p == null) return;
        float px = left + p[0] * unit;
        float py = up + p[1] * unit;
        float size = 13 * s;
        ink.dot(px - size / 2 - 2 * s, py - size / 2 - 2 * s, size + 4 * s, Colors.argb(strong, Colors.BLACK));
        ink.dot(px - size / 2, py - size / 2, size, Colors.argb(strong, color));
        Type label = Style.LABEL.at(s);
        String name = replay.people().get(who).name();
        ink.shaded(label, name, px - label.width(name) / 2, py - 13 * s, Colors.argb(strong, Colors.WHITE));
    }

    // ---- a linha do tempo

    private void time(float x, float right, float foot) {
        Type value = Style.VALUE.at(s);
        boolean over = now >= replay.length();
        String play = over ? t("De novo", "Again") : playing ? t("Pausar", "Pause") : t("Tocar", "Play");
        word("play", play, x, foot, true, this::toggle);
        float at = x + 90 * s;
        for (int i = 0; i < SPEEDS.length; i++) {
            int n = i;
            at = word("speed:" + i, SPEEDS[i] + "x", at, foot, speed == i, () -> speed = n) + 20 * s;
        }
        String clock = SkyTime.clock((long) now) + " / " + SkyTime.clock(replay.length());
        ink.text(value, clock, right - value.width(clock), foot, 0xFFFFFFFF);

        barX = x;
        barW = right - x;
        barY = foot - 42 * s;
        spot("time", barX, barY - 14 * s, barW, 28 * s, () -> { });
        float part = replay.length() == 0 ? 0 : (float) (now / replay.length());
        bar(barX, barY, barW, part, Colors.WHITE, 1);
        for (Replay.Clear c : clears) {
            if (chosen >= 0 && !c.who().contains(chosen)) continue;
            ink.rect(place(c.at()), barY - 9 * s, line(), 7 * s, Colors.argb(0.8, c.room().mark() == Mark.PERFECT ? Colors.READY : Colors.WHITE));
        }
        for (RunLog.Fall f : run.falls) if (f.at() <= replay.length()) ink.dot(place(f.at()) - 3 * s, barY + 7 * s, 6 * s, Colors.argb(1, Colors.DANGER));
        float r = (pulling || over(barX, barY - 14 * s, barW, 28 * s) ? 7 : 5) * s;
        ink.dot(barX + barW * part - r, barY + s - r, 2 * r, 0xFFFFFFFF);
        if (!pulling && over(barX, barY - 14 * s, barW, 28 * s)) {
            RunLog.Fall near = run.falls.stream().filter(f -> f.at() <= replay.length() && Math.abs(place(f.at()) - mx) < 7 * s).findFirst().orElse(null);
            if (near != null) tip(List.of(near.who() + t(" morreu", " died"), SkyTime.clock(near.at()) + (near.by().isEmpty() ? "" : ", " + near.by())));
        }
    }

    private float place(long ms) { return barX + barW * ms / Math.max(1, replay.length()); }

    private void toggle() {
        if (now >= replay.length()) {
            now = 0;
            playing = true;
        } else playing = !playing;
    }

    private void pull(double x) { now = Math.clamp((x * minecraft.getWindow().getGuiScale() - barX) / barW, 0, 1) * replay.length(); }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && over(barX, barY - 14 * s, barW, 28 * s)) {
            pulling = true;
            pull(event.x());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!pulling) return false;
        pull(event.x());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        pulling = false;
        return true;
    }

    @Override
    protected boolean key(int key) {
        switch (key) {
            case GLFW.GLFW_KEY_SPACE -> toggle();
            case GLFW.GLFW_KEY_LEFT -> now = Math.max(0, now - 10_000);
            case GLFW.GLFW_KEY_RIGHT -> now = Math.min(replay.length(), now + 10_000);
            default -> { return false; }
        }
        return true;
    }
}
