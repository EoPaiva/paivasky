package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Commands.Command;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Todas as telas do mod, por assunto. Cada uma abre pelo próprio comando, então a lista e o que você mais usa são os mesmos do /comandos. */
public final class Hub {
    public enum Group { DUNGEON, MONEY, MINE, FARM, DAY, MOMENTS, LOOK }

    /** @param pt o nome curto; o que ela mostra vem do comando */
    public record Door(Group group, Command command, String pt, String en) {
        public String name() { return t(pt, en); }
    }

    private static final List<Door> ALL = new ArrayList<>();

    static {
        Group g = Group.DUNGEON;
        add(g, "corrida", "Última corrida", "Last run");
        add(g, "runs", "Histórico de runs", "Run history");
        add(g, "treinador", "Treinador", "Coach");
        add(g, "replay", "Replay", "Replay");
        add(g, "salas", "Salas e rotas", "Rooms and routes");
        add(g, "baus", "Lucro dos baús", "Chest profit");
        add(g, "treino", "Treino de terminais", "Terminal training");
        add(g, "gente", "Jogadores", "Players");
        add(g, "carry", "Carry", "Carry");
        add(g, "morte", "Última morte", "Last death");

        g = Group.MONEY;
        add(g, "flip", "Flips do Bazar", "Bazaar flips");
        add(g, "procurar", "Busca do Bazar e da AH", "Bazaar and AH search");
        add(g, "itens", "Itens e preços", "Items and prices");
        add(g, "metas", "Metas", "Goals");
        add(g, "extrato", "Extrato", "Coin ledger");
        add(g, "montar", "Montar item", "Craft an item");
        add(g, "upgrade", "Melhorias", "Upgrades");
        add(g, "drops", "Drops raros", "Rare drops");
        add(g, "guardado", "Itens guardados", "Stored items");
        add(g, "novidades", "Novidades", "What's new");

        g = Group.MINE;
        add(g, "lucro", "Lucro da mineração", "Mining profit");
        add(g, "planohotm", "Plano de HOTM", "HOTM plan");
        add(g, "mineshaft", "Mineshaft", "Mineshaft");
        add(g, "tuneis", "Glacite Tunnels", "Glacite Tunnels");
        add(g, "hollows", "Crystal Hollows", "Crystal Hollows");
        add(g, "minas", "Eventos das minas", "Mining events");

        g = Group.FARM;
        add(g, "visitantes", "Visitantes", "Visitors");
        add(g, "compostagem", "Composter", "Composter");
        add(g, "concurso", "Concurso do Jacob", "Jacob's contest");
        add(g, "pesca", "Pesca", "Fishing");
        add(g, "safari historico", "Safari", "Safari");
        add(g, "safari marcas", "Marcas do Safari", "Safari marks");
        add(g, "orcamento", "Orçamento de shards", "Shard budget");
        add(g, "fusao", "Fusão de shards", "Shard fusion");
        add(g, "ia", "Assistente", "Assistant");

        g = Group.DAY;
        add(g, "hoje", "Hoje", "Today");
        add(g, "mes", "Seu mês", "Your month");
        add(g, "proximo", "Próximo passo", "Next step");
        add(g, "comparar", "Comparar", "Compare");
        add(g, "pronto", "Dá para passar?", "Can I beat it?");
        add(g, "tempos", "Tempos", "Clocks");
        add(g, "prefeito", "Prefeito", "Mayor");
        add(g, "viagem", "Viagem", "Travel");
        add(g, "pv", "Seu perfil", "Your profile");
        add(g, "personalizar", "Personalizar itens", "Customize items");

        g = Group.MOMENTS;
        add(g, "azar", "Sorte e azar", "Luck and droughts");
        add(g, "mesa", "Seca da mesa", "Table drought");
        add(g, "destaques", "Destaques", "Highlights");
        add(g, "comunidade", "Discord do PaivaSky", "PaivaSky Discord");

        g = Group.LOOK;
        add(g, "ps", "Opções", "Options");
        add(g, "teclas", "Teclas de comando", "Command keys");
        add(g, "comandos", "Comandos", "Commands");
        add(g, "paineis", "Painéis", "Panels");
        add(g, "mapa", "Mapa da dungeon", "Dungeon map");
        add(g, "marcas", "Cores e linhas", "Colors and lines");
        add(g, "sons", "Sons", "Sounds");
        add(g, "mao", "Mão e câmera", "Hand and camera");
        add(g, "f3", "F3", "F3");
        add(g, "configuracao", "Importar e exportar", "Import and export");
    }

    private final Commands commands;

    public Hub(Commands commands) { this.commands = commands; }

    private static void add(Group g, String line, String pt, String en) { ALL.add(new Door(g, Commands.find(line), pt, en)); }

    public static List<Door> all() { return List.copyOf(ALL); }

    public static List<Door> of(Group g) { return ALL.stream().filter(d -> d.group == g).toList(); }

    public static String name(Group g) {
        return switch (g) {
            case DUNGEON -> "Dungeon";
            case MONEY -> t("Dinheiro e itens", "Money and items");
            case MINE -> t("Mineração", "Mining");
            case FARM -> t("Garden, pesca e caça", "Garden, fishing and hunting");
            case DAY -> t("Dia a dia", "Day to day");
            case MOMENTS -> t("Momentos", "Moments");
            case LOOK -> t("Ajustes", "Settings");
        };
    }

    public void used(Door door) { commands.used(door.command); }

    /** As que você mais abre, da mais aberta para a menos. */
    public List<Door> favorites(int most) {
        return ALL.stream().filter(d -> commands.times(d.command) > 0).sorted(Comparator.comparing((Door d) -> -commands.times(d.command))).limit(most).toList();
    }

    /** Procura no nome, no comando e no que ela mostra. Quem começa com o que foi digitado vem primeiro. */
    public List<Door> search(String query) {
        String typed = Search.simple(query.strip().replaceFirst("^/", ""));
        if (typed.isEmpty()) return List.of();
        return ALL.stream().filter(d -> Search.matches(d.pt + " " + d.en + " " + d.command.line() + " " + d.command.also() + " " + d.command.pt() + " " + d.command.en(), typed))
                .sorted(Comparator.comparing((Door d) -> rank(d, typed)).thenComparing(d -> -commands.times(d.command))).toList();
    }

    private static int rank(Door d, String typed) {
        if (d.command.line().equals(typed) || List.of(d.command.also().split(" ")).contains(typed)) return 0;
        if (Search.simple(d.name()).startsWith(typed)) return 1;
        return Search.matches(d.pt + " " + d.en, typed) ? 2 : 3;
    }
}
