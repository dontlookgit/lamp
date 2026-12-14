package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.render.text.MsdfTextState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RenderStatePoolsTest {
	@Test
	void alternatesGenerationsAndReusesAfterTwoFrames() {
		RenderStatePools.beginFrame();
		SdfRectState firstSdf = RenderStatePools.acquireSdf();
		MsdfTextState firstText = RenderStatePools.acquireText();

		RenderStatePools.beginFrame();
		SdfRectState secondSdf = RenderStatePools.acquireSdf();
		MsdfTextState secondText = RenderStatePools.acquireText();
		assertNotSame(firstSdf, secondSdf);
		assertNotSame(firstText, secondText);

		RenderStatePools.beginFrame();
		assertSame(firstSdf, RenderStatePools.acquireSdf());
		assertSame(firstText, RenderStatePools.acquireText());

		RenderStatePools.Stats stats = RenderStatePools.stats();
		assertTrue(stats.frame() >= 3);
		assertTrue(stats.sdf().reused() > 0);
		assertTrue(stats.text().reused() > 0);
	}
}
