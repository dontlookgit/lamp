package dev.dontlook.lamp.ui.core.headless;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageDiffTest {
	private static BufferedImage image(int argb) {
		BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 2; y++) {
			for (int x = 0; x < 2; x++) {
				image.setRGB(x, y, argb);
			}
		}
		return image;
	}

	@Test
	void identicalImagesPass() {
		ImageDiff diff = ImageDiff.compare(image(0xFFFFFFFF), image(0xFFFFFFFF), 0);
		assertEquals(0, diff.differentPixels());
		assertEquals(0.0, diff.percentDifferent(), 0.001);
		assertTrue(diff.passes(0, 0.0));
	}

	@Test
	void oneChangedPixelIsCounted() {
		BufferedImage expected = image(0xFFFFFFFF);
		BufferedImage actual = image(0xFFFFFFFF);
		actual.setRGB(1, 1, 0xFF000000);

		ImageDiff diff = ImageDiff.compare(expected, actual, 0);
		assertEquals(1, diff.differentPixels());
		assertEquals(25.0, diff.percentDifferent(), 0.001);
		assertEquals(255, diff.maxChannelDelta());
		assertFalse(diff.passes(10, 50.0));
	}

	@Test
	void thresholdIgnoresSmallChanges() {
		BufferedImage expected = image(0xFF808080);
		BufferedImage actual = image(0xFF858585);
		assertEquals(0, ImageDiff.compare(expected, actual, 8).differentPixels());
		assertEquals(4, ImageDiff.compare(expected, actual, 4).differentPixels());
	}

	@Test
	void dimensionsMustMatch() {
		BufferedImage a = image(0xFFFFFFFF);
		BufferedImage b = new BufferedImage(3, 2, BufferedImage.TYPE_INT_ARGB);
		assertThrows(IllegalArgumentException.class, () -> ImageDiff.compare(a, b, 0));
	}
}
