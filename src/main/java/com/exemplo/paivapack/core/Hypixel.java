package com.exemplo.paivapack.core;

import java.util.Locale;

public final class Hypixel {
    private Hypixel() { }

    public static boolean isAddress(String address) {
        if (address == null) return false;
        String host = address.strip().toLowerCase(Locale.ROOT).replaceFirst(":\\d+$", "").replaceFirst("\\.$", "");
        return host.equals("hypixel.net") || host.endsWith(".hypixel.net");
    }
}
