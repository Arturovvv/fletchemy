package com.arutzo.fletchemy.recipe;

import com.arutzo.fletchemy.ModBalance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;

/** Добавки для слота «добавка» в окне стола лучника. */
public enum ArrowAdditive {
    REDSTONE(Items.REDSTONE, ModBalance.REDSTONE_DURATION_FACTOR, 1.0F, 1.0F, false, false),
    GLOWSTONE(Items.GLOWSTONE_DUST, ModBalance.GLOWSTONE_DURATION_FACTOR, ModBalance.GLOWSTONE_RADIUS_FACTOR, 1.0F, false, false),
    DRAGON_BREATH(Items.DRAGON_BREATH, 1.0, 1.0F, ModBalance.DRAGON_BREATH_CLOUD_LIFE_FACTOR, false, false),
    SUGAR(Items.SUGAR, 1.0, 1.0F, 1.0F, true, false),
    GOLD_NUGGET(Items.GOLD_NUGGET, 1.0, 1.0F, 1.0F, false, true);

    // Ключи, под которыми параметры облака записываются в стрелу
    public static final String TAG_RADIUS = "fletchemy_radius";
    public static final String TAG_CLOUD_LIFE = "fletchemy_cloud_life";
    public static final String TAG_FAST = "fletchemy_fast";
    public static final String TAG_ALLIES = "fletchemy_allies";

    private final Item item;
    public final double durationFactor;
    public final float radiusFactor;
    public final float cloudLifeFactor;
    /** Сахар: облако начинает действовать сразу. */
    public final boolean fastCloud;
    /** Золотой самородок: эффект получают только игроки и питомцы. */
    public final boolean alliesOnly;

    ArrowAdditive(Item item, double durationFactor, float radiusFactor, float cloudLifeFactor,
                  boolean fastCloud, boolean alliesOnly) {
        this.item = item;
        this.durationFactor = durationFactor;
        this.radiusFactor = radiusFactor;
        this.cloudLifeFactor = cloudLifeFactor;
        this.fastCloud = fastCloud;
        this.alliesOnly = alliesOnly;
    }

    /** Строка для подсказки стрелы: серая, не курсивом. Текст берётся из lang-файлов. */
    public Component describe() {
        return Component.translatable("tooltip.fletchemy.additive."
                        + name().toLowerCase(Locale.ROOT))
                .withStyle(ChatFormatting.GRAY)
                .withStyle(style -> style.withItalic(false));
    }

    /** Какая добавка лежит в стопке (или null, если это не добавка). */
    public static ArrowAdditive of(ItemStack stack) {
        for (ArrowAdditive additive : values()) {
            if (stack.is(additive.item)) {
                return additive;
            }
        }
        return null;
    }
}