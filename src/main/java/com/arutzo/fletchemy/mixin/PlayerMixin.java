package com.arutzo.fletchemy.mixin;

import com.arutzo.fletchemy.item.QuiverContainer;
import com.arutzo.fletchemy.item.QuiverItem;
import com.arutzo.fletchemy.item.QuiverUser;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin implements QuiverUser {

    @Unique
    private ItemStack fletchemy$quiver = ItemStack.EMPTY;

    @Unique
    private int fletchemy$slot = -1;

    @Unique
    private ItemStack fletchemy$supplied = ItemStack.EMPTY;

    @Inject(method = "getProjectile", at = @At("HEAD"))
    private void fletchemy$forget(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        this.fletchemy$clearQuiverSource();
    }

    @Inject(method = "getProjectile", at = @At("RETURN"), cancellable = true)
    private void fletchemy$takeFromQuiver(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        if (!cir.getReturnValue().isEmpty()) {
            return;
        }
        if (!(weapon.getItem() instanceof ProjectileWeaponItem projectileWeapon)) {
            return;
        }

        Player self = (Player) (Object) this;
        List<NonNullList<ItemStack>> places = List.of(
                self.getInventory().items,
                self.getInventory().offhand,
                NonNullList.of(
                        ItemStack.EMPTY,
                        self.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
                )
        );
        for (NonNullList<ItemStack> place : places) {
            for (ItemStack stack : place) {
                if (!(stack.getItem() instanceof QuiverItem)) {
                    continue;
                }
                QuiverContainer container = new QuiverContainer(stack);
                int start = QuiverItem.getSelectedSlot(stack);
                for (int step = 0; step < QuiverItem.SIZE; step++) {
                    int i = (start + step) % QuiverItem.SIZE;
                    ItemStack arrow = container.getItem(i);
                    if (arrow.isEmpty() || !projectileWeapon.getAllSupportedProjectiles().test(arrow)) {
                        continue;
                    }
                    ItemStack supplied = arrow.copyWithCount(1);
                    this.fletchemy$quiver = stack;
                    this.fletchemy$slot = i;
                    this.fletchemy$supplied = supplied;
                    cir.setReturnValue(supplied);
                    return;
                }
            }
        }
    }

    @Override
    public ItemStack fletchemy$getQuiver() {
        return this.fletchemy$quiver;
    }

    @Override
    public int fletchemy$getQuiverSlot() {
        return this.fletchemy$slot;
    }

    @Override
    public ItemStack fletchemy$getSuppliedAmmo() {
        return this.fletchemy$supplied;
    }

    @Override
    public void fletchemy$clearQuiverSource() {
        this.fletchemy$quiver = ItemStack.EMPTY;
        this.fletchemy$slot = -1;
        this.fletchemy$supplied = ItemStack.EMPTY;
    }
}