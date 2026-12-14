package dev.dontlook.lamp.ui.core.render;

/** Pixel rectangle inside a PNG-backed sprite sheet. */
public record SpriteRegion(
	int sheetWidth,
	int sheetHeight,
	int x,
	int y,
	int width,
	int height
) {
	public SpriteRegion {
		if (sheetWidth <= 0 || sheetHeight <= 0) {
			throw new IllegalArgumentException("Sprite sheet dimensions must be positive");
		}
		if (width <= 0 || height <= 0) {
			throw new IllegalArgumentException("Sprite region dimensions must be positive");
		}
		if (x < 0 || y < 0 || x + width > sheetWidth || y + height > sheetHeight) {
			throw new IllegalArgumentException("Sprite region must stay inside its sheet");
		}
	}

	public static SpriteRegion cell(
		int sheetWidth, int sheetHeight,
		int cellWidth, int cellHeight,
		int column, int row
	) {
		if (column < 0 || row < 0) {
			throw new IllegalArgumentException("Sprite cell indices must be >= 0");
		}
		return new SpriteRegion(
			sheetWidth, sheetHeight,
			column * cellWidth, row * cellHeight,
			cellWidth, cellHeight
		);
	}

	public float u0() {
		return (float) x / sheetWidth;
	}

	public float v0() {
		return (float) y / sheetHeight;
	}

	public float u1() {
		return (float) (x + width) / sheetWidth;
	}

	public float v1() {
		return (float) (y + height) / sheetHeight;
	}
}
