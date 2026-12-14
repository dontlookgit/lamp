package dev.dontlook.lamp.ui.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrameStatsTest {
	@Test
	void aggregatesCountsAndFormatsDebugLine() {
		RenderStatePools.beginFrame();
		FrameStats stats = new FrameStats();
		stats.begin();
		stats.addRect(2);
		stats.addRect(1);
		stats.addText(12);
		stats.scissorSwitch();
		stats.scissorSwitch();
		stats.end();

		FrameStats.Snapshot snapshot = stats.snapshot();
		assertEquals(3, snapshot.drawCalls());
		assertEquals(60, snapshot.vertices());
		assertEquals(12, snapshot.textQuads());
		assertEquals(2, snapshot.scissorSwitches());
		assertTrue(snapshot.elapsedMillis() >= 0L);
		assertTrue(snapshot.f3Line().contains("12 glyphs"));
	}

	@Test
	void negativeQuadCountsAreIgnored() {
		FrameStats stats = new FrameStats();
		stats.begin();
		stats.addRect(-3);
		stats.addText(-5);
		FrameStats.Snapshot snapshot = stats.snapshot();
		assertEquals(0, snapshot.vertices());
		assertEquals(0, snapshot.textQuads());
	}
}
