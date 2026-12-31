package com.exemplo.paivapack.chat;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.core.ChatLine;
import com.exemplo.paivapack.core.ChatSearch;
import com.exemplo.paivapack.core.ChatLine.Channel;
import com.exemplo.paivapack.paint.Atlas;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;

/** Uma mensagem do chat novo: o que ela é e como fica quebrada em linhas. As linhas só são refeitas quando o tamanho muda. */
final class ChatEntry {
    /** Um trecho com a mesma aparência. */
    private record Run(int from, int to, net.minecraft.network.chat.Style style, int rgb, boolean button) { }

    /** @param game escrito com a letra do jogo, para os símbolos que a do mod não tem; nulo no resto @param pill um botão */
    record Piece(int from, int to, String text, Type type, int rgb, net.minecraft.network.chat.Style style, float x, float w, Component game, boolean pill) { }

    /** @param base a linha de base, a partir do topo da mensagem */
    record Row(List<Piece> pieces, float base, float w) { }

    record Shape(List<Row> rows, float height, float indent, long key) { }

    static final int WHITE = 0xEDEDED;
    private static final int TRANSLATED = Colors.MOON;
    private static final int COUNTER = 0xC77DFF;
    private static final Pattern REPEATS = Pattern.compile(" \\[(\\d{1,6})x]$");
    private static final Pattern BUTTON = Pattern.compile("\\s*\\[[^\\[\\]]{1,28}]\\s*");
    /** A largura do chat do jogo, em que o Hypixel centraliza os textos. */
    private static final int GAME_ROOM = 320;
    private static final float STEP = 21;

    final GuiMessage message;
    final String text;
    final ChatLine line;
    final long at = System.currentTimeMillis();
    final int repeats;
    final boolean mention;
    final boolean rule;
    final boolean blank;
    /** Nulo se quem falou não está neste lobby. */
    final PlayerInfo face;
    private final boolean centered;
    private final List<Run> runs = new ArrayList<>();
    /** Em que pé está a tradução desta mensagem. */
    boolean asking;
    private String translated;
    private ChatSearch.Folded folded;
    private boolean doubt;
    private Shape first;
    private Shape next;

    /** O texto para a busca; só é feito quando alguém procura. */
    ChatSearch.Folded folded() {
        if (folded == null) folded = ChatSearch.fold(text);
        return folded;
    }

    boolean found(ChatSearch.Query q) { return ChatSearch.matches(folded(), line.player() ? line.name() : "", q); }

    ChatEntry(GuiMessage message) {
        this.message = message;
        StringBuilder all = new StringBuilder();
        Texts.clean(message.content()).visit((style, part) -> {
            if (part.isEmpty()) return Optional.empty();
            int from = all.length();
            all.append(part);
            int rgb = style.getColor() == null ? WHITE : style.getColor().getValue() == 0xFFFFFF ? WHITE : Colors.soft(style.getColor().getValue());
            boolean runs = style.getClickEvent() instanceof ClickEvent.RunCommand || style.getClickEvent() instanceof ClickEvent.SuggestCommand;
            this.runs.add(new Run(from, all.length(), style, rgb, runs && BUTTON.matcher(part).matches()));
            return Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY);
        Matcher many = REPEATS.matcher(all);
        boolean counted = many.find() && runs.getLast().style.getColor() != null && runs.getLast().style.getColor().getValue() == COUNTER;
        repeats = counted ? Integer.parseInt(many.group(1)) : 0;
        if (counted) all.setLength(many.start());
        text = all.toString();
        var connection = Minecraft.getInstance().getConnection();
        line = ChatLine.read(text, name -> connection != null && connection.getPlayerInfo(name) != null);
        face = line.player() && connection != null ? connection.getPlayerInfo(line.name()) : null;
        mention = PaivaPack.config().chatMention && line.mentions(text, Minecraft.getInstance().getUser().getName());
        rule = ChatLine.rule(text);
        blank = text.isBlank();
        var font = Minecraft.getInstance().font;
        centered = !blank && !line.said() && text.indexOf('\n') < 0 && line.body() > 0
                && ChatLine.centered(font.width(text.substring(0, line.body())), font.width(text.substring(line.body()).stripTrailing()), GAME_ROOM);
    }

    /** A cor de quem falou, ou a do começo do texto. */
    int color() { return runs.isEmpty() ? WHITE : run(line.said() ? line.from() : Math.min(line.body(), text.length() - 1)).rgb; }

    boolean follows(ChatEntry before, long gap) { return line.follows(before.line) && at - before.at <= gap; }

    /** O que vai para a área de transferência. */
    String copy() { return line.player() ? text.substring(line.body()) : text.strip(); }

    /** Só o que foi dito, sem canal nem nome. */
    String said() { return (line.said() ? text.substring(line.body()) : text).strip(); }

    String translated() { return translated; }

    /** @param text nulo para voltar a mostrar só o original */
    void translated(String text, boolean doubt) {
        translated = text;
        this.doubt = doubt;
        first = next = null;
    }

    static int color(Channel channel) {
        return switch (channel) {
            case PARTY -> 0x8F9BFF;
            case GUILD -> 0x7DF08A;
            case COOP -> 0x7DEBF5;
            case PRIVATE -> 0xFF97F5;
            case DROP -> 0xFFC04D;
            default -> -1;
        };
    }

    static String label(Channel channel) {
        return switch (channel) {
            case PARTY -> "party";
            case GUILD -> "guild";
            case COOP -> "co-op";
            case PRIVATE -> t("privado", "private");
            default -> "";
        };
    }

    private Run run(int at) {
        int low = 0;
        int high = runs.size() - 1;
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (runs.get(mid).to <= at) low = mid + 1;
            else high = mid;
        }
        return runs.get(low);
    }

    /** @param head com o nome de quem falou; sem ele, é a continuação da mensagem de cima */
    Shape shape(boolean head, float z, float room) {
        long key = ((long) Atlas.generation() << 40) + ((long) Math.round(z * 1000) << 20) + (long) Math.round(room) * 2 + (PaivaPack.config().chatRanks ? 1 : 0);
        Shape made = head ? first : next;
        if (made != null && made.key == key) return made;
        made = new Layout(z, room).make(head, key);
        if (head) first = made;
        else next = made;
        return made;
    }

    /** Quebra o texto em linhas, palavra por palavra. */
    private final class Layout {
        private final float z;
        private final float room;
        private final Type body;
        private final Type bold;
        private final List<Row> rows = new ArrayList<>();
        private List<Piece> row = new ArrayList<>();
        private float x;
        private float top;

        Layout(float z, float room) {
            this.z = z;
            this.room = room;
            body = Style.BODY.at(z);
            bold = Style.VALUE.at(z);
        }

        Shape make(boolean head, long key) {
            if (blank) return new Shape(List.of(), 8 * z, 0, key);
            if (rule) return new Shape(List.of(), 15 * z, 0, key);
            boolean named = line.said() && head;
            top = named ? 7 * z : line.said() ? 1 * z : 3 * z;
            if (named) name();
            flow(line.body(), text.length());
            if (repeats > 0) {
                String many = (repeats + 1) + "x";
                Type small = Style.LABEL.at(z);
                if (x + small.width(many) + 8 * z > room) wrap();
                put(new Piece(-1, -1, many, small, Colors.MOON, null, x + 8 * z, small.width(many), null, false));
            }
            wrap();
            if (translated != null) below(doubt ? translated + t(" (confira, algo pode ter mudado)", " (check it, something may have changed)") : translated);
            return new Shape(rows, top, centered && rows.size() == 1 ? Math.max(0, (room - rows.getFirst().w) / 2) : 0, key);
        }

        /** A tradução, embaixo do original e em outra cor. */
        private void below(String words) {
            StringBuilder now = new StringBuilder();
            for (String word : words.split(" ")) {
                StringBuilder known = new StringBuilder();
                word.codePoints().filter(body::knows).forEach(known::appendCodePoint);
                if (known.isEmpty()) continue;
                if (!now.isEmpty() && body.width(now + " " + known) > room) {
                    whole(now.toString());
                    now.setLength(0);
                }
                if (!now.isEmpty()) now.append(' ');
                now.append(known);
            }
            if (!now.isEmpty()) whole(now.toString());
        }

        private void whole(String words) {
            // Uma palavra sem espaços pode ser maior que a linha
            int from = 0;
            for (int i = 1; i <= words.length(); i++) {
                if (i < words.length() && (i == from || body.width(words.substring(from, i + 1)) <= room)) continue;
                String part = words.substring(from, i);
                put(new Piece(-1, -1, part, body, TRANSLATED, null, 0, body.width(part), null, false));
                wrap();
                from = i;
            }
        }

        private void name() {
            if (line.mine()) label(t("Você para", "You to"), body, Colors.DIM);
            int from = line.from();
            if (PaivaPack.config().chatRanks && line.player()) {
                int channel = text.indexOf("> ") + 2;
                from = channel > 1 && channel <= from ? channel : line.channel() == Channel.PRIVATE ? text.indexOf(' ') + 1 : text.length() - text.stripLeading().length();
                flow(from, line.from());
                x += body.width(" ");
            }
            Run run = run(line.from());
            float w = bold.width(line.name());
            put(new Piece(line.from(), line.to(), line.name(), bold, run.rgb, run.style, x, w, null, false));
            x += w + 8 * z;
            String said = ChatEntry.label(line.channel());
            if (!said.isEmpty()) label(said, Style.LABEL.at(z), color(line.channel()));
        }

        private void label(String word, Type type, int rgb) {
            float w = type.width(word);
            put(new Piece(-1, -1, word, type, rgb, null, x, w, null, false));
            x += w + 8 * z;
        }

        private void put(Piece p) { row.add(p); }

        private void wrap() {
            float width = row.isEmpty() ? 0 : row.getLast().x + row.getLast().w;
            boolean tall = row.stream().anyMatch(Piece::pill);
            rows.add(new Row(row, top + (tall ? 18.5F : 15.5F) * z, width));
            top += (tall ? STEP + 6 : STEP) * z;
            row = new ArrayList<>();
            x = 0;
        }

        private void flow(int from, int to) {
            int i = from;
            while (i < to) {
                char ch = text.charAt(i);
                Run run = run(i);
                if (ch == '\n') {
                    wrap();
                    i++;
                } else if (run.button && i == Math.max(from, run.from)) {
                    pill(run);
                    i = Math.min(to, run.to);
                } else if (ch == ' ') {
                    x += body.width(" ");
                    i++;
                } else {
                    int end = i + 1;
                    while (end < to && text.charAt(end) != ' ' && text.charAt(end) != '\n' && !(run(end).button && run(end).from == end)) end++;
                    word(i, end);
                    i = end;
                }
            }
        }

        private void pill(Run run) {
            String word = text.substring(run.from, run.to).strip();
            word = word.substring(1, word.length() - 1).strip();
            Type type = Style.LABEL.at(z);
            float w = type.width(word) + 22 * z;
            if (x + w > room && x > 0) wrap();
            else if (x > 0) x += 3 * z;
            put(new Piece(run.from, run.to, word, type, run.rgb, run.style, x, w, null, true));
            x += w + 5 * z;
        }

        private void word(int from, int to) {
            float w = 0;
            for (int i = from; i < to; i = Math.min(to, run(i).to)) w += type(run(i)).width(text.substring(i, Math.min(to, run(i).to)));
            if (x + w > room && x > 0) wrap();
            int i = from;
            while (i < to) {
                Run run = run(i);
                Type type = type(run);
                boolean known = knows(run, type, text.codePointAt(i));
                int stop = Math.min(to, run.to);
                int end = i;
                float wide = 0;
                while (end < stop && knows(run, type, text.codePointAt(end)) == known) {
                    int size = Character.charCount(text.codePointAt(end));
                    float more = known ? type.width(text.substring(i, end + size)) : game(run, i, end + size, null);
                    if (x + more > room && (end > i || x > 0)) break;
                    wide = more;
                    end += size;
                }
                if (end == i) {
                    wrap(); // uma palavra maior que a linha inteira
                    continue;
                }
                add(run, type, i, end, wide, known);
                i = end;
            }
        }

        private Type type(Run run) { return run.style.isBold() ? bold : body; }

        private boolean knows(Run run, Type type, int code) {
            return (run.style.getFont() == null || FontDescription.DEFAULT.equals(run.style.getFont())) && type.knows(code);
        }

        /** A largura do trecho na letra do jogo, aumentada para combinar com a do mod. */
        private float game(Run run, int from, int to, Component[] made) {
            Component text = Component.literal(ChatEntry.this.text.substring(from, to)).withStyle(run.style.withUnderlined(false));
            if (made != null) made[0] = text;
            return Minecraft.getInstance().font.width(text) * gameScale(z);
        }

        private void add(Run run, Type type, int from, int to, float w, boolean known) {
            Piece last = row.isEmpty() ? null : row.getLast();
            // Palavras vizinhas com a mesma aparência viram um trecho só: menos para desenhar
            if (known && last != null && last.game == null && !last.pill && last.from >= run.from && last.from >= 0 && last.type == type && text.substring(last.to, from).isBlank()) {
                String longer = text.substring(last.from, to);
                float wide = type.width(longer);
                row.set(row.size() - 1, new Piece(last.from, to, longer, type, run.rgb, run.style, last.x, wide, null, false));
                x = last.x + wide;
                return;
            }
            Component[] made = {null};
            if (!known) game(run, from, to, made);
            put(new Piece(from, to, text.substring(from, to), type, run.rgb, run.style, x, w, made[0], false));
            x += w;
        }
    }

    /** Quantos pontos reais vale um ponto da letra do jogo dentro do chat. */
    static float gameScale(float z) { return 1.5F * z; }
}
