package com.exemplo.paivapack.core;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** O wiki oficial fechou em julho de 2026. O da comunidade abre a página direto quando o nome procurado é o dela. */
public final class Wiki {
    private Wiki() { }

    public static String page(String name) {
        String clean = name.replaceAll("§.", "").replaceAll("[^\\p{ASCII}]", "").strip();
        return "https://hypixelskyblock.minecraft.wiki/index.php?search=" + URLEncoder.encode(clean, StandardCharsets.UTF_8);
    }
}
