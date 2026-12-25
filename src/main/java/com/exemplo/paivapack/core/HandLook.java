package com.exemplo.paivapack.core;

/** Como o item aparece na mão do jogador, só na tela dele. */
public final class HandLook {
    public static final int NO_SHORTBOW = 1;
    public static final int NO_SWING = 2;

    public double size = 1;
    /** Para fora, para cima e para perto. */
    public double x;
    public double y;
    public double z;
    /** Em graus. */
    public double turnX;
    public double turnY;
    public double turnZ;

    /** Zero é o golpe normal do jogo. */
    public int swing;
    /** O tamanho do movimento do golpe. */
    public double arc = 1;
    public double speed = 1;
    /** O golpe não acelera com Haste. */
    public boolean steady;
    /** A mão não atrasa quando a câmera vira. */
    public boolean still;
    /** O item novo aparece na hora, sem a mão descer e subir. */
    public boolean instant;

    /** Um item na mão balança com o golpe? */
    public boolean swings(boolean shortbow) { return swing != NO_SWING && !(shortbow && swing == NO_SHORTBOW); }

    /**
     * Quantos ticks o golpe dura.
     *
     * @param now o que o jogo contou, já com Haste
     * @param plain sem nenhum efeito
     */
    public int ticks(int now, int plain) { return Math.max(1, (int) Math.round((steady ? plain : now) / speed)); }

    public HandLook fix() {
        size = within(size, 0.1, 2.5, 1);
        x = within(x, -2, 2, 0);
        y = within(y, -2, 2, 0);
        z = within(z, -2, 2, 0);
        turnX = within(turnX, -90, 90, 0);
        turnY = within(turnY, -90, 90, 0);
        turnZ = within(turnZ, -90, 90, 0);
        arc = within(arc, 0, 2, 1);
        speed = within(speed, 0.4, 3, 1);
        if (swing < 0 || swing > NO_SWING) swing = 0;
        return this;
    }

    static double within(double v, double least, double most, double normal) { return Double.isFinite(v) ? Math.clamp(v, least, most) : normal; }
}
