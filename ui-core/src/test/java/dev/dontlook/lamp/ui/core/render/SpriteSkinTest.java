package dev.dontlook.lamp.ui.core.render;

import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.widget.SpriteButton;
import dev.dontlook.lamp.ui.core.widget.SpriteImage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpriteSkinTest {
	@Test
	void retainedSpriteWidgetsMeasureAndKeepTheirSkin() {
		SpriteRegion region = new SpriteRegion(96, 32, 0, 0, 32, 32);
		SpriteSkin skin = new SpriteSkin("lamp:textures/gui/widgets.png", region, Insets.all(6));
		SpriteImage image = new SpriteImage("icon", skin).size(24, 20);
		SpriteButton button = new SpriteButton("button", "Apply", skin);

		assertTrue(skin.nineSlice());
		assertSame(skin, image.skin());
		assertSame(skin, button.skin());
		assertEquals(24.0f, image.measure(Constraints.loose(100, 100)).width());
		assertEquals(20.0f, image.measuredSize().height());

		image.arrange(Rect.of(1, 2, 24, 20));
		assertEquals("Apply", button.displayText());
	}

	@Test
	void invalidSkinIsRejected() {
		assertThrows(IllegalArgumentException.class,
			() -> new SpriteSkin("", new SpriteRegion(16, 16, 0, 0, 16, 16), null));
		assertThrows(IllegalArgumentException.class,
			() -> new SpriteSkin("lamp:textures/gui/widgets.png", null, null));
	}

	@Test
	void statefulButtonSkinsResolveAndFallBack() {
		SpriteRegion region = new SpriteRegion(128, 32, 0, 0, 32, 32);
		SpriteSkin normal = new SpriteSkin("lamp:textures/gui/widgets.png", region, null);
		SpriteSkin hover = normal.filter(SpriteFilter.NEAREST).integerSnap(true);
		SpriteButtonSkins skins = new SpriteButtonSkins(normal, hover, null, null, normal);

		assertSame(hover, skins.resolve(true, false, false, false));
		assertSame(normal, skins.resolve(false, true, false, false));
		assertSame(normal, skins.resolve(false, false, true, false));
		assertSame(normal, skins.resolve(false, false, false, true));
		assertEquals(SpriteFilter.NEAREST, hover.filter());
		assertTrue(hover.integerSnap());
	}

	@Test
	void integerSnapProducesSharedNineSliceBoundaries() {
		SpriteRegion region = new SpriteRegion(32, 32, 0, 0, 32, 32);
		var segments = NineSliceLayout.computeDevice(region, Insets.all(6), 20.3f, 20.3f, 1.25f);
		int[] leftEdges = segments.stream().mapToInt(segment -> Math.round(segment.targetX())).toArray();
		assertEquals(3, leftEdges.length / 3);
		assertTrue(segments.stream().allMatch(segment ->
			segment.targetX() == Math.rint(segment.targetX())
				&& segment.targetY() == Math.rint(segment.targetY())
				&& segment.targetWidth() == Math.rint(segment.targetWidth())
				&& segment.targetHeight() == Math.rint(segment.targetHeight())));
	}
}
