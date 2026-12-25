package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** O que mostrar no chat de quem entrou no grupo: poucas linhas, com o resto na descrição de cada pedaço. */
public record PartyCard(List<List<Bit>> lines) {
    /** Um item de outro jogador: o inventário em que está e o código dele. */
    public record Thing(String place, String key) { }

    /**
     * @param tip     o que aparece com o mouse em cima; vazio se nada
     * @param item    o item cuja descrição inteira aparece com o mouse em cima; nulo se nenhum
     * @param command o que o clique manda; nulo se nada
     */
    public record Bit(String text, int color, List<String> tip, Thing item, String command) {
        static Bit of(String text, int color) { return new Bit(text, color, List.of(), null, null); }

        static Bit tip(String text, int color, List<String> tip) { return new Bit(text, color, tip, null, null); }

        static Bit button(String text, int color, String command) { return new Bit(text, color, List.of(), null, command); }
    }

    private static final int DIM = 0x9A9A9A;
    private static final int SOFT = 0xD8D8D8;
    private static final List<String> BLADES = List.of("HYPERION", "SCYLLA", "VALKYRIE", "ASTRAEA");
    private static final List<String> WEAPONS = List.of("HYPERION", "SCYLLA", "VALKYRIE", "ASTRAEA", "DARK_CLAYMORE", "GIANTS_SWORD", "MIDAS_SWORD", "FLOWER_OF_TRUTH", "LIVID_DAGGER", "SHADOW_FURY",
            "MIDAS_STAFF", "SPIRIT_SCEPTRE", "ICE_SPRAY_WAND", "ASPECT_OF_THE_DRAGON", "JERRY_STAFF");
    private static final List<String> BOWS = List.of("TERMINATOR", "JUJU_SHORTBOW", "ARTISANAL_SHORTBOW", "MOSQUITO_BOW", "LAST_BREATH", "MACHINE_GUN_BOW", "SPIRIT_BOW", "ITEM_SPIRIT_BOW", "RUNAANS_BOW");
    /** O código e o nome de cada item que vale um sim ou um não. A espada de Wither e o pet são contados à parte. */
    private static final String[] CHECKS = {"TERMINATOR", "Terminator", "GYROKINETIC_WAND", "Gyro", "RAGNAROCK_AXE", "Ragnarock"};
    private static final String[] EXTRAS = {"SPIRIT_MASK", "Spirit Mask", "BONZO_MASK", "Bonzo Mask", "ICE_SPRAY_WAND", "Ice Spray", "LAST_BREATH", "Last Breath"};
    private static final int PIECES = 4;
    private static final int LACKS = 0xE8A0A0;

    /**
     * Uma linha para cada assunto, com o nome do assunto na frente. O resto fica na descrição do nome.
     *
     * @param known o que o jogador já sabe dessa pessoa, ou vazio
     */
    public static PartyCard of(PartyMember who, Tree m, boolean mayKick, String known) {
        Tree d = m.at("stats.dungeons");
        boolean dungeon = !who.role().isEmpty();
        List<List<Bit>> all = new ArrayList<>();
        String profile = "pv " + who.name();
        List<Bit> first = new ArrayList<>(List.of(new Bit(who.name(), PlayerPages.GOLD, everything(m), null, profile)));
        if (dungeon) {
            first.add(Bit.of(who.role() + " " + d.whole("classLevels." + who.role().toLowerCase(Locale.ROOT) + ".level"), SOFT));
            first.add(Bit.of("Cata " + d.whole("catacombsLevel"), SOFT));
        } else first.add(Bit.of("Combat " + m.whole("stats.skills.levels.combat.level"), SOFT));
        all.add(first);
        if (dungeon) runs(m, d, all);
        double kuudra = dungeon ? 0 : m.number("stats.crimsonIsle.totalKuudraRuns");
        if (kuudra > 0) about(all, "Kuudra", Bit.of(PlayerPages.count(kuudra) + " runs", SOFT));
        double power = m.number("stats.accessories.highestMagicalPower");
        if (power > 0) about(all, t("Poder", "Power"), Bit.of((int) power + " AP", SOFT));
        if (m.yes("api.inventories")) carries(m, all);
        else about(all, t("Itens", "Items"), Bit.of(t("fechados na API do jogador", "hidden in the player's API"), PlayerPages.RED));
        if (!known.isEmpty()) about(all, t("Vocês", "You two"), Bit.of(known, SOFT));
        List<Bit> buttons = new ArrayList<>(List.of(Bit.button(t("[Perfil]", "[Profile]"), PlayerPages.GREEN, profile)));
        if (mayKick) buttons.add(Bit.button(t("[Expulsar]", "[Kick]"), PlayerPages.RED, "p kick " + who.name()));
        all.add(buttons);
        return new PartyCard(all);
    }

    private static void about(List<List<Bit>> all, String label, Bit... bits) { about(all, label, List.of(bits)); }

    private static void about(List<List<Bit>> all, String label, List<Bit> bits) {
        if (bits.isEmpty()) return;
        List<Bit> line = new ArrayList<>(List.of(Bit.of(label, DIM)));
        line.addAll(bits);
        all.add(line);
    }

    /** A arma, o arco e os itens que decidem em uma linha, e o que falta em outra. */
    private static void carries(Tree m, List<List<Bit>> all) {
        List<Tree> goods = m.list("goods");
        List<Bit> line = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        Tree weapon = best(goods, WEAPONS);
        if (weapon != null) line.add(named(weapon));
        if (weapon == null || !BLADES.contains(bare(weapon))) missing.add("Hyperion");
        Tree bow = best(goods, BOWS);
        if (bow != null) line.add(named(bow));
        for (int i = 0; i < CHECKS.length; i += 2) {
            Tree g = best(goods, List.of(CHECKS[i]));
            if (g == null) missing.add(CHECKS[i + 1]);
            else if (g != bow) line.add(new Bit(CHECKS[i + 1], SOFT, List.of(), new Thing(g.text("p"), g.text("k")), null));
        }
        if (spirit(m)) line.add(Bit.of("Spirit Pet", SOFT));
        else missing.add("Spirit Pet");
        about(all, t("Tem", "Has"), line);
        if (!missing.isEmpty()) about(all, t("Falta", "Lacks"), Bit.of(String.join(", ", missing), LACKS));
    }

    private static Bit named(Tree g) { return new Bit(ItemNames.item(bare(g)), SOFT, List.of(), new Thing(g.text("p"), g.text("k")), null); }

    private static boolean spirit(Tree m) { return m.list("pets").stream().anyMatch(p -> p.text("type").equals("SPIRIT")); }

    /** Tudo o que se sabe, para ler com o mouse em cima do nome. */
    private static List<String> everything(Tree m) {
        List<String> all = new ArrayList<>();
        for (String[] row : brief(m).rows()) all.add(row[0] + ": " + row[1]);
        if (!m.yes("api.inventories")) return all;
        List<String> armor = m.list("goods").stream().filter(g -> g.text("p").equals("armor")).limit(PIECES).map(g -> piece(g).text()).toList().reversed();
        if (!armor.isEmpty()) all.add("");
        all.addAll(armor);
        return all;
    }

    /** Os inventários que têm a descrição dos itens citados. */
    public Set<String> places() {
        Set<String> all = new HashSet<>();
        for (List<Bit> line : lines) for (Bit b : line) if (b.item != null) all.add(b.item.place);
        return all;
    }

    /** Sem cor nem clique, para os testes. */
    public List<String> plain() { return lines.stream().map(l -> String.join("  ", l.stream().map(Bit::text).toList())).toList(); }

    /** Corridas até o fim, somando os andares comuns e os da Master. */
    public static double completions(Tree d) {
        double sum = 0;
        for (String kind : new String[] {"floors", "masterFloors"}) for (Tree f : d.children(kind).values()) sum += f.number("completions");
        return sum;
    }

    /**
     * O resumo de um perfil para uma linha de painel.
     *
     * @param average secrets por corrida, ou vazio
     * @param records o melhor tempo de cada andar, como "M7" para "S+ 6:29"
     * @param rows    nome e valor de cada linha da nota
     */
    public record Brief(int cata, String average, Map<String, String> records, List<String[]> rows) { }

    public static Brief brief(Tree m) {
        Tree d = m.at("stats.dungeons");
        double secrets = PlayerPages.secrets(m);
        double runs = completions(d);
        String average = secrets > 0 && runs > 0 ? String.format(Locale.ROOT, "%.1f", secrets / runs) : "";
        Map<String, String> records = new HashMap<>();
        for (String kind : new String[] {"masterFloors", "floors"}) d.children(kind).forEach((n, f) -> { if (!time(f).isEmpty()) records.put(floor(kind, n), time(f)); });
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] {"Runs", PlayerPages.count(runs)});
        if (secrets > 0) rows.add(new String[] {"Secrets", PlayerPages.count(secrets)});
        double power = m.number("stats.accessories.highestMagicalPower");
        if (power > 0) rows.add(new String[] {"AP", "" + (int) power});
        pairs(ready(m), rows);
        if (m.yes("api.inventories")) {
            List<List<Bit>> gear = new ArrayList<>();
            gear(m, gear);
            pairs(gear.getFirst(), rows);
            for (List<Bit> line : gear.subList(gear.size() - 2, gear.size())) for (Bit b : line) rows.add(new String[] {b.text.substring(2), b.text.startsWith("✔") ? t("sim", "yes") : t("não", "no")});
        } else rows.add(new String[] {t("Inventário", "Inventory"), t("fechado", "hidden")});
        return new Brief((int) d.whole("catacombsLevel"), average, records, rows);
    }

    private static void pairs(List<Bit> line, List<String[]> rows) { for (int i = 0; i + 1 < line.size(); i += 2) rows.add(new String[] {line.get(i).text, line.get(i + 1).text}); }

    private static void runs(Tree m, Tree d, List<List<Bit>> all) {
        double secrets = PlayerPages.secrets(m);
        double runs = completions(d);
        if (runs <= 0) {
            about(all, "Dungeons", Bit.of(t("nenhuma", "none"), PlayerPages.RED));
            return;
        }
        String kind = record(d, "masterFloors").isEmpty() ? "floors" : "masterFloors";
        List<String> records = new ArrayList<>(records(d, "masterFloors"));
        records.addAll(records(d, "floors"));
        if (!record(d, kind).isEmpty()) about(all, t("Recorde", "Record"), Bit.tip(record(d, kind), PlayerPages.GOLD, records), Bit.of(PlayerPages.count(runs) + " runs", SOFT));
        else about(all, "Dungeons", Bit.of(PlayerPages.count(runs) + " runs", SOFT));
        if (secrets > 0) about(all, "Secrets", Bit.of(String.format(Locale.ROOT, "%.1f", secrets / runs) + t(" por run", " per run"), secrets / runs >= 8 ? PlayerPages.GREEN : SOFT));
    }

    /** O recorde do andar mais alto, como "M7 S+ 6:29"; vazio se não há. */
    public static String record(Tree d, String kind) {
        String best = "";
        int top = -1;
        for (var e : d.children(kind).entrySet()) {
            if (Digits.whole(e.getKey()) <= top || time(e.getValue()).isEmpty()) continue;
            top = Digits.whole(e.getKey());
            best = floor(kind, e.getKey()) + " " + time(e.getValue());
        }
        return best;
    }

    private static List<String> records(Tree d, String kind) {
        List<String> all = new ArrayList<>();
        d.children(kind).forEach((n, f) -> { if (f.number("completions") > 0) all.add(floor(kind, n) + "  " + time(f) + "  " + PlayerPages.count(f.number("completions")) + " runs"); });
        return all;
    }

    private static String floor(String kind, String n) { return n.equals("0") ? "E" : (kind.startsWith("m") ? "M" : "F") + n; }

    private static String time(Tree f) {
        String[] ranks = {"fastestTimeSPlus", "S+ ", "fastestTimeS", "S ", "fastestTime", ""};
        for (int i = 0; i < ranks.length; i += 2) if (f.number(ranks[i]) > 0) return ranks[i + 1] + SkyTime.clock(f.whole(ranks[i]));
        return "";
    }

    /** O pet, a flecha e a pedra de poder. */
    private static List<Bit> ready(Tree m) {
        List<Bit> line = new ArrayList<>();
        for (Tree p : m.list("pets")) if (p.yes("active")) label(line, "Pet", ItemNames.of(p.text("type")) + " " + p.whole("level"), rarity(p.text("tier")));
        String arrow = m.text("stats.miscStats.favoriteArrow");
        if (!arrow.isEmpty()) label(line, t("Flecha", "Arrow"), ItemNames.item(arrow), SOFT);
        else {
            String most = "";
            double count = 0;
            Map<String, Double> quiver = new HashMap<>();
            for (Tree g : m.list("goods")) if (g.text("p").equals("quiver")) quiver.merge(g.text("k"), Math.max(1, g.number("n")), Double::sum);
            for (var e : quiver.entrySet()) {
                if (e.getValue() <= count) continue;
                count = e.getValue();
                most = e.getKey();
            }
            if (!most.isEmpty()) label(line, t("Aljava", "Quiver"), ItemNames.item(most), SOFT);
        }
        String stone = m.text("stats.accessories.selectedPower");
        if (!stone.isEmpty()) label(line, t("Pedra", "Power"), ItemNames.of(stone.toUpperCase(Locale.ROOT)), SOFT);
        return line;
    }

    private static void gear(Tree m, List<List<Bit>> all) {
        List<Tree> goods = m.list("goods");
        List<Bit> line = new ArrayList<>();
        item(line, t("Arma", "Weapon"), best(goods, WEAPONS));
        item(line, t("Arco", "Bow"), best(goods, BOWS));
        all.add(line);
        List<Tree> worn = goods.stream().filter(g -> g.text("p").equals("armor")).toList();
        List<Bit> armor = new ArrayList<>();
        // No jogo a bota vem primeiro; aqui começa pelo capacete
        for (int i = Math.min(PIECES, worn.size()) - 1; i >= 0; i--) {
            if (armor.isEmpty()) armor.add(Bit.of(t("Armadura", "Armor"), DIM));
            armor.add(piece(worn.get(i)));
        }
        all.add(armor);
        Set<String> owned = new HashSet<>();
        for (Tree g : goods) owned.add(bare(g));
        List<Bit> checks = new ArrayList<>();
        String blade = BLADES.stream().filter(owned::contains).findFirst().orElse("");
        check(checks, blade.isEmpty() ? "Hyperion" : ItemNames.item(blade), !blade.isEmpty());
        for (int i = 0; i < CHECKS.length; i += 2) check(checks, CHECKS[i + 1], owned.contains(CHECKS[i]));
        check(checks, "Spirit Pet", spirit(m));
        all.add(checks);
        List<Bit> more = new ArrayList<>();
        for (int i = 0; i < EXTRAS.length; i += 2) check(more, EXTRAS[i + 1], owned.contains(EXTRAS[i]));
        all.add(more);
    }

    private static void check(List<Bit> line, String name, boolean yes) { line.add(Bit.of((yes ? "✔ " : "✖ ") + name, yes ? PlayerPages.GREEN : 0xB07A7A)); }

    private static String bare(Tree g) { return g.text("k").replaceFirst("^STARRED_", ""); }

    private static Tree best(List<Tree> goods, List<String> ranked) {
        for (String id : ranked) for (Tree g : goods) if (bare(g).equals(id)) return g;
        return null;
    }

    private static void item(List<Bit> line, String label, Tree g) {
        if (g == null) return;
        line.add(Bit.of(label, DIM));
        line.add(piece(g));
    }

    private static Bit piece(Tree g) {
        String full = g.text("t");
        int color = full.length() > 1 && full.charAt(0) == Legacy.MARK ? code(full.charAt(1)) : SOFT;
        String name = Legacy.strip(full).replaceAll("[✪➊➋➌➍➎✦⚚]+", "").strip();
        return new Bit(name.isEmpty() ? ItemNames.item(g.text("k")) : name, color, List.of(), new Thing(g.text("p"), g.text("k")), null);
    }

    private static void label(List<Bit> line, String label, String value, int color) {
        line.add(Bit.of(label, DIM));
        line.add(Bit.of(value, color));
    }

    private static int rarity(String tier) { return Rarity.soft(tier.isEmpty() ? "COMMON" : tier); }

    /** A cor da raridade pelo código do nome, no tom suave do mod. */
    private static int code(char c) {
        return switch (c) {
            case 'a' -> Rarity.soft("UNCOMMON");
            case '9' -> Rarity.soft("RARE");
            case '5' -> Rarity.soft("EPIC");
            case '6' -> Rarity.soft("LEGENDARY");
            case 'd' -> Rarity.soft("MYTHIC");
            case 'b' -> Rarity.soft("DIVINE");
            case 'c' -> Rarity.soft("SPECIAL");
            default -> SOFT;
        };
    }
}
