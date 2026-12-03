package com.arutzo.fletchemy.item;

import net.minecraft.world.item.ItemStack;

public interface QuiverUser {
    ItemStack fletchemy$getQuiver();

    int fletchemy$getQuiverSlot();

    ItemStack fletchemy$getSuppliedAmmo();

    void fletchemy$clearQuiverSource();
}