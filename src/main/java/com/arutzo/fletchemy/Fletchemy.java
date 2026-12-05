package com.arutzo.fletchemy;

import com.arutzo.fletchemy.item.QuiverContainer;
import com.arutzo.fletchemy.item.QuiverItem;
import com.arutzo.fletchemy.item.QuiverMenu;
import com.arutzo.fletchemy.network.CycleQuiverArrowPayload;
import com.arutzo.fletchemy.network.OpenEquippedQuiverPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Fletchemy implements ModInitializer {
	public static final String MOD_ID = "fletchemy";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {

		PayloadTypeRegistry.playC2S().register(
				OpenEquippedQuiverPayload.TYPE,
				OpenEquippedQuiverPayload.CODEC
		);

		ServerPlayNetworking.registerGlobalReceiver(
				OpenEquippedQuiverPayload.TYPE,
				(payload, context) -> {
					var player = context.player();
					ItemStack quiver = player.getItemBySlot(EquipmentSlot.CHEST);

					if (!(quiver.getItem() instanceof QuiverItem)) {
						return;
					}

					QuiverContainer container = new QuiverContainer(quiver);

					player.openMenu(new SimpleMenuProvider(
							(id, inventory, p) ->
									new QuiverMenu(id, inventory, container, quiver),
							quiver.getHoverName()
					));
				}
		);

		PayloadTypeRegistry.playC2S().register(
				CycleQuiverArrowPayload.TYPE,
				CycleQuiverArrowPayload.CODEC
		);

		ServerPlayNetworking.registerGlobalReceiver(
				CycleQuiverArrowPayload.TYPE,
				(payload, context) -> {
					var player = context.player();
					ItemStack quiver = QuiverItem.findQuiver(player);

					if (!quiver.isEmpty()) {
						QuiverItem.cycleSelectedArrow(player.level(), player, quiver);
					}
				}
		);

		ModBalance.load();

		ModMenus.init();
		FletchingTableHook.register();
		ModRecipes.init();
		ModItems.init();
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}