package com.arutzo.fletchemy.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class QuiverMenu extends HopperMenu {
    private final ItemStack quiver;
    private final InteractionHand hand;
    private final boolean quiverInChestSlot;

    public QuiverMenu(
            int syncId,
            Inventory inventory,
            Container container,
            ItemStack quiver,
            InteractionHand hand
    ) {
        this(syncId, inventory, container, quiver, hand, false);
    }

    public QuiverMenu(
            int syncId,
            Inventory inventory,
            Container container,
            ItemStack quiver
    ) {
        this(syncId, inventory, container, quiver, null, true);
    }

    private QuiverMenu(
            int syncId,
            Inventory inventory,
            Container container,
            ItemStack quiver,
            InteractionHand hand,
            boolean quiverInChestSlot
    ) {
        super(syncId, inventory, container);
        this.quiver = quiver;
        this.hand = hand;
        this.quiverInChestSlot = quiverInChestSlot;

        // Шорох кожи при открытии колчана (только на сервере, слышно всем рядом).
        Player player = inventory.player;
        if (!player.level().isClientSide) {
            player.level().playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.ARMOR_EQUIP_LEATHER.value(),
                    SoundSource.PLAYERS,
                    0.7F,
                    1.0F
            );
        }

        // В пять слотов колчана можно класть только стрелы.
        for (int i = 0; i < QuiverItem.SIZE; i++) {
            Slot oldSlot = this.slots.get(i);

            Slot arrowSlot = new Slot(container, i, oldSlot.x, oldSlot.y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(ItemTags.ARROWS);
                }
            };

            arrowSlot.index = oldSlot.index;
            this.slots.set(i, arrowSlot);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        // Не переносим в колчан через Shift предметы, которые не являются стрелами.
        if (index >= QuiverItem.SIZE && index < this.slots.size()) {
            ItemStack stack = this.slots.get(index).getItem();

            if (!stack.isEmpty() && !stack.is(ItemTags.ARROWS)) {
                return ItemStack.EMPTY;
            }
        }

        return super.quickMoveStack(player, index);
    }

    @Override
    public boolean stillValid(Player player) {
        if (quiverInChestSlot) {
            return player.getItemBySlot(EquipmentSlot.CHEST) == quiver;
        }

        return player.getItemInHand(hand) == quiver;
    }
}