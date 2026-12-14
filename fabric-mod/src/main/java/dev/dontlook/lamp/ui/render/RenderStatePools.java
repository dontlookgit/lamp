package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.render.text.MsdfTextState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Two-generation carrier pools for GUI render states.
 *
 * <p>The active generation alternates on every frame. A state from frame N is
 * not reset until frame N+2, so the previous frame's GUI render state still
 * holds stable carrier objects while it is submitted. Call {@link #beginFrame()}
 * exactly once at the start of GUI extraction.</p>
 */
public final class RenderStatePools {
	private static final CarrierPool<SdfRectState> SDF = new CarrierPool<>(SdfRectState::new);
	private static final CarrierPool<MsdfTextState> TEXT = new CarrierPool<>(MsdfTextState::new);

	private static long frame;

	private RenderStatePools() {
	}

	public static synchronized void beginFrame() {
		frame++;
		SDF.beginFrame();
		TEXT.beginFrame();
	}

	public static synchronized SdfRectState acquireSdf() {
		return SDF.acquire();
	}

	public static synchronized MsdfTextState acquireText() {
		return TEXT.acquire();
	}

	public static synchronized Stats stats() {
		return new Stats(frame, SDF.stats(), TEXT.stats());
	}

	public record Stats(long frame, CarrierStats sdf, CarrierStats text) {
	}

	public record CarrierStats(
		int allocated,
		int acquired,
		int reused,
		int activeSlots,
		int peakActiveSlots
	) {
	}

	private static final class CarrierPool<T> {
		private final Supplier<T> factory;
		private final List<T> first = new ArrayList<>();
		private final List<T> second = new ArrayList<>();

		private int active = -1;
		private int cursor;
		private int allocated;
		private int acquired;
		private int reused;
		private int peakActiveSlots;

		private CarrierPool(Supplier<T> factory) {
			this.factory = factory;
		}

		private void beginFrame() {
			active = active == 0 ? 1 : 0;
			cursor = 0;
		}

		private T acquire() {
			if (active < 0) {
				throw new IllegalStateException("RenderStatePools.beginFrame() must run before acquiring states");
			}

			List<T> slots = active == 0 ? first : second;
			T state;
			if (cursor < slots.size()) {
				state = slots.get(cursor);
				reused++;
			} else {
				state = factory.get();
				slots.add(state);
				allocated++;
			}
			cursor++;
			acquired++;
			peakActiveSlots = Math.max(peakActiveSlots, cursor);
			return state;
		}

		private CarrierStats stats() {
			return new CarrierStats(allocated, acquired, reused, cursor, peakActiveSlots);
		}
	}
}
