package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Os comandos do Hypixel e do PaivaSky, por assunto. Os nomes dos comandos do servidor foram conferidos na wiki do SkyBlock; as descrições são nossas. */
public final class Commands {
    public enum Group { ITEMS, BAGS, MARKET, RECIPES, PROGRESS, TRAVEL, DUNGEON, GARDEN, PEOPLE, ISLAND, COOP, OTHER, MOD }

    /** RUN roda no clique; ASK abre o chat para você completar; CONFIRM abre o chat pronto, e só vai com Enter. */
    public enum How { RUN, ASK, CONFIRM }

    /** @param line sem a barra; no ASK, até onde o mod consegue escrever @param hint o que falta escrever @param also outros nomes do mesmo comando */
    public record Command(Group group, How how, String line, String hint, String also, boolean cookie, String pt, String en, String needPt, String needEn) {
        public String what() { return t(pt, en); }

        /** O que ele exige, ou vazio. */
        public String need() { return t(needPt, needEn); }

        /** O nome para contar o uso: /bz sozinho e /bz com um item contam separados. */
        String key() { return line.replace(' ', '-').replace('.', '-').toLowerCase(java.util.Locale.ROOT); }

        Command withCookie() { return new Command(group, how, line, hint, also, true, pt, en, needPt, needEn); }

        Command needs(String inPt, String inEn) { return new Command(group, how, line, hint, also, cookie, pt, en, inPt, inEn); }
    }

    private static final String USED = "comando.vezes.";
    private static final List<Command> ALL = new ArrayList<>();

    static {
        Group g = Group.ITEMS;
        add(run(g, "av", "anvil anvilmenu", "Bigorna", "Anvil").withCookie());
        add(run(g, "et", "etable enchantingtable", "Mesa de encantamento", "Enchantment table").withCookie());
        add(run(g, "hex", "thehex hecks", "The Hex: encantar, reforjar e melhorar em um lugar só", "The Hex: enchant, reforge and upgrade in one place").withCookie()
                .needs("Precisa do nível Prosperous no museu", "Needs the Prosperous museum rank"));
        add(run(g, "reforges", "", "Guia das reforjas", "Reforge guide"));
        add(run(g, "eg", "enchantments enchantmentsguide", "Guia dos encantamentos", "Enchantments guide"));
        add(run(g, "undozap", "", "Desfaz o último uso do Block Zapper", "Undoes the last Block Zapper use").needs("Só logo depois de usar", "Only right after using it"));
        add(run(g, "undograndarchitect", "", "Desfaz o último uso do Builder's Wand", "Undoes the last Builder's Wand use").needs("Só logo depois de usar", "Only right after using it"));

        g = Group.BAGS;
        add(run(g, "st", "storage er", "Ender Chest e mochilas", "Ender Chest and backpacks"));
        add(ask(g, "ec ", t2("número", "number"), "enderchest echest", "Uma página do Ender Chest", "One Ender Chest page"));
        add(ask(g, "bp ", t2("número", "number"), "backpack backpacks bps", "Uma mochila", "One backpack"));
        add(run(g, "sacks", "sax", "Sacks", "Sacks"));
        add(ask(g, "gfs ", t2("item quantidade", "item amount"), "getfromsacks", "Pega um item dos sacks", "Takes an item from the sacks"));
        add(run(g, "abag", "accessorybag accessories accessory accs ab", "Bolsa de acessórios", "Accessory bag").withCookie());
        add(run(g, "quiver", "arrows arrowbag quiv", "Aljava", "Quiver").withCookie());
        add(run(g, "potbag", "potionbag pots pbag pb", "Bolsa de poções", "Potion bag").withCookie());
        add(run(g, "wd", "wardrobe", "Guarda-roupa", "Wardrobe").needs("Precisa do nível 5 do SkyBlock", "Needs SkyBlock level 5"));
        add(run(g, "eq", "equipment", "Equipamentos: colar, capa, cinto e luva", "Equipment: necklace, cloak, belt and gloves"));
        add(run(g, "pets", "pet petmenu viewpets", "Pets", "Pets"));
        add(run(g, "pickupstash", "", "Pega o que ficou guardado no stash", "Picks up what is in your stash"));
        add(run(g, "viewstash", "", "Mostra o que está no stash", "Shows what is in your stash"));
        add(sure(g, "clearstash", "", "Apaga tudo o que está no stash", "Deletes everything in your stash").needs("Não tem volta", "It cannot be undone"));

        g = Group.MARKET;
        add(run(g, "ah", "auction auctions", "Casa de leilões", "Auction House").withCookie());
        add(ask(g, "ah ", t2("jogador", "player"), "auction auctions", "Os leilões de um jogador", "A player's auctions").withCookie());
        add(run(g, "bz", "bazaar baz", "Bazar", "Bazaar").withCookie());
        add(ask(g, "bz ", t2("item", "item"), "bazaar baz", "Procura um item no bazar", "Searches the Bazaar for an item").withCookie());
        add(run(g, "trades", "", "Trocas liberadas", "Unlocked trades"));
        add(ask(g, "trade ", t2("jogador", "player"), "", "Pede troca para quem está perto", "Asks someone nearby to trade"));
        add(run(g, "claimdarewards", "", "Pega o que você ganhou na Dark Auction", "Claims your Dark Auction rewards"));

        g = Group.RECIPES;
        add(run(g, "craft", "craftingtable craftingmenu", "Mesa de trabalho", "Crafting table"));
        add(run(g, "recipes", "recipebook recipemenu", "Livro de receitas", "Recipe book"));
        add(ask(g, "recipe ", t2("item", "item"), "", "A receita de um item pelo nome", "An item's recipe by name"));
        add(ask(g, "viewrecipe ", t2("CÓDIGO_DO_ITEM", "ITEM_ID"), "", "A receita de um item pelo código", "An item's recipe by its ID"));
        add(run(g, "craftedgenerators", "", "Minions que você já fabricou", "Minions you have crafted"));
        add(ask(g, "viewpotion ", t2("poção", "potion"), "", "Como fazer uma poção", "How to brew a potion"));

        g = Group.PROGRESS;
        add(run(g, "sbmenu", "viewsbmenu", "Menu do SkyBlock", "SkyBlock menu"));
        add(run(g, "skills", "skillmenu skillsmenu viewskillmenu", "Skills", "Skills"));
        add(run(g, "collections", "collection collectionlog", "Coleções", "Collections"));
        add(run(g, "sblevels", "levels level skyblocklevels sblevel", "Níveis do SkyBlock", "SkyBlock levels"));
        add(run(g, "bestiary", "be", "Bestiário", "Bestiary"));
        add(run(g, "scg", "seacreatureguide seacreature fishingbosses", "Guia das criaturas do mar", "Sea creature guide"));
        add(run(g, "hotm", "viewhotm", "Heart of the Mountain", "Heart of the Mountain"));
        add(run(g, "viewcommissionmilestones", "", "Metas das commissions", "Commission milestones"));
        add(run(g, "quests", "questlog viewquestlog", "Missões", "Quest log"));
        add(run(g, "effects", "activeeffects potions", "Poções e efeitos ativos", "Active effects"));
        add(run(g, "calendar", "events", "Calendário e eventos", "Calendar and events"));
        add(run(g, "vieweventrewards", "", "Prêmios de eventos", "Event rewards"));
        add(run(g, "rngmeter", "", "RNG Meter", "RNG Meter"));
        add(run(g, "pity", "", "Pity: o quanto falta para o drop garantido", "Pity: how far the guaranteed drop is"));
        add(run(g, "viewmuseumrewards", "", "Prêmios do museu", "Museum rewards"));
        add(run(g, "emblems", "", "Emblemas do nome", "Prefix emblems"));
        add(run(g, "bingo", "sbbingo", "Bingo", "Bingo").needs("Só quando o Bingo está no Hub", "Only while Bingo is in the Hub"));
        add(run(g, "profiles", "", "Seus perfis", "Your profiles"));
        add(run(g, "viewprofilemenu", "", "Seu perfil e atributos", "Your profile and stats"));

        g = Group.TRAVEL;
        add(run(g, "is", "island privateisland", "Sua ilha", "Your island"));
        add(run(g, "hub", "", "Hub", "Hub"));
        add(run(g, "warp", "warps", "Menu de viagem rápida", "Fast travel menu"));
        add(run(g, "warp dungeon_hub", "", "Dungeon Hub", "Dungeon Hub"));
        add(run(g, "warp garden", "", "Garden", "Garden"));
        add(run(g, "warpforge", "warp forge", "Forja", "The Forge"));
        add(ask(g, "warp ", t2("lugar", "place"), "warps", "Um lugar pelo nome", "A place by name"));
        add(ask(g, "visit ", t2("jogador", "player"), "guest", "Visita a ilha de alguém", "Visits someone's island"));
        add(run(g, "enterthecrystalhollows", "", "Crystal Hollows", "Crystal Hollows").needs("Só depois de chamar o carrinho com a Gwendolyn", "Only after calling the minecart with Gwendolyn"));
        add(run(g, "garry", "", "Até o Old Man Garry", "To Old Man Garry").needs("Só quando um evento das Dwarven Mines vai começar", "Works in the last moments before a Dwarven Mines event"));
        add(run(g, "tptodonexpresso", "", "Até o Don Expresso", "To Don Expresso").needs("Só durante o Mithril Gourmand", "Only during Mithril Gourmand"));
        add(run(g, "savethejerrys", "", "Oficina do Jerry", "Jerry's Workshop").needs("Só na Season of Jerry", "Only during the Season of Jerry"));
        add(run(g, "skyblock", "", "Entra no SkyBlock", "Joins SkyBlock"));
        add(sure(g, "lobby", "l", "Sai do SkyBlock para o lobby", "Leaves SkyBlock for the lobby"));
        add(run(g, "evacuate", "", "Sai do servidor que vai reiniciar", "Leaves a server about to restart").needs("Só quando ele avisa que vai reiniciar", "Only when it warns of a restart"));

        g = Group.DUNGEON;
        add(ask(g, "joininstance CATACOMBS_FLOOR_", t2("ONE a SEVEN", "ONE to SEVEN"), "joindungeon f1 f2 f3 f4 f5 f6 f7", "Entra em um andar das Catacombs", "Joins a Catacombs floor"));
        add(ask(g, "joininstance MASTER_CATACOMBS_FLOOR_", t2("ONE a SEVEN", "ONE to SEVEN"), "joindungeon master m1 m2 m3 m4 m5 m6 m7", "Entra em um andar do Master Mode", "Joins a Master Mode floor"));
        add(ask(g, "joininstance KUUDRA_", t2("NORMAL, HOT, BURNING, FIERY ou INFERNAL", "NORMAL, HOT, BURNING, FIERY or INFERNAL"), "joinkuudra", "Entra no Kuudra", "Joins Kuudra"));
        add(run(g, "showextrastats", "", "Os números da corrida que acabou", "Extra stats of the run that just ended").needs("Só logo depois de terminar", "Only right after finishing"));
        add(run(g, "viewdungeontype catacombs", "", "Prêmios das Catacombs", "Catacombs rewards"));
        add(ask(g, "viewdungeonclass ", t2("healer, mage, berserk, archer ou tank", "healer, mage, berserk, archer or tank"), "", "Vantagens de uma classe", "A class's perks"));
        add(ask(g, "viewbosscollection ", t2("catacombs_7 ou kuudra", "catacombs_7 or kuudra"), "", "Coleção de um boss", "A boss collection"));

        g = Group.GARDEN;
        add(run(g, "desk", "deskmenu", "A mesa do Garden", "The Garden desk"));
        add(run(g, "gardenlevels", "gardenlevelsmenu", "Níveis do Garden", "Garden levels"));
        add(run(g, "cropmilestones", "cropmilestonesmenu", "Metas das plantações", "Crop milestones"));
        add(run(g, "cropupgrades", "cropupgradesmenu", "Melhorias das plantações", "Crop upgrades"));
        add(run(g, "visitormilestones", "visitormilestonesmenu", "Metas dos visitantes", "Visitor milestones"));
        add(ask(g, "plottp ", t2("terreno", "plot"), "plotteleport tptoplot", "Vai para um terreno", "Teleports to a plot"));
        add(ask(g, "setmaxspeed ", t2("velocidade", "speed"), "", "Limite de velocidade das Rancher's Boots", "Speed cap of the Rancher's Boots").needs("Precisa estar com as botas", "You must be wearing the boots"));
        add(ask(g, "setyaw ", t2("ângulo", "angle"), "", "Ângulo do Squeaky Mousemat, para os lados", "Squeaky Mousemat yaw").needs("Precisa estar com ele na mão", "You must be holding it"));
        add(ask(g, "setpitch ", t2("ângulo", "angle"), "", "Ângulo do Squeaky Mousemat, para cima e para baixo", "Squeaky Mousemat pitch").needs("Precisa estar com ele na mão", "You must be holding it"));
        add(run(g, "islandtime", "", "Dia ou noite fixos", "Fixed day or night").needs("Precisa ter doado o Day Saver e o Night Saver", "Needs a donated Day Saver and Night Saver"));
        add(run(g, "barnskins", "barnskinsmenu", "Visual do celeiro", "Barn skins"));

        g = Group.PEOPLE;
        add(ask(g, "p ", t2("jogador", "player"), "party invite", "Convida para o grupo", "Invites to the party"));
        add(ask(g, "p accept ", t2("jogador", "player"), "party", "Aceita o convite de alguém", "Accepts someone's invite"));
        add(run(g, "p list", "pl party", "Quem está no grupo", "Who is in the party"));
        add(run(g, "p warp", "party", "Traz o grupo até você", "Warps the party to you"));
        add(ask(g, "p transfer ", t2("jogador", "player"), "party", "Passa a liderança", "Transfers the party"));
        add(ask(g, "p kick ", t2("jogador", "player"), "party", "Tira alguém do grupo", "Kicks someone from the party"));
        add(run(g, "p settings allinvite", "party", "Deixa todos convidarem, ou só você", "Lets everyone invite, or only you"));
        add(sure(g, "p leave", "party", "Sai do grupo", "Leaves the party"));
        add(sure(g, "p disband", "party", "Desfaz o grupo", "Disbands the party"));
        add(ask(g, "pc ", t2("mensagem", "message"), "party chat pchat", "Fala no grupo", "Talks to the party"));
        add(ask(g, "gc ", t2("mensagem", "message"), "guild chat gchat", "Fala na guild", "Talks to the guild"));
        add(ask(g, "msg ", t2("jogador mensagem", "player message"), "w whisper message tell", "Mensagem privada", "Private message"));
        add(ask(g, "r ", t2("mensagem", "message"), "reply", "Responde a última mensagem privada", "Replies to the last private message"));
        add(ask(g, "chat ", t2("all, party, guild ou coop", "all, party, guild or coop"), "", "Para onde vai o que você escreve", "Where your messages go"));
        add(run(g, "f list", "friend friends", "Amigos", "Friends"));
        add(ask(g, "f add ", t2("jogador", "player"), "friend", "Adiciona um amigo", "Adds a friend"));
        add(run(g, "g online", "guild", "Quem da guild está online", "Who is online in the guild"));
        add(ask(g, "ignore add ", t2("jogador", "player"), "block", "Bloqueia alguém", "Blocks someone"));
        add(ask(g, "report ", t2("jogador", "player"), "", "Denuncia um jogador", "Reports a player"));

        g = Group.ISLAND;
        add(ask(g, "invite ", t2("jogador", "player"), "", "Chama alguém para a sua ilha", "Invites someone to your island"));
        add(run(g, "acceptinvite", "", "Aceita o convite para uma ilha", "Accepts an island invite"));
        add(run(g, "islandsettings", "", "Opções da ilha", "Island settings").needs("Só na sua ilha", "Only on your island"));
        add(sure(g, "setspawn", "sethome setspawnlocation spawnlocation", "Você passa a chegar onde está pisando", "You will arrive where you are standing").needs("Só na sua ilha", "Only on your island"));
        add(sure(g, "setguestspawn", "setguestlocation guestlocation", "As visitas passam a chegar onde você está pisando", "Guests will arrive where you are standing").needs("Só na sua ilha", "Only on your island"));
        add(ask(g, "sbkick ", t2("jogador", "player"), "", "Tira uma visita da ilha", "Kicks a guest"));
        add(sure(g, "sbkickall", "", "Tira todas as visitas da ilha", "Kicks every guest"));
        add(ask(g, "islandname ", t2("nome", "name"), "", "Troca o nome da ilha", "Renames the island").needs("Precisa de Social 20", "Needs Social 20"));
        add(ask(g, "islandrank ", t2("jogador cargo", "player rank"), "", "Dá um cargo para alguém na ilha", "Gives someone an island rank").needs("Precisa de Social 9", "Needs Social 9"));
        add(run(g, "social", "", "Joguinhos da ilha", "Island games").needs("Só na sua ilha, com Social 4", "Only on your island, with Social 4"));

        g = Group.COOP;
        add(ask(g, "cc ", t2("mensagem", "message"), "coopchat cchat", "Fala no co-op", "Talks to the co-op"));
        add(run(g, "coopmanage", "", "Cuidar do co-op", "Manage the co-op"));
        add(run(g, "coopparty", "", "Convida o co-op inteiro para o grupo", "Invites the whole co-op to a party"));
        add(run(g, "coopcheck", "", "Convites de co-op que você mandou", "Co-op invites you have sent"));
        add(ask(g, "coopview ", t2("jogador", "player"), "", "Vê o convite de alguém", "Views someone's invite"));
        add(ask(g, "coop ", t2("jogadores", "players"), "", "Cria um co-op com outras pessoas", "Creates a co-op with other players"));
        add(ask(g, "coopadd ", t2("jogador", "player"), "", "Põe alguém no seu co-op", "Adds someone to your co-op").needs("Só com quem você confia: a pessoa mexe em tudo o que é seu", "Only people you trust: they can use everything you own"));
        add(ask(g, "coopkick ", t2("jogador", "player"), "", "Tira alguém do co-op", "Removes someone from the co-op"));
        add(ask(g, "coopsalvage ", t2("jogador", "player"), "", "Recupera os itens de quem saiu", "Recovers items of someone who left"));

        g = Group.OTHER;
        add(run(g, "viewsettings", "opengamesettings", "Opções do SkyBlock", "SkyBlock settings"));
        add(run(g, "settings", "", "Opções do Hypixel", "Hypixel settings"));
        add(run(g, "togglemusic", "", "Liga ou desliga a música", "Turns the music on or off"));
        add(run(g, "togglerds", "", "Liga ou desliga o som de drop raro", "Turns the rare drop sound on or off"));
        add(ask(g, "pq ", t2("off, low, medium, high ou extreme", "off, low, medium, high or extreme"), "particlequality quality", "Quantas partículas o servidor manda", "How many particles the server sends"));
        add(run(g, "togglechat", "", "Mostra ou esconde o chat dos outros", "Shows or hides other players' chat"));
        add(run(g, "myfilter", "", "Palavras que você não quer ver no chat", "Words you do not want in chat"));
        add(run(g, "playtime", "pt", "Tempo jogado neste perfil", "Time played on this profile"));
        add(run(g, "deathcount", "", "Mortes neste perfil", "Deaths on this profile"));
        add(run(g, "reclaim", "", "Itens para pegar de volta", "Items to reclaim"));
        add(run(g, "whereami", "", "Em qual servidor você está", "Which server you are on"));
        add(run(g, "recentservers", "rs wherewasi", "Servidores por onde você passou", "Servers you have been on"));

        g = Group.MOD;
        add(run(g, "ps", "paiva", "Menu do PaivaSky", "PaivaSky menu"));
        add(run(g, "teclas", "", "Comandos em teclas", "Commands on keys"));
        add(run(g, "paineis", "", "Arrumar os painéis", "Arrange the panels"));
        add(run(g, "safari historico", "sparkling conquistas achievements history", "Partidas, recordes, sparklings, lucro e conquistas do Safari", "Safari runs, records, sparklings, profit and achievements"));
        add(run(g, "safari importar", "logs historico import history", "Trazer partidas antigas do Safari dos logs do jogo", "Bring old Safari runs from the game logs"));
        add(run(g, "safari grupo", "party hotspot convites invite", "Hotspots do grupo e quem convidar para cada sparkling", "Party hotspots and who to invite for each sparkling"));
        add(run(g, "safari avisos", "alerts notices som cor banner", "O texto, a cor e o som de cada aviso do Safari", "The text, color and sound of each Safari alert"));
        add(run(g, "safari festa", "celebration sparkling musica preset", "A comemoração de quando você pega uma sparkling", "The celebration for when you catch a sparkling"));
        add(run(g, "safari marcas", "critter esp destaque cor marks", "Quais criaturas e recursos do Safari marcar, e de que cor", "Which Safari critters and resources to mark, and their color"));
        add(ask(g, "safari ", t2("modo", "mode"), "", "O modo do Critter Safari: unique, full ou sparkling", "The Critter Safari mode: unique, full or sparkling"));
        add(run(g, "menus", "telas hub", "Todas as telas do mod em um lugar", "Every screen of the mod in one place"));
        add(run(g, "comandos", "cmds", "Os comandos do Hypixel e do mod, com busca", "Hypixel's and the mod's commands, with search"));
        add(run(g, "mapa", "", "O mapa da dungeon: tamanho, cores e o que aparece", "The dungeon map: size, colors and what it shows"));
        add(run(g, "pv", "profileviewer", "O seu perfil", "Your profile"));
        add(ask(g, "pv ", t2("jogador", "player"), "", "O perfil de um jogador", "A player's profile"));
        add(run(g, "procurar", "market buscar search bazar ah", "Procura no Bazar ou na AH, com sugestões, nível do pet e estrelas", "Searches the Bazaar or the AH, with suggestions, pet level and stars"));
        add(run(g, "itens", "items preco price", "Todos os itens, com preço e receita", "Every item, with price and recipe"));
        add(ask(g, "achar ", t2("item", "item"), "find", "Em qual baú, mochila ou Ender Chest está um item", "Which chest, backpack or Ender Chest has an item"));
        add(run(g, "guardado", "stored", "Tudo o que você guardou, com busca", "Everything you stored, with search"));
        add(run(g, "viagem", "travel", "Viajar digitando o lugar", "Travel by typing the place"));
        add(run(g, "runs", "drt historico history loot", "Todas as suas runs, com baús, lucro e filtros", "All your runs, with chests, profit and filters"));
        add(run(g, "corrida", "run", "O raio-x da sua dungeon", "Your dungeon run in detail"));
        add(run(g, "replay", "", "A sua última dungeon no mapa", "Your last dungeon on the map"));
        add(run(g, "salas", "rooms", "Rotas de cada sala em 3D", "Every room's route in 3D"));
        add(run(g, "treino", "training", "Treinar os terminais", "Terminal training"));
        add(run(g, "baus", "chests", "Quanto os baús da dungeon rendem", "What dungeon chests earn you"));
        if (Edition.FULL) add(run(g, "esp", "", "Liga ou desliga o ESP da dungeon", "Turns the dungeon ESP on or off").needs("Contra as regras do Hypixel: pode dar ban", "Against Hypixel's rules: it can get you banned"));
        add(run(g, "gente", "people", "Com quem você já fez dungeon", "Who you have run dungeons with"));
        add(run(g, "plano", "plan", "Que salas cada um do grupo limpa agora", "Which rooms each party member clears now"));
        add(run(g, "morte", "deathrecap", "Como foi a sua última morte", "How you last died"));
        add(run(g, "lucro", "profit", "Quanto a mineração rendeu", "What mining earned you"));
        add(run(g, "extrato", "ledger", "Para onde foram suas moedas", "Where your coins went"));
        add(run(g, "novidades", "whatsnew", "O que mudou enquanto você esteve fora", "What changed while you were away"));
        add(run(g, "pronto", "caniwin", "Se você já dá conta de cada andar e slayer", "Whether you can handle each floor and slayer"));
        add(run(g, "proximo", "nextstep", "O que mais trava você agora", "What holds you back the most right now"));
        add(run(g, "comparar", "compare", "Você e outro jogador lado a lado", "You and another player side by side"));
        add(run(g, "musica", "music", "A pasta das suas músicas por ilha", "The folder for your music by island"));
        add(run(g, "azar", "luck", "As suas secas, a chance de cada drop e um simulador", "Your droughts, the odds of each drop and a simulator"));
        add(run(g, "mesa", "superpairs", "Há quantas rodadas não sai um ultrarraro na Experimentation Table", "How many rounds since the last ultra-rare at the Experimentation Table"));
        add(run(g, "planohotm", "hotmplan", "Quanto pó e tempo faltam para a sua build do Heart of the Mountain", "How much powder and time your Heart of the Mountain build still needs"));
        add(run(g, "orcamento", "budget upgradeshards", "Que shard melhorar primeiro nos atributos com as coins que você tem", "Which shard to upgrade first in your attributes with the coins you have"));
        add(run(g, "ia", "assistente assistant", "Perguntas sobre o seu plano, com a sua própria chave de IA", "Questions about your plan, with your own AI key"));
        add(run(g, "fusao", "fusion", "O jeito mais barato de conseguir um shard: comprar, fundir ou misturar", "The cheapest way to get a shard: buy, fuse or mix"));
        add(run(g, "pesca", "fishing", "Quanto a pesca rende, criaturas, raras, troféus e nível", "What fishing earns, creatures, rares, trophies and level"));
        add(run(g, "visitantes", "visitors", "Os visitantes do Garden: quanto custa cada um e o histórico", "Garden visitors: what each one costs, and the history"));
        add(run(g, "compostagem", "composter", "O que pôr no Composter para ele durar até você voltar", "What to add to the Composter so it lasts until you are back"));
        add(run(g, "concurso", "contest", "Em que faixa o seu ritmo termina no concurso do Jacob", "Which bracket your pace ends in at Jacob's contest"));
        add(run(g, "destaques", "highlights", "Os seus melhores momentos, com card e vídeo", "Your best moments, with card and video"));
        add(run(g, "mes", "month", "Como foi o seu mês no SkyBlock", "How your month in SkyBlock went"));
        add(run(g, "drops", "drophistory", "Seus drops raros", "Your rare drops"));
        add(run(g, "canalrng", "rngchannel", "Mandar ou não os seus drops raros para o canal RNG do Discord", "Whether your rare drops go to the Discord RNG channel"));
        add(run(g, "comunidade", "community", "O Discord do PaivaSky: novidades, ajuda e sugestões", "The PaivaSky Discord: news, help and suggestions"));
        add(run(g, "cartaodiscord", "discordcard", "O cartão do mod no seu perfil do Discord", "The mod card on your Discord profile"));
        add(run(g, "listadrops", "droplist", "Os drops raros que você já tem e os que faltam", "The rare drops you have and the ones you lack"));
        add(run(g, "metas", "goals", "Quanto falta para o que você quer comprar", "How much is left for what you want to buy"));
        add(ask(g, "tenho ", t2("30m", "30m"), "ihave", "O que mais rende para você nesse tempo", "What pays you the most in that time"));
        add(ask(g, "forjar ", t2("8h", "8h"), "forgeplan", "O que forjar para estar pronto quando você voltar", "What to forge so it is ready when you return"));
        add(run(g, "abastecer", "refill", "O que falta e está nos seus sacks", "What you lack and have in your sacks"));
        add(run(g, "perolas", "pearls", "Completa as Ender Pearls pelos sacks", "Tops up Ender Pearls from your sacks"));
        add(run(g, "leaps", "", "Completa os Spirit Leaps pelos sacks", "Tops up Spirit Leaps from your sacks"));
        add(run(g, "booms", "", "Completa os Superboom TNT pelos sacks", "Tops up Superboom TNT from your sacks"));
        add(run(g, "treinador", "coach", "Onde você perde tempo e pontos na dungeon", "Where you lose time and points in dungeons"));
        add(run(g, "montar", "craftplan", "O que falta para fabricar um item", "What is missing to craft an item"));
        add(run(g, "emprestimo", "loan emprestimos loans", "O que você emprestou e pegou emprestado", "What you lent and borrowed"));
        add(run(g, "parados", "idle", "O que está guardado sem uso, e quanto vale", "What sits unused in storage, and its worth"));
        add(ask(g, "reserva ", t2("50m", "50m"), "reserve", "Quanto você não quer gastar da bolsa", "How much of your purse you do not want to spend"));
        add(run(g, "corridas", "races", "Os seus tempos nas corridas a pé", "Your foot race times"));
        add(run(g, "desafios", "challenges", "Os seus desafios de hoje", "Your challenges for today"));
        add(run(g, "patrimonio", "worth", "Quanto você tinha em cada dia", "How much you had each day"));
        add(run(g, "recado", "memo", "Recados para quando você chegar a um lugar", "Notes for when you reach a place"));
        add(run(g, "carry", "", "Seus clientes de carry", "Your carry customers"));
        add(run(g, "hoje", "today", "O que falta fazer hoje", "What is left to do today"));
        add(run(g, "tempos", "clocks", "Forja, ovos, eventos: tudo o que você espera", "Forge, eggs, events: all you are waiting for"));
        add(run(g, "flip", "flipper flips bzflip", "O que comprar e revender no Bazar, suas ordens e o lucro", "What to buy and resell on the Bazaar, your orders and profit"));
        add(run(g, "upgrade", "upgrades melhorar", "O que comprar para ficar mais forte com o seu dinheiro", "What to buy to get stronger with your money"));
        add(run(g, "mineshaft", "shafts", "O que cada Mineshaft e cada corpo rendeu", "What each Mineshaft and corpse earned"));
        add(run(g, "tuneis", "tunnels", "Mapa dos Glacite Tunnels e linha até o próximo veio", "Glacite Tunnels map and line to the next vein"));
        add(run(g, "hollows", "cristais crystals", "Tudo o que há nas Crystal Hollows e o que falta achar", "Everything in the Crystal Hollows and what is left to find"));
        add(run(g, "minas", "mines", "Eventos das Dwarven Mines: guia, lugares e rota", "Dwarven Mines events: guide, places and route"));
        add(run(g, "f3", "", "Ajustar o F3: lado, ordem e cor de cada parte", "Adjust F3: side, order and color of each part"));
        add(run(g, "prefeito", "mayor", "Prefeito, ministro e eleição", "Mayor, minister and election"));
        add(ask(g, "lembrar ", t2("10m texto", "10m text"), "remind", "Um lembrete", "A reminder"));
        add(ask(g, "avisarpreco ", t2("450m item", "450m item"), "pricealert", "Avisa quando o item chegar no preço", "Alerts when an item reaches a price"));
        add(run(g, "protectitem", "proteger", "Protege o item da mão", "Protects the item in your hand"));
        add(run(g, "personalizar", "customitem", "Troca textura, cor, brilho e enfeites dos seus itens", "Changes texture, colour, glint and trims of your items"));
        add(run(g, "renomear", "renameitem", "Troca o nome do item da mão", "Renames the item in your hand"));
        add(run(g, "waypoint", "waypoints", "Salva coordenadas, marcadas até você excluir", "Saves coordinates, marked until you delete them"));
        add(run(g, "limparwaypoints", "clearwaypoints", "Tira as marcas que vieram do chat; as salvas ficam", "Removes marks that came from chat; saved ones stay"));
        add(run(g, "marcas", "marks", "Cores e linhas de tudo o que aparece na tela", "Colors and lines of everything on screen"));
        add(run(g, "semtraducao", "untranslated", "As frases do jogo que ainda estão em inglês", "Game text that has no translation yet"));
        add(run(g, "sons", "sounds", "O volume de cada som, e os que você troca", "The volume of each sound, and the ones you change"));
        add(run(g, "mao", "hand", "O item na mão, o golpe e a câmera", "The held item, the swing and the camera"));
        add(ask(g, "ir ", t2("NPC", "NPC"), "goto", "O caminho a pé até um NPC", "The walking path to an NPC"));
        add(run(g, "travarmouse", "lockmouse", "Segura a câmera para plantar", "Holds the camera still for farming"));
        add(run(g, "recompensa", "dailyreward", "Abre a recompensa diária do Hypixel", "Opens Hypixel's daily reward"));
        add(run(g, "configuracao", "psconfig", "Exporta ou importa a configuração do mod", "Exports or imports the mod's settings"));
        add(run(g, "atualizar", "atualizacoes updates", "A versão nova: avisar, baixar ou instalar ao fechar", "The new version: tell, download or install on close"));
        add(run(g, "diagnostico", "psdiagnosis", "Copia um resumo do jogo para pedir ajuda, sem dados seus", "Copies a summary of the game to ask for help, with none of your data"));
        add(run(g, "versao", "psversion", "Vê se saiu uma versão nova do mod", "Checks if a new version of the mod is out"));
        add(run(g, "copiaropcoes", "copyoptions", "Suas opções em um código para os amigos", "Your options as a code for friends"));
        add(run(g, "colaropcoes", "pasteoptions", "Usa o código de um amigo", "Uses a friend's code"));
        add(run(g, "coords", "", "Manda onde você está no chat", "Sends where you are to chat"));
        add(run(g, "bloodrush", "", "Liga ou desliga a rota direta até o sangue", "Turns the straight route to blood on or off"));
        add(run(g, "limpar", "clearmode", "Só limpar salas: a rota ignora os secrets", "Clear mode: the route skips secrets"));
        add(ask(g, "rota ", t2("ajuda", "help"), "route", "Grava a sua rota de secrets em uma sala", "Records your secret route in a room"));
        add(run(g, "fantasma", "ghost", "A sua melhor passagem pela sala", "Your best pass through the room"));
        add(ask(g, "nota ", t2("texto", "text"), "roomnote", "Escreve um recado no bloco que você olha", "Leaves a note on the block you look at"));
        add(ask(g, "mochila ", t2("1 nome", "1 name"), "backpackname", "Dá nome a uma mochila", "Names a backpack"));
        add(run(g, "compactchat", "", "Junta as mensagens repetidas do chat", "Groups repeated chat messages"));
        add(run(g, "escuro", "darkmode", "Escurece o jogo, para jogar à noite", "Darkens the game for playing at night"));
        add(ask(g, "ceu ", t2("noite", "night"), "skytime", "Troca a hora do céu, só para você", "Changes the sky's time, only for you"));
        add(ask(g, "fpsfundo ", t2("10", "10"), "bgfps", "Quantos FPS quando o jogo está atrás de outra janela", "How many FPS when the game is behind another window"));
        add(run(g, "travadas", "lagreport", "Por que o jogo travou e o que fazer", "Why the game froze and what to do"));
        add(run(g, "reparty", "rp", "Desfaz o grupo e chama todos de novo", "Disbands and invites everyone again"));
    }

    private final Notebook book;

    public Commands(Notebook book) { this.book = book; }

    private static String t2(String pt, String en) { return pt + "\n" + en; }

    private static void add(Command c) { ALL.add(c); }

    private static Command run(Group g, String line, String also, String pt, String en) { return new Command(g, How.RUN, line, "", also, false, pt, en, "", ""); }

    private static Command ask(Group g, String line, String hint, String also, String pt, String en) { return new Command(g, How.ASK, line, hint, also, false, pt, en, "", ""); }

    private static Command sure(Group g, String line, String also, String pt, String en) { return new Command(g, How.CONFIRM, line, "", also, false, pt, en, "", ""); }

    public static List<Command> all() { return List.copyOf(ALL); }

    /** O comando com este nome, ou com este outro nome; o do PaivaSky primeiro. Nulo se não há. */
    public static Command named(String name) {
        String typed = name.strip().toLowerCase(java.util.Locale.ROOT);
        return typed.isEmpty() ? null : ALL.stream().filter(c -> c.line.strip().equalsIgnoreCase(typed) || List.of(c.also.split(" ")).contains(typed))
                .min(Comparator.comparing((Command c) -> c.group != Group.MOD).thenComparing(c -> !c.line.strip().equalsIgnoreCase(typed)).thenComparing(Command::how)).orElse(null);
    }

    /** Um comando deste mod, pelo nome exato. */
    static Command find(String line) { return ALL.stream().filter(c -> c.group == Group.MOD && c.line.equals(line)).findFirst().orElseThrow(); }

    /** O que falta escrever, no idioma do jogador. */
    public static String hint(Command c) {
        int cut = c.hint.indexOf('\n');
        return cut < 0 ? c.hint : t(c.hint.substring(0, cut), c.hint.substring(cut + 1));
    }

    public static String name(Group g) {
        return switch (g) {
            case ITEMS -> t("Encantar e reforjar", "Enchant and reforge");
            case BAGS -> t("Bolsas e baús", "Bags and storage");
            case MARKET -> t("Compra e venda", "Buying and selling");
            case RECIPES -> t("Fabricar", "Crafting");
            case PROGRESS -> t("Progresso", "Progress");
            case TRAVEL -> t("Viajar", "Travel");
            case DUNGEON -> t("Dungeon e Kuudra", "Dungeons and Kuudra");
            case GARDEN -> "Garden";
            case PEOPLE -> t("Grupo e conversa", "Party and chat");
            case ISLAND -> t("Sua ilha", "Your island");
            case COOP -> "Co-op";
            case OTHER -> t("Outros", "Other");
            case MOD -> "PaivaSky";
        };
    }

    public void used(Command c) { book.add(USED + c.key(), 1); }

    long times(Command c) { return book.get(USED + c.key()); }

    /** Os que você mais usa por este menu, do mais usado para o menos. */
    public List<Command> favorites(int most) { return ALL.stream().filter(c -> times(c) > 0).sorted(Comparator.comparing((Command c) -> -times(c))).limit(most).toList(); }

    /** Procura no nome, nos outros nomes, no que ele faz e no assunto. O que foi digitado como comando vem primeiro. */
    public List<Command> search(String query) {
        String typed = Search.simple(query.strip().replaceFirst("^/", ""));
        if (typed.isEmpty()) return List.of();
        return ALL.stream().filter(c -> Search.matches(c.line + " " + c.also + " " + c.pt + " " + c.en + " " + name(c.group), typed))
                .sorted(Comparator.comparing((Command c) -> rank(c, typed)).thenComparing(c -> -times(c))).toList();
    }

    private static int rank(Command c, String typed) {
        Set<String> names = new LinkedHashSet<>(List.of(c.also.split(" ")));
        names.add(c.line.strip().toLowerCase(java.util.Locale.ROOT));
        if (names.contains(typed)) return 0;
        for (String n : names) if (!n.isEmpty() && n.startsWith(typed)) return 1;
        return Search.matches(c.pt + " " + c.en, typed) ? 2 : 3;
    }
}
