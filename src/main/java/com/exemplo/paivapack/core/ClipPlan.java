package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Que pedaço gravar para cada destaque. Dois próximos dividem o mesmo vídeo, cada um com a sua marca. */
public final class ClipPlan {
    /** @param marks o destaque e o instante dele @param whole falso se faltou tempo antes ou depois */
    public record Cut(long from, long to, Map<String, Long> marks, boolean whole) { }

    private final long before;
    private final long after;
    private final long most;
    private final List<Cut> open = new ArrayList<>();

    /** @param most a duração máxima de um vídeo com vários destaques */
    public ClipPlan(long before, long after, long most) {
        this.before = before;
        this.after = after;
        this.most = Math.max(most, before + after);
    }

    public void mark(String id, long at) {
        Cut last = open.isEmpty() ? null : open.getLast();
        if (last != null && last.marks.containsKey(id)) return;
        if (last != null && at - before <= last.to && at + after - last.from <= most) {
            Map<String, Long> marks = new LinkedHashMap<>(last.marks);
            marks.put(id, at);
            open.set(open.size() - 1, new Cut(last.from, at + after, marks, true));
            return;
        }
        open.add(new Cut(at - before, at + after, new LinkedHashMap<>(Map.of(id, at)), true));
    }

    /** Desde quando a memória precisa guardar. */
    public long since(long now) { return open.isEmpty() ? now - before : Math.min(now - before, open.getFirst().from); }

    /** O próximo vídeo pronto para fechar, ou nulo. */
    public Cut due(long now) { return !open.isEmpty() && now >= open.getFirst().to ? open.removeFirst() : null; }

    /** A gravação parou: fecha o que já tem o momento dentro. */
    public List<Cut> stop(long now) {
        List<Cut> out = new ArrayList<>();
        for (Cut c : open) out.add(new Cut(c.from, Math.min(now, c.to), c.marks, now >= c.to));
        open.clear();
        return out;
    }

    public void clear() { open.clear(); }

    public boolean busy() { return !open.isEmpty(); }
}
