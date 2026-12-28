package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Edition;
import com.exemplo.paivapack.core.PlayStyle;
import com.exemplo.paivapack.core.Search;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.performance.Performance;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;

/**
 * Uma linha do menu: uma função que liga e desliga. O nome da opção é o mesmo do campo em {@link Config}.
 *
 * @param option vazio na linha que liga todas da categoria
 */
record Feature(Category category, String option, String portuguese, String english, String detailPt, String detailEn) {
    private static final List<Feature> ALL = new ArrayList<>();
    private static final String STYLE = "style:";

    static List<Feature> all() { return ALL; }

    /** A página de um estilo de jogo: a linha que o escolhe e as funções dele que existem nesta edição. */
    static List<Feature> of(PlayStyle p) {
        List<Feature> page = new ArrayList<>();
        page.add(new Feature(Category.DUNGEON, STYLE + p.name(), "Usar este estilo", "Use this style", p.portuguese, p.english));
        for (String o : p.options) ALL.stream().filter(f -> f.option.equals(o)).forEach(page::add);
        return page;
    }

    private PlayStyle style() { return option.startsWith(STYLE) ? PlayStyle.valueOf(option.substring(STYLE.length())) : null; }

    String name() { return Words.t(portuguese, english); }

    String detail() { return Words.t(detailPt, detailEn); }

    /** Procura nos dois idiomas: muita gente conhece a função pelo nome em inglês. */
    boolean matches(String query) {
        return Search.matches(portuguese + " " + english + " " + detail() + " " + category.label(), query);
    }

    boolean on() {
        if (option.isEmpty()) return ALL.stream().filter(this::sibling).allMatch(Feature::on);
        if (style() != null) return PlayStyle.of(PaivaPack.config()) == style();
        try {
            return Config.class.getField(option).getBoolean(PaivaPack.config());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(option, e);
        }
    }

    void set(boolean value) {
        if (option.isEmpty()) {
            ALL.stream().filter(this::sibling).forEach(f -> f.set(value));
        } else if (style() != null) {
            if (value) style().use(PaivaPack.config());
            else style().leave(PaivaPack.config());
        } else if (option.equals("lightVideo")) {
            Performance.setVideo(value, PaivaPack.config().minVideo);
        } else if (option.equals("minVideo")) {
            Performance.setVideo(PaivaPack.config().lightVideo, value);
        } else {
            try {
                Config.class.getField(option).setBoolean(PaivaPack.config(), value);
                // O desenho do mapa fica pronto de antemão; a troca da lava só aparece refazendo
                // O chat do jogo guarda as linhas já quebradas; desligado o novo, ele precisa das antigas
                if (option.equals("newChat") || option.equals("chatHistory")) Minecraft.getInstance().gui.hud.getChat().rescaleChat();
                if (option.equals("lavaAsWater")) Minecraft.getInstance().levelExtractor.allChanged();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(option, e);
            }
        }
    }

    static boolean anyOn() { return ALL.stream().anyMatch(f -> !f.option.isEmpty() && f.on()); }

    /** Desliga o mod inteiro e guarda o que estava ligado. Desligar de novo, sem ter voltado, só acrescenta ao que já estava guardado. */
    static void allOff(Config c) {
        Set<String> were = new LinkedHashSet<>(c.turnedOff);
        for (Feature f : ALL) {
            if (f.option.isEmpty() || !f.on()) continue;
            were.add(f.option);
            f.set(false);
        }
        c.turnedOff = new ArrayList<>(were);
    }

    /** Religa o que estava ligado antes. O que o jogador ligou nesse meio-tempo continua ligado. */
    static void allBack(Config c) {
        for (Feature f : ALL) if (c.turnedOff.contains(f.option) && !f.on()) f.set(true);
        c.turnedOff = new ArrayList<>();
    }

    private boolean sibling(Feature f) { return f != this && f.category == category; }

    private static void add(Category c, String option, String pt, String en, String detailPt, String detailEn) {
        ALL.add(new Feature(c, option, pt, en, detailPt, detailEn));
    }

    static {
        Category c = Category.KEYS;
        add(c, "keys", "Teclas de comando", "Command keys", "Uma tecla manda um comando, só no Hypixel.", "One key sends one command, only on Hypixel.");
        add(c, "aliasesOn", "Comandos curtos", "Short commands", "Você digita /g e o jogo envia /warp garden.", "You type /g and the game sends /warp garden.");
        add(c, "wheel", "Roda de atalhos", "Shortcut wheel", "Segure V, aponte para um atalho e solte.", "Hold V, point at a shortcut and let go.");
        add(c, "hubMenu", "Menu da tecla K", "K key menu", "Todas as telas do mod: /flips, /runs e as outras.", "Every screen of the mod: /flips, /runs and the rest.");
        add(c, "commandMenu", "Menu de comandos", "Command menu", "/comandos: todos os do Hypixel por assunto, com busca.", "/cmds: every Hypixel command by subject, with search.");
        add(c, "travelMenu", "Menu de viagem", "Travel menu", "/viagem: digite o lugar e Enter. Guarda os mais usados.", "/travel: type the place and Enter. Remembers the most used.");
        add(c, "loadoutKeys", "Teclas do loadout", "Loadout keys", "No menu de loadouts, 1, 2, 3... escolhe cada um.", "In the loadouts menu, 1, 2, 3... picks each one.");
        add(c, "petKeys", "Teclas dos pets", "Pet keys", "No menu de pets, 1 a 9 chamam cada um.", "In the pets menu, 1 to 9 summon each one.");
        add(c, "petWheel", "Pets em roda", "Pet wheel", "O menu de pets em volta do mouse. Clique ou aperte 1 a 9.", "The pets menu around the mouse. Click or press 1 to 9.");
        add(c, "slotBinds", "Ligar espaços", "Slot binding", "B em dois espaços liga; shift e clique troca os itens.", "B on two slots binds them; shift-click swaps them.");
        add(c, "slotLocks", "Trancar espaços", "Lock slots", "B duas vezes no mesmo espaço: nada sai nem entra nele.", "B twice on the same slot: nothing leaves or enters it.");
        add(c, "refill", "Abastecer pelos sacks", "Refill from sacks", "/abastecer mostra o que falta. /perolas, /leaps e /booms.", "/refill shows what is missing. /pearls, /leaps and /booms.");

        c = Category.CHAT;
        add(c, "newChat", "Chat novo", "New chat", "Letra bonita, abas, busca, cores por canal. Sem fundo.", "Clean type, tabs, search, a color per channel. No box.");
        add(c, "chatFaces", "Rosto no chat", "Faces in chat", "O rosto de quem falou, ao lado do nome.", "The face of who spoke, next to the name.");
        add(c, "chatRanks", "Rank no chat", "Ranks in chat", "Mostra o nível e o rank antes do nome.", "Shows the level and the rank before the name.");
        add(c, "chatMention", "Quando falam de você", "When you are mentioned", "Marca a mensagem com o seu nome e toca um som baixo.", "Marks the message with your name and plays a soft sound.");
        add(c, "chatHistory", "Histórico longo", "Long history", "10 mil mensagens, que ficam ao trocar de servidor.", "10,000 messages, kept when you change servers.");
        add(c, "translate", "Tradutor", "Translator", "Botão Traduzir ao escrever e em cada mensagem do chat novo.", "A Translate button as you type and on each new-chat message.");
        add(c, "translateAll", "Traduzir os outros sozinho", "Translate others by itself", "Party, guild, co-op e privadas. Vão para o site MyMemory.", "Party, guild, co-op and private. Sent to the MyMemory site.");
        add(c, "gamePt", "Jogo em português", "Game in Portuguese", "Descrição de item e menus. Segure Alt para ver em inglês.", "Item descriptions and menus. Hold Alt for English.");
        add(c, "gamePtBoard", "Placar em português", "Scoreboard in Portuguese", "O placar do lado e a barra do boss.", "The side scoreboard and the boss bar.");
        add(c, "gamePtChat", "Avisos em português", "Game messages in Portuguese", "O que o jogo e os NPCs dizem no chat. Jogador nunca muda.", "What the game and NPCs say. Players are never changed.");
        add(c, "gamePtTitle", "Títulos em português", "Titles in Portuguese", "O texto grande no meio da tela e a frase em cima dos itens.", "The big text on screen and the line above your items.");
        add(c, "gamePtTab", "Tab em português", "Tab list in Portuguese", "A lista que abre com Tab. O nome de quem joga nunca muda.", "The list that opens with Tab. Player names never change.");
        add(c, "translateNpc", "NPC pelo tradutor da internet", "NPCs by the web translator", "A fala que o mod não conhece vai para o site MyMemory.", "Lines the mod does not know are sent to MyMemory.");
        add(c, "compactChat", "Chat compacto", "Compact chat", "Mensagem repetida vira uma só, com [2x].", "A repeated message becomes one, with [2x].");
        add(c, "placesOn", "Lugares salvos", "Saved places", "/waypoint: escreva a coordenada e ela fica marcada até excluir.", "/waypoint: type coordinates, marked until you delete them.");
        add(c, "placeAlert", "Avisar ao chegar no lugar", "Alert at saved places", "O nome do lugar salvo aparece grande quando você chega nele.", "The name of a saved place shows up big when you get there.");
        add(c, "coords", "Coordenadas", "Coordinates", "As de qualquer chat viram marca. /coords manda a sua.", "Any chat's coordinates get marked. /coords sends yours.");
        add(c, "partyCommands", "Pedidos do grupo", "Party commands", "Alguém do grupo escreve !warp, !pt, !coords, !f7...", "Someone in the party types !warp, !pt, !coords, !f7...");
        add(c, "npcTalk", "Conversa automática com NPC", "Auto NPC dialogue", "Responde sozinho. Contra as regras: você assume o risco.", "Answers by itself. Against the rules: at your own risk.");
        add(c, "autoGg", "gg automático", "Auto GG", "Escreve gg no fim da dungeon, do Kuudra e dos jogos.", "Says gg when a dungeon, Kuudra or a game ends.");
        add(c, "autoTip", "Gorjeta automática", "Autotip", "Manda /tipall a cada 15 min. Sai sozinho: o risco é seu.", "Sends /tipall every 15 min by itself: at your own risk.");
        add(c, "dailyReward", "Recompensa diária", "Daily reward", "Avisa quando ela chega e abre a página com uma tecla.", "Tells you when it is ready and opens the page with one key.");
        add(c, "lobbySeen", "Lobby repetido", "Lobby seen before", "Avisa quando você volta a um servidor em que já esteve.", "Tells you when you return to a server you were in.");
        add(c, "partyBack", "Voltar ao grupo refeito", "Rejoin a remade party", "Aceita sozinho o líder que desfez e chamou de novo em 1 min.", "Auto-accepts a leader who disbands and invites again in 1 min.");
        add(c, "partyAuto", "Cumprir pedidos sozinho", "Run requests by itself", "Sem clicar: !warp, !f7, !coords... Desligado, vira botão.", "No click: !warp, !f7, !coords... When off, a button shows up.");
        add(c, "partyAutoStrangers", "Obedecer desconhecidos", "Obey strangers", "Quem veio do Party Finder também usa !pt, !kick e !inv.", "People from the Party Finder can also use !pt, !kick and !inv.");
        add(c, "chatFilter", "Filtro do chat", "Chat filter", "Esconde lobby, teleporte e avisos do bazar.", "Hides lobby, warp and bazaar notices.");
        add(c, "hideCombat", "Esconder combate", "Hide combat", "Dano de habilidade, cura, recarga e autopet.", "Ability damage, healing, cooldown and autopet.");
        add(c, "hideAds", "Esconder vendas", "Hide selling", "Quem anuncia compra, venda ou mostra item.", "People advertising trades or showing items.");
        add(c, "hideBuffs", "Esconder bônus do dia", "Hide daily buffs", "Sky Mall, Lottery e Dicer.", "Sky Mall, Lottery and Dicer.");
        add(c, "hideCreatures", "Esconder criaturas comuns", "Hide common creatures", "Na pesca, só as raras continuam no chat.", "While fishing, only rare ones stay in chat.");
        add(c, "hideCoop", "Esconder chat do co-op", "Hide co-op chat", "Some com as mensagens do co-op.", "Removes co-op messages.");
        add(c, "chatHide", "Esconder o que eu escolher", "Hide what I choose", "Some com a mensagem que tiver o texto.", "Removes any message with that text.");
        add(c, "snoozeNags", "Calar lembretes", "Hush reminders", "O aviso que se repete ganha um botão para calar por hoje.", "A reminder that keeps coming gets a button to hush it today.");
        add(c, "chatAlert", "Meus avisos", "My alerts", "Aviso grande quando o texto aparece no chat.", "Big alert when that text shows up in chat.");
        add(c, "chatSwap", "Trocar palavras", "Replace words", "Mostra outra palavra no lugar, só para você.", "Shows another word instead, only for you.");
        add(c, "slangHints", "Gírias explicadas", "Slang explained", "Mouse em cima de wts, lbin, s+: o que quer dizer.", "Hover wts, lbin, f7 s+ to see what it means.");
        add(c, "chatCopy", "Copiar mensagem", "Copy message", "Ctrl e clique em uma mensagem do chat.", "Ctrl and click a chat message.");
        add(c, "timestamps", "Hora no chat", "Time in chat", "Mostra a hora antes de cada mensagem.", "Shows the time before each message.");
        add(c, "dropShare", "Contar o drop raro", "Share rare drops", "Os mais raros e os de 5m ou mais: botão ou tecla Y.", "The rarest and those of 5m or more: button or Y key.");
        add(c, "dropShareAuto", "Contar sozinho", "Share by itself", "Manda sem você apertar nada. O risco é seu.", "Sends without a press. The risk is yours.");
        add(c, "rngPost", "Drops no canal RNG", "Drops on the RNG channel", "Manda seus drops raros ao nosso Discord, com o seu nick.", "Sends your rare drops to our Discord, with your name.");
        add(c, "scamNotice", "Alerta de golpe", "Scam warning", "Avisa quando a mensagem parece golpe.", "Warns when a message looks like a scam.");
        add(c, "spookHelp", "Perguntas do Great Spook", "Great Spook questions", "Mostra a resposta da conta e um botão.", "Shows the math answer and a button.");
        add(c, "chatPeek", "Espiar o chat", "Peek at chat", "Segure Z com um menu aberto para ler o chat.", "Hold Z with a menu open to read chat.");
        add(c, "chatKey", "Tecla do botão", "Chat button key", "Y aperta o último botão que veio no chat.", "Y presses the last button that came in chat.");

        c = Category.INVENTORY;
        add(c, "search", "Barra de pesquisa", "Search bar", "Destaca o item no baú e no inventário.", "Highlights the item in chests and your inventory.");
        add(c, "storageSearch", "Achar em outros baús", "Find in other chests", "Diz em qual mochila está o item pesquisado.", "Tells which backpack holds the item you search.");
        add(c, "islandChests", "Baús da sua ilha", "Your island chests", "/achar item: em qual baú está. O mod lembra os que você abriu.", "/find item: which chest has it. Remembers the ones you opened.");
        add(c, "coflPrices", "Preços do SkyCofl", "SkyCofl prices", "Mediana, volume e o que o item já custou.", "Median, volume and what the item sold for.");
        add(c, "tradeGuard", "Troca protegida", "Trade guard", "Quanto vale cada lado e o que o outro tirou.", "What each side is worth and what they took out.");
        add(c, "tradeOffers", "Quanto oferecer", "What to offer", "Na troca: 10, 15 e 20% abaixo do que os itens valem.", "When trading: 10, 15 and 20% below what the items are worth.");
        add(c, "loanBook", "Empréstimos", "Loans", "/emprestimo: quem está com o quê. Sai da lista ao devolver.", "/loan: who has what. Leaves the list when returned.");
        add(c, "reforgeHelp", "Reforge certa", "Right reforge", "Escolha uma no ferreiro. O clique para quando ela sai.", "Pick one at the blacksmith. Clicks stop when it comes.");
        add(c, "auctionAlerts", "Avisos do leilão", "Auction alerts", "Quando cobrem seu lance e quando seu item vende.", "When you are outbid and when your item sells.");
        add(c, "priceAlerts", "Aviso de preço", "Price alert", "/avisarpreco 450m valkyrie, ou na tela do item (H).", "/pricealert 450m valkyrie, or on the item screen (H).");
        add(c, "craftGoals", "Montar um item", "Craft planner", "/montar: o que falta, onde está e quanto custa.", "/craftplan: what is missing, where it is and what it costs.");
        add(c, "craftKeep", "Separado para montar", "Kept for crafting", "No item: quanto o /montar vai usar e quanto dá para vender.", "On the item: how much /craftplan needs and how much is free.");
        add(c, "coinGoals", "Metas de moedas", "Coin goals", "/metas: quanto falta e em quantos dias, no seu ritmo.", "/goals: how much is left and how many days, at your pace.");
        add(c, "fortuneLog", "Seu patrimônio no tempo", "Your worth over time", "/patrimonio: moedas e itens de cada dia, em um gráfico.", "/worth: coins and items of each day, on a chart.");
        add(c, "goalDelay", "Quanto atrasa a meta", "How much it delays a goal", "No item: quantos dias a compra atrasa a sua meta de moedas.", "On the item: how many days buying it delays your coin goal.");
        add(c, "coinReserve", "Reserva de moedas", "Coin reserve", "/reserva 50m: avisa quando a compra deixaria menos que isso.", "/reserve 50m: warns when a purchase would leave less.");
        add(c, "idleItems", "Itens parados", "Idle items", "/parados: o que está no baú há dias sem uso, e quanto vale.", "/idle: what sits unused in storage for days, and its worth.");
        add(c, "timePlan", "Tenho pouco tempo", "Short on time", "/tenho 30m: o que mais rende para você nesse tempo.", "/ihave 30m: what pays you the most in that time.");
        add(c, "coflHistory", "Itens, receitas e preços", "Items, recipes and prices", "Aperte H sobre um item, ou use /itens.", "Press H over an item, or use /items.");
        add(c, "chestValue", "Valor do baú", "Chest value", "Soma o preço de tudo o que está ali.", "Adds up the price of everything inside.");
        add(c, "itemList", "Todos os itens ao lado", "All items beside", "Em páginas, com a pesquisa logo embaixo.", "In pages, with the search right below.");
        add(c, "itemListMarket", "Clique abre AH ou Bazar", "Click opens AH or Bazaar", "Na lista. O botão direito mostra preços e gráfico.", "In the list. Right click shows prices and chart.");
        add(c, "itemEstimate", "Valor estimado do item", "Estimated item value", "Com o mouse em cima: tudo o que foi posto nele e o total.", "While hovering: everything applied to it and the total.");
        add(c, "valueList", "O que mais vale no baú", "Most valuable in chest", "Uma lista ao lado, do mais caro ao mais barato.", "A list on the side, most expensive first.");
        add(c, "forgeProfit", "Melhores da Forge", "Best Forge items", "Ao abrir a Forge, o que rende mais por hora.", "When you open the Forge, what pays most per hour.");
        add(c, "forgePlan", "Forge até você voltar", "Forge until you return", "/forjar 8h: o que dá mais lucro e fica pronto a tempo.", "/forgeplan 8h: what pays most and is ready in time.");
        add(c, "bitsProfit", "Melhores compras com Bits", "Best Bits buys", "Na loja da Elizabeth, quantas moedas cada Bit vira.", "In Elizabeth's shop, how many coins each Bit makes.");
        add(c, "minionProfit", "Lucro do minion", "Minion profit", "No menu dele: por dia, mês e ano, e a ilha toda.", "In its menu: per day, month and year, and the island.");
        add(c, "minionPanel", "Painel dos minions", "Minions panel", "Na ilha, a soma dos minions que você já abriu.", "On your island, the sum of the minions you opened.");
        add(c, "cooldowns", "Tempo das habilidades", "Ability cooldowns", "Mostra no item quanto falta para voltar.", "Shows on the item how long until it is back.");
        add(c, "protectItems", "Proteger itens", "Protect items", "L em cima do item: ele não é jogado fora nem vendido.", "L over an item: it cannot be dropped or sold.");
        add(c, "protectStars", "Proteger estrelas", "Protect starred", "Item com estrela não é jogado, vendido nem desmontado.", "Starred items are not dropped, sold or salvaged.");
        add(c, "protectRecomb", "Proteger recombobulados", "Protect recombobulated", "O mesmo para item com a raridade aumentada.", "The same for items with upgraded rarity.");
        add(c, "rarity", "Cor da raridade", "Rarity color", "Pinta o fundo do item pela raridade.", "Tints the item background by rarity.");
        add(c, "rarityLetters", "Letra da raridade", "Rarity letter", "A inicial no canto do item: C, U, R, E, L, M, D.", "The initial on the item corner: C, U, R, E, L, M, D.");
        add(c, "experiments", "Mesa de experimentos", "Experimentation table", "Lembra a sequência, os números e as cartas.", "Remembers the sequence, the numbers and the cards.");
        add(c, "dryStreak", "Seca de ultrarraros", "Ultra-rare drought", "/mesa: rodadas e XP desde o último no Superpairs.", "/superpairs: rounds and XP since the last one.");
        add(c, "sellHelp", "O que vender", "What to sell", "Marca o que o bazar vai vender e o que desmontar.", "Marks what the bazaar will sell and what to salvage.");
        add(c, "itemPrice", "Preço do item", "Item price", "Bazar, leilão, NPC e o valor do que foi posto.", "Bazaar, auction, NPC and the value of what was applied.");
        add(c, "priceHours", "Preço em horas suas", "Price in your hours", "Quantas horas do que você mais faz pagam o item.", "How many hours of what you do most pay for the item.");
        add(c, "averagePrice", "Média de 3 dias", "3-day average", "Ao lado do preço de agora, para saber se está caro.", "Next to the current price, to tell if it is high.");
        add(c, "slowSale", "Quase não vende", "Barely sells", "Avisa no item quando o Bazar vende poucos dele por dia.", "Tells on the item when the Bazaar trades few of it a day.");
        add(c, "craftCost", "Custo de craft", "Raw craft cost", "Peça por peça, comprando ou fabricando o mais barato.", "Part by part, bought or crafted, whichever is cheaper.");
        add(c, "starCost", "Custo das estrelas", "Star cost", "Quanto custa a próxima estrela e quanto falta para todas.", "The cost of the next star, and of all that are left.");
        add(c, "salvageValue", "Vender ou desmanchar", "Sell or salvage", "Quanta essência o item vira. Verde quando vale mais que vender.", "How much essence it gives. Green when it beats selling.");
        add(c, "itemInfo", "Detalhes do item", "Item details", "Qualidade de dungeon, contadores e data.", "Dungeon quality, counters and date.");
        add(c, "enchantColors", "Cor dos encantamentos", "Enchantment colours", "Arco-íris no máximo e dourado a um nível dele.", "Rainbow at the top level, gold one level below.");
        add(c, "enchantMotion", "Arco-íris em movimento", "Moving rainbow", "O encantamento no máximo muda de cor o tempo todo.", "Maxed enchantments keep changing colour.");
        add(c, "levels", "Níveis nos itens", "Levels on items", "Pet, skill, coleção, minion, livro e bolo.", "Pet, skill, collection, minion, book and cake.");
        add(c, "duplicates", "Acessório repetido", "Duplicate accessory", "Marca os iguais na bolsa e no inventário.", "Marks equal ones in the bag and inventory.");
        add(c, "shiftSweep", "Shift arrastando", "Shift and drag", "Segure Shift e o clique e passe pelos itens: todos vão.", "Hold Shift and click, and sweep over items: they all move.");
        add(c, "renameItems", "Renomear itens", "Rename items", "/renomear: nome, cores e degradê. Só você vê.", "/renameitem: name, colors and gradient. Only you see it.");
        add(c, "storageBoard", "Tudo guardado em uma tela", "All storage on one screen", "/ec ou /bp: todas as páginas e mochilas juntas. Clique abre.", "/ec or /bp: every page and backpack together. Click to open.");
        add(c, "storageBoardFit", "Fazer o Ender Chest caber", "Fit the Ender Chest", "Diminui a interface só nessa tela, para caber sem rolar.", "Shrinks the interface on that screen only, so it fits.");
        add(c, "storagePreview", "Ver dentro da mochila", "Look inside backpacks", "No /storage, passe o mouse. /mochila 3 Nome.", "Hover them in /storage. /backpackname 3 Name.");
        add(c, "wardrobe", "Guarda-roupa", "Wardrobe", "Você com cada conjunto. Teclas 1 a 9. Editar abre o normal.", "You in each set. Keys 1 to 9. Edit opens the normal menu.");
        add(c, "museum", "Museu", "Museum", "Diz no item se ainda falta doar.", "Tells on the item if it is not donated yet.");
        add(c, "equipment", "Equipamentos e pet", "Equipment and pet", "Abra /equipment e /pets uma vez.", "Open /equipment and /pets once.");
        add(c, "buttons", "Botões no inventário", "Inventory buttons", "14 atalhos em volta do inventário, e até 12 criados por você.", "14 shortcuts around the inventory, and up to 12 of your own.");
        add(c, "itemCompare", "Comparar itens", "Compare items", "K em um item; os outros mostram a diferença.", "K on an item; the others show the difference.");
        add(c, "missingEnchants", "Encantamentos que faltam", "Missing enchantments", "Shift mostra o que falta e o que sobe, com o preço.", "Shift shows what is missing or can go up, with prices.");
        add(c, "tooltipScroll", "Rolar descrições", "Scroll tooltips", "Roda: sobe e desce. Shift: para os lados. Ctrl: tamanho.", "Wheel: up and down. Shift: sideways. Ctrl: size.");
        add(c, "keepCursor", "Mouse no lugar", "Keep the cursor", "Entre um menu e outro, ele não volta ao meio.", "Between menus it does not jump to the middle.");
        add(c, "askPrice", "Quanto pedir no leilão", "What to ask", "Preço, taxas e quanto sobra ao criar um BIN.", "Price, fees and what is left when you create a BIN.");
        add(c, "priceWarning", "Leilão fora do preço", "Auction price warning", "Avisa se está caro ou se você vende barato.", "Tells you if it is overpriced or you sell too low.");
        add(c, "paidPrice", "Quanto você pagou", "What you paid", "Nas suas compras da AH: o preço pago e se vender dá lucro.", "On your AH buys: the price paid and if selling makes a profit.");
        add(c, "awayNews", "Enquanto você esteve fora", "While you were away", "O que subiu, caiu ou foi mudado nos seus itens. /novidades", "What went up, down or was changed in your items. /whatsnew");
        add(c, "buySeason", "Hora de comprar", "When to buy", "No /itens: a época em que ele costuma ficar mais barato.", "In /items: the season when it tends to be cheapest.");
        add(c, "beginnerTips", "Dicas para iniciante", "Beginner tips", "No item: de onde vem, para que serve e se vale guardar.", "On the item: where it comes from, its use and if to keep it.");
        add(c, "soulGuard", "Não apagar almas", "Keep your souls", "Na lista de almas da foice, apagar pede dois cliques.", "In the scythe's soul list, removing takes two clicks.");
        add(c, "auctionDeals", "Barato ou caro na AH", "Cheap or dear on the AH", "Na lista: quanto cada BIN está abaixo ou acima do que vale.", "In the list: how far each BIN is below or above its worth.");
        add(c, "shopDeals", "Melhor compra das lojas", "Best shop deals", "O que mais rende por Brass, Bits, medalha ou cupom.", "What pays most per Brass, Bits, medal or coupon.");
        add(c, "searchSum", "Conta na pesquisa", "Sums in the search", "10x10 ou 64*1.2m na pesquisa. Enter copia o resultado.", "10x10 or 64*1.2m in the search. Enter copies the result.");
        add(c, "signFind", "Sugestões na pesquisa da AH", "AH search suggestions", "Itens enquanto você digita na AH e no Bazar. Clique ou Tab.", "Items as you type in the AH and Bazaar. Click or Tab.");
        add(c, "signAmounts", "Quantidades prontas", "Quick amounts", "64, 1.024, 71.680 e o que faltou, na placa do Bazar.", "64, 1,024, 71,680 and what was missing, on the Bazaar sign.");
        add(c, "signAuctionFill", "Preço do BIN já escrito", "BIN price filled in", "A placa abre com o menor preço menos 1. Você confirma.", "The sign opens at the lowest price minus 1. You confirm.");
        add(c, "signAuction", "Preço do leilão pronto", "Quick auction price", "Na placa do preço: 1 a menos que o menor, igual e a média.", "On the price sign: 1 below the lowest, equal, and average.");
        add(c, "signSum", "Conta na placa", "Sums on signs", "Mostra o resultado de 64*12; Tab escreve no lugar.", "Shows the result of 64*12; Tab writes it in.");
        add(c, "bazaarOrders", "Ordens do bazar", "Bazaar orders", "Verde para pegar, dourado se passaram a sua.", "Green is ready, gold means you were beaten.");
        add(c, "auctionMarks", "Meus leilões", "My auctions", "Verde vendeu, vermelho venceu, dourado há mais barato.", "Green sold, red expired, gold has a cheaper one.");
        add(c, "bazaarFlip", "Flipper do Bazar", "Bazaar flipper", "/flip: o que comprar para revender, por lucro por hora.", "/flip: what to buy and resell, by profit per hour.");
        add(c, "upgrades", "Próximo upgrade", "Next upgrade", "/upgrade: o que comprar para dar mais dano ou ter mais vida.", "/upgrade: what to buy for more damage or more health.");
        add(c, "flipSteady", "Só preço estável no flipper", "Steady prices in the flipper", "Esconde o item com preço longe da média de 3 dias.", "Hides an item priced far from its 3-day average.");
        add(c, "flipFast", "Flipper compra na hora", "Flipper buys instantly", "Conta a compra na hora, mais cara, em vez da ordem.", "Counts buying at once, which costs more, not an order.");
        add(c, "orderWatch", "Vigiar minhas ordens", "Watch my orders", "Painel e aviso quando completa ou passam a sua.", "Panel and alert when one fills or gets beaten.");
        add(c, "bazaarKeys", "Teclas no Bazar", "Bazaar keys", "1 a 4 escolhem, Enter confirma, Backspace volta.", "1 to 4 pick, Enter confirms, Backspace goes back.");
        add(c, "sellingTotal", "Total à venda", "Total on sale", "Soma suas ofertas no Bazar e seus leilões, nesses menus.", "Adds up your Bazaar offers and auctions, in those menus.");
        add(c, "guideMarks", "O que falta nos guias", "Missing in guides", "Marca o que falta no guia, nas pedras de poder e no RNG.", "Marks what is left in the guide, power stones and RNG.");
        add(c, "harp", "Harpa", "Harp", "Marca a nota que chegou e a que vem depois.", "Marks the note that arrived and the next one.");
        add(c, "anvilHelp", "Livros na bigorna", "Books in the anvil", "Vermelho se não juntam; verde nos que juntam.", "Red when they do not combine; green when they do.");
        add(c, "accessories", "Acessórios que faltam", "Missing accessories", "Clique abre a AH ou a receita. Vermelho: falta o requisito.", "Click opens the AH or recipe. Red: you lack the requirement.");
        add(c, "fullSacks", "Sacks cheios", "Full sacks", "Marca no sack o que não cabe mais.", "Marks what no longer fits in the sack.");

        c = Category.DUNGEON;
        add(c, "secretRoute", "Rota de secrets", "Secret route", "Mostra o caminho, um secret por vez.", "Shows the way, one secret at a time.");
        add(c, "routeAfterClear", "Rota só com a sala limpa", "Route after clearing", "Os secrets e a rota aparecem quando os mobs acabam.", "Secrets and the route show up once the mobs are gone.");
        add(c, "routeBest", "Melhor rota a partir de você", "Best route from you", "Ordena os secrets e acha o caminho de onde você está.", "Orders the secrets and finds the way from where you are.");
        add(c, "allSecrets", "Todos os secrets da sala", "All secrets in the room", "Marca de uma vez os que faltam, com ou sem rota.", "Marks the ones left at once, with or without a route.");
        add(c, "dungeonKeys", "Chave da dungeon", "Dungeon keys", "Contorno e aviso quando a chave está à vista.", "Outline and alert once the key is in sight.");
        add(c, "dungeonDoors", "Portas da dungeon", "Dungeon doors", "Wither e sangue marcadas através da parede; verdes com a chave.", "Wither and blood doors marked through walls; green with the key.");
        if (Edition.FULL) add(c, "doorRooms", "Sala atrás da porta", "Room behind the door", "Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk.");
        if (Edition.FULL) add(c, "glassDoors", "Portas de vidro", "Glass doors", "Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk.");
        add(c, "doorRoute", "Caminho até a porta", "Route to the door", "Com a chave na mão, uma linha no mundo e no mapa leva até ela.", "With the key picked up, a line in the world and map leads there.");
        add(c, "bloodRusher", "Blood rusher", "Blood rusher", "Só a rota da porta e os mobs com estrela, até o sangue abrir.", "Only the way to the door and starred mobs, until blood opens.");
        add(c, "clearMode", "Só limpar salas", "Clear mode", "Ignora os secrets: leva aos mobs e à próxima sala por limpar.", "Skips secrets: leads to mobs, then the next room to clear.");
        add(c, "clearFirst", "Limpar primeiro", "Clear first", "Leva aos mobs e às salas por limpar; depois voltam os secrets.", "Leads to mobs and rooms to clear; then secrets come back.");
        add(c, "quickRoute", "Rota com teleporte", "Teleport route", "As rotas entre salas mostram onde usar Etherwarp e teleporte.", "Routes between rooms show where to Etherwarp and teleport.");
        add(c, "starredMobs", "Mobs com estrela", "Starred mobs", "Contorna os que você vê, e morcegos.", "Outlines the ones you can see, and bats.");
        if (Edition.FULL) add(c, "mobsThroughWalls", "Mobs através da parede", "Mobs through walls", "Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk.");
        if (Edition.FULL) add(c, "hiddenMobs", "Revelar invisíveis", "Reveal invisible mobs", "Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk.");
        if (Edition.FULL) add(c, "batsThroughWalls", "Morcegos através da parede", "Bats through walls", "Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk.");
        if (Edition.FULL) add(c, "dungeonAhead", "Mapa inteiro antes de abrir", "Whole map before opening", "Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk.");
        if (Edition.FULL) add(c, "doorsAhead", "Portas não descobertas", "Undiscovered doors", "Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk.");
        if (Edition.FULL) add(c, "matesThroughWalls", "Companheiros na parede", "Teammates through walls", "Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk.");
        add(c, "mimicChest", "Baú do Mimic", "Mimic chest", "Marca o baú do Mimic nos andares 6 e 7, assim que você o vê.", "Marks the Mimic chest on floors 6 and 7 once you see it.");
        add(c, "bloodWay", "Caminho até o sangue", "Path to blood", "No mapa, com quantas chaves faltam até lá.", "On the map, with how many keys are left on the way.");
        add(c, "batLines", "Linha até os morcegos", "Lines to bats", "Da mira até o morcego que está perto, na mesma sala.", "From your crosshair to a bat nearby, in the same room.");
        add(c, "strongOutline", "Cor viva nos mobs", "Vivid mob colors", "Marca os mobs da dungeon com a cor mais forte.", "Marks dungeon mobs in their strongest color.");
        add(c, "lastSeen", "Última posição vista", "Last seen spot", "Onde o mob com estrela estava quando sumiu. Dura 8 s.", "Where a starred mob was when you lost it. Lasts 8 s.");
        add(c, "lastSeenArrow", "Seta para a última posição", "Arrow to the last spot", "Na borda da tela, quando você olha para outro lado.", "At the edge of the screen when you look away.");
        add(c, "dungeonPanel", "Painel da dungeon", "Dungeon panel", "Sala, rota, secrets, tempo e mortes.", "Room, route, secrets, time and deaths.");

        add(c, "dungeonScore", "Pontuação", "Score", "Estimativa ao vivo, com aviso em 270 e 300.", "Live estimate, with a notice at 270 and 300.");
        add(c, "scoreTell", "Contar 270 e 300 ao grupo", "Tell the party 270 and 300", "Escreve no chat do grupo sozinho, uma vez cada.", "Writes in party chat by itself, once each.");
        add(c, "mimicTell", "Contar o Mimic ao grupo", "Tell the party about the Mimic", "Escreve no chat do grupo sozinho quando ele morre.", "Writes in party chat by itself when it dies.");
        add(c, "dungeonRuns", "Dungeons feitas", "Dungeon runs", "Quantas, tempo médio e lucro dos baús.", "How many, average time and chest profit.");
        add(c, "runReplay", "Replay da corrida", "Run replay", "/replay: assista no mapa por onde cada um andou.", "/replay: watch on the map where everyone went.");
        add(c, "roomPace", "Salas contra a melhor", "Rooms against your best", "Quantas salas prontas agora e nesta hora da sua melhor.", "Rooms done now and at this time of your best run.");
        add(c, "nextRoom", "Próxima sala", "Next room", "Sala limpa: o mapa aponta a mais perto em que ninguém está.", "Room done: the map points to the nearest one nobody is in.");
        add(c, "teamPlan", "Plano do time", "Team plan", "Divide as salas que faltam entre o grupo. /plano mostra tudo.", "Splits the rooms left among the party. /plan shows it all.");
        add(c, "roomGhost", "Fantasma da sala", "Room ghost", "Corra contra a sua melhor passagem por cada sala.", "Race your own best pass through each room.");
        add(c, "routeRecorder", "Gravar a sua rota", "Record your route", "/rota: grava como você faz a sala e manda para amigos.", "/route: records how you do a room, to share with friends.");
        add(c, "roomStudy", "Estudo de sala", "Room study", "/salas: a rota de cada sala em 3D, um passo por vez.", "/rooms: each room's route in 3D, one step at a time.");
        add(c, "sessionStory", "Resumo da sessão", "Session summary", "Quando você para: quantas dungeons, média, melhor e XP.", "When you stop: how many dungeons, average, best and XP.");
        add(c, "lagLost", "Tempo perdido por lentidão", "Time lost to lag", "No fim da corrida: quanto o servidor atrasou.", "After a run: how much the server slowed it down.");
        add(c, "runLoot", "Baús no histórico", "Chests in the history", "/runs: o que saiu de cada baú, custo e lucro da corrida.", "/runs: what each chest gave, its cost and the run's profit.");
        add(c, "kuudraRuns", "Histórico do Kuudra", "Kuudra history", "Guarda tempo, partes e baús de cada Kuudra.", "Saves the time, parts and chests of each Kuudra.");
        add(c, "runPanel", "Sessão de runs", "Run session", "Entre uma e outra: média, melhor, lucro e lucro por hora.", "Between runs: average, best, profit and profit per hour.");
        add(c, "runReport", "Raio-X da corrida", "Run report", "/corrida: onde foi embora o tempo, pontos, salas e mortes.", "/run: where time went, points, rooms and deaths.");
        add(c, "runTrainer", "Treinador", "Coach", "/treinador: a parte em que você mais perde tempo, por andar.", "/coach: the part where you lose the most time, per floor.");
        add(c, "bestHours", "Quando você joga melhor", "When you play best", "No treinador: a hora do dia e a partir de quando você cansa.", "In the coach: the time of day and when you start to tire.");
        add(c, "breakHint", "Hora de parar", "Time for a break", "Avisa quando suas últimas corridas ficam bem mais lentas.", "Tells you when your last runs get noticeably slower.");
        add(c, "runPace", "Ritmo ao vivo", "Live pace", "Quanto você está na frente ou atrás do seu recorde.", "How far ahead or behind your best run you are.");
        add(c, "scorePlan", "O que falta para o S+", "What is left for S+", "O caminho mais curto: secrets, criptas e Mimic.", "The shortest way: secrets, crypts and Mimic.");
        add(c, "secretHunt", "Onde buscar os secrets", "Where to get the secrets", "Faltam 3 para o S+? Diz em quais salas é mais rápido.", "Need 3 for S+? Tells you which rooms are quickest.");
        add(c, "runTeam", "O que cada um fez", "What each one did", "No fim da run: salas e secrets de cada pessoa do time.", "At the end of the run: rooms and secrets of each teammate.");
        add(c, "myRun", "Suas salas e secrets", "Your rooms and secrets", "No painel da dungeon: quantas salas e secrets você já fez.", "In the dungeon panel: rooms and secrets you have done so far.");
        add(c, "sameRoom", "Dois na mesma sala", "Two in one room", "Avisa se alguém está há 12 s na mesma sala pequena que você.", "Tells you if someone spends 12 s in the same small room as you.");
        add(c, "closeSecretChest", "Fechar o baú de secret", "Close secret chests", "Com o baú aberto, qualquer tecla ou clique já o fecha.", "With the chest open, any key or click closes it.");
        add(c, "roomMemory", "Memória das salas", "Room memory", "Seu tempo em cada sala e o secret que você costuma esquecer.", "Your time in each room and the secret you often miss.");
        add(c, "roomNotesOn", "Notas nas salas", "Room notes", "/nota texto prende um recado no bloco que você mira.", "/roomnote text pins a note to the block you look at.");
        add(c, "kitCheck", "Faltou no inventário", "Missing from inventory", "Ao entrar: avisa o que você sempre leva e não está lá.", "On entry: tells you what you always bring and is not there.");
        add(c, "outfitCheck", "Roupa errada", "Wrong outfit", "Ao entrar: avisa armadura ou pet que você nunca usa ali.", "On entry: warns of armor or a pet you never use there.");
        add(c, "teammates", "Memória de jogadores", "Player memory", "/gente: como foi com quem você já jogou, e as suas notas.", "/people: how it went with past teammates, and your notes.");
        add(c, "bestPartner", "Com quem você vai melhor", "Who you do best with", "/gente: seu tempo e pontuação com e sem cada pessoa.", "/people: your time and score with and without each person.");
        add(c, "classCheck", "Classes do grupo", "Party classes", "Antes de começar: quem é o quê, classe repetida e a que falta.", "Before it starts: who plays what, doubles and what is missing.");
        add(c, "deathRecap", "Como você morreu", "How you died", "/morte: sua vida nos últimos 10 s, os golpes e as recargas.", "/morte: your health in the last 10 s, hits and cooldowns.");
        add(c, "dangerRooms", "Onde você costuma morrer", "Where you tend to die", "Ao entrar na sala ou no boss: quantas vezes e para quem.", "On entering the room or boss: how many times and by whom.");
        add(c, "dungeonMeter", "Medidor da dungeon", "Dungeon RNG meter", "No fim da corrida: quantas faltam para o item garantido.", "After a run: how many more until the item is guaranteed.");
        add(c, "rareRooms", "Salas raras", "Rare rooms", "Avisa ao entrar em Trinity, Tomioka ou Duncan.", "Tells you when you enter Trinity, Tomioka or Duncan.");
        add(c, "terminalTraining", "Treino de terminais", "Terminal training", "/treino: os seis terminais, com o seu ping e recordes.", "/training: all six terminals, with your ping and records.");
        add(c, "quietSecrets", "Baús e alavancas sem som", "Quiet chests and levers", "Na dungeon. O som do secret continua.", "In dungeons. The secret chime stays.");
        add(c, "hideDrops", "Esconder itens do chão", "Hide floor drops", "Bênçãos, Superboom, Revive Stone, crânios e diários.", "Blessings, Superboom, Revive Stone, skulls and journals.");
        add(c, "dungeonAlerts", "Avisos da dungeon", "Dungeon notices", "Chave pega e quem errou o enigma.", "Key picked up and who failed the puzzle.");
        add(c, "dungeonTimes", "Tempos", "Splits", "Quanto durou cada parte e o seu recorde.", "How long each part took and your record.");
        add(c, "puzzles", "Enigmas", "Puzzles", "Mostra a resposta dos dez enigmas.", "Shows the answer to all ten puzzles.");
        add(c, "wrongPuzzle", "Travar erro no enigma", "Block puzzle mistakes", "Pode ferir as regras. Agachado, o clique passa.", "May break the rules. Sneak to click anyway.");
        add(c, "waterCount", "Contagem do quadro de água", "Water board countdown", "Alavanca e tempo grandes no meio da tela, com som.", "Lever and time big on screen, with a sound.");
        add(c, "terminals", "Terminais", "Terminals", "Marca o próximo clique. Você é quem clica.", "Marks the next click. You do the clicking.");
        add(c, "wrongTerminal", "Travar erro no terminal", "Block terminal mistakes", "Pode ferir as regras. Com Shift, o clique passa.", "May break the rules. Hold Shift to click anyway.");
        add(c, "melodyShow", "Melody dos outros", "Others' Melody", "Quanto falta no Melody de quem contou no chat do grupo.", "How far along the party member doing Melody is.");
        add(c, "melodyTell", "Contar o meu Melody", "Tell my Melody", "Escreve no chat do grupo sozinho a cada linha pronta.", "Writes in party chat by itself after each row.");
        add(c, "devices", "Aparelhos do andar 7", "Floor 7 devices", "Simon Says, setas, alvos e onde ficam os terminais.", "Simon Says, arrows, targets and where terminals are.");
        add(c, "targetGuess", "Próximo alvo", "Next target", "No quarto aparelho, onde um tiro pega dois que faltam.", "On the fourth device, where one shot covers two left.");
        add(c, "simonAlert", "Simon Says quebrou", "Simon Says broke", "Aviso na tela quando ele para no meio.", "On-screen alert when it stops halfway.");
        add(c, "simonTell", "Contar que o Simon quebrou", "Tell that Simon broke", "Escreve no chat do grupo sozinho.", "Writes in party chat by itself.");
        add(c, "wrongDevice", "Travar erro no aparelho", "Block device mistakes", "Pode ferir as regras. Agachado, o clique passa.", "May break the rules. Sneak to click anyway.");
        add(c, "breakerRoute", "Rota da Dungeonbreaker", "Dungeonbreaker route", "Com ela na mão: o que quebrar, em ordem, e as cargas.", "While holding it: what to break, in order, and charges.");
        add(c, "bloodCamp", "Sala do sangue", "Blood camp", "Onde e quando bater em cada mob do Watcher, contando o ping.", "Where and when to hit each Watcher mob, ping included.");
        add(c, "fireFreeze", "Tempo do Fire Freeze", "Fire Freeze timer", "Hora de usar, quando congela e quanto dura.", "When to use it, when it freezes and for how long.");
        add(c, "bossHelp", "Ajuda nos bosses", "Boss help", "Livid certo e quando bater, Spirit Bear, guardiões e dragões.", "Right Livid and when to hit, Spirit Bear, guardians, dragons.");
        add(c, "bossBarHealth", "Vida na barra do boss", "Health on the boss bar", "O número ao lado do nome: Watcher, Thorn e os Withers.", "The number by the name: Watcher, Thorn and Withers.");
        add(c, "spiritMarks", "Thorn, urso e arco", "Thorn, bear and bow", "No andar 4, marca os três quando você os vê.", "On floor 4, marks all three when you can see them.");
        add(c, "lividHealth", "Vida do Livid", "Livid health", "O número em cima do Livid certo.", "The number above the right Livid.");
        add(c, "lividSpray", "Hora do Ice Spray", "Ice Spray time", "Aviso quando o Livid passa a tomar dano.", "Alert when Livid can be hit.");
        add(c, "hideLivids", "Esconder Livids falsos", "Hide wrong Livids", "Some com os falsos assim que o certo é achado.", "Hides the fakes as soon as the right one is found.");
        add(c, "dungeonMap", "Mapa da dungeon", "Dungeon map", "O mapa que você já carrega, no canto da tela.", "The map you already carry, in the corner.");
        add(c, "rerollAdvice", "Vale usar a Kismet?", "Worth a Kismet?", "Compara o baú aberto com os que você já viu nesse andar.", "Compares the open chest with the ones you saw on that floor.");
        add(c, "secondChest", "Segundo baú com chave", "Second chest with a key", "Marca o baú que paga a Dungeon Chest Key.", "Marks the chest that pays for a Dungeon Chest Key.");
        add(c, "dungeonChests", "Lucro dos baús", "Chest profit", "Quanto vale cada baú, já sem o preço dele.", "What each chest is worth, minus its cost.");
        add(c, "croesusPlan", "Plano do Croesus", "Croesus plan", "Quais baús abrir em todas as corridas, com o seu dinheiro.", "Which chests to open across all runs, with your coins.");
        add(c, "chestItems", "Calculadora dos baús", "Chest calculator", "O preço de cada item, o custo, a sobra e qual baú abrir.", "The price of each item, the cost, what is left and what to open.");
        add(c, "chestFees", "Descontar as taxas", "Take fees off", "O lucro dos baús já sem a taxa do bazar e do leilão.", "Chest profit after the bazaar and auction fees.");
        add(c, "chestOrders", "Baús por ordem de venda", "Chests by sell offer", "O preço de quem espera no bazar, não o de vender na hora.", "The bazaar price if you wait, not the instant sell one.");
        add(c, "chestEssence", "Contar as essências", "Count essence", "Somar o preço das essências no lucro do baú.", "Adds the price of essence to the chest profit.");
        add(c, "runChests", "Baús desta corrida", "This run's chests", "Painel que compara os baús que você já olhou no fim.", "Panel comparing the chests you looked at in the end.");
        add(c, "rerollGuard", "Não gastar Kismet sem querer", "Kismet guard", "Em um baú que já é bom, pede um segundo clique.", "On a chest that is already good, asks for a second click.");
        add(c, "croesusFull", "Croesus quase cheio", "Croesus almost full", "Avisa antes de as corridas antigas começarem a sumir.", "Warns you before old runs start to disappear.");
        add(c, "partyFinder", "Procurar grupo", "Party finder", "Marca os grupos em que você pode entrar.", "Marks the parties you can join.");
        add(c, "partyFinderStats", "Quem está em cada grupo", "Who is in each party", "Pare o mouse em um grupo: Cata, recorde e itens de cada um.", "Hover a party: Cata, record and items of each player.");
        add(c, "partyStats", "Quem entrou no grupo", "Who joined the party", "Um cartão no chat: recorde, secrets, armas e o que falta.", "A card in chat: record, secrets, weapons, what is missing.");
        add(c, "partyButtons", "Botões no /pl", "Buttons in /pl", "Levar, liberar convites, passar a liderança e expulsar.", "Warp, allow invites, transfer the lead and kick.");
        add(c, "dungeonMore", "Marcos e bênçãos", "Milestones and blessings", "O marco da run, as bênçãos e quantos terminais faltam.", "Your milestone, the blessings and terminals left.");
        add(c, "shadowAssassin", "Shadow Assassin", "Shadow Assassin", "Avisa quando a borda vermelha mostra que ele vai pular.", "Warns when the red border shows it is about to jump.");
        add(c, "springBoots", "Spring Boots", "Spring Boots", "Avisa quando estão carregadas para subir no chefe.", "Tells you when they are charged for the boss.");
        add(c, "secretChime", "Som do secret", "Secret chime", "Um toque quando a sala conta mais um secret.", "A chime when the room counts one more secret.");
        add(c, "dragonTimers", "Dragões do M7", "M7 dragons", "Quanto falta para cada dragão nascer.", "How long until each dragon spawns.");
        add(c, "dragonTarget", "Para qual dragão ir", "Which dragon to go to", "Nascem dois: Healer e Tank ficam com o segundo.", "Two at once: Healer and Tank take the second.");
        add(c, "dragonLine", "Linha até o dragão", "Line to the dragon", "Da mira até onde o seu vai nascer.", "From your aim to where yours will spawn.");
        add(c, "dragonHealth", "Vida em cada dragão", "Health on each dragon", "O número em cima dele, enquanto você o vê.", "The number above it, while you can see it.");
        add(c, "dragonAreas", "Área de cada dragão", "Dragon areas", "O lugar em que ele precisa morrer.", "Where each one has to die.");
        add(c, "dragonReport", "Como foi cada dragão", "How each dragon went", "No chat: tempo, flechas suas e quando levou o gelo.", "In chat: time, your arrows and when it was sprayed.");
        add(c, "bossTimers", "Tempos do andar 7", "Floor 7 timers", "Pad, pilar, raio, Goldor, cristais e relíquias.", "Pad, pillar, lightning, Goldor, crystals and relics.");
        add(c, "bossTitles", "Avisos do andar 7", "Floor 7 alerts", "Boss parado, seção pronta, portão e cristal na mão.", "Boss stunned, section done, gate and crystal in hand.");
        add(c, "gateMark", "Marcar o portão", "Mark the gate", "O contorno some quando ele cai.", "The outline goes away when it falls.");
        if (Edition.FULL) add(c, "glassPillars", "Pilares de vidro", "Glass pillars", "Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk.");
        add(c, "terminalPanel", "Placar dos terminais", "Terminal board", "O que falta na seção, seu tempo e quem fez cada parte.", "What is left, your times and who did each part.");
        add(c, "leapCounter", "Quem já pulou", "Leap counter", "Quantos do grupo já estão com você, no andar 7.", "How many of the party are with you, on floor 7.");
        add(c, "leapAdvice", "Para quem pular", "Who to leap to", "O menu de pulo marca quem está perto de uma sala livre.", "The leap menu marks who is near a free room.");
        add(c, "leapDoor", "Quem abriu a porta", "Who opened the door", "No menu de pulo, quem abriu a última porta.", "In the leap menu, who opened the last door.");
        add(c, "leapTell", "Contar para quem pulei", "Tell who I leap to", "Escreve no chat do grupo quando você escolhe.", "Writes in party chat when you pick.");
        add(c, "leapHide", "Sumir com o grupo ao pular", "Hide the party after a leap", "Por 3 segundos, para ninguém tapar a sua frente.", "For 3 seconds, so nobody blocks your view.");
        add(c, "leapMenu", "Menu de pulo", "Leap menu", "Spirit Leap em cartões grandes. Clique ou aperte 1 a 4.", "Spirit Leap as big cards. Click or press 1 to 4.");
        add(c, "relics", "Relíquias do M7", "M7 relics", "Mostra o caldeirão certo e conta o seu tempo.", "Shows the right cauldron and times you.");
        add(c, "clickedSecrets", "Secret já clicado", "Clicked secret", "Contorna por 5 segundos o que você abriu.", "Outlines what you opened for 5 seconds.");
        add(c, "ragnarock", "Ragnarock", "Ragnarock", "Quanta força deu e se foi cancelado.", "How much strength it gave and if it was cancelled.");
        add(c, "tactical", "Tactical Insertion", "Tactical Insertion", "Para onde você volta e em quanto tempo.", "Where you return to and how soon.");
        add(c, "mageBeam", "Tiro do mago em linha", "Mage beam as a line", "Uma linha fina no lugar da nuvem de partículas.", "A thin line instead of a particle cloud.");
        add(c, "classKeys", "Teclas da classe", "Class keys", "Escolha nos controles: ultimate e habilidade.", "Pick them in Controls: ultimate and ability.");
        add(c, "draftButton", "Botão do First Draft", "First Draft button", "Errou o enigma: um clique tira o item do sack.", "Failed a puzzle: one click gets it from your sack.");
        add(c, "endButtons", "Botões do fim da corrida", "End of run buttons", "Outra corrida e os números desta.", "Run again and this run's stats.");
        add(c, "warpCooldown", "Espera entre dungeons", "Dungeon cooldown", "Os 30 segundos até poder entrar em outra.", "The 30 seconds until you can join another.");

        c = Category.COMBAT;
        add(c, "slayerPanel", "Painel de slayer", "Slayer panel", "Bosses por hora e tempo de cada um.", "Bosses per hour and the time of each one.");
        add(c, "bossCoords", "Avisar boss de slayer", "Share slayer boss", "Seu boss nasceu: um clique manda o lugar.", "Your boss spawned: one click sends the place.");
        add(c, "slayerMarks", "Marcar seu boss e miniboss", "Mark your boss and miniboss", "Na sua tela: onde está, e o lugar da última morte.", "On your screen: where it is, and the place of the last kill.");
        add(c, "bossBornShare", "Mandar o boss ao nascer", "Send the boss on spawn", "Seu boss nasceu: o lugar vai na party sozinho.", "Your boss spawned: the place goes to the party by itself.");
        add(c, "bossKillShare", "Mandar o boss morto", "Send the dead boss", "Matou o boss do slayer: o lugar vai na party sozinho.", "Slayer boss killed: the place goes to the party by itself.");
        add(c, "miniBornShare", "Mandar o miniboss ao nascer", "Send the miniboss on spawn", "Seu miniboss nasceu: o lugar vai na party sozinho.", "Your miniboss spawned: the place goes to the party.");
        add(c, "miniKillShare", "Mandar o miniboss morto", "Send the dead miniboss", "Matou seu miniboss: o lugar vai na party sozinho.", "Your miniboss died: the place goes to the party by itself.");
        add(c, "slayerTimers", "Casulo e Vengeance", "Cocoon and Vengeance", "Quanto falta para o casulo abrir e a Vengeance bater.", "Time until the cocoon opens and Vengeance hits.");
        add(c, "slayerHelp", "Ajuda na luta de slayer", "Slayer fight help", "Liga ou desliga de uma vez a ajuda de todos os bosses abaixo.", "Turns the help for every boss below on or off at once.");
        add(c, "slayerOutline", "Contorno do seu boss", "Your boss outline", "Só o seu, à vista: nunca se confunde com o dos outros.", "Only yours, in sight: never mixed up with others.");
        add(c, "slayerFriends", "Ajuda no boss dos amigos", "Help on a friend's boss", "Bateu no boss de outra pessoa: a ajuda vale nele também.", "Hit someone else's boss: the help works on it too.");
        add(c, "slayerCarry", "Ajuda no boss do carry", "Help on carry bosses", "O boss de quem está no seu /carry conta como seu.", "Bosses of people in your /carry count as yours.");
        add(c, "slayerZombie", "Luta: Revenant", "Fight: Revenant", "Nível 5: até onde vai a explosão e quanto falta.", "Tier 5: how far the explosion reaches and when.");
        add(c, "slayerSpider", "Luta: Tarantula", "Fight: Tarantula", "Egg Sacs com o tempo, Hatchlings e a segunda vida.", "Egg Sacs with their time, Hatchlings and second life.");
        add(c, "slayerWolf", "Luta: Sven", "Fight: Sven", "Filhotes, o lobo possuído do nível 5 e Bloodfrenzy.", "Pups, the tier 5 possessed wolf and Bloodfrenzy.");
        add(c, "slayerEnder", "Luta: Voidgloom", "Fight: Voidgloom", "Beacon do ar ao chão, cabeças, golpes do escudo e laser.", "Beacon from air to ground, heads, shield hits and laser.");
        add(c, "slayerBlaze", "Luta: Inferno Demonlord", "Fight: Inferno Demonlord", "Qual adaga usar, também nos demônios, pilar e poços.", "Which dagger to use, demons too, pillar and pits.");
        add(c, "slayerVampire", "Luta: Bloodfiend", "Fight: Bloodfiend", "O verde mais perto, gelo, estaca, Spring e Ichor.", "Nearest green, ice, stake, Spring and Ichor.");
        add(c, "minibosses", "Marcar minibosses", "Mark minibosses", "Contorna os minibosses de slayer à vista.", "Outlines the slayer minibosses you can see.");
        add(c, "slayerAlerts", "Avisos de slayer", "Slayer alerts", "Boss chegando, missão perdida e recorde.", "Boss coming, quest failed and new best.");
        add(c, "maddox", "Chamar o Maddox", "Call Maddox", "Um botão no chat quando o boss morre.", "A chat button when the boss dies.");
        add(c, "maddoxAuto", "Ligar para o Maddox sozinho", "Call Maddox by itself", "Boss morto: liga e o menu abre. Pede Abiphone no inventário.", "Boss dead: calls and the menu opens. Needs an Abiphone on you.");
        add(c, "bossHealth", "Vida do boss", "Boss health", "Barra do boss mais perto, sem a placa.", "Bar of the nearest boss, off its name tag.");
        add(c, "readyCheck", "Dá para passar?", "Can I beat it?", "/pronto: cada andar e slayer, pelo que você já fez.", "/caniwin: each floor and slayer, from what you already did.");
        add(c, "endPanel", "Painel do End", "End panel", "Zealots, olhos e o Protector.", "Zealots, eyes and the Protector.");
        add(c, "zealotCount", "Contador de zealots", "Zealot counter", "Conta espada, arco e habilidade, e a sua parte no Protector.", "Counts sword, bow and ability, and your Protector share.");
        add(c, "protectorPhase", "Fase do Protector", "Protector phase", "Avisa a fase quando você entra no lobby e quando ela muda.", "Tells the phase when you join a lobby and when it changes.");
        add(c, "enderNodes", "Ender Nodes", "Ender Nodes", "Contorna os que estão à vista e diz o tipo do mais perto.", "Outlines the ones you can see and names the nearest type.");
        if (Edition.FULL) add(c, "enderNodeEsp", "ESP dos Ender Nodes", "Ender Node ESP", "Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk.");
        add(c, "enderNodeLine", "Linha até o Ender Node", "Line to the Ender Node", "Vai da sua mira até o node mais perto.", "Goes from your crosshair to the nearest node.");
        add(c, "crimson", "Tempos da Crimson Isle", "Crimson Isle timers", "Quando cada miniboss volta e o Ashfang.", "When each miniboss is back, and Ashfang.");
        add(c, "kuudra", "Kuudra", "Kuudra", "Suprimentos, vida, perigo e veneno.", "Supplies, health, danger and poison.");
        add(c, "kuudraSpots", "Entregas do Kuudra", "Kuudra drop-offs", "Onde pôr cada caixa e para onde jogar a pérola.", "Where each supply goes and where to throw the pearl.");
        add(c, "kuudraMissing", "Caixa que faltou", "Missing supply", "Um clique avisa o grupo, e diz para onde você vai.", "One click tells the party, and says where to go.");
        add(c, "kuudraBuild", "Montagem da balista", "Ballista build", "Quanto falta, quantos montam e o Fresh Tools.", "Progress, how many build and Fresh Tools.");
        add(c, "kuudraPerks", "Perks do Kuudra", "Kuudra perks", "Apaga no menu os que quase ninguém usa.", "Dims the ones hardly anyone uses.");
        add(c, "dojo", "Dojo", "Dojo", "Tempos e alvos de cada teste.", "Timers and targets of each test.");
        add(c, "diana", "Diana", "Diana", "Marca os buracos e calcula o próximo de cada corrente.", "Marks burrows and works out the next one of each chain.");
        add(c, "dianaWarp", "Diana: viagem mais perto", "Diana: closest warp", "A tecla do botão (Y) leva para perto do próximo buraco.", "The button key (Y) takes you close to the next burrow.");
        add(c, "dianaProfit", "Diana: lucro", "Diana: profit", "Moedas da sessão e por hora, no painel.", "Coins this session and per hour, on the panel.");
        add(c, "sphinxHelp", "Diana: Esfinge", "Diana: Sphinx", "Mostra a resposta certa com um botão.", "Shows the right answer with a button.");
        add(c, "dianaMusic", "Diana: sem música presa", "Diana: no stuck music", "Cala a música que o servidor solta com a pá na mão.", "Mutes the music the server plays with the spade.");
        add(c, "roomAlerts", "Aviso de sala", "Room alerts", "Avisa sala limpa e segredos completos.", "Tells when the room is cleared and the secrets are done.");
        add(c, "maskTimers", "Máscaras e Phoenix", "Masks and Phoenix", "Quando Bonzo, Spirit e Phoenix salvam de novo.", "When Bonzo, Spirit and Phoenix can save again.");
        add(c, "gyro", "Gyrokinetic Wand", "Gyrokinetic Wand", "O círculo que ela puxa e a recarga.", "The circle it pulls and the cooldown.");
        add(c, "terracottaTimer", "Tempo das Terracottas", "Terracotta timer", "Quanto falta para cada uma voltar, no Sadan.", "How long until each one is back, at Sadan.");
        add(c, "etherwarp", "Destino do Etherwarp", "Etherwarp target", "Mostra o bloco onde você vai parar.", "Shows the block where you will land.");
        add(c, "mobSounds", "Silenciar mobs", "Mute mobs", "Endermen no End, blazes, lobos e aranhas.", "Endermen in the End, blazes, wolves and spiders.");
        add(c, "witherShield", "Wither Shield", "Wither Shield", "Conta os 5 segundos e avisa no fim.", "Counts the 5 seconds and tells you at the end.");
        add(c, "deployables", "Orbe, totem e sinalizador", "Orb, totem and flare", "Quanto dura o que está valendo para você.", "How long the one affecting you will last.");
        add(c, "bestiaryPanel", "Bestiário", "Bestiary", "Quanto falta para subir, tirado do Tab.", "What is left to level up, from the tab list.");
        add(c, "otherBosses", "Marcar boss dos outros", "Mark others' bosses", "Só na sua tela, quando você o vê.", "Only on your screen, when you can see it.");
        add(c, "protectorSummary", "Resumo do Protector", "Protector summary", "Seu dano e sua posição quando ele cai.", "Your damage and position when it falls.");
        add(c, "safari", "Critter Safari", "Critter Safari", "O que já veio e o que falta em cada bioma.", "What you caught and what is left per biome.");
        add(c, "arachne", "Arachne", "Arachne", "Quanto falta para ela nascer e quanto durou a luta.", "When it spawns and how long the fight took.");
        add(c, "ghosts", "Fantasmas", "Ghosts", "Mortes, drops, sequência e lucro na névoa.", "Kills, drops, combo and profit in the Mist.");
        add(c, "dragonFight", "Peso do dragão", "Dragon weight", "O tipo do dragão, seus olhos e o seu peso no fim.", "The dragon type, your eyes and your final weight.");
        add(c, "rngMeter", "Medidor do slayer", "Slayer RNG meter", "Quantos bosses faltam para o item garantido.", "How many bosses until the guaranteed item.");
        add(c, "crimsonQuests", "Pedidos da Crimson", "Crimson quests", "Os pedidos que faltam e o botão para pegar do sack.", "The quests left and a button to get from the sack.");
        add(c, "vanquisher", "Vanquisher", "Vanquisher", "Aviso ao nascer e botão para chamar o grupo.", "Alert on spawn and a button to call the party.");

        c = Category.MINING;
        add(c, "commissions", "Comissões", "Commissions", "O progresso de cada uma, com barra.", "The progress of each one, with a bar.");
        add(c, "mineRoute", "Rota das minas", "Mines route", "Linha a pé até a melhor comissão, e o /warp que encurta.", "Walking line to the best commission, and the /warp that helps.");
        add(c, "commissionPlaces", "Lugar das comissões", "Commission places", "Marca aonde ir e onde entregar.", "Marks where to go and where to hand in.");
        add(c, "hotmPlan", "Plano de HOTM", "HOTM plan", "/planohotm: monte a build e veja o pó que falta.", "/hotmplan: pick a build and see the powder left.");
        add(c, "hotmPanel", "Build de HOTM na tela", "HOTM build on screen", "Minerando, mostra o que falta e em quanto tempo.", "While mining, shows what is left and how long.");
        add(c, "powder", "Pó", "Powder", "Quanto você tem e quanto ganha por hora.", "How much you have and earn per hour.");
        add(c, "forge", "Forja", "Forge", "O que falta, e avisa quando termina.", "What is left, and a notice when it is done.");
        add(c, "hollows", "Mapa das Crystal Hollows", "Crystal Hollows map", "Guarda cada lugar achado neste lobby. Tudo em /hollows.", "Keeps every place found in this lobby. See /hollows.");
        add(c, "metalDetector", "Detector de metal", "Metal detector", "Acha o baú das Mines of Divan.", "Finds the chest in the Mines of Divan.");
        add(c, "mineSolvers", "Fetchur e Puzzler", "Fetchur and Puzzler", "Diz o item e marca o bloco certo.", "Tells the item and marks the right block.");
        add(c, "mineshaft", "Mineshaft", "Mineshaft", "Tipo, frio, tempo até congelar, corpos e lucro da visita.", "Type, cold, time until you freeze, corpses and profit.");
        if (Edition.FULL) add(c, "shaftEsp", "ESP do Mineshaft", "Mineshaft ESP", "Contra as regras do Hypixel: pode dar ban. Você assume o risco.", "Against Hypixel rules: it can get you banned. At your own risk.");
        add(c, "shaftPlaces", "Onde pode haver corpo", "Where a corpse may be", "Os lugares deste tipo de Mineshaft; some o que você já olhou.", "The places of this Mineshaft type; checked ones disappear.");
        add(c, "shaftLine", "Linha até os corpos", "Line to the corpses", "O caminho a pé, em volta das paredes, na ordem mais curta.", "The walking way around the walls, in the shortest order.");
        add(c, "shaftFossil", "Fóssil do Mineshaft", "Mineshaft fossil", "Marca onde fica o fóssil nos tipos que têm um.", "Marks where the fossil is on the types that have one.");
        add(c, "shaftExit", "Saída do Mineshaft", "Mineshaft exit", "Marca por onde você entrou.", "Marks where you came in.");
        add(c, "shaftIntro", "Resumo ao entrar", "Summary when you enter", "O tipo, quais corpos há e as chaves que faltam.", "The type, which corpses there are and the missing keys.");
        add(c, "shaftSummary", "Quanto o Mineshaft rendeu", "What the Mineshaft earned", "Em cada corpo e ao sair. O histórico fica em /mineshaft.", "On each corpse and when you leave. History in /mineshaft.");
        add(c, "shaftTell", "Avisar os corpos na party", "Share corpses with the party", "Manda o lugar de cada corpo que você vê.", "Sends the place of each corpse you see.");
        add(c, "shaftWarp", "Levar a party ao Mineshaft", "Warp the party to the Mineshaft", "Você lidera e entrou em um: o /p warp sai sozinho, uma vez.", "You lead and walk into one: /p warp is sent once, on its own.");
        add(c, "corpseProfit", "Lucro dos corpos", "Corpse profit", "Quanto cada corpo rende, por hora e já sem a chave.", "What each corpse earns, per hour and minus the key.");
        add(c, "excavationProfit", "Lucro da escavação", "Excavation profit", "Quanto rende cada fóssil, já sem o preço do Scrap.", "What each dig earns, minus the price of the Scrap.");
        add(c, "miningAlerts", "Avisos de mineração", "Mining notices", "Goblin, portal, habilidade pronta e frio.", "Goblin, portal, ability ready and cold.");
        add(c, "mineEvents", "Eventos das minas", "Mines events", "Qual é, onde, até quando e o que fazer. O guia é o /minas.", "What, where, how long and what to do. The guide is /mines.");
        add(c, "mineEventRoute", "Rota até o evento", "Route to the event", "Linha a pé, ou pelo Garry, que teleporta até lá.", "Walking line, or through Garry, who teleports you there.");
        add(c, "mineEventItems", "Bilhetes, caixa e Ghast", "Tickets, box and Ghast", "Contorna na Raffle e no Powder Ghast, só o que você vê.", "Outlined in the Raffle and Powder Ghast, only what you see.");
        add(c, "toolPanel", "Combustível da broca", "Drill fuel", "E o que resta da Pickonimbus.", "And what is left of the Pickonimbus.");
        add(c, "titanium", "Titânio à vista", "Titanium in sight", "Avisa e contorna o titânio que nasce perto.", "Tells and outlines titanium that appears nearby.");
        add(c, "fossil", "Escavação de fósseis", "Fossil excavation", "Mostra o melhor lugar para cavar.", "Shows the best spot to dig.");
        add(c, "chestLock", "Baú de tesouro", "Treasure chest", "Mostra para onde olhar para abrir.", "Shows where to look to open it.");
        add(c, "chestLoot", "O que veio dos baús", "Chest loot", "Soma o que os baús deram na sessão.", "Adds up what the chests gave this session.");
        add(c, "compass", "Wishing Compass", "Wishing Compass", "Dois usos e o lugar fica marcado.", "Two uses and the place is marked.");
        add(c, "robotParts", "Peças do robô", "Robot parts", "Na cidade dos robôs, o que falta juntar.", "In the robot city, what is left to collect.");
        add(c, "lobbyClose", "Crystal Hollows fechando", "Crystal Hollows closing", "Avisa 10 min antes de o lobby trancar e de fechar.", "Tells you 10 min before the lobby locks and closes.");
        add(c, "hollowsMarks", "Marcas nas Crystal Hollows", "Crystal Hollows marks", "Os lugares já vistos, no mundo.", "The places you have seen, in the world.");
        add(c, "hollowsOthers", "Todos os lugares das Hollows", "Every Hollows place", "Também Odawa, King Yolkar, Corleone, grutas e os outros.", "Also Odawa, King Yolkar, Corleone, grottos and the rest.");
        add(c, "hollowsChat", "Lugares ditos no chat", "Places said in chat", "Alguém manda \"divan 610 90 300\" e o lugar entra no mapa.", "Someone sends \"divan 610 90 300\" and it goes on the map.");
        add(c, "hollowsTell", "Mandar o que achar na party", "Send finds to the party", "Cada lugar novo vai para o chat da party com a coordenada.", "Each new place goes to party chat with its coordinates.");
        if (Edition.FULL) add(c, "hollowsScan", "Buscar os lugares das Hollows", "Search for Hollows places", "Acha tudo nos blocos já carregados. Risco de ban.", "Finds everything in the loaded blocks. Ban risk.");
        add(c, "breadcrumbs", "Caminho feito", "Your trail", "Uma linha por onde você andou nas Hollows.", "A line where you walked in the Hollows.");
        add(c, "dwarvenMap", "Mapa das Dwarven Mines", "Dwarven Mines map", "Você e os lugares das comissões.", "You and the commission places.");
        add(c, "scatha", "Scatha", "Scatha", "Quantas vieram, a sequência e a próxima.", "How many came, the streak and the next one.");
        add(c, "pickobulus", "Alcance do Pickobulus", "Pickobulus preview", "O que a explosão pega antes de você jogar.", "What the blast will take before you throw it.");
        add(c, "bestBlock", "Melhor bloco para minerar", "Best block to mine", "Marca o que mais rende com o seu Mining Spread.", "Marks what pays most with your Mining Spread.");
        add(c, "bestBlockNear", "Blocos que quebram junto", "Blocks that break along", "Contorna os vizinhos que devem sair com o marcado.", "Outlines the neighbors likely to go with the marked one.");
        add(c, "bestBlockRate", "Blocos por hora", "Blocks per hour", "Quantos você quebra por hora, contando os vizinhos.", "How many you break per hour, neighbors included.");
        add(c, "flowstate", "Flowstate", "Flowstate", "Blocos seguidos, velocidade extra e quando zera.", "Block streak, extra speed and when it resets.");
        add(c, "shaftShare", "Avisar o Mineshaft", "Share the Mineshaft", "Achou o portal: o lugar e a rota vão na party.", "Portal found: the place and the way go to the party.");
        add(c, "shaftRoute", "Rota até o Mineshaft", "Way to the Mineshaft", "Alguém da party avisou: uma linha leva até o portal.", "Someone in the party shared one: a line leads to it.");
        add(c, "tunnels", "Glacite Tunnels", "Glacite Tunnels", "Linha ao próximo veio cheio. Escolha o minério em /tuneis.", "Line to the next full vein. Pick the ore in /tunnels.");
        add(c, "tunnelCamp", "Voltar quando esfriar", "Go back when cold", "Com 80 de frio, a linha leva ao acampamento.", "At 80 cold, the line leads to the base camp.");
        add(c, "shaftPity", "Portal do Mineshaft", "Mineshaft portal", "Quanto falta para o garantido e a sua média.", "How far the guaranteed one is and your average.");
        add(c, "mineProfit", "Lucro da mineração", "Mining profit", "Por hora e por lugar. Tudo em /lucro.", "Per hour and per place. Details in /profit.");
        add(c, "mallGoblin", "Sky Mall 10x Goblin", "Sky Mall 10x Goblin", "Aviso grande só nesse dia. Os outros bônus não avisam.", "Big alert on that day only. Other buffs stay silent.");
        add(c, "mineOrders", "Lucro por ordem de venda", "Profit by sell offer", "O preço de quem espera, não o de vender na hora.", "The price if you wait, not the instant sell one.");
        add(c, "nucleusLoot", "Prêmios do Nucleus", "Nucleus loot", "Quanto rende cada vez no Crystal Nucleus.", "What each Crystal Nucleus run is worth.");
        add(c, "miningMobs", "Mobs das comissões", "Commission mobs", "Contorno nos mobs da sua comissão, só à vista.", "Outlines your commission mobs, only in plain sight.");
        add(c, "precision", "Ponto de precisão", "Precision spot", "Destaca o ponto do Precision Mining no bloco.", "Highlights the Precision Mining spot on the block.");
        add(c, "kings", "Reis do King Talisman", "King Talisman kings", "Quando vem o próximo rei que você não conheceu.", "When the next king you have not met shows up.");
        add(c, "coldScreen", "Borda gelada", "Cold edges", "As bordas da tela ficam azuis conforme o frio.", "Screen edges turn blue as you get colder.");

        c = Category.FISHING;
        add(c, "fishing", "Painel de pesca", "Fishing panel", "Tempo da isca, criaturas e média por hora.", "Bite timer, creatures and hourly average.");
        add(c, "creatureAlert", "Aviso de criatura rara", "Rare creature notice", "Lendárias e míticas, com som.", "Legendary and mythic, with a sound.");
        add(c, "nearCreatures", "Criaturas por perto", "Nearby creatures", "Quantas são, e avisa se juntar ou demorar.", "How many, with a notice if too many or too old.");
        add(c, "shareCreature", "Chamar o grupo", "Call the party", "Fisgou uma rara: um clique manda o lugar.", "Caught a rare one: one click sends the place.");
        add(c, "fishingTrips", "Registro da pesca", "Fishing log", "/pesca: o que cada pescaria rendeu, só neste PC.", "/fishing: what each trip earned, on this PC only.");
        add(c, "fishingMoney", "Lucro da pesca", "Fishing profit", "Margem por hora, já sem as iscas, e o maior drop.", "Margin per hour, minus the baits, and the top drop.");
        add(c, "fishingNpc", "Pesca: vender no NPC", "Fishing: sell to NPC", "A conta usa o preço do NPC no lugar do mercado.", "Uses the NPC price instead of the market.");
        add(c, "trophies", "Troféus", "Trophies", "Conta os peixes troféu desta sessão.", "Counts the trophy fish of this session.");
        add(c, "goldenFish", "Peixe dourado", "Golden Fish", "Quando pode vir e quando vai embora.", "When it may come and when it leaves.");
        add(c, "hotspots", "Hotspots", "Hotspots", "O círculo, o bônus e a distância.", "The circle, the bonus and the distance.");
        add(c, "hotspotAlerts", "Avisos de hotspot", "Hotspot alerts", "Quando acaba ou a boia cai fora dele.", "When it ends or the bobber lands outside.");
        add(c, "tikiMask", "Lembrar da Tiki Mask", "Tiki Mask reminder", "Avisa se pescar em um hotspot sem ela.", "Tells you when fishing a hotspot without it.");
        add(c, "shareHotspot", "Contar o hotspot", "Share the hotspot", "Um clique manda o lugar ao grupo.", "One click sends the place to the party.");
        add(c, "trophyPity", "Garantia dos troféus", "Trophy pity", "Quanto falta para o ouro e o diamante.", "How far the gold and the diamond are.");
        add(c, "trophyValue", "Filés do troféu", "Trophy fillets", "Quantos Magmafish cada peixe rende.", "How many Magmafish each fish gives.");
        add(c, "fishingEffects", "Efeitos da pesca", "Fishing effects", "Moby-Duck, sal, bolos, Bobbin' Time e iscas.", "Moby-Duck, salt, cakes, Bobbin' Time and bait.");
        add(c, "seaBosses", "Chefes do mar", "Sea bosses", "Vida, quando não tomam dano e seu recorde.", "Health, when they are immune and your best.");
        add(c, "lootRange", "Alcance do loot", "Loot share range", "Verde quando você está perto o bastante.", "Green when you are close enough.");
        add(c, "rareLog", "Sem cair há", "Dry streak", "Quantas raras desde o último drop de cada.", "How many rares since each last drop.");
        add(c, "gearAlerts", "Equipamento de pesca", "Fishing gear", "Sem isca, armadura, peça da vara ou falhou.", "No bait, armor, rod part or a failed cast.");
        add(c, "bobberTimer", "Tempo na boia", "Bobber timer", "Em cima dela; verde quando vem o Slugfish.", "Above it; green once Slugfish can come.");
        add(c, "sulphurRange", "Área do Sulphur Skitter", "Sulphur Skitter area", "Mostra o quadrado em volta das esponjas.", "Shows the square around the sponges.");
        add(c, "lilypads", "Tamanho da vitória-régia", "Lily pad size", "Quanto já cresceu, no Lotus Atoll.", "How much it has grown, in Lotus Atoll.");
        add(c, "fishNews", "Novidades da pesca", "Fishing news", "Descoberta nova, Reindrake e corantes.", "New discoveries, Reindrakes and dyes.");
        add(c, "shortCatches", "Mensagens curtas", "Short catch messages", "No chat, só o nome do que você fisgou.", "In chat, only the name of what you caught.");
        add(c, "fishSell", "O que vender da lava", "Lava fishing to sell", "Marca em Trades as armas e armaduras comuns.", "Marks the common weapons and armor in Trades.");
        add(c, "hideHooks", "Esconder varas dos outros", "Hide others' hooks", "Só a sua boia aparece.", "Only your own bobber is shown.");

        c = Category.FARMING;
        add(c, "chocolate", "Fábrica de chocolate", "Chocolate Factory", "Marca a melhor compra e o coelho perdido.", "Marks the best upgrade and stray rabbits.");
        add(c, "farmPanel", "Painel de colheita", "Farming panel", "Quanto rende por hora e a sua direção.", "What you earn per hour and your direction.");
        add(c, "gardenPanel", "Painel do Garden", "Garden panel", "Visitantes, pragas, Composter e concurso.", "Visitors, pests, Composter and contest.");
        add(c, "gardenAlerts", "Avisos do Garden", "Garden alerts", "Praga, visitante e Composter parado.", "Pests, visitors and a stopped Composter.");
        add(c, "visitorList", "Compras dos visitantes", "Visitor shopping list", "Ao lado do inventário e do Bazar. Clique no item e ele abre.", "Beside your inventory and the Bazaar. Click an item to open it.");
        add(c, "visitorBook", "Custo dos visitantes", "Visitor costs", "/visitantes: custo por moeda e o histórico, só neste PC.", "/visitors: cost per coin and the history, on this PC.");
        add(c, "composterPlan", "Plano do Composter", "Composter plan", "/compostagem: o que pôr para ele durar até você voltar.", "/composter: what to add so it lasts until you're back.");
        add(c, "contestPanel", "Previsão do concurso", "Contest forecast", "Onde o seu ritmo termina e quanto falta para a faixa.", "Where your pace ends and how far the bracket is.");
        add(c, "contestLog", "Cortes do concurso", "Contest cutoffs", "Guarda os cortes do Jacob e o seu melhor ritmo, neste PC.", "Keeps Jacob's cutoffs and your best pace, on this PC.");
        add(c, "visitors", "Pedidos dos visitantes", "Visitor requests", "Lista o que eles querem e quanto custa.", "Lists what they want and what it costs.");
        add(c, "trapper", "Trapper", "Trapper", "Onde está o animal, e contorna ao ver.", "Where the animal is, outlined once in sight.");
        add(c, "barnHelp", "Dicas do celeiro", "Barn riddles", "Treasure Hunter e Hungry Hiker.", "Treasure Hunter and Hungry Hiker.");
        add(c, "wandPreview", "Builder's Wand", "Builder's Wand", "Mostra os blocos que ela vai colocar.", "Shows the blocks it will place.");
        add(c, "mousemat", "Mousemat certo", "Right Mousemat", "Um traço verde quando você já está na direção.", "A green line when you already face that way.");
        add(c, "greenhouse", "Estufa", "Greenhouse", "Próxima fase, o que já dá para colher e falta de água.", "Next stage, what can be harvested and missing water.");
        add(c, "dnaHelp", "Analisador de DNA", "DNA Analyzer", "Mostra a próxima troca, no menor número de cliques.", "Shows the next swap, using as few clicks as possible.");
        add(c, "phantomleaf", "Achar o Phantomleaf", "Phantomleaf finder", "Calcula onde ele está pelo volume do som.", "Works out where it is from how loud it sounds.");
        add(c, "sprays", "Sprays e discos", "Sprays and vinyls", "Tempo do spray, a praga da sua planta e o disco dela.", "Spray time, the pest of your crop and its vinyl.");
        add(c, "pestLoot", "Lucro das pragas", "Pest profit", "Quantas você matou e quanto elas renderam por hora.", "How many you killed and what they paid per hour.");

        c = Category.FORAGING;
        add(c, "treeProgress", "Progresso da árvore", "Tree progress", "Quanto falta para cair e quantas toras cada golpe pega.", "How much is left and how many logs each swing takes.");
        add(c, "sweepLogs", "Toras do próximo golpe", "Logs of the next swing", "Contorno nas toras que o Sweep vai cortar.", "Outline on the logs your Sweep will cut.");
        add(c, "forestPanel", "Sessão na floresta", "Foraging session", "Árvores e Whispers por hora, e o que caiu de raro.", "Trees and Whispers per hour, and rare drops.");
        add(c, "beacon", "Farol da floresta", "Forest beacon", "Cliques que faltam: E é o botão esquerdo, D o direito.", "Clicks left: L is the left button, R the right one.");
        add(c, "forestPlants", "Plantas e colmeias", "Plants and hives", "Lushlilac, Sea Lumies, Ruby Veilshroom e Honeyhive à vista.", "Lushlilac, Sea Lumies, Ruby Veilshroom and Honeyhive in sight.");
        add(c, "forestPuzzles", "Enigmas dos templos", "Temple puzzles", "As voltas do Forest Temple e a ordem do Desert Temple.", "Forest Temple turns and the Desert Temple order.");
        add(c, "forestSounds", "Floresta sem barulho", "Quiet forest", "Cala phantoms e o estalo das árvores.", "Mutes phantoms and the cracking of trees.");
        add(c, "cleanTrees", "Árvores sem pedaços voando", "No flying tree blocks", "Esconde os pedaços que voam ao cortar. Deixa mais leve.", "Hides the pieces that fly around. Runs lighter.");
        add(c, "lasso", "Hora de puxar o laço", "When to reel the lasso", "A barra do laço no alto da tela.", "The lasso bar at the top of the screen.");
        add(c, "huntMobs", "Criaturas à vista", "Critters in sight", "Invisibug, Hideonleaf, Hideonsun e Birries.", "Invisibug, Hideonleaf, Hideonsun and Birries.");
        add(c, "floorDrops", "Shards no chão", "Shards on the floor", "Marca o que dá para pegar do chão.", "Marks what you can pick up from the floor.");
        add(c, "capsulePath", "Caminho da cápsula", "Capsule path", "Onde a Critter Capsule vai cair.", "Where the Critter Capsule will land.");
        add(c, "huntPanel", "Sessão de caça", "Hunting session", "Shards por hora, quanto valem e as fusões.", "Shards per hour, their worth and your fusions.");
        add(c, "shardMenus", "Menus de shards", "Shard menus", "Nível, o que já dá para subir e quanto falta para o 10.", "Level, what can go up and how much is left to 10.");
        add(c, "fusionPlan", "Plano de fusão", "Fusion plan", "/fusao: comprar, fundir ou misturar, o que sai mais barato.", "/fusion: buy, fuse or mix, whichever costs less.");
        add(c, "fusionMarks", "Próxima fusão no menu", "Next fusion in the menu", "Na Fusion Machine, marca 1, 2 e 3. Você é quem clica.", "In the Fusion Machine, marks 1, 2 and 3. You do the clicks.");
        add(c, "fusionPanel", "Fusão na tela", "Fusion on screen", "O próximo passo do plano e quanto já foi feito.", "The next step of the plan and how far you are.");
        c = Category.RIFT;
        add(c, "riftPanel", "Painel do Rift", "Rift panel", "Tempo que resta, Motes e Motes por hora.", "Time left, Motes and Motes per hour.");
        add(c, "crux", "Crux Talisman", "Crux Talisman", "Quanto falta de cada Crux para subir o talismã.", "How far each Crux is from the next talisman tier.");
        add(c, "effigies", "Efígies de sangue", "Blood effigies", "Marca as que ainda estão de pé no Stillgore Château.", "Marks the ones still standing in Stillgore Château.");
        add(c, "mirrorverse", "Mirrorverse", "Mirrorverse", "Os blocos certos dos três caminhos invisíveis.", "The right blocks of the three invisible paths.");
        add(c, "riftWarnings", "Avisos do Rift", "Rift alerts", "Pouco tempo, Crux tímido, melancia, arena e fase do Bacte.", "Low time, shy Crux, melon, arena and Bacte phase.");
        add(c, "kloon", "Terminais do Kloon", "Kloon terminals", "A resposta de cada linha, a cor e os terminais que faltam.", "The answer of each row, the color and the ones left.");
        add(c, "riftMobs", "Mobs do Rift à vista", "Rift mobs in sight", "Contorno nos Vermin e Blobbercysts que você já vê.", "Outline on Vermin and Blobbercysts you can see.");
        add(c, "livingCave", "Cavernas vivas", "Living Cave", "Para onde foi o Living Metal, a cobra e o bloco a quebrar.", "Where Living Metal went, the snake and what to break.");
        add(c, "agaricus", "Hora do Agaricus", "Agaricus", "Avisa a hora de colher o cogumelo.", "Tells you when to pick the mushroom.");
        add(c, "berberis", "Wilted Berberis", "Wilted Berberis", "Mostra qual planta está parada para colher.", "Shows which plant is standing still.");
        add(c, "timite", "Tempo do Timite", "Timite", "Últimos segundos antes de cada Timite sumir.", "Last seconds before each Timite is gone.");
        add(c, "sunGecko", "Combo do Sun Gecko", "Sun Gecko", "O combo e o tempo que resta dele.", "The combo and the time left on it.");
        add(c, "splatterHearts", "Corações do Splatter", "Splatter hearts", "Marca onde os corações caíram.", "Marks where the hearts landed.");
        add(c, "punchcard", "Cartela de socos", "Punchcard", "Quem você ainda não socou, com a cartela na mão.", "Who you have not punched, with the card in hand.");
        add(c, "motesPrice", "Preço em Motes", "Motes price", "Quanto o NPC paga, já com o bônus dos hambúrgueres.", "What the NPC pays, burger bonus included.");
        add(c, "motesOrbs", "Orbes de Motes", "Motes orbs", "Contorno no orbe que está à vista.", "Outline on the orb in sight.");
        add(c, "riftGuide", "Guia do Rift", "Rift guide", "Marca no menu o que você ainda não fez.", "Marks what is left to do in the menu.");
        c = Category.EVENTS;
        add(c, "raceGuide", "Guia das corridas", "Race guide", "O caminho pronto do Hub, Park, End e Rift, e o seu melhor.", "Ready paths for the Hub, Park, End and Rift, and your best.");
        add(c, "raceGhost", "Fantasma nas corridas", "Race ghost", "Corra contra a sua melhor corrida. /corridas mostra os tempos.", "Race your own best run. /races shows your times.");
        add(c, "eventPanel", "Eventos", "Events", "Dark Auction, concurso do Jacob e culto.", "Dark Auction, Jacob's contest and the cult.");
        add(c, "eggHunt", "Caça aos ovos da Hoppity", "Hoppity's Hunt", "Quais ovos já dá para pegar, coelhos novos e chocolate.", "Which eggs are ready, new rabbits and chocolate.");
        add(c, "eggLocator", "Mira do Egglocator", "Egglocator guess", "Marca onde a trilha de partículas termina.", "Marks where the particle trail ends.");
        add(c, "carnival", "Carnaval", "Carnival", "Zumbis por valor, alvo aceso e onde cavar as frutas.", "Zombies by value, lit target and where to dig fruit.");
        add(c, "halloween", "Halloween", "Halloween", "Baús que aparecem e quando vem o próximo Primal Fear.", "Chests that show up and when the next Primal Fear comes.");
        add(c, "winter", "Oficina do Jerry", "Jerry's Workshop", "Prêmios do gelo, Reindrake, bolo e garrafa de Jyrre.", "Ice prizes, Reindrake, cake and the Jyrre bottle.");
        add(c, "yearEvents", "Porco brilhante e bruxas", "Shiny Pig and witches", "Prêmios do orbe e o que falta em cada cozido.", "Orb prizes and what each stew still needs.");

        c = Category.PETS;
        add(c, "petMarks", "Marcas no menu de pets", "Marks in the pets menu", "O pet em uso e os seus favoritos.", "The pet in use and your favorites.");
        add(c, "petGrown", "Pet no máximo", "Pet at max level", "Avisa quando chega ao 100, ou ao 200 nos dragões.", "Tells you at level 100, or 200 for dragons.");
        add(c, "petNames", "Esconder nomes de pets", "Hide pet names", "E a linha dos candies na descrição.", "And the candy line in the description.");
        add(c, "petPanel", "Painel do pet", "Pet panel", "O pet, com o desenho dele, e o XP, tirados do Tab.", "The pet, with its icon, and its XP, from the tab list.");

        c = Category.SCREEN;
        add(c, "ownTitle", "Menu principal do PaivaSky", "PaivaSky main menu", "Os mesmos botões, até os de outros mods, com outra cara.", "The same buttons, other mods' included, with a new look.");
        add(c, "ownLoading", "Abertura do PaivaSky", "PaivaSky loading screen", "A ilha se monta enquanto o jogo carrega.", "The island comes together while the game loads.");
        add(c, "ownButtons", "Botões do jogo com linha fina", "Thin line game buttons", "Nas opções, mundos, servidores e Esc. Os baús não mudam.", "In options, worlds, servers and Esc. Chests stay the same.");
        add(c, "ownChests", "Baús com a cara do mod", "Chests in the mod's look", "Baús, menus e inventário. Cor e fundo em /paiva, visual.", "Chests, menus and inventory. Color in the look editor.");
        add(c, "ownChestsGlass", "Tirar o vidro dos menus", "Remove menu glass", "Some com o vidro preto que só enche os menus.", "Removes the black glass that only fills menus.");
        add(c, "titleJoin", "Entrar no Hypixel pelo menu", "Join Hypixel from the menu", "Um botão no menu principal entra direto no servidor.", "A main menu button takes you straight to the server.");
        add(c, "titleSoon", "O que espera por você, no menu", "What awaits you, on the menu", "Forja, Kat e eventos no menu principal, antes de entrar.", "Forge, Kat and events on the main menu, before you join.");
        add(c, "profileViewer", "Visualizador de perfil", "Profile viewer", "Use /pv e o nome do jogador.", "Use /pv and the player name.");
        add(c, "skillPanel", "Painel de skill", "Skill panel", "XP por hora e tempo até o próximo nível.", "XP per hour and time to the next level.");
        add(c, "eventAlerts", "Aviso de eventos", "Event alerts", "Um minuto antes da Dark Auction e do Jacob.", "One minute before Dark Auction and Jacob.");
        add(c, "bingo", "Cartela de bingo", "Bingo card", "O que falta. Abra a cartela uma vez.", "What is left. Open the card once.");
        add(c, "vitalBars", "Vida e mana", "Health and mana", "Duas linhas finas no lugar dos corações.", "Two thin lines instead of the hearts.");
        add(c, "statusPanel", "Meus bônus", "My buffs", "Biscoito, poção, bolos e flechas.", "Cookie, god potion, cakes and arrows.");
        add(c, "arrowPoison", "Veneno de flecha", "Arrow poison", "Quanto resta de Toxic e Twilight, em Meus bônus.", "How much Toxic and Twilight is left, in My buffs.");
        add(c, "statusAlerts", "Aviso de bônus acabando", "Buff alerts", "Biscoito, bolos e flechas no fim.", "Cookie, cakes and arrows running out.");
        add(c, "dropAlert", "Aviso de drop raro", "Rare drop notice", "O nome e quanto vale, como Warden Heart [+54m].", "The name and its value, like Warden Heart [+54m].");
        add(c, "dropShow", "Drop raro no centro", "Rare drop in the center", "O item que caiu, animado, com o nome e o +valor.", "The item you got, animated, with its name and +value.");
        add(c, "dropReel", "Animação do drop raro", "Rare drop animation", "Os itens correm na tela e param no que caiu.", "Items roll across the screen and stop on your drop.");
        add(c, "dropReelChests", "Animação nos baús", "Chest animation", "Também ao abrir um baú de dungeon com item raro.", "Also when a dungeon chest you open has a rare item.");
        add(c, "noFire", "Sem fogo na tela", "No fire on screen", "Tira o fogo que tapa a visão.", "Removes the fire that covers your view.");

        add(c, "fullBright", "Tudo claro", "Full bright", "Nenhum lugar escuro, nem de noite nem em caverna.", "No dark places, at night or in caves.");
        add(c, "noNausea", "Sem náusea", "No nausea", "A tela não gira.", "The screen does not spin.");
        add(c, "noBlindness", "Sem cegueira", "No blindness", "Tira a névoa preta de cegueira e escuridão.", "Removes the black fog of blindness and darkness.");
        add(c, "darkMode", "Modo escuro", "Dark mode", "Escurece o mundo atrás dos painéis. Força: /escuro 1 a 80.", "Dims the world behind the panels. Strength: /darkmode 1-80.");
        add(c, "blockOverlay", "Bloco na mira", "Block overlay", "Contorno e cor no bloco que você está olhando.", "Outline and color on the block you look at.");
        add(c, "skyClock", "Hora do céu", "Sky time", "Escolha com /ceu dia, /ceu noite ou /ceu normal.", "Pick with /skytime day, /skytime night or /skytime normal.");
        add(c, "noHypixelTextures", "Sem texturas do Hypixel", "No Hypixel textures", "Itens, cabeças, dicas e cores do texto como antes do pacote.", "Items, heads, tooltips, and text colors as before the pack.");
        add(c, "noMobFire", "Sem fogo nos mobs", "No fire on mobs", "Quem está queimando não fica coberto de fogo.", "Burning mobs and players are not covered in fire.");
        add(c, "noFrontCamera", "F5 sem a frente", "F5 without front view", "O F5 vai das costas direto para o normal.", "F5 goes from the back view straight to normal.");
        if (Edition.FULL) add(c, "freeCamera", "F5 atravessa parede", "F5 through walls", "A câmera não gruda em você. Pode ferir a regra do Hypixel.", "The camera keeps its distance. May break a Hypixel rule.");
        add(c, "hideDamage", "Sem números de dano", "No damage numbers", "Esconde todos os números que saltam ao bater.", "Hides every number that pops up when you hit.");
        add(c, "compactDamage", "Dano curto", "Short damage", "1.234.567 vira 1.2M.", "1,234,567 becomes 1.2M.");
        add(c, "hideNormalHits", "Só dano crítico", "Critical damage only", "Esconde o número dos golpes normais.", "Hides the number of normal hits.");
        add(c, "noHurt", "Mobs sem vermelho", "No red mobs", "O mob não pisca ao levar dano.", "Mobs do not flash when hit.");
        add(c, "hideArmor", "Esconder minha armadura", "Hide my armor", "Você vê a sua skin inteira.", "You see your whole skin.");
        add(c, "f3", "F3 bonito", "Clean F3", "Tudo do F3 em partes, em português. /f3 ajusta.", "All of F3 in parts, easy to read. /f3 to adjust.");
        add(c, "f3Alone", "F3 sem o resto", "F3 alone", "Com o F3 aberto, some placar, barra do topo e painéis.", "With F3 open, hides scoreboard, top bar and panels.");
        add(c, "f3Move", "F3 com movimento", "F3 motion", "O F3 entra e sai deslizando.", "F3 slides in and out.");
        add(c, "f3Always", "F3 sempre aberto", "F3 always open", "Abre o F3 sozinho ao entrar em um mundo ou servidor.", "Opens F3 by itself when you join a world or server.");
        add(c, "hideBossBar", "Esconder a barra do topo", "Hide the top bar", "A barra de boss do Minecraft, no SkyBlock.", "The Minecraft boss bar, in SkyBlock.");
        add(c, "deadBossBar", "Tirar a barra do boss morto", "Remove dead boss bars", "Quando ele morre e a barra do topo fica presa na tela.", "When it dies and the top bar gets stuck on your screen.");
        add(c, "smallHand", "Item menor na mão", "Smaller held item", "O item na mão tapa menos a tela.", "The held item covers less of the screen.");
        add(c, "handLook", "Mão do seu jeito", "Your own hand", "Tamanho, lugar, giro e golpe do item. /mao ajusta.", "Size, place, turn and swing of the item. /hand to adjust.");
        add(c, "noBowPull", "Arco curto sem puxar", "No shortbow pull", "O arco que atira na hora fica parado na mão.", "Bows that shoot instantly stay still in your hand.");
        add(c, "noWater", "Sem água na tela", "No water overlay", "Tira o azul que cobre a tela embaixo da água.", "Removes the blue layer over the screen under water.");
        add(c, "zoom", "Zoom", "Zoom", "Segure C para aproximar. A roda do mouse ajusta.", "Hold C to zoom in. The mouse wheel adjusts it.");
        if (Edition.FULL) add(c, "cameraLook", "Câmera do seu jeito", "Your own camera", "Distância e campo de visão. Pode ferir as regras do Hypixel.", "Distance and field of view. May break Hypixel rules.");
        add(c, "arrowSound", "Som da flecha", "Arrow hit sound", "Troca o som de acertar uma flecha. Escolha em /sons.", "Changes the arrow hit sound. Pick it in /sounds.");
        add(c, "etherSound", "Som do Etherwarp", "Etherwarp sound", "Troca o som do Etherwarp. Escolha em /sons.", "Changes the Etherwarp sound. Pick it in /sounds.");
        add(c, "etherEarly", "Etherwarp sem atraso", "Etherwarp without delay", "O som escolhido toca no clique, sem esperar o servidor.", "The sound you picked plays on the click, with no wait.");
        add(c, "secretSound", "Som de secret", "Secret sound", "Toca quando um secret da sala é pego. Escolha em /sons.", "Plays when a secret in the room is taken. Pick in /sounds.");
        add(c, "monoSound", "Som igual nos dois ouvidos", "Same sound in both ears", "Para quem joga com um lado do fone.", "For playing with one side of the headphones.");
        add(c, "bigItems", "Drops maiores", "Bigger drops", "Os itens no chão aparecem maiores.", "Items on the ground look bigger.");
        add(c, "bigHeads", "Cabeças maiores", "Bigger heads", "Nos baús, itens que são cabeças crescem.", "In chests, items that are heads grow.");
        add(c, "masterStars", "Estrelas mestre em vermelho", "Red master stars", "Como eram antes, no nome do item.", "As they used to be, in the item name.");
        add(c, "lavaAsWater", "Lava com cara de água", "Lava looks like water", "Só a aparência. Ela continua queimando.", "Only the looks. It still burns.");
        add(c, "smallTimers", "Tempos soltos", "Small timers", "Cubo do Ubik e queijo do Rat.", "Ubik's cube and the Rat's cheese.");
        add(c, "sessionPanel", "Moedas da sessão", "Session coins", "Quanto a bolsa mudou, no total e por hora.", "How much your purse changed, total and per hour.");
        add(c, "collectionPanel", "Coleção", "Collection", "Quanto falta e quando sobe. Abra /collections uma vez.", "What is left and when it levels. Open /collections once.");
        add(c, "lobbyDay", "Dia do lobby", "Lobby day", "Há quantos dias o servidor está aberto. Cada dia são 20 min.", "How many days the server has been open. A day is 20 min.");
        add(c, "serverPanel", "Servidor", "Server", "TPS, ping, FPS e se ele travou.", "TPS, ping, FPS and whether it stopped.");
        add(c, "partyPanel", "Painel do grupo", "Party panel", "Quem está no grupo, quem lidera e quem caiu. /pl atualiza.", "Who is in the party, who leads, who is offline. /pl updates.");
        add(c, "hourPanel", "Relógio", "Clock", "A hora do seu computador na tela.", "Your computer's time on screen.");
        add(c, "hourSeconds", "Relógio com segundos", "Clock with seconds", "Mostra também os segundos.", "Shows the seconds too.");
        add(c, "hourTwelve", "Relógio de 12 horas", "12-hour clock", "21:30 vira 9:30 PM.", "21:30 becomes 9:30 PM.");
        add(c, "clicksPanel", "Cliques por segundo", "Clicks per second", "Botão esquerdo e direito do mouse, só conta.", "Left and right mouse buttons, it only counts.");
        add(c, "placeTitle", "Nome do lugar", "Place name", "Aparece ao chegar em uma área nova.", "Shows when you reach a new area.");
        add(c, "lowHealth", "Bordas com pouca vida", "Low health edges", "Ficam vermelhas abaixo de 30%.", "They turn red below 30%.");
        add(c, "npcGuide", "Achar um NPC", "Find an NPC", "/ir Kat desenha o caminho a pé até ele.", "/goto Kat draws the walking path to it.");
        add(c, "spiderRelics", "Relíquias da aranha", "Spider's Den relics", "Marca as que faltam das 28 e lembra as que você já pegou.", "Marks the ones left of the 28 and remembers yours.");
        add(c, "enigmaSouls", "Enigma Souls", "Enigma Souls", "As do Rift que faltam, e quantas você já tem.", "The ones left in the Rift, and your count.");
        add(c, "mouseLock", "Travar o mouse", "Lock the mouse", "/travarmouse ou uma tecla: a câmera fica parada na fazenda.", "/lockmouse or a key: the camera stays still while farming.");
        add(c, "lobbyFill", "Lotação dos lobbies", "Lobby fullness", "Quantas pessoas há em cada Hub, no menu de escolher.", "How many players each Hub has, in the selector menu.");
        add(c, "fairySouls", "Fairy Souls", "Fairy Souls", "As mais perto que faltam nesta ilha, e quantas você já tem.", "The closest ones left on this island, and your count.");
        add(c, "boardSoulflow", "Soulflow no placar", "Soulflow on the scoreboard", "Embaixo das moedas. Sem ele no Tab, vem do seu perfil.", "Under the coins. Not in Tab? It comes from your profile.");
        add(c, "cleanTab", "Tab limpo", "Clean Tab list", "A lista do Tab em colunas, com a letra do mod.", "The Tab list in columns, in the mod style.");
        add(c, "pickupLog", "Entrou e saiu", "Pickup log", "Mostra o que entra e sai do inventário e dos sacks.", "Shows what enters and leaves your inventory and sacks.");
        add(c, "statsPanel", "Meus números", "My stats", "Speed, Ferocity e as pilhas da armadura.", "Speed, Ferocity and armor stacks.");
        add(c, "restartAlert", "Servidor fechando", "Server closing", "Avisa quando o servidor vai reiniciar.", "Warns when the server is about to restart.");
        add(c, "rejoinTimer", "Expulso do SkyBlock", "Kicked from SkyBlock", "Avisa quando dá para entrar de novo.", "Tells you when you can join again.");
        add(c, "dropLog", "Histórico de drops", "Drop history", "/drops: valor, lugar e Magic Find. /listadrops: o que falta.", "/drops: value, place and Magic Find. /droplist: what is left.");
        add(c, "mayorNews", "Prefeito e eleição", "Mayor and election", "/prefeito: bônus de agora e votos. Avisa quando ele muda.", "/mayor: current perks and votes. Tells you when it changes.");
        add(c, "fullBag", "Inventário cheio", "Inventory full", "Avisa quando não cabe mais nada. Fora da dungeon.", "Tells you when nothing else fits. Outside dungeons.");
        add(c, "coinLedger", "Extrato de moedas", "Coin ledger", "/extrato: de onde veio e para onde foi cada moeda, por dia.", "/ledger: where each coin came from and went, by day.");
        add(c, "luckLog", "Contar minhas chances", "Count my chances", "/azar: secas e chances de cada item, só neste PC.", "/luck: droughts and odds of each item, on this PC only.");
        add(c, "momentLog", "Destaques", "Highlights", "/highlights: guarda os seus melhores momentos, só neste PC.", "/highlights: keeps your best moments, on this PC only.");
        add(c, "momentDrops", "Destaque: drops", "Highlight: drops", "Raros, os que você acompanha ou acima do valor escolhido.", "Rare ones, ones you follow or above the chosen value.");
        add(c, "momentChests", "Destaque: baús", "Highlight: chests", "Um baú aberto com margem acima do limite escolhido.", "A chest opened with a margin above the chosen limit.");
        add(c, "momentRecords", "Destaque: recordes", "Highlight: records", "Dungeon, Kuudra, slayer e corridas a pé.", "Dungeons, Kuudra, slayers and foot races.");
        add(c, "momentGoals", "Destaque: metas", "Highlight: goals", "Metas de moedas e desafios do dia concluídos.", "Coin goals and daily challenges you completed.");
        add(c, "momentDry", "Destaque: fim de seca", "Highlight: droughts", "Quando sai um item que você acompanha em /azar.", "When an item you follow in /luck finally drops.");
        add(c, "momentNotice", "Avisar ao guardar destaque", "Tell when a highlight is saved", "Uma linha curta, sem som.", "One short line, no sound.");
        add(c, "clipVideo", "Gravar os destaques", "Record highlights", "Vídeo dos segundos antes. Só no Windows, e pede o seu ok.", "Video of the seconds before. Windows only, asks your OK.");
        add(c, "clipLight", "Gravação leve", "Light recording", "480p a 20 quadros, para computadores fracos.", "480p at 20 frames, for weak computers.");
        add(c, "clipPanel", "Aviso de gravação na tela", "Recording sign on screen", "Mostra quando grava e por que parou.", "Shows when it records and why it stopped.");
        add(c, "clipClean", "Apagar vídeos antigos", "Delete old videos", "No limite de espaço, tira os mais antigos. Favoritos ficam.", "At the space limit, removes the oldest. Favorites stay.");
        add(c, "shareNoNick", "Exportar sem o meu nome", "Export without my name", "Nos cards que você salva.", "On the cards you save.");
        add(c, "shareNoMoney", "Exportar sem valores", "Export without values", "Esconde moedas e preços nos cards.", "Hides coins and prices on the cards.");
        add(c, "shareNoDate", "Exportar sem a data", "Export without the date", "O dia não sai no card do destaque.", "The day is left off the highlight card.");
        add(c, "monthRecap", "Retrospectiva do mês", "Month recap", "/mes: horas jogadas, moedas, runs e drops do mês.", "/month: hours played, coins, runs and drops of the month.");
        add(c, "nextStep", "Próximo passo", "Next step", "/proximo: o que mais trava você agora e quanto custa.", "/nextstep: what holds you back the most and its cost.");
        add(c, "wallet", "Moedas da ilha", "Island currencies", "Brass e Pelts à vista, mesmo fora do placar.", "Brass and Pelts in sight, even off the scoreboard.");
        add(c, "colorBlindRed", "Daltonismo: verde e vermelho", "Color-blind: green and red", "Troca verde e vermelho do mod por azul e laranja.", "Swaps the mod's green and red for blue and orange.");
        add(c, "colorBlindBlue", "Daltonismo: azul e amarelo", "Color-blind: blue and yellow", "Troca as cores que se confundem para quem não vê o azul.", "Swaps the colors that blend together without blue.");
        add(c, "areaMusic", "Música por ilha", "Music by island", "Toca os seus arquivos .ogg. Use /musica para abrir a pasta.", "Plays your own .ogg files. Use /music to open the folder.");
        add(c, "carryCount", "Contador de carry", "Carry counter", "/carry Bia 5 1.2m. Conta e soma os pagamentos sozinho.", "/carry Bia 5 1.2m. Counts and adds up payments by itself.");
        add(c, "dailyList", "O que falta hoje", "Left for today", "/hoje: Fetchur, comissões, experimentos e as suas tarefas.", "/today: Fetchur, commissions, experiments and your tasks.");
        add(c, "dailyChallenges", "Desafios do dia", "Daily challenges", "/desafios: um pouco acima do que você costuma fazer.", "/challenges: a bit above what you usually do.");
        add(c, "beforeLeaving", "Antes de sair", "Before you leave", "No Esc: forja vazia, Kat livre e o que falta hoje.", "On Esc: empty forge, free Kat and what is left today.");
        add(c, "katReminder", "Pet na Kat", "Pet at Kat", "Avisa em qualquer ilha quando o pet fica pronto.", "Alerts on any island when the pet is ready.");
        add(c, "clocks", "Central de tempos", "Time center", "/tempos: tudo o que você espera. A forja avisa em qualquer ilha.", "/clocks: all you wait for. The forge alerts on any island.");
        add(c, "clockPanel", "Painel dos tempos", "Time panel", "As cinco esperas mais próximas, na tela.", "The five closest waits, on screen.");
        add(c, "memoBook", "Recados por lugar", "Notes by place", "/recado hub: vender pele. Aparece quando você chegar lá.", "/memo hub: sell pelts. Shows when you get there.");
        add(c, "reminders", "Lembretes", "Reminders", "/lembrar 10m pegar minions", "/remind 10m collect minions");

        c = Category.PERFORMANCE;
        add(c, "", "Ligar tudo", "Turn everything on", "O máximo de FPS, com o visual mais simples.", "The most FPS, with the simplest look.");
        add(c, "fastStart", "Abertura rápida", "Fast start", "Pula esperas ao abrir o jogo e ao trocar texturas.", "Skips waits when the game opens and when textures change.");
        add(c, "lightVideo", "Vídeo leve", "Light video", "Ajusta as opções de vídeo. Desligar devolve.", "Adjusts the video options. Turning it off restores them.");
        add(c, "minVideo", "Vídeo no mínimo", "Least video", "4 chunks e nenhum efeito. Desligar devolve.", "4 chunks and no effects. Turning it off restores them.");
        add(c, "lowWorld", "Mundo em 70%", "World at 70%", "Resolução menor só no mundo. Os menus seguem nítidos.", "Lower resolution for the world only. Menus stay sharp.");
        add(c, "tinyWorld", "Mundo em 50%", "World at 50%", "Fica borrado, e é o que mais ajuda placa de vídeo fraca.", "Blurry, and what helps a weak graphics card the most.");
        add(c, "skipBehindWalls", "Nada atrás da parede", "Nothing behind walls", "Não desenha quem você não pode ver.", "Does not draw what you cannot see.");
        add(c, "stillStands", "Suportes parados", "Still armor stands", "O jogo não gasta tempo com os que não se mexem.", "The game spends no time on those that never move.");
        add(c, "fewerParticles", "Menos partículas", "Fewer particles", "Tira fumaça, críticos e blocos quebrando.", "Removes smoke, crits and breaking blocks.");
        add(c, "noParticles", "Nenhuma partícula", "No particles at all", "Tira todas, até as que marcam algo no jogo.", "Removes all of them, even the ones that mark something.");
        add(c, "hideJerryRune", "Esconder a Jerry Rune", "Hide the Jerry Rune", "Tira os ovos de aldeão que ela espalha.", "Removes the villager eggs it scatters.");
        add(c, "noAmbient", "Sem efeitos do cenário", "No scenery effects", "Fumaça de tocha, gotas e som de água e lava.", "Torch smoke, drips, and water and lava sounds.");
        add(c, "freezeReport", "Anotar congelamentos", "Freeze report", "Se a tela congelar, grava no log onde o jogo parou.", "If the screen freezes, logs where the game stopped.");
        add(c, "hitches", "Diagnóstico de travadas", "Freeze diagnosis", "/travadas: quantas foram, de quem é a culpa e o que fazer.", "/lagreport: how many, what caused them and what to do.");
        add(c, "stillTextures", "Texturas paradas", "Still textures", "Água, lava, fogo e portais não se mexem.", "Water, lava, fire and portals do not move.");
        add(c, "noSky", "Sem céu", "No sky", "Sem sol, lua e estrelas. Fica uma cor só.", "No sun, moon or stars. Just one color.");
        add(c, "hideNames", "Sem nomes longe", "No far names", "A mais de 20 blocos. Na dungeon eles ficam.", "Over 20 blocks away. They stay in dungeons.");
        add(c, "plainPlayers", "Jogadores simples", "Plain players", "Os outros sem armadura, capa e enfeites.", "Others without armor, cape or extras.");
        add(c, "fadePlayers", "Jogadores transparentes", "See-through players", "Quem está a menos de 4 blocos não tapa a sua visão.", "Players less than 4 blocks away do not block your view.");
        add(c, "hidePlayers", "Esconder jogadores longe", "Hide far players", "A mais de 24 blocos. NPCs continuam.", "More than 24 blocks away. NPCs stay.");
        add(c, "hideDying", "Mobs mortos somem na hora", "Hide dying mobs", "Sem a queda e sem o nome com 0 de vida, até nos de forma humana.", "No fall and no 0 health name, humanoid mobs included.");
        add(c, "hideClutter", "Sem enfeites das classes", "Hide class clutter", "Na dungeon: fadas, Soul Weaver, tentáculos e farinha.", "In dungeons: fairies, Soul Weaver, tentacles and bone meal.");
        add(c, "hideEntities", "Esconder enfeites longe", "Hide far decorations", "Itens, quadros e suportes. Tira os raios.", "Items, frames and stands. Removes lightning.");
        add(c, "hideBlocks", "Esconder blocos especiais", "Hide special blocks", "Cabeças, baús e placas a mais de 32 blocos.", "Heads, chests and signs over 32 blocks away.");
        add(c, "noWeather", "Sem chuva", "No rain", "Não desenha chuva nem neve.", "Does not draw rain or snow.");
        add(c, "noGlint", "Sem brilho nos itens", "No item glint", "Tira o brilho roxo de encantamento.", "Removes the purple enchantment glow.");
        add(c, "saveInBackground", "Economizar fora do jogo", "Save in background", "15 FPS em outra janela e 4 minimizado. /fpsfundo 4 a 60.", "15 FPS in another window, 4 when minimized. /bgfps 4-60.");
        add(c, "quietBackground", "Som baixo fora do jogo", "Quieter in background", "20% do volume. Os avisos do PaivaSky continuam normais.", "20% volume. PaivaSky alerts stay as loud as ever.");
        add(c, "outsideCall", "Chamar fora do jogo", "Call you back", "O jogo pisca na barra quando algo precisa de você.", "The game flashes on the taskbar when something needs you.");
    }
}
