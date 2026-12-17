package dev.dontlook.lamp.ui.core.window;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.FocusStack;
import dev.dontlook.lamp.ui.core.input.HoverRouter;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.UiInputRouter;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.Label;
import dev.dontlook.lamp.ui.core.widget.Slider;
import dev.dontlook.lamp.ui.core.widget.ToggleSwitch;
import dev.dontlook.lamp.ui.core.widget.VStack;
import dev.dontlook.lamp.ui.core.widget.Widget;
import dev.dontlook.lamp.ui.core.widget.Window;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RevisionTrackingTest {
	private static final class Fixture {
		final WindowManager windows = new WindowManager();
		final Window left = new Window("left", "Left", 200.0f, 180.0f);
		final Window right = new Window("right", "Right", 200.0f, 180.0f);
		final Label label;
		final Button button;
		final ToggleSwitch toggle;
		final Slider slider;

		Fixture() {
			windows.setViewport(Rect.of(0.0f, 0.0f, 600.0f, 400.0f));
			VStack column = left.add(new VStack("left.column"));
			label = column.add(new Label("label", "Hello"));
			button = column.add(new Button("button", "Apply"));
			toggle = right.add(new ToggleSwitch("toggle", "Enabled"));
			slider = right.add(new Slider("slider", "Speed", 0.0f, 10.0f, 0.5f, 2.0f));
			windows.add(left);
			windows.add(right.setPosition(260.0f, 0.0f));
			windows.layout();
			windows.applyClip();
		}
	}

	@Test
	void mutatorsDeepInTheTreeMoveOnlyTheirWindowsRevision() {
		Fixture f = new Fixture();
		long left = f.left.revision();
		long right = f.right.revision();

		f.label.text("Changed");
		assertNotEquals(left, f.left.revision());
		assertEquals(right, f.right.revision());

		left = f.left.revision();
		f.slider.value(7.0f);
		assertEquals(left, f.left.revision());
		assertNotEquals(right, f.right.revision());
	}

	@Test
	void unchangedSettersAndRepeatedHoverDoNotInvalidate() {
		Fixture f = new Fixture();
		HoverRouter hover = new HoverRouter(f.windows);
		Rect b = f.button.bounds();
		hover.mouseMoved(b.x() + 2.0f, b.y() + 2.0f);
		long revision = f.left.revision();

		hover.mouseMoved(b.x() + 3.0f, b.y() + 3.0f);
		f.left.visible(true);
		f.left.setFrame(f.left.frame());
		assertEquals(revision, f.left.revision());

		hover.mouseMoved(500.0f, 390.0f);
		assertNotEquals(revision, f.left.revision());
	}

	@Test
	void animationsInvalidateOnlyWhileRunning() {
		Fixture f = new Fixture();
		f.toggle.setValue(true);
		long revision = f.right.revision();
		f.windows.update(0.016f);
		assertNotEquals(revision, f.right.revision());

		for (int i = 0; i < 120; i++) {
			f.windows.update(0.016f);
		}
		revision = f.right.revision();
		f.windows.update(0.016f);
		assertEquals(revision, f.right.revision());
	}

	@Test
	void discreteInputInvalidatesEveryWindow() {
		Fixture f = new Fixture();
		UiInputRouter router = new UiInputRouter(f.windows, new FocusStack());
		long left = f.left.revision();
		long right = f.right.revision();
		router.keyPressed(new KeyInput(KeyInput.KEY_TAB, 0, 0, false));
		assertNotEquals(left, f.left.revision());
		assertNotEquals(right, f.right.revision());
	}

	@Test
	void incrementalLayoutSkipsOnlyUnchangedWindows() {
		Fixture f = new Fixture();
		assertFalse(f.left.needsArrange(f.left.frame()));
		assertFalse(f.left.needsClip(f.windows.viewport()));

		f.label.text("A much longer label that measures differently");
		assertTrue(f.left.needsArrange(f.left.frame()));
		assertFalse(f.right.needsArrange(f.right.frame()));
		f.windows.layout();
		assertFalse(f.left.needsArrange(f.left.frame()));

		f.windows.setViewport(Rect.of(0.0f, 0.0f, 300.0f, 400.0f));
		assertTrue(f.right.needsClip(f.windows.viewport()));
	}

	@Test
	void customWidgetsKeepTheirWindowOutOfTheCache() {
		Fixture f = new Fixture();
		assertTrue(f.left.subtreeCacheSafe());
		f.left.add(new Widget("custom") {
			@Override
			public Size measure(Constraints constraints) {
				return constrain(constraints, 10.0f, 10.0f);
			}
		});
		assertFalse(f.left.subtreeCacheSafe());
		f.windows.layout();
		assertTrue(f.left.needsArrange(f.left.frame()), "custom widgets are always laid out");
		assertFalse(f.right.needsArrange(f.right.frame()));
	}
}
