# render: figure scene to drawing operations

Pure Java, no Android or AWT. The UI replays the result; it contains no plotting logic. Tested by `tools/check_render.sh`, and visually through `RenderPng` (see the test docs).

| File | Functionality |
|---|---|
| (bars) | scene lines with `meta.bar` are drawn as filled rectangles from zero to the value, and as a filled swatch in the legend |
| `Scene.java`, `JsonParse.java` | typed model of the scene JSON from `Session.scene`, and the small JSON reader behind it |
| `FigureRenderer.java` | `render(scene, width, height, density, viewport)` returns a `Frame`. R2010a look: grey figure, white axes with black box and inward ticks, bold title (shrunk to fit), rotated y label, dotted grid, legend box, subplot grid, log axes, `axis equal/square`, hlines/vlines, texts, s-plane grid (`sgrid` damping rays and natural-frequency arcs), markers, dash styles. Data lines are clipped to the axes geometrically. Tick labels are thinned when crowded. `tipOps` draws a yellow data-tip box beside a point and keeps it inside the figure |
| `Frame.java` | the operations plus each axes' pixel box with data-to-pixel and pixel-to-data maps (linear and log); `boxAt` and `pick` (nearest data vertex within a radius) for touch handling |
| `Viewport.java` | per-axes zoom (about a pixel) and pan state; zoomed views get fresh ticks |
| `Op.java` | one drawing operation: RECT, LINE, MARKER, TEXT, CLIP, UNCLIP, in device pixels |
| `RichText.java` | splits `^{..}`, `_{..}` and `\greek` into text runs |

Limits: text widths used for margins are estimates (about 0.56 em per character), so very long tick labels can touch a neighbour; light theme only; no 3-D, bar, pie or polar drawing because the engine does not produce them.
