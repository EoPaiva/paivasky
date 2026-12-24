package com.exemplo.paivapack.inventory;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.Cofl;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Web;
import com.exemplo.paivapack.hud.Row;
import com.exemplo.paivapack.paint.Colors;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Pergunta ao SkyCofl, um pedido por vez e devagar, e guarda as respostas por alguns minutos. */
public final class CoflPrices {
    public enum State { WAITING, READY, NOTHING, FAILED }

    public static final class Answer<T> {
        private volatile State state = State.WAITING;
        private volatile T value;
        private volatile long until = Long.MAX_VALUE;

        public State state() { return state; }

        /** @return nulo enquanto não chega ou quando não existe */
        public T value() { return value; }
    }

    public interface Source { String get(String url) throws IOException, InterruptedException; }

    /** Trocado pelos testes, que não usam a internet. */
    public static volatile Source source = url -> Web.text(url, "PaivaPack");

    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    private static final long FRESH = 10 * 60_000;
    private static final long RETRY = 60_000;
    /** O site aceita 30 pedidos em 10 segundos; aqui não passam de 25. */
    private static final long GAP = 400;
    /** Passar o mouse correndo pelo baú não pergunta nada. */
    private static final long HOVER = 350;
    private static final int KEPT = 200;
    private static final Map<String, Answer<?>> known = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Answer<?>> e) { return size() > KEPT; }
    };
    private static final ExecutorService line = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PaivaPack SkyCofl");
        t.setDaemon(true);
        return t;
    });
    private static volatile long pausedUntil;

    private static ItemStack hovered;
    private static long since;
    private static List<Row> lines = List.of();
    private static State shown;

    private CoflPrices() { }

    /** Só na linha principal do jogo. */
    @SuppressWarnings("unchecked")
    public static <T> Answer<T> ask(String url, Function<String, T> read) {
        long now = System.currentTimeMillis();
        Answer<T> old = (Answer<T>) known.get(url);
        if (old != null && now < old.until) return old;
        Answer<T> fresh = new Answer<>();
        if (old != null) fresh.value = old.value; // o preço de antes fica à vista até o novo chegar
        known.put(url, fresh);
        line.execute(() -> fetch(url, read, fresh));
        return fresh;
    }

    private static <T> void fetch(String url, Function<String, T> read, Answer<T> to) {
        long keep = FRESH;
        try {
            if (System.currentTimeMillis() < pausedUntil) throw new IOException("em pausa");
            to.value = read.apply(source.get(url));
            to.state = to.value == null ? State.NOTHING : State.READY;
            Thread.sleep(GAP);
        } catch (Web.Refused e) {
            if (e.status == 429) pausedUntil = System.currentTimeMillis() + RETRY;
            to.state = e.status == 400 || e.status == 404 ? State.NOTHING : State.FAILED;
            if (to.state == State.FAILED) keep = RETRY;
        } catch (IOException | RuntimeException e) {
            LOG.debug("O SkyCofl não respondeu: {}", e.toString());
            to.state = State.FAILED;
            keep = RETRY;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        to.until = System.currentTimeMillis() + keep;
    }

    /** As linhas para o item embaixo do mouse. Vazias até a resposta chegar. */
    static List<Row> lines(ItemStack item) {
        long now = System.currentTimeMillis();
        if (item != hovered) {
            hovered = item;
            since = now;
            lines = List.of();
            shown = null;
        }
        if (now - since < HOVER) return lines;
        String key = SkyBlockItem.priceKey(item);
        if (!Cofl.known(key)) return List.of();
        Prices prices = Market.prices();
        if (prices != null && prices.bazaar(key)) return List.of(); // o Bazar já mostra o preço de agora
        Answer<Cofl.Summary> summary = ask(Cofl.summary(key), Cofl::readSummary);
        String uuid = SkyBlockItem.tag(item).getStringOr("uuid", "");
        Answer<Cofl.Sale> sale = Cofl.uuid(uuid) ? ask(Cofl.sales(uuid), Cofl::readSale) : null;
        State at = sale == null || summary.state != State.READY ? summary.state : sale.state;
        if (at != shown) {
            shown = at;
            List<Row> fresh = new ArrayList<>();
            Cofl.Summary s = summary.value;
            if (s != null && s.median() > 0) {
                fresh.add(Row.of(t("Mediana de venda", "Median sale"), Prices.format(s.median()), Colors.WHITE));
                double bin = prices == null ? 0 : prices.of(key);
                long off = Math.round((bin / s.median() - 1) * 100);
                if (bin > 0 && off != 0) fresh.add(Row.of(t("Leilão contra a mediana", "BIN against median"), (off > 0 ? "+" : "") + off + "%", off < 0 ? Colors.READY : Colors.DANGER));
                fresh.add(Row.of(t("Vendas por dia", "Sales per day"), s.perDay() < 10 ? String.format(java.util.Locale.ROOT, "%.1f", s.perDay()) : Prices.format(s.perDay()), Colors.WHITE));
            }
            if (sale != null && sale.value != null) {
                fresh.add(Row.of(t("Última venda deste", "Last sale of this one"), Prices.format(sale.value.coins()) + ", " + Cofl.ago(sale.value.time(), now / 1000), Colors.WHITE));
            }
            lines = fresh;
        }
        return lines;
    }
}
