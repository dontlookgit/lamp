package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CollapsibleSectionTest {
	@Test
	void headerClickTogglesAndHeightAnimates() {
		CollapsibleSection section = new CollapsibleSection("advanced", "Advanced", false);
		section.add(new Label("row", "Hidden row"));
		Size collapsed = section.measure(Constraints.loose(240.0f, 200.0f));
		assertEquals(28.0f, collapsed.height(), 0.001f);

		PointerEvent headerClick = new PointerEvent(10.0f, 10.0f, PointerButton.LEFT, 0);
		section.arrange(Rect.of(0.0f, 0.0f, 240.0f, collapsed.height()));
		assertTrue(section.onPointerDown(headerClick));
		assertTrue(section.onPointerUp(headerClick));
		assertTrue(section.expanded());
		assertEquals("v", section.chevron());

		section.update(0.1f);
		assertTrue(section.expansion() > 0.0f && section.expansion() < 1.0f);
		float animated = section.measure(Constraints.loose(240.0f, 200.0f)).height();
		assertTrue(animated > 28.0f && animated < 28.0f + section.contentHeight());

		section.update(1.0f);
		assertEquals(1.0f, section.expansion(), 0.001f);
		assertEquals(28.0f + section.contentHeight(),
			section.measure(Constraints.loose(240.0f, 200.0f)).height(), 0.001f);
	}

	@Test
	void expandedContentReceivesHitTestingAndCollapsedContentDoesNot() {
		CollapsibleSection section = new CollapsibleSection("advanced", "Advanced", true);
		Label row = section.add(new Label("row", "Row"));
		section.measure(Constraints.loose(240.0f, 200.0f));
		section.arrange(Rect.of(0.0f, 0.0f, 240.0f, 28.0f + section.contentHeight()));
		section.applyClip(Rect.of(0.0f, 0.0f, 240.0f, 200.0f));
		Rect rowBounds = row.bounds();
		assertInstanceOf(Label.class, section.hitTestDeep(
			rowBounds.x() + 1.0f, rowBounds.y() + 1.0f
		));

		section.setExpanded(false);
		section.update(1.0f);
		section.arrange(Rect.of(0.0f, 0.0f, 240.0f, 28.0f));
		assertEquals(section, section.hitTestDeep(10.0f, 10.0f));
		assertNull(section.hitTestDeep(10.0f, 40.0f));
	}

	@Test
	void disabledSectionCannotToggle() {
		CollapsibleSection section = new CollapsibleSection("advanced", "Advanced", false);
		section.enabled(false);
		section.arrange(Rect.of(0.0f, 0.0f, 200.0f, 28.0f));
		assertFalse(section.toggle());
		assertFalse(section.onPointerDown(new PointerEvent(
			10.0f, 10.0f, PointerButton.LEFT, 0
		)));
	}
}
