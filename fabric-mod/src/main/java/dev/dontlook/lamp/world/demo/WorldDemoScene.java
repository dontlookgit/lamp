package dev.dontlook.lamp.world.demo;

import dev.dontlook.lamp.world.WorldFrameSnapshot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Builds the sample geometry shown by {@link WorldDemoScreen}. */
public final class WorldDemoScene {
	private WorldDemoScene() {
	}

	public static List<WorldFrameSnapshot.Box> boxes() {
		return List.of(
			new WorldFrameSnapshot.Box(-3.5f, 0.0f, -3.0f, -1.5f, 2.0f, -1.0f, 0xFF6C8CFF, false, true),
			new WorldFrameSnapshot.Box(1.5f, 0.0f, -4.5f, 3.2f, 1.4f, -2.8f, 0xFF48D6C0, false, false),
			new WorldFrameSnapshot.Box(-0.5f, 0.0f, 2.0f, 1.0f, 3.0f, 3.5f, 0xFFFFB454, true, false)
		);
	}

	public static List<WorldFrameSnapshot.Ring> rings() {
		return List.of(
			new WorldFrameSnapshot.Ring(0.0f, 0.1f, 0.0f, 2.8f, 64, 0xFF6C8CFF, false),
			new WorldFrameSnapshot.Ring(0.0f, 0.1f, 0.0f, 1.7f, 48,
				WorldFrameSnapshot.Axis.XY, 0xFF48D6C0, false)
		);
	}

	public static List<WorldFrameSnapshot.Line> tracers(boolean throughWalls) {
		int color = throughWalls ? 0xFF77D9FF : 0xFFB8C2D8;
		return List.of(
			new WorldFrameSnapshot.Line(-4.5f, 0.0f, 5.0f, -2.5f, 1.1f, -2.0f,
				color, throughWalls),
			new WorldFrameSnapshot.Line(-4.5f, 0.0f, 5.0f, 2.4f, 0.8f, -3.6f,
				0xFF48D6C0, throughWalls),
			new WorldFrameSnapshot.Line(-4.5f, 0.0f, 5.0f, 0.2f, 1.4f, 2.8f,
				0xFFFFB454, throughWalls)
		);
	}

	public static List<WorldFrameSnapshot.Line> boxEdges(WorldFrameSnapshot.Box box) {
		List<WorldFrameSnapshot.Line> lines = new ArrayList<>();
		float[] xs = {box.minX(), box.maxX()};
		float[] ys = {Math.max(box.minY(), 0.01f), box.maxY()};
		float[] zs = {box.minZ(), box.maxZ()};
		for (int x = 0; x < 2; x++) {
			for (int y = 0; y < 2; y++) {
				lines.add(new WorldFrameSnapshot.Line(
					xs[x], ys[y], zs[0], xs[x], ys[y], zs[1],
					box.color(), box.throughWalls()
				));
			}
		}
		for (int x = 0; x < 2; x++) {
			for (int z = 0; z < 2; z++) {
				lines.add(new WorldFrameSnapshot.Line(
					xs[x], ys[0], zs[z], xs[x], ys[1], zs[z],
					box.color(), box.throughWalls()
				));
			}
		}
		for (int y = 0; y < 2; y++) {
			for (int z = 0; z < 2; z++) {
				lines.add(new WorldFrameSnapshot.Line(
					xs[0], ys[y], zs[z], xs[1], ys[y], zs[z],
					box.color(), box.throughWalls()
				));
			}
		}
		lines.sort(Comparator.comparingDouble(
			line -> Math.min(line.z1(), line.z2())
		));
		return lines;
	}
}
