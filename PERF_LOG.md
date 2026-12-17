# Lamp performance log

Goal: make Lamp's per-frame CPU cost ~100x smaller without changing its output.

## Benchmark

`./gradlew :fabric-mod:frameBenchmark --args="bench 21"` (JDK 25, `-Xms1g -Xmx1g`).

- **Workload** (`FrameBenchmark`): a six-category ClickGUI, 300x500 windows, 24 collapsible
  modules per window (toggle, slider, dropdown, sometimes keybind/color picker/description), about
  900 widgets; viewport 960x540 GUI units at GUI scale 2. A scripted 600-frame (10 s at 60 fps)
  session moves the pointer every frame and scrolls, expands a section, drags a slider, toggles,
  types into a search field, drags a window and runs two animated theme switches.
- **Timed per frame**: theme + window `update`, `WindowManager.layout()` + `applyClip()`,
  `WidgetTreeRenderer.render` into GUI element states through the production `UiRenderer`, and
  `buildVertices` of every emitted state into a BufferBuilder-like int-array sink. That is all
  Lamp-owned per-frame CPU work; Minecraft's own sorting and GPU upload are excluded.
- **Runs**: 8 warm-up sessions, then 21 measured sessions. Reported: median per-frame time over the
  measured sessions, min/max, and the median per-session p99 frame. Every session builds a new scene
  and parses a new font, so no cache survives from one run to the next.
- The benchmark talks to the renderer through `GuiTarget`, a package-private seam added for this
  work. In game, `GraphicsGuiTarget` forwards to `GuiGraphicsExtractor`.

## Correctness

`GoldenOutputTest` (part of `./gradlew build`), captured from the pre-optimisation code:

- `golden-frames.txt`: for each of the 600 frames, an order-sensitive hash of every GUI state's
  class, pipeline, scissor and bounds, every vertex attribute's exact bits, and every scissor, fill
  or vanilla-text call. It also records vertex and state counts.
- `golden-text.txt`: 31 strings (wrapping, newlines, combining marks, RTL, mixed Bidi, emoji,
  flags, symbol fallbacks, ellipsis) x 3 sizes x 4 widths x 3 line limits x 3 alignments
  x 2 ellipsis modes = 6,696 layouts, every quad's float bits.

Both must stay bit-identical after every change.

## Baseline (commit 4672fd0)

| stage | us/frame |
|---|---|
| update | 7.3 |
| layout + clip | 92.5 |
| render (states) | 145 |
| buildVertices (+ sink) | 131 |
| **frame (median)** | **375** (runs: 352 to 462) |

324 GUI states and 6,996 vertices per frame (final frame).

Profile (JFR, inclusive): `TextLayouter.layout` 26%, sink writes 23%, `WindowManager.layout` 23%
(of which `Slider.measure` -> `String.format` 9.5%), `MsdfTextState.buildVertices` excluding the sink
about 3%, `SdfRectState.buildVertices` 7%. Allocation is dominated by boxed `Long` kerning keys (17%),
`TextQuad` (12%) and `Constraints`/`Size`/`Rect` (17%).

Pre-existing bug found while setting up: `UiRenderer.pushClip` threw an NPE when a nested clip did
not intersect its parent, because `ScreenRectangle.intersection` returns null. This happens when a
collapsible section's content is scrolled out of view. Fixed in the setup commit.

## Experiments

### E1: memoise text runs (level 2, avoid repeated work). KEPT
- Hypothesis: almost every string is laid out again, unchanged, every frame. `TextLayouter.layout`
  is pure and returns an immutable `TextLayout`, so memoising on (font identity, text, size,
  maxWidth, maxLines, align, ellipsis) removes about 26% of the frame.
- Change: `TextRunCache`, a bounded 4096-entry LRU that also caches the "can MSDF render this"
  check.
- Result: render 145 -> 44 us; **frame 375 -> 266 us** (1.41x). Golden identical.

### E2: memoise the slider's default value format (level 2). KEPT
- Hypothesis: `Slider.measure` calls `formattedValue()`, which runs `String.format` every frame
  for every slider (9.5% of baseline).
- Change: `Slider.defaultFormat` reuses its last string while the value's float bits are
  unchanged. Custom formatters are still called every time, because they may not be pure.
- Result: layout 92 -> 54 us; **frame 266 -> ~255 us** (three runs: 258, 250, 264). Golden identical.
- Note: this machine's run-to-run spread is 20-40% (GC plus background load), so only large
  effects can be trusted.

### Floor probe: sink-only replay
- `frameBenchmark --args=floor` records the final frame's 38,264 `VertexConsumer` calls
  (6,996 vertices) and replays them into the same `BufferSink` with no Lamp code: **89 us/frame**.
  While the vertex stream must stay bit-identical (it feeds Minecraft's BufferBuilder), this cost is
  fixed. From here on Lamp-owned time = frame - sink replay.

### E3: hoist per-state constants out of the per-vertex path (levels 4 and 6). KEPT
- Hypothesis: `MsdfTextState.vertex` and `SdfRectState.vertex` repacked the rounded clip for every
  vertex (two or three `Math.round`/`clamp` chains and null checks, about 7,000 times per frame).
- Change: pack the clip Z/radius/WH once per state (text) or once per quad (rect) and pass the
  values in. The arithmetic is the same, so the bits are the same.
- Result: buildVertices 145 -> 101 us; **frame ~255 -> 202 us**. Golden identical.

### E4: cheaper text-run cache hits (level 4). KEPT
- Hypothesis: the access-ordered `LinkedHashMap` relinks a node on every hit; about 600 hits per
  frame were costing 8% of the frame in `TextRunCache.get`.
- Change: a two-generation `HashMap` approximate LRU. Hits are one lookup; entries used after a
  rollover are promoted from the previous generation.
- Result: render 42 -> 38 us; frame ~185 us (noisy). Golden identical.

### E5: cached `children()` view (level 4). REVERTED
- Hypothesis: `Container.children()` allocates an unmodifiable wrapper per call, and VStack/HStack
  call it 3x per child per pass.
- Result: layout 47 -> 46 us, which is within noise. Escape analysis already removed the wrappers.
  Reverted.

### E6: hand-written `equals`/`hashCode` on the text-run cache key (level 6). REVERTED
- Hypothesis: the record's generated methods dispatch through `ObjectMethods` method-handle guards
  (4% self time in the profile).
- Result, interleaved A/B with direct JVM launches (4 rounds of 11 sessions each):
  E4 medians 140/172/147/197 us, E6 medians 142/162/179/187 us. No difference. Reverted.

### Measurement change: interleaved A/B
- Counter-Strike 2 was running on the machine (about 67% CPU load), which explains the 20-40% spread.
  Decisions from here on use interleaved A/B runs: compiled classes are snapshotted per variant and
  separate JVMs alternate, outside Gradle. Direct launches are faster (~140 us vs ~185 us at E4)
  because the Gradle daemon is not competing, so the before/after table compares baseline and final
  under the same interleaved direct protocol.

### E7: indexed text vertex loop (level 6). KEPT (small)
- Hypothesis: `MsdfTextState.buildVertices` (14% self) pays for iterator allocation and repeated
  record/field reads per quad.
- Change: indexed loops, run origin and scale held in locals.
- Result, interleaved A/B over 5 rounds: E4 medians 169/186/205/193/195, E7 medians
  171/167/210/182/179 (median of medians 193 -> 179 us, about 5%; E7 better in 4 of 5 rounds).
  Golden identical.

### Diagnostic: GC cost
- The same E4 build under Epsilon GC (no collection at all): 197 us vs 197 us under G1. Allocation and
  GC are not a meaningful part of the frame, so allocation-removal work (level 4) has little left to
  win. This is consistent with E5.
