# Release checklist

1. Update `mod_version` and `CHANGELOG.md`.
2. Run `./gradlew clean build`.
3. Run the in-game ClickGUI and render spikes at 1x, 1.25x and 2x.
4. Re-test both Vulkan (`preferredGraphicsBackend:"default"`) and OpenGL
   (`preferredGraphicsBackend:"opengl"`).
5. Refresh golden captures and run `:ui-core:snapshotDiff`.
6. Run `./gradlew publishToMavenLocal` and smoke-test the dependency.
7. Verify `fabric.mod.json`, icon, license and third-party notices.
8. Attach `fabric-mod/build/libs/fabric-mod-<version>.jar`.
