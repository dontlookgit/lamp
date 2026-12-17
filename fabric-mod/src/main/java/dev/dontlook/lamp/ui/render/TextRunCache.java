package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.core.text.MsdfFont;
import dev.dontlook.lamp.ui.core.text.TextAlign;
import dev.dontlook.lamp.ui.core.text.TextLayout;
import dev.dontlook.lamp.ui.core.text.TextLayouter;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Memoises MSDF text runs. {@link TextLayouter#layout} is a pure function of its
 * inputs and returns an immutable {@link TextLayout}, so a run drawn again with the
 * same font, string and layout parameters reuses the earlier result. Retained UI
 * redraws nearly every string unchanged each frame, which made re-layout the largest
 * per-frame cost. Bounded LRU; keyed by font identity so a reloaded atlas never hits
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

	private static final Map<Key, Run> RUNS = new LinkedHashMap<>(CAPACITY * 2, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Key, Run> eldest) {
			return size() > CAPACITY;
		}
	};

	private TextRunCache() {
	}

	static Run get(MsdfFont font, String text, float size, float maxWidth, int maxLines, TextAlign align,
				   boolean ellipsis) {
		Key key = new Key(font, text, size, maxWidth, maxLines, align, ellipsis);
		synchronized (RUNS) {
			Run cached = RUNS.get(key);
			if (cached != null) {
				return cached;
			}
		}
		Run run = new Run(
			canRender(font, text),
			TextLayouter.layout(font, text, size, maxWidth, maxLines, align, ellipsis)
		);
		synchronized (RUNS) {
			RUNS.put(key, run);
		}
		return run;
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
