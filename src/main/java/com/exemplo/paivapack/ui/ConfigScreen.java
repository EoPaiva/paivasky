package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Alias;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.ConfigFile.Part;
import com.exemplo.paivapack.core.FancyName;
import com.exemplo.paivapack.core.Shortcut;
import com.exemplo.paivapack.core.SafariChat;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Util;

/** Exportar e importar a configuração do mod. Antes de trocar, mostra o que muda e deixa escolher. */
public final class ConfigScreen extends InkScreen {
    private static final float ROW = 56;
    private static final float CHOICE = 74;
    private static final int NAMED = 14;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private record Saved(Path path, String name, String when) { }

    private List<Saved> files = List.of();
    private ConfigMove.Plan plan;
    private final Set<Part> parts = EnumSet.noneOf(Part.class);
    private final Map<Part, Integer> changed = new EnumMap<>(Part.class);
    private final Map<Part, List<String>> detail = new EnumMap<>(Part.class);
    /** As mesmas linhas, já quebradas nesta largura. */
    private final Map<Part, List<String>> wrapped = new EnumMap<>(Part.class);
    private float wrappedAt;
    /** O resultado do último clique. */
    private String said = "";
    private boolean failed;

    public ConfigScreen(Screen parent) {
        super("PaivaSky", parent);
        look();
    }

    private void look() {
        List<Saved> all = new ArrayList<>();
        for (Path p : ConfigMove.files()) {
            Instant at = Instant.ofEpochMilli(p.toFile().lastModified());
            all.add(new Saved(p, p.getFileName().toString().replaceFirst("\\.json$", ""), WHEN.format(at.atZone(ZoneId.systemDefault()))));
        }
        files = all;
    }

    private void say(String text, boolean bad) {
        said = text;
        failed = bad;
    }

    // ---- desenho

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        float base = top;
        title(tall ? Style.HEADLINE : Style.HEADLINE_SMALL, plan == null ? t("Sua configuração", "Your settings") : t("O que trazer", "What to bring"), margin, base, Colors.WHITE);
        float from = base + (tall ? 52 : 32) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        float gap = (wide ? 110 : 48) * s;
        float side = (wide ? 420 : 300) * s;
        float width = w - 2 * margin - side - gap;
        window(from, bottom);
        float end = plan == null ? files(margin, from - scroll, width, from, bottom) : choices(margin, from - scroll, width, from, bottom);
        noWindow();
        float content = end + scroll - from;
        furthest = Math.max(0, content - (bottom - from));
        rail(margin + width + 18 * s, from, bottom, content);
        if (plan == null) form(margin + width + gap, from, side);
        else confirm(margin + width + gap, from, side);
        message(margin + width + gap, top - 20 * s, side);
    }

    private float files(float x, float y, float width, float from, float bottom) {
        Type text = Style.ROW.at(s);
        Type value = Style.VALUE.at(s);
        if (files.isEmpty()) {
            Type body = Style.BODY.at(s);
            for (String l : body.wrap(t("Nenhum arquivo ainda. Salve a sua configuração ou arraste para cá o arquivo que alguém mandou.", "No files yet. Save your settings or drop here the file someone sent you."), width)) {
                ink.text(body, l, x, y + 24 * s, Colors.argb(1, Colors.DIM));
                y += 26 * s;
            }
            return y;
        }
        int order = 0;
        for (Saved f : files) {
            if (y < bottom && y + ROW * s > from) {
                ink.fade(arrive(order));
                String open = t("Importar", "Import");
                float button = pillWidth(open);
                float middle = y + ROW * s / 2;
                float right = x + width - button - 20 * s;
                ink.text(value, f.when, right - value.width(f.when), middle + 6 * s, Colors.argb(1, Colors.DIM));
                ink.text(text, text.fit(f.name, right - value.width(f.when) - 24 * s - x), x, middle + 6 * s, 0xFFFFFFFF);
                ink.rect(x, y + ROW * s - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
                ink.fade(1);
                pill("file:" + order, open, x + width - button, middle - 14 * s, button, 28 * s, false, () -> open(f.path));
            }
            order++;
            y += ROW * s;
        }
        return y;
    }

    /** O que cada parte mudaria. Feito uma vez, quando o arquivo abre: comparar tudo a cada quadro pesaria. */
    private void read() {
        Config now = PaivaPack.config();
        Config file = plan.read().from();
        detail.clear();
        wrapped.clear();
        for (Part p : Part.values()) {
            changed.put(p, plan.read().changes(now, p));
            detail.put(p, new ArrayList<>());
        }
        changed.merge(Part.SETTINGS, plan.plain().size(), Integer::sum);

        // Tudo o que age ou engana aparece por inteiro: cortado, o pior ficaria escondido no fim
        List<String> commands = detail.get(Part.COMMANDS);
        for (Shortcut k : file.shortcuts) if (!k.command.isBlank() && now.shortcuts.stream().noneMatch(m -> keys(m).equals(keys(k)) && m.command.equals(k.command))) commands.add(keys(k) + ": /" + bare(k.command));
        for (Alias a : file.aliases) if (!a.command.isBlank() && !known(now.aliases, a)) commands.add("/" + bare(a.name) + ": /" + bare(a.command));
        for (int i = 0; i < file.inventory.size(); i++) {
            String c = file.inventory.get(i).command;
            if (!c.isBlank() && (i >= now.inventory.size() || !now.inventory.get(i).command.equals(c))) commands.add(t("Botão ", "Button ") + (i + 1) + ": /" + bare(c));
        }

        List<String> lists = detail.get(Part.LISTS);
        file.itemNames.forEach((id, name) -> { if (!name.equals(now.itemNames.get(id))) lists.add(t("O item ", "Item ") + bare(id) + t(" aparece como ", " shows as ") + "\"" + bare(FancyName.read(name).plain()) + "\""); });

        List<String> chat = detail.get(Part.CHAT);
        for (Alias a : file.chatWords) if (!known(now.chatWords, a)) chat.add(t("Troca ", "Replaces ") + "\"" + bare(a.name) + "\"" + t(" por ", " with ") + "\"" + bare(a.command) + "\"");
        for (Alias a : file.chatHidden) if (!known(now.chatHidden, a)) chat.add(t("Esconde ", "Hides ") + "\"" + bare(a.name) + "\"");
        for (Alias a : file.chatAlerts) if (!known(now.chatAlerts, a)) chat.add(t("Avisa ", "Alerts on ") + "\"" + bare(a.name) + "\"" + (a.command.isBlank() ? "" : ": \"" + bare(a.command) + "\""));

        file.critterNames.forEach((critter, name) -> { if (!name.equals(now.critterNames.get(critter))) chat.add(critter + t(" aparece como ", " shows as ") + "\"" + bare(name) + "\""); });
        if (plan.read().has().has("safariQuiet")) for (SafariChat one : file.safariQuiet) if (!now.safariQuiet.contains(one)) chat.add(t("Esconde no Safari: ", "Hides in the Safari: ") + one.label());

        List<String> guards = detail.get(Part.GUARDS);
        if (plan.read().has().has("safariTicketText") && !file.safariTicketText.equals(now.safariTicketText)) guards.add(t("Escreve na party, com o ticket: ", "Writes to the party, with the ticket: ") + "\"" + (file.safariTicketText.isEmpty() ? "Ticket earned!" : bare(file.safariTicketText)) + "\"");
        if (plan.read().has().has("safariTicketBest") && !file.safariTicketBest.equals(now.safariTicketBest)) guards.add(t("Escreve na party, com o First-Class: ", "Writes to the party, with First-Class: ") + "\"" + (file.safariTicketBest.isEmpty() ? "First-Class Ticket earned!" : bare(file.safariTicketBest)) + "\"");
        for (Feature f : plan.careful()) guards.add(f.name() + ": " + (plan.read().on(f.option()) ? t("liga", "on") : t("desliga", "off")));
        if (plan.read().has().has("protectedItems")) differ(guards, t("Itens protegidos", "Protected items"), now.protectedItems.size(), file.protectedItems.size(), !now.protectedItems.equals(file.protectedItems));
        if (plan.read().has().has("lockedSlots")) differ(guards, t("Espaços trancados", "Locked slots"), now.lockedSlots.size(), file.lockedSlots.size(), !now.lockedSlots.equals(file.lockedSlots));
        if (plan.read().has().has("reserve")) differ(guards, t("Reserva de moedas", "Coin reserve"), now.reserve, file.reserve, now.reserve != file.reserve);
        if (plan.read().has().has("croesusCap")) differ(guards, t("Limite no Croesus", "Croesus limit"), now.croesusCap, file.croesusCap, now.croesusCap != file.croesusCap);
        changed.merge(Part.GUARDS, plan.careful().size(), Integer::sum);
    }

    private float choices(float x, float y, float width, float from, float bottom) {
        int looks = changed.get(Part.SETTINGS);
        y = choice(Part.SETTINGS, t("Opções e visual", "Options and look"), changes(looks) + t(": funções, painéis, cores e tamanhos.", ": features, panels, colors and sizes."), x, y, width);
        if (looks > 0 && over(x, y - CHOICE * s, width * 0.6F, CHOICE * s)) tip(names(plan.plain()));
        y = choice(Part.COMMANDS, t("Atalhos e comandos", "Shortcuts and commands"), t("Mandam comandos no seu nome. Leia antes de trazer.", "They send commands as you. Read before bringing."), x, y, width);
        y = lines(Part.COMMANDS, x, y, width, from, bottom);
        y = choice(Part.LISTS, t("Lugares, lembretes e listas", "Places, reminders and lists"), t("Entram no lugar dos seus. Bom para levar a outro PC.", "They replace yours. Good for moving to another PC."), x, y, width);
        y = lines(Part.LISTS, x, y, width, from, bottom);
        y = choice(Part.CHAT, t("Regras do chat", "Chat rules"), t("Mudam o que você lê: trocam, escondem e avisam.", "They change what you read: replace, hide and alert."), x, y, width);
        y = lines(Part.CHAT, x, y, width, from, bottom);
        y = choice(Part.GUARDS, t("O que pede cuidado", "What needs care"), t("Tem risco de ban, fala por você ou protege você.", "Risks a ban, speaks for you or protects you."), x, y, width);
        return lines(Part.GUARDS, x, y, width, from, bottom);
    }

    private static void differ(List<String> to, String name, double now, double then, boolean changed) { if (changed) to.add(name + ": " + SkyTime.number(now) + t(" vira ", " becomes ") + SkyTime.number(then)); }

    private static boolean known(List<Alias> mine, Alias a) { return mine.stream().anyMatch(m -> m.name.equals(a.name) && m.command.equals(a.command)); }

    private static String keys(Shortcut k) {
        return (k.ctrl ? "Ctrl+" : "") + (k.shift ? "Shift+" : "") + (k.alt ? "Alt+" : "") + (k.key.isBlank() ? t("sem tecla", "no key") : bare(k.key.substring(k.key.lastIndexOf('.') + 1).toUpperCase(java.util.Locale.ROOT)));
    }

    /** O que não dá para ver vira "?": um código de cor ou um caractere sem desenho esconderia parte do texto. */
    private static String bare(String text) {
        Type type = Style.DETAIL.at(1);
        StringBuilder clean = new StringBuilder();
        text.codePoints().forEach(c -> clean.appendCodePoint(c == '§' || Character.getType(c) == Character.CONTROL || Character.getType(c) == Character.FORMAT || !type.knows(c) ? '?' : c));
        return clean.toString().strip().replaceFirst("^/", "");
    }

    private static String changes(int n) { return n == 1 ? t("1 muda", "1 changes") : n + t(" mudam", " change"); }

    /** O nome de cada opção e como ela fica. */
    private List<String> names(List<Feature> all) {
        List<String> lines = new ArrayList<>();
        if (all.isEmpty()) return lines;
        lines.add(t("O que muda", "What changes"));
        for (Feature f : all.subList(0, Math.min(NAMED, all.size()))) lines.add(f.name() + ": " + (plan.read().on(f.option()) ? t("liga", "on") : t("desliga", "off")));
        if (all.size() > NAMED) lines.add(t("e mais ", "and ") + (all.size() - NAMED) + t("", " more"));
        return lines;
    }

    /** Todas as linhas, inteiras. A mais larga que a tela continua embaixo. */
    private float lines(Part part, float x, float y, float width, float from, float bottom) {
        if (detail.get(part).isEmpty()) return y;
        if (wrappedAt != width) wrapped.clear();
        wrappedAt = width;
        Type small = Style.DETAIL.at(s);
        List<String> all = wrapped.computeIfAbsent(part, p -> detail.get(p).stream().flatMap(l -> cut(small, l, width - 16 * s).stream()).toList());
        y += 8 * s;
        for (String line : all) {
            y += 20 * s;
            if (y > from && y - 20 * s < bottom) ink.text(small, line, x + 16 * s, y, Colors.argb(1, 0xD0D0D0));
        }
        return y + 14 * s;
    }

    private static List<String> cut(Type type, String text, float room) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        float used = 0;
        for (int c : text.codePoints().toArray()) {
            float one = type.width(Character.toString(c));
            if (used + one > room && !line.isEmpty()) {
                lines.add(line.toString());
                line.setLength(0);
                used = 0;
            }
            line.appendCodePoint(c);
            used += one;
        }
        lines.add(line.toString());
        return lines;
    }

    private float choice(Part part, String text, String detail, float x, float y, float width) {
        boolean any = changed.get(part) > 0;
        Type row = Style.ROW.at(s);
        Type small = Style.DETAIL.at(s);
        boolean on = parts.contains(part);
        String bring = t("Trazer", "Bring"), leave = t("Não trazer", "Leave out");
        float button = Math.max(pillWidth(bring), pillWidth(leave));
        float room = width - button - 24 * s;
        ink.text(row, row.fit(text, room), x, y + 30 * s, Colors.argb(any ? 1 : 0.5, Colors.WHITE));
        ink.text(small, small.fit(any ? detail : t("Já é igual ao seu", "Already the same as yours"), room), x, y + 52 * s, Colors.argb(1, Colors.DIM));
        ink.rect(x, y + CHOICE * s - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
        if (any) pill("part:" + part, on ? bring : leave, x + width - button, y + (CHOICE - 30) / 2 * s, button, 30 * s, on, () -> flip(part));
        return y + CHOICE * s;
    }

    private void form(float x, float y, float side) {
        y = head(t("Exportar", "Export"), t("Tudo, com atalhos, lugares e listas. Para guardar ou levar a outro PC.", "Everything, with shortcuts, places and lists. To keep or move to another PC."), x, y, side);
        y = action("save", t("Salvar em arquivo", "Save to a file"), true, x, y, this::save);
        y = head("", t("Só as opções sem risco e o visual, em um texto para colar no Discord.", "Only the safe options and the look, as text to paste on Discord."), x, y + 14 * s, side);
        y = action("copy", t("Copiar código para um amigo", "Copy a code for a friend"), false, x, y, this::copy);
        y = head(t("Importar", "Import"), t("Escolha um arquivo da lista, arraste um para esta tela ou cole o código de um amigo.", "Pick a file from the list, drop one on this screen or paste a friend's code."), x, y + 34 * s, side);
        y = action("paste", t("Colar código", "Paste code"), false, x, y, this::paste);
        y = action("folder", t("Abrir a pasta", "Open the folder"), false, x, y, this::folder);
        if (ConfigMove.canUndo()) y = action("undo", t("Desfazer a última importação", "Undo the last import"), false, x, y, this::undo);
    }

    private void confirm(float x, float y, float side) {
        String version = plan.read().version();
        y = head(plan.name(), (version.isEmpty() ? "" : t("Feito na versão ", "Made on version ") + version + ". ") + t("O que você tem hoje fica guardado, para desfazer.", "What you have now is kept, so you can undo."), x, y, side);
        if (!parts.isEmpty()) y = action("import", t("Importar agora", "Import now"), true, x, y, this::take);
        y = action("all", t("O arquivo é meu: trazer tudo", "The file is mine: bring it all"), false, x, y, this::everything);
        y = action("back", t("Cancelar", "Cancel"), false, x, y, this::close);
    }

    private float head(String name, String detail, float x, float y, float side) {
        Type row = Style.ROW.at(s);
        Type small = Style.DETAIL.at(s);
        if (!name.isEmpty()) {
            ink.text(row, row.fit(name, side), x, y + 14 * s, 0xFFFFFFFF);
            y += 26 * s;
        }
        for (String l : small.wrap(detail, side)) {
            ink.text(small, l, x, y + 14 * s, Colors.argb(1, Colors.DIM));
            y += 20 * s;
        }
        return y + 12 * s;
    }

    private float action(String name, String text, boolean on, float x, float y, Runnable then) {
        pill(name, text, x, y, pillWidth(text), 32 * s, on, then);
        return y + 42 * s;
    }

    private void message(float x, float y, float side) {
        Type small = Style.DETAIL.at(s);
        for (String l : small.wrap(said, side)) {
            y += 20 * s;
            ink.text(small, l, x, y, Colors.argb(1, failed ? Colors.DANGER : Colors.READY));
        }
    }

    // ---- ações

    private void save() {
        Path file = ConfigMove.save();
        look();
        if (file == null) say(t("Não consegui salvar o arquivo.", "Could not save the file."), true);
        else say(t("Salvo como ", "Saved as ") + file.getFileName() + ".", false);
    }

    private void copy() {
        minecraft.keyboardHandler.setClipboard(OptionCopy.code());
        say(t("Código copiado. Seu amigo cola nesta mesma tela.", "Code copied. Your friend pastes it on this same screen."), false);
    }

    private void paste() {
        String text = minecraft.keyboardHandler.getClipboard();
        if (!OptionCopy.valid(text)) say(t("Copie primeiro o código que seu amigo mandou.", "Copy the code your friend sent first."), true);
        else if (!ConfigMove.remember() || !OptionCopy.apply(text)) say(t("Não consegui guardar o que você tem hoje, então nada mudou.", "Could not keep what you have now, so nothing changed."), true);
        else say(t("Pronto: as opções do seu amigo estão valendo.", "Done: your friend's options are on."), false);
    }

    private void folder() {
        try {
            Files.createDirectories(ConfigMove.folder());
            Util.getPlatform().openPath(ConfigMove.folder());
        } catch (IOException e) {
            say(t("Não consegui abrir a pasta.", "Could not open the folder."), true);
        }
    }

    private void open(Path file) {
        ConfigMove.Plan read = ConfigMove.open(file);
        if (read == null) {
            say(t("Este arquivo não é uma configuração do PaivaSky.", "This file is not a PaivaSky configuration."), true);
            return;
        }
        plan = read;
        read();
        parts.clear();
        parts.add(Part.SETTINGS);
        say("", false);
        enter();
    }

    private void close() {
        plan = null;
        say("", false);
        look();
        enter();
    }

    private void flip(Part part) { if (!parts.remove(part)) parts.add(part); }

    private void everything() {
        parts.addAll(EnumSet.allOf(Part.class));
        take();
    }

    private void take() {
        if (!ConfigMove.take(plan, parts)) {
            say(t("Não consegui guardar o que você tem hoje, então nada mudou.", "Could not keep what you have now, so nothing changed."), true);
            return;
        }
        close();
        say(t("Pronto: a configuração já está valendo.", "Done: the configuration is already on."), false);
    }

    private void undo() {
        if (ConfigMove.undo()) say(t("Voltou como era antes.", "Back to how it was."), false);
        else say(t("Não há o que desfazer.", "There is nothing to undo."), true);
    }

    @Override
    public void onFilesDrop(List<Path> dropped) { if (!dropped.isEmpty()) open(dropped.getFirst()); }

    /** Esc na prévia volta para a lista. */
    @Override
    public void onClose() {
        if (plan != null) close();
        else super.onClose();
    }
}
