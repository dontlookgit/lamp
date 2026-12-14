import dev.dontlook.lamp.world.LampWorldRenderer;
import dev.dontlook.lamp.world.WorldFrameSnapshot;

public final class WorldExample {
	public static void initialize() {
		LampWorldRenderer.addExtractor(builder -> builder
			.line(new WorldFrameSnapshot.Line(
				0, 64, 0, 8, 64, 0, 0xCC6C8CFF, false
			))
			.box(new WorldFrameSnapshot.Box(
				-1, 64, -1, 1, 66, 1, 0x6648D6C0, false, true
			))
			.ring(new WorldFrameSnapshot.Ring(
				0, 64, 0, 3, 64, 0xCC48D6C0, true
			))
		);
	}
}
