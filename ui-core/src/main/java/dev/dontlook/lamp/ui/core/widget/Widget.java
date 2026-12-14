package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.accessibility.AccessibilityAnnouncement;
import dev.dontlook.lamp.ui.core.accessibility.AccessibilityNode;
import dev.dontlook.lamp.ui.core.accessibility.AccessibilityUrgency;
import dev.dontlook.lamp.ui.core.accessibility.AccessibleRole;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;

import java.util.function.Consumer;

/**
 * Base of the retained widget tree. Rendering lives in the Fabric module; this
 * class only owns geometry, identity and input hooks so it can be tested with
 * no Minecraft or GPU present.
 */
public abstract class Widget {
	private final String id;
	private Widget parent;

	protected Size measuredSize = Size.ZERO;
	protected Rect bounds = Rect.ZERO;
	protected Rect clippedBounds = Rect.ZERO;

	private boolean visible = true;
	private boolean enabled = true;
	private boolean overlapAllowed;
	private float grow;
	private float shrink;
	private String tooltip;
	private AccessibleRole accessibleRole;
	private String accessibleLabel;
	private String accessibleDescription;
	private Consumer<AccessibilityAnnouncement> accessibilitySink;

	protected Widget(String id) {
		if (id == null || id.isBlank()) {
			throw new IllegalArgumentException("Widget id must be non-empty");
		}
		this.id = id;
	}

	public final String id() {
		return id;
	}

	public final Widget parent() {
		return parent;
	}

	final void attach(Widget newParent) {
		if (parent != null && parent != newParent) {
			throw new IllegalStateException("Widget " + id + " already has a parent");
		}
		parent = newParent;
	}

	public final String type() {
		return getClass().getSimpleName();
	}

	public Rect bounds() {
		return bounds;
	}

	public Rect clippedBounds() {
		return clippedBounds;
	}

	public void setClippedBounds(Rect clippedBounds) {
		this.clippedBounds = clippedBounds == null ? Rect.ZERO : clippedBounds;
	}

	public Size measuredSize() {
		return measuredSize;
	}

	public boolean visible() {
		return visible;
	}

	public Widget visible(boolean value) {
		visible = value;
		return this;
	}

	public boolean enabled() {
		return enabled;
	}

	public Widget enabled(boolean value) {
		enabled = value;
		return this;
	}

	public float grow() {
		return grow;
	}

	public Widget grow(float value) {
		grow = Math.max(value, 0.0f);
		return this;
	}

	public float shrink() {
		return shrink;
	}

	public Widget shrink(float value) {
		shrink = Math.max(value, 0.0f);
		return this;
	}

	public String tooltip() {
		return tooltip;
	}

	public Widget tooltip(String value) {
		tooltip = value;
		return this;
	}

	public boolean overlapAllowed() {
		return overlapAllowed;
	}

	public Widget allowOverlap(boolean value) {
		overlapAllowed = value;
		return this;
	}

	/** Text exposed to the semantic tree (labels, buttons, inputs). */
	public String displayText() {
		return null;
	}

	public AccessibleRole accessibleRole() {
		if (accessibleRole != null) {
			return accessibleRole;
		}
		return switch (type()) {
			case "Window", "PopupPanel" -> AccessibleRole.WINDOW;
			case "Button", "SpriteButton", "CollapsibleSection" -> AccessibleRole.BUTTON;
			case "ToggleSwitch" -> AccessibleRole.TOGGLE_SWITCH;
			case "Slider" -> AccessibleRole.SLIDER;
			case "TextInput" -> AccessibleRole.TEXT_FIELD;
			case "Dropdown" -> AccessibleRole.COMBO_BOX;
			case "ColorPicker" -> AccessibleRole.COLOR_PICKER;
			case "KeybindPicker" -> AccessibleRole.KEY_BINDING;
			case "ScrollContainer" -> AccessibleRole.SCROLL_VIEW;
			case "IconView", "SpriteImage" -> AccessibleRole.IMAGE;
			case "VStack", "HStack", "Grid" -> AccessibleRole.GROUP;
			case "Label" -> AccessibleRole.LABEL;
			default -> AccessibleRole.WIDGET;
		};
	}

	public Widget accessibleRole(AccessibleRole value) {
		accessibleRole = value;
		return this;
	}

	public String accessibleLabel() {
		return accessibleLabel;
	}

	public Widget accessibleLabel(String value) {
		accessibleLabel = value == null || value.isBlank() ? null : value;
		return this;
	}

	public String accessibleDescription() {
		return accessibleDescription;
	}

	public Widget accessibleDescription(String value) {
		accessibleDescription = value == null || value.isBlank() ? null : value;
		return this;
	}

	public final String accessibleName() {
		if (accessibleLabel != null) {
			return accessibleLabel;
		}
		String displayed = displayText();
		return displayed == null || displayed.isBlank() ? id : displayed;
	}

	public final AccessibilityNode accessibilityNode() {
		return new AccessibilityNode(
			id,
			accessibleRole(),
			accessibleName(),
			accessibleDescription(),
			enabled,
			visible
		);
	}

	/** Replaced by FocusStack so transient widget announcements reach its bus. */
	public final void accessibilitySink(Consumer<AccessibilityAnnouncement> value) {
		accessibilitySink = value;
	}

	public final void announceAccessibility(String message) {
		announceAccessibility(message, AccessibilityUrgency.POLITE);
	}

	public final void announceAccessibility(String message, AccessibilityUrgency urgency) {
		if (accessibilitySink == null || message == null || message.isBlank()) {
			return;
		}
		accessibilitySink.accept(new AccessibilityAnnouncement(
			id,
			accessibleRole(),
			message,
			urgency
		));
	}

	public void applyClip(Rect clip) {
		clippedBounds = bounds.intersect(clip);
	}

	public abstract Size measure(Constraints constraints);

	public void arrange(Rect newBounds) {
		bounds = newBounds;
		clippedBounds = newBounds;
	}

	public boolean hitTest(float x, float y) {
		return visible && bounds.contains(x, y);
	}

	public Widget hitTestDeep(float x, float y) {
		return hitTest(x, y) ? this : null;
	}

	public boolean onPointerDown(PointerEvent event) {
		return false;
	}

	public boolean onPointerDrag(PointerEvent event) {
		return false;
	}

	public boolean onPointerUp(PointerEvent event) {
		return false;
	}

	/**
	 * Called by the input router before a second pointer-down when it matches a
	 * recent click. Returning {@code true} consumes the gesture and prevents the
	 * normal drag capture.
	 */
	public boolean onDoubleClick(PointerEvent event) {
		return false;
	}

	public boolean onScroll(float delta) {
		return false;
	}

	public boolean onKeyPressed(KeyInput event) {
		return false;
	}

	public boolean onCharTyped(char character) {
		return false;
	}

	/** Advances time-based visual state. Headless code calls this from its synthetic clock. */
	public void update(float deltaSeconds) {
	}

	protected final Size constrain(Constraints constraints, float width, float height) {
		measuredSize = constraints.constrain(new Size(width, height));
		return measuredSize;
	}
}
