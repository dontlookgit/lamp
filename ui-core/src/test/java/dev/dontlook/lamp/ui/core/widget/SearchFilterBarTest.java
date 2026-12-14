package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchFilterBarTest {
	@Test
	void typingFiltersAndRevealsClearAction() {
		SearchFilterBar bar = new SearchFilterBar("search", "Find player");
		List<String> filters = new ArrayList<>();
		bar.onFilter(filters::add);
		bar.arrange(Rect.of(0.0f, 0.0f, 260.0f, 28.0f));
		bar.input().onFocusGained();

		assertFalse(bar.clearButton().visible());
		assertTrue(bar.input().onCharTyped('a'));
		assertTrue(bar.input().onCharTyped('l'));
		assertTrue(bar.clearButton().visible());
		assertEquals("al", bar.text());
		assertEquals(List.of("a", "al"), filters);

		bar.clear();
		assertEquals("", bar.text());
		assertFalse(bar.clearButton().visible());
		assertEquals(List.of("a", "al", ""), filters);
	}

	@Test
	void programmaticTextUpdatesClearVisibilityWithoutFilterCallback() {
		SearchFilterBar bar = new SearchFilterBar("search", "Find");
		List<String> filters = new ArrayList<>();
		bar.onFilter(filters::add);

		bar.text("Steve");
		assertTrue(bar.clearButton().visible());
		assertEquals("Steve", bar.text());
		assertTrue(filters.isEmpty());

		bar.text("");
		assertFalse(bar.clearButton().visible());
		assertTrue(filters.isEmpty());
	}
}
