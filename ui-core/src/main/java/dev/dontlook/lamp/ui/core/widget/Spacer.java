package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Constraints;

/** Flexible gap that consumes leftover main-axis space. */
public final class Spacer extends Widget {
	public Spacer(String id) {
		super(id);
		grow(1.0f);
	}

	@Override
	public Size measure(Constraints constraints) {
		return constrain(constraints, 0.0f, 0.0f);
	}
}
