package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Quanto falta para cada habilidade voltar. */
public final class Cooldowns {
    public record Ability(String name, double seconds) { }

    private record Timer(long end, double total) { }

    private static final Pattern NAME = Pattern.compile("Ability: (.+?)(?:\\s{2,}.*| (?:HOLD|SNEAK|RIGHT|LEFT)\\b.*)?$");
    private static final Pattern TIME = Pattern.compile("Cooldown: (?:(\\d+)m)? ?(?:([\\d.]+)s)?");
    private static final Pattern USED = Pattern.compile("-[\\d,.]+ Mana \\((.+?)\\)");
    private static final Pattern WAIT = Pattern.compile("This ability is on cooldown for (\\d+)s\\.");

    private final Map<String, Timer> timers = new HashMap<>();
    private String shown;

    public static List<Ability> abilities(List<String> lore) {
        List<Ability> found = new ArrayList<>();
        String name = null;
        for (String line : lore) {
            Matcher ability = NAME.matcher(line);
            if (ability.find()) name = ability.group(1);
            Matcher time = TIME.matcher(line.strip());
            if (name == null || !time.matches()) continue;
            double seconds = (time.group(1) == null ? 0 : Digits.whole(time.group(1)) * 60)
                    + (time.group(2) == null ? 0 : Digits.real(time.group(2)));
            if (seconds > 0) found.add(new Ability(name, seconds));
            name = null;
        }
        return found;
    }

    /** A habilidade que o texto acima da hotbar diz que foi usada. */
    public static String used(String actionBar) {
        Matcher m = USED.matcher(actionBar);
        return m.find() ? m.group(1) : null;
    }

    /** Segundos que o servidor diz que faltam, ou -1. */
    public static int wait(String chat) {
        Matcher m = WAIT.matcher(chat.strip());
        return m.matches() ? Digits.whole(m.group(1)) : -1;
    }

    /**
     * O texto fica na tela por alguns segundos, então só conta como uso novo quando acabou de aparecer
     * ou quando o jogador acabou de clicar.
     */
    public void bar(Ability ability, long now, boolean clicked) {
        String before = shown;
        shown = ability == null ? null : ability.name;
        if (ability == null || left(ability.name, now) > 0) return;
        if (clicked || !ability.name.equals(before)) sync(ability, ability.seconds, now);
    }

    public void sync(Ability ability, double seconds, long now) {
        timers.put(ability.name, new Timer(now + Math.round(seconds * 1000), Math.max(seconds, ability.seconds)));
    }

    public double left(String name, long now) {
        Timer t = timers.get(name);
        return t == null ? 0 : Math.max(0, (t.end - now) / 1000.0);
    }

    /** De 1 (acabou de usar) a 0 (pronta). */
    public double part(String name, long now) {
        Timer t = timers.get(name);
        return t == null ? 0 : Math.min(1, left(name, now) / t.total);
    }

    public boolean active(long now) {
        timers.values().removeIf(t -> t.end <= now);
        return !timers.isEmpty();
    }
}
