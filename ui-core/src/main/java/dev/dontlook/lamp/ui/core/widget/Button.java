package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.Focusable;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.text.TextMetrics;

/** Minimal pressable button; the renderer supplies the visual states. */
public class Button extends Widget implements Focusable {
	private String text;
	private float fontSize = 11.0f;
	private Insets padding = Insets.symmetric(10.0f, 6.0f);
	private float minHeight = 24.0f;

	private Runnable onClick;
	private boolean pressed;
	private boolean hovered;
	private boolean focused;

	public Button(String id, String text) {
		super(id);
		this.text = text == null ? "" : text;
	}

	public Button onClick(Runnable action) {
		invalidate();
		onClick = action;
		return this;
	}

	public Button fontSize(float value) {
		invalidate();
		fontSize = Math.max(1.0f, value);
		return this;
	}

	public float fontSize() {
		return fontSize;
	}

	public Button padding(Insets value) {
		invalidate();
		padding = value;
		return this;
	}

	public Button minHeight(float value) {
		invalidate();
		minHeight = Math.max(0.0f, value);
		return this;
	}

	public Button text(String value) {
		invalidate();
		text = value == null ? "" : value;
		return this;
	}

	public boolean pressed() {
		return pressed;
	}

	public boolean hovered() {
		return hovered;
	}

	public void setHovered(boolean value) {
		if (hovered != value) {
			invalidate();
		}
		hovered = value;
	}

	public boolean focused() {
		return focused;
	}

	public void activate() {
		if (enabled() && onClick != null) {
			onClick.run();
		}
	}

	@Override
	public String displayText() {
		return text;
	}

	@Override
	public Size measure(Constraints constraints) {
		float width = TextMetrics.APPROXIMATE.width(text, fontSize) + padding.horizontal();
		float height = Math.max(TextMetrics.APPROXIMATE.lineHeight(fontSize) + padding.vertical(), minHeight);
		return constrain(constraints, width, height);
	}

	@Override
	public boolean onPointerDown(PointerEvent event) {
		invalidate();
		if (!enabled()) {
			return false;
		}
		pressed = true;
		return true;
	}

	@Override
	public boolean onPointerUp(PointerEvent event) {
		invalidate();
		boolean wasPressed = pressed;
		pressed = false;
		if (wasPressed && enabled() && bounds().contains(event.x(), event.y())) {
			activate();
			return true;
		}
		return wasPressed;
	}

	@Override
	public boolean onKeyPressed(KeyInput event) {
		invalidate();
		if (!enabled() || event.repeat()) {
			return false;
		}
		if (event.key() == KeyInput.KEY_SPACE || event.key() == KeyInput.KEY_ENTER) {
			activate();
			return true;
		}
		return false;
	}

	@Override
	public void onFocusGained() {
		invalidate();
		focused = true;
	}

	@Override
	public void onFocusLost() {
		invalidate();
		focused = false;
		pressed = false;
	}
}
