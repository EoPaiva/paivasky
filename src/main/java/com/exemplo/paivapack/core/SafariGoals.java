package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.SafariBook.Book;
import com.exemplo.paivapack.core.SafariBook.Run;
import com.exemplo.paivapack.core.SafariBook.Totals;
import com.exemplo.paivapack.core.SafariList.Biome;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** As 85 conquistas do Safari. Metas e raridades do Sparkling Mutuals (LGPL-2.1); os nomes em português são nossos. */
public final class SafariGoals {
    /** O que cada uma conta; as de EVENT acontecem em uma partida e não têm barra. */
    public enum Measure { EVENT, RUNS, HOURS, CAUGHT, COINS, MINE, TYPES, DRY, NO_MACAW, CONTESTS, SAME, SETS, DYES, DAILY, WEIGHT }

    public record Goal(String id, String pt, String en, String aboutPt, String aboutEn, String tier, Measure measure, long goal, boolean secret) { }

    private static final List<Goal> ALL = new ArrayList<>();

    static {
        add("first_sparkle", "Primeira brilhante", "First Sparkling", "Pegue a sua primeira brilhante.", "Catch your first sparkling.", "COMMON", Measure.EVENT, 1L, false);
        add("party_double", "Brilho em dobro", "Shared Shine", "O grupo pega 2 brilhantes na mesma partida.", "Your party catches 2 sparklings in one run.", "MYTHIC", Measure.EVENT, 1L, false);
        add("party_triple", "Tempestade de brilho", "Sparkle Storm", "O grupo pega 3 brilhantes na mesma partida.", "Your party catches 3 sparklings in one run.", "DIVINE", Measure.EVENT, 1L, false);
        add("own_triple", "Três de uma vez", "Hat Trick", "Pegue 3 brilhantes sozinho na mesma partida.", "Catch 3 sparklings yourself in one run.", "SPECIAL", Measure.EVENT, 1L, false);
        add("sparkle_10", "Lampejo", "Glimmer", "Pegue 10 brilhantes suas.", "Catch 10 of your own sparklings.", "EPIC", Measure.MINE, 10L, false);
        add("sparkle_25", "Clarão", "Gleam", "Pegue 25 brilhantes suas.", "Catch 25 of your own sparklings.", "LEGENDARY", Measure.MINE, 25L, false);
        add("sparkle_50", "Esplendor", "Radiance", "Pegue 50 brilhantes suas.", "Catch 50 of your own sparklings.", "MYTHIC", Measure.MINE, 50L, false);
        add("sparkle_100", "Supernova", "Supernova", "Pegue 100 brilhantes suas.", "Catch 100 of your own sparklings.", "DIVINE", Measure.MINE, 100L, false);
        add("unique_10", "Quem coleciona", "Collector", "Tenha 10 tipos na sua coleção de brilhantes.", "Unlock 10 types in your sparkling dex.", "EPIC", Measure.TYPES, 10L, false);
        add("unique_20", "Curadoria", "Curator", "Tenha 20 tipos na sua coleção de brilhantes.", "Unlock 20 types in your sparkling dex.", "LEGENDARY", Measure.TYPES, 20L, false);
        add("unique_30", "Arquivo", "Archivist", "Tenha 30 tipos na sua coleção de brilhantes.", "Unlock 30 types in your sparkling dex.", "MYTHIC", Measure.TYPES, 30L, false);
        add("max_sparklings", "Todas as brilhantes", "Max Sparklings", "Tenha os 37 tipos na sua coleção.", "Unlock all 37 types in your sparkling dex.", "DIVINE", Measure.TYPES, 37L, false);
        add("legendary_sparkle", "Lenda iluminada", "Legend in Lights", "Pegue uma Macaw, Wumpa ou Doomspiral brilhante.", "Catch a sparkling Macaw, Wumpa or Doomspiral yourself.", "MYTHIC", Measure.EVENT, 1L, false);
        add("gemzie_sparkle", "Uma joia de Gemzie", "Gem of a Gemzie", "Pegue uma Gemzie brilhante.", "Catch a sparkling Gemzie yourself.", "LEGENDARY", Measure.EVENT, 1L, false);
        add("set_forest", "Forest reluzente", "Forest Glitter", "Tenha todas as brilhantes da Forest.", "Unlock every Forest sparkling.", "MYTHIC", Measure.EVENT, 1L, false);
        add("set_cavern", "Cavern reluzente", "Cavern Glitter", "Tenha todas as brilhantes da Cavern.", "Unlock every Cavern sparkling.", "MYTHIC", Measure.EVENT, 1L, false);
        add("set_icy", "Icy reluzente", "Icy Glitter", "Tenha todas as brilhantes da Icy.", "Unlock every Icy sparkling.", "MYTHIC", Measure.EVENT, 1L, false);
        add("set_haunted", "Haunted reluzente", "Haunted Glitter", "Tenha todas as brilhantes da Haunted.", "Unlock every Haunted sparkling.", "MYTHIC", Measure.EVENT, 1L, false);
        add("dry_runs_10", "Sem sorte", "Unlucky", "25 partidas seguidas sem brilhante.", "25 runs in a row without a sparkling.", "RARE", Measure.DRY, 25L, false);
        add("dry_runs_20", "Muito sem sorte", "Very Unlucky", "50 partidas seguidas sem brilhante.", "50 runs in a row without a sparkling.", "EPIC", Measure.DRY, 50L, false);
        add("dry_runs_30", "Maldição", "Cursed", "75 partidas seguidas sem brilhante.", "75 runs in a row without a sparkling.", "LEGENDARY", Measure.DRY, 75L, false);
        add("dry_runs_40", "Abandono", "Forsaken", "100 partidas seguidas sem brilhante.", "100 runs in a row without a sparkling.", "MYTHIC", Measure.DRY, 100L, false);
        add("dry_runs_50", "Condenação", "Doomed", "150 partidas seguidas sem brilhante.", "150 runs in a row without a sparkling.", "DIVINE", Measure.DRY, 150L, false);
        add("no_unique_runs_5", "O mesmo brilho", "Same Old Sparkle", "10 brilhantes repetidas sem nenhuma nova.", "10 duplicate sparklings without a new one.", "RARE", Measure.SAME, 10L, false);
        add("no_unique_runs_10", "Déjà vu", "Deja Vu", "25 brilhantes repetidas sem nenhuma nova.", "25 duplicate sparklings without a new one.", "EPIC", Measure.SAME, 25L, false);
        add("no_unique_runs_25", "Dia da marmota", "Groundhog Day", "50 brilhantes repetidas sem nenhuma nova.", "50 duplicate sparklings without a new one.", "LEGENDARY", Measure.SAME, 50L, false);
        add("no_unique_runs_50", "Disco riscado", "Broken Record", "75 brilhantes repetidas sem nenhuma nova.", "75 duplicate sparklings without a new one.", "MYTHIC", Measure.SAME, 75L, false);
        add("no_unique_runs_250", "Reprise eterna", "Eternal Rerun", "100 brilhantes repetidas sem nenhuma nova.", "100 duplicate sparklings without a new one.", "DIVINE", Measure.SAME, 100L, false);
        add("macaw_3", "Olho nas aves", "Bird Watcher", "O grupo pega 4 Macaws na mesma partida.", "Your party catches 4 Macaws in one run.", "LEGENDARY", Measure.EVENT, 1L, false);
        add("macaw_4", "Bando reunido", "Flock Together", "O grupo pega 6 Macaws na mesma partida.", "Your party catches 6 Macaws in one run.", "MYTHIC", Measure.EVENT, 1L, false);
        add("macaw_8", "Febre de Macaw", "Macaw Mania", "O grupo pega 8 Macaws na mesma partida.", "Your party catches 8 Macaws in one run.", "DIVINE", Measure.EVENT, 1L, false);
        add("no_macaw_3", "Cadê a Macaw?", "Where's the Macaw?", "10 partidas seguidas sem Macaw, com as 9 comidas usadas.", "10 runs in a row without a Macaw, using all 9 bird food.", "LEGENDARY", Measure.NO_MACAW, 10L, false);
        add("no_macaw_5", "Seca de Macaw", "Macaw Drought", "20 partidas seguidas sem Macaw, com as 9 comidas usadas.", "20 runs in a row without a Macaw, using all 9 bird food.", "MYTHIC", Measure.NO_MACAW, 20L, false);
        add("no_macaw_8", "Extinção", "Extinct", "30 partidas seguidas sem Macaw, com as 9 comidas usadas.", "30 runs in a row without a Macaw, using all 9 bird food.", "DIVINE", Measure.NO_MACAW, 30L, false);
        add("emerald_dye", "Emerald Dye", "Emerald Dye", "Ache um Emerald Dye.", "Find an Emerald Dye.", "LEGENDARY", Measure.DYES, 1L, false);
        add("run_10", "Novato do Safari", "Safari Rookie", "Termine 50 partidas.", "Complete 50 Safari runs.", "RARE", Measure.RUNS, 50L, false);
        add("run_50", "De casa", "Regular", "Termine 250 partidas.", "Complete 250 Safari runs.", "EPIC", Measure.RUNS, 250L, false);
        add("run_100", "Guarda-florestal", "Ranger", "Termine 500 partidas.", "Complete 500 Safari runs.", "LEGENDARY", Measure.RUNS, 500L, false);
        add("run_500", "Guardião da mata", "Warden of the Wilds", "Termine 2000 partidas.", "Complete 2000 Safari runs.", "MYTHIC", Measure.RUNS, 2000L, false);
        add("run_4000", "Enviado de Gaia", "Gaias Envoy", "Termine 4000 partidas.", "Complete 4000 Safari runs.", "DIVINE", Measure.RUNS, 4000L, false);
        add("hours_10", "O tempo voa", "Time Flies", "Passe 25 horas no Safari.", "Spend 25 hours in Safari.", "RARE", Measure.HOURS, 25L, false);
        add("hours_50_locked", "Foco total", "Locked In", "Passe 50 horas no Safari.", "Spend 50 hours in Safari.", "EPIC", Measure.HOURS, 50L, false);
        add("hours_100", "Daqui só piora", "Only Down From Here", "Passe 100 horas no Safari.", "Spend 100 hours in Safari.", "LEGENDARY", Measure.HOURS, 100L, false);
        add("hours_50", "Sem vida", "No Life", "Passe 200 horas no Safari.", "Spend 200 hours in Safari.", "MYTHIC", Measure.HOURS, 200L, false);
        add("hours_400", "Você ainda sabe o que é grama?", "Do You Even Know What Grass Is?", "Passe 400 horas no Safari.", "Spend 400 hours in Safari.", "DIVINE", Measure.HOURS, 400L, false);
        add("hours_1000", "Isto é água… use.", "This Is Water… Use It.", "Passe 1000 horas no Safari.", "Spend 1000 hours in Safari.", "SPECIAL", Measure.HOURS, 1000L, true);
        add("party_caught_1000", "Mão boa", "Catcher", "10.000 capturas.", "10,000 critter catches.", "RARE", Measure.CAUGHT, 10000L, false);
        add("party_caught_5000", "Mestre das armadilhas", "Trapper", "50.000 capturas.", "50,000 critter catches.", "EPIC", Measure.CAUGHT, 50000L, false);
        add("party_caught_10000", "Extermínio", "Exterminator", "100.000 capturas.", "100,000 critter catches.", "LEGENDARY", Measure.CAUGHT, 100000L, false);
        add("party_caught_25000", "Apocalipse das criaturas", "Critter Apocalypse", "250.000 capturas.", "250,000 critter catches.", "MYTHIC", Measure.CAUGHT, 250000L, false);
        add("party_caught_50000", "Evento de extinção", "Extinction Event", "500.000 capturas.", "500,000 critter catches.", "DIVINE", Measure.CAUGHT, 500000L, false);
        add("coins_100m", "Tubarão dos shards", "Shard Shark", "Chegue a 1B de rendimento.", "Reach 1B in profit.", "MYTHIC", Measure.COINS, 1000000000L, false);
        add("coins_1b", "Magnata dos shards", "Shard Tycoon", "Chegue a 10B de rendimento.", "Reach 10B in profit.", "DIVINE", Measure.COINS, 10000000000L, false);
        add("full_house", "Casa cheia", "Full House", "O grupo pega as 37 criaturas na mesma partida.", "Your party catches all 37 critters in one run.", "RARE", Measure.EVENT, 1L, false);
        add("speed_3", "Contra o relógio", "Speedrunner", "As 37 criaturas em menos de 2:30.", "All 37 critters in under 2:30.", "EPIC", Measure.EVENT, 1L, false);
        add("speed_230", "Any%", "Any%", "As 37 criaturas em menos de 2:00.", "All 37 critters in under 2:00.", "LEGENDARY", Measure.EVENT, 1L, false);
        add("speed_130", "G.O.A.T", "G.O.A.T", "As 37 criaturas em menos de 1:30.", "All 37 critters in under 1:30.", "MYTHIC", Measure.EVENT, 1L, false);
        add("ten_of_37", "Fazendo a sua parte", "Pulling Your Weight", "Pegue 20 criaturas diferentes sozinho em uma partida.", "Catch 20 unique critters yourself in a run.", "RARE", Measure.EVENT, 1L, false);
        add("contests_10", "Na disputa", "Contestant", "Complete 100 concursos da Miria.", "Complete 100 Miria's contests.", "EPIC", Measure.CONTESTS, 100L, false);
        add("contests_50", "Estoque de mel", "Honey Hoarder", "Complete 500 concursos da Miria.", "Complete 500 Miria's contests.", "LEGENDARY", Measure.CONTESTS, 500L, false);
        add("contests_100", "Xodó da Miria", "Miria's Favourite", "Complete 2000 concursos da Miria.", "Complete 2000 Miria's contests.", "MYTHIC", Measure.CONTESTS, 2000L, false);
        add("night_owl", "Coruja", "Night Owl", "Termine uma partida entre 3h e 5h da manhã.", "Finish a run between 3 and 5 in the morning.", "UNCOMMON", Measure.EVENT, 1L, false);
        add("dedication", "Dedicação", "Dedication", "75 partidas de mais de 2 minutos em um dia.", "75 runs over 2 minutes in one day.", "EPIC", Measure.DAILY, 75L, false);
        add("daily_150", "Sem vida²", "No Life²", "150 partidas de mais de 2 minutos em um dia.", "150 runs over 2 minutes in one day.", "LEGENDARY", Measure.DAILY, 150L, false);
        add("back_to_back", "Uma atrás da outra", "Back to Back", "Pegue brilhantes em duas partidas seguidas.", "Catch a sparkling two runs in a row.", "MYTHIC", Measure.EVENT, 1L, false);
        add("instant", "Sem espera", "Instant Gratification", "Uma brilhante até 5 partidas depois da anterior.", "A sparkling within 5 runs of your last catch.", "LEGENDARY", Measure.EVENT, 1L, false);
        add("cj_luck", "Sorte de CJ", "CJ Luck", "200 brilhantes repetidas sem nenhuma nova.", "200 duplicate sparklings without a new one.", "SPECIAL", Measure.SAME, 200L, true);
        add("dyes_3", "No estilo", "Dripped Out", "Ache 3 Emerald Dyes.", "Find 3 Emerald Dyes.", "MYTHIC", Measure.DYES, 3L, false);
        add("dyes_8", "Barra de corantes", "Dye Hotbar", "Ache 8 Emerald Dyes.", "Find 8 Emerald Dyes.", "DIVINE", Measure.DYES, 8L, false);
        add("dex_2", "Dupedex", "Dupedex", "2 de cada tipo de brilhante.", "2 of every sparkling type.", "DIVINE", Measure.SETS, 2L, false);
        add("dex_3", "Tripdex", "Tripdex", "3 de cada tipo de brilhante.", "3 of every sparkling type.", "DIVINE", Measure.SETS, 3L, false);
        add("dex_4", "Quaddex", "Quaddex", "4 de cada tipo de brilhante.", "4 of every sparkling type.", "DIVINE", Measure.SETS, 4L, false);
        add("dex_5", "Quindex", "Quindex", "5 de cada tipo de brilhante.", "5 of every sparkling type.", "DIVINE", Measure.SETS, 5L, false);
        add("dex_6", "Sexdex", "Sexdex", "6 de cada tipo de brilhante.", "6 of every sparkling type.", "DIVINE", Measure.SETS, 6L, false);
        add("dex_7", "Septdex", "Septdex", "7 de cada tipo de brilhante.", "7 of every sparkling type.", "DIVINE", Measure.SETS, 7L, false);
        add("dex_8", "Octodex", "Octodex", "8 de cada tipo de brilhante.", "8 of every sparkling type.", "DIVINE", Measure.SETS, 8L, false);
        add("dex_9", "Nuevadex", "Nuevadex", "9 de cada tipo de brilhante.", "9 of every sparkling type.", "DIVINE", Measure.SETS, 9L, false);
        add("dex_10", "Decadex", "Decadex", "10 de cada tipo de brilhante.", "10 of every sparkling type.", "DIVINE", Measure.SETS, 10L, false);
        add("safari_weight_500", "Peso leve", "Safari Rookie", "Chegue a 500 de Safari Weight.", "Reach 500 Safari Weight.", "RARE", Measure.WEIGHT, 500L, false);
        add("safari_weight_2500", "Peso médio", "Safari Regular", "Chegue a 2.500 de Safari Weight.", "Reach 2,500 Safari Weight.", "RARE", Measure.WEIGHT, 2500L, false);
        add("safari_weight_10000", "Veterania no Safari", "Safari Veteran", "Chegue a 10.000 de Safari Weight.", "Reach 10,000 Safari Weight.", "EPIC", Measure.WEIGHT, 10000L, false);
        add("safari_weight_25000", "Especialista em Safari", "Safari Expert", "Chegue a 25.000 de Safari Weight.", "Reach 25,000 Safari Weight.", "LEGENDARY", Measure.WEIGHT, 25000L, false);
        add("safari_weight_50000", "Maestria no Safari", "Safari Master", "Chegue a 50.000 de Safari Weight.", "Reach 50,000 Safari Weight.", "MYTHIC", Measure.WEIGHT, 50000L, false);
        add("safari_weight_100000", "Lenda do Safari", "Safari Legend", "Chegue a 100.000 de Safari Weight.", "Reach 100,000 Safari Weight.", "DIVINE", Measure.WEIGHT, 100000L, false);
        add("double_trouble", "Em dose dupla", "Double Trouble", "2 brilhantes da mesma criatura em uma partida.", "2 of the same sparkling critter in 1 run.", "SPECIAL", Measure.EVENT, 1L, true);
    }

    private SafariGoals() { }

    private static void add(String id, String pt, String en, String aboutPt, String aboutEn, String tier, Measure measure, long goal, boolean secret) {
        ALL.add(new Goal(id, pt, en, aboutPt, aboutEn, tier, measure, goal, secret));
    }

    public static List<Goal> all() { return List.copyOf(ALL); }

    /** @param stats o perfil, ou nulo enquanto não se sabe: ele também conta o que veio antes do mod */
    public static long progress(Goal g, Book b, SafariStats stats) {
        Totals t = b.totals;
        Set<String> found = stats == null ? Set.of() : stats.found();
        return switch (g.measure) {
            case EVENT -> b.goals.containsKey(g.id) ? 1 : 0;
            case RUNS -> Math.max(t.runs, stats == null ? 0 : stats.runs());
            case HOURS -> t.time / 3_600_000;
            case CAUGHT -> Math.max(t.caught, stats == null ? 0 : stats.caught());
            case COINS -> (long) t.coins;
            case MINE -> t.mine;
            case TYPES -> found.size();
            case DRY -> t.driest;
            case NO_MACAW -> t.noMacawMost;
            case CONTESTS -> t.contests;
            case SAME -> t.sameMost;
            case SETS -> SafariBook.sets(b, found);
            case DYES -> t.dyes;
            case DAILY -> t.dayMost;
            case WEIGHT -> stats == null ? 0 : (long) Math.max(0, stats.weight());
        };
    }

    /** O que esta partida abriu, mesmo antes de acabar. */
    public static Set<String> events(Run r, String me, ZoneId zone) {
        Set<String> got = new HashSet<>();
        if (r.sparklings.size() >= 2) got.add("party_double");
        if (r.sparklings.size() >= 3) got.add("party_triple");
        if (r.mine >= 1) got.add("first_sparkle");
        if (r.mine >= 3) got.add("own_triple");
        if (r.macaws() >= 4) got.add("macaw_3");
        if (r.macaws() >= 6) got.add("macaw_4");
        if (r.macaws() >= 8) got.add("macaw_8");
        if (r.own.size() >= 20) got.add("ten_of_37");
        Map<String, Integer> same = new HashMap<>();
        for (String s : r.sparklings) {
            String[] p = s.split(":", 2);
            if (p.length < 2 || !p[0].equalsIgnoreCase(me)) continue;
            if (same.merge(p[1], 1, Integer::sum) >= 2) got.add("double_trouble");
            if (Set.of("Macaw", "Wumpa", "Doomspiral").contains(p[1])) got.add("legendary_sparkle");
            if (p[1].equals("Gemzie")) got.add("gemzie_sparkle");
        }
        if (r.all.size() >= SafariList.all().size() && r.full > 0) {
            got.add("full_house");
            if (r.full < 150_000) got.add("speed_3");
            if (r.full < 120_000) got.add("speed_230");
            if (r.full < 90_000) got.add("speed_130");
        }
        if (r.time > 0) {
            int hour = Instant.ofEpochMilli(r.start + r.time).atZone(zone).getHour();
            if (hour == 3 || hour == 4) got.add("night_owl");
        }
        return got;
    }

    /** Abre o que já foi alcançado. @param events o que {@link #events} disse @return só as novas, na ordem da lista */
    public static List<Goal> open(Book b, SafariStats stats, Set<String> events, long now) {
        Set<String> got = new HashSet<>(events);
        if (b.totals.mine > 0) got.add("first_sparkle");
        if (b.totals.soon) got.add("instant");
        if (b.totals.twice) got.add("back_to_back");
        if (stats != null) for (Biome x : Biome.values()) if (x.critters().stream().allMatch(c -> stats.found().contains(c.name()))) got.add("set_" + x.name().toLowerCase(Locale.ROOT));
        List<Goal> fresh = new ArrayList<>();
        for (Goal g : ALL) {
            if (b.goals.containsKey(g.id) || !(g.measure == Measure.EVENT ? got.contains(g.id) : progress(g, b, stats) >= g.goal)) continue;
            b.goals.put(g.id, now);
            fresh.add(g);
        }
        return fresh;
    }
}
