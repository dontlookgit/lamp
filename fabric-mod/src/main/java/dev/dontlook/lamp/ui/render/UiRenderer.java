package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.core.ColorUtil;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.render.NineSliceLayout;
import dev.dontlook.lamp.ui.core.render.SpriteRegion;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.text.MsdfFont;
import dev.dontlook.lamp.ui.core.text.TextAlign;
import dev.dontlook.lamp.ui.core.text.TextMetrics;
import dev.dontlook.lamp.ui.core.theme.ThemeTokens;
import dev.dontlook.lamp.ui.core.widget.Slider;
import dev.dontlook.lamp.ui.core.widget.ToggleSwitch;
import dev.dontlook.lamp.ui.render.text.MsdfTextState;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Minimal frame facade for the S1 spike: tracks a nested clip stack and
 * submits SDF rectangles. The full widget-oriented renderer grows from here.
 */
public final class UiRenderer {
	private GuiTarget target;
	private CapturingGuiTarget capture;
	private final float scale;
	private final Deque<ClipFrame> clips = new ArrayDeque<>();
	private ScreenRectangle clip;
	private RoundedClip roundedClip;
	private MsdfTextState textBatch;
	private static final FrameStats FRAME_STATS = new FrameStats();
	private static final Matrix3x2f IDENTITY = new Matrix3x2f();

	private record ClipFrame(ScreenRectangle scissor, RoundedClip roundedClip) {
	}

	public UiRenderer(GuiGraphicsExtractor graphics) {
		this(graphics, 1.0f);
	}

	public UiRenderer(GuiGraphicsExtractor graphics, float userScale) {
		this(new GraphicsGuiTarget(graphics), userScale);
	}

	UiRenderer(GuiTarget target, float userScale) {
		this.target = target;
		this.scale = Math.clamp(userScale, 0.5f, 4.0f);
	}

	/** Starts a new GUI extraction frame and advances the carrier generation. */
	public static void beginFrame() {
		RenderStatePools.beginFrame();
		FRAME_STATS.begin();
	}

	public static RenderStatePools.Stats poolStats() {
		return RenderStatePools.stats();
	}

	public static FrameStats.Snapshot frameStats() {
		return FRAME_STATS.snapshot();
	}

	public static void endFrame() {
		FRAME_STATS.end();
	}

	/**
	 * Whether windows may be drawn through {@link WindowSurface}s right now:
	 * not already capturing, no transform and no enclosing clip.
	 */
	public boolean surfacesSupported() {
		return target != capture && clip == null && roundedClip == null && IDENTITY.equals(target.pose());
	}

	/** True when {@code surface} holds this window's drawing for these inputs. */
	public boolean surfaceMatches(WindowSurface surface, long revision, ThemeTokens tokens) {
		return surface.matches(
			revision, tokens, scale, target.windowGuiScale(), target.guiWidth(), target.guiHeight()
		);
	}

	/** Composites {@code surface} without redrawing anything. */
	public void compositeSurface(WindowSurface surface) {
		endTextBatch();
		if (!surface.empty()) {
			target.addWindowSurface(surface);
		}
	}

	/** Starts recording a window's drawing for {@link #endSurface}. */
	public void beginSurface() {
		endTextBatch();
		if (capture == null) {
			capture = new CapturingGuiTarget();
		}
		capture.begin(target);
		target = capture;
	}

	/** Hash of what was recorded since {@link #beginSurface()}, or 0 if uncacheable. */
	public long surfaceCaptureHash() {
		endTextBatch();
		return capture.cacheable() ? StateStreamHash.of(capture.states()) : 0L;
	}

	/** Drops the recording and composites the surface as it was. */
	public void discardSurface(WindowSurface surface) {
		endTextBatch();
		target = capture.delegate();
		capture.clear();
		compositeSurface(surface);
	}

	/**
	 * Ends a recording. A recording of Lamp states only becomes the surface's
	 * new drawing; anything else is submitted directly, in order, as usual.
	 */
	public void endSurface(WindowSurface surface, long revision, ThemeTokens tokens, boolean hash) {
		endTextBatch();
		target = capture.delegate();
		if (!capture.cacheable()) {
			surface.invalidate();
			capture.replay();
			return;
		}
		surface.store(
			revision, tokens, scale, target.windowGuiScale(), target.guiWidth(), target.guiHeight(),
			capture.states(), hash
		);
		capture.clear();
		compositeSurface(surface);
	}

	public float scale() {
		return scale;
	}

	public GuiGraphicsExtractor graphics() {
		return target.graphics();
	}

	public int width() {
		return Math.max(1, Math.round(target.guiWidth() / scale));
	}

	public int height() {
		return Math.max(1, Math.round(target.guiHeight() / scale));
	}

	public void background(int argb) {
		endTextBatch();
		target.fill(0, 0, target.guiWidth(), target.guiHeight(), argb);
	}

	/** Draws one pixel region from a PNG-backed GUI sprite sheet. */
	public void sprite(
		Identifier texture, SpriteRegion region,
		float x, float y, float width, float height
	) {
		endTextBatch();
		if (clip != null && (clip.width() <= 0 || clip.height() <= 0)
			|| width <= 0.0f || height <= 0.0f) {
			return;
		}
		target.blit(
			texture,
			Math.round(x * scale), Math.round(y * scale),
			Math.round((x + width) * scale), Math.round((y + height) * scale),
			region.u0(), region.u1(), region.v0(), region.v1()
		);
		FRAME_STATS.addRect(1);
	}

	public void sprite(SpriteSkin skin, float x, float y, float width, float height) {
		endTextBatch();
		if (clip != null && (clip.width() <= 0 || clip.height() <= 0)
			|| width <= 0.0f || height <= 0.0f) {
			return;
		}
		target.blitSkin(
			skin,
			Math.round(x * scale), Math.round(y * scale),
			Math.round((x + width) * scale), Math.round((y + height) * scale),
			skin.region().u0(), skin.region().u1(), skin.region().v0(), skin.region().v1()
		);
		FRAME_STATS.addRect(1);
	}

	/** Stretches one sprite-sheet region while preserving its sliced corners and edges. */
	public void nineSlice(
		Identifier texture, SpriteRegion region, Insets slices,
		float x, float y, float width, float height
	) {
		endTextBatch();
		for (NineSliceLayout.Segment segment : NineSliceLayout.compute(region, slices, width, height)) {
			float u0 = segment.sourceX() / region.sheetWidth();
			float v0 = segment.sourceY() / region.sheetHeight();
			float u1 = (segment.sourceX() + segment.sourceWidth()) / region.sheetWidth();
			float v1 = (segment.sourceY() + segment.sourceHeight()) / region.sheetHeight();
			target.blit(
				texture,
				Math.round((x + segment.targetX()) * scale),
				Math.round((y + segment.targetY()) * scale),
				Math.round((x + segment.targetX() + segment.targetWidth()) * scale),
				Math.round((y + segment.targetY() + segment.targetHeight()) * scale),
				u0, u1, v0, v1
			);
			FRAME_STATS.addRect(1);
		}
	}

	public void nineSlice(SpriteSkin skin, float x, float y, float width, float height) {
		endTextBatch();
		if (!skin.nineSlice()) {
			sprite(skin, x, y, width, height);
			return;
		}
		for (NineSliceLayout.Segment segment : skin.integerSnap()
			? NineSliceLayout.computeDevice(
				skin.region(), skin.slices(), width, height, scale
			)
			: NineSliceLayout.compute(skin.region(), skin.slices(), width, height)) {
			int x0;
			int y0;
			int x1;
			int y1;
			if (skin.integerSnap()) {
				x0 = Math.round(x * scale) + Math.round(segment.targetX());
				y0 = Math.round(y * scale) + Math.round(segment.targetY());
				x1 = x0 + Math.round(segment.targetWidth());
				y1 = y0 + Math.round(segment.targetHeight());
			} else {
				x0 = Math.round((x + segment.targetX()) * scale);
				y0 = Math.round((y + segment.targetY()) * scale);
				x1 = Math.round((x + segment.targetX() + segment.targetWidth()) * scale);
				y1 = Math.round((y + segment.targetY() + segment.targetHeight()) * scale);
			}
			float u0 = segment.sourceX() / skin.region().sheetWidth();
			float u1 = (segment.sourceX() + segment.sourceWidth()) / skin.region().sheetWidth();
			float v0 = segment.sourceY() / skin.region().sheetHeight();
			float v1 = (segment.sourceY() + segment.sourceHeight()) / skin.region().sheetHeight();
			target.blitSkin(skin, x0, y0, x1, y1, u0, u1, v0, v1);
			FRAME_STATS.addRect(1);
		}
	}

	public void pushClip(int x0, int y0, int x1, int y1) {
		endTextBatch();
		ScreenRectangle next = scissor(x0, y0, x1, y1);
		clips.push(new ClipFrame(next, roundedClip));
		clip = next;
		FRAME_STATS.scissorSwitch();
		target.enableScissor(next.left(), next.top(), next.right(), next.bottom());
	}

	public void pushClip(float x0, float y0, float x1, float y1) {
		pushClip(Math.round(x0), Math.round(y0), Math.round(x1), Math.round(y1));
	}

	public void pushRoundedClip(
		float x0, float y0, float x1, float y1,
		float maskX, float maskY, float maskWidth, float maskHeight,
		float radius
	) {
		endTextBatch();
		ScreenRectangle next = scissor(Math.round(x0), Math.round(y0), Math.round(x1), Math.round(y1));
		RoundedClip candidate = new RoundedClip(
			maskX * scale, maskY * scale, maskWidth * scale, maskHeight * scale, radius * scale
		);
		RoundedClip effective = roundedClip == null ? candidate : intersect(roundedClip, candidate);
		clips.push(new ClipFrame(next, effective));
		clip = next;
		roundedClip = effective;
		FRAME_STATS.scissorSwitch();
		target.enableScissor(next.left(), next.top(), next.right(), next.bottom());
	}

	public void pushRoundedClip(
		float x0, float y0, float x1, float y1,
		float radius
	) {
		pushRoundedClip(x0, y0, x1, y1, x0, y0, x1 - x0, y1 - y0, radius);
	}

	public void popClip() {
		endTextBatch();
		if (clips.isEmpty()) {
			return;
		}
		ClipFrame frame = clips.pop();
		clip = clips.peek() == null ? null : clips.peek().scissor();
		roundedClip = clips.peek() == null ? null : clips.peek().roundedClip();
		FRAME_STATS.scissorSwitch();
		if (clip == null) {
			target.disableScissor();
		} else {
			target.enableScissor(clip.left(), clip.top(), clip.right(), clip.bottom());
		}
	}

	private ScreenRectangle scissor(int x0, int y0, int x1, int y1) {
		int left = Math.max(Math.round(x0 * scale), 0);
		int top = Math.max(Math.round(y0 * scale), 0);
		int right = Math.min(Math.round(x1 * scale), target.guiWidth());
		int bottom = Math.min(Math.round(y1 * scale), target.guiHeight());
		ScreenRectangle next = new ScreenRectangle(
			left, top,
			Math.max(right - left, 0),
			Math.max(bottom - top, 0)
		);
		if (clip == null) {
			return next;
		}
		// intersection() returns null for disjoint rectangles; keep an empty scissor
		// so nested draws are skipped instead of throwing.
		ScreenRectangle intersection = next.intersection(clip);
		return intersection == null ? new ScreenRectangle(left, top, 0, 0) : intersection;
	}

	private static RoundedClip intersect(RoundedClip parent, RoundedClip child) {
		float left = Math.max(parent.x(), child.x());
		float top = Math.max(parent.y(), child.y());
		float right = Math.min(parent.x() + parent.width(), child.x() + child.width());
		float bottom = Math.min(parent.y() + parent.height(), child.y() + child.height());
		if (right <= left || bottom <= top) {
			return new RoundedClip(left, top, 0.0f, 0.0f, 0.0f);
		}
		float radius = Math.max(parent.radius(), child.radius());
		return new RoundedClip(left, top, right - left, bottom - top, radius);
	}

	public void rect(
		float x, float y, float width, float height,
		float radius,
		int fillTop, int fillBottom,
		float borderWidth, int borderColor,
		float shadowBlur, float shadowOffsetY, int shadowColor
	) {
		rect(x, y, width, height,
			radius, radius, radius, radius,
			fillTop, fillBottom, borderWidth, borderColor,
			shadowBlur, 0.0f, shadowOffsetY, shadowColor);
	}

	public void rect(
		float x, float y, float width, float height,
		float radiusTopLeft, float radiusTopRight,
		float radiusBottomRight, float radiusBottomLeft,
		int fillTop, int fillBottom,
		float borderWidth, int borderColor,
		float shadowBlur, float shadowOffsetX, float shadowOffsetY, int shadowColor
	) {
		endTextBatch();
		if (clip != null && (clip.width() <= 0 || clip.height() <= 0)) {
			return;
		}

		SdfRectState state = RenderStatePools.acquireSdf().reset(
			target.sdfPipeline(),
			target.pose(),
			clip,
			x * scale, y * scale, width * scale, height * scale,
			radiusTopLeft * scale, radiusTopRight * scale, radiusBottomRight * scale, radiusBottomLeft * scale,
			fillTop, fillBottom,
			borderWidth * scale, borderColor,
			shadowBlur * scale, shadowOffsetX * scale, shadowOffsetY * scale, shadowColor,
			roundedClip
		);

		target.addGuiElement(state);
		int quads = 1;
		if (shadowBlur > 0.0f && (shadowColor >>> 24) != 0) {
			quads++;
		}
		if (borderWidth > 0.0f && (borderColor >>> 24) != 0) {
			quads++;
		}
		FRAME_STATS.addRect(quads);
	}

	public void text(String value, int x, int y, int argb) {
		endTextBatch();
		target.vanillaText(value, Math.round(x * scale), Math.round(y * scale), argb);
	}

	public void textMsdf(String value, float x, float y, float size, int argb) {
		textMsdf(value, x, y, size, argb, 0.0f, 0, TextAlign.LEFT, false);
	}

	public void textMsdf(String value, float x, float y, float size, int argb,
						 float maxWidth, int maxLines, TextAlign align, boolean ellipsis) {
		submitMsdf(value, x, y, size, argb, maxWidth, maxLines, align, ellipsis);
	}

	public void textMsdfWithShadow(
		String value, float x, float y, float size, int argb,
		int shadowColor, float shadowOffsetX, float shadowOffsetY
	) {
		textMsdfWithShadow(
			value, x, y, size, argb,
			0.0f, 1, TextAlign.LEFT, false,
			shadowColor, shadowOffsetX, shadowOffsetY
		);
	}

	public void textMsdfWithShadow(
		String value, float x, float y, float size, int argb,
		float maxWidth, int maxLines, TextAlign align, boolean ellipsis,
		int shadowColor, float shadowOffsetX, float shadowOffsetY
	) {
		submitMsdf(
			value, x + shadowOffsetX, y + shadowOffsetY, size, shadowColor,
			maxWidth, maxLines, align, ellipsis
		);
		submitMsdf(
			value, x, y, size, argb,
			maxWidth, maxLines, align, ellipsis
		);
	}

	private void submitMsdf(
		String value, float x, float y, float size, int argb,
		float maxWidth, int maxLines, TextAlign align, boolean ellipsis
	) {
		MsdfFont font = target.font();
		if (font == null) {
			text(value, Math.round(x), Math.round(y), argb);
			return;
		}
		if (clip != null && (clip.width() <= 0 || clip.height() <= 0)) {
			return;
		}

		TextAlign alignment = align == null ? TextAlign.LEFT : align;
		TextRunCache.Run run = TextRunCache.get(font, value, size, maxWidth, maxLines, alignment, ellipsis);
		if (!run.msdfRenderable() && roundedClip == null) {
			text(value, Math.round(x), Math.round(y), argb);
			return;
		}
		var layout = run.layout();
		if (layout.quads().isEmpty()) {
			return;
		}

		float pixelScale = target.windowGuiScale() * scale;
		float pixelRange = font.distanceRange() * (size / font.atlas().size()) * pixelScale;
		float width = maxWidth > 0.0f ? Math.max(maxWidth, layout.width()) : layout.width();

		var pipeline = target.textPipeline();
		var texture = target.fontTexture();
		if (textBatch == null || !textBatch.canAppend(
			pipeline, texture, target.pose(), clip, argb, scale, roundedClip
		)) {
			textBatch = RenderStatePools.acquireText().reset(
				pipeline,
				texture,
				target.pose(),
				clip,
				x, y, width, layout.height(),
				argb, pixelRange, scale, layout.quads(), roundedClip
			);
			target.addGuiElement(textBatch);
			FRAME_STATS.addTextState();
		} else {
			textBatch.append(x, y, width, layout.height(), pixelRange, layout.quads());
		}
		FRAME_STATS.addTextQuads(layout.quads().size());
	}

	private void endTextBatch() {
		textBatch = null;
	}

	/** Draws an animated toggle using colours from the current theme tokens. */
	public void toggleSwitch(ToggleSwitch toggle, ThemeTokens tokens) {
		if (!toggle.visible() || toggle.bounds().isEmpty()) {
			return;
		}

		Rect track = toggle.trackBounds();
		Rect knob = toggle.knobBounds();
		float progress = toggle.knobProgress();

		int inactiveTrack = ColorUtil.lerpArgb(tokens.surfaceAlt(), tokens.elevated(), 0.35f);
		int activeTrack = tokens.accent();
		int trackTop = ColorUtil.lerpArgb(inactiveTrack, activeTrack, progress);
		int trackBottom = ColorUtil.lerpArgb(
			ColorUtil.lerpArgb(inactiveTrack, tokens.background(), 0.12f),
			ColorUtil.lerpArgb(activeTrack, tokens.background(), 0.18f),
			progress
		);
		int trackBorder = toggle.focused()
			? tokens.accent()
			: ColorUtil.lerpArgb(tokens.border(), tokens.accent(), progress);
		int shadow = ColorUtil.withAlpha(tokens.shadow(), toggle.hovered() || toggle.focused() ? 0x68 : 0x38);

		rect(track.x(), track.y(), track.width(), track.height(), track.height() * 0.5f,
			trackTop, trackBottom, tokens.borderWidth(), trackBorder,
			toggle.hovered() ? 8.0f : 4.0f, 1.0f, shadow);

		int knobColor = ColorUtil.lerpArgb(tokens.textPrimary(), 0xFFFFFFFF, progress);
		int knobBorder = ColorUtil.lerpArgb(tokens.border(), 0x40FFFFFF, progress);
		if (!toggle.enabled()) {
			knobColor = ColorUtil.withAlpha(knobColor, 0x80);
			knobBorder = ColorUtil.withAlpha(knobBorder, 0x60);
		}
		rect(knob.x(), knob.y(), knob.width(), knob.height(), knob.height() * 0.5f,
			knobColor, knobColor, Math.max(0.5f, tokens.borderWidth()), knobBorder,
			0.0f, 0.0f, 0);

		String label = toggle.text();
		if (label.isEmpty()) {
			return;
		}
		int labelColor = toggle.enabled() ? tokens.textPrimary() : tokens.textMuted();
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(toggle.fontSize());
		float labelY = toggle.bounds().y() + (toggle.bounds().height() - lineHeight) * 0.5f;
		textMsdf(label, toggle.bounds().x(), labelY, toggle.fontSize(), labelColor);
	}

	/** Draws a horizontal value slider with inline numeric value/edit state. */
	public void slider(Slider slider, ThemeTokens tokens) {
		if (!slider.visible() || slider.bounds().isEmpty()) {
			return;
		}

		Rect bounds = slider.bounds();
		Rect track = slider.trackBounds();
		Rect fill = slider.fillBounds();
		Rect knob = slider.knobBounds();
		float lineHeight = TextMetrics.APPROXIMATE.lineHeight(slider.fontSize());
		int labelColor = slider.enabled() ? tokens.textPrimary() : tokens.textMuted();
		int valueColor = slider.enabled() ? tokens.accent() : tokens.textMuted();
		float valueWidth = Math.min(108.0f, bounds.width() * 0.48f);
		float valueX = bounds.right() - valueWidth;

		if (slider.editing()) {
			int editFill = ColorUtil.withAlpha(tokens.elevated(), 0xF0);
			int editBorder = slider.enabled() ? tokens.accent() : tokens.border();
			rect(valueX - 5.0f, bounds.y() - 2.0f, valueWidth + 5.0f, lineHeight + 4.0f,
				tokens.radiusSmall(), editFill, editFill, tokens.borderWidth(), editBorder,
				4.0f, 1.0f, ColorUtil.withAlpha(tokens.shadow(), 0x48));
		}

		textMsdf(
			slider.text(), bounds.x(), bounds.y(), slider.fontSize(), labelColor,
			Math.max(0.0f, valueX - bounds.x() - 8.0f), 1, TextAlign.LEFT, true
		);

		String valueText = slider.editing()
			? slider.editText() + "|"
			: slider.formattedValue();
		textMsdf(
			valueText, valueX, bounds.y(), slider.fontSize(),
			slider.editing() ? tokens.textPrimary() : valueColor,
			valueWidth, 1, TextAlign.RIGHT, true
		);

		int inactiveTop = ColorUtil.lerpArgb(tokens.surfaceAlt(), tokens.elevated(), 0.45f);
		int inactiveBottom = ColorUtil.lerpArgb(inactiveTop, tokens.background(), 0.16f);
		int trackBorder = slider.editing() || slider.focused() ? tokens.accent() : tokens.border();
		int trackShadow = ColorUtil.withAlpha(
			tokens.shadow(),
			slider.hovered() || slider.dragging() ? 0x60 : 0x30
		);
		rect(track.x(), track.y(), track.width(), track.height(), track.height() * 0.5f,
			inactiveTop, inactiveBottom, tokens.borderWidth(), trackBorder,
			slider.hovered() || slider.dragging() ? 7.0f : 3.0f, 1.0f, trackShadow);

		if (fill.width() > 0.0f) {
			int fillTop = slider.enabled()
				? ColorUtil.lerpArgb(tokens.accent(), 0xFFFFFFFF, 0.12f)
				: ColorUtil.withAlpha(tokens.accent(), 0x72);
			int fillBottom = slider.enabled()
				? tokens.accent()
				: ColorUtil.withAlpha(tokens.accent(), 0x72);
			rect(fill.x(), fill.y(), fill.width(), fill.height(), fill.height() * 0.5f,
				fillTop, fillBottom, 0.0f, 0, 0.0f, 0.0f, 0);
		}

		int knobFill = slider.enabled() ? 0xFFFFFFFF : ColorUtil.withAlpha(tokens.textMuted(), 0xB0);
		int knobBorder = slider.enabled() ? tokens.accent() : tokens.border();
		rect(knob.x(), knob.y(), knob.width(), knob.height(), knob.height() * 0.5f,
			knobFill, knobFill, Math.max(1.0f, tokens.borderWidth()), knobBorder,
			slider.dragging() ? 8.0f : 4.0f, 1.0f,
			ColorUtil.withAlpha(tokens.shadow(), slider.dragging() ? 0x78 : 0x48));
	}
}
