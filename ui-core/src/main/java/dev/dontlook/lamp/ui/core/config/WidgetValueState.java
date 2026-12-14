package dev.dontlook.lamp.ui.core.config;

/**
 * Typed persisted value for one widget. Numbers are stored as strings so a
 * config round-trip does not lose precision or depend on JSON parser defaults.
 */
public record WidgetValueState(String id, WidgetValueType type, String value) {
	public WidgetValueState {
		if (id == null || id.isBlank()) {
			throw new IllegalArgumentException("Widget value id must be non-empty");
		}
		type = type == null ? WidgetValueType.STRING : type;
		value = value == null ? "" : value;
	}

	public static WidgetValueState bool(String id, boolean value) {
		return new WidgetValueState(id, WidgetValueType.BOOLEAN, Boolean.toString(value));
	}

	public static WidgetValueState number(String id, float value) {
		return new WidgetValueState(id, WidgetValueType.NUMBER, Float.toString(value));
	}

	public static WidgetValueState string(String id, String value) {
		return new WidgetValueState(id, WidgetValueType.STRING, value);
	}

	public boolean booleanValue(boolean fallback) {
		if (type != WidgetValueType.BOOLEAN) {
			return fallback;
		}
		return switch (value.toLowerCase(java.util.Locale.ROOT)) {
			case "true" -> true;
			case "false" -> false;
			default -> fallback;
		};
	}

	public float numberValue(float fallback) {
		if (type != WidgetValueType.NUMBER) {
			return fallback;
		}
		try {
			float parsed = Float.parseFloat(value);
			return Float.isFinite(parsed) ? parsed : fallback;
		} catch (NumberFormatException ignored) {
			return fallback;
		}
	}

	public String stringValue() {
		return value;
	}
}
