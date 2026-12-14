package dev.dontlook.lamp.ui.core.text;

import java.util.List;

public record TextLayout(List<TextQuad> quads, float width, float height, int lineCount) {
	public TextLayout {
		quads = quads == null ? List.of() : List.copyOf(quads);
	}
}
