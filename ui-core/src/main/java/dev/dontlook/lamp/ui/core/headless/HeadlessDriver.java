package dev.dontlook.lamp.ui.core.headless;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.input.FocusStack;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.input.UiInputRouter;
import dev.dontlook.lamp.ui.core.theme.ThemeManager;
import dev.dontlook.lamp.ui.core.theme.Themes;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.WindowManager;

import java.util.List;

/**
 * Fluent, deterministic UI driver: no Minecraft, no GL, no wall clock. Agents
 * script interactions, advance a synthetic clock, dump the semantic tree and
 * run the layout auditor.
 */
public final class HeadlessDriver {
	private final WindowManager windows = new WindowManager();
	private final FocusStack focus = new FocusStack();
	private final ThemeManager themes = new ThemeManager();
	private final UiInputRouter router;
	private final LayoutAuditor auditor = new LayoutAuditor();
	private final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private float mouseX;
	private float mouseY;
	private float timeSeconds;

	public HeadlessDriver(float width, float height) {
		windows.setViewport(new Rect(0.0f, 0.0f, width, height));
		router = new UiInputRouter(windows, focus);
	}

	public WindowManager windows() {
		return windows;
	}

	public FocusStack focus() {
		return focus;
	}

	public ThemeManager themes() {
		return themes;
	}

	public UiInputRouter router() {
		return router;
	}

	public float timeSeconds() {
		return timeSeconds;
	}

	public Window addWindow(Window window) {
		return windows.add(window);
	}

	public HeadlessDriver moveMouse(float x, float y) {
		mouseX = x;
		mouseY = y;
		return this;
	}

	public HeadlessDriver mouseDown(PointerButton button) {
		router.mousePressed(new PointerEvent(mouseX, mouseY, button, 0));
		return this;
	}

	public HeadlessDriver mouseUp(PointerButton button) {
		router.mouseReleased(new PointerEvent(mouseX, mouseY, button, 0));
		return this;
	}

	public HeadlessDriver click() {
		return click(mouseX, mouseY);
	}

	public HeadlessDriver click(float x, float y) {
		moveMouse(x, y);
		mouseDown(PointerButton.LEFT);
		mouseUp(PointerButton.LEFT);
		return this;
	}

	public HeadlessDriver drag(float fromX, float fromY, float toX, float toY, int steps) {
		int count = Math.max(steps, 1);
		moveMouse(fromX, fromY);
		mouseDown(PointerButton.LEFT);
		for (int i = 1; i <= count; i++) {
			float t = (float) i / count;
			moveMouse(
				fromX + (toX - fromX) * t,
				fromY + (toY - fromY) * t
			);
			router.mouseDragged(new PointerEvent(mouseX, mouseY, PointerButton.LEFT, 0));
		}
		mouseUp(PointerButton.LEFT);
		return this;
	}

	public HeadlessDriver scroll(float delta) {
		router.scroll(new PointerEvent(mouseX, mouseY, PointerButton.LEFT, 0), delta);
		return this;
	}

	public HeadlessDriver typeText(String text) {
		if (text != null) {
			for (int i = 0; i < text.length(); i++) {
				focus.charTyped(text.charAt(i));
			}
		}
		return this;
	}

	public HeadlessDriver pressKey(int key, int modifiers) {
		focus.keyPressed(new KeyInput(key, 0, modifiers, false));
		return this;
	}

	public HeadlessDriver advanceTime(float milliseconds) {
		float seconds = Math.max(milliseconds, 0.0f) / 1000.0f;
		timeSeconds += seconds;
		themes.update(seconds);
		windows.update(seconds);
		return this;
	}

	public HeadlessDriver setTheme(String themeId) {
		themes.setTheme(Themes.byId(themeId));
		return this;
	}

	public HeadlessDriver resizeViewport(float width, float height) {
		windows.setViewport(new Rect(0.0f, 0.0f, width, height));
		return refresh();
	}

	public HeadlessDriver refresh() {
		windows.layout();
		windows.applyClip();
		return this;
	}

	public UiTree tree() {
		refresh();
		return TreeDumper.dump(windows, themes.theme().id(), themes.tokens());
	}

	public String treeJson() {
		return gson.toJson(tree());
	}

	public List<LayoutDiagnostic> audit() {
		return auditor.audit(tree());
	}

	public List<LayoutDiagnostic> errors() {
		return audit().stream()
			.filter(diagnostic -> diagnostic.severity() == LayoutDiagnostic.Severity.ERROR)
			.toList();
	}
}
