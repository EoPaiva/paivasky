package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Os sons que valem a pena para um aviso: os arquivos do jogador, os do mod e alguns do jogo. */
public final class ReadySounds {
    public static final String FILE = "arquivo:";

    private record Game(String id, String pt, String en) { }

    private static final List<Game> GAME = List.of(
            new Game("minecraft:block.note_block.pling", "Pling", "Pling"), new Game("minecraft:block.bell.use", "Sino", "Bell"),
            new Game("minecraft:item.goat_horn.sound.0", "Chifre de cabra", "Goat horn"), new Game("minecraft:event.raid.horn", "Trompa de invasão", "Raid horn"),
            new Game("minecraft:entity.goat.screaming.ambient", "Cabra gritando", "Screaming goat"), new Game("minecraft:entity.villager.no", "Aldeão: não", "Villager: no"),
            new Game("minecraft:entity.player.burp", "Arroto", "Burp"), new Game("minecraft:entity.cat.purreow", "Gato", "Cat"),
            new Game("minecraft:entity.ghast.scream", "Ghast gritando", "Ghast scream"), new Game("minecraft:entity.creeper.primed", "Creeper", "Creeper"),
            new Game("minecraft:entity.wither.spawn", "Wither nascendo", "Wither spawn"), new Game("minecraft:entity.ender_dragon.growl", "Rugido do dragão", "Dragon growl"),
            new Game("minecraft:block.anvil.land", "Bigorna caindo", "Anvil landing"), new Game("minecraft:entity.player.levelup", "Subir de nível", "Level up"));

    private ReadySounds() { }

    /** @param files os nomes dos arquivos na pasta do jogador */
    public static List<String> all(List<String> files) {
        List<String> all = new ArrayList<>();
        for (String f : files) all.add(FILE + f);
        for (Synth s : Synth.values()) all.add(s.id());
        for (Game g : GAME) all.add(g.id);
        return all;
    }

    /** O nome para mostrar, ou nulo se não é um destes. */
    public static String label(String id) {
        if (id.startsWith(FILE)) return id.substring(FILE.length()).replaceFirst("\\.[^.]+$", "");
        Synth s = Synth.of(id);
        if (s != null) return s.label();
        for (Game g : GAME) if (g.id.equals(id)) return t(g.pt, g.en);
        return null;
    }

    /** O nome de um arquivo da pasta, e nunca um caminho para fora dela. */
    public static boolean file(String id) { return id.startsWith(FILE) && id.length() <= 160 && plays(id) && id.substring(FILE.length()).chars().noneMatch(c -> c < ' ' || "/\\:*?\"<>|".indexOf(c) >= 0); }

    /** O que o mod sabe tocar. */
    public static boolean plays(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.endsWith(".ogg") || n.endsWith(".wav");
    }
}
