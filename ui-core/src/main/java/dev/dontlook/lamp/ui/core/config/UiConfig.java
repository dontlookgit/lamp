package dev.dontlook.lamp.ui.core.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Versioned on-disk UI configuration. */
public record UiConfig(
	int schemaVersion,
	String themeId,
	float uiScale,
	List<WindowState> windows,
	List<WidgetValueState> widgetValues
) {
	public static final int CURRENT_SCHEMA = 2;

	public UiConfig {
		if (schemaVersion <= 0) {
			schemaVersion = CURRENT_SCHEMA;
		} else if (schemaVersion < CURRENT_SCHEMA) {
			schemaVersion = CURRENT_SCHEMA;
		}
		if (themeId == null || themeId.isBlank()) {
			themeId = "midnight_dark";
		}
		uiScale = Math.clamp(uiScale, 0.5f, 4.0f);
		windows = windows == null ? List.of() : List.copyOf(new ArrayList<>(windows));
		Map<String, WidgetValueState> uniqueValues = new LinkedHashMap<>();
		if (widgetValues != null) {
			for (WidgetValueState value : widgetValues) {
				if (value != null) {
					uniqueValues.put(value.id(), value);
				}
			}
		}
		widgetValues = List.copyOf(uniqueValues.values());
	}

	/** Source-compatible constructor for schema 1 callers. */
	public UiConfig(int schemaVersion, String themeId, float uiScale, List<WindowState> windows) {
		this(schemaVersion, themeId, uiScale, windows, List.of());
	}

	public static UiConfig defaults() {
		return new UiConfig(CURRENT_SCHEMA, "midnight_dark", 1.0f, List.of(), List.of());
	}

	public UiConfig withTheme(String id) {
		return new UiConfig(CURRENT_SCHEMA, id, uiScale, windows, widgetValues);
	}

	public UiConfig withUiScale(float scale) {
		return new UiConfig(CURRENT_SCHEMA, themeId, scale, windows, widgetValues);
	}

	public UiConfig withWindows(List<WindowState> states) {
		return new UiConfig(CURRENT_SCHEMA, themeId, uiScale, states, widgetValues);
	}

	public UiConfig withWidgetValues(List<WidgetValueState> values) {
		return new UiConfig(CURRENT_SCHEMA, themeId, uiScale, windows, values);
	}

	public UiConfig withWidgetValue(WidgetValueState value) {
		List<WidgetValueState> updated = new ArrayList<>();
		for (WidgetValueState existing : widgetValues) {
			if (!existing.id().equals(value.id())) {
				updated.add(existing);
			}
		}
		updated.add(value);
		return withWidgetValues(updated);
	}

	public Optional<WidgetValueState> widgetValue(String id) {
		for (WidgetValueState value : widgetValues) {
			if (value.id().equals(id)) {
				return Optional.of(value);
			}
		}
		return Optional.empty();
	}
}
