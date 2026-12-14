package dev.dontlook.lamp.ui.core.headless;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiInspectorTest {
	@Test
	void flattensTreeAndReportsHitTargetAndMetrics() {
		WindowManager windows = new WindowManager();
		windows.setViewport(Rect.of(0, 0, 400, 300));
		Window window = new Window("window", "Window", 240, 180);
		Button button = window.add(new Button("apply", "Apply"));
		windows.add(window);
		windows.layout();
		windows.applyClip();

		UiInspector.Snapshot snapshot = new UiInspector().inspect(
			windows,
			button.bounds().x() + 2,
			button.bounds().y() + 2,
			new UiInspector.Metrics(12, 48, 7, 2, 3)
		);
		assertEquals("window", snapshot.hitWindowId());
		assertNotNull(snapshot.hitTarget());
		assertEquals("apply", snapshot.hitTarget().id());
		assertEquals(12, snapshot.metrics().drawCalls());
		assertTrue(snapshot.nodes().stream().anyMatch(node -> node.id().equals("window")));
		assertTrue(snapshot.nodes().stream().anyMatch(node -> node.id().equals("apply")));
	}
}
