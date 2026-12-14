# Lamp

A 2D ClickGUI and 3D world-graphics library for **Minecraft Java 26.4** on Fabric.

Lamp renders through Mojang's **Renderpearl** stack (`RenderPipeline` + `GuiElementRenderState` +
shaders), never through raw OpenGL, so the same code runs on the Vulkan and OpenGL backends.

## Status

| Milestone | State |
|---|---|
| M0 — toolchain / project | ✅ building with the official 26.4 versions |
| S1 — rendering spike | ✅ verified on **Vulkan** and **OpenGL**, pixel-identical |
| M1 — UI core | ✅ themes, layout, windows, input, animations, JSON config + tests |
| M2 — headless harness | ✅ semantic tree, JSON export, layout auditor, scripted driver |
| M3 — MSDF / DPI / snapshots | ✅ shadows, exact rounded masks, batching, pooling, stats and goldens |
| M4 — widget suite + ClickGUI | ✅ complete widgets, overlays, config, HUD and demo |
| M5 — world renderer | ✅ immutable snapshots, custom pipelines, depth toggle and demo hooks |
| M6 — entity glow | ✅ native model outlines + offscreen box silhouette, blur and masked composite |
| M7 — packaging/docs | ✅ CI, local Maven publication, release assets and examples |
| UI platform additions | ✅ sprite skins/assets, bindings, accessibility, IME/Bidi, timelines, inspector, toasts, icons and popups |

### S1 evidence

![Vulkan](docs/screenshots/s1-vulkan.png)

Both backends render the same image; the only differing pixels are the backend label. Verified:
custom `RenderPipeline`, custom `GuiElementRenderState` submission, SDF rounded rectangles with
independent corner radii, vertical gradients, sub-pixel borders, soft shadows, nested scissor
clipping, and correct layering over a vanilla `fill`.

### M3 typography

![MSDF on Vulkan](docs/screenshots/m3-vulkan.png)

Noto Sans baked to a 1024x1024 MSDF atlas (48 px em, 8 px range, 193 glyphs), rendered through a
dedicated `RenderPipeline` + `GuiElementRenderState` with distance-field AA:

- kerning, line height, wrapping, explicit newlines
- left/center/right alignment against a layout width
- ellipsis truncation and `maxLines`
- sharp text from 9 px to 48 px UI units, independent of the atlas resolution
- DPI multiplier: the same UI at `LAMP_UI_SCALE=1.25` is `docs/screenshots/m3-dpi-1.25.png`
- OpenGL comparison: `docs/screenshots/m3-opengl.png` (visually identical; MSDF edge AA can differ
  by a few subpixel values between backends)

The atlas is generated offline and committed, so builds need no font tool:

```bash
msdf-atlas-gen \
  -font NotoSans-Regular.ttf -type msdf -format png \
  -size 48 -pxrange 8 -dimensions 1024 1024 \
  -chars "[0x20,0x7E],[0xA0,0xFF],0x2022,0x2026" \
  -json noto_sans.json -imageout noto_sans.png -fontname "Noto Sans"
```

Font licence: `docs/licenses/NotoSans-OFL.txt`.

### ClickGUI

![Lamp ClickGUI](docs/screenshots/m4-clickgui-vulkan-1x.png)

The production ClickGUI is opened with **Right Shift**. It includes themed windows,
window chrome, toggles, sliders, text input, dropdowns, color picking, key capture,
search/filtering, collapsible sections, context menus, tooltips and pinned HUD windows.
Layout values, the active theme and widget values persist in schema-2 JSON.

Set `LAMP_UI_INSPECTOR=1` before launch, or press **F3** in the ClickGUI, to show the
runtime inspector. It reports widget IDs, bounds, clipping, hit targets and current frame
allocation/draw statistics.

### World demo

![Lamp world renderer demo](docs/screenshots/m5-world-demo.png)

The deterministic demo covers projected ground grids, filled/wireframe boxes, tracers,
horizontal and vertical rings, and the through-wall ESP toggle.

### Snapshot diffing

`ImageDiff` compares two PNGs with a per-channel threshold and reports differing pixels,
percentage, max delta and mean delta. Unit tests cover identical images, single-pixel changes,
threshold behaviour and dimension mismatches. Snapshots are produced by the automated in-game
spike run. The separate windowless Vulkan harness compiles a shader to SPIR-V, renders offscreen
and verifies a readback pixel. Compare a new capture against a golden file with:

```bash
./gradlew :ui-core:snapshotDiff \
  --args="docs/screenshots/m4-clickgui-vulkan-1x.png fabric-mod/run/screenshots/lamp-clickgui.png 4 0.2"
```

Press **Right Shift** in game to open the ClickGUI. Set `LAMP_SPIKE=1` for the renderer
spike or `LAMP_SPIKE=clickgui` for the ClickGUI capture.

### What M1 provides

- `ui-core` is pure Java 25 with no Minecraft imports.
- `Theme` / `ThemeTokens` / `ThemeManager`: 3 built-in themes (`midnight_dark`,
  `frosted_glass`, `clean_light`) with lerped runtime switching and WCAG contrast checks.
- Layout: `VStack`, `HStack`, `Grid`, `Spacer`, `ScrollContainer`, padding/gaps/alignment,
  flex-grow, content-driven measurement.
- `WindowManager`: Z-order, dragging, edge/corner resizing, collapse, pinning, viewport clamping.
- `UiInputRouter` + `FocusStack`: top-most-window hit testing, click-to-front, drag capture,
  keyboard focus, double-click detection, overlay dismissal and scroll routing.
- Overlay layer for dropdowns and color pickers, animated context menus, hover routing and
  requested cursors.
- Frame-rate-independent `Animator` + easing.
- Versioned JSON `UiConfig` with atomic writes and safe fallback for corrupt/missing files.
- `./gradlew :ui-core:test` covers layout math, scrolling, window drag/resize/clamp, Z-order,
  focus routing, theme interpolation/contrast, and config round-trips.

### Headless workflow (M2)

No Minecraft or GPU is involved; the harness is a deterministic pure-JVM driver:

```java
HeadlessDriver driver = new HeadlessDriver(640, 420);
Window window = new Window("main", "Demo", 360, 320).setPosition(40, 40);
window.add(new Label("title", "Hello"));
Button apply = window.add(new Button("apply", "Apply").onClick(() -> {}));
driver.addWindow(window);
driver.refresh();

driver.click(apply.bounds().x() + 4, apply.bounds().y() + 4)
      .setTheme("clean_light")
      .advanceTime(500)           // synthetic clock
      .resizeViewport(800, 500);

UiTree tree = driver.tree();
List<LayoutDiagnostic> errors = driver.errors();
String json = driver.treeJson();
```

`./gradlew :ui-core:test` writes:

- `ui-core/build/ui-tree.json` — every widget's `id`, `type`, `text`, `bounds`,
  `clippedBounds`, `contentBounds`, `zIndex`, `visible` and children, plus theme tokens.
- `ui-core/build/ui-audit.json` — diagnostics (empty when clean).

The auditor fails on sibling overlap inside layout containers, child overflow (except inside a
`ScrollContainer`), zero-size visible widgets, windows outside the viewport, and low-contrast
theme text. Unit tests use deliberately broken fixtures to prove each rule fires.

Widgets: `Window`, `VStack`, `HStack`, `Grid`, `Spacer`, `ScrollContainer`, `Label`, `Button`,
`ToggleSwitch`, `Slider`, `TextInput`, `Dropdown`, `ColorPicker`, `KeybindPicker`,
`SearchFilterBar`, `CollapsibleSection`, `SpriteImage`, `SpriteButton`, `IconView` and
`PopupPanel`.

PNG sprite sheets and stretchable sheet-backed buttons/panels are supported directly:

```java
Identifier sheet = Identifier.fromNamespaceAndPath("mymod", "textures/gui/widgets.png");
SpriteRegion button = SpriteRegion.cell(96, 32, 32, 32, 0, 0);

ui.sprite(sheet, checkIcon, x, y, 24, 24);
ui.nineSlice(sheet, button, Insets.all(6), x, y, 220, 34);
```

Regions use sheet pixel coordinates and the renderer converts them to normalized UVs. The bundled
demo sheet is `assets/lamp/textures/gui/widgets.png`.

Stateful sprite buttons, pixel-art sampling and snapped nine-slices are supported:

```java
SpriteSkin normal = new SpriteSkin(sheetId, SpriteRegion.cell(128, 32, 32, 32, 0, 0), null);
SpriteSkin hover = normal.filter(SpriteFilter.NEAREST).integerSnap(true);
SpriteButton button = new SpriteButton("apply", "Apply", normal)
    .skins(new SpriteButtonSkins(normal, hover, hover, null, hover));
```

`SpriteAssetRegistry`/`SpriteAssetPack` provide theme-scoped sprite lookup and fallback.
`LampSpriteAssets` reloads packs with Fabric resources and logs missing keys/textures with their
expected resource paths. `IconRegistry` gives stable icon names and per-theme overrides.

### Post-milestone UI platform APIs

- `BindingRegistry` captures and restores toggle, slider, text, search, dropdown, color and keybind
  values without firing user callbacks during config restore:

  ```java
  BindingRegistry bindings = new BindingRegistry();
  bindings.bind(toggle);
  bindings.bind(slider);
  bindings.apply(loadedConfig);
  UiConfig updated = bindings.attachTo(loadedConfig);
  ```

- `UiInputRouter` provides visual-order Tab/Shift+Tab traversal, keyboard activation and IME
  preedit forwarding. Widgets expose `accessibleLabel`, `accessibleDescription`, semantic roles and
  `AccessibilityBus` announcements; the Fabric screen forwards those to Minecraft's narrator.
- `BidiTextOrder` and `TextInput` keep logical UTF-16 editing while rendering RTL runs in visual
  order, including composed IME text and grapheme-safe deletion.
- `Timeline`, `ScalarTransition` and `TransitionPreset` cover keyframes, once/loop/ping-pong modes,
  seeking, retargetable scalar animation and common easing curves.
- `ToastQueue` provides timed transitions and clickable action hooks. `ToastOverlay` renders it in
  the ClickGUI; resetting configuration demonstrates an Undo action.
- `PopupPanel` is a draggable/resizable `Window` with `WindowState` round-tripping and
  `clampTo(viewport)` for safe restoration.

### Quick start

```java
HeadlessDriver driver = new HeadlessDriver(960, 640);
Window window = new Window("settings", "Settings", 360, 320).setPosition(24, 24);
ToggleSwitch enabled = window.add(new ToggleSwitch("enabled", "Enabled"));
Slider volume = window.add(new Slider("volume", "Volume", 0, 100, 1, 72));
Dropdown mode = window.add(new Dropdown("mode")
    .options(List.of("Performance", "Balanced", "Quality"))
    .selected("Balanced")
    .manager(driver.windows()));
driver.addWindow(window);
driver.refresh();
```

See `docs/HEADLESS.md` for the semantic tree/auditor and `docs/ARCHITECTURE.md` for module
boundaries.

## Requirements

- JDK 25
- The Fabric toolchain downloads Minecraft 26.4, Fabric Loader 0.20.1, Fabric API 0.169.3+26.4

On this machine all Gradle commands run inside the `dev` distrobox, which provides JDK 25:

```bash
distrobox enter dev -- bash -lc 'cd /home/dontlook/Projects/Java/Lamp && ./gradlew build'
distrobox enter dev -- bash -lc 'cd /home/dontlook/Projects/Java/Lamp && ./gradlew runClient'
```

### Automated spike run

Set `LAMP_SPIKE=1` to open the spike screen, or `LAMP_SPIKE=clickgui` to open the production
ClickGUI, save a screenshot under `fabric-mod/run/screenshots/`, and stop the client:

```bash
distrobox enter dev -- bash -lc \
  'cd /home/dontlook/Projects/Java/Lamp && LAMP_SPIKE=1 ./gradlew :fabric-mod:runClient'
```

World demo hooks: set `LAMP_SPIKE=world` for the projected demo,
`LAMP_WORLD_DEMO=1` for in-world geometry, and `LAMP_GLOW_DEMO=1` for a glow target.
Frame stats can be shown with `LAMP_STATS=1`.

The true windowless Vulkan harness initializes SDL in offscreen mode, creates a Renderpearl
Vulkan device, compiles GLSL with shaderc, clears a 4x4 offscreen texture, copies it back and
checks the pixel:

```bash
./gradlew :fabric-mod:headlessGpuTest
```

## Layout

```
ui-core/      pure-Java model: themes, layout, widgets, window manager, input, config
fabric-mod/   Fabric client mod: pipelines, render states, shaders, world renderer
docs/         verified screenshots
```

`ui-core` has no Minecraft imports and is merged into the shipped mod jar. It depends on Gson
only for config persistence; Minecraft already ships Gson at runtime.

## Backend matrix

| Backend | Verified |
|---|---|
| Vulkan (default) | ✅ AMD RADV, Mesa 26.2.4 |
| OpenGL 4.6 core | ✅ SDF shapes pixel-identical; MSDF AA differs subpixel-wise |
| Headless layout | ✅ pure JVM, no GPU |
| Automated snapshots | ✅ in-game spike run writes PNGs with no interaction |
| ClickGUI Vulkan/OpenGL | ✅ maximum channel delta 1 at 1x |

Switch backends in Options → Video Settings → Graphics API (restart required), or set
`preferredGraphicsBackend` in `options.txt`.

## Known limitations

- Rounded masks encode one rounded shape per draw. Window content plus rectangular child clips is
  exact; arbitrary intersections of two differently rounded masks collapse to the intersection
  bounds with the larger radius.
- Glow uses native model outlines when a target matches an entity render state. Otherwise it uses
  the offscreen box silhouette fallback, which cannot preserve model contours or exact world
  occlusion.
- The windowless harness currently probes device creation, shaderc compilation, offscreen clear and
  readback; full UI snapshots still use the automated in-game capture path.
- PNG buttons currently render through the textured GUI blit path. They support rectangular scissor
  clipping and sampler selection, but shader-side rounded masks and texture tinting are not yet
  applied to sprite fragments.
- Textual RTL ordering is implemented, but the shipped MSDF atlas is Latin-1 plus common
  punctuation; full non-Latin font fallback remains outside the bundled asset set.

## Roadmap

1. ✅ M1 themes, flex layout, window manager, input focus, config
2. ✅ M2 headless driver, JSON layout tree, layout auditor
3. ✅ M3 MSDF text, DPI normalization, automated snapshots, image diff
4. ✅ M4 complete widget suite + demo ClickGUI
5. ✅ M5 3D lines/boxes/rings with depth toggle and custom pipelines
6. ✅ M6 native model outlines + offscreen silhouette, blur and masked composite
7. ✅ M7 docs, examples, CI and local Maven publication
8. ✅ UI platform additions: sprite assets, reactive bindings, accessibility/IME, timelines,
   inspector, toasts, icons and draggable popups

## Local Maven

```bash
./gradlew publishToMavenLocal
```

Artifacts are published as `dev.dontlook.lamp:ui-core:0.1.0` and
`dev.dontlook.lamp:fabric-mod:0.1.0`.

## License

MIT.
