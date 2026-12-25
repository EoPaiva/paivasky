package com.exemplo.paivapack.world;

import com.exemplo.paivapack.PaivaPack;
import java.util.List;
import java.util.Map;

/** Cala o barulho repetido dos mobs onde se faz slayer. */
public final class MobSounds {
    private static final Map<String, List<String>> LOUD = Map.of(
            "The End", List.of("entity.enderman."),
            "Crimson Isle", List.of("entity.blaze.", "entity.ghast.shoot", "block.fire.ambient", "block.lava.pop", "entity.lightning_bolt."),
            "The Park", List.of("entity.wolf."), "Hub", List.of("entity.wolf."),
            "Spider's Den", List.of("entity.spider.", "entity.silverfish.", "entity.skeleton."));

    private MobSounds() { }

    public static boolean mutes(String sound) {
        if (!SkyBlock.active()) return false;
        if (PaivaPack.config().forestSounds && Forest.mutes(sound)) return true;
        if (PaivaPack.config().quietSecrets && SkyBlock.inDungeon() && (sound.startsWith("block.chest.") || sound.equals("block.lever.click"))) return true;
        if (!PaivaPack.config().mobSounds) return false;
        for (String s : LOUD.getOrDefault(SkyBlock.area(), List.of())) if (sound.startsWith(s)) return true;
        return false;
    }
}
