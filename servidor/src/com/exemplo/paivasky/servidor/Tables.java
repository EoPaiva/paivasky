package com.exemplo.paivasky.servidor;

import com.exemplo.paivapack.core.Tree;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Quanto XP pede cada nível e outras listas fixas do SkyBlock. O arquivo é montado por ferramentas/servidor.py. */
final class Tables {
    /** @param steps quantos abates pede cada nível */
    record Family(String place, String name, List<String> mobs, double[] steps) { }

    /** @param max o total que o museu mostra; @param items cada item ou conjunto e as peças dele */
    record Wing(String name, int max, Map<String, List<String>> items) { }

    final Map<String, double[]> skills;
    final Map<String, double[]> slayers;
    final Map<String, double[]> collections;
    final Map<String, double[]> crops;
    final double[] catacombs;
    final double[] hotm;
    final double[] hotf;
    final double[] garden;
    final Tree pets;
    final Map<String, Integer> minions = new HashMap<>();
    final Map<String, String> rabbits = new HashMap<>();
    final List<Family> bestiary = new ArrayList<>();
    final List<Wing> museum = new ArrayList<>();
    /** De um item do museu para o melhor que vale por ele. */
    final Map<String, String> better = new HashMap<>();
    final Map<String, String> alias = new HashMap<>();
    final int museumMax;
    final int souls;

    Tables(Path file) throws IOException {
        Tree t = Tree.parse(Files.readString(file, StandardCharsets.UTF_8));
        skills = rows(t, "skills");
        slayers = rows(t, "slayers");
        collections = rows(t, "collections");
        crops = rows(t, "crops");
        catacombs = row(t.at("catacombs"));
        hotm = row(t.at("hotm"));
        hotf = row(t.at("hotf"));
        garden = row(t.at("garden"));
        pets = t.at("pets");
        souls = (int) t.whole("souls");
        t.children("minions").forEach((id, n) -> minions.put(id.replace("_GENERATOR", ""), (int) n.number()));
        t.children("rabbits").forEach((name, tier) -> rabbits.put(name, tier.text()));
        t.children("bestiary").forEach((place, all) -> all.list("").forEach(f -> bestiary.add(
                new Family(place, f.text("name"), f.list("mobs").stream().map(Tree::text).toList(), row(f.at("steps"))))));
        Tree m = t.at("museum");
        m.children("items").forEach((wing, all) -> {
            Map<String, List<String>> items = new LinkedHashMap<>();
            all.children("").forEach((id, pieces) -> items.put(id, pieces.list("").stream().map(Tree::text).toList()));
            museum.add(new Wing(wing, (int) m.whole("max." + wing), items));
        });
        museumMax = (int) m.whole("max.total");
        m.children("better").forEach((id, up) -> better.put(id, up.text()));
        m.children("alias").forEach((id, real) -> alias.put(id, real.text()));
    }

    private static Map<String, double[]> rows(Tree t, String name) {
        Map<String, double[]> all = new HashMap<>();
        t.children(name).forEach((key, list) -> all.put(key, row(list)));
        return all;
    }

    private static double[] row(Tree list) { return list.list("").stream().mapToDouble(Tree::number).toArray(); }

    /** Quantos degraus já foram alcançados. @param steps do menor para o maior */
    static int reached(double[] steps, double n) {
        int level = 0;
        while (level < steps.length && n >= steps[level]) level++;
        return level;
    }
}
