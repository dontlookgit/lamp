package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Align;
import dev.dontlook.lamp.ui.core.layout.Constraints;

/** Vertical flow with padding, gaps, cross-axis alignment and flex-grow. */
public class VStack extends Container {
	public VStack(String id) {
		super(id);
	}

	@Override
	public Size measure(Constraints constraints) {
		float contentMaxW = Math.max(0.0f, constraints.maxWidth() - padding.horizontal());
		float contentMaxH = Math.max(0.0f, constraints.maxHeight() - padding.vertical());
		float totalH = padding.vertical();
		float maxW = 0.0f;

		for (int i = 0; i < children().size(); i++) {
			Widget child = children().get(i);
			Size childSize = child.measure(new Constraints(0.0f, 0.0f, contentMaxW, contentMaxH));
			totalH += childSize.height();
			if (i > 0) {
				totalH += gap;
			}
			maxW = Math.max(maxW, childSize.width());
		}

		return constrain(constraints, maxW + padding.horizontal(), totalH);
	}

	@Override
	public void arrange(Rect newBounds) {
		bounds = newBounds;
		clippedBounds = newBounds;

		Rect content = newBounds.inset(padding);
		float growTotal = totalGrow();
		float shrinkTotal = totalShrink();
		float fixed = 0.0f;
		for (Widget child : children()) {
			fixed += child.measuredSize().height();
		}
		float gaps = gap * Math.max(0, children().size() - 1);
		float free = content.height() - fixed - gaps;

		float cursor = content.y();
		for (Widget child : children()) {
			float extra;
			if (free >= 0.0f) {
				extra = growTotal > 0.0f && child.grow() > 0.0f
					? free * child.grow() / growTotal
					: 0.0f;
			} else {
				extra = shrinkTotal > 0.0f && child.shrink() > 0.0f
					? free * child.shrink() / shrinkTotal
					: 0.0f;
			}
			float height = Math.max(child.measuredSize().height() + extra, 0.0f);
			float width = crossAlign == Align.STRETCH
				? content.width()
				: Math.min(child.measuredSize().width(), content.width());
			float x = content.x() + (crossAlign == Align.STRETCH ? 0.0f : crossAlign.offset(content.width() - width));

			child.arrange(new Rect(x, cursor, width, height));
			cursor += height + gap;
		}
	}
}
