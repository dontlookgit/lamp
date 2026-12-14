package dev.dontlook.lamp.world;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityGlowManagerTest {
	@AfterEach
	void reset() {
		EntityGlowManager.enabled(true);
		EntityGlowManager.clear();
	}

	@Test
	void targetRegistryBuildsThreeLayeredGlowBoxes() {
		EntityGlowManager.set(new EntityGlowManager.Target(
			7, 0, 0, 0, 1, 2, 1, 0xFF3366CC, true, 1.0f
		));
		WorldFrameSnapshot.Builder builder = new WorldFrameSnapshot.Builder();
		EntityGlowManager.extract(builder);
		WorldFrameSnapshot snapshot = builder.build();

		assertEquals(1, EntityGlowManager.targets().size());
		assertEquals(3, snapshot.boxes().size());
		assertTrue(snapshot.boxes().stream().allMatch(WorldFrameSnapshot.Box::filled));
		assertTrue(snapshot.boxes().stream().allMatch(WorldFrameSnapshot.Box::throughWalls));
	}

	@Test
	void disableClearsTargetsAndInvalidBoundsAreRejected() {
		EntityGlowManager.set(new EntityGlowManager.Target(
			1, 0, 0, 0, 1, 1, 1, 0xFFFFFFFF, false, 1.0f
		));
		EntityGlowManager.enabled(false);
		assertTrue(EntityGlowManager.targets().isEmpty());
		assertThrows(IllegalArgumentException.class,
			() -> new EntityGlowManager.Target(
				2, 2, 0, 0, 1, 1, 1, 0xFFFFFFFF, false, 1.0f
			));
	}
}
