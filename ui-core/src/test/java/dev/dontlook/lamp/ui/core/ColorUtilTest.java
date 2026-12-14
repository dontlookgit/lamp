package dev.dontlook.lamp.ui.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColorUtilTest {
	@Test
	void lerpHitsBothEnds() {
		int from = 0xFF102030;
		int to = 0xFFB0C0D0;

		assertEquals(from, ColorUtil.lerpArgb(from, to, 0.0f));
		assertEquals(to, ColorUtil.lerpArgb(from, to, 1.0f));
		assertEquals(from, ColorUtil.lerpArgb(from, to, -3.0f));
		assertEquals(to, ColorUtil.lerpArgb(from, to, 9.0f));
	}

	@Test
	void lerpInterpolatesChannels() {
		assertEquals(0xFF808080, ColorUtil.lerpArgb(0xFF000000, 0xFFFFFFFF, 0.5f));
	}

	@Test
	void contrastOfBlackAndWhiteIsTwentyOne() {
		assertEquals(21.0, ColorUtil.contrastRatio(0xFF000000, 0xFFFFFFFF), 0.001);
		assertEquals(1.0, ColorUtil.contrastRatio(0xFF808080, 0xFF808080), 0.001);
	}

	@Test
	void alphaIsPreservedSeparately() {
		int translucent = ColorUtil.withAlpha(0xFF112233, 0x80);
		assertEquals(0x80, ColorUtil.alpha(translucent));
		assertTrue(ColorUtil.contrastRatio(translucent, 0xFFFFFFFF) > 1.0);
	}
}
