package com.arutzo.fletchemy.mixin;

import com.arutzo.fletchemy.item.QuiverContainer;
import com.arutzo.fletchemy.item.QuiverItem;
import com.arutzo.fletchemy.item.QuiverMenu;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.arutzo.fletchemy.AllyCloud;
import com.arutzo.fletchemy.ModBalance;
import com.arutzo.fletchemy.recipe.ArrowAdditive;
import com.arutzo.fletchemy.recipe.ArrowMode;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {

    @Shadow
    protected abstract ItemStack getPickupItem();

    @Inject(method = "tryPickup", at = @At("HEAD"), cancellable = true)
    private void fletchemy$pickupIntoQuiver(
            Player player,
            CallbackInfoReturnable<Boolean> cir
    ) {
        AbstractArrow self = (AbstractArrow) (Object) this;

        // Не вмешиваемся в клиентскую сторону и запрещённый подбор.
        if (self.level().isClientSide
                || self.pickup != AbstractArrow.Pickup.ALLOWED) {
            return;
        }

        // Не меняем содержимое колчана, пока его окно открыто:
        // иначе окно могло бы сохранить устаревшее содержимое.
        if (player.containerMenu instanceof QuiverMenu) {
            return;
        }

        ItemStack pickedArrow = this.getPickupItem();

        // На этом этапе обрабатываем только одиночные стрелы.
        if (pickedArrow.isEmpty()
                || pickedArrow.getCount() != 1
                || !pickedArrow.is(ItemTags.ARROWS)) {
            return;
        }

        List<NonNullList<ItemStack>> places = List.of(
                player.getInventory().items,
                player.getInventory().offhand,
                NonNullList.of(
                        ItemStack.EMPTY,
                        player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
                )
        );

        // Сначала ищем подходящий неполный стак.
        // Если его нет — ищем пустой слот.
        for (int pass = 0; pass < 2; pass++) {
            for (NonNullList<ItemStack> place : places) {
                for (ItemStack quiver : place) {
                    if (!(quiver.getItem() instanceof QuiverItem)) {
                        continue;
                    }

                    QuiverContainer container = new QuiverContainer(quiver);
                    int selected = QuiverItem.getSelectedSlot(quiver);

                    for (int step = 0; step < QuiverItem.SIZE; step++) {
                        int slot = (selected + step) % QuiverItem.SIZE;
                        ItemStack existing = container.getItem(slot);

                        if (pass == 0) {
                            if (existing.isEmpty()
                                    || !ItemStack.isSameItemSameComponents(
                                    existing, pickedArrow
                            )) {
                                continue;
                            }

                            int limit = Math.min(
                                    existing.getMaxStackSize(),
                                    container.getMaxStackSize()
                            );

                            if (existing.getCount() >= limit) {
                                continue;
                            }

                            container.setItem(
                                    slot,
                                    existing.copyWithCount(existing.getCount() + 1)
                            );
                        } else {
                            if (!existing.isEmpty()) {
                                continue;
                            }

                            container.setItem(slot, pickedArrow.copyWithCount(1));
                        }

                        player.getInventory().setChanged();
                        cir.setReturnValue(true);
                        return;
                    }
                }
            }
        }

        // Если места не нашлось, ванильный подбор продолжится сам.
    }

    // Не даём одной стреле создавать несколько облаков.
    @Unique
    private boolean fletchemy$cloudSpawned = false;

    @Inject(method = "onHitBlock", at = @At("HEAD"))
    private void fletchemy$cloudOnBlock(
            BlockHitResult result,
            CallbackInfo ci
    ) {
        fletchemy$spawnCloud(result.getLocation());
    }

    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void fletchemy$cloudOnEntity(
            EntityHitResult result,
            CallbackInfo ci
    ) {
        fletchemy$spawnCloud(result.getLocation());
    }

    @Unique
    private void fletchemy$spawnCloud(Vec3 pos) {
        if (fletchemy$cloudSpawned) {
            return;
        }

        AbstractArrow self = (AbstractArrow) (Object) this;

        // Не затрагиваем спектральные и другие виды снарядов.
        if (!(self instanceof Arrow)) {
            return;
        }

        Level level = self.level();
        if (level.isClientSide) {
            return;
        }

        ItemStack arrowStack = self.getPickupItemStackOrigin();

        // Прямая стрела не создаёт облако.
        if (ArrowMode.isDirect(arrowStack)) {
            return;
        }

        PotionContents contents = arrowStack.get(
                DataComponents.POTION_CONTENTS
        );

        if (contents == null || !contents.hasEffects()) {
            return;
        }

        CompoundTag tag = arrowStack.getOrDefault(
                DataComponents.CUSTOM_DATA,
                CustomData.EMPTY
        ).copyTag();

        float radiusFactor = tag.contains(ArrowAdditive.TAG_RADIUS)
                ? tag.getFloat(ArrowAdditive.TAG_RADIUS)
                : 1.0F;

        float lifeFactor = tag.contains(ArrowAdditive.TAG_CLOUD_LIFE)
                ? tag.getFloat(ArrowAdditive.TAG_CLOUD_LIFE)
                : 1.0F;

        AreaEffectCloud cloud = new AreaEffectCloud(
                level,
                pos.x,
                pos.y,
                pos.z
        );

        for (MobEffectInstance effect : contents.getAllEffects()) {
            cloud.addEffect(new MobEffectInstance(
                    effect.getEffect(),
                    Math.max(
                            1,
                            effect.getDuration()
                                    / ModBalance.CLOUD_EFFECT_DURATION_DIVISOR
                    ),
                    effect.getAmplifier(),
                    effect.isAmbient(),
                    effect.isVisible(),
                    effect.showIcon()
            ));
        }

        cloud.setRadius(ModBalance.CLOUD_RADIUS * radiusFactor);
        cloud.setRadiusOnUse(ModBalance.CLOUD_RADIUS_ON_USE);

        cloud.setDuration(Math.round(
                ModBalance.CLOUD_DURATION_TICKS * lifeFactor
        ));

        cloud.setWaitTime(tag.getBoolean(ArrowAdditive.TAG_FAST)
                ? ModBalance.SUGAR_CLOUD_WAIT_TIME_TICKS
                : ModBalance.CLOUD_WAIT_TIME_TICKS);

        cloud.setRadiusPerTick(
                -cloud.getRadius() / (float) cloud.getDuration()
        );

        // Золотой фильтр: игроки и сущности с владельцем.
        if (tag.getBoolean(ArrowAdditive.TAG_ALLIES)) {
            ((AllyCloud) cloud).fletchemy$setAlliesOnly(true);
        }

        if (self.getOwner() instanceof LivingEntity owner) {
            cloud.setOwner(owner);
        }

        // Передаём правильное состояние ожидания
        // ещё до появления облака у клиента.
        ((AllyCloud) cloud).fletchemy$setInitialWaiting(
                cloud.getWaitTime() > 0
        );

        level.addFreshEntity(cloud);
        fletchemy$cloudSpawned = true;
    }
}