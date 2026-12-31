package seele.loli.client.hud;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import seele.loli.LoliTool;

/** 客户端 HUD 偏好（停靠位置与是否常驻），保存在 config/loli-tool-hud.properties。 */
public final class HudConfig {
	private static final String FILE_NAME = "loli-tool-hud.properties";
	private static final String KEY_POSITION = "position";
	private static final String KEY_PERSISTENT = "persistent";
	private static boolean loaded;
	private static HudPosition position = HudPosition.BOTTOM_LEFT;
	private static boolean persistent = true;

	private HudConfig() {
	}

	public static void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		var file = file();
		if (!Files.isRegularFile(file)) {
			save();
			return;
		}
		var properties = new Properties();
		try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			properties.load(reader);
		} catch (IOException e) {
			LoliTool.LOGGER.warn("读取 HUD 配置失败：{}", file, e);
			return;
		}
		var positionValue = properties.getProperty(KEY_POSITION);
		if (positionValue != null) {
			position = HudPosition.byId(positionValue);
		}
		var persistentValue = properties.getProperty(KEY_PERSISTENT);
		if (persistentValue != null) {
			persistent = Boolean.parseBoolean(persistentValue);
		}
	}

	public static HudPosition position() {
		load();
		return position;
	}

	public static boolean persistent() {
		load();
		return persistent;
	}

	public static void setPosition(HudPosition value) {
		load();
		position = value;
		save();
	}

	public static void setPersistent(boolean value) {
		load();
		persistent = value;
		save();
	}

	private static Path file() {
		return Objects.requireNonNull(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME));
	}

	private static void save() {
		var file = file();
		var properties = new Properties();
		properties.setProperty(KEY_POSITION, position.id());
		properties.setProperty(KEY_PERSISTENT, Boolean.toString(persistent));
		try {
			Files.createDirectories(FabricLoader.getInstance().getConfigDir());
			try (var writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				properties.store(writer, "Loli Tool HUD settings");
			}
		} catch (IOException e) {
			LoliTool.LOGGER.warn("保存 HUD 配置失败：{}", file, e);
		}
	}
}
