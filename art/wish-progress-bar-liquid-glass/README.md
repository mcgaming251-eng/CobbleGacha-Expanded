# Liquid glass progress bar

One glass reservoir design with four translucent liquid palettes. The scale samples show the effect on the large preview and compact pity counters.

[Interactive preview](preview.html) · [Texture manifest](liquid-glass.json) · [Image generation prompt](texture-prompt.txt)

## Integration notes for Claude

Draw the existing banner art first. Keep the reservoir opening translucent. Draw a low-opacity channel tint, then the animated liquid and its semicircular leading edge, then the separate glass reflection. Draw the metal glass housing last. Use source-over alpha for the liquid and reflection. Filling the aperture with an opaque backing would hide the transmitted artwork.

Use the horizontal three-slice for the housing. The 62-pixel source ends stay proportional to height. The shape inside is a rounded capsule, positioned using the ratios in the manifest. Clip the tint, fill, and reflection to that shape. Clamp progress to 0–1 and skip the fluid at 0. For partial fill, end on a true right semicircle. Solve its radius from half the distance between the tank floor and the liquid surface at the arc tangent, then set the arc centre to progress X minus that radius. Fill the cap from the same texture column as the last body column so the surface and cap line up.

Liquid strips have 32 frames at 65 ms each. Tile the liquid frame horizontally at about seven times the channel height. The optional meniscus strips are from the previous renderer. The current reference draws the bordered semicircle directly from the liquid sample. Apply the lengthwise fill tint in the manifest to the liquid layer with source-atop compositing, then composite that layer over the art. Draw the glass reflection continuously across the full opening. When motion is disabled, use frame 0.

Use linear sampling for this set. The source image is in `source/`, runtime PNGs are in `textures/`, and `reference-renderer.js` contains the preview canvas implementation.
