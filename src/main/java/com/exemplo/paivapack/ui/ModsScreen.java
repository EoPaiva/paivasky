package com.exemplo.paivapack.ui;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Doubles;
import com.exemplo.paivapack.core.ModNews;
import com.exemplo.paivapack.core.Web;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Kit.Glyph;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.fabricmc.loader.api.metadata.Person;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

/** Os mods instalados: versão, o que repetem do PaivaSky e, quando o jogador pede, se há versão nova no Modrinth. */
public final class ModsScreen extends KitScreen {
    /** @param file o .jar, ou nulo se não é um arquivo */
    private record Mod(String id, String name, String version, String about, String authors, Path file) { }

    public interface Asker { String ask(String json) throws IOException, InterruptedException; }

    /** Trocado pelos testes, que não usam a internet. */
    public static volatile Asker asker = json -> Web.ask(ModNews.URL, "PaivaPack", json, 20);

    /** De cada mod, a versão nova, ou nulo se já é a mais nova. Vale até o jogo fechar. */
    private static Map<String, ModNews.News> news = Map.of();
    private static boolean asked;
    private static boolean asking;

    private final List<Mod> mods = FabricLoader.getInstance().getAllMods().stream()
            .filter(m -> !m.getMetadata().getType().equals("builtin") && m.getContainingMod().isEmpty() && !m.getMetadata().getId().equals("paivapack") && !m.getMetadata().getId().equals("fabricloader"))
            .map(m -> new Mod(m.getMetadata().getId(), m.getMetadata().getName(), m.getMetadata().getVersion().getFriendlyString(), m.getMetadata().getDescription().strip(),
                    m.getMetadata().getAuthors().stream().map(Person::getName).collect(Collectors.joining(", ")), file(m.getOrigin())))
            .sorted(Comparator.comparing((Mod m) -> Doubles.options(m.id).isEmpty()).thenComparing(Mod::name, String.CASE_INSENSITIVE_ORDER)).toList();
    private final Scroller listScroll = new Scroller();
    private final Scroller detailScroll = new Scroller();
    private Mod selected = mods.isEmpty() ? null : mods.getFirst();

    ModsScreen(Screen parent) {
        super("Mods", parent);
        focus = "list";
    }

    private static Path file(ModOrigin origin) {
        return origin.getKind() != ModOrigin.Kind.PATH ? null : origin.getPaths().stream().filter(p -> p.toString().endsWith(".jar") && Files.isRegularFile(p)).findFirst().orElse(null);
    }

    /** Para os testes: quantos têm versão nova. */
    public static int fresh() { return (int) news.values().stream().filter(n -> n != null).count(); }

    private void ask() {
        if (asking) return;
        asking = true;
        String game = SharedConstants.getCurrentVersion().name();
        Thread.ofVirtual().name("PaivaPack mods").start(() -> {
            Map<String, ModNews.News> found = new HashMap<>();
            String said;
            try {
                Map<String, String> ids = new HashMap<>();
                for (Mod m : mods) if (m.file != null) ids.put(hash(m.file), m.id);
                ModNews.read(asker.ask(ModNews.question(ids.keySet(), game))).forEach((hash, n) -> { if (ids.containsKey(hash)) found.put(ids.get(hash), n); });
                long fresh = found.values().stream().filter(n -> n != null).count();
                said = fresh == 0 ? t("Tudo na versão mais nova", "Everything is up to date") : fresh == 1 ? t("1 mod tem versão nova", "1 mod has a new version") : fresh + t(" mods têm versão nova", " mods have a new version");
            } catch (IOException | InterruptedException | RuntimeException e) {
                LoggerFactory.getLogger("PaivaPack").info("Não deu para ver as versões dos mods: {}", e.toString());
                said = null;
            }
            String text = said;
            Minecraft.getInstance().execute(() -> {
                asking = false;
                if (text != null) {
                    news = found;
                    asked = true;
                }
                toast(text == null ? t("Não deu para ver agora. Tente de novo mais tarde.", "Could not check right now. Try again later.") : text);
            });
        });
    }

    private static String hash(Path file) throws IOException {
        try (var in = Files.newInputStream(file)) {
            MessageDigest sum = MessageDigest.getInstance("SHA-512");
            byte[] part = new byte[1 << 16];
            for (int n; (n = in.read(part)) > 0; ) sum.update(part, 0, n);
            return HexFormat.of().formatHex(sum.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    protected void paint() {
        k.box(0, 0, w, h, Kit.SCRIM);
        float margin = h < 360 ? 8 : 16;
        float wide = Math.min(w - margin * 2, 680), tall = Math.min(h - margin * 2, 430);
        float x = (float) Math.floor((w - wide) / 2), y = (float) Math.floor((h - tall) / 2) + (1 - ease("open", 1, 0)) * 8;
        k.window(x, y, wide, tall, Kit.GLASS, 1);
        k.text(t("Mods instalados", "Installed mods"), x + 16, y + 11, Kit.TEXT, 12.5F, true);
        k.text(mods.size() + t(" além do PaivaSky", " besides PaivaSky"), x + 16, y + 26, Kit.FAINT, 8, false);
        boolean over = hit("close", x + wide - 28, y + 12, 18, 18, Zone.TOP, this::onClose);
        k.glyph(Glyph.CROSS, x + wide - 19, y + 21, over ? Kit.TEXT : Kit.FAINT);
        ring("close", x + wide - 28, y + 12, 18, 18);
        String ask = asking ? t("Procurando...", "Looking...") : t("Procurar versões novas", "Look for new versions");
        button("ask", ask, x + wide - 36 - buttonWidth(ask, Tone.PRIMARY), y + 13.5F, 200, Zone.TOP, Tone.PRIMARY, this::ask);
        float top = y + 42, room = tall - 49, side = (float) Math.floor(wide * 0.44F), list = wide - side - 16;
        if (mods.isEmpty()) k.text(t("Só o PaivaSky está instalado.", "Only PaivaSky is installed."), x + 16, top + 12, Kit.SOFT, 9.5F, false);
        scrolling("list", listScroll, x + 8, top, list, room, Kit.GLASS, at -> {
            for (Mod m : mods) {
                row(m, x + 8, at, list - 6);
                at += 31;
            }
            return mods.size() * 31 + 4;
        });
        k.plate(x + wide - side, top, side - 8, room, Kit.RECESS);
        scrolling("detail", detailScroll, x + wide - side, top, side - 8, room, Kit.PANE, at -> selected == null ? 0 : about(selected, x + wide - side + 11, at + 12, side - 30) - at + 10);
        toastBar(x, y + tall, wide);
    }

    private void row(Mod m, float x, float y, float w) {
        boolean active = m.equals(selected);
        boolean over = hit("mod:" + m.id, x, y, w, 30, Zone.LIST, () -> pick(m));
        k.plate(x, y, w, 30, Kit.faded(Kit.SELECTED, ease("mod:" + m.id, active ? 1 : over ? 0.55F : 0)));
        if (active) k.plate(x, y + 9, 2, 12, Kit.ACCENT);
        ring("mod:" + m.id, x + 2, y + 2, w - 4, 26);
        int same = doubled(m).size();
        ModNews.News n = news.get(m.id);
        String said = n != null ? t("Nova: ", "New: ") + n.version() : same > 0 ? same + t(same == 1 ? " repetida" : " repetidas", " in common") : m.version;
        said = k.fit(said, 90, 8, false);
        float side = k.width(said, 8, false);
        k.text(said, x + w - side - 10, y + 11, n != null ? Kit.ACCENT : same > 0 ? Kit.WARN : Kit.FAINT, 8, false);
        k.label(m.name, x + 10, y + (m.about.isEmpty() ? 10 : 5.5F), w - side - 32, Kit.TEXT, 9.5F, false);
        k.label(m.about.replace('\n', ' '), x + 10, y + 18, w - side - 32, Kit.FAINT, 8, false);
    }

    private void pick(Mod m) {
        selected = m;
        detailScroll.jump(0);
    }

    /** As nossas que ele também tem e que estão ligadas. */
    private static List<Feature> doubled(Mod m) {
        List<String> theirs = Doubles.options(m.id);
        return theirs.isEmpty() ? List.of() : Feature.all().stream().filter(f -> theirs.contains(f.option()) && f.on()).toList();
    }

    private float about(Mod m, float x, float y, float w) {
        y += k.paragraph(m.name, x, y, w, Kit.TEXT, 12.5F, true) + 1;
        k.label(m.version + (m.authors.isEmpty() ? "" : ", " + m.authors), x, y, w, Kit.FAINT, 7.5F, false);
        y += 15;
        if (!m.about.isEmpty()) y += k.paragraph(m.about.replace('\n', ' '), x, y, w, Kit.SOFT, 8.5F, false) + 8;
        ModNews.News n = news.get(m.id);
        if (n != null) {
            y += k.paragraph(t("Saiu a ", "Version ") + n.version() + t(". Baixe na página e troque o arquivo com o jogo fechado.", " is out. Download it from the page and swap the file with the game closed."), x, y, w, Kit.ACCENT, 8.5F, false) + 5;
            button("page", t("Abrir a página", "Open the page"), x, y, w, Zone.DETAIL, Tone.PRIMARY, () -> Util.getPlatform().openUri(URI.create(n.page())));
            y += 25;
        } else if (asked) {
            y += k.paragraph(news.containsKey(m.id) ? t("Está na versão mais nova.", "It is up to date.") : t("O Modrinth não conhece este arquivo.", "Modrinth does not know this file."), x, y, w, Kit.FAINT, 8, false) + 8;
        }
        List<Feature> same = doubled(m);
        if (same.isEmpty()) return y;
        k.text(t("O PAIVASKY TAMBÉM TEM", "PAIVASKY HAS THESE TOO"), x, y, Kit.FAINT, 7, true);
        y += 13;
        y += k.paragraph(t("Se a função também estiver ligada lá, deixe em um só dos dois.", "If the feature is also on there, keep only one of the two."), x, y, w, Kit.WARN, 8, false) + 5;
        for (Feature f : same) {
            k.label(f.name(), x, y + 4, w - 30, Kit.TEXT, 8.5F, false);
            toggle("same:" + f.option(), x + w - 20, y + 3, f.on(), Zone.DETAIL, () -> {
                f.set(false);
                PaivaPack.config().save();
                toast(f.name() + t(" desligada no PaivaSky", " turned off in PaivaSky"));
            });
            y += 18;
        }
        return y;
    }

    @Override
    protected Scroller main() { return listScroll; }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) onClose();
        else if (event.key() == GLFW.GLFW_KEY_TAB) tab();
        else return control(event);
        return true;
    }
}
