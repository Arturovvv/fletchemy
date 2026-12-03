package com.arutzo.fletchemy.mixin;

import com.arutzo.fletchemy.AllyCloud;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AreaEffectCloud.class)
public abstract class AreaEffectCloudMixin implements AllyCloud {
    @Shadow
    protected abstract void setWaiting(boolean waiting);

    @Override
    public void fletchemy$setInitialWaiting(boolean waiting) {
        this.setWaiting(waiting);
    }

    // Если true, облако действует только на игроков и приручённых питомцев (в том числе лошадей)
    @Unique
    private boolean fletchemy$alliesOnly = false;

    @Override
    public void fletchemy$setAlliesOnly(boolean alliesOnly) {
        this.fletchemy$alliesOnly = alliesOnly;
    }

    @Redirect(method = "tick",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;isAffectedByPotions()Z"))
    private boolean fletchemy$allyFilter(LivingEntity entity) {
        if (!entity.isAffectedByPotions()) {
            return false;
        }
        if (!fletchemy$alliesOnly) {
            return true;
        }
        return entity instanceof Player
                || (entity instanceof OwnableEntity pet && pet.getOwnerUUID() != null);
    }
}