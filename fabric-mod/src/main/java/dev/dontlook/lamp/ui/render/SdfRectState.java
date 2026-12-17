package dev.dontlook.lamp.ui.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;

/**
 * A single rounded rectangle submitted into the GUI render state.
 *
 * <p>Emits up to two quads (soft shadow, then fill) using the shared
 * {@link LampPipelines#SDF_RECT_FORMAT}. The fragment shader evaluates a
 * signed distance field, so the geometry stays a cheap quad at any radius.</p>
 *
 * <p>Instances are reused by {@link RenderStatePools} and reset in place each
 * frame, avoiding one carrier allocation per rectangle.</p>
 */
public final class SdfRectState implements GuiElementRenderState {
	private static final int MODE_FILL = 0;
	private static final int MODE_SHADOW = 1;

	private final Matrix3x2f pose = new Matrix3x2f();
	private final Vector2f transformed = new Vector2f();
	private GuiPipeline pipeline;
	private ScreenRectangle scissor;
	private ScreenRectangle bounds = new ScreenRectangle(0, 0, 0, 0);

	private float x;
	private float y;
	private float width;
	private float height;

	private float radiusTopLeft;
	private float radiusTopRight;
	private float radiusBottomRight;
	private float radiusBottomLeft;

	private int fillTop;
	private int fillBottom;
	private float borderWidth;
	private int borderColor;

	private float shadowBlur;
	private float shadowOffsetX;
	private float shadowOffsetY;
	private int shadowColor;
	private RoundedClip roundedClip;

	public SdfRectState() {
	}

	public SdfRectState(
		GuiPipeline pipeline,
		Matrix3x2fc pose,
		ScreenRectangle scissor,
		float x,
		float y,
		float width,
		float height,
		float radiusTopLeft,
		float radiusTopRight,
		float radiusBottomRight,
		float radiusBottomLeft,
		int fillTop,
		int fillBottom,
		float borderWidth,
		int borderColor,
		float shadowBlur,
		float shadowOffsetX,
		float shadowOffsetY,
		int shadowColor
	) {
		reset(
			pipeline, pose, scissor,
			x, y, width, height,
			radiusTopLeft, radiusTopRight, radiusBottomRight, radiusBottomLeft,
			fillTop, fillBottom, borderWidth, borderColor,
			shadowBlur, shadowOffsetX, shadowOffsetY, shadowColor
		);
	}

	public SdfRectState reset(
		GuiPipeline pipeline,
		Matrix3x2fc pose,
		ScreenRectangle scissor,
		float x,
		float y,
		float width,
		float height,
		float radiusTopLeft,
		float radiusTopRight,
		float radiusBottomRight,
		float radiusBottomLeft,
		int fillTop,
		int fillBottom,
		float borderWidth,
		int borderColor,
		float shadowBlur,
		float shadowOffsetX,
		float shadowOffsetY,
		int shadowColor
	) {
		return reset(
			pipeline, pose, scissor,
			x, y, width, height,
			radiusTopLeft, radiusTopRight, radiusBottomRight, radiusBottomLeft,
			fillTop, fillBottom, borderWidth, borderColor,
			shadowBlur, shadowOffsetX, shadowOffsetY, shadowColor,
			null
		);
	}

	public SdfRectState reset(
		GuiPipeline pipeline,
		Matrix3x2fc pose,
		ScreenRectangle scissor,
		float x,
		float y,
		float width,
		float height,
		float radiusTopLeft,
		float radiusTopRight,
		float radiusBottomRight,
		float radiusBottomLeft,
		int fillTop,
		int fillBottom,
		float borderWidth,
		int borderColor,
		float shadowBlur,
		float shadowOffsetX,
		float shadowOffsetY,
		int shadowColor,
		RoundedClip roundedClip
	) {
		this.pipeline = pipeline;
		this.pose.set(pose);
		this.scissor = scissor;
		this.x = x;
		this.y = y;
		this.width = Math.max(width, 0.0f);
		this.height = Math.max(height, 0.0f);
		this.radiusTopLeft = radiusTopLeft;
		this.radiusTopRight = radiusTopRight;
		this.radiusBottomRight = radiusBottomRight;
		this.radiusBottomLeft = radiusBottomLeft;
		this.fillTop = fillTop;
		this.fillBottom = fillBottom;
		this.borderWidth = Math.max(borderWidth, 0.0f);
		this.borderColor = borderColor;
		this.shadowBlur = Math.max(shadowBlur, 0.0f);
		this.shadowOffsetX = shadowOffsetX;
		this.shadowOffsetY = shadowOffsetY;
		this.shadowColor = shadowColor;
		this.roundedClip = roundedClip != null && roundedClip.active() ? roundedClip : null;

		float shadowLeft = this.x - this.shadowBlur + Math.min(this.shadowOffsetX, 0.0f);
		float shadowTop = this.y - this.shadowBlur + Math.min(this.shadowOffsetY, 0.0f);
		float shadowRight = this.x + this.width + this.shadowBlur + Math.max(this.shadowOffsetX, 0.0f);
		float shadowBottom = this.y + this.height + this.shadowBlur + Math.max(this.shadowOffsetY, 0.0f);

		int bx = (int) Math.floor(shadowLeft);
		int by = (int) Math.floor(shadowTop);
		int bw = (int) Math.ceil(shadowRight) - bx;
		int bh = (int) Math.ceil(shadowBottom) - by;
		this.bounds = new ScreenRectangle(bx, by, Math.max(bw, 0), Math.max(bh, 0));
		return this;
	}

	@Override
	public void buildVertices(VertexConsumer out) {
		if (shadowBlur > 0.0f && (shadowColor >>> 24) != 0) {
			float sx = x - shadowBlur + shadowOffsetX;
			float sy = y - shadowBlur + shadowOffsetY;
			float sw = width + shadowBlur * 2.0f;
			float sh = height + shadowBlur * 2.0f;
			float grow = shadowBlur * 0.5f;
			quad(out, sx, sy, sw, sh,
				radiusTopLeft + grow, radiusTopRight + grow,
				radiusBottomRight + grow, radiusBottomLeft + grow,
				shadowColor, shadowColor, shadowBlur, MODE_SHADOW);
		}

		if (width <= 0.0f || height <= 0.0f) {
			return;
		}

		float border = Math.min(borderWidth, Math.min(width, height) * 0.5f);
		boolean hasBorder = border > 0.0f && (borderColor >>> 24) != 0;

		if (hasBorder) {
			// Border is a full rounded quad behind the fill. The inset fill
			// covers its centre, leaving a crisp SDF ring at any radius.
			quad(out, x, y, width, height,
				radiusTopLeft, radiusTopRight, radiusBottomRight, radiusBottomLeft,
				borderColor, borderColor, 0.0f, MODE_FILL);

			quad(out, x + border, y + border,
				width - border * 2.0f, height - border * 2.0f,
				Math.max(radiusTopLeft - border, 0.0f),
				Math.max(radiusTopRight - border, 0.0f),
				Math.max(radiusBottomRight - border, 0.0f),
				Math.max(radiusBottomLeft - border, 0.0f),
				fillTop, fillBottom, 0.0f, MODE_FILL);
		} else {
			quad(out, x, y, width, height,
				radiusTopLeft, radiusTopRight, radiusBottomRight, radiusBottomLeft,
				fillTop, fillBottom, 0.0f, MODE_FILL);
		}
	}

	private void quad(
		VertexConsumer out,
		float x, float y, float w, float h,
		float tl, float tr, float br, float bl,
		int topColor, int bottomColor,
		float blur, int mode
	) {
		float halfW = w * 0.5f;
		float halfH = h * 0.5f;

		int packedRadii = packU8(tl) | (packU8(tr) << 8) | (packU8(br) << 16) | (packU8(bl) << 24);
		int packedMisc = packU8(blur) | ((mode & 0xFF) << 8);
		int packedRadius = roundedClip == null ? 0 : packU8(roundedClip.clampedRadius());
		int activeMask = roundedClip == null ? 0 : 0xFF;
		packedMisc |= packedRadius << 16 | activeMask << 24;

		float clipZ = Float.intBitsToFloat(roundedClip == null ? 0 : roundedClip.packedXY());
		float clipWH = Float.intBitsToFloat(roundedClip == null ? 0 : roundedClip.packedWidthHeight());
		vertex(out, x, y, -halfW, -halfH, topColor, packedRadii, packedMisc, halfW, halfH, clipZ, clipWH);
		vertex(out, x, y + h, -halfW, halfH, bottomColor, packedRadii, packedMisc, halfW, halfH, clipZ, clipWH);
		vertex(out, x + w, y + h, halfW, halfH, bottomColor, packedRadii, packedMisc, halfW, halfH, clipZ, clipWH);
		vertex(out, x + w, y, halfW, -halfH, topColor, packedRadii, packedMisc, halfW, halfH, clipZ, clipWH);
	}

	private void vertex(
		VertexConsumer out,
		float px, float py,
		float localX, float localY,
		int color,
		int packedRadii, int packedMisc,
		float halfW, float halfH,
		float clipZ, float clipWH
	) {
		pose.transformPosition(px, py, transformed);
		out.addVertex(transformed.x, transformed.y, clipZ);
		out.setColor(color);
		out.setUv(localX, localY);
		out.setUv3(halfW, halfH);
		out.setUv1(packedRadii & 0xFFFF, (packedRadii >>> 16) & 0xFFFF);
		out.setUv2(packedMisc & 0xFFFF, (packedMisc >>> 16) & 0xFFFF);
		out.setLineWidth(clipWH);
	}

	private static int packU8(float value) {
		int v = Math.round(value);
		return v < 0 ? 0 : Math.min(v, 255);
	}

	@Override
	public GuiPipeline pipeline() {
		return pipeline;
	}

	@Override
	public TextureSetup textureSetup() {
		return TextureSetup.noTexture();
	}

	@Override
	public ScreenRectangle scissorArea() {
		return scissor;
	}

	@Override
	public ScreenRectangle bounds() {
		return bounds;
	}
}
