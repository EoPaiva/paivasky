# PaivaSky

A lightweight Fabric mod for Hypixel SkyBlock on Minecraft 26.2, made for slow computers. One file covers information panels, inventory tools,
item prices, chat, and performance, with an interface of its own in Portuguese and English.

PaivaSky is free, open source, and not monetized. **It is not affiliated with, approved by, or endorsed by Hypixel.**

*Em português: o guia completo está em [LEIA-ME.md](LEIA-ME.md).*

![The settings menu](imagens/menu.png)

![The player profile screen, showing an invented player](imagens/perfil.png)

## Hypixel API usage

The mod itself never asks for, contains, or stores a Hypixel API key. From Hypixel, it only reads endpoints that need no key: the Bazaar and the public
SkyBlock item list.

The profile screen (`/pv <player>`) gets profiles from a small companion server, `paivasky.vercel.app`. Its code is in [servidor](servidor). This
is how it works:

- **When it reads:** a player opens a profile with `/pv`, compares two players, or sees the summary of someone who has just joined their dungeon
  party. There is no polling, no stat history, and no session tracking.
- **What it reads:** `/v2/skyblock/profiles`, `/v2/player` (rank), `/v2/guild` (guild name), `/v2/skyblock/garden`, and `/v2/skyblock/museum`.
- **What it returns:** only what the screen shows, such as skill levels, dungeon progress, items, and an estimated value. It is not a proxy of
  the Hypixel API and is not offered to other developers.
- **Cache:** results are kept in memory for a few minutes, shared by everyone who looks up the same player, and then dropped. Nothing goes to a
  database.
- **Limits:** a request limit per user, plus a global budget that follows the `RateLimit` headers Hypixel sends.
- **The key:** it lives only in the server's private settings. It is never in this repository, in the mod, or in any response.
- **Privacy:** each player's SkyBlock API settings are respected. Data a player has hidden is shown as hidden. Nicked players are not identified.

## What the mod does not do

It does not play, aim, or click for you. It does not change or delay what your game sends to the server, and each key press or click sends a single
action. There are two things to know:

- "Protect items" ignores your own drop key or sell click on an item you chose to protect.
- "Share by itself" writes an expensive drop in party chat without a press. It is off by default and is the only automatic message.

Hypixel does not approve any mod, and all use is at your own risk. Some features touch items that Hypixel's rules name as not allowed, such as
markers that stay visible behind walls. They are listed in [LEIA-ME.md](LEIA-ME.md#regras-do-hypixel-leia-antes-de-usar), and each one can be
turned off in the menu.

## Build

Requires Java 25.

```
./gradlew build
```

The mod is written to `build/libs`. In the game, open the menu with `/ps`.

## License and credits

GPL-3.0, see [LICENSE](LICENSE). PaivaSky builds on the work of other open source projects, including SecretRoutes, Skyblocker, SkyHanni, and
NotEnoughUpdates. The full list, with licenses, is in [LEIA-ME.md](LEIA-ME.md#licença-e-créditos).
