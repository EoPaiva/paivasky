package com.exemplo.paivapack.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Um drop anunciado no chat: item raro, pet ou tinta.
 *
 * @param tier   a raridade de um pet, ou ""
 * @param rarest o jogo o trata como dos mais raros
 * @param find   o Magic Find que a mensagem mostra, ou 0
 */
public record DropText(String name, int count, String tier, boolean rarest, int find) {
    private static final Pattern PET = Pattern.compile("PET DROP! (?:(COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC) )?([^(]+?)(?: \\(.*\\))?");
    private static final Pattern DYE = Pattern.compile("WOW! (?:\\[[^]]+] )?(\\w{2,16}) found an? ([\\w' ]+ Dye)(?: #[\\d,]+)?!");
    private static final Pattern FIND = Pattern.compile("\\(\\+([\\d,]+)%? ?\\S* Magic Find\\)");
    private static final String CODES = "fa956d";
    private static final String[] TIERS = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"};

    /** @param coded o mesmo texto com os códigos de cor, que dizem a raridade do pet; @param me o nome do jogador, porque a tinta dos outros também aparece */
    public static DropText read(String plain, String coded, String me) {
        String text = plain.strip();
        Matcher m = FIND.matcher(text);
        int find = m.find() ? Digits.whole(m.group(1)) : 0;
        if ((m = PET.matcher(text)).matches()) {
            String tier = m.group(1) != null ? m.group(1) : tier(coded, m.group(2));
            return new DropText(m.group(2), 1, tier, tier.equals("LEGENDARY") || tier.equals("MYTHIC") || only(m.group(2), tier), find);
        }
        if ((m = DYE.matcher(text)).matches()) return m.group(1).equals(me) ? new DropText(m.group(2), 1, "", true, find) : null;
        ChatText.Loot loot = ChatText.loot(text);
        return loot == null ? null : new DropText(loot.name(), loot.count(), "", loot.rarest(), find);
    }

    /** Desde dezembro de 2026 a Scatha e outros só caem Common e sobem na Kat: aqui o Common é o drop raro. */
    private static boolean only(String pet, String tier) { return tier.equals("COMMON") && DropList.find(pet, tier) != null; }

    private static String tier(String coded, String pet) {
        Matcher m = Pattern.compile("§([" + CODES + "])(?:§[lr])*" + Pattern.quote(pet)).matcher(coded);
        return m.find() ? TIERS[CODES.indexOf(m.group(1))] : "";
    }

    /**
     * Quanto vale, sem acreditar em qualquer anúncio: um item esquecido no leilão pode ter o código de um comum e um preço inventado.
     *
     * @param id o código do item com este nome na lista do jogo, ou nulo
     */
    public double worth(Prices prices, String id) {
        if (prices == null) return 0;
        if (pet()) return count * sold(prices, petKey(), prices.of(petKey()));
        if (id != null && prices.of(id) > 0) return count * sold(prices, id, prices.of(id));
        String text = name;
        // Alguns livros vêm só com o nome do encantamento
        if (prices.of(DungeonChest.key(text, prices)) <= 0) text = "Enchanted Book (" + name + ")";
        String key = DungeonChest.key(text, prices);
        return PriceKey.own(key, id, prices) ? count * sold(prices, key, DungeonChest.worth(text, prices)) : 0;
    }

    /** O Bazar e os drops conhecidos valem o que dizem; o resto do leilão, só o que alguém pagou nos últimos dias. */
    private double sold(Prices prices, String key, double price) {
        return rarest || prices.bazaar(key) || DropList.find(name, tier) != null ? price : Math.min(price, prices.average(key));
    }

    public boolean pet() { return !tier.isEmpty(); }

    /** O nome na lista de preços, para um pet. */
    public String petKey() { return "PET-" + name.toUpperCase(java.util.Locale.ROOT).replace(' ', '_') + "-" + tier; }
}
