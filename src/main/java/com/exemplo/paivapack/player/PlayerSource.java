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
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * De onde vêm os perfis. O Elite SkyBlock é a única fonte aberta que não pede chave, mas pede três coisas a um mod público: autorização, o endereço do
 * projeto em cada pedido e o crédito com link. Por isso a ligação vem desligada: ela só funciona com {@code profileProject} preenchido.
 * Cada busca parte de um pedido do jogador, nada é guardado em disco e nada é repassado.
 */
public final class PlayerSource {
    public enum State { LOADING, READY, OFF, NOT_FOUND, NO_SAVE, BUSY, FAILED }

    /** O que já se sabe de um jogador. */
    public static final class Lookup {
        public final String name;
        public final boolean sample;
        private final long at = System.currentTimeMillis();
        private final Map<String, PlayerBag> bags = new ConcurrentHashMap<>();
        private final Set<String> asked = ConcurrentHashMap.newKeySet();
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

        public Tree member() { return member; }

        /** @return nulo enquanto o inventário não chega; a primeira chamada faz o pedido */
        public PlayerBag bag(String id) {
            PlayerBag known = bags.get(id);
            if (known == null && !sample && asked.add(save.id() + id)) {
                String url = ADDRESS + "/profile/" + account.id() + "/" + save.id() + "/inventories/" + id;
                line.execute(() -> work(this, () -> bags.put(id, PlayerBag.parse(ask(url)))));
            }
            return known;
        }
    }

    private interface Job { void run() throws IOException, InterruptedException; }

    public static final String CREDIT = "https://eliteskyblock.com/";
    public static final String SAMPLE = "exemplo";
    private static final Logger LOG = LoggerFactory.getLogger("PaivaPack");
    private static final String ADDRESS = "https://api.eliteskyblock.com";
    private static final long FRESH = 5 * 60_000;
    /** Um perfil inteiro ocupa alguns megas; três bastam para comparar amigos. */
    private static final int KEPT = 3;
    private static final Map<String, Lookup> known = new LinkedHashMap<>();
    /** Uma linha só: os pedidos saem um depois do outro. */
    private static final ExecutorService line = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "PaivaPack perfis");
        t.setDaemon(true);
        return t;
    });

    private PlayerSource() { }

    public static boolean linked() { return PaivaPack.config().profileProject.startsWith("https://"); }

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
        PlayerAccount found = PlayerAccount.parse(ask(ADDRESS + "/account/" + l.name));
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
        l.member = ask(ADDRESS + "/profile/" + l.account.id() + "/" + l.save.id());
        l.state = State.READY;
    }

    private static void work(Lookup l, Job job) {
        try {
            job.run();
        } catch (Web.Refused e) {
            if (l.state == State.READY) return; // só o inventário não veio; o resto continua à vista
            l.state = e.status == 404 ? State.NOT_FOUND : e.status == 429 ? State.BUSY : State.FAILED;
            if (l.state == State.FAILED) LOG.warn("O perfil não veio: {}", e.getMessage());
        } catch (IOException | RuntimeException e) {
            LOG.warn("O perfil não veio: {}", e.toString());
            if (l.state != State.READY) l.state = State.FAILED;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static Tree ask(String url) throws IOException, InterruptedException {
        return Tree.parse(Web.text(url, "PaivaSkyPack/1.4.0 (+" + PaivaPack.config().profileProject + ")"));
    }

    /** O jogador inventado que mostra como tudo fica antes de a ligação existir. */
    private static void sample(Lookup l) {
        try (InputStream in = PlayerSource.class.getResourceAsStream("/assets/paivapack/dados/perfil_exemplo.json")) {
            Tree all = Tree.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            l.account = PlayerAccount.parse(all.at("account"));
            l.save = l.account.current();
            l.member = all.at("member");
            all.children("bags").forEach((id, bag) -> l.bags.put(id, PlayerBag.parse(bag)));
            l.state = State.READY;
        } catch (IOException e) {
            l.state = State.FAILED;
        }
    }
}
