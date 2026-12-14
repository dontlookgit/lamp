package dev.dontlook.lamp.ui.core.feedback;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToastQueueTest {
	@Test
	void queuesAnimatesAndExpiresNotifications() {
		ToastQueue queue = new ToastQueue(2);
		queue.show("Saved", "Configuration written", 0.3f);
		queue.show("Theme", "Midnight enabled", 0.3f);
		queue.show("Queued", "Later", 0.3f);
		queue.update(0.01f);
		assertEquals(2, queue.visibleCount());
		assertTrue(queue.visible().getFirst().opacity() > 0.0f);

		queue.update(0.5f);
		queue.update(0.5f);
		assertTrue(queue.visible().stream()
			.noneMatch(visible -> visible.toast().title().equals("Saved")
				|| visible.toast().title().equals("Theme")));
	}

	@Test
	void dismissAndClearRemoveNotifications() {
		ToastQueue queue = new ToastQueue();
		queue.show("One", "", 2.0f);
		queue.show("Two", "", 2.0f);
		queue.update(0.01f);
		queue.dismiss("One");
		assertEquals(1, queue.visibleCount());
		queue.clear();
		queue.update(2.0f);
		assertTrue(queue.idle());
	}

	@Test
	void actionRunsOnceAndDismissesTheToast() {
		ToastQueue queue = new ToastQueue();
		AtomicInteger actions = new AtomicInteger();
		ToastQueue.Toast toast = new ToastQueue.Toast(
			"Saved", "Configuration written", 2.0f, "Undo", actions::incrementAndGet
		);
		queue.show(toast);
		queue.update(0.01f);

		assertTrue(queue.invokeAction(toast.id()));
		assertEquals(1, actions.get());
		assertTrue(queue.idle());
		assertFalse(queue.invokeAction(toast.id()));
	}
}
