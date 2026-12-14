package dev.dontlook.lamp.world;

/** Global quality policy for sphere and ring segment counts. */
public final class WorldTessellation {
	public enum Quality {
		LOW(0.5f),
		MEDIUM(1.0f),
		HIGH(2.0f);

		private final float multiplier;

		Quality(float multiplier) {
			this.multiplier = multiplier;
		}
	}

	private static volatile Quality quality = Quality.MEDIUM;

	private WorldTessellation() {
	}

	public static void quality(Quality value) {
		quality = value == null ? Quality.MEDIUM : value;
	}

	public static Quality quality() {
		return quality;
	}

	public static int segments(int baseSegments) {
		return Math.clamp(Math.round(baseSegments * quality.multiplier), 8, 256);
	}
}
