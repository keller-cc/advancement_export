package com.advancementexport;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class AdvancementExportConfigScreen extends Screen {
	private final Screen parent;

	public AdvancementExportConfigScreen(Screen parent) {
		super(Component.literal("Advancement Export 设置"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		AdvancementExportConfig config = AdvancementExportConfig.get();
		int buttonWidth = 240;
		int x = (this.width - buttonWidth) / 2;
		int y = this.height / 2 - 40;

		addRenderableWidget(CycleButton.onOffBuilder(config.includeHiddenAdvancements)
				.create(x, y, buttonWidth, 20, Component.literal("导出隐藏成就"), (button, value) -> {
					config.includeHiddenAdvancements = value;
					AdvancementExportConfig.save();
				}));

		addRenderableWidget(CycleButton.onOffBuilder(config.includeRecipeAdvancements)
				.create(x, y + 28, buttonWidth, 20, Component.literal("导出配方成就"), (button, value) -> {
					config.includeRecipeAdvancements = value;
					AdvancementExportConfig.save();
				}));

		addRenderableWidget(Button.builder(Component.literal("完成"), button -> onClose())
				.bounds(x, y + 64, buttonWidth, 20)
				.build());
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
