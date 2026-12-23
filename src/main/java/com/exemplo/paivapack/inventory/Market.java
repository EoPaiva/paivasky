package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Web;
import java.io.IOException;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Os preços de agora. Só busca quando alguma tela precisa, no máximo a cada dez minutos, fora da linha principal do jogo. */
public final class Market {
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    private static final String BAZAAR = "https://api.hypixel.net/v2/skyblock/bazaar";
    private static final String AUCTIONS = "https://lb.tricked.dev/lowestbins";
    private static final long REFRESH = Duration.ofMinutes(10).toMillis();
    private static final long RETRY = Duration.ofMinutes(1).toMillis();

    private static volatile Prices prices;
    private static volatile long nextFetch;

    private Market() { }

    /** Nulo se ainda não chegaram. */
    public static Prices prices() {
        fetch();
        return prices;
    }

    /** O que o NPC paga; zero se ele não compra. */
    static double npc(String id) { return ItemDrawer.npc(id); }

    public static void set(Prices market) {
        prices = market;
        nextFetch = System.currentTimeMillis() + REFRESH;
    }

    private static void fetch() {
        long now = System.currentTimeMillis();
        if (now < nextFetch) return;
        nextFetch = now + RETRY; // se falhar, tenta de novo na próxima tela depois de um minuto
        Thread.ofVirtual().name("PaivaPack preços").start(() -> {
            try {
                set(Prices.parse(Web.text(BAZAAR, "PaivaPack"), Web.text(AUCTIONS, "PaivaPack")));
            } catch (IOException | RuntimeException e) {
                LOG.warn("Não consegui buscar os preços: {}", e.toString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }
}
