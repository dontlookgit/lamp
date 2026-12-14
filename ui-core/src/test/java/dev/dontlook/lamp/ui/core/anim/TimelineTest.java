package dev.dontlook.lamp.ui.core.anim;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimelineTest {
	@Test
	void interpolatesKeyframesAndSupportsSpeedSeekAndPause() {
		Timeline timeline = new Timeline(10.0f, List.of(
			new Timeline.Keyframe(0.0f, 0.0f),
			new Timeline.Keyframe(5.0f, 10.0f),
			new Timeline.Keyframe(10.0f, 20.0f)
		), Timeline.LoopMode.ONCE, t -> Easing.linear((float) t));

		timeline.update(2.5f);
		assertEquals(5.0f, timeline.value(), 0.001f);
		timeline.speed(2.0f).update(1.25f);
		assertEquals(10.0f, timeline.value(), 0.001f);
		timeline.pause().update(100.0f);
		assertEquals(10.0f, timeline.value(), 0.001f);
		timeline.seek(10.0f);
		assertTrue(timeline.finished());
	}

	@Test
	void loopsAndPingPongs() {
		Timeline loop = new Timeline(10.0f, List.of(
			new Timeline.Keyframe(0.0f, 0.0f),
			new Timeline.Keyframe(10.0f, 1.0f)
		), Timeline.LoopMode.LOOP, null);
		loop.update(12.0f);
		assertEquals(0.2f, loop.value(), 0.001f);
		assertFalse(loop.finished());

		Timeline pingPong = new Timeline(10.0f, List.of(
			new Timeline.Keyframe(0.0f, 0.0f),
			new Timeline.Keyframe(10.0f, 1.0f)
		), Timeline.LoopMode.PING_PONG, null);
		pingPong.update(15.0f);
		assertEquals(0.5f, pingPong.value(), 0.001f);
	}

	@Test
	void presentsRetargetableTransitions() {
		ScalarTransition transition = new ScalarTransition(0.0f, TransitionPreset.LINEAR)
			.to(10.0f)
			.update(0.08f);
		assertEquals(5.0f, transition.value(), 0.001f);
		transition.to(20.0f);
		assertTrue(transition.running());
		transition.snap(20.0f);
		assertFalse(transition.running());
	}
}
