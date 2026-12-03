package com.arutzo.fletchemy.recipe;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Хранит режим стрелы в её данных.
 * Если запись отсутствует, стрела считается облачной.
 */
public final class ArrowMode {

    public static final String TAG_DIRECT = "fletchemy_direct";

    private ArrowMode() {
    }

    /**
     * true — прямое попадание.
     * false — облако, в том числе у старых стрел без записи режима.
     */
    public static boolean isDirect(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(TAG_DIRECT);
    }

    /**
     * Записывает режим, сохраняя остальные пользовательские данные,
     * включая параметры добавки.
     */
    public static void setDirect(ItemStack stack, boolean direct) {
        CustomData.update(
                DataComponents.CUSTOM_DATA,
                stack,
                tag -> tag.putBoolean(TAG_DIRECT, direct)
        );
    }
}