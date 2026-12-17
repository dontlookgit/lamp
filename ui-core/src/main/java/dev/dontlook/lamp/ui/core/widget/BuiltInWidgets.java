package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.icon.IconView;

import java.util.Set;

/** Widget classes known to invalidate on every visual change (see {@link Widget#renderCacheSafe()}). */
final class BuiltInWidgets {
	private static final Set<Class<?>> CLASSES = Set.of(
		Window.class, PopupPanel.class,
		VStack.class, HStack.class, Grid.class, ScrollContainer.class, SearchFilterBar.class, Spacer.class,
		Label.class, Button.class, SpriteButton.class, ToggleSwitch.class, Slider.class, TextInput.class,
		Dropdown.class, Dropdown.Popup.class, ColorPicker.class, ColorPicker.Popup.class,
		KeybindPicker.class, CollapsibleSection.class, SpriteImage.class, IconView.class
	);

	private BuiltInWidgets() {
	}

	static boolean contains(Class<?> type) {
		return CLASSES.contains(type);
	}
}
