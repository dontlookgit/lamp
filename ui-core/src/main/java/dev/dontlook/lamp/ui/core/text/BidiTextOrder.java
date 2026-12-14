package dev.dontlook.lamp.ui.core.text;

import java.text.Bidi;
import java.util.ArrayList;
import java.util.List;

/**
 * Reorders whole extended grapheme-ish clusters using {@link Bidi}. This is a
 * visual-order helper only: every cluster retains its logical UTF-16 range.
 */
public final class BidiTextOrder {
	public record Cluster(int logicalStart, int logicalEnd, int codepoint, byte level) {
		public String text(String source) {
			return source.substring(logicalStart, logicalEnd);
		}
	}

	private BidiTextOrder() {
	}

	public static List<Cluster> visualClusters(String text) {
		return visualClusters(text, 0);
	}

	/**
	 * Returns clusters in visual order. The supplied offset is added to each
	 * logical range, which lets wrapped lines point back into their paragraph.
	 */
	public static List<Cluster> visualClusters(String text, int offset) {
		List<Cluster> logical = logicalClusters(text);
		if (logical.size() < 2 || !requiresBidi(text)) {
			return withOffset(logical, offset);
		}

		Bidi bidi = new Bidi(text, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT);
		byte[] levels = new byte[logical.size()];
		List<Cluster> leveled = new ArrayList<>(logical.size());
		for (int i = 0; i < logical.size(); i++) {
			Cluster cluster = logical.get(i);
			byte level = (byte) bidi.getLevelAt(cluster.logicalStart());
			levels[i] = level;
			leveled.add(new Cluster(
				cluster.logicalStart(),
				cluster.logicalEnd(),
				cluster.codepoint(),
				level
			));
		}
		Object[] reordered = leveled.toArray();
		Bidi.reorderVisually(levels, 0, reordered, 0, reordered.length);

		List<Cluster> visual = new ArrayList<>(reordered.length);
		for (Object item : reordered) {
			visual.add((Cluster) item);
		}
		return withOffset(visual, offset);
	}

	public static List<Cluster> logicalClusters(String text) {
		if (text == null || text.isEmpty()) {
			return List.of();
		}
		List<Cluster> clusters = new ArrayList<>();
		int start = 0;
		while (start < text.length()) {
			int codepoint = text.codePointAt(start);
			int end = start + Character.charCount(codepoint);
			boolean joinNext = isJoinControl(codepoint);
			boolean regionalPair = isRegionalIndicator(codepoint);

			while (end < text.length()) {
				int next = text.codePointAt(end);
				boolean include = joinNext
					|| isCombining(next)
					|| isVariationSelector(next)
					|| next == 0x200D
					|| (regionalPair && isRegionalIndicator(next));
				if (!include) {
					break;
				}
				end += Character.charCount(next);
				joinNext = next == 0x200D;
				regionalPair = false;
			}
			clusters.add(new Cluster(start, end, codepoint, (byte) 0));
			start = end;
		}
		return List.copyOf(clusters);
	}

	/** Previous cluster boundary, never inside a surrogate pair or mark sequence. */
	public static int previousClusterBoundary(String text, int position) {
		if (text == null || text.isEmpty() || position <= 0) {
			return 0;
		}
		int safe = Math.clamp(position, 0, text.length());
		List<Cluster> clusters = logicalClusters(text);
		for (Cluster cluster : clusters) {
			if (cluster.logicalEnd() >= safe) {
				return cluster.logicalStart();
			}
		}
		return text.length();
	}

	public static int previousBoundary(String text, int position) {
		return position <= 0 ? 0 : text.offsetByCodePoints(position, -1);
	}

	public static int nextClusterBoundary(String text, int position) {
		if (text == null || text.isEmpty() || position >= text.length()) {
			return text == null ? 0 : text.length();
		}
		int safe = Math.max(position, 0);
		for (Cluster cluster : logicalClusters(text)) {
			if (cluster.logicalEnd() > safe) {
				return cluster.logicalEnd();
			}
		}
		return text.length();
	}

	private static boolean requiresBidi(String text) {
		char[] chars = text.toCharArray();
		return Bidi.requiresBidi(chars, 0, chars.length);
	}

	private static List<Cluster> withOffset(List<Cluster> clusters, int offset) {
		if (offset == 0) {
			return List.copyOf(clusters);
		}
		List<Cluster> shifted = new ArrayList<>(clusters.size());
		for (Cluster cluster : clusters) {
			shifted.add(new Cluster(
				cluster.logicalStart() + offset,
				cluster.logicalEnd() + offset,
				cluster.codepoint(),
				cluster.level()
			));
		}
		return List.copyOf(shifted);
	}

	private static boolean isCombining(int codepoint) {
		int type = Character.getType(codepoint);
		return type == Character.NON_SPACING_MARK
			|| type == Character.COMBINING_SPACING_MARK
			|| type == Character.ENCLOSING_MARK;
	}

	private static boolean isVariationSelector(int codepoint) {
		return codepoint >= 0xFE00 && codepoint <= 0xFE0F
			|| codepoint >= 0xE0100 && codepoint <= 0xE01EF;
	}

	private static boolean isJoinControl(int codepoint) {
		return codepoint == 0x200C || codepoint == 0x200D;
	}

	private static boolean isRegionalIndicator(int codepoint) {
		return codepoint >= 0x1F1E6 && codepoint <= 0x1F1FF;
	}
}
