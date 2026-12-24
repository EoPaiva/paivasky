# PaivaSky Pack

Mod leve para o Hypixel SkyBlock no Minecraft 26.2 com Fabric: dungeon, combate, mineração, pesca, fazenda, inventário, chat e desempenho
em um arquivo só. Não é afiliado ao Hypixel nem aprovado por ele.

## Instalar

1. Tenha o **Fabric Loader** para o 26.2 (é ele que faz o jogo aceitar mods).
2. Apague as versões antigas do `paivapack` e o `compactchat-1.0.0.jar`, se estiverem na pasta `mods`. As suas escolhas continuam.
3. Coloque o `paivapack-1.7.0.jar` na pasta `mods` e abra o jogo.

O resto já vem dentro do arquivo: Fabric API, Sodium, Lithium, FerriteCore, ImmediatelyFast e BadOptimizations. Nada é baixado.
Se a pasta já tiver algum deles, o Fabric usa o mais novo.

## Usar

- `/ps` ou `/paiva` abre o menu. Cada linha liga e desliga uma função, e o idioma (português ou inglês) também muda ali.
- `/teclas` abre direto nos atalhos.
- `/paineis` abre a tela para arrastar os painéis e escolher o tamanho e o fundo. De fábrica, os painéis não têm fundo.
- Os painéis só aparecem no lugar certo do SkyBlock e somem quando não há o que mostrar.
- Descrição de item que não cabe na tela abre pelo começo. A roda do mouse sobe e desce, Shift e a roda andam para os lados, e Ctrl e a roda
  mudam o tamanho, que fica guardado.
- Na rota de secrets, as setas → e ← do teclado pulam e voltam um secret.

| Tecla | O que faz |
|---|---|
| V | Segure para abrir a roda de atalhos. |
| H | Em cima de um item: preço ao longo do tempo, receita e leilões mais baratos. |
| K | Em cima de um item: guarda ele para comparar. Passe o mouse em outro e veja a diferença. |
| Y | Aperta o último botão que apareceu no chat. Se o botão não for do mod, pede a tecla duas vezes. |
| B | No inventário, em um espaço de cima e depois em um da barra: liga os dois. Shift e um clique troca os itens. B de novo desliga. |
| 1 a 9 | Nos menus de loadout e de pets: escolhe aquele. |
| 1 a 4 | No menu do Spirit Leap: pula para aquele jogador. |
| Tab, em uma placa | Escreve o resultado da conta. |

As teclas de letra mudam em Opções, Controles. Lá também dá para escolher uma tecla para a ultimate e outra para a habilidade da classe na
dungeon; de fábrica elas vêm sem tecla.

| Comando | O que faz |
|---|---|
| `/itens` ou `/preco nome` | A lista de itens do SkyBlock, com preço e receita. |
| `/guardado` | Ender Chest e mochilas em uma tela só, com busca. |
| `/pv nome` | O perfil de um jogador: skills, dungeon, itens, patrimônio e mais. |
| `/lucro` | Quanto a sua mineração rendeu: total, por hora e item a item. |
| `/pl` | A lista do grupo com botões: levar, liberar convites, passar a liderança e expulsar. |
| `/protectitem` ou `/proteger` | O item da mão não é mais jogado no chão nem vendido por engano. |
| `/ceu` ou `/skytime` | Escolhe a hora do céu, só para você. |
| `/escuro 1 a 80` ou `/darkmode` | Escurece o mundo atrás dos painéis. |
| `/lembrar 10m pegar minions` | Um aviso daqui a dez minutos. |
| `/mochila 3 Nome` | Dá nome a uma mochila. |

**Lista de itens:** aparece ao lado do inventário, com páginas e a busca embaixo. Um clique no item abre ele na AH ou no bazar.

**Forge, Elizabeth e minions:** ao abrir a Forge aparecem os melhores lucros, e na Elizabeth o que rende mais por Bit. Para somar quanto a sua
ilha rende por dia, mês e ano, abra cada minion uma vez.

**Party Finder:** quem entra no grupo aparece no chat com armadura, armas, pet, secrets e recordes. Passe o mouse na armadura para ver tudo dela,
e clique no nick para abrir o perfil. O menu do Party Finder também ganha um painel com o grupo.

**Pedidos do grupo:** quando alguém escreve `!warp`, `!pt`, `!coords` e outros, aparece um botão no chat. Você clica ou aperta Y; nada é enviado
sozinho.

**Drops para o grupo:** quando cai algo caro, um botão manda a mensagem no chat do grupo. "Contar sozinho" manda sem você apertar: vem desligado,
e o risco é seu.

**Kuudra:** se a sua caixa não aparecer, o mod mostra o botão "Avisar o grupo" e diz para onde ir.

Alguns dados o mod só aprende depois que você abre a tela uma vez: `/equipment`, `/pets`, a cartela de bingo, o museu, o Ender Chest e as
mochilas, a bolsa de acessórios e o medidor de sorte do slayer. Painéis como o do pet, do Garden e do bestiário leem o Tab do SkyBlock: se faltar
algo, ligue essa parte em `/tab`. O Soulflow embaixo das moedas também precisa estar ligado em `/tablist`.

**Editor de painéis:** ele mostra um grupo por vez (dungeon, mineração, pesca...), com os painéis gerais apagados ao fundo.

**Perfil dos jogadores:** além das páginas do NEU antigo, a tela tem quatro novas:

- **Patrimônio:** o que custaria comprar tudo de novo, por lugar e item a item. Skins e cosméticos ficam fora do total.
- **O que melhorar:** acessórios que faltam, livros e Recombobulators que cabem na armadura, doações baratas ao museu e o que está quase no
  próximo nível.
- **Comparar:** dois jogadores lado a lado.
- **Museu:** o que falta doar, do mais barato ao mais caro.

Quando alguém entra pelo Party Finder, uma linha no chat, só para você, mostra Catacombs, classe, secrets, Magical Power e os itens principais.

Os perfis vêm de um servidor nosso (o código está na pasta `servidor`), e ninguém precisa de chave. Ele descansa depois de 5 minutos sem uso, e
a primeira busca demora um pouco mais. O que o jogador esconde nas opções do SkyBlock aparece como escondido. `/pv exemplo` mostra a tela com um
jogador inventado.

**PC muito fraco:** no menu, abra Desempenho e use "Ligar tudo".

## Funções

São 319, sem contar o "Ligar tudo". As marcadas com * vêm desligadas.

### Atalhos

| Função | O que faz |
|---|---|
| Teclas de comando | Uma tecla manda um comando, só no Hypixel. |
| Comandos curtos | Você digita /g e o jogo envia /warp garden. |
| Roda de atalhos | Segure V, aponte para um atalho e solte. |
| Teclas do loadout | No menu de loadouts, 1, 2, 3... escolhe cada um. |
| Teclas dos pets | No menu de pets, 1 a 9 chamam cada um. |
| Ligar espaços | B em dois espaços liga; shift e clique troca os itens. |

### Chat

| Função | O que faz |
|---|---|
| Chat compacto | Mensagem repetida vira uma só, com [2x]. |
| Coordenadas | Clique para marcar. /coords manda a sua. |
| Pedidos do grupo | Alguém escreve !warp, !pt ou !coords e aparece o botão. |
| Filtro do chat * | Esconde lobby, teleporte e avisos do bazar. |
| Esconder combate * | Dano de habilidade, cura, recarga e autopet. |
| Esconder vendas * | Quem anuncia compra, venda ou mostra item. |
| Esconder bônus do dia * | Sky Mall, Lottery e Dicer. |
| Esconder criaturas comuns * | Na pesca, só as raras continuam no chat. |
| Esconder chat do co-op * | Some com as mensagens do co-op. |
| Esconder o que eu escolher | Some com a mensagem que tiver o texto. |
| Meus avisos | Aviso grande quando o texto aparece no chat. |
| Trocar palavras | Mostra outra palavra no lugar, só para você. |
| Copiar mensagem | Ctrl e clique em uma mensagem do chat. |
| Hora no chat * | Mostra a hora antes de cada mensagem. |
| Contar o drop raro | Os mais raros e os de 5m ou mais: botão ou tecla Y. |
| Contar sozinho * | Manda sem você apertar nada. O risco é seu. |
| Alerta de golpe | Avisa quando a mensagem parece golpe. |
| Perguntas do Great Spook | Mostra a resposta da conta e um botão. |
| Tecla do botão | Y aperta o último botão que veio no chat. |

### Inventário

| Função | O que faz |
|---|---|
| Barra de pesquisa | Destaca o item no baú e no inventário. |
| Achar em outros baús | Diz em qual mochila está o item pesquisado. |
| Preços do SkyCofl | Mediana, volume e o que o item já custou. |
| Itens, receitas e preços | Aperte H sobre um item, ou use /itens. |
| Valor do baú | Soma o preço de tudo o que está ali. |
| Todos os itens ao lado | Em páginas, com a pesquisa logo embaixo. |
| Clique abre AH ou Bazar | Na lista. O botão direito mostra preços e gráfico. |
| O que mais vale no baú * | Uma lista ao lado, do mais caro ao mais barato. |
| Melhores da Forge | Ao abrir a Forge, o que rende mais por hora. |
| Melhores compras com Bits | Na loja da Elizabeth, quantas moedas cada Bit vira. |
| Lucro do minion | No menu dele: por dia, mês e ano, e a ilha toda. |
| Painel dos minions | Na ilha, a soma dos minions que você já abriu. |
| Tempo das habilidades | Mostra no item quanto falta para voltar. |
| Proteger itens | /protectitem: o item da mão não é jogado fora nem vendido. |
| Cor da raridade | Pinta o fundo do item pela raridade. |
| Mesa de experimentos | Lembra a sequência, os números e as cartas. |
| O que vender | Marca o que o bazar vai vender e o que desmontar. |
| Preço do item | Bazar, leilão, NPC e o valor do que foi posto. |
| Detalhes do item | Qualidade de dungeon, contadores e data. |
| Encantamento no máximo | O que já está no maior nível fica dourado. |
| Níveis nos itens | Pet, skill, coleção, minion, livro e bolo. |
| Acessório repetido | Marca os iguais na bolsa e no inventário. |
| Ver dentro da mochila | No /storage, passe o mouse. /mochila 3 Nome. |
| Guarda-roupa | Você vestindo cada conjunto. Teclas 1 a 9. |
| Museu | Diz no item se ainda falta doar. |
| Equipamentos e pet | Abra /equipment e /pets uma vez. |
| Botões no inventário | Até 14 atalhos em volta do inventário. |
| Comparar itens | K em um item; os outros mostram a diferença. |
| Encantamentos que faltam | Na descrição, o que ainda cabe no item. |
| Rolar descrições | Roda: sobe e desce. Shift: para os lados. Ctrl: tamanho. |
| Mouse no lugar | Entre um menu e outro, ele não volta ao meio. |
| Leilão fora do preço | Avisa se está caro ou se você vende barato. |
| Melhor compra das lojas | O que mais rende por Copper, Bits, medalha ou cupom. |
| Conta na placa | Mostra o resultado de 64*12; Tab escreve no lugar. |
| Ordens do bazar | Verde para pegar, dourado se passaram a sua. |
| Meus leilões | Verde vendeu, vermelho venceu, dourado há mais barato. |
| O que falta nos guias | Marca o que falta no guia, nas pedras de poder e no RNG. |
| Harpa | Marca a nota que chegou e a que vem depois. |
| Livros na bigorna | Vermelho se não juntam; verde nos que juntam. |
| Acessórios que faltam | Na bolsa, do poder mágico mais barato ao mais caro. |
| Sacks cheios | Marca no sack o que não cabe mais. |

### Dungeon

| Função | O que faz |
|---|---|
| Rota de secrets | Mostra o caminho, um secret por vez. |
| Todos os secrets da sala | Marca de uma vez os que faltam, com ou sem rota. |
| Chave da dungeon | Contorno e aviso quando a chave está à vista. |
| Mobs com estrela | Contorna os que você vê, e morcegos. |
| Painel da dungeon | Sala, rota, secrets, tempo e mortes. |
| Pontuação | Estimativa ao vivo, com aviso em 270 e 300. |
| Dungeons feitas | Quantas, tempo médio e lucro dos baús. |
| Avisos da dungeon | Chave pega e quem errou o enigma. |
| Tempos | Quanto durou cada parte e o seu recorde. |
| Enigmas | Mostra a resposta dos dez enigmas. |
| Terminais | Marca o próximo clique. Você é quem clica. |
| Aparelhos do andar 7 | Simon Says, setas, alvos e onde ficam os terminais. |
| Rota da Dungeonbreaker | Com ela na mão: o que quebrar, em ordem, e as cargas. |
| Sala do sangue | Onde e quando nasce cada mob do Watcher. |
| Tempo do Fire Freeze | Hora de usar, quando congela e quanto dura. |
| Ajuda nos bosses | Livid certo, Spirit Bear e vida dos guardiões e dragões. |
| Mapa da dungeon | O mapa que você já carrega, no canto da tela. |
| Lucro dos baús | Quanto vale cada baú, já sem o preço dele. |
| Procurar grupo | Marca os grupos em que você pode entrar. |
| Quem está em cada grupo | Pare o mouse em um grupo: Cata, recorde e itens de cada um. |
| Quem entrou no grupo | Recorde, secrets, armas, armadura e pet de quem chegou. |
| Botões no /pl | Levar, liberar convites, passar a liderança e expulsar. |
| Marcos e bênçãos | O marco da run, as bênçãos e quantos terminais faltam. |
| Shadow Assassin | Avisa quando a borda vermelha mostra que ele vai pular. |
| Spring Boots | Avisa quando estão carregadas para subir no chefe. |
| Som do secret | Um toque quando a sala conta mais um secret. |
| Dragões do M7 | Quanto falta para cada dragão nascer. |
| Tempos do andar 7 | Pad, pilar, raio, Goldor, cristais e relíquias. |
| Avisos do andar 7 | Boss parado, seção pronta, portão e cristal na mão. |
| Placar dos terminais | O que falta na seção, seu tempo e quem fez cada parte. |
| Quem já pulou | Quantos do grupo já estão com você, no andar 7. |
| Menu de pulo | Spirit Leap em cartões grandes. Clique ou aperte 1 a 4. |
| Relíquias do M7 | Mostra o caldeirão certo e conta o seu tempo. |
| Secret já clicado | Contorna por 5 segundos o que você abriu. |
| Ragnarock | Quanta força deu e se foi cancelado. |
| Tactical Insertion | Para onde você volta e em quanto tempo. |
| Tiro do mago em linha | Uma linha fina no lugar da nuvem de partículas. |
| Teclas da classe | Escolha nos controles: ultimate e habilidade. |
| Botão do First Draft | Errou o enigma: um clique tira o item do sack. |
| Botões do fim da corrida | Outra corrida e os números desta. |
| Espera entre dungeons | Os 30 segundos até poder entrar em outra. |

### Combate

| Função | O que faz |
|---|---|
| Painel de slayer | Bosses por hora e tempo de cada um. |
| Avisar boss de slayer | Seu boss nasceu: um clique manda o lugar. |
| Ajuda na luta de slayer | Beacon, laser, sintonia, pilar, estaca e gelo. |
| Marcar minibosses | Contorna os minibosses de slayer à vista. |
| Avisos de slayer | Boss chegando, missão perdida e recorde. |
| Chamar o Maddox * | Um botão no chat quando o boss morre. |
| Vida do boss | Barra do boss mais perto, sem a placa. |
| Painel do End | Zealots, olhos e o Protector. |
| Ender Nodes | Contorna os que estão à vista. |
| Tempos da Crimson Isle | Quando cada miniboss volta e o Ashfang. |
| Kuudra | Suprimentos, vida, perigo e veneno. |
| Entregas do Kuudra | Onde pôr cada caixa e para onde jogar a pérola. |
| Caixa que faltou | Um clique avisa o grupo, e diz para onde você vai. |
| Montagem da balista | Quanto falta, quantos montam e o Fresh Tools. |
| Perks do Kuudra | Apaga no menu os que quase ninguém usa. |
| Dojo | Tempos e alvos de cada teste. |
| Diana | Marca os buracos e calcula o próximo. |
| Aviso de sala | Avisa sala limpa e segredos completos. |
| Máscaras e Phoenix | Quando Bonzo, Spirit e Phoenix salvam de novo. |
| Gyrokinetic Wand | O círculo que ela puxa e a recarga. |
| Tempo das Terracottas | Quanto falta para cada uma voltar, no Sadan. |
| Destino do Etherwarp | Mostra o bloco onde você vai parar. |
| Silenciar mobs * | Endermen no End, blazes, lobos e aranhas. |
| Wither Shield | Conta os 5 segundos e avisa no fim. |
| Orbe, totem e sinalizador | Quanto dura o que está valendo para você. |
| Bestiário * | Quanto falta para subir, tirado do Tab. |
| Marcar boss dos outros | Só na sua tela, quando você o vê. |
| Resumo do Protector | Seu dano e sua posição quando ele cai. |
| Critter Safari | O que já veio e o que falta em cada bioma. |
| Arachne | Quanto falta para ela nascer e quanto durou a luta. |
| Fantasmas | Mortes, drops, sequência e lucro na névoa. |
| Peso do dragão | O tipo do dragão, seus olhos e o seu peso no fim. |
| Medidor do slayer | Quantos bosses faltam para o item garantido. |
| Pedidos da Crimson | Os pedidos que faltam e o botão para pegar do sack. |
| Vanquisher | Aviso ao nascer e botão para chamar o grupo. |

### Mineração

| Função | O que faz |
|---|---|
| Comissões | O progresso de cada uma, com barra. |
| Lugar das comissões | Marca aonde ir e onde entregar. |
| Pó | Quanto você tem e quanto ganha por hora. |
| Forja | O que falta, e avisa quando termina. |
| Mapa das Crystal Hollows | Guarda os lugares por onde você passou. |
| Detector de metal | Acha o baú das Mines of Divan. |
| Fetchur e Puzzler | Diz o item e marca o bloco certo. |
| Mineshaft | Frio, calor e os corpos que você já viu. |
| Avisos de mineração | Goblin, portal, habilidade pronta e frio. |
| Combustível da broca | E o que resta da Pickonimbus. |
| Titânio à vista | Avisa e contorna o titânio que nasce perto. |
| Escavação de fósseis | Mostra o melhor lugar para cavar. |
| Baú de tesouro | Mostra para onde olhar para abrir. |
| O que veio dos baús | Soma o que os baús deram na sessão. |
| Wishing Compass | Dois usos e o lugar fica marcado. |
| Peças do robô | Na cidade dos robôs, o que falta juntar. |
| Marcas nas Crystal Hollows | Os lugares já vistos, no mundo. |
| Caminho feito * | Uma linha por onde você andou nas Hollows. |
| Mapa das Dwarven Mines * | Você e os lugares das comissões. |
| Scatha | Quantas vieram, a sequência e a próxima. |
| Custo da montanha | Pó já gasto e o que falta em cada melhoria. |
| Alcance do Pickobulus | O que a explosão pega antes de você jogar. |
| Flowstate | Blocos seguidos, velocidade extra e quando zera. |
| Portal do Mineshaft | Quanto falta para o garantido e a sua média. |
| Lucro da mineração | Por hora e por lugar. Tudo em /lucro. |
| Sky Mall 10x Goblin | Aviso grande só nesse dia. Os outros bônus não avisam. |
| Lucro por ordem de venda * | O preço de quem espera, não o de vender na hora. |
| Prêmios do Nucleus | Quanto rende cada vez no Crystal Nucleus. |
| Mobs das comissões | Contorno nos mobs da sua comissão, só à vista. |
| Ponto de precisão | Destaca o ponto do Precision Mining no bloco. |
| Reis do King Talisman | Quando vem o próximo rei que você não conheceu. |
| Borda gelada | As bordas da tela ficam azuis conforme o frio. |

### Pesca

| Função | O que faz |
|---|---|
| Painel de pesca | Tempo da isca, criaturas e média por hora. |
| Aviso de criatura rara | Lendárias e míticas, com som. |
| Criaturas por perto | Quantas são, e avisa se juntar ou demorar. |
| Chamar o grupo | Fisgou uma rara: um clique manda o lugar. |
| Troféus | Conta os peixes troféu desta sessão. |
| Peixe dourado | Quando pode vir e quando vai embora. |
| Hotspots | O círculo, o bônus e a distância. |
| Avisos de hotspot | Quando acaba ou a boia cai fora dele. |
| Lembrar da Tiki Mask * | Avisa se pescar em um hotspot sem ela. |
| Contar o hotspot | Um clique manda o lugar ao grupo. |
| Garantia dos troféus | Quanto falta para o ouro e o diamante. |
| Filés do troféu | Quantos Magmafish cada peixe rende. |
| Efeitos da pesca | Moby-Duck, sal, bolos, Bobbin' Time e iscas. |
| Chefes do mar | Vida, quando não tomam dano e seu recorde. |
| Alcance do loot | Verde quando você está perto o bastante. |
| Sem cair há | Quantas raras desde o último drop de cada. |
| Equipamento de pesca | Sem isca, armadura, peça da vara ou falhou. |
| Tempo na boia | Em cima dela; verde quando vem o Slugfish. |
| Área do Sulphur Skitter | Mostra o quadrado em volta das esponjas. |
| Tamanho da vitória-régia | Quanto já cresceu, no Lotus Atoll. |
| Novidades da pesca | Descoberta nova, Reindrake e corantes. |
| Mensagens curtas * | No chat, só o nome do que você fisgou. |
| O que vender da lava | Marca em Trades as armas e armaduras comuns. |
| Esconder varas dos outros | Só a sua boia aparece. |

### Fazenda

| Função | O que faz |
|---|---|
| Fábrica de chocolate | Marca a melhor compra e o coelho perdido. |
| Painel de colheita | Quanto rende por hora e a sua direção. |
| Painel do Garden | Visitantes, pragas, Composter e concurso. |
| Avisos do Garden | Praga, visitante e Composter parado. |
| Pedidos dos visitantes | Lista o que eles querem e quanto custa. |
| Trapper | Onde está o animal, e contorna ao ver. |
| Dicas do celeiro | Treasure Hunter e Hungry Hiker. |
| Builder's Wand | Mostra os blocos que ela vai colocar. |
| Mousemat certo | Um traço verde quando você já está na direção. |
| Estufa | Próxima fase, o que já dá para colher e falta de água. |
| Analisador de DNA | Mostra a próxima troca, no menor número de cliques. |
| Achar o Phantomleaf | Calcula onde ele está pelo volume do som. |
| Sprays e discos | Tempo do spray, a praga da sua planta e o disco dela. |
| Lucro das pragas | Quantas você matou e quanto elas renderam por hora. |

### Floresta e caça

| Função | O que faz |
|---|---|
| Progresso da árvore | Quanto falta para cair e quantas toras cada golpe pega. |
| Toras do próximo golpe | Contorno nas toras que o Sweep vai cortar. |
| Sessão na floresta | Árvores e Whispers por hora, e o que caiu de raro. |
| Farol da floresta | Cliques que faltam: E é o botão esquerdo, D o direito. |
| Plantas e colmeias | Lushlilac, Sea Lumies, Ruby Veilshroom e Honeyhive à vista. |
| Enigmas dos templos | As voltas do Forest Temple e a ordem do Desert Temple. |
| Floresta sem barulho | Cala phantoms e o estalo das árvores. |
| Árvores sem pedaços voando | Esconde os pedaços que voam ao cortar. Deixa mais leve. |
| Hora de puxar o laço | A barra do laço no alto da tela. |
| Criaturas à vista | Invisibug, Hideonleaf, Hideonsun e Birries. |
| Shards no chão | Marca o que dá para pegar do chão. |
| Caminho da cápsula | Onde a Critter Capsule vai cair. |
| Sessão de caça | Shards por hora, quanto valem e as fusões. |
| Menus de shards | Nível, o que já dá para subir e quanto falta para o 10. |

### Rift

| Função | O que faz |
|---|---|
| Painel do Rift | Tempo que resta, Motes e Motes por hora. |
| Crux Talisman | Quanto falta de cada Crux para subir o talismã. |
| Efígies de sangue | Marca as que ainda estão de pé no Stillgore Château. |
| Mirrorverse | Os blocos certos dos três caminhos invisíveis. |
| Avisos do Rift | Pouco tempo, Crux tímido, melancia, arena e fase do Bacte. |
| Terminais do Kloon | A resposta de cada linha, a cor e os terminais que faltam. |
| Mobs do Rift à vista | Contorno nos Vermin e Blobbercysts que você já vê. |
| Cavernas vivas | Para onde foi o Living Metal, a cobra e o bloco a quebrar. |
| Hora do Agaricus | Avisa a hora de colher o cogumelo. |
| Wilted Berberis | Mostra qual planta está parada para colher. |
| Tempo do Timite | Últimos segundos antes de cada Timite sumir. |
| Combo do Sun Gecko | O combo e o tempo que resta dele. |
| Corações do Splatter | Marca onde os corações caíram. |
| Cartela de socos | Quem você ainda não socou, com a cartela na mão. |
| Preço em Motes | Quanto o NPC paga, já com o bônus dos hambúrgueres. |
| Orbes de Motes | Contorno no orbe que está à vista. |
| Guia do Rift | Marca no menu o que você ainda não fez. |

### Eventos

| Função | O que faz |
|---|---|
| Eventos * | Dark Auction, concurso do Jacob e culto. |
| Caça aos ovos da Hoppity | Quais ovos já dá para pegar, coelhos novos e chocolate. |
| Mira do Egglocator | Marca onde a trilha de partículas termina. |
| Carnaval | Zumbis por valor, alvo aceso e onde cavar as frutas. |
| Halloween | Baús que aparecem e quando vem o próximo Primal Fear. |
| Oficina do Jerry | Prêmios do gelo, Reindrake, bolo e garrafa de Jyrre. |
| Porco brilhante e bruxas | Prêmios do orbe e o que falta em cada cozido. |

### Pets

| Função | O que faz |
|---|---|
| Marcas no menu de pets | O pet em uso e os seus favoritos. |
| Esconder nomes de pets * | E a linha dos candies na descrição. |
| Painel do pet * | O pet e o XP dele, tirados do Tab. |

### Tela

| Função | O que faz |
|---|---|
| Visualizador de perfil | Use /pv e o nome do jogador. |
| Painel de skill | XP por hora e tempo até o próximo nível. |
| Aviso de eventos * | Um minuto antes da Dark Auction e do Jacob. |
| Cartela de bingo | O que falta. Abra a cartela uma vez. |
| Vida e mana | Duas linhas finas no lugar dos corações. |
| Meus bônus * | Biscoito, poção, bolos e flechas. |
| Veneno de flecha | Quanto resta de Toxic e Twilight, em Meus bônus. |
| Aviso de bônus acabando | Biscoito, bolos e flechas no fim. |
| Aviso de drop raro | O nome e quanto vale, como Warden Heart [+54m]. |
| Sem fogo na tela | Tira o fogo que tapa a visão. |
| Tudo claro | Nenhum lugar escuro, nem de noite nem em caverna. |
| Sem náusea | A tela não gira. |
| Sem cegueira | Tira a névoa preta de cegueira e escuridão. |
| Modo escuro * | Escurece o mundo atrás dos painéis. Força: /escuro 1 a 80. |
| Bloco na mira | Contorno e cor no bloco que você está olhando. |
| Hora do céu * | Escolha com /ceu dia, /ceu noite ou /ceu normal. |
| Sem texturas do Hypixel * | Os itens ficam com o desenho normal do Minecraft. |
| Sem fogo nos mobs | Quem está queimando não fica coberto de fogo. |
| F5 sem a frente | O F5 vai das costas direto para o normal. |
| F5 atravessa parede * | A câmera não gruda em você. Pode ferir a regra do Hypixel. |
| Sem números de dano | Esconde todos os números que saltam ao bater. |
| Dano curto | 1.234.567 vira 1.2M. |
| Só dano crítico * | Esconde o número dos golpes normais. |
| Mobs sem vermelho * | O mob não pisca ao levar dano. |
| Esconder minha armadura * | Você vê a sua skin inteira. |
| Esconder a barra do topo * | A barra de boss do Minecraft, no SkyBlock. |
| Item menor na mão * | O item na mão tapa menos a tela. |
| Drops maiores * | Os itens no chão aparecem maiores. |
| Cabeças maiores * | Nos baús, itens que são cabeças crescem. |
| Estrelas mestre em vermelho * | Como eram antes, no nome do item. |
| Lava com cara de água * | Só a aparência. Ela continua queimando. |
| Tempos soltos | Cubo do Ubik e queijo do Rat. |
| Moedas da sessão * | Quanto a bolsa mudou, no total e por hora. |
| Servidor * | TPS, ping, FPS e se ele travou. |
| Nome do lugar | Aparece ao chegar em uma área nova. |
| Bordas com pouca vida | Ficam vermelhas abaixo de 30%. |
| Fairy Souls * | As mais perto que faltam nesta ilha, e quantas você já tem. |
| Soulflow no placar | Embaixo das moedas. Ligue o Soulflow no /tablist. |
| Tab limpo | A lista do Tab em colunas, com a letra do mod. |
| Entrou e saiu | Mostra o que entra e sai do inventário e dos sacks. |
| Meus números * | Speed, Ferocity e as pilhas da armadura. |
| Servidor fechando | Avisa quando o servidor vai reiniciar. |
| Expulso do SkyBlock | Avisa quando dá para entrar de novo. |
| Lembretes | /lembrar 10m pegar minions |

### Desempenho

| Função | O que faz |
|---|---|
| Vídeo leve * | Ajusta as opções de vídeo. Desligar devolve. |
| Vídeo no mínimo * | 4 chunks e nenhum efeito. Desligar devolve. |
| Mundo em 70% * | Resolução menor só no mundo. Os menus seguem nítidos. |
| Mundo em 50% * | Fica borrado, e é o que mais ajuda placa de vídeo fraca. |
| Nada atrás da parede | Não desenha quem você não pode ver. |
| Suportes parados | O jogo não gasta tempo com os que não se mexem. |
| Menos partículas * | Tira fumaça, críticos e blocos quebrando. |
| Nenhuma partícula * | Tira todas, até as que marcam algo no jogo. |
| Esconder a Jerry Rune | Tira os ovos de aldeão que ela espalha. |
| Sem efeitos do cenário * | Fumaça de tocha, gotas e som de água e lava. |
| Texturas paradas * | Água, lava, fogo e portais não se mexem. |
| Sem céu * | Sem sol, lua e estrelas. Fica uma cor só. |
| Sem nomes longe * | A mais de 20 blocos. Na dungeon eles ficam. |
| Jogadores simples * | Os outros sem armadura, capa e enfeites. |
| Esconder jogadores longe * | A mais de 24 blocos. NPCs continuam. |
| Mobs mortos somem na hora | Sem a animação de cair no chão. |
| Sem enfeites das classes | Na dungeon: fadas, Soul Weaver, tentáculos e farinha. |
| Esconder enfeites longe * | Itens, quadros e suportes. Tira os raios. |
| Esconder blocos especiais * | Cabeças, baús e placas a mais de 32 blocos. |
| Sem chuva * | Não desenha chuva nem neve. |
| Sem brilho nos itens * | Tira o brilho roxo de encantamento. |
| Economizar fora do jogo * | 15 FPS enquanto você usa outra janela. |

## Regras do Hypixel: leia antes de usar

Nenhum mod é garantido pelo Hypixel; quem usa assume o risco. Este não joga, não mira e não clica sozinho, não altera o que vai para o
servidor, e cada aperto ou clique manda uma ação só. Há uma exceção, que vem desligada: "Contar sozinho" escreve no chat do grupo sem você apertar
nada. "Proteger itens" segura só o seu próprio engano: o aperto de largar ou o clique de vender aquele item não acontece.

Algumas funções tocam em itens que as regras citam como não permitidos. Para correr menos risco, desligue-as no menu:

| Função | O que as regras citam |
|---|---|
| Rota de secrets, Enigmas e Aparelhos do andar 7 | Ver através de blocos: a marca aparece atrás da parede. |
| Lugar das comissões, Detector de metal, Fetchur e Puzzler, Mineshaft, Wishing Compass e Marcas nas Crystal Hollows | Ver através de blocos: a marca aparece atrás da parede. |
| Diana, Kuudra (caixas, entregas e pérolas), Relíquias do M7, Dicas do celeiro, Ajuda na luta de slayer (beacon) e Painel do End (Protector) | Ver através de blocos: a marca do lugar aparece atrás da parede. |
| Pesca (hotspots e lugares), Rift, Fairy Souls, Estufa, Floresta, Arachne e Dragões do M7 | Ver através de blocos: a marca do lugar aparece atrás da parede. |
| Mapas das Crystal Hollows, das Dwarven Mines e da dungeon | Minimapa. |
| F5 atravessa parede (vem desligada) | Câmera mudada. |
| Marcar boss dos outros | Distância: a marca mostra quantos metros faltam até o boss. |

O contorno de mobs, corpos e bosses só aparece quando você está vendo: atrás da parede, não.

Para preços e a lista de itens, o mod busca listas públicas em `api.hypixel.net` e `lb.tricked.dev`. Ao abrir a página de um item, ou parar o
mouse em cima dele, ele pergunta o histórico ao SkyCofl (`sky.coflnet.com`). Vai o código do item e, nos itens únicos, o número de identificação
daquele item, para achar a última venda. O seu nome e o seu inventário não vão. Dá para desligar no menu, em Inventário.

O nome de quem você procura no `/pv` e o de quem entra no seu grupo vão para o nosso servidor de perfis (`paivasky.vercel.app`), que guarda a
resposta na memória por alguns minutos e nada em disco. Para não buscar quem entra no grupo, desligue "Quem entrou no grupo". Para não buscar
ninguém, feche o jogo e ponha `"profileServer": "off"` em `config/paivapack/opcoes.json`.

Se outro mod já tiver calculadora na placa ou rolagem de descrição, desligue uma das duas para não aparecer em dobro.

## O que ficou de fora, e por quê

| Função de outros mods | Motivo |
|---|---|
| Clicar com o botão do meio em menus e terminais; impedir reroll ou colocar orbe | Muda ou bloqueia o clique que vai para o servidor. |
| Refazer o grupo, entrar, confirmar denúncia ou renovar passe sozinho; comandos automáticos no chat do grupo | O jogo agiria sem você. |
| Alinhamento do Dojo e pérolas da Matriarch com compensação de ping | Precisa mandar pacotes extras. |
| Legion e Dolphin | Mede a distância de outros jogadores. |
| Relíquias da Spider's Den, Enigma Souls, rotas de corrida e percursos do Gunther | Não achei uma lista com licença que permita incluir. |
| Ajudas que dependem do desenho exato das cabeças, como as pérolas da Matriarch e parte da caça | Mesmo motivo. |
| Partículas, capas e armaduras especiais do SBE | Dependiam do servidor do SBE. |
| Lançar a vara, puxar o peixe e mandar mensagens de pesca sozinho | O jogo agiria sem você. |
| Contador de shards com importação, ficha de caça, Starlyn, cor da água e da lava por skin, chapéus | Pouco uso para o peso que teriam. |
| Autoclicker, abrir terminais sozinho, Etherwarp com o botão esquerdo | O mod clicaria por você. |
| Contorno de mobs através da parede | Mostra o que você não deveria ver. |
| Alavancas e botões com área de clique maior | Muda o que você consegue clicar. |
| Ilhas Infinite e Sand | São mapas para jogar sozinho, sem ligação com o Hypixel. |

## Mods incluídos

Vão sem nenhuma alteração, cada um com a sua licença: Fabric API (Apache-2.0), Sodium (PolyForm Shield 1.0.0), Lithium (LGPL-3.0),
FerriteCore (MIT), ImmediatelyFast (LGPL-3.0) e BadOptimizations. Todos estão no Modrinth.

## Licença e créditos

O PaivaSky Pack usa a licença GPL-3.0 (arquivo `LICENSE`). Quem repassar o `.jar` precisa repassar também o código, que vai em
`paivapack-1.7.0-sources.jar`.

- **Rotas de secrets, salas e lugares dos secrets:** projeto [SecretRoutes](https://github.com/yourboykyle/SecretRoutes) (GPL-3.0), de yourboykyle,
  wyannnnn, Itplays e FlameOfWar, com a lista de secrets de Quantizr. Convertidos para um arquivo menor.
- **[Skyblocker](https://github.com/SkyblockerMod/Skyblocker) (LGPL-3.0):** lista de criaturas marinhas, dados dos enigmas e aparelhos da dungeon,
  formas dos fósseis, conta da Wishing Compass, dicas do celeiro, fábrica de chocolate, farol e machados da floresta, caminhos da Mirrorverse
  (de TylertheTurtled) e textos do chat e dos combates.
- **[SkyHanni](https://github.com/hannibal002/SkyHanni) (LGPL-2.1):** contas da pá e da seta da Diana, do DNA, das frutas do carnaval, da
  Arachne e do peso do dragão, e textos de slayer, Crimson Isle, Garden, Rift, menus e eventos.
- **[NotEnoughUpdates](https://github.com/NotEnoughUpdates/NotEnoughUpdates) (LGPL-3.0):** páginas do visualizador de perfil e a fórmula do peso
  de Senither. **NotEnoughUpdates-REPO (MIT):** encantamentos, atributos, acessórios, custos do Heart of the Mountain, medidor de slayer e
  lugares das Fairy Souls, e as tabelas do servidor de perfis.
- **[Riccio Fishing Utils](https://github.com/Ricciow/RiccioFishingUtils-Modern) (GPL-3.0) e feesh (Apache-2.0):** funções e textos de pesca.
- **[NoammAddons](https://github.com/Noamm9/NoammAddons) (GPL-3.0):** mapa da dungeon, tempos do andar 7 e do Watcher, falas dos bosses e lugares
  das relíquias, dos cristais e das lanternas.
- **[Odin](https://github.com/odtheking/Odin) (BSD-3-Clause):** lugares e regras do Kuudra, textos da dungeon e ideias de desempenho. O texto da
  licença vai dentro do `.jar`.
- **Minion_Calculator, de Herodirk (GPL-3.0):** os números de cada minion.
- **CritterMod (MIT):** lista de criaturas do Safari. **Divine-Golem (MIT) e GanKura (LGPL-3.0):** textos do End.
- **[SkyCofl](https://sky.coflnet.com):** histórico de preços. **Hypixel:** bazar e lista de itens.
- **Fonte Inter** (SIL Open Font License 1.1), de The Inter Project Authors. O texto da licença vai dentro do `.jar`.
- O texto das licenças MIT vai dentro do `.jar`, em `META-INF/licencas/Dados-MIT.txt`.
- **Ideias de função, sem código copiado:** SkyblockExtras, SkyBlock Overhaul, Adrift, Enhanced Storage e outros mods do Modrinth.
