package com.exemplo.paivapack.world;

import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** Reconhece uma cabeça pela imagem dela. */
final class Skins {
    private static final Pattern TEXTURE = Pattern.compile("texture/([0-9a-f]+)");
    private static final int MAX = 500;
    private static final Map<String, String> known = new HashMap<>();

    private Skins() { }

    /** O código da imagem, ou vazio. */
    static String of(ItemStack head) {
        var profile = head.get(DataComponents.PROFILE);
        if (profile == null) return "";
        for (var p : profile.partialProfile().properties().get("textures")) {
            if (known.size() > MAX) known.clear();
            return known.computeIfAbsent(p.value(), Skins::read);
        }
        return "";
    }

    /** O mesmo para um jogador. */
    static String of(GameProfile profile) {
        for (var p : profile.properties().get("textures")) return known.computeIfAbsent(p.value(), Skins::read);
        return "";
    }

    private static String read(String value) {
        try {
            Matcher m = TEXTURE.matcher(new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8));
            return m.find() ? m.group(1) : "";
        } catch (IllegalArgumentException e) {
            return "";
        }
    }
}
