package dev.dontlook.lamp.ui.core.feedback;

import dev.dontlook.lamp.ui.core.anim.ScalarTransition;
import dev.dontlook.lamp.ui.core.anim.TransitionPreset;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Animated FIFO notification queue independent of Minecraft rendering. */
public final class ToastQueue {
	private final int maxVisible;
	private final Deque<Toast> pending = new ArrayDeque<>();
	private final List<ActiveToast> active = new ArrayList<>();

	public ToastQueue() {
		this(3);
	}

	public ToastQueue(int maxVisible) {
		this.maxVisible = Math.clamp(maxVisible, 1, 8);
	}

	public void show(Toast toast) {
		if (toast != null) {
			pending.addLast(toast);
		}
	}

	public void show(String title, String message, float durationSeconds) {
		show(new Toast(title, message, durationSeconds, null, null));
	}

	public void dismiss(String id) {
		active.removeIf(entry -> entry.toast.id().equals(id) || entry.toast.title().equals(id));
		pending.removeIf(toast -> toast.id().equals(id) || toast.title().equals(id));
	}

	public void clear() {
		pending.clear();
		for (ActiveToast entry : active) {
			entry.transition.to(0.0f);
		}
	}

	public void update(float deltaSeconds) {
		while (active.size() < maxVisible && !pending.isEmpty()) {
			active.add(new ActiveToast(pending.removeFirst()));
		}
		for (int i = active.size() - 1; i >= 0; i--) {
			ActiveToast entry = active.get(i);
			entry.elapsed += Math.max(deltaSeconds, 0.0f);
			entry.transition.update(deltaSeconds);
			if (entry.elapsed >= entry.toast.durationSeconds()) {
				entry.transition.to(0.0f);
			}
			if (entry.transition.target() == 0.0f && !entry.transition.running()) {
				active.remove(i);
			}
		}
	}

	public List<Visible> visible() {
		List<Visible> result = new ArrayList<>(active.size());
		for (ActiveToast entry : active) {
			result.add(new Visible(
				entry.toast,
				entry.transition.value(),
				Math.max(0.0f, entry.toast.durationSeconds() - entry.elapsed)
			));
		}
		return List.copyOf(result);
	}

	public int visibleCount() {
		return active.size();
	}

	public boolean idle() {
		return pending.isEmpty() && active.isEmpty();
	}

	public boolean invokeAction(String id) {
		Toast toast = active.stream()
			.map(entry -> entry.toast)
			.filter(candidate -> candidate.id().equals(id) || candidate.title().equals(id))
			.findFirst()
			.orElse(null);
		if (toast == null || toast.onAction() == null) {
			return false;
		}
		toast.onAction().run();
		dismiss(toast.id());
		return true;
	}

	public static final class Toast {
		private static long sequence;
		private final String id;
		private final String title;
		private final String message;
		private final float durationSeconds;
		private final String actionLabel;
		private final Runnable onAction;

		public Toast(
			String title,
			String message,
			float durationSeconds,
			String actionLabel,
			Runnable onAction
		) {
			this.id = "toast-" + sequence++;
			this.title = title == null || title.isBlank() ? "Notice" : title;
			this.message = message == null ? "" : message;
			this.durationSeconds = Math.max(durationSeconds, 0.1f);
			this.actionLabel = actionLabel;
			this.onAction = onAction;
		}

		public String id() {
			return id;
		}

		public String title() {
			return title;
		}

		public String message() {
			return message;
		}

		public float durationSeconds() {
			return durationSeconds;
		}

		public String actionLabel() {
			return actionLabel;
		}

		public Runnable onAction() {
			return onAction;
		}
	}

	public record Visible(Toast toast, float opacity, float remainingSeconds) {
	}

	private static final class ActiveToast {
		private final Toast toast;
		private final ScalarTransition transition =
			new ScalarTransition(0.0f, TransitionPreset.SNAPPY).to(1.0f);
		private float elapsed;

		private ActiveToast(Toast toast) {
			this.toast = toast;
		}
	}
}
