package com.exemplo.paivapack.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.Closeable;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** A conversa com o Discord aberto neste PC, sem internet: um tamanho, um tipo e um texto. Nunca roda na thread do jogo. */
public final class DiscordWire implements Closeable {
    private static final int HELLO = 0, FRAME = 1, CLOSE = 2, PING = 3, PONG = 4;
    private static final int MOST = 1 << 16;

    /** O cano por onde os bytes passam. Ler nunca espera: só se lê o que já chegou. */
    public interface Pipe extends Closeable {
        void write(byte[] all) throws IOException;

        int available() throws IOException;

        void read(byte[] into) throws IOException;
    }

    private final Pipe pipe;
    private String refused;
    private Boolean titled;

    public DiscordWire(Pipe pipe) { this.pipe = pipe; }

    /** @return nulo se o Discord não está aberto */
    public static DiscordWire find(String prefix) {
        boolean windows = System.getProperty("os.name", "").startsWith("Windows");
        for (int i = 0; i < 10; i++) {
            try {
                if (windows) return new DiscordWire(new WindowsPipe(new RandomAccessFile("\\\\.\\pipe\\" + prefix + i, "rw")));
                Path at = folder().resolve(prefix + i);
                if (Files.exists(at)) return new DiscordWire(new Socket(at));
            } catch (IOException | RuntimeException e) {
                // este não existe ou está ocupado: o próximo
            }
        }
        return null;
    }

    private static Path folder() {
        for (String name : new String[] {"XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP"}) {
            String at = System.getenv(name);
            if (at != null && !at.isBlank()) return Path.of(at);
        }
        return Path.of("/tmp");
    }

    /** Diz quem é e espera o Discord aceitar. */
    public void hello(String app, long wait) throws IOException, InterruptedException {
        JsonObject hi = new JsonObject();
        hi.addProperty("v", 1);
        hi.addProperty("client_id", app);
        send(HELLO, hi.toString());
        for (long end = System.nanoTime() + wait * 1_000_000; System.nanoTime() < end; Thread.sleep(20)) {
            String said = next();
            if (said == null) continue;
            if (said.contains("\"READY\"")) return;
            throw new IOException("o Discord não aceitou");
        }
        throw new IOException("o Discord não respondeu");
    }

    /** @param card nulo apaga o que estava lá */
    public void show(DiscordCard card, boolean titled, long pid) throws IOException {
        JsonObject args = new JsonObject();
        args.addProperty("pid", pid);
        if (card != null) args.add("activity", card.json(titled));
        JsonObject all = new JsonObject();
        all.addProperty("cmd", "SET_ACTIVITY");
        all.add("args", args);
        all.addProperty("nonce", UUID.randomUUID().toString());
        send(FRAME, all.toString());
    }

    /** Lê o que chegou e responde se ele perguntar se ainda estamos aqui. */
    public void listen() throws IOException { while (next() != null) { } }

    /** O que o Discord disse ao recusar um cartão, ou nulo. */
    public String refused() { return refused; }

    /** Se o último cartão ficou com o nosso título; nulo enquanto o Discord não disse. */
    public Boolean titled() { return titled; }

    /** Antes de tentar de outro jeito. */
    public void retry() {
        refused = null;
        titled = null;
    }

    /** @return o próximo texto, ou nulo se não há nenhum inteiro */
    private String next() throws IOException {
        while (pipe.available() >= 8) {
            byte[] head = new byte[8];
            pipe.read(head);
            ByteBuffer b = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN);
            int kind = b.getInt(), size = b.getInt();
            if (size < 0 || size > MOST) throw new IOException("tamanho estranho: " + size);
            byte[] body = new byte[size];
            pipe.read(body);
            String said = new String(body, StandardCharsets.UTF_8);
            if (kind == PING) send(PONG, said);
            else if (kind == CLOSE) throw new IOException("o Discord fechou: " + said);
            else if (kind == FRAME) {
                note(said);
                return said;
            }
        }
        return null;
    }

    private void note(String said) {
        try {
            JsonObject all = JsonParser.parseString(said).getAsJsonObject();
            if (all.has("evt") && all.get("evt").isJsonPrimitive() && all.get("evt").getAsString().equals("ERROR")) refused = said;
            else if (all.has("cmd") && all.get("cmd").getAsString().equals("SET_ACTIVITY") && all.get("data") instanceof JsonObject back) // ele devolve o cartão como ficou
                titled = back.get("name") instanceof JsonPrimitive name && name.getAsString().equals(DiscordCard.TITLE);
        } catch (JsonParseException | IllegalStateException | UnsupportedOperationException e) {
            // um texto quebrado não diz nada
        }
    }

    /** Tudo em uma escrita só: o Discord não junta pedaços. */
    private void send(int kind, String text) throws IOException {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        pipe.write(ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN).putInt(kind).putInt(body.length).put(body).array());
    }

    @Override
    public void close() throws IOException { pipe.close(); }

    /** No Windows, ler e escrever no mesmo cano se esperam; por isso só se lê o que já está lá. */
    private record WindowsPipe(RandomAccessFile file) implements Pipe {
        @Override
        public void write(byte[] all) throws IOException { file.write(all); }

        @Override
        public int available() throws IOException { return (int) Math.min(MOST, file.length()); }

        @Override
        public void read(byte[] into) throws IOException { file.readFully(into); }

        @Override
        public void close() throws IOException { file.close(); }
    }

    private static final class Socket implements Pipe {
        private final SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX);
        private final ByteBuffer waiting = ByteBuffer.allocate(MOST + 8).flip();

        Socket(Path at) throws IOException {
            try {
                channel.connect(UnixDomainSocketAddress.of(at));
                channel.configureBlocking(false);
            } catch (IOException | RuntimeException e) {
                channel.close();
                throw e;
            }
        }

        @Override
        public void write(byte[] all) throws IOException {
            ByteBuffer b = ByteBuffer.wrap(all);
            for (int tries = 0; b.hasRemaining(); tries++) if (channel.write(b) == 0 && tries > 1000) throw new IOException("o Discord parou de ler");
        }

        @Override
        public int available() throws IOException {
            waiting.compact();
            int n = channel.read(waiting);
            waiting.flip();
            if (n < 0 && !waiting.hasRemaining()) throw new IOException("o Discord fechou");
            return waiting.remaining();
        }

        @Override
        public void read(byte[] into) throws IOException {
            for (long end = System.nanoTime() + 2_000_000_000L; waiting.remaining() < into.length; Thread.onSpinWait()) {
                if (System.nanoTime() > end) throw new IOException("texto pela metade");
                available();
            }
            waiting.get(into);
        }

        @Override
        public void close() throws IOException { channel.close(); }
    }
}
