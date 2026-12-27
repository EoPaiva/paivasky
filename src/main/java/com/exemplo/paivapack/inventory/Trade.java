package com.exemplo.paivapack.inventory;

import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.Visits;
import com.exemplo.paivapack.world.SkyBlock;

/** Comprar e vender quantidades de verdade: o preço do lote, a taxa uma vez só, e nada de compra em um perfil Ironman. */
public final class Trade implements Visits.Rates {
    public static final Trade NOW = new Trade();

    private Trade() { }

    /** O perfil não usa Bazar nem leilão. */
    public static boolean alone() { return SkyBlock.board().stream().anyMatch(l -> l.contains("Ironman") || l.contains("♲") || l.contains("Stranded")); }

    @Override
    public double buy(String id, long n) { return at(Market.prices(), alone()).buy(id, n); }

    @Override
    public double sell(String id, long n) { return at(Market.prices(), alone()).sell(id, n); }

    /** Os preços de um instante, para uma conta fora do jogo não ver o mercado mudar no meio. */
    public static Visits.Rates at(Prices now, boolean alone) {
        return new Visits.Rates() {
            @Override
            public double buy(String id, long n) { return now == null || n <= 0 || alone ? 0 : now.buy(id, n); }

            /** O maior entre o mercado, já sem a taxa, e o NPC. */
            @Override
            public double sell(String id, long n) {
                double shop = Math.max(0, Market.npc(id)) * n;
                return n <= 0 ? 0 : now == null || alone ? shop : Math.max(shop, now.left(id, n));
            }
        };
    }

    /** O livro de ofertas mostra tudo o que seria comprado. */
    public static boolean sure(String id, long n) { return Market.prices() != null && Market.prices().deep(id, n); }
}
