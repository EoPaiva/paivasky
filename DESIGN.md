# PaivaSky Pack

Pacote leve para jogar SkyBlock em PCs fracos. Um `.jar`, com o Fabric API e os mods de desempenho dentro.

- **Teclas:** cada aperto manda um comando, só no Hypixel e sem tela aberta. Segurar não repete. A tecla escolhida vale no
  lugar da ação do Minecraft. Vale a mesma tecla em todas as ilhas.
- **Chat:** o CompactChat, com a mesma regra de antes.
- **Inventário:** 14 botões de comando com ícone, e as quatro peças de equipamento e o pet na lateral. O mod só sabe o que
  você já mostrou a ele: abra `/equipment` e `/pets` uma vez.
- **Pesquisa:** barra nos baús e no inventário. Destaca pelo nome do item e escurece o resto; o texto continua ao trocar de baú.
- **Outros baús:** guarda, por perfil, o que há em cada página aberta do Ender Chest e das mochilas.
- **Valor do baú:** preço de venda no bazar ou menor leilão, sem encantamentos. Busca só ao abrir um baú, no máximo a cada 10 min.
- **Tempo das habilidades:** lê a descrição do item e a barra de ação; o aviso "on cooldown for" do servidor corrige.
- **Coordenadas:** clique marca só para você. As da party e do co-op marcam sozinhas. Máximo de 20, por 3 minutos.
- **Boss de slayer:** um botão no chat quando o boss nasce; sem o clique, nada é enviado.
- **Boss dos outros:** lê a placa "Spawned by" de quem está à vista. Marca de qualquer jogador, não só da party, e não envia nada.
- **Desempenho:** só deixa de desenhar ou muda opções de vídeo, com cópia das anteriores. Desligado de fábrica.
- **Menu:** categorias à esquerda, um cartão por função à direita e pesquisa no topo, como o do SkyHanni. Nada foi copiado dele.
- **Leve:** por quadro, só as marcas e os tempos de habilidade ativos, além do inventário, dos baús e do menu.
- **Fora:** vários comandos por tecla, repetição e temporizador, porque isso é macro. EntityCulling, porque a licença não deixa
  claro que pode ir dentro de outro mod.

Alternativas descartadas: juntar tudo no PaivaSky (levaria a SkyblockAPI, de 5 MB, para quem só quer as teclas) e um mod por
função (mais arquivos para instalar e atualizar).

## O novo SBE: um mod só, com o mais usado de cada um

Juntar em um pacote o que as pessoas mais usam no SBE, SkyHanni, Skyblocker, SecretRoutes e Riccio Fishing Utils, com visual próprio e o
menor custo possível. As funções são refeitas; nada vem do `.jar` do SBE, que é fechado.

### Regra que manda em todas: nada que possa dar ban
O Hypixel permite mods de desempenho, visual, informação na tela e brilho, e proíbe o que dá vantagem significativa. O texto
não cita cada função, então uma função só entra se couber em um destes casos:

1. organiza o que o servidor **já mostrou a este jogador** (chat, tab, placar, barra de ação, descrição do item);
2. calcula tempo ou média a partir disso;
3. muda só o visual ou deixa de desenhar algo;
4. manda **um** comando ou mensagem **por clique ou aperto** do jogador.

5. mostra dados públicos e fixos do mapa ou a resposta de um enigma, como os mods públicos já fazem (rota de secrets, detector
   de metal, Fetchur). O dono do projeto decidiu incluir este caso; o Hypixel não garante nenhum mod.

Contorno de mobs, corpos e bosses só aparece com **linha de visão**: nunca através da parede.

Quatro funções tocam em itens que as regras do Hypixel citam (minimapa, ver através de blocos, distância): o mapa das Crystal Hollows, a
rota de secrets, as marcas de mineração e a marca do boss dos outros. O dono do projeto foi avisado e decidiu mantê-las completas em
2026-12-23. Cada uma tem a sua chave no menu, e o LEIA-ME diz isso a quem instala.

Fora: qualquer coisa que jogue, clique ou mande mensagem sozinha, área de clique maior, bloqueio ou alteração de pacotes.

As rotas vêm do SecretRoutes, então o pacote usa a licença GPL-3.0 e o código acompanha o `.jar`.

### Custo e visual
- O tab e o placar são lidos em um lugar só, duas vezes por segundo; os mobs, cinco vezes. Tudo dividido entre as funções. Função desligada
  não trabalha.
- Painéis guardam o texto pronto e só refazem quando as linhas mudam; por quadro, só desenham.
- Visual próprio, sem imitar o Minecraft: fonte Inter, branco e cinza, sem caixa e sem fundo de fábrica. O jogador arrasta cada painel e muda o
  tamanho. O lugar é guardado como fração da tela.
- Números com ponto (12.5k), nos dois idiomas.
- O editor de painéis mostra um grupo por vez (dungeon, mineração, pesca...): com mais de sessenta painéis, todos juntos não dá para ler.
- O lado direito para onde o canto de baixo começa e abre outra coluna, para um painel nunca cobrir outro.
- Quem ouve sons e partículas do servidor fica isolado: um erro ali faria o jogo cair do servidor.

Versão 1.4.0, medida em 2026-12-23 neste PC, com 60 mobs e 60 placas na tela, 120 quadros por caso, do começo do tick até o fim do desenho da tela (sem a placa
de vídeo), com o modo desempenho desligado. Mediana por quadro:

| Cena | Tudo desligado | De fábrica | Tudo ligado |
|---|---|---|---|
| Dungeon | 1.45 ms | 1.29 ms | 1.45 ms |
| Dwarven Mines | 0.92 ms | 0.96 ms | 0.99 ms |

A diferença de fábrica está dentro da variação da medida. Falta medir em um PC fraco. Para repetir: `PARTES=W bash jogo.sh`.

### Conferência com a lista do SBE
As opções da lista oficial foram comparadas uma a uma com as deste pacote; muitas são só a cor ou o tamanho da mesma função. O que ficou de
fora está no LEIA-ME, com o motivo.

### Mods pequenos (1.4.0)
As funções vieram da comparação com o SkyHanni, o Skyblocker, o NEU antigo, o Riccio, o SkyCofl e os mods menores do Modrinth. De licença aberta,
o código ou os dados entraram com crédito; de licença fechada, só a ideia. Textos do wiki do Hypixel ficaram fora: a licença proíbe uso junto da
GPL-3.0. O que ficou de fora está no LEIA-ME, com o motivo.

### Perfil dos jogadores (1.5.0)
- O mod nunca pede chave da API do Hypixel: ela fica em um servidor nosso (`servidor/`), que devolve só o que a tela mostra. Com `off` no
  lugar do endereço, nenhum pedido é feito e a tela mostra um exemplo.
- **Um pedido por vez, e só o que alguém vai ver:** rank, Garden e museu são buscados quando a página abre.
- **O servidor diz o que existe e o mod faz a conta:** o patrimônio usa os preços que o mod já tem, sem outra fonte. Encantamentos que sobem com o
  uso contam um livro só, e cosméticos ficam fora do total, porque o preço pedido por eles quase nunca vira venda.
- **Limites:** por casa (em IPv6, o começo do endereço), por pessoa no gasto da chave e pelo que o Hypixel informa em cada resposta.
- Diferença conhecida: o marco do bestiário pode sair até 3% abaixo do jogo, porque a lista de criaturas é de outro projeto e atrasa um pouco.
