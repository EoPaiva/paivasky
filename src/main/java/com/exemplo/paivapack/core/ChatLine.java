package com.exemplo.paivapack.core;

import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O que uma mensagem é: de que canal, quem falou e onde o texto começa. As posições são da mensagem sem cores.
 *
 * @param mine uma mensagem privada que você mandou
 * @param from o começo do nome, ou -1 se ninguém falou @param to o fim do nome @param body onde começa o que foi dito
 */
public record ChatLine(Channel channel, String name, boolean mine, int from, int to, int body) {
    public enum Channel { PUBLIC, PARTY, GUILD, COOP, PRIVATE, DROP, NPC, SYSTEM }

    private static final Pattern SAID = Pattern.compile("(?:(Party|P|Guild|G|Officer|O|Co-op) > |(From|To) )?((?:\\[\\d{1,3}] )?(?:[^\\w\\s\\[]{1,2} )?(?:\\[[A-Z+]+] )?)(\\w{2,16})(?: \\[[^]]{1,14}])?(?: [^\\w\\s:]{1,2})?: (.+)", Pattern.DOTALL);
    private static final Pattern NPC = Pattern.compile("\\[(?:NPC|BOSS|STATUE|CROWD|MOB)] ([^:]{2,40}): (.+)", Pattern.DOTALL);
    private static final Pattern RULE = Pattern.compile("[\\s\\-=_▬─━]*[\\-=_▬─━]{8,}[\\s\\-=_▬─━]*");

    /** @param known se há um jogador com esse nome por perto: sem canal, rank nem nível, "Fulano: oi" pode ser só um aviso do jogo */
    public static ChatLine read(String text, Predicate<String> known) {
        int skip = text.length() - text.stripLeading().length();
        String rest = text.substring(skip);
        Matcher m = NPC.matcher(rest);
        if (m.matches()) return new ChatLine(Channel.NPC, m.group(1), false, skip + m.start(1), skip + m.end(1), skip + m.start(2));
        m = SAID.matcher(rest);
        if (m.matches() && (m.group(1) != null || m.group(2) != null || !m.group(3).isEmpty() || known.test(m.group(4)))) {
            Channel channel = m.group(2) != null ? Channel.PRIVATE : m.group(1) == null ? Channel.PUBLIC : switch (m.group(1).charAt(0)) {
                case 'P' -> Channel.PARTY;
                case 'C' -> Channel.COOP;
                default -> Channel.GUILD;
            };
            return new ChatLine(channel, m.group(4), "To".equals(m.group(2)), skip + m.start(4), skip + m.end(4), skip + m.start(5));
        }
        return new ChatLine(ChatText.loot(rest) != null ? Channel.DROP : Channel.SYSTEM, "", false, -1, -1, skip);
    }

    public boolean said() { return from >= 0; }

    public boolean player() { return said() && channel != Channel.NPC; }

    /** As duas saem juntas, com o nome uma vez só. */
    public boolean follows(ChatLine before) {
        return said() && channel == before.channel && mine == before.mine && name.equals(before.name);
    }

    /** O começo do comando que manda para esse canal, ou vazio para o chat normal. */
    public static String command(Channel channel, String partner) {
        return switch (channel) {
            case PARTY -> "pc ";
            case GUILD -> "gc ";
            case COOP -> "cc ";
            case PRIVATE -> partner == null || partner.isEmpty() ? "" : "msg " + partner + " ";
            default -> "";
        };
    }

    /** Uma linha só de traços, que na tela vira um risco. */
    public static boolean rule(String text) { return RULE.matcher(text).matches(); }

    /**
     * O jogo centraliza com espaços, contando a largura da letra dele.
     *
     * @param lead a largura dos espaços do começo @param width a do texto @param room a do chat do jogo
     */
    public static boolean centered(double lead, double width, double room) { return lead >= 12 && Math.abs(lead - (room - width) / 2) <= 14; }

    /** Se alguém falou o seu nome, como palavra inteira. */
    public boolean mentions(String text, String self) {
        return player() && !mine && !name.equals(self) && Pattern.compile("\\b" + Pattern.quote(self) + "\\b", Pattern.CASE_INSENSITIVE).matcher(text.substring(body)).find();
    }
}
