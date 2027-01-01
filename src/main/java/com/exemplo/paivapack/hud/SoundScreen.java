package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.OwnSound;
import com.exemplo.paivapack.core.Search;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.exemplo.paivapack.ui.InkScreen;
import com.exemplo.paivapack.world.OwnAudio;
import com.exemplo.paivapack.world.OwnSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;

/** Cada som do jogo com o volume dele na esquerda; os que o jogador troca, na folha da direita. */
public final class SoundScreen extends InkScreen {
    private static final int ROW = 58;
    private static final int TRACK = 150;
    private static final String[] TABS = {"ready", "recent", "changed", "all"};

    private final Map<String, String> names = new HashMap<>();
    private final List<String> all;
    private final List<String> recent = OwnSounds.recent();
    private Sheet sheet;
    private String tab;
    private String search = "";
    private List<String> shown = List.of();
    /** O som próprio que espera a escolha na lista, ou nulo. */
    private OwnSound choosing;
    /** Liga o que está sendo escolhido: quem escolhe um som quer ouvi-lo. */
    private java.util.function.Consumer<Boolean> turnOn;
    /** O som com o controle na mão. */
    private String held;
    private float trackX;

    public SoundScreen() {
        super(t("Sons", "Sounds"), null);
        all = Minecraft.getInstance().getSoundManager().getAvailableSounds().stream().map(Identifier::toString).sorted().toList();
        tab = recent.isEmpty() ? "ready" : "recent";
        OwnSounds.listen(false);
        fill();
        list();
    }

    private void fill() {
        Config c = PaivaPack.config();
        Sheet old = sheet;
        sheet = new Sheet(t("Seus sons", "Your sounds"), () -> { }, this::onClose);
        own(OwnSound.ARROW, () -> c.arrowSound, v -> c.arrowSound = v);
        own(OwnSound.ETHERWARP, () -> c.etherSound, v -> c.etherSound = v);
        sheet.toggle(t("Tocar já no clique", "Play on the click"), () -> c.etherEarly, v -> c.etherEarly = v);
        own(OwnSound.SECRET, () -> c.secretSound, v -> c.secretSound = v);
        own(OwnSound.RNG, () -> c.rngSound, v -> c.rngSound = v);
        own(OwnSound.DOUBLE, () -> c.doubleSound, v -> c.doubleSound = v);
        own(OwnSound.MEDAL, () -> c.medalSound, v -> c.medalSound = v);
        own(OwnSound.CAP, () -> c.seaCap, v -> c.seaCap = v);
        sheet.slider(t("Apitar com", "Ring at"), "seaCapAt", 5, com.exemplo.paivapack.core.SeaCap.LIMIT, 1, () -> c.seaCapAt, v -> c.seaCapAt = (int) v, v -> "" + Math.round(v))
                .toggle(t("Repetir até matar", "Repeat until you kill"), () -> c.seaCapRepeat, v -> c.seaCapRepeat = v);
        sheet.head(t("Seus áudios", "Your audios"))
                .note(t("Arquivos .ogg ou .wav. Também dá para arrastar para esta tela.", ".ogg or .wav files. You can also drag them onto this screen."), com.exemplo.paivapack.paint.Kit.FAINT)
                .button(t("Adicionar áudio", "Add audio"), () -> OwnAudio.choose(() -> { if (minecraft.gui.screen() == this) ready(); }))
                .pair("folder", t("Abrir a pasta", "Open folder"), OwnAudio::open, "again", t("Atualizar", "Refresh"), this::ready);
        sheet.head(t("Fone", "Headphones"))
                .toggle(t("Igual nos dois ouvidos", "Same in both ears"), () -> c.monoSound, v -> c.monoSound = v);
        if (old != null) sheet.follow(old);
    }

    private void own(OwnSound sound, java.util.function.BooleanSupplier get, java.util.function.Consumer<Boolean> set) {
        OwnSound.Pick pick = PaivaPack.config().own(sound);
        sheet.head(sound.label())
                .toggle(sound == choosing ? t("Escolha na lista", "Pick in the list") : name(pick.sound), get, set)
                .slider(t("Volume", "Volume"), sound + ":volume", 0, OwnSound.MOST, 0.05, () -> pick.volume, v -> pick.volume = v, v -> Math.round(v * 100) + "%")
                .slider(t("Tom", "Pitch"), sound + ":pitch", 0.5, 2, 0.05, () -> pick.pitch, v -> pick.pitch = v, v -> Math.round(v * 100) + "%")
                .pair(sound + ":pick", sound == choosing ? t("Cancelar", "Cancel") : t("Trocar o som", "Change sound"), () -> {
                    choosing = sound == choosing ? null : sound;
                    turnOn = set;
                    if (choosing != null) ready();
                    fill();
                }, sound + ":hear", t("Ouvir", "Listen"), () -> OwnSounds.hear(pick.sound, pick.volume, pick.pitch));
    }

    /** A lista dos prontos, com os arquivos que estão na pasta agora. */
    private void ready() {
        tab = "ready";
        search = "";
        list();
        scroll = scrollTo = 0;
    }

    @Override
    public void onFilesDrop(List<java.nio.file.Path> dropped) {
        OwnAudio.take(dropped);
        ready();
    }

    /** A legenda do jogo, que já vem na língua do jogador; sem ela, o nome do arquivo de um jeito que dá para ler. */
    private String name(String id) {
        return names.computeIfAbsent(id, k -> {
            String ready = com.exemplo.paivapack.core.ReadySounds.label(k);
            if (ready != null) return ready;
            Identifier of = Identifier.tryParse(k);
            var event = of == null ? null : Minecraft.getInstance().getSoundManager().getSoundEvent(of);
            return event == null || event.getSubtitle() == null ? OwnSound.name(k) : event.getSubtitle().getString();
        });
    }

    private void list() {
        List<String> from = switch (tab) {
            case "ready" -> com.exemplo.paivapack.core.ReadySounds.all(OwnAudio.files());
            case "recent" -> recent;
            case "changed" -> new ArrayList<>(PaivaPack.config().soundVolumes.keySet());
            default -> all;
        };
        shown = Search.isEmpty(search) ? from : from.stream().filter(id -> Search.matches(name(id) + " " + id + " " + OwnSound.name(id), search)).toList();
    }

    /** Para os testes: a folha aberta. */
    public Sheet sheet() { return sheet; }

    /** Para os testes: os sons à vista na lista. */
    public List<String> shown() { return shown; }

    @Override
    protected void draw(GuiGraphicsExtractor g) {
        boolean tall = h / s >= 860;
        boolean wide = w / s >= 1500;
        float margin = (wide ? 112 : 44) * s;
        float right = w - Sheet.WIDTH * s - (wide ? 90 : 44) * s;
        float width = right - margin;
        float top = (tall ? 69 : 40) * s;
        float base = top;
        title(tall ? Style.HEADLINE : Style.HEADLINE_SMALL, choosing == null ? t("Sons", "Sounds") : choosing.label(), margin, base, Colors.WHITE);
        float y = base + (tall ? 52 : 34) * s;
        float x = margin;
        String[] tabs = {t("Prontos", "Ready"), t("Recentes", "Recent"), t("Mudados", "Changed"), t("Todos", "All")};
        for (int i = 0; i < TABS.length; i++) {
            String to = TABS[i];
            x = word("tab:" + to, tabs[i], x, y, tab.equals(to), () -> {
                tab = to;
                list();
                enter();
            }) + 24 * s;
        }
        field("search", search, t("Procurar um som", "Search a sound"), x + 10 * s, y - 23 * s, Math.max(120 * s, right - x - 10 * s), 40, text -> { });
        float from = y + (tall ? 34 : 24) * s;
        rows(margin, from, width, h - (tall ? 56 : 22) * s);
        sheet.draw(ink, true, (int) w, (int) h, s, mx, my);
    }

    private void rows(float x, float from, float width, float bottom) {
        Type name = Style.ROW.at(s);
        Type detail = Style.DETAIL.at(s);
        Type value = Style.VALUE.at(s);
        if (shown.isEmpty()) {
            furthest = 0;
            String text = !search.isEmpty() ? t("Nenhum som com esse nome.", "No sound with that name.")
                    : tab.equals("changed") ? t("Nenhum som mudado. Ajuste o volume de um em Recentes.", "No changed sounds. Adjust the volume of one in Recent.")
                    : t("Nenhum som tocou ainda.", "No sound has played yet.");
            float at = from + 24 * s;
            for (String l : Style.BODY.at(s).wrap(text, width)) {
                ink.text(Style.BODY.at(s), l, x, at, Colors.argb(1, Colors.DIM));
                at += 25 * s;
            }
            return;
        }
        float row = ROW * s;
        float track = TRACK * s;
        trackX = x + width - track;
        float content = shown.size() * row;
        window(from, bottom);
        // Só as linhas à vista: a lista inteira passa de mil sons
        int first = Math.max(0, (int) (scroll / row));
        int last = Math.min(shown.size(), (int) ((scroll + bottom - from) / row) + 1);
        for (int i = first; i < last; i++) {
            String id = shown.get(i);
            float y = from - scroll + i * row;
            boolean over = spot("sound:" + id, x, y, width - track - 90 * s, row, () -> pick(id));
            double volume = PaivaPack.config().soundVolumes.getOrDefault(id, 1.0);
            boolean slide = spot("volume:" + id, trackX - 8 * s, y + 8 * s, track + 16 * s, row - 16 * s, () -> {
                held = id;
                drag(mx);
            }) || id.equals(held);
            ink.fade(arrive(i - first));
            float room = width - track - 90 * s;
            ink.text(name, name.fit(name(id), room), x, y + 26 * s, Colors.argb(over || volume != 1 ? 1 : 0.88, Colors.WHITE));
            ink.text(detail, detail.fit(from(id), room), x, y + 45 * s, Colors.argb(1, Colors.DIM));
            String shownVolume = volume == 0 ? t("mudo", "muted") : Math.round(volume * 100) + "%";
            ink.text(value, shownVolume, trackX - 16 * s - value.width(shownVolume), y + 34 * s, Colors.argb(volume == 1 ? 0.6 : 1, volume == 0 ? Colors.DANGER : Colors.WHITE));
            float part = (float) (volume / OwnSound.MOST);
            float thick = Math.max(1, Math.round(2 * s));
            ink.rect(trackX, y + row / 2 - thick / 2, track, thick, Colors.argb(0.24, Colors.WHITE));
            ink.rect(trackX, y + row / 2 - thick / 2, track * part, thick, 0xFFFFFFFF);
            float dot = (slide ? 15 : 12) * s;
            ink.round(trackX + track * part - dot / 2, y + row / 2 - dot / 2, dot, dot, dot / 2, 0xFFFFFFFF);
            ink.rect(x, y + row - line(), width, line(), Colors.argb(over ? 0.4 : 0.1, Colors.WHITE));
            ink.fade(1);
        }
        noWindow();
        furthest = Math.max(0, content - (bottom - from));
        rail(x + width + 14 * s, from, bottom, content);
    }

    /** De onde ele vem. */
    private static String from(String id) {
        return id.startsWith(com.exemplo.paivapack.core.ReadySounds.FILE) ? t("seu áudio", "your audio") : id.startsWith("paivasky:") ? "PaivaSky" : id.startsWith("minecraft:") ? id.substring(10) : id;
    }

    /** Clicar em um som é ouvir; com um dos seus esperando, é também ficar com ele. */
    private void pick(String id) {
        if (choosing != null) {
            OwnSound.Pick mine = PaivaPack.config().own(choosing);
            mine.sound = id;
            turnOn.accept(true);
            OwnSounds.hear(id, mine.volume, mine.pitch);
            choosing = null;
            fill();
        } else OwnSounds.hear(id, 1, 1);
    }

    private void drag(double x) {
        double part = Math.clamp((x - trackX) / (TRACK * s), 0, 1);
        OwnSounds.volume(held, Math.round(part * OwnSound.MOST * 20) / 20.0);
    }

    @Override
    protected void typed(String text) {
        search = text.strip();
        list();
        scroll = scrollTo = 0;
    }

    /** A folha dos ajustes ocupa a direita de ponta a ponta. */
    @Override
    protected boolean centered() { return false; }

    @Override
    protected float taken() { return Sheet.WIDTH * s; }

    private double px(double gui) { return gui * minecraft.getWindow().getGuiScale(); }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && sheet.covers(px(event.x()))) {
            input = null;
            sheet.press(px(event.x()), px(event.y()));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (held == null) return sheet.drag(px(event.x()));
        drag(px(event.x()));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (held != null) OwnSounds.hear(held, 1, 1); // o volume novo, na hora
        held = null;
        sheet.release();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (!sheet.covers(px(x))) return super.mouseScrolled(x, y, scrollX, scrollY);
        sheet.scroll(scrollY);
        return true;
    }

    @Override
    public void removed() {
        OwnSounds.listen(true);
        OwnSounds.quiet();
        PaivaPack.config().save();
    }
}
