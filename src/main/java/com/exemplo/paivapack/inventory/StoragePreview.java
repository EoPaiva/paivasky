package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.Size;
import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.SafeFile;
import com.exemplo.paivapack.core.Storage;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.mixin.ContainerScreenAccessor;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.paint.Ink;
import com.exemplo.paivapack.paint.Kit;
import com.exemplo.paivapack.paint.Style;
import com.exemplo.paivapack.paint.Type;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** No menu Storage, passar o mouse em uma mochila mostra o que o jogador viu nela da última vez. E dá nome às mochilas. */
public final class StoragePreview {
    private static final int COLUMNS = 9;
    private static final int CELL = 18;
    private static final Map<String, List<ItemStack>> pages = new HashMap<>();
    private static final Ink ink = new Ink();
    private static Path folder;
    private static int version;

    private StoragePreview() { }

    public static void register(Path saveFolder) {
        folder = saveFolder;
        Profile.onChange(next -> { if (Profile.id() != null) pages.clear(); version++; });
        SlotMarks.add(title -> title.equals("Storage") ? StoragePreview::names : null);
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (!(PaivaPack.config().storagePreview || PaivaPack.config().storageBoard) || !(screen instanceof ContainerScreen chest)) return;
            String title = Texts.plain(chest.getTitle());
            String page = Storage.page(title);
            if (page != null) ScreenEvents.remove(screen).register(s -> remember(page, chest));
            if (title.equals("Storage") && PaivaPack.config().storagePreview) ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> draw(g, chest));
        });
    }

    /** Muda quando alguma página muda. */
    static int version() { return version; }

    /** Tudo o que já se viu, na ordem do menu Storage. */
    public static Map<String, List<ItemStack>> all() {
        Map<String, List<ItemStack>> all = new LinkedHashMap<>();
        for (int i = 1; i <= 27; i++) {
            String page = i <= 9 ? "Ender Chest " + i : "Backpack " + (i - 9);
            List<ItemStack> items = pages.computeIfAbsent(page, StoragePreview::load);
            if (!items.isEmpty()) all.put(page, items);
        }
        return all;
    }

    public static String label(String page) { return name(page) != null ? name(page) : OtherChests.label(page); }

    /** O nome que o jogador deu, ou nulo. */
    static String name(String page) { return PaivaPack.config().pageNames.get(page); }

    private static List<Mark> names(List<Slot> slots) {
        if (PaivaPack.config().pageNames.isEmpty()) return List.of();
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            String page = page(s);
            String name = page == null ? null : name(page);
            if (name != null) marks.add(new Mark(s.index, "", name.length() > 7 ? name.substring(0, 7) : name, Colors.WHITE, 0, null));
        }
        return marks;
    }

    private static String page(Slot s) {
        return s == null || s.container instanceof Inventory || !s.hasItem() ? null : Storage.button(Texts.plain(s.getItem().getHoverName()));
    }

    private static void remember(String page, ContainerScreen chest) {
        List<ItemStack> items = new ArrayList<>();
        boolean any = false;
        for (Slot s : chest.getMenu().slots) {
            if (s.container instanceof Inventory) continue;
            any |= s.hasItem(); // os botões chegam junto: uma página vazia também foi vista
            if (s.index >= COLUMNS) items.add(s.getItem().copy()); // a primeira linha são os botões
        }
        if (!any) return; // fechou antes de o conteúdo chegar
        pages.put(page, items);
        version++;
        if (Profile.id() == null) return;
        JsonArray all = new JsonArray();
        for (ItemStack i : items) all.add(Gear.encode(i));
        try {
            SafeFile.write(file(page), all.toString());
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar a mochila", e);
        }
    }

    private static Path file(String page) { return folder.resolve(Profile.id()).resolve(page.replace(' ', '-') + ".json"); }

    private static List<ItemStack> load(String page) {
        List<ItemStack> items = new ArrayList<>();
        if (Profile.id() == null || !Files.exists(file(page))) return items;
        try {
            for (JsonElement e : JsonParser.parseString(Files.readString(file(page))).getAsJsonArray()) items.add(Gear.decode(e));
        } catch (IOException | JsonParseException | IllegalStateException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler a mochila", e); // abrir a mochila refaz
        }
        return items;
    }

    /** Ao lado do menu, do lado oposto ao da descrição. */
    private static void draw(GuiGraphicsExtractor g, ContainerScreen chest) {
        ContainerScreenAccessor at = (ContainerScreenAccessor) chest;
        String page = page(at.paivapack$hovered());
        if (page == null) return;
        List<ItemStack> items = pages.computeIfAbsent(page, StoragePreview::load);
        if (items.isEmpty()) return;
        int rows = (items.size() + COLUMNS - 1) / COLUMNS;
        int room = at.paivapack$left() - 8;
        float scale = Math.min(1, room / (COLUMNS * CELL + 12F));
        if (scale < 0.4F) return;
        int gui = Minecraft.getInstance().getWindow().getGuiScale();
        float u = Ink.scale(Size.CARDS);
        float width = (COLUMNS * CELL + 12) * scale;
        float left = at.paivapack$left() - 4 - width;
        float top = at.paivapack$top();
        Type title = Style.VALUE.at(u);
        ink.start();
        Kit.sheet(ink, left * gui, top * gui, width * gui, ((rows * CELL + 10) * scale) * gui + 26 * u, 16 * u, 0.82);
        ink.text(title, label(page), (left + 7 * scale) * gui, top * gui + 20 * u, Colors.argb(1, Colors.WHITE));
        float cell = CELL * scale * gui;
        float line = Math.max(1, Math.round(u));
        for (int i = 0; i < items.size(); i++) {
            ink.round((left + 6 * scale) * gui + i % COLUMNS * cell + line, top * gui + 26 * u + 3 * scale * gui + i / COLUMNS * cell + line, cell - 2 * line, cell - 2 * line, 4 * u, Colors.argb(0.05, Colors.WHITE));
        }
        ink.show(g);
        g.pose().pushMatrix();
        g.pose().translate(left + 6 * scale, top + 26 * u / gui + 3 * scale);
        g.pose().scale(scale, scale);
        for (int i = 0; i < items.size(); i++) {
            ItemStack item = items.get(i);
            if (item.isEmpty()) continue;
            g.item(item, i % COLUMNS * CELL + 1, i / COLUMNS * CELL + 1);
            g.itemDecorations(Minecraft.getInstance().font, item, i % COLUMNS * CELL + 1, i / COLUMNS * CELL + 1);
        }
        g.pose().popMatrix();
    }
}
