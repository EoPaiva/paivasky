package com.exemplo.paivapack.core;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** A melhor passagem do jogador por uma sala, para ele correr contra si mesmo. O tempo é em tiques e as posições são as de dentro da sala. */
public final class Ghost {
    /** Uma posição a cada tantos tiques; entre elas o caminho é uma reta. */
    static final int STEP = 4;
    /** Quem demora mais do que três minutos em uma sala não está correndo. */
    public static final int LONGEST = 3 * 60 * 20;
    private static final int FINE = 32;
    /** Mais do que isto entre duas posições é um teletransporte, e não uma caminhada. */
    private static final double JUMP = 5;
    private static final int FORMAT = 1;
    private final short[] points;
    private final int[] secrets;
    private final int ticks;

    private Ghost(short[] points, int[] secrets, int ticks) {
        this.points = points;
        this.secrets = secrets;
        this.ticks = ticks;
    }

    public int ticks() { return ticks; }

    public int secrets() { return secrets.length; }

    /** O tique em que ele pegou o secret de número {@code n}, a partir de 1. */
    public int secret(int n) { return secrets[n - 1]; }

    public boolean beats(Ghost other) { return other == null || other.secrets.length != secrets.length || ticks < other.ticks; }

    /** Quantos tiques o jogador está atrás (ou à frente, se negativo) ao pegar o secret de número {@code n}. */
    public int behind(int n, int tick) { return tick - secrets[Math.clamp(n, 1, secrets.length) - 1]; }

    /** Onde ele estava neste tique; nulo depois do fim. */
    public double[] at(double tick) {
        if (tick < 0 || tick > ticks) return null;
        int last = points.length / 3 - 1;
        int i = Math.min((int) (tick / STEP), last);
        int next = Math.min(i + 1, last);
        double[] a = point(i);
        double[] b = point(next);
        if (Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]) + Math.abs(a[2] - b[2]) > JUMP) return a;
        double part = Math.clamp(tick / STEP - i, 0, 1);
        return new double[] {a[0] + (b[0] - a[0]) * part, a[1] + (b[1] - a[1]) * part, a[2] + (b[2] - a[2]) * part};
    }

    private double[] point(int i) { return new double[] {points[i * 3] / (double) FINE, points[i * 3 + 1] / (double) FINE, points[i * 3 + 2] / (double) FINE}; }

    public void save(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(bytes))) {
            out.writeByte(FORMAT);
            out.writeShort(ticks);
            out.writeByte(secrets.length);
            for (int s : secrets) out.writeShort(s);
            out.writeShort(points.length / 3);
            for (short p : points) out.writeShort(p);
        }
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        Files.write(temp, bytes.toByteArray());
        Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Nulo se não há arquivo ou se ele está estragado. */
    public static Ghost load(Path path) {
        if (!Files.exists(path)) return null;
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(Files.newInputStream(path)))) {
            if (in.readByte() != FORMAT) return null;
            int ticks = in.readShort();
            int[] secrets = new int[in.readByte()];
            for (int i = 0; i < secrets.length; i++) secrets[i] = in.readShort();
            int count = in.readShort();
            if (ticks < 0 || ticks > LONGEST || secrets.length == 0 || count < 1 || count > LONGEST / STEP + 1) return null;
            short[] points = new short[count * 3];
            for (int i = 0; i < points.length; i++) points[i] = in.readShort();
            return new Ghost(points, secrets, ticks);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** A passagem que está acontecendo. */
    public static final class Tape {
        private final short[] points = new short[(LONGEST / STEP + 1) * 3];
        private final int[] secrets;
        private int found;
        private int ticks = -1;
        private int count;

        public Tape(int total) { secrets = new int[total]; }

        /** Um tique. Falso quando já passou do tempo. */
        public boolean step(double x, double y, double z) {
            if (++ticks > LONGEST) return false;
            if (ticks % STEP == 0) {
                for (double v : new double[] {x, y, z}) points[count++] = (short) Math.round(v * FINE);
            }
            return true;
        }

        public int ticks() { return Math.max(ticks, 0); }

        public int found() { return found; }

        /** A sala agora mostra {@code n} secrets. Verdadeiro se são mais do que antes. */
        public boolean found(int n) {
            if (n <= found || n > secrets.length) return false;
            Arrays.fill(secrets, found, n, ticks());
            found = n;
            return true;
        }

        /** Nulo enquanto falta algum secret. */
        public Ghost finish() { return found < secrets.length || count == 0 ? null : new Ghost(Arrays.copyOf(points, count), secrets.clone(), ticks()); }
    }
}
