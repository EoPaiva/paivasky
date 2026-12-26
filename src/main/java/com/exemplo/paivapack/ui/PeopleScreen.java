package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.core.Duo;
import com.exemplo.paivapack.core.People.Person;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.player.PlayerSource;
import com.exemplo.paivapack.world.Teammates;
import java.text.SimpleDateFormat;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Com quem o jogador já fez dungeon: uma lista à esquerda, e a pessoa escolhida à direita, com a nota dele. */
public final class PeopleScreen extends InkScreen {
    private static final float ROW = 58;
    private static final int NAME = 16;
    private static final int NOTE = 60;
    private String chosen;
    private String search = "";
    private final Map<String, Duo> duos = Teammates.duos();
    /** Só quem dá para comparar, de quem mais ajuda no tempo para quem menos ajuda. */
    private boolean best;

    /** @param chosen de quem abrir a nota, ou nulo */
    public PeopleScreen(String chosen) {
        super("PaivaSky", null);
        this.chosen = chosen;
    }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float top = (tall ? 69 : 40) * s;
        ink.text(Style.MARK.at(s), "PaivaSky", margin, top, 0xFFFFFFFF);
        float base = top + (tall ? 88 : 46) * s;
        title(tall ? Style.TITLE : Style.TITLE_SMALL, t("Quem jogou com você", "Who played with you"), margin, base, Colors.WHITE);
        float gap = (wide ? 110 : 48) * s;
        float side = (wide ? 420 : 300) * s;
        float width = w - 2 * margin - side - gap;
        float x = margin + width + gap;
        float from = base + (tall ? 52 : 32) * s;
        float bottom = h - (tall ? 56 : 24) * s;
        List<Person> all = Teammates.people().list(search);
        if (best) all = all.stream().filter(p -> duos.containsKey(p.name)).sorted(Comparator.comparingLong(p -> duos.get(p.name).time())).toList();
        if (!duos.isEmpty()) {
            Type tab = Style.BODY.at(s);
            String one = t("Recentes", "Recent");
            String two = t("Com quem vai melhor", "Best with");
            float right = margin + width;
            word("sort:best", two, right - tab.width(two), from - 14 * s, best, () -> sort(true));
            word("sort:recent", one, right - tab.width(two) - 26 * s - tab.width(one), from - 14 * s, !best, () -> sort(false));
            from += 14 * s;
        }
        if (chosen == null && !all.isEmpty()) chosen = all.getFirst().name;
        person(x, from, side);

        if (all.isEmpty()) {
            furthest = 0;
            Type body = Style.BODY.at(s);
            float line = from + 22 * s;
            String why = search.isEmpty() ? t("Ninguém ainda. No fim de cada dungeon o mod anota com quem você jogou, quantas vezes cada um morreu e a pontuação. Quando a pessoa voltar ao seu grupo, ele conta. Fica só no seu computador.",
                    "No one yet. At the end of each dungeon the mod notes who you played with, how many times each one died and the score. When they join your party again, it tells you. It stays on your computer only.") : t("Ninguém com esse nome ou nota.", "No one with that name or note.");
            for (String l : body.wrap(why, Math.min(width, 640 * s))) {
                ink.text(body, l, margin, line, Colors.argb(1, Colors.DIM));
                line += 25 * s;
            }
            return;
        }
        window(from, bottom);
        float y = from - scroll;
        for (int i = 0; i < all.size(); i++, y += ROW * s) if (y < bottom && y + ROW * s > from) row(all.get(i), margin, y, width, arrive(i));
        noWindow();
        float content = y + scroll - from;
        furthest = Math.max(0, content - (bottom - from));
        rail(margin + width + 18 * s, from, bottom, content);
    }

    private void sort(boolean best) {
        this.best = best;
        chosen = null;
        scroll = 0;
        enter();
    }

    @Override
    protected void typed(String text) {
        if (!"find".equals(typing)) return;
        search = text;
        scroll = 0;
    }

    private void row(Person p, float x, float y, float width, float in) {
        Type name = Style.ROW.at(s);
        Type small = Style.LABEL.at(s);
        boolean on = p.name.equalsIgnoreCase(chosen);
        boolean over = spot("person:" + p.name, x, y, width, ROW * s, () -> {
            chosen = p.name;
            input = null;
        });
        ink.fade(in);
        String when = new SimpleDateFormat("dd/MM").format(new Date(p.last));
        ink.text(small, when, x + width - small.width(when), y + 24 * s, Colors.argb(1, Colors.DIM));
        ink.text(name, name.fit(p.name, width * 0.5F), x, y + 25 * s, Colors.argb(on || over ? 1 : 0.8, Colors.WHITE));
        Duo duo = best ? duos.get(p.name) : null;
        if (duo != null) ink.text(small, small.fit(duo.timeText() + t(", pontuação ", ", score ") + duo.scoreText(), width), x, y + 46 * s, Colors.argb(1, duo.faster() ? Colors.READY : Colors.DIM));
        else ink.text(small, small.fit(p.note.isEmpty() ? p.story() : p.note, width), x, y + 46 * s, Colors.argb(1, p.note.isEmpty() ? Colors.DIM : Colors.MOON));
        ink.rect(x, y + ROW * s - line(), width, line(), Colors.argb(on ? 0.6 : over ? 0.35 : 0.1, Colors.WHITE));
        ink.fade(1);
    }

    private void person(float x, float from, float width) {
        Type label = Style.LABEL.at(s);
        Type body = Style.BODY.at(s);
        field("find", search, t("Buscar nome ou nota", "Search name or note"), x, from - 14 * s, width, NAME, text -> search = text);
        Person p = chosen == null ? null : Teammates.people().get(chosen);
        if (chosen == null) return;
        float y = from + 84 * s;
        ink.text(Style.HERO.at(s), Style.HERO.at(s).fit(chosen, width), x, y, 0xFFFFFFFF);
        y += 36 * s;
        if (p != null && p.runs > 0) {
            y = fact(t("Dungeons com você", "Dungeons with you"), "" + p.runs, Colors.WHITE, x, y, width);
            y = fact(t("Mortes por corrida", "Deaths per run"), p.deathsText(), p.deathsEach() >= 1.5 ? Colors.DANGER : p.deaths == 0 ? Colors.READY : Colors.WHITE, x, y, width);
            y = fact(t("Pontuação média", "Average score"), "" + p.scoreEach(), p.scoreEach() >= 300 ? Colors.READY : Colors.WHITE, x, y, width);
            y = fact(t("Último andar", "Last floor"), p.floor, Colors.WHITE, x, y, width);
            Duo duo = duos.get(p.name);
            if (duo != null) {
                y = fact(t("Seu tempo juntos", "Your time together"), duo.timeText(), duo.faster() ? Colors.READY : Colors.WHITE, x, y, width);
                y = fact(t("Sua pontuação juntos", "Your score together"), duo.scoreText(), duo.score() >= 0.5 ? Colors.READY : Colors.WHITE, x, y, width);
            }
        } else {
            ink.text(body, t("Nenhuma dungeon com você ainda.", "No dungeons with you yet."), x, y, Colors.argb(1, Colors.DIM));
            y += 30 * s;
        }
        y += 10 * s;
        ink.text(label, t("Sua nota", "Your note"), x, y, Colors.argb(1, Colors.DIM));
        String who = chosen;
        field("note", p == null ? "" : p.note, t("Escreva e aperte Enter", "Type and press Enter"), x, y + 8 * s, width, NOTE, text -> Teammates.note(who, text));
        y += 66 * s;
        if (PlayerSource.linked()) {
            String see = t("Ver perfil", "See profile");
            pill("profile", see, x, y, pillWidth(see), 30 * s, true, () -> {
                onClose();
                KeyCommands.send("pv " + who);
            });
            x += pillWidth(see) + 12 * s;
        }
        if (p == null) return;
        String gone = t("Esquecer", "Forget");
        pill("forget", gone, x, y, pillWidth(gone), 30 * s, false, () -> {
            Teammates.forget(who);
            chosen = null;
        });
    }

    private float fact(String name, String value, int color, float x, float y, float width) {
        Type number = Style.VALUE.at(s);
        ink.text(Style.BODY.at(s), name, x, y, Colors.argb(1, Colors.DIM));
        ink.text(number, value, x + width - number.width(value), y, Colors.argb(1, color));
        return y + 28 * s;
    }
}
