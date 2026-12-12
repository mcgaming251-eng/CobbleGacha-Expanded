# Physical machines — gameplay preview 27

Minecraft 1.21.1, Fabric and NeoForge. All 20 machine variants use the same setup and gameplay systems.

## Set up a machine

Place it, then right-click the lower part of its rear face (the service vents).
The placer owns a new machine. Operators can service it as well.

- **USER MODE:** choose a 4–8 digit PIN. Only the owner with that PIN, or an operator, can edit it.
  Importing inventory items or Pokémon transfers real resources into the machine.
- **ADMIN MODE:** operator-only setup and editing. Imported rewards are unlimited copies.
- **GACHA UI ACCESS:** operator-only setup/editing; using the front opens the existing `/gacha` menu.

A configured machine remains available to customers from the front. Its editing permission is separate.

## Configure loot and payment

Use the themed service panel tabs:

- **Inventory:** select an inventory stack, set Qty, then Transfer selected item. Qty is the prize bundle
  size, not the number of rolls. User machines remove that many items; admin machines copy them.
  Import the same item bundle again to replenish its existing row.
- **Pokemon / PC:** select a Pokémon from your party or PC. Recall it and finish battles first.
  Choose to display it individually or grouped with matching species/form/aspects/shiny status.
  The real Pokémon keeps its UUID, stats, IVs, EVs, nature, ability, moves and other saved data.
  Admin machines make new-UUID copies when they award Pokémon.
- **Loot table:** select a row and set its weight. Zero disables that row. Withdraw one returns one
  stocked prize bundle or Pokémon. Remove row requires its stock to be empty.
- **Payment:** hold the exact token in your main hand, set Qty, then Use held item as token.
  Custom item components are matched exactly. Withdraw collected payments returns stored tokens,
  one stack at a time. Empty collected payments before changing the token item.
- **Templates:** type a name in the search/name field to save a loot definition. Select a saved template
  to load or delete it. Operators can choose Shared scope; everyone can load shared templates.
  Templates include payment and loot settings, and never copy real stock, PINs or reserved prizes.
  User machines must be stocked after loading a template. Empty existing stock before replacing it.

Admin item search also searches the item registry. You can enter an item ID with modern components
and use Add item ID / components from search. Admin Pokémon creation accepts a species/property
string, such as `pikachu level=35 shiny=true`, then Add species / properties from search.
Inventory/PC imports provide a convenient way to copy an already configured exact reward.

Relative weights apply per underlying reward row. Identical Pokémon grouped on the public screen
retain independent weights; their public chance is the sum. For example, three grouped Pokémon rows
at weight 1 and one item row at weight 1 produce a 75% group chance and a 25% item chance.
Empty user stock is excluded from rolls and has 0% chance. Admin rewards show Unlimited.

## Play and collect

Right-click the front to play. The machine takes the configured token quantity from your inventory,
reserves a single reward and plays its animation. It cannot accept another play or payment while busy.
Right-click again after the animation to collect. A full inventory/party/PC leaves the prize waiting.
Only the purchaser or an operator can collect it. Pokémon go to the party, then the PC if the party is full.
Reserved prizes, loot, stock, ownership, PIN and payments are stored with the machine in the world.

Sneak-right-click the front to open every reward and its chance. User machines show stock remaining;
hover a Pokémon for its stats. Grouped Pokémon show stat/IV ranges. A 3×3 panel inside the chamber
cycles through possible stocked rewards. The editor, display and preview do not consume prizes.

To remove a machine, withdraw its stock and payments and collect its pending prize first.
A machine with stock/payments/a reserved prize cannot be broken through ordinary player mining;
only its owner or an operator can remove an empty configured machine. Machines resist explosions.

## Installation and validation

Replace the prior preview JAR on both server and client with the matching loader version. Do not keep
multiple CobbleGacha JARs installed. Machines placed in previous cosmetic previews can be set up through
their service vents; they have no old gameplay stock to migrate.

Templates are generated under `config/cobblegacha/machine-templates/`. Private templates are scoped by
player UUID. Public templates live in `shared/` and can only be created/deleted by operators.

This is the first gameplay preview. Automated checks cover both loaders, real inventory/PC transfers,
exact Pokémon IV/UUID preservation, payments, collection locks, full inventory handling, NBT reload,
owner/PIN access, templates, unlimited admin rewards and all 20 variants' placement/removal.
The desktop blocked the visual check of the new menu and interior prize panel. Those appearances
still need confirmation in game. This is not a claim of testing abrupt power loss during cross-storage
transfers; back up worlds before using any development preview with valuable player stock.
