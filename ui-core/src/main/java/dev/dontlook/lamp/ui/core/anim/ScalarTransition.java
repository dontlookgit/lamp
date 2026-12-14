package dev.dontlook.lamp.ui.core.anim;

import java.util.function.DoubleUnaryOperator;

/** Re-targetable scalar animation with a reusable preset. */
public final class ScalarTransition {
	private float from;
	private float target;
	private float elapsed;
	private boolean running;
	private double durationSeconds;
	private DoubleUnaryOperator easing;
	private TransitionPreset preset;

	public ScalarTransition(float initial) {
		this(initial, TransitionPreset.SMOOTH);
	}

	public ScalarTransition(float initial, TransitionPreset preset) {
		this.preset = preset == null ? TransitionPreset.SMOOTH : preset;
		this.durationSeconds = this.preset.durationSeconds();
		this.easing = this.preset.easing();
		this.from = initial;
		this.target = initial;
	}

	public float value() {
		if (!running) {
			return target;
		}
		float t = Easing.clamp01((float) (elapsed / durationSeconds));
		return Easing.lerp(from, target, (float) easing.applyAsDouble(t));
	}

	public float target() {
		return target;
	}

	public float from() {
		return from;
	}

	public boolean running() {
		return running;
	}

	public TransitionPreset preset() {
		return preset;
	}

	public ScalarTransition to(float next) {
		if (next == target) {
			return this;
		}
		from = value();
		target = next;
		elapsed = 0.0f;
		running = from != target;
		return this;
	}

	public ScalarTransition snap(float value) {
		from = value;
		target = value;
		elapsed = 0.0f;
		running = false;
		return this;
	}

	public ScalarTransition preset(TransitionPreset next) {
		if (next != null) {
			preset = next;
			durationSeconds = next.durationSeconds();
			easing = next.easing();
		}
		return this;
	}

	public ScalarTransition timing(double duration, DoubleUnaryOperator curve) {
		durationSeconds = Math.max(duration, 0.0001);
		easing = curve == null ? t -> Easing.linear((float) t) : curve;
		return this;
	}

	public ScalarTransition update(float deltaSeconds) {
		if (!running) {
			return this;
		}
		elapsed += Math.max(deltaSeconds, 0.0f);
		if (elapsed >= durationSeconds) {
			from = target;
			elapsed = 0.0f;
			running = false;
		}
		return this;
	}
}
