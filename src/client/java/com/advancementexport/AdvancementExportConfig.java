package com.advancementexport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

public final class AdvancementExportConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("advancement_export.json");
	private static AdvancementExportConfig instance;

	/** When false, skip minecraft:recipes/... technical unlock advancements. */
	public boolean includeRecipeAdvancements = false;

	/** When false, skip advancements marked display.hidden. */
	public boolean includeHiddenAdvancements = true;

	private AdvancementExportConfig() {
	}

	public static AdvancementExportConfig get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	public static void save() {
		try {
			Files.createDirectories(PATH.getParent());
			Files.writeString(PATH, GSON.toJson(get()));
		} catch (IOException e) {
			AdvancementExportMod.LOGGER.error("Failed to save config", e);
		}
	}

	private static AdvancementExportConfig load() {
		if (Files.isRegularFile(PATH)) {
			try {
				AdvancementExportConfig loaded = GSON.fromJson(Files.readString(PATH), AdvancementExportConfig.class);
				if (loaded != null) {
					return loaded;
				}
			} catch (Exception e) {
				AdvancementExportMod.LOGGER.error("Failed to load config, using defaults", e);
			}
		}
		AdvancementExportConfig defaults = new AdvancementExportConfig();
		instance = defaults;
		save();
		return defaults;
	}
}
