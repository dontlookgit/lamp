package dev.dontlook.lamp.ui.core.binding;

import dev.dontlook.lamp.ui.core.config.WidgetValueState;
import dev.dontlook.lamp.ui.core.config.WidgetValueType;
import dev.dontlook.lamp.ui.core.widget.Widget;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** One typed widget value connected to an observable and config codec. */
public final class BoundValue<T> implements AutoCloseable {
	private final String id;
	private final Widget widget;
	private final WidgetValueType type;
	private final ObservableValue<T> observable;
	private final Supplier<T> widgetGetter;
	private final Consumer<T> widgetSetter;
	private final Function<T, String> encode;
	private final Function<String, T> decode;
	private final Consumer<Consumer<T>> listenerBinder;

	BoundValue(
		String id,
		Widget widget,
		WidgetValueType type,
		T initial,
		Supplier<T> widgetGetter,
		Consumer<T> widgetSetter,
		Function<T, String> encode,
		Function<String, T> decode,
		Consumer<Consumer<T>> listenerBinder
	) {
		this.id = id;
		this.widget = Objects.requireNonNull(widget);
		this.type = Objects.requireNonNull(type);
		this.widgetGetter = Objects.requireNonNull(widgetGetter);
		this.widgetSetter = Objects.requireNonNull(widgetSetter);
		this.encode = Objects.requireNonNull(encode);
		this.decode = Objects.requireNonNull(decode);
		this.listenerBinder = Objects.requireNonNull(listenerBinder);
		this.observable = new ObservableValue<>(initial);
		this.listenerBinder.accept(observable::set);
	}

	public String id() {
		return id;
	}

	public Widget widget() {
		return widget;
	}

	public WidgetValueType type() {
		return type;
	}

	public T get() {
		return normalize(widgetGetter.get());
	}

	/** Applies an application-driven value and notifies observers/config dirty tracking. */
	public void set(T value) {
		T next = normalize(value);
		T current = normalize(widgetGetter.get());
		if (Objects.equals(current, next)) {
			observable.setSilently(current);
			return;
		}
		widgetSetter.accept(next);
		observable.set(normalize(widgetGetter.get()));
	}

	public ObservableValue.Subscription observe(Consumer<T> listener) {
		return observable.subscribe(listener);
	}

	public WidgetValueState capture() {
		return new WidgetValueState(id, type, encode.apply(get()));
	}

	/** Applies persisted state without triggering user callbacks or dirty listeners. */
	public boolean apply(WidgetValueState state) {
		if (state == null || !id.equals(state.id()) || type != state.type()) {
			return false;
		}
		T decoded;
		try {
			decoded = normalize(decode.apply(state.value()));
		} catch (RuntimeException exception) {
			return false;
		}
		widgetSetter.accept(decoded);
		observable.setSilently(normalize(widgetGetter.get()));
		return true;
	}

	private T normalize(T value) {
		if (value instanceof Float number && !Float.isFinite(number)) {
			throw new IllegalArgumentException("Bound float values must be finite");
		}
		return value;
	}

	@Override
	public void close() {
		listenerBinder.accept(null);
	}
}
