# Servidor de perfis do PaivaSky

Ele guarda a chave da API do Hypixel, busca um jogador quando alguém abre o `/pv` e devolve só o que a tela mostra. Não tem banco de dados: cada
resposta fica na memória por cinco minutos. **Não tem ligação com o Hypixel.**

## Testar no seu PC

1. Guarde a chave em um arquivo chamado `chave.txt`, na pasta `.paivasky` do seu usuário do Windows.
2. Na pasta do projeto, com o Java 25 instalado, rode `./gradlew servidor`. Ele abre em `http://127.0.0.1:8080`, e só o seu PC consegue entrar.
3. Em `config/paivapack/opcoes.json`, na pasta do jogo fechado, ponha `"profileServer": "http://127.0.0.1:8080"`.
4. Abra o jogo e use `/pv nome`.

## Publicar no Render

1. **Chave que não vence:** em [developer.hypixel.net](https://developer.hypixel.net), crie um pedido do tipo Personal, com o endereço
   `https://github.com/EoPaiva/paivasky`. A chave de desenvolvimento vence em poucos dias.
2. **Criar o servidor:** no [Render](https://dashboard.render.com), escolha New, Blueprint, e aponte para o repositório. Ele lê o `render.yaml`.
3. **Pôr a chave:** o Render pede o valor de `HYPIXEL_KEY`. Cole lá, e em nenhum outro lugar.
4. **Conferir:** quando terminar, abra o endereço que ele mostrar, com `/saude` no fim. Deve aparecer uma linha de texto.
5. **Ligar o mod:** ponha esse endereço em `ADDRESS`, no arquivo `PlayerSource.java`, e gere o `.jar` de novo.

Para trocar a chave depois: no serviço, abra Environment, mude `HYPIXEL_KEY` e salve.

## O que esperar

- **Sono:** no plano grátis, o servidor dorme após 15 minutos sem uso. A primeira busca depois disso demora perto de um minuto, e o mod avisa.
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

Só responde ao PaivaSky. Ele não é um atalho para a API do Hypixel nem é oferecido a outros programas.

## Créditos

Níveis, bestiário, museu e outros números em `dados/tabelas.json`: **NotEnoughUpdates-REPO** (MIT, Moulberry) e as listas públicas do Hypixel. Para
atualizar, use `ferramentas/servidor.py`.
