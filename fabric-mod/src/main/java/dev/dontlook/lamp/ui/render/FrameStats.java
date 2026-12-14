package dev.dontlook.lamp.ui.render;

/** Lightweight per-extraction counters for debug overlays and profiling. */
public final class FrameStats {
	private long drawCalls;
	private long vertices;
	private long textQuads;
	private long textRuns;
	private long textBatches;
	private long scissorSwitches;
	private long startNanos;
	private long endNanos;

	public synchronized void begin() {
		drawCalls = 0L;
		vertices = 0L;
		textQuads = 0L;
		textRuns = 0L;
		textBatches = 0L;
		scissorSwitches = 0L;
		startNanos = System.nanoTime();
		endNanos = 0L;
	}

	public synchronized void end() {
		endNanos = System.nanoTime();
	}

	public synchronized void addRect(int quads) {
		drawCalls++;
		vertices += Math.max(0, quads) * 4L;
	}

	public synchronized void addText(int quads) {
		addTextState();
		addTextQuads(quads);
	}

	public synchronized void addTextState() {
		drawCalls++;
		textBatches++;
	}

	public synchronized void addTextQuads(int quads) {
		textRuns++;
		textQuads += Math.max(0, quads);
		vertices += Math.max(0, quads) * 4L;
	}

	public synchronized void scissorSwitch() {
		scissorSwitches++;
	}

	public synchronized Snapshot snapshot() {
		RenderStatePools.Stats pools = RenderStatePools.stats();
		return new Snapshot(
			drawCalls,
			vertices,
			textQuads,
			textRuns,
			textBatches,
			scissorSwitches,
			pools.sdf().acquired(),
			pools.text().acquired(),
			pools.sdf().allocated() + pools.text().allocated(),
			elapsedMillis()
		);
	}

	private long elapsedMillis() {
		if (startNanos == 0L) {
			return 0L;
		}
		long end = endNanos == 0L ? System.nanoTime() : endNanos;
		return Math.max(0L, (end - startNanos) / 1_000_000L);
	}

	public record Snapshot(
		long drawCalls,
		long vertices,
		long textQuads,
		long textRuns,
		long textBatches,
		long scissorSwitches,
		int sdfStates,
		int textStates,
		int pooledAllocations,
		long elapsedMillis
	) {
		public String f3Line() {
			return "Lamp: " + drawCalls + " states, " + vertices + " verts, "
				+ textQuads + " glyphs in " + textRuns + " runs/"
				+ textBatches + " batches, " + scissorSwitches + " clips, "
				+ pooledAllocations + " pool allocs, " + elapsedMillis + " ms";
		}
	}
}
