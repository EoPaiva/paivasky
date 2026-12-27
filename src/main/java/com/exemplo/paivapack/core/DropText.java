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

    public boolean pet() { return !tier.isEmpty(); }

    /** O nome na lista de preços, para um pet. */
    public String petKey() { return "PET-" + name.toUpperCase(java.util.Locale.ROOT).replace(' ', '_') + "-" + tier; }
}
