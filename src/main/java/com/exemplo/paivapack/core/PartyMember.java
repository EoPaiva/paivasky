package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Quem acabou de entrar pelo Party Finder.
 *
 * @param role a classe escolhida, ou vazio fora da dungeon
 */
public record PartyMember(String name, String role) {
    private static final Pattern JOINED = Pattern.compile("Party Finder > (?:\\[[^]]+] )?(\\w{1,16}) joined the (?:dungeon )?group! \\((\\w+) Level \\d+\\)");
    /** Os itens que mais se procura em um grupo, pelo código. */
    private static final Map<String, String> KEY_ITEMS = new LinkedHashMap<>();
    private static final int SHOWN = 4;

    static {
        String[] pairs = {"HYPERION", "Hyperion", "SCYLLA", "Scylla", "VALKYRIE", "Valkyrie", "ASTRAEA", "Astraea", "TERMINATOR", "Terminator", "DARK_CLAYMORE", "Claymore",
                "GIANTS_SWORD", "Giant's Sword", "LAST_BREATH", "Last Breath", "SPIRIT_MASK", "Spirit Mask", "BONZO_MASK", "Bonzo's Mask", "ICE_SPRAY_WAND", "Ice Spray",
                "SOUL_WHIP", "Soul Whip", "JUJU_SHORTBOW", "Juju"};
        for (int i = 0; i < pairs.length; i += 2) KEY_ITEMS.put(pairs[i], pairs[i + 1]);
    }

    /** @return nulo quando a mensagem é outra */
    public static PartyMember joined(String text) {
        Matcher m = JOINED.matcher(text.strip());
        return m.matches() ? new PartyMember(m.group(1), Party.isClass(m.group(2)) ? m.group(2) : "") : null;
    }

    /** Uma linha curta com o que interessa para decidir. */
    public String line(Tree m) {
        List<String> parts = new ArrayList<>();
        Tree d = m.at("stats.dungeons");
        if (role.isEmpty()) {
            parts.add("Combat " + m.whole("stats.skills.levels.combat.level"));
            double runs = m.number("stats.crimsonIsle.totalKuudraRuns");
            if (runs > 0) parts.add("Kuudra " + PlayerPages.count(runs));
        } else if (d.exists()) {
            parts.add("Cata " + d.whole("catacombsLevel"));
            parts.add(role + " " + d.whole("classLevels." + role.toLowerCase(java.util.Locale.ROOT) + ".level"));
            double secrets = PlayerPages.secrets(m);
            if (secrets > 0) parts.add(PlayerPages.count(secrets) + " secrets");
        } else parts.add(t("nenhuma dungeon", "no dungeons"));
        double power = m.number("stats.accessories.highestMagicalPower");
        if (power > 0) parts.add((int) power + " MP");
        if (!m.yes("api.inventories")) parts.add(t("inventário fechado", "inventory hidden"));
        else parts.addAll(items(m));
        return String.join(", ", parts);
    }

    private static List<String> items(Tree m) {
        List<String> found = new ArrayList<>();
        var owned = new java.util.HashSet<String>();
        for (Tree g : m.list("goods")) owned.add(g.text("k").replaceFirst("^STARRED_", ""));
        KEY_ITEMS.forEach((id, name) -> { if (owned.contains(id) && found.size() < SHOWN) found.add(name); });
        return found;
    }
}
