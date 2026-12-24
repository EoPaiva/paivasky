package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.world.Texts;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.Museum;
import com.exemplo.paivapack.core.SafeFile;
import com.exemplo.paivapack.inventory.SlotMarks.Mark;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import org.slf4j.LoggerFactory;

/** Lembra das páginas do museu que o jogador abriu, para dizer nos itens o que ainda falta doar. */
public final class MuseumMemory {
    private static Museum museum = new Museum();
    private static Path folder;
    private static boolean changed;

    private MuseumMemory() { }

    static Boolean donated(String name) { return museum.donated(name); }

    public static void register(Path saveFolder) {
        folder = saveFolder;
        Profile.onChange(next -> {
            boolean first = Profile.id() == null; // o que foi visto antes de saber o perfil é deste
            if (first && changed) return;
            save();
            museum = new Museum();
            Path file = folder.resolve(next + ".json");
            if (!Files.exists(file)) return;
            try {
                museum = Museum.fromJson(Files.readString(file));
            } catch (IOException e) {
                LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler o museu", e);
            }
        });
        SlotMarks.add(title -> PaivaPack.config().museum && title.startsWith("Museum ➜ ") ? MuseumMemory::page : null);
    }

    /** Na página, o que falta doar é um corante cinza com o nome do item. */
    private static List<Mark> page(List<Slot> slots) {
        Map<String, Boolean> seen = new HashMap<>();
        List<Mark> marks = new ArrayList<>();
        for (Slot s : slots) {
            int column = s.index % 9;
            if (s.container instanceof Inventory || s.index < 9 || s.index >= 45 || column == 0 || column == 8 || !s.hasItem()) continue;
            boolean missing = s.getItem().is(Items.DYE.gray());
            if (!missing && !SkyBlockItem.isReal(s.getItem())) continue;
            seen.put(Texts.plain(s.getItem().getHoverName()).strip(), !missing);
            if (missing) marks.add(Mark.of(s.index, Colors.DANGER, 0.5));
        }
        if (museum.page(seen)) {
            changed = true;
            save();
        }
        return marks;
    }

    private static void save() {
        if (!changed || Profile.id() == null) return;
        try {
            SafeFile.write(folder.resolve(Profile.id() + ".json"), museum.toJson());
            changed = false;
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui salvar o museu", e);
        }
    }
}
