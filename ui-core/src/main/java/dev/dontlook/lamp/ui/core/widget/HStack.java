package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Align;
import dev.dontlook.lamp.ui.core.layout.Constraints;

/** Horizontal flow with padding, gaps, cross-axis alignment and flex-grow. */
public class HStack extends Container {
	public HStack(String id) {
		super(id);
	}

	@Override
	public Size measure(Constraints constraints) {
		float contentMaxW = Math.max(0.0f, constraints.maxWidth() - padding.horizontal());
		float contentMaxH = Math.max(0.0f, constraints.maxHeight() - padding.vertical());
		float totalW = padding.horizontal();
		float maxH = 0.0f;

		for (int i = 0; i < children().size(); i++) {
			Widget child = children().get(i);
			Size childSize = child.measure(new Constraints(0.0f, 0.0f, contentMaxW, contentMaxH));
			totalW += childSize.width();
			if (i > 0) {
				totalW += gap;
			}
			maxH = Math.max(maxH, childSize.height());
		}

		return constrain(constraints, totalW, maxH + padding.vertical());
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
			fixed += child.measuredSize().width();
		}
		float gaps = gap * Math.max(0, children().size() - 1);
		float free = content.width() - fixed - gaps;

		float cursor = content.x();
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
			float width = Math.max(child.measuredSize().width() + extra, 0.0f);
			float height = crossAlign == Align.STRETCH
				? content.height()
				: Math.min(child.measuredSize().height(), content.height());
			float y = content.y() + (crossAlign == Align.STRETCH ? 0.0f : crossAlign.offset(content.height() - height));

			child.arrange(new Rect(cursor, y, width, height));
			cursor += width + gap;
		}
	}
}
