package dev.dontlook.lamp.ui.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * JSON persistence with atomic replace. Loads never throw: missing or corrupt
 * files fall back to {@link UiConfig#defaults()} so a bad config can never
 * prevent the GUI from opening.
 */
public final class ConfigStore {
	private final Gson gson;
	private final Consumer<String> warningSink;

	public ConfigStore() {
		this(message -> {
		});
	}

	public ConfigStore(Consumer<String> warningSink) {
		this.gson = new GsonBuilder()
			.setPrettyPrinting()
			.disableHtmlEscaping()
			.create();
		this.warningSink = warningSink == null ? message -> {
		} : warningSink;
	}

	public UiConfig load(Path path) {
		if (path == null || !Files.isRegularFile(path)) {
			return UiConfig.defaults();
		}
		try {
			String json = Files.readString(path, StandardCharsets.UTF_8);
			UiConfig config = fromJson(json);
			return config == null ? UiConfig.defaults() : config;
		} catch (IOException | RuntimeException exception) {
			warningSink.accept("Failed to read UI config " + path + ": " + exception.getMessage());
			return UiConfig.defaults();
		}
	}

	public Optional<UiConfig> tryLoad(Path path) {
		if (path == null || !Files.isRegularFile(path)) {
			return Optional.empty();
		}
		try {
			String json = Files.readString(path, StandardCharsets.UTF_8);
			return Optional.ofNullable(fromJson(json));
		} catch (IOException | RuntimeException exception) {
			return Optional.empty();
		}
	}

	public void save(Path path, UiConfig config) throws IOException {
		Path parent = path.toAbsolutePath().getParent();
		if (parent != null) {
			Files.createDirectories(parent);
		}

		String json = toJson(config == null ? UiConfig.defaults() : config);
		Path temp = path.resolveSibling(path.getFileName() + ".tmp");
		Files.writeString(temp, json, StandardCharsets.UTF_8);

		try {
			Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException ignored) {
			Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	public String toJson(UiConfig config) {
		return gson.toJson(config);
	}

	public UiConfig fromJson(String json) {
		if (json == null || json.isBlank()) {
			return null;
		}
		return gson.fromJson(json, UiConfig.class);
	}
}
