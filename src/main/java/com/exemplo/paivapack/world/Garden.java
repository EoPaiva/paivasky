package com.exemplo.paivapack.world;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Contests;
import com.exemplo.paivapack.core.Contests.Cut;
import com.exemplo.paivapack.core.Contests.Forecast;
import com.exemplo.paivapack.core.Contests.Live;
import com.exemplo.paivapack.core.Digits;
import com.exemplo.paivapack.core.GardenBook;
import com.exemplo.paivapack.core.SkyTime;
import com.exemplo.paivapack.core.Stack;
import com.exemplo.paivapack.hud.Hud;
import com.exemplo.paivapack.hud.Panel;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.inventory.SkyBlockItem;
import com.exemplo.paivapack.inventory.SlotMarks;
import com.exemplo.paivapack.paint.Colors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** O que o mod guarda do Garden, e o concurso do Jacob enquanto ele acontece. */
public final class Garden {
    public static final Vault<GardenBook> BOOK = new Vault<>("garden", GardenBook.class, GardenBook::new);
    private static final double MINUTE = 60_000;

    /** O que a tela e o painel mostram do concurso de agora. @param fortune a Fortune que a meta pede, ou NaN */
    public record Now(Live live, double pace, String bracket, Cut cut, long mine, Forecast forecast, double have, double fortune) {
        /** O corte usado: o que o jogador escreveu ou o do histórico; zero sem nenhum dos dois. */
        public long goal() { return mine > 0 ? mine : cut.enough() ? cut.value() : 0; }
    }

    private static Contests.Pace pace = new Contests.Pace();
    private static Live live;
    /** Quando o placar foi lido, para o tempo não pular de minuto em minuto. */
    private static long read;

    private Garden() { }

    public static void register() {
        Config c = PaivaPack.config();
        Hud.add(new Panel("concurso", "Concurso", "Contest", Stack.Side.LEFT, () -> c.contestPanel, Garden::rows, () -> List.of(
                Row.big(t("Ouro", "Gold"), "95k", Colors.WHITE), Row.of(t("Faltam no ritmo", "Short at this pace"), "5k", Colors.DANGER), Row.of("Farming Fortune", "+100"))));
        SlotMarks.add(title -> c.contestLog && title.matches("(?:\\(\\d+/\\d+\\) )?Your Contests") ? slots -> {
            results(slots);
            return List.of();
        } : null);
        SkyBlock.onRead(() -> {
            long now = System.currentTimeMillis();
            Live next = (c.contestPanel || c.contestLog) && SkyBlock.active() ? Contests.live(SkyBlock.board(), SkyBlock.tab().section("Jacob's Contest")) : null;
            if (next == null) {
                live = null;
                pace = new Contests.Pace();
                return;
            }
            live = next;
            read = now;
            if (next.score() < 0) return;
            pace.see(next.crop(), next.score(), now);
            double rate = pace.perMinute(now);
            // Só um ritmo que durou a janela inteira serve de referência para o próximo concurso
            if (c.contestLog && rate > 0 && pace.whole(now) && rate > BOOK.get().pace.getOrDefault(next.crop(), 0.0) * 1.01) BOOK.change(b -> b.pace.merge(next.crop(), rate, Math::max));
        });
    }

    private static void results(List<Slot> slots) {
        long now = System.currentTimeMillis();
        for (Slot s : slots) {
            if (s.container instanceof Inventory || !s.hasItem()) continue;
            Contests.Result r = Contests.result(Texts.plain(s.getItem().getHoverName()), SkyBlockItem.lore(s.getItem()), now);
            if (r == null || BOOK.get().contests.stream().anyMatch(o -> same(o, r))) continue;
            BOOK.change(b -> Contests.keep(b.contests, r));
        }
    }

    private static boolean same(Contests.Result a, Contests.Result b) { return a.date.equals(b.date) && a.crop.equals(b.crop) && a.score == b.score && a.cuts.equals(b.cuts) && a.bracket.equals(b.bracket); }

    /** A Fortune que o Tab mostra para essa cultura: a geral e a dela, que o jogo soma na colheita. Menos de zero quando ele não mostra. */
    public static double fortune(String crop) {
        String all = SkyBlock.tab().value("Farming Fortune");
        if (all == null) return -1;
        String own = SkyBlock.tab().value(crop + " Fortune");
        return Digits.amount(all.replaceAll("[^\\d.,]", "")) + (own == null ? 0 : Digits.amount(own.replaceAll("[^\\d.,]", "")));
    }

    /** Com o Finnegan no cargo as faixas são mais largas. */
    public static boolean wide() { return Mayor.has("GOATed"); }

    /** Nulo fora de um concurso. */
    public static Now now() {
        if (live == null) return null;
        long time = System.currentTimeMillis();
        GardenBook b = BOOK.get();
        Cut cut = Contests.cut(b.contests, live.crop(), b.goal, wide());
        long mine = b.goals.getOrDefault(live.crop(), 0L);
        long goal = mine > 0 ? mine : cut.enough() ? cut.value() : 0;
        double rate = pace.perMinute(time);
        double left = Math.max(0, live.left() - (time - read));
        double have = fortune(live.crop());
        Forecast f = Contests.forecast(Math.max(0, live.score()), Double.isNaN(rate) ? 0 : rate, left / MINUTE, goal);
        return new Now(live, rate, b.goal, cut, mine, f, have, goal > 0 && !Double.isNaN(rate) ? Contests.fortune(have, rate, f.needed()) : Double.NaN);
    }

    public static String bracket(String name) {
        return switch (name) {
            case "BRONZE" -> "Bronze";
            case "SILVER" -> t("Prata", "Silver");
            case "GOLD" -> t("Ouro", "Gold");
            case "PLATINUM" -> t("Platina", "Platinum");
            default -> t("Diamante", "Diamond");
        };
    }

    private static List<Row> rows() {
        Now n = now();
        if (n == null) return List.of();
        List<Row> rows = new ArrayList<>();
        if (n.live.score() < 0) return List.of(Row.of(n.live.crop(), t("ainda sem pontos", "no points yet"), Colors.DIM));
        if (Double.isNaN(n.pace)) {
            rows.add(Row.of(n.live.crop(), SkyTime.number(n.live.score())));
            rows.add(Row.text(t("Medindo o seu ritmo", "Measuring your pace")));
            return rows;
        }
        rows.add(Row.big(t("no fim, nesse ritmo", "at the end, at this pace"), SkyTime.number(n.forecast.projected()), Colors.WHITE));
        if (n.goal() == 0) {
            rows.add(Row.of(bracket(n.bracket), t("histórico insuficiente", "not enough history"), Colors.DIM));
            return rows;
        }
        boolean there = n.forecast.missing() <= 0;
        rows.add(Row.of(bracket(n.bracket) + " " + SkyTime.number(n.goal()), there ? t("alcança", "on track") : t("faltam ", "short by ") + SkyTime.number(n.forecast.missing()), there ? Colors.READY : Colors.DANGER));
        if (!there && !Double.isNaN(n.fortune) && n.fortune > n.have) rows.add(Row.of("Farming Fortune", "+" + (long) Math.ceil(n.fortune - n.have)));
        return rows;
    }
}
