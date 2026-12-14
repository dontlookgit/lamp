package dev.dontlook.lamp.ui.core.anim;

import java.util.function.DoubleUnaryOperator;

/** Common frame-rate-independent animation curves and durations. */
public enum TransitionPreset {
	LINEAR(0.16, t -> Easing.linear((float) t)),
	SMOOTH(0.24, t -> Easing.easeOutCubic((float) t)),
	SNAPPY(0.12, t -> Easing.easeOutQuint((float) t)),
	IN_OUT(0.28, t -> Easing.easeInOutCubic((float) t)),
	OVERSHOOT(0.32, t -> Easing.easeOutBack((float) t));

	private final double durationSeconds;
	private final DoubleUnaryOperator easing;

	TransitionPreset(double durationSeconds, DoubleUnaryOperator easing) {
		this.durationSeconds = durationSeconds;
		this.easing = easing;
	}

	public double durationSeconds() {
		return durationSeconds;
	}

	public DoubleUnaryOperator easing() {
		return easing;
	}
}
