package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigTest {
    @TempDir Path dir;

    private Config load() { return Config.load(dir.resolve("paivapack/opcoes.json"), dir.resolve("compactchat.txt")); }

    @Test void defaults() {
        Config c = load();
        assertTrue(c.keys && c.compactChat && c.search && c.buttons && c.equipment);
        assertEquals(Config.BUTTONS, c.inventory.size());
        assertEquals("/skills", c.inventory.getFirst().command);
        assertEquals("/craft", c.inventory.getLast().command);
    }

    @Test void survivesRestart() {
        Config c = load();
        c.shortcuts.add(new Shortcut("key.keyboard.g", true, false, false, "/warp garden"));
        c.inventory.getFirst().command = "";
        c.save();
        Config back = load();
        assertEquals("/warp garden", back.shortcuts.getFirst().command);
        assertTrue(back.shortcuts.getFirst().shift);
        assertEquals("", back.inventory.getFirst().command);
    }

    @Test void ownButtonsSurviveAndEmptyOnesDoNot() {
        Config c = load();
        c.inventory.add(new InventoryButton("bow", "/warp end"));
        c.inventory.add(new InventoryButton("clock", " "));
        c.inventory.add(new InventoryButton("", "/warp mines"));
        c.save();
        Config back = load();
        assertEquals(Config.BUTTONS + 2, back.inventory.size());
        assertEquals("/warp end", back.inventory.get(Config.BUTTONS).command);
        assertEquals("bow", back.inventory.get(Config.BUTTONS).icon);
        assertEquals(Config.OWN_ICON, back.inventory.getLast().icon);
        for (int i = 0; i < 50; i++) back.inventory.add(new InventoryButton("bow", "/pets"));
        back.save();
        assertEquals(Config.BUTTONS + Config.OWN_BUTTONS, load().inventory.size());
    }

    @Test void everyFunctionCanStayOff() {
        Config c = load();
        c.keys = c.compactChat = c.search = c.buttons = c.equipment = false;
        c.save();
        Config back = load();
        assertFalse(back.keys || back.compactChat || back.search || back.buttons || back.equipment);
    }

    @Test void oldFileGetsNewFunctions() throws Exception {
        Path file = dir.resolve("paivapack/opcoes.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "{\"keys\":false,\"aliases\":[null,{\"name\":\"g\"}],\"videoBackup\":null}");
        Config c = load();
        assertFalse(c.keys);
        assertTrue(c.aliasesOn && c.storageSearch && c.chestValue && c.cooldowns && c.coords && c.bossCoords);
        assertFalse(c.chatFilter || c.lightVideo || c.saveInBackground); // só por escolha do jogador
        assertEquals("", c.aliases.getFirst().command);
        assertTrue(c.videoBackup.isEmpty());
    }

    @Test void keepsOldCompactChatChoice() throws Exception {
        Files.writeString(dir.resolve("compactchat.txt"), "desligado");
        Config c = load();
        assertFalse(c.compactChat);
        c.compactChat = true;
        c.save();
        assertTrue(load().compactChat); // depois da primeira vez vale a opção nova
    }

    @Test void brokenFileIsKept() throws Exception {
        Path file = dir.resolve("paivapack/opcoes.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "{ quebrado");
        load().save();
        try (var files = Files.list(file.getParent())) {
            assertTrue(files.anyMatch(f -> f.toString().contains("corrompido")));
        }
        assertEquals(Config.BUTTONS, load().inventory.size());
    }

    @Test void incompleteFileIsFilledIn() throws Exception {
        Path file = dir.resolve("paivapack/opcoes.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "{\"shortcuts\":[null,{\"command\":\"/pets\"}],\"inventory\":[{\"command\":\"/ec\"},null]}");
        Config c = load();
        assertEquals(1, c.shortcuts.size());
        assertEquals("", c.shortcuts.getFirst().key);
        assertEquals("/ec", c.inventory.getFirst().command);
        assertEquals("/collection", c.inventory.get(1).command);
        assertEquals(Config.BUTTONS, c.inventory.size());
    }
}
