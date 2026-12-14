package dev.dontlook.lamp.ui.core.headless;

import java.nio.file.Path;

/** CLI for comparing an actual in-game capture with a committed golden PNG. */
public final class SnapshotDiff {
	private SnapshotDiff() {
	}

	public static void main(String[] args) {
		if (args.length < 2) {
			System.err.println("Usage: SnapshotDiff <expected.png> <actual.png> [channelThreshold] [maxPercent]");
			System.exit(2);
		}
		try {
			int channelThreshold = args.length > 2 ? Integer.parseInt(args[2]) : 4;
			double maxPercent = args.length > 3 ? Double.parseDouble(args[3]) : 0.2;
			ImageDiff diff = ImageDiff.compare(Path.of(args[0]), Path.of(args[1]), channelThreshold);
			System.out.printf(
				"ImageDiff %dx%d: %d/%d pixels differ (%.4f%%), max=%d, mean=%.4f%n",
				diff.width(), diff.height(), diff.differentPixels(), diff.totalPixels(),
				diff.percentDifferent(), diff.maxChannelDelta(), diff.meanChannelDelta()
			);
			if (!diff.passes(channelThreshold, maxPercent)) {
				System.err.printf(
					"Snapshot failed: channel threshold %d, percent threshold %.4f%%%n",
					channelThreshold, maxPercent
				);
				System.exit(1);
			}
		} catch (Exception exception) {
			System.err.println("Snapshot comparison failed: " + exception.getMessage());
			System.exit(2);
		}
	}
}
