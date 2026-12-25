package com.exemplo.paivapack.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Se o time tem a chave da próxima porta fechada. */
public final class DoorKey {
    private static final Pattern FOUND = Pattern.compile("RIGHT CLICK on (the BLOOD DOOR|a WITHER door) to open it\\..*");
    private static final Pattern USED = Pattern.compile("(\\w+) opened a WITHER door!|The BLOOD DOOR has been opened!");

    /** A cor da porta que a chave abre, ou zero sem chave. */
    private byte opens;
    private String opener = "";

    public boolean held() { return opens != 0; }

    public boolean opens(DungeonGrid.Door door) { return held() && door.color() == opens; }

    /** @param line do chat, sem cores */
    public void read(String line) {
        Matcher m = FOUND.matcher(line);
        if (m.matches()) opens = m.group(1).endsWith("DOOR") ? DungeonGrid.BLOOD : DungeonGrid.WITHER;
        else if ((m = USED.matcher(line)).matches()) {
            opens = 0;
            if (m.group(1) != null) opener = m.group(1);
        }
    }

    /** Quem abriu a última porta do Wither, ou vazio. */
    public String opener() { return opener; }

    public void clear() {
        opens = 0;
        opener = "";
    }
}
