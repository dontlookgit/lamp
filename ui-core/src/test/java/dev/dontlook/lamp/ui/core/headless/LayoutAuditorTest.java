package dev.dontlook.lamp.ui.core.headless;

import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.theme.ThemeTokens;
import dev.dontlook.lamp.ui.core.theme.Themes;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayoutAuditorTest {
	private static final Rect VIEWPORT = Rect.of(0.0f, 0.0f, 600.0f, 400.0f);

	@Test
	void cleanTreeHasNoErrors() {
		WidgetNode window = node("main", "Window", Rect.of(20.0f, 20.0f, 200.0f, 160.0f),
			Rect.of(20.0f, 20.0f, 200.0f, 160.0f), List.of(
				node("label", "Label", Rect.of(28.0f, 56.0f, 100.0f, 16.0f),
					Rect.of(28.0f, 56.0f, 100.0f, 16.0f), List.of())
			));

		UiTree tree = new UiTree(1, "midnight_dark", Themes.MIDNIGHT_DARK.tokens(), VIEWPORT, List.of(window));
		assertTrue(new LayoutAuditor().isClean(tree));
	}

	@Test
	void reportsZeroSizeOverflowAndWindowOutsideViewport() {
		WidgetNode window = node("main", "Window", Rect.of(-20.0f, 20.0f, 200.0f, 160.0f),
			Rect.of(-20.0f, 20.0f, 200.0f, 160.0f), List.of(
				node("zero", "Label", Rect.of(0.0f, 0.0f, 0.0f, 10.0f),
					Rect.of(0.0f, 0.0f, 0.0f, 10.0f), List.of()),
				node("wide", "Label", Rect.of(0.0f, 0.0f, 500.0f, 10.0f),
					Rect.of(0.0f, 0.0f, 500.0f, 10.0f), List.of())
			));

		List<LayoutDiagnostic> diagnostics = new LayoutAuditor().audit(
			new UiTree(1, "midnight_dark", Themes.MIDNIGHT_DARK.tokens(), VIEWPORT, List.of(window)));

		assertHasRule(diagnostics, "ZERO_SIZE");
		assertHasRule(diagnostics, "CHILD_OVERFLOW");
		assertHasRule(diagnostics, "WINDOW_OUTSIDE_VIEWPORT");
	}

	@Test
	void reportsSiblingOverlapUnlessAllowed() {
		WidgetNode parent = node("stack", "VStack", Rect.of(0.0f, 0.0f, 200.0f, 200.0f),
			Rect.of(0.0f, 0.0f, 200.0f, 200.0f), List.of(
				node("a", "Label", Rect.of(10.0f, 10.0f, 80.0f, 40.0f), Rect.of(10.0f, 10.0f, 80.0f, 40.0f), List.of()),
				node("b", "Label", Rect.of(30.0f, 30.0f, 80.0f, 40.0f), Rect.of(30.0f, 30.0f, 80.0f, 40.0f), List.of())
			));
		UiTree tree = new UiTree(1, "midnight_dark", Themes.MIDNIGHT_DARK.tokens(), VIEWPORT, List.of(parent));
		assertHasRule(new LayoutAuditor().audit(tree), "SIBLING_OVERLAP");

		WidgetNode allowed = new WidgetNode("b", "Label", null,
			Rect.of(30.0f, 30.0f, 80.0f, 40.0f), Rect.of(30.0f, 30.0f, 80.0f, 40.0f),
			Rect.of(30.0f, 30.0f, 80.0f, 40.0f), 1, true, true, false, List.of());
		WidgetNode parentWithAllowed = node("stack", "VStack", Rect.of(0.0f, 0.0f, 200.0f, 200.0f),
			Rect.of(0.0f, 0.0f, 200.0f, 200.0f), List.of(
				node("a", "Label", Rect.of(10.0f, 10.0f, 80.0f, 40.0f), Rect.of(10.0f, 10.0f, 80.0f, 40.0f), List.of()),
				allowed
			));
		UiTree allowedTree = new UiTree(1, "midnight_dark", Themes.MIDNIGHT_DARK.tokens(), VIEWPORT, List.of(parentWithAllowed));
		assertFalse(hasRule(new LayoutAuditor().audit(allowedTree), "SIBLING_OVERLAP"));
	}

	@Test
	void scrollContainersMayOverflow() {
		WidgetNode scroll = new WidgetNode("scroll", "ScrollContainer", null,
			Rect.of(0.0f, 0.0f, 200.0f, 120.0f), Rect.of(0.0f, 0.0f, 200.0f, 120.0f),
			Rect.of(0.0f, 0.0f, 200.0f, 120.0f), 0, true, false, true, List.of(
			node("content", "VStack", Rect.of(0.0f, 0.0f, 200.0f, 400.0f),
				Rect.of(0.0f, 0.0f, 200.0f, 400.0f), List.of())
		));
		UiTree tree = new UiTree(1, "midnight_dark", Themes.MIDNIGHT_DARK.tokens(), VIEWPORT, List.of(scroll));
		assertFalse(hasRule(new LayoutAuditor().audit(tree), "CHILD_OVERFLOW"));
	}

	@Test
	void reportsLowContrastTokens() {
		ThemeTokens base = Themes.MIDNIGHT_DARK.tokens();
		ThemeTokens lowContrast = new ThemeTokens(
			base.background(), base.surface(), base.surfaceAlt(), base.elevated(),
			base.accent(), base.accentAlt(),
			base.surface(), base.surface(),
			base.border(), base.shadow(),
			base.radiusSmall(), base.radiusMedium(), base.radiusLarge(),
			base.borderWidth(), base.shadowBlur(),
			Insets.all(8.0f), base.gap(),
			base.fontSizeSmall(), base.fontSizeBody(), base.fontSizeTitle(),
			base.glassTint()
		);
		UiTree tree = new UiTree(1, "bad", lowContrast, VIEWPORT, List.of());
		List<LayoutDiagnostic> diagnostics = new LayoutAuditor().audit(tree);
		assertHasRule(diagnostics, "TEXT_PRIMARY_ON_SURFACE");
		assertHasRule(diagnostics, "TEXT_MUTED_ON_SURFACE");
	}

	private static WidgetNode node(String id, String type, Rect bounds, Rect content, List<WidgetNode> children) {
		return new WidgetNode(id, type, null, bounds, bounds, content, 0, true, false, false, children);
	}

	private static void assertHasRule(List<LayoutDiagnostic> diagnostics, String rule) {
		assertTrue(hasRule(diagnostics, rule), () -> "expected rule " + rule + " in " + diagnostics);
	}

	private static boolean hasRule(List<LayoutDiagnostic> diagnostics, String rule) {
		return diagnostics.stream().anyMatch(diagnostic -> diagnostic.rule().equals(rule));
	}
}
