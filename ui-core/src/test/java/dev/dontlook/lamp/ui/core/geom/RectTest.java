package dev.dontlook.lamp.ui.core.geom;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RectTest {
	@Test
	void containsUsesHalfOpenBounds() {
		Rect rect = Rect.of(10.0f, 20.0f, 30.0f, 40.0f);
		assertTrue(rect.contains(10.0f, 20.0f));
		assertTrue(rect.contains(39.9f, 59.9f));
		assertFalse(rect.contains(40.0f, 30.0f));
		assertFalse(rect.contains(9.9f, 30.0f));
	}

	@Test
	void insetShrinksAndClampsToZero() {
		Rect rect = Rect.of(0.0f, 0.0f, 100.0f, 50.0f);
		assertEquals(Rect.of(10.0f, 5.0f, 80.0f, 40.0f), rect.inset(Insets.of(5.0f, 10.0f, 5.0f, 10.0f)));
		assertEquals(Rect.of(60.0f, 60.0f, 0.0f, 0.0f), rect.inset(Insets.all(60.0f)));
	}

	@Test
	void intersectionAndUnion() {
		Rect a = Rect.of(0.0f, 0.0f, 100.0f, 100.0f);
		Rect b = Rect.of(50.0f, 50.0f, 100.0f, 100.0f);
		assertEquals(Rect.of(50.0f, 50.0f, 50.0f, 50.0f), a.intersect(b));
		assertEquals(Rect.of(0.0f, 0.0f, 150.0f, 150.0f), a.union(b));
		assertTrue(a.intersect(Rect.of(200.0f, 200.0f, 10.0f, 10.0f)).isEmpty());
	}

	@Test
	void negativeSizesNormalizeToZero() {
		Rect rect = new Rect(5.0f, 5.0f, -20.0f, -1.0f);
		assertEquals(0.0f, rect.width());
		assertEquals(0.0f, rect.height());
		assertTrue(rect.isEmpty());
	}
}
