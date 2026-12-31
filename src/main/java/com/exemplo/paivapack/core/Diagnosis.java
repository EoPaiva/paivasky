package com.exemplo.paivapack.core;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** O texto que ajuda a achar um problema: o computador, os mods e as opções mudadas. Nenhum nome, conversa, chave, servidor ou pasta entra aqui. */
public final class Diagnosis {
    private Diagnosis() { }

    /** @param facts o que se sabe do jogo e do computador, na ordem @param mods de cada mod, a versão */
    public static String text(Map<String, String> facts, Config now, Map<String, String> mods) {
        StringBuilder all = new StringBuilder("PaivaSky, diagnóstico\n");
        facts.forEach((name, value) -> all.append(name).append(": ").append(clean(value)).append('\n'));
        List<String> on = new ArrayList<>(), off = new ArrayList<>();
        Config fresh = new Config();
        for (Field f : Config.class.getFields()) {
            if (f.getType() != boolean.class || Modifier.isStatic(f.getModifiers())) continue;
            try {
                if (f.getBoolean(now) != f.getBoolean(fresh)) (f.getBoolean(now) ? on : off).add(f.getName());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        all.append("Ligadas por você: ").append(on.isEmpty() ? "nenhuma" : String.join(", ", on)).append('\n');
        all.append("Desligadas por você: ").append(off.isEmpty() ? "nenhuma" : String.join(", ", off)).append('\n');
        all.append("Mods (").append(mods.size()).append("): ");
        List<String> names = new ArrayList<>();
        new TreeMap<>(mods).forEach((id, version) -> names.add(clean(id) + " " + clean(version)));
        return all.append(String.join(", ", names)).append('\n').toString();
    }

    /** Uma linha curta, sem caminho de pasta. */
    private static String clean(String text) {
        String line = text.replaceAll("[\\p{Cntrl}]", " ").replaceAll("(?i)[a-z]:[\\\\/]\\S*|/(home|users)/\\S*", "(pasta)").strip();
        return line.length() > 120 ? line.substring(0, 120) : line;
    }
}
