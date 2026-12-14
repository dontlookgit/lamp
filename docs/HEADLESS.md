# Headless UI workflow

`HeadlessDriver` runs the complete layout/input model without Minecraft:

```java
HeadlessDriver driver = new HeadlessDriver(960, 640);
Window window = new Window("main", "Main", 420, 360).setPosition(30, 30);
Button apply = window.add(new Button("apply", "Apply").onClick(() -> {}));
driver.addWindow(window);
driver.refresh();

driver.click(apply.bounds().x() + 4, apply.bounds().y() + 4)
    .setTheme("clean_light")
    .advanceTime(400)
    .resizeViewport(800, 520);

UiTree tree = driver.tree();
List<LayoutDiagnostic> errors = driver.errors();
String json = driver.treeJson();
```

The JUnit suite writes:

- `ui-core/build/ui-tree.json`
- `ui-core/build/ui-audit.json`

The layout auditor checks zero-size widgets, child overflow, sibling overlap,
windows outside the viewport and theme contrast. The M4 harness runs all widgets
across responsive viewports and theme transitions.

Golden image comparison is separate because it requires a real GPU extraction:

```bash
./gradlew :ui-core:snapshotDiff \
  --args="expected.png actual.png 4 0.2"
```
