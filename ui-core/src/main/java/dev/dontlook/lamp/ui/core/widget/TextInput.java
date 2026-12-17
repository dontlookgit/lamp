package dev.dontlook.lamp.ui.core.widget;

import dev.dontlook.lamp.ui.core.geom.Rect;
import dev.dontlook.lamp.ui.core.geom.Size;
import dev.dontlook.lamp.ui.core.input.Focusable;
import dev.dontlook.lamp.ui.core.input.KeyInput;
import dev.dontlook.lamp.ui.core.input.PointerButton;
import dev.dontlook.lamp.ui.core.input.PointerEvent;
import dev.dontlook.lamp.ui.core.input.PreeditEvent;
import dev.dontlook.lamp.ui.core.layout.Constraints;
import dev.dontlook.lamp.ui.core.text.BidiTextOrder;
import dev.dontlook.lamp.ui.core.text.TextMetrics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntPredicate;

/**
 * Single-line text editor. Caret and selection indices are UTF-16 offsets, but
 * cursor movement and deletion operate on code-point boundaries so surrogate
 * pairs are never split by keyboard commands.
 */
public final class TextInput extends Widget implements Focusable {
	private static final float HORIZONTAL_PADDING = 8.0f;
	private static final Clipboard MEMORY_CLIPBOARD = new MemoryClipboard();
	private record VisualCaret(int index, float x) {
	}

	/** Adapter for the platform clipboard; Fabric supplies the Minecraft implementation. */
	public interface Clipboard {
		String get();

		void set(String value);
	}

	private String text;
	private String placeholder;
	private float fontSize = 11.0f;
	private int maxLength = Integer.MAX_VALUE;
	private IntPredicate filter;
	private Clipboard clipboard = MEMORY_CLIPBOARD;
	private Consumer<String> onChanged;

	private int caret;
	private int selectionAnchor;
	private float scrollOffset;
	private boolean focused;
	private boolean hovered;
	private boolean pointerSelecting;
	private boolean composing;
	private String preeditText = "";
	private int preeditCaret;
	private int preeditSelectionStart;
	private int preeditSelectionEnd;
	private int compositionStart;
	private int compositionEnd;

	public TextInput(String id) {
		this(id, "");
	}

	public TextInput(String id, String initialText) {
		super(id);
		text = initialText == null ? "" : initialText;
		selectionAnchor = text.length();
		caret = text.length();
	}

	public TextInput text(String value) {
		invalidate();
		replaceProgrammaticText(value);
		return this;
	}

	public String text() {
		return text;
	}

	public TextInput value(String value) {
		invalidate();
		return text(value);
	}

	public String value() {
		return text;
	}

	public TextInput onChanged(Consumer<String> listener) {
		invalidate();
		onChanged = listener;
		return this;
	}

	public TextInput placeholder(String value) {
		invalidate();
		placeholder = value == null || value.isEmpty() ? null : value;
		return this;
	}

	public String placeholder() {
		return placeholder;
	}

	public TextInput fontSize(float value) {
		invalidate();
		fontSize = Math.max(1.0f, value);
		ensureCaretVisible();
		return this;
	}

	public float fontSize() {
		return fontSize;
	}

	public TextInput maxLength(int value) {
		invalidate();
		if (value < 0) {
			throw new IllegalArgumentException("TextInput maxLength must be >= 0");
		}
		maxLength = value;
		replaceProgrammaticText(text);
		return this;
	}

	public int maxLength() {
		return maxLength;
	}

	/** Filters inserted code points. Changing the filter also sanitises the current value. */
	public TextInput filter(IntPredicate value) {
		invalidate();
		filter = value;
		replaceProgrammaticText(text);
		return this;
	}

	public IntPredicate filter() {
		return filter;
	}

	public TextInput clipboard(Clipboard value) {
		invalidate();
		clipboard = value == null ? MEMORY_CLIPBOARD : value;
		return this;
	}

	public Clipboard clipboard() {
		return clipboard;
	}

	public int caretIndex() {
		return caret;
	}

	public int selectionStart() {
		return Math.min(caret, selectionAnchor);
	}

	public int selectionEnd() {
		return Math.max(caret, selectionAnchor);
	}

	public boolean hasSelection() {
		return selectionStart() != selectionEnd();
	}

	public float scrollOffset() {
		return scrollOffset;
	}

	public boolean focused() {
		return focused;
	}

	public boolean composing() {
		return composing;
	}

	public String preeditText() {
		return preeditText;
	}

	public int preeditCaretIndex() {
		return preeditCaret;
	}

	public int preeditSelectionStart() {
		return preeditSelectionStart;
	}

	public int preeditSelectionEnd() {
		return preeditSelectionEnd;
	}

	public String preeditSelectedText() {
		int start = Math.min(preeditSelectionStart, preeditSelectionEnd);
		int end = Math.max(preeditSelectionStart, preeditSelectionEnd);
		return preeditText.substring(start, end);
	}

	/** Committed logical range replaced when the current composition is committed. */
	public int compositionStart() {
		return composing ? compositionStart : caret;
	}

	public int compositionEnd() {
		return composing ? compositionEnd : caret;
	}

	public boolean hovered() {
		return hovered;
	}

	public TextInput setHovered(boolean value) {
		if (hovered != value) {
			invalidate();
		}
		hovered = value;
		return this;
	}

	public boolean pointerSelecting() {
		return pointerSelecting;
	}

	/** Text-only inner bounds, excluding horizontal padding. */
	public Rect textBounds() {
		float width = Math.max(0.0f, bounds.width() - HORIZONTAL_PADDING * 2.0f);
		return new Rect(
			bounds.x() + HORIZONTAL_PADDING,
			bounds.y(),
			width,
			bounds.height()
		);
	}

	public float caretX() {
		return textBounds().x() + caretVisualPosition(caret).x() - scrollOffset;
	}

	/** Candidate caret position for drawing the transient IME caret. */
	public float preeditCaretX() {
		return composing ? preeditSelectionX(preeditCaret) : caretX();
	}

	public float preeditSelectionLeftX() {
		return preeditSelectionX(Math.min(preeditSelectionStart, preeditSelectionEnd));
	}

	public float preeditSelectionRightX() {
		return preeditSelectionX(Math.max(preeditSelectionStart, preeditSelectionEnd));
	}

	public float selectionLeftX() {
		float start = caretVisualPosition(selectionStart()).x();
		float end = caretVisualPosition(selectionEnd()).x();
		return textBounds().x() + Math.min(start, end) - scrollOffset;
	}

	public float selectionRightX() {
		float start = caretVisualPosition(selectionStart()).x();
		float end = caretVisualPosition(selectionEnd()).x();
		return textBounds().x() + Math.max(start, end) - scrollOffset;
	}

	public String selectedText() {
		return text.substring(selectionStart(), selectionEnd());
	}

	public boolean selectAll() {
		invalidate();
		if (text.isEmpty()) {
			return false;
		}
		selectionAnchor = 0;
		caret = text.length();
		ensureCaretVisible();
		return true;
	}

	@Override
	public String displayText() {
		return text;
	}

	@Override
	public Size measure(Constraints constraints) {
		float textWidth = Math.max(
			TextMetrics.APPROXIMATE.width(text, fontSize),
			placeholder == null ? 0.0f : TextMetrics.APPROXIMATE.width(placeholder, fontSize)
		);
		float width = Math.max(160.0f, textWidth + HORIZONTAL_PADDING * 2.0f);
		float height = TextMetrics.APPROXIMATE.lineHeight(fontSize) + 10.0f;
		return constrain(constraints, width, height);
	}

	@Override
	public void arrange(Rect newBounds) {
		super.arrange(newBounds);
		ensureCaretVisible();
	}

	@Override
	public boolean onPointerDown(PointerEvent event) {
		invalidate();
		if (!enabled() || event.button() != PointerButton.LEFT) {
			return false;
		}
		clearComposition();
		pointerSelecting = true;
		setCaret(caretAt(event.x()), event.shiftDown());
		return true;
	}

	@Override
	public boolean onPointerDrag(PointerEvent event) {
		invalidate();
		if (!pointerSelecting || !enabled()) {
			return false;
		}
		setCaret(caretAt(event.x()), true);
		return true;
	}

	@Override
	public boolean onPointerUp(PointerEvent event) {
		invalidate();
		boolean handled = pointerSelecting;
		pointerSelecting = false;
		return handled;
	}

	@Override
	public boolean onDoubleClick(PointerEvent event) {
		invalidate();
		if (!enabled() || event.button() != PointerButton.LEFT) {
			return false;
		}
		int position = caretAt(event.x());
		selectWordAt(position);
		return true;
	}

	@Override
	public boolean onKeyPressed(KeyInput event) {
		invalidate();
		if (!enabled() || !focused) {
			return false;
		}

		if (composing && event.key() == KeyInput.KEY_ESCAPE) {
			return onPreeditCancelled();
		}

		if (event.controlDown()) {
			if (event.key() == KeyInput.KEY_A) {
				return selectAll();
			}
			if (event.key() == KeyInput.KEY_C) {
				return copySelection();
			}
			if (event.key() == KeyInput.KEY_V) {
				return paste();
			}
			if (event.key() == KeyInput.KEY_X) {
				return cutSelection();
			}
		}

		return switch (event.key()) {
			case KeyInput.KEY_LEFT -> moveHorizontal(false, event.shiftDown());
			case KeyInput.KEY_RIGHT -> moveHorizontal(true, event.shiftDown());
			case KeyInput.KEY_HOME -> moveCaret(0, event.shiftDown());
			case KeyInput.KEY_END -> moveCaret(text.length(), event.shiftDown());
			case KeyInput.KEY_BACKSPACE -> backspace();
			case KeyInput.KEY_DELETE -> delete();
			default -> false;
		};
	}

	@Override
	public boolean onCharTyped(char character) {
		invalidate();
		return onCodePointTyped(character);
	}

	@Override
	public boolean onCodePointTyped(int codePoint) {
		invalidate();
		if (!enabled() || !focused || composing || Character.isISOControl(codePoint)) {
			return false;
		}
		if (!Character.isValidCodePoint(codePoint) || !accepts(codePoint)) {
			announceAccessibility("Character rejected");
			return false;
		}
		return insertCodePoint(codePoint);
	}

	@Override
	public boolean onPreeditChanged(PreeditEvent event) {
		invalidate();
		if (!enabled() || !focused || event == null) {
			return false;
		}
		if (event.text().isEmpty()) {
			boolean wasComposing = composing;
			clearComposition();
			return wasComposing;
		}
		if (!composing) {
			compositionStart = selectionStart();
			compositionEnd = selectionEnd();
			composing = true;
		}
		preeditText = event.text();
		preeditCaret = event.caret();
		preeditSelectionStart = event.selectionStart();
		preeditSelectionEnd = event.selectionEnd();
		ensureCaretVisible();
		return true;
	}

	@Override
	public boolean onPreeditCommitted(String committedText) {
		invalidate();
		if (!enabled() || !focused || !composing) {
			return false;
		}
		String candidate = committedText == null ? preeditText : committedText;
		int start = compositionStart;
		int end = compositionEnd;
		clearComposition();
		int available = maxLength == Integer.MAX_VALUE
			? Integer.MAX_VALUE
			: Math.max(0, maxLength - codePointCountWithoutRange(start, end));
		String sanitized = truncateCodePoints(sanitize(candidate), available);
		if (!candidate.isEmpty() && sanitized.isEmpty()) {
			announceAccessibility("Input rejected");
			return true;
		}
		return replaceSelection(sanitized, start, end);
	}

	@Override
	public boolean onPreeditCancelled() {
		boolean wasComposing = composing;
		clearComposition();
		return wasComposing;
	}

	@Override
	public void onFocusGained() {
		invalidate();
		focused = true;
		ensureCaretVisible();
	}

	@Override
	public void onFocusLost() {
		invalidate();
		focused = false;
		pointerSelecting = false;
		selectionAnchor = caret;
		clearComposition();
	}

	private void replaceProgrammaticText(String value) {
		clearComposition();
		String sanitized = sanitize(value == null ? "" : value);
		if (text.equals(sanitized)) {
			caret = Math.min(caret, text.length());
			selectionAnchor = caret;
			ensureCaretVisible();
			return;
		}
		text = sanitized;
		caret = text.length();
		selectionAnchor = caret;
		ensureCaretVisible();
	}

	private boolean insertCodePoint(int codePoint) {
		if (!accepts(codePoint)) {
			return false;
		}
		String inserted = new String(Character.toChars(codePoint));
		int start = selectionStart();
		int end = selectionEnd();
		int available = maxLength == Integer.MAX_VALUE
			? Integer.MAX_VALUE
			: Math.max(0, maxLength - codePointCountWithoutRange(start, end));
		if (available < 1) {
			announceAccessibility("Maximum length reached");
			return false;
		}
		return replaceSelection(inserted, start, end);
	}

	private boolean backspace() {
		if (hasSelection()) {
			return replaceSelection("", selectionStart(), selectionEnd());
		}
		if (caret == 0) {
			return false;
		}
		int previous = previousBoundary(caret);
		return replaceSelection("", previous, caret);
	}

	private boolean delete() {
		if (hasSelection()) {
			return replaceSelection("", selectionStart(), selectionEnd());
		}
		if (caret >= text.length()) {
			return false;
		}
		return replaceSelection("", caret, nextBoundary(caret));
	}

	private boolean replaceSelection(String replacement, int start, int end) {
		String next = text.substring(0, start) + replacement + text.substring(end);
		if (next.equals(text)) {
			caret = start + replacement.length();
			selectionAnchor = caret;
			ensureCaretVisible();
			return true;
		}
		text = next;
		caret = start + replacement.length();
		selectionAnchor = caret;
		ensureCaretVisible();
		if (onChanged != null) {
			onChanged.accept(text);
		}
		return true;
	}

	private boolean copySelection() {
		if (!hasSelection()) {
			return false;
		}
		clipboard.set(selectedText());
		return true;
	}

	private boolean cutSelection() {
		if (!hasSelection()) {
			return false;
		}
		clipboard.set(selectedText());
		return replaceSelection("", selectionStart(), selectionEnd());
	}

	private boolean paste() {
		String value = clipboard.get();
		if (value == null || value.isEmpty()) {
			return false;
		}
		String sanitized = sanitize(value);
		if (sanitized.isEmpty()) {
			return false;
		}

		int start = selectionStart();
		int end = selectionEnd();
		int used = codePointCountWithoutRange(start, end);
		int available = maxLength == Integer.MAX_VALUE
			? Integer.MAX_VALUE
			: Math.max(0, maxLength - used);
		String accepted = truncateCodePoints(sanitized, available);
		if (accepted.isEmpty()) {
			return false;
		}
		return replaceSelection(accepted, start, end);
	}

	private boolean moveCaret(int position, boolean extendSelection) {
		setCaret(position, extendSelection);
		return true;
	}

	private boolean moveHorizontal(boolean right, boolean extendSelection) {
		if (!extendSelection && hasSelection()) {
			VisualCaret start = caretVisualPosition(selectionStart());
			VisualCaret end = caretVisualPosition(selectionEnd());
			VisualCaret target = right
				? (start.x() >= end.x() ? start : end)
				: (start.x() <= end.x() ? start : end);
			return moveCaret(target.index(), false);
		}

		List<VisualCaret> visualCarets = new ArrayList<>(visualCarets());
		visualCarets.sort(Comparator
			.comparingDouble(VisualCaret::x)
			.thenComparingInt(VisualCaret::index));
		VisualCaret current = caretVisualPosition(caret);
		int visualIndex = visualCarets.indexOf(current);
		if (visualIndex < 0) {
			return false;
		}
		int target = Math.clamp(visualIndex + (right ? 1 : -1), 0, visualCarets.size() - 1);
		return moveCaret(visualCarets.get(target).index(), extendSelection);
	}

	private void setCaret(int position, boolean extendSelection) {
		caret = Math.clamp(position, 0, text.length());
		if (!extendSelection) {
			selectionAnchor = caret;
		}
		ensureCaretVisible();
	}

	private int caretAt(float x) {
		Rect content = textBounds();
		float target = x - content.x() + scrollOffset;
		VisualCaret best = new VisualCaret(0, 0.0f);
		float bestDistance = Float.POSITIVE_INFINITY;
		for (VisualCaret position : visualCarets()) {
			float distance = Math.abs(position.x() - target);
			if (distance < bestDistance) {
				best = position;
				bestDistance = distance;
			}
		}
		return best.index();
	}

	private void selectWordAt(int position) {
		if (text.isEmpty()) {
			selectionAnchor = 0;
			caret = 0;
			return;
		}
		int safe = Math.clamp(position, 0, text.length());
		if (safe == text.length() && safe > 0) {
			safe = previousBoundary(safe);
		}
		int codePoint = text.codePointAt(safe);
		IntPredicate word = Character.isLetterOrDigit(codePoint) || codePoint == '_'
			? value -> Character.isLetterOrDigit(value) || value == '_'
			: value -> !Character.isLetterOrDigit(value) && value != '_' && !Character.isWhitespace(value);

		int start = safe;
		while (start > 0) {
			int previous = previousBoundary(start);
			if (!word.test(text.codePointAt(previous))) {
				break;
			}
			start = previous;
		}
		int end = safe;
		while (end < text.length()) {
			int next = nextBoundary(end);
			if (!word.test(text.codePointAt(end))) {
				break;
			}
			end = next;
		}
		selectionAnchor = start;
		caret = end;
		ensureCaretVisible();
	}

	private void ensureCaretVisible() {
		float available = textBounds().width();
		if (available <= 0.0f) {
			scrollOffset = 0.0f;
			return;
		}
		float caretPosition = caretVisualPosition(caret).x();
		if (caretPosition - scrollOffset > available) {
			scrollOffset = caretPosition - available;
		} else if (caretPosition < scrollOffset) {
			scrollOffset = caretPosition;
		}
		float maxScroll = Math.max(
			0.0f,
			TextMetrics.APPROXIMATE.width(text, fontSize) - available
		);
		scrollOffset = Math.clamp(scrollOffset, 0.0f, maxScroll);
	}

	private float preeditSelectionX(int candidateIndex) {
		if (!composing) {
			return caretX();
		}
		float prefix = TextMetrics.APPROXIMATE.width(
			text.substring(0, compositionStart),
			fontSize
		);
		int safeIndex = Math.clamp(candidateIndex, 0, preeditText.length());
		float candidate = TextMetrics.APPROXIMATE.width(
			preeditText.substring(0, safeIndex),
			fontSize
		);
		return textBounds().x() + prefix + candidate - scrollOffset;
	}

	private void clearComposition() {
		composing = false;
		preeditText = "";
		preeditCaret = 0;
		preeditSelectionStart = 0;
		preeditSelectionEnd = 0;
		compositionStart = caret;
		compositionEnd = caret;
	}

	private boolean accepts(int codePoint) {
		return filter == null || filter.test(codePoint);
	}

	private String sanitize(String value) {
		if (value.isEmpty()) {
			return "";
		}
		StringBuilder sanitized = new StringBuilder();
		int count = 0;
		for (int offset = 0; offset < value.length();) {
			int codePoint = value.codePointAt(offset);
			offset += Character.charCount(codePoint);
			if (count >= maxLength) {
				break;
			}
			if (accepts(codePoint)) {
				sanitized.appendCodePoint(codePoint);
				count++;
			}
		}
		return sanitized.toString();
	}

	private int codePointCountWithoutRange(int start, int end) {
		return text.codePointCount(0, text.length())
			- text.codePointCount(start, end);
	}

	private String truncateCodePoints(String value, int limit) {
		if (limit == Integer.MAX_VALUE || value.codePointCount(0, value.length()) <= limit) {
			return value;
		}
		int end = value.offsetByCodePoints(0, Math.max(limit, 0));
		return value.substring(0, end);
	}

	private VisualCaret caretVisualPosition(int logicalIndex) {
		int safe = Math.clamp(logicalIndex, 0, text.length());
		for (VisualCaret position : visualCarets()) {
			if (position.index() == safe) {
				return position;
			}
		}
		return new VisualCaret(
			safe,
			TextMetrics.APPROXIMATE.width(text.substring(0, safe), fontSize)
		);
	}

	/**
	 * Maps each logical caret boundary to an approximate visual x position in
	 * the same Bidi run order used by MSDF layout.
	 */
	private List<VisualCaret> visualCarets() {
		List<BidiTextOrder.Cluster> logical = BidiTextOrder.logicalClusters(text);
		if (logical.isEmpty()) {
			return List.of(new VisualCaret(0, 0.0f));
		}

		Map<Integer, Float> starts = new HashMap<>();
		Map<Integer, Float> ends = new HashMap<>();
		Map<Integer, Byte> levels = new HashMap<>();
		float pen = 0.0f;
		for (BidiTextOrder.Cluster cluster : BidiTextOrder.visualClusters(text)) {
			starts.put(cluster.logicalStart(), pen);
			levels.put(cluster.logicalStart(), cluster.level());
			pen += TextMetrics.APPROXIMATE.width(cluster.text(text), fontSize);
			ends.put(cluster.logicalEnd(), pen);
		}

		List<VisualCaret> carets = new ArrayList<>(logical.size() + 1);
		for (BidiTextOrder.Cluster cluster : logical) {
			byte level = levels.getOrDefault(cluster.logicalStart(), cluster.level());
			float x = (level & 1) == 0
				? starts.getOrDefault(cluster.logicalStart(), 0.0f)
				: ends.getOrDefault(cluster.logicalEnd(), 0.0f);
			carets.add(new VisualCaret(cluster.logicalStart(), x));
		}
		BidiTextOrder.Cluster last = logical.getLast();
		byte lastLevel = levels.getOrDefault(last.logicalStart(), last.level());
		float lineEnd = (lastLevel & 1) == 0
			? ends.getOrDefault(last.logicalEnd(), 0.0f)
			: starts.getOrDefault(last.logicalStart(), 0.0f);
		carets.add(new VisualCaret(text.length(), lineEnd));
		carets.sort(Comparator.comparingInt(VisualCaret::index));
		return List.copyOf(carets);
	}

	private int previousBoundary(int position) {
		return BidiTextOrder.previousClusterBoundary(text, position);
	}

	private int nextBoundary(int position) {
		return BidiTextOrder.nextClusterBoundary(text, position);
	}

	private static final class MemoryClipboard implements Clipboard {
		private String value = "";

		@Override
		public String get() {
			return value;
		}

		@Override
		public void set(String newValue) {
			value = newValue == null ? "" : newValue;
		}
	}
}
