package dev.dontlook.lamp.ui.core.text;

/**
 * Text measurement abstraction. The UI core uses a deterministic approximation
 * so layouts and the auditor run without any font atlas; the renderer installs
 * an MSDF-backed implementation in M3.
 */
public interface TextMetrics {
	TextMetrics APPROXIMATE = new TextMetrics() {
		@Override
		public float width(String text, float fontSize) {
			if (text == null || text.isEmpty()) {
				return 0.0f;
			}
			return text.length() * fontSize * 0.55f;
		}

		@Override
		public float lineHeight(float fontSize) {
			return fontSize * 1.35f;
		}
	};

	float width(String text, float fontSize);

	float lineHeight(float fontSize);
}
