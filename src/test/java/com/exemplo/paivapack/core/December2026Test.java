package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** O que mudou de nome na versão 0.28 do SkyBlock, de dezembro de 2026. */
class December2026Test {
    @Test
    void theOldIslandNameBecomesTheNewOne() {
        assertEquals("Golemforge", TabInfo.parse(List.of("Area: Gold Mine")).area());
        assertEquals("Golemforge", TabInfo.parse(List.of("Area: Golemforge")).area());
        assertEquals("Deep Caverns", TabInfo.parse(List.of("Area: Deep Caverns")).area());
    }

    @Test
    void theRebuiltIslandHasItsSoulsAndItsPeople() {
        String here = TabInfo.parse(List.of("Area: Golemforge")).area();
        assertEquals(15, Places.souls(here).size());
        assertEquals(22, Places.souls("Deep Caverns").size());
        assertEquals("Golemforge", Places.npc("Rusty", here, 0, 70, -270).area());
        assertTrue(Places.npcs().stream().noneMatch(n -> n.area().equals("Gold Mine")));
    }

    @Test
    void whatWasSavedWithTheOldNameStillWorks(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("recados.json");
        Files.writeString(file, "[{\"text\":\"falar com a Rusty\",\"place\":\"Gold Mine\"}]");
        assertEquals("falar com a Rusty", Memos.load(file).arrive("Golemforge", 60_000).getFirst().text);
        var saved = SavedPlace.clean(new java.util.ArrayList<>(List.of(new SavedPlace("loja", 1, 2, 3, "Gold Mine"))));
        assertEquals("Golemforge", saved.getFirst().area);
        for (String word : List.of("gold", "gold mine", "golemforge")) {
            Memos memos = new Memos();
            memos.write(word + ": ver algo", 0);
            assertEquals("Golemforge", memos.all().getFirst().place, word);
        }
    }

    @Test
    void theNewWolfBossIsKnown() {
        assertEquals(new CombatText.Health("Packmaster Soul", 60_000_000, 0), CombatText.health("☠ Packmaster Soul 60M❤"));
        assertEquals("Sven Packmaster V", CombatText.quest(List.of("Slayer Quest", "Sven Packmaster V")));
        assertEquals("Packmaster Soul V", CombatText.quest(List.of("Slayer Quest", "Packmaster Soul V")));
    }

    @Test
    void theNewWolfDropsAreInTheAlbum() {
        for (String name : List.of("Plasma Nucleus", "Ever Regenerating Heart", "Nature Spirit", "Pointy Eye", "Soul of the Omega"))
            assertEquals(1, DropList.all().stream().filter(t -> t.name().equals(name)).count(), name);
    }

    @Test
    void theNewHubCreaturesAreRecognised() {
        SeaCreatures sea = SeaCreatures.load();
        assertEquals("Outpost Protector", sea.fromChat("You have awoken the Outpost Protector, prepare for a battle!").name());
        assertEquals("Hub Guardian", sea.fromChat("You've discovered a Hub Guardian of the sea.").name());
        assertEquals("MYTHIC", sea.fromChat("The Water Hydra has come to test your strength.").rarity());
    }

    private static DropList.Thing pet(String name, String tier) { return DropList.find(name, tier); }

    @Test
    void petsThatOnlyDropCommonNow() {
        for (String name : List.of("Scatha", "Bal", "Megalodon", "Flying Fish", "Squid", "Slug")) {
            assertTrue(DropList.listed(pet(name, "COMMON"), Set.of(), Set.of()), name);
            assertFalse(DropList.listed(pet(name, "LEGENDARY"), Set.of(), Set.of()), name);
        }
        // Quem já tem, ou o amigo que tem, continua vendo
        var old = pet("Scatha", "LEGENDARY");
        assertEquals(83, old.number());
        assertTrue(DropList.listed(old, Set.of(old), Set.of()));
        assertTrue(DropList.listed(old, Set.of(), Set.of(old)));
        assertTrue(DropList.listed(pet("Baby Yeti", "EPIC"), Set.of(), Set.of()));
    }

    @Test
    void aCommonPetOfTheAlbumIsARareDrop() {
        assertTrue(DropText.read("PET DROP! Scatha (+168% Magic Find)", "§6§lPET DROP! §fScatha §b(+168% Magic Find)", "Ana").rarest());
        assertFalse(DropText.read("PET DROP! Rabbit", "§6§lPET DROP! §fRabbit", "Ana").rarest());
        assertFalse(DropText.read("PET DROP! Baby Yeti", "§6§lPET DROP! §5Baby Yeti", "Ana").rarest());
    }
}
