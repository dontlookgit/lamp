package dev.dontlook.lamp.ui.core.headless;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Pixel-threshold image comparison for golden snapshots. Works on PNGs without
 * Minecraft; the renderer writes snapshots, this compares them.
 */
public record ImageDiff(
	int width,
	int height,
	long totalPixels,
	long differentPixels,
	double percentDifferent,
	int maxChannelDelta,
	double meanChannelDelta
) {
	public boolean passes(int maxChannelDelta, double maxPercentDifferent) {
		return this.maxChannelDelta <= maxChannelDelta && percentDifferent <= maxPercentDifferent;
	}

	public static ImageDiff compare(Path expected, Path actual, int channelThreshold) throws IOException {
		BufferedImage first = ImageIO.read(expected.toFile());
		BufferedImage second = ImageIO.read(actual.toFile());
		if (first == null || second == null) {
			throw new IOException("Unsupported or missing image: " + expected + " / " + actual);
		}
		return compare(first, second, channelThreshold);
	}

	public static ImageDiff compare(BufferedImage expected, BufferedImage actual, int channelThreshold) {
		if (expected.getWidth() != actual.getWidth() || expected.getHeight() != actual.getHeight()) {
			throw new IllegalArgumentException(
				"Image dimensions differ: " + expected.getWidth() + "x" + expected.getHeight()
					+ " vs " + actual.getWidth() + "x" + actual.getHeight()
			);
		}

		int width = expected.getWidth();
		int height = expected.getHeight();
		long total = (long) width * height;
		long different = 0;
		long deltaSum = 0;
		int maxDelta = 0;

		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				int a = expected.getRGB(x, y);
				int b = actual.getRGB(x, y);
				int delta = Math.max(
					Math.max(Math.abs(((a >> 24) & 0xFF) - ((b >> 24) & 0xFF)),
						Math.abs(((a >> 16) & 0xFF) - ((b >> 16) & 0xFF))),
					Math.max(Math.abs(((a >> 8) & 0xFF) - ((b >> 8) & 0xFF)),
						Math.abs((a & 0xFF) - (b & 0xFF)))
				);
				deltaSum += delta;
				maxDelta = Math.max(maxDelta, delta);
				if (delta > channelThreshold) {
					different++;
				}
			}
		}

		return new ImageDiff(
			width,
			height,
			total,
			different,
			total == 0 ? 0.0 : (different * 100.0) / total,
			maxDelta,
			total == 0 ? 0.0 : (double) deltaSum / total
		);
	}
}
