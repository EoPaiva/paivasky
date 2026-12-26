package com.exemplo.paivapack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** As abreviações que os jogadores do SkyBlock usam, explicadas nas duas línguas. Só entram as que não se confundem com palavras comuns. */
public final class Slang {
    /** Onde a palavra está na mensagem. */
    public record Spot(int from, int to, String word) { }

    private static final Pattern WORD = Pattern.compile("(?<![\\p{L}\\p{N}_+/@.])[A-Za-z][A-Za-z0-9/]{0,8}\\+?(?![\\p{L}\\p{N}_+/])");
    private static final Map<String, String[]> all = new TreeMap<>();

    static {
        for (String line : """
                lf|procurando (looking for): quer achar alguém ou algo|looking for: wants to find someone or something
                lfm|procurando mais gente para o grupo (looking for more)|looking for more people for the group
                lfg|procurando um grupo (looking for group)|looking for a group
                wts|quero vender (want to sell)|want to sell
                wtb|quero comprar (want to buy)|want to buy
                wtt|quero trocar (want to trade)|want to trade
                lbin|o menor preço de compra imediata na casa de leilões|lowest buy-it-now price on the Auction House
                bin|compra imediata na casa de leilões, sem dar lance|buy it now on the Auction House, no bidding
                ah|a casa de leilões (Auction House)|Auction House
                bz|o Bazaar, onde se compram e vendem materiais|the Bazaar, where materials are bought and sold
                nw|patrimônio: a soma de tudo o que a pessoa tem (net worth)|net worth: everything the player owns added up
                pc|pergunta quanto vale um item (price check), ou o computador|price check: asks what an item is worth
                obo|ou a melhor oferta (or best offer)|or best offer: the price can be negotiated
                offs|quer receber ofertas de preço|offers: wants to hear prices
                collat|garantia que se deixa ao pegar algo emprestado (collateral)|collateral: what you leave when borrowing
                c/o|a oferta mais alta que a pessoa já recebeu (current offer)|current offer: the highest one so far
                pst|mande mensagem privada (please send tell)|please send a private message
                msg|mande mensagem privada|send a private message
                p/m|mensagem privada (private message)|private message
                pb|melhor tempo pessoal (personal best)|personal best time
                s+|corrida de dungeon com 300 pontos ou mais|dungeon run worth 300 points or more
                cata|o nível da pessoa nas Catacombs, a dungeon|Catacombs level, the dungeon skill
                mm|Master Mode, a dungeon mais difícil|Master Mode, the harder dungeons
                bers|a classe Berserk da dungeon|the Berserk dungeon class
                rcm|mago que usa o clique direito (right click mage)|right click mage
                lcm|mago que usa o clique esquerdo (left click mage)|left click mage
                ee2|adiantar a segunda parte do Goldor na F7 (early enter)|early enter for the second Goldor section in F7
                ee3|adiantar a terceira parte do Goldor na F7 (early enter)|early enter for the third Goldor section in F7
                ee4|adiantar a quarta parte do Goldor na F7 (early enter)|early enter for the core in F7
                i4|o quarto aparelho da F7, o dos alvos de flecha|the fourth F7 device, the arrow targets
                terms|os terminais da F7|the F7 terminals
                dps|dano por segundo|damage per second
                ehp|vida que conta a defesa junto (effective health)|effective health: health with defense counted in
                mp|Magical Power, o poder dos acessórios, ou mensagem privada|Magical Power, the total from your accessories
                mf|Magic Find, que aumenta a chance de drops raros|Magic Find: raises the chance of rare drops
                aotd|Aspect of the Dragons, uma espada|Aspect of the Dragons, a sword
                aotv|Aspect of the Void, a pá que teleporta|Aspect of the Void, the shovel that teleports
                aote|Aspect of the End, a espada que teleporta|Aspect of the End, the sword that teleports
                gdrag|Golden Dragon, o pet que cresce até o nível 200|Golden Dragon, the pet that goes to level 200
                edrag|Ender Dragon, o pet|the Ender Dragon pet
                term|Terminator, o arco|Terminator, the bow
                hype|Hyperion, a espada de mago|Hyperion, the mage sword
                scythe|uma das espadas do Necron|one of Necron's blades
                gfs|comando que tira itens dos sacks (get from sacks)|command that takes items out of your sacks (get from sacks)
                hotm|Heart of the Mountain, a árvore de mineração|Heart of the Mountain, the mining tree
                hotf|Heart of the Forest, a árvore da floresta|Heart of the Forest, the foraging tree
                ch|Crystal Hollows, a ilha de mineração|Crystal Hollows, the mining island
                ci|Crimson Isle, a ilha do Nether|Crimson Isle, the Nether island
                rng|sorte (os números sorteados pelo jogo)|luck (the numbers the game rolls)
                rngesus|a sorte tratada como se fosse uma pessoa, e o drop mais raro|luck treated like a person, and the rarest drop
                gz|parabéns (congratulations)|congratulations
                gg|bom jogo, dito ao terminar (good game)|good game, said at the end
                glhf|boa sorte e divirta-se|good luck and have fun
                afk|longe do teclado: parado sem jogar|away from keyboard: not playing right now
                brb|já volto (be right back)|be right back
                gtg|preciso ir (got to go)|got to go
                omw|estou a caminho (on my way)|on my way
                nvm|deixa para lá (never mind)|never mind
                idk|não sei (I don't know)|I don't know
                idc|não me importo (I don't care)|I don't care
                tysm|muito obrigado (thank you so much)|thank you so much
                ty|obrigado (thank you)|thank you
                np|de nada, sem problema (no problem)|no problem
                wp|bem jogado (well played)|well played
                ez|fácil, muitas vezes em tom de provocação|easy, often said to tease
                fr|é sério (for real)|for real
                imo|na minha opinião (in my opinion)|in my opinion
                tbh|para ser sincero (to be honest)|to be honest
                rn|agora mesmo (right now)|right now
                irl|na vida real (in real life)|in real life
                ign|o nome da pessoa no jogo (in-game name)|in-game name
                kb|empurrão ao levar um golpe (knockback)|knockback
                gl|boa sorte (good luck)|good luck
                carry|quem é pago para vencer uma dungeon ou boss para outra pessoa|someone paid to clear a dungeon or boss for another player
                """.split("\n")) {
            String[] part = line.strip().split("\\|");
            if (part.length == 3) all.put(part[0], part);
        }
    }

    /** Um pedaço da mensagem, já com as cores que valiam ali. @param word a gíria, ou nulo */
    public record Piece(String text, String word) { }

    private Slang() { }

    public static int size() { return all.size(); }

    public static Set<String> words() { return all.keySet(); }

    /** Nulo se a palavra não está na lista. */
    public static String meaning(String word) {
        String[] found = all.get(word.toLowerCase(Locale.ROOT));
        return found == null ? null : Words.t(found[1], found[2]);
    }

    public static List<Spot> find(String text) {
        List<Spot> found = new ArrayList<>();
        Matcher m = WORD.matcher(text);
        while (m.find()) if (all.containsKey(m.group().toLowerCase(Locale.ROOT))) found.add(new Spot(m.start(), m.end(), m.group()));
        return found;
    }

    /**
     * Separa as gírias que outro jogador escreveu, sem mexer nas cores.
     *
     * @param parts a mensagem nos pedaços em que veio, com os códigos de cor do jogo
     * @param me    quem joga: as próprias mensagens ficam como estão
     * @return os pedaços de cada parte, ou uma lista vazia se não há o que explicar
     */
    public static List<List<Piece>> cut(List<String> parts, String me) {
        String plain = Legacy.strip(String.join("", parts));
        ChatLine line = ChatLine.read(plain, name -> false);
        if (!line.player() || line.mine() || line.name().equals(me)) return List.of();
        String[] at = new String[plain.length()];
        int[] group = new int[plain.length()];
        int count = 0;
        for (Spot s : find(plain)) {
            // "Ah, ok" é só uma interjeição
            if (s.from < line.body() || s.from == line.body() && s.word.equalsIgnoreCase("ah")) continue;
            count++;
            for (int i = s.from; i < s.to; i++) {
                at[i] = s.word;
                group[i] = count;
            }
        }
        if (count == 0) return List.of();
        List<List<Piece>> all = new ArrayList<>();
        int spot = 0;
        for (String part : parts) {
            List<Piece> pieces = new ArrayList<>();
            StringBuilder text = new StringBuilder();
            String codes = "";
            int now = -1;
            for (int i = 0; i < part.length(); i++) {
                if (part.charAt(i) == Legacy.MARK && i + 1 < part.length()) {
                    String code = part.substring(i, i + 2);
                    // Uma cor apaga o negrito e os outros que vieram antes dela
                    codes = "klmno".indexOf(Character.toLowerCase(code.charAt(1))) >= 0 ? codes + code : code;
                    text.append(code);
                    i++;
                    continue;
                }
                if (now >= 0 && group[spot] != now) {
                    pieces.add(new Piece(text.toString(), now == 0 ? null : at[spot - 1]));
                    text = new StringBuilder(codes);
                }
                now = group[spot++];
                text.append(part.charAt(i));
            }
            if (!text.isEmpty()) pieces.add(new Piece(text.toString(), now > 0 ? at[spot - 1] : null));
            all.add(pieces);
        }
        return all;
    }
}
