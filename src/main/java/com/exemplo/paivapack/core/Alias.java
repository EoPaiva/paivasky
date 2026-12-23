package com.exemplo.paivapack.core;

/** Comando curto: o que se digita e o que é enviado. */
public final class Alias {
    public String name = "";
    public String command = "";

    Alias() { }

    public Alias(String name, String command) {
        this.name = name;
        this.command = command;
    }
}
