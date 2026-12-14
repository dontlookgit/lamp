package dev.dontlook.lamp.ui.core.anim;

import java.util.function.DoubleUnaryOperator;

/** Frame-rate-independent scalar animation with a replaceable easing curve. */
public final class Animator {
	private final double durationSeconds;
	private final DoubleUnaryOperator easing;

	private float from;
	private float to;
	private float elapsed;
	private boolean running;

	public Animator(float initial) {
		this(initial, 0.18f, t -> Easing.easeOutCubic((float) t));
	}

	public Animator(float initial, double durationSeconds, DoubleUnaryOperator easing) {
		this.from = initial;
		this.to = initial;
		this.durationSeconds = Math.max(durationSeconds, 0.0001);
		this.easing = easing;
	}

	public float value() {
		if (!running) {
			return to;
		}
		float t = Easing.clamp01((float) (elapsed / durationSeconds));
		return Easing.lerp(from, to, (float) easing.applyAsDouble(t));
	}

	public float target() {
		return to;
	}

	public boolean running() {
		return running;
	}

	public void snap(float value) {
		from = value;
		to = value;
		elapsed = 0.0f;
		running = false;
	}

	public void animateTo(float target) {
		if (target == to) {
			return;
		}
		from = value();
		to = target;
		elapsed = 0.0f;
		running = true;
	}

	public void update(float deltaSeconds) {
		if (!running) {
			return;
		}
		elapsed += Math.max(deltaSeconds, 0.0f);
		if (elapsed >= durationSeconds) {
			from = to;
			elapsed = 0.0f;
			running = false;
		}
	}
}
