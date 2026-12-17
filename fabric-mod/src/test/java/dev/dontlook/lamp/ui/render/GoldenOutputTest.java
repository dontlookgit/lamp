package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.core.text.MsdfFont;
import dev.dontlook.lamp.ui.core.text.TextAlign;
import dev.dontlook.lamp.ui.core.text.TextLayout;
import dev.dontlook.lamp.ui.core.text.TextLayouter;
import dev.dontlook.lamp.ui.core.text.TextQuad;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Bit-exact golden checks captured from the pre-optimisation code:
 * every frame of the scripted {@link FrameBenchmark} session, and a varied
 * {@link TextLayouter} corpus against the shipped Noto Sans atlas.
 *
 * <p>Regenerate only for an intentional output change:
 * {@code ./gradlew :fabric-mod:test -Dlamp.golden.write=true}.</p>
 */
class GoldenOutputTest {
	private static final Path TEXT_GOLDEN = Path.of("src/test/resources/bench/golden-text.txt");

	static final String[] CORPUS = {
		"", "A", "Hello, world", "Aim Assist", "Strength", "10.0", "VAWA Ty To Yo", "fi fl ff",
		"The quick brown fox jumps over the lazy dog", "Reset configuration",
		"line one\nline two\r\nline three\rfour", "\n", "trailing space   ", "   leading",
		"supercalifragilisticexpialidocious-without-breaks", "a b c d e f g h i j k l m n o p",
		"café näive", "é́ combining", "▲ ▼ → ✓ ×",
		"שלום world", "abc مرحبا 123", "😀 emoji",
		"🇺🇸 flag", "tab\there", "ellipsis…", "Search settings",
		"Adjusts aim assist behaviour; values persist.", "#6C8CFF", "Velocity sprint",
		"0123456789 !@#$%^&*()_+-=[]{};':\",./<>?", "W".repeat(40)
	};
	static final float[] SIZES = {9.0f, 11.0f, 15.0f};
	static final float[] WIDTHS = {0.0f, 14.0f, 60.0f, 150.0f};
	static final int[] MAX_LINES = {0, 1, 2};

	static List<String> textLines() {
		MsdfFont font = FrameBenchmark.loadFont();
		List<String> lines = new ArrayList<>();
		for (String text : CORPUS) {
			for (float size : SIZES) {
				for (float width : WIDTHS) {
					for (int maxLines : MAX_LINES) {
						for (TextAlign align : TextAlign.values()) {
							for (boolean ellipsis : new boolean[] {false, true}) {
								TextLayout layout = TextLayouter.layout(font, text, size, width, maxLines, align, ellipsis);
								StringBuilder line = new StringBuilder();
								line.append(Integer.toHexString(text.hashCode())).append(' ').append(size).append(' ')
									.append(width).append(' ').append(maxLines).append(' ').append(align).append(' ')
									.append(ellipsis).append(" | ").append(bits(layout.width())).append(' ')
									.append(bits(layout.height())).append(' ').append(layout.lineCount()).append(" |");
								for (TextQuad q : layout.quads()) {
									line.append(' ').append(bits(q.x())).append(',').append(bits(q.y())).append(',')
										.append(bits(q.width())).append(',').append(bits(q.height())).append(',')
										.append(bits(q.u0())).append(',').append(bits(q.v0())).append(',')
										.append(bits(q.u1())).append(',').append(bits(q.v1())).append(',')
										.append(q.logicalStart()).append(',').append(q.logicalEnd());
								}
								lines.add(line.toString());
							}
						}
					}
				}
			}
		}
		return lines;
	}

	private static String bits(float value) {
		return Integer.toHexString(Float.floatToRawIntBits(value));
	}

	@Test
	void textLayoutMatchesGolden() throws IOException {
		List<String> actual = textLines();
		if (Boolean.getBoolean("lamp.golden.write")) {
			Files.createDirectories(TEXT_GOLDEN.getParent());
			Files.write(TEXT_GOLDEN, actual);
		}
		List<String> expected = Files.readAllLines(TEXT_GOLDEN);
		assertEquals(expected.size(), actual.size());
		for (int i = 0; i < expected.size(); i++) {
			assertEquals(expected.get(i), actual.get(i), "text golden line " + i);
		}
	}

	@Test
	void framesMatchGolden() throws IOException {
		List<String> actual = FrameBenchmark.goldenLines();
		if (Boolean.getBoolean("lamp.golden.write")) {
			Files.createDirectories(FrameBenchmark.GOLDEN.getParent());
			Files.write(FrameBenchmark.GOLDEN, actual);
		}
		List<String> expected = Files.readAllLines(FrameBenchmark.GOLDEN);
		assertEquals(expected.size(), actual.size());
		for (int i = 0; i < expected.size(); i++) {
			assertEquals(expected.get(i), actual.get(i), "frame golden line " + i);
		}
	}
}
