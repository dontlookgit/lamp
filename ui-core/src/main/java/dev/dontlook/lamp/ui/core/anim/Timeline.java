package dev.dontlook.lamp.ui.core.anim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/** Looping keyframe timeline for scalar animation and interpolation. */
public final class Timeline {
	public enum LoopMode {
		ONCE,
		LOOP,
		PING_PONG
	}

	public record Keyframe(float timeSeconds, float value) {
		public Keyframe {
			if (!Float.isFinite(timeSeconds) || timeSeconds < 0.0f || !Float.isFinite(value)) {
				throw new IllegalArgumentException("Timeline keyframes must be finite and non-negative");
			}
		}
	}

	private final float duration;
	private final List<Keyframe> keyframes;
	private final LoopMode loopMode;
	private final DoubleUnaryOperator easing;

	private float elapsed;
	private boolean playing = true;
	private boolean finished;
	private float speed = 1.0f;

	public Timeline(float duration, List<Keyframe> frames, LoopMode loopMode, DoubleUnaryOperator easing) {
		this.duration = Math.max(duration, 0.0001f);
		if (frames == null || frames.isEmpty()) {
			throw new IllegalArgumentException("Timeline needs at least one keyframe");
		}
		List<Keyframe> sorted = new ArrayList<>(frames);
		sorted.sort(Comparator.comparingDouble(Keyframe::timeSeconds));
		if (sorted.getFirst().timeSeconds() > this.duration) {
			throw new IllegalArgumentException("First keyframe must be within the duration");
		}
		this.keyframes = List.copyOf(sorted);
		this.loopMode = loopMode == null ? LoopMode.ONCE : loopMode;
		this.easing = easing == null ? t -> Easing.linear((float) t) : easing;
	}

	public static Timeline fadeInOut(float duration) {
		return new Timeline(duration, List.of(
			new Keyframe(0.0f, 0.0f),
			new Keyframe(duration * 0.25f, 1.0f),
			new Keyframe(duration * 0.75f, 1.0f),
			new Keyframe(duration, 0.0f)
		), LoopMode.LOOP, t -> Easing.easeInOutCubic((float) t));
	}

	public float duration() {
		return duration;
	}

	public List<Keyframe> keyframes() {
		return keyframes;
	}

	public LoopMode loopMode() {
		return loopMode;
	}

	public Timeline play() {
		playing = true;
		finished = false;
		return this;
	}

	public Timeline pause() {
		playing = false;
		return this;
	}

	public Timeline restart() {
		elapsed = 0.0f;
		finished = false;
		playing = true;
		return this;
	}

	public Timeline seek(float timeSeconds) {
		elapsed = Math.clamp(timeSeconds, 0.0f, duration);
		finished = loopMode == LoopMode.ONCE && elapsed >= duration;
		return this;
	}

	public Timeline speed(float value) {
		speed = Math.max(value, 0.0f);
		return this;
	}

	public boolean playing() {
		return playing;
	}

	public boolean finished() {
		return finished;
	}

	public float elapsed() {
		return elapsed;
	}

	public float normalizedTime() {
		return elapsed / duration;
	}

	public float value() {
		float time = Math.min(elapsed, duration);
		Keyframe previous = keyframes.getFirst();
		Keyframe next = previous;
		for (Keyframe frame : keyframes) {
			if (frame.timeSeconds() <= time) {
				previous = frame;
			}
			if (frame.timeSeconds() >= time) {
				next = frame;
				break;
			}
		}
		if (previous == next || next.timeSeconds() <= previous.timeSeconds()) {
			return next.value();
		}
		float t = (time - previous.timeSeconds()) / (next.timeSeconds() - previous.timeSeconds());
		return Easing.lerp(previous.value(), next.value(),
			(float) easing.applyAsDouble(Easing.clamp01(t)));
	}

	public Timeline update(float deltaSeconds) {
		if (!playing || finished || speed <= 0.0f) {
			return this;
		}
		float next = elapsed + Math.max(deltaSeconds, 0.0f) * speed;
		if (next <= duration) {
			elapsed = next;
			return this;
		}
		switch (loopMode) {
			case ONCE -> {
				elapsed = duration;
				playing = false;
				finished = true;
			}
			case LOOP -> elapsed = next % duration;
			case PING_PONG -> {
				float wrapped = next % (duration * 2.0f);
				elapsed = wrapped <= duration ? wrapped : duration * 2.0f - wrapped;
			}
		}
		return this;
	}
}
