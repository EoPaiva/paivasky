package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Commands;
import com.exemplo.paivapack.core.Commands.Command;
import com.exemplo.paivapack.core.Commands.How;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Todos os comandos por assunto: um clique usa, e o que pede um nome abre o chat já começado. */
public final class CommandScreen extends InkScreen {
    private static final int FAVORITES = 6;
    private static final int LONGEST = 32;
    private static final int GOLD = 0xFFD58A;
    private final Commands commands = new Commands(Notes.book());
    private final List<Command> favorites = commands.favorites(FAVORITES);
    private final Map<Commands.Group, List<Command>> groups = new EnumMap<>(Commands.Group.class);
    private final Map<Commands.Group, Float> places = new EnumMap<>(Commands.Group.class);
    private List<Command> found = List.of();
    private String query = "";
    /** O assunto clicado, até a lista ser rolada. */
    private Commands.Group chosen;

    public CommandScreen() {
        super("PaivaSky", null);
        for (Command c : Commands.all()) groups.computeIfAbsent(c.group(), g -> new ArrayList<>()).add(c);
    }

    private void use(Command c) {
        commands.used(c);
        if (c.how() == How.RUN) {
            onClose();
            KeyCommands.send(c.line());
        } else minecraft.gui.setScreen(new ChatScreen("/" + c.line(), false));
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        focus(query, LONGEST, text -> { });
        boolean tall = h / s >= 860;
        float margin = (w / s >= 1500 ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Comandos", "Commands"), margin, base, Colors.WHITE);
        float y = base + (tall ? 34 : 14) * s;
        field("search", query, t("Digite o comando ou o que você quer fazer", "Type the command or what you want to do"), margin, y, Math.min(w - 2 * margin, 460 * s), LONGEST, text -> { });
        y += (tall ? 74 : 54) * s;

        float bottom = h - (tall ? 92 : 50) * s;
        float x = margin + 270 * s;
        float right = w - margin;
        window(y, bottom);
        float at = y - scroll;
        float start = at;
        boolean searching = !query.isBlank();
        if (searching) {
            for (int i = 0; i < found.size(); i++) at = row("found:", found.get(i), x, right, at, i, i == 0, true);
        } else {
            int order = 0;
            if (!favorites.isEmpty()) {
                at = head(t("Mais usados", "Most used"), x, right, at, order++);
                for (Command c : favorites) at = row("fav:", c, x, right, at, order++, false, false);
                at += 26 * s;
            }
            for (var e : groups.entrySet()) {
                places.put(e.getKey(), at - start);
                at = head(Commands.name(e.getKey()), x, right, at, order++);
                for (Command c : e.getValue()) at = row("run:", c, x, right, at, order++, false, false);
                at += 26 * s;
            }
        }
        noWindow();
        float content = at - start;
        furthest = Math.max(0, content - (bottom - y));
        rail(right + 18 * s, y, bottom, content);
        nav(margin, y, bottom, searching);

        String hint = !searching ? t("Clique para usar. O que pede um nome abre o chat para você completar.", "Click to use. What needs a name opens the chat for you to finish.")
                : found.isEmpty() ? t("Nenhum comando com isso", "No command matches that") : t("Enter usa ", "Enter uses ") + "/" + found.getFirst().line().strip();
        ink.text(Style.BODY.at(s), hint, margin, h - (tall ? 48 : 20) * s, Colors.argb(1, Colors.DIM));
    }

    private void nav(float x, float y, float bottom, boolean searching) {
        Commands.Group now = null;
        // Perto do fim, os últimos assuntos não chegam ao topo: vale o que foi escolhido por último
        for (var e : places.entrySet()) if (scrollTo >= Math.min(e.getValue(), furthest) - 4 * s) now = e.getKey();
        if (chosen != null && Math.abs(scrollTo - Math.min(places.getOrDefault(chosen, 0F), furthest)) < 1) now = chosen;
        float step = Math.min(38 * s, (bottom - y) / groups.size());
        int i = 0;
        for (Commands.Group g : groups.keySet()) {
            float base = y + 20 * s + step * i;
            boolean on = !searching && g == now;
            if (on) ink.rect(x - 16 * s, base - 13 * s, Math.max(2, 2 * s), 17 * s, 0xFFFFFFFF);
            word("group:" + g, Commands.name(g), x, base, on, () -> open(g));
            i++;
        }
    }

    private void open(Commands.Group g) {
        input = null;
        query = "";
        found = List.of();
        chosen = g;
        // Vindo de uma busca, o tamanho da lista só é conhecido no próximo quadro
        furthest = Float.MAX_VALUE;
        scrollTo = places.getOrDefault(g, 0F);
    }

    private float head(String text, float x, float right, float y, int order) {
        float in = arrive(order);
        ink.text(Style.LABEL.at(s), text, x, y + 18 * s, Colors.argb(in, Colors.DIM));
        ink.rect(x, y + 30 * s, (right - x) * in, line(), Colors.argb(0.2, Colors.WHITE));
        return y + 38 * s;
    }

    private float row(String kind, Command c, float x, float right, float y, int order, boolean first, boolean group) {
        float tall = 38 * s;
        float in = arrive(order);
        boolean over = spot(kind + c.line().strip(), x - 10 * s, y, right - x + 20 * s, tall, () -> use(c));
        if (over) ink.round(x - 10 * s, y, right - x + 20 * s, tall, 8 * s, Colors.argb(0.07, Colors.WHITE));
        Type big = Style.ROW.at(s);
        Type body = Style.BODY.at(s);
        float base = y + 25 * s;
        float middle = x + Math.min(470 * s, (right - x) * 0.43F);
        String line = big.fit("/" + c.line(), middle - x - 16 * s);
        float end = ink.text(big, line, x, base, Colors.argb((over || first ? 1 : 0.88) * in, Colors.WHITE));
        if (first) ink.rect(x, base + 6 * s, big.width(line.strip()), line(), 0xFFFFFFFF);
        float left = middle - end - 16 * s;
        if (c.how() == How.ASK && left > 40 * s) ink.text(body, body.fit(Commands.hint(c), left), end, base, Colors.argb(0.8 * in, 0x7C7C7C));
        Type small = Style.LABEL.at(s);
        String side = c.cookie() ? "Cookie" : group ? Commands.name(c.group()) : "";
        float sideW = side.isEmpty() ? 0 : small.width(side) + 16 * s;
        if (!side.isEmpty()) ink.text(small, side, right - sideW + 16 * s, base, Colors.argb((c.cookie() ? 0.85 : 0.6) * in, c.cookie() ? GOLD : Colors.DIM));
        ink.text(body, body.fit(c.what(), right - middle - sideW), middle, base, Colors.argb(in, over || first ? Colors.WHITE : 0xB4B4B4));
        if (over) note(c);
        return y + tall;
    }

    private void note(Command c) {
        List<String> lines = new ArrayList<>(List.of(c.what()));
        if (c.how() == How.ASK) lines.add("/" + c.line() + Commands.hint(c));
        if (!c.need().isEmpty()) lines.add(c.need());
        if (c.cookie()) lines.add(t("Fora do Hub, precisa do Booster Cookie", "Away from the Hub, needs a Booster Cookie"));
        if (!c.also().isEmpty() && c.how() != How.ASK) lines.add(t("Também: ", "Also: ") + "/" + c.also().replace(" ", "  /"));
        if (c.how() == How.CONFIRM) lines.add(t("O chat abre pronto: só vai se você apertar Enter", "The chat opens ready: it only runs if you press Enter"));
        if (lines.size() > 1) tip(lines);
    }

    @Override
    protected void typed(String text) {
        query = text;
        found = commands.search(text);
        scroll = scrollTo = 0;
        chosen = null;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            if (!found.isEmpty()) use(found.getFirst());
            return true;
        }
        return super.keyPressed(event);
    }
}
