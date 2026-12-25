package com.exemplo.paivapack.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O que a descrição de um item conta em cada menu do SkyBlock. */
public final class MenuText {
    /** @param filled quanto já foi feito, em % @param claim há algo para pegar */
    public record Order(boolean sell, double price, int filled, boolean claim, boolean expired) { }

    public enum Auction { SOLD, EXPIRED, ACTIVE }

    private static final Pattern FILLED = Pattern.compile("Filled: \\S+ \\(?([\\d.]+)%\\)?!*");
    private static final Pattern UNIT = Pattern.compile("Price per unit: ([\\d,.]+) coins");
    private static final Pattern BIN = Pattern.compile("Buy it now: ([\\d,.]+) coins");
    private static final Pattern STORED = Pattern.compile("RNG Meter - ([\\d,.]+[kKmM]?) Stored XP");
    private static final Pattern STONE = Pattern.compile("Power stone: (.+)");
    /** Menus do guia em que o que falta vem com um X. */
    private static final Pattern GUIDE = Pattern.compile(".*Guide ➜.*|Miscellaneous ➜ .*|Core ➜ .*|Event ➜ .*|Slaying ➜ .*|Story ➜ .*|Mining ➜ .*|Fishing ➜ .*"
            + "|Dungeon ➜ .*|Complete Dungeons ➜.*|Essence Shop ➜.*|(?:\\(\\d+/\\d+\\) )?(?:Crafted Minions|\\w+ ➜ Minions)");

    private static final Pattern SACK = Pattern.compile("Stored: ([\\d,.]+[kKmM]?)/([\\d,.]+[kKmM]?)");

    private MenuText() { }

    /** A linha do saco diz que não cabe mais nada. */
    public static boolean full(String line) {
        Matcher m = SACK.matcher(line.strip());
        return m.matches() && Digits.amount(m.group(2)) > 0 && Digits.amount(m.group(1)) >= Digits.amount(m.group(2));
    }

    /** Uma ordem do bazar, ou nulo. */
    public static Order order(String name, List<String> lore) {
        boolean sell = name.startsWith("SELL ");
        if (!sell && !name.startsWith("BUY ")) return null;
        double price = 0;
        int filled = 0;
        boolean expired = false;
        for (String raw : lore) {
            String line = raw.strip();
            Matcher m = UNIT.matcher(line);
            if (m.matches()) price = Digits.real(m.group(1));
            m = FILLED.matcher(line);
            if (m.matches()) filled = (int) Digits.real(m.group(1));
            expired |= line.equals("Expired!");
        }
        boolean claim = lore.stream().anyMatch(l -> l.strip().equals("Click to claim!") || l.strip().startsWith("Shift Left-click to claim"));
        return new Order(sell, price, filled, claim, expired);
    }

    /** O estado de um leilão seu, ou nulo se o item não é um leilão. */
    public static Auction auction(List<String> lore) {
        Auction state = null;
        for (String raw : lore) { // o preço vem antes do estado
            String line = raw.strip();
            if (line.equals("Status: Sold!") || line.equals("Status: Ended!")) return Auction.SOLD;
            if (line.equals("Status: Expired!")) return Auction.EXPIRED;
            if (line.startsWith("Buy it now: ") || line.startsWith("Starting bid: ") || line.startsWith("Top bid: ")) state = Auction.ACTIVE;
        }
        return state;
    }

    /** O preço fixo de um leilão, ou 0. */
    public static double bin(List<String> lore) {
        for (String line : lore) {
            Matcher m = BIN.matcher(line.strip());
            if (m.matches()) return Digits.real(m.group(1));
        }
        return 0;
    }

    /** Quanto XP o medidor do slayer guardou, ou -1. */
    public static long meter(String chat) {
        Matcher m = STORED.matcher(chat.strip());
        return m.matches() ? Math.round(Digits.amount(m.group(1))) : -1;
    }

    /** A pedra de poder que falta aprender, ou nulo. */
    public static String stone(List<String> lore) {
        if (lore.stream().noneMatch(l -> l.contains("Learned: Not Yet"))) return null;
        for (int i = 0; i < lore.size(); i++) {
            String line = lore.get(i).strip();
            Matcher m = STONE.matcher(line);
            if (m.matches()) return m.group(1);
            if (line.equals("Power stone:") && i + 1 < lore.size()) return lore.get(i + 1).strip();
        }
        return "";
    }

    public static boolean guide(String title) { return GUIDE.matcher(title).matches(); }

    /** Verdadeiro se esta parte do guia ainda não foi feita. */
    public static boolean left(String name, List<String> lore) {
        if (name.contains("✖")) return true;
        for (String line : lore) if (line.strip().startsWith("✖") || line.contains("You haven't crafted this minion.")) return true;
        return false;
    }
}
