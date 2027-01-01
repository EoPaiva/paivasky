package com.exemplo.paivapack.core;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** De que assunto é cada mensagem do chat, para o jogador escolher o que esconder. */
public final class ChatRules {
    public enum Topic { COMBAT, AUTOPET, ADS, BUFFS, COOP }

    private static final String NAME = "(?:\\[\\d{1,3}] )?(?:\\S )?(?:\\[[A-Z+]+] )?\\w{2,16}";
    private static final String NUMBER = "[\\d,.]+";
    private static final List<Pattern> COMBAT = all(
            "Your .+ hit " + NUMBER + " enem(?:y|ies) for " + NUMBER + " damage\\.", "There are blocks in the way!",
            "This ability is on cooldown for " + NUMBER + "s\\.", "No more charges, next one in " + NUMBER + "s!",
            "You healed yourself for " + NUMBER + " health!", "\\w{2,16} healed you for " + NUMBER + " health!");
    private static final Pattern AUTOPET = Pattern.compile("Autopet equipped your .+! VIEW RULE");
    private static final List<Pattern> BUFFS = all(
            "New day! Your (?:Sky Mall|Lottery) buff changed!", "New buff: .+",
            "You can disable this messaging by toggling (?:Sky Mall|Lottery) in your /hot[mf]!", ".+ DROP! .*Dicer .+");
    private static final Pattern COOP = Pattern.compile("Co-op > .+");
    private static final Pattern PUBLIC = Pattern.compile(NAME + ": (.+)");
    private static final Pattern SHOW = Pattern.compile(NAME + " (?:is holding|is wearing|is friends with a|has) \\[.+]");
    private static final List<Pattern> AD = List.of(
            Pattern.compile("^(?:i(?:m|'m| am)? |(?:is )?any(?: ?one|1) )?(?:buy|sell|lowball|trad)(?:e|ing)?(?:\\W|$)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\W(?:on|in|check|at) my (?:ah|bin)(?:\\W|$)", Pattern.CASE_INSENSITIVE), Pattern.compile("(.)\\1{7,}"));

    private static final Pattern SAID = Pattern.compile("(?:From |Party > )?" + NAME + ": (.+)");
    /** Frases de golpes conhecidos. Todas precisam ser raras em conversa normal. */
    private static final List<Pattern> SCAMS = List.of("discord\\.gg", "(?:link|verify) (?:your|ur) (?:account|acc|minecraft|mc)",
            "free (?:rank|coins|skins?|mvp|carry)", "doubl(?:e|ing) (?:your |ur )?(?:coins|money)", "(?:quitting|leaving).{0,25}(?:giving|giveaway|visit)",
            "(?:lend|borrow).{0,25}(?:hyperion|terminator|necron|armor|sword|coins|mil)", "(?:coins?|items?) first").stream()
            .map(p -> Pattern.compile(p, Pattern.CASE_INSENSITIVE)).toList();

    private static final Pattern MATH = Pattern.compile("QUICK MATHS! Solve: (.+)");
    private static final Pattern SPEAK = Pattern.compile("\\[FEAR] Public Speaking Demon: (?:Speak|Say something interesting) .*!");

    private ChatRules() { }

    private static List<Pattern> all(String... patterns) { return java.util.Arrays.stream(patterns).map(Pattern::compile).toList(); }

    private static boolean any(List<Pattern> patterns, String text) { return patterns.stream().anyMatch(p -> p.matcher(text).matches()); }

    public static boolean about(Topic topic, String message) {
        String text = message.strip();
        return switch (topic) {
            case COMBAT -> any(COMBAT, text);
            case AUTOPET -> AUTOPET.matcher(text).matches();
            case BUFFS -> any(BUFFS, text);
            case COOP -> COOP.matcher(text).matches();
            case ADS -> {
                if (SHOW.matcher(text).matches()) yield true;
                Matcher m = PUBLIC.matcher(text);
                yield m.matches() && AD.stream().anyMatch(p -> p.matcher(m.group(1)).find());
            }
        };
    }

    /** Só mensagens de outros jogadores; as do servidor nunca entram. */
    public static boolean scam(String message, String self) {
        Matcher m = SAID.matcher(message.strip());
        if (!m.matches() || message.contains(self + ":")) return false;
        return SCAMS.stream().anyMatch(p -> p.matcher(m.group(1)).find());
    }

    /** O primeiro da lista que aparece no texto, ou nulo. Maiúscula não faz diferença. */
    public static Alias find(List<Alias> list, String message) {
        if (list.isEmpty()) return null;
        String text = message.toLowerCase(Locale.ROOT);
        for (Alias a : list) if (!a.name.isBlank() && text.contains(a.name.strip().toLowerCase(Locale.ROOT))) return a;
        return null;
    }

    public static String swap(List<Alias> words, String text) {
        for (Alias w : words) if (!w.name.isBlank() && text.contains(w.name)) text = text.replace(w.name, paint(w.command));
        return text;
    }

    /** "&6Nome" sai dourado. Depois da palavra, a cor volta a ser a da mensagem. */
    private static String paint(String word) {
        String painted = word.replaceAll("&([0-9a-fk-or])", "§$1");
        return painted.equals(word) ? word : painted + "§r";
    }

    /** A resposta da conta que o Great Spook pergunta, ou nulo. */
    public static String math(String message) {
        Matcher m = MATH.matcher(message.strip());
        if (!m.matches()) return null;
        double answer = Calculator.solve(m.group(1));
        return Double.isFinite(answer) ? "" + Math.round(answer) : null;
    }

    public static boolean speak(String message) { return SPEAK.matcher(message.strip()).matches(); }
}
