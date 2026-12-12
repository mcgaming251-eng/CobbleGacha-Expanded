from pathlib import Path
W=Path(__file__).resolve().parents[3]/'wiki40'
BASE='https://raw.githubusercontent.com/wiki/mcgaming251-eng/CobbleGacha-Expanded/media/release40/'
def write(name,text): (W/name).write_text(text.replace('{MEDIA}',BASE),encoding='utf-8')

write('Home.md','''# CobbleGacha Expanded 4.0

**Minecraft 1.21.1 · Fabric and native NeoForge · Java 21**

Build a collection through configurable Pokémon and item banners, earn wishes from quests and exploration, and run physical gacha or claw machines in your world. Operators can manage the economy in-game or use the optional web panel and PostgreSQL network sync.

![The twenty gacha and claw machine designs in 4.0]({MEDIA}machines-collection.png)

[**4.0 walkthrough and new features**](Release-4.0) · [**Machines: setup and operation**](Gacha-and-Claw-Machines) · [**Crafting recipes**](Machine-Crafting) · [**Media gallery**](Feature-GIF-Gallery)

## New in 4.0

- Twenty physical machines: ten gacha designs and ten matching claw designs, with animated mechanisms, scrolling LCD signs, lights and positional sounds.
- Admin-generated prizes, player-stocked machines protected by a service PIN, or a machine that opens the regular Wish Collection UI.
- Item and Pokémon loot tables, weighted chances, exact payment tokens, separate stock and collected payments for every machine, templates and configuration copies.
- A scrolling Prize Arcade showing rewards, chances, remaining stock and Pokémon statistics. Operator stock can be unlimited, limited, manually restocked or refreshed daily, weekly or monthly.
- An operator machine directory with coordinates, teleport, individual disable and a global machine switch.
- Per-banner rarity weights and individual **rate-up Pokémon** Wishprism prices, while retaining automatic shop generation.
- Expanded item editing with quantities, hand-copying and persistent modded item components.
- Optional PostgreSQL sharing and a web administration panel with separate sections and named accounts.
- A craftable Raspberry Pi Pico Board, machine recipes, dye conversions and gacha-to-claw conversion.

## Player and operator guides

| Players | Operators |
|---|---|
| [Quick Start](Quick-Start) | [Banner Editor](Banner-Editor) |
| [Gacha and banners](Gacha-System-and-Banners) | [Banner rates, prices and item components](Banner-Customization) |
| [Physical machines](Gacha-and-Claw-Machines) | [Machine directory and controls](Gacha-and-Claw-Machines#operator-controls) |
| [Machine crafting](Machine-Crafting) | [Reward pools and default repair](Banner-Reward-Pools) |
| [Cosmic Capture and Pack Opening](Pull-Cinematic-and-Reward-Cards) | [Background library](Banner-Backgrounds) |
| [Wishes and currencies](Wish-Bank-and-Currencies) | [Pity settings](Pity-and-Guarantee) |
| [Wish Exchange](Wish-Exchange) | [Shop Editor](Shop-Editor) / [Auto Shop](Auto-Shop-Management) |
| [Quests](Quest-System) | [Chest Loot and Simulator](Chest-Loot-and-Simulator) |
| [Rankings](Rankings-and-Admin-Banks) | [Player banks](Rankings-and-Admin-Banks) |
| [Potential Prism](Potential-Prism) | [Web Admin](Web-Admin) / [Network Sync](Network-Sync-and-SQL) |

Install matching client/server versions and back up the world before upgrading. See [Compatibility and Updating](Compatibility-and-Updating). Media uses an isolated demonstration world; its balances, odds and stock are examples.
''')
write('Release-4.0.md','''# 4.0 — Machines and server management

4.0 brings physical gacha and claw machines to CobbleGacha Expanded, alongside deeper banner/economy controls and optional network administration. Both **Fabric and native NeoForge** target Minecraft 1.21.1 and Java 21.

[Watch/download the edited 4.0 overview]({MEDIA}overview.mp4) · [All new media](Feature-GIF-Gallery)

## Physical machines

![Animated gacha machine]({MEDIA}gacha-animation.gif)

![Animated claw machine]({MEDIA}claw-animation.gif)

Choose from ten themes for each machine type. They have animated capsule/claw mechanisms, scrolling LCD signage, lighting effects and token, motor, drop, ready and collection sounds. Use the new Raspberry Pi Pico Board to craft the base machine, dyes to change its theme and a tripwire hook to convert a gacha machine into a matching claw machine.

[Recipes and theme colours](Machine-Crafting) · [Full machine guide](Gacha-and-Claw-Machines)

## Your machine, your prizes

Use the lower rear vents to open first-time setup. Choose **Admin Mode**, **User Mode** or **Gacha UI Access Mode**. Admin mode generates configured rewards; user mode holds actual deposited items and Pokémon. The two modes share weighted loot editing, exact payment tokens, templates and reward previews. User service access requires a PIN again after the menu is closed.

![Prize Arcade with probabilities and limited-stock badges]({MEDIA}prize-arcade.gif)

Shift-right-click the front for the scrolling Prize Arcade. It shows available rewards, rates, remaining quantities and Pokémon information. Group identical Pokémon for a combined entry with statistic ranges, or show them individually. Paid machines remain locked until their pending reward is collected.

## Stock and operator controls

![Operator reward supply settings]({MEDIA}stock-restocking.gif)

Admin rewards can be unlimited or use a configured available quantity, with manual, daily, weekly or monthly restocking. Player machines require real deposits. Each placed machine has separate reward stock and collected payments. Templates and copy actions copy settings, not valuables or PINs.

![Machine directory]({MEDIA}manager.png)

Operators can inspect known machines, view coordinates and owners, teleport to them, disable one or pause machines globally. Operator-controlled machines are protected against ordinary player breaking. Already-paid rewards remain collectible during a disable.

## Banner and economy controls

![Five editable rarity weights]({MEDIA}rates.png)

Optional per-banner Common, Rare, Epic, Ultra and Legendary weights accept relative decimal values. Pity and featured guarantees still apply. Automatic Wishprism shop cards retain their default pricing unless an operator adds a banner rarity fallback or individual **rate-up Pokémon** override.

![Rate-up-only Wishprism price overrides]({MEDIA}prices.png)

The item editor supports quantities and exact hand-copied item components, including persistent components registered by other mods. Auto Shop also supports per-wish offer prices/limits, shared purchase budgets and weekly/monthly wish refresh cycles.

[Banner customization](Banner-Customization) · [Auto Shop](Auto-Shop-Management)

## Optional server tools

The sectioned [Web Admin](Web-Admin) panel supports named accounts, recovery-token access and reviewed settings changes. [PostgreSQL network sync](Network-Sync-and-SQL) shares banks and selected settings/progress between participating Minecraft servers without a proxy add-on. Both systems are optional and disabled until configured.

The wish display can cycle through wish types, and the client FX control offers animated, static and legacy 2D wish rendering. Legacy fork commands `/home`, `/sethome` and `/rtp` have been removed; the gacha commands remain.

## About this media

Captured from the actual 4.0 NeoForge game build on **16 November 2026**. The edited overview and GIFs are silent. Desktop controls and the OS cursor are excluded. Demonstration stock, Pokémon and rates are examples, not default balance recommendations. Earlier player-menu, quest and web-panel captures remain available in the gallery and are labelled by their recording version.
''')
write('Gacha-and-Claw-Machines.md','''# Gacha and Claw Machines

**Added in 4.0 · Fabric and NeoForge · Minecraft 1.21.1**

![Twenty themed machines]({MEDIA}machines-collection.png)

Machines are physical, animated reward dispensers. Ten gacha themes and ten claw themes share the same service system. [Craft a machine](Machine-Crafting), place it with enough room for its full cabinet, and right-click the **lower rear vents** to configure it.

## First-time setup

![Machine mode selection]({MEDIA}setup.png)

| Mode | Use |
|---|---|
| **Admin Mode** | Operators configure generated item or Pokémon rewards. Editing requires operator permission. Stock may be unlimited or limited. |
| **User Mode** | A player runs a machine stocked with their own items and Pokémon. Set a service PIN; reopening the service menu after closing requires it again. |
| **Gacha UI Access Mode** | Interacting opens the normal Wish Collection menu instead of a separate machine loot table. |

Protect your PIN. An operator has maintenance access. Each machine keeps its own stock, loot configuration and payment collection; neighbouring machines do not share inventory.

## Set the payment

![Payment token selection]({MEDIA}payment.png)

Open **Payment**. Hold the intended token and choose **Use held item as token**, or find the base item through the item-ID search. Set the quantity charged per play. A payment definition describes what customers must provide; it does not give the owner free items. Exact item components matter, so copy a working custom token when its identity depends on custom data.

For player machines, money/items received from customers appear under **Payments**, showing the actual stored token. Withdraw collected payments there. They are separate from reward stock.

![Collected payments]({MEDIA}payments.png)

## Build the loot table

![Loot editor]({MEDIA}service.png)

- **Admin machines:** search for items or create a custom Pokémon. Set the reward quantity and weight. You can also use inventory/PC selections as a starting point without consuming generated admin stock.
- **User machines:** transfer real items from your inventory or Pokémon from your PC. The machine holds these resources until won or withdrawn; selecting a prize does not duplicate it.
- **Weight** is relative: an available entry with weight 2 is twice as likely as an available entry with weight 1. The customer preview displays the resulting chances. Unavailable entries cannot be won.
- Item quantities define the bundle delivered per reward. Supply limits count reward bundles, rather than individual items inside a bundle.

### Pokémon and grouping

![PC transfer interface]({MEDIA}pokemon.png)

The Pokémon/PC view lets you select and transfer Pokémon. Admins can create a custom Pokémon using the Pokémon editor. Customers can inspect Pokémon information in the prize viewer. Choose individual display for distinct entries, or group matching Pokémon; grouped statistics show ranges where the stored Pokémon differ. Grouping changes presentation, not the actual Pokémon in stock.

## Limited supply and restocking

![Supply controls]({MEDIA}supply.png)

Select an admin reward and open **Supply**. Switch unlimited supply off, set the available quantity, and choose manual refresh or automatic **Daily**, **Weekly** or **Monthly** restocking.

Automatic boundaries use UTC: daily at midnight, weekly on Monday at midnight and monthly on the first at midnight. The refresh restores the configured supply; it does not accumulate multiple missed cycles. Player machines always need actual deposited resources and cannot generate free stock through restocking.

## Templates and copies

![Template controls]({MEDIA}templates.png)

Save the current configuration as a template and load it into another appropriate machine. Operators can use shared templates; private templates belong to their creator. A copy/duplicate transfers configuration, **not reward escrow, collected payments, a pending prize or the service PIN**. Restock player machines separately.

## Playing and collecting

1. Shift-right-click the **front** to inspect the Prize Arcade before paying. Scroll through rewards; limited prizes show how many remain. Hover Pokémon for their information.
2. Supply the configured payment and use the front to start the machine.
3. Let its animation finish. Use the machine again to collect the pending reward.

The machine cannot start another paid play while a prize is pending. A global or individual pause stops new plays; it does not confiscate an already-paid reward.

![Scrollable prize view]({MEDIA}prize-arcade.gif)

## Operator controls

![Known-machine directory]({MEDIA}manager.png)

Open **Machines** in the main editor or the machine service header. The directory lists known admin/player machines with their mode, owner, dimension and coordinates. It offers individual enable/disable and teleport actions, plus a global machine enable switch. Machines in older worlds are discovered as their chunks load; an unvisited machine may not appear yet.

Admin and Gacha UI Access machines require operator permission to break. Withdrawal and pending-prize protections also guard stored valuables. Back up the world before editing persistent machine data outside the game. The machine directory is stored with the world in `data/cobblegacha-machines.json`.

## Sounds

Machine sounds follow Minecraft's **Blocks** volume slider and have subtitles. Token insertion, motor movement, dropping, prize ready and collection have separate cues; there is no constant idle sound loop. GIFs on this wiki are silent.
''')
write('Machine-Crafting.md','''# Machine Crafting

**4.0 · Crafting table recipes**

![Actual crafting-grid previews]({MEDIA}crafting.png)

## Raspberry Pi Pico Board

| | | |
|---|---|---|
| Glass | Glass | Glass |
| Gold Ingot | Nether Quartz | Gold Ingot |
| Redstone Dust | Redstone Dust | Redstone Dust |

This crafts one **Raspberry Pi Pico Board**, the machine's central component. Use ordinary glass blocks, not panes.

## Classic Gacha Machine

| | | |
|---|---|---|
| Iron Bars | Redstone Lamp | Iron Bars |
| Glass | Raspberry Pi Pico Board | Glass |
| Iron Block | Iron Block | Iron Block |

This crafts the base gacha cabinet. Place it with room for the full multi-block model.

## Claw conversion

Craft a gacha machine together with **one Tripwire Hook** to produce the matching claw machine. This is a shapeless recipe and preserves the machine configuration carried by the item.

## Theme conversion

Put a machine in the centre of the crafting grid and surround it with **eight dyes of the same colour**. The recipe retains the gacha/claw type and the machine configuration carried by the item.

| Dye | Machine theme |
|---|---|
| White | Classic |
| Cyan | Neon / Arcade |
| Yellow | Solar |
| Purple | Lunar |
| Green | Verdant |
| Light Blue | Glacial |
| Pink | Rose / Sakura |
| Red | Crimson / Cherry |
| Black | Obsidian / Space |
| Orange | Copper |

Additional accepted colours: Light Gray → Neon, Magenta → Lunar, Lime → Verdant, Blue → Glacial, Gray → Obsidian, Brown → Copper.

Machines and the board are also available in creative. [Machine setup and operation](Gacha-and-Claw-Machines)
''')
write('Banner-Customization.md','''# Banner Rarity, Prices and Custom Items

**4.0 · Open the operator Banner Editor and edit a banner.**

## Per-banner rarity weights

![Rarity weights]({MEDIA}rates.png)

Open **Rarity weights / Shop prices** and use the rarity tab. Enable the banner override to set Common, Rare, Epic, Ultra and Legendary weights. Values are relative and can include decimals: weights 70, 20, 7, 2.5 and 0.5 total 100, so the ordinary weighted selection has corresponding percentages. Other totals are normalized automatically. Keep at least one positive weight.

Disabling the override uses the existing server defaults. **Pity and featured guarantees still apply**; a zero ordinary weight does not turn off a guaranteed rarity. A banner also needs suitable rewards in its pools. Save to publish both tuning tabs. Test changes with an isolated banner before applying production economy changes.

## Rate-up Pokémon Wishprism prices

![Rate-up-only individual overrides]({MEDIA}prices.png)

Automatic shop generation remains automatic. The **Wishprism Pokémon prices** tab only lists that banner's **rate-up Pokémon**, since these generate the automatic shop offers. Short and namespaced species IDs are treated consistently, avoiding duplicate entries.

Price priority is:

1. Individual Pokémon override in that banner.
2. A positive rarity fallback configured in that banner.
3. The existing Auto Shop default price.

Select a listed Pokémon, enter its Wishprism price and choose **Set override**. Remove its override to inherit again. A rarity fallback of **0** uses Auto Shop's default. Save the banner tuning when finished. These controls affect automatically generated rate-up offers, not unrelated manually created shop cards.

## Items with custom or modded components

Choose **Edit** on a banner item. Configure its item definition and minimum/maximum quantity, or use **Copy main hand / Copy off hand** on a functioning item. Equal minimum/maximum quantities give a fixed bundle.

Hand-copying reads the authoritative server stack and preserves persistent components registered by installed mods, rather than only the base item and Custom Model Data. The same component-providing mod must be installed where the reward is decoded and used.

For example, a Mega Showdown custom stone may need both Custom Model Data and its `mega_showdown:registry_type_component` / `mega_showdown:resource_location_component`. A picture looking correct does not prove the functional components exist. Copy the working stone from your hand, apply it and **Save Banner**. Definitions saved by an older build without those components must be copied again; the mod cannot infer missing values from the model number.

Prefer hand-copying when a third-party component's data syntax is unknown. Manually configured components must use the registered component codec and Minecraft 1.21.1 item-component syntax. Vanilla item-ID lookup cannot discover every custom variant hosted on a shared base item.
''')

old=(W/'Feature-GIF-Gallery.md').read_text(encoding='utf-8')
old=old.replace('# Alpha59 Video and GIF Gallery','# Earlier interface recordings',1).replace('This is the current player/admin interface.','These clips show the earlier Alpha59 player/admin interface.')
write('Feature-GIF-Gallery.md','''# 4.0 Video and GIF Gallery

Captured in Minecraft on **16 November 2026**. Actual gameplay and menus in an isolated demonstration world; example rates and stock are not balance recommendations. The video and GIFs are silent, with no OS cursor or desktop-control overlay.

[**Watch/download the edited 4.0 overview**]({MEDIA}overview.mp4) · [Machine guide](Gacha-and-Claw-Machines) · [Crafting](Machine-Crafting)

## Gacha mechanism

![Gacha machine animation]({MEDIA}gacha-animation.gif)

## Claw mechanism

![Claw machine animation]({MEDIA}claw-animation.gif)

## Prize Arcade

![Scrolling reward view with chances and stock]({MEDIA}prize-arcade.gif)

## Limited stock and restocking

![Admin stock and restock cycle controls]({MEDIA}stock-restocking.gif)

## Machine collection and crafting

![Twenty machines]({MEDIA}machines-collection.png)

![Board, machine and dye recipes]({MEDIA}crafting.png)

## Banner rates and shop prices

![Five rarity weights]({MEDIA}rates.png)

![Individual rate-up Pokémon prices]({MEDIA}prices.png)

## Machine administration

![Machine directory and disable/teleport controls]({MEDIA}manager.png)

![Machine service panel]({MEDIA}service.png)

## Earlier captures

The web panel screenshots below still illustrate the sectioned administration interface. Alpha59 clips cover existing wish, quest, exchange and banner-background features; their labels and some controls predate 4.0.

'''+old)

sidebar=(W/'_Sidebar.md').read_text(encoding='utf-8').replace('- [Quick Start]','- [4.0 Update + Media](Release-4.0)\n- [Gacha + Claw Machines](Gacha-and-Claw-Machines)\n- [Machine Crafting](Machine-Crafting)\n- [Banner Rates, Prices + Items](Banner-Customization)\n- [Quick Start]',1).replace('Web Admin Panel — ','Web Admin Panel').replace('Network Sync + PostgreSQL — ','Network Sync + PostgreSQL')
write('_Sidebar.md',sidebar)
for name,old,new in [('Web-Admin.md','**3.1-admin-preview.15 · Minecraft 1.21.1 · Dedicated Fabric and NeoForge servers**','**4.0 · Minecraft 1.21.1 · Dedicated Fabric and NeoForge servers**\n\nThe screenshots were recorded during development of the web panel. The accounts and network setup below also apply to 4.0.'),('Network-Sync-and-SQL.md','**3.1 admin preview feature · Fabric and NeoForge · Minecraft 1.21.1**','**4.0 optional feature · Fabric and NeoForge · Minecraft 1.21.1**')]:
    write(name,(W/name).read_text(encoding='utf-8').replace(old,new,1))
write('Compatibility-and-Updating.md','''# Compatibility and Updating

## 4.0 target environment

**Minecraft 1.21.1 · Java 21 · Cobblemon 1.8 release environment.** Choose the Fabric or native NeoForge file matching your installation, and install the dependencies listed for that file. Fabric uses Fabric API and Fabric Language Kotlin; NeoForge uses the matching Cobblemon NeoForge build and Kotlin for Forge. Native NeoForge does not require Sinytra Connector. Keep the two loader installations separate.

Install the **same CobbleGacha version on client and server**, and keep only one CobbleGacha JAR in each mods folder. New machine blocks and networking require the updated client as well as the server.

## Upgrade checklist

1. Back up the world, `config/cobblegacha/`, uploaded backgrounds and any configured SQL database.
2. Stop the server, replace its mod JAR and update clients with the matching loader build.
3. Keep existing configuration and world data. Start the server and review its log before reopening to players.
4. Check one banner pull, bank balance, shop purchase and quest claim. For a shared network, update participating servers consistently and follow the [SQL guide](Network-Sync-and-SQL).

Older configuration migrates into `config/cobblegacha/`. Customized banner pools are preserved; use the preview-first [default repair command](Banner-Reward-Pools) if an older default banner lacks reward tiers. Re-copy custom reward items if an older saved definition omitted functional modded components.

## Commands and saved identity

The internal mod ID remains `cobbleserverutils` to preserve existing item and saved-data identity. Gacha commands remain: `/gacha`, `/gachamenu`, `/gachabanner` and `/gachabank`. Legacy fork utility commands `/home`, `/sethome` and `/rtp` are removed in 4.0; install a separate utility mod if those commands are needed.

Machines belong to their world. Preserve the world save when upgrading; player stock, pending prizes and collected payments are valuables, not disposable configuration. See [Machines](Gacha-and-Claw-Machines) and [Config and Data Files](Config-and-Data-Files).
''')
with (W/'Banner-Editor.md').open('a',encoding='utf-8') as f: f.write('\n## 4.0 customization\n\nUse **Rarity weights / Shop prices** for per-banner odds and rate-up Pokémon Wishprism overrides. Item **Edit** adds quantities and exact hand-copying of custom/modded components. See [Banner customization](Banner-Customization). The editor also links to the [machine directory](Gacha-and-Claw-Machines#operator-controls).\n')
with (W/'Auto-Shop-Management.md').open('a',encoding='utf-8') as f: f.write('''
## 4.0 wish economy controls

Set each built-in wish offer's price and per-player purchase limit. Shared Wishlight and Wishprism wish budgets can cap purchases across wish types, so players cannot multiply a desired cap by switching to another wish. Both an offer limit and its shared budget apply. A limit/budget of **0 means unlimited**.

Choose a **Weekly** or **Monthly** refresh for wish purchases. Monthly resets on the first at 00:00 UTC; weekly uses the selected weekday. Wish refresh controls are separate from the ordinary weekly shop schedule. Changing schedules recounts purchases in the selected window instead of simply clearing them. The manual reset remains an explicit administrative action.

Automatic banner Pokémon cards still require no manual setup. In each banner, optionally override a rate-up Pokémon's Wishprism price or set rarity fallbacks; individual price → banner rarity price → Auto Shop default. [Full instructions](Banner-Customization#rate-up-pokémon-wishprism-prices).
''')
with (W/'Config-and-Data-Files.md').open('a',encoding='utf-8') as f: f.write('\n## 4.0 additions\n\nThe optional SQL reference/config is `config/cobblegacha/network-sync.json`; web settings use `config/cobblegacha/server-admin.properties`. Follow the [network](Network-Sync-and-SQL) and [web](Web-Admin) guides. Physical machines keep their persistent state in the world; the known-machine directory is `data/cobblegacha-machines.json`. Preserve the world along with config when backing up.\n')

OUT=Path(__file__).resolve().parents[2]/'output/release40'
OUT.mkdir(parents=True,exist_ok=True)
description='''# CobbleGacha Expanded — 4.0

**A configurable Pokémon gacha, quest and reward system for Cobblemon, now with physical gacha and claw machines.**

Build your collection through themed banners, earn wishes from quests and exploration, or create an arcade with your own prizes. Server owners can manage banners, shops, quests, machines and the economy through in-game editors, with optional web administration and multi-server PostgreSQL support.

![Twenty themed gacha and claw machines]({MEDIA}machines-collection.png)

[**Full wiki and setup guides**](https://github.com/mcgaming251-eng/CobbleGacha-Expanded/wiki) · [**4.0 walkthrough and GIFs**](https://github.com/mcgaming251-eng/CobbleGacha-Expanded/wiki/Release-4.0)

## Physical machines with real rewards

4.0 adds **ten gacha machines and ten claw machines**, each with its own themed details, animated mechanism, scrolling LCD sign, lights and positional sound effects. Craft a Raspberry Pi Pico Board, build a cabinet, then use dyes to change its theme. A tripwire hook converts a gacha machine into its matching claw design.

![Animated gacha machine]({MEDIA}gacha-animation.gif)

![Animated claw machine]({MEDIA}claw-animation.gif)

Right-click the **lower rear vents** for first-time setup:

- **Admin Mode:** operators configure generated item/Pokémon rewards, weights, quantities and accepted payment. Supply can be unlimited or limited, with manual, daily, weekly or monthly restocking.
- **User Mode:** players deposit their own items and Pokémon, choose payment tokens and run a machine protected by a service PIN. Every machine keeps separate stock and collected payments.
- **Gacha UI Access Mode:** the machine opens the regular Wish Collection menu.

Save configurations as templates or make copies without duplicating valuables. Shift-right-click the front for the scrolling **Prize Arcade**, showing reward chances, remaining stock and Pokémon information. Matching Pokémon can be grouped with statistic ranges. A paid machine stays locked until the pending reward is collected.

![Prize Arcade and remaining stock]({MEDIA}prize-arcade.gif)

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

![Individual rate-up Pokémon Wishprism prices]({MEDIA}prices.png)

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
'''.replace('{MEDIA}',BASE)
for filename in ['curseforge-description.md','modrinth-description.md']:(OUT/filename).write_text(description,encoding='utf-8')
(OUT/'media-captions.json').write_text('''[
  {"file":"machines-collection.png","title":"4.0 — Gacha and claw machines","caption":"Twenty themed physical machines: ten gacha cabinets and ten claw cabinets."},
  {"file":"gacha-animation.gif","title":"4.0 — Gacha machine animation","caption":"Animated capsule mechanism, scrolling LCD signage and machine lighting. Silent GIF."},
  {"file":"claw-animation.gif","title":"4.0 — Claw machine animation","caption":"Animated gantry, claw and prize sequence. Silent GIF."},
  {"file":"prize-arcade.gif","title":"4.0 — Prize Arcade","caption":"Scroll through possible rewards, chances, limited stock and Pokemon information. Demonstration data."},
  {"file":"crafting.png","title":"4.0 — Crafting and dyes","caption":"Raspberry Pi Pico Board, machine construction and matching dye conversion."},
  {"file":"service.png","title":"4.0 — Machine service editor","caption":"Configure loot, weights, item quantities, supply, payments and templates."},
  {"file":"manager.png","title":"4.0 — Operator machine directory","caption":"Known machines, coordinates, teleport and individual/global controls."},
  {"file":"prices.png","title":"4.0 — Rate-up Pokemon pricing","caption":"Optional individual Wishprism prices inside the banner editor; automatic defaults remain available."}
]''',encoding='utf-8')
print('4.0 wiki pages and project descriptions prepared:',OUT)
