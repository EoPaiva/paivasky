package com.exemplo.paivapack.world;

/** Números para os testes no jogo. */
public final class Checks {
    private Checks() { }

    public static int logs() { return Forest.marked(); }

    public static net.minecraft.core.BlockPos egg() { return Season.egg(); }

    public static String carnival() { return Carnival.state(); }

    public static int plants() { return Plants.count(); }
}
