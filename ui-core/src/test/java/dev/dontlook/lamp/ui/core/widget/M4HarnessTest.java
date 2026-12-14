package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.headless.HeadlessDriver;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class M4HarnessTest {
	@Test
	void everyWidgetIsUsableAndAuditIsCleanAcrossViewportsAndThemes() {
		float[] widths = {1200.0f, 960.0f, 800.0f};
		float[] heights = {800.0f, 640.0f, 600.0f};
		for (int i = 0; i < widths.length; i++) {
			verifyScenario(widths[i], heights[i]);
		}
	}

	private void verifyScenario(float viewportWidth, float viewportHeight) {
		HeadlessDriver driver = new HeadlessDriver(viewportWidth, viewportHeight);
		Window window = new Window("widgets", "All widgets", 700.0f, 560.0f);
		window.setPosition(20.0f, 20.0f);
		ScrollContainer scroll = window.add(new ScrollContainer("widgets.scroll"));
		VStack content = scroll.content(new VStack("widgets.content").gap(8.0f));

		AtomicInteger buttonClicks = new AtomicInteger();
		Button button = content.add(new Button("widgets.button", "Button")
			.onClick(buttonClicks::incrementAndGet));
		ToggleSwitch toggle = content.add(new ToggleSwitch("widgets.toggle", "Toggle"));
		Slider slider = content.add(new Slider("widgets.slider", "Slider", 0, 100, 5, 50));
		TextInput input = content.add(new TextInput("widgets.text", "abc"));
		Dropdown dropdown = content.add(new Dropdown("widgets.dropdown")
			.options(List.of("One", "Two", "Three")).selected("One"));
		ColorPicker color = content.add(new ColorPicker("widgets.color", 0xFF3366CC));
		KeybindPicker keybind = content.add(new KeybindPicker("widgets.keybind", "Bind"));
		SearchFilterBar search = content.add(new SearchFilterBar("widgets.search", "Filter"));
		CollapsibleSection section = content.add(
			new CollapsibleSection("widgets.section", "Advanced", false)
		);
		section.add(new Label("widgets.section.label", "Nested"));

		dropdown.manager(driver.windows());
		color.manager(driver.windows());
		driver.addWindow(window);
		driver.refresh();

		click(driver, button);
		click(driver, toggle);
		assertTrue(toggle.value());
		Rect sliderBounds = slider.bounds();
		driver.drag(sliderBounds.x() + sliderBounds.width() * 0.2f, sliderBounds.y() + 5.0f,
			sliderBounds.right() + 50.0f, sliderBounds.y() + 5.0f, 3);
		assertEquals(100.0f, slider.value(), 0.001f);

		click(driver, input);
		driver.pressKey(KeyInput.KEY_END, 0).typeText("Z");
		assertEquals("abcZ", input.text());

		click(driver, dropdown);
		assertTrue(dropdown.open());
		dropdown.close();
		click(driver, color);
		assertTrue(color.open());
		color.close();

		click(driver, keybind);
		driver.pressKey(KeyInput.KEY_C, 0);
		assertEquals("C", keybind.binding().displayName());

		click(driver, search.input());
		driver.typeText("pl");
		assertEquals("pl", search.text());
		click(driver, section);
		assertTrue(section.expanded());

		driver.setTheme("clean_light").advanceTime(400.0f);
		driver.setTheme("frosted_glass").advanceTime(400.0f);
		assertTrue(driver.errors().isEmpty(), () -> driver.errors().toString());
		assertEquals(1, buttonClicks.get());
		assertFalse(driver.treeJson().isBlank());
	}

	private static void click(HeadlessDriver driver, Widget widget) {
		Rect bounds = widget.bounds();
		driver.click(bounds.x() + Math.min(4.0f, bounds.width() * 0.5f),
			bounds.y() + Math.min(4.0f, bounds.height() * 0.5f));
	}
}
