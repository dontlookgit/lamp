package dev.dontlook.lamp.world;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Immutable camera-relative data handed from extraction to world submission. */
public record WorldFrameSnapshot(
	long frame,
	Camera camera,
	List<Line> lines,
	List<Box> boxes,
	List<Ring> rings,
	int throughWallColor
) {
	public WorldFrameSnapshot {
		camera = camera == null ? Camera.ORIGIN : camera;
		lines = lines == null ? List.of() : List.copyOf(lines);
		boxes = boxes == null ? List.of() : List.copyOf(boxes);
		rings = rings == null ? List.of() : List.copyOf(rings);
	}

	public static WorldFrameSnapshot empty(long frame) {
		return new WorldFrameSnapshot(frame, Camera.ORIGIN, List.of(), List.of(), List.of(), 0);
	}

	public record Camera(float x, float y, float z, float yaw, float pitch, float fov) {
		public static final Camera ORIGIN = new Camera(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 70.0f);

		public float distanceTo(float px, float py, float pz) {
			float dx = px - x;
			float dy = py - y;
			float dz = pz - z;
			return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
		}
	}

	public sealed interface Primitive permits Line, Box, Ring {
		int color();

		boolean throughWalls();

		float distanceTo(WorldFrameSnapshot.Camera camera);
	}

	public record Line(
		float x1, float y1, float z1,
		float x2, float y2, float z2,
		int color, boolean throughWalls
	) implements Primitive {
		@Override
		public float distanceTo(Camera camera) {
			return Math.min(camera.distanceTo(x1, y1, z1), camera.distanceTo(x2, y2, z2));
		}
	}

	public record Box(
		float minX, float minY, float minZ,
		float maxX, float maxY, float maxZ,
		int color, boolean throughWalls, boolean filled
	) implements Primitive {
		public Box {
			if (maxX < minX || maxY < minY || maxZ < minZ) {
				throw new IllegalArgumentException("Box max must be >= min on every axis");
			}
		}

		@Override
		public float distanceTo(Camera camera) {
			float x = Math.clamp(camera.x(), minX, maxX);
			float y = Math.clamp(camera.y(), minY, maxY);
			float z = Math.clamp(camera.z(), minZ, maxZ);
			return camera.distanceTo(x, y, z);
		}
	}

	public record Ring(
		float centreX, float centreY, float centreZ,
		float radius, int segments, Axis axis, int color, boolean throughWalls
	) implements Primitive {
		public Ring(
			float centreX, float centreY, float centreZ,
			float radius, int segments, int color, boolean throughWalls
		) {
			this(centreX, centreY, centreZ, radius, segments, Axis.XZ, color, throughWalls);
		}

		public Ring {
			radius = Math.max(radius, 0.0f);
			segments = Math.clamp(segments, 8, 256);
			axis = axis == null ? Axis.XZ : axis;
		}

		@Override
		public float distanceTo(Camera camera) {
			return camera.distanceTo(centreX, centreY, centreZ);
		}
	}

	public enum Axis {
		XY,
		XZ,
		YZ
	}

	public WorldFrameSnapshot visibleWithin(float maxDistance) {
		List<Line> visibleLines = new ArrayList<>();
		List<Box> visibleBoxes = new ArrayList<>();
		List<Ring> visibleRings = new ArrayList<>();
		for (Line line : lines) {
			if (line.distanceTo(camera) <= maxDistance) {
				visibleLines.add(line);
			}
		}
		for (Box box : boxes) {
			if (box.distanceTo(camera) <= maxDistance) {
				visibleBoxes.add(box);
			}
		}
		for (Ring ring : rings) {
			if (ring.distanceTo(camera) <= maxDistance) {
				visibleRings.add(ring);
			}
		}
		return new WorldFrameSnapshot(frame, camera, visibleLines, visibleBoxes, visibleRings, throughWallColor);
	}

	public WorldFrameSnapshot filter(Predicate<Primitive> predicate) {
		List<Line> filteredLines = new ArrayList<>();
		List<Box> filteredBoxes = new ArrayList<>();
		List<Ring> filteredRings = new ArrayList<>();
		for (Line line : lines) {
			if (predicate.test(line)) {
				filteredLines.add(line);
			}
		}
		for (Box box : boxes) {
			if (predicate.test(box)) {
				filteredBoxes.add(box);
			}
		}
		for (Ring ring : rings) {
			if (predicate.test(ring)) {
				filteredRings.add(ring);
			}
		}
		return new WorldFrameSnapshot(
			frame, camera, filteredLines, filteredBoxes, filteredRings, throughWallColor
		);
	}

	public static final class Builder {
		private long frame;
		private Camera camera = Camera.ORIGIN;
		private final List<Line> lines = new ArrayList<>();
		private final List<Box> boxes = new ArrayList<>();
		private final List<Ring> rings = new ArrayList<>();
		private int throughWallColor;

		public Builder frame(long value) {
			frame = value;
			return this;
		}

		public Builder clear() {
			frame = 0L;
			camera = Camera.ORIGIN;
			lines.clear();
			boxes.clear();
			rings.clear();
			throughWallColor = 0;
			return this;
		}

		public Builder camera(Camera value) {
			camera = value == null ? Camera.ORIGIN : value;
			return this;
		}

		public Builder line(Line line) {
			if (line != null) {
				lines.add(line);
			}
			return this;
		}

		public Builder box(Box box) {
			if (box != null) {
				boxes.add(box);
			}
			return this;
		}

		public Builder ring(Ring ring) {
			if (ring != null) {
				rings.add(ring);
			}
			return this;
		}

		public Builder sphere(
			float centreX, float centreY, float centreZ,
			float radius, int segments, int color, boolean throughWalls
		) {
			float clampedRadius = Math.max(radius, 0.0f);
			int clampedSegments = WorldTessellation.segments(segments);
			rings.add(new Ring(
				centreX, centreY, centreZ, clampedRadius,
				clampedSegments, Axis.XZ, color, throughWalls
			));
			rings.add(new Ring(
				centreX, centreY, centreZ, clampedRadius,
				clampedSegments, Axis.XY, color, throughWalls
			));
			rings.add(new Ring(
				centreX, centreY, centreZ, clampedRadius,
				clampedSegments, Axis.YZ, color, throughWalls
			));
			return this;
		}

		public Builder throughWallColor(int color) {
			throughWallColor = color;
			return this;
		}

		public WorldFrameSnapshot build() {
			return new WorldFrameSnapshot(frame, camera, lines, boxes, rings, throughWallColor);
		}
	}
}
