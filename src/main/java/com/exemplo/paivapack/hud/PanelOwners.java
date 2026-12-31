package com.exemplo.paivapack.hud;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.paint.Ink;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.ItemStack;

/** De qual opção depende cada painel. Ninguém escreve essa lista: ela é descoberta trocando cada opção e vendo quem reage. */
public final class PanelOwners {
    public record Owned(String id, String name) {
        public boolean shown() { return !PaivaPack.config().hiddenPanels.contains(id); }

        public void show(boolean on) {
            if (on) PaivaPack.config().hiddenPanels.remove(id);
            else PaivaPack.config().hiddenPanels.add(id);
            Hud.visibility();
        }

        /** A prévia, com dados de exemplo se não há de verdade. Tudo em pontos da tela. @return a altura */
        public int picture(Ink ink, int x, int y, int room, int most) {
            Panel p = Hud.registered().stream().filter(k -> k.id.equals(id)).findFirst().orElseThrow();
            PICTURED.add(p);
            return p.picture(ink, x, y, room, most);
        }

        /** Os itens da última prévia. */
        public List<Mark> marks() { return Hud.registered().stream().filter(k -> k.id.equals(id)).findFirst().orElseThrow().pictured; }
    }

    /** Um item desenhado em um painel, em pontos da tela. */
    public record Mark(ItemStack stack, float x, float y, float size) { }

    /** Os que mostraram um exemplo voltam a mostrar o que é de verdade. */
    public static void forget() {
        for (Panel p : PICTURED) p.update();
        PICTURED.clear();
    }

    /** O painel que está neste ponto da tela. */
    public record Seen(String id, String name, int[] bounds) { }

    private static final Set<Panel> PICTURED = new HashSet<>();
    private static final Map<String, List<Panel>> OWNED = new LinkedHashMap<>();

    private PanelOwners() { }

    /** @param options os nomes das opções que podem ter painel. Só trabalha na primeira vez. */
    public static void learn(Collection<String> options) {
        if (!OWNED.isEmpty()) return;
        Config c = PaivaPack.config();
        List<Panel> all = Hud.registered();
        List<Field> fields = new ArrayList<>();
        for (String o : options) {
            try {
                fields.add(Config.class.getField(o));
            } catch (NoSuchFieldException e) {
                throw new IllegalStateException(o, e);
            }
        }
        try {
            find(c, fields, all);
            // O que depende de duas opções não reage enquanto a outra está desligada: tenta de novo com todas ligadas
            List<Panel> left = all.stream().filter(p -> OWNED.values().stream().noneMatch(o -> o.contains(p))).toList();
            if (left.isEmpty()) return;
            boolean[] were = new boolean[fields.size()];
            for (int i = 0; i < were.length; i++) were[i] = fields.get(i).getBoolean(c);
            try {
                for (Field f : fields) f.setBoolean(c, true);
                find(c, fields, left);
            } finally {
                for (int i = 0; i < were.length; i++) fields.get(i).setBoolean(c, were[i]);
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void find(Config c, List<Field> fields, List<Panel> panels) throws IllegalAccessException {
        boolean[] before = new boolean[panels.size()];
        for (int i = 0; i < before.length; i++) before[i] = panels.get(i).on.getAsBoolean();
        for (Field f : fields) {
            boolean was = f.getBoolean(c);
            f.setBoolean(c, !was);
            try {
                for (int i = 0; i < before.length; i++) if (panels.get(i).on.getAsBoolean() != before[i]) OWNED.computeIfAbsent(f.getName(), n -> new ArrayList<>()).add(panels.get(i));
            } finally {
                f.setBoolean(c, was);
            }
        }
    }

    public static List<Owned> of(String option) { return OWNED.getOrDefault(option, List.of()).stream().map(p -> new Owned(p.id, p.name())).toList(); }

    /** A opção mais específica deste painel, ou nulo. */
    public static String option(String panel) {
        return OWNED.entrySet().stream().filter(e -> e.getValue().stream().anyMatch(p -> p.id.equals(panel)))
                .min(Comparator.comparingInt(e -> e.getValue().size())).map(Map.Entry::getKey).orElse(null);
    }

    /** O menor painel à vista neste ponto da tela, ou nulo. */
    public static Seen at(float x, float y) {
        return Hud.registered().stream().filter(p -> Hud.seen().contains(p.id) && x >= p.left() && x < p.left() + p.width() && y >= p.top() && y < p.top() + p.height())
                .min(Comparator.comparingInt(p -> p.width() * p.height())).map(p -> new Seen(p.id, p.name(), new int[] {p.left(), p.top(), p.width(), p.height()})).orElse(null);
    }
}
