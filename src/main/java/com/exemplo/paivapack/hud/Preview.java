package com.exemplo.paivapack.hud;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.DropNews;
import com.exemplo.paivapack.core.DropList;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Mostra uma celebração sem que nada tenha acontecido: só o desenho e o som. Nada vai para o histórico, o chat ou o Discord. */
public final class Preview {
    private static final Set<String> KNOWN = Set.of("dropShow", "dropReel", "doomReel");
    private static final String ITEM = "Warden Heart";

    private Preview() { }

    /** @param option o nome da opção no menu */
    public static boolean has(String option) { return KNOWN.contains(option); }

    public static void play(String option) {
        if (option.equals("doomReel")) {
            DoomReel.preview();
            return;
        }
        DropNews news = new DropNews(ITEM, "", ITEM, 54_000_000, t("  prévia", "  preview"));
        if (option.equals("dropReel") && DropReel.start(news, null)) return;
        DropReel.Slot known = DropReel.slot(ITEM, "", DropList.find(ITEM, ""));
        DropShow.start(news, known != null ? known : new DropReel.Slot(ITEM, new ItemStack(Items.NETHER_STAR), 0xFFAA00), 0, 0, 0);
    }
}
