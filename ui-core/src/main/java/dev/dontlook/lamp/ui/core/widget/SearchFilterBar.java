package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Constraints;

import java.util.function.Consumer;

/** Search text field with an inline clear action and filter callback. */
public final class SearchFilterBar extends HStack {
	private final TextInput input;
	private final Button clearButton;
	private Consumer<String> onFilter;
	private Consumer<String> onChanged;

	public SearchFilterBar(String id, String placeholder) {
		super(id);
		gap(6.0f);
		input = add(new TextInput(id + ".input")
			.placeholder(placeholder)
			.maxLength(128));
		input.grow(1.0f);
		clearButton = add(new Button(id + ".clear", "x").onClick(this::clear));
		clearButton.minHeight(24.0f);
		clearButton.visible(false);
		input.onChanged(value -> {
			clearButton.visible(!value.isEmpty());
			if (onChanged != null) {
				onChanged.accept(value);
			}
			notifyFilter(value);
		});
	}

	public TextInput input() {
		return input;
	}

	public Button clearButton() {
		return clearButton;
	}

	public SearchFilterBar onFilter(Consumer<String> listener) {
		invalidate();
		onFilter = listener;
		return this;
	}

	public SearchFilterBar onChanged(Consumer<String> listener) {
		invalidate();
		onChanged = listener;
		return this;
	}

	public SearchFilterBar clipboard(TextInput.Clipboard clipboard) {
		invalidate();
		input.clipboard(clipboard);
		return this;
	}

	public String text() {
		return input.text();
	}

	public SearchFilterBar text(String value) {
		invalidate();
		input.text(value);
		clearButton.visible(!input.text().isEmpty());
		return this;
	}

	public void clear() {
		invalidate();
		if (input.text().isEmpty()) {
			return;
		}
		input.text("");
		clearButton.visible(false);
		if (onChanged != null) {
			onChanged.accept("");
		}
		notifyFilter("");
	}

	@Override
	public Size measure(Constraints constraints) {
		float height = Math.max(input.measure(new Constraints(
			0.0f, 0.0f, constraints.maxWidth(), constraints.maxHeight()
		)).height(), clearButton.measure(new Constraints(
			0.0f, 0.0f, constraints.maxWidth(), constraints.maxHeight()
		)).height());
		return constrain(constraints, constraints.maxWidth(), height);
	}

	private void notifyFilter(String value) {
		if (onFilter != null) {
			onFilter.accept(value);
		}
	}
}
