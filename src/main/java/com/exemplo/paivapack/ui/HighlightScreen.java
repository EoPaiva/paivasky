package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.MomentText;
import com.exemplo.paivapack.core.Moments;
import com.exemplo.paivapack.core.Moments.Filter;
import com.exemplo.paivapack.core.Moments.Moment;
import com.exemplo.paivapack.core.Mp4;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.export.MomentCard;
import com.exemplo.paivapack.export.Outbox;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.video.Clips;
import com.exemplo.paivapack.video.Recorder;
import com.exemplo.paivapack.world.Highlights;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.Month;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

/** Os melhores momentos do perfil em uma linha do tempo. Cada um com o card, e com o vídeo se a gravação estava ligada. */
public final class HighlightScreen extends InkScreen {
    private enum Page { LIST, DETAIL, SETTINGS }

    private static final float ROW = 76;
    private static final float MONTH = 46;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final List<String> KINDS = List.of("", Moments.DROP, Moments.CHEST, Moments.RECORD, Moments.DRY, Moments.GOAL, Moments.MANUAL);

    private Page page = Page.LIST;
    private Filter filter = Filter.ALL;
    private Moment open;
    private int read = -1;
    private List<Moment> shown = List.of();
    private Map<String, Set<String>> choices = Map.of();
    private final Pictures pictures = new Pictures();
    /** O botão que pede um segundo clique. */
    private String sure = "";
    /** O que a última ação deu, embaixo dos botões. */
    private String said = "";
    private Mp4.Clip clip;
    private String clipOf = "";
    private long cutFrom;
    private long cutTo;
    private long used = -1;
    private boolean missing;

    public HighlightScreen() { super("PaivaSky", null); }

    /** Abre direto nos ajustes, como pede o botão do chat. */
    public HighlightScreen settings() {
        page = Page.SETTINGS;
        return this;
    }

    private static ZoneId zone() { return ZoneId.systemDefault(); }

    private static Path out() { return FabricLoader.getInstance().getGameDir().resolve("PaivaSky").toAbsolutePath().normalize(); }

    @Override
    public void removed() {
        super.removed();
        pictures.close();
    }

    private void go(Page next, Moment m) {
        page = next;
        open = m;
        sure = said = clipOf = "";
        clip = null;
        input = null;
        used = -1;
        if (m != null) look(m);
        enter();
    }

    /** Lê o vídeo do destaque fora do desenho. */
    private void look(Moment m) {
        missing = false;
        if (m.clip.isEmpty() || Highlights.videos() == null) return;
        Path file = Highlights.videos().resolve(m.clip);
        String name = m.clip;
        clipOf = name;
        Highlights.files(() -> {
            Mp4.Clip got = null;
            boolean gone = !Files.exists(file);
            try {
                if (!gone) got = Mp4.read(file);
            } catch (IOException e) {
                gone = true;
            }
            Mp4.Clip done = got;
            boolean lost = gone;
            minecraft.execute(() -> {
                if (!clipOf.equals(name)) return;
                clip = done;
                missing = lost;
                if (done == null) return;
                cutFrom = 0;
                cutTo = done.length();
            });
        });
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        if (read != Highlights.changes()) {
            read = Highlights.changes();
            shown = Highlights.book().find(filter, zone());
            choices = Highlights.book().choices(zone());
            if (open != null && !Highlights.book().all().contains(open)) go(Page.LIST, null);
            else if (open != null && !open.clip.equals(clipOf)) look(open); // o vídeo ficou pronto com a tela aberta
        }
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        String settings = t("Ajustes", "Settings");
        String list = t("Linha do tempo", "Timeline");
        float at = w - margin - pillWidth(settings);
        pill("page:settings", settings, at, top - 20 * s, pillWidth(settings), 28 * s, page == Page.SETTINGS, () -> go(Page.SETTINGS, null));
        at -= pillWidth(list) + 10 * s;
        pill("page:list", list, at, top - 20 * s, pillWidth(list), 28 * s, page != Page.SETTINGS, () -> go(Page.LIST, null));
        float base = top + (tall ? 88 : 46) * s;
        float bottom = h - (tall ? 56 : 22) * s;
        Style big = tall ? Style.TITLE : Style.TITLE_SMALL;
        if (!Highlights.ready() && page != Page.SETTINGS) {
            title(big, t("Lendo os seus destaques", "Reading your highlights"), margin, base, Colors.WHITE);
            return;
        }
        switch (page) {
            case LIST -> list(big, margin, base, w - 2 * margin, bottom, tall);
            case DETAIL -> detail(big, margin, base, w - 2 * margin, bottom, tall, wide);
            case SETTINGS -> settings(big, margin, base, w - 2 * margin, bottom, tall, wide);
        }
    }

    // ---- a linha do tempo

    private void filter(Filter next) {
        filter = next;
        read = -1;
        enter();
    }

    private static String kind(String kind) {
        return switch (kind) {
            case Moments.DROP -> "Drops";
            case Moments.CHEST -> t("Baús", "Chests");
            case Moments.RECORD -> t("Recordes", "Records");
            case Moments.DRY -> t("Secas", "Droughts");
            case Moments.GOAL -> t("Metas", "Goals");
            case Moments.MANUAL -> t("Marcados", "Marked");
            default -> t("Tudo", "All");
        };
    }

    /** O próximo da roda: tudo, cada um, e tudo de novo. */
    private static String next(List<String> all, String now) {
        int i = all.indexOf(now);
        return i + 1 < all.size() ? all.get(i + 1) : "";
    }

    private void list(Style big, float x, float base, float width, float bottom, boolean tall) {
        title(big, t("Destaques", "Highlights"), x, base, Colors.WHITE);
        float y = base + (tall ? 30 : 12) * s;
        float box = Math.min(320 * s, width * 0.36F);
        field("search", filter.text(), t("Buscar", "Search"), x, y, box, 40, text -> filter(new Filter(text.strip(), filter.kind(), filter.year(), filter.month(), filter.mode(), filter.starred(), filter.media())));
        float line = y + 23 * s;
        float at = x + box + 40 * s;
        List<String> years = List.copyOf(choices.get("year"));
        String year = filter.year() == 0 ? "" : "" + filter.year();
        at = word("year", year.isEmpty() ? t("Todos os anos", "All years") : year, at, line, !year.isEmpty(), () -> {
            String n = next(years, year);
            filter(new Filter(filter.text(), filter.kind(), n.isEmpty() ? 0 : Integer.parseInt(n), n.isEmpty() ? 0 : filter.month(), filter.mode(), filter.starred(), filter.media()));
        }) + 22 * s;
        at = word("month", filter.month() == 0 ? t("Todos os meses", "All months") : month(filter.month()), at, line, filter.month() > 0, () ->
                filter(new Filter(filter.text(), filter.kind(), filter.year(), (filter.month() + 1) % 13, filter.mode(), filter.starred(), filter.media()))) + 22 * s;
        List<String> modes = new ArrayList<>(choices.get("mode"));
        modes.addAll(choices.get("floor"));
        if (!modes.isEmpty()) word("mode", filter.mode().isEmpty() ? t("Todos os modos", "All modes") : MomentText.mode(filter.mode()), at, line, !filter.mode().isEmpty(), () ->
                filter(new Filter(filter.text(), filter.kind(), filter.year(), filter.month(), next(modes, filter.mode()), filter.starred(), filter.media())));
        y += 62 * s;
        at = x;
        for (String k : KINDS) at = word("kind:" + (k.isEmpty() ? "all" : k), kind(k), at, y, filter.kind().equals(k), () ->
                filter(new Filter(filter.text(), k, filter.year(), filter.month(), filter.mode(), filter.starred(), filter.media()))) + 24 * s;
        at += 14 * s;
        at = word("starred", t("Favoritos", "Favorites"), at, y, filter.starred(), () -> filter(new Filter(filter.text(), filter.kind(), filter.year(), filter.month(), filter.mode(), !filter.starred(), filter.media()))) + 24 * s;
        word("media", t("Com vídeo", "With video"), at, y, filter.media(), () -> filter(new Filter(filter.text(), filter.kind(), filter.year(), filter.month(), filter.mode(), filter.starred(), !filter.media())));
        float from = y + 18 * s;
        if (shown.isEmpty()) {
            empty(x, from + 30 * s, width);
            return;
        }
        window(from, bottom);
        float top = from - scroll;
        y = top;
        String group = "";
        int order = 0;
        for (Moment m : shown) {
            var when = Instant.ofEpochMilli(m.when).atZone(zone());
            String named = month(when.getMonthValue()) + " " + when.getYear();
            if (!named.equals(group)) {
                group = named;
                if (y + MONTH * s > from && y < bottom) ink.text(Style.LABEL.at(s), named, x, y + 32 * s, Colors.argb(1, Colors.DIM));
                y += MONTH * s;
            }
            if (y + ROW * s > from && y < bottom) row(m, x, y, width, order, DAY.format(when));
            order++;
            y += ROW * s;
        }
        noWindow();
        float content = y - top;
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    private static String month(int month) {
        String name = Month.of(month).getDisplayName(TextStyle.FULL_STANDALONE, Words.english() ? Locale.ENGLISH : Locale.of("pt", "BR"));
        return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
    }

    private void row(Moment m, float x, float y, float width, int order, String day) {
        ink.fade(arrive(order));
        boolean over = spot("moment:" + m.id, x, y, width, ROW * s, () -> go(Page.DETAIL, m));
        boolean star = spot("star:" + m.id, x, y, 26 * s, ROW * s, () -> star(m));
        float dot = 10 * s;
        if (m.star) ink.round(x + 2 * s, y + (ROW * s - dot) / 2, dot, dot, dot / 2, 0xFFFFFFFF);
        else ink.ring(x + 2 * s, y + (ROW * s - dot) / 2, dot, dot, dot / 2, line(), Colors.argb(star ? 1 : 0.4, Colors.WHITE));
        if (star) tip(List.of(m.star ? t("Tirar dos favoritos", "Remove from favorites") : t("Pôr nos favoritos", "Add to favorites")));
        float text = x + 44 * s;
        if (!m.clip.isEmpty() && Highlights.videos() != null) {
            float high = 50 * s;
            float wide = high * 16 / 9;
            picture(pictures.get(still(m), 320), text, y + (ROW * s - high) / 2, wide, high);
            ink.ring(text, y + (ROW * s - high) / 2, wide, high, 0, line(), Colors.argb(0.2, Colors.WHITE));
            text += wide + 18 * s;
        }
        Type label = Style.DETAIL.at(s);
        Type number = Style.HERO.at(s);
        String big = MomentText.big(m, true);
        float end = x + width - label.width("00/00") - 26 * s;
        ink.text(label, day, x + width - label.width(day), y + 45 * s, Colors.argb(1, Colors.DIM));
        if (!big.isEmpty()) {
            ink.text(number, big, end - number.width(big), y + 51 * s, Colors.argb(1, Colors.WHITE));
            end -= number.width(big) + 24 * s;
        }
        Type name = Style.ROW.at(s);
        ink.text(name, name.fit(MomentText.title(m), end - text), text, y + 34 * s, Colors.argb(over ? 1 : 0.92, Colors.WHITE));
        ink.text(label, label.fit(about(m), end - text), text, y + 55 * s, Colors.argb(1, Colors.DIM));
        ink.rect(x, y + ROW * s - line(), width, line(), Colors.argb(0.1, Colors.WHITE));
        ink.fade(1);
    }

    private static String about(Moment m) {
        List<String> all = new ArrayList<>(List.of(MomentText.about(m)));
        if (!m.place.isEmpty()) all.add(m.place + (m.floor.isEmpty() ? "" : " " + m.floor));
        if (m.partial) all.add(t("clipe parcial", "partial clip"));
        return String.join(", ", all);
    }

    private static Path still(Moment m) { return Highlights.videos().resolve(m.clip.replace(".mp4", ".png")); }

    private void star(Moment m) {
        m.star = !m.star;
        Highlights.changed();
        Highlights.save();
    }

    private void empty(float x, float y, float width) {
        Type body = Style.BODY.at(s);
        boolean none = Highlights.book().all().isEmpty();
        String text = !none ? t("Nenhum destaque com esse filtro.", "No highlight matches this filter.")
                : t("Os seus melhores momentos entram aqui sozinhos: um drop raro, um baú que rendeu muito, um recorde seu, uma seca que acabou, uma meta cumprida. Você também pode marcar um na hora, com uma tecla que você escolhe nos controles do Minecraft. Tudo fica só neste computador.",
                "Your best moments show up here on their own: a rare drop, a chest that paid off, a personal best, a drought that ended, a goal you met. You can also mark one as it happens, with a key you set in the Minecraft controls. Everything stays on this computer.");
        for (String l : body.wrap(text, Math.min(width, 680 * s))) {
            ink.text(body, l, x, y, Colors.argb(1, Colors.DIM));
            y += 25 * s;
        }
        furthest = 0;
    }

    // ---- um destaque

    private void detail(Style big, float x, float base, float width, float bottom, boolean tall, boolean wide) {
        Moment m = open;
        boolean photo = !m.clip.isEmpty() && Highlights.videos() != null && !missing;
        float gap = (wide ? 96 : 44) * s;
        boolean two = photo && width > 720 * s;
        float left = two ? (width - gap) * 0.46F : Math.min(width, 760 * s);
        String name = MomentText.title(m);
        title(big, big.at(s).fit(name, width), x, base, Colors.WHITE);
        float y = base + (tall ? 34 : 22) * s;
        Type body = Style.BODY.at(s);
        ink.text(body, body.fit(MomentText.about(m) + ", " + FULL.format(Instant.ofEpochMilli(m.when).atZone(zone())), width), x, y, Colors.argb(1, Colors.DIM));
        float from = y + 20 * s;
        window(from, bottom);
        float end = facts(m, x, from - scroll, left);
        float other = photo ? video(m, two ? x + left + gap : x, two ? from - scroll : end + 20 * s, two ? width - left - gap : width) : 0;
        noWindow();
        float content = Math.max(end, other) + scroll - from + 12 * s;
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    private float facts(Moment m, float x, float y, float width) {
        Type body = Style.BODY.at(s);
        Type value = Style.VALUE.at(s);
        String big = MomentText.big(m, true);
        if (!big.isEmpty()) {
            Type giant = Style.TITLE.at(s);
            y += 62 * s;
            ink.text(giant, big, x, y, 0xFFFFFFFF);
            ink.text(body, body.fit(MomentText.under(m, true), width - giant.width(big) - 16 * s), x + giant.width(big) + 16 * s, y, Colors.argb(1, Colors.DIM));
        }
        y += 14 * s;
        for (MomentText.Line l : MomentText.lines(m)) {
            y += 29 * s;
            String shown = value.fit(l.value(), width * 0.62F);
            ink.text(body, body.fit(l.name(), width - value.width(shown) - 14 * s), x, y, Colors.argb(1, Colors.DIM));
            ink.text(value, shown, x + width - value.width(shown), y, Colors.argb(1, Colors.WHITE));
        }
        y += 26 * s;
        field("name", m.name, t("Dar um nome a este momento", "Name this moment"), x, y, Math.min(width, 420 * s), 80, text -> {
            m.name = text.strip();
            Highlights.changed();
            Highlights.save();
        });
        y += 62 * s;
        String card = sure.equals("card") ? t("Já existe: trocar", "Already there: replace") : t("Salvar o card", "Save the card");
        float at = button("card", card, x, y, () -> card(m));
        at = button("star", m.star ? t("Tirar dos favoritos", "Remove from favorites") : t("Favoritar", "Favorite"), at, y, () -> star(m));
        if (at + 120 * s > x + width) {
            at = x;
            y += 42 * s;
        }
        button("delete", sure.equals("delete") ? t("Clique de novo para excluir", "Click again to delete") : t("Excluir destaque", "Delete highlight"), at, y, () -> twice("delete", () -> {
            Highlights.remove(m);
            go(Page.LIST, null);
        }));
        y += 46 * s;
        y = share(x, y + 10 * s, width);
        if (sure.equals("delete")) y = note(t("O destaque sai desta página e não volta sozinho.", "It leaves this page and does not come back by itself."), x, y, width);
        if (missing) {
            y = note(t("O vídeo não está mais na pasta. O feito continua guardado.", "The video is no longer in the folder. The moment itself is still saved."), x, y, width);
            button("find", t("Procurar uma cópia", "Look for a copy"), x, y - 6 * s, () -> find(m));
            y += 44 * s;
        }
        return said.isEmpty() ? y : note(said, x, y, width);
    }

    /** O que esconder no card, à vista ao lado do botão que o cria. */
    private float share(float x, float y, float width) {
        Config c = PaivaPack.config();
        float at = x;
        Type body = Style.BODY.at(s);
        String head = t("No card:", "On the card:");
        ink.text(body, head, at, y, Colors.argb(1, Colors.DIM));
        at += body.width(head) + 16 * s;
        at = word("share:nick", t("seu nome", "your name"), at, y, !c.shareNoNick, () -> save(() -> c.shareNoNick = !c.shareNoNick)) + 18 * s;
        at = word("share:money", t("valores", "values"), at, y, !c.shareNoMoney, () -> save(() -> c.shareNoMoney = !c.shareNoMoney)) + 18 * s;
        word("share:date", t("data", "date"), at, y, !c.shareNoDate, () -> save(() -> c.shareNoDate = !c.shareNoDate));
        return y + 30 * s;
    }

    private void save(Runnable change) {
        change.run();
        PaivaPack.config().save();
    }

    private float button(String name, String text, float x, float y, Runnable run) {
        pill(name, text, x, y - 20 * s, pillWidth(text), 32 * s, sure.equals(name), run);
        return x + pillWidth(text) + 10 * s;
    }

    private void twice(String name, Runnable run) {
        if (sure.equals(name)) {
            sure = "";
            run.run();
        } else sure = name;
    }

    private float note(String text, float x, float y, float width) {
        Type small = Style.DETAIL.at(s);
        for (String line : small.wrap(text, width)) {
            ink.text(small, line, x, y, Colors.argb(1, 0x9A9A9A));
            y += 20 * s;
        }
        return y + 8 * s;
    }

    private float video(Moment m, float x, float y, float width) {
        float high = clip == null ? width * 9 / 16 : width * clip.height() / clip.width();
        picture(pictures.get(still(m), 1280), x, y, width, high);
        if (spot("play", x, y, width, high, () -> Util.getPlatform().openPath(Highlights.videos().resolve(m.clip)))) ink.ring(x, y, width, high, 0, line(), Colors.argb(0.6, Colors.WHITE));
        y += high + 16 * s;
        Type body = Style.BODY.at(s);
        if (clip == null) return y;
        // A barra do vídeo inteiro, com o momento marcado e o pedaço do recorte
        float bar = y + 10 * s;
        ink.rect(x, bar, width, Math.max(2, 2 * s), Colors.argb(0.16, Colors.WHITE));
        float a = x + width * cutFrom / clip.length();
        float b = x + width * cutTo / clip.length();
        ink.rect(a, bar, b - a, Math.max(2, 2 * s), 0xFFFFFFFF);
        for (Moment o : Highlights.book().all()) if (o.clip.equals(m.clip)) ink.rect(x + width * o.mark / clip.length(), bar - 7 * s, Math.max(2, 2 * s), 16 * s, Colors.argb(o == m ? 1 : 0.5, o == m ? Colors.READY : Colors.WHITE));
        y = bar + 34 * s;
        String length = String.format(Locale.ROOT, "%.0fs", (cutTo - cutFrom) / 1000.0) + (m.partial ? t(", clipe parcial", ", partial clip") : "");
        ink.text(body, length, x, y, Colors.argb(1, Colors.WHITE));
        float at = x + Math.max(150 * s, body.width(length) + 26 * s);
        at = word("cut:from-", "-1s", at, y, false, () -> cut(-1000, 0)) + 10 * s;
        ink.text(body, t("começo", "start"), at, y, Colors.argb(1, Colors.DIM));
        at += body.width(t("começo", "start")) + 10 * s;
        at = word("cut:from+", "+1s", at, y, false, () -> cut(1000, 0)) + 30 * s;
        at = word("cut:to-", "-1s", at, y, false, () -> cut(0, -1000)) + 10 * s;
        ink.text(body, t("fim", "end"), at, y, Colors.argb(1, Colors.DIM));
        at += body.width(t("fim", "end")) + 10 * s;
        word("cut:to+", "+1s", at, y, false, () -> cut(0, 1000));
        y += 46 * s;
        at = button("open", t("Assistir", "Watch"), x, y, () -> Util.getPlatform().openPath(Highlights.videos().resolve(m.clip)));
        boolean whole = cutFrom == 0 && cutTo == clip.length();
        at = button("export", sure.equals("export") ? t("Confirmar a cópia", "Confirm the copy") : whole ? t("Exportar o vídeo", "Export the video") : t("Exportar o recorte", "Export the cut"), at, y, () -> twice("export", () -> export(m)));
        String drop = sure.equals("unclip") ? t("Clique de novo para remover", "Click again to remove") : t("Remover vídeo", "Remove video");
        if (at + pillWidth(drop) > x + width) {
            at = x;
            y += 42 * s;
        }
        button("unclip", drop, at, y, () -> twice("unclip", () -> {
            Highlights.unclip(m);
            go(Page.DETAIL, m);
        }));
        y += 38 * s;
        if (sure.equals("export")) y = note(t("Assista antes de mandar para alguém: nomes e outras pessoas no mundo podem aparecer. O chat e os painéis não entram. A cópia vai para ", "Watch it before you share it: names and other people in the world may show. Chat and panels are not in it. The copy goes to ") + out(), x, y, width);
        if (sure.equals("unclip")) y = note(t("Só o vídeo é apagado. O destaque e o tempo da corrida ficam.", "Only the video is deleted. The highlight and the run's time stay."), x, y, width);
        return y;
    }

    private void cut(long from, long to) {
        cutFrom = Math.clamp(cutFrom + from, 0, Math.max(0, cutTo - 1000));
        cutTo = Math.clamp(cutTo + to, Math.min(clip.length(), cutFrom + 1000), clip.length());
        sure = "";
    }

    // ---- os arquivos

    private void done(Path to) { minecraft.execute(() -> said = t("Pronto: ", "Done: ") + to); }

    private void failed(Exception e) {
        LoggerFactory.getLogger("PaivaPack").warn("Não consegui exportar", e);
        minecraft.execute(() -> said = t("Não deu para salvar. Veja se há espaço no disco.", "Could not save. Check your free disk space."));
    }

    private void card(Moment m) {
        Path to = out().resolve(Outbox.safe(MomentText.title(m) + " " + DateTimeFormatter.ISO_LOCAL_DATE.format(Instant.ofEpochMilli(m.when).atZone(zone()))) + ".png");
        if (Files.exists(to) && !sure.equals("card")) {
            sure = "card";
            said = t("Vai trocar ", "This replaces ") + to;
            return;
        }
        sure = "";
        said = t("Desenhando o card", "Drawing the card");
        Outbox.Shown shown = Outbox.Shown.of(PaivaPack.config());
        String nick = minecraft.getUser().getName();
        Path photo = m.clip.isEmpty() || Highlights.videos() == null ? null : still(m);
        Util.ioPool().execute(() -> {
            try {
                BufferedImage image = photo != null && Files.exists(photo) ? ImageIO.read(photo.toFile()) : null;
                Outbox.write(to, MomentCard.draw(m, image, nick, shown, zone()).png());
                done(to);
            } catch (IOException | RuntimeException | Error e) {
                failed(e instanceof Exception x ? x : new IOException(e));
            }
        });
    }

    private void export(Moment m) {
        Path from = Highlights.videos().resolve(m.clip);
        boolean whole = cutFrom == 0 && cutTo == clip.length();
        Mp4.Clip part = whole ? clip : clip.trim(cutFrom, cutTo);
        if (part == null) return;
        String base = Outbox.safe(MomentText.title(m) + " " + from.getFileName().toString().replace(".mp4", "") + (whole ? "" : " " + cutFrom / 1000 + " a " + cutTo / 1000));
        Path to = out().resolve(base + ".mp4");
        said = t("Copiando o vídeo", "Copying the video");
        Util.ioPool().execute(() -> {
            try {
                Outbox.write(to, Mp4.write(part));
                done(to);
            } catch (IOException | RuntimeException e) {
                failed(e);
            }
        });
    }

    /** O arquivo pode ter sido exportado, ou o jogador pode tê-lo em outra pasta. */
    private void find(Moment m) {
        Path to = Highlights.videos().resolve(m.clip);
        String stamp = m.clip.replace(".mp4", "");
        Highlights.files(() -> {
            boolean found = Clips.recover(out(), stamp, to);
            minecraft.execute(() -> {
                if (found) {
                    pictures.forget();
                    look(m);
                    said = "";
                    return;
                }
                said = t("Nenhuma cópia achada. Se você tem uma, ponha nesta pasta com o nome ", "No copy found. If you have one, put it in this folder named ") + m.clip;
                Util.getPlatform().openFile(to.getParent().toFile());
            });
        });
    }

    // ---- os ajustes

    private void settings(Style big, float x, float base, float width, float bottom, boolean tall, boolean wide) {
        title(big, t("Ajustes dos destaques", "Highlight settings"), x, base, Colors.WHITE);
        float from = base + (tall ? 40 : 20) * s;
        window(from, bottom);
        float gap = (wide ? 96 : 44) * s;
        boolean two = width > 720 * s;
        float left = two ? (width - gap) * 0.5F : width;
        float a = record(x, from - scroll, left);
        float b = what(two ? x + left + gap : x, two ? from - scroll : a + 24 * s, two ? width - left - gap : width);
        noWindow();
        float content = Math.max(a, b) + scroll - from + 10 * s;
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 16 * s, from, bottom, content);
    }

    private float head(String text, float x, float y) {
        ink.text(Style.LABEL.at(s), text, x, y + 14 * s, Colors.argb(1, Colors.DIM));
        return y + 24 * s;
    }

    private float choice(String name, String label, List<String> names, int now, float x, float y, float width, java.util.function.IntConsumer pick) {
        Type body = Style.BODY.at(s);
        y += 30 * s;
        ink.text(body, label, x, y, Colors.argb(1, Colors.WHITE));
        float end = x + width;
        for (int i = names.size() - 1; i >= 0; i--) {
            int one = i;
            end -= body.width(names.get(i));
            word(name + ":" + i, names.get(i), end, y, i == now, () -> pick.accept(one));
            end -= 20 * s;
        }
        return y;
    }

    private void set(Runnable change) {
        save(change);
        Recorder.again();
    }

    private float record(float x, float y, float width) {
        Config c = PaivaPack.config();
        y = head(t("Gravação", "Recording"), x, y);
        y = note2(t("Com a gravação ligada, o mod guarda na memória os últimos segundos do que você vê no mundo. Quando um destaque acontece, esse pedaço vira um vídeo neste computador, sem áudio. Sem destaque, ele some.",
                "With recording on, the mod keeps the last seconds of what you see in the world in memory. When a highlight happens, that piece becomes a video on this computer, without sound. With no highlight, it is gone."), x, y + 16 * s, width);
        y = note2(t("Não entram: chat, painéis, menus, outras janelas e o microfone. Podem aparecer: outros jogadores e os nomes em cima deles, ou algo que outro mod desenhe no mundo. A gravação para sozinha fora do SkyBlock, com o jogo atrás de outra janela ou no menu do Esc, e o que estava na memória é apagado.",
                "Not in it: chat, panels, menus, other windows and the microphone. May show: other players and the names above them, or anything another mod draws in the world. It stops by itself outside SkyBlock, with the game in the background or in the Esc menu, and what was in memory is erased."), x, y, width);
        y += 18 * s;
        boolean on = c.clipVideo && Highlights.allowed();
        String text = on ? t("Desligar a gravação", "Turn recording off") : t("Concordo e quero gravar", "I agree, start recording");
        pill("allow", text, x, y - 14 * s, pillWidth(text), 32 * s, !on, () -> Highlights.allow(!on));
        String state = on ? Recorder.recording() ? t("gravando agora", "recording now") : t("parada: ", "paused: ") + Recorder.why() : "";
        ink.text(Style.BODY.at(s), state, x + pillWidth(text) + 16 * s, y + 7 * s, Colors.argb(1, Colors.DIM));
        y += 24 * s;
        List<Integer> before = List.of(5, 10, 15, 30);
        List<Integer> after = List.of(0, 5, 10);
        y = choice("before", t("Segundos antes", "Seconds before"), before.stream().map(n -> "" + n).toList(), before.indexOf(c.clipBefore), x, y, width, i -> set(() -> c.clipBefore = before.get(i)));
        y = choice("after", t("Segundos depois", "Seconds after"), after.stream().map(n -> "" + n).toList(), after.indexOf(c.clipAfter), x, y, width, i -> set(() -> c.clipAfter = after.get(i)));
        y = choice("light", t("Qualidade", "Quality"), List.of(t("720p, 30 quadros", "720p, 30 frames"), t("leve, 480p, 20 quadros", "light, 480p, 20 frames")), c.clipLight ? 1 : 0, x, y, width, i -> set(() -> c.clipLight = i == 1));
        List<Long> sizes = List.of(1024L, 2048L, 5120L, 10240L);
        y = choice("quota", t("Espaço por perfil", "Space per profile"), sizes.stream().map(n -> n / 1024 + " GB").toList(), sizes.indexOf(c.clipQuota), x, y, width, i -> set(() -> c.clipQuota = sizes.get(i)));
        y = choice("clean", t("Ao encher", "When full"), List.of(t("parar de gravar", "stop recording"), t("apagar os mais antigos", "delete the oldest")), c.clipClean ? 1 : 0, x, y, width, i -> set(() -> c.clipClean = i == 1));
        if (Highlights.videos() != null) {
            if (used == -1) {
                used = -2;
                Path at = Highlights.videos();
                Highlights.files(() -> {
                    long n = Clips.size(at);
                    minecraft.execute(() -> used = n);
                });
            }
            y += 30 * s;
            Type body = Style.BODY.at(s);
            String much = used < 0 ? "" : megas(used) + t(" de ", " of ") + megas(c.clipQuota << 20);
            ink.text(body, t("Em uso", "In use"), x, y, Colors.argb(1, Colors.WHITE));
            ink.text(body, much, x + width - body.width(much), y, Colors.argb(1, Colors.DIM));
            bar(x, y + 10 * s, width, Math.max(0, used) / (float) (c.clipQuota << 20), Colors.WHITE, 1);
            y += 44 * s;
            button("folder", t("Abrir a pasta dos vídeos", "Open the video folder"), x, y, () -> {
                File folder = Highlights.videos().toFile();
                if (folder.isDirectory() || folder.mkdirs()) Util.getPlatform().openFile(folder);
            });
            y += 30 * s;
        }
        return y;
    }

    private float note2(String text, float x, float y, float width) {
        Type small = Style.BODY.at(s);
        for (String line : small.wrap(text, width)) {
            ink.text(small, line, x, y, Colors.argb(1, 0xB8B8B8));
            y += 23 * s;
        }
        return y + 8 * s;
    }

    static String megas(long bytes) { return bytes >= 1L << 30 ? String.format(Locale.ROOT, "%.1f GB", bytes / (double) (1L << 30)) : bytes / (1 << 20) + " MB"; }

    private float what(float x, float y, float width) {
        Config c = PaivaPack.config();
        List<String> no = List.of(t("sim", "yes"), t("não", "no"));
        y = head(t("O que vira destaque", "What becomes a highlight"), x, y);
        y = choice("drops", t("Drops raros ou caros", "Rare or pricey drops"), no, c.momentDrops ? 0 : 1, x, y, width, i -> save(() -> c.momentDrops = i == 0));
        y = choice("chests", t("Baús que renderam muito", "Chests that paid off"), no, c.momentChests ? 0 : 1, x, y, width, i -> save(() -> c.momentChests = i == 0));
        y = choice("records", t("Recordes seus", "Your records"), no, c.momentRecords ? 0 : 1, x, y, width, i -> save(() -> c.momentRecords = i == 0));
        y = choice("dry", t("Fim de uma seca do /azar", "End of a /luck drought"), no, c.momentDry ? 0 : 1, x, y, width, i -> save(() -> c.momentDry = i == 0));
        y = choice("goals", t("Metas e desafios do dia", "Goals and daily challenges"), no, c.momentGoals ? 0 : 1, x, y, width, i -> save(() -> c.momentGoals = i == 0));
        y = choice("notice", t("Avisar na tela", "Tell me on screen"), no, c.momentNotice ? 0 : 1, x, y, width, i -> save(() -> c.momentNotice = i == 0));
        y += 34 * s;
        y = head(t("Um drop comum entra a partir de", "A common drop counts from"), x, y);
        field("worth", Prices.format(c.momentWorth), "5M", x, y - 8 * s, 160 * s, 12, text -> amount(text, v -> c.momentWorth = v));
        y += 50 * s;
        y = head(t("Um baú entra com esta margem", "A chest counts with this margin"), x, y);
        field("margin", Prices.format(c.momentMargin), "10M", x, y - 8 * s, 160 * s, 12, text -> amount(text, v -> c.momentMargin = v));
        y += 56 * s;
        return note(t("Itens que você acompanha em /azar entram sempre. Para marcar um momento na hora, escolha uma tecla em Opções, Controles, PaivaSky.", "Items you follow in /luck always count. To mark a moment as it happens, set a key in Options, Controls, PaivaSky."), x, y, width);
    }

    private void amount(String text, java.util.function.DoubleConsumer put) {
        double value = Digits.amount(text.strip());
        if (value > 0 && Double.isFinite(value)) save(() -> put.accept(value));
    }

    @Override
    protected boolean key(int key) {
        if (key == GLFW.GLFW_KEY_BACKSPACE && page != Page.LIST) {
            go(Page.LIST, null);
            return true;
        }
        if (page != Page.DETAIL || shown.isEmpty()) return false;
        int step = key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_DOWN ? 1 : key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_UP ? -1 : 0;
        int at = shown.indexOf(open) + step;
        if (step == 0 || at < 0 || at >= shown.size()) return false;
        go(Page.DETAIL, shown.get(at));
        return true;
    }
}
