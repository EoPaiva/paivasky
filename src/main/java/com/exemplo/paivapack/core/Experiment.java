package com.exemplo.paivapack.core;

import com.exemplo.paivapack.core.Terminal.Cell;
import com.exemplo.paivapack.core.Terminal.Mark;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** A memória da mesa de experimentos: guarda o que ela mostrou e marca a vez. Quem clica é o jogador. */
public final class Experiment {
    private enum Kind { NOTES, NUMBERS, PAIRS }

    private static final int CLOCK = 49;
    private static final int FIRST = 9;
    private static final int LAST = 44;
    private static final Pattern NUMBER = Pattern.compile("\\d{1,3}");

    private final Kind kind;
    /** A cor de cada nota, na ordem. */
    private final List<String> notes = new ArrayList<>();
    private final Map<Integer, Integer> numbers = new HashMap<>();
    private final Map<Integer, String> cards = new HashMap<>();
    private List<Cell> cells = List.of();
    private boolean playing;
    private boolean shining;
    private int step;

    private Experiment(Kind kind) { this.kind = kind; }

    public static Experiment of(String title) {
        if (title.startsWith("Chronomatron (")) return new Experiment(Kind.NOTES);
        if (title.startsWith("Ultrasequencer (")) return new Experiment(Kind.NUMBERS);
        return title.startsWith("Superpairs (") ? new Experiment(Kind.PAIRS) : null;
    }

    public boolean pairs() { return kind == Kind.PAIRS; }

    /** Chamado a cada tick com o que está na tela. */
    public List<Mark> look(List<Cell> now) {
        cells = now;
        if (kind == Kind.PAIRS) return cards();
        String clock = now.stream().filter(c -> c.slot() == CLOCK).map(Cell::name).findFirst().orElse("");
        boolean timer = clock.startsWith("Timer: ");
        if (!timer && playing) { // acabou a rodada: a próxima mostra tudo de novo
            notes.clear();
            numbers.clear();
            shining = false;
        }
        if (timer != playing) step = 0;
        playing = timer;
        if (!timer) {
            if (clock.equals("Remember the pattern!")) remember();
            return List.of();
        }
        List<Mark> marks = new ArrayList<>();
        for (Cell c : now) {
            int turn = turn(c);
            if (turn == step) marks.add(new Mark(c.slot(), kind == Kind.NUMBERS ? "" + (turn + 1) : "", 1));
            else if (turn > step && kind == Kind.NUMBERS) marks.add(new Mark(c.slot(), "" + (turn + 1), turn == step + 1 ? 0.5F : 0.2F));
        }
        return marks;
    }

    private static boolean inside(Cell c) { return c.slot() >= FIRST && c.slot() <= LAST; }

    private void remember() {
        if (kind == Kind.NUMBERS) {
            for (Cell c : cells) if (inside(c) && NUMBER.matcher(c.name()).matches()) numbers.put(c.slot(), Digits.whole(c.name()) - 1);
            return;
        }
        // Uma nota por vez; entre duas, nada brilha
        Cell lit = cells.stream().filter(c -> inside(c) && c.glint() && Terminal.color(c.item()) != null).findFirst().orElse(null);
        if (lit != null && !shining) notes.add(Terminal.color(lit.item()));
        shining = lit != null;
    }

    /** Em que vez este espaço deve ser clicado, a partir de zero; -1 se não é agora. */
    private int turn(Cell c) {
        if (!inside(c)) return -1;
        if (kind == Kind.NUMBERS) return numbers.getOrDefault(c.slot(), -1);
        return step < notes.size() && notes.get(step).equals(Terminal.color(c.item())) ? step : -1;
    }

    public void clicked(int slot) {
        if (playing) for (Cell c : cells) if (c.slot() == slot && turn(c) == step) {
            step++;
            return;
        }
    }

    // ---- cartas

    private static boolean hidden(Cell c) { return c.item().endsWith("stained_glass") || c.item().endsWith("stained_glass_pane"); }

    private List<Mark> cards() {
        String open = null;
        boolean second = false;
        for (Cell c : cells) {
            if (!inside(c)) continue;
            if (hidden(c)) {
                second |= c.name().startsWith("Click a second button!");
            } else if (!c.item().equals("air")) {
                cards.put(c.slot(), c.name());
            }
        }
        Map<String, Integer> shown = new HashMap<>();
        for (Cell c : cells) if (inside(c) && !hidden(c) && !c.item().equals("air")) shown.merge(c.name(), 1, Integer::sum);
        if (second) for (var e : shown.entrySet()) if (e.getValue() == 1) open = e.getKey();
        List<Mark> marks = new ArrayList<>();
        for (Cell c : cells) {
            String card = inside(c) && hidden(c) ? cards.get(c.slot()) : null;
            if (card == null) continue;
            long same = cards.values().stream().filter(card::equals).count();
            marks.add(new Mark(c.slot(), "", card.equals(open) ? 1 : same > 1 ? 0.5F : 0));
        }
        return marks;
    }
}
