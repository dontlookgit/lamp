package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.config.WindowState;
import dev.dontlook.lamp.ui.core.geom.Rect;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PopupPanelTest {
	@Test
	void roundTripsWindowStateAndClampsToViewport() {
		PopupPanel panel = new PopupPanel("popup", "Popup", 240, 160);
		panel.setPinned(true);
		panel.setFrame(Rect.of(500, 400, 240, 160));

		WindowState state = panel.state();
		assertEquals("popup", state.id());
		assertTrue(state.pinned());
		PopupPanel restored = new PopupPanel("popup", "Popup", state);
		assertEquals(500, restored.frame().x(), 0.001f);

		restored.clampTo(Rect.of(0, 0, 320, 240));
		assertEquals(80, restored.frame().x(), 0.001f);
		assertEquals(80, restored.frame().y(), 0.001f);
		assertTrue(restored.frame().right() <= 320);
		assertTrue(restored.frame().bottom() <= 240);
		assertFalse(restored.collapsed());
	}
}
