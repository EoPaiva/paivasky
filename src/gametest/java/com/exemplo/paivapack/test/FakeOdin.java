package com.exemplo.paivapack.test;

/** Liga, nos testes, os mesmos encaixes que o Odin e o OdinClient (BSD-3-Clause) usam no mouse, na câmera e no chat. O mod deles não é baixado nem executado. */
public final class FakeOdin {
    public static boolean cursor;
    /** Zero é desligada. */
    public static double distance;
    /** A distância do Odin quando ele entra antes do PaivaSky. */
    public static double first;
    public static boolean clip;
    public static boolean front;
    public static boolean holdsChat;

    private FakeOdin() { }

    public static void off() {
        cursor = clip = front = holdsChat = false;
        distance = first = 0;
    }
}
