package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.PaidBook;
import com.exemplo.paivapack.core.SafeFile;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** Guarda quanto custou cada item comprado no leilão. O jogo só diz o nome dele, então vale o item da última página de BIN aberta. */
public final class Paid {
    private static final String PAGE = "BIN Auction View";
    private static final int ITEM = 13;
    private static final long RECENT = 60_000;

    private static PaidBook book = new PaidBook();
    private static Path file;
    private static ItemStack looked = ItemStack.EMPTY;
    private static long lookedAt;

    private Paid() { }

    public static void register(Path saved) {
        file = saved;
        try {
            if (Files.exists(file)) book = PaidBook.fromText(Files.readString(file));
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler quanto custaram os itens", e);
        }
        SlotMarks.add(title -> !PaivaPack.config().paidPrice || !title.equals(PAGE) ? null : slots -> {
            if (slots.size() > ITEM && !(slots.get(ITEM).container instanceof Inventory) && SkyBlockItem.isReal(slots.get(ITEM).getItem())) {
                looked = slots.get(ITEM).getItem();
                lookedAt = System.currentTimeMillis();
            }
            return List.of();
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && PaivaPack.config().paidPrice && SkyBlock.active()) heard(Texts.plain(message));
        });
    }

    private static void heard(String line) {
        PaidBook.Bought b = PaidBook.read(line);
        long now = System.currentTimeMillis();
        if (b == null || looked.isEmpty() || now - lookedAt > RECENT || !Texts.plain(looked.getHoverName()).strip().equals(b.item())) return;
        String uuid = uuid(looked);
        looked = ItemStack.EMPTY;
        if (uuid.isEmpty()) return; // o que empilha não tem número: não dá para saber qual é qual
        book.put(uuid, b.coins(), now);
        try {
            SafeFile.write(file, book.toText());
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui guardar quanto custou o item", e);
        }
        Tooltips.forget();
    }

    private static String uuid(ItemStack item) { return SkyBlockItem.tag(item).getStringOr("uuid", ""); }

    /** Nulo se ele não foi comprado com o mod ligado. */
    static PaidBook.Paid of(ItemStack item) { return PaivaPack.config().paidPrice && !item.isEmpty() ? book.get(uuid(item)) : null; }
}
