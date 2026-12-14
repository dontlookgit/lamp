# Lamp — TODO

Status: **All listed milestones and post-milestone UI platform additions are complete.** M6 uses
native model outlines for matched entities and the offscreen box silhouette/blur/composite path
for fallback targets.
Last verified 2026-12-14: 190 tests with zero failures, full build, Javadoc, schema-2 persistence,
local Maven publication, windowless Vulkan shaderc/readback, ClickGUI at 1x/1.25x on Vulkan and
OpenGL, sprite-sheet reload/icon rendering, keyboard traversal and the runtime inspector.

Legend: **P0** = blocks the next milestone, **P1** = needed for a shippable library,
**P2** = polish/optional. Check items off only after the listed verification exists.

## M4 — Widget suite + demo ClickGUI

- [x] **P0** `ToggleSwitch`: animated knob/track, theme colors, `onChanged(Boolean)`, keyboard toggle.
      Verified by `ToggleSwitchTest`, pointer/focus routing tests, and Vulkan spike at 1x/1.25x.
- [x] **P0** `Slider`: float/int, min/max/step, drag capture outside bounds, Ctrl-click/double-click
      numeric input, value formatting, `onChanged`.
      Verified by `SliderTest`, `SliderIntegrationTest`, deterministic double-click routing tests,
      full build, and Vulkan spike at 1x/1.25x.
- [x] **P0** `TextInput` (`Focusable`): caret, selection, shift+arrows, Home/End, Backspace/Delete,
      clipboard copy/paste/cut, max length, filter, horizontal scrolling.
- [x] **P0** Popup/overlay layer in `WindowManager` + `UiInputRouter`: dropdowns, color pickers and
      tooltips must render above windows and consume outside clicks before the window below.
- [x] **P0** `Dropdown` / `ComboBox`: popup list, keyboard navigation, scroll, selected value.
- [x] **P0** `Window` chrome: collapse/pin/close buttons with hit zones, hover states, cursor changes.
      Collapse/pin flags exist; close needs a new flag; chrome is not rendered yet.
- [x] **P0** Wire `ThemeManager` + `ConfigStore` + `WindowManager` into a real `ClickGuiScreen`
      opened by the keybind. Save on close, load on startup, reset button.
- [x] **P0** Demo ClickGUI exercising every widget, all 3 themes, live theme switch with lerping.
- [x] **P1** `KeybindPicker`: capture key/mouse, Esc cancels, clear/rebind, shows key name.
- [x] **P1** `ColorPicker`: HSV area, hue/alpha bars, hex input, drag, popup layer.
- [x] **P1** `SearchFilterBar`: text input + clear button + filter callback.
- [x] **P1** `CollapsibleSection`: header chevron, animated content height.
- [x] **P1** Hover routing (`mouseMoved`) and requested cursor; hover animations for buttons/toggles.
- [x] **P1** Config schema covers widget values (not just window frames) + migration from schema 1.
- [x] **P1** Pinned windows render while the ClickGUI is closed via Fabric `HudElementRegistry`.
- [x] **P2** Tooltips, context menus, keyboard focus outlines.

**M4 done when:** demo opens in game, every widget is usable, theme switch animates, positions and
values survive a restart, `HeadlessDriver` scenarios cover each widget, and the layout auditor is
clean at 1x/1.25x/2x.

## M3 leftovers / rendering finish

- [x] **P0** MSDF text drop shadows (offset + alpha, separate quad or shader param).
- [x] **P1** True rounded clipping for scroll content inside rounded windows. Hardware scissor is
      rectangular; implement either an inset + corner-mask pass or an offscreen rounded mask.
- [x] **P1** Atlas glyph coverage: arrows/triangles/check/cross are missing and currently fall back
      to `?`. Merge a symbol font with `-and`, or commit to ASCII glyphs (`v`, `^`, `x`).
- [x] **P1** Snapshot golden baselines + Gradle task/CLI: render at 1x/1.25x/2x on Vulkan and GL,
      diff with `ImageDiff`, fail with actionable output.
- [x] **P1** Render-state pooling: one `SdfRectState`/`MsdfTextState` per element allocates every
      frame; reuse carriers and avoid `new Matrix3x2f` per state.
- [x] **P1** Frame stats: draw calls, vertices, text quads, scissor switches; optional F3 overlay.
- [x] **P2** Glassmorphism: use `blurBeforeThisStratum` and/or layered translucent surfaces; document
      the limitation if true backdrop blur is out of scope.
- [x] **P2** Bold/second font weight (theme font styles) and MSDF metrics wiring for `Label`.
- [x] **P2** Verify/retain batching: consecutive text runs sharing pipeline + atlas + scissor should
      merge into one `Draw`; measure and avoid interleaving that splits batches.

## M5 — 3D world renderer

- [x] **P0** Extraction snapshot on `LevelExtractionEvents.END_EXTRACTION`: camera, line segments,
      boxes, rings, colors; immutable frame data, thread-safe.
- [x] **P0** Submission on `LevelRenderEvents.COLLECT_SUBMITS` via
      `SubmitNodeCollector.order(i).submitCustomGeometry(...)`. `RenderType.create` is
      package-private → add an invoker mixin (or use the raw `RenderPass` path).
- [x] **P0** Custom world pipelines: billboard-quad line ribbons (`PrimitiveTopology.QUADS`, SDF
      falloff; no `LINES`), filled translucent boxes, box outlines, spheres, rings.
- [x] **P0** Depth toggle: `DepthStencilState` LEQUAL for normal, ALWAYS/no-write for through-wall.
- [x] **P0** `StagedVertexBuffer` reuse/double-buffering; no per-frame vertex arrays.
- [x] **P1** World matrices/fog bind groups (`MATRICES_FOG_SNIPPET`), correct camera transform.
- [x] **P1** Frustum culling, distance fade, 10k-line stress test, frame-time budget.
- [x] **P1** World demo/spike (boxes, tracers, rings, ESP toggle) + screenshot.
- [x] **P2** Sphere/ring tessellation quality settings.

## M6 — Entity glow

- [x] **P0** Offscreen `GpuTextureView` + `RenderPass` via `RenderSystem.getDevice()`; handle resize.
- [x] **P0** Flat-color silhouette pass for targeted entities (model boxes/state re-render).
- [x] **P0** Two-pass separable Gaussian/Kawase blur shader (horizontal then vertical).
- [x] **P1** Composite back with inner silhouette masked out (no washed-out entity textures).
- [x] **P1** Fallback screen-space soft bbox aura if entity silhouette access is impractical.
- [x] **P1** Toggle in config/theme, per-target colors, performance budget.
- [x] **P2** Occlusion/depth correctness and fade with distance.

## M7 — Packaging, docs, CI

- [x] **P0** README API quick start + architecture/headless docs (keep screenshots current).
- [x] **P0** Verify `./gradlew publishToMavenLocal` and document consuming `dev.dontlook.lamp:ui-core`
      / the mod jar.
- [x] **P1** Example mod/source showing `HeadlessDriver`, widgets, theme switch, 3D primitives.
- [x] **P1** Javadoc for the public API; `sourcesJar` already configured.
- [x] **P1** GitHub Actions: build + `ui-core:test` on push/PR; cache Gradle; upload mod jar.
      Optional client smoke on Xvfb + Mesa (GL) or lavapipe (Vulkan); no secrets.
- [x] **P1** Mod icon + `fabric.mod.json` metadata/description polish.
- [x] **P1** License/third-party notices: MIT project, Noto Sans OFL (`docs/licenses/`).
- [x] **P1** Versioning/changelog/release checklist.
- [x] **P2** Mark `Prompt.txt`/`Project.txt` as historical or move them under `docs/`.
- [x] **P2** Update `AGENTS.md` widget list/status when M4 lands.

## Deferred / known limitations (do not claim these work)

- [x] **P1** True windowless GPU harness (`VulkanBackend.createDevice` + GLSL→SPIR-V with shaderc).
      Snapshots are currently automated **in-game** captures (`LAMP_SPIKE=1`), not headless GPU.
- [x] **P1** Replace the current hardware-rectangular scissor with an exact rounded clip mask.
- [x] **P2** Glass/backdrop blur (vanilla `blurBeforeThisStratum` only).
- [x] **P2** Full font fallback chains for non-Latin scripts (atlas is Latin-1 + punctuation).
- [x] **P2** In-game hover/cursor polish and accessibility affordances.

## Cross-cutting quality

- [x] **P1** Widget/unit tests for popup routing, text editing, sliders, key capture, config migration.
- [x] **P1** MC/GPU tests or a documented manual matrix for both backends on pipeline changes.
- [x] **P1** Allocation/frame-time profile: render states, text layout, scissor tree, config saves.
- [x] **P1** Remove unused helpers (`Axis`, `Container.mainExtent/crossExtent`, stray imports) and
      fix Gradle deprecation warnings before Gradle 10.
- [x] **P1** Verify UI scale 1.25/1.5 bounds + scissor correctness after widget integration.
- [x] **P2** CI matrix for Java 25 / Gradle wrapper / Loom compatibility.

## Post-milestone UI platform additions

- [x] **P0** Stateful sprite skins for `SpriteButton`: normal, hover, pressed, disabled and selected states.
- [x] **P0** Native pixel-art texture filtering controls and integer-snapped nine-slice rendering.
- [x] **P0** Theme-specific sprite/asset packs, hot reload, and actionable missing-resource diagnostics.
- [x] **P0** Reactive data binding with automatic widget value capture/apply and config persistence.
- [x] **P0** Complete keyboard focus traversal, accessibility/narration metadata and announcements.
- [x] **P0** IME composition events and RTL/bidi-aware text input and MSDF layout.
- [x] **P0** Animation timelines and reusable transition presets beyond scalar `Animator`.
- [x] **P0** Runtime UI inspector showing IDs, bounds, clipping, allocation counts and hit targets.
- [x] **P0** Toast/notification queue with timed transitions and action hooks.
- [x] **P0** Reusable icon registry backed by sprite-sheet regions.
- [x] **P1** Draggable popup panels with bounds persistence and safe viewport clamping.

## Verification commands

```bash
# fast logic loop
distrobox enter dev -- bash -lc 'cd /home/dontlook/Projects/Java/Lamp && ./gradlew :ui-core:test'

# full build (tests + remap jar)
distrobox enter dev -- bash -lc 'cd /home/dontlook/Projects/Java/Lamp && ./gradlew build'

# visual spike (auto screenshot + exit)
distrobox enter dev -- bash -lc 'cd /home/dontlook/Projects/Java/Lamp && LAMP_SPIKE=1 ./gradlew :fabric-mod:runClient'

# DPI spike
distrobox enter dev -- bash -lc 'cd /home/dontlook/Projects/Java/Lamp && LAMP_SPIKE=1 LAMP_UI_SCALE=1.25 ./gradlew :fabric-mod:runClient'
```

Check `fabric-mod/run/screenshots/lamp-spike.png`, `ui-core/build/ui-tree.json`, and
`ui-core/build/ui-audit.json` after a run. Switch `preferredGraphicsBackend` in
`fabric-mod/run/options.txt` to re-test OpenGL.
