package dev.dontlook.lamp.ui.core.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MsdfFontTest {
	static final String JSON = """
		{
		  "atlas": { "type": "msdf", "distanceRange": 4, "distanceRangeMiddle": 0,
		             "size": 10, "width": 100, "height": 100, "yOrigin": "bottom" },
		  "name": "Test",
		  "metrics": { "emSize": 1, "lineHeight": 1.2, "ascender": 0.8,
		               "descender": -0.2, "underlineY": -0.1, "underlineThickness": 0.05 },
		  "glyphs": [
		    { "unicode": 32, "advance": 0.3 },
		    { "unicode": 63, "advance": 0.5,
		      "planeBounds": { "left": 0, "bottom": 0, "right": 0.4, "top": 0.6 },
		      "atlasBounds": { "left": 70, "bottom": 20, "right": 80, "top": 30 } },
		    { "unicode": 60, "advance": 0.4,
		      "planeBounds": { "left": 0, "bottom": 0, "right": 0.3, "top": 0.6 },
		      "atlasBounds": { "left": 0, "bottom": 20, "right": 10, "top": 30 } },
		    { "unicode": 62, "advance": 0.4,
		      "planeBounds": { "left": 0, "bottom": 0, "right": 0.3, "top": 0.6 },
		      "atlasBounds": { "left": 10, "bottom": 20, "right": 20, "top": 30 } },
		    { "unicode": 94, "advance": 0.4,
		      "planeBounds": { "left": 0, "bottom": 0, "right": 0.3, "top": 0.6 },
		      "atlasBounds": { "left": 20, "bottom": 20, "right": 30, "top": 30 } },
		    { "unicode": 118, "advance": 0.4,
		      "planeBounds": { "left": 0, "bottom": 0, "right": 0.3, "top": 0.6 },
		      "atlasBounds": { "left": 30, "bottom": 20, "right": 40, "top": 30 } },
		    { "unicode": 120, "advance": 0.4,
		      "planeBounds": { "left": 0, "bottom": 0, "right": 0.3, "top": 0.6 },
		      "atlasBounds": { "left": 40, "bottom": 20, "right": 50, "top": 30 } },
		    { "unicode": 65, "advance": 0.6,
		      "planeBounds": { "left": 0, "bottom": 0, "right": 0.5, "top": 0.7 },
		      "atlasBounds": { "left": 10, "bottom": 20, "right": 20, "top": 30 } },
		    { "unicode": 86, "advance": 0.6,
		      "planeBounds": { "left": 0, "bottom": 0, "right": 0.5, "top": 0.7 },
		      "atlasBounds": { "left": 30, "bottom": 20, "right": 40, "top": 30 } },
		    { "unicode": 8230, "advance": 0.6,
		      "planeBounds": { "left": 0, "bottom": 0, "right": 0.5, "top": 0.2 },
		      "atlasBounds": { "left": 50, "bottom": 20, "right": 60, "top": 30 } }
		  ],
		  "kerning": [ { "unicode1": 65, "unicode2": 86, "advance": -0.1 } ]
		}
		""";

	@Test
	void parsesAtlasMetricsGlpyhsAndKerning() {
		MsdfFont font = MsdfFont.parse(JSON);
		assertEquals("Test", font.name());
		assertEquals(100, font.atlasWidth());
		assertEquals(100, font.atlasHeight());
		assertEquals(4.0f, font.distanceRange());
		assertEquals(12.0f, font.lineHeight(10.0f), 0.001f);
		assertEquals(8.0f, font.ascender(10.0f), 0.001f);
		assertEquals(-2.0f, font.descender(10.0f), 0.001f);
		assertEquals(-0.1f, font.kerning('A', 'V'), 0.001f);
		assertTrue(font.hasGlyph('A'));
		assertFalse(font.hasGlyph(0x2192));
	}

	@Test
	void advanceWidthIncludesKerning() {
		MsdfFont font = MsdfFont.parse(JSON);
		assertEquals(11.0f, font.advanceWidth("AV", 10.0f), 0.001f);
		assertEquals(15.0f, font.advanceWidth("A V", 10.0f), 0.001f);
		assertEquals(0.0f, font.advanceWidth("", 10.0f), 0.001f);
	}

	@Test
	void mapsCommonSymbolsToAsciiBeforeGenericFallback() {
		MsdfFont font = MsdfFont.parse(JSON);
		assertNotNull(font.glyph(0x2192));
		assertEquals('>', font.glyph(0x2192).unicode());
		assertEquals('<', font.glyph(0x25C0).unicode());
		assertEquals('^', font.glyph(0x25B2).unicode());
		assertEquals('v', font.glyph(0x2713).unicode());
		assertEquals('x', font.glyph(0x2715).unicode());
		assertEquals('?', font.glyph(0x2603).unicode());
		assertEquals(4.0f, font.advanceWidth("\u2192", 10.0f), 0.001f);
		assertTrue(font.canRender(0x2192));
		assertFalse(font.canRender(0x2603));
	}

	@Test
	void invalidJsonIsRejected() {
		try {
			MsdfFont.parse("{}");
			throw new AssertionError("expected IllegalArgumentException");
		} catch (IllegalArgumentException expected) {
			// expected
		}
	}
}
