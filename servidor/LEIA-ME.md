# Servidor de perfis do PaivaSky

Ele guarda a chave da API do Hypixel, busca um jogador quando alguém abre o `/pv` e devolve só o que a tela mostra. Não tem banco de dados: cada
resposta fica na memória por cinco minutos. **Não tem ligação com o Hypixel.**

## Testar no seu PC

1. Guarde a chave em um arquivo chamado `chave.txt`, na pasta `.paivasky` do seu usuário do Windows.
2. Na pasta do projeto, com o Java 25 instalado, rode `./gradlew servidor`. Ele abre em `http://127.0.0.1:8080`, e só o seu PC consegue entrar.
3. Em `config/paivapack/opcoes.json`, na pasta do jogo fechado, ponha `"profileServer": "http://127.0.0.1:8080"`.
4. Abra o jogo e use `/pv nome`.

## Publicar na Vercel

O nosso está em `https://paivasky.vercel.app`, na conta pessoal. Para montar outro do zero:

1. **Conta pessoal:** entre na [Vercel](https://vercel.com/new) com o GitHub EoPaiva e confira o nome da conta no topo da tela. No plano Hobby é
   grátis para projetos sem fins lucrativos; no Pro, o uso acima do crédito do mês é cobrado.
2. **Importar:** escolha o repositório `EoPaiva/paivasky`. A Vercel encontra o `Dockerfile.vercel` sozinha; não mude o resto.
3. **Pôr a chave:** em Environment Variables, crie `HYPIXEL_KEY` e cole a chave. Não a coloque em nenhum outro lugar.
4. **Publicar e conferir:** depois do Deploy, abra o endereço do projeto com `/saude` no fim. Deve aparecer uma linha de texto. Em
   Logs, a linha de abertura mostra a "marca" da chave, que muda quando a chave muda e não a revela.
5. **Ligar o mod:** ponha esse endereço em `ADDRESS`, no arquivo `PlayerSource.java`, e gere o `.jar` de novo.

### Canal RNG do Discord

1. No Discord, abra as configurações do canal, entre em Integrações, Webhooks, e crie um. Copie o endereço dele.
2. Na Vercel, em Settings, Environment Variables, crie `DISCORD_RNG` e cole o endereço. Quem tem esse endereço escreve no canal: não o ponha em
   nenhum outro lugar.
3. Publique de novo. Em Logs, a linha de abertura diz "com o canal RNG".

Sem essa variável, o resto funciona e o canal fica desligado. Para trocar um endereço que vazou, apague o webhook no Discord e crie outro.

A chave de desenvolvimento vence em poucos dias. Para uma que não vence, crie um pedido do tipo Personal em
[developer.hypixel.net](https://developer.hypixel.net), com o endereço `https://github.com/EoPaiva/paivasky`. Para trocar a chave, mude
`HYPIXEL_KEY` em Settings, Environment Variables, e publique de novo.

Depois de importado, cada envio ao GitHub publica o servidor outra vez.

## O que esperar

- **Descanso:** a Vercel desliga o servidor após 5 minutos sem uso. A primeira busca depois disso demora mais, e o mod avisa.
- **Em teste:** a Vercel ainda chama de beta o recurso que roda este servidor.
- **Cópias:** com muito uso, a Vercel pode abrir mais de uma cópia. Cada uma conta os limites por pessoa separadamente, mas todas obedecem ao que o
  Hypixel informa em cada resposta.
- **Limites:** cada pessoa faz até 120 pedidos por minuto, e só 20 deles podem gastar a chave. O servidor para antes de estourar o limite do
  Hypixel.
- **Chave vencida:** a tela mostra "Chave vencida". O resto do mod continua funcionando.
- **Privacidade:** o que o jogador esconde nas opções do SkyBlock continua escondido.

## Endereços

| Pedido | Resposta |
|---|---|
| `/v1/account/{nome}` | O código do jogador e os perfis dele. |
| `/v1/rank/{jogador}` | Rank, guilda e total de secrets. |
| `/v1/profile/{jogador}/{perfil}` | O perfil, já no formato da tela. |
| `/v1/profile/{jogador}/{perfil}/bag/{lugar}` | Os itens de um inventário. |
| `/v1/profile/{jogador}/{perfil}/garden` e `/museum` | O Garden e o museu. |
| `POST /v1/rng` | Um drop raro para o canal do Discord. O servidor confirma a conta com a Mojang (`hasJoined`) antes de publicar. |

Cada conta publica até 15 drops por hora. A conta é conferida, mas o drop em si é o que o jogo dela disse: uma pessoa com um mod alterado ainda
pode inventar um drop no próprio nome.

Só responde ao PaivaSky. Ele não é um atalho para a API do Hypixel nem é oferecido a outros programas.

## Créditos

Níveis, bestiário, museu e outros números em `dados/tabelas.json`: **NotEnoughUpdates-REPO** (MIT, Moulberry) e as listas públicas do Hypixel. Para
atualizar, use `ferramentas/servidor.py`.
