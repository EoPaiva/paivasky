package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.Profile;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.MinionBook;
import com.exemplo.paivapack.core.Minions;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.SafeFile;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.Board.Line;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.SkyBlock;
import com.exemplo.paivapack.world.Texts;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.AABB;
import org.slf4j.LoggerFactory;

/** Quanto rendem os minions da ilha. O jogo só diz como cada um está quando o menu dele é aberto, então o mod guarda o que viu. */
public final class MinionMemory {
    private static final String ISLAND = "Private Island";
    private static final int HEAD = 4;
    private static final int[] PARTS = {19, 37, 46};
    /** Combustível, melhorias, hopper e skin: não são o que ele guardou. */
    private static final List<Integer> NOT_STORED = List.of(10, 19, 28, 37, 46);
    private static final int CLICK = 3000;
    private static final int CHECK = 40;
    /** Perto o bastante para o minion já ter aparecido. */
    private static final double NEAR = 12;
    private static final int MONTH = 30;
    private static final int YEAR = 365;

    private static MinionBook book = new MinionBook();
    private static Path folder;
    private static boolean changed;
    /** O que foi clicado por último, e o minion do menu aberto. */
    private static MinionBook.Place clicked;
    private static long clickedAt;
    private static MinionBook.Place open;
    private static int ticks;
    private static MinionBook.Place missing;

    private MinionMemory() { }

    public static void register(Path saveFolder) {
        folder = saveFolder;
        Config c = PaivaPack.config();
        Profile.onChange(MinionMemory::load);
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> click(entity));
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> click(entity));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || open == null || !SkyBlock.active() || !Texts.plain(message).startsWith("You picked up a minion!")) return;
            changed |= book.remove(open);
            open = null;
            save();
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (++ticks % CHECK == 0) check(mc); });
        Hud.add(new Panel("minions", "Minions da ilha", "Island minions", Stack.Side.RIGHT, () -> c.minionPanel, MinionMemory::rows, () -> List.of(
                Row.big(t("por dia", "per day"), "4.8M", Colors.READY), Row.of(t("Por mês", "Per month"), "144M"), Row.of(t("Por ano", "Per year"), "1.75B"),
                Row.of(t("Guardado, estimado", "Stored, estimated"), "2.1M"), Row.of(t("Minions vistos", "Minions seen"), "24"))));
    }

    public static MinionBook book() { return book; }

    private static InteractionResult click(Entity entity) {
        if (entity instanceof ArmorStand && SkyBlock.active() && SkyBlock.area().equals(ISLAND)) {
            BlockPos at = entity.blockPosition();
            clicked = new MinionBook.Place(at.getX(), at.getY(), at.getZ());
            clickedAt = System.currentTimeMillis();
        }
        return InteractionResult.PASS;
    }

    /** O painel ao lado do menu de um minion, ou da lista de minions feitos. */
    static Supplier<Board> board(ContainerScreen chest, String title) {
        if (title.contains("Crafted Minions")) return () -> new Board(t("Minions da ilha", "Island minions"), seen(), null, island());
        Minions.Setup kind = Minions.titled(title);
        if (kind == null) return null;
        // Ao melhorar o minion o menu abre de novo sem outro clique nele: o lugar continua o mesmo
        if (clicked != null && System.currentTimeMillis() - clickedAt < CLICK) open = clicked;
        return () -> read(chest, kind, title);
    }

    private static Board read(ContainerScreen chest, Minions.Setup kind, String title) {
        List<Slot> slots = chest.getMenu().slots;
        if (slots.size() <= PARTS[2] || !slots.get(HEAD).hasItem()) return Rankings.waiting(title);
        List<String> parts = new ArrayList<>();
        for (int i : PARTS) {
            String id = SkyBlockItem.id(slots.get(i).getItem());
            if (Minions.part(id)) parts.add(id);
        }
        Minions.Setup setup = new Minions.Setup(kind.kind(), kind.tier(), List.copyOf(parts), Minions.seconds(SkyBlockItem.lore(slots.get(HEAD).getItem())));
        Prices prices = Market.prices();
        if (prices == null) return Rankings.waiting(title);
        double stored = 0;
        for (Slot s : slots) {
            if (!(s.container instanceof Inventory) && s.hasItem() && !NOT_STORED.contains(s.index)) stored += price(SkyBlockItem.priceKey(s.getItem())) * s.getItem().getCount();
        }
        if (open != null && SkyBlock.area().equals(ISLAND)) changed |= book.put(open, new MinionBook.Seen(setup, stored, System.currentTimeMillis()));
        save();
        Minions.Yield day = Minions.perDay(setup, MinionMemory::price, prices::buy);
        List<Line> lines = new ArrayList<>();
        day.items().entrySet().stream().sorted((a, b) -> Double.compare(b.getValue() * price(b.getKey()), a.getValue() * price(a.getKey())))
                .forEach(e -> lines.add(Rankings.item(e.getKey(), few(e.getValue()) + t(" por dia", " per day"), Prices.format(e.getValue() * price(e.getKey())), List.of(), prices)));
        lines.add(Line.head(t("Este minion", "This minion")));
        addUp(lines, day.net());
        if (day.fuel() > 0) lines.add(Line.plain(t("Combustível por dia", "Fuel per day"), "-" + Prices.format(day.fuel()), Colors.DANGER));
        if (day.full() > 0) lines.add(Line.plain(t("Enche em", "Full in"), Rankings.time(day.full() * 86_400), Colors.WHITE));
        lines.add(Line.head(t("Ilha toda, ", "Whole island, ") + seen()));
        lines.addAll(island());
        return new Board(title, t("Quanto ele rende por dia", "What it makes per day"), null, lines);
    }

    private static String few(double n) { return n >= 10 ? Prices.format(n) : String.format(java.util.Locale.ROOT, n < 1 ? "%.2f" : "%.1f", n); }

    private static String seen() {
        int n = book.places().size();
        return n == 0 ? t("abra os minions para somar", "open your minions to add them") : n == 1 ? t("1 minion visto", "1 minion seen") : n + t(" minions vistos", " minions seen");
    }

    private static List<Line> island() {
        List<Line> lines = new ArrayList<>();
        MinionBook.Total all = total();
        if (all == null || all.count() == 0) return lines;
        addUp(lines, all.net());
        lines.add(Line.plain(t("Guardado, estimado", "Stored, estimated"), Prices.format(all.stored()), Colors.WHITE));
        return lines;
    }

    private static void addUp(List<Line> lines, double day) {
        int color = day < 0 ? Colors.DANGER : Colors.READY;
        lines.add(Line.plain(t("Por dia", "Per day"), Prices.format(day), color));
        lines.add(Line.plain(t("Por mês", "Per month"), Prices.format(day * MONTH), color));
        lines.add(Line.plain(t("Por ano", "Per year"), Prices.format(day * YEAR), color));
    }

    private static MinionBook.Total total() {
        Prices prices = Market.prices();
        return prices == null ? null : book.total(MinionMemory::price, prices::buy, System.currentTimeMillis());
    }

    private static List<Row> rows() {
        if (book.places().isEmpty() || !SkyBlock.area().equals(ISLAND)) return List.of();
        MinionBook.Total all = total();
        if (all == null) return List.of();
        return List.of(Row.big(t("por dia", "per day"), Prices.format(all.net()), Colors.READY), Row.of(t("Por mês", "Per month"), Prices.format(all.net() * MONTH)),
                Row.of(t("Por ano", "Per year"), Prices.format(all.net() * YEAR)), Row.of(t("Guardado, estimado", "Stored, estimated"), Prices.format(all.stored())),
                Row.of(t("Minions vistos", "Minions seen"), "" + all.count()));
    }

    /** O que o Bazar paga, ou o NPC quando ele paga mais. */
    private static double price(String id) { return id == null ? 0 : MenuNotes.worth(id); }

    /** Quem está perto do lugar de um minion que não está mais lá o tira da conta, na segunda vez que falta. */
    private static void check(Minecraft mc) {
        if (mc.gui.screen() == null) open = null;
        if (mc.player == null || mc.level == null || !SkyBlock.active() || !SkyBlock.area().equals(ISLAND)) return;
        MinionBook.Place gone = null;
        for (MinionBook.Place p : book.places()) {
            BlockPos at = new BlockPos(p.x(), p.y(), p.z());
            if (at.distToCenterSqr(mc.player.position()) > NEAR * NEAR || !mc.level.isLoaded(at)) continue;
            if (mc.level.getEntitiesOfClass(ArmorStand.class, new AABB(at).inflate(0.5)).isEmpty()) gone = p;
        }
        if (gone != null && gone.equals(missing)) {
            changed |= book.remove(gone);
            save();
        }
        missing = gone;
    }

    private static void load(String next) {
        Map<MinionBook.Place, MinionBook.Seen> early = Profile.id() == null ? book.all() : Map.of(); // visto antes de saber o perfil é deste
        save();
        book = new MinionBook();
        Path file = folder.resolve(next + ".txt");
        try {
            if (Files.exists(file)) book = MinionBook.fromText(Files.readString(file));
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui ler os minions", e);
        }
        early.forEach(book::put);
    }

    private static void save() {
        if (!changed || Profile.id() == null) return;
        try {
            SafeFile.write(folder.resolve(Profile.id() + ".txt"), book.toText());
            changed = false;
        } catch (IOException e) {
            LoggerFactory.getLogger("PaivaPack").warn("Não consegui salvar os minions", e);
        }
    }
}
