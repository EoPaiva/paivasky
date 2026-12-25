package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Quem está no grupo, pelo que o chat já mostrou. Quem ainda não apareceu nele só entra na lista com o {@code /pl}. */
public final class PartyRoster {
    public enum Role { LEADER, MODERATOR, MEMBER, INVITED }

    public record Member(String name, Role role, boolean online) { }

    private static final String NAME = "(?:\\[[^]]+] )?(\\w{1,16})";
    /** Um convite do Hypixel vale um minuto. */
    private static final long WAITS = 60_000;
    private static final Pattern COUNT = Pattern.compile("Party Members \\((\\d+)\\)");
    private static final Pattern LIST = Pattern.compile("Party (Leader|Moderators|Members): (.+)");
    private static final Pattern IN_LIST = Pattern.compile(NAME + "(?: [●•])?");
    private static final Pattern JOINED = Pattern.compile(NAME + " joined the party\\.|Party Finder > " + NAME + " joined the .+");
    private static final Pattern MET = Pattern.compile("You have joined " + NAME + "'s? party!");
    private static final Pattern WITH = Pattern.compile("You'll be partying with: (.+)");
    private static final Pattern LEFT = Pattern.compile(NAME + " has left the party\\.|" + NAME + " has been removed from the party\\.|" + NAME
            + " was removed from your party because they disconnected\\.?|Kicked " + NAME + " because they were offline\\.|The party was transferred to .+ because " + NAME + " left");
    private static final Pattern LEADS = Pattern.compile("The party was transferred to " + NAME + " (?:by|because) .+|.+ has promoted " + NAME + " to Party Leader");
    private static final Pattern RANK = Pattern.compile(".+ has (?:promoted|demoted) " + NAME + " to Party (Moderator|Member)");
    private static final Pattern GONE = Pattern.compile("(?:The party leader, )?" + NAME + " has disconnected, they have .+");
    private static final Pattern BACK = Pattern.compile("(?:The party leader )?" + NAME + " has rejoined\\.?(?: .+)?");
    private static final Pattern INVITE = Pattern.compile(".+ invited " + NAME + " to the party!.*");
    private static final Pattern EXPIRED = Pattern.compile("The party invite to " + NAME + " has expired\\.?");
    private static final Pattern SPOKE = Pattern.compile("Party > " + NAME + "(?: \\S{1,3})?: .+");

    private final Map<String, Member> all = new LinkedHashMap<>();
    private final Map<String, Long> invited = new LinkedHashMap<>();

    /** @param me o nome do jogador: o servidor não o cita quando é ele quem entra ou convida */
    public void message(String text, String me, long now) {
        for (String line : text.split("\n")) read(line.strip(), me, now);
    }

    private void read(String line, String me, long now) {
        if (PartyCommands.over(line)) {
            clear();
            return;
        }
        Matcher m = COUNT.matcher(line);
        if (m.matches()) {
            all.clear(); // a lista inteira vem logo abaixo
            return;
        }
        if ((m = LIST.matcher(line)).matches()) {
            Role role = switch (m.group(1)) {
                case "Leader" -> Role.LEADER;
                case "Moderators" -> Role.MODERATOR;
                default -> Role.MEMBER;
            };
            for (Matcher each = IN_LIST.matcher(m.group(2)); each.find();) put(each.group(1), role, true);
        } else if ((m = JOINED.matcher(line)).matches()) {
            if (all.isEmpty()) put(me, Role.LEADER, true); // entrou alguém com o jogador sozinho: o grupo é dele
            put(name(m), Role.MEMBER, true);
        } else if ((m = MET.matcher(line)).matches()) {
            all.clear();
            put(m.group(1), Role.LEADER, true);
            put(me, Role.MEMBER, true);
        } else if ((m = WITH.matcher(line)).matches()) {
            for (Matcher each = IN_LIST.matcher(m.group(1)); each.find();) put(each.group(1), Role.MEMBER, true);
        } else if ((m = GONE.matcher(line)).matches()) online(m.group(1), false);
        else if ((m = BACK.matcher(line)).matches()) online(m.group(1), true);
        else if ((m = INVITE.matcher(line)).matches()) invited.put(m.group(1), now);
        else if ((m = EXPIRED.matcher(line)).matches()) invited.remove(m.group(1));
        else if ((m = SPOKE.matcher(line)).matches()) {
            if (!all.containsKey(key(m.group(1)))) put(m.group(1), Role.MEMBER, true);
        } else {
            if ((m = LEADS.matcher(line)).matches()) leader(name(m));
            else if ((m = RANK.matcher(line)).matches()) put(m.group(1), m.group(2).equals("Moderator") ? Role.MODERATOR : Role.MEMBER, true);
            if ((m = LEFT.matcher(line)).matches()) all.remove(key(name(m))); // a mesma linha pode dizer quem assume e quem saiu
        }
    }

    private static String key(String name) { return name.toLowerCase(Locale.ROOT); }

    private static String name(Matcher m) {
        for (int i = 1; i <= m.groupCount(); i++) if (m.group(i) != null) return m.group(i);
        return "";
    }

    private void put(String name, Role role, boolean online) {
        all.put(key(name), new Member(name, role, online));
        invited.remove(name);
    }

    private void online(String name, boolean online) {
        all.computeIfPresent(key(name), (k, was) -> new Member(was.name, was.role, online));
    }

    private void leader(String name) {
        all.replaceAll((k, was) -> was.role == Role.LEADER ? new Member(was.name, Role.MODERATOR, was.online) : was);
        put(name, Role.LEADER, true);
    }

    public void clear() {
        all.clear();
        invited.clear();
    }

    /** O líder primeiro; os convites que ainda valem, no fim. */
    public List<Member> list(long now) {
        invited.values().removeIf(at -> now - at >= WAITS);
        List<Member> people = new ArrayList<>(all.values());
        people.sort(Comparator.comparing(Member::role));
        invited.keySet().forEach(name -> people.add(new Member(name, Role.INVITED, false)));
        return people;
    }

    public int size() { return all.size(); }
}
