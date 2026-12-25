package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AwayTextTest {
    @Test void callsForWhatNeedsAnAnswer() {
        for (String line : new String[] {"From [MVP+] Bia: vem", "From Bia: vem", "-----\n[VIP] Bia has invited you to join their party!\nYou have 60 seconds to accept. Click here to join!\n-----",
                "Bia has sent you a trade request. Click here to accept!", "Party Leader, [MVP++] Bia, summoned you to their server.", "[MVP+] Bia entered MM The Catacombs, Floor VII!",
                "Starting in 4 seconds.", "You were spawned in Limbo."}) assertTrue(AwayText.needsYou(line), line);
    }

    @Test void ignoresWhatOthersWrite() {
        for (String line : new String[] {"[MVP+] Bia: From Leo: oi", "Party > Bia: Starting in 4 seconds.", "To Bia: oi", "Bia: You were spawned in Limbo."}) assertFalse(AwayText.needsYou(line), line);
    }
}
