package com.exemplo.paivapack.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemplo.paivapack.core.ConfigFile.Part;
import com.exemplo.paivapack.core.ConfigFile.Read;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ConfigFileTest {
    private static Config config() {
        Config c = new Config();
        c.fill();
        return c;
    }

    /** Um campo novo precisa ser posto em uma parte: esquecido, ele sumiria do arquivo ou vazaria sem ninguém decidir. */
    @Test
    void everyFieldHasOnePlace() {
        for (var f : Config.class.getFields()) {
            if (Modifier.isStatic(f.getModifiers())) continue;
            long places = Arrays.stream(Part.values()).filter(p -> p.fields.contains(f.getName())).count() + (ConfigFile.KEPT.contains(f.getName()) ? 1 : 0);
            if (f.getType() == boolean.class) assertTrue(places == 0 || ConfigFile.KEPT.contains(f.getName()), f.getName());
            else assertEquals(1, places, f.getName());
        }
        for (Part p : Part.values()) for (String f : p.fields) assertFalse(has(f), f);
        for (String f : ConfigFile.KEPT) assertFalse(has(f), f);
    }

    private static boolean has(String field) { return Arrays.stream(Config.class.getFields()).noneMatch(f -> f.getName().equals(field)); }

    @Test
    void goesAndComesBack() {
        Config mine = config();
        mine.menuDark = 0.55;
        mine.look("bolsa").size = 1.4;
        mine.aliases.add(new Alias("g", "warp garden"));
        mine.places.add(new SavedPlace("Mina", 1, 2, 3, "Hub"));
        mine.fullBright = true;
        Read read = ConfigFile.read(ConfigFile.write(mine, "1.0"));
        assertNotNull(read);
        assertEquals("1.0", read.version());
        assertEquals(true, read.on("fullBright"));

        Config other = config();
        assertEquals(2, read.changes(other, Part.SETTINGS));
        assertEquals(1, read.changes(other, Part.COMMANDS));
        assertEquals(1, read.changes(other, Part.LISTS));
        read.take(other, Part.SETTINGS);
        assertEquals(0.55, other.menuDark);
        assertEquals(1.4, other.look("bolsa").size);
        assertTrue(other.aliases.isEmpty() && other.places.isEmpty(), "só a parte escolhida");
        read.take(other, Part.COMMANDS);
        read.take(other, Part.LISTS);
        assertEquals("warp garden", other.aliases.getFirst().command);
        assertEquals("Mina", other.places.getFirst().name);
        for (Part p : Part.values()) assertEquals(0, read.changes(other, p), p.name());
    }

    @Test
    void privateThingsNeverLeaveNorEnter() {
        Config mine = config();
        mine.recentPlayers.add("Fulano");
        mine.signHistory.add("hyperion");
        mine.profileServer = "https://meu.exemplo";
        String text = ConfigFile.write(mine, "1.0");
        for (String secret : new String[] {"Fulano", "hyperion", "meu.exemplo", "videoBackup"}) assertFalse(text.contains(secret), secret);
        // um arquivo feito à mão que tenta mandar as buscas para outro servidor
        Read read = ConfigFile.read(text.replace("\"options\": {", "\"options\": {\n\"profileServer\": \"https://mau.exemplo\",\"lightVideo\": true,"));
        assertNotNull(read);
        Config other = config();
        for (Part p : Part.values()) read.take(other, p);
        assertEquals("", other.profileServer);
        assertNull(read.on("lightVideo"));
    }

    @Test
    void aFileMadeToFreezeTheScreenIsRefused() {
        Config c = config();
        c.aliases.add(new Alias("g", "x".repeat(500)));
        assertNotNull(ConfigFile.read(ConfigFile.write(c, "")));
        c.aliases.add(new Alias("h", "x".repeat(5000)));
        assertNull(ConfigFile.read(ConfigFile.write(c, "")), "texto gigante");
        c.aliases.removeLast();
        c.itemNames.put("HYPERION", "x".repeat(5000));
        assertNull(ConfigFile.read(ConfigFile.write(c, "")), "nome gigante");
        c.itemNames.clear();
        assertEquals("", ConfigFile.read(ConfigFile.write(c, "9".repeat(9000))).version());
        for (int i = 0; i < 1100; i++) c.chatHidden.add(new Alias("a" + i, ""));
        assertNull(ConfigFile.read(ConfigFile.write(c, "")), "lista gigante");
    }

    /** O que o mod aceita gravar tem de voltar: um nome com cor em cada letra, e a cópia do desfazer sem limite nenhum. */
    @Test
    void whatTheModWritesAlwaysComesBack() {
        Config c = config();
        c.itemNames.put("HYPERION", "x".repeat(60 * 19));
        assertNotNull(ConfigFile.read(ConfigFile.write(c, "")), "nome todo colorido");
        c.aliases.add(new Alias("h", "x".repeat(5000)));
        String copy = ConfigFile.write(c, "");
        assertNull(ConfigFile.read(copy));
        Config back = config();
        ConfigFile.own(copy).take(back, Part.COMMANDS);
        assertEquals(5000, back.aliases.getLast().command.length());
    }

    /** Quem aceita só as listas não pode perder o que protege nem ganhar regra de chat. */
    @Test
    void protectionsAndChatRulesAreApart() {
        Config file = config();
        file.chatHidden.add(new Alias("golpe", ""));
        file.dailyTasks.add("Regar");
        Config mine = config();
        mine.protectedItems.add("HYPERION");
        mine.reserve = 5_000_000;
        Read read = ConfigFile.read(ConfigFile.write(file, "1.0"));
        for (Part p : new Part[] {Part.SETTINGS, Part.COMMANDS, Part.LISTS}) read.take(mine, p);
        assertEquals("Regar", mine.dailyTasks.getFirst());
        assertTrue(mine.protectedItems.contains("HYPERION") && mine.reserve == 5_000_000 && mine.chatHidden.isEmpty());
        read.take(mine, Part.CHAT);
        read.take(mine, Part.GUARDS);
        assertEquals("golpe", mine.chatHidden.getFirst().name);
        assertTrue(mine.protectedItems.isEmpty());
    }

    @Test
    void whatIsMissingOrBrokenStaysAsItWas() {
        Config mine = config();
        mine.menuDark = 0.5;
        mine.chatWide = 700;
        Read old = ConfigFile.read("{\"paivasky\":\"config\",\"options\":{\"chatWide\":99999}}");
        assertNotNull(old);
        old.take(mine, Part.SETTINGS);
        assertEquals(0.5, mine.menuDark);
        assertEquals(Config.CHAT_WIDE[1], mine.chatWide, "fora do limite volta para dentro");
        assertNull(old.on("fullBright"));
        for (String bad : new String[] {null, "", "oi", "[]", "{}", "{\"paivasky\":\"config\"}", "{\"paivasky\":1,\"options\":{}}", "{\"paivasky\":\"config\",\"options\":{\"chatWide\":\"muito\"}}", "{\"paivasky\":\"config\",\"options\":[]}",
                "{\"paivasky\":\"config\",\"options\":{\"looks\":3}}", "x".repeat(ConfigFile.LIMIT + 1)}) assertNull(ConfigFile.read(bad), bad == null ? "nulo" : bad.substring(0, Math.min(60, bad.length())));
    }
}
