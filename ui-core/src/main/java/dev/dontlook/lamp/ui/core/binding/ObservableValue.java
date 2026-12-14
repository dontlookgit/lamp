package dev.dontlook.lamp.ui.core.binding;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** Small observable value used by widget bindings. */
public final class ObservableValue<T> {
	private final List<Consumer<T>> listeners = new CopyOnWriteArrayList<>();
	private final UnaryOperator<T> normalizer;
	private T value;

	public ObservableValue(T initial) {
		this(initial, value -> value);
	}

	public ObservableValue(T initial, UnaryOperator<T> normalizer) {
		this.normalizer = normalizer == null ? value -> value : normalizer;
		value = this.normalizer.apply(initial);
	}

	public T get() {
		return value;
	}

	public boolean set(T next) {
		T normalized = normalizer.apply(next);
		if (Objects.equals(value, normalized)) {
			return false;
		}
		value = normalized;
		for (Consumer<T> listener : listeners) {
			listener.accept(value);
		}
		return true;
	}

	/** Updates the value for config restoration without notifying observers. */
	public boolean setSilently(T next) {
		T normalized = normalizer.apply(next);
		if (Objects.equals(value, normalized)) {
			return false;
		}
		value = normalized;
		return true;
	}

	public Subscription subscribe(Consumer<T> listener) {
		if (listener != null) {
			listeners.add(listener);
		}
		return () -> {
			if (listener != null) {
				listeners.remove(listener);
			}
		};
	}

	@FunctionalInterface
	public interface Subscription extends AutoCloseable {
		@Override
		void close();
	}
}
