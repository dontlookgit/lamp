package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.anim.Animator;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.Focusable;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.text.TextMetrics;

import java.util.function.Consumer;

/**
 * Animated boolean switch with an optional label. Pointer and keyboard input
 * update the value; renderers resolve the active/inactive colours from the
 * current {@code ThemeTokens}.
 */
public final class ToggleSwitch extends Widget implements Focusable {
	private String text;
	private boolean value;
	private Consumer<Boolean> onChanged;

	private float fontSize = 11.0f;
	private float trackWidth = 34.0f;
	private float trackHeight = 18.0f;
	private float labelGap = 8.0f;
	private float knobInset = 2.0f;

	private final Animator position;
	private boolean pressed;
	private boolean hovered;
	private boolean focused;

	public ToggleSwitch(String id, String text) {
		this(id, text, false);
	}

	public ToggleSwitch(String id, String text, boolean value) {
		super(id);
		this.text = text == null ? "" : text;
		this.value = value;
		this.position = new Animator(value ? 1.0f : 0.0f, 0.16f, t -> {
			float x = Math.clamp((float) t, 0.0f, 1.0f);
			return 1.0f - (1.0f - x) * (1.0f - x) * (1.0f - x);
		});
	}

	public ToggleSwitch onChanged(Consumer<Boolean> listener) {
		invalidate();
		onChanged = listener;
		return this;
	}

	public ToggleSwitch text(String newText) {
		invalidate();
		text = newText == null ? "" : newText;
		return this;
	}

	public ToggleSwitch fontSize(float newFontSize) {
		invalidate();
		fontSize = Math.max(1.0f, newFontSize);
		return this;
	}

	public ToggleSwitch trackSize(float width, float height) {
		invalidate();
		trackWidth = Math.max(16.0f, width);
		trackHeight = Math.max(10.0f, height);
		knobInset = Math.min(knobInset, trackHeight * 0.25f);
		return this;
	}

	public ToggleSwitch knobInset(float inset) {
		invalidate();
		knobInset = Math.clamp(inset, 0.0f, trackHeight * 0.4f);
		return this;
	}

	public String text() {
		return text;
	}

	public float fontSize() {
		return fontSize;
	}

	public boolean value() {
		return value;
	}

	/**
	 * Sets the programmatic value without invoking {@link #onChanged(Consumer)}.
	 * User gestures call {@link #toggle()}, which also notifies the listener.
	 */
	public ToggleSwitch value(boolean newValue) {
		invalidate();
		setValue(newValue);
		return this;
	}

	public void setValue(boolean newValue) {
		invalidate();
		if (value == newValue) {
			return;
		}
		value = newValue;
		position.animateTo(value ? 1.0f : 0.0f);
	}

	/** Toggles as a user gesture and notifies the change listener. */
	public boolean toggle() {
		invalidate();
		if (!enabled()) {
			return false;
		}
		setValue(!value);
		if (onChanged != null) {
			onChanged.accept(value);
		}
		return true;
	}

	public float knobProgress() {
		return position.value();
	}

	public boolean pressed() {
		return pressed;
	}

	public boolean hovered() {
		return hovered;
	}

	public ToggleSwitch setHovered(boolean newHovered) {
		if (hovered != newHovered) {
			invalidate();
		}
		hovered = newHovered;
		return this;
	}

	public boolean focused() {
		return focused;
	}

	/** Track bounds are right-aligned; the label occupies the remaining width. */
	public Rect trackBounds() {
		float width = Math.min(trackWidth, bounds.width());
		float height = Math.min(trackHeight, bounds.height());
		return new Rect(
			bounds.right() - width,
			bounds.y() + (bounds.height() - height) * 0.5f,
			width,
			height
		);
	}

	public Rect knobBounds() {
		Rect track = trackBounds();
		float diameter = Math.max(0.0f, track.height() - knobInset * 2.0f);
		float travel = Math.max(0.0f, track.width() - diameter - knobInset * 2.0f);
		return new Rect(
			track.x() + knobInset + travel * knobProgress(),
			track.y() + (track.height() - diameter) * 0.5f,
			diameter,
			diameter
		);
	}

	@Override
	public String displayText() {
		return text;
	}

	@Override
	public Size measure(Constraints constraints) {
		float labelWidth = text.isEmpty() ? 0.0f : TextMetrics.APPROXIMATE.width(text, fontSize);
		float gap = text.isEmpty() ? 0.0f : labelGap;
		float height = Math.max(TextMetrics.APPROXIMATE.lineHeight(fontSize), trackHeight);
		return constrain(constraints, labelWidth + gap + trackWidth, height);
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
		if (!wasPressed) {
			return false;
		}
		if (enabled() && bounds.contains(event.x(), event.y())) {
			toggle();
		}
		return true;
	}

	@Override
	public boolean onKeyPressed(KeyInput event) {
		invalidate();
		if (!enabled() || event.repeat()) {
			return false;
		}
		if (event.key() == KeyInput.KEY_SPACE || event.key() == KeyInput.KEY_ENTER) {
			toggle();
			return true;
		}
		return false;
	}

	@Override
	public void update(float deltaSeconds) {
		if (position.running()) {
			position.update(deltaSeconds);
			invalidate();
		}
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
