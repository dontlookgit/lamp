# Changelog

## 0.2.0 — 2026-12-18

- Added a headless 600-frame ClickGUI benchmark, bit-exact golden frame and
  text-layout outputs, and a `GuiTarget` seam for exercising the production
  renderer without Minecraft.
- Reduced ClickGUI frame cost by memoising MSDF text runs and slider formatting,
  packing rounded-clip attributes once per state and using indexed text vertex
  loops.
- Added `Widget.invalidate()`/`revision()` change tracking and incremental
  window layout and clipping. Custom widget classes can opt in to caching by
  overriding `renderCacheSafe()`.
- Added cached offscreen window surfaces that composite unchanged windows from
  a texture, with verification and disable switches for debugging.
- Fixed nested clipping when a collapsible section's content is scrolled outside
  its window.
- Improved the headless 600-frame benchmark from 284.9 µs to 31.0 µs median per
  frame (9.2x) in interleaved A/B runs.

## 0.1.0 — 2026-12-14

- Added the pure-Java `ui-core` retained widget, theme, layout, input and config
  framework.
- Added SDF rounded rectangles, MSDF text, DPI normalization and in-game image
  snapshots for Vulkan and OpenGL.
- Added toggle, slider, text input, dropdown, keybind picker, color picker,
  search filter and collapsible widgets with overlay routing.
- Added window chrome, a config-backed ClickGUI, theme transitions, pinned HUD
  windows, context menus, tooltips and hover cursors.
- Added immutable world geometry extraction/submission, custom depth-toggled
  world pipelines and glowing bounds.
- Added headless interaction/audit scenarios, schema migration, frame stats,
  snapshot diffing and CI packaging.
- Added theme-aware sprite asset packs, stateful PNG button skins, nearest/linear
  filtering, snapped nine-slices, reusable icon registries and missing-resource
  diagnostics.
- Added typed reactive widget bindings, schema-2 persistence, complete keyboard
  traversal, narrator metadata, IME composition and bidi-aware text editing.
- Added animation timelines and presets, a runtime UI inspector, action-capable
  toasts and persisted draggable popup panels.
