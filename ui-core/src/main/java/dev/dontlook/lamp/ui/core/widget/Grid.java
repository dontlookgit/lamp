package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Constraints;

/** Equal-width column grid; rows take their tallest child. */
public class Grid extends Container {
	private int columns = 2;
	private float columnGap = 8.0f;
	private float rowGap = 8.0f;

	public Grid(String id) {
		super(id);
	}

	public Grid columns(int value) {
		invalidate();
		columns = Math.max(1, value);
		return this;
	}

	public int columns() {
		return columns;
	}

	public Grid columnGap(float value) {
		invalidate();
		columnGap = Math.max(0.0f, value);
		return this;
	}

	public Grid rowGap(float value) {
		invalidate();
		rowGap = Math.max(0.0f, value);
		return this;
	}

	@Override
	public Size measure(Constraints constraints) {
		int count = children().size();
		if (count == 0) {
			return constrain(constraints, padding.horizontal(), padding.vertical());
		}

		int rows = (count + columns - 1) / columns;
		float available = Math.max(0.0f, constraints.maxWidth() - padding.horizontal());
		float cellWidth = constraints.hasBoundedWidth()
			? Math.max(0.0f, (available - columnGap * (columns - 1)) / columns)
			: 0.0f;

		Size[] sizes = new Size[count];
		float widest = 0.0f;
		for (int i = 0; i < count; i++) {
			Constraints childConstraints = cellWidth > 0.0f
				? new Constraints(cellWidth, 0.0f, cellWidth, Constraints.UNBOUNDED)
				: new Constraints(0.0f, 0.0f, Constraints.UNBOUNDED, Constraints.UNBOUNDED);
			sizes[i] = children().get(i).measure(childConstraints);
			widest = Math.max(widest, sizes[i].width());
		}
		if (cellWidth <= 0.0f) {
			cellWidth = widest;
		}

		float[] rowHeights = new float[rows];
		for (int i = 0; i < count; i++) {
			int row = i / columns;
			rowHeights[row] = Math.max(rowHeights[row], sizes[i].height());
		}

		float totalHeight = padding.vertical() + rowGap * (rows - 1);
		for (float rowHeight : rowHeights) {
			totalHeight += rowHeight;
		}

		float totalWidth = padding.horizontal() + cellWidth * columns + columnGap * (columns - 1);
		return constrain(constraints, totalWidth, totalHeight);
	}

	@Override
	public void arrange(Rect newBounds) {
		bounds = newBounds;
		clippedBounds = newBounds;

		int count = children().size();
		if (count == 0) {
			return;
		}

		Rect content = newBounds.inset(padding);
		float cellWidth = Math.max(0.0f, (content.width() - columnGap * (columns - 1)) / columns);
		int rows = (count + columns - 1) / columns;

		float[] rowHeights = new float[rows];
		for (int i = 0; i < count; i++) {
			int row = i / columns;
			rowHeights[row] = Math.max(rowHeights[row], children().get(i).measuredSize().height());
		}

		float y = content.y();
		for (int row = 0; row < rows; row++) {
			for (int col = 0; col < columns; col++) {
				int index = row * columns + col;
				if (index >= count) {
					break;
				}
				Widget child = children().get(index);
				float x = content.x() + col * (cellWidth + columnGap);
				child.arrange(new Rect(x, y, cellWidth, rowHeights[row]));
			}
			y += rowHeights[row] + rowGap;
		}
	}
}
