package dev.dontlook.lamp.ui.core.headless;

import dev.dontlook.lamp.ui.core.ColorUtil;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.theme.ThemeTokens;

import java.util.ArrayList;
import java.util.List;

/**
 * Self-correction assertions for agents. A clean tree must produce no errors
 * before a snapshot is accepted; every broken fixture must produce a precise,
 * actionable diagnostic.
 */
public final class LayoutAuditor {
	private static final float TOLERANCE = 0.75f;
	private static final float MIN_OVERLAP_AREA = 0.5f;

	public List<LayoutDiagnostic> audit(UiTree tree) {
		List<LayoutDiagnostic> diagnostics = new ArrayList<>();
		if (tree == null) {
			diagnostics.add(LayoutDiagnostic.error("TREE_MISSING", null, "UI tree is null"));
			return diagnostics;
		}

		auditContrast(tree.tokens(), diagnostics);

		for (WidgetNode window : tree.windows()) {
			if (window.visible() && !contains(tree.viewport(), window.bounds())) {
				diagnostics.add(LayoutDiagnostic.error(
					"WINDOW_OUTSIDE_VIEWPORT",
					window.id(),
					"window " + window.bounds() + " is not contained in viewport " + tree.viewport()
				));
			}
			walk(window, diagnostics);
		}

		return diagnostics;
	}

	public boolean isClean(UiTree tree) {
		return audit(tree).stream().noneMatch(d -> d.severity() == LayoutDiagnostic.Severity.ERROR);
	}

	private void walk(WidgetNode node, List<LayoutDiagnostic> diagnostics) {
		if (node.visible() && !node.type().equals("Spacer")
			&& (node.bounds().width() <= 0.0f || node.bounds().height() <= 0.0f)) {
			diagnostics.add(LayoutDiagnostic.error(
				"ZERO_SIZE",
				node.id(),
				node.type() + " resolved to " + node.bounds().width() + "x" + node.bounds().height()
			));
		}

		List<WidgetNode> children = node.children();
		boolean layoutContainer = switch (node.type()) {
			case "VStack", "HStack", "Grid" -> true;
			default -> false;
		};

		for (int i = 0; i < children.size(); i++) {
			WidgetNode child = children.get(i);
			if (!child.visible()) {
				continue;
			}

			if (!node.scrollContainer() && !child.type().equals("Spacer")
				&& !contains(node.contentBounds(), child.bounds())) {
				diagnostics.add(LayoutDiagnostic.error(
					"CHILD_OVERFLOW",
					child.id(),
					child.bounds() + " overflows parent " + node.id() + " content " + node.contentBounds()
				));
			}

			if (layoutContainer && !child.allowOverlap()) {
				for (int j = i + 1; j < children.size(); j++) {
					WidgetNode other = children.get(j);
					if (!other.visible() || other.allowOverlap()) {
						continue;
					}
					float overlap = overlapArea(child.bounds(), other.bounds());
					if (overlap > MIN_OVERLAP_AREA) {
						diagnostics.add(LayoutDiagnostic.error(
							"SIBLING_OVERLAP",
							child.id(),
							child.id() + " " + child.bounds() + " overlaps "
								+ other.id() + " " + other.bounds() + " by " + overlap + " px"
						));
					}
				}
			}

			walk(child, diagnostics);
		}
	}

	private static void auditContrast(ThemeTokens tokens, List<LayoutDiagnostic> diagnostics) {
		checkContrast(tokens.textPrimary(), tokens.surface(), 4.5, "TEXT_PRIMARY_ON_SURFACE", diagnostics);
		checkContrast(tokens.textPrimary(), tokens.background(), 4.5, "TEXT_PRIMARY_ON_BACKGROUND", diagnostics);
		checkContrast(tokens.textMuted(), tokens.surface(), 3.0, "TEXT_MUTED_ON_SURFACE", diagnostics);
	}

	private static void checkContrast(int foreground, int background, double threshold,
									  String rule, List<LayoutDiagnostic> diagnostics) {
		double ratio = ColorUtil.contrastRatio(foreground, background);
		if (ratio < threshold) {
			diagnostics.add(LayoutDiagnostic.error(
				rule,
				null,
				String.format("contrast %.2f is below %.2f", ratio, threshold)
			));
		}
	}

	private static boolean contains(Rect outer, Rect inner) {
		return inner.x() >= outer.x() - TOLERANCE
			&& inner.y() >= outer.y() - TOLERANCE
			&& inner.right() <= outer.right() + TOLERANCE
			&& inner.bottom() <= outer.bottom() + TOLERANCE;
	}

	private static float overlapArea(Rect a, Rect b) {
		float width = Math.min(a.right(), b.right()) - Math.max(a.x(), b.x());
		float height = Math.min(a.bottom(), b.bottom()) - Math.max(a.y(), b.y());
		return (width > 0.0f && height > 0.0f) ? width * height : 0.0f;
	}
}
