package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.GamePt;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;
import org.slf4j.LoggerFactory;

/**
 * O texto do SkyBlock em português na hora de desenhar. O jogo, este mod e os outros continuam lendo o original em inglês, e nada sai
 * do computador. Cada texto é traduzido uma vez e lembrado.
 */
public final class GameText {
    /** Depois de todos os mods: quem lê a descrição lê em inglês. */
    private static final Identifier LAST = Identifier.fromNamespaceAndPath("paivapack", "portugues");
    private static final Pattern NPC = Pattern.compile("^(\\[(?:NPC|BOSS|STATUE|CROWD|MOB)] [^:]{1,40}: )(.+)$", Pattern.DOTALL);
    /** Dois pontos quase sempre são de alguém falando, com o rank ou o símbolo do perfil ao lado do nome. Duas palavras comuns antes deles são o servidor. */
    private static final Pattern SERVER = Pattern.compile("^(?:\\[Important]|SkyBlock\\b|(?!From |To )[A-Za-z'!]+ [ -9;-=?-Z_-~]*:|\\w+ Milestone \\S{1,3}:|Party (?:Leader|Members|Moderators)\\b)");
    /** No Tab, quem joga aparece com o nível na frente, e o nome de ninguém muda. */
    private static final Pattern PLAYER = Pattern.compile("^\\s*\\[\\d+] ");
    /** A largura em que uma frase longa quebra, quando a descrição original é mais estreita que isto. */
    private static final int NARROW = 190;
    private static final int KEPT = 400;
    /** Com tantas palavras comuns, um texto é uma frase e não um nome. */
    private static final int SENTENCE = 3;

    /** Uma letra de cada vez, com a cor dela. */
    private record Letters(String text, List<Style> styles) {
        Style at(int i) { return styles.isEmpty() ? Style.EMPTY : styles.get(Math.clamp(i, 0, styles.size() - 1)); }
    }

    private static volatile GamePt book;
    private static boolean asked;
    private static final Map<Component, Component> lines = kept(KEPT);
    /** O chat traduz menos que os menus, então não divide a memória com eles. */
    private static final Map<Component, Component> said = kept(KEPT);
    private static final Map<Component, Component> tabs = kept(260);
    private static final Map<Component, Component> big = kept(60);
    private static boolean failed;
    private static final Map<List<String>, List<GamePt.Part>> sheets = kept(120);
    private static List<Component> lastIn = List.of();
    private static List<Component> lastOut = List.of();

    private GameText() { }

    private static <K, V> Map<K, V> kept(int most) {
        return new LinkedHashMap<>(64, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> e) { return size() > most; }
        };
    }

    public static void register() {
        ItemTooltipCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, LAST);
        ItemTooltipCallback.EVENT.register(LAST, (item, context, type, shown) -> {
            if (!PaivaPack.config().gamePt || !ready() || item.isEmpty() || original()) return;
            try {
                describe(item, shown);
            } catch (RuntimeException e) { // na dúvida, o texto do jogo; e não tenta de novo a cada quadro
                broke(e);
                lastIn = List.copyOf(shown);
                lastOut = lastIn;
            }
        });
    }

    /** Um erro na tradução nunca pode fechar o jogo. */
    private static void broke(RuntimeException e) {
        if (!failed) LoggerFactory.getLogger("PaivaPack").warn("Um texto ficou em inglês", e);
        failed = true;
    }

    /** Segurar Alt mostra o texto do jogo, para conferir ou conversar com quem joga em inglês. */
    private static boolean original() { return Minecraft.getInstance().isSameThread() && Minecraft.getInstance().hasAltDown(); }

    /** O dicionário é lido na primeira vez, fora do desenho do jogo. */
    private static boolean ready() {
        if (Words.english() || !SkyBlock.active() || !Minecraft.getInstance().isSameThread()) return false;
        if (book == null && !asked) {
            asked = true;
            Thread.ofPlatform().daemon().name("PaivaPack português").start(GameText::read);
        }
        return book != null;
    }

    private static void read() {
        try (var in = GameText.class.getResourceAsStream("/assets/paivapack/dados/jogo-pt.txt")) {
            book = GamePt.read(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            LoggerFactory.getLogger("PaivaPack").warn("O jogo fica em inglês: não consegui ler o dicionário", e);
        }
    }

    /** Se o dicionário já foi lido, para o teste. */
    public static boolean loaded() { return book != null; }

    /** O título de um menu. */
    public static Component title(Component text) { return PaivaPack.config().gamePt && ready() ? one(lines, text, book::translate) : text; }

    /** Uma linha do placar. O texto do Hypixel está no time; o nome que sobra no meio dele é só um código. */
    public static MutableComponent line(Team team, MutableComponent shown) {
        if (!(team instanceof PlayerTeam t) || !PaivaPack.config().gamePtBoard || !ready()) return shown;
        Component said = t.getPlayerPrefix().copy().append(t.getPlayerSuffix());
        Component made = board(said);
        // A cor do time vale para a linha inteira, por baixo das cores do texto
        return made.equals(said) ? shown : Component.empty().withStyle(shown.getStyle()).append(made);
    }

    /** Uma linha do placar ou da barra do boss. */
    public static Component board(Component text) { return PaivaPack.config().gamePtBoard && ready() ? one(lines, text, book::translate) : text; }

    /** O título grande no meio da tela, a linha embaixo dele e a frase em cima da barra de itens. */
    public static Component big(Component text) {
        return text == null || !PaivaPack.config().gamePtTitle || !ready() ? text : one(big, text, t -> book.translate(t, false));
    }

    /** Quanto o título precisa encolher para caber na tela; 1 quando já cabe ou não foi traduzido. */
    public static float fit(Component text, float scale, int screen) {
        Component shown = big(text);
        if (shown == text) return 1;
        float width = Minecraft.getInstance().font.width(shown) * scale;
        return width <= screen * 0.94F ? 1 : screen * 0.94F / width;
    }

    /** Uma linha do Tab. */
    public static Component tab(Component text) {
        if (text == null || !PaivaPack.config().gamePtTab || !ready() || PLAYER.matcher(Texts.plain(text)).find()) return text;
        return one(tabs, text, t -> book.translate(t, false));
    }

    /** O texto em cima ou embaixo do Tab, que chega inteiro com as quebras de linha dentro. */
    public static Component tabPage(Component text) {
        if (text == null || !PaivaPack.config().gamePtTab || !ready()) return text;
        return one(tabs, text, t -> {
            List<GamePt.Piece> all = new ArrayList<>();
            boolean any = false;
            int from = 0;
            for (String line : t.split("\n", -1)) {
                if (from > 0) all.add(new GamePt.Piece("\n", from - 1, false));
                int at = from + line.length() - line.stripLeading().length();
                List<GamePt.Piece> made = line.isBlank() ? null : book.translate(line.strip(), false);
                any |= made != null;
                if (made == null) all.add(new GamePt.Piece(line, from, true));
                else for (GamePt.Piece p : made) all.add(new GamePt.Piece(p.text(), p.from() + at, p.raw()));
                from += line.length() + 1;
            }
            return any ? all : null;
        });
    }

    /** Uma mensagem do jogo. A fala de um NPC mantém o nome dele; a de um jogador nunca muda. */
    public static Component chat(Component text) {
        if (!PaivaPack.config().gamePtChat || !ready()) return text;
        String plain = Texts.plain(text);
        Matcher npc = NPC.matcher(plain);
        if (!npc.find()) return plain.indexOf(':') >= 0 && !SERVER.matcher(plain.stripLeading()).find() ? text : one(said, text, t -> book.translate(t, false));
        int from = npc.end(1);
        return one(said, text, t -> {
            List<GamePt.Piece> made = book.translate(t.substring(Math.min(from, t.length())));
            if (made == null) {
                UntoldFile.add(t.substring(Math.min(from, t.length())), SENTENCE);
                return null;
            }
            List<GamePt.Piece> all = new ArrayList<>();
            all.add(new GamePt.Piece(t.substring(0, from), 0, true));
            for (GamePt.Piece p : made) all.add(new GamePt.Piece(p.text(), p.from() + from, p.raw()));
            return all;
        });
    }

    /** A fala de um NPC que o dicionário não conhece, ou nulo. */
    public static String unknownTalk(Component text) {
        Matcher npc = NPC.matcher(Texts.plain(text));
        return npc.find() && ready() && book.translate(npc.group(2), false) == null ? npc.group(2) : null;
    }

    private static Component one(Map<Component, Component> kept, Component text, Function<String, List<GamePt.Piece>> how) {
        Component old = kept.get(text);
        if (old != null) return old;
        Component now = text;
        try {
            now = make(text, how);
        } catch (RuntimeException e) {
            broke(e);
        }
        kept.put(text, now);
        return now;
    }

    private static Component make(Component text, Function<String, List<GamePt.Piece>> how) {
        Letters ink = letters(text);
        int start = 0;
        while (start < ink.text.length() && Character.isWhitespace(ink.text.charAt(start))) start++;
        int end = ink.text.stripTrailing().length();
        List<GamePt.Piece> made = end <= start ? null : how.apply(ink.text.substring(start, end));
        if (made == null) return text;
        MutableComponent all = Component.empty();
        edge(all, ink, 0, start);
        for (GamePt.Piece p : made) put(all, p, ink, start);
        edge(all, ink, end, ink.text.length());
        return all;
    }

    /** Os espaços e as linhas vazias das pontas, com o estilo deles: um espaço riscado é um enfeite. */
    private static void edge(MutableComponent all, Letters ink, int from, int end) {
        for (int i = from; i < end; i++) all.append(Component.literal(ink.text.substring(i, i + 1)).withStyle(ink.at(i)));
    }

    private static void put(MutableComponent all, GamePt.Piece p, Letters ink, int start) {
        if (!p.raw()) {
            all.append(Component.literal(p.text()).withStyle(ink.at(start + p.from())));
            return;
        }
        int from = 0;
        for (int i = 1; i <= p.text().length(); i++) {
            Style style = ink.at(start + p.from() + from);
            if (i < p.text().length() && ink.at(start + p.from() + i).equals(style)) continue;
            all.append(Component.literal(p.text().substring(from, i).replace('\n', ' ')).withStyle(style));
            from = i;
        }
    }

    private static Letters letters(Component text) {
        StringBuilder all = new StringBuilder();
        List<Style> styles = new ArrayList<>();
        Texts.clean(text).visit((style, part) -> {
            all.append(part);
            for (int i = 0; i < part.length(); i++) styles.add(style);
            return Optional.empty();
        }, Style.EMPTY);
        return new Letters(all.toString(), styles);
    }

    /** Cada descrição passa por aqui uma vez: o que ficou em inglês é anotado. */
    private static List<GamePt.Part> parts(List<String> lines) {
        List<GamePt.Part> all = book.parts(lines);
        for (GamePt.Part p : all) {
            if (p.made() == null) UntoldFile.add(String.join(" ", lines.subList(p.first(), p.last() + 1)), SENTENCE);
            else for (GamePt.Piece one : p.made()) if (one.raw()) UntoldFile.add(one.text(), SENTENCE);
        }
        return all;
    }

    private static void describe(ItemStack item, List<Component> shown) {
        if (shown.equals(lastIn)) {
            shown.clear();
            shown.addAll(lastOut);
            return;
        }
        List<Component> in = List.copyOf(shown);
        List<Component> out = new ArrayList<>();
        // O nome de um item de verdade fica em inglês; o de um botão de menu, não
        if (!in.isEmpty()) {
            Component name = SkyBlockItem.isReal(item) ? in.getFirst() : one(lines, in.getFirst(), book::translate);
            if (name == in.getFirst() && !SkyBlockItem.isReal(item)) UntoldFile.add(Texts.plain(name), 1);
            out.add(name);
        }
        List<Letters> inks = in.stream().skip(1).map(GameText::letters).toList();
        List<String> plain = inks.stream().map(i -> i.text.strip()).toList();
        Font font = Minecraft.getInstance().font;
        int wide = NARROW;
        for (Component line : in) wide = Math.max(wide, Math.min(320, font.width(line)));
        for (GamePt.Part part : sheets.computeIfAbsent(plain, GameText::parts)) {
            if (part.made() == null) {
                for (int i = part.first(); i <= part.last(); i++) out.add(in.get(i + 1));
                continue;
            }
            // As posições contam as linhas sem os espaços das pontas, juntadas por uma quebra
            StringBuilder text = new StringBuilder();
            List<Style> styles = new ArrayList<>();
            for (int i = part.first(); i <= part.last(); i++) {
                Letters ink = inks.get(i);
                int start = ink.text.indexOf(plain.get(i));
                if (i > part.first()) {
                    text.append('\n');
                    styles.add(styles.isEmpty() ? Style.EMPTY : styles.getLast());
                }
                text.append(plain.get(i));
                for (int k = 0; k < plain.get(i).length(); k++) styles.add(ink.at(start + k));
            }
            Letters joined = new Letters(text.toString(), styles);
            MutableComponent all = Component.empty();
            for (GamePt.Piece p : part.made()) put(all, p, joined, 0);
            String first = inks.get(part.first()).text;
            wrap(font, all, first.substring(0, first.indexOf(plain.get(part.first()))), wide, out);
        }
        lastIn = in;
        lastOut = List.copyOf(out);
        shown.clear();
        shown.addAll(lastOut);
    }

    /** Quebra entre palavras, com o mesmo espaço do começo em cada linha. */
    private static void wrap(Font font, Component text, String indent, int wide, List<Component> out) {
        Letters ink = letters(text);
        String all = ink.text;
        int from = 0;
        for (int cut; (cut = all.indexOf('\n', from)) >= 0; from = cut + 1) wrap(font, all.substring(0, cut), ink, from, indent, wide, out); // quebras do texto, não da largura
        wrap(font, all, ink, from, indent, wide, out);
    }

    private static void wrap(Font font, String all, Letters ink, int from, String indent, int wide, List<Component> out) {
        while (from < all.length()) {
            int end = all.length();
            if (font.width(indent + all.substring(from)) > wide) { // a letra em negrito é mais larga, e a folga de uma palavra cobre
                int next = from;
                end = -1;
                while ((next = all.indexOf(' ', next + 1)) > 0 && font.width(piece(ink, all, from, next, indent)) <= wide) end = next;
                if (end < 0) end = next > 0 ? next : all.length();
            }
            out.add(piece(ink, all, from, end, indent));
            from = end;
            while (from < all.length() && all.charAt(from) == ' ') from++;
        }
    }

    private static Component piece(Letters ink, String all, int from, int end, String indent) {
        MutableComponent line = Component.empty().append(indent);
        put(line, new GamePt.Piece(all.substring(from, end), from, true), ink, 0);
        return line;
    }
}
