package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.exemplo.paivapack.core.ScrappyFoods.Food;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ScrappyFoodsTest {
    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2), C = new UUID(0, 3);
    private final ScrappyFoods foods = new ScrappyFoods();

    @Test
    void theThreeTogetherSayWhichIsWhich() {
        foods.see(Map.of(A, 106, B, 100, C, 103), List.of(101, 102));
        assertEquals(Food.LILY, foods.food(A));
        assertEquals(Food.WHEAT, foods.food(B));
        assertEquals(Food.FISH, foods.food(C));
    }

    @Test
    void oneAloneIsNotEnough() {
        foods.see(Map.of(A, 100), List.of());
        assertNull(foods.food(A));
    }

    @Test
    void theOthersAroundCloseTheDoubt() {
        foods.see(Map.of(A, 100), List.of(103, 97)); // nem antes nem depois cabe outro Scrappy
        assertNull(foods.food(A));
        ScrappyFoods next = new ScrappyFoods();
        next.see(Map.of(A, 100), List.of(97));
        assertEquals(Food.WHEAT, next.food(A));
    }

    @Test
    void aNewRunStartsFromZero() {
        foods.see(Map.of(A, 106, B, 100, C, 103), List.of());
        foods.clear();
        assertNull(foods.food(A));
        foods.see(Map.of(A, 200, B, 203, C, 206), List.of());
        assertEquals(Food.WHEAT, foods.food(A));
    }

    @Test
    void thePlaceHasAName() {
        assertEquals(Words.t("Carrinho 1", "Cart 1"), ScrappyFoods.place(-129, 81, 34));
        assertEquals("10 20 -31", ScrappyFoods.place(10.5, 20, -30.2));
    }
}
