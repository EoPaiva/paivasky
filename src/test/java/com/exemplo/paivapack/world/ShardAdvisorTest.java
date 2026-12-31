package com.exemplo.paivapack.world;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.Attributes;
import com.exemplo.paivapack.core.Fusion;
import com.exemplo.paivapack.core.Prices;
import com.exemplo.paivapack.core.ShardGoals;
import com.exemplo.paivapack.core.Visits;
import com.exemplo.paivapack.world.ShardAdvisor.Advice;
import com.exemplo.paivapack.world.ShardAdvisor.Ask;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ShardAdvisorTest {
    /** Em cada shard: comprado + guardado + fabricado = gasto nas fusões + entregue + sobra. Nada aparece nem some. */
    @Test
    void nothingAppearsNorVanishes() {
        Fusion.Table table = ShardKeeper.table();
        Random r = new Random(5);
        int fused = 0;
        int spare = 0;
        for (int n = 0; n < 12; n++) {
            Map<String, Long> own = new HashMap<>();
            Map<String, Long> prices = new HashMap<>();
            for (var s : table.shards()) {
                if (r.nextInt(3) == 0) own.put(s.id(), (long) r.nextInt(40));
                prices.put(s.id(), 10_000L + r.nextInt(3_000_000));
            }
            Visits.Rates rates = new Visits.Rates() {
                @Override
                public double buy(String id, long count) { return prices.getOrDefault(id, 0L) * (double) count; }

                @Override
                public double sell(String id, long count) { return buy(id, count) * 0.9; }
            };
            var goal = ShardGoals.all().get(r.nextInt(ShardGoals.all().size()));
            Advice a = ShardAdvisor.make(new Ask(goal, 20_000_000, true, n % 3 == 0, true, true), own, Map.of(), Map.of(), Map.of(), Map.of(), false, true, rates);
            Map<String, Long> sum = new HashMap<>();
            a.buy().forEach((id, many) -> sum.merge(id, many, Long::sum));
            a.used().forEach((id, many) -> {
                sum.merge(id, many, Long::sum);
                assertTrue(many <= own.getOrDefault(id, 0L), id + ": gastou mais do que tem");
            });
            for (var s : a.steps()) {
                sum.merge(table.shards().get(s.out()).id(), s.times() * s.yields(), Long::sum);
                sum.merge(table.shards().get(s.a()).id(), -s.times() * table.shards().get(s.a()).need(), Long::sum);
                sum.merge(table.shards().get(s.b()).id(), -s.times() * table.shards().get(s.b()).need(), Long::sum);
            }
            a.cart().picks().forEach(c -> sum.merge(c.id(), -c.need(), Long::sum));
            a.spare().forEach((id, many) -> sum.merge(id, -many, Long::sum));
            sum.values().removeIf(v -> v == 0);
            assertEquals(Map.of(), sum, () -> goal.id() + " " + a.cart().picks() + "\nsteps " + a.steps().stream().filter(s -> (table.shards().get(s.out()).name() + table.shards().get(s.a()).name() + table.shards().get(s.b()).name()).contains("Leatherback")).toList() + "\nspare " + a.spare() + " used " + a.used() + " buy " + a.buy());
            fused += a.steps().size();
            spare += a.spare().size();
        }
        assertTrue(fused > 10 && spare > 0, "fusões " + fused + ", sobras " + spare);
    }
}
