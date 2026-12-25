package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.Notes;
import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.chat.Offer;
import com.exemplo.paivapack.core.AwayBook;
import com.exemplo.paivapack.core.Catalog;
import com.exemplo.paivapack.core.Cofl;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.ItemChange;
import com.exemplo.paivapack.core.Notebook;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SafeFile;
import com.exemplo.paivapack.world.SkyBlock;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** O que mudou enquanto o jogador estava fora: o preço do que ele tem e o que o Hypixel alterou nos itens. */
public final class Away {
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    /** Menos do que isto fora não é novidade. */
    private static final long GONE = 6 * 3_600_000L;
    private static final int EVERY = 5 * 60 * 20;
    private static final int SETTLE = 15 * 20;
    private static final int LINES = 200;

    private static Path file;
    private static Path changesFile;
    private static volatile List<ItemChange> changes = List.of();
    /** De quem é o que está na memória: cada perfil tem o seu. */
    private static Notebook whose;
    private static AwayBook before;
    private static boolean told;
    private static int ticks;

    private Away() { }

    public static void register(Path folder) {
        file = folder.resolve("ausencia");
        changesFile = folder.resolve("mudancas.txt");
        try {
            if (Files.exists(changesFile)) changes = ItemChange.fromText(Files.readString(changesFile));
        } catch (IOException e) {
            LOG.warn("Não consegui ler as mudanças dos itens", e);
        }
        ClientTickEvents.END_CLIENT_TICK.register(Away::tick);
    }

    private static Path page() { return file.resolve(Profile.id() + ".txt"); }

    private static void tick(Minecraft mc) {
        Config c = PaivaPack.config();
        if (!c.awayNews || mc.player == null || !SkyBlock.active() || Profile.id() == null) {
            ticks = 0;
            return;
        }
        if (whose != Notes.book()) {
            whose = Notes.book();
            told = false;
            before = read();
            ticks = 0;
        }
        if (++ticks < SETTLE || ticks % 20 != 0) return; // o inventário e o perfil chegam aos poucos
        Prices prices = Market.prices();
        if (prices == null) return;
        if (!told) {
            told = true;
            tell(prices);
        }
        if (ticks % EVERY < 20 || ticks == SETTLE) write(prices);
    }

    private static AwayBook read() {
        try {
            AwayBook kept = Files.exists(page()) ? AwayBook.fromText(Files.readString(page())) : null;
            return kept == null || System.currentTimeMillis() - kept.when() < GONE ? null : kept;
        } catch (IOException e) {
            LOG.warn("Não consegui ler o que você tinha", e);
            return null;
        }
    }

    private static void write(Prices prices) {
        Map<String, AwayBook.Had> items = new LinkedHashMap<>();
        Stash.all().forEach((id, count) -> {
            double each = prices.of(id);
            if (each > 0 && count > 0) items.put(id, new AwayBook.Had(count, each));
        });
        String text = new AwayBook(System.currentTimeMillis(), items).toText();
        Path to = page();
        Thread.ofVirtual().name("PaivaPack ausência").start(() -> {
            try {
                Files.createDirectories(to.getParent());
                SafeFile.write(to, text);
            } catch (IOException e) {
                LOG.warn("Não consegui guardar o que você tem", e);
            }
        });
    }

    private static void tell(Prices prices) {
        if (before == null) return;
        double total = before.total(prices::of);
        long mine = mine().size();
        if (before.moves(prices::of).isEmpty() && mine == 0) return;
        String text = t("Enquanto você esteve fora, o que você tem ", "While you were away, what you own ")
                + (Math.abs(total) < 1 ? t("ficou igual", "stayed the same") : (total > 0 ? t("subiu ", "went up ") : t("caiu ", "went down ")) + Prices.format(Math.abs(total)))
                + (mine == 0 ? ". " : mine == 1 ? t(" e o Hypixel mexeu em 1 item seu. ", " and Hypixel changed 1 of your items. ") : t(" e o Hypixel mexeu em ", " and Hypixel changed ") + mine + t(" itens seus. ", " of your items. "));
        Offer.line(text, t("[Ver]", "[See]"), t("novidades", "whatsnew"));
    }

    /** A lista de itens do Hypixel acabou de chegar. Fora da linha principal do jogo. */
    static void compare(Catalog old, Catalog now) {
        if (old == null || old.entries().isEmpty() || now.entries().isEmpty() || changesFile == null) return;
        long today = LocalDate.now().toEpochDay();
        List<ItemChange> fresh = ItemChange.between(old, now, today);
        // Uma lista pela metade pareceria uma mudança em tudo
        if (fresh.isEmpty() || fresh.size() > now.entries().size() / 2) return;
        set(ItemChange.join(fresh, changes, today));
        try {
            SafeFile.write(changesFile, ItemChange.toText(changes));
        } catch (IOException e) {
            LOG.warn("Não consegui guardar as mudanças dos itens", e);
        }
    }

    public static void set(List<ItemChange> all) { changes = List.copyOf(all); }

    public static void set(AwayBook book) { before = book; }

    // ---- o que a tela pergunta

    /** Nulo se o jogador não ficou fora tempo o bastante. */
    public static AwayBook before() { return before; }

    public static String since() { return Cofl.ago(before.when() / 1000, System.currentTimeMillis() / 1000); }

    /** As de itens que ele tem, desde que saiu. */
    public static List<ItemChange> mine() {
        Map<String, Long> have = Stash.all();
        long from = before == null ? Long.MIN_VALUE : before.when() / 86_400_000L;
        return changes.stream().filter(c -> c.day() >= from && !c.what().equals(ItemChange.NEW) && have.containsKey(c.id())).toList();
    }

    public static List<ItemChange> all() { return changes.stream().limit(LINES).toList(); }
}
