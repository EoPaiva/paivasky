package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.DungeonData;
import com.exemplo.paivapack.core.DungeonData.Secret;
import com.exemplo.paivapack.core.DungeonData.Step;
import com.exemplo.paivapack.core.Ghost;
import com.exemplo.paivapack.core.RoomBook;
import com.exemplo.paivapack.core.RoomShape;
import com.exemplo.paivapack.core.RoomView;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.world.DungeonRooms;
import com.exemplo.paivapack.world.DungeonRoute;
import com.exemplo.paivapack.world.RoomGhost;
import com.exemplo.paivapack.world.RoomScan;
import com.exemplo.paivapack.world.RouteRecorder;
import com.exemplo.paivapack.world.RunCoach;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.glfw.GLFW;

/** /salas: a rota de cada sala em 3D, um passo por vez, com os secrets que o jogador costuma esquecer. */
public final class RoomScreen extends InkScreen {
    private static final float ROW = 34;
    private static final double SPIN = 0.12;
    /** Quantos blocos por segundo o ponto anda na rota. */
    private static final double WALK = 14;
    private static final int SAMPLE = 4;
    private final Map<String, RoomBook.Room> known = new HashMap<>();
    private List<DungeonData.Room> rooms;
    private String wanted;
    private String search = "";
    private DungeonData.Room room;
    private List<List<Step>> routes = List.of();
    private int route;
    /** A primeira rota da lista é a que o jogador gravou. */
    private boolean mine;
    private int step;
    /** A melhor passagem do jogador, em segundos de verdade; {@code trace} são os pontos dela, um a cada {@link #SAMPLE} tiques. */
    private Ghost pass;
    private List<double[]> trace = List.of();
    private boolean race;
    private double clock;
    private List<Secret> secrets = List.of();
    private List<Secret> forgotten = List.of();
    private List<RoomShape.Edge> floor = List.of();
    private final RoomView view = new RoomView();
    private boolean touched;
    private boolean turning;
    private double walked;
    private float viewX;
    private float viewY;
    private float viewW;
    private float viewH;

    /** @param wanted o nome da sala a abrir, ou nulo */
    public RoomScreen(Screen parent, String wanted) {
        super("PaivaSky", parent);
        this.wanted = wanted;
    }

    private static String key(String name) { return RoomBook.name(name).toLowerCase(Locale.ROOT); }

    private void load(DungeonData data) {
        for (RoomBook.Room r : RunCoach.rooms()) known.put(r.name(), r);
        rooms = new ArrayList<>(data.rooms().stream().filter(r -> !data.routes(r.name()).isEmpty() || RouteRecorder.of(r.name()) != null || !data.secrets(r.name()).isEmpty()).toList());
        rooms.sort(Comparator.<DungeonData.Room>comparingLong(r -> known.containsKey(r.name()) ? -known.get(r.name()).missed() : 1).thenComparing(r -> RoomBook.name(r.name())));
        if (rooms.isEmpty()) return;
        DungeonData.Room first = rooms.getFirst();
        if (wanted != null) {
            String name = wanted.toLowerCase(Locale.ROOT);
            DungeonData.Room found = rooms.stream().filter(r -> r.name().equalsIgnoreCase(name) || key(r.name()).equals(name)).findFirst()
                    .orElse(rooms.stream().filter(r -> key(r.name()).contains(name)).findFirst().orElse(null));
            if (found == null) search = wanted;
            else first = found;
        }
        open(data, first);
    }

    private void open(DungeonData data, DungeonData.Room next) {
        room = next;
        routes = new ArrayList<>(data.routes(next.name()).stream().filter(r -> !r.isEmpty()).toList());
        List<Step> own = RouteRecorder.of(next.name());
        mine = own != null;
        if (mine) routes.addFirst(own);
        route = 0;
        step = 0;
        walked = 0;
        secrets = data.secrets(next.name());
        RoomBook book = RunCoach.book();
        forgotten = secrets.stream().filter(s -> book.forgets(next.name(), RunCoach.place(s)) > 0).toList();
        List<int[]> feet = new ArrayList<>();
        List<double[]> all = new ArrayList<>();
        for (List<Step> r : routes) for (Step s : r) {
            if (s.path() != null) for (int[] p : s.path()) {
                feet.add(p);
                all.add(new double[] {p[0], p[1], p[2]});
            }
            all.add(new double[] {s.at()[0], s.at()[1], s.at()[2]});
        }
        for (Secret s : secrets) all.add(new double[] {s.x(), s.y(), s.z()});
        RoomShape shape = RoomScan.load(next.name());
        floor = shape == null ? List.of() : shape.floor(feet);
        for (RoomShape.Edge e : floor) {
            all.add(new double[] {e.x0(), e.y(), e.z0()});
            all.add(new double[] {e.x1(), e.y(), e.z1()});
        }
        pass = RoomGhost.of(next.name());
        race = pass != null && routes.isEmpty();
        clock = 0;
        trace = new ArrayList<>();
        if (pass != null) for (int i = 0; i <= pass.ticks(); i += SAMPLE) trace.add(middle(pass.at(i)));
        all.addAll(trace);
        view.look(all);
    }

    /** O fantasma conta do meio dos blocos; o desenho, do canto. */
    private static double[] middle(double[] p) { return new double[] {p[0] + 0.5, p[1] + 0.15, p[2] + 0.5}; }

    private List<Step> steps() { return routes.isEmpty() ? List.of() : routes.get(route); }

    private void go(int to) {
        if (steps().isEmpty()) return;
        race = false;
        step = Math.floorMod(to, steps().size());
        walked = 0;
    }

    @Override
    protected void typed(String text) {
        search = text;
        scrollTo = 0;
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, room == null ? t("Salas", "Rooms") : RoomBook.name(room.name()), margin, base, Colors.WHITE);
        float from = base + (tall ? 52 : 32) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        DungeonData data = DungeonRooms.ready();
        if (data == null) {
            ink.text(Style.BODY.at(s), t("Abrindo as salas...", "Loading the rooms..."), margin, from + 22 * s, Colors.argb(1, Colors.DIM));
            return;
        }
        if (rooms == null) load(data);
        float side = (wide ? 320 : 230) * s;
        list(data, margin, from, side, bottom);
        if (room == null) return;
        float x = margin + side + (wide ? 90 : 46) * s;
        facts(x, base, w - margin);
        float words = bottom - (tall ? 92 : 74) * s;
        viewX = x;
        viewY = from - 10 * s;
        viewW = w - margin - x;
        viewH = words - 26 * s - viewY;
        if (!touched) view.turn(SPIN * seconds, 0);
        view.frame(viewX, viewY + 8 * s, viewW, viewH - 16 * s);
        ink.clip(viewX, viewY, viewW, viewH);
        scene();
        ink.noClip();
        words(x, words, bottom);
    }

    private void list(DungeonData data, float x, float from, float width, float bottom) {
        field("find", search, t("Buscar sala", "Search room"), x, from - 14 * s, width, 24, text -> search = text);
        float start = from + 44 * s;
        String name = search.toLowerCase(Locale.ROOT).strip();
        List<DungeonData.Room> found = rooms.stream().filter(r -> key(r.name()).contains(name)).toList();
        Type body = Style.BODY.at(s);
        if (found.isEmpty()) {
            furthest = 0;
            ink.text(body, t("Nenhuma sala com esse nome.", "No room with that name."), x, start + 22 * s, Colors.argb(1, Colors.DIM));
            return;
        }
        window(start, bottom);
        float y = start - scroll;
        for (DungeonData.Room r : found) {
            if (y < bottom && y + ROW * s > start) {
                boolean on = r == room;
                boolean over = spot("room:" + r.name(), x, y, width, ROW * s, () -> {
                    input = null;
                    open(data, r);
                });
                RoomBook.Room stats = known.get(r.name());
                long missed = stats == null ? 0 : stats.missed();
                String number = missed > 0 ? t("esqueceu ", "missed ") + missed + "x" : stats != null ? SkyTime.clock(stats.average()) : "";
                float right = x + width - Style.LABEL.at(s).width(number);
                ink.text(Style.LABEL.at(s), number, right, y + 22 * s, Colors.argb(1, missed > 0 ? Colors.MYTHIC : Colors.DIM));
                ink.text(body, body.fit(RoomBook.name(r.name()), right - x - 10 * s), x, y + 22 * s, Colors.argb(on || over ? 1 : 0.6, Colors.WHITE));
                if (on) ink.rect(x, y + ROW * s - line(), width, line(), Colors.argb(0.6, Colors.WHITE));
            }
            y += ROW * s;
        }
        noWindow();
        float content = y + scroll - start;
        furthest = Math.max(0, content - (bottom - start));
        rail(x + width + 18 * s, start, bottom, content);
    }

    /** O que o jogador já fez nesta sala, à direita do título. */
    private void facts(float x, float base, float right) {
        RoomBook.Room stats = known.get(room.name());
        float at = right;
        at = fact("Secrets", "" + room.secrets(), Colors.WHITE, at, base);
        if (stats == null) return;
        if (stats.best() > 0) at = fact(t("Recorde", "Best"), SkyTime.clock(stats.best()), Colors.READY, at, base);
        at = fact(t("Seu tempo", "Your time"), SkyTime.clock(stats.average()), Colors.WHITE, at, base);
        if (at - 60 * s > x) fact(t("Visitas", "Visits"), "" + stats.times(), Colors.WHITE, at, base);
    }

    private float fact(String name, String value, int color, float right, float base) {
        Type label = Style.LABEL.at(s);
        Type number = Style.ROW.at(s);
        float x = right - Math.max(label.width(name), number.width(value));
        ink.text(label, name, x, base - 26 * s, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x, base, Colors.argb(1, color));
        return x - 30 * s;
    }

    // ---- a sala

    private void scene() {
        for (RoomShape.Edge e : floor) line(e.x0(), e.y(), e.z0(), e.x1(), e.y(), e.z1(), 1, Colors.argb(0.2, Colors.WHITE));
        List<Step> steps = steps();
        for (Secret one : secrets) {
            boolean missed = forgotten.contains(one);
            box(one.x(), one.y(), one.z(), missed ? Colors.MYTHIC : DungeonRoute.SECRET, missed ? 0.95 : 0.35);
        }
        if (race) {
            race();
            return;
        }
        double[] from = null;
        for (int i = 0; i < steps.size(); i++) {
            Step one = steps.get(i);
            List<double[]> way = way(one, from);
            from = way.getLast();
            if (i == step) continue;
            for (int p = 1; p < way.size(); p++) line(way.get(p - 1), way.get(p), 1, Colors.argb(i < step ? 0.3 : 0.13, Colors.MOON));
        }
        if (steps.isEmpty()) return;
        Step now = steps.get(step);
        List<double[]> way = way(now, step == 0 ? null : way(steps.get(step - 1), null).getLast());
        double length = 0;
        for (int p = 1; p < way.size(); p++) {
            line(way.get(p - 1), way.get(p), 2.2F, Colors.argb(1, Colors.MOON));
            length += far(way.get(p - 1), way.get(p));
        }
        boxes(now.ether(), DungeonRoute.ETHERWARP);
        boxes(now.mine(), DungeonRoute.BREAK);
        boxes(now.tnt(), DungeonRoute.BOOM);
        boxes(now.use(), DungeonRoute.CLICK);
        boolean missed = forgotten.stream().anyMatch(f -> Math.abs(f.x() - now.at()[0]) <= 1 && Math.abs(f.y() - now.at()[1]) <= 1 && Math.abs(f.z() - now.at()[2]) <= 1);
        box(now.at()[0], now.at()[1], now.at()[2], missed ? Colors.MYTHIC : DungeonRoute.SECRET, 1);
        runner(way, length);
    }

    /** A passagem inteira, com o ponto andando na velocidade em que o jogador andou. */
    private void race() {
        clock = (clock + 20 * seconds) % (pass.ticks() + 30); // para um instante no fim
        for (int i = 1; i < trace.size(); i++) {
            boolean jumped = far(trace.get(i - 1), trace.get(i)) > 5;
            line(trace.get(i - 1), trace.get(i), i * SAMPLE <= clock ? 2.2F : 1, Colors.argb(jumped ? 0.25 : i * SAMPLE <= clock ? 1 : 0.35, jumped ? DungeonRoute.ETHERWARP : Colors.MOON));
        }
        dot(middle(pass.at(Math.min(clock, pass.ticks()))));
    }

    /** Um ponto que anda pelo passo e recomeça, para mostrar o sentido. */
    private void runner(List<double[]> way, double length) {
        if (length < 0.5) return;
        walked = (walked + WALK * seconds) % (length + WALK * 0.5); // para um instante no fim
        double left = Math.min(walked, length);
        for (int p = 1; p < way.size(); p++) {
            double[] a = way.get(p - 1);
            double[] b = way.get(p);
            double part = far(a, b);
            if (left > part && p < way.size() - 1) {
                left -= part;
                continue;
            }
            double f = part == 0 ? 0 : Math.min(1, left / part);
            double[] at = {a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f};
            dot(at);
            return;
        }
    }

    private void dot(double[] at) {
        float r = 4.5F * s;
        float px = view.x(at[0], at[2]);
        float py = view.y(at[0], at[1], at[2]);
        if (px > viewX + r && px < viewX + viewW - r && py > viewY + r && py < viewY + viewH - r) ink.round(px - r, py - r, 2 * r, 2 * r, r, 0xFFFFFFFF);
    }

    private static double far(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }

    /** O caminho de um passo, pelo meio dos blocos, até o que ele pega. */
    private static List<double[]> way(Step step, double[] from) {
        List<double[]> way = new ArrayList<>();
        if (from != null) way.add(from);
        if (step.path() != null) for (int[] p : step.path()) way.add(new double[] {p[0] + 0.5, p[1] + 0.15, p[2] + 0.5});
        way.add(new double[] {step.at()[0] + 0.5, step.at()[1] + 0.5, step.at()[2] + 0.5});
        return way;
    }

    private void boxes(int[][] all, int color) { if (all != null) for (int[] p : all) box(p[0], p[1], p[2], color, 0.9); }

    private void box(int x, int y, int z, int rgb, double alpha) {
        int color = Colors.argb(alpha, rgb);
        for (int i = 0; i < 4; i++) {
            int a = i & 1;
            int b = i >> 1;
            line(x, y + a, z + b, x + 1, y + a, z + b, 1.2F, color);
            line(x + a, y, z + b, x + a, y + 1, z + b, 1.2F, color);
            line(x + a, y + b, z, x + a, y + b, z + 1, 1.2F, color);
        }
    }

    private void line(double[] a, double[] b, float thick, int argb) { line(a[0], a[1], a[2], b[0], b[1], b[2], thick, argb); }

    private void line(double x0, double y0, double z0, double x1, double y1, double z1, float thick, int argb) {
        ink.line(view.x(x0, z0), view.y(x0, y0, z0), view.x(x1, z1), view.y(x1, y1, z1), Math.max(1, thick * s), argb);
    }

    // ---- o passo, em palavras

    private void words(float x, float y, float bottom) {
        Type body = Style.BODY.at(s);
        Type label = Style.LABEL.at(s);
        float pillY = bottom - 30 * s;
        if (race) {
            splits(x, y);
            choose(x, pillY);
        } else if (steps().isEmpty()) {
            ink.text(body, t("Esta sala não tem rota pronta. Os cubos são os secrets dela.", "This room has no route yet. The cubes are its secrets."), x, y, Colors.argb(1, Colors.DIM));
        } else {
            Step now = steps().get(step);
            float at = x;
            String count = step + 1 + t(" de ", " of ") + steps().size();
            ink.text(Style.VALUE.at(s), count, at, y, 0xFFFFFFFF);
            at += Style.VALUE.at(s).width(count) + 18 * s;
            // As cores das palavras são as dos cubos: a frase é a legenda do desenho
            if (now.ether() != null) at = word("etherwarp" + times(now.ether()), DungeonRoute.ETHERWARP, at, y);
            if (now.mine() != null) at = word(t("quebrar ", "break ") + now.mine().length + (now.mine().length == 1 ? t(" bloco", " block") : t(" blocos", " blocks")), DungeonRoute.BREAK, at, y);
            if (now.tnt() != null) at = word("superboom" + times(now.tnt()), DungeonRoute.BOOM, at, y);
            if (now.use() != null) at = word(t("clicar", "click") + times(now.use()), DungeonRoute.CLICK, at, y);
            if (now.pearl() != null) at = word(t("pérola", "pearl"), DungeonRoute.PEARL, at, y);
            word(goal(now.type()), DungeonRoute.SECRET, at, y);
            String back = t("Anterior", "Back");
            String next = t("Próximo", "Next");
            pill("back", back, x, pillY, pillWidth(back), 30 * s, false, () -> go(step - 1));
            float px = x + pillWidth(back) + 12 * s;
            pill("next", next, px, pillY, pillWidth(next), 30 * s, true, () -> go(step + 1));
            px += pillWidth(next) + 26 * s;
            choose(px, pillY);
        }
        String note = floor.isEmpty() ? t("O chão aparece depois que você entra na sala uma vez.", "The floor shows up after you enter the room once.")
                : forgotten.isEmpty() ? t("Arraste para girar, role para aproximar.", "Drag to turn, scroll to zoom.")
                : forgotten.size() + (forgotten.size() == 1 ? t(" que você costuma esquecer", " you often miss") : t(" que você costuma esquecer", " you often miss"));
        ink.text(label, note, viewX + viewW - label.width(note), pillY + 20 * s, Colors.argb(1, !floor.isEmpty() && !forgotten.isEmpty() ? Colors.MYTHIC : Colors.DIM));
    }

    /** As rotas da sala e a passagem do jogador. */
    private void choose(float x, float pillY) {
        if (routes.size() + (pass == null ? 0 : 1) < 2) return;
        for (int i = 0; i < routes.size(); i++) {
            int n = i;
            x = word("route:" + i, mine && i == 0 ? t("Sua rota", "Your route") : t("Rota ", "Route ") + (mine ? i : i + 1), x, pillY + 20 * s, !race && route == i, () -> {
                route = n;
                go(0);
            }) + 20 * s;
        }
        if (pass != null) word("race", t("Sua passagem", "Your pass"), x, pillY + 20 * s, race, () -> {
            race = true;
            clock = 0;
        });
    }

    /** Em que segundo caiu cada secret; os que o ponto já pegou ficam verdes. */
    private void splits(float x, float y) {
        String total = RoomGhost.seconds(pass.ticks());
        ink.text(Style.VALUE.at(s), total, x, y, 0xFFFFFFFF);
        x += Style.VALUE.at(s).width(total) + 18 * s;
        for (int i = 1; i <= pass.secrets(); i++) {
            String text = i + t("º ", ". ") + RoomGhost.seconds(pass.secret(i));
            if (x + Style.BODY.at(s).width(text) > viewX + viewW) return;
            x = word(text, clock >= pass.secret(i) ? DungeonRoute.SECRET : Colors.DIM, x, y);
        }
    }

    private static String times(int[][] all) { return all.length > 1 ? " " + all.length + "x" : ""; }

    private static String goal(String type) {
        return switch (type) {
            case "item" -> t("pegar o item", "take the item");
            case "bat" -> t("matar o morcego", "kill the bat");
            case "exit" -> t("sair da sala", "leave the room");
            default -> DungeonRoute.name(type);
        };
    }

    private float word(String text, int color, float x, float y) {
        ink.text(Style.BODY.at(s), text, x, y, Colors.argb(1, color));
        return x + Style.BODY.at(s).width(text) + 18 * s;
    }

    // ---- o mouse

    private boolean onView() { return room != null && mx >= viewX && mx <= viewX + viewW && my >= viewY && my <= viewY + viewH; }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        turning = event.button() == 0 && onView();
        if (turning) touched = true;
        return turning;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!turning) return false;
        double gui = minecraft.getWindow().getGuiScale();
        view.turn(-dx * gui * 0.008 / s, dy * gui * 0.006 / s);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        turning = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (!onView()) return super.mouseScrolled(x, y, scrollX, scrollY);
        view.zoom(Math.pow(1.15, scrollY));
        return true;
    }

    @Override
    protected boolean key(int key) {
        if (key != GLFW.GLFW_KEY_LEFT && key != GLFW.GLFW_KEY_RIGHT) return false;
        go(step + (key == GLFW.GLFW_KEY_RIGHT ? 1 : -1));
        return true;
    }
}
