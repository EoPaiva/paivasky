package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.KuudraRun.Spot;
import java.util.List;
import org.junit.jupiter.api.Test;

class KuudraRunTest {
    private final KuudraRun run = new KuudraRun();

    private KuudraRun.Supply hear(String text, long now) { return run.hear(text, "Ana", -70, -120, now); }

    @Test void suppliesAreTimedFromTheStart() {
        hear("[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!", 1000);
        assertEquals(KuudraRun.Phase.SUPPLIES, run.phase());
        KuudraRun.Supply s = hear("[MVP+] Bia_2 recovered one of Elle's supplies! (3/6)", 21_000);
        assertEquals(new KuudraRun.Supply("Bia_2", 3, 6, 20_000), s);
        assertEquals("Caio", hear("Caio recovered one of Elle's supplies! (4/6)", 22_000).name());
        assertNull(hear("Party > Ana: recovered one of Elle's supplies! (4/6)", 22_000));
    }

    @Test void missingBoxAndWhatToDo() {
        assertNull(run.check(List.of()), "não esperou em lugar nenhum");
        hear("[NPC] Elle: Head over to the main platform, I will join you when I get a bite!", 0);
        assertTrue(KuudraRun.boxes("[NPC] Elle: Not again!"));
        double[] triangle = {-68, -120};
        double[] shop = {-80, -141};
        assertNull(run.check(List.of(triangle, shop)));
        assertEquals(Spot.SHOP, run.check(List.of(triangle)));
        assertEquals(Spot.TRIANGLE, run.check(List.of(shop)));
        hear("Party > [MVP+] Bia: No xCannon!", 5);
        assertEquals(Spot.CANNON, run.missing());
        assertTrue(run.plan().contains("Shop"), run.plan());
        hear("Party > Bia: No Slash!", 6);
        assertTrue(run.plan().contains("Square"), run.plan());
        run.leave();
        assertNull(run.plan());
    }

    @Test void everyStartHasAPlanForEveryMissingBox() {
        double[][] starts = {{-67, -122}, {-142, -151}, {-65, -87}, {-113, -68}};
        for (double[] at : starts) {
            KuudraRun one = new KuudraRun();
            one.hear("[NPC] Elle: Head over to the main platform, I will join you when I get a bite!", "Ana", at[0], at[1], 0);
            for (Spot s : Spot.values()) {
                one.hear("Party > Bia: No " + s.title + "!", "Ana", 0, 0, 1);
                assertEquals(s, one.missing());
                assertNotNull(one.plan());
            }
        }
    }

    @Test void ballistaAndFreshTools() {
        assertFalse(run.build("Building Progress 95% (3 Players Helping)", 5), "ainda não é a montagem");
        hear("[NPC] Elle: OMG! Great work collecting my supplies!", 0);
        assertFalse(run.build("Building Progress 40% (3 Players Helping)", 5));
        assertEquals(40, run.percent());
        assertEquals(3, run.builders());
        assertTrue(run.build("Building Progress 94% (2 Players Helping)", 5));
        assertFalse(run.build("Building Progress 96% (2 Players Helping)", 5), "avisa uma vez");
        hear("Your Fresh Tools Perk bonus doubles your building speed for the next 10 seconds!", 1000);
        hear("Party > [VIP] Bia: FRESH", 3000);
        assertEquals(9000L, run.fresh(2000).get("Ana"));
        assertEquals(List.of("Bia"), List.copyOf(run.fresh(11_500).keySet()));
        assertEquals(5, KuudraRun.tier(List.of("⏣ Kuudra's Hollow (T5)")));
        assertEquals(0, KuudraRun.tier(List.of("Hub")));
    }

    @Test void placesAndPearls() {
        assertEquals(Spot.SHOP, KuudraRun.received(-97.5, -111.5));
        assertEquals(Spot.CANNON, KuudraRun.received(-109.5, -105.5));
        assertNull(KuudraRun.received(0, 0));
        KuudraRun.Pearl square = KuudraRun.PEARLS.get(4);
        assertEquals(6, run.aims(square).size());
        hear("Party > Bia: No Shop!", 1);
        assertArrayEquals(new int[] {-146, 107, -60}, run.aims(square).getFirst());
        assertEquals(1, run.aims(square).size());
        assertEquals(3, run.aims(KuudraRun.PEARLS.get(3)).size());
    }

    @Test
    void timesAWholeFight() {
        KuudraRun run = new KuudraRun();
        run.hear("[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!", "Eu", 0, 0, 1000);
        run.hear("[NPC] Elle: OMG! Great work collecting my supplies!", "Eu", 0, 0, 31_000);
        assertNull(run.finished("K5"));
        run.hear("OrangeJosh was FINAL KILLED by Kuudra!", "Eu", 0, 0, 40_000);
        run.hear("Party > Ana: Bia was FINAL KILLED by Kuudra!", "Eu", 0, 0, 41_000);
        run.hear("[NPC] Elle: Phew! The Ballista is finally ready! It should be strong enough to tank Kuudra's blows now!", "Eu", 0, 0, 51_000);
        run.hear("                               KUUDRA DOWN!", "Eu", 0, 0, 91_000);
        RunLog.Run r = run.finished("K5");
        assertEquals(90_000, r.time);
        assertEquals(1, r.deaths);
        assertEquals(java.util.Map.of("supplies", 30_000L, "build", 20_000L, "fight", 40_000L), r.parts);
        run.leave();
        assertNull(run.finished("K5"));
        run.hear("KUUDRA DOWN!", "Eu", 0, 0, 1); // entrou no fim: não há tempo para guardar
        assertNull(run.finished("K5"));
    }
}
