package dev.dontlook.lamp.ui.core.input;

import dev.dontlook.lamp.ui.core.accessibility.AccessibilityBus;
import dev.dontlook.lamp.ui.core.widget.Widget;

import java.util.ArrayList;
import java.util.List;

/** Small focus stack: only the top widget receives keyboard input. */
public final class FocusStack {
	private final List<Focusable> stack = new ArrayList<>();
	private final AccessibilityBus accessibility;

	public FocusStack() {
		this(new AccessibilityBus());
	}

	public FocusStack(AccessibilityBus accessibility) {
		this.accessibility = accessibility == null ? new AccessibilityBus() : accessibility;
	}

	public AccessibilityBus accessibility() {
		return accessibility;
	}

	public Focusable current() {
		return stack.isEmpty() ? null : stack.getLast();
	}

	public void request(Focusable focusable) {
		if (focusable == null || current() == focusable) {
			return;
		}
		Focusable previous = current();
		if (previous != null) {
			previous.onFocusLost();
			detachSink(previous);
		}
		stack.clear();
		stack.add(focusable);
		focusable.onFocusGained();
		if (focusable instanceof Widget widget) {
			widget.accessibilitySink(accessibility::announce);
			accessibility.announceFocus(widget);
		}
	}

	public void release(Focusable focusable) {
		if (focusable == null) {
			return;
		}
		int index = stack.indexOf(focusable);
		if (index < 0) {
			return;
		}
		boolean wasTop = index == stack.size() - 1;
		stack.remove(index);
		focusable.onFocusLost();
		detachSink(focusable);
		if (wasTop && !stack.isEmpty()) {
			stack.getLast().onFocusGained();
			if (stack.getLast() instanceof Widget widget) {
				widget.accessibilitySink(accessibility::announce);
				accessibility.announceFocus(widget);
			}
		}
	}

	public void clear() {
		for (int i = stack.size() - 1; i >= 0; i--) {
			Focusable focusable = stack.get(i);
			focusable.onFocusLost();
			detachSink(focusable);
		}
		stack.clear();
	}

	public boolean keyPressed(KeyInput event) {
		Focusable focusable = current();
		return focusable != null && focusable.onKeyPressed(event);
	}

	public boolean charTyped(char character) {
		return charTyped((int) character);
	}

	public boolean charTyped(int codePoint) {
		Focusable focusable = current();
		return focusable != null && focusable.onCodePointTyped(codePoint);
	}

	public boolean preeditChanged(PreeditEvent event) {
		Focusable focusable = current();
		return focusable != null && focusable.onPreeditChanged(event);
	}

	public boolean commitPreedit(String text) {
		Focusable focusable = current();
		return focusable != null && focusable.onPreeditCommitted(text);
	}

	public boolean cancelPreedit() {
		Focusable focusable = current();
		return focusable != null && focusable.onPreeditCancelled();
	}

	private static void detachSink(Focusable focusable) {
		if (focusable instanceof Widget widget) {
			widget.accessibilitySink(null);
		}
	}
}
