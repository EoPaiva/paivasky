package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.BazaarOrders.News;
import com.exemplo.paivapack.core.BazaarOrders.Order;
import com.exemplo.paivapack.core.BazaarOrders.Standing;
import com.exemplo.paivapack.core.BazaarOrders.What;
import java.util.List;
import org.junit.jupiter.api.Test;

/** As mensagens são as que o SkyHanni e o BtrBz gravaram do servidor. */
class BazaarOrdersTest {
    private final BazaarOrders orders = new BazaarOrders();

    private static String id(String name) { return name.equals("Nada") ? null : name.toUpperCase().replace(' ', '_'); }

    private News chat(String line, long now) { return orders.chat(line, BazaarOrdersTest::id, 0.0125, now); }

    @Test void placesAndFills() {
        News placed = chat("[Bazaar] Sell Offer Setup! 447,199x Spider Essence for 486,999,711 coins.", 5);
        assertEquals(What.PLACED, placed.what());
        assertEquals(new Order(true, "SPIDER_ESSENCE", 447_199, 1089, 0, 5), placed.order());
        chat("[Bazaar] Buy Order Setup! 12x Enchanted Diamond for 431,123 coins.", 6);
        assertEquals(2, orders.all().size());
        News filled = chat("[Bazaar] Your Buy Order for 12x Enchanted Diamond was filled! [Go To Orders]", 7);
        assertEquals(What.FILLED, filled.what());
        assertEquals(100, orders.all().get(1).filled());
        assertNull(chat("[Bazaar] Buy Order Setup! 12x Nada for 431,123 coins.", 6));
        assertNull(chat("[Bazaar] Cancelling order...", 6));
    }

    @Test void whatTheFlipPromisedAndWhatCame() {
        Notebook book = new Notebook();
        assertEquals(-1, FlipLog.kept(book)); // sem venda, nada a comparar
        FlipLog.promise(book, "COAL", 2.5, 100);
        FlipLog.take(book, "COAL", 100, 1000);
        FlipLog.Sale sale = FlipLog.sale(book, "[Bazaar] Claimed 1,100 coins from selling 100x Coal at 11 each!", BazaarOrdersTest::id, 101);
        assertEquals(250, FlipLog.hoped(book, sale, 101));
        assertEquals(0.4, FlipLog.kept(book), 1e-9); // previa 250, vieram 100
        assertNull(FlipLog.hoped(book, sale, 104)); // promessa velha
        assertNull(FlipLog.hoped(book, new FlipLog.Sale("STONE", 5, 10, 5), 101)); // não veio de um flip escolhido
        assertEquals(0.4, FlipLog.kept(book), 1e-9);
        FlipLog.promise(book, "STONE", 1, 101);
        FlipLog.hoped(book, new FlipLog.Sale("STONE", 10, 0, 500), 101);
        assertEquals(0, FlipLog.kept(book)); // prejuízo não vira porcentagem negativa
    }

    @Test void aFlipCarriesWhatWasPaid() {
        chat("[Bazaar] Buy Order Setup! 5x Coal for 50 coins.", 1);
        chat("[Bazaar] Your Buy Order for 5x Coal was filled!", 2);
        News flipped = chat("[Bazaar] Order Flipped! 5x Coal for 13.0 coins of total expected profit.", 3);
        assertEquals(10, flipped.cost());
        assertEquals(List.of(new Order(true, "COAL", 5, 12.8, 0, 3)), orders.all()); // (10 + 2,6) sem a taxa de 1,25%
    }

    @Test void theMenuWins() {
        chat("[Bazaar] Buy Order Setup! 64x Coal for 640 coins.", 1);
        Order seen = BazaarOrders.read("COAL", "BUY Coal", List.of("Worth 640 coins", "", "Order amount: 64x", "Filled: 16/64 25%", "", "Price per unit: 10 coins"), 9);
        assertEquals(new Order(false, "COAL", 64, 10, 25, 9), seen);
        orders.sync(List.of(seen));
        assertEquals(List.of(new Order(false, "COAL", 64, 10, 25, 1)), orders.all()); // continua a mesma ordem, desde a mesma hora
        orders.sync(List.of());
        assertTrue(orders.all().isEmpty());
        assertNull(BazaarOrders.read("COAL", "Coal", List.of(), 9));
    }

    @Test void knowsWhoIsAhead() {
        Prices p = Prices.parse("{\"products\":{\"COAL\":{\"quick_status\":{\"sellPrice\":10,\"buyPrice\":20,\"sellMovingWeek\":16800,\"buyMovingWeek\":16800},"
                + "\"sell_summary\":[{\"amount\":100,\"pricePerUnit\":10,\"orders\":2}],\"buy_summary\":[{\"amount\":50,\"pricePerUnit\":20,\"orders\":1},{\"amount\":9,\"pricePerUnit\":21,\"orders\":1}]}}}", "{}");
        assertEquals(Standing.TIED, BazaarOrders.standing(new Order(false, "COAL", 64, 10, 0, 1), p, 2));
        assertEquals(Standing.TOP, BazaarOrders.standing(new Order(false, "COAL", 64, 10.1, 0, 1), p, 2));
        assertEquals(Standing.BEATEN, BazaarOrders.standing(new Order(false, "COAL", 64, 9.9, 0, 1), p, 2));
        assertEquals(Standing.TOP, BazaarOrders.standing(new Order(true, "COAL", 64, 20, 0, 1), p, 2));
        assertEquals(Standing.BEATEN, BazaarOrders.standing(new Order(true, "COAL", 9, 21, 0, 1), p, 2));
        assertEquals(Standing.NEWER, BazaarOrders.standing(new Order(true, "COAL", 9, 21, 0, 3), p, 2));
        assertEquals(Standing.READY, BazaarOrders.standing(new Order(true, "COAL", 9, 21, 100, 1), p, 2));
        assertEquals((50 + 9) / 100.0, BazaarOrders.hours(new Order(true, "COAL", 9, 21, 0, 1), p), 1e-9);
    }

    @Test void survivesARestart() {
        chat("[Bazaar] Buy Order Setup! 64x Coal for 640.5 coins.", 11);
        chat("[Bazaar] Sell Offer Setup! 2x Shard_Hideon:1 for 500 coins.", 12);
        Notebook book = new Notebook();
        orders.save(book);
        BazaarOrders again = new BazaarOrders();
        again.load(book);
        assertEquals(orders.all(), again.all());
        orders.sync(List.of());
        orders.save(book);
        assertTrue(book.under("bz.ordem.").isEmpty());
    }

    @Test void countsOnlyWhatWasBoughtToResell() {
        Notebook book = new Notebook();
        assertNull(FlipLog.chat(book, "[Bazaar] Claimed 113.8 coins from selling 64x Cobblestone at 1.8 each!", BazaarOrdersTest::id, 100)); // colhido, não comprado
        assertNull(FlipLog.chat(book, "[Bazaar] Claimed 10x Nessie Shard worth 2M coins bought for 200k each!", BazaarOrdersTest::id, 100));
        assertNull(FlipLog.chat(book, "[Bazaar] Bought 10x Nessie Shard for 2,200,000 coins!", BazaarOrdersTest::id, 100));
        assertEquals(1_000_000 - 210_000.0 * 4, FlipLog.chat(book, "[Bazaar] Claimed 1,000,000 coins from selling 4x Nessie Shard at 252,000 each!", BazaarOrdersTest::id, 100));
        assertEquals(16_000_000 * 16 / 20.0 - 210_000.0 * 16, FlipLog.chat(book, "[Bazaar] Sold 20x Nessie Shard for 16,000,000 coins!", BazaarOrdersTest::id, 170));
        assertEquals(0, FlipLog.day(book, 100)); // guardado por sessenta dias
        assertEquals(160_000 + 9_440_000, FlipLog.total(book));
        assertTrue(FlipLog.stock(book).isEmpty());
        assertEquals("NESSIE_SHARD", FlipLog.items(book).getFirst().id());
    }
}
