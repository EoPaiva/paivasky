# PaivaSky Pack

Mod leve para o Hypixel SkyBlock no Minecraft 26.2 com Fabric: dungeon, combate, mineração, pesca, fazenda, inventário, chat e desempenho
em um arquivo só. Não é afiliado ao Hypixel nem aprovado por ele.

## Instalar

1. Tenha o **Fabric Loader** para o 26.2 (é ele que faz o jogo aceitar mods).
2. Apague as versões antigas do `paivapack` e o `compactchat-1.0.0.jar`, se estiverem na pasta `mods`. As suas escolhas continuam.
3. Coloque o `paivapack-0.3.19-alpha.jar` na pasta `mods` e abra o jogo.

O resto já vem dentro do arquivo: Fabric API, Sodium, Lithium, FerriteCore, ImmediatelyFast e BadOptimizations. Nada é baixado.
Se a pasta já tiver algum deles, o Fabric usa o mais novo.

## Usar

- `/ps` ou `/paiva` abre o menu. Cada linha liga e desliga uma função, e o idioma (português ou inglês) também muda ali.
- No alto do menu, "Desligar tudo" apaga o mod inteiro para você montar do seu jeito. "Voltar como estava" religa o que você tinha antes.
- `/teclas` abre direto nos atalhos.
- `/paineis` abre a tela para arrastar os painéis. Um clique em um painel muda tudo dele: tamanho, letras, título, cores, fundo, cantos,
  linha em volta e quais linhas aparecem. De fábrica, os painéis não têm fundo.
- Em `/paineis`, "Visual do mod" muda as cores do mod inteiro, a sombra das letras, a opacidade e o tamanho de cada parte da tela, e quanto
  tempo os avisos ficam.
- `/marcas` abre "Cores e linhas": tudo o que o mod desenha fora dos painéis, em oito grupos, com uma prévia ao lado. Mobs, portas, rotas, solvers,
  minas, Safari, círculos, avisos no meio da tela, contagens, barras de vida e mana, setas, bordas e os destaques do inventário. Cor, largura,
  opacidade, preenchimento e tamanho da letra, cada um com o seu.
- Os painéis só aparecem no lugar certo do SkyBlock e somem quando não há o que mostrar.
- Descrição de item que não cabe na tela abre pelo começo. A roda do mouse sobe e desce, Shift e a roda andam para os lados quando ela é larga demais, e Ctrl e a roda
  mudam o tamanho, que fica guardado.
- Na rota de secrets, as setas → e ← do teclado pulam e voltam um secret.

| Tecla | O que faz |
|---|---|
| V | Segure para abrir a roda de atalhos. |
| H | Em cima de um item: preço ao longo do tempo, receita e leilões mais baratos. |
| K | Em cima de um item: guarda ele para comparar. Passe o mouse em outro e veja a diferença. |
| Y | Aperta o último botão que apareceu no chat. Se o botão não for do mod, pede a tecla duas vezes. |
| K | Abre os menus do mod: todas as telas em um lugar, com busca. Em cima de um item, no inventário, a K continua comparando. |
| L | Em cima de um item: protege ele de ser jogado fora, vendido ou desmontado. L de novo solta. |
| B | No inventário, em um espaço de cima e depois em um da barra: liga os dois. Shift e um clique troca os itens. B de novo desliga. Duas vezes no mesmo espaço tranca ele. |
| C | Segure para aproximar a imagem. A roda do mouse escolhe quanto. |
| 1 a 9 | Nos menus de loadout e de pets: escolhe aquele. |
| 1 a 4 | No menu do Spirit Leap: pula para aquele jogador. |
| Tab, em uma placa | Escreve o resultado da conta. |

As teclas de letra mudam em Opções, Controles. Lá também dá para escolher uma tecla para a ultimate e outra para a habilidade da classe na
dungeon; de fábrica elas vêm sem tecla.

| Comando | O que faz |
|---|---|
| `/procurar` ou `/market nome` | Procura no Bazar ou na AH com sugestões, nível do pet e estrelas. Um clique só pesquisa. |
| `/itens` ou `/preco nome` | A lista de itens do SkyBlock, com preço e receita. |
| `/guardado` | Ender Chest e mochilas em uma tela só, com busca. |
| `/pv nome` | O perfil de um jogador: skills, dungeon, itens, patrimônio e mais. |
| `/lucro` | Quanto a sua mineração rendeu: total, por hora e item a item. |
| `/marcas` ou `/marks` | Cores e linhas: o visual de tudo o que o mod desenha no mundo e na tela, com prévia. |
| `/esp` | Liga ou desliga de uma vez mobs, morcegos, companheiros, portas e mapa inteiro da dungeon. Leia antes a parte das regras. |
| `/rp` ou `/reparty` | Desfaz o grupo e convida todo mundo de novo, um por um. Só para o líder. |
| `/baus` ou `/chests` | Quanto os baús da dungeon rendem para você em cada andar, por corrida e por hora, e quando vale a Kismet. |
| `/corrida` ou `/run` | O raio-x da sua dungeon: onde perdeu tempo, histórico, salas e quanto falta para o próximo nível. |
| `/runs` ou `/drt` | Todas as suas runs de dungeon e de Kuudra, com baús, lucro e filtros. |
| `/flip` | O flipper do Bazar: o que comprar e revender agora, por lucro por hora. |
| `/upgrade` | Próximo upgrade: o que comprar para dar mais dano ou ter mais vida, com o seu dinheiro. |
| `/replay` | A sua última dungeon de novo, no mapa: por onde cada um andou, quem limpou cada sala e quanto tempo foi perdido em sala já pronta. |
| `/salas` ou `/rooms` | A rota de cada sala da dungeon em 3D, um passo por vez. Arraste para girar. O chão aparece depois da sua primeira visita. |
| `/rota` | Grava como você faz a sala, salva no lugar da rota do mod e copia para um amigo (`gravar`, `salvar`, `copiar`, `colar`, `apagar`) |
| `/fantasma` ou `/ghost` | A sua melhor passagem por esta sala, que corre com você na próxima vez. Também aparece em 3D no `/salas`. `/fantasma apagar` recomeça. |
| `/gente` ou `/people` | Com quem você já fez dungeon, como foi e as suas notas. `/gente Ana joga bem` anota direto. Fica só no seu computador. |
| `/plano` ou `/plan` | Na dungeon: que salas cada um do grupo limpa agora, com um botão para mandar na party. |
| `/morte` ou `/deathrecap` | Como foi a sua última morte na dungeon. |
| `/hoje` ou `/today` | O que falta fazer hoje, com as suas tarefas junto. |
| `/avisarpreco 450m valkyrie` ou `/pricealert` | Avisa quando o item chegar nesse preço. |
| Menu, Dungeon, Estilo de jogo | Blood Rusher, Clear ou Secrets: cada um com a sua página, só com as funções dele. Usar um desliga o outro. |
| `/bloodrush` | Liga e desliga o Blood rusher. |
| `/limpar` ou `/clearmode` | Liga e desliga o modo de só limpar salas, sem secrets. `/limpar primeiro` faz o mesmo, mas os secrets voltam quando as salas de perto estiverem limpas. |
| `/carry` | Seus clientes de carry. `/carry Bia 5 1.2m` anota o nome, quantas e o preço de cada. |
| `/drops` | Cada drop raro que já caiu para você, com valor, lugar, Magic Find e de quanto em quanto tempo ele vem. |
| `/listadrops` | Os 119 drops raros que valem marcar, por lugar: quais você já tem e quais faltam. Marca sozinho e compara com um amigo por um código. |
| `/waypoint` | Menu para salvar coordenadas, com nome. Cada lugar fica marcado na ilha dele até você excluir. |
| `/limparwaypoints` | Tira da tela as marcas que vieram do chat. As que você salvou no `/waypoint` ficam. |
| `/prefeito` ou `/mayor` | Os bônus do prefeito e do ministro, quando ele sai e os votos da próxima eleição. |
| `/extrato` ou `/ledger` | De onde vieram e para onde foram suas moedas: hoje, em 7 dias e em 30 dias. |
| `/novidades` ou `/whatsnew` | O que subiu ou caiu do que você tem desde a última vez que jogou, e o que o Hypixel mudou nos itens. |
| `/pronto` ou `/caniwin` | Se você já dá conta de cada andar da dungeon e de cada slayer. |
| `/proximo` ou `/nextstep` | Os três pontos do seu perfil que mais travam você, com o custo e um botão. |
| `/comparar Nome` ou `/compare` | Você e outro jogador lado a lado, começando pelo dano. |
| `/musica` ou `/music` | Abre a pasta das suas músicas por ilha. |
| `/mes` ou `/month` | O seu mês: horas jogadas em cada dia, moedas, dungeons, recordes e drops raros. Mostra também o mês anterior. |
| `/tempos` ou `/clocks` | Tudo o que você está esperando: forjas, estufa, sprays, ovos, lembretes e os próximos eventos. A forja avisa em qualquer ilha. |
| `/mao` ou `/hand` | O item na mão do seu jeito: tamanho, lugar, giro e golpe, mudando na hora. Na edição Completa, também a distância do F5 e o campo de visão. |
| `/sons` ou `/sounds` | O volume de cada som do jogo, com os últimos que tocaram no alto, e os sons que você troca: flecha, Etherwarp, secret, drop raro e limite de criaturas. Há sons prontos, e o botão "Adicionar áudio" põe os seus arquivos .ogg ou .wav (também dá para arrastar para a tela; até 20 MB, tocam no máximo 30 segundos). Eles ficam só no seu PC. |
| `/f3` | Os ajustes do F3: lado, ordem e cor de cada parte, tamanho, opacidade e fundo, com prévia. |
| `/minas` ou `/mines` | Os eventos das minas: o que fazer, o que rende e onde é, com as minas vistas de cima. Clicar em um lugar traça a linha até ele. |
| `/menus` ou `/telas` | Todas as telas do mod em um lugar: digite e aperte Enter, clique, ou use o número das que você mais abre. A tecla é a K. |
| `/comandos` ou `/cmds` | Os comandos do Hypixel e do PaivaSky por assunto, com busca. Um clique usa; o que pede um nome abre o chat já começado, e o que não tem volta espera o seu Enter. |
| `/viagem` ou `/travel` | Digite o lugar e aperte Enter para viajar. Os números vão para os lugares que você mais usa. |
| `/montar` ou `/craftplan` | O que falta para fabricar um item: desconta o que você já tem, diz onde está e quanto custa o resto. |
| `/tenho 30m` ou `/ihave 30m` | O que mais rende para você nesse tempo, pelo seu histórico. |
| `/metas` ou `/goals` | O que você quer comprar, quanto falta e em quantos dias você chega. |
| `/treinador` ou `/coach` | Por andar, a parte da dungeon em que você mais perde tempo e os pontos que deixa para trás. |
| `/abastecer` ou `/refill` | O que falta de pérola, leap e Superboom, com um botão para pegar cada um dos sacks. |
| `/perolas`, `/leaps`, `/booms` | Pega dos sacks só o que falta para completar. |
| `/treino` ou `/training` | Treina os terminais do F7 com a demora de conexão que você escolher. |
| `/nota texto` ou `/roomnote` | Prende um recado no bloco que você mira na dungeon. Ele volta sempre que a sala aparecer. |
| `/pl` | A lista do grupo com botões: levar, liberar convites, passar a liderança e expulsar. |
| `/protectitem` ou `/proteger` | O item da mão não é mais jogado no chão nem vendido por engano. |
| `/ceu` ou `/skytime` | Escolhe a hora do céu, só para você. |
| `/escuro 1 a 80` ou `/darkmode` | Escurece o mundo atrás dos painéis. |
| `/lembrar 10m pegar minions` | Um aviso daqui a dez minutos. |
| `/mochila 3 Nome` | Dá nome a uma mochila. |
| `/safari` | Troca o modo do Critter Safari. `/safari ajustes`, `/safari historico`, `/safari marcas`, `/safari grupo` e `/safari importar` abrem o resto. |
| `/orcamento` ou `/budget` | Que shard melhorar primeiro nos atributos com as coins que você tem. |
| `/atualizar` | A sua versão, o que saiu de novo e o que o mod faz quando sai uma versão. |
| `/diagnostico` | Copia um resumo do jogo para você colar quando pedir ajuda. Não tem nomes, conversas nem chaves. |
| `/personalizar` ou `/customitem` | A tela de personalizar, igual à do Skyblocker: textura, brilho, cor, corante, enfeite, cabeça e nome. Só você vê. Abre também pelo pincel ao lado do boneco no inventário. |
| `/renomear` ou `/renameitem` | Abre a mesma tela na aba do item. Direto: `/renomear &6Espada &lBoa` com o item na mão. |

**Chat novo:** fechado, é só a letra, sem fundo. Aberto (T), ele tem:

- Abas de party, guild, co-op, privadas e drops, com o número do que você não leu. Na aba da party, o que você escreve já vai para a party; o
  lugar para onde vai aparece ao lado do campo. Ctrl+Tab troca de aba.
- Busca com Ctrl+F.
- Com o mouse em uma mensagem: a hora, copiar, traduzir e responder em privado.
- **Histórico longo:** 10 mil mensagens em vez de 100, e elas ficam quando você troca de servidor. Arraste a barra da direita para voltar rápido.
  F3 + D limpa o chat, como sempre. Ao fechar o jogo, o histórico acaba.
  Os botões das mensagens antigas param de funcionar quando você sai do servidor: o de um servidor não pode mandar comando em outro.
- **Jogo em português:** descrição de item, menus, placar e avisos do SkyBlock aparecem em português, com um dicionário dentro do mod. Nada do que
  está na tela sai do seu computador. O nome de item, boss, lugar e encantamento continua em inglês, porque é assim que se pesquisa. Segure **Alt** para
  ver o texto original. Uma frase que o dicionário ainda não conhece fica inteira em inglês, nunca pela metade. Para as falas de NPC que faltam, há uma
  opção desligada que usa o site MyMemory.
- **Tradutor:** escreva em português e clique em Traduzir (ou Ctrl+T); o texto vira inglês ali mesmo, para você ler antes de mandar. O mesmo botão desfaz.
  Embaixo do campo aparece, em português, o que os outros vão entender. Se a tradução perdeu um "não", uma pergunta, um número ou um item, a linha fica vermelha.
  Em uma mensagem dos outros, clique nela e depois em Traduzir: a tradução aparece logo abaixo. O mod conhece as gírias do SkyBlock (`lf`, `lbin`, `pb`, `leap`...)
  e mantém os nomes do jogo. As frases curtas mais comuns não usam a internet. Nenhum tradutor acerta sempre: na dúvida, escreva frases curtas e completas.
  "Traduzir os outros sozinho", que vem desligada, faz isso na party, na guild, no co-op e nas privadas.
- O canto de cima, à direita, muda o tamanho quando você arrasta. Ctrl e a roda do mouse mudam o tamanho da letra.

Para voltar ao chat do jogo, desligue "Chat novo" no menu, em Chat.

**Zealots:** o contador vale para espada, arco e habilidade. Ele confere o XP de Combat que aparece acima da barra de itens; se essa mensagem
estiver desligada no SkyBlock, ele se guia pelos seus cliques e pode errar por pouco. Ao entrar no End, um aviso mostra a fase do Endstone
Protector, que vem do Tab. Se ela não aparecer, ligue essa parte em `/tab`.

**Lista de itens:** aparece ao lado do inventário, com páginas e a busca embaixo. Um clique no item abre ele na AH ou no bazar.

**Forge, Elizabeth e minions:** ao abrir a Forge aparecem os melhores lucros, e na Elizabeth o que rende mais por Bit. Para somar quanto a sua
ilha rende por dia, mês e ano, abra cada minion uma vez.

**Party Finder:** quem entra no grupo aparece no chat com armadura, armas, pet, secrets e recordes. Passe o mouse na armadura para ver tudo dela,
e clique no nick para abrir o perfil. O menu do Party Finder também ganha um painel com o grupo.

**Pedidos do grupo:** quando alguém escreve `!warp`, `!pt`, `!coords` e outros, o seu jogo cumpre na hora. O que é do líder
(`!warp`, `!pt`, `!allinv`, `!kick`, `!promote`, `!f7`...) só sai se o mod tem certeza de que o líder é você; na dúvida, aparece o botão, e um
`/pl` resolve. Você, como líder, também pode escrever: `/pc !f7`, `/pc !m5`, `/pc !warp`. Saem no máximo oito pedidos em 30 segundos. De quem o mod não viu entrar por convite, `!pt`, `!kick`, `!promote`, `!allinv` e `!inv` só viram
um botão, para um desconhecido não tomar o seu grupo; "Obedecer desconhecidos" tira essa proteção. Se você fechar e abrir o jogo no meio do grupo, os amigos também viram botão até entrarem de novo. Com "Cumprir pedidos sozinho" desligado, tudo volta a ser botão.

**Slayer com o grupo:** quando o seu boss ou o seu miniboss nasce ou morre, o lugar vai sozinho no `/pc`, uma mensagem de cada vez, e
aparece marcado no mundo de quem usa o mod. São quatro opções, em Combate. Uma quinta, "Marcar seu boss e miniboss", marca os seus na sua própria
tela, mesmo sem grupo: a marca acompanha o mob que você vê e some a menos de 10 blocos dele. O miniboss conta como seu quando o servidor avisa que ele nasceu para você. Um que você só
ajudou a matar, acertando um golpe, vai apenas na morte. Sem grupo, o mod não escreve nada; logo depois de abrir o jogo ele ainda não sabe, e tenta uma vez.

**Luta de slayer:** o mod acha o seu boss pela placa com o seu nome e não troca pelo dos outros. Cada boss tem a sua ajuda, que você liga e
desliga em Combate, e o painel "Luta de slayer" junta os tempos:
- **Revenant 5:** o círculo de 7 blocos da explosão e quanto falta para ela.
- **Tarantula:** os Egg Sacs com o tempo de cada um, os Hatchlings que deixam o boss imune e a segunda vida, a Conjoined Brood.
- **Sven:** os filhotes que protegem o boss. No 5, em qual lobo ele entrou, quando está vulnerável e quantas cargas de Bloodfrenzy tem.
- **Voidgloom:** o beacon no ar e no chão com uma linha até ele, as cabeças para olhar, os golpes que faltam no escudo e o tempo do laser.
- **Inferno Demonlord:** qual adaga usar, "bata", "clique direito" ou o nome e a tecla da outra, também no Quazii e no Typhoeus; o pilar e os poços.
- **Bloodfiend:** o verde mais perto na Mania, a hora do gelo e da estaca, a Killer Spring e o Blood Ichor.

Bateu no boss de um amigo, sem ter um seu? A ajuda vale nele também. Fazendo carry, o boss de quem está no seu `/carry` conta como seu sem
precisar bater, com vários clientes ao mesmo tempo ou junto com o seu; quando o carry da pessoa acaba, para de contar. O lobo possuído é uma conta por pistas: leva um instante para ter certeza.

**Próximo slayer:** quando o boss morre, ou a missão falha, o mod liga para o Maddox depois de 2 segundos e o menu dele abre: a missão quem
escolhe é você. Precisa de um Abiphone no inventário com o Maddox nos contatos. Se o Auto-Slayer já começou outra missão, ele não liga.

**Mapa da dungeon:** um clique nele em `/paineis` abre todas as opções: cores de cada tipo de sala, portas, nomes, rostos, aproximação, girar com
você e mais. "Mapa inteiro antes de abrir", que vem desligada, mostra as salas assim que o servidor manda os blocos delas.

**Secrets:** o que você ou um companheiro pega sai da lista na hora: baú aberto, item recolhido, morcego morto, essência levada. A rota some quando
você sai da sala. Baús trancados entram na conta: antes deles, a rota passa pela alavanca, pela caveira ou pela placa que os abre. O lugar do
morcego só aparece quando você está perto dele.

**Rota até a porta:** segue pelos blocos de verdade das salas, com pulos, escadas e desvios. Ela nunca corta uma parede. Onde não dá para ir a
pé, mostra um quadro no chão, de onde dar o Etherwarp, e o bloco em que mirar. Com o Etherwarp na barra, ele também aparece quando poupa uma volta
grande. As salas longe demais ainda não chegaram ao seu jogo: a linha vai até onde ele conhece e continua conforme você anda.

**Blood rusher:** vem desligado. Ligado, troca a rota de secrets pelo caminho mais curto até a porta que leva ao sangue, passando antes pelos mobs
com estrela da sala, na melhor ordem. Quando o sangue abre, a rota de secrets volta.

**Só limpar salas:** vem desligado. Ligado, a rota e as marcas dos secrets somem até o boss. A linha passa pelos mobs com estrela da sala e, com
ela limpa, vai à sala por limpar mais perto em que ninguém do grupo está. Se só sobraram as salas dos outros, leva à mais perto delas; sem nenhuma
ao alcance, à porta trancada. Se falta um mob que você ainda não viu, a linha espera em vez de mandar você sair. Com o Blood rusher também ligado,
primeiro vem o sangue.

**Plano do time:** com o mapa e o lugar de cada um, o mod divide as salas que faltam para ninguém ir na mesma. A sua próxima aparece no mapa com a
linha, as seguintes ficam contornadas de leve, e o painel Dungeon mostra as duas depois dela. A divisão só muda quando uma sala fica pronta, uma porta
abre ou alguém entra ou sai. Sala atrás de porta trancada fica de fora, e sozinho vale a sala mais perto. Quem não tem o mod não vê o plano: use `/plano`
e o botão que manda no chat da party.

**Enigmas:** no Blaze, o da vez fica em verde e o mod sabe se a sala é a de cima ou a do poço pela altura deles. No labirinto de teleportes, cada teleporte é uma pista. A saída aparece em verde com a chance ao lado, e sem porcentagem quando já é
certeza. No quadro de água, a alavanca da vez, o tempo até puxar e a próxima aparecem grandes no meio da tela, com um som na hora certa.
Se a água acabar com alguma porta fechada, o mod faz a conta de novo a partir de como o quadro ficou.

**Conversa automática com NPC:** ligada, o mod escolhe a opção que continua a conversa, meio segundo depois de ela aparecer. Ele deixa com você o que gasta,
troca, dá itens ou teleporta, as perguntas de sim ou não, os números, e o NPC que volta ao começo. Segure Shift, ou abra o chat, para responder você
mesmo. Com ela desligada, a tecla Y responde a primeira opção: o primeiro aperto mostra qual é, o segundo manda.

**Shift arrastando:** no baú, no Ender Chest, nas mochilas e no seu inventário, segure Shift e o clique e passe por cima dos itens: todos vão para o
outro lado. Em lojas e menus do SkyBlock não funciona, para você não comprar nem vender sem querer.

**Drops para o grupo:** quando cai algo caro, um botão manda a mensagem no chat do grupo. "Contar sozinho" manda sem você apertar: vem desligado,
e o risco é seu.

**Rota das minas:** nas Dwarven Mines e nos túneis de gelo, uma linha no chão leva até a comissão mais perto a pé, por escadas e passagens de verdade.
Com uma comissão pronta, leva ao emissário, a não ser que você tenha o Royal Pigeon. Quando um `/warp` encurta bastante o caminho, ele aparece escrito.
A lista de comissões precisa estar ligada no `/tab`.

**Eventos das minas:** Goblin Raid, Raffle, Mithril Gourmand, 2x Powder, Better Together, Fallen Star e Powder Ghast, com o tempo que falta, o lugar, o seu progresso e o
que fazer agora. A linha leva até o evento (ou até o Garry, quando ele encurta) e, no Gourmand, avisa a hora de entregar ao Don Expresso. `/minas` abre os guias.

**Dia do lobby:** há quantos dias do Minecraft (20 minutos cada) o servidor está aberto, o mesmo número do F3. Nas Crystal Hollows o painel também conta
quanto falta para o lobby trancar (dia 19) e fechar (dia 35), e avisa 10 minutos antes. Os dias vêm da
[wiki](https://hypixelskyblock.minecraft.wiki/w/Crystal_Hollows).

**Pets em roda:** vem desligado. Ligado, o menu de pets vira uma roda em volta do mouse, com até 9 por volta. Clique, aperte 1 a 9 ou gire a roda do
mouse para ver os outros. "Menu normal" mostra o menu do Hypixel daquela vez.

**Mais proteção:** "Proteger estrelas" e "Proteger recombobulados" fazem o mesmo que o `/protectitem` com todos os itens assim: não dá para jogar no
chão, vender para NPC nem desmontar. Vender na AH e trocar com um amigo continua normal.

**Preço do leilão:** ao criar um BIN, a placa do preço já abre com 1 moeda a menos que o menor. Digitar outro número troca, e quem confirma é você.
Se o item tem melhorias, o mod procura no SkyCofl o anúncio mais barato com melhorias parecidas e, se não houver, usa o valor do item mais o que há
nele. Um pet só é comparado com os do mesmo nível para cima; sem nenhum à venda, a placa fica vazia. Ao lado ficam os outros preços, como o custo de
fabricar igual. Fechar a placa com Esc também envia o que está escrito nela.

**Painel do grupo:** quem está no grupo, quem lidera, quem foi convidado e quem caiu. Dentro da dungeon ele some, porque lá já existe o outro.

**Andar 7:** as travas de erro (terminal, aparelho e enigma) vêm desligadas e só seguram o clique que é erro com certeza. Também dá para contar ao
grupo, sozinho, o seu Melody, o Simon Says que quebrou, os 270 e 300 pontos e o Mimic. No M7, o mod diz para qual dragão ir pela sua classe, mostra a
vida e a área de cada um e conta como foi depois que ele morre.

**Kuudra:** se a sua caixa não aparecer, o mod mostra o botão "Avisar o grupo" e diz para onde ir.

Alguns dados o mod só aprende depois que você abre a tela uma vez: `/equipment`, `/pets`, a cartela de bingo, o museu, o Ender Chest e as
mochilas, a bolsa de acessórios e o medidor de sorte do slayer. Painéis como o do pet, do Garden e do bestiário leem o Tab do SkyBlock: se faltar
algo, ligue essa parte em `/tab`. O Soulflow embaixo das moedas vem do Tab; se ele não estiver lá, vem do
seu perfil, com um `~` na frente porque o perfil demora alguns minutos a mudar.

**Bolsa de acessórios (`/abag`):** ao lado dela fica a lista do que falta. O clique abre a receita do que se fabrica e a AH do resto; no que se
fabrica e também se vende, o botão direito procura na AH. Em vermelho está o que você ainda não pode usar, com o requisito escrito. Os seus níveis
vêm do mesmo servidor do `/pv`: sem resposta dele, nada fica vermelho.

**Preços do item:** embaixo da descrição aparecem, lado a lado, o preço de agora, a média de 3 dias e o custo de craft. O craft soma peça por peça:
cada uma comprada ou fabricada, o que sair mais barato, e o Bazar é pago oferta por oferta, na quantidade que a receita pede. Um `+` no fim quer dizer
que alguma peça não tem preço. Segure Shift para ver os materiais e os encantamentos que faltam, do mais barato ao mais caro. Os preços se renovam a cada 5 minutos.

Os ícones do Bazar e dos outros menus, os shards, as runas, as poções e os livros também mostram o preço. "Ninguém vendendo agora" quer dizer que o
item pode ser vendido, mas não há nenhum à venda.

**Total à venda:** nas suas ordens do Bazar e em Manage Auctions, uma lista ao lado soma o que você tem à venda, o que já dá para pegar e quanto sobra
sem as taxas.

**Cor dos encantamentos:** arco-íris no nível máximo, dourado a um nível dele, e a cor do jogo no resto.

**Editor de painéis:** ele mostra um grupo por vez (dungeon, mineração, pesca...), com os painéis gerais apagados ao fundo. Os
painéis que você não moveu desviam do placar, do chat e uns dos outros; se a tela for pequena demais para todos, eles diminuem juntos.

**Perfil dos jogadores:** além das páginas do NEU antigo, a tela tem quatro novas:

- **Patrimônio:** o que custaria comprar tudo de novo, por lugar e item a item. Skins e cosméticos ficam fora do total.
- **O que melhorar:** acessórios que faltam, livros e Recombobulators que cabem na armadura, doações baratas ao museu e o que está quase no
  próximo nível.
- **Comparar:** dois jogadores lado a lado.
- **Museu:** o que falta doar, do mais barato ao mais caro.

Quando alguém entra pelo Party Finder, uma linha no chat, só para você, mostra Catacombs, classe, secrets, Accessory Power e os itens principais.

Os perfis vêm de um servidor nosso (o código está na pasta `servidor`), e ninguém precisa de chave. Ele descansa depois de 5 minutos sem uso, e
a primeira busca demora um pouco mais. O que o jogador esconde nas opções do SkyBlock aparece como escondido. `/pv exemplo` mostra a tela com um
jogador inventado.

**Conta na pesquisa:** escreva `10x10=?`, `64*1.2m` ou `10*1=` na barra de pesquisa e o resultado aparece ao lado. Enter copia.

**Fora do jogo (Dynamic FPS):** em outra janela o jogo roda a 15 FPS e toca a 20% do volume; minimizado, a 4 FPS. Os avisos do mod continuam no
volume normal. `/fpsfundo 30` muda o número.

**Auto GG, Autotip e recompensa diária:** os dois primeiros começam desligados, porque mandam mensagem ou comando por você. A recompensa diária só
avisa e mostra o botão com o link; `/recompensa` repete o link.

**Diana:** cada uso da pá mostra os lugares possíveis e uma linha até o mais perto. A tecla Y usa o melhor warp do Hub. O painel soma o lucro por hora e há
quantos mobs não vem um raro, e a resposta da esfinge aparece em um botão.

**`/ir nome`:** uma linha até qualquer NPC. Se ele fica em outra ilha, aparece o botão para ir até lá.

**Busca do Bazar e da AH:** ao clicar em Search, a busca do mod abre no lugar da placa. Os itens aparecem enquanto você digita, com ícone, raridade e preço, mesmo
com erro de digitação, número no lugar do romano ("sharpness 7") ou só as iniciais ("aotd"). Na AH você escolhe o nível do pet e as estrelas, ou escreve
"tiger lvl 100" e "hyperion 5*". Setas e Enter escolhem, Tab pega o primeiro, Esc volta. Com o campo vazio ficam as últimas pesquisas de cada mercado,
com um X para apagar. Nada é comprado: ela só responde a placa. Para voltar à do jogo, desligue "Busca do Bazar e da AH".

**Placas da AH e do Bazar:** quantidades prontas e sugestões de preço.

**Próximo upgrade (`/upgrade`):** diz o que comprar para ficar mais forte e monta um plano com o dinheiro que você tem.
Segure sua arma e clique em **Ler agora**: o mod abre o `/stats`, lê seus atributos, a armadura e o equipamento, e volta para a tela.
Depois abra a bolsa de acessórios, passe por todas as páginas e volte para *Your Bags*, para ele conhecer os acessórios e o seu poder do Maxwell.
Escolha **Dano**, **Magia** ou **Vida** e onde você joga: fora, na dungeon ou no Master Mode. Não precisa de chave do Hypixel.
Ele compara livros de batata, estrelas, gemas, Critical, Growth, Protection, pedras de reforge, Recombobulator, acessórios e os poderes de pedra do Maxwell, e mostra o ganho, o preço e quanto custa cada 1%.
É uma estimativa pelas fórmulas do jogo: os poderes iniciais do Maxwell, bônus de conjunto, habilidades, pets, trocar de armadura e encantamentos de dano em porcentagem ficam de fora.

**Flipper do Bazar (`/flip`):** compara seis jeitos de lucrar (ordem de compra e venda, fabricar, juntar livros, vender para NPC, comprar de loja e subir pets na Kat),
já sem a taxa. A lista vem em lucro por hora, com o dinheiro que você tem, e avisa quando o preço está fora do normal ou quase ninguém compra. Enter abre o
item no Bazar e C copia o preço. No Bazar, 1 a 4 escolhem o botão, Enter confirma, Backspace volta, e a placa já sugere a quantidade e o preço (setas e Enter). Cada
tecla faz um clique só: nada é comprado sozinho. O lucro é uma conta com os preços de agora, e o preço pode mudar antes de vender.

**Aba Kat:** pega o menor preço do pet, soma as moedas e os itens que ela cobra e mostra por quanto ele sai um nível acima, já sem as taxas do leilão. A conta é
para pets no nível 1 e só entram os que tiveram preço nos últimos três dias, porque um leilão sozinho pode pedir qualquer valor.

**Minhas ordens:** o painel mostra as ordens abertas e avisa quando uma completa ou quando alguém passa a sua.

**Histórico de runs (`/runs`):** cada dungeon e cada Kuudra, com os seus secrets, as suas salas, tempo, pontos, baús abertos, custo e lucro. Se um baú seu deu um item
de 1M ou mais, o desenho dele aparece na frente da run; passe o mouse para ver os outros. Dá para filtrar por andar e por dias, ordenar e
procurar um item em todos os baús. O baú aberto no Croesus entra na corrida certa quando o mod viu essa corrida. "Salvar em planilha" cria um arquivo para o
Excel. Se você usava o Dungeon Run Tracker, um botão traz o histórico dele. Tudo fica só no seu computador.

**Leilões:** na lista da AH, um número verde diz quanto o BIN está abaixo do que o item vale e um vermelho diz quanto está acima; sem número, o preço é o normal. Nos
itens que você comprou com o mod ligado, a descrição mostra quanto custou e se vender agora dá lucro, e ao pôr à venda aparece o menor preço para não perder.

**Próximo nível do minion:** no menu dele, quanto custa subir, quanto rende a mais por dia e em quantos dias se paga. Se o nível seguinte só aumenta o espaço, a conta vai até o próximo que rende mais. O nível 12 é comprado e fica de fora.

**Tenho pouco tempo (`/tenho 30m`):** usa só o que você já fez. Para cada andar de dungeon e de Kuudra, vê de quanto em quanto tempo você faz uma, já
com a espera, e quanto os baús deram em média, e mostra quantas cabem no seu tempo. Precisa de pelo menos 3 corridas com baú aberto no mesmo andar, ou 1
hora de mineração. **Preço em horas suas:** a descrição dos itens caros mostra quantas horas do que você mais faz pagam aquele item, com a mesma conta.

**Antes de sair:** o menu do Esc mostra, ao lado dos botões, o que vai ficar parado: item pronto para pegar, forja vazia, Kat sem pet e o que falta
hoje. Um clique na linha leva até lá. O jogo só mostra as forjas nas minas, então o número é o da última vez que você passou por elas.

**Com quem você vai melhor:** em `/gente`, compara o seu tempo e a sua pontuação com e sem cada pessoa, sempre no mesmo andar. Só entra quem tem pelo
menos 3 corridas com você e 3 sem, das últimas 300. É uma média: o resto do grupo também pesa.

**Menu principal e tela de abertura:** a tela que carrega o jogo, o menu principal e as telas do próprio jogo (opções, mundos, servidores e Esc) seguem
o visual do mod, com as ilhas do PaivaSky ao fundo e a mesma letra em tudo. As imagens saem da memória quando você entra em um mundo. Os botões continuam sendo os do jogo, e os que outros mods colocam ali entram na lista. "Entrar no Hypixel" vai direto ao
servidor, e o canto mostra o que já dá para pegar na forja e os próximos eventos. Se o FancyMenu, o Drippy Loading Screen, o RRLS ou o Dark Loading
Screen estiver instalado, ou se outro mod trocar essas telas, o PaivaSky deixa a dele de lado. Cada parte se desliga em Tela.

**O que ainda está em inglês:** o mod traduz as frases que conhece. As que faltam ficam anotadas em um arquivo no seu computador, e `/semtraducao` abre
a pasta dele. Nada é enviado: mande o arquivo para quem faz o mod se quiser ajudar.

**Empréstimos (`/emprestimo`):** depois de uma troca em que só um lado deu alguma coisa, o chat pergunta se foi empréstimo. Se você marcar, o mod lembra
quem está com o quê e há quanto tempo, avisa quando a pessoa entra na sua party e mostra ao lado do menu de troca. Quando o item ou as moedas voltam em
outra troca com ela, sai da lista sozinho; devolver só uma parte das moedas abate da conta. Também dá para anotar à mão: `/emprestimo Bia Hyperion` ou
`/emprestimo devo Leo 5m`. A lista fica no seu computador e não obriga ninguém a devolver: empreste só a quem você confia.

**Quando você joga melhor:** no `/treinador`, mostra a parte do dia em que você faz as dungeons mais rápido e a partir de quantas corridas seguidas o seu
tempo piora. Cada corrida é comparada com a média do próprio andar, e a diferença só aparece a partir de 5%, com 8 corridas de cada lado. **Hora de
parar** avisa uma vez por sessão, quando as 3 últimas corridas ficam 8% ou mais acima das 3 primeiras do mesmo andar.

**Gírias explicadas:** nas mensagens dos outros jogadores, as abreviações como `wts`, `lbin` e `s+` ficam sublinhadas. O mouse em cima mostra o que
querem dizer, na língua do mod.

**Enquanto você esteve fora (`/novidades`):** o mod guarda, a cada cinco minutos, o que você tem no inventário, nos sacks e nas mochilas já abertas, com o preço da hora. Se você volta depois de seis horas ou mais, uma linha no chat diz quanto isso subiu ou caiu, e a tela mostra item por item. Do outro lado ficam as mudanças do próprio Hypixel (atributos, raridade, preço de NPC e itens novos), vistas ao comparar a lista de itens de hoje com a guardada. Tudo fica só no seu computador.

**Hora de comprar:** alguns itens seguem o calendário do SkyBlock. A página do item no `/itens` compara o preço de cada dia dos últimos seis meses com a média do ano do jogo em volta e, quando a diferença se repete, mostra o mês mais barato e quanto falta para ele. Quem não tem época fica sem essa linha. Costuma repetir, mas não é garantido.

**Dá para passar? (`/pronto`):** nas dungeons, a conta usa as suas cinco últimas corridas do andar (ou do anterior): pontuação, tempo e as suas mortes. Nos slayers, abra o menu do slayer uma vez para o mod ler a vida dos bosses e mate um: ele mede o seu dano e calcula quanto levaria o próximo. É uma estimativa.

**Próximo passo (`/proximo`) e Comparar (`/comparar Nome`):** usam a busca de perfis. O primeiro mostra o que ficou para trás do resto do seu perfil; o segundo começa pelo que mais pesa no dano, com porcentagens estimadas.

**Calar lembretes:** quando um aviso do servidor aparece pela terceira vez, com pelo menos um minuto entre elas, o mod oferece `[Calar hoje]`. Ele volta no dia seguinte. Mensagens de jogadores nunca são caladas.

**Música por ilha:** desligada até você ligar. `/musica` abre a pasta `config/paivapack/musica`. Ponha arquivos `.ogg` com o nome da ilha, como `Dwarven Mines.ogg`, ou `padrao.ogg` para todas. Só Ogg Vorbis toca; um `.mp3` com o nome trocado é ignorado.

**Daltonismo:** duas opções em Tela. A primeira troca verde e vermelho por azul e laranja; a segunda ajusta azul e amarelo. As cores que você mesmo escolheu no mod não mudam. A letra da raridade, no canto do item, ajuda onde duas cores ainda ficam próximas.

**Retrospectiva do mês (`/mes`):** um calendário com as horas de cada dia, as moedas, as dungeons por andar com o melhor tempo e os drops mais caros. As horas começam a
contar quando você instala esta versão. Tudo fica só no seu computador.

**Pet na Kat:** quando você deixa um pet com ela, o tempo entra em `/tempos` e no painel "Esperando", e um aviso aparece em qualquer ilha quando ele
fica pronto. A Kat Flower e o Kat Bouquet também contam.

**Importar e exportar:** `/configuracao`, ou o botão no topo do `/ps`, salva tudo em um arquivo e traz de volta, neste ou em outro PC. Dá para arrastar o
arquivo para a tela. Antes de trocar, ela mostra o que muda, e você escolhe se vêm os atalhos, os lugares e as opções que pedem cuidado. Dá para desfazer.
Recordes, histórico, vídeo e quem você procurou ficam de fora.

**Suas opções para um amigo:** `/copiaropcoes` copia um código; seu amigo copia esse código e usa `/colaropcoes`. As opções com risco de ban não vão
junto. `/colaropcoes desfazer` volta como era.

**Itens parados (`/parados`):** o que vale 1M ou mais e está guardado há 7, 14 ou 30 dias sem ir com você nenhuma vez, onde está e quanto cobre da
sua meta de moedas.

**Reserva (`/reserva 50m`):** o mod avisa antes de um BIN que deixaria a sua bolsa abaixo desse valor, e quando ela passa dele. Com uma meta de
moedas, a descrição do item também diz quanto a compra atrasa a meta.

**Recados (`/recado hub: vender pele`):** aparece quando você chega ao lugar. Sem lugar, aparece na próxima vez que você jogar.

**Cuidado aqui:** ao entrar em uma sala ou em um boss onde você já morreu várias vezes, o mod avisa quantas foram e quem mais mata. A lista fica em
`/morte`.

**Desafios do dia (`/desafios`):** metas um pouco acima do que você costuma fazer, tiradas das suas dungeons e do seu extrato: tempo, secrets,
corridas sem morrer e moedas. Cumprir um por dia conta como dia seguido.

**Patrimônio (`/patrimonio`):** quanto você tinha em cada dia, em um gráfico de 7 dias a 1 ano. Conta a bolsa, o banco, o que está com você, os
sacks e as mochilas que o mod já viu.

**Corridas a pé (`/corridas`):** Dungeon Hub, Park, End e Rift já vêm com o caminho pronto no chão. No Park e no End ele é de ida e volta; no
Dungeon Hub, só de ida. O mod também grava cada corrida: quando você faz um tempo, passa a mostrar o seu melhor caminho, o seu fantasma e quanto
você está na frente ou atrás. Na corrida da galinha do Jerry, ninguém publica onde ficam as argolas: o mod aprende cada uma quando você passa e
mostra as próximas na tentativa seguinte, mesmo que você caia no meio.

**Critter Safari (`/safari`):** três modos. **Única** pede uma de cada criatura, **completa** pede o mínimo de cada e **brilhantes** mostra só as
sparklings que o grupo ainda não tem. Os painéis dizem o que falta no bioma, os objetivos, os tempos e a hora de jogar a cápsula. Em
`/safari historico` ficam as partidas, os recordes, o lucro e 85 conquistas. O mod nunca joga cápsula, aceita missão nem convida ninguém sozinho.

Na edição Completa cada criatura ganha um contorno na cor dela e o nome em cima; na Básica, uma caixa. Em `/safari marcas` você escolhe
quais aparecem, as cores, o contorno, a caixa e se o nome é o do PaivaSky, o do Hypixel, os dois ou nenhum. O Litterbug e o Shyworm escondidos
mostram quanto falta para sair. Ver através das paredes (ESP) vem desligado e só existe na Completa: é contra as regras do Hypixel e pode dar ban.

**O que melhorar (`/orcamento`):** diga quanto quer gastar e o objetivo. O mod compara comprar pronto com fundir, desconta os shards que você já tem e
mostra a lista de compras e as fusões na ordem. Abra a Hunting Box e o menu de atributos uma vez para ele conhecer os seus. Ele não compra nem
funde nada.

**Assistente (`/ps ia`):** vem desligado. Responde dúvidas sobre o seu plano de shards e o seu Safari com o serviço de IA que você escolher e a sua
própria chave, que o serviço pode cobrar. As contas são as mesmas do mod. Ele só lê: não compra, não clica e não escreve no chat. O que ele envia
está explicado no fim desta página.

**A tela congelou?** O jogo não faz relatório nesse caso. O PaivaSky anota onde ele ficou preso, no log do launcher e em `logs/paivasky-travou.txt`.
Espere uns 15 segundos antes de fechar o jogo e mande esse arquivo. Ele não guarda chat nem o seu nome. A opção é "Anotar congelamentos", em Desempenho.

**PC muito fraco:** no menu, abra Desempenho e use "Ligar tudo".

## Funções

São 773, sem contar o "Ligar tudo". As marcadas com * vêm desligadas.

### Atalhos

| Função | O que faz |
|---|---|
| Teclas de comando | Uma tecla manda um comando, só no Hypixel. |
| Comandos curtos | Você digita /g e o jogo envia /warp garden. |
| Roda de atalhos | Segure V, aponte para um atalho e solte. |
| Menu da tecla K | Todas as telas do mod: /flips, /runs e as outras. |
| Menu de comandos | /comandos: todos os do Hypixel por assunto, com busca. |
| Menu de viagem | /viagem: digite o lugar e Enter. Guarda os mais usados. |
| Teclas do loadout | No menu de loadouts, 1, 2, 3... escolhe cada um. |
| Teclas dos pets | No menu de pets, 1 a 9 chamam cada um. |
| Pets em roda * | O menu de pets em volta do mouse. Clique ou aperte 1 a 9. |
| Ligar espaços | B em dois espaços liga; shift e clique troca os itens. |
| Trancar espaços | B duas vezes no mesmo espaço: nada sai nem entra nele. |
| Abastecer pelos sacks | /abastecer mostra o que falta. /perolas, /leaps e /booms. |

### Chat

| Função | O que faz |
|---|---|
| Chat novo | Letra bonita, abas, busca, cores por canal. Sem fundo. |
| Rosto no chat | O rosto de quem falou, ao lado do nome. |
| Rank no chat * | Mostra o nível e o rank antes do nome. |
| Quando falam de você | Marca a mensagem com o seu nome e toca um som baixo. |
| Buscar no chat do jogo | Ctrl+F ou a lupa, para quem não usa o Chat novo. |
| Histórico longo | 10 mil mensagens, que ficam ao trocar de servidor. |
| Tradutor | Botão Traduzir ao escrever e em cada mensagem do chat novo. |
| Traduzir os outros sozinho * | Party, guild, co-op e privadas. Vão para o site MyMemory. |
| Jogo em português | Descrição de item e menus. Segure Alt para ver em inglês. |
| Placar em português | O placar do lado e a barra do boss. |
| Avisos em português | O que o jogo e os NPCs dizem no chat. Jogador nunca muda. |
| Títulos em português | O texto grande no meio da tela e a frase em cima dos itens. |
| Tab em português | A lista que abre com Tab. O nome de quem joga nunca muda. |
| Anotar o que falta traduzir | Só neste computador. /semtraducao abre o arquivo. |
| NPC pelo tradutor da internet * | A fala que o mod não conhece vai para o site MyMemory. |
| Chat compacto | Mensagem repetida vira uma só, com [2x]. |
| Lugares salvos | /waypoint: escreva a coordenada e ela fica marcada até excluir. |
| Avisar ao chegar no lugar * | O nome do lugar salvo aparece grande quando você chega nele. |
| Coordenadas | As de qualquer chat viram marca. /coords manda a sua. |
| Pedidos do grupo | Alguém do grupo escreve !warp, !pt, !coords, !f7... |
| Conversa automática com NPC * | Responde sozinho. Contra as regras: você assume o risco. |
| gg automático * | Escreve gg no fim da dungeon, do Kuudra e dos jogos. |
| Gorjeta automática * | Manda /tipall a cada 15 min. Sai sozinho: o risco é seu. |
| Recompensa diária | Avisa quando ela chega e abre a página com uma tecla. |
| Lobby repetido | Avisa quando você volta a um servidor em que já esteve. |
| Voltar ao grupo refeito | Aceita sozinho o líder que desfez e chamou de novo em 1 min. |
| Cumprir pedidos sozinho | Sem clicar: !warp, !f7, !coords... Desligado, vira botão. |
| Obedecer desconhecidos * | Quem veio do Party Finder também usa !pt, !kick e !inv. |
| Filtro do chat * | Esconde lobby, teleporte e avisos do bazar. |
| Esconder combate * | Dano de habilidade, cura e recarga. |
| Esconder Autopet | A mensagem de quando o Autopet troca o seu pet. |
| Esconder vendas * | Quem anuncia compra, venda ou mostra item. |
| Esconder bônus do dia * | Sky Mall, Lottery e Dicer. |
| Esconder criaturas comuns * | Na pesca, só as raras continuam no chat. |
| Esconder chat do co-op * | Some com as mensagens do co-op. |
| Esconder o que eu escolher | Some com a mensagem que tiver o texto. |
| Calar lembretes | O aviso que se repete ganha um botão para calar por hoje. |
| Meus avisos | Aviso grande quando o texto aparece no chat. |
| Trocar palavras | Mostra outra palavra no lugar, só para você. |
| Gírias explicadas | Mouse em cima de wts, lbin, s+: o que quer dizer. |
| Copiar mensagem | Ctrl e clique em uma mensagem do chat. |
| Hora no chat * | Mostra a hora antes de cada mensagem. |
| Contar o drop raro | Os mais raros e os de 5m ou mais: botão ou tecla Y. |
| Contar sozinho * | Manda sem você apertar nada. O risco é seu. |
| Drops no canal RNG | Manda seus drops raros ao nosso Discord, com o seu nick. |
| Cartão no Discord | Seu perfil do Discord mostra o que você faz no SkyBlock. |
| Cartão: dizer onde estou | A ilha e a atividade. Nunca o nick nem o servidor. |
| Cartão: botões do mod | Quem vê o seu perfil pode entrar no nosso Discord. |
| Alerta de golpe | Avisa quando a mensagem parece golpe. |
| Perguntas do Great Spook | Mostra a resposta da conta e um botão. |
| Espiar o chat | Segure Z com um menu aberto para ler o chat. |
| Tecla do botão | Y aperta o último botão que veio no chat. |

### Inventário

| Função | O que faz |
|---|---|
| Barra de pesquisa | Destaca o item no baú e no inventário. |
| Achar em outros baús | Diz em qual mochila está o item pesquisado. |
| Baús da sua ilha | /achar item: em qual baú está. O mod lembra os que você abriu. |
| Preços do SkyCofl | Mediana, volume e o que o item já custou. |
| Troca protegida | Quanto vale cada lado e o que o outro tirou. |
| Quanto oferecer | Na troca: 10, 15 e 20% abaixo do que os itens valem. |
| Empréstimos | /emprestimo: quem está com o quê. Sai da lista ao devolver. |
| Reforge certa | Escolha uma no ferreiro. O clique para quando ela sai. |
| Avisos do leilão | Quando cobrem seu lance e quando seu item vende. |
| Aviso de preço | /avisarpreco 450m valkyrie, ou na tela do item (H). |
| Montar um item | /montar: o que falta, onde está e quanto custa. |
| Separado para montar | No item: quanto o /montar vai usar e quanto dá para vender. |
| Metas de moedas | /metas: quanto falta e em quantos dias, no seu ritmo. |
| Seu patrimônio no tempo | /patrimonio: moedas e itens de cada dia, em um gráfico. |
| Quanto atrasa a meta | No item: quantos dias a compra atrasa a sua meta de moedas. |
| Reserva de moedas | /reserva 50m: avisa quando a compra deixaria menos que isso. |
| Itens parados | /parados: o que está no baú há dias sem uso, e quanto vale. |
| Tenho pouco tempo | /tenho 30m: o que mais rende para você nesse tempo. |
| Itens, receitas e preços | Aperte H sobre um item, ou use /itens. |
| Valor do baú | Soma o preço de tudo o que está ali. |
| Todos os itens ao lado | Em páginas, com a pesquisa logo embaixo. |
| Clique abre AH ou Bazar | Na lista. O botão direito mostra preços e gráfico. |
| Valor estimado do item | Com o mouse em cima: tudo o que foi posto nele e o total. |
| O que mais vale no baú * | Uma lista ao lado, do mais caro ao mais barato. |
| Melhores da Forge | Ao abrir a Forge, o que rende mais por hora. |
| Forge até você voltar | /forjar 8h: o que dá mais lucro e fica pronto a tempo. |
| Melhores compras com Bits | Na loja da Elizabeth, quantas moedas cada Bit vira. |
| Lucro do minion | No menu dele: por dia, mês e ano, e a ilha toda. |
| Painel dos minions | Na ilha, a soma dos minions que você já abriu. |
| Tempo das habilidades | Mostra no item quanto falta para voltar. |
| Proteger itens | L em cima do item: ele não é jogado fora nem vendido. |
| Proteger estrelas * | Item com estrela não é jogado, vendido nem desmontado. |
| Proteger recombobulados * | O mesmo para item com a raridade aumentada. |
| Cor da raridade | Pinta o fundo do item pela raridade. |
| Letra da raridade * | A inicial no canto do item: C, U, R, E, L, M, D. |
| Mesa de experimentos | Lembra a sequência, os números e as cartas. |
| Seca de ultrarraros | /mesa: rodadas e XP desde o último no Superpairs. |
| O que vender | Marca o que o bazar vai vender e o que desmontar. |
| Preço do item | Bazar, leilão, NPC e o valor do que foi posto. |
| Preço em horas suas | Quantas horas do que você mais faz pagam o item. |
| Média de 3 dias | Ao lado do preço de agora, para saber se está caro. |
| Quase não vende | Avisa no item quando o Bazar vende poucos dele por dia. |
| Custo de craft | Peça por peça, comprando ou fabricando o mais barato. |
| Custo das estrelas | Quanto custa a próxima estrela e quanto falta para todas. |
| Vender ou desmanchar | Quanta essência o item vira. Verde quando vale mais que vender. |
| Detalhes do item | Qualidade de dungeon, contadores e data. |
| Cor dos encantamentos | Arco-íris no máximo e dourado a um nível dele. |
| Arco-íris em movimento | O encantamento no máximo muda de cor o tempo todo. |
| Níveis nos itens | Pet, skill, coleção, minion, livro e bolo. |
| Acessório repetido | Marca os iguais na bolsa e no inventário. |
| Shift arrastando | Segure Shift e o clique e passe pelos itens: todos vão. |
| Personalizar itens | Nome, textura, cor, brilho e enfeites. /personalizar |
| Pincel no inventário | Ao lado do boneco: abre a tela de personalizar. |
| Tudo guardado em uma tela | /ec ou /bp: todas as páginas e mochilas juntas. Clique abre. |
| Fazer o Ender Chest caber | Diminui a interface só nessa tela, para caber sem rolar. |
| Ver dentro da mochila | No /storage, passe o mouse. /mochila 3 Nome. |
| Guarda-roupa | Você com cada conjunto. Teclas 1 a 9. Editar abre o normal. |
| Museu | Diz no item se ainda falta doar. |
| Equipamentos e pet | Abra /equipment e /pets uma vez. |
| Botões no inventário | 14 atalhos em volta do inventário, e até 12 criados por você. |
| Comparar itens | K em um item; os outros mostram a diferença. |
| Encantamentos que faltam | Shift mostra o que falta e o que sobe, com o preço. |
| Rolar descrições | Roda: sobe e desce. Shift: para os lados. Ctrl: tamanho. |
| Mouse no lugar | Entre um menu e outro, ele não volta ao meio. |
| Quanto pedir no leilão | Preço, taxas e quanto sobra ao criar um BIN. |
| Leilão fora do preço | Avisa se está caro ou se você vende barato. |
| Quanto você pagou | Nas suas compras da AH: o preço pago e se vender dá lucro. |
| Enquanto você esteve fora | O que subiu, caiu ou foi mudado nos seus itens. /novidades |
| Hora de comprar | No /itens: a época em que ele costuma ficar mais barato. |
| Dicas para iniciante * | No item: de onde vem, para que serve e se vale guardar. |
| Não apagar almas | Na lista de almas da foice, apagar pede dois cliques. |
| Barato ou caro na AH | Na lista: quanto cada BIN está abaixo ou acima do que vale. |
| Melhor compra das lojas | O que mais rende por Brass, Bits, medalha ou cupom. |
| Conta na pesquisa | 10x10 ou 64*1.2m na pesquisa. Enter copia o resultado. |
| Busca do Bazar e da AH | No lugar da placa: itens, preços, nível do pet e estrelas. |
| Infos do item na busca | Passe o mouse em um item para ler o que ele faz. |
| Quantidades prontas | 64, 1.024, 71.680 e o que faltou, na placa do Bazar. |
| Preço do BIN já escrito | A placa abre com o menor preço menos 1. Você confirma. |
| Preço do leilão pronto | Na placa do preço: 1 a menos que o menor, igual e a média. |
| Conta na placa | Mostra o resultado de 64*12; Tab escreve no lugar. |
| Ordens do bazar | Verde para pegar, dourado se passaram a sua. |
| Meus leilões | Verde vendeu, vermelho venceu, dourado há mais barato. |
| Flipper do Bazar | /flip: o que comprar para revender, por lucro por hora. |
| Próximo upgrade | /upgrade: o que comprar para dar mais dano ou ter mais vida. |
| Só preço estável no flipper | Esconde o item com preço longe da média de 3 dias. |
| Flipper compra na hora * | Conta a compra na hora, mais cara, em vez da ordem. |
| Vigiar minhas ordens | Painel e aviso quando completa ou passam a sua. |
| Teclas no Bazar | 1 a 4 escolhem, Enter confirma, Backspace volta. |
| Total à venda | Soma suas ofertas no Bazar e seus leilões, nesses menus. |
| O que falta nos guias | Marca o que falta no guia, nas pedras de poder e no RNG. |
| Harpa | Marca a nota que chegou e a que vem depois. |
| Livros na bigorna | Vermelho se não juntam; verde nos que juntam. |
| Acessórios que faltam | Clique abre a AH ou a receita. Vermelho: falta o requisito. |
| Sacks cheios | Marca no sack o que não cabe mais. |

### Dungeon

| Função | O que faz |
|---|---|
| Rota de secrets | Mostra o caminho, um secret por vez. |
| Mostrar rota de Secrets somente após limpar a sala | A rota e os secrets só aparecem quando os mobs da sala acabam. |
| Melhor rota a partir de você | Ordena os secrets e acha o caminho de onde você está. |
| Todos os secrets da sala | Marca de uma vez os que faltam, com ou sem rota. |
| Chave da dungeon | Contorno e aviso quando a chave está à vista. |
| Portas da dungeon | Wither e sangue marcadas através da parede; verdes com a chave. |
| Sala atrás da porta * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Portas de vidro * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Caminho até a porta | Com a chave na mão, uma linha no mundo e no mapa leva até ela. |
| Blood rusher * | Só a próxima porta até o sangue. Quando ele abre, descansa. |
| Só limpar salas * | Ignora os secrets: leva aos mobs e à próxima sala por limpar. |
| Limpar primeiro * | Leva aos mobs e às salas por limpar; depois voltam os secrets. |
| Rota com teleporte | As rotas entre salas mostram onde usar Etherwarp e teleporte. |
| Mobs com estrela | Contorna os que você vê, e morcegos. |
| Mobs através da parede * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Fels escondidos da sala * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| M7 Grind Mode (Skeleton Masters) * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| M7 Grind Mode só no M7 | Desligada, ele vale em qualquer andar. |
| M7 Grind Mode: mostrar a vida | A mesma que o jogo escreve no nome do mob. |
| Revelar invisíveis * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Morcegos através da parede * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Mapa inteiro antes de abrir * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Portas não descobertas * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Companheiros na parede * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Baú do Mimic | Marca o baú do Mimic nos andares 6 e 7, assim que você o vê. |
| Caminho até o sangue | No mapa, com quantas chaves faltam até lá. |
| Linha até os morcegos | Da mira até o morcego que está perto, na mesma sala. |
| Cor viva nos mobs | Marca os mobs da dungeon com a cor mais forte. |
| Última posição vista | Onde o mob com estrela estava quando sumiu. Dura 8 s. |
| Seta para a última posição | Na borda da tela, quando você olha para outro lado. |
| Painel da dungeon | Sala, rota, secrets, tempo e mortes. |
| Pontuação | Estimativa ao vivo, com aviso em 270 e 300. |
| Contar 270 e 300 ao grupo * | Escreve no chat do grupo sozinho, uma vez cada. |
| Contar o Mimic ao grupo * | Escreve no chat do grupo sozinho quando ele morre. |
| Dungeons feitas | Quantas, tempo médio e lucro dos baús. |
| Replay da corrida | /replay: assista no mapa por onde cada um andou. |
| Salas contra a melhor | Quantas salas prontas agora e nesta hora da sua melhor. |
| Próxima sala | Sala limpa: o mapa aponta a mais perto em que ninguém está. |
| Plano do time | Divide as salas que faltam entre o grupo. /plano mostra tudo. |
| Fantasma da sala | Corra contra a sua melhor passagem por cada sala. |
| Gravar a sua rota | /rota: grava como você faz a sala e manda para amigos. |
| Estudo de sala | /salas: a rota de cada sala em 3D, um passo por vez. |
| Resumo da sessão | Quando você para: quantas dungeons, média, melhor e XP. |
| Tempo perdido por lentidão | No fim da corrida: quanto o servidor atrasou. |
| Baús no histórico | /runs: o que saiu de cada baú, custo e lucro da corrida. |
| Histórico do Kuudra | Guarda tempo, partes e baús de cada Kuudra. |
| Sessão de runs | Entre uma e outra: média, melhor, lucro e lucro por hora. |
| Raio-X da corrida | /corrida: onde foi embora o tempo, pontos, salas e mortes. |
| Treinador | /treinador: a parte em que você mais perde tempo, por andar. |
| Quando você joga melhor | No treinador: a hora do dia e a partir de quando você cansa. |
| Hora de parar | Avisa quando suas últimas corridas ficam bem mais lentas. |
| Ritmo ao vivo | Quanto você está na frente ou atrás do seu recorde. |
| O que falta para o S+ | O caminho mais curto: secrets, criptas e Mimic. |
| Onde buscar os secrets | Faltam 3 para o S+? Diz em quais salas é mais rápido. |
| O que cada um fez | No fim da run: salas e secrets de cada pessoa do time. |
| Suas salas e secrets | No painel da dungeon: quantas salas e secrets você já fez. |
| Dois na mesma sala | Avisa se alguém está há 12 s na mesma sala pequena que você. |
| Fechar o baú de secret | Com o baú aberto, qualquer tecla ou clique já o fecha. |
| Memória das salas | Seu tempo em cada sala e o secret que você costuma esquecer. |
| Notas nas salas | /nota texto prende um recado no bloco que você mira. |
| Faltou no inventário | Ao entrar: avisa o que você sempre leva e não está lá. |
| Roupa errada | Ao entrar: avisa armadura ou pet que você nunca usa ali. |
| Memória de jogadores | /gente: como foi com quem você já jogou, e as suas notas. |
| Com quem você vai melhor | /gente: seu tempo e pontuação com e sem cada pessoa. |
| Classes do grupo | Antes de começar: quem é o quê, classe repetida e a que falta. |
| Como você morreu | /morte: sua vida nos últimos 10 s, os golpes e as recargas. |
| Onde você costuma morrer | Ao entrar na sala ou no boss: quantas vezes e para quem. |
| Medidor da dungeon | No fim da corrida: quantas faltam para o item garantido. |
| Salas raras | Avisa ao entrar em Trinity, Tomioka ou Duncan. |
| Treino de terminais | /treino: os seis terminais, com o seu ping e recordes. |
| Baús e alavancas sem som * | Na dungeon. O som do secret continua. |
| Esconder itens do chão * | Bênçãos, Superboom, Revive Stone, crânios e diários. |
| Avisos da dungeon | Chave pega e quem errou o enigma. |
| Tempos | Quanto durou cada parte e o seu recorde. |
| Rota da Dungeonbreaker | Com ela na mão: o que quebrar, em ordem, e as cargas. |
| Tempo do Fire Freeze | Hora de usar, quando congela e quanto dura. |
| Ajuda nos bosses | Livid certo e quando bater, Spirit Bear, guardiões e dragões. |
| Vida na barra do boss | O número ao lado do nome: Watcher, Thorn e os Withers. |
| Thorn, urso e arco | No andar 4, marca os três quando você os vê. |
| Mapa da dungeon | O mapa que você já carrega, no canto da tela. |
| Vale usar a Kismet? | Compara o baú aberto com os que você já viu nesse andar. |
| Segundo baú com chave | Marca o baú que paga a Dungeon Chest Key. |
| Lucro dos baús | Quanto vale cada baú, já sem o preço dele. |
| Plano do Croesus | Quais baús abrir em todas as corridas, com o seu dinheiro. |
| Calculadora dos baús | O preço de cada item, o custo, a sobra e qual baú abrir. |
| Descontar as taxas | O lucro dos baús já sem a taxa do bazar e do leilão. |
| Baús por ordem de venda * | O preço de quem espera no bazar, não o de vender na hora. |
| Contar as essências | Somar o preço das essências no lucro do baú. |
| Baús desta corrida | Painel que compara os baús que você já olhou no fim. |
| Não gastar Kismet sem querer | Em um baú que já é bom, pede um segundo clique. |
| Croesus quase cheio | Avisa antes de as corridas antigas começarem a sumir. |
| Procurar grupo | Marca os grupos em que você pode entrar. |
| Quem está em cada grupo | Pare o mouse em um grupo: Cata, recorde e itens de cada um. |
| Quem entrou no grupo | Um cartão no chat: recorde, secrets, armas e o que falta. |
| Botões no /pl | Levar, liberar convites, passar a liderança e expulsar. |
| Marcos e bênçãos | O marco da run, as bênçãos e quantos terminais faltam. |
| Shadow Assassin | Avisa quando a borda vermelha mostra que ele vai pular. |
| Spring Boots | Avisa quando estão carregadas para subir no chefe. |
| Som do secret | Um toque quando a sala conta mais um secret. |
| Dragões do M7 | Quanto falta para cada dragão nascer. |
| Para qual dragão ir | Nascem dois: Healer e Tank ficam com o segundo. |
| Linha até o dragão | Da mira até onde o seu vai nascer. |
| Vida em cada dragão | O número em cima dele, enquanto você o vê. |
| Área de cada dragão * | O lugar em que ele precisa morrer. |
| Como foi cada dragão | No chat: tempo, flechas suas e quando levou o gelo. |
| Tempos do andar 7 | Pad, pilar, raio, Goldor, cristais e relíquias. |
| Avisos do andar 7 | Boss parado, seção pronta, portão e cristal na mão. |
| Marcar o portão | O contorno some quando ele cai. |
| Pilares de vidro * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Placar dos terminais | O que falta na seção, seu tempo e quem fez cada parte. |
| Quem já pulou | Quantos do grupo já estão com você, no andar 7. |
| Para quem pular | O menu de pulo marca quem está perto de uma sala livre. |
| Quem abriu a porta | No menu de pulo, quem abriu a última porta. |
| Contar para quem pulei * | Escreve no chat do grupo quando você escolhe. |
| Sumir com o grupo ao pular * | Por 3 segundos, para ninguém tapar a sua frente. |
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

### Dungeon Solvers

| Função | O que faz |
|---|---|
| Boulder | Quais caixas empurrar e o botão a apertar. |
| Creeper Beams | Em quais lanternas atirar, duas a duas. |
| Blaze (Higher Or Lower) | A ordem dos blazes. Os errados ficam vermelhos. |
| Silverfish (Ice Path) | De onde bater no silverfish e por onde ele escorrega. |
| Ice Fill | O caminho que passa por todo o gelo sem repetir. |
| Quiz | A resposta certa, no chat e no botão. |
| Teleport Maze | A placa que leva à saída, ou a melhor para tentar. |
| Three Weirdos | O baú certo, pelo que os três disseram. |
| Tic Tac Toe | A melhor jogada. |
| Water Board | As alavancas em ordem e a hora de cada uma. |
| Terminal: clicar em ordem | Os três próximos números, o da vez mais forte. |
| Terminal: acender os vidros | Os vidros que ainda estão vermelhos. |
| Terminal: começa com a letra | Os itens que começam com a letra. |
| Terminal: escolher a cor | Os itens da cor pedida. |
| Terminal: deixar tudo da mesma cor | Quantos cliques em cada um. Negativo é o botão direito. |
| Simon Says | O próximo botão e o seguinte. |
| Alinhar as setas | Quantos cliques faltam em cada seta. |
| Alvos (quarto aparelho) | Os alvos que já foram. |
| Luzes | As alavancas que ainda estão apagadas. |
| Onde ficam os terminais | Terminais, alavancas e aparelhos que faltam nesta parte. |
| Livid | O certo, e quando ele passa a tomar dano. |
| Travar erro no enigma * | Pode ferir as regras. Agachado, o clique passa. |
| Contagem do quadro de água | Alavanca e tempo grandes no meio da tela, com som. |
| Travar erro no terminal * | Pode ferir as regras. Com Shift, o clique passa. |
| Melody dos outros | Quanto falta no Melody de quem contou no chat do grupo. |
| Contar o meu Melody * | Escreve no chat do grupo sozinho a cada linha pronta. |
| Próximo alvo | No quarto aparelho, onde um tiro pega dois que faltam. |
| Simon Says quebrou | Aviso na tela quando ele para no meio. |
| Contar que o Simon quebrou * | Escreve no chat do grupo sozinho. |
| Travar erro no aparelho * | Pode ferir as regras. Agachado, o clique passa. |
| Sala do sangue | Onde e quando bater em cada mob do Watcher, contando o ping. |
| Vida do Livid | O número em cima do Livid certo. |
| Hora do Ice Spray | Aviso quando o Livid passa a tomar dano. |
| Esconder Livids falsos * | Some com os falsos assim que o certo é achado. |

### Combate

| Função | O que faz |
|---|---|
| Painel de slayer | Bosses por hora e tempo de cada um. |
| Avisar boss de slayer | Seu boss nasceu: um clique manda o lugar. |
| Marcar seu boss e miniboss | Na sua tela: onde está, e o lugar da última morte. |
| Feixe de beacon no boss | Segue seu boss e os da party até você dar o primeiro golpe. |
| Mandar o boss ao nascer | Seu boss nasceu: o lugar vai na party sozinho. |
| Mandar o boss morto | Matou o boss do slayer: o lugar vai na party sozinho. |
| Mandar o miniboss ao nascer | Seu miniboss nasceu: o lugar vai na party sozinho. |
| Mandar o miniboss morto | Matou seu miniboss: o lugar vai na party sozinho. |
| Casulo e Vengeance | Quanto falta para o casulo abrir e a Vengeance bater. |
| Ajuda na luta de slayer | Liga ou desliga de uma vez a ajuda de todos os bosses abaixo. |
| Contorno do seu boss | Só o seu, à vista: nunca se confunde com o dos outros. |
| Ajuda no boss dos amigos | Bateu no boss de outra pessoa: a ajuda vale nele também. |
| Ajuda no boss do carry | O boss de quem está no seu /carry conta como seu. |
| Luta: Revenant | Nível 5: até onde vai a explosão e quanto falta. |
| Luta: Tarantula | Egg Sacs com o tempo, Hatchlings e a segunda vida. |
| Luta: Sven | Filhotes, o lobo possuído do nível 5 e Bloodfrenzy. |
| Luta: Voidgloom | Beacon do ar ao chão, cabeças, golpes do escudo e laser. |
| Luta: Inferno Demonlord | Qual adaga usar, também nos demônios, pilar e poços. |
| Luta: Bloodfiend | O verde mais perto, gelo, estaca, Spring e Ichor. |
| Marcar minibosses | Contorna os minibosses de slayer à vista. |
| Avisos de slayer | Boss chegando, missão perdida e recorde. |
| Chamar o Maddox * | Um botão no chat quando o boss morre. |
| Ligar para o Maddox sozinho | Boss morto: liga e o menu abre. Pede Abiphone no inventário. |
| Vida do boss | Barra do boss mais perto, sem a placa. |
| Dá para passar? | /pronto: cada andar e slayer, pelo que você já fez. |
| Painel do End | Zealots, olhos e o Protector. |
| Contador de zealots | Conta espada, arco e habilidade, e a sua parte no Protector. |
| Feixe no Special Zealot | Segue o Special Zealot até você dar o primeiro golpe. |
| Fase do Protector | Avisa a fase quando você entra no lobby e quando ela muda. |
| Ender Nodes | Contorna os que estão à vista e diz o tipo do mais perto. |
| ESP dos Ender Nodes * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Linha até o Ender Node * | Vai da sua mira até o node mais perto. |
| Tempos da Crimson Isle | Quando cada miniboss volta e o Ashfang. |
| Kuudra | Suprimentos, vida, perigo e veneno. |
| Entregas do Kuudra | Onde pôr cada caixa e para onde jogar a pérola. |
| Caixa que faltou | Um clique avisa o grupo, e diz para onde você vai. |
| Montagem da balista | Quanto falta, quantos montam e o Fresh Tools. |
| Perks do Kuudra | Apaga no menu os que quase ninguém usa. |
| Dojo | Tempos e alvos de cada teste. |
| Diana | Marca os buracos e calcula o próximo de cada corrente. |
| Diana: viagem mais perto | A tecla do botão (Y) leva para perto do próximo buraco. |
| Diana: lucro | Moedas da sessão e por hora, no painel. |
| Diana: Esfinge | Mostra a resposta certa com um botão. |
| Diana: sem música presa | Cala a música que o servidor solta com a pá na mão. |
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
| Safari: progresso | Quanto falta em cada bioma. /safari troca o modo. |
| Safari: o que falta | As criaturas que faltam no bioma em que você está. |
| Safari: objetivos | Ninhos, comida, gemas, paredes, montes e moedas. |
| Safari: capturas * | Quantas de cada criatura vieram neste bioma. |
| Safari: tempos | Em quanto tempo cada bioma ficou pronto, e o recorde. |
| Safari: marcar criaturas | Contorno e nome nas que você vê e ainda precisa. |
| Safari: avisar sparkling | Aviso e contorno dourado quando uma brilhante está à vista. |
| Safari: sparklings por perto | Um painel com o nome e a distância de cada uma. |
| Safari: sparkling na party | Manda o lugar no chat da party, uma vez por criatura. |
| Safari: histórico | Guarda partidas, lucro e recordes. /safari historico abre. |
| Safari: conquistas | Avisa quando você abre uma das 85 conquistas. |
| Safari: responder ao grupo | !safari, !dry, !profit, !pb, !falta, !sparkling e !mutuals. |
| Safari: dividir os hotspots | Quem fica com qual bioma quando dois têm o mesmo. |
| Safari: hotspot na party * | Escreve o seu hotspot no chat da party ao entrar. |
| Safari: quem convidar | Um botão por amigo que ainda quer a sparkling que apareceu. |
| Concurso da Miria | Tempo, pontos, ticket e recompensas por pegar. |
| Avisos da Miria | Medalha Common, ticket, fim do concurso e recompensas cheias. |
| Miria: primeira classe * | Só conta o ticket de primeira classe como garantido. |
| Som da medalha da Miria | Toca na medalha Common e no ticket. Escolha em /sons. |
| Doomspiral: hora da cápsula | Quanto falta para jogar a cápsula, com ele por perto. |
| Doomspiral: sorteio * | Três colunas giram até ele sair: comum ou sparkling. |
| Safari: conferir no Unique | Honeybug, Gazer e Gimmiegold que o grupo não tem sparkling. |
| Safari: marcar recursos | Ninhos, paredes, montes e itens no chão que ainda servem. |
| Safari: recurso completo | Avisa com as gemas, a comida, as moedas, o incenso ou o lago. |
| Safari: cápsulas por captura | Diz quantas cápsulas a captura levou, quando foi mais de uma. |
| Safari: bioma e partida completos | Grupo cheio, comedouro vazio e concurso. Edite em /safari avisos |
| Safari: chat limpo | Esconde só os tipos de mensagem que você escolher. |
| Safari: nomes do seu jeito | Nome próprio, distância, cápsulas e cor em cima de cada uma. |
| Safari: tempos no chat | Wumpa, Doomspiral e cada bioma, com o recorde. Só você vê. |
| Safari: onde ela volta | Marca o lugar da captura por 8 s quando a criatura escapa. |
| Safari: espera da entrada | Conta os 30 s depois de um "cannot join this instance". |
| Safari: comida dos Scrappys | Onde está cada um que você viu e o que ele come. |
| Safari: o que rende mais | Das dez mais caras, as do bioma e quantas ainda dá para pegar. |
| Safari: festa da sparkling | 41 estilos com música. /safari festa monta o seu. |
| Safari: bioma pronto na party | Escreve fd, cd, id ou hd no chat da party. |
| Safari: itens por usar na party * | Avisa o grupo do que você trouxe e ainda precisa usar. |
| Safari: conquistas na party * | Escreve no chat da party a conquista que você abriu. |
| Safari: biomas de todos na party * | Se você é o líder, escreve quem fica com qual bioma. |
| Miria: ticket na party | Escreve que o seu ticket está garantido. |
| Safari: ver quem entrou | Um botão com o perfil de quem entra no grupo. |
| Safari: esperar o grupo | Segura o seu clique na entrada se falta alguém. Shift passa. |
| Safari: respeitar o !dt | Segura a sua entrada se alguém do grupo pediu uma pausa. |
| Miria: esperar os tickets | O líder avisa o começo e espera o ticket de cada um. |
| Safari: conta da sparkling | Escreve na party quantas vezes aquela sparkling já veio. |
| Safari: lucro pela venda na hora * | Desligado, usa o preço de quem anuncia e espera. |
| Shyworm: por onde ele vai | O próximo lado do quadrado e os 8 segundos de descanso. |
| Gazer: sair da cama | Um clique esquerdo sai da cama do Haunted. |
| Safari: companheiros * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Safari: sem gelo na tela | Tira o gelo das bordas da tela no bioma Icy. |
| Safari: sem escuridão | Tira a escuridão que alguns encontros do Haunted dão. |
| Safari: esconder quadros | Os quadros da mansão do Haunted somem. |
| Safari: cápsulas no chão | Esconde as cápsulas caídas. |
| Safari: cápsulas na cara | Esconde a cápsula voando bem perto da câmera. |
| Safari: vela do ritual | Destaca a vela certa com o Soothing Incense na mão. |
| Safari: água clara | Deixa ver o fundo. Escolha o quanto em cada bioma. |
| Hideyho: onde ele está * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| ESP do Safari * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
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
| Rota das minas | Linha a pé até a melhor comissão, e o /warp que encurta. |
| Lugar das comissões | Marca aonde ir e onde entregar. |
| Plano de HOTM | /planohotm: monte a build e veja o pó que falta. |
| Build de HOTM na tela | Minerando, mostra o que falta e em quanto tempo. |
| Pó | Quanto você tem e quanto ganha por hora. |
| Forja | O que falta, e avisa quando termina. |
| Mapa das Crystal Hollows | Guarda cada lugar achado neste lobby. Tudo em /hollows. |
| Detector de metal | Acha o baú das Mines of Divan. |
| Fetchur e Puzzler | Diz o item e marca o bloco certo. |
| Mineshaft | Tipo, frio, tempo até congelar, corpos e lucro da visita. |
| ESP do Mineshaft * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Onde pode haver corpo | Os lugares deste tipo de Mineshaft; some o que você já olhou. |
| Linha até os corpos | O caminho a pé, em volta das paredes, na ordem mais curta. |
| Fóssil do Mineshaft | Marca onde fica o fóssil nos tipos que têm um. |
| Saída do Mineshaft | Marca por onde você entrou. |
| Resumo ao entrar | O tipo, quais corpos há e as chaves que faltam. |
| Quanto o Mineshaft rendeu | Em cada corpo e ao sair. O histórico fica em /mineshaft. |
| Avisar os corpos na party * | Manda o lugar de cada corpo que você vê. |
| Levar a party ao Mineshaft * | Você lidera e entrou em um: o /p warp sai sozinho, uma vez. |
| Lucro dos corpos | Quanto cada corpo rende, por hora e já sem a chave. |
| Lucro da escavação | Quanto rende cada fóssil, já sem o preço do Scrap. |
| Avisos de mineração | Goblin, portal, habilidade pronta e frio. |
| Eventos das minas | Qual é, onde, até quando e o que fazer. O guia é o /minas. |
| Rota até o evento | Linha a pé, ou pelo Garry, que teleporta até lá. |
| Bilhetes, caixa e Ghast | Contorna na Raffle e no Powder Ghast, só o que você vê. |
| Combustível da broca | E o que resta da Pickonimbus. |
| Titânio à vista | Avisa e contorna o titânio que nasce perto. |
| Escavação de fósseis | Mostra o melhor lugar para cavar. |
| Baú de tesouro | Mostra para onde olhar para abrir. |
| O que veio dos baús | Soma o que os baús deram na sessão. |
| Wishing Compass | Dois usos e o lugar fica marcado. |
| Peças do robô | Na cidade dos robôs, o que falta juntar. |
| Crystal Hollows fechando | Avisa 10 min antes de o lobby trancar e de fechar. |
| Marcas nas Crystal Hollows | Os lugares já vistos, no mundo. |
| Todos os lugares das Hollows | Também Odawa, King Yolkar, Corleone, grutas e os outros. |
| Lugares ditos no chat | Alguém manda "divan 610 90 300" e o lugar entra no mapa. |
| Mandar o que achar na party * | Cada lugar novo vai para o chat da party com a coordenada. |
| Buscar os lugares das Hollows * | Acha tudo nos blocos já carregados. Risco de ban. |
| Caminho feito * | Uma linha por onde você andou nas Hollows. |
| Mapa das Dwarven Mines * | Você e os lugares das comissões. |
| Scatha | Quantas vieram, a sequência e a próxima. |
| Alcance do Pickobulus | O que a explosão pega antes de você jogar. |
| Melhor bloco para minerar | Marca o que mais rende com o seu Mining Spread. |
| Blocos que quebram junto | Contorna os vizinhos que devem sair com o marcado. |
| Blocos por hora | Quantos você quebra por hora, contando os vizinhos. |
| Flowstate | Blocos seguidos, velocidade extra e quando zera. |
| Avisar o Mineshaft | Achou o portal: o lugar e a rota vão na party. |
| Rota até o Mineshaft | Alguém da party avisou: uma linha leva até o portal. |
| Glacite Tunnels | Linha ao próximo veio cheio. Escolha o minério em /tuneis. |
| Voltar quando esfriar | Com 80 de frio, a linha leva ao acampamento. |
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
| XP da pesca | Nível, XP por hora e tempo até o próximo e a meta. |
| Raras desta ilha | Há quantas criaturas cada uma não vem, e a média. |
| Chance de Double Hook | Que parte das suas fisgadas trouxe duas. |
| Som do Double Hook | Toca quando você fisga duas de uma vez. Escolha em /sons. |
| Fishing Festival | Seus tubarões, o tempo que resta e o recorde. |
| Avisos do clima | Um minuto antes, quando começa e quando acaba. |
| Bait Sack desligada | Avisa se você pescar sem as iscas dela. |
| Wormhole e Chum Bucket | Avisa quando um fecha ou o outro volta. |
| Rara no casulo | Avisa quando a rara que você matou vai voltar. |
| Ar acabando | No Moonglade Marsh e no Torrhus Canyon. |
| Puddle Jumper chegando | Avisa pouco antes de ele parar de pular. |
| Para onde a Nessie foi | Diz em qual das duas cavernas ela entrou. |
| Worm the Fish | Avisa quando ele sai com a Dirt Rod. |
| Garrafas e Moby-Duck | Quanto cada um já encheu, em cima do item. |
| Esconder bronze e prata * | Os troféus comuns saem do chat e continuam contados. |
| Aviso de criatura rara | Lendárias e míticas, com som. |
| Criaturas por perto | Quantas são, de todos, e avisa se juntar ou demorar. |
| Apito do limite de criaturas | Toca com 10 criaturas suas vivas. Escolha o som em /sons. |
| Repetir o apito * | De 5 em 5 segundos, até você matar alguma. |
| Chamar o grupo | Fisgou uma rara: um clique manda o lugar. |
| Registro da pesca | /pesca: o que cada pescaria rendeu, só neste PC. |
| Lucro da pesca | Margem por hora, já sem as iscas, e o maior drop. |
| Pesca: vender no NPC * | A conta usa o preço do NPC no lugar do mercado. |
| Troféus | Conta os peixes troféu desta sessão. |
| Peixe dourado | Quando pode vir e quando vai embora. |
| Hotspots | A luz, o círculo, o bônus e a distância. |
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
| Compras dos visitantes | Ao lado do inventário e do Bazar. Clique no item e ele abre. |
| Custo dos visitantes | /visitantes: custo por moeda e o histórico, só neste PC. |
| Plano do Composter | /compostagem: o que pôr para ele durar até você voltar. |
| Previsão do concurso | Onde o seu ritmo termina e quanto falta para a faixa. |
| Cortes do concurso | Guarda os cortes do Jacob e o seu melhor ritmo, neste PC. |
| Pedidos dos visitantes | Lista o que eles querem e quanto custa. |
| Trapper | Onde está o animal, e contorna ao ver. |
| Dicas do celeiro | Treasure Hunter e Hungry Hiker. |
| Builder's Wand | Mostra os blocos que ela vai colocar. |
| Mousemat certo | Um traço verde quando você já está na direção. |
| Estufa | Próxima fase, o que já dá para colher e falta de água. |
| Analisador de DNA | Mostra a próxima troca, no menor número de cliques. |
| Achar o Phantomleaf | Calcula onde ele está pelo volume do som. |
| Sprays e discos | Tempo do spray, a praga da sua planta e o disco dela. |
| Marcar as pragas | Uma caixa e o nome em cada praga que você pode ver. |
| Linhas até as pragas | Da mira até cada praga marcada. |
| ESP das pragas * | Contra as regras do Hypixel: pode dar ban. Você assume o risco. |
| Lucro das pragas | Quantas você matou e quanto elas renderam por hora. |

### Floresta e caça

| Função | O que faz |
|---|---|
| Progresso da árvore | Quanto falta para cair e quantas toras cada golpe pega. |
| Toras do próximo golpe | Contorno nas toras que o Sweep vai cortar. |
| Sessão na floresta | Árvores e Whispers por hora, e o que caiu de raro. |
| Farol da floresta | Cliques que faltam: E é o botão esquerdo, D o direito. |
| Plantas da floresta | Lushlilac, Sea Lumies e Ruby Veilshroom à vista. |
| Colmeias do Torrhus | Feixe e contorno nas cheias, de longe, e o tempo das outras. |
| Honeyhives: só até o ticket | As marcas somem com o ticket garantido e voltam no próximo. |
| Enigmas dos templos | As voltas do Forest Temple e a ordem do Desert Temple. |
| Floresta sem barulho | Cala phantoms e o estalo das árvores. |
| Árvores sem pedaços voando | Esconde os pedaços que voam ao cortar. Deixa mais leve. |
| Hora de puxar o laço | A barra do laço no alto da tela. |
| Criaturas à vista | Invisibug, Hideonleaf, Hideonsun e Birries. |
| Shards no chão | Marca o que dá para pegar do chão. |
| Caminho da cápsula | Onde a Critter Capsule vai cair. |
| Sessão de caça | Shards por hora, quanto valem e as fusões. |
| Menus de shards | Nível, o que já dá para subir e quanto falta para o 10. |
| Assistente * | /ps ia: tira dúvidas do plano, com a chave que você escolher. |
| Orçamento de shards | /orcamento: o que melhorar primeiro com as coins que você tem. |
| Plano de fusão | /fusao: comprar, fundir ou misturar, o que sai mais barato. |
| Próxima fusão no menu | Na Fusion Machine, marca 1, 2 e 3. Você é quem clica. |
| Fusão na tela | O próximo passo do plano e quanto já foi feito. |
| Valor da Hunting Box | Ao lado da caixa: quanto valem os seus shards. |
| Vender ou virar essência | O melhor destino de cada shard do Safari, ao lado da caixa. |
| Shards: sell offer ou instasell | Estrela: vale o sell offer. Raio: venda na hora. |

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
| Guia das corridas | O caminho pronto do Hub, Park, End e Rift, e o seu melhor. |
| Fantasma nas corridas | Corra contra a sua melhor corrida. /corridas mostra os tempos. |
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
| Pet no máximo | Avisa quando chega ao 100, ou ao 200 nos dragões. |
| Esconder nomes de pets * | E a linha dos candies na descrição. |
| Painel do pet * | O pet, com o desenho dele, e o XP, tirados do Tab. |

### Tela

| Função | O que faz |
|---|---|
| Menu principal do PaivaSky | Os mesmos botões, até os de outros mods, com outra cara. |
| Abertura do PaivaSky | As ilhas chegam enquanto o jogo carrega. |
| Telas do jogo no visual do PaivaSky | Opções, mundos, servidores e Esc. Os baús não mudam. |
| Encaixe ao arrastar painéis | Perto de uma borda ou de outro painel, ele se alinha sozinho |
| Moldura colorida nos painéis | Cada assunto tem a sua cor. Desligado, fica só o texto. |
| Ícones nas linhas dos painéis | O item de cada linha aparece antes do nome dela. |
| Baús com a cara do mod * | Baús, menus e inventário. Cor e fundo em /paiva, visual. |
| Tirar o vidro dos menus | Some com o vidro preto que só enche os menus. |
| Entrar no Hypixel pelo menu | Um botão no menu principal entra direto no servidor. |
| Aviso de versão nova | No menu e no chat. Em /atualizar você escolhe o que ele faz. |
| O que espera por você, no menu | Forja, Kat e eventos no menu principal, antes de entrar. |
| Visualizador de perfil | Use /pv e o nome do jogador. |
| Níveis além do máximo | Em /skills, o nível que você teria se o jogo não parasse. |
| Avisar nível além do máximo | No chat, quando você sobe um deles. |
| Esses níveis em números * | 61 no lugar de LXI. |
| Painel de skill | XP por hora e tempo até o próximo nível. |
| Aviso de eventos * | Um minuto antes da Dark Auction e do Jacob. |
| Cartela de bingo | O que falta. Abra a cartela uma vez. |
| Vida e mana | Duas linhas finas no lugar dos corações. |
| Meus bônus * | Biscoito, poção, bolos e flechas. |
| Veneno de flecha | Quanto resta de Toxic e Twilight, em Meus bônus. |
| Aviso de bônus acabando | Biscoito, bolos e flechas no fim. |
| Aviso de drop raro | O nome e quanto vale, como Warden Heart [+54m]. |
| Drop raro no centro | O item que caiu, animado, com o nome e o +valor. |
| Skeleton Master perfeito | O Chestplate 50/50 que cair na dungeon conta como drop RNG. |
| Animação do drop raro | Os itens correm na tela e param no que caiu. |
| Animação nos baús | Também ao abrir um baú de dungeon com item raro. |
| Sem fogo na tela | Tira o fogo que tapa a visão. |
| Tudo claro | Nenhum lugar escuro, nem de noite nem em caverna. |
| Sem náusea | A tela não gira. |
| Sem cegueira | Tira a névoa preta de cegueira e escuridão. |
| Modo escuro * | Escurece o mundo atrás dos painéis. Força: /escuro 1 a 80. |
| Bloco na mira | Contorno e cor no bloco que você está olhando. |
| Hora do céu * | Escolha com /ceu dia, /ceu noite ou /ceu normal. |
| Sem texturas do Hypixel * | Itens, cabeças, dicas e cores do texto como antes do pacote. |
| Sem fogo nos mobs | Quem está queimando não fica coberto de fogo. |
| F5 sem a frente | O F5 vai das costas direto para o normal. |
| Meu nick no F5 * | No F5, o seu nick aparece em cima da sua cabeça. |
| F5 atravessa parede * | A câmera não gruda em você. Contra as regras: pode dar ban. |
| Sem números de dano | Esconde todos os números que saltam ao bater. |
| Dano curto | 1.234.567 vira 1.2M. |
| Só dano crítico * | Esconde o número dos golpes normais. |
| Mobs sem vermelho * | O mob não pisca ao levar dano. |
| Esconder minha armadura * | Você vê a sua skin inteira. |
| F3 bonito | Tudo do F3 em partes, em português. /f3 ajusta. |
| F3 sem o resto | Com o F3 aberto, some placar, barra do topo e painéis. |
| F3 com movimento | O F3 entra e sai deslizando. |
| F3 sempre aberto * | Abre o F3 sozinho ao entrar em um mundo ou servidor. |
| Esconder a barra do topo * | A barra de boss do Minecraft, no SkyBlock. |
| Tirar a barra do boss morto | Quando ele morre e a barra do topo fica presa na tela. |
| Item menor na mão * | O item na mão tapa menos a tela. |
| Mão do seu jeito * | Tamanho, lugar, giro e golpe do item. /mao ajusta. |
| Arco curto sem puxar * | O arco que atira na hora fica parado na mão. |
| Sem água na tela * | Tira o azul que cobre a tela embaixo da água. |
| Zoom | Segure C para aproximar. A roda do mouse ajusta. |
| Câmera do seu jeito * | Distância e campo de visão. Contra as regras: pode dar ban. |
| Som da flecha * | Troca o som de acertar uma flecha. Escolha em /sons. |
| Som do Etherwarp * | Troca o som do Etherwarp. Escolha em /sons. |
| Etherwarp sem atraso | O som escolhido toca no clique, sem esperar o servidor. |
| Som de secret * | Toca quando um secret da sala é pego. Escolha em /sons. |
| Som do drop raro * | Toca o som que você escolher em /sons quando cai um RNG. |
| Som igual nos dois ouvidos * | Para quem joga com um lado do fone. |
| Drops maiores * | Os itens no chão aparecem maiores. |
| Cabeças maiores * | Nos baús, itens que são cabeças crescem. |
| Estrelas mestre em vermelho * | Como eram antes, no nome do item. |
| Lava com cara de água * | Só a aparência. Ela continua queimando. |
| Tempos soltos | Cubo do Ubik e queijo do Rat. |
| Moedas da sessão * | Quanto a bolsa mudou, no total e por hora. |
| Coleção | Quanto falta e quando sobe. Abra /collections uma vez. |
| Dia do lobby | Há quantos dias o servidor está aberto. Cada dia são 20 min. |
| Servidor * | TPS, ping, FPS e se ele travou. |
| Painel do grupo | Quem está no grupo, quem lidera e quem caiu. /pl atualiza. |
| Relógio * | A hora do seu computador na tela. |
| Relógio com segundos * | Mostra também os segundos. |
| Relógio de 12 horas * | 21:30 vira 9:30 PM. |
| Cliques por segundo * | Botão esquerdo e direito do mouse, só conta. |
| Nome do lugar | Aparece ao chegar em uma área nova. |
| Bordas com pouca vida | Ficam vermelhas abaixo de 30%. |
| Achar um NPC | /ir Kat desenha o caminho a pé até ele. |
| Relíquias da aranha | Marca as que faltam das 28 e lembra as que você já pegou. |
| Enigma Souls | As do Rift que faltam, e quantas você já tem. |
| Travar o mouse | /travarmouse ou uma tecla: a câmera fica parada na fazenda. |
| Lotação dos lobbies | Quantas pessoas há em cada Hub, no menu de escolher. |
| Fairy Souls * | As mais perto que faltam nesta ilha, e quantas você já tem. |
| Soulflow no placar | Embaixo das moedas. Sem ele no Tab, vem do seu perfil. |
| Tab list do mod | A do Hypixel, sem um texto passar por cima do outro. |
| Painéis sem se cobrir | O painel que cresce empurra o vizinho em vez de tapá-lo. |
| Rostos na tab list | O rosto de cada jogador ao lado do nome. |
| Textos em volta da tab list | O que o jogo escreve em cima e embaixo, como as poções. |
| Scoreboard do mod | A do jogo, com as mesmas linhas e cores, mais limpa. |
| Servidor na scoreboard | A linha com a data e o servidor em que você está. |
| Endereço na scoreboard * | A linha www.hypixel.net, no fim. |
| Entrou e saiu | Mostra o que entra e sai do inventário e dos sacks. |
| Meus números * | Speed, Ferocity e as pilhas da armadura. |
| Servidor fechando | Avisa quando o servidor vai reiniciar. |
| Expulso do SkyBlock | Avisa quando dá para entrar de novo. |
| Histórico de drops | /drops: valor, lugar e Magic Find. /listadrops: o que falta. |
| Prefeito e eleição | /prefeito: bônus de agora e votos. Avisa quando ele muda. |
| Inventário cheio | Avisa quando não cabe mais nada. Fora da dungeon. |
| Extrato de moedas | /extrato: de onde veio e para onde foi cada moeda, por dia. |
| Contar minhas chances | /azar: secas e chances de cada item, só neste PC. |
| Destaques | /highlights: guarda os seus melhores momentos, só neste PC. |
| Destaque: drops | Raros, os que você acompanha ou acima do valor escolhido. |
| Destaque: baús | Um baú aberto com margem acima do limite escolhido. |
| Destaque: recordes | Dungeon, Kuudra, slayer e corridas a pé. |
| Destaque: metas | Metas de moedas e desafios do dia concluídos. |
| Destaque: fim de seca | Quando sai um item que você acompanha em /azar. |
| Avisar ao guardar destaque | Uma linha curta, sem som. |
| Gravar os destaques * | Vídeo dos segundos antes. Só no Windows, e pede o seu ok. |
| Gravação leve * | 480p a 20 quadros, para computadores fracos. |
| Aviso de gravação na tela | Mostra quando grava e por que parou. |
| Apagar vídeos antigos * | No limite de espaço, tira os mais antigos. Favoritos ficam. |
| Exportar sem o meu nome * | Nos cards que você salva. |
| Exportar sem valores * | Esconde moedas e preços nos cards. |
| Exportar sem a data * | O dia não sai no card do destaque. |
| Retrospectiva do mês | /mes: horas jogadas, moedas, runs e drops do mês. |
| Próximo passo | /proximo: o que mais trava você agora e quanto custa. |
| Moedas da ilha | Brass e Pelts à vista, mesmo fora do placar. |
| Daltonismo: verde e vermelho * | Troca verde e vermelho do mod por azul e laranja. |
| Daltonismo: azul e amarelo * | Troca as cores que se confundem para quem não vê o azul. |
| Música por ilha * | Toca os seus arquivos .ogg. Use /musica para abrir a pasta. |
| Contador de carry | /carry Bia 5 1.2m. Conta e soma os pagamentos sozinho. |
| O que falta hoje | /hoje: Fetchur, comissões, experimentos e as suas tarefas. |
| Desafios do dia | /desafios: um pouco acima do que você costuma fazer. |
| Antes de sair | No Esc: forja vazia, Kat livre e o que falta hoje. |
| Pet na Kat | Avisa em qualquer ilha quando o pet fica pronto. |
| Central de tempos | /tempos: tudo o que você espera. A forja avisa em qualquer ilha. |
| Painel dos tempos * | As cinco esperas mais próximas, na tela. |
| Recados por lugar | /recado hub: vender pele. Aparece quando você chegar lá. |
| Lembretes | /lembrar 10m pegar minions |

### Desempenho

| Função | O que faz |
|---|---|
| Abertura rápida | Pula esperas ao abrir o jogo e ao trocar texturas. |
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
| Anotar congelamentos | Se a tela congelar, grava no log onde o jogo parou. |
| Diagnóstico de travadas | /travadas: quantas foram, de quem é a culpa e o que fazer. |
| Texturas paradas * | Água, lava, fogo e portais não se mexem. |
| Sem céu * | Sem sol, lua e estrelas. Fica uma cor só. |
| Sem nomes longe * | A mais de 20 blocos. Na dungeon eles ficam. |
| Jogadores simples * | Os outros sem armadura, capa e enfeites. |
| Jogadores transparentes * | Quem está a menos de 4 blocos não tapa a sua visão. |
| Esconder jogadores longe * | A mais de 24 blocos. NPCs continuam. |
| Mobs mortos somem na hora | Sem a queda e sem o nome com 0 de vida, até nos de forma humana. |
| Sem enfeites das classes | Na dungeon: fadas, Soul Weaver, tentáculos e farinha. |
| Esconder enfeites longe * | Itens, quadros e suportes. Tira os raios. |
| Esconder blocos especiais * | Cabeças, baús e placas a mais de 32 blocos. |
| Sem chuva * | Não desenha chuva nem neve. |
| Sem brilho nos itens * | Tira o brilho roxo de encantamento. |
| Economizar fora do jogo * | 15 FPS em outra janela e 4 minimizado. /fpsfundo 4 a 60. |
| Som baixo fora do jogo * | 20% do volume. Os avisos do PaivaSky continuam normais. |
| Chamar fora do jogo | O jogo pisca na barra quando algo precisa de você. |

## Regras do Hypixel: leia antes de usar

Nenhum mod é garantido pelo Hypixel; quem usa assume o risco. Este não joga, não mira e não clica sozinho, não altera o que vai para o
servidor, e cada aperto ou clique manda uma ação só, com oito exceções. "Cumprir pedidos sozinho", que vem ligada, manda comandos de grupo quando
alguém do seu grupo pede. "Shift arrastando", que vem ligada, manda um clique para cada item por onde o mouse passa. "Contar sozinho", que vem
desligada, escreve no chat do grupo sem você apertar nada. "Voltar ao grupo refeito", que vem ligada, aceita sozinho o convite do líder que
acabou de desfazer o grupo, se foi ele quem convidou você antes; de grupo do Party Finder, nunca. "Conversa automática com NPC", que vem desligada, escolhe a opção que continua a conversa. E o `/rp` manda um comando por pessoa, um a cada 0,6 segundo. "Proteger itens" segura só o seu próprio engano: o aperto de largar ou o clique de vender aquele item não acontece. "Travar erro" no terminal, no
aparelho e no enigma, que vêm desligadas, fazem o mesmo com um clique errado. E as opções "Contar..." da dungeon (Melody, Simon, pontuação e Mimic), que vêm
desligadas, escrevem no chat do grupo sem você apertar nada.

Algumas funções tocam em itens que as regras citam como não permitidos. Para correr menos risco, desligue-as no menu:

| Função | O que as regras citam |
|---|---|
| Rota de secrets, Baú do Mimic (depois de visto), Enigmas e Aparelhos do andar 7 | Ver através de blocos: a marca aparece atrás da parede. |
| Lugar das comissões, Rota das minas, Rota até o evento, Detector de metal, Fetchur e Puzzler, Mineshaft, Wishing Compass e Marcas nas Crystal Hollows | Ver através de blocos: a marca aparece atrás da parede. |
| Diana, Kuudra (caixas, entregas e pérolas), Relíquias do M7, Dicas do celeiro, Luta: Voidgloom (beacon) e Painel do End (Protector) | Ver através de blocos: a marca do lugar aparece atrás da parede. |
| Pesca (hotspots e lugares), Rift, Fairy Souls, Estufa, Floresta, Arachne e Dragões do M7 | Ver através de blocos: a marca do lugar aparece atrás da parede. |
| Mapas das Crystal Hollows, das Dwarven Mines e da dungeon | Minimapa. |
| Cumprir pedidos sozinho e Voltar ao grupo refeito | Automação: o comando sai sem você apertar nada. |
| Mandar o boss e o miniboss, ao nascer e mortos (quatro opções) | Automação: a mensagem sai sem você apertar nada. |
| Ligar para o Maddox sozinho | Automação: o comando sai sem você apertar nada. |
| **Conversa automática com NPC** (vem desligada) | Automação: a resposta sai sem você apertar nada. |
| **Mobs através da parede, Companheiros na parede** e **Morcegos através da parede** (vêm desligadas) | Ver através de blocos, e com o lugar exato de cada mob: é a função do mod que mais claramente fere as regras. Marca mobs com estrela, minibosses, morcegos, Fels, chaves e os Withers do F7. |
| **Mapa inteiro antes de abrir** e **Portas não descobertas** (vêm desligadas) | Ver através de blocos: mostra salas e portas que ninguém do grupo abriu ainda. |
| **Portas de vidro, Pilares de vidro, Sala atrás da porta** e **Revelar invisíveis** (vêm desligadas) | Ver através de blocos, ou ver o que o jogo esconde. |
| **ESP do Safari, Safari: companheiros** e **Hideyho: onde ele está** (vêm desligadas) | Ver através de blocos, ou ver o que o jogo esconde. |
| Travar erro no terminal, no aparelho e no enigma (vêm desligadas) | O mod segura um clique seu. |
| Contar o meu Melody, que o Simon quebrou, 270 e 300 e o Mimic ao grupo (vêm desligadas) | Automação: a mensagem sai sem você apertar nada. |
| F5 atravessa parede e Câmera do seu jeito (vêm desligadas) | Câmera mudada. |
| Marcar boss dos outros e Marcar seu boss e miniboss | Distância: a marca mostra quantos metros faltam até o boss. |

Sem as duas opções de "através da parede" ligadas, o contorno de mobs, chaves e bosses só aparece quando você está vendo. O de corpos é sempre assim.

Para preços e a lista de itens, o mod busca listas públicas em `api.hypixel.net` e `lb.tricked.dev`. Ao abrir a página de um item, ou parar o
mouse em cima dele, ele pergunta o histórico ao SkyCofl (`sky.coflnet.com`). Vai o código do item e, nos itens únicos, o número de identificação
daquele item, para achar a última venda. Ao criar um BIN de um item com melhorias, ele pergunta também os anúncios parecidos: vão o código do
item, as estrelas, se foi recombobulado e o nível do pet. O seu nome e o seu inventário não vão. Dá para desligar no menu, em Inventário.

O nome de quem você procura no `/pv` e o de quem entra no seu grupo vão para o nosso servidor de perfis (`paivasky.vercel.app`), que guarda a
resposta na memória por alguns minutos e nada em disco. Para não buscar quem entra no grupo, desligue "Quem entrou no grupo". Para não buscar
ninguém, feche o jogo e ponha `"profileServer": "off"` em `config/paivapack/opcoes.json`.

**Versão nova:** ao abrir o jogo, e a cada 6 horas, o mod olha a lista pública de versões no GitHub (`api.github.com`). Se saiu uma mais nova, ele avisa no
menu principal e uma vez no chat, com um botão que abre a página de download no navegador. Nada seu vai no pedido.
`/versao` confere na hora; dá para desligar em "Aviso de versão nova".

**Instalação automática (só na Completa, desligada de fábrica):** em `/atualizar` você pode deixar o mod baixar a versão nova e perguntar, ou instalar
quando o jogo fechar. Ele baixa do nosso GitHub, confere a assinatura e só então troca o próprio arquivo na pasta `mods`, com o jogo fechado. A versão
anterior fica guardada, e a mesma tela volta para ela. Se um launcher cuida do arquivo, o mod só avisa, para você não ficar com dois.

**Cartão no Discord:** com o Discord aberto no mesmo PC, o mod pede a ele para mostrar no seu perfil que você joga com o PaivaSky: a ilha ou
atividade, uma frase sobre o mod, a versão dele e há quanto tempo o jogo está aberto. Nunca o nick, as coins, o servidor nem quem está com você. O mod
fala só com o programa do Discord no seu PC; quem busca as imagens, no nosso site, é o Discord. Na primeira vez um aviso com botão de desligar aparece
antes, e nada é mostrado nos vinte segundos seguintes. Desligue quando quiser com `/cartaodiscord`, ou esconda só o lugar em "Cartão: dizer onde estou".

**Infos do item na busca:** ao apontar um item na busca do Bazar ou da AH, o mod lê o texto dele na lista pública do NotEnoughUpdates, no GitHub
(`raw.githubusercontent.com`). Vai só o nome do arquivo do item. Para não buscar, desligue "Infos do item na busca".

**Assistente:** só fala com o serviço que você escolheu, e só quando você pergunta. Vão a sua pergunta e o que estiver ligado em "O que ele pode ver": níveis dos
atributos, shards guardados, preços e o resumo do Safari. Antes da primeira pergunta, o mod mostra para onde vai e o que vai. O seu nick, o chat e o
inventário não vão, a não ser que você escreva isso na pergunta. A chave fica na memória do jogo ou, se você pedir, no Gerenciador de Credenciais do
Windows. Ela não vai para o arquivo de opções nem para nós. Outros mods abertos no mesmo jogo podem ler a memória: use uma chave com limite de gasto.

**Canal RNG do Discord:** vem ligado. Ao entrar no SkyBlock pela primeira vez, o mod avisa no chat, com um botão para parar, e nada é enviado antes desse aviso.
Cada drop raro manda ao nosso servidor o seu nick, o item, o valor, o Magic Find, o lugar, quantos deles você já teve e a versão do mod, e isso
aparece em um canal público. Para provar que a conta é sua, o jogo se apresenta à Mojang como faz ao entrar em um servidor; o nosso servidor não
recebe a sua sessão nem a sua senha. Para parar, use `/canalrng`. O que já foi publicado fica no canal: peça a remoção no próprio Discord.

O tradutor usa o MyMemory (`api.mymemory.translated.net`), um serviço grátis de fora. Nada é enviado até você clicar em Traduzir ou ligar
"Traduzir os outros sozinho". Vai só o texto da mensagem, sem o nome de quem escreveu, e o serviço pode guardar o que recebe: não traduza senhas nem dados
pessoais. São cerca de 5 mil letras por dia para cada internet, e a conferência em português do que você escreveu também conta; quando acaba, o mod avisa e tenta de novo depois.

Se outro mod já tiver calculadora na placa ou rolagem de descrição, desligue uma das duas para não aparecer em dobro.

## O que ficou de fora, e por quê

| Função de outros mods | Motivo |
|---|---|
| Clicar com o botão do meio em menus e terminais; impedir reroll ou colocar orbe | Muda ou bloqueia o clique que vai para o servidor. |
| Refazer o grupo, entrar, confirmar denúncia ou renovar passe sozinho | O jogo agiria sem você. |
| Alinhamento do Dojo e pérolas da Matriarch com compensação de ping | Precisa mandar pacotes extras. |
| Legion e Dolphin | Mede a distância de outros jogadores. |
| Rotas de corrida e percursos do Gunther | Não achei uma lista com licença que permita incluir. |
| Ajudas que dependem do desenho exato das cabeças, como as pérolas da Matriarch e parte da caça | Mesmo motivo. |
| Partículas, capas e armaduras especiais do SBE | Dependiam do servidor do SBE. |
| Lançar a vara, puxar o peixe e mandar mensagens de pesca sozinho | O jogo agiria sem você. |
| Contador de shards com importação, ficha de caça, Starlyn, cor da água e da lava por skin, chapéus | Pouco uso para o peso que teriam. |
| Autoclicker, abrir terminais sozinho, Etherwarp com o botão esquerdo | O mod clicaria por você. |
| Alavancas e botões com área de clique maior | Muda o que você consegue clicar. |
| Ilhas Infinite e Sand | São mapas para jogar sozinho, sem ligação com o Hypixel. |

## Mods incluídos

Vão sem nenhuma alteração, cada um com a sua licença: Fabric API (Apache-2.0), Sodium (PolyForm Shield 1.0.0), Lithium (LGPL-3.0),
FerriteCore (MIT), ImmediatelyFast (LGPL-3.0) e BadOptimizations. Todos estão no Modrinth.

## Licença e créditos

PaivaSky Pack, Copyright (C) 2026 uPaiva e os autores dos projetos abaixo. A licença é a GPL-3.0 (arquivo `LICENSE`), sem nenhuma garantia. Quem
repassar o `.jar` precisa repassar também o código, que vai em `paivapack-0.3.19-alpha-sources.jar`. O arquivo `AVISOS.md` diz o que foi modificado
e desde quando.

- **Rotas de secrets, salas e lugares dos secrets:** projeto [SecretRoutes](https://github.com/yourboykyle/SecretRoutes) (GPL-3.0), de yourboykyle,
  wyannnnn, Itplays e FlameOfWar, com a lista de secrets de Quantizr. Convertidos para um arquivo menor.
- **[Skyblocker](https://github.com/SkyblockerMod/Skyblocker) (LGPL-3.0):** a tela de personalizar itens inteira (código e imagens; o pincel é de yuflow), a ideia da busca do Bazar e da AH, as cabeças das pragas, lista de criaturas marinhas, dados dos enigmas e aparelhos da dungeon,
  formas dos fósseis, conta da Wishing Compass, dicas do celeiro, fábrica de chocolate, farol e machados da floresta, caminhos da Mirrorverse
  (de TylertheTurtled) e textos do chat e dos combates.
- **[SkyHanni](https://github.com/hannibal002/SkyHanni) (LGPL-2.1):** contas da pá e da seta da Diana, do DNA, das frutas do carnaval, da
  Arachne, do peso do dragão, da hora de matar os mobs do Watcher e do lobo possuído do Sven 5, e textos de slayer, Crimson Isle, Garden, Rift, menus e eventos, com os dos
  visitantes, do Composter, do concurso do Jacob, da Experimentation Table, do HOTM e dos shards.
  **SkyHanni-REPO (MIT):** o nível máximo de cada encantamento, os caminhos das Dwarven Mines e dos túneis de gelo, os lugares das relíquias do
  Spider's Den e das Enigma Souls, as moedas do prestígio, os itens que sobem encantamento e as rotas das
  corridas do Dungeon Hub, do Park, do End e do Rift. A lista de criaturas do mar foi conferida com a dela e com a do feesh.
- **[NotEnoughUpdates](https://github.com/NotEnoughUpdates/NotEnoughUpdates) (LGPL-3.0):** páginas do visualizador de perfil e a fórmula do peso
  de Senither. **NotEnoughUpdates-REPO (MIT):** cabeças e corantes da tela de personalizar, as frases em inglês do dicionário do jogo em português, receitas, encantamentos, atributos e o que cada um dá, acessórios, desenhos dos pets, medidor de slayer e
  lugares das Fairy Souls e dos NPCs, reforges do ferreiro, pedras de poder, estrelas e gemas, o que a Kat cobra por pet, a árvore do HOTM e as tabelas do servidor de perfis.
- **[SkyHelper-Networth](https://github.com/Altpapier/SkyHelper-Networth) (MIT), de Altpapier:** como o jogo guarda o que foi posto em cada item e a pedra de cada reforge.
- **[Riccio Fishing Utils](https://github.com/Ricciow/RiccioFishingUtils-Modern) (GPL-3.0) e [feesh](https://github.com/Sleepy-Panda/Feesh) (Apache-2.0):** funções e textos de pesca.
  Do feesh também: a ilha de cada criatura, os climas do Tab e o caminho da Nessie.
- **[I Hate Trophy Fishing](https://github.com/DeveloperGr3y/IHateTrophyFishing) (CC0-1.0), de DeveloperGr3y:** onde vem cada peixe e sapo troféu e os limites do garantido.
- **[NoammAddons](https://github.com/Noamm9/NoammAddons) (GPL-3.0):** mapa da dungeon, tempos do andar 7 e do Watcher, falas dos bosses, vida dos bosses na barra, portões e pilares do andar 7, dragões do M7, portas de vidro, mobs através da parede e invisíveis, mão, câmera e sons do seu jeito, pets em roda, painel do grupo, exceções da conversa com NPC (de quoi, GPL-3.0) e lugares
  das relíquias, dos cristais e das lanternas, e onde o teleporte não funciona.
- **[OdinClient](https://github.com/skies-starred/OdinClient) (BSD-3-Clause), de Starred:** os ajustes do Camera Helper. Os testes repetem os encaixes dele e do
  Odin para conferir que os mods convivem.
- **[Odin](https://github.com/odtheking/Odin) (BSD-3-Clause):** lugares e regras do Kuudra, textos da dungeon, respostas dos enigmas (caixas,
  lanternas do Creeper e perguntas), nomes e assinaturas das salas de enigma, regras do Livid, voo dos mobs do Watcher e ideias de desempenho. O texto da
  licença vai dentro do `.jar`.
- **[PackDisabler](https://github.com/Noamm9/PackDisabler), de Noamm e jcnlk (GPL-3.0):** o item que cada código era antes do pacote de texturas e as formas que mudam com o uso, na opção Sem texturas do Hypixel.
- **[Wiki do Hypixel SkyBlock](https://hypixelskyblock.minecraft.wiki/):** consultada para regras, fórmulas, números soltos e nomes de comandos do jogo. Nenhum texto
  e nenhuma tabela dela vão no mod, porque a licença dela (CC BY-NC-SA 3.0) não combina com a GPL-3.0. As chances de drop do `/azar` são números consultados nela em 26/12/2026.
- **SkyShards (MIT), de Campion:** a tabela de fusões de shards do /fusao, convertida para um arquivo menor.
- **sb-ui-kit (MIT), do SB Mod Menu:** o desenho do menu: cores, medidas, desenhos de pontos, comportamento do teclado e as regras da busca, reescritos em Java.
- **Minion_Calculator, de Herodirk (GPL-3.0):** os números de cada minion.
- **BetterF3 (MIT), de cominixo e TreyRuffy:** a ideia do F3 em partes, com lado, ordem e cor. Nenhum código foi copiado.
- **[Dungeon Run Tracker](https://github.com/vyriv/drt) (MIT):** a ideia do histórico com baús, o formato das linhas do Croesus e do Kuudra, e o arquivo
  dele, que dá para trazer. Nenhum código foi copiado.
- **BtrBz (LGPL-3.0), Bazaar Utils e CaribouStonks:** ideias do flipper e dos avisos de ordem. Nenhum código foi copiado.
- **[Athen](https://github.com/skies-starred/Athen) (BSD-3-Clause):** os tempos do casulo e da Vengeance. Nenhum código foi copiado.
- **Sparkling Mutuals (LGPL-2.1), de JohnCEO:** as regras do Critter Safari: os três modos, as quantidades, os lugares de cada criatura, as frases do servidor, o que os painéis mostram e a regra de vender ou virar essência, reescritas em Java. Pelo caminho dele vieram também o **SafariUtils (MIT)**, com os lugares dos montes e a ordem dos itens no chão, e o **Nebulune (BSD-3)**, com o jeito de reconhecer cada criatura, e o **Shiny Hunter (MIT)**, com os esconderijos do Hideyho. As melodias dos avisos, os textos, a ordem dos painéis e as categorias dos ajustes também vêm dele, com o visual do PaivaSky.
- **CritterMod (MIT):** lista de criaturas do Safari. **Divine-Golem (MIT) e GanKura (LGPL-3.0):** textos do End.
- **[SkyCofl](https://sky.coflnet.com):** histórico de preços e anúncios parecidos. **Hypixel:** bazar e lista de itens, com as essências e a força da magia de cada arma. **[MyMemory](https://mymemory.translated.net):** traduções.
- **Fonte Inter** (SIL Open Font License 1.1), de The Inter Project Authors. O texto da licença vai dentro do `.jar`.
- Os textos das licenças vão dentro do `.jar`, em `META-INF/licencas`.
- **[Surveyor](https://github.com/forenick/Surveyor) (LGPL-3.0), de forenick, e [waypointer](https://github.com/ethanrjs/waypointer) (GPL-3.0), de ethanrjs:** onde
  podem estar os corpos e os fósseis de cada Glacite Mineshaft. Do Surveyor também vem a medida do frio.
- **[Stray](https://github.com/camberX/Stray) (CC0-1.0), de camberX, e Odin (BSD-3-Clause):** os blocos que identificam cada lugar das Crystal Hollows.
- **[SkyOcean](https://github.com/meowdding/SkyOcean) (MIT):** a ideia da animação de drop raro. **[NoFrills](https://github.com/WhatYouThing/NoFrills) (GPL-3.0):** quanto tempo o portal
  do Mineshaft fica aberto. Nenhum código e nenhuma textura foram copiados.
- **SkyBlock Overhaul (Apache-2.0):** regras da Diana e as respostas da esfinge.
- **Ideias de função, sem código copiado:** SkyblockExtras, Adrift, Enhanced Storage e outros mods do Modrinth.
