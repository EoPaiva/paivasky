package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.CritterNames;
import com.exemplo.paivapack.core.CritterMarks;
import com.exemplo.paivapack.core.Feast;
import com.exemplo.paivapack.core.MarkStyle;
import com.exemplo.paivapack.core.Rarity;
import com.exemplo.paivapack.core.SafariChat;
import com.exemplo.paivapack.core.SafariList;
import com.exemplo.paivapack.core.SafariList.Biome;
import com.exemplo.paivapack.core.SafariList.Critter;
import com.exemplo.paivapack.core.SafariRun.Mode;
import com.exemplo.paivapack.core.SafariStyle;
import com.exemplo.paivapack.core.SafariStyle.Look;
import com.exemplo.paivapack.core.SafariStyle.Notice;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.FeastShow;
import com.exemplo.paivapack.hud.Sheet;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.ui.KitScreen.Tone;
import com.exemplo.paivapack.ui.KitScreen.Zone;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

/** As abas de ajustes do Safari: nomes, avisos, chat e comemoração. */
final class SafariSettings {
    private static final float LINE = 16;

    private final SafariScreen s;
    private Notice notice = Notice.FULL_PARTY;
    private String saving = "";

    SafariSettings(SafariScreen screen) { s = screen; }

    private static Config c() { return PaivaPack.config(); }

    private static SafariStyle style() { return c().safariStyle; }

    private static void save(Runnable change) {
        change.run();
        c().save();
    }

    private static <T> void flip(Set<T> all, T one) { save(() -> { if (!all.remove(one)) all.add(one); }); }

    private static String id(Object o) { return o.toString().toLowerCase(Locale.ROOT).replace(' ', '_'); }

    /** Uma linha com o nome e a chave. @return o alto da próxima */
    private float option(String id, String name, boolean on, float x, float y, float w, Zone zone, Runnable act) {
        s.k.label(name, x, y, w - 28, on ? Kit.TEXT : Kit.SOFT, 8.5F, false);
        s.toggle(id, x + w - 20, y - 1, on, zone, act);
        return y + LINE;
    }

    private float head(String text, float x, float y) {
        s.k.text(text, x, y, Kit.TEXT, 9.5F, true);
        return y + 16;
    }

    // ---- nomes

    void names(float x, float top, float wide, float room) {
        s.scrolling("list", s.list, x + 8, top, wide - 16, room, Kit.GLASS, start -> {
            SafariStyle st = style();
            float left = x + 16, w = wide - 32, half = (w - 20) / 2, right = left + half + 20, y = start + 6;
            y = option("names:on", t("Usar os meus nomes e detalhes", "Use my names and details"), c().safariNames, left, y, half, Zone.LIST, () -> save(() -> c().safariNames = !c().safariNames));
            float b = option("names:distance", t("Distância", "Distance"), c().mark(MarkStyle.Kind.CRITTER).distance, right, start + 6, half, Zone.LIST, () -> save(() -> c().markToChange(MarkStyle.Kind.CRITTER).distance = !c().mark(MarkStyle.Kind.CRITTER).distance));
            y = option("names:pity", t("Cápsulas até a certa", "Capsules until guaranteed"), st.pity, left, y, half, Zone.LIST, () -> save(() -> st.pity = !st.pity));
            b = option("names:eagle", t("Uso um Eagle: incomum não escapa", "I use an Eagle: uncommons can't escape"), st.eagle, right, b, half, Zone.LIST, () -> save(() -> st.eagle = !st.eagle));
            y = Math.max(y, b) + 2;
            s.chooser(new String[] {"names:mark", "names:first", "names:tier", "names:fixed"}, new String[] {t("Cor da marca", "Mark color"), t("Já peguei ou não", "Caught or not"), t("Raridade", "Rarity"), t("Branco", "White")},
                    st.nameColor, -1, left, y, w, Zone.LIST, n -> save(() -> st.nameColor = n));
            y += 26;
            y += s.k.paragraph(t("Escreva outro nome para uma criatura e ele vale nas marcas, nos painéis, no chat e nos itens, só para você. A chave tira o nome de cima dela e deixa o contorno.",
                    "Type another name for a critter and it shows in marks, panels, chat and items, only for you. The switch removes the name above it and keeps the outline."), left, y, w, Kit.FAINT, 8, false) + 8;
            for (Biome biome : Biome.values()) {
                s.k.text(biome.label, left, y, 0xFF000000 | Colors.soft(st.tint(biome, biome.color)), 9.5F, true);
                y += 16;
                int i = 0;
                for (Critter one : biome.critters()) {
                    float at = i % 2 == 0 ? left : right;
                    s.k.label(one.name(), at, y + 3, 74, 0xFF000000 | Rarity.soft(one.tier()), 8.5F, false);
                    s.field("name:" + id(one.name()), c().critterNames.getOrDefault(one.name(), ""), t("nome próprio", "own name"), at + 76, y, half - 106, Zone.LIST, false, 24, v -> save(() -> CritterNames.call(c().critterNames, one.name(), v)));
                    s.toggle("tag:" + id(one.name()), at + half - 20, y + 2, !st.nameless.contains(one.name()), Zone.LIST, () -> flip(st.nameless, one.name()));
                    if (i++ % 2 == 1) y += 19;
                }
                y += i % 2 == 0 ? 7 : 26;
            }
            return y - start + 4;
        });
    }

    // ---- o que as marcas ganham

    /** Biomas e modos em que nada é marcado, e cada item do chão. @return o alto da próxima */
    float marks(float left, float y, float w) {
        SafariStyle st = style();
        float half = (w - 20) / 2, right = left + half + 20;
        y = head(t("Onde marcar", "Where to mark"), left, y);
        float a = option("only:here", t("Só no bioma em que estou", "Only in the biome I am in"), st.onlyHere, left, y, half, Zone.LIST, () -> save(() -> st.onlyHere = !st.onlyHere));
        float b = y;
        for (Biome biome : Biome.values()) {
            Integer own = st.biomeColors.get(biome);
            swatch("biome:color:" + id(biome.name()), right, b, 0xFF000000 | Colors.soft(st.tint(biome, biome.color)), () -> save(() -> {
                Integer next = CritterMarks.next(own);
                if (next == null) st.biomeColors.remove(biome);
                else st.biomeColors.put(biome, next);
            }));
            b = option("biome:" + id(biome.name()), biome.label, !st.skip.contains(biome), right + 18, b, half - 18, Zone.LIST, () -> flip(st.skip, biome));
        }
        s.k.text(t("Criaturas em cada modo", "Critters in each mode"), left, a + 2, Kit.FAINT, 8, false);
        a = modes("critters", st.noCritters, left, a + 14, half);
        s.k.text(t("Itens do chão em cada modo", "Floor items in each mode"), left, a + 2, Kit.FAINT, 8, false);
        a = modes("drops", st.noDrops, left, a + 14, half);
        return Math.max(a, b) + 10;
    }

    private float modes(String what, Set<Mode> off, float x, float y, float w) {
        String[] names = {"Unique", "Full Clear", "Sparkling"};
        float each = (w - 8) / 3;
        for (Mode m : Mode.values()) chip(what + ":" + id(m), names[m.ordinal()], !off.contains(m), x + m.ordinal() * (each + 4), y, each, Zone.LIST, () -> flip(off, m));
        return y + 20;
    }

    private void chip(String id, String name, boolean on, float x, float y, float w, Zone zone, Runnable act) {
        boolean over = s.hit(id, x, y, w, 15, zone, act);
        s.k.plate(x, y, w, 15, on ? Kit.SELECTED : over ? Kit.CONTROL_HOVER : Kit.CONTROL);
        String shown = s.k.fit(name, w - 6, 8, on);
        s.k.text(shown, x + (w - s.k.width(shown, 8, on)) / 2, y + 3.5F, on ? Kit.TEXT : Kit.FAINT, 8, on);
        s.ring(id, x, y, w, 15);
    }

    private void swatch(String id, float x, float y, int color, Runnable act) {
        boolean over = s.hit(id, x - 2, y - 2, 16, 14, Zone.LIST, act);
        s.k.plate(x, y, 10, 10, over ? Kit.TEXT : Kit.EDGE);
        s.k.plate(x + 1, y + 1, 8, 8, color);
        s.ring(id, x, y, 10, 10);
    }

    // ---- avisos

    void notices(float x, float top, float wide, float room) {
        float listed = Math.min(210, (wide - 40) * 0.42F);
        s.scrolling("list", s.list, x + 8, top, listed + 16, room, Kit.GLASS, start -> {
            float y = start + 6, left = x + 16;
            y = option("notices:on", t("Bioma, partida, grupo e concurso", "Biome, run, party and contest"), c().safariNotices, left, y, listed, Zone.LIST, () -> save(() -> c().safariNotices = !c().safariNotices));
            y = option("notices:bar", t("Barra de tempo embaixo", "Time bar below"), style().bars, left, y, listed, Zone.LIST, () -> save(() -> style().bars = !style().bars)) + 6;
            for (Notice n : Notice.values()) {
                String id = "notice:" + id(n.name());
                Look l = style().look(n);
                boolean over = s.hit(id, left - 4, y - 3, listed - 26, 15, Zone.LIST, () -> {
                    notice = n;
                    s.side.jump(0);
                });
                if (n == notice) s.k.plate(left - 4, y - 3, listed + 6, 15, Kit.SELECTED);
                s.k.plate(left, y + 1, 6, 6, 0xFF000000 | color(n, l));
                s.k.label(n.label(), left + 12, y, listed - 42, l.off ? Kit.FAINT : over || n == notice ? Kit.TEXT : Kit.SOFT, 8.5F, false);
                s.toggle(id + ":on", left + listed - 20, y - 1, !l.off, Zone.LIST, () -> save(() -> style().change(n, z -> z.off = !z.off)));
                s.ring(id, left - 4, y - 3, listed - 26, 14);
                y += LINE;
            }
            return y - start + 4;
        });
        float left = x + listed + 34, w = wide - listed - 50;
        s.scrolling("side", s.side, left - 6, top, w + 12, room, Kit.GLASS, start -> notice(left, start + 6, w) - start + 6);
    }

    private static int color(Notice n, Look l) { return l.color >= 0 ? l.color : n.color >= 0 ? n.color : Colors.soft(Biome.ICY.color); }

    private void set(Consumer<Look> job) { save(() -> style().change(notice, job)); }

    private float notice(float x, float y, float w) {
        Notice n = notice;
        Look l = style().look(n);
        y = head(n.label(), x, y);
        s.field("notice:text", l.text, n.usual(), x, y, w, Zone.DETAIL, false, 80, v -> set(z -> z.text = v));
        y += 21;
        String word = switch (n) { case BIOME -> "{biome}"; case SPARKLING -> "{critter}"; case HIDEYHO -> "{place}"; case TICKET -> "{ticket}"; default -> ""; };
        if (!word.isEmpty()) {
            s.k.text(word + " " + switch (n) { case BIOME -> t("vira o nome do bioma", "becomes the biome name"); case SPARKLING -> t("vira o nome da criatura", "becomes the critter name"); case HIDEYHO -> t("vira o lugar", "becomes the place");
                default -> t("vira o tipo do ticket", "becomes the ticket type"); }, x, y, Kit.FAINT, 8, false);
            y += 14;
        }
        s.chooser(new String[] {"mode:both", "mode:text", "mode:sound"}, new String[] {t("Texto e som", "Text and sound"), t("Só o texto", "Text only"), t("Só o som", "Sound only")}, l.mode, -1, x, y, w, Zone.DETAIL, i -> set(z -> z.mode = i));
        y += 25;
        float wide = s.button("notice:try", t("Ver como fica", "Preview"), x, y, w, Zone.DETAIL, Tone.PRIMARY, this::hear);
        s.button("notice:usual", t("Voltar ao de fábrica", "Back to default"), x + wide + 6, y, w - wide - 6, Zone.DETAIL, Tone.QUIET, () -> save(() -> style().notices.remove(n)));
        y += 28;
        s.k.text(t("Cor", "Color"), x, y, Kit.SOFT, 8.5F, false);
        float at = x + 40;
        for (int i = -1; i < CritterMarks.COLORS.size(); i++) {
            int rgb = i < 0 ? -1 : CritterMarks.COLORS.get(i);
            String id = "notice:color:" + (i + 1);
            boolean over = s.hit(id, at - 1, y - 3, 15, 15, Zone.DETAIL, () -> set(z -> z.color = rgb));
            s.k.plate(at, y - 2, 12, 12, l.color == rgb ? Kit.TEXT : over ? Kit.SOFT : Kit.EDGE);
            s.k.plate(at + 1.5F, y - 0.5F, 9, 9, 0xFF000000 | (rgb < 0 ? n.color >= 0 ? n.color : Colors.soft(Biome.ICY.color) : rgb));
            s.ring(id, at, y - 2, 12, 12);
            at += 16;
        }
        y += 19;
        y += s.slider("notice:seconds", t("Tempo na tela", "Time on screen"), 1, 15, 0.5, l.seconds, v -> Sheet.number(v) + " s", x, y, w, v -> set(z -> z.seconds = v)) + 4;
        y += s.slider("notice:volume", "Volume", 0, 100, 5, l.volume, v -> Math.round(v) + "", x, y, w, v -> set(z -> z.volume = (int) Math.round(v))) + 4;
        y += s.slider("notice:pitch", t("Tom", "Pitch"), 0.5, 2, 0.05, l.pitch > 0 ? l.pitch : n.pitch, v -> String.format(Locale.ROOT, "%.2f", v).replace(".", t(",", ".")), x, y, w, v -> set(z -> z.pitch = v)) + 6;
        s.k.text(t("Som", "Sound"), x, y, Kit.SOFT, 8.5F, false);
        y += 14;
        int per = w > 280 ? 5 : w > 200 ? 4 : 3, i = 0;
        float each = (w - (per - 1) * 4) / per;
        String now = l.sound.isEmpty() ? n.sound : l.sound;
        for (String sound : SafariStyle.SOUNDS.keySet()) {
            chip("sound:" + id(sound), sound, sound.equals(now), x + i % per * (each + 4), y + i / per * 18, each, Zone.DETAIL, () -> {
                set(z -> z.sound = sound.equals(n.sound) ? "" : sound);
                hear();
            });
            i++;
        }
        y += (i + per - 1) / per * 18 + 4;
        s.field("notice:sound", SafariStyle.SOUNDS.containsKey(l.sound) ? "" : l.sound, t("ou o nome de um som do jogo", "or any game sound id"), x, y, w, Zone.DETAIL, false, 80, v -> set(z -> z.sound = v));
        y += 23;
        return y;
    }

    private void hear() {
        Alerts.safari(notice, "", Colors.soft(Biome.ICY.color), Map.of("biome", "Icy", "critter", "Macaw", "place", t("Dentro, no sótão", "Inside, attic"), "ticket", "Safari"));
        if (style().look(notice).off) s.toast(t("Este aviso está desligado", "This alert is off"));
    }

    // ---- chat e grupo

    void chat(float x, float top, float wide, float room) {
        s.scrolling("list", s.list, x + 8, top, wide - 16, room, Kit.GLASS, start -> {
            Config c = c();
            SafariStyle st = style();
            float left = x + 16, w = wide - 32, half = (w - 20) / 2, right = left + half + 20;
            float y = option("chat:on", t("Limpar o chat do Safari", "Clean the Safari chat"), c.safariChat, left, start + 6, half, Zone.LIST, () -> save(() -> c.safariChat = !c.safariChat));
            y += s.k.paragraph(t("Aceso é o que some do chat. O mod continua lendo tudo, e o que um jogador escreve nunca some.", "Lit is what leaves the chat. The mod still reads everything, and what a player writes never disappears."), left, y, w, Kit.FAINT, 8, false) + 6;
            int per = w > 480 ? 5 : w > 360 ? 4 : 3, i = 0;
            float each = (w - (per - 1) * 4) / per;
            for (SafariChat one : SafariChat.values()) {
                chip("chat:" + id(one.name()), one.label(), c.safariQuiet.contains(one), left + i % per * (each + 4), y + i / per * 18, each, Zone.LIST, () -> flip(c.safariQuiet, one));
                i++;
            }
            y += (i + per - 1) / per * 18 + 8;
            float a = head(t("Tempos no chat", "Times in chat"), left, y);
            a = option("best:on", t("Escrever cada tempo e o recorde", "Write each time and the best"), c.safariBests, left, a, half, Zone.LIST, () -> save(() -> c.safariBests = !c.safariBests));
            for (SafariStyle.Best b : SafariStyle.Best.values()) a = option("best:" + id(b.name()), b.label(), !st.noBests.contains(b), left + 10, a, half - 10, Zone.LIST, () -> flip(st.noBests, b));
            s.k.text(t("Casas depois do segundo", "Decimals after the second"), left, a + 4, Kit.SOFT, 8.5F, false);
            s.chooser(new String[] {"clock:0", "clock:1", "clock:2", "clock:3"}, new String[] {"2:31", "2:31.9", "2:31.98", "2:31.987"}, st.decimals, -1, left, a + 17, half, Zone.LIST, n -> save(() -> st.decimals = n));
            a += 42;
            a = option("clock:session", t("Partidas de agora no painel de tempos", "Runs of this session in the splits panel"), st.session, left, a, half, Zone.LIST, () -> save(() -> st.session = !st.session));
            float b = head(t("Falar com o grupo", "Tell the party"), right, y);
            b = option("tell:done", t("Bioma completo (fd, cd, id, hd)", "Biome complete (fd, cd, id, hd)"), c.safariDoneTell, right, b, half, Zone.LIST, () -> save(() -> c.safariDoneTell = !c.safariDoneTell));
            b = option("tell:start", t("Itens que ainda preciso usar", "Items I still have to use"), c.safariStartTell, right, b, half, Zone.LIST, () -> save(() -> c.safariStartTell = !c.safariStartTell));
            b = option("tell:award", t("Conquistas", "Achievements"), c.safariAwardTell, right, b, half, Zone.LIST, () -> save(() -> c.safariAwardTell = !c.safariAwardTell));
            b = option("tell:hotspots", t("O bioma de cada um, se eu for o líder", "Everyone's biome, if I lead"), c.safariHotspotAll, right, b, half, Zone.LIST, () -> save(() -> c.safariHotspotAll = !c.safariHotspotAll));
            b = option("tell:ticket", t("Ticket garantido", "Ticket secured"), c.safariTicketTell, right, b, half, Zone.LIST, () -> save(() -> c.safariTicketTell = !c.safariTicketTell));
            s.field("tell:ticket:text", c.safariTicketText, "Ticket earned!", right, b, half, Zone.LIST, false, 80, v -> save(() -> c.safariTicketText = v));
            b = head(t("Conferir no Unique", "Check in Unique"), right, b + 26);
            b += s.k.paragraph(t("Depois da primeira captura, estas continuam pedindo uma olhada se alguém do grupo ainda não tem a sparkling.", "After the first catch, these still ask for a look if someone in the party has no sparkling one."), right, b, half, Kit.FAINT, 8, false) + 5;
            int j = 0;
            float cell = (half - 8) / 3;
            for (String name : SafariStyle.open()) {
                chip("check:" + id(name), name, st.checks.contains(name), right + j % 3 * (cell + 4), b + j / 3 * 18, cell, Zone.LIST, () -> flip(st.checks, name));
                j++;
            }
            b += (j + 2) / 3 * 18;
            return Math.max(a, b) - start + 8;
        });
    }

    // ---- festa

    private static void recipe(Feast f) { save(() -> style().feast = f); }

    void feast(float x, float top, float wide, float room) {
        float listed = Math.min(170, (wide - 40) * 0.36F);
        Feast f = style().feast;
        int chosen = f.style();
        s.scrolling("list", s.list, x + 8, top, listed + 16, room, Kit.GLASS, start -> {
            float left = x + 16, y = start + 6;
            y = option("feast:on", t("Comemorar", "Celebrate"), c().safariFeast, left, y, listed, Zone.LIST, () -> save(() -> c().safariFeast = !c().safariFeast));
            y = option("feast:always", t("Também as repetidas", "Repeated ones too"), style().feastAlways, left, y, listed, Zone.LIST, () -> save(() -> style().feastAlways = !style().feastAlways)) + 4;
            for (String name : List.copyOf(style().feasts.keySet())) {
                boolean on = style().feasts.get(name).equals(f);
                row("saved:" + id(name), name, on, left, y, listed - 18, () -> recipe(style().feasts.get(name)));
                boolean over = s.hit("gone:" + id(name), left + listed - 14, y - 3, 16, 14, Zone.LIST, () -> save(() -> style().feasts.remove(name)));
                s.k.glyph(Kit.Glyph.CROSS, left + listed - 6, y + 4, over ? Kit.TEXT : Kit.FAINT);
                s.ring("gone:" + id(name), left + listed - 14, y - 3, 16, 14);
                y += LINE;
            }
            for (int i = 0; i < Feast.STYLES.size(); i++) {
                int n = i;
                row("style:" + i, Feast.STYLES.get(i), i == chosen, left, y, listed, () -> recipe(Feast.preset(n)));
                y += LINE;
            }
            return y - start + 4;
        });
        float left = x + listed + 34, w = wide - listed - 50;
        s.scrolling("side", s.side, left - 6, top, w + 12, room, Kit.GLASS, start -> recipe(f, left, start + 6, w) - start + 6);
    }

    private void row(String id, String name, boolean on, float x, float y, float w, Runnable act) {
        boolean over = s.hit(id, x - 4, y - 3, w + 4, 15, Zone.LIST, act);
        if (on) s.k.plate(x - 4, y - 3, w + 8, 15, Kit.SELECTED);
        s.k.label(name, x, y, w - 4, on || over ? Kit.TEXT : Kit.SOFT, 8.5F, on);
        s.ring(id, x - 4, y - 3, w + 6, 14);
    }

    private float recipe(Feast f, float x, float y, float w) {
        float at = x;
        at += s.button("feast:try", t("Ver a festa", "Preview"), at, y, w, Zone.DETAIL, Tone.PRIMARY, () -> FeastShow.start(style().feast, "Sparkling Macaw", Rarity.soft("LEGENDARY"), true)) + 6;
        at += s.button("feast:copy", t("Copiar código", "Copy code"), at, y, w, Zone.DETAIL, Tone.QUIET, () -> {
            Minecraft.getInstance().keyboardHandler.setClipboard(style().feast.write());
            s.toast(t("Código copiado", "Code copied"));
        }) + 6;
        s.button("feast:paste", t("Colar código", "Paste code"), at, y, x + w - at, Zone.DETAIL, Tone.QUIET, () -> {
            Feast got = Feast.read(Minecraft.getInstance().keyboardHandler.getClipboard());
            if (got != null) recipe(got);
            s.toast(got == null ? t("Isso não é um código de festa", "That is not a celebration code") : t("Festa colada", "Celebration pasted"));
        });
        y += 22;
        s.field("feast:name", saving, t("Nome para guardar", "Name to save"), x, y, w - 70, Zone.DETAIL, false, 24, v -> saving = v);
        s.button("feast:save", t("Guardar", "Save"), x + w - 62, y, 62, Zone.DETAIL, Tone.QUIET, () -> {
            String name = SafariStyle.clean(saving, 24);
            if (name.isEmpty()) return;
            boolean room = style().feasts.containsKey(name) || style().feasts.size() < SafariStyle.FEASTS;
            if (room) save(() -> style().feasts.put(name, style().feast));
            s.toast(room ? t("Festa guardada", "Celebration saved") : t("Já são doze festas guardadas", "Twelve are already saved"));
        });
        y += 23;
        s.k.text(t("Texto no alto e embaixo", "Text at the top and bottom"), x, y, Kit.SOFT, 8.5F, false);
        s.field("feast:caption", f.caption(), t("sem texto", "no text"), x, y + 13, w, Zone.DETAIL, false, 40, v -> recipe(style().feast.named(v)));
        y += 36;
        float half = (w - 16) / 2;
        List<Object[]> numbers = new ArrayList<>();
        numbers.add(new Object[] {"seconds", t("Duração", "Length"), 1, 30, f.seconds(), " s"});
        numbers.add(new Object[] {"volume", t("Volume da música", "Music volume"), 0, 100, f.volume(), ""});
        numbers.add(new Object[] {"stems", t("Instrumentos", "Instruments"), 0, Feast.STEMS, f.instruments(), ""});
        numbers.add(new Object[] {"detail", t("Detalhe (0 é o mais leve)", "Detail (0 is lightest)"), 0, 2, f.detail(), ""});
        numbers.add(new Object[] {"pulse", t("Cor de fundo", "Background color"), 0, Feast.MOST, f.pulse(), ""});
        numbers.add(new Object[] {"frame", t("Moldura", "Frame"), 0, Feast.MOST, f.frame(), ""});
        numbers.add(new Object[] {"shake", t("Texto tremendo", "Text shake"), 0, Feast.MOST, f.shake(), ""});
        numbers.add(new Object[] {"gradient", t("Cores correndo", "Moving colors"), 0, Feast.MOST, f.gradient(), ""});
        numbers.add(new Object[] {"callout", t("Vezes que o texto aparece", "Times the text shows"), 0, 2, f.callout(), ""});
        int i = 0;
        for (Object[] n : numbers) {
            String key = (String) n[0], end = (String) n[5];
            s.slider("feast:" + key, (String) n[1], (int) n[2], (int) n[3], 1, (int) n[4], v -> Math.round(v) + end, x + i % 2 * (half + 16), y + i / 2 * 27, half, v -> recipe(style().feast.with(key, (int) Math.round(v))));
            i++;
        }
        y += (i + 1) / 2 * 27 + 4;
        s.k.text(t("Música", "Music"), x, y, Kit.SOFT, 8.5F, false);
        y += 14;
        int per = w > 260 ? 3 : 2;
        float each = (w - (per - 1) * 4) / per;
        for (i = 0; i <= Feast.SONGS; i++) {
            int n = i;
            chip("song:" + i, i == Feast.SONGS ? t("Sem música", "No music") : Feast.SONG_NAMES.get(i), f.song() == i, x + i % per * (each + 4), y + i / per * 18, each, Zone.DETAIL, () -> recipe(style().feast.with("song", n)));
        }
        y += (i + per - 1) / per * 18 + 6;
        s.k.text(t("Efeitos: cada clique deixa mais forte, até 6", "Effects: each click makes it stronger, up to 6"), x, y, Kit.SOFT, 8.5F, false);
        y += 14;
        for (i = 0; i < Feast.EFFECTS; i++) {
            int n = i, now = f.at(i);
            chip("effect:" + i, Feast.effect(i) + (now > 0 ? " " + now : ""), now > 0, x + i % per * (each + 4), y + i / per * 18, each, Zone.DETAIL, () -> recipe(style().feast.with(n, now >= Feast.MOST ? 0 : now + 1)));
        }
        return y + (i + per - 1) / per * 18 + 6;
    }
}
