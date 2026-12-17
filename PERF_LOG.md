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

### Diagnostic D1: lock overhead (level 6). NOT APPLIED (needs approval)
- `FrameStats` and `RenderStatePools` take a `synchronized` lock several times per element, about
  1,500 uncontended lock operations per frame.
- A/B with the locks removed, 5 rounds: medians 195/185/205/201/204 -> 201/180/180/187/186 us
  (median of medians 201 -> 186, about 7%).
- Both classes are public with synchronized methods, so removing the locks changes their
  thread-safety contract. Listed as option C below.

### Diagnostic D2: what-if oracle for designs that need approval
`frameBenchmark --args="oracle 11"` uses the golden hashes: 503 of 600 frames have output
identical to the previous frame. Treating those frames as "clean", as a perfect invalidation system
would, and measured under the same load:

| mode | median frame |
|---|---|
| today (every frame laid out and rendered) | 218 us |
| clean frames skip layout + render and resubmit the previous states | 138 us (1.6x) |
| clean frames composite one cached offscreen-UI quad | 45 us (4.8x) |

## Result

Final A/B, same protocol: compiled classes of the baseline (4672fd0 library code with the current
benchmark) and the final tree, separate JVMs alternating for 7 rounds of 11 measured sessions
(600 frames each).

| | baseline | final | speedup |
|---|---|---|---|
| median of per-round median frame times | **393 us** | **195 us** | **2.0x** |
| per-round medians | 373-497 | 178-202 | |
| best round min | 356 | 169 | 2.1x |

One standalone 15-session run of each, same load, by stage:

| stage | baseline us | final us | speedup |
|---|---|---|---|
| update | 7.5 | 5.8 | 1.3x |
| layout + clip | 96.2 | 45.4 | 2.1x |
| render (states) | 158.9 | 36.0 | 4.4x |
| buildVertices (incl. sink) | 138.1 | 93.3 | 1.5x |
| **frame** | **404.0** | **183.1** | **2.2x** |
| p99 frame | 762 | 479 | 1.6x |
| Lamp-owned (frame - ~48 us sink) | ~356 | ~135 | 2.6x |

Golden frames, golden text and the full `./gradlew build` test suite pass.

### Changes kept
1. `TextRunCache`: memoised text layout and glyph-coverage check (E1), with a two-generation map (E4).
2. `Slider.defaultFormat`: reuse the formatted string while the value is unchanged (E2).
3. `MsdfTextState` / `SdfRectState`: pack rounded-clip attributes once per state or quad, not per
   vertex (E3), and use indexed loops in the text vertex path (E7).
4. Setup: the `GuiTarget` seam, `FrameBenchmark`, `GoldenOutputTest`, and a fix for the pre-existing
   `pushClip` NPE on disjoint clips.

## Proof of exhaustion (under the current output contract)

### Final profile (JFR, inclusive, final build)
`MsdfTextState.buildVertices` 33% (mostly sink writes), sink writes overall about 27%,
`WindowManager.layout` 23% (`VStack.measure` 14%, `VStack.arrange` 14%, `CollapsibleSection`
measure + arrange 19%, overlapping), `WidgetTreeRenderer.render` 20% (`TextRunCache.get` 7%,
`UiRenderer.rect` 4%, `MsdfTextState.reset` 3%), `SdfRectState.buildVertices` 12%, `applyClip` 4%,
`update` 3%, pool acquisition about 1%. No I/O, and GC is not a factor (Epsilon GC gives the same time).
The time is spread over many small calls; no single hotspot is left.

### Floor
The contract is: every frame, emit the same 324 GUI states and the same bit-exact 6,996 vertices
(38,264 `VertexConsumer` attribute calls) into Minecraft's BufferBuilder. Minecraft rebuilds its
`GuiRenderState` every frame, and `GuiElementRenderState` has no retained-geometry path, so all of
this must happen every frame.

- **Sink (not Lamp code)**: the buildVertices difference between `BufferSink` and the minimal
  `XorSink` is 93.3 - 54.0 = 39 us, plus the XOR sink's own ~10 us for 38k calls, so ~48 us.
  The replay probe gives a 95 us upper bound. Raw bandwidth: about 105k int writes, about 420 KB,
  which is ~14 us at ~30 GB/s. The per-call cost (~1.2 ns) dominates, not bandwidth.
- **Lamp's minimum**: layout is public, observable state (`bounds()`, `measuredSize()`), and nothing
  signals that a widget is unchanged, so all ~1,000 widgets must be measured and arranged each frame
  (>= ~10 ns each, ~10 us). Add 324 states (>= ~20 ns each, ~6.5 us) and 6,996 vertex transforms
  (>= ~2 ns each, ~14 us): ~30 us.
- **Floor ~ 48 + 30 = ~80 us/frame.** Baseline 404 us is 5.0x above it; final 183 us is 2.3x above.
  So the maximum speedup possible under this contract is about 5x, and 100x (about 4 us/frame) is below
  the sink cost alone. Getting further requires changing the contract (retained output or
  invalidation), which needs your approval (options below).

### Every level
| level | tried | result / evidence |
|---|---|---|
| 1 Algorithm | Layout is O(widgets) and render O(visible) per frame. An incremental algorithm needs to know what changed. | Needs an invalidation signal (options A, B). Without one, a full pass is required because layout results are public, observable state. |
| 2 Repeated work | E1 text-run memo, E2 format memo | **Kept: 4.4x on render, 2.1x on layout.** Frame-level reuse needs invalidation; oracle shows 1.6x (B) and 4.8x (A) on top. |
| 3 I/O | Checked | None per frame: config writes only on close/remove, the font loads once, and no I/O appears in the profile. |
| 4 Data layout / allocation | E5 cached children view, Epsilon GC diagnostic | E5 within noise, reverted. Epsilon = G1 (197 vs 197 us), so allocation and GC cost about nothing. Mutable layout primitives would be an API change worth under 5% (option F). |
| 5 Parallelism / SIMD / GPU | Analysed | Six windows could lay out and render in parallel, but user widget code would then run off the render thread (contract change, option D). SIMD: the vertex stage is bound by per-call sink cost, not arithmetic. GPU: the real GPU lever is the offscreen cached UI (option A). |
| 6 Low-level | E3 hoisting, E6 key equality, E7 indexed loops, D1 locks | E3 kept (buildVertices 145 -> 101 us). E7 kept (~5%). E6 no gain, reverted. D1 is 7% but needs approval (option C). |
| 7 Architecture | Analysed and estimated with the oracle | Retained or offscreen UI with invalidation is the only path to the 100x direction (option A). Another language doesn't apply: the work is fine-grained calls into Minecraft's JVM API, and JNI per-call overhead would exceed it. |

### Options that need your approval (estimated gains on this benchmark)
| option | what changes | estimated speedup |
|---|---|---|
| **A. Offscreen cached UI + invalidation** | Draw windows into cached textures and composite one quad per window. Redraw only on change. Changes output (texture compositing, not per-widget vertices) and needs invalidation tracking. | Oracle, single texture: **4.8x over final** (~9-10x over baseline). Per-window textures with per-window dirty tracking: estimated **15-30x over final (~30-60x over baseline)**, assuming a dirty frame usually touches one window. Needs a prototype to confirm. |
| **B. Retained render states + invalidation** | Built-in widgets track their own changes; unknown or custom subclasses always force a full redraw. Clean frames resubmit the previous states. Vertices stay identical, but correctness depends on the tracking being complete. | Oracle: **1.6x over final** (~3.2x over baseline). |
| C. Render-thread-only `FrameStats`/`RenderStatePools` | Drops the public classes' `synchronized` guarantee | Measured **~1.07x** |
| D. Parallel per-window layout/render | User widget `measure`/`arrange` would run on worker threads | Estimated <=1.3x |
| E. SDF border in the shader instead of a second quad | Vertex and shader output change | Estimated ~1.05-1.1x |
| F. Mutable/pooled `Constraints`/`Size`/`Rect` | Public API change | <5% (GC diagnostic) |
