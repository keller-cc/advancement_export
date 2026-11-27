package com.advancementexport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.advancementexport.mixin.ClientAdvancementsAccessor;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementTree;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;

public final class AdvancementExporter {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private AdvancementExporter() {
	}

	public static ExportResult export(Minecraft client, @Nullable String namespaceFilter) throws IOException {
		ClientPacketListener connection = client.getConnection();
		if (connection == null) {
			throw new IllegalStateException("Not connected to a world or server");
		}

		ClientAdvancements advancements = connection.getAdvancements();
		AdvancementTree tree = advancements.getTree();
		Map<AdvancementHolder, AdvancementProgress> progressMap =
				((ClientAdvancementsAccessor) advancements).advancementExport$getProgress();
		RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, connection.registryAccess());
		AdvancementExportConfig config = AdvancementExportConfig.get();

		JsonObject root = new JsonObject();
		int count = 0;
		for (AdvancementNode node : tree.nodes()) {
			AdvancementHolder holder = node.holder();
			Identifier id = holder.id();
			Advancement advancement = holder.value();
			if (!shouldExport(id, advancement, config, namespaceFilter)) {
				continue;
			}

			AdvancementProgress progress = progressMap.get(holder);
			if (progress == null) {
				progress = new AdvancementProgress();
				progress.update(advancement.requirements());
			}

			root.add(id.toString(), buildEntry(advancement, progress, ops));
			count++;
		}

		Path exportDir = client.gameDirectory.toPath().resolve("advancement_export");
		Files.createDirectories(exportDir);

		String playerName = client.getUser().getName();
		String uuid = client.getUser().getProfileId().toString();
		String fileName = namespaceFilter == null || namespaceFilter.isBlank()
				? playerName + "_" + uuid + ".json"
				: playerName + "_" + uuid + "_" + namespaceFilter + ".json";
		Path output = exportDir.resolve(fileName);
		Files.writeString(output, GSON.toJson(root));

		return new ExportResult(output, count);
	}

	private static boolean shouldExport(
			Identifier id,
			Advancement advancement,
			AdvancementExportConfig config,
			@Nullable String namespaceFilter
	) {
		if (namespaceFilter != null && !namespaceFilter.isBlank() && !id.getNamespace().equals(namespaceFilter)) {
			return false;
		}

		boolean hasDisplay = advancement.display().isPresent();
		boolean isRecipe = id.getPath().startsWith("recipes/");

		if (hasDisplay) {
			boolean hidden = advancement.display().get().isHidden();
			return config.includeHiddenAdvancements || !hidden;
		}
		return config.includeRecipeAdvancements && isRecipe;
	}

	private static JsonObject buildEntry(Advancement advancement, AdvancementProgress progress, RegistryOps<JsonElement> ops) {
		JsonObject entry = new JsonObject();

		if (advancement.display().isPresent()) {
			DisplayInfo display = advancement.display().get();
			AdvancementType type = display.getType();

			addTextFields(entry, "title", display.getTitle());
			addTextFields(entry, "description", display.getDescription());
			entry.addProperty("frame", type.getSerializedName()); // task | goal | challenge
			entry.addProperty("hidden", display.isHidden());
			DisplayInfo.CODEC.encodeStart(ops, display).result().ifPresent(element -> entry.add("display", element));
		} else {
			entry.addProperty("title", "");
			entry.addProperty("description", "");
			entry.addProperty("frame", "task");
			entry.addProperty("hidden", false);
			entry.addProperty("recipe_unlock", true);
		}

		advancement.parent().ifPresent(parent -> entry.addProperty("parent", parent.toString()));

		AdvancementRequirements.CODEC.encodeStart(JsonOps.INSTANCE, advancement.requirements())
				.result()
				.ifPresent(element -> entry.add("requirements", element));

		JsonObject criteria = new JsonObject();
		for (Map.Entry<String, Criterion<?>> criterionEntry : advancement.criteria().entrySet()) {
			Criterion.CODEC.encodeStart(ops, criterionEntry.getValue())
					.result()
					.ifPresentOrElse(
							element -> criteria.add(criterionEntry.getKey(), element),
							() -> criteria.add(criterionEntry.getKey(), new JsonObject())
					);
		}
		if (criteria.size() == 0) {
			for (String name : advancement.requirements().names()) {
				criteria.add(name, new JsonObject());
			}
		}
		entry.add("criteria", criteria);

		AdvancementProgress.CODEC.encodeStart(JsonOps.INSTANCE, progress)
				.result()
				.ifPresent(element -> entry.add("progress", element));
		entry.addProperty("done", progress.isDone());
		entry.add("completed_criteria", toJsonArray(progress.getCompletedCriteria()));
		entry.add("remaining_criteria", toJsonArray(progress.getRemainingCriteria()));

		return entry;
	}

	/** Writes both translation key (if any) and the on-screen text. */
	private static void addTextFields(JsonObject entry, String field, Component component) {
		entry.addProperty(field, component.getString());
		if (component.getContents() instanceof TranslatableContents translatable) {
			entry.addProperty(field + "_key", translatable.getKey());
		}
	}

	private static JsonArray toJsonArray(Iterable<String> values) {
		JsonArray array = new JsonArray();
		for (String value : values) {
			array.add(value);
		}
		return array;
	}

	public record ExportResult(Path path, int count) {
	}
}
