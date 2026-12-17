# Card collection

Cards in the Card Gallery stay grey until a player has what they show. Filling the gallery gives pulls, which players claim on its **Rewards** page.

Change everything under **Server administration > Server settings > Card collection**. The settings are kept in `config/cobblegacha/collection.json`.

## What counts

- Every Pokemon and companion won on a banner, also those won before this version as far as the server still knows them.
- **Count other Pokemon** (off at first) also counts Pokemon that were caught, hatched, revived or evolved. Traded ones do not count.
- **Count other companions** (off at first) also counts companions that belong to the player in the world.

The gacha mode decides which collections there are: companions in Waifu mode, Pokemon in Cobblemon mode, both in Mixed mode and none in Item mode.

Cards that no banner gives are left out of the count while only wins count, so every collection can be completed.

## Rewards

| Collection | Pulls at most | Given at |
| --- | --- | --- |
| Companions | 300 | 10, 25, 50, 75 and 100% |
| Whole Pokedex | 400 | 10, 25, 50, 75 and 100% |
| Each generation | 40 | 25, 50, 75 and 100% |

- **Scale with cards** makes smaller collections give fewer pulls. Companions give all 300 with every supported companion mod installed. A species collection gives its full amount when all of its species can be had.
- Each step can also give Wishlight, Wishprism and an item.
- The kind of wish can be chosen for each collection.
- A claimed step stays claimed, also when the settings change.

Each player's cards are in the world folder, in `data/cobblegacha-collection`.
