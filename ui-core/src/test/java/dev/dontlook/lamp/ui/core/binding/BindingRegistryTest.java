package dev.dontlook.lamp.ui.core.binding;

import dev.dontlook.lamp.ui.core.config.UiConfig;
import dev.dontlook.lamp.ui.core.config.WidgetValueState;
import dev.dontlook.lamp.ui.core.config.WidgetValueType;
import dev.dontlook.lamp.ui.core.widget.ColorPicker;
import dev.dontlook.lamp.ui.core.widget.Dropdown;
import dev.dontlook.lamp.ui.core.widget.KeybindPicker;
import dev.dontlook.lamp.ui.core.widget.Slider;
import dev.dontlook.lamp.ui.core.widget.TextInput;
import dev.dontlook.lamp.ui.core.widget.ToggleSwitch;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BindingRegistryTest {
	@Test
	void userChangesPropagateToastDirtinessAndCaptureTypedValues() {
		BindingRegistry registry = new BindingRegistry();
		ToggleSwitch toggle = new ToggleSwitch("enabled", "Enabled");
		Slider slider = new Slider("volume", "Volume", 0, 100, 1, 72);
		TextInput text = new TextInput("name", "Steve");
		AtomicInteger extraToggleCalls = new AtomicInteger();

		registry.bind(toggle, value -> extraToggleCalls.incrementAndGet());
		BoundValue<Float> sliderBinding = registry.bind(slider);
		registry.bind(text);
		List<BoundValue<?>> dirty = new ArrayList<>();
		registry.onDirty(dirty::add);

		toggle.toggle();
		sliderBinding.set(40.0f);
		text.text("Alex");

		assertTrue(toggle.value());
		assertEquals(1, extraToggleCalls.get());
		assertEquals(2L, registry.revision());
		assertEquals(2, dirty.size());

		text.onFocusGained();
		text.onKeyPressed(new dev.dontlook.lamp.ui.core.input.KeyInput(
			dev.dontlook.lamp.ui.core.input.KeyInput.KEY_END, 0, 0, false
		));
		text.onCharTyped('!');
		assertEquals(3L, registry.revision());

		List<WidgetValueState> captured = registry.capture();
		assertEquals(WidgetValueType.BOOLEAN, captured.get(0).type());
		assertTrue(captured.get(0).booleanValue(false));
		assertEquals(40.0f, captured.get(1).numberValue(0), 0.001f);
		assertEquals("Alex!", captured.get(2).stringValue());
	}

	@Test
	void configRestorationDoesNotFireWidgetCallbacksOrDirtyListeners() {
		BindingRegistry registry = new BindingRegistry();
		ToggleSwitch toggle = new ToggleSwitch("enabled", "Enabled");
		Slider slider = new Slider("volume", "Volume", 0, 100, 5, 50);
		AtomicInteger callbacks = new AtomicInteger();
		registry.bind(toggle, value -> callbacks.incrementAndGet());
		registry.bind(slider, value -> callbacks.incrementAndGet());
		AtomicInteger dirty = new AtomicInteger();
		registry.onDirty(value -> dirty.incrementAndGet());

		UiConfig config = UiConfig.defaults().withWidgetValues(List.of(
			WidgetValueState.bool("enabled", true),
			WidgetValueState.number("volume", 85.0f)
		));
		registry.apply(config);

		assertTrue(toggle.value());
		assertEquals(85.0f, slider.value(), 0.001f);
		assertEquals(0, callbacks.get());
		assertEquals(0, dirty.get());
		assertEquals(0L, registry.revision());
	}

	@Test
	void wrongTypesAndMalformedValuesAreIgnoredSafely() {
		BindingRegistry registry = new BindingRegistry();
		Slider slider = new Slider("volume", "Volume", 0, 100, 1, 50);
		ToggleSwitch toggle = new ToggleSwitch("enabled", "Enabled", true);
		BoundValue<Float> binding = registry.bind(slider);
		BoundValue<Boolean> toggleBinding = registry.bind(toggle);

		assertFalse(binding.apply(WidgetValueState.string("volume", "high")));
		assertFalse(binding.apply(new WidgetValueState(
			"volume", WidgetValueType.NUMBER, "NaN"
		)));
		assertFalse(toggleBinding.apply(WidgetValueState.string("enabled", "yes")));
		assertEquals(50.0f, slider.value(), 0.001f);
		assertTrue(toggle.value());
	}

	@Test
	void applicationWritesTrackWidgetCoercionInsteadOfStaleRequestedValues() {
		BindingRegistry registry = new BindingRegistry();
		Slider slider = new Slider("volume", "Volume", 0, 100, 5, 50);
		TextInput text = new TextInput("name", "old").maxLength(4);
		Dropdown dropdown = new Dropdown("mode")
			.options(List.of("Fast", "Quality"))
			.selected("Fast");
		BoundValue<Float> sliderBinding = registry.bind(slider);
		BoundValue<String> textBinding = registry.bind(text);
		BoundValue<String> dropdownBinding = registry.bind(dropdown);

		sliderBinding.set(42.0f);
		textBinding.set("too long");
		dropdownBinding.set("Missing");

		assertEquals(40.0f, slider.value(), 0.001f);
		assertEquals(40.0f, sliderBinding.get(), 0.001f);
		assertEquals("too ", text.value());
		assertEquals("too ", textBinding.get());
		assertEquals("Fast", dropdownBinding.get());
		assertEquals(2L, registry.revision());
	}

	@Test
	void readsAndCapturesDirectProgrammaticWidgetChangesWithoutSpuriousDirtyEvents() {
		BindingRegistry registry = new BindingRegistry();
		Slider slider = new Slider("volume", "Volume", 0, 100, 1, 50);
		BoundValue<Float> binding = registry.bind(slider);

		slider.value(20.0f);
		assertEquals(20.0f, binding.get(), 0.001f);
		assertEquals(20.0f, binding.capture().numberValue(0), 0.001f);
		assertEquals(0L, registry.revision());

		binding.set(20.0f);
		assertEquals(0L, registry.revision());
	}

	@Test
	void supportsStringColorDropdownAndKeybindCodecs() {
		BindingRegistry registry = new BindingRegistry();
		TextInput text = new TextInput("query", "old");
		ColorPicker color = new ColorPicker("accent", 0xFF3366CC);
		Dropdown dropdown = new Dropdown("mode").options(List.of("Fast", "Quality")).selected("Fast");
		KeybindPicker keybind = new KeybindPicker(
			"key", "Toggle", new KeybindPicker.Binding(KeybindPicker.Type.KEY, 67)
		);
		registry.bind(text);
		registry.bind(color);
		registry.bind(dropdown);
		registry.bind(keybind);

		registry.apply(UiConfig.defaults().withWidgetValues(List.of(
			WidgetValueState.string("query", "new"),
			WidgetValueState.string("accent", "80FF33CC"),
			WidgetValueState.string("mode", "Quality"),
			WidgetValueState.string("key", "MOUSE:1")
		)));

		assertEquals("new", text.value());
		assertEquals(0x80FF33CC, color.color());
		assertEquals("Quality", dropdown.selectedValue());
		assertEquals("Right Mouse", keybind.binding().displayName());
		assertEquals(4, registry.capture().size());
	}

	@Test
	void duplicateIdsAndDisposalAreSafe() {
		BindingRegistry registry = new BindingRegistry();
		ToggleSwitch toggle = new ToggleSwitch("same", "A");
		registry.bind(toggle);
		assertThrows(IllegalArgumentException.class,
			() -> registry.bind(new ToggleSwitch("same", "B")));

		registry.clear();
		assertFalse(registry.hasBindings());
		toggle.toggle();
		assertEquals(0L, registry.revision());
	}
}
