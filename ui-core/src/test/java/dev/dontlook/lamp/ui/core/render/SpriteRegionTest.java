package dev.dontlook.lamp.ui.core.render;

import dev.dontlook.lamp.ui.core.geom.Insets;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpriteRegionTest {
	@Test
	void calculatesSheetUvAndGridCells() {
		SpriteRegion region = SpriteRegion.cell(128, 64, 32, 16, 2, 3);
		assertEquals(new SpriteRegion(128, 64, 64, 48, 32, 16), region);
		assertEquals(0.5f, region.u0(), 0.0001f);
		assertEquals(0.75f, region.v0(), 0.0001f);
		assertEquals(0.75f, region.u1(), 0.0001f);
		assertEquals(1.0f, region.v1(), 0.0001f);
	}

	@Test
	void rejectsInvalidRegions() {
		assertThrows(IllegalArgumentException.class,
			() -> new SpriteRegion(16, 16, 12, 0, 8, 8));
		assertThrows(IllegalArgumentException.class,
			() -> SpriteRegion.cell(16, 16, 8, 8, -1, 0));
	}

	@Test
	void stretchesNineSliceCornersAndEdges() {
		SpriteRegion region = new SpriteRegion(32, 32, 0, 0, 32, 32);
		List<NineSliceLayout.Segment> segments = NineSliceLayout.compute(
			region, Insets.all(6.0f), 80.0f, 24.0f
		);
		assertEquals(9, segments.size());
		NineSliceLayout.Segment topLeft = segments.getFirst();
		assertEquals(0.0f, topLeft.sourceX());
		assertEquals(6.0f, topLeft.sourceWidth());
		assertEquals(6.0f, topLeft.targetWidth());
		assertEquals(6.0f, topLeft.targetHeight());
		NineSliceLayout.Segment center = segments.get(4);
		assertEquals(68.0f, center.targetWidth(), 0.001f);
		assertEquals(12.0f, center.targetHeight(), 0.001f);
		assertTrue(segments.stream().allMatch(segment ->
			segment.targetWidth() > 0.0f && segment.targetHeight() > 0.0f));
	}
}
