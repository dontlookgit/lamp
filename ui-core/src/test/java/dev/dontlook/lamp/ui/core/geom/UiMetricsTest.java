package dev.dontlook.lamp.ui.core.geom;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UiMetricsTest {
	@Test
	void logicalSizeDividesByUserScale() {
		UiMetrics metrics = UiMetrics.of(747.0f, 420.0f, 2.0f, 1.5f);
		assertEquals(498.0f, metrics.logicalWidth(), 0.001f);
		assertEquals(280.0f, metrics.logicalHeight(), 0.001f);
		assertEquals(3.0f, metrics.physicalScale(), 0.001f);
		assertEquals(7.5f, metrics.toGui(5.0f), 0.001f);
		assertEquals(5.0f, metrics.toLogical(7.5f), 0.001f);
	}

	@Test
	void userScaleIsClamped() {
		assertEquals(4.0f, UiMetrics.of(100, 100, 2, 99).userScale());
		assertEquals(0.5f, UiMetrics.of(100, 100, 2, 0.01f).userScale());
	}

	@Test
	void viewportMatchesLogicalSize() {
		UiMetrics metrics = UiMetrics.of(640.0f, 480.0f, 2.0f, 1.25f);
		assertEquals(512.0f, metrics.logicalViewport().width(), 0.001f);
		assertEquals(384.0f, metrics.logicalViewport().height(), 0.001f);
	}
}
