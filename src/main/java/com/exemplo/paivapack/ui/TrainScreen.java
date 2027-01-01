package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Terminal;
import com.exemplo.paivapack.core.TerminalGame;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** /treino: os terminais do andar 7 fora da dungeon. Os espaços ficam no mesmo lugar e no mesmo tamanho do menu do jogo. */
public final class TrainScreen extends InkScreen {
    private static final int[] PINGS = {0, 50, 100, 150, 200, 250};
    /** No jogo, o primeiro clique só vale depois que o menu abre. */
    private static final int LAST = 5;
    private static final List<TerminalGame.Thing> THINGS = new ArrayList<>();
    private static final Map<String, ItemStack> stacks = new HashMap<>();
    private static TerminalGame.Kind kind = TerminalGame.Kind.PANES;
    private static boolean help = true;
    private static int ping = 2;
    private final Random random = new Random();
    private final List<Long> times = new ArrayList<>();
    private TerminalGame game;
    /** Zero até o primeiro clique. */
    private long started;
    private final long opened = System.currentTimeMillis();
    private long took;
    private boolean record;
    private int waiting = -1;
    private boolean waitingRight;
    private long arrives;

    public TrainScreen(Screen parent) {
        super("PaivaSky", parent);
        if (THINGS.isEmpty()) {
            for (Item item : BuiltInRegistries.ITEM) {
                String name = new ItemStack(item).getHoverName().getString();
                if (item != Items.AIR && !name.isBlank() && Character.isLetter(name.charAt(0))) THINGS.add(new TerminalGame.Thing(BuiltInRegistries.ITEM.getKey(item).getPath(), name));
            }
        }
        restart();
    }

    private void restart() {
        game = new TerminalGame(kind, random, THINGS);
        started = took = 0;
        waiting = -1;
        record = false;
    }

    private static String name(TerminalGame.Kind k) {
        return switch (k) {
            case PANES -> t("Vidros", "Panes");
            case ORDER -> t("Ordem", "Order");
            case STARTS -> t("Começa com", "Starts with");
            case COLOR -> t("Cor", "Color");
            case SAME -> t("Mesma cor", "Same color");
            case MELODY -> t("Melodia", "Melody");
        };
    }

    private static String key() { return "treino." + kind + (help ? ".ajuda" : ".sozinho") + "." + PINGS[ping]; }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        if (waiting >= 0 && now >= arrives) arrive(now);
        game.tick(now - opened);
        boolean tall = h / s >= 860;
        float margin = (w / s >= 1500 ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        Type body = Style.BODY.at(s);
        title(Style.HEADLINE_SMALL, t("Treino", "Training"), margin, top, Colors.WHITE);
        float x = w - margin - 8 * s; // a placa é que encosta na margem
        for (TerminalGame.Kind k : List.of(TerminalGame.Kind.values()).reversed()) {
            x -= body.width(name(k));
            word("kind:" + k, name(k), x, top, k == kind, () -> {
                kind = k;
                times.clear();
                restart();
            });
            x -= 26 * s;
        }
        menu();
        side(margin, h / 2 - (tall ? 130 : 105) * s);
        float foot = h - (tall ? 48 : 22) * s;
        float at = word("help", help ? t("Com as marcas do mod", "With the mod's marks") : t("Sem ajuda", "No help"), margin, foot, help, () -> {
            help = !help;
            times.clear();
            restart();
        }) + 40 * s;
        ink.text(body, "Ping", at, foot, Colors.argb(1, Colors.DIM));
        at += body.width("Ping") + 14 * s;
        for (int i = 0; i < PINGS.length; i++) {
            int n = i;
            at = word("ping:" + PINGS[i], "" + PINGS[i], at, foot, i == ping, () -> {
                ping = n;
                times.clear();
                restart();
            }) + 24 * s;
        }
        String keys = t("R ou espaço: outro", "R or space: another");
        ink.text(body, keys, w - margin - body.width(keys), foot, Colors.argb(1, Colors.DIM));
    }

    /** O menu do jogo: 176 de largura, espaços de 18, medidos na escala da interface do jogador. */
    private float unit() { return minecraft.getWindow().getGuiScale(); }

    private float slotX(int slot) { return Math.round((w - 176 * unit()) / 2) + (8 + slot % 9 * 18) * unit(); }

    private float slotY(int slot) { return Math.round(Math.max(42 * s, (h - (114 + game.kind().rows * 18) * unit()) / 2)) + (18 + slot / 9 * 18) * unit(); }

    private void menu() {
        float u = unit();
        float size = 16 * u;
        Type title = Style.ROW.at(s);
        ink.text(title, game.title(), slotX(0), slotY(0) - 14 * s, 0xFFFFFFFF);
        if (took > 0) return;
        Map<Integer, Terminal.Mark> marks = new HashMap<>();
        if (help) game.hints().forEach(m -> marks.put(m.slot(), m));
        for (Terminal.Cell c : game.cells()) {
            float x = slotX(c.slot());
            float y = slotY(c.slot());
            boolean over = over(x - u, y - u, 18 * u, 18 * u);
            Terminal.Mark mark = marks.get(c.slot());
            if (mark != null) ink.round(x - u, y - u, 18 * u, 18 * u, 2 * u, Colors.argb(0.25 + 0.6 * mark.strength(), Colors.READY));
            else if (over) ink.round(x - u, y - u, 18 * u, 18 * u, 2 * u, Colors.argb(0.16, Colors.WHITE));
            else ink.round(x, y, size, size, 2 * u, Colors.argb(0.05, Colors.WHITE));
            item(stack(c), x, y, size, true);
        }
    }

    private static ItemStack stack(Terminal.Cell c) {
        return stacks.computeIfAbsent(c.item() + c.count() + c.glint(), k -> {
            ItemStack item = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(c.item())), c.count());
            if (c.glint()) item.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            return item;
        });
    }

    @Override
    protected void drawAbove(com.exemplo.paivapack.paint.Ink top) {
        if (took > 0 || !help) return;
        Type type = Style.VALUE.at(s);
        for (Terminal.Mark m : game.hints()) {
            if (!m.text().isEmpty()) top.shaded(type, m.text(), slotX(m.slot()) + (16 * unit() - type.width(m.text())) / 2, slotY(m.slot()) + 8 * unit() + 5 * s, 0xFFFFFFFF);
        }
    }

    private void side(float x, float y) {
        float width = 230 * s;
        ink.text(Style.LABEL.at(s), record ? t("Novo recorde", "New record") : t("Tempo", "Time"), x, y, Colors.argb(1, record ? Colors.READY : Colors.DIM));
        long now = took > 0 ? took : started == 0 ? 0 : System.currentTimeMillis() - started;
        ink.text(Style.FIGURE.at(s), seconds(now), x, y + 42 * s, Colors.argb(1, record ? Colors.READY : Colors.WHITE));
        y += 84 * s;
        y = row(t("Recorde", "Record"), Notes.book().has(key()) ? seconds(Notes.book().get(key())) : "-", x, y, width);
        y = row(t("Média das últimas " + LAST, "Average of the last " + LAST), times.isEmpty() ? "-" : seconds((long) times.stream().mapToLong(l -> l).average().orElse(0)), x, y, width);
        y = row(t("Cliques errados", "Wrong clicks"), "" + game.misses(), x, y, width);
        row(t("Feitos com este ajuste", "Done with this setup"), "" + Notes.book().get(key() + ".vezes"), x, y, width);
    }

    private float row(String label, String value, float x, float y, float width) {
        Type number = Style.VALUE.at(s);
        ink.text(Style.BODY.at(s), label, x, y, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x + width - number.width(value), y, 0xFFFFFFFF);
        return y + 27 * s;
    }

    private static String seconds(long ms) { return String.format(Locale.ROOT, "%.2fs", ms / 1000.0); }

    /** O clique chegou ao "servidor". */
    private void arrive(long now) {
        game.click(waiting, waitingRight, arrives - opened);
        waiting = -1;
        if (!game.done() || took > 0) return;
        took = Math.max(1, now - started);
        times.add(took);
        if (times.size() > LAST) times.removeFirst();
        Notes.book().add(key() + ".vezes", 1);
        record = !Notes.book().has(key()) || Notes.book().get(key()) > took;
        if (record) Notes.book().set(key(), took);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() < 2 && took == 0) {
            float u = unit();
            for (Terminal.Cell c : game.cells()) {
                if (atX(event.x()) < slotX(c.slot()) - u || atX(event.x()) >= slotX(c.slot()) + 17 * u || atY(event.y()) < slotY(c.slot()) - u || atY(event.y()) >= slotY(c.slot()) + 17 * u) continue;
                // Como no jogo: enquanto a resposta não volta, o menu não aceita outro clique
                if (waiting >= 0) return true;
                long now = System.currentTimeMillis();
                if (started == 0) started = now;
                waiting = c.slot();
                waitingRight = event.button() == 1;
                arrives = now + PINGS[ping];
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Para os testes: o terminal de agora. */
    public TerminalGame game() { return game; }

    /** Para os testes: o meio de um espaço, nas medidas do jogo. */
    public double[] slot(int slot) { return new double[] {outX(slotX(slot) + 8 * unit()), outY(slotY(slot) + 8 * unit())}; }

    @Override
    protected boolean key(int key) {
        if (key != GLFW.GLFW_KEY_R && key != GLFW.GLFW_KEY_SPACE) return false;
        restart();
        return true;
    }
}
