package dev.dontlook.lamp.ui.core.window;

import dev.dontlook.lamp.ui.core.geom.Rect;

public enum ResizeHandle {
	NONE,
	NORTH,
	SOUTH,
	EAST,
	WEST,
	NORTH_EAST,
	NORTH_WEST,
	SOUTH_EAST,
	SOUTH_WEST;

	public boolean affectsLeft() {
		return this == WEST || this == NORTH_WEST || this == SOUTH_WEST;
	}

	public boolean affectsRight() {
		return this == EAST || this == NORTH_EAST || this == SOUTH_EAST;
	}

	public boolean affectsTop() {
		return this == NORTH || this == NORTH_WEST || this == NORTH_EAST;
	}

	public boolean affectsBottom() {
		return this == SOUTH || this == SOUTH_WEST || this == SOUTH_EAST;
	}

	public static ResizeHandle at(Rect frame, float x, float y, float edge) {
		boolean left = x >= frame.x() && x <= frame.x() + edge;
		boolean right = x >= frame.right() - edge && x <= frame.right();
		boolean top = y >= frame.y() && y <= frame.y() + edge;
		boolean bottom = y >= frame.bottom() - edge && y <= frame.bottom();

		if (top && left) {
			return NORTH_WEST;
		}
		if (top && right) {
			return NORTH_EAST;
		}
		if (bottom && left) {
			return SOUTH_WEST;
		}
		if (bottom && right) {
			return SOUTH_EAST;
		}
		if (left) {
			return WEST;
		}
		if (right) {
			return EAST;
		}
		if (top) {
			return NORTH;
		}
		if (bottom) {
			return SOUTH;
		}
		return NONE;
	}
}
