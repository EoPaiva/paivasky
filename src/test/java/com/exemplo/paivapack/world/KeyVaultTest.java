package com.exemplo.paivapack.world;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

class KeyVaultTest {
    /** Guarda um texto de mentira no cofre do Windows, lê e apaga. */
    @Test
    @EnabledOnOs(OS.WINDOWS)
    void savesReadsAndDeletes() {
        String name = "teste-" + java.util.UUID.randomUUID();
        assertTrue(KeyVault.exists());
        assertNull(KeyVault.read(name));
        try {
            assertTrue(KeyVault.save(name, "isto-nao-e-uma-chave"));
            assertEquals("isto-nao-e-uma-chave", KeyVault.read(name));
            assertTrue(KeyVault.save(name, "outra"));
            assertEquals("outra", KeyVault.read(name));
        } finally {
            assertTrue(KeyVault.delete(name));
        }
        assertNull(KeyVault.read(name));
        assertFalse(KeyVault.delete(name));
    }
}
