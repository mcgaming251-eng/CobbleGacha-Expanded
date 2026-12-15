# Animated pixel currency icons

This revision includes stronger pixel clusters and three idle effects. The currency IDs and names stay the same.

| Currency | Idle effect |
| --- | --- |
| Wishstone | A lilac glint travels across the amethyst facets |
| Wishlight | The cyan lens brightens toward white and fades back, with a small glint inside the lens |
| Wishprism | A short warm highlight catches the upper gold tip |

- [Animated preview](preview.html) runs offline and supports pause and reduced motion.
- `wallet/` has 16 × 16 frames. Use this pack for the existing header slots.
- `detail/` has 48 × 48 frames. Use it for larger panels with integer-scale nearest-neighbor sampling.
- Each folder includes a standalone frame, a vertical transparent `*-idle.png` strip, and an `animation.json` manifest. Full-resolution source art is in `source/`.

## Integration

Use the current currency type mapping in `Polish51.wallet`. Draw only one frame from each animated strip. Every strip has 24 frames, with one frame every 4 Minecraft ticks (200 ms at 20 TPS). For frame `i`, use source pixel rectangle `(0, i * frameHeight, frameWidth, frameHeight)`. Wrap after frame 23, or draw the standalone PNG when motion is disabled. Composite with alpha blending and nearest-neighbor sampling. If using a vanilla animated item texture, put the strip in the item texture resource and create its corresponding `.png.mcmeta` with `{"animation":{"frametime":4}}`. Use the explicit frame rect when drawing a standalone GUI texture.
