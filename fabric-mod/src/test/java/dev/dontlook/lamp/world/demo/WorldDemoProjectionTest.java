package dev.dontlook.lamp.world.demo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldDemoProjectionTest {
	@Test
	void originAndVerticalsProjectDeterministically() {
		WorldDemoProjection projection = new WorldDemoProjection(800.0f, 500.0f);
		WorldDemoProjection.Point origin = projection.project(0.0f, 0.0f, 0.0f);
		WorldDemoProjection.Point up = projection.project(0.0f, 1.0f, 0.0f);
		assertEquals(464.0f, origin.x(), 0.001f);
		assertEquals(230.0f, origin.y(), 0.001f);
		assertTrue(up.y() < origin.y());
	}
}
