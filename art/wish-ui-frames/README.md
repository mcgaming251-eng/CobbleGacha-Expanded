# Wish and Upcoming UI frames

Resizing overlays for the existing art and UI content. All center openings are transparent.

| Area | Frame family | Suggested colour |
| --- | --- | --- |
| Wish hero and Upcoming outer detail panel | Stage | Cyan for standard, selected banner accent for Upcoming |
| Banner list tiles | Card | Silver when idle, banner accent when selected |
| Featured reward cards | Card | Existing tier accent |
| Pity counters | Compact | Violet for Epic, gold for Ultra, coral for Legendary |
| Banner art inset, status chips, icon wells and Upcoming detail tiles | Compact | Silver or current banner accent |
| Pity and Odds meters | Meter track and meter fill | Tint the fill with the associated rarity color |
| Section headings and panel dividers | Section divider | Neutral, with current accent if desired |

## Drawing order

Draw the existing backing and art first. Draw the frame, then draw the existing icons, models, text, and interactive controls on top. Clip the backing and art to the tile shape so it ends under the clipped corners. The old border strokes should be removed wherever a new frame is drawn. Let the existing stage or card backings supply the fill under the translucent inner rail.

Use the baked variants in `textures/` for a single draw per slice, or composite the layers in `layers/`. Draw the metal, translucent glass, then tint the white glow mask to the active accent colour. A full-bright mask is sufficient for the selected state, with lower opacity for idle states. Keep the luminescence inside the frame footprint.

## Nine-slice sizing

The three families use 128 × 128 PNGs with 32-pixel source slices on all sides. Draw four corners and four edges. Skip the transparent center. Use the suggested destination corner sizes in [frames.json](frames.json) or scale them to the smallest component. Clamp each corner to at most half of the destination width or height. Stretch only the rails between fixed corners. Start at 14 logical pixels for stage, 12 for card, and 8 for compact. The meter and divider sprites have 5-pixel end caps. Stretch their middle, and clip meter fill to the current progress fraction.

[Preview both screens](preview.html) · [Reference screenshot](preview.png) · [Image generation prompts](texture-prompts.txt)
