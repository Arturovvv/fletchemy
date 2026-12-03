package com.arutzo.fletchemy.mixin;

import com.arutzo.fletchemy.item.QuiverContainer;
import com.arutzo.fletchemy.item.QuiverUser;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin {

    @Inject(method = "useAmmo", at = @At("RETURN"))
    private static void fletchemy$spendQuiverArrow(ItemStack weapon, ItemStack ammo, LivingEntity shooter,
                                                    boolean intangible, CallbackInfoReturnable<ItemStack> cir) {
        if (!(shooter instanceof QuiverUser user)) {
            return;
        }
        // Работаем только если ammo это та самая стрела, которую мы выдали из колчана
        if (user.fletchemy$getSuppliedAmmo() != ammo) {
            return;
        }

        ItemStack result = cir.getReturnValue();
        // Пусто или "нематериальная" стрела = ваниль ничего не потратила (Infinity, креатив)
        if (result.isEmpty() || result.has(DataComponents.INTANGIBLE_PROJECTILE)) {
            return;
        }

        ItemStack quiver = user.fletchemy$getQuiver();
        int slot = user.fletchemy$getQuiverSlot();
        if (quiver.isEmpty() || slot < 0) {
            return;
        }

        QuiverContainer container = new QuiverContainer(quiver);
        ItemStack inSlot = container.getItem(slot);
        if (!inSlot.isEmpty()) {
            inSlot.shrink(result.getCount());
            container.setChanged();
        }
        user.fletchemy$clearQuiverSource();
    }
}