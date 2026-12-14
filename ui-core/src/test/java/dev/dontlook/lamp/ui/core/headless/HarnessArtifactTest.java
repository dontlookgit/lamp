package dev.dontlook.lamp.ui.core.headless;

import com.google.gson.GsonBuilder;
import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.Label;
import dev.dontlook.lamp.ui.core.widget.ScrollContainer;
import dev.dontlook.lamp.ui.core.widget.VStack;
import dev.dontlook.lamp.ui.core.widget.Window;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Produces the agent-facing artifacts from a normal {@code ./gradlew test}:
 * build/ui-tree.json (semantic layout) and build/ui-audit.json (diagnostics).
 */
class HarnessArtifactTest {
	@Test
	void writesTreeAndAuditArtifacts() throws IOException {
		HeadlessDriver driver = new HeadlessDriver(640.0f, 420.0f);

		Window window = new Window("main", "Lamp Harness", 360.0f, 320.0f);
		window.setPosition(40.0f, 40.0f);

		window.add(new Label("title", "Lamp headless harness").fontSize(14.0f));

		ScrollContainer list = window.add(new ScrollContainer("list"));
		VStack items = list.content(new VStack("items").gap(4.0f));
		for (int i = 0; i < 20; i++) {
			items.add(new Label("row" + i, "List row " + (i + 1)));
		}

		AtomicInteger applied = new AtomicInteger();
		Button apply = window.add(new Button("apply", "Apply").onClick(applied::incrementAndGet));

		driver.addWindow(window);
		driver.refresh();

		assertTrue(driver.errors().isEmpty(), () -> driver.errors().toString());

		driver.click(apply.bounds().x() + 8.0f, apply.bounds().y() + 8.0f);
		assertEquals(1, applied.get());

		driver.moveMouse(200.0f, 200.0f).scroll(4.0f);
		assertTrue(list.scroll() > 0.0f);

		Path build = Path.of("build");
		Files.createDirectories(build);
		Files.writeString(build.resolve("ui-tree.json"), driver.treeJson(), StandardCharsets.UTF_8);
		Files.writeString(
			build.resolve("ui-audit.json"),
			new GsonBuilder().setPrettyPrinting().create().toJson(driver.audit()),
			StandardCharsets.UTF_8
		);

		assertTrue(Files.size(build.resolve("ui-tree.json")) > 100);
		assertTrue(Files.size(build.resolve("ui-audit.json")) > 0);
	}
}
