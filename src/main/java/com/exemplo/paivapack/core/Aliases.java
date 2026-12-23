package com.exemplo.paivapack.core;

import java.util.List;

public final class Aliases {
    private Aliases() { }

    /** Troca só a primeira palavra e só uma vez, então um comando curto nunca chama outro. */
    public static String expand(List<Alias> all, String command) {
        String[] parts = command.split(" ", 2);
        for (Alias a : all) {
            String name = Shortcuts.command(a.name);
            String target = Shortcuts.command(a.command);
            if (name.isEmpty() || target.isEmpty() || !name.equalsIgnoreCase(parts[0])) continue;
            return parts.length == 1 ? target : target + " " + parts[1];
        }
        return command;
    }

    public static boolean duplicated(List<Alias> all, Alias one) {
        String name = Shortcuts.command(one.name);
        return !name.isEmpty()
                && all.stream().anyMatch(a -> a != one && Shortcuts.command(a.name).equalsIgnoreCase(name));
    }
}
