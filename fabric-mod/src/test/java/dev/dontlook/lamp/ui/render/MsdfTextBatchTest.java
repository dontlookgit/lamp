package dev.dontlook.lamp.ui.render;

import dev.dontlook.lamp.ui.core.text.TextQuad;
import dev.dontlook.lamp.ui.render.text.MsdfTextState;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MsdfTextBatchTest {
	private static final TextQuad QUAD = new TextQuad(0, 0, 8, 10, 0, 0, 0.5f, 0.5f);

	@Test
	void appendsCompatibleRunsAndExpandsBounds() {
		Matrix3x2f pose = new Matrix3x2f();
		ScreenRectangle scissor = new ScreenRectangle(0, 0, 320, 200);
		RoundedClip clip = new RoundedClip(10, 10, 280, 160, 8);
		MsdfTextState state = new MsdfTextState();
		state.reset(
			null, null, pose, scissor,
			10, 20, 50, 20,
			0xFFFFFFFF, 3.0f, 1.0f, List.of(QUAD), clip
		);

		assertTrue(state.canAppend(
			null, null, pose, scissor, 0xFFFFFFFF, 1.0f, clip
		));
		state.append(100, 40, 30, 20, 4.0f, List.of(QUAD, QUAD));

		assertEquals(3, state.quadCount());
		assertEquals(10, state.bounds().left());
		assertEquals(20, state.bounds().top());
		assertEquals(120, state.bounds().width());
		assertEquals(40, state.bounds().height());

		assertFalse(state.canAppend(
			null, null, pose, scissor, 0xFF00FF00, 1.0f, clip
		));
		assertFalse(state.canAppend(
			null, null, pose, new ScreenRectangle(0, 0, 100, 100), 0xFFFFFFFF, 1.0f, clip
		));
		assertTrue(state.canAppend(
			null, null, pose, scissor, 0xFFFFFFFF, 1.0f, clip
		));
		clip = new RoundedClip(10, 10, 160, 120, 4);
		assertFalse(state.canAppend(
			null, null, pose, scissor, 0xFFFFFFFF, 1.0f, clip
		));
	}

	@Test
	void resetClearsRunsAndQuadCount() {
		Matrix3x2f pose = new Matrix3x2f().translate(2, 3);
		ScreenRectangle scissor = new ScreenRectangle(0, 0, 200, 100);
		MsdfTextState state = new MsdfTextState();
		state.reset(
			null, null, pose, scissor,
			0, 0, 20, 10, 0xFF112233, 2, 1, List.of(QUAD, QUAD)
		);
		state.append(20, 0, 20, 10, 2, List.of(QUAD));
		assertEquals(3, state.quadCount());

		state.reset(
			null, null, pose, scissor,
			5, 5, 10, 10, 0xFF445566, 2, 2, List.of(QUAD)
		);
		assertEquals(1, state.quadCount());
		assertEquals(10, state.bounds().left());
		assertEquals(10, state.bounds().top());
	}

	@Test
	void frameStatsCountBatchesAndGlyphsSeparately() {
		FrameStats stats = new FrameStats();
		stats.begin();
		stats.addTextState();
		stats.addTextQuads(3);
		stats.addTextQuads(2);
		stats.addTextState();
		stats.addTextQuads(4);

		FrameStats.Snapshot snapshot = stats.snapshot();
		assertEquals(2, snapshot.drawCalls());
		assertEquals(9, snapshot.textQuads());
		assertEquals(36, snapshot.vertices());
		assertEquals(3, snapshot.textRuns());
		assertEquals(2, snapshot.textBatches());
	}
}
