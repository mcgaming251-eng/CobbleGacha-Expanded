# Default banners

The mod comes with one set of banners for each mod it supports. Choose the sets under **Server administration > Default banners**.

- **Automatic** (the starting choice) uses every set whose mod is installed. When a mod is added or removed, its banners follow at the next start.
- Ticking or unticking a set switches to choosing by hand. Press **Save** to apply it.
- Sets whose mod is missing are greyed out.
- A banner waits while the server lacks what it is about, for example Pokemon that have no model yet. It arrives by itself once another mod adds them.
- Rewards the server does not have are left out.

Banners you changed are never updated or removed, banners you deleted stay deleted, and running or planned banners are left alone. **Restore this set** undoes your changes to a set and brings deleted banners back.

The banners are spread over the three showcase animations: Cosmic Capture, Astral Loom and Card Opening. Choose another one for a banner in the banner editor.

The first time, the old banner file is kept as `config/cobblegacha/cobbleserverutils-banners.before-sets.properties`. Servers that share their banners over a network only change when you press Save.

| Mod | Set | Banners |
| --- | --- | --- |
| Minecraft (always) | Overworld Odyssey | Miner's Cache, Nether Crucible, Voyage to the End, Sunken Kingdom, Echoes of the Deep, Trial of the Breeze, Arcane Library, Harvest Moon, Lost Relics, Midnight Jukebox |
| Cobblemon | Legends and Wanderers | Fossil Expedition, Eevee's Garden, Haunted Manor, Safari Weekend, Ballsmith's Workshop, Champion's Road, Confection Parade, Midnight Current, Arcane Clash, First Steps, Dragon's Ascent, Creation and Reality, Primal Tempest, Truth and Ideals, Aura of Life and Ruin, Eclipse of Light, Crowned Eternity, Paradox Horizon, Legends of the Towers, Origin of All, Genetic Origins, Dreams and Nightmares, Eon Duality, Forces of Nature, Treasures of Ruin, Island Guardians, Roar of Johto, Wings of Kanto, Stars Beyond, Lake Guardians, Swords of Justice, Sealed Colossi, Crown Tundra, Isle of Armor, Null Protocol, Cosmic Seed, Mask and Malice, Super Duper |
| Mega Showdown | The Grand Showdown | Mega Awakening, Island Challenge, Terastal Crown, Power Spot, Relics of Form |
| Navas ZA Megas | Lights of Lumiose | Lumiose Nights, Rogue Mega Hunt |
| Starlight Fusion | The Starlit Court | The Starlit Court, Throne of Fusion |
| Fusionmon | The Fusion Lab | Fusion Lab 151 |
| Project Fusion | Secrets of Helix Hollow | Helix Hollow, Chimerite Forge, Two Hearts, One Body |
| Poke Fusion | The Three Pedestals | Trinity of Wings, The First Dragon |
| Brecher's Fusion | The Soul Refinery | Soul Refinery, The Thousand-Coin Wish |
| Lost Lore | Tales from the Archive | Clones of New Island, Shadow Protocol, Crystal Tower, Explorers' Guild |
| Legendary Monuments | Pilgrimage of Monuments | The Sealed Chambers, Wings and Bells, Chains of Creation, The Old Sea Map |
| Ultraspace | Beyond the Wormhole | Wormhole Drift, Void Bloom |
| Ash Pikachu True Form | Journey of a Lifetime | Journey of a Lifetime |
| Rocket Mons | Countdown | Countdown to Launch |
| AllTheMons x Mega Showdown | All the Legends | Ultra Beast Breach, Time Travelers, Little Wonders |
| Alpha Candy | The Alpha Confectionery | Alpha Confectionery |
| Cobblemon Armory | The Royal Armory | Inferno Knights, Midnight Vanguard, Eevee Couture |
| Gacha Odyssey | Crossroads of Worlds | Neon Nights, Elemental Thrones, Storybook Heroines, Midnight Arcade |
| Touhou Little Maid | The Shrine Beyond the Border | The Border Shrine, A Maid's Day Off |
| WaifuCraft | Hearts of the Overworld | Meadow Hearts, Moonlit Monsters, Adventurers' Tavern, Stage and Shadow |
| Evo Waifu Companions | Two Moons | Blossom Moon, Court of the Abyss |
| Armourer's Workshop | The Atelier | The Atelier |

The sets are written in `src/main/resources/defaults/cobblegacha/banner-sets.txt`, which explains its own format.
