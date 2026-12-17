package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.core.text.MsdfFont;
import dev.dontlook.lamp.ui.core.text.TextAlign;
import dev.dontlook.lamp.ui.core.text.TextLayout;
import dev.dontlook.lamp.ui.core.text.TextLayouter;

import java.util.HashMap;
import java.util.Map;

/**
 * Memoises MSDF text runs. {@link TextLayouter#layout} is a pure function of its
 * inputs and returns an immutable {@link TextLayout}, so a run drawn again with the
 * same font, string and layout parameters reuses the earlier result. Retained UI
 * redraws nearly every string unchanged each frame, which made re-layout the largest
 * per-frame cost. Bounded approximate LRU; keyed by font identity so a reloaded atlas never hits
 * stale entries.
 */
final class TextRunCache {
	static final int CAPACITY = 4096;

	record Run(boolean msdfRenderable, TextLayout layout) {
	}

	private record Key(
		MsdfFont font, String text, float size, float maxWidth, int maxLines, TextAlign align, boolean ellipsis
	) {
	}

	// Two-generation approximate LRU: hits in the current map cost one HashMap lookup and
	// no relinking; entries still used after a rollover are promoted from the previous map.
	private static final Object LOCK = new Object();
	private static Map<Key, Run> current = new HashMap<>();
	private static Map<Key, Run> previous = new HashMap<>();

	private TextRunCache() {
	}

	static Run get(MsdfFont font, String text, float size, float maxWidth, int maxLines, TextAlign align,
				   boolean ellipsis) {
		Key key = new Key(font, text, size, maxWidth, maxLines, align, ellipsis);
		synchronized (LOCK) {
			Run cached = current.get(key);
			if (cached != null) {
				return cached;
			}
			cached = previous.remove(key);
			if (cached != null) {
				put(key, cached);
				return cached;
			}
		}
		Run run = new Run(
			canRender(font, text),
			TextLayouter.layout(font, text, size, maxWidth, maxLines, align, ellipsis)
		);
		synchronized (LOCK) {
			put(key, run);
		}
		return run;
	}

	private static void put(Key key, Run run) {
		if (current.size() >= CAPACITY / 2) {
			previous = current;
			current = new HashMap<>();
		}
		current.put(key, run);
	}

	private static boolean canRender(MsdfFont font, String value) {
		for (int i = 0; i < value.length(); ) {
			int codepoint = value.codePointAt(i);
			if (!font.canRender(codepoint)) {
				return false;
			}
			i += Character.charCount(codepoint);
		}
		return true;
	}
}
