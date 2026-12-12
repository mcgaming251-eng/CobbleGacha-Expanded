# Main UI buttons

This package is a standalone reference for implementing the textured button frames and matching hover sweeps in CobbleGacha.

## Files

| File | Purpose |
| --- | --- |
| [main-ui-buttons.html](main-ui-buttons.html) | Offline preview and working animation reference |
| [futuristic-button-source.png](futuristic-button-source.png) | Full-resolution transparent frame artwork |
| [main-ui-button-states.png](main-ui-button-states.png) | Four button variants across five static states, with transparent margins and no baked text |
| [main-ui-button-states.json](main-ui-button-states.json) | Pixel rectangles for the static atlas |
| [sweep-strips.png](sweep-strips.png) | Three transparent gradient strips in neutral, gold, and mint order. Each strip is 256 × 4 pixels |
| [sweep-effects.json](sweep-effects.json) | Palette assignments, gradient stops, angle, and timing |
| [texture-prompts.txt](texture-prompts.txt) | Source artwork generation prompts |

## Palette assignments

| Button | Sweep |
| --- | --- |
| Neutral navigation and tabs, including quiet controls | Cool blue to lavender |
| Gold Wish ×1 | Champagne to amber |
| Mint Wish ×10 and selected neutral controls | Sky blue to mint |

## Rendering

- Select the correct frame for the control's state. If rendering directly from the source art, keep the clipped ends proportional to height and stretch the center horizontally.
- Start one sweep when the pointer enters an enabled button. Use monotonic time to advance across the button over 1.65 seconds. The sweep starts and ends one button height beyond the edges, and the band sits 15 degrees off vertical.
- Use the palette stops in `sweep-effects.json` or sample the corresponding strip with linear filtering and clamp-to-edge. Treat the colors as RGBA with straight alpha. Clip the sweep to the frame's alpha so its light stays inside the button.
- Draw the sweep after the frame and before the text and icons. Retain the static hover state when animations are off or the sweep finishes. Skip the sweep for disabled controls.
- Keep the current left-side art from the existing `Gallery32.nav` and `Polish51.emblem` renderer. The preview embeds the same five textures for Wish, Shop, Quests, Rankings, and Editor.
