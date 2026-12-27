package com.exemplo.paivapack.player;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.PlayerAccount;
import com.exemplo.paivapack.core.PlayerBag;
import com.exemplo.paivapack.core.Tree;
import com.exemplo.paivapack.core.Web;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.LongConsumer;
import net.minecraft.client.Minecraft;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * De onde vêm os perfis: do nosso servidor (pasta servidor/), que guarda a chave da API do Hypixel e devolve só o que a tela mostra.
 * Cada busca parte de um pedido do jogador ou de alguém que entrou no grupo dele, e nada é guardado em disco.
 */
public final class PlayerSource {
    public enum State { LOADING, READY, OFF, NOT_FOUND, NO_SAVE, BUSY, CLOSED, FAILED }

    public enum Extra { RANK, GARDEN, MUSEUM }

    /** O que já se sabe de um jogador. */
    public static final class Lookup {
        public final String name;
        public final boolean sample;
        private final long at = System.currentTimeMillis();
        private final Map<String, PlayerBag> bags = new ConcurrentHashMap<>();
        /** O que já foi pedido e a partir de quando pode ser pedido de novo. */
        private final Map<String, Long> asked = new ConcurrentHashMap<>();
        private volatile State state = State.LOADING;
        private volatile PlayerAccount account;
        private volatile PlayerAccount.Save save;
        private volatile Tree member = Tree.NOTHING;

        private Lookup(String name, boolean sample) {
            this.name = name;
            this.sample = sample;
        }

        public State state() { return state; }

        public PlayerAccount account() { return account; }

        public PlayerAccount.Save save() { return save; }

        /** Muda de objeto quando chega mais um pedaço. */
        public Tree member() { return member; }

        /** Há quantos segundos se espera. */
        public long waiting() { return (System.currentTimeMillis() - at) / 1000; }

        /** Pede o rank, o Garden ou o museu, que o servidor só busca quando alguém vai ver. Pode ser chamado a cada desenho. */
        public void want(Extra extra) {
            if (sample || state != State.READY) return;
            PlayerAccount.Save mine = save;
            String profile = "/v1/profile/" + account.id() + "/" + save.id();
            once(mine.id() + extra, () -> {
                Tree got = ask(extra == Extra.RANK ? "/v1/rank/" + account.id() : profile + "/" + extra.name().toLowerCase(Locale.ROOT));
                if (extra == Extra.RANK) account = account.with(got);
                String name = extra == Extra.RANK ? "accountSecrets" : extra.name().toLowerCase(Locale.ROOT);
                synchronized (this) {
                    // O jogador pode ter trocado de perfil enquanto a resposta vinha
                    if (save == mine) member = member.with(name, extra == Extra.RANK ? got.at("secrets") : got);
                }
            });
        }

        /** Um pedido só; se ele falhar, outro depois de uma pausa. */
        private void once(String key, Job job) {
            if (System.currentTimeMillis() < asked.getOrDefault(key, 0L)) return;
            asked.put(key, Long.MAX_VALUE);
            line.execute(() -> { if (!work(this, job)) asked.replace(key, System.currentTimeMillis() + RETRY); });
        }

        /** @return nulo enquanto o inventário não chega; a primeira chamada faz o pedido */
        public PlayerBag bag(String id) {
            String key = save.id() + id; // cada perfil tem os seus
            PlayerBag known = bags.get(key);
            if (known == null && !sample) {
                String url = "/v1/profile/" + account.id() + "/" + save.id() + "/bag/" + id;
                once(key, () -> bags.put(key, PlayerBag.parse(ask(url))));
            }
            return known;
        }
    }

    private interface Job { void run() throws IOException, InterruptedException; }

    public static final String SAMPLE = "exemplo";
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    /** O nosso servidor (pasta "servidor"). */
    private static final String ADDRESS = "https://paivasky.vercel.app";
    /** O servidor desliga sem uso, e a primeira resposta depois disso demora mais. */
    private static final int PATIENCE = 90;
    private static final String AGENT = "PaivaSkyPack/" + FabricLoader.getInstance().getModContainer("paivapack").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("0");
    private static final long FRESH = 5 * 60_000;
    private static final long RETRY = 30_000;
    /** Um perfil inteiro ocupa perto de um mega; cinco cobrem um grupo. */
    private static final int KEPT = 5;
    private static final Map<String, Lookup> known = new LinkedHashMap<>();
    /** Uma linha só: os pedidos saem um depois do outro. */
    private static final ExecutorService line = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PaivaPack perfis");
        t.setDaemon(true);
        return t;
    });

    private PlayerSource() { }

    /** O endereço posto nas opções vale mais; sem "https", só para testar no próprio PC. Qualquer outro texto, como "off", desliga as buscas. */
    private static String address() {
        String own = PaivaPack.config().profileServer.strip().replaceFirst("/+$", "");
        if (own.isEmpty()) return ADDRESS;
        return own.startsWith("https://") || own.matches("http://(127\\.0\\.0\\.1|localhost):\\d+") ? own : "";
    }

    public static boolean linked() { return !address().isEmpty(); }

    /** O endereço do nosso servidor, ou vazio se o jogador o desligou. */
    public static String server() { return address(); }

    public static String agent() { return AGENT; }

    public static String version() { return AGENT.substring(AGENT.indexOf('/') + 1); }

    public static Lookup find(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        Lookup old = known.get(key);
        if (old != null && System.currentTimeMillis() - old.at < FRESH && (old.state == State.READY || old.state == State.LOADING)) return old;
        Lookup l = new Lookup(name, key.equals(SAMPLE));
        if (l.sample) sample(l);
        else if (!linked()) l.state = State.OFF;
        else if (!name.matches("\\w{1,16}")) l.state = State.NOT_FOUND;
        else line.execute(() -> work(l, () -> account(l)));
        known.remove(key);
        known.put(key, l);
        if (known.size() > KEPT) known.remove(known.keySet().iterator().next());
        return l;
    }

    /** Quantos secrets a conta já achou na vida, contado no fio do jogo; -1 se não veio. */
    public static void secrets(UUID id, LongConsumer then) {
        line.execute(() -> {
            long total = -1;
            try {
                Tree got = ask("/v1/rank/" + id.toString().replace("-", "")).at("secrets");
                if (got.number() > 0) total = Math.round(got.number());
            } catch (IOException | RuntimeException e) {
                LOG.info("Os secrets não vieram: {}", e.toString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            long found = total;
            Minecraft.getInstance().execute(() -> then.accept(found));
        });
    }

    /** Troca o perfil mostrado, como a lista de frutas do NEU. */
    public static void choose(Lookup l, PlayerAccount.Save save) {
        if (l.sample || save.id().equals(l.save.id())) return;
        l.save = save;
        l.state = State.LOADING;
        l.bags.clear();
        l.asked.clear();
        line.execute(() -> work(l, () -> member(l)));
    }

    private static void account(Lookup l) throws IOException, InterruptedException {
        PlayerAccount found = PlayerAccount.parse(ask("/v1/account/" + l.name));
        if (found == null) {
            l.state = State.NOT_FOUND;
            return;
        }
        l.account = found;
        l.save = found.current();
        if (l.save == null) l.state = State.NO_SAVE;
        else member(l);
    }

    private static void member(Lookup l) throws IOException, InterruptedException {
        l.member = ask("/v1/profile/" + l.account.id() + "/" + l.save.id());
        l.state = State.READY;
    }

    /** @return falso quando a resposta não veio */
    private static boolean work(Lookup l, Job job) {
        try {
            job.run();
            return true;
        } catch (Web.Refused e) {
            if (l.state == State.READY) return false; // só o inventário não veio; o resto continua à vista
            l.state = e.status == 404 ? State.NOT_FOUND : e.status == 429 ? State.BUSY : e.status == 503 ? State.CLOSED : State.FAILED;
            if (l.state == State.FAILED) LOG.warn("O perfil não veio: {}", e.getMessage());
        } catch (IOException | RuntimeException e) {
            LOG.warn("O perfil não veio: {}", e.toString());
            if (l.state != State.READY) l.state = State.FAILED;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;
    }

    private static Tree ask(String path) throws IOException, InterruptedException { return Tree.parse(Web.text(address() + path, AGENT, PATIENCE)); }

    /** O jogador inventado que mostra como tudo fica sem buscar ninguém. */
    private static void sample(Lookup l) {
        try (InputStream in = PlayerSource.class.getResourceAsStream("/assets/paivapack/dados/perfil_exemplo.json")) {
            Tree all = Tree.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            l.account = PlayerAccount.parse(all.at("account"));
            l.save = l.account.current();
            l.member = all.at("member");
            all.children("bags").forEach((id, bag) -> l.bags.put(l.save.id() + id, PlayerBag.parse(bag)));
            l.state = State.READY;
        } catch (IOException e) {
            l.state = State.FAILED;
        }
    }
}
