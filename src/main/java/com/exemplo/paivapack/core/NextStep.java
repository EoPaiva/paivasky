package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** O que mais trava o jogador agora: as partes do perfil que ficaram para trás do resto dele, com o que fazer em cada uma. */
public final class NextStep {
    /** @param weight quanto essa parte costuma pesar na força do jogador @param top onde ela é considerada cheia */
    private enum Area {
        POWER(1.5, 1800), COMBAT(1.2, 60), CATACOMBS(1, 50), SLAYER(1, 9), HOTM(0.7, 10), SKILLS(0.7, 55), PETS(0.6, 300), MINIONS(0.5, 31), GARDEN(0.4, 15), SOULS(0.6, 1);

        final double weight;
        final double top;

        Area(double weight, double top) {
            this.weight = weight;
            this.top = top;
        }
    }

    /** @param key para lembrar de uma vez para outra @param level onde está agora @param part quanto do caminho já andou, de 0 a 1 @param cost zero quando não custa moedas @param command o que o botão faz, ou vazio */
    public record Step(String key, String name, double level, double part, String todo, String why, double cost, String command) { }

    private static final List<String> MAIN = List.of("farming", "mining", "foraging", "fishing", "enchanting", "alchemy", "taming");
    /** Um salto de poder que se sente, sem juntar uma lista sem fim. */
    private static final int JUMP = 40;

    private NextStep() { }

    /** @param prices e @param catalog podem ser nulos; @return do que mais trava ao que menos trava */
    public static List<Step> of(Tree m, Prices prices, Catalog catalog) {
        record Rated(Area area, double part) { }
        List<Rated> all = new ArrayList<>();
        double sum = 0;
        double weights = 0;
        for (Area a : Area.values()) {
            double now = level(a, m);
            if (now < 0) continue;
            double part = Math.clamp(now / a.top, 0, 1);
            all.add(new Rated(a, part));
            sum += part * a.weight;
            weights += a.weight;
        }
        if (all.isEmpty()) return List.of();
        double usual = sum / weights;
        List<Step> steps = new ArrayList<>();
        all.stream().filter(r -> r.part < 1).sorted(Comparator.comparingDouble((Rated r) -> (r.part - usual - 1) * r.area.weight)).forEach(r -> steps.add(step(r.area, r.part, m, prices, catalog)));
        return steps;
    }

    /** @return -1 se o perfil não mostra */
    private static double level(Area a, Tree m) {
        return switch (a) {
            case POWER -> m.yes("api.inventories") ? m.number("stats.accessories.highestMagicalPower") : -1;
            case COMBAT -> m.yes("api.skills") ? m.number("stats.skills.levels.combat.level") : -1;
            case SKILLS -> m.yes("api.skills") ? m.number("stats.skills.average") : -1;
            case CATACOMBS -> m.number("stats.dungeons.catacombsLevel");
            case SLAYER -> PlayerPages.SLAYERS.keySet().stream().filter(s -> !s.equals("vampire")).mapToDouble(s -> m.number("stats.slayer.bosses." + s + ".level")).average().orElse(0);
            case HOTM -> m.number("stats.mining.hotmLevel");
            case PETS -> m.number("stats.miscStats.highestPetScore");
            case MINIONS -> m.number("minionSummary.currentSlots") > 0 ? m.number("minionSummary.currentSlots") : -1;
            case GARDEN -> m.number("garden.gardenLevel") > 0 ? m.number("garden.gardenLevel") : -1;
            case SOULS -> m.number("stats.playerStats.fairySouls.total") > 0 ? m.number("stats.playerStats.fairySouls.collected") / m.number("stats.playerStats.fairySouls.total") : -1;
        };
    }

    private static Step step(Area a, double part, Tree m, Prices prices, Catalog catalog) {
        double now = level(a, m);
        String key = a.name().toLowerCase(java.util.Locale.ROOT);
        return switch (a) {
            case POWER -> power(key, now, part, m, prices, catalog);
            case COMBAT -> new Step(key, "Combat", now, part, xp("Combat", m.at("stats.skills.levels.combat")),
                    t("Cada nível aumenta o dano que você dá em todos os mobs.", "Each level raises the damage you deal to every mob."), 0, "");
            case CATACOMBS -> new Step(key, "Catacombs", now, part, t("Chegar ao Catacombs ", "Reach Catacombs ") + (int) (now + 1),
                    t("Cada nível deixa seu equipamento de dungeon mais forte e abre andares.", "Each level makes your dungeon gear stronger and unlocks floors."), 0, "joindungeon catacombs " + Math.clamp((int) (now / 5) + 1, 1, 7));
            case SLAYER -> slayer(key, now, part, m);
            case HOTM -> new Step(key, "Heart of the Mountain", now, part, t("Chegar ao HotM ", "Reach HotM ") + (int) (now + 1),
                    t("Abre vantagens que rendem mais pó, minério e moedas. Comissões são o caminho.", "Unlocks perks for more powder, ore and coins. Commissions are the way."), 0, "warp forge");
            case SKILLS -> skill(key, now, part, m);
            case PETS -> new Step(key, "Pet Score", now, part, t("Ter mais pets diferentes, em raridades mais altas", "Own more different pets, in higher rarities"),
                    t("A pontuação dá Magic Find, que melhora os drops raros.", "The score gives Magic Find, which improves rare drops."), 0, "pets");
            case MINIONS -> new Step(key, t("Espaços de minion", "Minion slots"), now, part, minions(m),
                    t("Mais um espaço é mais um minion rendendo o dia inteiro.", "One more slot is one more minion earning all day."), 0, "craftedgenerators");
            case GARDEN -> new Step(key, "Garden", now, part, t("Chegar ao Garden ", "Reach Garden ") + (int) (now + 1),
                    t("Libera mais terreno e plantas. Atender visitantes é o que mais ajuda.", "Unlocks more plots and crops. Serving visitors helps the most."), 0, "warp garden");
            case SOULS -> new Step(key, "Fairy Souls", m.number("stats.playerStats.fairySouls.collected"), part,
                    t("Faltam ", "") + Math.round(m.number("stats.playerStats.fairySouls.total") - m.number("stats.playerStats.fairySouls.collected")) + t(" almas", " souls left"),
                    t("A cada 5 entregues à Tia, no Hub: XP de SkyBlock e espaço de mochila. O mod marca as da ilha.", "Every 5 handed to Tia in the Hub: SkyBlock XP and a backpack slot. The mod marks your island's."), 0, "");
        };
    }

    private static String minions(Tree m) {
        long left = Math.round(m.number("minionSummary.uniqueTiersToNextSlot"));
        return left <= 0 ? t("Fabricar minions que você nunca fez", "Craft minions you never made") : t("Fabricar mais ", "Craft ") + left + t(" minions diferentes", " more unique minions");
    }

    private static String xp(String name, Tree level) {
        double next = level.number("xpForNext");
        String to = name + " " + (level.whole("level") + 1);
        return next <= 0 ? t("Chegar ao ", "Reach ") + to : t("Faltam ", "") + PlayerPages.count(Math.max(0, next - level.number("xpCurrent"))) + t(" de XP para o ", " XP left to ") + to;
    }

    private static Step skill(String key, double now, double part, Tree m) {
        String low = MAIN.stream().min(Comparator.comparingDouble(s -> m.number("stats.skills.levels." + s + ".level"))).orElseThrow();
        return new Step(key, t("Média das skills", "Skill average"), now, part, xp(ItemNames.of(low), m.at("stats.skills.levels." + low)),
                ItemNames.of(low) + t(" é a sua skill mais baixa: subir ela é o que mais mexe na média.", " is your lowest skill: raising it moves the average the most."), 0, "skills");
    }

    private static Step slayer(String key, double now, double part, Tree m) {
        Map.Entry<String, String> low = PlayerPages.SLAYERS.entrySet().stream().filter(e -> !e.getKey().equals("vampire"))
                .min(Comparator.comparingDouble(e -> m.number("stats.slayer.bosses." + e.getKey() + ".level"))).orElseThrow();
        Tree s = m.at("stats.slayer.bosses." + low.getKey());
        double next = s.number("xpForNext");
        String to = low.getValue() + " " + (s.whole("level") + 1);
        return new Step(key, "Slayers", now, part, next <= 0 ? t("Chegar ao ", "Reach ") + to : t("Faltam ", "") + PlayerPages.count(Math.max(0, next - s.number("xp"))) + t(" de XP para o ", " XP left to ") + to,
                t("Cada nível dá atributos para sempre e libera armas e armaduras.", "Each level gives permanent stats and unlocks weapons and armor."), 0, "slayer");
    }

    /** Os acessórios mais baratos por ponto, até dar um salto que se sente. */
    private static Step power(String key, double now, double part, Tree m, Prices prices, Catalog catalog) {
        String why = t("É o que mais aumenta seus atributos por moeda gasta.", "It raises your stats the most per coin spent.");
        List<Accessories.Missing> missing = prices == null || catalog == null ? List.of() : missing(m, prices, catalog.entries());
        int gain = 0;
        int count = 0;
        double cost = 0;
        for (Accessories.Missing a : missing) {
            if (gain >= JUMP) break;
            if (a.price() <= 0) continue;
            gain += a.power();
            cost += a.price();
            count++;
        }
        if (count == 0) return new Step(key, "Accessory Power", now, part, t("Conseguir mais acessórios", "Get more accessories"), why, 0, "abag");
        String todo = t("Comprar ", "Buy ") + count + (count == 1 ? t(" acessório: +", " accessory: +") : t(" acessórios: +", " accessories: +")) + gain + t(" de poder", " power");
        Accessories.Missing first = missing.stream().filter(a -> a.price() > 0).findFirst().orElseThrow();
        return new Step(key, "Accessory Power", now, part, todo, why + t(" Comece por ", " Start with ") + first.name() + ".", cost, Improve.market(prices, first.id(), first.name()));
    }

    private static List<Accessories.Missing> missing(Tree m, Prices prices, Collection<Catalog.Entry> catalog) {
        Set<String> owned = new HashSet<>();
        for (Tree id : m.list("stats.accessories.owned")) owned.add(id.text());
        return Accessories.missing(owned, catalog, prices::buy);
    }
}
