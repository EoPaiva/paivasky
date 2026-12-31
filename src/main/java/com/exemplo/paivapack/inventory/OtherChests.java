package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.world.Texts;
import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.KeyCommands;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.SafeFile;
import com.exemplo.paivapack.core.Storage;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Lembra do que há no Ender Chest e nas mochilas e mostra, ao pesquisar, em quais está o item. */
public final class OtherChests {
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    private static final int MAX_LINES = 9;
    /** Medidas do desenho para 1080p. */
    private static final float LINE = 27;
    private static final float HEAD = 42;
    private static final float MIN_WIDTH = 170;
    private static final float MAX_WIDTH = 290;

    private static Storage storage = new Storage();
    private static Path folder;
    private static boolean changed;

    private OtherChests() { }

    public static void register(Path saveFolder) {
        folder = saveFolder;
        Profile.onChange(OtherChests::load);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!PaivaPack.config().storageSearch || !(screen instanceof AbstractContainerScreen<?> chest)
                    || screen instanceof CreativeModeInventoryScreen || Untouched.is(screen) || !KeyCommands.onHypixel()) return;
            String page = Storage.page(Texts.plain(chest.getTitle()));
            if (page == null) page = IslandChests.opened(chest);
            if (page != null) {
                String here = page;
                int[] ticks = {0};
                ScreenEvents.afterTick(screen).register(s -> {
                    if (++ticks[0] % 10 == 0) remember(here, chest); // o conteúdo chega um pouco depois da tela
                });
                ScreenEvents.remove(screen).register(s -> {
                    if (ticks[0] >= 10) remember(here, chest);
                    save(Profile.id());
                });
            }
            Results results = new Results(chest, page);
            ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> results.draw(g, mx, my));
            Clicks.handle(screen, event -> event.button() == 0 && results.click(event.x(), event.y()));
        });
    }

    /** Onde há um destes guardado, ou nulo. */
    public static String where(String item) {
        String page = storage.holding(item);
        return page == null ? null : label(page);
    }

    static String label(String page) { return Words.english() ? page.replace("Island", "Chest") : page.replace("Backpack", "Mochila").replace("Island", "Baú"); }

    /** Em quais baús da ilha há um item assim. */
    public static List<Storage.Hit> island(String query) { return storage.find(query, null).stream().filter(h -> Storage.spot(h.page()) != null).toList(); }

    static List<String> chests() { return storage.chests(); }

    static void forget(String page) {
        changed |= storage.forget(page);
        save(Profile.id());
    }

    /** Abre a página, ou leva até o baú da ilha. */
    public static void go(String page) {
        if (Storage.spot(page) == null) KeyCommands.send(Storage.command(page).substring(1));
        else IslandChests.go(page);
    }

    private static void remember(String page, AbstractContainerScreen<?> chest) {
        Map<String, Integer> items = new HashMap<>();
        for (Slot slot : chest.getMenu().slots) {
            if (slot.container instanceof Inventory || !slot.hasItem() || !SkyBlockItem.isReal(slot.getItem())) continue;
            items.merge(Texts.plain(slot.getItem().getHoverName()), slot.getItem().getCount(), Integer::sum);
        }
        changed |= storage.put(page, items);
    }

    private static void load(String next) {
        boolean firstTime = Profile.id() == null;
        if (!firstTime) save(Profile.id());
        Path file = folder.resolve(next + ".json");
        if (firstTime && changed && !Files.exists(file)) { // o que foi visto antes de saber o perfil é deste
            save(next);
            return;
        }
        storage = new Storage();
        changed = false;
        if (!Files.exists(file)) return;
        try {
            storage = Storage.fromJson(Files.readString(file));
        } catch (IOException e) {
            LOG.warn("Não consegui ler o conteúdo dos baús", e);
        }
    }

    private static void save(String profile) {
        if (!changed || profile == null) return;
        try {
            SafeFile.write(folder.resolve(profile + ".json"), storage.toJson());
            changed = false;
        } catch (IOException e) {
            LOG.warn("Não consegui salvar o conteúdo dos baús", e);
        }
    }

    /** A lista ao lado do baú. */
    private static final class Results {
        private final AbstractContainerScreen<?> chest;
        private final String page;
        private String query = "";
        private List<Storage.Hit> hits = List.of();
        private final Ink ink = new Ink();
        private float x;
        private float y;
        private float width;

        Results(AbstractContainerScreen<?> chest, String page) {
            this.chest = chest;
            this.page = page;
        }

        void draw(GuiGraphicsExtractor g, int mx, int my) {
            if (!query.equals(ItemSearch.query())) {
                query = ItemSearch.query();
                hits = storage.find(query, page);
            }
            ContainerScreenAccessor at = (ContainerScreenAccessor) chest;
            int gui = Minecraft.getInstance().getWindow().getGuiScale();
            float s = Ink.scale(Size.BOARDS);
            x = (at.paivapack$left() + at.paivapack$width()) * gui + 14 * s;
            y = at.paivapack$top() * gui;
            width = Math.min(MAX_WIDTH * s, chest.width * gui - x - 10 * s);
            if (ItemList.showing()) { // a direita é da lista de itens
                x = 14 * s;
                width = Math.min(MAX_WIDTH * s, (at.paivapack$left() - InventoryExtras.widthLeft(chest)) * gui - 28 * s);
            }
            if (hidden()) return;
            int lines = Math.min(MAX_LINES, hits.size());
            int more = hits.size() - lines;
            Type text = Style.BODY.at(s);
            Type number = Style.VALUE.at(s);
            Type small = Style.LABEL.at(s);
            float inside = x + 16 * s;
            float right = x + width - 16 * s;
            ink.start(Size.BOARDS);
            Kit.sheet(ink, x, y, width, (HEAD + (lines + (more > 0 ? 1 : 0)) * LINE + 10) * s, 16 * s, 0.72);
            ink.text(small, t("Também está em", "Also found in"), inside, y + 26 * s, Colors.argb(1, 0xB4B4B4));
            int hovered = lineAt(mx, my);
            for (int i = 0; i < lines; i++) {
                Storage.Hit hit = hits.get(i);
                float base = y + (HEAD + i * LINE + 18) * s;
                String count = String.valueOf(hit.count());
                String name = StoragePreview.name(hit.page()) != null ? StoragePreview.name(hit.page()) : label(hit.page());
                if (i == hovered) ink.round(x + 6 * s, base - 18 * s, width - 12 * s, LINE * s, 9 * s, Colors.argb(0.16, Colors.WHITE));
                ink.text(text, text.fit(name, right - inside - number.width(count) - 12 * s), inside, base, Colors.argb(1, i == hovered ? Colors.WHITE : 0xE2E2E2));
                ink.text(number, count, right - number.width(count), base, 0xFFFFFFFF);
            }
            if (more > 0) ink.text(small, t("e mais ", "and ") + more + t("", " more"), inside, y + (HEAD + lines * LINE + 18) * s, Colors.argb(1, 0xB4B4B4));
            ink.show(g);
        }

        boolean click(double mx, double my) {
            int line = lineAt(mx, my);
            if (line >= 0 && chest.getMenu().getCarried().isEmpty()) {
                String to = hits.get(line).page();
                if (Storage.spot(to) != null) chest.onClose();
                go(to);
            }
            return line >= 0;
        }

        private boolean hidden() { return StorageBoard.on(chest) || hits.isEmpty() || ProfitPanel.showing() || EstimatePanel.showing() || width < MIN_WIDTH * Ink.scale(Size.BOARDS) || !PaivaPack.config().search; }

        /** @param guiX em pontos da interface do jogo */
        private int lineAt(double guiX, double guiY) {
            int gui = Minecraft.getInstance().getWindow().getGuiScale();
            double mx = guiX * gui;
            double my = guiY * gui - y - HEAD * Ink.scale(Size.BOARDS);
            if (hidden() || mx < x || mx >= x + width || my < 0) return -1;
            int line = (int) (my / (LINE * Ink.scale(Size.BOARDS)));
            return line < Math.min(MAX_LINES, hits.size()) ? line : -1;
        }
    }
}
