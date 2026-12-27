package com.exemplo.paivapack.export;

import com.exemplo.paivapack.core.MomentText;
import com.exemplo.paivapack.core.Moments.Moment;
import com.exemplo.paivapack.export.Outbox.Shown;
import com.exemplo.paivapack.export.Sheet.Face;
import java.awt.image.BufferedImage;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** O cartão de um destaque para o Discord. */
public final class MomentCard {
    public static final int WIDTH = 1200;
    public static final int HEIGHT = 675;
    private static final float SIDE = 72;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private MomentCard() { }

    /** @param photo o instante do feito, ou nulo @param nick o nome do jogador */
    public static Sheet draw(Moment m, BufferedImage photo, String nick, Shown shown, ZoneId zone) {
        Sheet s = new Sheet(WIDTH, HEIGHT);
        if (photo != null) {
            s.picture(photo, 0, 0, WIDTH, HEIGHT, 1);
            s.rect(0, 0, WIDTH, HEIGHT, 0, 0.28);
            s.shade(0, 0, WIDTH * 0.86, HEIGHT, true, 0.82, 0);
            s.shade(0, HEIGHT * 0.45, WIDTH, HEIGHT * 0.55, false, 0, 0.8);
        }
        s.text(Face.LIGHT, 34, "PaivaSky", SIDE, 92, Sheet.WHITE);
        if (shown.date()) s.right(Face.REGULAR, 22, DAY.format(Instant.ofEpochMilli(m.when).atZone(zone)), WIDTH - SIDE, 90, photo == null ? Sheet.DIM : 0xD8D8D8);
        String title = MomentText.title(m);
        float room = WIDTH - 2 * SIDE;
        float size = Sheet.grow(Face.LIGHT, 92, 54, title, room, 2);
        List<String> lines = Sheet.wrap(Face.LIGHT, size, title, room, 2);
        float base = 250 + size * 0.3F;
        int soft = photo == null ? Sheet.DIM : 0xD8D8D8;
        s.text(Face.REGULAR, 24, Sheet.fit(Face.REGULAR, 24, MomentText.about(m), room), SIDE, base - size - 6, soft);
        for (String l : lines) {
            s.text(Face.LIGHT, size, l, SIDE, base, Sheet.WHITE);
            base += size * 1.06F;
        }
        String big = MomentText.big(m, shown.money());
        float low = HEIGHT - 76;
        if (!big.isEmpty()) {
            float wide = s.text(Face.LIGHT, 84, big, SIDE - 4, low, Sheet.WHITE);
            s.text(Face.REGULAR, 24, MomentText.under(m, shown.money()), SIDE + wide + 22, low, soft);
        }
        // À direita, o que ainda não foi dito
        List<MomentText.Line> facts = MomentText.lines(m).stream().filter(l -> shown.money() || !l.money()).filter(l -> !l.value().equals(big) && !l.value().equals(big.replace("+", ""))).limit(3).toList();
        float y = low - (facts.size() - 1) * 38;
        for (MomentText.Line l : facts) {
            String value = Sheet.fit(Face.MEDIUM, 22, l.value(), 300);
            s.right(Face.MEDIUM, 22, value, WIDTH - SIDE, y, Sheet.WHITE);
            s.right(Face.REGULAR, 22, l.name(), WIDTH - SIDE - Sheet.width(Face.MEDIUM, 22, value) - 16, y, soft);
            y += 38;
        }
        if (shown.nick() && !nick.isBlank()) s.text(Face.REGULAR, 22, nick, SIDE + Sheet.width(Face.LIGHT, 34, "PaivaSky") + 20, 90, soft);
        return s;
    }
}
