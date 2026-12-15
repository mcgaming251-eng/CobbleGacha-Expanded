# Gacha Setup icons

Four transparent 32 × 32 source sprites for the selected mode preview in `GachaProfileScreen`. Individual PNGs and an optional [atlas](gacha-mode-icons.png) with [frame coordinates](gacha-mode-icons.json) are included.

| Mode ID | File |
| --- | --- |
| `ITEM` | `item_gacha.png` |
| `COBBLEMON` | `cobblemon_gacha.png` |
| `WAIFU` | `waifu_gacha.png` |
| `MIXED` | `mixed_gacha.png` |

In `GachaProfileScreen.draw`, replace the existing item-icon draw in the selected-mode preview well with the corresponding PNG, keyed by the mode ID. If using individual textures, the suggested resource path is `assets/cobbleserverutils/textures/gui/gacha_modes/`. Draw the sprite centered at 32 × 32 logical pixels with nearest-neighbor sampling. Use an integer scale if the layout needs a larger image. The tiles already provide their own colored border.

[Preview all four modes](preview.png)
