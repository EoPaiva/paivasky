package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.ItemValue.Part;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * O que dá preço a um item: ele limpo e o que foi posto nele. O jogo e o servidor de perfis leem por aqui, então os dois dão o mesmo valor.
 *
 * @param key    o nome na lista de preços, ou nulo quando o item não é do SkyBlock
 * @param extras pergaminhos, gemas e outras peças, já com o nome da lista de preços
 */
public record ItemTag(String key, Map<String, Integer> counts, Map<String, Integer> enchants, List<String> extras) {
    /** De onde saem os dados: o item na mão do jogador ou a resposta do Hypixel. O que não existe vale vazio ou zero. */
    public interface Source {
        String text(String name);

        int count(String name);

        Map<String, Integer> levels(String name);

        List<String> list(String name);

        /** Os encaixes de gema: o nome e a qualidade. */
        Map<String, String> gems();

        /** Os encaixes de gema que o jogador abriu. */
        default List<String> open() { return List.of(); }

        /** Um texto guardado dentro de um grupo, como a peça de uma vara de pesca. */
        default String inside(String group, String name) { return ""; }
    }

    private static final List<String> PIECES = List.of("drill_part_engine", "drill_part_fuel_tank", "drill_part_upgrade_module", "power_ability_scroll", "dye_item");

    public static ItemTag of(Source from) {
        String id = from.text("id");
        Map<String, Integer> enchants = from.levels("enchantments");
        String key = PriceKey.of(from);
        List<String> extras = new ArrayList<>(from.list("ability_scroll"));
        for (String piece : PIECES) if (!from.text(piece).isEmpty()) extras.add(from.text(piece).toUpperCase(Locale.ROOT));
        String enrichment = from.text("talisman_enrichment");
        if (!enrichment.isEmpty()) extras.add("TALISMAN_ENRICHMENT_" + enrichment.toUpperCase(Locale.ROOT));
        extras.addAll(ItemValue.gems(from.gems()));
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String name : ItemValue.counted()) if (from.count(name) > 0) counts.put(name, from.count(name));
        return new ItemTag(key, counts, id.equals("ENCHANTED_BOOK") ? Map.of() : enchants, extras);
    }

    /** Sem nada posto nele: vale só o preço de tabela. */
    public boolean plain() { return counts.isEmpty() && enchants.isEmpty() && extras.isEmpty(); }

    public List<Part> parts(Prices prices) { return ItemValue.parts(key, name -> counts.getOrDefault(name, 0), enchants, extras, prices); }
}
