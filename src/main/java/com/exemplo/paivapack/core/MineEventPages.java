package com.exemplo.paivapack.core;

import static com.exemplo.paivapack.core.Words.t;

import com.exemplo.paivapack.core.MineEvents.Event;
import com.exemplo.paivapack.core.MineEvents.Kind;
import java.util.List;

/** O guia de cada evento das minas. Os números são da wiki do Hypixel SkyBlock, vistos em dezembro de 2026. */
public final class MineEventPages {
    /**
     * @param kind nulo para o clima e o culto, que têm relógio próprio
     * @param facts pares de nome e valor @param rewards pares de condição e prêmio
     * @param places as áreas onde acontece @param where o que dizer sobre o lugar, ou vazio @param person quem procurar, ou vazio
     */
    public record Page(String id, Kind kind, String name, String about, List<String[]> facts, List<String> steps, List<String[]> rewards, List<String> tips,
            List<String> places, String where, String person) { }

    private MineEventPages() { }

    private static String[] p(String a, String b) { return new String[] {a, b}; }

    public static List<Page> all() {
        String length = t("Dura", "Lasts");
        String yours = t("Sua parte", "Your part");
        String everyone = t("Meta de todos", "Everyone's goal");
        String royal = t("A reforja Royal aumenta o pó dos eventos.", "The Royal reforge raises event powder.");
        String anywhere = t("Na ilha inteira. Também acontece nas Crystal Hollows.", "The whole island. It also happens in the Crystal Hollows.");
        return List.of(
                new Page("raid", Kind.RAID, "Goblin Raid",
                        t("Ondas de goblins em uma área. Todos juntos correm contra o relógio para bater a meta.", "Waves of goblins in one area. Everyone races the clock to reach the goal."),
                        List.of(p(length, "5 min"), p(yours, "25 goblins"), p(everyone, t("500 a 1.000", "500 to 1,000"))),
                        List.of(t("Clique no aviso do chat ou fale com o Old Man Garry: ele leva você até lá.", "Click the chat notice or talk to Old Man Garry: he takes you there."),
                                t("Mate 25 ou mais. É isso que separa o prêmio bom do pequeno.", "Kill 25 or more. That is what separates the good reward from the small one."),
                                t("Acerte cada Superprotectron pelo menos uma vez: vale 10 e conta para todos que bateram nele.", "Hit each Superprotectron at least once: it is worth 10 and counts for everyone who hit it.")),
                        List.of(p(t("25 seus e meta batida", "25 yours, goal reached"), t("20.000 de pó, mais 100 por goblin e 2 itens", "20,000 powder, plus 100 per goblin and 2 items")),
                                p(t("25 seus, sem a meta", "25 yours, goal missed"), t("10.000 de pó, mais 50 por goblin e 1 item", "10,000 powder, plus 50 per goblin and 1 item")),
                                p(t("Menos de 25, com a meta", "Under 25, goal reached"), t("2.000 de pó, mais 50 por goblin", "2,000 powder, plus 50 per goblin")),
                                p(t("Menos de 25, sem a meta", "Under 25, goal missed"), t("50 de pó por goblin", "50 powder per goblin"))),
                        List.of(t("Perto de um Superprotectron os outros goblins quase não tomam dano: comece por ele.", "Near a Superprotectron the other goblins take almost no damage: start with it."),
                                t("O Murderlover bate forte. Com pouca vida, fique longe dele.", "Murderlover hits hard. With low health, keep away from it."),
                                t("Goblin comum não conta para a meta, só os do evento.", "Regular goblins do not count for the goal, only the event ones."), royal),
                        List.of("The Forge"), t("O jogo sorteia a área e avisa na hora. A wiki cita a Forge.", "The game picks the area and tells you. The wiki mentions The Forge."), ""),
                new Page("raffle", Kind.RAFFLE, "Raffle",
                        t("Bilhetes caem pelo chão da área. Leve à Raffle Box para concorrer ao prêmio triplo.", "Tickets drop on the ground. Bring them to the Raffle Box for a chance at triple rewards."),
                        List.of(p(length, "3 min"), p(yours, t("10 bilhetes", "10 tickets")), p(t("Precisa de", "Needs"), t("10 jogadores", "10 players"))),
                        List.of(t("Pegue os bilhetes do chão. O mod contorna os que você está vendo.", "Pick up the tickets. The mod outlines the ones you can see."),
                                t("Entregue pelo menos 10 na Raffle Box antes do fim: com menos, não há prêmio.", "Hand in at least 10 at the Raffle Box in time: with fewer there is no reward."),
                                t("Continue entregando. Três pessoas são sorteadas e cada bilhete aumenta a sua chance.", "Keep handing in. Three people are drawn and every ticket raises your chance.")),
                        List.of(p(t("Sorteado", "Drawn"), t("30.000 de pó, mais 75 por bilhete e 2 itens", "30,000 powder, plus 75 per ticket and 2 items")),
                                p(t("Participou com 10", "Joined with 10"), t("10.000 de pó, mais 25 por bilhete e 1 item", "10,000 powder, plus 25 per ticket and 1 item"))),
                        List.of(t("Velocidade decide: Black Cat e uma armadura rápida.", "Speed decides it: Black Cat and fast armor."),
                                t("Na Far Reserve, alguns bilhetes caem na Rampart's Quarry e nas Upper Mines.", "In the Far Reserve, some tickets land in Rampart's Quarry and Upper Mines."),
                                t("Bilhete que sobrou de outro evento não vale.", "Tickets left from another event do not count."), royal),
                        List.of("Royal Palace", "Divan's Gateway", "Far Reserve"), "", ""),
                new Page("gourmand", Kind.GOURMAND, "Mithril Gourmand",
                        t("O Don Expresso quer Tasty Mithril, que só cai na área sorteada.", "Don Expresso wants Tasty Mithril, which only drops in the chosen area."),
                        List.of(p(length, "10 min"), p(yours, "10 Tasty Mithril"), p(everyone, t("100 a 200", "100 to 200"))),
                        List.of(t("Vá até a área sorteada. Ela aparece no chat, no placar e na linha do mod.", "Go to the chosen area. It shows in chat, on the scoreboard and on the mod's line."),
                                t("Minere mithril ali: cada bloco tem 30% de chance de soltar um Tasty Mithril.", "Mine mithril there: each block has a 30% chance to drop a Tasty Mithril."),
                                t("Entregue ao Don Expresso no último minuto, com 10 ou mais. /tptodonexpresso leva até ele.", "Hand them to Don Expresso in the last minute, with 10 or more. /tptodonexpresso takes you to him.")),
                        List.of(p(t("10 seus e meta batida", "10 yours, goal reached"), t("20.000 de pó, mais 100 por peça e 2 itens", "20,000 powder, plus 100 per piece and 2 items")),
                                p(t("10 seus, sem a meta", "10 yours, goal missed"), t("9.500 de pó, mais 50 por peça e 1 item", "9,500 powder, plus 50 per piece and 1 item")),
                                p(t("Menos de 10, com a meta", "Under 10, goal reached"), t("200 de pó, mais 50 por peça", "200 powder, plus 50 per piece")),
                                p(t("Menos de 10, sem a meta", "Under 10, goal missed"), t("50 de pó por peça", "50 powder per piece"))),
                        List.of(t("Quando a meta é batida, sobra só 1 minuto. O mod avisa se você ainda tem peças.", "Once the goal is reached only 1 minute is left. The mod tells you if you still hold pieces."),
                                t("Não há limite: quanto mais você entrega, mais pó.", "There is no cap: the more you hand in, the more powder."),
                                t("Peça de outro evento é jogada fora sem contar.", "Pieces from another event are thrown away without counting."), royal),
                        List.of(), t("O Don Expresso fica na Dwarven Village. A área de minerar muda a cada vez.", "Don Expresso is in the Dwarven Village. The mining area changes every time."), "Don Expresso"),
                new Page("powder", Kind.POWDER, "2x Powder",
                        t("Todo pó vale o dobro enquanto durar.", "All powder is doubled while it lasts."),
                        List.of(p(length, "15 min"), p(t("Vale para", "Applies to"), "Mithril, Gemstone, Glacite")),
                        List.of(t("Entregue agora as comissões prontas: o pó delas também dobra.", "Hand in finished commissions now: their powder doubles too."),
                                t("Se ainda não fez hoje, fale com o Fetchur e o Puzzler: o pó deles também dobra.", "If you have not today, see Fetchur and the Puzzler: their powder doubles too."),
                                t("Depois, minere mithril ou abra baús nas Crystal Hollows até acabar.", "Then mine mithril or open Crystal Hollows chests until it ends.")),
                        List.of(),
                        List.of(t("A mensagem mostra o valor normal, mas você recebe o dobro.", "The message shows the usual amount, but you get double."),
                                t("Junto com uma Fallen Star, o bônus da estrela também dobra.", "Together with a Fallen Star, the star's bonus doubles too.")),
                        List.of(), anywhere, ""),
                new Page("together", Kind.TOGETHER, "Better Together",
                        t("Cada jogador na mesma área que você aumenta a sua mineração.", "Every player in the same area as you raises your mining."),
                        List.of(p(length, t("cerca de 18 min", "about 18 min")), p(t("Por jogador", "Per player"), "+250 Speed, +20 Fortune"), p(t("Conta até", "Counts up to"), t("5 jogadores", "5 players"))),
                        List.of(t("Vá minerar onde houver mais gente: a área é a que aparece no placar.", "Mine where people are: the area is the one on the scoreboard."),
                                t("Com 5 jogadores, o bônus chega ao máximo.", "With 5 players the bonus is at its maximum.")),
                        List.of(), List.of(t("Chame o grupo para a mesma área em vez de se espalhar.", "Call the party to the same area instead of spreading out.")),
                        List.of(), anywhere, ""),
                new Page("star", Kind.STAR, "Fallen Star",
                        t("Uma estrela cai em uma das áreas. Perto dela, cada bloco rende mais e nascem Star Sentries.", "A star falls in one of the areas. Near it every block gives more and Star Sentries spawn."),
                        List.of(p(length, "5 min 40 s"), p(t("Bônus", "Bonus"), t("+2 por bloco, no minério e no pó", "+2 per block, ore and powder"))),
                        List.of(t("Vá até a área que o chat diz. O mod marca o lugar.", "Go to the area the chat names. The mod marks it."),
                                t("Minere mithril ou titânio perto da estrela.", "Mine mithril or titanium near the star."),
                                t("Com a comissão Star Sentry Puncher, bata nas sentinelas ali.", "With the Star Sentry Puncher commission, hit the sentries there.")),
                        List.of(), List.of(t("Refined Mineral e os drops do Compact triplicam ali.", "Refined Mineral and Compact drops are tripled there."),
                                t("Os +2 não crescem com Mining Fortune: vale para qualquer picareta.", "The +2 does not grow with Mining Fortune: any pickaxe benefits.")),
                        List.of("Royal Mines", "Far Reserve", "Goblin Burrows", "Upper Mines", "Rampart's Quarry", "Great Ice Wall", "Cliffside Veins"), "", ""),
                new Page("ghast", Kind.GHAST, "Powder Ghast",
                        t("Um Ghast voa por uma das áreas e solta pó a cada flecha que acerta.", "A Ghast flies over one of the areas and drops powder for each arrow that hits."),
                        List.of(p(t("Vai embora", "Leaves"), t("1 min sem ser acertado", "1 min without a hit")), p(t("Por acerto", "Per hit"), t("100 a 250 de pó", "100 to 250 powder")), p(t("Ao todo", "In total"), t("cerca de 17.500", "about 17,500"))),
                        List.of(t("Vá até a área que o chat diz, com um arco.", "Go to the area the chat names, with a bow."),
                                t("Só flecha acerta: espada e magia não fazem nada.", "Only arrows hit: swords and magic do nothing."),
                                t("Atire rápido. Cada acerto rende pó e segura ele ali.", "Shoot fast. Every hit gives powder and keeps it there.")),
                        List.of(), List.of(t("Spirit Boots ou Tarantula Boots ajudam a ficar perto dele.", "Spirit Boots or Tarantula Boots help you stay close."),
                                t("Nasce quando alguém quebra mithril: 0,02% por bloco, com 10 minutos de espera.", "It appears when anyone breaks mithril: 0.02% per block, with a 10 minute wait.")),
                        List.of("Divan's Gateway", "Rampart's Quarry", "Cliffside Veins", "Forge Basin"), "", ""),
                new Page("weather", null, t("Clima das minas", "Mines weather"),
                        t("Aos 35 minutos de cada hora começa um bônus de 20 minutos. Um a cada três é o forte.", "At minute 35 of every hour a 20 minute bonus starts. One in three is the strong one."),
                        List.of(p("Breeze", "+100 Speed, +25 Fortune"), p("Mist", t("+250 Speed, +50 Fortune, 10% mais pó", "+250 Speed, +50 Fortune, 10% more powder"))),
                        List.of(t("Guarde o Mist para juntar pó: ele vem a cada 3 horas.", "Save the Mist for powder: it comes every 3 hours."),
                                t("Os dois também dão Fishing Speed: 25 no Breeze e 50 no Mist.", "Both also give Fishing Speed: 25 on Breeze and 50 on Mist.")),
                        List.of(), List.of(t("O Blizzard in a Bottle Mixin aumenta todos os bônus do clima.", "The Blizzard in a Bottle Mixin raises every weather bonus."),
                                t("A hora é a mesma em todos os servidores.", "The time is the same on every server.")),
                        List.of(), t("Na ilha inteira.", "The whole island."), ""),
                new Page("cult", null, "Cult of the Fallen Star",
                        t("Uma reunião escondida que dá 200 de Starfall para quem vai de capacete.", "A hidden meeting that gives 200 Starfall to those wearing the helmet."),
                        List.of(p(length, "5 min"), p(t("Dias", "Days"), "7, 14, 21, 28"), p(t("Hora do jogo", "Game time"), t("0h às 6h", "12am to 6am"))),
                        List.of(t("Entre pela caverna em -26 198 40, no alto das Cliffside Veins.", "Enter through the cave at -26 198 40, up in the Cliffside Veins."),
                                t("Na primeira vez, fale com um deles e aceite: você ganha o Fallen Star Helmet.", "The first time, talk to one of them and accept: you get the Fallen Star Helmet."),
                                t("Nas próximas, vá com o capacete e fale de novo: 200 de Starfall.", "Next times, wear the helmet and talk again: 200 Starfall.")),
                        List.of(), List.of(t("Dá para subir pelo canal de lava das Lava Springs, sem pérola.", "You can climb the lava channel in the Lava Springs, no pearls needed."),
                                t("Depois de 3 reuniões, um Powder Pie rende o contato do Abiphone.", "After 3 meetings, a Powder Pie earns the Abiphone contact.")),
                        List.of(), t("Uma caverna escondida nas Cliffside Veins.", "A hidden cave in the Cliffside Veins."), "Star Cult"));
    }

    /** O que fazer agora neste evento, em uma linha curta. @param held quantos bilhetes ou peças estão com o jogador @param mine o que o placar já conta, ou negativo */
    public static String now(Event e, int held, int mine, boolean deliver) {
        int need = e.kind().need;
        return switch (e.kind()) {
            case RAID -> mine >= need ? t("Prêmio bom garantido, siga batendo", "Good reward secured, keep going") : t("Mate 25 ou mais", "Kill 25 or more");
            case RAFFLE -> deliver ? t("Leve os bilhetes à caixa agora", "Bring the tickets to the box now")
                    : held >= need && mine < need ? t("Já dá para entregar", "Enough to hand in") : mine >= need ? t("Prêmio garantido, junte mais", "Reward secured, get more") : t("Junte e entregue 10 ou mais", "Collect and hand in 10 or more");
            case GOURMAND -> deliver ? t("Leve tudo ao Don Expresso agora", "Bring it all to Don Expresso now")
                    : held + Math.max(0, mine) < need ? t("Minere mithril ali: junte 10", "Mine mithril there: get 10") : t("Junte mais e entregue no fim", "Get more and hand in at the end");
            case POWDER -> t("Entregue as comissões prontas", "Hand in finished commissions");
            case TOGETHER -> t("Minere perto de mais 5 pessoas", "Mine near 5 more people");
            case STAR -> t("+2 por bloco perto da estrela", "+2 per block near the star");
            case GHAST -> t("Só flecha acerta", "Only arrows hit");
        };
    }
}
