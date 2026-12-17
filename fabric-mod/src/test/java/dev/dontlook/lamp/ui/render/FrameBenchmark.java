package dev.dontlook.lamp.ui.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dontlook.lamp.ui.core.geom.Insets;
import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.input.FocusStack;
import dev.dontlook.lamp.ui.core.input.HoverRouter;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.input.UiInputRouter;
import dev.dontlook.lamp.ui.core.layout.Align;
import dev.dontlook.lamp.ui.core.render.SpriteSkin;
import dev.dontlook.lamp.ui.core.text.MsdfFont;
import dev.dontlook.lamp.ui.core.theme.ThemeManager;
import dev.dontlook.lamp.ui.core.theme.Themes;
import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.CollapsibleSection;
import dev.dontlook.lamp.ui.core.widget.ColorPicker;
import dev.dontlook.lamp.ui.core.widget.Dropdown;
import dev.dontlook.lamp.ui.core.widget.HStack;
import dev.dontlook.lamp.ui.core.widget.KeybindPicker;
import dev.dontlook.lamp.ui.core.widget.Label;
import dev.dontlook.lamp.ui.core.widget.ScrollContainer;
import dev.dontlook.lamp.ui.core.widget.Slider;
import dev.dontlook.lamp.ui.core.widget.TextInput;
import dev.dontlook.lamp.ui.core.widget.ToggleSwitch;
import dev.dontlook.lamp.ui.core.widget.VStack;
import dev.dontlook.lamp.ui.core.widget.Window;
import dev.dontlook.lamp.ui.core.window.WindowManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Repeatable CPU benchmark of one Lamp ClickGUI extraction frame, run through the
 * production {@link WidgetTreeRenderer} and {@link UiRenderer} against a recording
 * {@link GuiTarget}.
 *
 * <p>Timed per frame: theme/window animation update, {@code WindowManager.layout()},
 * {@code applyClip()}, widget-tree rendering into GUI element states, and
 * {@code buildVertices} of every emitted state into a BufferBuilder-like sink. That is
 * all of Lamp's per-frame CPU work; Minecraft's own sorting/upload is not included.</p>
 *
 * <p>Workload: six 300x500 category windows, 24 collapsible modules each (about 900
 * widgets), at 960x540 GUI units, GUI scale 2. A deterministic 600-frame session moves
 * the pointer, scrolls, drags a slider, toggles, types, drags a window and switches theme.</p>
 *
 * <p>Usage: {@code ./gradlew :fabric-mod:frameBenchmark --args="bench|golden-write|golden-check"}.</p>
 */
public final class FrameBenchmark {
	static final int FRAMES = 600;
	static final float WIDTH = 960.0f;
	static final float HEIGHT = 540.0f;
	static final float WINDOW_GUI_SCALE = 2.0f;
	static final Path GOLDEN = Path.of("src/test/resources/bench/golden-frames.txt");

	private FrameBenchmark() {
	}

	public static void main(String[] args) throws Exception {
		String mode = args.length == 0 ? "bench" : args[0];
		switch (mode) {
			case "bench" -> bench(args.length > 1 ? Integer.parseInt(args[1]) : 15,
				args.length > 2 && args[2].equals("xor") ? new XorSink() : new BufferSink(), false);
			case "surfaces" -> bench(args.length > 1 ? Integer.parseInt(args[1]) : 15, new BufferSink(), true);
			case "verify" -> {
				Session session = runSession(new HashSink(), true, true);
				System.out.printf("surface verify: %d reused window-frames re-checked, %d stale, %d redraws%n",
					session.verified, session.mismatches, session.redraws);
				if (session.mismatches != 0) {
					System.exit(1);
				}
			}
			case "golden-write" -> {
				Files.createDirectories(GOLDEN.getParent());
				Files.writeString(GOLDEN, String.join("\n", goldenLines()) + "\n");
				System.out.println("Wrote " + GOLDEN.toAbsolutePath());
			}
			case "golden-check" -> {
				int bad = goldenCheck();
				if (bad != 0) {
					System.err.println("GOLDEN MISMATCH in " + bad + " lines");
					System.exit(1);
				}
				System.out.println("Golden output identical (" + FRAMES + " frames)");
			}
			case "floor" -> floor();
			case "oracle" -> oracle(args.length > 1 ? Integer.parseInt(args[1]) : 11);
			case "profile" -> {
				long end = System.nanoTime() + Long.parseLong(args.length > 1 ? args[1] : "30") * 1_000_000_000L;
				while (System.nanoTime() < end) {
					runSession(new BufferSink());
				}
			}
			default -> throw new IllegalArgumentException(mode);
		}
	}

	static int goldenCheck() throws IOException {
		List<String> expected = Files.readAllLines(GOLDEN);
		List<String> actual = goldenLines();
		int bad = 0;
		for (int i = 0; i < Math.max(expected.size(), actual.size()); i++) {
			String e = i < expected.size() ? expected.get(i) : "<missing>";
			String a = i < actual.size() ? actual.get(i) : "<missing>";
			if (!e.equals(a)) {
				if (bad < 10) {
					System.err.println("line " + i + "\n  expected " + e + "\n  actual   " + a);
				}
				bad++;
			}
		}
		return bad;
	}

	static List<String> goldenLines() {
		HashSink sink = new HashSink();
		Session session = runSession(sink);
		List<String> lines = new ArrayList<>();
		for (int i = 0; i < FRAMES; i++) {
			lines.add(i + " " + Long.toHexString(session.frameHashes[i]) + " v=" + session.frameVertices[i]
				+ " s=" + session.frameStates[i]);
		}
		return lines;
	}

	/**
	 * Lower bound for the vertex stage: replays one frame's exact VertexConsumer call
	 * sequence (recorded from the real states) into the same sink, with no Lamp code.
	 */
	static void floor() {
		RecordingSink recorder = new RecordingSink();
		runSession(recorder);
		BufferSink sink = new BufferSink();
		long[] samples = new long[200];
		for (int i = 0; i < 2000 + samples.length; i++) {
			long start = System.nanoTime();
			for (int f = 0; f < 10; f++) {
				sink.beginFrame();
				recorder.replay(sink);
			}
			long elapsed = (System.nanoTime() - start) / 10;
			if (i >= 2000) {
				samples[i - 2000] = elapsed;
			}
		}
		System.out.printf("sink-only replay of final frame: median %.2f us/frame (%d calls, %d vertices) chk=%d%n",
			median(samples) / 1000.0, recorder.count, recorder.vertices(), sink.checksum());
	}

	/**
	 * What-if estimate for designs that need an API or output change (see PERF_LOG.md):
	 * frames whose golden output equals the previous frame's are treated as "clean", as a
	 * perfect invalidation system would see them. mode 0 = today; mode 1 = clean frames skip
	 * layout+render and resubmit the previous states (vertices still rebuilt); mode 2 = clean
	 * frames composite one cached quad (offscreen UI texture).
	 */
	static void oracle(int runs) {
		Session reference = runSession(new HashSink());
		boolean[] clean = new boolean[FRAMES];
		int cleanCount = 0;
		for (int f = 1; f < FRAMES; f++) {
			clean[f] = reference.frameHashes[f] == reference.frameHashes[f - 1];
			cleanCount += clean[f] ? 1 : 0;
		}
		System.out.printf("clean frames: %d / %d%n", cleanCount, FRAMES);
		BufferSink sink = new BufferSink();
		for (int mode = 0; mode < 3; mode++) {
			for (int i = 0; i < 6; i++) {
				runOracle(sink, clean, mode);
			}
			long[] totals = new long[runs];
			for (int r = 0; r < runs; r++) {
				totals[r] = runOracle(sink, clean, mode);
			}
			System.out.printf("  mode %d: median frame %.2f us%n", mode, median(totals) / 1000.0 / FRAMES);
		}
	}

	private static long runOracle(Sink sink, boolean[] clean, int mode) {
		MsdfFont font = loadFont();
		Scene scene = new Scene();
		BenchTarget target = new BenchTarget(font);
		WidgetTreeRenderer renderer = new WidgetTreeRenderer().surfaces(false);
		SdfRectState composite = new SdfRectState();
		List<GuiElementRenderState> previous = new ArrayList<>();
		float dt = 1.0f / 60.0f;
		long total = 0;
		for (int frame = 0; frame < FRAMES; frame++) {
			scene.script(frame);
			long start = System.nanoTime();
			scene.themes.update(dt);
			scene.windows.update(dt);
			sink.beginFrame();
			if (mode == 2 && clean[frame]) {
				composite.reset(null, target.pose, null, 0, 0, WIDTH, HEIGHT, 0, 0, 0, 0,
					-1, -1, 0, 0, 0, 0, 0, 0);
				sink.element(composite);
				composite.buildVertices(sink);
			} else if (mode == 1 && clean[frame]) {
				for (GuiElementRenderState state : previous) {
					sink.element(state);
					state.buildVertices(sink);
				}
			} else {
				UiRenderer.beginFrame();
				target.elements.clear();
				UiRenderer ui = new UiRenderer(target, 1.0f);
				ui.background(scene.themes.tokens().background());
				scene.windows.layout();
				scene.windows.applyClip();
				renderer.render(ui, scene.windows, scene.themes.tokens());
				for (GuiElementRenderState state : target.elements) {
					sink.element(state);
					state.buildVertices(sink);
				}
				UiRenderer.endFrame();
				previous.clear();
				previous.addAll(target.elements);
			}
			total += System.nanoTime() - start;
		}
		return total;
	}

	static void bench(int runs, Sink sink, boolean surfaces) {
		int warmup = 8;
		long[] totals = new long[runs];
		long[] p99s = new long[runs];
		long[][] stages = new long[4][runs];
		for (int i = 0; i < warmup; i++) {
			runSession(sink, surfaces, false);
		}
		Session last = null;
		for (int r = 0; r < runs; r++) {
			Session session = runSession(sink, surfaces, false);
			totals[r] = session.totalNanos;
			long[] sorted = session.frameNanos.clone();
			Arrays.sort(sorted);
			p99s[r] = sorted[(int) (sorted.length * 0.99)];
			for (int s = 0; s < 4; s++) {
				stages[s][r] = session.stageNanos[s];
			}
			last = session;
		}
		long[] sortedTotals = totals.clone();
		Arrays.sort(sortedTotals);
		long median = sortedTotals[runs / 2];
		System.out.printf(
			"frameBenchmark runs=%d frames/run=%d%n  median frame = %.2f us  (min %.2f, max %.2f, spread %.1f%%)%n"
				+ "  median p99 frame = %.2f us%n  states/frame=%d vertices/frame=%d sink=%d%n",
			runs, FRAMES,
			median / 1000.0 / FRAMES,
			sortedTotals[0] / 1000.0 / FRAMES,
			sortedTotals[runs - 1] / 1000.0 / FRAMES,
			100.0 * (sortedTotals[runs - 1] - sortedTotals[0]) / median,
			median(p99s) / 1000.0,
			last.frameStates[FRAMES - 1], last.frameVertices[FRAMES - 1], sink.checksum()
		);
		if (surfaces) {
			System.out.printf("  window surfaces: %d redraws in %d frames (%.2f per frame)%n",
				last.redraws, FRAMES, last.redraws / (double) FRAMES);
		}
		String[] names = {"update", "layout+clip", "render(states)", "buildVertices"};
		for (int s = 0; s < 4; s++) {
			System.out.printf("  %-15s %8.2f us/frame%n", names[s], median(stages[s]) / 1000.0 / FRAMES);
		}
	}

	private static long median(long[] values) {
		long[] copy = values.clone();
		Arrays.sort(copy);
		return copy[copy.length / 2];
	}

	// ---------------------------------------------------------------- session

	static final class Session {
		final long[] frameNanos = new long[FRAMES];
		final long[] frameHashes = new long[FRAMES];
		final int[] frameVertices = new int[FRAMES];
		final int[] frameStates = new int[FRAMES];
		final long[] stageNanos = new long[4];
		long totalNanos;
		long redraws;
		long verified;
		long mismatches;
	}

	static MsdfFont loadFont() {
		try (InputStream in = FrameBenchmark.class.getResourceAsStream("/assets/lamp/font/noto_sans.json")) {
			if (in == null) {
				throw new IllegalStateException("noto_sans.json not on classpath");
			}
			return MsdfFont.parse(new InputStreamReader(in, StandardCharsets.UTF_8));
		} catch (IOException exception) {
			throw new IllegalStateException(exception);
		}
	}

	/** Builds a fresh scene and font (nothing is shared across runs) and plays the scripted session. */
	static Session runSession(Sink sink) {
		return runSession(sink, false, false);
	}

	/**
	 * With {@code surfaces}, windows go through {@link WindowSurface}s: an unchanged
	 * window costs one composite quad, a changed one is captured and its states are
	 * tessellated into the sink exactly as the direct path does (standing in for the
	 * offscreen redraw).
	 */
	static Session runSession(Sink sink, boolean surfaces, boolean verify) {
		MsdfFont font = loadFont();
		Scene scene = new Scene();
		BenchTarget target = new BenchTarget(font);
		WidgetTreeRenderer renderer = new WidgetTreeRenderer().surfaces(surfaces).verifySurfaces(verify);
		Session session = new Session();
		float dt = 1.0f / 60.0f;
		long start = System.nanoTime();
		for (int frame = 0; frame < FRAMES; frame++) {
			scene.script(frame);
			long frameStart = System.nanoTime();

			scene.themes.update(dt);
			scene.windows.update(dt);
			long t1 = System.nanoTime();
			UiRenderer.beginFrame();
			target.elements.clear();
			sink.beginFrame();
			UiRenderer ui = new UiRenderer(target, 1.0f);
			ui.background(scene.themes.tokens().background());
			scene.windows.layout();
			scene.windows.applyClip();
			long t2 = System.nanoTime();
			renderer.render(ui, scene.windows, scene.themes.tokens());
			long t3 = System.nanoTime();
			for (GuiElementRenderState state : target.elements) {
				sink.element(state);
				state.buildVertices(sink);
			}
			UiRenderer.endFrame();

			long frameEnd = System.nanoTime();
			session.frameNanos[frame] = frameEnd - frameStart;
			session.stageNanos[0] += t1 - frameStart;
			session.stageNanos[1] += t2 - t1;
			session.stageNanos[2] += t3 - t2;
			session.stageNanos[3] += frameEnd - t3;
			session.frameHashes[frame] = sink.frameHash() ^ target.callHash;
			session.frameVertices[frame] = sink.vertices();
			session.frameStates[frame] = target.elements.size();
			target.callHash = 0;
		}
		session.redraws = target.redraws;
		session.verified = renderer.verifiedWindowFrames();
		session.mismatches = renderer.verifyMismatches();
		session.totalNanos = 0;
		for (long nanos : session.frameNanos) {
			session.totalNanos += nanos;
		}
		if (System.nanoTime() - start < 0) {
			throw new AssertionError();
		}
		return session;
	}

	/** The scripted ClickGUI. Mirrors the shape of a real multi-category client menu. */
	static final class Scene {
		static final String[] CATEGORIES = {"Combat", "Movement", "Render", "Player", "World", "Miscellaneous"};
		static final String[] MODULES = {
			"Aim Assist", "Auto Clicker", "Velocity", "Reach Display", "Criticals", "Hit Effects",
			"Sprint", "Step Assist", "Elytra Tweaks", "Freelook", "Zoom", "Fullbright",
			"Block Outline", "Entity Glow", "Waypoints", "Minimap", "Armor HUD", "Potion HUD",
			"Chat Filter", "Auto Respawn", "Item Tooltips", "Crosshair", "Keystrokes", "Coordinates"
		};

		final WindowManager windows = new WindowManager();
		final FocusStack focus = new FocusStack();
		final ThemeManager themes = new ThemeManager();
		final HoverRouter hover = new HoverRouter(windows);
		long clock;
		final UiInputRouter router = new UiInputRouter(windows, focus, () -> clock);
		final List<ScrollContainer> scrolls = new ArrayList<>();
		final List<Slider> sliders = new ArrayList<>();
		final List<ToggleSwitch> toggles = new ArrayList<>();
		final List<TextInput> inputs = new ArrayList<>();
		final List<CollapsibleSection> sections = new ArrayList<>();
		float mouseX;
		float mouseY;

		Scene() {
			windows.setViewport(new Rect(0.0f, 0.0f, WIDTH, HEIGHT));
			for (int c = 0; c < CATEGORIES.length; c++) {
				String cat = CATEGORIES[c].toLowerCase();
				Window window = new Window("cat." + cat, CATEGORIES[c], 300.0f, 500.0f);
				window.setPosition(10.0f + (c % 3) * 315.0f, 10.0f + (c / 3) * 40.0f);
				ScrollContainer scroll = window.add(new ScrollContainer(cat + ".scroll"));
				scrolls.add(scroll);
				VStack content = scroll.content(new VStack(cat + ".content").gap(6.0f).padding(Insets.all(8.0f)));
				content.add(new Label(cat + ".heading", CATEGORIES[c] + " modules").fontSize(15.0f).bold(true));
				content.add(new Label(cat + ".hint", "Click a module to configure it").muted(true));
				TextInput search = content.add(new TextInput(cat + ".search", "").placeholder("Search " + cat + "..."));
				inputs.add(search);
				for (int m = 0; m < 24; m++) {
					String name = MODULES[(m + c * 5) % MODULES.length];
					String id = cat + ".m" + m;
					CollapsibleSection section = content.add(new CollapsibleSection(id, name, m % 3 == 0));
					sections.add(section);
					ToggleSwitch toggle = section.add(new ToggleSwitch(id + ".enabled", "Enabled", m % 2 == 0));
					toggles.add(toggle);
					Slider slider = section.add(new Slider(id + ".strength", "Strength", 0.0f, 10.0f, 0.1f, (m * 37 % 100) / 10.0f));
					sliders.add(slider);
					section.add(new Dropdown(id + ".mode")
						.options(List.of("Legit", "Blatant", "Smooth", "Custom"))
						.selected(m % 2 == 0 ? "Legit" : "Smooth")
						.manager(windows));
					if (m % 4 == 1) {
						section.add(new KeybindPicker(id + ".key", "Keybind",
							new KeybindPicker.Binding(KeybindPicker.Type.KEY, 65 + m)));
					}
					if (m % 6 == 2) {
						section.add(new ColorPicker(id + ".color", 0xFF000000 | (m * 0x13579B)).manager(windows));
					}
					if (m % 5 == 3) {
						section.add(new Label(id + ".desc",
							"Adjusts " + name.toLowerCase() + " behaviour; values persist.").muted(true));
					}
				}
				HStack row = content.add(new HStack(cat + ".actions").gap(6.0f).crossAlign(Align.CENTER));
				row.add(new Button(cat + ".enable_all", "Enable all"));
				row.add(new Button(cat + ".disable_all", "Disable all"));
				row.add(new Button(cat + ".reset", "Reset"));
				windows.add(window);
			}
			windows.layout();
		}

		private PointerEvent at(float x, float y) {
			mouseX = x;
			mouseY = y;
			return new PointerEvent(x, y, PointerButton.LEFT, 0);
		}

		private void moveTo(float x, float y) {
			mouseX = x;
			mouseY = y;
			hover.mouseMoved(x, y);
		}

		/** Deterministic input for frame {@code frame}, applied before the frame is extracted. */
		void script(int frame) {
			clock += 16_666_667L;
			// Continuous pointer motion over the windows (hover states + hit tests).
			double t = frame / 60.0;
			moveTo((float) (WIDTH * (0.5 + 0.45 * Math.sin(t * 1.3))), (float) (HEIGHT * (0.5 + 0.4 * Math.sin(t * 2.1 + 0.7))));

			if (frame % 90 == 45) {
				ScrollContainer scroll = scrolls.get((frame / 90) % scrolls.size());
				Rect b = scroll.bounds();
				router.scroll(at(b.x() + 20, b.y() + 20), frame % 180 == 45 ? -3.0f : 2.0f);
			}
			if (frame == 120) {
				CollapsibleSection section = sections.get(1);
				Rect h = section.headerBounds();
				router.mousePressed(at(h.x() + 30, (h.y() + h.height() * 0.5f)));
				router.mouseReleased(at(h.x() + 30, (h.y() + h.height() * 0.5f)));
			}
			if (frame >= 150 && frame <= 190) {
				Slider slider = sliders.get(0);
				Rect track = slider.trackBounds();
				float x = track.x() + track.width() * (frame - 150) / 40.0f;
				if (frame == 150) {
					router.mousePressed(at(track.x() + 1, (track.y() + track.height() * 0.5f)));
				} else if (frame == 190) {
					router.mouseReleased(at(x, (track.y() + track.height() * 0.5f)));
				} else {
					router.mouseDragged(at(x, (track.y() + track.height() * 0.5f)));
				}
			}
			if (frame == 220) {
				ToggleSwitch toggle = toggles.get(24 * 4);
				Rect b = toggle.trackBounds();
				router.mousePressed(at((b.x() + b.width() * 0.5f), (b.y() + b.height() * 0.5f)));
				router.mouseReleased(at((b.x() + b.width() * 0.5f), (b.y() + b.height() * 0.5f)));
			}
			if (frame == 260) {
				TextInput input = inputs.get(2);
				Rect b = input.bounds();
				router.mousePressed(at(b.x() + 10, (b.y() + b.height() * 0.5f)));
				router.mouseReleased(at(b.x() + 10, (b.y() + b.height() * 0.5f)));
			}
			if (frame > 260 && frame <= 290) {
				router.charTyped("velocity sprint"
					.charAt((frame - 261) % 15));
			}
			if (frame == 330) {
				themes.setTheme(Themes.CLEAN_LIGHT);
			}
			if (frame >= 400 && frame <= 440) {
				Window window = windows.windows().get(0);
				Rect h = window.headerBounds();
				if (frame == 400) {
					router.mousePressed(at(h.x() + 60, (h.y() + h.height() * 0.5f)));
				} else if (frame == 440) {
					router.mouseReleased(at(mouseX, mouseY));
				} else {
					router.mouseDragged(at(h.x() + 60 + 2.0f, (h.y() + h.height() * 0.5f) + 1.0f));
				}
			}
			if (frame == 480) {
				themes.setTheme(Themes.FROSTED_GLASS);
			}
		}
	}

	// ---------------------------------------------------------------- target + sinks

	static final class BenchTarget implements GuiTarget {
		final List<GuiElementRenderState> elements = new ArrayList<>();
		final MsdfFont font;
		final Matrix3x2f pose = new Matrix3x2f();
		long callHash;

		BenchTarget(MsdfFont font) {
			this.font = font;
		}

		private void mix(long value) {
			callHash = (callHash ^ value) * 0x100000001B3L + 0x9E3779B97F4A7C15L;
		}

		@Override
		public GuiGraphicsExtractor graphics() {
			return null;
		}

		@Override
		public int guiWidth() {
			return (int) WIDTH;
		}

		@Override
		public int guiHeight() {
			return (int) HEIGHT;
		}

		@Override
		public float windowGuiScale() {
			return WINDOW_GUI_SCALE;
		}

		@Override
		public Matrix3x2fc pose() {
			return pose;
		}

		@Override
		public void addGuiElement(GuiElementRenderState state) {
			elements.add(state);
		}

		long redraws;

		@Override
		public void addWindowSurface(WindowSurface surface) {
			elements.add(new SurfaceComposite(surface));
		}

		/** Headless stand-in for WindowSurfaceRenderer.prepare plus its composite blit. */
		final class SurfaceComposite implements GuiElementRenderState {
			private final WindowSurface surface;
			private final ScreenRectangle bounds;

			SurfaceComposite(WindowSurface surface) {
				this.surface = surface;
				this.bounds = new ScreenRectangle(
					surface.x0(), surface.y0(), surface.x1() - surface.x0(), surface.y1() - surface.y0()
				);
			}

			@Override
			public void buildVertices(VertexConsumer out) {
				if (surface.redrawPending()) {
					redraws++;
					if (Boolean.getBoolean("lamp.bench.trace")) {
						System.out.println("redraw " + bounds);
					}
					List<GuiElementRenderState> states = surface.states();
					for (int i = 0, n = states.size(); i < n; i++) {
						GuiElementRenderState state = states.get(i);
						((Sink) out).element(state);
						state.buildVertices(out);
					}
					surface.redrawn();
				}
				out.addVertex(surface.x0(), surface.y0(), 0.0f).setUv(0.0f, 1.0f).setColor(-1);
				out.addVertex(surface.x0(), surface.y1(), 0.0f).setUv(0.0f, 0.0f).setColor(-1);
				out.addVertex(surface.x1(), surface.y1(), 0.0f).setUv(1.0f, 0.0f).setColor(-1);
				out.addVertex(surface.x1(), surface.y0(), 0.0f).setUv(1.0f, 1.0f).setColor(-1);
			}

			@Override
			public GuiPipeline pipeline() {
				return null;
			}

			@Override
			public TextureSetup textureSetup() {
				return null;
			}

			@Override
			public ScreenRectangle scissorArea() {
				return null;
			}

			@Override
			public ScreenRectangle bounds() {
				return bounds;
			}
		}

		@Override
		public void enableScissor(int left, int top, int right, int bottom) {
			mix(1);
			mix(left);
			mix(top);
			mix(right);
			mix(bottom);
		}

		@Override
		public void disableScissor() {
			mix(2);
		}

		@Override
		public void fill(int x0, int y0, int x1, int y1, int argb) {
			mix(3);
			mix(x0);
			mix(y1);
			mix(argb);
		}

		@Override
		public void vanillaText(String value, int x, int y, int argb) {
			mix(4);
			mix(value.hashCode());
			mix(x);
			mix(y);
			mix(argb);
		}

		@Override
		public void blit(Identifier texture, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
			mix(5);
		}

		@Override
		public void blitSkin(SpriteSkin skin, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
			mix(6);
		}

		@Override
		public MsdfFont font() {
			return font;
		}

		@Override
		public TextureSetup fontTexture() {
			return null;
		}

		@Override
		public GuiPipeline sdfPipeline() {
			return null;
		}

		@Override
		public GuiPipeline textPipeline() {
			return null;
		}
	}

	abstract static class Sink implements VertexConsumer {
		abstract void beginFrame();

		abstract void element(GuiElementRenderState state);

		abstract long frameHash();

		abstract int vertices();

		long checksum() {
			return 0;
		}

		@Override
		public VertexConsumer setColor(int r, int g, int b, int a) {
			return setColor((a << 24) | (r << 16) | (g << 8) | b);
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			throw new UnsupportedOperationException("normals are never written by GUI states");
		}
	}

	/** BufferBuilder stand-in: writes each attribute into a reusable int buffer. */
	static final class BufferSink extends Sink {
		private int[] buffer = new int[1 << 16];
		private int cursor;
		private int vertexCount;
		private long checksum;

		private void put(int value) {
			if (cursor == buffer.length) {
				buffer = Arrays.copyOf(buffer, buffer.length * 2);
			}
			buffer[cursor++] = value;
		}

		@Override
		void beginFrame() {
			checksum += cursor;
			cursor = 0;
			vertexCount = 0;
		}

		@Override
		void element(GuiElementRenderState state) {
			ScreenRectangle s = state == null ? null : state.scissorArea();
			put(s == null ? -1 : s.left());
		}

		@Override
		long frameHash() {
			return 0;
		}

		@Override
		int vertices() {
			return vertexCount;
		}

		@Override
		long checksum() {
			return checksum + buffer[0];
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			vertexCount++;
			put(Float.floatToRawIntBits(x));
			put(Float.floatToRawIntBits(y));
			put(Float.floatToRawIntBits(z));
			return this;
		}

		@Override
		public VertexConsumer setColor(int argb) {
			put(argb);
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			put(Float.floatToRawIntBits(u));
			put(Float.floatToRawIntBits(v));
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			put(u);
			put(v);
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			put(u);
			put(v);
			return this;
		}

		@Override
		public VertexConsumer setUv3(float u, float v) {
			put(Float.floatToRawIntBits(u));
			put(Float.floatToRawIntBits(v));
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float width) {
			put(Float.floatToRawIntBits(width));
			return this;
		}
	}

	/** Cheapest non-eliminable consumer: folds every attribute into one register-like field. */
	static final class XorSink extends Sink {
		private long acc;
		private int vertexCount;

		@Override
		void beginFrame() {
			vertexCount = 0;
		}

		@Override
		void element(GuiElementRenderState state) {
			acc += state.hashCode();
		}

		@Override
		long frameHash() {
			return 0;
		}

		@Override
		int vertices() {
			return vertexCount;
		}

		@Override
		long checksum() {
			return acc;
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			vertexCount++;
			acc = acc * 31 + Float.floatToRawIntBits(x) + Float.floatToRawIntBits(y) * 7 + Float.floatToRawIntBits(z);
			return this;
		}

		@Override
		public VertexConsumer setColor(int argb) {
			acc = acc * 31 + argb;
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			acc = acc * 31 + Float.floatToRawIntBits(u) + Float.floatToRawIntBits(v) * 7;
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			acc = acc * 31 + u + v * 7;
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			acc = acc * 31 + u + v * 7;
			return this;
		}

		@Override
		public VertexConsumer setUv3(float u, float v) {
			acc = acc * 31 + Float.floatToRawIntBits(u) + Float.floatToRawIntBits(v) * 7;
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float width) {
			acc = acc * 31 + Float.floatToRawIntBits(width);
			return this;
		}
	}

	/** Records the final frame's VertexConsumer calls as (opcode, a, b, c) for replay. */
	static final class RecordingSink extends Sink {
		int[] ops = new int[1 << 18];
		int count;
		int vertexCount;

		private void rec(int op, int a, int b, int c) {
			if (count * 4 + 4 > ops.length) {
				ops = Arrays.copyOf(ops, ops.length * 2);
			}
			ops[count * 4] = op;
			ops[count * 4 + 1] = a;
			ops[count * 4 + 2] = b;
			ops[count * 4 + 3] = c;
			count++;
		}

		@Override
		void beginFrame() {
			count = 0;
			vertexCount = 0;
		}

		@Override
		void element(GuiElementRenderState state) {
			ScreenRectangle s = state.scissorArea();
			rec(0, s == null ? -1 : s.left(), 0, 0);
		}

		@Override
		long frameHash() {
			return 0;
		}

		@Override
		int vertices() {
			return vertexCount;
		}

		void replay(Sink sink) {
			int[] o = ops;
			for (int i = 0; i < count; i++) {
				int a = o[i * 4 + 1];
				int b = o[i * 4 + 2];
				int c = o[i * 4 + 3];
				switch (o[i * 4]) {
					case 0 -> sink.element(null);
					case 1 -> sink.addVertex(Float.intBitsToFloat(a), Float.intBitsToFloat(b), Float.intBitsToFloat(c));
					case 2 -> sink.setColor(a);
					case 3 -> sink.setUv(Float.intBitsToFloat(a), Float.intBitsToFloat(b));
					case 4 -> sink.setUv1(a, b);
					case 5 -> sink.setUv2(a, b);
					case 6 -> sink.setUv3(Float.intBitsToFloat(a), Float.intBitsToFloat(b));
					default -> sink.setLineWidth(Float.intBitsToFloat(a));
				}
			}
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			vertexCount++;
			rec(1, Float.floatToRawIntBits(x), Float.floatToRawIntBits(y), Float.floatToRawIntBits(z));
			return this;
		}

		@Override
		public VertexConsumer setColor(int argb) {
			rec(2, argb, 0, 0);
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			rec(3, Float.floatToRawIntBits(u), Float.floatToRawIntBits(v), 0);
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			rec(4, u, v, 0);
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			rec(5, u, v, 0);
			return this;
		}

		@Override
		public VertexConsumer setUv3(float u, float v) {
			rec(6, Float.floatToRawIntBits(u), Float.floatToRawIntBits(v), 0);
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float width) {
			rec(7, Float.floatToRawIntBits(width), 0, 0);
			return this;
		}
	}

	/** Golden sink: order-sensitive hash of every state's metadata and every vertex attribute. */
	static final class HashSink extends Sink {
		private long hash;
		private int vertexCount;

		private void mix(long value) {
			hash = (hash ^ value) * 0x100000001B3L;
			hash ^= hash >>> 29;
		}

		private void mixf(float value) {
			mix(Float.floatToRawIntBits(value));
		}

		@Override
		void beginFrame() {
			hash = 0xCBF29CE484222325L;
			vertexCount = 0;
		}

		@Override
		void element(GuiElementRenderState state) {
			mix(state.getClass().getName().hashCode());
			mix(state.pipeline() == null ? 0 : 1);
			ScreenRectangle s = state.scissorArea();
			if (s == null) {
				mix(-1);
			} else {
				mix(s.left());
				mix(s.top());
				mix(s.width());
				mix(s.height());
			}
			ScreenRectangle b = state.bounds();
			if (b == null) {
				mix(-2);
			} else {
				mix(b.left());
				mix(b.top());
				mix(b.width());
				mix(b.height());
			}
		}

		@Override
		long frameHash() {
			return hash;
		}

		@Override
		int vertices() {
			return vertexCount;
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			vertexCount++;
			mix(10);
			mixf(x);
			mixf(y);
			mixf(z);
			return this;
		}

		@Override
		public VertexConsumer setColor(int argb) {
			mix(11);
			mix(argb);
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			mix(12);
			mixf(u);
			mixf(v);
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			mix(13);
			mix(u);
			mix(v);
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			mix(14);
			mix(u);
			mix(v);
			return this;
		}

		@Override
		public VertexConsumer setUv3(float u, float v) {
			mix(15);
			mixf(u);
			mixf(v);
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float width) {
			mix(16);
			mixf(width);
			return this;
		}
	}
}
