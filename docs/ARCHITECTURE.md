# Architecture

## `ui-core`

`ui-core` is a pure Java 25 retained UI model. It owns themes, animation, layout,
widget state, focus, input routing, overlays, configuration and the headless
driver. It must not import Minecraft, Blaze3D or Renderpearl.

Renderers consume the arranged widget tree. Interactive behavior remains in the
model, which keeps all logic and layout tests deterministic and GPU-free.

The platform layer also contains:

- `BindingRegistry`/`BoundValue`: typed widget-to-config capture and silent restore.
- `AccessibilityBus` and `AccessibilityNode`: platform-neutral focus metadata and narration events.
- `PreeditEvent` and `BidiTextOrder`: transient IME composition and visual RTL ordering.
- `Timeline`/`ScalarTransition`: keyframe and reusable scalar animation.
- `ToastQueue`: timed notifications with action hooks.
- `SpriteAssetRegistry`, `SpriteButtonSkins` and `IconRegistry`: theme-aware sprite lookup, stateful
  skins and stable named icons.
- `UiInspector` and `PopupPanel`: runtime tree diagnostics and persisted floating panels.

## `fabric-mod`

The Fabric module owns Renderpearl pipelines, shaders, GUI render states, input
adaptation and world hooks:

- `UiRenderer` provides primitives and frame-scoped state pools.
- `SpriteRegion` and `NineSliceLayout` describe PNG sheet UV regions and stretchable
  sheet-backed controls without adding Minecraft types to `ui-core`. Texture sampling and
  integer snapping are selected per `SpriteSkin`.
- `WidgetTreeRenderer` maps retained widgets to renderer calls.
- `ClickGuiScreen` adapts Minecraft pointer/keyboard/clipboard/IME input and bridges
  `AccessibilityBus` to the narrator.
- `LampSpriteAssets` validates theme sprite packs during Fabric resource reloads and reports
  missing textures with actionable paths.
- `PinnedHudState` publishes pinned windows through `HudElementRegistry`.
- `LampWorldRenderer` extracts immutable geometry and submits custom world
  render types.
- `EntityGlowPostProcessor` owns offscreen silhouette, two-pass blur and masked
  composite targets.
- `EntityGlowManager` matches targets to native entity render states and keeps
  box silhouettes as fallback geometry.

`UiRenderer.beginFrame()` must run exactly once at the beginning of GUI
extraction. Render-state carriers rotate across two generations so the prior
frame remains valid while it is submitted.

## Overlays

`WindowManager` keeps windows and overlays in separate layers. Overlays always
hit-test and render above windows. An outside pointer press dismisses the top
overlay and is consumed before the window below.

## Configuration

Schema 2 stores window geometry and typed widget values. Older schemas migrate
safely on load. Writes are atomic and corrupt files fall back to defaults.

## Rendering rules

- No raw OpenGL state changes.
- Use `RenderPipeline` plus declared vertex formats.
- Use `GuiElementRenderState` for GUI geometry.
- Use `submitCustomGeometry` for world geometry.
- SDF borders are a border quad behind an inset fill.
- GUI quad order is TL, BL, BR, TR.
- MSDF runs sharing color, pose, scissor and rounded mask are accumulated into
  one pooled render state.
- The windowless Vulkan harness is runnable with `:fabric-mod:headlessGpuTest`.
