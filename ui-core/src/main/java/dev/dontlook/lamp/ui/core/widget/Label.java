package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.text.TextMetrics;

/** Plain text run. Colour is a theme role resolved by the renderer. */
public final class Label extends Widget {
	private String text;
	private float fontSize = 11.0f;
	private boolean muted;
	private boolean bold;

	public Label(String id, String text) {
		super(id);
		this.text = text == null ? "" : text;
	}

	public Label fontSize(float value) {
		invalidate();
		fontSize = Math.max(1.0f, value);
		return this;
	}

	public float fontSize() {
		return fontSize;
	}

	public Label muted(boolean value) {
		invalidate();
		muted = value;
		return this;
	}

	public boolean muted() {
		return muted;
	}

	public Label bold(boolean value) {
		invalidate();
		bold = value;
		return this;
	}

	public boolean bold() {
		return bold;
	}

	public Label text(String value) {
		invalidate();
		text = value == null ? "" : value;
		return this;
	}

	@Override
	public String displayText() {
		return text;
	}

	@Override
	public Size measure(Constraints constraints) {
		return constrain(
			constraints,
			TextMetrics.APPROXIMATE.width(text, fontSize),
			TextMetrics.APPROXIMATE.lineHeight(fontSize)
		);
	}
}
