# CobbleGacha Expanded — 4.0

**A configurable Pokémon gacha, quest and reward system for Cobblemon, now with physical gacha and claw machines.**

Build your collection through themed banners, earn wishes from quests and exploration, or create an arcade with your own prizes. Server owners can manage banners, shops, quests, machines and the economy through in-game editors, with optional web administration and multi-server PostgreSQL support.

![Twenty themed gacha and claw machines](https://raw.githubusercontent.com/wiki/mcgaming251-eng/CobbleGacha-Expanded/media/release40/machines-collection.png)

[**Full wiki and setup guides**](https://github.com/mcgaming251-eng/CobbleGacha-Expanded/wiki) · [**4.0 walkthrough and GIFs**](https://github.com/mcgaming251-eng/CobbleGacha-Expanded/wiki/Release-4.0)

## Physical machines with real rewards

4.0 adds **ten gacha machines and ten claw machines**, each with its own themed details, animated mechanism, scrolling LCD sign, lights and positional sound effects. Craft a Raspberry Pi Pico Board, build a cabinet, then use dyes to change its theme. A tripwire hook converts a gacha machine into its matching claw design.

![Animated gacha machine](https://raw.githubusercontent.com/wiki/mcgaming251-eng/CobbleGacha-Expanded/media/release40/gacha-animation.gif)

![Animated claw machine](https://raw.githubusercontent.com/wiki/mcgaming251-eng/CobbleGacha-Expanded/media/release40/claw-animation.gif)

Right-click the **lower rear vents** for first-time setup:

- **Admin Mode:** operators configure generated item/Pokémon rewards, weights, quantities and accepted payment. Supply can be unlimited or limited, with manual, daily, weekly or monthly restocking.
- **User Mode:** players deposit their own items and Pokémon, choose payment tokens and run a machine protected by a service PIN. Every machine keeps separate stock and collected payments.
- **Gacha UI Access Mode:** the machine opens the regular Wish Collection menu.

Save configurations as templates or make copies without duplicating valuables. Shift-right-click the front for the scrolling **Prize Arcade**, showing reward chances, remaining stock and Pokémon information. Matching Pokémon can be grouped with statistic ranges. A paid machine stays locked until the pending reward is collected.

![Prize Arcade and remaining stock](https://raw.githubusercontent.com/wiki/mcgaming251-eng/CobbleGacha-Expanded/media/release40/prize-arcade.gif)

Operators also get a machine directory with owners, dimensions and coordinates, teleport controls, individual disabling and a global machine switch. Operator-controlled cabinets are protected from ordinary player breaking.

## Banners, wishes and guarantees

- Run themed Limited banners alongside a permanent banner, with manual schedules or automatic rotation.
- Select Gacha, Solar, Lunar or Verdant Wishes per banner, with persistent banks and a cycling wish display.
- Configure Epic, Ultra and Legendary pity, featured Pokémon 50/50 guarantees, Global/Wish Type pity sharing and per-wish thresholds.
- Set optional **per-banner rarity weights** for Common, Rare, Epic, Ultra and Legendary rewards. Pity and featured guarantees still apply.
- Edit Pokémon/item pools, quantities, rate-ups, IV rules, wish type, artwork and animations in-game. Copy working items from either hand to preserve their persistent custom and modded components.
- Use built-in backgrounds or your own uploaded artwork, with separate modern/legacy framing and live previews.

**Cosmic Capture** supports single and ten-pulls with cosmic reveals. **Pack Opening** supports single and five-pulls with sequential cards, rarity colours, Pokémon/item previews, music and effects. The celestial menu and legacy menu remain available. Client wish rendering offers animated, static and legacy 2D modes.

## Quests, shops and exploration

Daily, Weekly, Monthly and Event quests reward Pokémon activities and ordinary play. The Quest Workshop supports objectives, filters, schedules, selected wish types, currencies, items and Pokémon, with a recurring wish-reward budget tool.

Spend **Wishlight** and **Wishprism** in the configurable exchange, or convert **160 Wishstone into one selected wish**. Automatic rate-up Pokémon offers remain automatic; optionally set individual Pokémon or rarity prices inside the banner editor. Built-in wish offers have configurable prices, per-offer limits, shared purchase budgets and weekly/monthly refresh cycles.

![Individual rate-up Pokémon Wishprism prices](https://raw.githubusercontent.com/wiki/mcgaming251-eng/CobbleGacha-Expanded/media/release40/prices.png)

Chest Loot adds configurable Gacha items to compatible structure loot tables, including detected modded chest tables. Use editable presets, item filters and a read-only **Chest Simulator** to check results. Rankings compare banked wishes and recorded luck statistics; operators can search players, inspect banks and manage balances. Public rankings can be disabled independently. Daily rewards and the Potential Prism provide additional reward options.

## Optional web admin and server networks

The web panel separates banners, banks, economy, quests, pity, Prism, chest loot, network settings and **Accounts**. Use named logins or the configured recovery token, with reviewed changes and clear local/network scope.

Optional **PostgreSQL** support shares banks and selected settings/progress across participating Minecraft servers. Choose sync categories in the generated `config/cobblegacha/network-sync.json`; a Velocity add-on is not required. Both SQL and web administration remain optional.

[Web panel setup](https://github.com/mcgaming251-eng/CobbleGacha-Expanded/wiki/Web-Admin) · [Network and SQL setup](https://github.com/mcgaming251-eng/CobbleGacha-Expanded/wiki/Network-Sync-and-SQL)

## Getting started

**Minecraft 1.21.1 · Java 21 · Fabric or native NeoForge.** Install the file and dependencies matching your loader and Cobblemon version. Fabric uses Fabric API and Fabric Language Kotlin; native NeoForge uses Cobblemon for NeoForge and Kotlin for Forge, without Sinytra Connector. Install matching CobbleGacha versions on client and server.

Press **G** by default, or use `/gacha` / `/gachamenu`. Operators can open **Editor** from the menu. For physical machines, see the [crafting and dye recipes](https://github.com/mcgaming251-eng/CobbleGacha-Expanded/wiki/Machine-Crafting) and [machine guide](https://github.com/mcgaming251-eng/CobbleGacha-Expanded/wiki/Gacha-and-Claw-Machines).

Back up the world and configuration before upgrading. Configuration lives in `config/cobblegacha/`; preserve world data as well. Legacy utility commands `/home`, `/sethome` and `/rtp` have been removed; gacha commands remain.

Media is actual gameplay from an isolated 4.0 test world. Displayed odds, balances and stock are examples. GIFs and the edited overview are silent.

## Credits and license

CobbleGacha Expanded is a heavily expanded fork of **Gacha and Server Utils / Cobblemon Gacha (Genshin Based)** by **vinic**. [Original project](https://www.curseforge.com/minecraft/mc-mods/cobblemon-gacha-genshin-based).

Expanded releases use **MPL-2.0**, with the upstream MIT license and attribution retained for inherited material.
