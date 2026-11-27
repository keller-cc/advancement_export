package com.advancementexport;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class AdvancementExportClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		AdvancementExportConfig.get();

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> {
			dispatcher.register(buildRoot("exportadvancements"));
			dispatcher.register(buildRoot("exportadv"));
		});

		AdvancementExportMod.LOGGER.info("Advancement Export ready. /exportadv [namespace] | /exportadv settings");
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> buildRoot(String name) {
		return ClientCommands.literal(name)
				.requires(FabricClientCommandSource::attended)
				.executes(context -> runExport(context.getSource(), null))
				.then(ClientCommands.literal("settings")
						.executes(context -> openSettings(context.getSource())))
				.then(ClientCommands.argument("namespace", StringArgumentType.word())
						.executes(context -> runExport(
								context.getSource(),
								StringArgumentType.getString(context, "namespace")
						)));
	}

	private static int openSettings(FabricClientCommandSource source) {
		Minecraft client = Minecraft.getInstance();
		client.execute(() -> client.gui.setScreen(new AdvancementExportConfigScreen(client.gui.screen())));
		source.sendFeedback(Component.literal("已打开设置界面").withStyle(ChatFormatting.YELLOW));
		return 1;
	}

	private static int runExport(FabricClientCommandSource source, String namespace) {
		Minecraft client = Minecraft.getInstance();
		try {
			AdvancementExporter.ExportResult result = AdvancementExporter.export(client, namespace);
			String scope = namespace == null ? "全部命名空间" : ("命名空间 " + namespace);
			source.sendFeedback(Component.literal(
					"已导出 " + result.count() + " 条成就（" + scope + "）到 " + result.path()
			).withStyle(ChatFormatting.GREEN));
			return result.count();
		} catch (Exception e) {
			AdvancementExportMod.LOGGER.error("Failed to export advancements", e);
			source.sendError(Component.literal("Export failed: " + e.getMessage()));
			return 0;
		}
	}
}
