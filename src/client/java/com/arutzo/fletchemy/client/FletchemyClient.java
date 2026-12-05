package com.arutzo.fletchemy.client;

import com.arutzo.fletchemy.Fletchemy;
import com.arutzo.fletchemy.ModItems;
import com.arutzo.fletchemy.ModMenus;
import com.arutzo.fletchemy.item.QuiverItem;
import com.arutzo.fletchemy.network.CycleQuiverArrowPayload;
import com.arutzo.fletchemy.network.OpenEquippedQuiverPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.lwjgl.glfw.GLFW;

public class FletchemyClient implements ClientModInitializer {
	private KeyMapping openEquippedQuiverKey;

	/** Клавиша смены стрелы. По умолчанию не назначена, включается в Mod Menu. */
	public static KeyMapping cycleQuiverArrowKey;

	@Override
	public void onInitializeClient() {
		MenuScreens.register(ModMenus.FLETCHING, FletchingScreen::new);

		// Значок колчана зависит от числа занятых ячеек: 0..5 -> 0.0..1.0
		ItemProperties.register(
				ModItems.QUIVER,
				Fletchemy.id("quiver_fill"),
				(stack, level, entity, seed) ->
						countFilledSlots(stack) / (float) QuiverItem.SIZE
		);

		openEquippedQuiverKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.fletchemy.open_equipped_quiver",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_U,
				"category.fletchemy"
		));

		cycleQuiverArrowKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.fletchemy.cycle_quiver_arrow",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_UNKNOWN,
				"category.fletchemy"
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			// ПКМ отпущена: можно снова переключать комбинацией Ctrl + Shift + ПКМ.
			if (!client.options.keyUse.isDown()) {
				QuiverCycleInput.handled = false;
			}

			while (openEquippedQuiverKey.consumeClick()) {
				if (client.player != null && client.screen == null) {
					ClientPlayNetworking.send(new OpenEquippedQuiverPayload());
				}
			}

			while (cycleQuiverArrowKey.consumeClick()) {
				if (client.player != null && client.screen == null) {
					ClientPlayNetworking.send(new CycleQuiverArrowPayload());
				}
			}
		});

		HudRenderCallback.EVENT.register(
				(graphics, tickCounter) -> QuiverHud.render(graphics)
		);

		LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
				(entityType, renderer, helper, context) -> {
					if (renderer instanceof PlayerRenderer playerRenderer) {
						helper.register(new QuiverBackLayer(playerRenderer));
					}
				}
		);
	}

	private static int countFilledSlots(ItemStack quiver) {
		NonNullList<ItemStack> contents =
				NonNullList.withSize(QuiverItem.SIZE, ItemStack.EMPTY);

		quiver.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
				.copyInto(contents);

		int filled = 0;
		for (ItemStack arrow : contents) {
			if (!arrow.isEmpty()) {
				filled++;
			}
		}

		return filled;
	}
}