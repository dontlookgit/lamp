package dev.dontlook.lamp.ui.screen;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.dontlook.lamp.LampClient;
import dev.dontlook.lamp.ui.core.accessibility.AccessibilityAnnouncement;
import dev.dontlook.lamp.ui.core.accessibility.AccessibilityUrgency;
import dev.dontlook.lamp.ui.core.binding.BindingRegistry;
import dev.dontlook.lamp.ui.core.binding.BoundValue;
import dev.dontlook.lamp.ui.core.config.ConfigStore;
import dev.dontlook.lamp.ui.core.config.UiConfig;
import dev.dontlook.lamp.ui.core.config.WindowState;
import dev.dontlook.lamp.ui.core.feedback.ToastQueue;
import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.icon.IconRegistry;
import dev.dontlook.lamp.ui.core.icon.IconView;
import dev.dontlook.lamp.ui.core.icon.LampIcons;
import dev.dontlook.lamp.ui.core.input.FocusStack;
import dev.dontlook.lamp.ui.core.input.HoverRouter;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.input.PreeditEvent;
import dev.dontlook.lamp.ui.core.input.UiInputRouter;
import dev.dontlook.lamp.ui.core.layout.Align;
import dev.dontlook.lamp.ui.core.render.SpriteRegion;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.theme.ThemeManager;
import dev.dontlook.lamp.ui.core.theme.Themes;
import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.CollapsibleSection;
import dev.dontlook.lamp.ui.core.widget.ColorPicker;
import dev.dontlook.lamp.ui.core.widget.Dropdown;
import dev.dontlook.lamp.ui.core.widget.HStack;
import dev.dontlook.lamp.ui.core.widget.KeybindPicker;
import dev.dontlook.lamp.ui.core.widget.Label;
import dev.dontlook.lamp.ui.core.widget.PopupPanel;
import dev.dontlook.lamp.ui.core.widget.SearchFilterBar;
import dev.dontlook.lamp.ui.core.widget.ScrollContainer;
import dev.dontlook.lamp.ui.core.widget.Slider;
import dev.dontlook.lamp.ui.core.widget.SpriteButton;
import dev.dontlook.lamp.ui.core.widget.TextInput;
import dev.dontlook.lamp.ui.core.widget.ToggleSwitch;
import dev.dontlook.lamp.ui.core.widget.VStack;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import dev.dontlook.lamp.ui.hud.PinnedHudState;
import dev.dontlook.lamp.ui.render.UiRenderer;
import dev.dontlook.lamp.ui.render.UiInspectorOverlay;
import dev.dontlook.lamp.ui.render.ToastOverlay;
import dev.dontlook.lamp.ui.render.WidgetTreeRenderer;
import dev.dontlook.lamp.world.EntityGlowManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/** Real ClickGUI backed by the pure-Java retained widget tree. */
public final class ClickGuiScreen extends Screen {
	private static final boolean SHOW_STATS = System.getenv("LAMP_STATS") != null;
	private static final int KEY_F3 = 292;
	private final ConfigStore configStore;
	private final Path configPath;
	private final WindowManager windows = new WindowManager();
	private final FocusStack focus = new FocusStack();
	private final ThemeManager themes = new ThemeManager();
	private final UiInputRouter router = new UiInputRouter(windows, focus);
	private final HoverRouter hover = new HoverRouter(windows);
	private final WidgetTreeRenderer renderer = new WidgetTreeRenderer();
	private final UiInspectorOverlay inspector = new UiInspectorOverlay();
	private final ToastOverlay toastOverlay = new ToastOverlay();
	private final ToastQueue toasts = new ToastQueue();
	private final BindingRegistry bindings = new BindingRegistry();
	private final IconRegistry icons = LampIcons.defaults();
	private final Consumer<AccessibilityAnnouncement> narratorBridge = this::narrate;

	private UiConfig startupConfig;
	private BoundValue<Boolean> glowBinding;
	private float userScale;
	private long lastFrameNanos;
	private boolean closing;
	private boolean accessibilityAttached;
	private boolean textInputActive;
	private boolean inspectorEnabled = System.getenv("LAMP_UI_INSPECTOR") != null;
	private double mouseScreenX;
	private double mouseScreenY;

	public ClickGuiScreen(UiConfig startupConfig, Path configPath, ConfigStore configStore) {
		super(Component.literal("Lamp ClickGUI"));
		this.startupConfig = startupConfig == null ? UiConfig.defaults() : startupConfig;
		this.configPath = configPath;
		this.configStore = configStore;
		this.userScale = scaleOverride(this.startupConfig.uiScale());
		this.themes.snapTo(Themes.byId(this.startupConfig.themeId()));
		this.lastFrameNanos = System.nanoTime();
	}

	@Override
	protected void init() {
		updateViewport();
		if (windows.windows().isEmpty()) {
			buildDemo();
			applyConfig(startupConfig);
		}
	}

	@Override
	public void tick() {
		long now = System.nanoTime();
		float delta = Math.clamp((now - lastFrameNanos) / 1_000_000_000.0f, 0.0f, 0.1f);
		lastFrameNanos = now;
		themes.update(delta);
		windows.update(delta);
		toasts.update(delta);
		syncTextInputFocus();
		PinnedHudState.update(windows, themes.tokens(), userScale);
	}

	@Override
	public void resize(int width, int height) {
		super.resize(width, height);
		updateViewport();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		UiRenderer.beginFrame();
		UiRenderer ui = new UiRenderer(graphics, userScale);
		if ("frosted_glass".equals(themes.theme().id())) {
			graphics.blurBeforeThisStratum();
		}
		ui.background(themes.tokens().background());
		windows.layout();
		windows.applyClip();
		renderer.render(ui, windows, themes.tokens());
		toastOverlay.render(ui, toasts, themes.tokens());
		if (inspectorEnabled) {
			inspector.render(ui, windows, themes.tokens(), toUi(mouseScreenX), toUi(mouseScreenY));
		}
		if (hover.hoveredWidget() != null && hover.hoveredWidget().tooltip() != null) {
			graphics.setTooltipForNextFrame(
				font,
				Component.literal(hover.hoveredWidget().tooltip()),
				(int) Math.round(mouseScreenX),
				(int) Math.round(mouseScreenY)
			);
		}
		if (SHOW_STATS) {
			ui.text(UiRenderer.frameStats().f3Line(), 8, ui.height() - 14, themes.tokens().textMuted());
		}
		graphics.requestCursor(cursor(hover.cursor()));
		UiRenderer.endFrame();
	}

	@Override
	public void mouseMoved(double mouseX, double mouseY) {
		mouseScreenX = mouseX;
		mouseScreenY = mouseY;
		hover.mouseMoved(toUi(mouseX), toUi(mouseY));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		mouseScreenX = event.x();
		mouseScreenY = event.y();
		if (toastOverlay.click(
			toasts,
			toUi(width),
			toUi(height),
			toUi(event.x()),
			toUi(event.y())
		)) {
			afterMouseAction();
			return true;
		}
		boolean handled = router.mousePressed(pointer(event));
		if (handled) {
			afterMouseAction();
		}
		return handled;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		mouseScreenX = event.x();
		mouseScreenY = event.y();
		boolean handled = router.mouseReleased(pointer(event));
		if (handled) {
			afterMouseAction();
		}
		return handled;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		mouseScreenX = event.x();
		mouseScreenY = event.y();
		return router.mouseDragged(pointer(event));
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		return router.scroll(new PointerEvent(
			toUi(mouseX), toUi(mouseY), PointerButton.LEFT, 0
		), (float) vertical);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == KEY_F3 && !event.repeat()) {
			inspectorEnabled = !inspectorEnabled;
			return true;
		}
		boolean handled = router.keyPressed(new KeyInput(
			event.key(), event.keycode(), event.modifiers(), event.repeat()
		));
		if (handled) {
			afterKeyboardAction();
		}
		return handled || super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		boolean handled = router.charTyped(event.codepoint());
		syncTextInputFocus();
		return handled || super.charTyped(event);
	}

	@Override
	public boolean preeditUpdated(net.minecraft.client.input.PreeditEvent event) {
		if (event == null) {
			return router.preeditChanged(new PreeditEvent("", 0, 0, 0))
				|| super.preeditUpdated(null);
		}

		int focusedBlock = Math.clamp(event.focusedBlock(), 0, event.blocks().size() - 1);
		int blockStart = 0;
		for (int i = 0; i < focusedBlock; i++) {
			blockStart += event.blocks().get(i).length();
		}
		int blockEnd = blockStart + event.blocks().get(focusedBlock).length();
		return router.preeditChanged(new PreeditEvent(
			event.fullText(),
			event.caretPosition(),
			blockStart,
			blockEnd
		)) || super.preeditUpdated(event);
	}

	@Override
	public void added() {
		super.added();
		if (!accessibilityAttached) {
			router.accessibility().addListener(narratorBridge);
			accessibilityAttached = true;
		}
	}

	@Override
	public void onClose() {
		saveConfig();
		super.onClose();
	}

	@Override
	public void removed() {
		if (!closing) {
			saveConfig();
		}
		if (textInputActive) {
			minecraft.textInputManager().onTextInputFocusChange(this, false);
			textInputActive = false;
		}
		if (accessibilityAttached) {
			router.accessibility().removeListener(narratorBridge);
			accessibilityAttached = false;
		}
		renderer.close();
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private void buildDemo() {
		windows.setViewport(new Rect(0.0f, 0.0f, width / userScale, height / userScale));

		float gap = 10.0f;
		Window general = new Window("lamp.general", "General", 340.0f, 380.0f);
		general.minSize(290.0f, 230.0f);
		general.setPosition(20.0f, 20.0f);
		general.onClose(() -> windows.remove(general));
		ScrollContainer generalScroll = general.add(new ScrollContainer("general.scroll"));
		VStack content = generalScroll.content(new VStack("general.content")
			.gap(gap)
			.padding(Insets.all(10.0f)));
		content.add(new Label("general.heading", "Widgets").fontSize(15.0f));
		content.add(new Label("general.hint", "Theme-aware retained controls").muted(true));

		ToggleSwitch enabled = content.add(new ToggleSwitch("general.enabled", "Master enabled", true));
		enabled.accessibleDescription("Enables Lamp UI effects");
		bindings.bind(enabled);

		Slider volume = content.add(new Slider("general.volume", "Volume", 0, 100, 1, 72));
		volume.accessibleDescription("Example numeric setting");
		bindings.bind(volume);

		TextInput search = content.add(new TextInput("general.search", "Lamp")
			.placeholder("Search settings")
			.maxLength(48));
		search.clipboard(new MinecraftClipboard());
		bindings.bind(search);

		Dropdown quality = content.add(new Dropdown("general.quality")
			.options(List.of("Performance", "Balanced", "Quality", "Cinematic"))
			.selected("Balanced")
			.manager(windows));
		bindings.bind(quality);

		ColorPicker accent = content.add(new ColorPicker("general.accent", 0xFF6C8CFF)
			.manager(windows));
		bindings.bind(accent);

		ToggleSwitch glow = content.add(new ToggleSwitch("general.glow", "Entity glow", true));
		glowBinding = bindings.bind(glow, EntityGlowManager::enabled);

		KeybindPicker keybind = content.add(new KeybindPicker(
			"general.keybind", "Toggle key",
			new KeybindPicker.Binding(KeybindPicker.Type.KEY, 344)
		));
		bindings.bind(keybind);

		SearchFilterBar filter = content.add(new SearchFilterBar("general.filter", "Filter settings"));
		filter.clipboard(new MinecraftClipboard());
		bindings.bind(filter);

		CollapsibleSection advanced = content.add(new CollapsibleSection("general.advanced", "Advanced", false));
		advanced.add(new Label("general.advanced.note", "Nested collapsible content").muted(true));
		advanced.add(new Button("general.advanced.action", "Nested action").onClick(() -> {
		}));

		HStack themeRow = content.add(new HStack("general.themes").gap(6.0f));
		themeRow.add(new Button("theme.midnight", "Midnight").onClick(
			() -> themes.setTheme(Themes.MIDNIGHT_DARK)
		));
		themeRow.add(new Button("theme.frosted", "Frosted").onClick(
			() -> themes.setTheme(Themes.FROSTED_GLASS)
		));
		themeRow.add(new Button("theme.light", "Light").onClick(
			() -> themes.setTheme(Themes.CLEAN_LIGHT)
		));

		Button reset = content.add(new Button("general.reset", "Reset configuration")
			.onClick(this::resetConfiguration));
		reset.minHeight(26.0f);
		content.add(new SpriteButton("general.png_button", "PNG sprite button",
			new SpriteSkin(
				"lamp:textures/gui/widgets.png",
				SpriteRegion.cell(96, 32, 32, 32, 0, 0),
				Insets.all(6.0f)
			)
		));
		windows.add(general);

		PopupPanel notes = new PopupPanel("lamp.notes", "Live state", 260.0f, 190.0f);
		notes.accessibleDescription("Draggable popup panel with persisted bounds");
		notes.setPosition(380.0f, 28.0f);
		notes.body().gap(gap).padding(Insets.all(10.0f));
		notes.onClose(() -> windows.remove(notes));
		notes.add(new Label("notes.title", "ClickGUI").fontSize(16.0f));
		HStack notesIconRow = notes.add(new HStack("notes.icon_row").gap(6.0f).crossAlign(Align.CENTER));
		notesIconRow.add(new IconView(
			"notes.icon",
			icons,
			LampIcons.CHECK,
			() -> themes.theme().id(),
			16.0f,
			16.0f
		));
		notesIconRow.add(new Label("notes.icon_label", "Sprite-sheet icon"));
		notes.add(new Label("notes.body", "Drag headers or edges to move and resize."));
		notes.add(new Label("notes.body2", "Values save automatically.").muted(true));
		if (width / userScale < 650.0f) {
			notes.visible(false);
		}
		windows.add(notes);
	}

	private void applyConfig(UiConfig config) {
		for (Window window : windows.windows()) {
			for (WindowState state : config.windows()) {
				if (!window.id().equals(state.id())) {
					continue;
				}
				window.setPinned(state.pinned());
				window.setCollapsed(state.collapsed());
				window.setFrame(new Rect(state.x(), state.y(), state.width(), state.height()));
				break;
			}
		}
		bindings.apply(config);
		if (glowBinding != null) {
			EntityGlowManager.enabled(glowBinding.get());
		}
		windows.layout();
	}

	private UiConfig captureConfig() {
		List<WindowState> windowStates = windows.windows().stream()
			.map(window -> new WindowState(
				window.id(), window.frame().x(), window.frame().y(),
				window.frame().width(), window.frame().height(),
				window.collapsed(), window.pinned()
			))
			.toList();
		return new UiConfig(
			UiConfig.CURRENT_SCHEMA,
			themes.theme().id(),
			userScale,
			windowStates,
			bindings.capture()
		);
	}

	private void saveConfig() {
		closing = true;
		try {
			configStore.save(configPath, captureConfig());
		} catch (IOException exception) {
			LampClient.LOGGER.warn("Failed to save Lamp UI config", exception);
		}
	}

	private void resetConfiguration() {
		UiConfig previous = captureConfig();
		UiConfig defaults = UiConfig.defaults();
		replaceConfiguration(defaults);
		toasts.show(new ToastQueue.Toast(
			"Configuration reset",
			"Window geometry and widget values returned to defaults.",
			5.0f,
			"Undo",
			() -> replaceConfiguration(previous)
		));
	}

	private void replaceConfiguration(UiConfig config) {
		for (Window window : List.copyOf(windows.windows())) {
			windows.remove(window);
		}
		bindings.clear();
		focus.clear();
		themes.snapTo(Themes.byId(config.themeId()));
		userScale = scaleOverride(config.uiScale());
		startupConfig = config;
		updateViewport();
		buildDemo();
		applyConfig(config);
	}

	private void updateViewport() {
		windows.setViewport(new Rect(0.0f, 0.0f, width / userScale, height / userScale));
	}

	private float toUi(double value) {
		return (float) value / userScale;
	}

	private PointerEvent pointer(MouseButtonEvent event) {
		return new PointerEvent(
			toUi(event.x()), toUi(event.y()),
			PointerButton.fromMc(event.button()), event.modifiers()
		);
	}

	@Override
	public void afterMouseAction() {
		super.afterMouseAction();
		syncTextInputFocus();
	}

	@Override
	public void afterKeyboardAction() {
		super.afterKeyboardAction();
		syncTextInputFocus();
	}

	private void syncTextInputFocus() {
		TextInput input = focus.current() instanceof TextInput focusedInput ? focusedInput : null;
		boolean shouldCapture = input != null && input.focused();
		if (shouldCapture != textInputActive) {
			minecraft.textInputManager().onTextInputFocusChange(this, shouldCapture);
			textInputActive = shouldCapture;
		}
		if (shouldCapture) {
			Rect bounds = input.bounds();
			minecraft.textInputManager().setTextInputArea(
				Math.max(0, Math.round(bounds.x() * userScale)),
				Math.max(0, Math.round(bounds.y() * userScale)),
				Math.max(1, Math.round(bounds.right() * userScale)),
				Math.max(1, Math.round(bounds.bottom() * userScale))
			);
		}
	}

	private void narrate(AccessibilityAnnouncement announcement) {
		if (minecraft == null || announcement == null || announcement.message().isBlank()) {
			return;
		}
		Component message = Component.literal(announcement.message());
		if (announcement.urgency() == AccessibilityUrgency.ASSERTIVE) {
			minecraft.getNarrator().saySystemNow(message);
		} else {
			minecraft.getNarrator().saySystemQueued(message);
		}
	}

	private final class MinecraftClipboard implements TextInput.Clipboard {
		@Override
		public String get() {
			return minecraft.keyboardHandler.getClipboard();
		}

		@Override
		public void set(String value) {
			minecraft.keyboardHandler.setClipboard(value == null ? "" : value);
		}
	}

	private static CursorType cursor(Window.Cursor cursor) {
		return switch (cursor) {
			case DEFAULT -> CursorType.DEFAULT;
			case POINTER -> CursorTypes.POINTING_HAND;
			case MOVE -> CursorTypes.RESIZE_ALL;
			case TEXT -> CursorTypes.IBEAM;
		};
	}

	private static float scaleOverride(float configured) {
		String value = System.getenv("LAMP_UI_SCALE");
		if (value == null || value.isBlank()) {
			return configured;
		}
		try {
			return Math.clamp(Float.parseFloat(value.trim()), 0.5f, 4.0f);
		} catch (NumberFormatException ignored) {
			return configured;
		}
	}

}
