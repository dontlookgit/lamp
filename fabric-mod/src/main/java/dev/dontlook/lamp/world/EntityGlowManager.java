package dev.dontlook.lamp.world;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Thread-safe target registry for soft bounding-box glow fallback. */
public final class EntityGlowManager {
	public record Target(
		int entityId,
		float minX, float minY, float minZ,
		float maxX, float maxY, float maxZ,
		int color,
		boolean throughWalls,
		float intensity
	) {
		public Target {
			if (maxX < minX || maxY < minY || maxZ < minZ) {
				throw new IllegalArgumentException("Glow target max must be >= min");
			}
			intensity = Math.clamp(intensity, 0.0f, 1.0f);
		}
	}

	private static final Map<Integer, Target> TARGETS = new ConcurrentHashMap<>();
	private static final Set<Integer> MODEL_SILHOUETTES = ConcurrentHashMap.newKeySet();
	private static volatile boolean enabled = true;

	private EntityGlowManager() {
	}

	public static void enabled(boolean value) {
		enabled = value;
		if (!value) {
			TARGETS.clear();
		}
	}

	public static boolean enabled() {
		return enabled;
	}

	public static void set(Target target) {
		if (!enabled || target == null) {
			return;
		}
		TARGETS.put(target.entityId(), target);
	}

	public static void remove(int entityId) {
		TARGETS.remove(entityId);
	}

	public static void clear() {
		TARGETS.clear();
		MODEL_SILHOUETTES.clear();
	}

	public static Collection<Target> targets() {
		return List.copyOf(TARGETS.values());
	}

	public static void beginExtraction() {
		MODEL_SILHOUETTES.clear();
	}

	public static void markModelSilhouette(int entityId) {
		if (TARGETS.containsKey(entityId)) {
			MODEL_SILHOUETTES.add(entityId);
		}
	}

	public static boolean hasModelSilhouette(int entityId) {
		return MODEL_SILHOUETTES.contains(entityId);
	}

	public static Collection<Target> fallbackTargets() {
		List<Target> fallback = new java.util.ArrayList<>();
		for (Target target : TARGETS.values()) {
			if (!MODEL_SILHOUETTES.contains(target.entityId())) {
				fallback.add(target);
			}
		}
		return List.copyOf(fallback);
	}

	public static void extract(WorldFrameSnapshot.Builder builder) {
		if (!enabled) {
			return;
		}
		for (Target target : fallbackTargets()) {
			int baseAlpha = Math.round(0x70 * target.intensity());
			if (baseAlpha <= 0) {
				continue;
			}
			for (int layer = 0; layer < 3; layer++) {
				float expansion = 0.08f * (layer + 1);
				int alpha = Math.max(1, baseAlpha / (layer + 1));
				int color = withAlpha(target.color(), alpha);
				builder.box(new WorldFrameSnapshot.Box(
					target.minX() - expansion,
					target.minY() - expansion,
					target.minZ() - expansion,
					target.maxX() + expansion,
					target.maxY() + expansion,
					target.maxZ() + expansion,
					color,
					target.throughWalls(),
					true
				));
			}
		}
	}

	private static int withAlpha(int argb, int alpha) {
		return (Math.clamp(alpha, 0, 255) << 24) | (argb & 0x00FFFFFF);
	}
}
