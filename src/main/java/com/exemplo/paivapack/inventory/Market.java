package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.RawCost;
import com.exemplo.paivapack.core.Recipes;
import com.exemplo.paivapack.core.Web;
import java.io.IOException;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Os preços de agora. Só busca quando alguma tela precisa, no máximo a cada cinco minutos, fora da linha principal do jogo. */
public final class Market {
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    private static final String BAZAAR = "https://api.hypixel.net/v2/skyblock/bazaar";
    private static final String AUCTIONS = "https://lb.tricked.dev/lowestbins";
    private static final String AVERAGES = "https://lb.tricked.dev/averages/3day";
    private static final long REFRESH = Duration.ofMinutes(5).toMillis();
    private static final long RETRY = Duration.ofMinutes(1).toMillis();
    /** Com ordens abertas ou o flipper na tela, só o Bazar é buscado de novo nesse ritmo. */
    private static final long QUICK = Duration.ofSeconds(45).toMillis();
    private static final long SLOW = Duration.ofMinutes(30).toMillis();

    private static volatile Prices prices;
    private static volatile RawCost costs;
    private static volatile long since;
    /** A última média que chegou: ela muda devagar, e sem ela os outros preços ainda servem. */
    private static volatile String averages = "{}";
    private static volatile String auctions;
    private static volatile long averagesAt;
    private static volatile long auctionsAt;
    private static volatile long nextFetch;
    private static volatile long asked;

    private Market() { }

    /** Nulo se ainda não chegaram. */
    public static Prices prices() {
        fetch();
        return prices;
    }

    /** Alguém está olhando o Bazar agora. */
    static void hurry() {
        if (since > 0) nextFetch = Math.min(nextFetch, Math.max(since, asked) + QUICK);
        fetch();
    }

    /** Quando os preços de agora chegaram, em milissegundos; zero se ainda não. */
    static long at() { return since; }

    /** O que o NPC paga; zero se ele não compra. */
    public static double npc(String id) { return ItemDrawer.npc(id); }

    /** Quanto custa fabricar, com os preços de agora. Nulo se ainda não chegaram. */
    public static RawCost costs() {
        fetch();
        return costs;
    }

    /** Há quantos minutos os preços chegaram. */
    static long minutes() { return (System.currentTimeMillis() - since) / 60_000; }

    public static void set(Prices market) {
        costs = new RawCost(Recipes.all(), market);
        prices = market;
        since = System.currentTimeMillis();
        nextFetch = System.currentTimeMillis() + REFRESH;
    }

    private static void fetch() {
        long now = System.currentTimeMillis();
        if (now < nextFetch) return;
        asked = now;
        nextFetch = now + RETRY; // se falhar, tenta de novo na próxima tela depois de um minuto
        Thread.ofVirtual().name("PaivaPack preços").start(() -> {
            try {
                if (now - averagesAt > SLOW) try {
                    averages = Web.text(AVERAGES, "PaivaPack");
                    averagesAt = now;
                } catch (IOException e) {
                    LOG.warn("Não consegui buscar a média de três dias: {}", e.toString());
                }
                if (auctions == null || now - auctionsAt >= REFRESH - RETRY) {
                    auctions = Web.text(AUCTIONS, "PaivaPack");
                    auctionsAt = now;
                }
                set(Prices.parse(Web.text(BAZAAR, "PaivaPack"), auctions, averages));
            } catch (IOException | RuntimeException e) {
                LOG.warn("Não consegui buscar os preços: {}", e.toString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }
}
