package dev.dontlook.lamp.ui.core.text;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parsed {@code msdf-atlas-gen} JSON. Pure Java: the renderer only needs the
 * metrics plus a {@code GpuTextureView} built from the matching PNG.
 */
public final class MsdfFont {
	private static final Gson GSON = new GsonBuilder().create();

	public record Atlas(
		String type,
		float distanceRange,
		float distanceRangeMiddle,
		float size,
		int width,
		int height,
		String yOrigin
	) {
	}

	public record Metrics(
		float emSize,
		float lineHeight,
		float ascender,
		float descender,
		float underlineY,
		float underlineThickness
	) {
	}

	public record Bounds(float left, float bottom, float right, float top) {
	}

	public record Glyph(int unicode, float advance, Bounds planeBounds, Bounds atlasBounds) {
		public boolean hasQuad() {
			return planeBounds != null && atlasBounds != null;
		}
	}

	private record Kerning(int unicode1, int unicode2, float advance) {
	}

	private static final class Json {
		Atlas atlas;
		String name;
		Metrics metrics;
		List<Glyph> glyphs;
		List<Kerning> kerning;
	}

	private final String name;
	private final Atlas atlas;
	private final Metrics metrics;
	private final Map<Integer, Glyph> glyphs;
	private final Map<Long, Float> kerning;
	private final Glyph fallback;

	private MsdfFont(String name, Atlas atlas, Metrics metrics, Map<Integer, Glyph> glyphs,
					 Map<Long, Float> kerning, Glyph fallback) {
		this.name = name;
		this.atlas = atlas;
		this.metrics = metrics;
		this.glyphs = glyphs;
		this.kerning = kerning;
		this.fallback = fallback;
	}

	public static MsdfFont parse(String json) {
		return parse(new StringReader(json));
	}

	public static MsdfFont parse(Reader reader) {
		Json json = GSON.fromJson(reader, Json.class);
		if (json == null || json.atlas == null || json.metrics == null) {
			throw new IllegalArgumentException("Invalid MSDF atlas JSON: atlas/metrics missing");
		}
		if (json.atlas.width() <= 0 || json.atlas.height() <= 0) {
			throw new IllegalArgumentException("Invalid MSDF atlas dimensions");
		}

		Map<Integer, Glyph> glyphs = new LinkedHashMap<>();
		if (json.glyphs != null) {
			for (Glyph glyph : json.glyphs) {
				if (glyph != null) {
					glyphs.put(glyph.unicode(), glyph);
				}
			}
		}

		Map<Long, Float> kerning = new LinkedHashMap<>();
		if (json.kerning != null) {
			for (Kerning pair : json.kerning) {
				if (pair != null) {
					kerning.put(key(pair.unicode1(), pair.unicode2()), pair.advance());
				}
			}
		}

		Glyph fallback = glyphs.get((int) '?');
		if (fallback == null) {
			fallback = glyphs.values().stream().filter(Glyph::hasQuad).findFirst().orElse(null);
		}

		return new MsdfFont(json.name, json.atlas, json.metrics, glyphs, kerning, fallback);
	}

	public String name() {
		return name;
	}

	public Atlas atlas() {
		return atlas;
	}

	public Metrics metrics() {
		return metrics;
	}

	public int atlasWidth() {
		return atlas.width();
	}

	public int atlasHeight() {
		return atlas.height();
	}

	public float distanceRange() {
		return atlas.distanceRange();
	}

	public boolean hasGlyph(int codepoint) {
		return glyphs.containsKey(codepoint);
	}

	/** True when the atlas can render this code point directly or through ASCII symbol fallback. */
	public boolean canRender(int codepoint) {
		if (glyphs.containsKey(codepoint)) {
			return true;
		}
		int ascii = asciiFallback(codepoint);
		return ascii >= 0 && glyphs.containsKey(ascii);
	}

	public int glyphCount() {
		return glyphs.size();
	}

	public Glyph glyph(int codepoint) {
		Glyph glyph = glyphs.get(codepoint);
		if (glyph != null) {
			return glyph;
		}
		int ascii = asciiFallback(codepoint);
		return ascii >= 0 ? glyphs.getOrDefault(ascii, fallback) : fallback;
	}

	public float kerning(int previous, int next) {
		return kerning.getOrDefault(key(previous, next), 0.0f);
	}

	public float lineHeight(float fontSize) {
		return metrics.lineHeight() * fontSize;
	}

	public float ascender(float fontSize) {
		return metrics.ascender() * fontSize;
	}

	public float descender(float fontSize) {
		return metrics.descender() * fontSize;
	}

	/** Advance width including kerning pairs, in UI units. */
	public float advanceWidth(String text, float fontSize) {
		if (text == null || text.isEmpty()) {
			return 0.0f;
		}
		float width = 0.0f;
		int previous = -1;
		for (int i = 0; i < text.length(); ) {
			int codepoint = text.codePointAt(i);
			i += Character.charCount(codepoint);
			if (previous >= 0) {
				width += kerning(previous, codepoint) * fontSize;
			}
			Glyph glyph = glyph(codepoint);
			if (glyph != null) {
				width += glyph.advance() * fontSize;
			}
			previous = codepoint;
		}
		return width;
	}

	/** Adapter so labels/layouts can use the real font in headless tests. */
	public TextMetrics asTextMetrics() {
		return new TextMetrics() {
			@Override
			public float width(String text, float fontSize) {
				return advanceWidth(text, fontSize);
			}

			@Override
			public float lineHeight(float fontSize) {
				return MsdfFont.this.lineHeight(fontSize);
			}
		};
	}

	private static long key(int first, int second) {
		return ((long) first << 32) | (second & 0xFFFFFFFFL);
	}

	/**
	 * The atlas intentionally contains Latin text only. Map common UI symbols
	 * to supported ASCII rather than turning every missing glyph into '?'.
	 */
	private static int asciiFallback(int codepoint) {
		return switch (codepoint) {
			case 0x25B2, 0x25B4 -> '^';
			case 0x25BC, 0x25BE -> 'v';
			case 0x25B6, 0x25B7, 0x25B8, 0x25B9, 0x25BA, 0x203A, 0x2192 -> '>';
			case 0x25C0, 0x25C1, 0x25C2, 0x25C3, 0x25C4, 0x2039, 0x2190 -> '<';
			case 0x2713, 0x2714 -> 'v';
			case 0x00D7, 0x2715, 0x2716, 0x2717, 0x2718 -> 'x';
			default -> -1;
		};
	}

	public static List<Glyph> sortedGlyphs(MsdfFont font) {
		List<Glyph> all = new ArrayList<>(font.glyphs.values());
		all.sort((a, b) -> Integer.compare(a.unicode(), b.unicode()));
		return all;
	}
}
