package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ShaftCallTest {
    private static final MineMap MAP = MineMap.load();

    private static ShaftCall.Call read(String text) { return ShaftCall.read(text, name -> true, "Paiva"); }

    @Test
    void theMessageHasThePlaceAndTheWay() {
        for (int vein : MAP.goals("Citrine Gemstone Collector")) {
            int[] at = MAP.floor(vein);
            String text = ShaftCall.text(MAP, at[0], at[1], at[2]);
            assertTrue(text.startsWith("x: " + at[0] + ", y: " + at[1] + ", z: " + at[2] + " | Mineshaft | /warp base > "), text);
            assertTrue(text.matches(".* > Citrine \\(\\d+ m\\)"), text);
            assertTrue(text.split(" > ").length <= 4, text);
            assertTrue(text.length() < 200, "o chat corta em 256: " + text);
        }
    }

    @Test
    void whoReceivesItGetsTheSamePlace() {
        String sent = ShaftCall.text(MAP, -86, 143, 261);
        ShaftCall.Call call = read("Party > [MVP+] Ana: " + sent);
        assertEquals("Ana", call.who());
        assertEquals(-86, call.at().x());
        assertEquals(143, call.at().y());
        assertEquals(261, call.at().z());
        assertEquals("Mineshaft", call.at().note("Party > [MVP+] Ana: " + sent), "a marca no mundo fica com o nome curto");
    }

    @Test
    void othersWaysOfSayingIt() {
        assertEquals("Beto", read("Party > Beto: mineshaft -20 130 380").who());
        assertEquals("Beto", read("Party > [VIP] Beto: x: -20, y: 130, z: 380 | Glacite Mineshaft portal").who());
    }

    @Test
    void whatIsNotACall() {
        assertNull(read("Party > [MVP+] Paiva: x: 1, y: 130, z: 380 | Mineshaft"), "o seu próprio aviso");
        assertNull(read("[MVP+] Ana: x: 1, y: 130, z: 380 | Mineshaft"), "chat de todos");
        assertNull(read("Guild > [MVP+] Ana: x: 1, y: 130, z: 380 | Mineshaft"), "guilda");
        assertNull(read("Party > [MVP+] Ana: x: 1, y: 130, z: 380"), "outra coordenada");
        assertNull(read("Party > [MVP+] Ana: entra no mineshaft"), "sem lugar");
        assertNull(read("WOW! You found a Glacite Mineshaft portal!"));
    }

    @Test
    void theStepsAreInOrder() {
        int[] at = MAP.floor(MAP.goals("Peridot Gemstone Collector").getFirst());
        MineMap.Way way = MAP.from(0.5, 128, 200.5).to(MAP.around(at[0], at[1], at[2]));
        List<String> steps = MAP.passes(way);
        assertTrue(steps.size() > 1, steps.toString());
        assertEquals(steps.size(), steps.stream().distinct().count());
        String text = ShaftCall.text(MAP, at[0], at[1], at[2]);
        assertTrue(text.contains(" > Peridot ("), text);
        System.out.println("[rota] " + text);
    }
}
