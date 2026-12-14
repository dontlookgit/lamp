import dev.dontlook.lamp.ui.core.headless.HeadlessDriver;
import dev.dontlook.lamp.ui.core.widget.Button;
import dev.dontlook.lamp.ui.core.widget.Slider;
import dev.dontlook.lamp.ui.core.widget.ToggleSwitch;
import dev.dontlook.lamp.ui.core.widget.Window;

public final class HeadlessExample {
	public static void main(String[] args) {
		HeadlessDriver driver = new HeadlessDriver(960, 640);
		Window window = new Window("demo", "Demo", 380, 300).setPosition(30, 30);
		ToggleSwitch enabled = window.add(new ToggleSwitch("enabled", "Enabled", true));
		Slider volume = window.add(new Slider("volume", "Volume", 0, 100, 1, 72));
		Button reset = window.add(new Button("reset", "Reset").onClick(
			() -> volume.value(72)
		));
		driver.addWindow(window);
		driver.refresh();
		driver.click(reset.bounds().x() + 4, reset.bounds().y() + 4)
			.setTheme("frosted_glass")
			.advanceTime(400);
		System.out.println(driver.treeJson());
		System.out.println(driver.errors());
	}
}
