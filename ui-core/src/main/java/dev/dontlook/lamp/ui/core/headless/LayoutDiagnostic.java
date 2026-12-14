package dev.dontlook.lamp.ui.core.headless;

/** One actionable layout/contrast finding. */
public record LayoutDiagnostic(Severity severity, String rule, String widgetId, String message) {
	public enum Severity {
		ERROR,
		WARNING
	}

	public static LayoutDiagnostic error(String rule, String widgetId, String message) {
		return new LayoutDiagnostic(Severity.ERROR, rule, widgetId, message);
	}

	public static LayoutDiagnostic warning(String rule, String widgetId, String message) {
		return new LayoutDiagnostic(Severity.WARNING, rule, widgetId, message);
	}
}
