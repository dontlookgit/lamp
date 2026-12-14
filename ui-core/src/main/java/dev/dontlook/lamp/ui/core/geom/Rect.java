package dev.dontlook.lamp.ui.core.geom;

/** Immutable axis-aligned rectangle in UI units (origin top-left, y down). */
public record Rect(float x, float y, float width, float height) {
	public static final Rect ZERO = new Rect(0.0f, 0.0f, 0.0f, 0.0f);

	public Rect {
		width = Math.max(width, 0.0f);
		height = Math.max(height, 0.0f);
	}

	public static Rect of(float x, float y, float width, float height) {
		return new Rect(x, y, width, height);
	}

	public float right() {
		return x + width;
	}

	public float bottom() {
		return y + height;
	}

	public boolean isEmpty() {
		return width <= 0.0f || height <= 0.0f;
	}

	public boolean contains(float px, float py) {
		return px >= x && px < right() && py >= y && py < bottom();
	}

	public boolean intersects(Rect other) {
		return other != null
			&& x < other.right() && right() > other.x
			&& y < other.bottom() && bottom() > other.y;
	}

	public Rect intersect(Rect other) {
		if (other == null) {
			return this;
		}
		float nx = Math.max(x, other.x);
		float ny = Math.max(y, other.y);
		float nx1 = Math.min(right(), other.right());
		float ny1 = Math.min(bottom(), other.bottom());
		if (nx1 <= nx || ny1 <= ny) {
			return ZERO;
		}
		return new Rect(nx, ny, nx1 - nx, ny1 - ny);
	}

	public Rect inset(Insets insets) {
		return new Rect(
			x + insets.left(),
			y + insets.top(),
			width - insets.horizontal(),
			height - insets.vertical()
		);
	}

	public Rect inset(float amount) {
		return inset(Insets.all(amount));
	}

	public Rect offset(float dx, float dy) {
		return new Rect(x + dx, y + dy, width, height);
	}

	public Rect withPosition(float nx, float ny) {
		return new Rect(nx, ny, width, height);
	}

	public Rect withSize(float w, float h) {
		return new Rect(x, y, w, h);
	}

	public Rect withWidth(float w) {
		return new Rect(x, y, w, height);
	}

	public Rect withHeight(float h) {
		return new Rect(x, y, width, h);
	}

	public Rect union(Rect other) {
		if (other == null || other.isEmpty()) {
			return this;
		}
		if (isEmpty()) {
			return other;
		}
		float nx = Math.min(x, other.x);
		float ny = Math.min(y, other.y);
		return new Rect(nx, ny, Math.max(right(), other.right()) - nx, Math.max(bottom(), other.bottom()) - ny);
	}

	public Size size() {
		return new Size(width, height);
	}
}
