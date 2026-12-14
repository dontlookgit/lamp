package dev.dontlook.lamp.ui.core.text;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic MSDF text layout: wrapping, Bidi visual ordering, alignment,
 * ellipsis, kerning and atlas UV mapping. No GPU or Minecraft involved.
 */
public final class TextLayouter {
	private record Line(String text, int logicalStart, int exactLength) {
	}

	private TextLayouter() {
	}

	public static TextLayout layout(MsdfFont font, String text, float fontSize) {
		return layout(font, text, fontSize, 0.0f, 0, TextAlign.LEFT, false);
	}

	public static TextLayout layout(MsdfFont font, String text, float fontSize,
									float maxWidth, int maxLines, TextAlign align, boolean ellipsis) {
		if (font == null || fontSize <= 0.0f || text == null || text.isEmpty()) {
			return new TextLayout(List.of(), 0.0f, 0.0f, 0);
		}

		String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
		List<Line> lines = wrap(font, normalized, fontSize, maxWidth);
		if (maxLines > 0 && lines.size() > maxLines) {
			lines = truncate(font, lines, fontSize, maxWidth, maxLines, ellipsis);
		}

		float lineHeight = font.lineHeight(fontSize);
		float width = 0.0f;
		for (Line line : lines) {
			width = Math.max(width, font.advanceWidth(line.text(), fontSize));
		}

		float available = maxWidth > 0.0f ? maxWidth : width;
		float ascender = font.ascender(fontSize);
		List<TextQuad> quads = new ArrayList<>();
		float atlasWidth = font.atlasWidth();
		float atlasHeight = font.atlasHeight();
		boolean bottomOrigin = !"top".equalsIgnoreCase(font.atlas().yOrigin());

		for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
			Line line = lines.get(lineIndex);
			float lineWidth = font.advanceWidth(line.text(), fontSize);
			float penX = align.offset(available, lineWidth);
			float baseline = lineIndex * lineHeight + ascender;
			int previous = -1;

			for (BidiTextOrder.Cluster cluster : BidiTextOrder.visualClusters(line.text(), line.logicalStart())) {
				int localStart = cluster.logicalStart() - line.logicalStart();
				int localEnd = cluster.logicalEnd() - line.logicalStart();
				int offset = localStart;
				while (offset < localEnd) {
					int codepoint = line.text().codePointAt(offset);
					int codepointEnd = offset + Character.charCount(codepoint);

					if (previous >= 0) {
						penX += font.kerning(previous, codepoint) * fontSize;
					}

					MsdfFont.Glyph glyph = font.glyph(codepoint);
					if (glyph != null) {
						if (glyph.hasQuad()) {
							MsdfFont.Bounds plane = glyph.planeBounds();
							MsdfFont.Bounds atlas = glyph.atlasBounds();
							float x = penX + plane.left() * fontSize;
							float y = baseline - plane.top() * fontSize;
							float w = (plane.right() - plane.left()) * fontSize;
							float h = (plane.top() - plane.bottom()) * fontSize;

							float u0 = atlas.left() / atlasWidth;
							float u1 = atlas.right() / atlasWidth;
							float v0 = bottomOrigin ? 1.0f - atlas.top() / atlasHeight : atlas.top() / atlasHeight;
							float v1 = bottomOrigin ? 1.0f - atlas.bottom() / atlasHeight : atlas.bottom() / atlasHeight;

							if (w > 0.0f && h > 0.0f) {
								boolean exact = offset < line.exactLength() && codepointEnd <= line.exactLength();
								int logicalStart = exact ? line.logicalStart() + offset : -1;
								int logicalEnd = exact ? line.logicalStart() + codepointEnd : -1;
								quads.add(new TextQuad(
									x, y, w, h, u0, v0, u1, v1,
									logicalStart, logicalEnd
								));
							}
						}
						penX += glyph.advance() * fontSize;
						previous = codepoint;
					}
					offset = codepointEnd;
				}
			}
		}

		return new TextLayout(quads, width, lines.size() * lineHeight, lines.size());
	}

	private static List<Line> wrap(MsdfFont font, String text, float fontSize, float maxWidth) {
		List<Line> lines = new ArrayList<>();
		int paragraphStart = 0;
		while (paragraphStart <= text.length()) {
			int newline = text.indexOf('\n', paragraphStart);
			int paragraphEnd = newline < 0 ? text.length() : newline;
			String paragraph = text.substring(paragraphStart, paragraphEnd);
			wrapParagraph(font, paragraph, paragraphStart, fontSize, maxWidth, lines);
			if (newline < 0) {
				break;
			}
			paragraphStart = newline + 1;
		}
		return lines;
	}

	private static void wrapParagraph(MsdfFont font, String paragraph, int paragraphStart,
									  float fontSize, float maxWidth, List<Line> lines) {
		if (maxWidth <= 0.0f || font.advanceWidth(paragraph, fontSize) <= maxWidth) {
			lines.add(new Line(paragraph, paragraphStart, paragraph.length()));
			return;
		}

		String remaining = paragraph;
		int remainingStart = paragraphStart;
		while (font.advanceWidth(remaining, fontSize) > maxWidth && !remaining.isEmpty()) {
			int fit = longestPrefix(font, remaining, fontSize, maxWidth);
			if (fit <= 0) {
				fit = firstClusterEnd(remaining);
			}
			int breakAt = remaining.lastIndexOf(' ', fit);
			if (breakAt <= 0) {
				breakAt = fit;
			}

			int lineEnd = breakAt;
			while (lineEnd > 0 && Character.isWhitespace(remaining.charAt(lineEnd - 1))) {
				lineEnd--;
			}
			String line = remaining.substring(0, lineEnd);
			lines.add(new Line(line, remainingStart, line.length()));

			int skip = breakAt;
			while (skip < remaining.length() && Character.isWhitespace(remaining.charAt(skip))) {
				skip++;
			}
			remaining = remaining.substring(skip);
			remainingStart += skip;
		}
		if (!remaining.isEmpty() || paragraph.isEmpty()) {
			lines.add(new Line(remaining, remainingStart, remaining.length()));
		}
	}

	private static List<Line> truncate(MsdfFont font, List<Line> lines, float fontSize,
									   float maxWidth, int maxLines, boolean ellipsis) {
		List<Line> cut = new ArrayList<>(lines.subList(0, maxLines));
		if (!ellipsis) {
			return cut;
		}

		Line last = cut.get(maxLines - 1);
		String suffix = font.hasGlyph(0x2026) ? "\u2026" : "...";
		int keep = last.text().length();
		if (maxWidth > 0.0f) {
			while (keep > 0
				&& font.advanceWidth(last.text().substring(0, keep).stripTrailing() + suffix, fontSize) > maxWidth) {
				keep = BidiTextOrder.previousClusterBoundary(last.text(), keep);
			}
		}
		String prefix = last.text().substring(0, keep).stripTrailing();
		cut.set(maxLines - 1, new Line(prefix + suffix, last.logicalStart(), keep));
		return cut;
	}

	private static int longestPrefix(MsdfFont font, String text, float fontSize, float maxWidth) {
		int low = 0;
		int high = text.length();
		int best = 0;
		while (low <= high) {
			int mid = (low + high) >>> 1;
			if (font.advanceWidth(text.substring(0, mid), fontSize) <= maxWidth) {
				best = mid;
				low = mid + 1;
			} else {
				high = mid - 1;
			}
		}
		for (BidiTextOrder.Cluster cluster : BidiTextOrder.logicalClusters(text)) {
			if (cluster.logicalEnd() <= best) {
				best = cluster.logicalEnd();
			} else {
				break;
			}
		}
		return best;
	}

	private static int firstClusterEnd(String text) {
		List<BidiTextOrder.Cluster> clusters = BidiTextOrder.logicalClusters(text);
		return clusters.isEmpty() ? 0 : clusters.getFirst().logicalEnd();
	}
}
