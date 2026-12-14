package dev.dontlook.lamp.ui.core.accessibility;

import dev.dontlook.lamp.ui.core.widget.Widget;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Pure-core announcement queue. Events are queued for pull-based adapters and
 * also pushed synchronously to listeners, which is useful for tests and a
 * Fabric narrator bridge.
 */
public final class AccessibilityBus {
	private static final int DEFAULT_HISTORY_LIMIT = 64;

	private final List<Consumer<AccessibilityAnnouncement>> listeners = new CopyOnWriteArrayList<>();
	private final ArrayDeque<AccessibilityAnnouncement> pending = new ArrayDeque<>();
	private final int historyLimit;

	public AccessibilityBus() {
		this(DEFAULT_HISTORY_LIMIT);
	}

	public AccessibilityBus(int historyLimit) {
		if (historyLimit < 1) {
			throw new IllegalArgumentException("historyLimit must be positive");
		}
		this.historyLimit = historyLimit;
	}

	public void addListener(Consumer<AccessibilityAnnouncement> listener) {
		listeners.add(Objects.requireNonNull(listener, "listener"));
	}

	public void removeListener(Consumer<AccessibilityAnnouncement> listener) {
		listeners.remove(listener);
	}

	public void announce(AccessibilityAnnouncement announcement) {
		if (announcement == null || announcement.message().isBlank()) {
			return;
		}
		synchronized (pending) {
			pending.addLast(announcement);
			while (pending.size() > historyLimit) {
				pending.removeFirst();
			}
		}
		for (Consumer<AccessibilityAnnouncement> listener : listeners) {
			listener.accept(announcement);
		}
	}

	public void announceWidget(Widget widget, String message, AccessibilityUrgency urgency) {
		if (widget == null) {
			return;
		}
		AccessibilityNode node = widget.accessibilityNode();
		announce(new AccessibilityAnnouncement(node.id(), node.role(), message, urgency));
	}

	public void announceFocus(Widget widget) {
		if (widget == null) {
			return;
		}
		AccessibilityNode node = widget.accessibilityNode();
		StringBuilder message = new StringBuilder(node.name());
		if (!node.description().isBlank()) {
			message.append(", ").append(node.description());
		}
		if (!node.enabled()) {
			message.append(", disabled");
		}
		announce(new AccessibilityAnnouncement(
			node.id(),
			node.role(),
			message.toString(),
			AccessibilityUrgency.POLITE
		));
	}

	public AccessibilityAnnouncement poll() {
		synchronized (pending) {
			return pending.pollFirst();
		}
	}

	public List<AccessibilityAnnouncement> drain() {
		synchronized (pending) {
			List<AccessibilityAnnouncement> drained = new ArrayList<>(pending.size());
			AccessibilityAnnouncement announcement;
			while ((announcement = pending.pollFirst()) != null) {
				drained.add(announcement);
			}
			return List.copyOf(drained);
		}
	}

	public void clear() {
		synchronized (pending) {
			pending.clear();
		}
	}
}
