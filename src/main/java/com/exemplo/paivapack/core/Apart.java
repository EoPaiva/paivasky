package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Separa os painéis que se cobrem. O jogador os arruma com um tamanho, e eles crescem com o que mostram: quem invade o vizinho anda só
 * o necessário. Nada disso é guardado, então cada um volta ao lugar escolhido assim que couber.
 */
public final class Apart {
    /** Quem sai do lugar primeiro: o da pilha automática, depois o que o jogador pôs, e por último o que ele travou. */
    public static final int AUTO = 0, PLACED = 1, LOCKED = 2;

    public record Box(int x, int y, int w, int h, int hold) {
        boolean over(Box o) { return x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h; }

        Box to(int nx, int ny) { return new Box(nx, ny, w, h, hold); }
    }

    private static final int SAME = 3;

    private Apart() { }

    /** @param step o quanto se anda é múltiplo disto: um número que muda de largura a cada segundo não faz o vizinho tremer */
    public static List<Box> of(List<Box> all, int width, int height, int gap, int step) {
        if (!crossed(all)) return all;
        List<Box> want = new ArrayList<>(all);
        Box[] done = new Box[all.size()];
        for (int n = 0; n < done.length; n++) {
            int i = next(all, done, width, height);
            Box b = want.get(i);
            Box to = settle(b, done, width, height, gap, step);
            done[i] = to;
            int dx = to.x - b.x;
            if (dx == 0 || to.y != b.y) continue;
            // A coluna dele vai junto, para não ficar torta
            for (int k = 0; k < done.length; k++) {
                Box o = all.get(k), was = all.get(i);
                if (done[k] != null || o.hold == LOCKED || Math.abs(o.x - was.x) > SAME && Math.abs(o.x + o.w - was.x - was.w) > SAME) continue;
                want.set(k, o.to(Math.clamp(o.x + dx, 0, Math.max(0, width - o.w)), o.y));
            }
        }
        return List.of(done);
    }

    public static boolean crossed(List<Box> all) {
        for (int i = 0; i < all.size(); i++) for (int k = i + 1; k < all.size(); k++) if (all.get(i).over(all.get(k))) return true;
        return false;
    }

    /** O próximo a assentar: o que não depende de nenhum dos que faltam. Em um círculo, vai o mais perto da borda. */
    private static int next(List<Box> all, Box[] done, int width, int height) {
        int best = -1, nearest = 0;
        boolean bestFree = false;
        for (int i = 0; i < done.length; i++) {
            if (done[i] != null) continue;
            boolean free = true;
            for (int k = 0; k < done.length && free; k++) free = k == i || done[k] != null || !before(all.get(k), all.get(i), width, height);
            int near = edge(all.get(i).x, all.get(i).w, width) + edge(all.get(i).y, all.get(i).h, height);
            if (best >= 0 && (bestFree && !free || bestFree == free && near >= nearest)) continue;
            best = i;
            nearest = near;
            bestFree = free;
        }
        return best;
    }

    private static int edge(int at, int size, int screen) { return Math.max(0, Math.min(at, screen - at - size)); }

    /** O primeiro fica, e o segundo é que desvia dele: o de cima e o mais perto da borda ficam. */
    private static boolean before(Box a, Box b, int width, int height) {
        if (a.hold != b.hold) return a.hold > b.hold;
        int x = Math.min(a.x + a.w, b.x + b.w) - Math.max(a.x, b.x), y = Math.min(a.y + a.h, b.y + b.h) - Math.max(a.y, b.y);
        if (x <= 0 && y <= 0) return false; // na diagonal, um não atrapalha o outro
        return x < y ? first(a.x, a.w, b.x, b.w, width) : first(a.y, a.h, b.y, b.h, height);
    }

    private static boolean first(int a, int aSize, int b, int bSize, int screen) {
        boolean low = 2 * a + aSize > screen && 2 * b + bSize > screen; // os dois do lado do fim: conta a partir de lá
        return low ? a + aSize > b + bSize : a < b;
    }

    /** O lugar livre mais perto de onde ele quer ficar; sem nenhum, fica onde está. */
    private static Box settle(Box b, Box[] done, int width, int height, int gap, int step) {
        if (open(b, done)) return b;
        List<Integer> xs = new ArrayList<>(List.of(b.x, 0, width - b.w)), ys = new ArrayList<>(List.of(b.y, 0, height - b.h));
        for (Box o : done) {
            if (o == null) continue;
            xs.add(after(b.x, o.x + o.w + gap, step));
            xs.add(-after(-b.x, -(o.x - gap - b.w), step));
            ys.add(after(b.y, o.y + o.h + gap, step));
            ys.add(-after(-b.y, -(o.y - gap - b.h), step));
        }
        Box best = b;
        long least = Long.MAX_VALUE;
        for (int x : xs) for (int y : ys) {
            long dx = x - b.x, dy = y - b.y, away = dx * dx + dy * dy;
            if (away >= least || x < 0 || y < 0 || x + b.w > width || y + b.h > height) continue;
            Box to = b.to(x, y);
            if (!open(to, done)) continue;
            best = to;
            least = away;
        }
        return best;
    }

    /** A partir de {@code from}, em passos inteiros, até chegar em {@code to} ou passar dele. */
    private static int after(int from, int to, int step) { return from + Math.ceilDiv(to - from, step) * step; }

    private static boolean open(Box b, Box[] done) {
        for (Box o : done) if (o != null && b.over(o)) return false;
        return true;
    }
}
