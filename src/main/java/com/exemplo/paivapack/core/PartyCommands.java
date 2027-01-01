package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Os pedidos que alguém do grupo escreve com "!", e quem é o líder. */
public final class PartyCommands {
    /** @param arg o que veio depois do pedido, ou vazio */
    public record Ask(String who, String what, String arg) { }

    /** @param command o que o botão manda, sem a barra; nulo quando só cabe avisar */
    public record Answer(String button, String command) { }

    private static final String NAME = "(?:\\[[^]]+] )?(\\w{1,16})";
    private static final Pattern ASK = Pattern.compile("Party > " + NAME + "(?: \\S{1,3})?: !(\\w+)(?: (\\S+))?\\s*");
    private static final List<Pattern> LEADER = List.of(Pattern.compile("The party was transferred to " + NAME + " (?:by|because) .+"),
            Pattern.compile("You have joined " + NAME + "'s? party!"), Pattern.compile("Party Leader: " + NAME + ".*"),
            Pattern.compile(".+ has promoted " + NAME + " to Party Leader"));
    private static final Pattern OVER = Pattern.compile(NAME + " has disbanded the party!|You left the party\\.|You have been kicked from the party by .+"
            + "|The party was disbanded because .+|You are not (?:currently )?in a party.*");
    private static final String[] FLOORS = {"ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN"};
    private static final String[] TIERS = {"NORMAL", "HOT", "BURNING", "FIERY", "INFERNAL"};
    public static final String ALL = "!warp !pt !allinv !inv !promote !demote !kick !f0-7 !m1-7 !t1-5 !coords !ping !tps !fps !area !item !time !pesca !raras !cf !dice !8ball !dt";

    private static final Pattern INSIDE = Pattern.compile("Party > .+|Party Members \\(\\d+\\)|" + NAME + " joined the party\\.|You'll be partying with: .+|Party Finder > " + NAME + " joined the .+");

    private static final Pattern JOINED = Pattern.compile(NAME + " joined the party\\.");
    private static final Pattern HOST = Pattern.compile("You have joined " + NAME + "'s? party!");
    private static final Pattern FOUND = Pattern.compile("Party Finder > " + NAME + " joined the .+");
    /** Só o líder põe o grupo na lista. */
    private static final Pattern MINE = Pattern.compile("Party Finder > Your party has been queued .+");
    private static final Pattern NOT_MINE = Pattern.compile("You are not this party's leader!|You are not the party leader.*|(?:Only the|You must be the) party leader .+");

    private String leader;
    private boolean inside;
    /** O servidor já disse que não há grupo. */
    private boolean none;
    /** Se sou o líder, quando o nome dele não apareceu; nulo se nada disse ainda. */
    private Boolean mine;
    /** Quem o mod viu entrar por convite, em letras minúsculas. Só estes mandam no grupo. */
    private final Set<String> invited = new HashSet<>();
    /** Quem veio do Party Finder: nunca conta como convidado. */
    private final Set<String> found = new HashSet<>();

    /** Aprende pelo chat quem é o líder. */
    public void message(String text) {
        String line = text.strip();
        remember(FOUND, line, found);
        remember(JOINED, line, invited);
        remember(HOST, line, invited);
        if (OVER.matcher(line).matches()) {
            leader = null;
            mine = null;
            inside = false;
            none = true;
            invited.clear();
            found.clear();
        } else if (NOT_MINE.matcher(line).matches()) {
            leader = null;
            mine = false;
        } else if (MINE.matcher(line).matches() || !inside && JOINED.matcher(line).matches()) {
            leader = null;
            mine = true; // alguém entrou quando eu estava sozinho: o grupo é meu
            inside = true;
        } else if (INSIDE.matcher(line).matches()) inside = true;
        for (Pattern p : LEADER) {
            Matcher m = p.matcher(line);
            if (!m.matches()) continue;
            leader = m.group(1);
            mine = null;
            inside = true;
        }
    }

    /** O grupo acabou para mim. */
    static boolean over(String line) { return OVER.matcher(line).matches(); }

    /** O chat já mostrou que há um grupo, e ele não acabou. */
    public boolean inParty() { return inside; }

    /** Com certeza não há grupo. Ao abrir o jogo ainda não se sabe. */
    public boolean outside() { return none && !inside; }

    /** Enquanto não se sabe quem é o líder, vale perguntar. */
    public boolean mayLead(String me) { return leader == null ? mine == null || mine : leader.equalsIgnoreCase(me); }

    private static void remember(Pattern pattern, String line, Set<String> to) {
        Matcher m = pattern.matcher(line);
        if (m.matches()) to.add(m.group(1).toLowerCase(Locale.ROOT));
    }

    /** O mod não viu esta pessoa entrar por convite; ou fui eu que entrei em um grupo de desconhecidos. */
    public boolean stranger(String who, String me) {
        String name = who.toLowerCase(Locale.ROOT);
        return !invited.contains(name) || found.contains(name) || found.contains(me.toLowerCase(Locale.ROOT));
    }

    /** Com certeza sou o líder. */
    public boolean leads(String me) { return leader == null ? mine != null && mine : leader.equalsIgnoreCase(me); }

    /** Se este comando pode sair sem ninguém clicar: o que é do líder, só quando é certo que sou eu. */
    public static boolean alone(String command, boolean leads) { return leads || command.startsWith("pc ") || command.startsWith("p invite "); }

    /** Quem pede sem parar não faz o jogo escrever sem parar. */
    public static final class Pace {
        private static final long GAP = 1000;
        private static final long SPAN = 30_000;
        private final int most;
        private final Deque<Long> ran = new ArrayDeque<>();

        public Pace() { this(8); }

        /** @param most quantas vezes a cada meio minuto */
        public Pace(int most) { this.most = most; }

        public boolean take(long now) {
            while (!ran.isEmpty() && now - ran.peekFirst() >= SPAN) ran.pollFirst();
            if (ran.size() >= most || !ran.isEmpty() && now - ran.peekLast() < GAP) return false;
            ran.addLast(now);
            return true;
        }
    }

    public static Ask read(String message) {
        Matcher m = ASK.matcher(message.strip());
        return m.matches() ? new Ask(m.group(1), m.group(2).toLowerCase(Locale.ROOT), m.group(3) == null ? "" : m.group(3)) : null;
    }

    /**
     * O que responder a um pedido, ou nulo se não é um pedido conhecido ou não é comigo.
     *
     * @param facts o que só o jogo sabe: coords, ping, tps, fps, area, item, time e sorte; nulo se não há
     */
    public static Answer answer(Ask ask, String me, boolean leader, UnaryOperator<String> facts) {
        boolean mine = ask.who.equalsIgnoreCase(me);
        String target = ask.arg.matches("\\w{1,16}") ? ask.arg : "";
        String someone = target.isEmpty() ? ask.who : target;
        Answer lead = switch (ask.what) {
            case "warp", "w" -> new Answer(t("[Levar o grupo]", "[Warp the party]"), "p warp");
            case "pt", "ptme", "transfer" -> new Answer(t("[Passar para ", "[Transfer to ") + someone + "]", "p transfer " + someone);
            case "allinv", "allinvite", "ai" -> new Answer(t("[Todos convidam]", "[All invite]"), "p settings allinvite");
            case "promote" -> new Answer(t("[Promover ", "[Promote ") + someone + "]", "p promote " + someone);
            case "demote" -> new Answer(t("[Rebaixar ", "[Demote ") + someone + "]", "p demote " + someone);
            case "kick" -> target.isEmpty() || target.equalsIgnoreCase(me) ? null : new Answer(t("[Expulsar ", "[Kick ") + target + "]", "p kick " + target);
            default -> instance(ask.what);
        };
        // O líder também pode escrever "/pc !f7"; o resto do que eu pergunto é para os outros
        if (lead != null) return leader && !(mine && someone.equalsIgnoreCase(me) && lead.command().endsWith(" " + someone)) ? lead : null;
        if (mine) return null;
        String fact = switch (ask.what) {
            case "coords", "cords", "c", "xyz" -> "coords";
            case "ping", "tps", "fps" -> ask.what;
            case "area", "loc", "location" -> "area";
            case "item", "holding" -> "item";
            case "time", "hora" -> "time";
            case "cf", "coinflip" -> "cf";
            case "dice", "dado" -> "dice";
            case "8ball" -> "8ball";
            case "safari", "tickets", "weight", "dry", "dyes", "profit", "pb" -> ask.what;
            case "ticket" -> "tickets";
            case "raras", "rares", "rare" -> "rares";
            case "pesca", "fishing" -> "fishing";
            case "since", "seca" -> "dry";
            case "dye" -> "dyes";
            case "lucro" -> "profit";
            case "m", "missing", "falta" -> "missing";
            default -> null;
        };
        if (fact != null) {
            // "!coords Ana" é só para a Ana
            if (!target.isEmpty() && !target.equalsIgnoreCase(me) && fact.equals("coords")) return null;
            String text = facts.apply(fact.equals("rares") && !ask.arg.isEmpty() ? "rares " + ask.arg : fact);
            return text == null || text.isBlank() ? null : new Answer(t("[Responder]", "[Answer]"), Brand.party(text));
        }
        return switch (ask.what) {
            case "inv", "invite" -> target.isEmpty() ? null : new Answer(t("[Convidar ", "[Invite ") + target + "]", "p invite " + target);
            case "help", "h", "cmds", "ajuda" -> new Answer(t("[Mandar a lista]", "[Send the list]"), Brand.party(ALL.substring(1)));
            case "dt", "downtime", "pausa" -> new Answer(t("quer uma pausa", "needs a break"), null);
            default -> null;
        };
    }

    /** Muda quem está no grupo ou quem manda nele: a tecla pede um segundo aperto. */
    public static boolean careful(String command) { return command.matches("p (?:(?:kick|transfer|promote|demote|invite) .+|settings allinvite)"); }

    private static Answer instance(String what) {
        if (what.equals("f0")) return new Answer(t("[Entrar na Entrada]", "[Join the Entrance]"), "joininstance CATACOMBS_ENTRANCE");
        if (!what.matches("[fm][1-7]|t[1-5]")) return null;
        int n = what.charAt(1) - '1';
        String where = switch (what.charAt(0)) {
            case 'f' -> "CATACOMBS_FLOOR_" + FLOORS[n];
            case 'm' -> "MASTER_CATACOMBS_FLOOR_" + FLOORS[n];
            default -> "KUUDRA_" + TIERS[n];
        };
        return new Answer(t("[Entrar na ", "[Join ") + what.toUpperCase(Locale.ROOT) + "]", "joininstance " + where);
    }
}
