package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.ShardEffects.Effect;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** O que o jogador quer melhorar com shards. Cada meta soma uma medida só: Fortune não se mistura com experiência. */
public final class ShardGoals {
    public enum Area {
        FORAGING("Floresta", "Foraging"), MINING("Mineração", "Mining"), FARMING("Fazenda", "Farming"), FISHING("Pesca", "Fishing"), HUNTING("Caça", "Hunting"),
        COMBAT("Combate", "Combat"), OTHER("Outras", "Other");

        public final String pt;
        public final String en;

        Area(String pt, String en) {
            this.pt = pt;
            this.en = en;
        }
    }

    /**
     * @param stats     as estatísticas que somam nesta meta
     * @param always    condições que a própria meta já cumpre
     * @param sometimes condições que valem só parte do tempo
     */
    public record Goal(String id, Area area, String pt, String en, Set<String> stats, Set<String> always, Set<String> sometimes) {
        /** Quanto este efeito soma na meta, por nível. @param often contar também o que só vale parte do tempo */
        public double counts(Effect e, boolean often) {
            if (!stats.contains(e.stat()) || e.percent() || !e.sure()) return 0;
            return e.when().isEmpty() || always.contains(e.when()) || often && sometimes.contains(e.when()) ? e.per() : 0;
        }

        /** O efeito é desta meta, mas depende de algo: fica fora da conta e é dito ao jogador. */
        public boolean depends(Effect e, boolean often) { return stats.contains(e.stat()) && (sometimes.contains(e.when()) && !often || !e.sure()); }

        /** A condição que acompanha um efeito contado, ou vazio. */
        public String note(Effect e) { return sometimes.contains(e.when()) ? e.when() : ""; }
    }

    private static final Set<String> WOODS = Set.of("while on Foraging Islands");
    private static final Set<String> SUN = Set.of("during the night", "during the day");
    private static final Set<String> PESTS = Set.of("during the night", "during the day", "on Pests", "if your Garden Plot currently has a Pest in it");
    private static final Set<String> WATER = Set.of("while on Fishing Islands");
    private static final Set<String> RARITIES = Set.of("towards COMMON Attributes", "towards UNCOMMON Attributes", "towards RARE Attributes", "towards EPIC Attributes");
    private static final List<Goal> ALL = new ArrayList<>();

    static {
        add("fig", Area.FORAGING, "Fortune no Fig", "Fig Fortune", Set.of("Foraging Fortune", "Fig Fortune"), WOODS, Set.of());
        add("mangrove", Area.FORAGING, "Fortune no Mangrove", "Mangrove Fortune", Set.of("Foraging Fortune", "Mangrove Fortune"), WOODS, Set.of());
        add("helix", Area.FORAGING, "Fortune no Helix", "Helix Fortune", Set.of("Foraging Fortune", "Helix Fortune"), WOODS, Set.of());
        add("sweepFig", Area.FORAGING, "Sweep no Fig", "Sweep on Fig", Set.of("Sweep"), Set.of("towards Fig Trees"), SUN);
        add("sweepMangrove", Area.FORAGING, "Sweep no Mangrove", "Sweep on Mangrove", Set.of("Sweep"), Set.of("towards Mangrove Trees"), SUN);
        add("sweepHelix", Area.FORAGING, "Sweep no Helix", "Sweep on Helix", Set.of("Sweep"), Set.of("towards Helix Trees"), SUN);
        add("woodXp", Area.FORAGING, "Foraging Wisdom", "Foraging Wisdom", Set.of("Foraging Wisdom"), WOODS, Set.of());
        add("ore", Area.MINING, "Fortune em minérios", "Ore Fortune", Set.of("Mining Fortune", "Ore Fortune"), Set.of(), Set.of("while in the Mines of Divan"));
        add("block", Area.MINING, "Fortune em blocos", "Block Fortune", Set.of("Mining Fortune", "Block Fortune"), Set.of(), Set.of());
        add("gem", Area.MINING, "Fortune em gemas", "Gemstone Fortune", Set.of("Mining Fortune", "Gemstone Fortune"), Set.of(), Set.of("while Mayor Cole's Mining Fiesta perk is active"));
        add("mineSpeed", Area.MINING, "Mining Speed", "Mining Speed", Set.of("Mining Speed"), Set.of(), Set.of("while any Weather is active", "while in the Mines of Divan"));
        add("mineXp", Area.MINING, "Mining Wisdom", "Mining Wisdom", Set.of("Mining Wisdom"), Set.of(), Set.of());
        add("crop", Area.FARMING, "Farming Fortune", "Farming Fortune", Set.of("Farming Fortune"), Set.of(), PESTS);
        add("bloom", Area.FARMING, "Overbloom", "Overbloom", Set.of("Overbloom"), Set.of(), Set.of("on Pests"));
        add("pest", Area.FARMING, "Chance de mais Pests", "Bonus Pest Chance", Set.of("Bonus Pest Chance"), Set.of(), Set.of());
        add("cropXp", Area.FARMING, "Farming Wisdom", "Farming Wisdom", Set.of("Farming Wisdom"), Set.of(), Set.of());
        add("fishSpeed", Area.FISHING, "Fishing Speed", "Fishing Speed", Set.of("Fishing Speed"), WATER, Set.of("while on Foraging Islands", "while on Mining Islands"));
        add("creature", Area.FISHING, "Sea Creature Chance", "Sea Creature Chance", Set.of("Sea Creature Chance"), WATER, Set.of());
        add("double", Area.FISHING, "Double Hook Chance", "Double Hook Chance", Set.of("Double Hook Chance"), WATER, Set.of("while on Foraging Islands", "while on Combat Islands"));
        add("treasure", Area.FISHING, "Treasure Chance", "Treasure Chance", Set.of("Treasure Chance"), WATER, Set.of("while in the Backwater Bayou"));
        add("trophy", Area.FISHING, "Trophy Chance", "Trophy Chance", Set.of("Trophy Chance"), WATER, Set.of("while in the Lotus Atoll"));
        add("fishXp", Area.FISHING, "Fishing Wisdom", "Fishing Wisdom", Set.of("Fishing Wisdom"), WATER, Set.of());
        add("hunt", Area.HUNTING, "Hunting Fortune", "Hunting Fortune", Set.of("Hunting Fortune"), Set.of(), RARITIES);
        add("track", Area.HUNTING, "Tracking na floresta", "Tracking in the woods", Set.of("Tracking"), WOODS, Set.of("while on Combat Islands", "while on Mining Islands", "while on Fishing Islands"));
        add("huntXp", Area.HUNTING, "Hunting Wisdom", "Hunting Wisdom", Set.of("Hunting Wisdom"), Set.of(), Set.of());
        for (String stat : new String[] {"Health", "Strength", "Intelligence", "Magic Find", "Attack Speed", "True Defense", "Vitality", "Combat Wisdom"})
            add(stat.toLowerCase(java.util.Locale.ROOT).replace(" ", ""), Area.COMBAT, stat, stat, Set.of(stat), Set.of(), Set.of());
        for (String stat : new String[] {"Speed", "Taming Wisdom", "Enchanting Wisdom", "Social Wisdom"})
            add(stat.toLowerCase(java.util.Locale.ROOT).replace(" ", ""), Area.OTHER, stat, stat, Set.of(stat), Set.of(), stat.equals("Speed") ? WOODS : Set.of());
    }

    private ShardGoals() { }

    private static void add(String id, Area area, String pt, String en, Set<String> stats, Set<String> always, Set<String> sometimes) {
        ALL.add(new Goal(id, area, pt, en, stats, always, sometimes));
    }

    public static List<Goal> all() { return ALL; }

    public static List<Goal> of(Area area) { return ALL.stream().filter(g -> g.area == area).toList(); }

    public static Goal named(String id) { return ALL.stream().filter(g -> g.id.equals(id)).findFirst().orElse(ALL.getFirst()); }

    /** A atividade do lugar onde o jogador está. */
    public static Area here(String place) {
        return switch (place) {
            case "Galatea", "Moonglade Marsh", "Torrhus Canyon", "The Park" -> Area.FORAGING;
            case "Critter Safari" -> Area.HUNTING;
            case "Dwarven Mines", "Crystal Hollows", "Gold Mine", "Deep Caverns", "Mineshaft" -> Area.MINING;
            case "Garden", "The Farming Islands" -> Area.FARMING;
            case "Backwater Bayou", "Lotus Atoll" -> Area.FISHING;
            case "Crimson Isle", "Spider's Den", "The End", "Catacombs", "Kuudra" -> Area.COMBAT;
            default -> null;
        };
    }
}
