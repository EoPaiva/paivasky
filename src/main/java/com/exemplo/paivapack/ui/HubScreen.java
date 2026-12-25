package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.core.Commands;
import com.exemplo.paivapack.core.Hub;
import com.exemplo.paivapack.core.Hub.Door;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** A tecla K: todas as telas do mod. Um clique, digitar e Enter, ou um número. */
public final class HubScreen extends InkScreen {
    private static final int FAVORITES = 5;
    private static final int LONGEST = 24;
    private final Hub hub = new Hub(new Commands(Notes.book()));
    private final List<Door> favorites = hub.favorites(FAVORITES).stream().filter(d -> !off(d)).toList();
    /** As que o jogador desligou nas opções. */
    private final Set<Door> off = new HashSet<>(Hub.all().stream().filter(HubScreen::off).toList());
    private List<Door> found = List.of();
    private String query = "";
    private boolean numbers;

    public HubScreen() { super("PaivaSky", null); }

    /** O próprio comando diz se está ligado. */
    private static boolean off(Door door) {
        var commands = ClientCommands.getActiveDispatcher();
        var connection = Minecraft.getInstance().getConnection();
        if (commands == null || connection == null) return true;
        var command = commands.getRoot().getChild(door.command().line());
        return command == null || !command.canUse((FabricClientCommandSource) connection.getSuggestionsProvider());
    }

    private void open(Door door) {
        onClose();
        if (off.contains(door)) {
            KeyCommands.send("ps");
            return;
        }
        hub.used(door);
        KeyCommands.send(door.command().line());
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        focus(query, LONGEST, text -> { });
        boolean tall = h / s >= 860;
        float margin = (w / s >= 1500 ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        Type body = Style.BODY.at(s);
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float search = (tall ? 300 : 230) * s;
        field("search", query, t("Digite e aperte Enter", "Type and press Enter"), w - margin - search, top - 23 * s, search, LONGEST, text -> { });
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, "Menus", margin, base, Colors.WHITE);
        float y = base + (tall ? 62 : 30) * s;
        numbers = tall && query.isBlank() && !favorites.isEmpty();
        if (tall && !favorites.isEmpty()) y = favorites(margin, y);
        float bottom = h - (tall ? 56 : 22) * s;
        Door over = columns(margin, y, bottom - 26 * s, tall);
        Door about = over != null ? over : found.isEmpty() ? null : found.getFirst();
        String hint = about != null ? off.contains(about) ? t("Desligado. O clique abre as opções", "Turned off. A click opens the options") : about.command().what()
                : query.isBlank() ? numbers ? t("Números abrem os mais usados", "Numbers open the most used") : t("Passe o mouse para ver o que cada um mostra", "Hover to see what each one shows")
                : t("Nenhuma tela com esse nome", "No screen with that name");
        ink.text(body, hint, margin, bottom, Colors.argb(1, about != null ? 0xD8D8D8 : Colors.DIM));
    }

    private float favorites(float margin, float y) {
        ink.text(Style.LABEL.at(s), t("Mais usados", "Most used"), margin, y, Colors.argb(1, Colors.DIM));
        float x = margin;
        for (int i = 0; i < favorites.size(); i++) {
            Door door = favorites.get(i);
            String text = i + 1 + "   " + door.name();
            float width = pillWidth(text);
            if (x + width > w - margin) break;
            pill("fav:" + door.command().line(), text, x, y + 14 * s, width, 32 * s, false, () -> open(door));
            x += width + 10 * s;
        }
        return y + 92 * s;
    }

    /** @return a que está embaixo do mouse */
    private Door columns(float margin, float y, float bottom, boolean tall) {
        Hub.Group[] groups = Hub.Group.values();
        int most = 0;
        for (Hub.Group g : groups) most = Math.max(most, Hub.of(g).size());
        float gap = (tall ? 40 : 22) * s;
        float step = (w - 2 * margin + gap) / groups.length;
        Type row = Style.ROW.at(s);
        Type small = Style.DETAIL.at(s);
        float head = 26 * s;
        float tallRow = Math.min((tall ? 42 : 31) * s, (bottom - y - head) / most);
        Door under = null;
        for (int c = 0; c < groups.length; c++) {
            float x = margin + c * step;
            float in = arrive(c);
            float width = step - gap;
            ink.rect(x, y, width * in, line(), Colors.argb(0.2, Colors.WHITE));
            ink.text(Style.LABEL.at(s), Hub.name(groups[c]), x, y + head, Colors.argb(in, Colors.DIM));
            float at = y + head + tallRow;
            for (Door door : Hub.of(groups[c])) {
                boolean fits = query.isBlank() || found.contains(door);
                boolean first = !found.isEmpty() && found.getFirst() == door;
                boolean over = spot("open:" + door.command().line(), x - 6 * s, at - tallRow * 0.68F, width + 12 * s, tallRow, () -> open(door));
                if (over && fits) under = door;
                double strength = !fits ? 0.18 : over || first ? 1 : off.contains(door) ? 0.35 : 0.82;
                String line = "/" + door.command().line();
                float room = width - small.width(line) - 12 * s;
                String text = row.fit(door.name(), room > row.width(door.name()) ? room : width);
                ink.text(row, text, x, at, Colors.argb(strength * in, Colors.WHITE));
                if (room > row.width(door.name())) ink.text(small, line, x + width - small.width(line), at, Colors.argb((fits ? 0.45 : 0.12) * in, Colors.WHITE));
                if (first) ink.rect(x, at + 6 * s, row.width(text), line(), 0xFFFFFFFF);
                at += tallRow;
            }
        }
        return under;
    }

    @Override
    protected void typed(String text) {
        query = text;
        found = hub.search(text).stream().sorted(java.util.Comparator.comparing(off::contains)).toList();
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int number = event.codepoint() - '1';
        if (numbers && number >= 0 && number < favorites.size()) {
            open(favorites.get(number));
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            if (!found.isEmpty()) open(found.getFirst());
            return true;
        }
        return super.keyPressed(event);
    }
}
