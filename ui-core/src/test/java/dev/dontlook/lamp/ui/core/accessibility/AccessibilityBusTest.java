package dev.dontlook.lamp.ui.core.accessibility;

import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.widget.Widget;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AccessibilityBusTest {
	private static final class TestWidget extends Widget {
		private TestWidget() {
			super("test.widget");
		}

		@Override
		public String displayText() {
			return "Visible label";
		}

		@Override
		public Size measure(Constraints constraints) {
			return constrain(constraints, 10.0f, 10.0f);
		}
	}

	@Test
	void queuesCapsAndPushesAnnouncements() {
		AccessibilityBus bus = new AccessibilityBus(2);
		List<AccessibilityAnnouncement> received = new ArrayList<>();
		bus.addListener(received::add);

		bus.announce(new AccessibilityAnnouncement(
			"one", AccessibleRole.BUTTON, "One", AccessibilityUrgency.POLITE
		));
		bus.announce(new AccessibilityAnnouncement(
			"two", AccessibleRole.BUTTON, "Two", AccessibilityUrgency.POLITE
		));
		bus.announce(new AccessibilityAnnouncement(
			"three", AccessibleRole.BUTTON, "Three", AccessibilityUrgency.POLITE
		));

		assertEquals(3, received.size());
		assertEquals("two", bus.poll().widgetId());
		assertEquals("three", bus.poll().widgetId());
		assertNull(bus.poll());
	}

	@Test
	void widgetDefaultsProvideUsefulAccessibleMetadata() {
		TestWidget widget = new TestWidget();
		AccessibilityNode node = widget.accessibilityNode();
		assertEquals(AccessibleRole.WIDGET, node.role());
		assertEquals("Visible label", node.name());
		assertEquals("", node.description());
	}
}
