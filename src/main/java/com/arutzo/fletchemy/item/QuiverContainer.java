package com.arutzo.fletchemy.item;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public class QuiverContainer extends SimpleContainer {
    private final ItemStack quiver;

    public QuiverContainer(ItemStack quiver) {
        super(QuiverItem.SIZE);
        this.quiver = quiver;

        NonNullList<ItemStack> loaded = NonNullList.withSize(QuiverItem.SIZE, ItemStack.EMPTY);
        quiver.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(loaded);
        for (int i = 0; i < QuiverItem.SIZE; i++) {
            this.setItem(i, loaded.get(i));
        }
    }

    // В колчан можно класть только стрелы
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(ItemTags.ARROWS);
    }

    // Каждое изменение сразу сохраняется в предмет
    @Override
    public void setChanged() {
        super.setChanged();
        NonNullList<ItemStack> list = NonNullList.withSize(QuiverItem.SIZE, ItemStack.EMPTY);
        for (int i = 0; i < QuiverItem.SIZE; i++) {
            list.set(i, this.getItem(i).copy());
        }
        quiver.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
    }
}