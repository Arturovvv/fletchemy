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
    private void fletchemy$handleShiftRightClick(
            int slotIndex,
            int button,
            ClickType clickType,
            Player player,
            CallbackInfo callbackInfo
    ) {
        if (clickType != ClickType.QUICK_MOVE
                || button != 1
                || slotIndex < 0
                || slotIndex >= this.slots.size()) {
            return;
        }

        Slot slot = this.slots.get(slotIndex);
        ItemStack carried = this.getCarried();

        if (carried.getItem() instanceof QuiverItem) {
            if (slot.container == player.getInventory()
                    && QuiverItem.extractArrowFromQuiver(
                    carried,
                    slot,
                    player,
                    true
            )) {
                callbackInfo.cancel();
            }

            return;
        }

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