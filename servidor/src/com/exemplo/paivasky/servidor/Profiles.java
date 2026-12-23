package com.exemplo.paivasky.servidor;

import static com.exemplo.paivasky.servidor.Shape.map;

import com.exemplo.paivapack.core.Tree;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.zip.GZIPOutputStream;

/** Junta as buscas e guarda cada resposta já pronta e compactada, por poucos minutos. */
final class Profiles {
    /** @param pages a resposta de cada perfil; @param bags os inventários de cada perfil, abertos só quando alguém pede */
    private record Player(byte[] account, Map<String, byte[]> pages, Map<String, Bags> bags, long size) { }

    private record Named(String id, String name) { }

    private static final long MINUTE = 60_000;
    private static final long FRESH = 5 * MINUTE;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    /** Os nomes dos outros do co-op são um pedido cada; estes bastam para a lista da tela. */
    private static final int MATES = 8;

    private final Hypixel hypixel;
    private final Shape shape;
    private final Cache<Player> players;
    private final Cache<byte[]> extras;
    private final Cache<Named> names;
    /** Quem ficou sem nome porque a Mojang não respondeu: por pouco tempo, para o nome voltar logo. */
    private final Cache<Named> nameless;

    Profiles(Hypixel hypixel, Tables tables, LongSupplier clock) {
        this.hypixel = hypixel;
        shape = new Shape(tables);
        players = new Cache<>(FRESH, 64 << 20, Player::size, clock);
        extras = new Cache<>(FRESH, 8 << 20, b -> b.length, clock);
        names = new Cache<>(60 * MINUTE, 20_000, n -> 1, clock);
        nameless = new Cache<>(MINUTE, 1_000, n -> 1, clock);
    }

    /** Quem é e quais perfis tem. @param who o nome ou o código do jogador */
    byte[] account(String who) throws Answer {
        return player(who.length() == 32 ? who(who) : names.get(who.toLowerCase(java.util.Locale.ROOT), () -> hypixel.byName(who, Profiles::named))).account;
    }

    byte[] profile(String player, String save) throws Answer { return known(player, save, player(who(player)).pages); }

    byte[] bag(String player, String save, String bag) throws Answer {
        Bags bags = known(player, save, player(who(player)).bags);
        if (!bags.has(bag)) throw new Answer(Answer.MISSING, "esse inventário não existe");
        return pack(bags.view(bag));
    }

    /** O rank e a guilda, que são duas perguntas a mais; só a tela do perfil pede. */
    byte[] rank(String player) throws Answer {
        Named who = who(player); // um código inventado para aqui, sem gastar a chave
        if (who.name.isEmpty() && player(who).pages.isEmpty()) throw new Answer(Answer.MISSING, "não encontrado"); // sem a Mojang, quem confirma é o perfil
        return extras.get("rank " + player, () -> {
            Tree p = hypixel.ask("/v2/player?uuid=" + player, Profiles::tree).at("player");
            Tree guild = hypixel.ask("/v2/guild?player=" + player, Profiles::tree).at("guild");
            return pack(map("rank", p.text("rank"), "monthlyPackageRank", p.text("monthlyPackageRank"), "newPackageRank", p.text("newPackageRank"),
                    "packageRank", p.text("packageRank"), "rankPlusColor", p.text("rankPlusColor"),
                    "secrets", p.number("achievements.skyblock_treasure_hunter"), "guildMember", map("guild", map("name", guild.text("name")))));
        });
    }

    byte[] garden(String player, String save) throws Answer {
        known(player, save, player(who(player)).pages);
        return extras.get("garden " + save, () -> {
            try {
                return pack(shape.garden(hypixel.ask("/v2/skyblock/garden?profile=" + save, Profiles::tree)));
            } catch (Answer none) {
                if (none.status == Answer.MISSING) return pack(Map.of()); // o perfil ainda não abriu o Garden
                throw none;
            }
        });
    }

    byte[] museum(String player, String save) throws Answer {
        known(player, save, player(who(player)).pages);
        return extras.get("museum " + save + player, () -> pack(shape.museum(hypixel.ask("/v2/skyblock/museum?profile=" + save, Profiles::tree), player)));
    }

    private static <T> T known(String player, String save, Map<String, T> all) throws Answer {
        T found = all.get(save);
        if (found == null) throw new Answer(Answer.MISSING, "esse perfil não é do jogador");
        return found;
    }

    /** O nome só enfeita: se a Mojang recusar o servidor, ele fica vazio e o Hypixel diz se o jogador existe. */
    private Named who(String id) throws Answer {
        Named without = nameless.peek(id);
        if (without != null) return without;
        try {
            return names.get(id, () -> hypixel.byId(id, Profiles::named));
        } catch (Answer refused) {
            if (refused.status != Answer.BROKEN) throw refused;
            System.out.println("Sem o nome: " + refused.getMessage());
            return nameless.get(id, () -> new Named(id, ""));
        }
    }

    private static Named named(java.io.Reader in) throws Answer {
        Tree t = tree(in);
        if (!t.text("id").matches("[0-9a-f]{32}")) throw new Answer(Answer.MISSING, "não encontrado");
        return new Named(t.text("id"), t.text("name"));
    }

    private Player player(Named who) throws Answer { return players.get(who.id, () -> fetch(who)); }

    private Player fetch(Named who) throws Answer {
        List<Save> saves = new ArrayList<>();
        Map<String, byte[]> pages = new LinkedHashMap<>();
        Map<String, Bags> bags = new LinkedHashMap<>();
        hypixel.ask("/v2/skyblock/profiles?uuid=" + who.id, in -> {
            Save.read(in, who.id, s -> {
                Bags own = new Bags(s.member);
                pages.put(s.id, pack(shape.member(s, who.id, own)));
                bags.put(s.id, own);
                s.member = Tree.NOTHING; // já foi lido; o resto do perfil ocupa muitos megas
                saves.add(s);
            });
            return null;
        });
        byte[] account = pack(account(who, saves));
        long size = account.length + pages.values().stream().mapToLong(p -> p.length).sum() + bags.values().stream().mapToLong(Bags::size).sum();
        return new Player(account, pages, bags, size);
    }

    private Map<String, Object> account(Named who, List<Save> saves) {
        Map<String, String> known = mates(who, saves);
        List<Object> list = new ArrayList<>();
        for (Save s : saves) {
            List<Object> members = new ArrayList<>();
            for (Save.Mate mate : s.mates) members.add(map("username", known.getOrDefault(mate.id(), ""), "active", mate.active()));
            boolean here = s.mates.stream().anyMatch(m -> m.id().equals(who.id) && m.active());
            list.add(map("profileId", s.id, "profileName", s.name, "gameMode", s.mode, "selected", s.selected, "deleted", !here, "members", members));
        }
        return map("id", who.id, "name", who.name, "profiles", list);
    }

    /** Os nomes de quem divide o perfil, começando pelo que está em uso. Um nome que não vem fica vazio. */
    private Map<String, String> mates(Named who, List<Save> saves) {
        Map<String, String> found = new java.util.concurrent.ConcurrentHashMap<>(Map.of(who.id, who.name));
        List<String> wanted = saves.stream().sorted((a, b) -> Boolean.compare(b.selected, a.selected)).flatMap(s -> s.mates.stream())
                .filter(m -> m.active() && !m.id().equals(who.id)).map(Save.Mate::id).distinct().limit(MATES).toList();
        List<Thread> all = wanted.stream().map(id -> Thread.ofVirtual().start(() -> {
            try {
                found.put(id, who(id).name);
            } catch (Answer none) {
                found.put(id, "");
            }
        })).toList();
        for (Thread t : all) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return found;
    }

    private static Tree tree(java.io.Reader in) { return new Tree(com.google.gson.JsonParser.parseReader(in)); }

    private static byte[] pack(Map<String, Object> answer) {
        var out = new ByteArrayOutputStream();
        try (OutputStream zip = new GZIPOutputStream(out)) {
            zip.write(GSON.toJson(answer).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }
}
