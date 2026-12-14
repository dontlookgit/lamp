package dev.dontlook.lamp.ui.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoundedClipTest {
	@Test
	void packsWidthAndHeightIntoTwentyFourBitsAtHalfUnitPrecision() {
		RoundedClip clip = new RoundedClip(10.25f, 20.75f, 300.5f, 180.25f, 16.0f);
		int packedXY = clip.packedXY();
		int packed = clip.packedWidthHeight();
		float x = ((packedXY >>> 16) & 0xFFFF) * 0.5f;
		float y = (packedXY & 0xFFFF) * 0.5f;
		float width = ((packed >> 14) & 0x3FFF) * 0.5f;
		float height = (packed & 0x3FFF) * 0.5f;

		assertEquals(10.5f, x);
		assertEquals(21.0f, y);
		assertEquals(300.5f, width);
		assertEquals(180.5f, height);
		assertEquals(16.0f, clip.clampedRadius());
	}

	@Test
	void invalidOrEmptyMaskIsInactive() {
		assertFalse(new RoundedClip(0, 0, 0, 10, 4).active());
		assertTrue(new RoundedClip(0, 0, 10, 10, 4).active());
		assertEquals(5.0f, new RoundedClip(0, 0, 10, 10, 99).clampedRadius());
		assertEquals(0.0f, new RoundedClip(0, 0, 10, 10, -5).radius());
	}

	@Test
	void signedDistanceClipsOnlyRoundedCorners() {
		RoundedClip clip = new RoundedClip(0, 0, 100, 60, 16);
		assertTrue(clip.signedDistance(50, 30) < 0.0f);
		assertTrue(clip.signedDistance(0.5f, 0.5f) > 0.0f);
		assertTrue(clip.signedDistance(8.0f, 8.0f) < 0.0f);
		assertTrue(clip.signedDistance(50, 59.5f) < 0.0f);
		assertTrue(clip.signedDistance(50, 61) > 0.0f);
	}
}
