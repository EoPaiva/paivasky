package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.*;

import com.exemplo.paivapack.core.DiscordCard.Now;
import com.exemplo.paivapack.core.DiscordCard.Scene;
import com.exemplo.paivapack.core.Layouts.Activity;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DiscordCardTest {
    private static DiscordCard card(Now now, boolean place) { return DiscordCard.of(now, place, true, "0.3.17-alpha", 1000, 0); }

    private static Now in(String area, String floor, String slayer, Activity... doing) { return new Now(true, true, area, floor, slayer, List.of(doing)); }

    @AfterEach
    void back() { Words.use("pt", ""); }

    @Test
    void saysWhatThePlayerIsDoing() {
        Words.use("pt", "");
        assertEquals("No menu principal", card(Now.MENU, true).details());
        assertEquals("Na dungeon: M7", card(in("Catacombs", "M7", "", Activity.DUNGEON), true).details());
        assertEquals("Na dungeon", card(in("Catacombs", "qualquer", "", Activity.DUNGEON), true).details());
        assertEquals("Contra o Kuudra: T5", card(in("Kuudra", "T5", "", Activity.KUUDRA), true).details());
        assertEquals("Slayer: Voidgloom Seraph", card(in("The End", "", "Voidgloom Seraph", Activity.SLAYER, Activity.COMBAT), true).details());
        assertEquals("Pescando: Crimson Isle", card(in("Crimson Isle", "", "", Activity.FISHING, Activity.COMBAT), true).details());
        assertEquals(Scene.FISH, card(in("Crimson Isle", "", "", Activity.FISHING, Activity.COMBAT), true).scene());
        assertEquals("Explorando: Hub", card(in("Hub", "", ""), true).details());
        assertEquals(Scene.MARKET, card(in("Hub", "", ""), true).scene());
        Words.use("en", "");
        assertEquals("Mining: Dwarven Mines", card(in("Dwarven Mines", "", "", Activity.MINING), true).details());
    }

    /** Um texto de outro jogador no Tab não pode sair do PC. */
    @Test
    void neverSendsAnUnknownNameOrAHiddenPlace() {
        for (Activity a : Activity.values()) for (boolean place : new boolean[] {true, false}) {
            for (boolean titled : new boolean[] {true, false}) {
                String all = card(in("Ilha do Fulano", "Fulano", "Fulano", a), place).json(titled).toString();
                assertFalse(all.contains("Fulano"), all);
            }
        }
        String hidden = card(in("Catacombs", "M7", "", Activity.DUNGEON), false).json(true).toString();
        assertFalse(hidden.contains("Catacombs") || hidden.contains("M7") || hidden.contains("ungeon"), hidden);
        assertFalse(card(new Now(true, false, "Hub", "", "", List.of()), true).details().contains("Hub"));
    }

    /** Os limites do Discord: 2 a 128 letras em cada linha, 1 a 32 no botão, dois botões no máximo. */
    @Test
    void everythingFitsInBothLanguages() {
        for (boolean english : new boolean[] {false, true}) for (Activity a : Activity.values()) for (int turn = 0; turn < 5; turn++) {
            Words.use(english ? "en" : "pt", "");
            JsonObject all = DiscordCard.of(in("The Farming Islands", "", "Tarantula Broodfather", a), true, true, "0.3.17-alpha", 5, turn * DiscordCard.TURN).json(true);
            for (String line : List.of("details", "state")) {
                String s = all.get(line).getAsString();
                assertTrue(s.length() >= 2 && s.length() <= 40, s); // mais que isso quebra a linha no perfil pequeno
            }
            var buttons = all.getAsJsonArray("buttons");
            assertEquals(2, buttons.size());
            for (var b : buttons) assertTrue(b.getAsJsonObject().get("label").getAsString().length() <= 32);
            assertEquals(DiscordCard.INVITE, buttons.get(0).getAsJsonObject().get("url").getAsString());
            assertEquals(DiscordCard.INVITE, all.getAsJsonObject("assets").get("large_url").getAsString());
            assertTrue(all.getAsJsonObject("assets").get("large_image").getAsString().matches("https://paivasky-mod\\.vercel\\.app/discord/(inicio|dungeon|mineracao|pesca|fazenda|mercado)\\.webp"));
        }
    }

    @Test
    void theButtonsCanBeTurnedOff() {
        String plain = DiscordCard.of(Now.MENU, true, false, "0.3.17-alpha", 5, 0).json(true).toString();
        assertFalse(plain.contains("discord.gg") || plain.contains("buttons"), plain);
    }

    @Test
    void theLineBelowChangesSlowly() {
        DiscordCard a = DiscordCard.of(Now.MENU, true, true, "1", 5, 0);
        assertEquals(a, DiscordCard.of(Now.MENU, true, true, "1", 5, DiscordCard.TURN - 1));
        assertNotEquals(a, DiscordCard.of(Now.MENU, true, true, "1", 5, DiscordCard.TURN));
    }

    // ---- a conversa

    private static final class Fake implements DiscordWire.Pipe {
        final ArrayDeque<Byte> in = new ArrayDeque<>();
        final List<String> out = new ArrayList<>();
        final List<Integer> kinds = new ArrayList<>();

        void say(int kind, String text) {
            byte[] b = text.getBytes(StandardCharsets.UTF_8);
            for (byte x : ByteBuffer.allocate(8 + b.length).order(ByteOrder.LITTLE_ENDIAN).putInt(kind).putInt(b.length).put(b).array()) in.add(x);
        }

        @Override
        public void write(byte[] all) {
            ByteBuffer b = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN);
            kinds.add(b.getInt());
            assertEquals(all.length - 8, b.getInt(), "o tamanho é em bytes, com acento e tudo");
            out.add(new String(all, 8, all.length - 8, StandardCharsets.UTF_8));
        }

        @Override
        public int available() { return in.size(); }

        @Override
        public void read(byte[] into) { for (int i = 0; i < into.length; i++) into[i] = in.remove(); }

        @Override
        public void close() { }
    }

    @Test
    void talksLikeTheDocumentation() throws Exception {
        Fake f = new Fake();
        DiscordWire wire = new DiscordWire(f);
        f.say(1, "{\"cmd\":\"DISPATCH\",\"evt\":\"READY\",\"data\":{\"v\":1}}");
        wire.hello(DiscordCard.APP, 500);
        assertEquals("{\"v\":1,\"client_id\":\"" + DiscordCard.APP + "\"}", f.out.getFirst());
        wire.show(card(in("Dwarven Mines", "", "", Activity.MINING), true), true, 42);
        JsonObject sent = JsonParser.parseString(f.out.get(1)).getAsJsonObject();
        assertEquals("SET_ACTIVITY", sent.get("cmd").getAsString());
        assertEquals(42, sent.getAsJsonObject("args").get("pid").getAsInt());
        assertEquals("Minerando: Dwarven Mines", sent.getAsJsonObject("args").getAsJsonObject("activity").get("details").getAsString());
        f.say(3, "{\"oi\":1}");
        wire.listen();
        assertEquals(List.of(0, 1, 4), f.kinds);
        assertEquals("{\"oi\":1}", f.out.get(2));
        assertNull(wire.refused());
        f.say(1, "{\"cmd\":\"SET_ACTIVITY\",\"evt\":\"ERROR\",\"data\":{\"code\":4000}}");
        wire.listen();
        assertTrue(wire.refused().contains("4000"));
        wire.show(null, true, 42);
        assertFalse(f.out.getLast().contains("activity\""), "sem cartão, o Discord apaga o que estava lá");
    }

    /** Com ou sem o título, quem vê sabe que é do Hypixel SkyBlock. */
    @Test
    void alwaysSaysWhichGameItIs() throws Exception {
        DiscordCard c = card(in("Catacombs", "M7", "", Activity.DUNGEON), true);
        assertEquals("PaivaSky Hypixel SkyBlock", c.json(true).get("name").getAsString());
        assertEquals("Na dungeon: M7", c.json(true).get("details").getAsString());
        assertFalse(c.json(false).has("name"));
        assertEquals("Hypixel SkyBlock", c.json(false).get("details").getAsString());
        assertEquals("Na dungeon: M7", c.json(false).get("state").getAsString());
        Fake f = new Fake();
        DiscordWire wire = new DiscordWire(f);
        assertNull(wire.titled());
        f.say(1, "{\"cmd\":\"SET_ACTIVITY\",\"evt\":null,\"data\":{\"name\":\"PaivaSky Hypixel SkyBlock\"}}");
        wire.listen();
        assertEquals(true, wire.titled());
        f.say(1, "{\"cmd\":\"SET_ACTIVITY\",\"evt\":null,\"data\":{\"name\":\"PaivaSky\"}}");
        wire.listen();
        assertEquals(false, wire.titled(), "este Discord ignorou o nosso título");
        wire.retry();
        assertNull(wire.titled());
        f.say(1, "{\"cmd\":\"SET_ACTIVITY\",\"evt\":null,\"data\":null}");
        wire.listen();
        assertNull(wire.titled());
    }

    @Test
    void stopsWhenDiscordDoes() {
        Fake f = new Fake();
        assertThrows(IOException.class, () -> new DiscordWire(f).hello(DiscordCard.APP, 60), "ninguém respondeu");
        f.say(2, "{\"code\":4000}");
        assertThrows(IOException.class, () -> new DiscordWire(f).hello(DiscordCard.APP, 500));
        f.say(1, "x");
        f.in.clear();
        for (byte b : new byte[] {1, 0, 0, 0, -1, -1, -1, 127}) f.in.add(b);
        assertThrows(IOException.class, () -> new DiscordWire(f).listen(), "um tamanho absurdo não vira memória");
    }
}
