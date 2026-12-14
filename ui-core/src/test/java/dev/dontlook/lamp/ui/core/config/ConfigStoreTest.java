package dev.dontlook.lamp.ui.core.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigStoreTest {
	@TempDir
	Path directory;

	@Test
	void roundTripsThroughDisk() throws IOException {
		ConfigStore store = new ConfigStore();
		UiConfig config = UiConfig.defaults()
			.withTheme("frosted_glass")
			.withUiScale(1.25f)
			.withWindows(List.of(
				new WindowState("combat", 10.0f, 20.0f, 300.0f, 220.0f, false, true),
				new WindowState("render", 330.0f, 20.0f, 260.0f, 180.0f, true, false)
			))
			.withWidgetValues(List.of(
				WidgetValueState.bool("combat.enabled", true),
				WidgetValueState.number("render.opacity", 0.75f),
				WidgetValueState.string("search.query", "player")
			));

		Path file = directory.resolve("lamp/ui.json");
		store.save(file, config);

		assertTrue(Files.isRegularFile(file));
		assertFalse(Files.exists(directory.resolve("lamp/ui.json.tmp")));

		UiConfig loaded = store.load(file);
		assertEquals(config, loaded);
	}

	@Test
	void missingFileReturnsDefaults() {
		UiConfig loaded = new ConfigStore().load(directory.resolve("nope.json"));
		assertEquals(UiConfig.defaults(), loaded);
	}

	@Test
	void corruptFileReturnsDefaults() throws IOException {
		Path file = directory.resolve("broken.json");
		Files.writeString(file, "{ this is not json");
		assertEquals(UiConfig.defaults(), new ConfigStore().load(file));
	}

	@Test
	void blankJsonIsRejected() {
		ConfigStore store = new ConfigStore();
		assertNull(store.fromJson(""));
		assertNull(store.fromJson("   "));
		assertNull(store.fromJson(null));
	}

	@Test
	void uiScaleIsClamped() {
		assertEquals(4.0f, new UiConfig(1, "x", 99.0f, List.of()).uiScale());
		assertEquals(0.5f, new UiConfig(1, "x", -3.0f, List.of()).uiScale());
		assertEquals("midnight_dark", new UiConfig(1, null, 1.0f, null).themeId());
		assertEquals(UiConfig.CURRENT_SCHEMA, new UiConfig(0, "x", 1.0f, null).schemaVersion());
	}

	@Test
	void windowStateRequiresId() {
		assertThrows(IllegalArgumentException.class,
			() -> new WindowState("", 0.0f, 0.0f, 10.0f, 10.0f, false, false));
	}

	@Test
	void migratesSchemaOneToTypedWidgetValues() throws IOException {
		Path file = directory.resolve("schema-one.json");
		Files.writeString(file, """
			{
			  "schemaVersion": 1,
			  "themeId": "clean_light",
			  "uiScale": 1.25,
			  "windows": [
			    {"id":"combat","x":10,"y":20,"width":300,"height":220,
			     "collapsed":false,"pinned":true}
			  ]
			}
			""");

		UiConfig loaded = new ConfigStore().load(file);
		assertEquals(UiConfig.CURRENT_SCHEMA, loaded.schemaVersion());
		assertEquals("clean_light", loaded.themeId());
		assertEquals(List.of(), loaded.widgetValues());
		assertEquals(1, loaded.windows().size());
	}

	@Test
	void typedWidgetValuesRoundTripAndReplaceByStableId() throws IOException {
		UiConfig config = UiConfig.defaults()
			.withWidgetValue(WidgetValueState.bool("feature.enabled", true))
			.withWidgetValue(WidgetValueState.number("feature.amount", 12.5f))
			.withWidgetValue(WidgetValueState.string("search.query", "hello"))
			.withWidgetValue(WidgetValueState.bool("feature.enabled", false));

		assertEquals(3, config.widgetValues().size());
		WidgetValueState enabled = config.widgetValue("feature.enabled").orElseThrow();
		assertFalse(enabled.booleanValue(true));

		Path file = directory.resolve("typed.json");
		ConfigStore store = new ConfigStore();
		store.save(file, config);
		UiConfig loaded = store.load(file);

		assertEquals(config, loaded);
		assertEquals(12.5f,
			loaded.widgetValue("feature.amount").orElseThrow().numberValue(0.0f),
			0.001f);
		assertEquals("hello",
			loaded.widgetValue("search.query").orElseThrow().stringValue());
	}

	@Test
	void malformedTypedValuesHaveSafeFallbacksAndInvalidIdsAreRejected() throws IOException {
		WidgetValueState malformedBool =
			new WidgetValueState("bad.bool", WidgetValueType.BOOLEAN, "yes");
		WidgetValueState malformedNumber =
			new WidgetValueState("bad.number", WidgetValueType.NUMBER, "NaN");

		assertTrue(malformedBool.booleanValue(true));
		assertEquals(4.0f, malformedNumber.numberValue(4.0f), 0.001f);
		assertEquals(9.0f, new WidgetValueState(
			"wrong.type", WidgetValueType.BOOLEAN, "true"
		).numberValue(9.0f), 0.001f);
		assertThrows(IllegalArgumentException.class,
			() -> WidgetValueState.string("", "value"));

		Path file = directory.resolve("invalid-widget-type.json");
		Files.writeString(file, """
			{
			  "schemaVersion": 2,
			  "themeId": "midnight_dark",
			  "uiScale": 1.0,
			  "windows": [],
			  "widgetValues": [
			    {"id":"bad","type":"NOT_A_TYPE","value":"x"}
			  ]
			}
			""");
		UiConfig downgraded = new ConfigStore().load(file);
		assertEquals(WidgetValueType.STRING,
			downgraded.widgetValue("bad").orElseThrow().type());
		assertEquals("x", downgraded.widgetValue("bad").orElseThrow().stringValue());
	}
}
