# Server Administration icons

Six transparent 24 × 24 PNGs for the Server Administration cards. Use the individual sprites or the combined [atlas](server-administration-icons.png) and [frame coordinates](server-administration-icons.json).

| Card | Texture |
| --- | --- |
| Banner schedule | `banner_schedule.png` |
| Server events | `server_events.png` |
| Test banner odds | `test_banner_odds.png` |
| Banks & rankings | `banks_and_rankings.png` |
| Machine directory | `machine_directory.png` |
| Gacha setup | `gacha_setup.png` |

Use nearest-neighbor sampling and draw each sprite centered in its existing icon well. An integer GUI-scale multiple gives the sharpest result. Preserve the PNG's alpha and draw the existing tile border independently. The six files contain only icons, so the existing labels and permission behavior can stay in the screen code.

[Preview the full set](preview.png)
