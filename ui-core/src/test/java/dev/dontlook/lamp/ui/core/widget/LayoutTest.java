package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.layout.Align;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayoutTest {
	private static final class Fixed extends Widget {
		private final float width;
		private final float height;

		private Fixed(String id, float width, float height) {
			super(id);
			this.width = width;
			this.height = height;
		}

		@Override
		public Size measure(Constraints constraints) {
			return constrain(constraints, width, height);
		}
	}

	@Test
	void vstackSumsChildrenAndAppliesPaddingAndGap() {
		VStack stack = new VStack("stack").padding(Insets.all(10.0f)).gap(5.0f);
		stack.add(new Fixed("a", 100.0f, 20.0f));
		stack.add(new Fixed("b", 50.0f, 30.0f));

		assertEquals(new Size(120.0f, 75.0f), stack.measure(Constraints.loose(300.0f, 300.0f)));

		stack.arrange(Rect.of(0.0f, 0.0f, 120.0f, 75.0f));
		assertEquals(Rect.of(10.0f, 10.0f, 100.0f, 20.0f), stack.children().get(0).bounds());
		assertEquals(Rect.of(10.0f, 35.0f, 50.0f, 30.0f), stack.children().get(1).bounds());
	}

	@Test
	void vstackStretchAndCenter() {
		VStack stack = new VStack("stack").padding(Insets.all(10.0f)).gap(0.0f);
		stack.add(new Fixed("a", 40.0f, 20.0f));
		stack.crossAlign(Align.STRETCH);
		stack.measure(Constraints.loose(200.0f, 200.0f));
		stack.arrange(Rect.of(0.0f, 0.0f, 200.0f, 100.0f));
		assertEquals(Rect.of(10.0f, 10.0f, 180.0f, 20.0f), stack.children().get(0).bounds());

		VStack centered = new VStack("centered").padding(Insets.all(10.0f));
		centered.add(new Fixed("b", 40.0f, 20.0f));
		centered.crossAlign(Align.CENTER);
		centered.measure(Constraints.loose(200.0f, 200.0f));
		centered.arrange(Rect.of(0.0f, 0.0f, 200.0f, 100.0f));
		assertEquals(80.0f, centered.children().get(0).bounds().x(), 0.001f);
	}

	@Test
	void spacerConsumesRemainingVerticalSpace() {
		VStack stack = new VStack("stack").gap(0.0f);
		stack.add(new Fixed("top", 10.0f, 10.0f));
		stack.add(new Spacer("fill"));
		stack.add(new Fixed("bottom", 10.0f, 10.0f));

		stack.measure(Constraints.loose(100.0f, 100.0f));
		stack.arrange(Rect.of(0.0f, 0.0f, 100.0f, 100.0f));

		assertEquals(Rect.of(0.0f, 10.0f, 0.0f, 80.0f), stack.children().get(1).bounds());
		assertEquals(90.0f, stack.children().get(2).bounds().y(), 0.001f);
	}

	@Test
	void hstackLaysOutHorizontally() {
		HStack stack = new HStack("row").padding(Insets.all(4.0f)).gap(6.0f);
		stack.add(new Fixed("a", 20.0f, 10.0f));
		stack.add(new Fixed("b", 30.0f, 10.0f));

		assertEquals(new Size(64.0f, 18.0f), stack.measure(Constraints.loose(200.0f, 200.0f)));
		stack.arrange(Rect.of(0.0f, 0.0f, 64.0f, 18.0f));

		assertEquals(Rect.of(4.0f, 4.0f, 20.0f, 10.0f), stack.children().get(0).bounds());
		assertEquals(Rect.of(30.0f, 4.0f, 30.0f, 10.0f), stack.children().get(1).bounds());
	}

	@Test
	void gridPlacesEqualColumns() {
		Grid grid = new Grid("grid").columns(2).columnGap(8.0f).rowGap(8.0f);
		for (int i = 0; i < 4; i++) {
			grid.add(new Fixed("cell" + i, 10.0f, 10.0f));
		}

		Size size = grid.measure(Constraints.tight(100.0f, 100.0f));
		assertEquals(100.0f, size.width(), 0.001f);

		grid.arrange(Rect.of(0.0f, 0.0f, 100.0f, 100.0f));
		assertEquals(Rect.of(0.0f, 0.0f, 46.0f, 10.0f), grid.children().get(0).bounds());
		assertEquals(Rect.of(54.0f, 0.0f, 46.0f, 10.0f), grid.children().get(1).bounds());
		assertEquals(Rect.of(0.0f, 18.0f, 46.0f, 10.0f), grid.children().get(2).bounds());
		assertEquals(Rect.of(54.0f, 18.0f, 46.0f, 10.0f), grid.children().get(3).bounds());
	}

	@Test
	void scrollContainerClampsOffsetAndMovesContent() {
		ScrollContainer scroll = new ScrollContainer("scroll");
		Fixed content = scroll.content(new Fixed("content", 100.0f, 200.0f));

		assertEquals(new Size(100.0f, 100.0f), scroll.measure(Constraints.loose(100.0f, 100.0f)));
		scroll.arrange(Rect.of(0.0f, 0.0f, 100.0f, 100.0f));

		assertEquals(100.0f, scroll.maxScroll());
		assertTrue(scroll.scrollBy(150.0f));
		assertEquals(100.0f, scroll.scroll());
		assertEquals(-100.0f, content.bounds().y());

		scroll.scrollBy(-1000.0f);
		assertEquals(0.0f, scroll.scroll());
		assertEquals(0.0f, content.bounds().y());
	}
}
