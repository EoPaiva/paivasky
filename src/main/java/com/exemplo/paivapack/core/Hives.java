package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * As colmeias do Torrhus Canyon, uma por uma: cada uma enche uma hora depois de saqueada. As regras e os lugares vêm do Sparkling
 * Mutuals (LGPL-2.1), que os mediu no jogo.
 */
public final class Hives {
    public static final long REFILL = 3_600_000;
    /** Do clique à mensagem do servidor. */
    private static final long CLICK = 5_000;
    /** O texto em cima da colmeia demora um pouco para mudar depois do saque. */
    private static final long LATE = 2_000;
    private static final long JITTER = 1_500;
    /** Até quantos blocos uma da outra contam como o mesmo lugar. */
    private static final double TOGETHER = 12;
    private static final Pattern LEFT = Pattern.compile("(?i)^Refill in: (?:(\\d+)m\\s*)?(?:(\\d+)s)?$");

    public record Hive(int x, int y, int z) {
        public String key() { return x + "," + y + "," + z; }

        public double away(double px, double py, double pz) { return Math.sqrt(Math.pow(x + 0.5 - px, 2) + Math.pow(y + 0.5 - py, 2) + Math.pow(z + 0.5 - pz, 2)); }
    }

    public static final List<Hive> ALL = List.of(
            new Hive(-733, 128, 188), new Hive(-729, 129, 187), new Hive(-724, 92, 204), new Hive(-724, 93, 211), new Hive(-721, 92, 207),
            new Hive(-707, 92, 220), new Hive(-705, 92, 225), new Hive(-696, 93, 150), new Hive(-693, 93, 153), new Hive(-693, 94, 147),
            new Hive(-665, 97, 167), new Hive(-664, 96, 170), new Hive(-611, 98, 274), new Hive(-606, 98, 275), new Hive(-588, 150, 257),
            new Hive(-581, 152, 258), new Hive(-578, 151, 256), new Hive(-577, 102, 205), new Hive(-572, 101, 206));

    /** O que fica guardado por perfil. */
    public static class Book {
        /** Quando cada colmeia enche; quem não está aqui está cheia. */
        public Map<String, Long> until = new HashMap<>();
        /** Já foi avisado que todas encheram. */
        public boolean told = true;
    }

    private String clicked;
    private long clickedAt;
    private String looted;
    private long lootedAt;
    /** A abelha rainha pode ser anunciada antes do próprio saque. */
    private String queen;
    private long queenAt;
    private final Map<String, Long> sure = new HashMap<>();

    public static Hive at(int x, int y, int z) { return ALL.stream().filter(h -> h.x == x && h.y == y && h.z == z).findFirst().orElse(null); }

    public static boolean full(Book b, Hive h, long now) { return b.until.getOrDefault(h.key(), 0L) <= now; }

    public static long left(Book b, Hive h, long now) { return Math.max(0, b.until.getOrDefault(h.key(), 0L) - now); }

    public static int full(Book b, long now) { return (int) ALL.stream().filter(h -> full(b, h, now)).count(); }

    /** @return quando a próxima enche, ou zero se todas estão cheias */
    public static long next(Book b, long now) { return b.until.values().stream().mapToLong(Long::longValue).filter(at -> at > now).min().orElse(0); }

    /** As que ficam lado a lado levam um nome só. @param nearest a mais perto do jogador @param amount quantas estão juntas */
    public record Spot(Hive nearest, int amount) { }

    /** Os lugares para onde ir, do mais perto ao mais longe. */
    public static List<Spot> spots(List<Hive> ready, double x, double y, double z) {
        List<Hive> left = new ArrayList<>(ready);
        left.sort(Comparator.comparingDouble(h -> h.away(x, y, z)));
        List<Spot> all = new ArrayList<>();
        while (!left.isEmpty()) {
            List<Hive> group = new ArrayList<>(List.of(left.removeFirst()));
            for (int i = 0; i < group.size(); i++) {
                Hive of = group.get(i);
                for (var it = left.iterator(); it.hasNext(); ) {
                    Hive h = it.next();
                    if (h.away(of.x + 0.5, of.y + 0.5, of.z + 0.5) > TOGETHER) continue;
                    group.add(h);
                    it.remove();
                }
            }
            all.add(new Spot(group.getFirst(), group.size()));
        }
        return all;
    }

    /** Verdadeiro uma vez, quando a última que faltava encheu. */
    public static boolean allFull(Book b, long now) {
        if (b.told || next(b, now) > 0) return false;
        b.told = true;
        b.until.clear();
        return true;
    }

    public void click(Hive h, long now) {
        clicked = h.key();
        clickedAt = now;
        queen = null;
    }

    /** @return verdadeiro se a mensagem mudou alguma colmeia */
    public boolean hear(Book b, String line, long now) {
        if (line.startsWith("HIVE!") || line.startsWith("You stick your hand into the honeyhive")) {
            if (queen != null && now - queenAt <= CLICK) { // o saque desta já foi desfeito pela rainha
                queen = null;
                return false;
            }
            if (clicked == null || now - clickedAt > CLICK) return false;
            b.until.put(clicked, now + REFILL);
            b.told = false;
            sure.put(clicked, now);
            looted = clicked;
            lootedAt = now;
            clicked = null;
            return true;
        }
        if (!line.startsWith("QUEEN BEE!")) return false;
        String which = looted != null && now - lootedAt <= CLICK ? looted : clicked != null && now - clickedAt <= CLICK ? clicked : null;
        if (which == null) return false;
        if (which.equals(clicked)) {
            queen = which;
            queenAt = now;
            clicked = null;
        }
        looted = null;
        sure.put(which, now);
        b.until.remove(which);
        return true;
    }

    /** @return quando ela enche pelo texto em cima dela, zero se está cheia, ou -1 se o texto não traz nada de novo */
    public long read(Book b, Hive h, String label, long now) {
        if (now - sure.getOrDefault(h.key(), Long.MIN_VALUE / 2) < LATE) return -1;
        String text = label.replace('\u00a0', ' ').strip();
        Long had = b.until.get(h.key());
        if (text.equalsIgnoreCase("Click to loot!")) return had == null ? -1 : 0;
        Matcher m = LEFT.matcher(text);
        if (!m.matches() || m.group(1) == null && m.group(2) == null) return -1;
        long left = (m.group(1) == null ? 0 : Digits.whole(m.group(1))) * 60_000L + (m.group(2) == null ? 0 : Digits.whole(m.group(2))) * 1000L;
        long at = now + Math.max(1000, left);
        return left > REFILL || had != null && Math.abs(had - at) <= JITTER ? -1 : at;
    }

    /** O texto em cima da colmeia manda: ele corrige um saque feito em outro computador. */
    public boolean see(Book b, Hive h, String label, long now) {
        long at = read(b, h, label, now);
        if (at < 0) return false;
        if (at == 0) b.until.remove(h.key());
        else {
            b.until.put(h.key(), at);
            b.told = false;
        }
        return true;
    }

    /** Outro servidor: um clique de antes não vale mais. */
    public void leave() {
        clicked = looted = queen = null;
        sure.clear();
    }
}
