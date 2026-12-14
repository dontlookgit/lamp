package dev.dontlook.lamp.ui.core.accessibility;

/** Immutable snapshot of a widget's accessible metadata. */
public record AccessibilityNode(
	String id,
	AccessibleRole role,
	String name,
	String description,
	boolean enabled,
	boolean visible
) {
	public AccessibilityNode {
		id = id == null ? "" : id;
		role = role == null ? AccessibleRole.WIDGET : role;
		name = name == null ? "" : name;
		description = description == null ? "" : description;
	}
}
