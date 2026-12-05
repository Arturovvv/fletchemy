package com.arutzo.fletchemy.mixin;

import com.arutzo.fletchemy.item.QuiverItem;
import net.minecraft.core.NonNullList;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class QuiverInventoryClickMixin {
    @Shadow
    @Final
    public NonNullList<Slot> slots;

    @Shadow
    public abstract ItemStack getCarried();

    @Shadow
    public abstract void setCarried(ItemStack stack);

    @Inject(
            method = "clicked",
            at = @At("HEAD"),
            cancellable = true
    )
    private void fletchemy$handleShiftClick(
            int slotIndex,
            int button,
            ClickType clickType,
            Player player,
            CallbackInfo callbackInfo
    ) {
        if (clickType != ClickType.QUICK_MOVE
                || (button != 0 && button != 1)
                || slotIndex < 0
                || slotIndex >= this.slots.size()) {
            return;
        }

        Slot slot = this.slots.get(slotIndex);
        ItemStack carried = this.getCarried();

        // Колчан на курсоре
        if (carried.getItem() instanceof QuiverItem) {
            if (slot.container != player.getInventory()) {
                return;
            }

            if (button == 1) {
                // Shift + ПКМ: достать из колчана весь стак в ячейку
                if (QuiverItem.extractArrowFromQuiver(carried, slot, player, true)) {
                    callbackInfo.cancel();
                }
            } else if (slot.getItem().is(ItemTags.ARROWS)) {
                // Shift + ЛКМ: убрать стрелы из ячейки в колчан
                SlotAccess slotAccess = new SlotAccess() {
                    @Override
                    public ItemStack get() {
                        return slot.getItem();
                    }

                    @Override
                    public boolean set(ItemStack stack) {
                        slot.set(stack);
                        return true;
                    }
                };

                if (QuiverItem.insertArrowsIntoQuiver(
                        carried,
                        slot.getItem(),
                        slot,
                        slotAccess,
                        true,
                        player
                )) {
                    callbackInfo.cancel();
                }
            }

            return;
        }

        if (button != 1) {
            return;
        }

        // Стрелы на курсоре, Shift + ПКМ по колчану в ячейке
        ItemStack quiverInSlot = slot.getItem();

        if (quiverInSlot.getItem() instanceof QuiverItem
                && carried.is(ItemTags.ARROWS)) {
            SlotAccess cursorAccess = new SlotAccess() {
                @Override
                public ItemStack get() {
                    return QuiverInventoryClickMixin.this.getCarried();
                }

                @Override
                public boolean set(ItemStack stack) {
                    QuiverInventoryClickMixin.this.setCarried(stack);
                    return true;
                }
            };

            if (QuiverItem.insertArrowsIntoQuiver(
                    quiverInSlot,
                    carried,
                    slot,
                    cursorAccess,
                    true,
                    player
            )) {
                callbackInfo.cancel();
            }
        }
    }
}