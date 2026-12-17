package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.Focusable;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.text.TextMetrics;

import java.util.function.Consumer;

/** Click-or-key capture control for a keyboard or mouse binding. */
public final class KeybindPicker extends Widget implements Focusable {
	public enum Type {
		UNBOUND,
		KEY,
		MOUSE
	}

	public record Binding(Type type, int code) {
		public Binding {
			type = type == null ? Type.UNBOUND : type;
			if (type == Type.UNBOUND) {
				code = -1;
			}
		}

		public static Binding unbound() {
			return new Binding(Type.UNBOUND, -1);
		}

		public String displayName() {
			if (type == Type.UNBOUND) {
				return "Unbound";
			}
			if (type == Type.MOUSE) {
				return switch (code) {
					case 0 -> "Left Mouse";
					case 1 -> "Right Mouse";
					case 2 -> "Middle Mouse";
					default -> "Mouse " + (code + 1);
				};
			}
			return keyName(code);
		}
	}

	private String label;
	private Binding binding;
	private Consumer<Binding> onChanged;
	private boolean capturing;
	private boolean hovered;
	private boolean focused;
	private float fontSize = 11.0f;

	public KeybindPicker(String id, String label) {
		this(id, label, Binding.unbound());
	}

	public KeybindPicker(String id, String label, Binding binding) {
		super(id);
		this.label = label == null ? "" : label;
		this.binding = binding == null ? Binding.unbound() : binding;
	}

	public KeybindPicker onChanged(Consumer<Binding> listener) {
		invalidate();
		onChanged = listener;
		return this;
	}

	public KeybindPicker label(String value) {
		invalidate();
		label = value == null ? "" : value;
		return this;
	}

	public String label() {
		return label;
	}

	public KeybindPicker fontSize(float value) {
		invalidate();
		fontSize = Math.max(1.0f, value);
		return this;
	}

	public float fontSize() {
		return fontSize;
	}

	public Binding binding() {
		return binding;
	}

	public KeybindPicker binding(Binding value) {
		invalidate();
		binding = value == null ? Binding.unbound() : value;
		return this;
	}

	public boolean capturing() {
		return capturing;
	}

	public boolean hovered() {
		return hovered;
	}

	public KeybindPicker setHovered(boolean value) {
		if (hovered != value) {
			invalidate();
		}
		hovered = value;
		return this;
	}

	public boolean focused() {
		return focused;
	}

	public boolean beginCapture() {
		if (!enabled()) {
			return false;
		}
		capturing = true;
		return true;
	}

	public void cancelCapture() {
		capturing = false;
	}

	public boolean clear() {
		invalidate();
		boolean changed = binding.type() != Type.UNBOUND;
		binding = Binding.unbound();
		capturing = false;
		if (changed && onChanged != null) {
			onChanged.accept(binding);
		}
		return changed;
	}

	public boolean bind(Binding next) {
		invalidate();
		if (!enabled() || next == null) {
			return false;
		}
		binding = next;
		capturing = false;
		if (onChanged != null) {
			onChanged.accept(binding);
		}
		return true;
	}

	@Override
	public String displayText() {
		return label + ": " + (capturing ? "Press a key..." : binding.displayName());
	}

	@Override
	public Size measure(Constraints constraints) {
		float width = 180.0f;
		float height = Math.max(24.0f, TextMetrics.APPROXIMATE.lineHeight(fontSize) + 10.0f);
		return constrain(constraints, width, height);
	}

	@Override
	public boolean onPointerDown(PointerEvent event) {
		invalidate();
		if (!enabled()) {
			return false;
		}
		if (!capturing) {
			return beginCapture();
		}
		return bind(new Binding(Type.MOUSE, event.button().mcButton()));
	}

	@Override
	public boolean onKeyPressed(KeyInput event) {
		invalidate();
		if (!enabled()) {
			return false;
		}
		if (!capturing) {
			if (event.key() == KeyInput.KEY_ENTER || event.key() == KeyInput.KEY_SPACE) {
				return beginCapture();
			}
			return false;
		}
		if (event.key() == KeyInput.KEY_ESCAPE) {
			cancelCapture();
			return true;
		}
		return bind(new Binding(Type.KEY, event.key()));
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
		cancelCapture();
	}

	private static String keyName(int key) {
		if (key >= KeyInput.KEY_A && key <= KeyInput.KEY_Z) {
			return Character.toString((char) key);
		}
		if (key >= 48 && key <= 57) {
			return Character.toString((char) key);
		}
		return switch (key) {
			case KeyInput.KEY_SPACE -> "Space";
			case KeyInput.KEY_ESCAPE -> "Escape";
			case KeyInput.KEY_ENTER -> "Enter";
			case KeyInput.KEY_TAB -> "Tab";
			case KeyInput.KEY_BACKSPACE -> "Backspace";
			case KeyInput.KEY_DELETE -> "Delete";
			case KeyInput.KEY_LEFT -> "Left";
			case KeyInput.KEY_RIGHT -> "Right";
			case KeyInput.KEY_UP -> "Up";
			case KeyInput.KEY_DOWN -> "Down";
			case KeyInput.KEY_HOME -> "Home";
			case KeyInput.KEY_END -> "End";
			case 340 -> "Left Shift";
			case 344 -> "Right Shift";
			case 341 -> "Left Ctrl";
			case 345 -> "Right Ctrl";
			case 342 -> "Left Alt";
			case 346 -> "Right Alt";
			default -> "Key " + key;
		};
	}
}
