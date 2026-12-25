package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/** Dois jogadores lado a lado. */
public final class PlayerCompare {
    /** @param winner -1 quando o da esquerda está na frente, 1 quando é o da direita, 0 no empate */
    public record Row(String label, String left, String right, int winner) { }

    public record Group(String title, List<Row> rows) { }

    private final Tree a;
    private final Tree b;
    private List<Row> rows = new ArrayList<>();
    private final List<Group> groups = new ArrayList<>();

    private PlayerCompare(Tree a, Tree b) {
        this.a = a;
        this.b = b;
    }

    /** @param prices nulo enquanto não chegam */
    public static List<Group> of(Tree a, Tree b, Prices prices) {
        PlayerCompare c = new PlayerCompare(a, b);
        c.row(t("Nível do SkyBlock", "SkyBlock level"), m -> Math.floor(m.number("skyblockXp") / 100));
        c.row(t("Patrimônio", "Net worth"), m -> worth(m, prices));
        c.row(t("Peso Senither", "Senither weight"), PlayerPages::weight);
        c.row("Accessory Power", m -> m.number("stats.accessories.highestMagicalPower"));
        c.row("Pet Score", "stats.miscStats.highestPetScore");
        c.row("Fairy Souls", "stats.playerStats.fairySouls.collected");
        c.row(t("Minions diferentes", "Unique minions"), "minionSummary.uniqueTiersCrafted");
        c.row(t("Marco do bestiário", "Bestiary milestone"), "stats.bestiary.milestone");
        c.end(t("Geral", "General"));
        c.row(t("Média", "Average"), "stats.skills.average");
        for (String skill : PlayerPages.SKILLS) c.row(ItemNames.of(skill), "stats.skills.levels." + skill + ".level");
        c.end("Skills");
        c.row("Catacombs", m -> m.number("stats.dungeons.catacombsLevel") + m.number("stats.dungeons.catacombsProgress") % 1);
        c.row(t("Média das classes", "Class average"), "stats.dungeons.classAverage");
        c.row("Secrets", PlayerPages::secrets);
        for (int floor = 5; floor <= 7; floor++) c.row("F" + floor, "stats.dungeons.floors." + floor + ".completions");
        for (int floor = 5; floor <= 7; floor++) c.row("M" + floor, "stats.dungeons.masterFloors." + floor + ".completions");
        c.end("Dungeon");
        c.row("Total XP", "stats.slayer.totalXp");
        PlayerPages.SLAYERS.forEach((id, name) -> c.row(name, "stats.slayer.bosses." + id + ".level"));
        c.end("Slayers");
        c.row("Heart of the Mountain", "stats.mining.hotmLevel");
        for (String kind : new String[] {"mithril", "gemstone", "glacite"}) c.row(ItemNames.of(kind) + " Powder", "stats.mining.powder." + kind + ".total");
        c.row("Nucleus", "stats.mining.crystalNucleusRuns");
        c.row("Heart of the Forest", "stats.foraging.hotfLevel");
        c.row("Trophy Fish", "stats.fishing.totalTrophyFishCaught");
        c.row(t("Criaturas do mar", "Sea creatures"), "stats.fishing.seaCreatureKills");
        c.row("Kuudra", "stats.crimsonIsle.totalKuudraRuns");
        c.end(t("Atividades", "Activities"));
        return c.groups;
    }

    private static double worth(Tree m, Prices prices) {
        Wealth w = Wealth.of(m, prices);
        return w == null ? 0 : w.all();
    }

    private void row(String label, String path) { row(label, m -> m.number(path)); }

    /** O que nenhum dos dois tem não aparece. */
    private void row(String label, ToDoubleFunction<Tree> read) {
        double left = read.applyAsDouble(a);
        double right = read.applyAsDouble(b);
        if (left > 0 || right > 0) rows.add(new Row(label, brief(left), brief(right), Double.compare(right, left)));
    }

    /** Até 9999 cabe inteiro, e a diferença entre 1412 e 1438 aparece. */
    private static String brief(double n) { return n >= 1000 && n < 10_000 ? String.valueOf(Math.round(n)) : PlayerPages.count(n); }

    private void end(String title) {
        if (!rows.isEmpty()) groups.add(new Group(title, rows));
        rows = new ArrayList<>();
    }
}
