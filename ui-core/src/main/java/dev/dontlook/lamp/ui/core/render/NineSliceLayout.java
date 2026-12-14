package dev.dontlook.lamp.ui.core.render;

import dev.dontlook.lamp.ui.core.geom.Insets;

import java.util.ArrayList;
import java.util.List;

/** Deterministic source/destination segments for a stretched nine-slice texture. */
public final class NineSliceLayout {
	private NineSliceLayout() {
	}

	public record Segment(
		float sourceX, float sourceY, float sourceWidth, float sourceHeight,
		float targetX, float targetY, float targetWidth, float targetHeight
	) {
	}

	public static List<Segment> compute(
		SpriteRegion region, Insets slices, float targetWidth, float targetHeight
	) {
		if (region == null || slices == null) {
			throw new IllegalArgumentException("Nine-slice region and slices are required");
		}
		if (targetWidth <= 0.0f || targetHeight <= 0.0f) {
			return List.of();
		}

		float sourceLeft = Math.min(Math.max(slices.left(), 0.0f), region.width());
		float sourceRight = Math.min(Math.max(slices.right(), 0.0f), region.width() - sourceLeft);
		float sourceTop = Math.min(Math.max(slices.top(), 0.0f), region.height());
		float sourceBottom = Math.min(Math.max(slices.bottom(), 0.0f), region.height() - sourceTop);

		float targetLeft = Math.min(sourceLeft, targetWidth * 0.5f);
		float targetRight = Math.min(sourceRight, targetWidth - targetLeft);
		float targetTop = Math.min(sourceTop, targetHeight * 0.5f);
		float targetBottom = Math.min(sourceBottom, targetHeight - targetTop);

		float[] sourceX = {region.x(), region.x() + sourceLeft, region.x() + region.width() - sourceRight};
		float[] sourceW = {sourceLeft, region.width() - sourceLeft - sourceRight, sourceRight};
		float[] targetX = {0.0f, targetLeft, targetWidth - targetRight};
		float[] targetW = {targetLeft, targetWidth - targetLeft - targetRight, targetRight};

		float[] sourceY = {region.y(), region.y() + sourceTop, region.y() + region.height() - sourceBottom};
		float[] sourceH = {sourceTop, region.height() - sourceTop - sourceBottom, sourceBottom};
		float[] targetY = {0.0f, targetTop, targetHeight - targetBottom};
		float[] targetH = {targetTop, targetHeight - targetTop - targetBottom, targetBottom};

		List<Segment> segments = new ArrayList<>(9);
		for (int row = 0; row < 3; row++) {
			for (int column = 0; column < 3; column++) {
				if (sourceW[column] <= 0.0f || sourceH[row] <= 0.0f
					|| targetW[column] <= 0.0f || targetH[row] <= 0.0f) {
					continue;
				}
				segments.add(new Segment(
					sourceX[column], sourceY[row], sourceW[column], sourceH[row],
					targetX[column], targetY[row], targetW[column], targetH[row]
				));
			}
		}
		return List.copyOf(segments);
	}

	/**
	 * Like {@link #compute}, but snaps every target boundary to physical pixels
	 * and returns target geometry in physical pixel coordinates.
	 */
	public static List<Segment> computeDevice(
		SpriteRegion region, Insets slices,
		float targetWidth, float targetHeight, float pixelScale
	) {
		float scale = Math.max(pixelScale, 0.01f);
		List<Segment> logical = compute(region, slices, targetWidth, targetHeight);
		List<Segment> snapped = new ArrayList<>(logical.size());
		for (Segment segment : logical) {
			int left = Math.round(segment.targetX() * scale);
			int top = Math.round(segment.targetY() * scale);
			int right = Math.round((segment.targetX() + segment.targetWidth()) * scale);
			int bottom = Math.round((segment.targetY() + segment.targetHeight()) * scale);
			if (right <= left || bottom <= top) {
				continue;
			}
			snapped.add(new Segment(
				segment.sourceX(), segment.sourceY(), segment.sourceWidth(), segment.sourceHeight(),
				left, top, right - left, bottom - top
			));
		}
		return List.copyOf(snapped);
	}
}
