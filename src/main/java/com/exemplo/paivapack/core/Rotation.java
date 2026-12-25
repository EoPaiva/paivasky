package com.exemplo.paivapack.core;

/** Para que lado a sala da dungeon está virada. O canto é o bloco de terracota azul no teto. */
public enum Rotation {
    NORTH(15, 15), SOUTH(-15, -15), WEST(15, -15), EAST(-15, 15);

    /** Onde fica o canto, a partir do centro. */
    public final int cornerX;
    public final int cornerZ;

    Rotation(int cornerX, int cornerZ) {
        this.cornerX = cornerX;
        this.cornerZ = cornerZ;
    }

    public int[] toWorld(int cx, int cz, int x, int z) {
        double[] p = toWorld((double) cx, cz, x, z);
        return new int[] {(int) p[0], (int) p[1]};
    }

    public double[] toWorld(double cx, double cz, double x, double z) {
        return switch (this) {
            case SOUTH -> new double[] {cx + x, cz + z};
            case WEST -> new double[] {cx - z, cz + x};
            case NORTH -> new double[] {cx - x, cz - z};
            case EAST -> new double[] {cx + z, cz - x};
        };
    }

    public int[] toRoom(int cx, int cz, int x, int z) {
        double[] p = toRoom(x - cx, z - cz);
        return new int[] {(int) p[0], (int) p[1]};
    }

    /** @param dx e {@code dz}: a distância até o canto da sala, no mundo */
    public double[] toRoom(double dx, double dz) {
        return switch (this) {
            case SOUTH -> new double[] {dx, dz};
            case WEST -> new double[] {dz, -dx};
            case NORTH -> new double[] {-dx, -dz};
            case EAST -> new double[] {-dz, dx};
        };
    }

    /** Quanto somar a uma direção gravada na rota. */
    public float yaw() {
        return switch (this) {
            case SOUTH -> 0;
            case WEST -> 90;
            case NORTH -> 180;
            case EAST -> 270;
        };
    }
}
