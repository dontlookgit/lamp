package dev.dontlook.lamp.ui.core.text;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextLayouterTest {
	private final MsdfFont font = MsdfFont.parse(MsdfFontTest.JSON);

	@Test
	void laysOutGlyphsWithCorrectPlaneAndAtlasUvs() {
		TextLayout layout = TextLayouter.layout(font, "AV", 10.0f);
		assertEquals(2, layout.quads().size());
		assertEquals(11.0f, layout.width(), 0.001f);
		assertEquals(12.0f, layout.height(), 0.001f);
		assertEquals(1, layout.lineCount());

		TextQuad a = layout.quads().get(0);
		assertEquals(0.0f, a.x(), 0.001f);
		assertEquals(1.0f, a.y(), 0.001f);
		assertEquals(5.0f, a.width(), 0.001f);
		assertEquals(7.0f, a.height(), 0.001f);
		assertEquals(0.1f, a.u0(), 0.001f);
		assertEquals(0.2f, a.u1(), 0.001f);
		assertEquals(0.7f, a.v0(), 0.001f);
		assertEquals(0.8f, a.v1(), 0.001f);

		TextQuad v = layout.quads().get(1);
		assertEquals(11.0f - 6.0f, v.x(), 0.001f);
	}

	@Test
	void centersAndRightAlignsAgainstMaxWidth() {
		TextLayout centered = TextLayouter.layout(font, "A", 10.0f, 100.0f, 1, TextAlign.CENTER, false);
		assertEquals(47.0f, centered.quads().getFirst().x(), 0.001f);

		TextLayout right = TextLayouter.layout(font, "A", 10.0f, 100.0f, 1, TextAlign.RIGHT, false);
		assertEquals(94.0f, right.quads().getFirst().x(), 0.001f);
	}

	@Test
	void wrapsAtWordBoundaries() {
		TextLayout layout = TextLayouter.layout(font, "A V", 10.0f, 8.0f, 0, TextAlign.LEFT, false);
		assertEquals(2, layout.lineCount());
		assertTrue(layout.quads().size() >= 2);
	}

	@Test
	void truncatesWithEllipsis() {
		TextLayout layout = TextLayouter.layout(font, "AVAVAV", 10.0f, 12.0f, 1, TextAlign.LEFT, true);
		assertEquals(1, layout.lineCount());
		assertTrue(layout.width() <= 12.0f + 0.001f);
		assertTrue(layout.quads().size() >= 1);
	}

	@Test
	void explicitNewlinesBecomeLines() {
		TextLayout layout = TextLayouter.layout(font, "A\nV", 10.0f);
		assertEquals(2, layout.lineCount());
		assertEquals(24.0f, layout.height(), 0.001f);
		assertEquals(2, layout.quads().size());
	}

	@Test
	void emptyTextProducesEmptyLayout() {
		TextLayout layout = TextLayouter.layout(font, "", 10.0f);
		assertEquals(0, layout.lineCount());
		assertEquals(List.of(), layout.quads());
	}

	@Test
	void reordersBidiRunsVisuallyWhileKeepingLogicalRanges() {
		TextLayout layout = TextLayouter.layout(font, "A\u05D0\u05D1", 10.0f);
		assertEquals(3, layout.quads().size());
		assertEquals(0, layout.quads().get(0).logicalStart());
		assertEquals(2, layout.quads().get(1).logicalStart());
		assertEquals(1, layout.quads().get(2).logicalStart());
		assertTrue(layout.quads().get(1).x() > layout.quads().get(0).x());
		assertTrue(layout.quads().get(2).x() > layout.quads().get(1).x());
	}

	@Test
	void pureRtlTextUsesVisualOrderAndRetainsStableWidth() {
		TextLayout layout = TextLayouter.layout(font, "\u05D0\u05D1", 10.0f);
		assertEquals(font.advanceWidth("\u05D0\u05D1", 10.0f), layout.width(), 0.001f);
		assertEquals(1, layout.quads().getFirst().logicalStart());
		assertEquals(0, layout.quads().getLast().logicalStart());
	}

	@Test
	void surrogatePairsAndCombiningMarksStayInOneCluster() {
		List<BidiTextOrder.Cluster> clusters = BidiTextOrder.logicalClusters("A\u0301\uD83D\uDE00B");
		assertEquals(3, clusters.size());
		assertEquals(0, clusters.get(0).logicalStart());
		assertEquals(2, clusters.get(0).logicalEnd());
		assertEquals(2, clusters.get(1).logicalStart());
		assertEquals(4, clusters.get(1).logicalEnd());

		TextLayout layout = TextLayouter.layout(font, "\uD83D\uDE00\uD83D\uDE00", 10.0f, 6.0f, 0,
			TextAlign.LEFT, false);
		assertEquals(2, layout.lineCount());
		assertTrue(layout.quads().stream().noneMatch(quad -> quad.logicalStart() == 1));
		assertTrue(layout.quads().stream().anyMatch(quad -> quad.logicalStart() == 0));
		assertTrue(layout.quads().stream().anyMatch(quad -> quad.logicalStart() == 2));
	}
}
