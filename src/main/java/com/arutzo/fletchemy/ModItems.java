package com.arutzo.fletchemy;

import com.arutzo.fletchemy.item.QuiverItem;
import net.fabricmc.fabric.api.item.v1.FabricItem;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public class ModItems {
    public static final Item QUIVER = Registry.register(
            BuiltInRegistries.ITEM,
            Fletchemy.id("quiver"),
            new QuiverItem(
                    ((FabricItem.Settings) (Object) new Item.Properties()
                            .stacksTo(1))
                            .equipmentSlot((entity, stack) -> EquipmentSlot.CHEST)
            )
    );

    public static void init() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT)
                .register(entries -> entries.accept(QUIVER));
    }
}