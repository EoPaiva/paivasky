package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Reforges;
import com.exemplo.paivapack.core.Reforges.Reforge;
import com.exemplo.paivapack.hud.Alerts;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import com.exemplo.paivapack.world.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** No ferreiro: o jogador escolhe a reforge que quer, clica quantas vezes precisar, e o clique para quando ela sai. */
public final class ReforgeGuard {
    private static final Pattern ANSWER = Pattern.compile("You reforged your .+ into an? .+!|Wait a moment before reforging again!|Whoa! Slow down there!");
    private static final Pattern COINS = Pattern.compile("([\\d,]+) Coins");
    /** Sem resposta do jogo neste tempo, o próximo clique passa. */
    private static final long PATIENCE = 1500;

    private static String item = "";
    private static Reforge wanted;
    private static boolean told;
    /** Se o último clique parou por já estar com a certa. */
    private static boolean held;
    private static int tries;
    private static long spent;
    /** A reforge que estava no item no último clique, enquanto a resposta não chega. */
    private static String before;
    private static long clicked;

    private ReforgeGuard() { }

    public static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && before != null && ANSWER.matcher(Texts.plain(message)).matches()) clicked = Math.min(clicked, System.currentTimeMillis() - PATIENCE + 150); // o item chega logo depois da mensagem
        });
    }

    private static boolean hex(String title) { return title.startsWith("The Hex") && title.endsWith("Reforges"); }

    static boolean is(String title) { return title.equals("Reforge Item") || hex(title); }

    static Supplier<Board> board(ContainerScreen chest, String title) {
        if (!is(title)) return null;
        int at = hex(title) ? 19 : 13;
        return () -> read(chest.getMenu().getSlot(at).getItem());
    }

    private static String modifier(ItemStack stack) { return SkyBlockItem.tag(stack).getStringOr("modifier", ""); }

    private static Board read(ItemStack stack) {
        if (stack.isEmpty() || !SkyBlockItem.isReal(stack)) return null;
        List<String> lore = SkyBlockItem.lore(stack);
        List<Reforge> all = Reforges.of(lore);
        if (all.isEmpty()) return null;
        String key = SkyBlockItem.id(stack) + SkyBlockItem.tag(stack).getStringOr("uuid", "");
        if (!key.equals(item)) {
            item = key;
            pick(null);
        }
        String now = modifier(stack);
        if (wanted != null && wanted.is(now) && !told) {
            told = true;
            Alerts.show(t("Saiu ", "Got ") + wanted.name(), Colors.READY);
        }
        int rarity = Reforges.rarity(lore);
        List<Board.Line> lines = new ArrayList<>();
        for (Reforge r : all) {
            boolean on = r == wanted;
            boolean has = r.is(now);
            List<Row> more = List.of(Row.of(t("Neste item", "On this item"), r.text(rarity, 6)));
            lines.add(new Board.Line(null, r.name(), on ? Colors.READY : has ? Colors.WHITE : 0, "", r.text(rarity, 2),
                    on ? Colors.READY : Colors.DIM, more, null, null, () -> pick(on ? null : r)));
        }
        String cost = tries == 0 ? "" : ". " + tries + (tries == 1 ? t(" tentativa", " try") : t(" tentativas", " tries")) + (spent > 0 ? ", " + Prices.format(spent) : "");
        String current = all.stream().filter(r -> r.is(now)).map(Reforge::name).findFirst().map(n -> ". " + t("Agora: ", "Now: ") + n).orElse("");
        return new Board("Reforge", held ? t("Já saiu. Clique nela para soltar", "Got it. Click it to let go") : wanted == null ? t("Clique na que você quer", "Click the one you want") + current
                : (told ? t("Saiu ", "Got ") : t("Até sair ", "Until ")) + wanted.name() + cost, null, lines);
    }

    private static void pick(Reforge next) {
        wanted = next;
        told = held = false;
        tries = 0;
        spent = 0;
        before = null;
    }

    /** Verdadeiro se este clique trocaria a reforge que o jogador queria, ou veio antes da resposta do anterior. */
    public static boolean keeps(AbstractContainerScreen<?> screen, Slot slot) {
        if (wanted == null || slot == null || !PaivaPack.config().reforgeHelp || !(screen instanceof ContainerScreen)) return false;
        String title = Texts.plain(screen.getTitle());
        if (!is(title) || slot.index != (hex(title) ? 48 : 22)) return false;
        List<String> lore = SkyBlockItem.lore(slot.getItem());
        if (lore.stream().noneMatch(l -> l.contains("Click to reforge"))) return false;
        String now = modifier(screen.getMenu().getSlot(hex(title) ? 19 : 13).getItem());
        if (wanted.is(now)) {
            held = true;
            return true;
        }
        long time = System.currentTimeMillis();
        if (before != null && before.equals(now) && time - clicked < PATIENCE) return true;
        before = now;
        clicked = time;
        tries++;
        for (String l : lore) {
            Matcher m = COINS.matcher(l);
            if (m.find()) spent += Digits.whole(m.group(1));
        }
        return false;
    }
}
