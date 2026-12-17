# Lamp — agent notes

Fabric 26.4 client mod/library: SDF ClickGUI + MSDF text + future world renderer. Two modules:

- `ui-core/` — pure Java 25. Themes, layout, widgets, windows, input, config, headless harness.
  **Never import Minecraft, Blaze3D or Renderpearl here.** All logic tests live here.
- `fabric-mod/` — Loom project, client-only. Shaders, pipelines, `GuiElementRenderState`s,
  mixins, atlas loading, in-game spike. `ui-core` classes are merged into the shipped jar.

`README.md` is the current source of truth. `Prompt.txt` / `Project.txt` are the original brief
and contain forward-looking milestones; do not treat them as current API.

Pinned toolchain: MC `26.4`, Loader `0.20.1`, Fabric API `0.169.3+26.4`, Loom `1.19-SNAPSHOT`,
Gradle wrapper `9.8.2`, Java 25. First build downloads Minecraft/assets (network required).

## Commands

```bash
./gradlew build
./gradlew :ui-core:test
./gradlew :ui-core:test --tests "*TextLayouterTest*"
./gradlew :fabric-mod:runClient
```

- Run commands from the repository root with JDK 25.
- Loom run directory is `fabric-mod/run/`, not the repo root.
- Visual verification:
  `LAMP_SPIKE=1 ./gradlew :fabric-mod:runClient` opens the spike, writes
  `fabric-mod/run/screenshots/lamp-spike.png`, and exits. `LAMP_UI_SCALE=1.25` exercises DPI.
- Backend switch: edit `fabric-mod/run/options.txt` → `preferredGraphicsBackend:"default"`
  (Vulkan) or `"opengl"`, then restart. Pipeline changes must be checked on both.
- Performance: `./gradlew :fabric-mod:frameBenchmark --args="bench 21"` times a headless 600-frame
  ClickGUI session through the real renderer (`GuiTarget` seam). `GoldenOutputTest` pins every frame's
  vertex stream and a TextLayouter corpus bit-for-bit. For an intentional output change, regenerate with
  `./gradlew :fabric-mod:test -Dlamp.golden.write=true`. History and options are in `PERF_LOG.md`.
- Window surfaces: `WidgetTreeRenderer` composites each unchanged window from a cached texture
  (`WindowSurface`, drawn by the `WindowSurfaceRenderer` PiP renderer). Widgets must call
  `invalidate()` on any visual or layout change; the input routers already do for routed events.
  Custom widget classes keep their window uncached and always laid out unless they override
  `renderCacheSafe()`. Off: `-Dlamp.ui.cache=false` / `LAMP_UI_CACHE=false`. Check for missed
  invalidations: `-Dlamp.ui.cache.verify=true` / `LAMP_UI_CACHE_VERIFY=true`, or headless
  `frameBenchmark --args="verify"`; `--args="surfaces 15"` benchmarks the cached path.
- No linter/formatter task. Match surrounding style (tabs, 4-column continuation).

## Rendering gotchas (hard-earned)

- No raw GL / `RenderSystem` state hacks. Use `RenderPipeline` + `GuiElementRenderState`.
- `GuiGraphicsExtractor` has no public submit method. Use the `GuiGraphicsExtractorAccess` mixin
  accessor → `GuiRenderState.addGuiElement`.
- `BufferBuilder` attribute setters write **fixed sizes** regardless of declared format. Only use:
  `Position` RGB32_FLOAT, `Color` RGBA8_UNORM, `UV0`/`UV3` RG32_FLOAT, `UV1`/`UV2` RGBA8_UNORM,
  `LineWidth` R32_FLOAT. **Never declare `Normal` as RGB32_FLOAT** — `setNormal` writes 3 bytes and
  corrupts every following attribute (this caused the S1 diagonal-quad bug).
- GUI pipelines must bind `BindGroupLayouts.PROJECTION` + `DYNAMIC_TRANSFORMS`; text adds `SAMPLER0`.
  Shaders are GLSL 330 resources (`assets/lamp/shaders/core`), runtime-compiled for both backends.
- Quad vertex order is TL, BL, BR, TR. SDF borders are a border quad behind an inset fill.
- MSDF atlas (`assets/lamp/font/noto_sans.{json,png}`) ships in resources. Regenerate only with the
  README command; don't hand-edit. `LampFont` uploads it to a `GpuTexture`; GLSL pixel range scales
  with `window guiScale * userScale`.
- Scissor squares are per-state `ScreenRectangle`s; `UiRenderer.pushClip` converts logical units to
  GUI units.

## Current widget/API surface

- Widgets now include `Window`, `VStack`, `HStack`, `Grid`, `Spacer`, `ScrollContainer`, `Label`,
  `Button`, `ToggleSwitch`, `Slider`, `TextInput`, `Dropdown`, `ColorPicker`, `KeybindPicker`,
  `SearchFilterBar`, `CollapsibleSection`, `SpriteImage`, `SpriteButton`, `IconView` and
  `PopupPanel`. `ContextMenu` and `Overlay` are routed above windows.
- New platform APIs include `BindingRegistry`, `AccessibilityBus`/`PreeditEvent`,
  `Timeline`/`ScalarTransition`, `ToastQueue`, `SpriteButtonSkins`/`SpriteAssetRegistry`,
  `IconRegistry`, `UiInspector` and `PopupPanel`.
- Normal buttons, sprite buttons and collapsible headers are keyboard-focusable. Tab traversal is
  visual-order and Enter/Space activates the focused control.
- `Window.body()` is a STRETCH `VStack`. Call `WindowManager.layout()` before reading bounds;
  `applyClip()` fills clipped bounds for the semantic tree.
- IDs must be non-empty; layout uses `measure(Constraints)` then `arrange(Rect)`.
- `ui-core` uses Gson for config only. Minecraft supplies Gson at runtime; do not shade/bundle it.
  In general, third-party deps added to `ui-core` are not bundled into the mod jar — only Gson is
  guaranteed at runtime.
- Tests live in `ui-core`; `fabric-mod` has a test source set but no MC/GPU tests yet.

## Headless harness / snapshots

- `HeadlessDriver` drives clicks, drags, scrolls, keys, theme switches, resizes and a synthetic
  clock. The harness test writes `ui-core/build/ui-tree.json` and `ui-audit.json`.
- `LayoutAuditor` errors on zero-size widgets, overflow outside parents (except ScrollContainer),
  sibling overlap in stacks/grids, windows outside the viewport, and low theme contrast.
- `ImageDiff` compares PNGs (AWT/ImageIO) with a per-channel threshold.
- Current snapshots are automated **in-game** captures. `:fabric-mod:headlessGpuTest` separately
  verifies windowless Vulkan device creation, GLSL→SPIR-V, offscreen rendering and readback; it is
  not yet a full UI snapshot harness.

## Don't touch

- `build/`, `.gradle/`, `fabric-mod/run/` are generated/local state.
- No remote Maven publishing is configured; only `publishToMavenLocal`.
