package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.exemplo.paivapack.core.Refill.Need;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RefillTest {
    @Test
    void asksOnlyForWhatIsMissing() {
        assertEquals(List.of(new Need("ENDER_PEARL", 4, 12), new Need("SPIRIT_LEAP", 0, 16)), Refill.needs(Map.of("ENDER_PEARL", 4L, "SUPERBOOM_TNT", 64L)));
        assertEquals(List.of(), Refill.needs(Map.of("ENDER_PEARL", 30L, "SPIRIT_LEAP", 16L, "SUPERBOOM_TNT", 64L)));
    }

    @Test
    void oneItemByItsCommand() {
        assertEquals(new Need("SUPERBOOM_TNT", 10, 54), Refill.need("SUPERBOOM_TNT", Map.of("SUPERBOOM_TNT", 10L)));
        assertNull(Refill.need("SUPERBOOM_TNT", Map.of("SUPERBOOM_TNT", 64L)));
        assertEquals("gfs ENDER_PEARL 12", new Need("ENDER_PEARL", 4, 12).command());
    }
}
