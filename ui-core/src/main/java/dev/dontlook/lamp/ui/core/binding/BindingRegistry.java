package dev.dontlook.lamp.ui.core.binding;

import dev.dontlook.lamp.ui.core.config.UiConfig;
import dev.dontlook.lamp.ui.core.config.WidgetValueState;
import dev.dontlook.lamp.ui.core.config.WidgetValueType;
import dev.dontlook.lamp.ui.core.widget.ColorPicker;
import dev.dontlook.lamp.ui.core.widget.Dropdown;
import dev.dontlook.lamp.ui.core.widget.KeybindPicker;
import dev.dontlook.lamp.ui.core.widget.SearchFilterBar;
import dev.dontlook.lamp.ui.core.widget.Slider;
import dev.dontlook.lamp.ui.core.widget.TextInput;
import dev.dontlook.lamp.ui.core.widget.ToggleSwitch;
import dev.dontlook.lamp.ui.core.widget.Widget;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Registry of strongly typed widget bindings and schema-2 config codecs. */
public final class BindingRegistry {
	private final Map<String, BoundValue<?>> bindings = new LinkedHashMap<>();
	private final List<Consumer<BoundValue<?>>> dirtyListeners = new ArrayList<>();
	private long revision;
	private boolean applying;

	public BoundValue<Boolean> bind(ToggleSwitch widget) {
		return bind(widget, List.of());
	}

	public BoundValue<Boolean> bind(ToggleSwitch widget, Consumer<Boolean> extraListener) {
		return bind(widget, extraListener == null
			? List.of()
			: List.of(extraListener));
	}

	public BoundValue<Boolean> bind(
		ToggleSwitch widget, List<? extends Consumer<Boolean>> extraListeners
	) {
		List<Consumer<Boolean>> listeners = copyListeners(extraListeners);
		return register(widget, WidgetValueType.BOOLEAN, widget.value(),
			widget::value,
			widget::value,
			value -> Boolean.toString(value),
			BindingRegistry::parseBoolean,
			handler -> widget.onChanged(chain(handler, listeners)));
	}

	public BoundValue<Float> bind(Slider widget) {
		return bind(widget, List.of());
	}

	public BoundValue<Float> bind(Slider widget, Consumer<Float> extraListener) {
		return bind(widget, extraListener == null
			? List.of()
			: List.of(extraListener));
	}

	public BoundValue<Float> bind(
		Slider widget, List<? extends Consumer<Float>> extraListeners
	) {
		List<Consumer<Float>> listeners = copyListeners(extraListeners);
		return register(widget, WidgetValueType.NUMBER, widget.value(),
			widget::value,
			widget::value,
			value -> Float.toString(value),
			value -> Float.parseFloat(value),
			handler -> widget.onChanged(chain(handler, listeners)));
	}

	public BoundValue<String> bind(TextInput widget) {
		return bind(widget, List.of());
	}

	public BoundValue<String> bind(TextInput widget, Consumer<String> extraListener) {
		return bind(widget, extraListener == null
			? List.of()
			: List.of(extraListener));
	}

	public BoundValue<String> bind(
		TextInput widget, List<? extends Consumer<String>> extraListeners
	) {
		List<Consumer<String>> listeners = copyListeners(extraListeners);
		return register(widget, WidgetValueType.STRING, widget.value(),
			widget::value,
			widget::value,
			value -> value,
			value -> value,
			handler -> widget.onChanged(chain(handler, listeners)));
	}

	public BoundValue<String> bind(SearchFilterBar widget) {
		return bind(widget, List.of());
	}

	public BoundValue<String> bind(SearchFilterBar widget, Consumer<String> extraListener) {
		return bind(widget, extraListener == null
			? List.of()
			: List.of(extraListener));
	}

	public BoundValue<String> bind(
		SearchFilterBar widget, List<? extends Consumer<String>> extraListeners
	) {
		List<Consumer<String>> listeners = copyListeners(extraListeners);
		return register(widget, WidgetValueType.STRING, widget.text(),
			widget::text,
			widget::text,
			value -> value,
			value -> value,
			handler -> widget.onChanged(chain(handler, listeners)));
	}

	public BoundValue<String> bind(Dropdown widget) {
		return bind(widget, List.of());
	}

	public BoundValue<String> bind(Dropdown widget, Consumer<String> extraListener) {
		return bind(widget, extraListener == null
			? List.of()
			: List.of(extraListener));
	}

	public BoundValue<String> bind(
		Dropdown widget, List<? extends Consumer<String>> extraListeners
	) {
		List<Consumer<String>> listeners = copyListeners(extraListeners);
		return register(widget, WidgetValueType.STRING,
			widget.selectedValue() == null ? "" : widget.selectedValue(),
			() -> widget.selectedValue() == null ? "" : widget.selectedValue(),
			widget::selected,
			value -> value,
			value -> value,
			handler -> widget.onChanged(chain(handler, listeners)));
	}

	public BoundValue<Integer> bind(ColorPicker widget) {
		return bind(widget, List.of());
	}

	public BoundValue<Integer> bind(ColorPicker widget, Consumer<Integer> extraListener) {
		return bind(widget, extraListener == null
			? List.of()
			: List.of(extraListener));
	}

	public BoundValue<Integer> bind(
		ColorPicker widget, List<? extends Consumer<Integer>> extraListeners
	) {
		List<Consumer<Integer>> listeners = copyListeners(extraListeners);
		return register(widget, WidgetValueType.STRING, widget.color(),
			widget::color,
			widget::color,
			value -> String.format(java.util.Locale.ROOT, "%08X", value),
			BindingRegistry::parseColor,
			handler -> widget.onChanged(chain(handler, listeners)));
	}

	public BoundValue<KeybindPicker.Binding> bind(KeybindPicker widget) {
		return bind(widget, List.of());
	}

	public BoundValue<KeybindPicker.Binding> bind(
		KeybindPicker widget, Consumer<KeybindPicker.Binding> extraListener
	) {
		return bind(widget, extraListener == null
			? List.of()
			: List.of(extraListener));
	}

	public BoundValue<KeybindPicker.Binding> bind(
		KeybindPicker widget,
		List<? extends Consumer<KeybindPicker.Binding>> extraListeners
	) {
		List<Consumer<KeybindPicker.Binding>> listeners = copyListeners(extraListeners);
		return register(widget, WidgetValueType.STRING, widget.binding(),
			widget::binding,
			widget::binding,
			value -> value.type().name() + ":" + value.code(),
			value -> {
				String[] parts = value.split(":", 2);
				if (parts.length != 2) {
					throw new IllegalArgumentException("Invalid keybind value");
				}
				return new KeybindPicker.Binding(
					KeybindPicker.Type.valueOf(parts[0]),
					Integer.parseInt(parts[1])
				);
			},
			handler -> widget.onChanged(chain(handler, listeners)));
	}

	public void apply(UiConfig config) {
		if (config == null) {
			return;
		}
		applying = true;
		try {
			for (WidgetValueState value : config.widgetValues()) {
				BoundValue<?> binding = bindings.get(value.id());
				if (binding != null) {
					binding.apply(value);
				}
			}
		} finally {
			applying = false;
		}
	}

	public List<WidgetValueState> capture() {
		List<WidgetValueState> values = new ArrayList<>(bindings.size());
		for (BoundValue<?> binding : bindings.values()) {
			values.add(binding.capture());
		}
		return List.copyOf(values);
	}

	public UiConfig attachTo(UiConfig config) {
		UiConfig base = config == null ? UiConfig.defaults() : config;
		return base.withWidgetValues(capture());
	}

	public void onDirty(Consumer<BoundValue<?>> listener) {
		if (listener != null) {
			dirtyListeners.add(listener);
		}
	}

	public long revision() {
		return revision;
	}

	public boolean hasBindings() {
		return !bindings.isEmpty();
	}

	public void clear() {
		for (BoundValue<?> binding : bindings.values()) {
			binding.close();
		}
		bindings.clear();
	}

	private <T> BoundValue<T> register(
		Widget widget,
		WidgetValueType type,
		T initial,
		java.util.function.Supplier<T> getter,
		Consumer<T> setter,
		java.util.function.Function<T, String> encode,
		java.util.function.Function<String, T> decode,
		Consumer<Consumer<T>> listenerBinder
	) {
		String id = widget.id();
		if (bindings.containsKey(id)) {
			throw new IllegalArgumentException("Widget is already bound: " + id);
		}
		BoundValue<T> binding = new BoundValue<>(
			id, widget, type, initial, getter, setter, encode, decode, listenerBinder
		);
		binding.observe(value -> {
			if (!applying) {
				revision++;
				for (Consumer<BoundValue<?>> listener : dirtyListeners) {
					listener.accept(binding);
				}
			}
		});
		bindings.put(id, binding);
		return binding;
	}

	private static <T> Consumer<T> chain(
		Consumer<T> primary, List<? extends Consumer<T>> extra
	) {
		if (primary == null) {
			return null;
		}
		if (extra == null || extra.isEmpty()) {
			return primary;
		}
		return value -> {
			primary.accept(value);
			for (Consumer<T> listener : extra) {
				listener.accept(value);
			}
		};
	}

	private static <T> List<Consumer<T>> copyListeners(
		List<? extends Consumer<T>> listeners
	) {
		if (listeners == null || listeners.isEmpty()) {
			return List.of();
		}
		List<Consumer<T>> copied = new ArrayList<>(listeners.size());
		for (Consumer<T> listener : listeners) {
			if (listener != null) {
				copied.add(listener);
			}
		}
		return List.copyOf(copied);
	}

	private static boolean parseBoolean(String value) {
		if ("true".equalsIgnoreCase(value)) {
			return true;
		}
		if ("false".equalsIgnoreCase(value)) {
			return false;
		}
		throw new IllegalArgumentException("Invalid boolean value");
	}

	private static int parseColor(String value) {
		if (value == null || !value.matches("[0-9A-Fa-f]{8}")) {
			throw new IllegalArgumentException("Invalid ARGB color value");
		}
		return (int) Long.parseLong(value, 16);
	}
}
