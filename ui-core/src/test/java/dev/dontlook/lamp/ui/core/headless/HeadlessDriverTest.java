package dev.dontlook.lamp.ui.core.headless;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.Label;
import dev.dontlook.lamp.ui.core.widget.Window;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeadlessDriverTest {
	@Test
	void clickWindowDragThemeAndJson() {
		HeadlessDriver driver = new HeadlessDriver(600.0f, 400.0f);
		Window window = new Window("main", "Main", 260.0f, 180.0f);
		window.setPosition(20.0f, 20.0f);

		AtomicInteger clicks = new AtomicInteger();
		Button button = window.add(new Button("apply", "Apply").onClick(clicks::incrementAndGet));
		window.add(new Label("hint", "Hello"));

		driver.addWindow(window);
		driver.refresh();

		assertTrue(driver.errors().isEmpty(), () -> driver.errors().toString());

		Rect buttonBounds = button.bounds();
		driver.click(buttonBounds.x() + 4.0f, buttonBounds.y() + 4.0f);
		assertEquals(1, clicks.get());

		driver.drag(30.0f, 30.0f, 130.0f, 130.0f, 4);
		assertEquals(120.0f, window.frame().x(), 0.001f);
		assertEquals(120.0f, window.frame().y(), 0.001f);

		driver.setTheme("clean_light").advanceTime(500.0f);
		assertEquals("clean_light", driver.themes().theme().id());
		assertEquals(0.5f, driver.timeSeconds(), 0.001f);

		driver.resizeViewport(320.0f, 240.0f);
		assertEquals(60.0f, window.frame().x(), 0.001f);
		assertEquals(60.0f, window.frame().y(), 0.001f);

		String json = driver.treeJson();
		assertTrue(json.contains("\"main\""));
		assertTrue(json.contains("\"apply\""));
		assertTrue(json.contains("\"clean_light\""));
		assertTrue(json.contains("\"bounds\""));
	}

	@Test
	void scrollRoutesToFocusedWindowContent() {
		HeadlessDriver driver = new HeadlessDriver(400.0f, 300.0f);
		Window window = new Window("scrollwin", "Scroll", 240.0f, 180.0f);
		window.setPosition(20.0f, 20.0f);

		dev.dontlook.lamp.ui.core.widget.ScrollContainer scroll =
			window.add(new dev.dontlook.lamp.ui.core.widget.ScrollContainer("list"));
		dev.dontlook.lamp.ui.core.widget.VStack list = scroll.content(
			new dev.dontlook.lamp.ui.core.widget.VStack("items")
		);
		for (int i = 0; i < 20; i++) {
			list.add(new Label("row" + i, "Row " + i));
		}

		driver.addWindow(window);
		driver.refresh();
		driver.moveMouse(100.0f, 100.0f);
		driver.scroll(3.0f);

		assertTrue(scroll.scroll() > 0.0f);
	}
}
