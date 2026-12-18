![Gacha Time! • Minecraft 1.21.1 • Fabric and NeoForge](docs/gacha-time/cover.jpg)

**Which banner are you saving for?** Finish quests, collect wishes and watch for your favourite Pokémon to take the spotlight. Check the odds and your pity counter before you spend a wish.

**Playing CobbleGacha Expanded 4.3?** You’ll need Cobblemon for that release. The GIFs below preview **Gacha Time! 1.0**, including the new option to play with items alone.

## Watch the crystal change colour

Follow a meteor through the clouds, watch the Astral Loom shatter or tear open a five-card pack. The pack saves its best card for last.

![A wish becomes a meteor, a crystal shatters and a card pack opens](docs/gacha-time/wishes.gif)

## Fill the gaps in your collection

Find a new Pokémon on a banner and its card joins your gallery. Inspect its IVs, browse 171 type designs and earn wishes as you complete regional goals.

![Eevee turns over in a five-card pack and opens for a closer look](docs/gacha-time/cards.gif)

## Give a favourite companion another star

With a supported companion mod, duplicate pulls become Star Fragments. Light all six stars to unlock bonuses for that companion.

![Six stars light up around a companion as her bonuses grow](docs/gacha-time/stars.gif)

## Build an arcade with friends

Pick from 20 gacha and claw machines. Stock a cabinet with your own prizes, then invite friends to try their luck.

![Five themed machines in a Minecraft arcade](docs/gacha-time/arcade.gif)

## Make the next event yours

Choose featured rewards, set their rates and schedule the next banner from inside Minecraft. Play with items, Pokémon, companions or a mix of all three.

![Selecting featured rewards and scheduling banners in the editor](docs/gacha-time/editor.gif)

[Modrinth](https://modrinth.com/mod/gacha-time) · [Installation](#install) · [Commands](#commands) · [Server guides](#guides)

## Requirements

These requirements apply to the **Gacha Time! 1.0 preview**. The development builds still use the earlier 5.0.0-alpha version numbers. Back up your world and configuration before testing.

| | NeoForge | Fabric |
| --- | --- | --- |
| Minecraft | 1.21.1 | 1.21.1 |
| Java | 21 | 21 |
| Loader | NeoForge 21.1.265 or newer | Fabric Loader with Fabric API |
| Also needed | Kotlin for Forge 5.10 or newer | Fabric Language Kotlin 1.13.6 or newer |
| Cobblemon (optional) | 1.8 | 1.7.3 to 1.8 |

## Install

1. Download the jar for your loader. The NeoForge and Fabric jars are not interchangeable.
2. Put it in the `mods` folder together with the required dependencies above. On a server, every player needs the same version too.
3. Start the game and press **G**, or type `/gacha`.
4. The first time, an operator picks what the gacha is about: **Items**, **Cobblemon**, **Waifu** or **Mixed**.

## Gacha modes

| Mode | Rewards |
| --- | --- |
| Items | Items from Minecraft and other mods |
| Cobblemon | Pokémon and items |
| Waifu | Companions from supported companion mods, and items |
| Mixed | All of these together |

Banners, quests and cards follow the mode, and banners that do not fit it wait until it changes.

## Features

**For players**
- Banners with four kinds of wishes, pity and a 50/50 for featured rewards.
- Three showcase animations: Cosmic Capture, Astral Loom and Card Opening.
- A Card Gallery that fills up as you collect. Every legendary and every Pokémon of a region has a reward of its own.
- Constellations, which make a companion stronger when you win her again.
- Daily, weekly, monthly and event quests, daily rewards, a shop and rankings.
- 20 gacha machines to place in the world, which players can also run themselves.
- Settings for graphics, animations, music and sound.

**For server owners**
- In-game editors for banners, rewards, quests, shops, schedules, events and chest loot.
- Nearly 100 ready-made banners that match the mods you have installed.
- A banner simulator that shows the odds without spending anything.
- Separate permissions for moderators, with or without LuckPerms.
- An optional web panel, and optional PostgreSQL storage for wallets shared between servers.

## Supported mods

These integrations are optional in the preview. WaifuCraft and Evo Waifu Companions are NeoForge-only.

- **Pokémon:** Cobblemon, Mega Showdown and many add-ons. See the [list of banner sets](BANNER-SETS.md).
- **Companions:** Gacha Odyssey, WaifuCraft, Touhou Little Maid and Evo Waifu Companions.
- **Others:** Armourer's Workshop for skins, and FTB Quests.
- Hooks for Radical Cobblemon Trainers are included but have had little testing.

## Commands

| Command | What it does |
| --- | --- |
| `/gacha` | Opens the menu |
| `/gachabanner editor` | Opens the banner editor |
| `/cobblegacha events` | Opens the event manager |
| `/cobblegacha simulate` | Opens the banner simulator |
| `/cobblegacha permissions` | Gives players access to single editors |

Operators of level 2 and players with the right permission can use the editors.

## Guides

- [Default banners](BANNER-SETS.md)
- [Card collection and its rewards](CARD-COLLECTION.md)
- [Quests](QUESTS.md)
- [Gacha machines](MACHINE-FUNCTIONALITY.md)
- [Events and simulator](EVENTS-AND-SIMULATION.md)
- [Permissions](PERMISSIONS.md)
- [Web panel and shared wallets](ADMIN-PREVIEW.md)

## Where things are saved

- Settings: `config/cobblegacha`
- Wallets, collections and other player data: in the world folder

Back up both before you update. Moving a world from one loader to the other has not been tested.

## Known limits

- Large servers with many players at once have not been tested yet.
- Upgrading from much older versions has had little testing, so try it on a copy of your world first.

## Building

You need JDK 21. On Windows, run this in the project folder:

```powershell
powershell -ExecutionPolicy Bypass -File tools/Get-BuildDependencies.ps1
.\gradlew.bat build
```

The first command downloads the pinned dependencies and checks them against `migration/dependencies.json`. The second one runs the unit tests and puts the NeoForge jar in `build/libs`.

On Linux or macOS, run the first script with PowerShell 7, then `chmod +x gradlew` and `./gradlew build`. Without PowerShell, download these files into `vendor/` yourself:

| Save as | Download |
| --- | --- |
| `cobblemon-neoforge-1.8.0.jar` | [Cobblemon NeoForge 1.8.0](https://cdn.modrinth.com/data/MdwFAVRL/versions/2oL01rSF/Cobblemon-neoforge-1.8.0%2B1.21.1.jar) |
| `rctapi-neoforge-1.21.1-0.15.2-beta.jar` | [RCT API 0.15.2](https://cdn.modrinth.com/data/CBfM2yw7/versions/zpphgptV/rctapi-neoforge-1.21.1-0.15.2-beta.jar) |
| `rctmod-neoforge-1.21.1-0.18.1-beta.jar` | [RCT Mod 0.18.1](https://cdn.modrinth.com/data/lRwTUnD7/versions/qyxrdzND/rctmod-neoforge-1.21.1-0.18.1-beta.jar) |

The Fabric jar is made from the same code by `tools/build-fabric-admin.py`. It also needs the older Fabric Alpha59 source tree, which is not in this repository.

To try changes, use `gradlew.bat runClient` and `gradlew.bat runServer`. They keep their files in `run-client` and `run`, away from your own game.

## Credits and license

Gacha Time! (formerly CobbleGacha Expanded) is a fork of [CobblemonServerUtils](https://github.com/viniciusmorenorogato-crypto/CobblemonServerUtils) by **vinic**. It keeps the internal mod id `cobbleserverutils`, which is also used in existing configuration paths.

The code is released under the [MPL-2.0](LICENSE). The original parts stay under the MIT license. See [NOTICE.md](NOTICE.md) and [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) for details. Pokémon, Minecraft and other names and characters belong to their owners, and this is not an official product of any of them.
