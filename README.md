# Lamp

Lamp is a client-side Fabric mod and Java UI library for **Minecraft Java 26.4**.

It adds a customizable ClickGUI and gives mod developers themed windows, widgets,
PNG sprite buttons, smooth text, world overlays and entity glow.

![Lamp ClickGUI](docs/screenshots/m4-clickgui-vulkan-1x.png)

## Requirements

- Minecraft Java 26.4
- Fabric Loader 0.20.1 or newer
- Fabric API
- Java 25

Lamp is client-side only. It does not need to be installed on a server.

## Install

1. Install the Fabric Loader for Minecraft 26.4.
2. Install Fabric API into your `mods` folder.
3. Download the latest Lamp jar from the
   [Releases page](https://github.com/dontlookgit/lamp/releases).
4. Put the Lamp jar in your Minecraft `mods` folder.
5. Start Minecraft using the Fabric profile.

The `mods` folder is normally here:

- Windows: `%appdata%\.minecraft\mods`
- macOS: `~/Library/Application Support/minecraft/mods`
- Linux: `~/.minecraft/mods`

## Open Lamp

Press **Right Shift** in game to open or close the ClickGUI.

You can:

- drag a window by its title bar
- resize it from the edges or corners
- collapse, pin or close it with the header buttons
- change the theme with the theme buttons
- navigate controls with **Tab** and **Shift+Tab**
- activate a focused button with **Enter** or **Space**
- press **F3** to show the UI inspector

Lamp saves window positions, themes and widget values automatically. The config is
stored at:

```text
<minecraft-folder>/config/lamp/ui.json
```

Deleting that file resets Lamp to its defaults.

## Included Controls

- Windows, scroll areas and collapsible sections
- Buttons and PNG sprite buttons
- Toggles and sliders
- Text fields with selection, clipboard and IME support
- Dropdowns, color pickers and keybind pickers
- Tooltips, notifications and draggable popup panels
- Three built-in themes with animated switching

## Example: Create a Window

```java
HeadlessDriver driver = new HeadlessDriver(960, 640);

Window window = new Window("settings", "Settings", 360, 300)
    .setPosition(30, 30);

window.add(new ToggleSwitch("enabled", "Enabled", true));
window.add(new Slider("volume", "Volume", 0, 100, 1, 72));
window.add(new Button("reset", "Reset")
    .onClick(() -> System.out.println("Reset")));

driver.addWindow(window);
driver.refresh();
```

## Example: Draw World Shapes

```java
LampWorldRenderer.addExtractor(builder -> builder
    .line(new WorldFrameSnapshot.Line(
        0, 64, 0, 8, 64, 0, 0xCC6C8CFF, false
    ))
    .box(new WorldFrameSnapshot.Box(
        -1, 64, -1, 1, 66, 1, 0x6648D6C0, false, true
    ))
    .ring(new WorldFrameSnapshot.Ring(
        0, 64, 0, 3, 64, 0xCC48D6C0, true
    ))
);
```

## More Examples

- [Headless UI example](examples/HeadlessExample.java)
- [World rendering example](examples/WorldExample.java)

## Build From Source

```bash
./gradlew build
```

The mod jar is written to:

```text
fabric-mod/build/libs/fabric-mod-0.2.0.jar
```

## Troubleshooting

- Make sure Minecraft is exactly **26.4**.
- Make sure Fabric API is installed.
- Make sure Minecraft is running with Java 25.
- If the GUI looks wrong after an update, delete `config/lamp/ui.json`.
- Check `logs/latest.log` if Lamp does not appear in the mod list.

## Links

- [Latest release](https://github.com/dontlookgit/lamp/releases/latest)
- [Examples](examples/README.md)
- [Headless guide](docs/HEADLESS.md)
- [Architecture](docs/ARCHITECTURE.md)
- [License](LICENSE)
