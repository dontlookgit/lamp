package dev.dontlook.lamp.ui.core.accessibility;

import java.util.Objects;

/**
 * A platform-neutral narration message. Fabric adapters can mirror the queue
 * into Minecraft's narrator without making {@code ui-core} depend on it.
 */
public record AccessibilityAnnouncement(
	String widgetId,
	AccessibleRole role,
	String message,
	AccessibilityUrgency urgency
) {
	public AccessibilityAnnouncement {
		widgetId = widgetId == null ? "" : widgetId;
		role = role == null ? AccessibleRole.WIDGET : role;
		message = Objects.requireNonNull(message, "message");
		urgency = urgency == null ? AccessibilityUrgency.POLITE : urgency;
	}
}
