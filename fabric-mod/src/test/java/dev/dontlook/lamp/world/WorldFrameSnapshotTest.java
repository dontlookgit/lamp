package dev.dontlook.lamp.world;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldFrameSnapshotTest {
	@Test
	void builderDefensivelyCopiesPrimitivesAndFiltersByDistance() {
		WorldFrameSnapshot.Camera camera = new WorldFrameSnapshot.Camera(0, 0, 0, 0, 0, 70);
		List<WorldFrameSnapshot.Line> lines = new ArrayList<>();
		lines.add(new WorldFrameSnapshot.Line(0, 0, 0, 1, 0, 0, 0xFFFFFFFF, false));
		lines.add(new WorldFrameSnapshot.Line(100, 0, 100, 101, 0, 100, 0xFFFF0000, true));
		WorldFrameSnapshot snapshot = new WorldFrameSnapshot(
			1L, camera, lines,
			List.of(new WorldFrameSnapshot.Box(0, 0, 0, 1, 2, 1, 0xFF00FF00, false, true)),
			List.of(new WorldFrameSnapshot.Ring(3, 0, 0, 1, 32, 0xFF00FFFF, false)),
			0xFF123456
		);
		lines.clear();

		assertEquals(2, snapshot.lines().size());
		WorldFrameSnapshot visible = snapshot.visibleWithin(10.0f);
		assertEquals(1, visible.lines().size());
		assertEquals(1, visible.boxes().size());
		assertEquals(1, visible.rings().size());
		assertThrows(UnsupportedOperationException.class,
			() -> visible.lines().add(snapshot.lines().getFirst()));
	}

	@Test
	void boxDistanceUsesClosestPointAndInvalidBoundsAreRejected() {
		WorldFrameSnapshot.Box box =
			new WorldFrameSnapshot.Box(5, 0, 0, 10, 2, 2, 0xFFFFFFFF, false, false);
		WorldFrameSnapshot.Camera camera =
			new WorldFrameSnapshot.Camera(0, 1, 1, 0, 0, 70);
		assertEquals(5.0f, box.distanceTo(camera), 0.001f);
		assertThrows(IllegalArgumentException.class,
			() -> new WorldFrameSnapshot.Box(2, 0, 0, 1, 1, 1, 0, false, false));
	}

	@Test
	void ringSegmentCountIsClampedAndEmptySnapshotIsStable() {
		WorldFrameSnapshot.Ring ring =
			new WorldFrameSnapshot.Ring(0, 0, 0, 2.0f, 1, 0xFFFFFFFF, false);
		assertEquals(8, ring.segments());
		WorldFrameSnapshot empty = WorldFrameSnapshot.empty(5L);
		assertEquals(5L, empty.frame());
		assertTrue(empty.lines().isEmpty());
		assertTrue(empty.boxes().isEmpty());
		assertTrue(empty.rings().isEmpty());
	}

	@Test
	void tenThousandLineSnapshotCanBeFilteredDeterministically() {
		WorldFrameSnapshot.Builder builder = new WorldFrameSnapshot.Builder()
			.frame(10L)
			.camera(new WorldFrameSnapshot.Camera(0, 0, 0, 0, 0, 70));
		for (int i = 0; i < 10_000; i++) {
			float distance = i % 1000;
			builder.line(new WorldFrameSnapshot.Line(
				distance, 0, 0, distance + 1, 0, 0, 0xFFFFFFFF, false
			));
		}
		WorldFrameSnapshot filtered = builder.build().visibleWithin(99.0f);
		assertEquals(1000, filtered.lines().size());
		assertTrue(filtered.lines().stream().allMatch(line -> line.distanceTo(filtered.camera()) <= 99.0f));
	}

	@Test
	void sphereExpandsToThreeOrthogonalGreatCircles() {
		WorldFrameSnapshot snapshot = new WorldFrameSnapshot.Builder()
			.sphere(1, 2, 3, 4, 32, 0xFF00FF00, true)
			.build();
		assertEquals(3, snapshot.rings().size());
		assertEquals(WorldFrameSnapshot.Axis.XZ, snapshot.rings().get(0).axis());
		assertEquals(WorldFrameSnapshot.Axis.XY, snapshot.rings().get(1).axis());
		assertEquals(WorldFrameSnapshot.Axis.YZ, snapshot.rings().get(2).axis());
	}

	@Test
	void tessellationQualityScalesSphereSegmentsWithinSafetyBounds() {
		try {
			WorldTessellation.quality(WorldTessellation.Quality.LOW);
			assertEquals(16, WorldTessellation.segments(32));
			WorldTessellation.quality(WorldTessellation.Quality.HIGH);
			assertEquals(64, WorldTessellation.segments(32));
			assertEquals(8, WorldTessellation.segments(1));
			assertEquals(256, WorldTessellation.segments(1000));
		} finally {
			WorldTessellation.quality(WorldTessellation.Quality.MEDIUM);
		}
	}
}
