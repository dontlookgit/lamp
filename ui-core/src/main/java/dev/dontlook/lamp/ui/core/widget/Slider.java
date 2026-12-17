package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.Focusable;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.text.TextMetrics;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Float or integer slider with stepped values, pointer dragging and direct
 * numeric editing. Rendering resolves colours from the active theme.
 */
public final class Slider extends Widget implements Focusable {
	private static final int MAX_EDIT_LENGTH = 24;

	private String text;
	private final float min;
	private final float max;
	private final float step;
	private final boolean integer;
	private final int displayDecimals;
	private String lastFormatted;
	private int lastFormattedBits;

	private float value;
	private Consumer<Float> onChanged;
	private Function<Float, String> formatter;

	private float fontSize = 11.0f;
	private float trackHeight = 4.0f;
	private float knobSize = 10.0f;

	private boolean dragging;
	private boolean hovered;
	private boolean focused;
	private boolean editing;
	private boolean replaceOnType;
	private String editText = "";

	public Slider(String id, String label, float min, float max, float step, float initial) {
		super(id);
		validateRange(min, max, step);
		this.text = label == null ? "" : label;
		this.min = min;
		this.max = max;
		this.step = step;
		this.integer = false;
		this.displayDecimals = decimalPlaces(step);
		this.value = quantize(initial);
	}

	public Slider(String id, String label, int min, int max, int step, int initial) {
		super(id);
		if (step <= 0) {
			throw new IllegalArgumentException("Slider step must be positive");
		}
		validateRange(min, max, step);
		this.text = label == null ? "" : label;
		this.min = min;
		this.max = max;
		this.step = step;
		this.integer = true;
		this.displayDecimals = 0;
		this.value = quantize(initial);
	}

	public Slider onChanged(Consumer<Float> listener) {
		invalidate();
		onChanged = listener;
		return this;
	}

	public Slider format(Function<Float, String> valueFormatter) {
		invalidate();
		formatter = valueFormatter;
		return this;
	}

	public Slider text(String newText) {
		invalidate();
		text = newText == null ? "" : newText;
		return this;
	}

	public String text() {
		return text;
	}

	public Slider fontSize(float newFontSize) {
		invalidate();
		fontSize = Math.max(1.0f, newFontSize);
		return this;
	}

	public float fontSize() {
		return fontSize;
	}

	public Slider trackHeight(float newTrackHeight) {
		invalidate();
		trackHeight = Math.max(1.0f, newTrackHeight);
		return this;
	}

	public float trackHeight() {
		return trackHeight;
	}

	public Slider knobSize(float newKnobSize) {
		invalidate();
		knobSize = Math.max(4.0f, newKnobSize);
		return this;
	}

	public float knobSize() {
		return knobSize;
	}

	public float value() {
		return value;
	}

	public int intValue() {
		return Math.round(value);
	}

	public float min() {
		return min;
	}

	public float max() {
		return max;
	}

	public float step() {
		return step;
	}

	public boolean integer() {
		return integer;
	}

	/** Sets a programmatic, quantized value without invoking the change listener. */
	public Slider value(float newValue) {
		invalidate();
		value = quantize(newValue);
		return this;
	}

	public String formattedValue() {
		if (formatter != null) {
			String formatted = formatter.apply(value);
			return formatted == null ? defaultFormat(value) : formatted;
		}
		return defaultFormat(value);
	}

	public float progress() {
		if (max == min) {
			return 0.0f;
		}
		return Math.clamp((value - min) / (max - min), 0.0f, 1.0f);
	}

	public boolean dragging() {
		return dragging;
	}

	public boolean hovered() {
		return hovered;
	}

	public Slider setHovered(boolean newHovered) {
		if (hovered != newHovered) {
			invalidate();
		}
		hovered = newHovered;
		return this;
	}

	public boolean focused() {
		return focused;
	}

	public boolean editing() {
		return editing;
	}

	public String editText() {
		return editText;
	}

	/** Starts direct numeric entry, replacing the current text on the first typed character. */
	public boolean beginNumericInput() {
		if (!enabled()) {
			return false;
		}
		editing = true;
		dragging = false;
		replaceOnType = true;
		editText = defaultFormat(value);
		return true;
	}

	public boolean commitNumericInput() {
		if (!editing) {
			return false;
		}
		String candidate = editText.trim().replace(',', '.');
		if (candidate.isEmpty()) {
			return false;
		}
		try {
			float parsed = Float.parseFloat(candidate);
			if (!Float.isFinite(parsed)) {
				return false;
			}
			editing = false;
			replaceOnType = false;
			applyUserValue(parsed);
			return true;
		} catch (NumberFormatException ignored) {
			return false;
		}
	}

	public void cancelNumericInput() {
		editing = false;
		replaceOnType = false;
		editText = "";
	}

	/** Track geometry uses the full widget width; the knob centre is inset by half a knob. */
	public Rect trackBounds() {
		float inset = Math.min(knobSize * 0.5f, bounds.width() * 0.5f);
		float y = bounds.bottom() - Math.max(trackHeight, knobSize) * 0.5f - 4.0f;
		return new Rect(
			bounds.x() + inset,
			y - trackHeight * 0.5f,
			Math.max(0.0f, bounds.width() - inset * 2.0f),
			Math.min(trackHeight, bounds.height())
		);
	}

	public Rect fillBounds() {
		Rect track = trackBounds();
		return new Rect(track.x(), track.y(), track.width() * progress(), track.height());
	}

	public Rect knobBounds() {
		Rect track = trackBounds();
		float centreX = track.x() + track.width() * progress();
		float size = Math.min(knobSize, bounds.width());
		float centreY = track.y() + track.height() * 0.5f;
		return new Rect(centreX - size * 0.5f, centreY - size * 0.5f, size, size);
	}

	@Override
	public String displayText() {
		String formatted = formattedValue();
		return text.isEmpty() ? formatted : text + ": " + formatted;
	}

	@Override
	public Size measure(Constraints constraints) {
		float labelWidth = text.isEmpty() ? 0.0f : TextMetrics.APPROXIMATE.width(text, fontSize);
		float valueWidth = TextMetrics.APPROXIMATE.width(formattedValue(), fontSize);
		float width = Math.max(labelWidth + 8.0f + valueWidth, 160.0f);
		float height = Math.max(TextMetrics.APPROXIMATE.lineHeight(fontSize) + 10.0f, knobSize + 4.0f);
		return constrain(constraints, width, height);
	}

	@Override
	public boolean onPointerDown(PointerEvent event) {
		invalidate();
		if (!enabled() || event.button() != PointerButton.LEFT) {
			return false;
		}
		if (event.controlDown()) {
			return beginNumericInput();
		}
		if (editing) {
			cancelNumericInput();
		}
		dragging = true;
		updateFromPointer(event.x());
		return true;
	}

	@Override
	public boolean onPointerDrag(PointerEvent event) {
		invalidate();
		if (!dragging || !enabled()) {
			return false;
		}
		updateFromPointer(event.x());
		return true;
	}

	@Override
	public boolean onPointerUp(PointerEvent event) {
		invalidate();
		boolean wasDragging = dragging;
		dragging = false;
		return wasDragging;
	}

	@Override
	public boolean onDoubleClick(PointerEvent event) {
		invalidate();
		if (!enabled() || event.button() != PointerButton.LEFT) {
			return false;
		}
		return beginNumericInput();
	}

	@Override
	public boolean onKeyPressed(KeyInput event) {
		invalidate();
		if (!enabled() || !editing) {
			return false;
		}
		if (event.key() == KeyInput.KEY_ENTER) {
			if (!event.repeat()) {
				commitNumericInput();
			}
			return true;
		}
		if (event.key() == KeyInput.KEY_ESCAPE) {
			cancelNumericInput();
			return true;
		}
		if (event.key() == KeyInput.KEY_BACKSPACE) {
			if (replaceOnType) {
				editText = "";
				replaceOnType = false;
			} else if (!editText.isEmpty()) {
				editText = editText.substring(0, editText.length() - 1);
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean onCharTyped(char character) {
		invalidate();
		if (!enabled() || !editing || editText.length() >= MAX_EDIT_LENGTH) {
			return false;
		}
		boolean digit = Character.isDigit(character);
		boolean decimal = character == '.' || character == ',';
		boolean sign = character == '-' || character == '+';
		if (!digit && !decimal && !sign) {
			return false;
		}
		String effectiveText = replaceOnType ? "" : editText;
		if (decimal && (integer || effectiveText.indexOf('.') >= 0)) {
			return false;
		}
		if (sign && !effectiveText.isEmpty()) {
			return false;
		}

		if (replaceOnType) {
			editText = "";
			replaceOnType = false;
		}
		editText += character == ',' ? '.' : character;
		return true;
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
		dragging = false;
		if (editing && !commitNumericInput()) {
			cancelNumericInput();
		}
	}

	private void updateFromPointer(float pointerX) {
		Rect track = trackBounds();
		if (track.width() <= 0.0f) {
			applyUserValue(min);
			return;
		}
		float t = Math.clamp((pointerX - track.x()) / track.width(), 0.0f, 1.0f);
		applyUserValue(min + (max - min) * t);
	}

	private void applyUserValue(float candidate) {
		float next = quantize(candidate);
		if (Math.abs(next - value) <= 0.000001f) {
			return;
		}
		value = next;
		if (onChanged != null) {
			onChanged.accept(value);
		}
	}

	private float quantize(float candidate) {
		float clamped = Math.clamp(candidate, min, max);
		if (max == min) {
			return min;
		}
		double steps = Math.round((clamped - min) / (double) step);
		float snapped = (float) (min + steps * (double) step);
		return Math.clamp(snapped, min, max);
	}

	private String defaultFormat(float formattedValue) {
		if (integer) {
			return Integer.toString(Math.round(formattedValue));
		}
		// Measured and drawn every frame; String.format is pure for a fixed value and
		// precision, so reuse the last result while the value is unchanged.
		int bits = Float.floatToRawIntBits(formattedValue);
		if (lastFormatted == null || bits != lastFormattedBits) {
			lastFormatted = String.format(Locale.ROOT, "%." + displayDecimals + "f", formattedValue);
			lastFormattedBits = bits;
		}
		return lastFormatted;
	}

	private static void validateRange(float min, float max, float step) {
		if (!Float.isFinite(min) || !Float.isFinite(max) || !Float.isFinite(step)) {
			throw new IllegalArgumentException("Slider values must be finite");
		}
		if (max < min) {
			throw new IllegalArgumentException("Slider max must be >= min");
		}
		if (step <= 0.0f) {
			throw new IllegalArgumentException("Slider step must be positive");
		}
	}

	private static int decimalPlaces(float step) {
		int scale = new BigDecimal(Float.toString(step)).stripTrailingZeros().scale();
		return Math.clamp(scale, 0, 6);
	}
}
