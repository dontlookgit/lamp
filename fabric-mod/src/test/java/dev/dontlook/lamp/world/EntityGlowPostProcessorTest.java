package dev.dontlook.lamp.world;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class EntityGlowPostProcessorTest {
	@Test
	void projectsBoundsIntoNormalizedScreenSpace() {
		EntityGlowManager.Target target = new EntityGlowManager.Target(
			1, -0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0xFFFFFFFF, false, 1.0f
		);
		EntityGlowPostProcessor.ScreenBounds bounds = EntityGlowPostProcessor.projectBounds(
			target, new Matrix4f(), 0, 0, 0, 200, 100
		);
		assertNotNull(bounds);
		assertEquals(0.25f, bounds.left(), 0.001f);
		assertEquals(0.25f, bounds.top(), 0.001f);
		assertEquals(0.75f, bounds.right(), 0.001f);
		assertEquals(0.75f, bounds.bottom(), 0.001f);
	}

	@Test
	void rejectsGeometryWithNoFrontFacingProjection() {
		EntityGlowManager.Target target = new EntityGlowManager.Target(
			1, 0, 0, 0, 1, 1, 1, 0xFFFFFFFF, false, 1.0f
		);
		Matrix4f wZero = new Matrix4f(
			1, 0, 0, 0,
			0, 1, 0, 0,
			0, 0, 1, 0,
			0, 0, 0, 0
		);
		assertNull(EntityGlowPostProcessor.projectBounds(
			target, wZero, 0, 0, 0, 200, 100
		));
	}
}
