package com.exemplo.paivapack.ui;

import com.exemplo.paivapack.PaivaPack;
import com.exemplo.paivapack.core.Config;
import com.exemplo.paivapack.core.Search;
import com.exemplo.paivapack.core.Words;
import com.exemplo.paivapack.performance.Performance;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * Uma linha do menu: uma função que liga e desliga. O nome da opção é o mesmo do campo em {@link Config}.
 *
 * @param option vazio na linha que liga todas da categoria
 */
record Feature(Category category, String option, String portuguese, String english, String detailPt, String detailEn) {
    private static final List<Feature> ALL = new ArrayList<>();

    static List<Feature> all() { return ALL; }

    String name() { return Words.t(portuguese, english); }

    String detail() { return Words.t(detailPt, detailEn); }

    /** Procura nos dois idiomas: muita gente conhece a função pelo nome em inglês. */
    boolean matches(String query) {
        return Search.matches(portuguese + " " + english + " " + detail() + " " + category.label(), query);
    }

    boolean on() {
        if (option.isEmpty()) return ALL.stream().filter(this::sibling).allMatch(Feature::on);
        try {
            return Config.class.getField(option).getBoolean(PaivaPack.config());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(option, e);
        }
    }

    void set(boolean value) {
        if (option.isEmpty()) {
            ALL.stream().filter(this::sibling).forEach(f -> f.set(value));
        } else if (option.equals("lightVideo")) {
            Performance.setVideo(value, PaivaPack.config().minVideo);
        } else if (option.equals("minVideo")) {
            Performance.setVideo(PaivaPack.config().lightVideo, value);
        } else {
            try {
                Config.class.getField(option).setBoolean(PaivaPack.config(), value);
                // O desenho do mapa fica pronto de antemão; a troca da lava só aparece refazendo
                if (option.equals("lavaAsWater")) Minecraft.getInstance().levelExtractor.allChanged();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(option, e);
            }
        }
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
        add(c, "loadoutKeys", "Teclas do loadout", "Loadout keys", "No menu de loadouts, 1, 2, 3... escolhe cada um.", "In the loadouts menu, 1, 2, 3... picks each one.");
        add(c, "petKeys", "Teclas dos pets", "Pet keys", "No menu de pets, 1 a 9 chamam cada um.", "In the pets menu, 1 to 9 summon each one.");
        add(c, "slotBinds", "Ligar espaços", "Slot binding", "B em dois espaços liga; shift e clique troca os itens.", "B on two slots binds them; shift-click swaps them.");

        c = Category.CHAT;
        add(c, "compactChat", "Chat compacto", "Compact chat", "Mensagem repetida vira uma só, com [2x].", "A repeated message becomes one, with [2x].");
        add(c, "coords", "Coordenadas", "Coordinates", "Clique para marcar. /coords manda a sua.", "Click to mark them. /coords sends yours.");
        add(c, "partyCommands", "Pedidos do grupo", "Party commands", "Alguém escreve !warp, !pt ou !coords e aparece o botão.", "Someone types !warp, !pt or !coords and a button shows up.");
        add(c, "chatFilter", "Filtro do chat", "Chat filter", "Esconde lobby, teleporte e avisos do bazar.", "Hides lobby, warp and bazaar notices.");
        add(c, "hideCombat", "Esconder combate", "Hide combat", "Dano de habilidade, cura, recarga e autopet.", "Ability damage, healing, cooldown and autopet.");
        add(c, "hideAds", "Esconder vendas", "Hide selling", "Quem anuncia compra, venda ou mostra item.", "People advertising trades or showing items.");
        add(c, "hideBuffs", "Esconder bônus do dia", "Hide daily buffs", "Sky Mall, Lottery e Dicer.", "Sky Mall, Lottery and Dicer.");
        add(c, "hideCreatures", "Esconder criaturas comuns", "Hide common creatures", "Na pesca, só as raras continuam no chat.", "While fishing, only rare ones stay in chat.");
        add(c, "hideCoop", "Esconder chat do co-op", "Hide co-op chat", "Some com as mensagens do co-op.", "Removes co-op messages.");
        add(c, "chatHide", "Esconder o que eu escolher", "Hide what I choose", "Some com a mensagem que tiver o texto.", "Removes any message with that text.");
        add(c, "chatAlert", "Meus avisos", "My alerts", "Aviso grande quando o texto aparece no chat.", "Big alert when that text shows up in chat.");
        add(c, "chatSwap", "Trocar palavras", "Replace words", "Mostra outra palavra no lugar, só para você.", "Shows another word instead, only for you.");
        add(c, "chatCopy", "Copiar mensagem", "Copy message", "Ctrl e clique em uma mensagem do chat.", "Ctrl and click a chat message.");
        add(c, "timestamps", "Hora no chat", "Time in chat", "Mostra a hora antes de cada mensagem.", "Shows the time before each message.");
        add(c, "dropShare", "Contar o drop raro", "Share rare drops", "Os mais raros e os de 5m ou mais: botão ou tecla Y.", "The rarest and those of 5m or more: button or Y key.");
        add(c, "dropShareAuto", "Contar sozinho", "Share by itself", "Manda sem você apertar nada. O risco é seu.", "Sends without a press. The risk is yours.");
        add(c, "scamNotice", "Alerta de golpe", "Scam warning", "Avisa quando a mensagem parece golpe.", "Warns when a message looks like a scam.");
        add(c, "spookHelp", "Perguntas do Great Spook", "Great Spook questions", "Mostra a resposta da conta e um botão.", "Shows the math answer and a button.");
        add(c, "chatKey", "Tecla do botão", "Chat button key", "Y aperta o último botão que veio no chat.", "Y presses the last button that came in chat.");

        c = Category.INVENTORY;
        add(c, "search", "Barra de pesquisa", "Search bar", "Destaca o item no baú e no inventário.", "Highlights the item in chests and your inventory.");
        add(c, "storageSearch", "Achar em outros baús", "Find in other chests", "Diz em qual mochila está o item pesquisado.", "Tells which backpack holds the item you search.");
        add(c, "coflPrices", "Preços do SkyCofl", "SkyCofl prices", "Mediana, volume e o que o item já custou.", "Median, volume and what the item sold for.");
        add(c, "coflHistory", "Itens, receitas e preços", "Items, recipes and prices", "Aperte H sobre um item, ou use /itens.", "Press H over an item, or use /items.");
        add(c, "chestValue", "Valor do baú", "Chest value", "Soma o preço de tudo o que está ali.", "Adds up the price of everything inside.");
        add(c, "itemList", "Todos os itens ao lado", "All items beside", "Em páginas, com a pesquisa logo embaixo.", "In pages, with the search right below.");
        add(c, "itemListMarket", "Clique abre AH ou Bazar", "Click opens AH or Bazaar", "Na lista. O botão direito mostra preços e gráfico.", "In the list. Right click shows prices and chart.");
        add(c, "valueList", "O que mais vale no baú", "Most valuable in chest", "Uma lista ao lado, do mais caro ao mais barato.", "A list on the side, most expensive first.");
        add(c, "forgeProfit", "Melhores da Forge", "Best Forge items", "Ao abrir a Forge, o que rende mais por hora.", "When you open the Forge, what pays most per hour.");
        add(c, "bitsProfit", "Melhores compras com Bits", "Best Bits buys", "Na loja da Elizabeth, quantas moedas cada Bit vira.", "In Elizabeth's shop, how many coins each Bit makes.");
        add(c, "minionProfit", "Lucro do minion", "Minion profit", "No menu dele: por dia, mês e ano, e a ilha toda.", "In its menu: per day, month and year, and the island.");
        add(c, "minionPanel", "Painel dos minions", "Minions panel", "Na ilha, a soma dos minions que você já abriu.", "On your island, the sum of the minions you opened.");
        add(c, "cooldowns", "Tempo das habilidades", "Ability cooldowns", "Mostra no item quanto falta para voltar.", "Shows on the item how long until it is back.");
        add(c, "protectItems", "Proteger itens", "Protect items", "/protectitem: o item da mão não é jogado fora nem vendido.", "/protectitem: the held item is not dropped or sold.");
        add(c, "rarity", "Cor da raridade", "Rarity color", "Pinta o fundo do item pela raridade.", "Tints the item background by rarity.");
        add(c, "experiments", "Mesa de experimentos", "Experimentation table", "Lembra a sequência, os números e as cartas.", "Remembers the sequence, the numbers and the cards.");
        add(c, "sellHelp", "O que vender", "What to sell", "Marca o que o bazar vai vender e o que desmontar.", "Marks what the bazaar will sell and what to salvage.");
        add(c, "itemPrice", "Preço do item", "Item price", "Bazar, leilão, NPC e o valor do que foi posto.", "Bazaar, auction, NPC and the value of what was applied.");
        add(c, "itemInfo", "Detalhes do item", "Item details", "Qualidade de dungeon, contadores e data.", "Dungeon quality, counters and date.");
        add(c, "enchantColors", "Encantamento no máximo", "Maxed enchantments", "O que já está no maior nível fica dourado.", "What is already at the top level turns gold.");
        add(c, "levels", "Níveis nos itens", "Levels on items", "Pet, skill, coleção, minion, livro e bolo.", "Pet, skill, collection, minion, book and cake.");
        add(c, "duplicates", "Acessório repetido", "Duplicate accessory", "Marca os iguais na bolsa e no inventário.", "Marks equal ones in the bag and inventory.");
        add(c, "storagePreview", "Ver dentro da mochila", "Look inside backpacks", "No /storage, passe o mouse. /mochila 3 Nome.", "Hover them in /storage. /backpackname 3 Name.");
        add(c, "wardrobe", "Guarda-roupa", "Wardrobe", "Você vestindo cada conjunto. Teclas 1 a 9.", "You wearing each set. Keys 1 to 9.");
        add(c, "museum", "Museu", "Museum", "Diz no item se ainda falta doar.", "Tells on the item if it is not donated yet.");
        add(c, "equipment", "Equipamentos e pet", "Equipment and pet", "Abra /equipment e /pets uma vez.", "Open /equipment and /pets once.");
        add(c, "buttons", "Botões no inventário", "Inventory buttons", "Até 14 atalhos em volta do inventário.", "Up to 14 shortcuts around the inventory.");
        add(c, "itemCompare", "Comparar itens", "Compare items", "K em um item; os outros mostram a diferença.", "K on an item; the others show the difference.");
        add(c, "missingEnchants", "Encantamentos que faltam", "Missing enchantments", "Na descrição, o que ainda cabe no item.", "In the tooltip, what still fits on the item.");
        add(c, "tooltipScroll", "Rolar descrições", "Scroll tooltips", "Roda: sobe e desce. Shift: para os lados. Ctrl: tamanho.", "Wheel: up and down. Shift: sideways. Ctrl: size.");
        add(c, "keepCursor", "Mouse no lugar", "Keep the cursor", "Entre um menu e outro, ele não volta ao meio.", "Between menus it does not jump to the middle.");
        add(c, "priceWarning", "Leilão fora do preço", "Auction price warning", "Avisa se está caro ou se você vende barato.", "Tells you if it is overpriced or you sell too low.");
        add(c, "shopDeals", "Melhor compra das lojas", "Best shop deals", "O que mais rende por Copper, Bits, medalha ou cupom.", "What pays most per Copper, Bits, medal or coupon.");
        add(c, "signSum", "Conta na placa", "Sums on signs", "Mostra o resultado de 64*12; Tab escreve no lugar.", "Shows the result of 64*12; Tab writes it in.");
        add(c, "bazaarOrders", "Ordens do bazar", "Bazaar orders", "Verde para pegar, dourado se passaram a sua.", "Green is ready, gold means you were beaten.");
        add(c, "auctionMarks", "Meus leilões", "My auctions", "Verde vendeu, vermelho venceu, dourado há mais barato.", "Green sold, red expired, gold has a cheaper one.");
        add(c, "guideMarks", "O que falta nos guias", "Missing in guides", "Marca o que falta no guia, nas pedras de poder e no RNG.", "Marks what is left in the guide, power stones and RNG.");
        add(c, "harp", "Harpa", "Harp", "Marca a nota que chegou e a que vem depois.", "Marks the note that arrived and the next one.");
        add(c, "anvilHelp", "Livros na bigorna", "Books in the anvil", "Vermelho se não juntam; verde nos que juntam.", "Red when they do not combine; green when they do.");
        add(c, "accessories", "Acessórios que faltam", "Missing accessories", "Na bolsa, do poder mágico mais barato ao mais caro.", "In the bag, from cheapest magical power up.");
        add(c, "fullSacks", "Sacks cheios", "Full sacks", "Marca no sack o que não cabe mais.", "Marks what no longer fits in the sack.");

        c = Category.DUNGEON;
        add(c, "secretRoute", "Rota de secrets", "Secret route", "Mostra o caminho, um secret por vez.", "Shows the way, one secret at a time.");
        add(c, "allSecrets", "Todos os secrets da sala", "All secrets in the room", "Marca de uma vez os que faltam, com ou sem rota.", "Marks the ones left at once, with or without a route.");
        add(c, "dungeonKeys", "Chave da dungeon", "Dungeon keys", "Contorno e aviso quando a chave está à vista.", "Outline and alert once the key is in sight.");
        add(c, "starredMobs", "Mobs com estrela", "Starred mobs", "Contorna os que você vê, e morcegos.", "Outlines the ones you can see, and bats.");
        add(c, "dungeonPanel", "Painel da dungeon", "Dungeon panel", "Sala, rota, secrets, tempo e mortes.", "Room, route, secrets, time and deaths.");

        add(c, "dungeonScore", "Pontuação", "Score", "Estimativa ao vivo, com aviso em 270 e 300.", "Live estimate, with a notice at 270 and 300.");
        add(c, "dungeonRuns", "Dungeons feitas", "Dungeon runs", "Quantas, tempo médio e lucro dos baús.", "How many, average time and chest profit.");
        add(c, "dungeonAlerts", "Avisos da dungeon", "Dungeon notices", "Chave pega e quem errou o enigma.", "Key picked up and who failed the puzzle.");
        add(c, "dungeonTimes", "Tempos", "Splits", "Quanto durou cada parte e o seu recorde.", "How long each part took and your record.");
        add(c, "puzzles", "Enigmas", "Puzzles", "Mostra a resposta dos dez enigmas.", "Shows the answer to all ten puzzles.");
        add(c, "terminals", "Terminais", "Terminals", "Marca o próximo clique. Você é quem clica.", "Marks the next click. You do the clicking.");
        add(c, "devices", "Aparelhos do andar 7", "Floor 7 devices", "Simon Says, setas, alvos e onde ficam os terminais.", "Simon Says, arrows, targets and where terminals are.");
        add(c, "breakerRoute", "Rota da Dungeonbreaker", "Dungeonbreaker route", "Com ela na mão: o que quebrar, em ordem, e as cargas.", "While holding it: what to break, in order, and charges.");
        add(c, "bloodCamp", "Sala do sangue", "Blood camp", "Onde e quando nasce cada mob do Watcher.", "Where and when each Watcher mob spawns.");
        add(c, "fireFreeze", "Tempo do Fire Freeze", "Fire Freeze timer", "Hora de usar, quando congela e quanto dura.", "When to use it, when it freezes and for how long.");
        add(c, "bossHelp", "Ajuda nos bosses", "Boss help", "Livid certo, Spirit Bear e vida dos guardiões e dragões.", "Right Livid, Spirit Bear, guardian and dragon health.");
        add(c, "dungeonMap", "Mapa da dungeon", "Dungeon map", "O mapa que você já carrega, no canto da tela.", "The map you already carry, in the corner.");
        add(c, "dungeonChests", "Lucro dos baús", "Chest profit", "Quanto vale cada baú, já sem o preço dele.", "What each chest is worth, minus its cost.");
        add(c, "partyFinder", "Procurar grupo", "Party finder", "Marca os grupos em que você pode entrar.", "Marks the parties you can join.");
        add(c, "partyFinderStats", "Quem está em cada grupo", "Who is in each party", "Pare o mouse em um grupo: Cata, recorde e itens de cada um.", "Hover a party: Cata, record and items of each player.");
        add(c, "partyStats", "Quem entrou no grupo", "Who joined the party", "Recorde, secrets, armas, armadura e pet de quem chegou.", "Record, secrets, weapons, armor and pet of who came.");
        add(c, "partyButtons", "Botões no /pl", "Buttons in /pl", "Levar, liberar convites, passar a liderança e expulsar.", "Warp, allow invites, transfer the lead and kick.");
        add(c, "dungeonMore", "Marcos e bênçãos", "Milestones and blessings", "O marco da run, as bênçãos e quantos terminais faltam.", "Your milestone, the blessings and terminals left.");
        add(c, "shadowAssassin", "Shadow Assassin", "Shadow Assassin", "Avisa quando a borda vermelha mostra que ele vai pular.", "Warns when the red border shows it is about to jump.");
        add(c, "springBoots", "Spring Boots", "Spring Boots", "Avisa quando estão carregadas para subir no chefe.", "Tells you when they are charged for the boss.");
        add(c, "secretChime", "Som do secret", "Secret chime", "Um toque quando a sala conta mais um secret.", "A chime when the room counts one more secret.");
        add(c, "dragonTimers", "Dragões do M7", "M7 dragons", "Quanto falta para cada dragão nascer.", "How long until each dragon spawns.");
        add(c, "bossTimers", "Tempos do andar 7", "Floor 7 timers", "Pad, pilar, raio, Goldor, cristais e relíquias.", "Pad, pillar, lightning, Goldor, crystals and relics.");
        add(c, "bossTitles", "Avisos do andar 7", "Floor 7 alerts", "Boss parado, seção pronta, portão e cristal na mão.", "Boss stunned, section done, gate and crystal in hand.");
        add(c, "terminalPanel", "Placar dos terminais", "Terminal board", "O que falta na seção, seu tempo e quem fez cada parte.", "What is left, your times and who did each part.");
        add(c, "leapCounter", "Quem já pulou", "Leap counter", "Quantos do grupo já estão com você, no andar 7.", "How many of the party are with you, on floor 7.");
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
        add(c, "slayerHelp", "Ajuda na luta de slayer", "Slayer fight help", "Beacon, laser, sintonia, pilar, estaca e gelo.", "Beacon, laser, attunement, pillar, stake and ice.");
        add(c, "minibosses", "Marcar minibosses", "Mark minibosses", "Contorna os minibosses de slayer à vista.", "Outlines the slayer minibosses you can see.");
        add(c, "slayerAlerts", "Avisos de slayer", "Slayer alerts", "Boss chegando, missão perdida e recorde.", "Boss coming, quest failed and new best.");
        add(c, "maddox", "Chamar o Maddox", "Call Maddox", "Um botão no chat quando o boss morre.", "A chat button when the boss dies.");
        add(c, "bossHealth", "Vida do boss", "Boss health", "Barra do boss mais perto, sem a placa.", "Bar of the nearest boss, off its name tag.");
        add(c, "endPanel", "Painel do End", "End panel", "Zealots, olhos e o Protector.", "Zealots, eyes and the Protector.");
        add(c, "enderNodes", "Ender Nodes", "Ender Nodes", "Contorna os que estão à vista.", "Outlines the ones you can see.");
        add(c, "crimson", "Tempos da Crimson Isle", "Crimson Isle timers", "Quando cada miniboss volta e o Ashfang.", "When each miniboss is back, and Ashfang.");
        add(c, "kuudra", "Kuudra", "Kuudra", "Suprimentos, vida, perigo e veneno.", "Supplies, health, danger and poison.");
        add(c, "kuudraSpots", "Entregas do Kuudra", "Kuudra drop-offs", "Onde pôr cada caixa e para onde jogar a pérola.", "Where each supply goes and where to throw the pearl.");
        add(c, "kuudraMissing", "Caixa que faltou", "Missing supply", "Um clique avisa o grupo, e diz para onde você vai.", "One click tells the party, and says where to go.");
        add(c, "kuudraBuild", "Montagem da balista", "Ballista build", "Quanto falta, quantos montam e o Fresh Tools.", "Progress, how many build and Fresh Tools.");
        add(c, "kuudraPerks", "Perks do Kuudra", "Kuudra perks", "Apaga no menu os que quase ninguém usa.", "Dims the ones hardly anyone uses.");
        add(c, "dojo", "Dojo", "Dojo", "Tempos e alvos de cada teste.", "Timers and targets of each test.");
        add(c, "diana", "Diana", "Diana", "Marca os buracos e calcula o próximo.", "Marks the burrows and works out the next one.");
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
        add(c, "commissionPlaces", "Lugar das comissões", "Commission places", "Marca aonde ir e onde entregar.", "Marks where to go and where to hand in.");
        add(c, "powder", "Pó", "Powder", "Quanto você tem e quanto ganha por hora.", "How much you have and earn per hour.");
        add(c, "forge", "Forja", "Forge", "O que falta, e avisa quando termina.", "What is left, and a notice when it is done.");
        add(c, "hollows", "Mapa das Crystal Hollows", "Crystal Hollows map", "Guarda os lugares por onde você passou.", "Keeps the places you have walked through.");
        add(c, "metalDetector", "Detector de metal", "Metal detector", "Acha o baú das Mines of Divan.", "Finds the chest in the Mines of Divan.");
        add(c, "mineSolvers", "Fetchur e Puzzler", "Fetchur and Puzzler", "Diz o item e marca o bloco certo.", "Tells the item and marks the right block.");
        add(c, "mineshaft", "Mineshaft", "Mineshaft", "Frio, calor e os corpos que você já viu.", "Cold, heat and the corpses you have seen.");
        add(c, "miningAlerts", "Avisos de mineração", "Mining notices", "Goblin, portal, habilidade pronta e frio.", "Goblin, portal, ability ready and cold.");
        add(c, "toolPanel", "Combustível da broca", "Drill fuel", "E o que resta da Pickonimbus.", "And what is left of the Pickonimbus.");
        add(c, "titanium", "Titânio à vista", "Titanium in sight", "Avisa e contorna o titânio que nasce perto.", "Tells and outlines titanium that appears nearby.");
        add(c, "fossil", "Escavação de fósseis", "Fossil excavation", "Mostra o melhor lugar para cavar.", "Shows the best spot to dig.");
        add(c, "chestLock", "Baú de tesouro", "Treasure chest", "Mostra para onde olhar para abrir.", "Shows where to look to open it.");
        add(c, "chestLoot", "O que veio dos baús", "Chest loot", "Soma o que os baús deram na sessão.", "Adds up what the chests gave this session.");
        add(c, "compass", "Wishing Compass", "Wishing Compass", "Dois usos e o lugar fica marcado.", "Two uses and the place is marked.");
        add(c, "robotParts", "Peças do robô", "Robot parts", "Na cidade dos robôs, o que falta juntar.", "In the robot city, what is left to collect.");
        add(c, "hollowsMarks", "Marcas nas Crystal Hollows", "Crystal Hollows marks", "Os lugares já vistos, no mundo.", "The places you have seen, in the world.");
        add(c, "breadcrumbs", "Caminho feito", "Your trail", "Uma linha por onde você andou nas Hollows.", "A line where you walked in the Hollows.");
        add(c, "dwarvenMap", "Mapa das Dwarven Mines", "Dwarven Mines map", "Você e os lugares das comissões.", "You and the commission places.");
        add(c, "scatha", "Scatha", "Scatha", "Quantas vieram, a sequência e a próxima.", "How many came, the streak and the next one.");
        add(c, "hotmCosts", "Custo da montanha", "HotM costs", "Pó já gasto e o que falta em cada melhoria.", "Powder spent and still needed on each perk.");
        add(c, "pickobulus", "Alcance do Pickobulus", "Pickobulus preview", "O que a explosão pega antes de você jogar.", "What the blast will take before you throw it.");
        add(c, "flowstate", "Flowstate", "Flowstate", "Blocos seguidos, velocidade extra e quando zera.", "Block streak, extra speed and when it resets.");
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
        add(c, "eventPanel", "Eventos", "Events", "Dark Auction, concurso do Jacob e culto.", "Dark Auction, Jacob's contest and the cult.");
        add(c, "eggHunt", "Caça aos ovos da Hoppity", "Hoppity's Hunt", "Quais ovos já dá para pegar, coelhos novos e chocolate.", "Which eggs are ready, new rabbits and chocolate.");
        add(c, "eggLocator", "Mira do Egglocator", "Egglocator guess", "Marca onde a trilha de partículas termina.", "Marks where the particle trail ends.");
        add(c, "carnival", "Carnaval", "Carnival", "Zumbis por valor, alvo aceso e onde cavar as frutas.", "Zombies by value, lit target and where to dig fruit.");
        add(c, "halloween", "Halloween", "Halloween", "Baús que aparecem e quando vem o próximo Primal Fear.", "Chests that show up and when the next Primal Fear comes.");
        add(c, "winter", "Oficina do Jerry", "Jerry's Workshop", "Prêmios do gelo, Reindrake, bolo e garrafa de Jyrre.", "Ice prizes, Reindrake, cake and the Jyrre bottle.");
        add(c, "yearEvents", "Porco brilhante e bruxas", "Shiny Pig and witches", "Prêmios do orbe e o que falta em cada cozido.", "Orb prizes and what each stew still needs.");

        c = Category.PETS;
        add(c, "petMarks", "Marcas no menu de pets", "Marks in the pets menu", "O pet em uso e os seus favoritos.", "The pet in use and your favorites.");
        add(c, "petNames", "Esconder nomes de pets", "Hide pet names", "E a linha dos candies na descrição.", "And the candy line in the description.");
        add(c, "petPanel", "Painel do pet", "Pet panel", "O pet e o XP dele, tirados do Tab.", "The pet and its XP, taken from the tab list.");

        c = Category.SCREEN;
        add(c, "profileViewer", "Visualizador de perfil", "Profile viewer", "Use /pv e o nome do jogador.", "Use /pv and the player name.");
        add(c, "skillPanel", "Painel de skill", "Skill panel", "XP por hora e tempo até o próximo nível.", "XP per hour and time to the next level.");
        add(c, "eventAlerts", "Aviso de eventos", "Event alerts", "Um minuto antes da Dark Auction e do Jacob.", "One minute before Dark Auction and Jacob.");
        add(c, "bingo", "Cartela de bingo", "Bingo card", "O que falta. Abra a cartela uma vez.", "What is left. Open the card once.");
        add(c, "vitalBars", "Vida e mana", "Health and mana", "Duas linhas finas no lugar dos corações.", "Two thin lines instead of the hearts.");
        add(c, "statusPanel", "Meus bônus", "My buffs", "Biscoito, poção, bolos e flechas.", "Cookie, god potion, cakes and arrows.");
        add(c, "arrowPoison", "Veneno de flecha", "Arrow poison", "Quanto resta de Toxic e Twilight, em Meus bônus.", "How much Toxic and Twilight is left, in My buffs.");
        add(c, "statusAlerts", "Aviso de bônus acabando", "Buff alerts", "Biscoito, bolos e flechas no fim.", "Cookie, cakes and arrows running out.");
        add(c, "dropAlert", "Aviso de drop raro", "Rare drop notice", "O nome e quanto vale, como Warden Heart [+54m].", "The name and its value, like Warden Heart [+54m].");
        add(c, "noFire", "Sem fogo na tela", "No fire on screen", "Tira o fogo que tapa a visão.", "Removes the fire that covers your view.");

        add(c, "fullBright", "Tudo claro", "Full bright", "Nenhum lugar escuro, nem de noite nem em caverna.", "No dark places, at night or in caves.");
        add(c, "noNausea", "Sem náusea", "No nausea", "A tela não gira.", "The screen does not spin.");
        add(c, "noBlindness", "Sem cegueira", "No blindness", "Tira a névoa preta de cegueira e escuridão.", "Removes the black fog of blindness and darkness.");
        add(c, "darkMode", "Modo escuro", "Dark mode", "Escurece o mundo atrás dos painéis. Força: /escuro 1 a 80.", "Dims the world behind the panels. Strength: /darkmode 1-80.");
        add(c, "blockOverlay", "Bloco na mira", "Block overlay", "Contorno e cor no bloco que você está olhando.", "Outline and color on the block you look at.");
        add(c, "skyClock", "Hora do céu", "Sky time", "Escolha com /ceu dia, /ceu noite ou /ceu normal.", "Pick with /skytime day, /skytime night or /skytime normal.");
        add(c, "noHypixelTextures", "Sem texturas do Hypixel", "No Hypixel textures", "Os itens ficam com o desenho normal do Minecraft.", "Items keep their normal Minecraft look.");
        add(c, "noMobFire", "Sem fogo nos mobs", "No fire on mobs", "Quem está queimando não fica coberto de fogo.", "Burning mobs and players are not covered in fire.");
        add(c, "noFrontCamera", "F5 sem a frente", "F5 without front view", "O F5 vai das costas direto para o normal.", "F5 goes from the back view straight to normal.");
        add(c, "freeCamera", "F5 atravessa parede", "F5 through walls", "A câmera não gruda em você. Pode ferir a regra do Hypixel.", "The camera keeps its distance. May break a Hypixel rule.");
        add(c, "hideDamage", "Sem números de dano", "No damage numbers", "Esconde todos os números que saltam ao bater.", "Hides every number that pops up when you hit.");
        add(c, "compactDamage", "Dano curto", "Short damage", "1.234.567 vira 1.2M.", "1,234,567 becomes 1.2M.");
        add(c, "hideNormalHits", "Só dano crítico", "Critical damage only", "Esconde o número dos golpes normais.", "Hides the number of normal hits.");
        add(c, "noHurt", "Mobs sem vermelho", "No red mobs", "O mob não pisca ao levar dano.", "Mobs do not flash when hit.");
        add(c, "hideArmor", "Esconder minha armadura", "Hide my armor", "Você vê a sua skin inteira.", "You see your whole skin.");
        add(c, "hideBossBar", "Esconder a barra do topo", "Hide the top bar", "A barra de boss do Minecraft, no SkyBlock.", "The Minecraft boss bar, in SkyBlock.");
        add(c, "smallHand", "Item menor na mão", "Smaller held item", "O item na mão tapa menos a tela.", "The held item covers less of the screen.");
        add(c, "bigItems", "Drops maiores", "Bigger drops", "Os itens no chão aparecem maiores.", "Items on the ground look bigger.");
        add(c, "bigHeads", "Cabeças maiores", "Bigger heads", "Nos baús, itens que são cabeças crescem.", "In chests, items that are heads grow.");
        add(c, "masterStars", "Estrelas mestre em vermelho", "Red master stars", "Como eram antes, no nome do item.", "As they used to be, in the item name.");
        add(c, "lavaAsWater", "Lava com cara de água", "Lava looks like water", "Só a aparência. Ela continua queimando.", "Only the looks. It still burns.");
        add(c, "smallTimers", "Tempos soltos", "Small timers", "Cubo do Ubik e queijo do Rat.", "Ubik's cube and the Rat's cheese.");
        add(c, "sessionPanel", "Moedas da sessão", "Session coins", "Quanto a bolsa mudou, no total e por hora.", "How much your purse changed, total and per hour.");
        add(c, "serverPanel", "Servidor", "Server", "TPS, ping, FPS e se ele travou.", "TPS, ping, FPS and whether it stopped.");
        add(c, "placeTitle", "Nome do lugar", "Place name", "Aparece ao chegar em uma área nova.", "Shows when you reach a new area.");
        add(c, "lowHealth", "Bordas com pouca vida", "Low health edges", "Ficam vermelhas abaixo de 30%.", "They turn red below 30%.");
        add(c, "fairySouls", "Fairy Souls", "Fairy Souls", "As mais perto que faltam nesta ilha, e quantas você já tem.", "The closest ones left on this island, and your count.");
        add(c, "boardSoulflow", "Soulflow no placar", "Soulflow on the scoreboard", "Embaixo das moedas. Ligue o Soulflow no /tablist.", "Under the coins. Turn Soulflow on in /tablist.");
        add(c, "cleanTab", "Tab limpo", "Clean Tab list", "A lista do Tab em colunas, com a letra do mod.", "The Tab list in columns, in the mod style.");
        add(c, "pickupLog", "Entrou e saiu", "Pickup log", "Mostra o que entra e sai do inventário e dos sacks.", "Shows what enters and leaves your inventory and sacks.");
        add(c, "statsPanel", "Meus números", "My stats", "Speed, Ferocity e as pilhas da armadura.", "Speed, Ferocity and armor stacks.");
        add(c, "restartAlert", "Servidor fechando", "Server closing", "Avisa quando o servidor vai reiniciar.", "Warns when the server is about to restart.");
        add(c, "rejoinTimer", "Expulso do SkyBlock", "Kicked from SkyBlock", "Avisa quando dá para entrar de novo.", "Tells you when you can join again.");
        add(c, "reminders", "Lembretes", "Reminders", "/lembrar 10m pegar minions", "/remind 10m collect minions");

        c = Category.PERFORMANCE;
        add(c, "", "Ligar tudo", "Turn everything on", "O máximo de FPS, com o visual mais simples.", "The most FPS, with the simplest look.");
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
        add(c, "stillTextures", "Texturas paradas", "Still textures", "Água, lava, fogo e portais não se mexem.", "Water, lava, fire and portals do not move.");
        add(c, "noSky", "Sem céu", "No sky", "Sem sol, lua e estrelas. Fica uma cor só.", "No sun, moon or stars. Just one color.");
        add(c, "hideNames", "Sem nomes longe", "No far names", "A mais de 20 blocos. Na dungeon eles ficam.", "Over 20 blocks away. They stay in dungeons.");
        add(c, "plainPlayers", "Jogadores simples", "Plain players", "Os outros sem armadura, capa e enfeites.", "Others without armor, cape or extras.");
        add(c, "hidePlayers", "Esconder jogadores longe", "Hide far players", "A mais de 24 blocos. NPCs continuam.", "More than 24 blocks away. NPCs stay.");
        add(c, "hideDying", "Mobs mortos somem na hora", "Hide dying mobs", "Sem a animação de cair no chão.", "Without the falling animation.");
        add(c, "hideClutter", "Sem enfeites das classes", "Hide class clutter", "Na dungeon: fadas, Soul Weaver, tentáculos e farinha.", "In dungeons: fairies, Soul Weaver, tentacles and bone meal.");
        add(c, "hideEntities", "Esconder enfeites longe", "Hide far decorations", "Itens, quadros e suportes. Tira os raios.", "Items, frames and stands. Removes lightning.");
        add(c, "hideBlocks", "Esconder blocos especiais", "Hide special blocks", "Cabeças, baús e placas a mais de 32 blocos.", "Heads, chests and signs over 32 blocks away.");
        add(c, "noWeather", "Sem chuva", "No rain", "Não desenha chuva nem neve.", "Does not draw rain or snow.");
        add(c, "noGlint", "Sem brilho nos itens", "No item glint", "Tira o brilho roxo de encantamento.", "Removes the purple enchantment glow.");
        add(c, "saveInBackground", "Economizar fora do jogo", "Save in background", "15 FPS enquanto você usa outra janela.", "15 FPS while you use another window.");
    }
}
