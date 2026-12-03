package com.arutzo.fletchemy.mixin;

import com.arutzo.fletchemy.recipe.ArrowMode;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Arrow.class)
public abstract class ArrowMixin {

    /*
     * Облачный режим:
     * отключаем прямое наложение, чтобы эффект давало только облако.
     *
     * Прямой режим:
     * не вмешиваемся в ванильное наложение эффектов.
     *
     * Обычный урон стрелы этот миксин не отменяет.
     */
    @Inject(
            method = "doPostHurtEffects",
            at = @At("HEAD"),
            cancellable = true
    )
    private void fletchemy$noDirectEffect(
            LivingEntity target,
            CallbackInfo ci
    ) {
        AbstractArrow self = (AbstractArrow) (Object) this;

        if (ArrowMode.isDirect(self.getPickupItemStackOrigin())) {
            return;
        }

        PotionContents contents = self.getPickupItemStackOrigin()
                .get(DataComponents.POTION_CONTENTS);

        if (contents != null && contents.hasEffects()) {
            ci.cancel();
        }
    }
}