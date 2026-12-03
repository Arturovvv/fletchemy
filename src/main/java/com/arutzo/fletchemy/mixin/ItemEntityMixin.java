package com.arutzo.fletchemy.mixin;

import com.arutzo.fletchemy.item.QuiverContainer;
import com.arutzo.fletchemy.item.QuiverItem;
import com.arutzo.fletchemy.item.QuiverMenu;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {

    @Redirect(
            method = "playerTouch",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"
            )
    )
    private boolean fletchemy$pickupDroppedArrows(
            Inventory inventory,
            ItemStack arrows
    ) {
        Player player = inventory.player;

        // Не трогаем другие предметы и колчан с открытым окном.
        if (arrows.isEmpty()
                || !arrows.is(ItemTags.ARROWS)
                || player.containerMenu instanceof QuiverMenu) {
            return inventory.add(arrows);
        }

        List<NonNullList<ItemStack>> places = List.of(
                inventory.items,
                inventory.offhand,
                NonNullList.of(
                        ItemStack.EMPTY,
                        player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
                )
        );

        int originalCount = arrows.getCount();
        int remaining = originalCount;

        // Сначала дополняем одинаковые стаки, затем пустые слоты.
        for (int pass = 0; pass < 2 && remaining > 0; pass++) {
            for (NonNullList<ItemStack> place : places) {
                for (ItemStack quiver : place) {
                    if (remaining == 0) {
                        break;
                    }

                    if (!(quiver.getItem() instanceof QuiverItem)) {
                        continue;
                    }

                    QuiverContainer container = new QuiverContainer(quiver);
                    int selected = QuiverItem.getSelectedSlot(quiver);

                    for (int step = 0;
                         step < QuiverItem.SIZE && remaining > 0;
                         step++) {
                        int slot = (selected + step) % QuiverItem.SIZE;
                        ItemStack existing = container.getItem(slot);

                        if (pass == 0) {
                            if (existing.isEmpty()
                                    || !ItemStack.isSameItemSameComponents(
                                    existing, arrows
                            )) {
                                continue;
                            }

                            int limit = Math.min(
                                    existing.getMaxStackSize(),
                                    container.getMaxStackSize()
                            );
                            int moved = Math.min(
                                    remaining,
                                    Math.max(0, limit - existing.getCount())
                            );

                            if (moved > 0) {
                                container.setItem(
                                        slot,
                                        existing.copyWithCount(
                                                existing.getCount() + moved
                                        )
                                );
                                remaining -= moved;
                            }
                        } else if (existing.isEmpty()) {
                            int moved = Math.min(
                                    remaining,
                                    Math.min(
                                            arrows.getMaxStackSize(),
                                            container.getMaxStackSize()
                                    )
                            );

                            if (moved > 0) {
                                container.setItem(
                                        slot,
                                        arrows.copyWithCount(moved)
                                );
                                remaining -= moved;
                            }
                        }
                    }
                }
            }
        }

        int intoQuiver = originalCount - remaining;

        // Если в колчан ничего не попало, работает обычный подбор.
        if (intoQuiver == 0) {
            return inventory.add(arrows);
        }

        // Остаток пытаемся положить в обычный инвентарь.
        ItemStack leftover = arrows.copyWithCount(remaining);
        if (!leftover.isEmpty()) {
            inventory.add(leftover);
        }

        int pickedUp = originalCount - leftover.getCount();
        Item item = arrows.getItem();
        ItemEntity entity = (ItemEntity) (Object) this;

        inventory.setChanged();
        player.take(entity, pickedUp);

        if (leftover.isEmpty()) {
            entity.discard();
        } else {
            // Если инвентарь тоже заполнен, остаток остаётся на земле.
            entity.setItem(leftover.copy());
        }

        player.awardStat(Stats.ITEM_PICKED_UP.get(item), pickedUp);
        player.onItemPickup(entity);

        // Подбор уже обработан выше; повторно ваниль его не выполняет.
        return false;
    }
}