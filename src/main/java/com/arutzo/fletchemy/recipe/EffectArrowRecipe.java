package com.arutzo.fletchemy.recipe;

import com.arutzo.fletchemy.ModBalance;
import com.arutzo.fletchemy.ModRecipes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class EffectArrowRecipe extends CustomRecipe {

    private static final String TAG_ADDITIVE = "fletchemy_additive";
    private static final String TAG_DURATION_FACTOR =
            "fletchemy_duration_factor";

    /**
     * direct = false: облачный режим.
     * direct = true: прямое попадание.
     */
    public record Mix(
            int arrows,
            List<MobEffectInstance> effects,
            ArrowAdditive additive,
            boolean direct
    ) {
        /**
         * Сохраняем старый вариант создания Mix,
         * чтобы существующий код продолжал собираться.
         */
        public Mix(
                int arrows,
                List<MobEffectInstance> effects,
                ArrowAdditive additive
        ) {
            this(arrows, effects, additive, false);
        }
    }

    public EffectArrowRecipe(CraftingBookCategory category) {
        super(category);
    }

    public static boolean isPotion(ItemStack stack) {
        return stack.is(Items.POTION)
                || stack.is(Items.SPLASH_POTION)
                || stack.is(Items.LINGERING_POTION);
    }

    public static PotionContents contentsOf(ItemStack stack) {
        return stack.getOrDefault(
                DataComponents.POTION_CONTENTS,
                PotionContents.EMPTY
        );
    }

    private static double dilution(int effectCount) {
        int index = Math.max(
                1,
                Math.min(effectCount, ModBalance.MAX_MIXED_EFFECTS)
        );
        return ModBalance.MIX_DILUTION[index];
    }

    private static MobEffectInstance scaled(
            MobEffectInstance effect,
            double factor
    ) {
        int duration = Math.max(
                1,
                (int) Math.round(effect.getDuration() * factor)
        );

        return new MobEffectInstance(
                effect.getEffect(),
                duration,
                effect.getAmplifier(),
                effect.isAmbient(),
                effect.isVisible(),
                effect.showIcon()
        );
    }

    private static MobEffectInstance stronger(
            MobEffectInstance a,
            MobEffectInstance b
    ) {
        if (a.getAmplifier() != b.getAmplifier()) {
            return a.getAmplifier() > b.getAmplifier() ? a : b;
        }

        return a.getDuration() >= b.getDuration() ? a : b;
    }

    private static Component mixName(
            List<MobEffectInstance> effects
    ) {
        MutableComponent names = Component.empty();

        for (int i = 0; i < effects.size(); i++) {
            if (i > 0) {
                names.append(" + ");
            }

            names.append(
                    effects.get(i).getEffect().value().getDisplayName()
            );
        }

        String key = effects.size() >= 3
                ? "item.fletchemy.cocktail_arrow"
                : "item.fletchemy.mixed_arrow";

        return Component.translatable(key, names)
                .withStyle(style -> style.withItalic(false));
    }

    /**
     * Вариант без исходного ItemStack.
     * По умолчанию создаёт облачный результат.
     */
    public static Mix combine(
            PotionContents arrowContents,
            int arrows,
            List<ItemStack> potionStacks,
            ArrowAdditive additive
    ) {
        return combineInternal(
                arrowContents,
                arrows,
                potionStacks,
                additive,
                1.0
        );
    }

    /**
     * Вариант с исходной стрелой.
     * Сохраняет её режим и учитывает прежнюю добавку.
     */
    public static Mix combine(
            ItemStack source,
            int arrows,
            List<ItemStack> potionStacks,
            ArrowAdditive newAdditive
    ) {
        ArrowAdditive previous = additiveOf(source);

        ArrowAdditive selected = newAdditive != null
                ? newAdditive
                : previous;

        double previousFactor = 1.0;

        if (previous != null) {
            previousFactor = previous.durationFactor;

            CustomData data = source.get(
                    DataComponents.CUSTOM_DATA
            );

            if (data != null) {
                double savedFactor = data.copyTag()
                        .getDouble(TAG_DURATION_FACTOR);

                if (Double.isFinite(savedFactor)
                        && savedFactor > 0.0) {
                    previousFactor = savedFactor;
                }
            }
        }

        Mix mix = combineInternal(
                contentsOf(source),
                arrows,
                potionStacks,
                selected,
                previousFactor
        );

        if (mix == null) {
            return null;
        }

        return new Mix(
                mix.arrows(),
                mix.effects(),
                mix.additive(),
                ArrowMode.isDirect(source)
        );
    }

    /**
     * Читает добавку из новых данных.
     * Также поддерживает прежние стрелы с описанием
     * или сохранёнными параметрами облака.
     */
    private static ArrowAdditive additiveOf(ItemStack source) {
        CustomData data = source.get(
                DataComponents.CUSTOM_DATA
        );

        if (data != null) {
            String saved = data.copyTag().getString(TAG_ADDITIVE);

            for (ArrowAdditive additive : ArrowAdditive.values()) {
                if (additive.name().equals(saved)) {
                    return additive;
                }
            }
        }

        // Совместимость со стрелами, у которых было только
        // старое однострочное описание добавки.
        ItemLore lore = source.get(DataComponents.LORE);

        if (lore != null) {
            for (ArrowAdditive additive : ArrowAdditive.values()) {
                ItemLore oldDescription = new ItemLore(
                        List.of(additive.describe())
                );

                if (oldDescription.equals(lore)) {
                    return additive;
                }
            }
        }

        // Совместимость со стрелами до появления описаний.
        if (data != null) {
            var tag = data.copyTag();

            if (tag.getBoolean(ArrowAdditive.TAG_ALLIES)) {
                return ArrowAdditive.GOLD_NUGGET;
            }

            if (tag.getBoolean(ArrowAdditive.TAG_FAST)) {
                return ArrowAdditive.SUGAR;
            }

            float radius = tag.getFloat(
                    ArrowAdditive.TAG_RADIUS
            );

            if (radius > 0.0F && radius != 1.0F) {
                return ArrowAdditive.GLOWSTONE;
            }

            float life = tag.getFloat(
                    ArrowAdditive.TAG_CLOUD_LIFE
            );

            if (life > 0.0F && life != 1.0F) {
                return ArrowAdditive.DRAGON_BREATH;
            }
        }

        return null;
    }

    private static Mix combineInternal(
            PotionContents arrowContents,
            int arrows,
            List<ItemStack> potionStacks,
            ArrowAdditive additive,
            double previousDurationFactor
    ) {
        if (arrows <= 0
                || potionStacks.isEmpty()
                || !arrowContents.hasEffects()) {
            return null;
        }

        Map<Holder<MobEffect>, MobEffectInstance> merged =
                new LinkedHashMap<>();

        List<MobEffectInstance> potionEffects =
                new ArrayList<>();

        for (ItemStack stack : potionStacks) {
            PotionContents contents = contentsOf(stack);

            if (!isPotion(stack) || !contents.hasEffects()) {
                return null;
            }

            for (MobEffectInstance effect : contents.getAllEffects()) {
                potionEffects.add(effect);

                merged.merge(
                        effect.getEffect(),
                        effect,
                        EffectArrowRecipe::stronger
                );
            }
        }

        List<MobEffectInstance> arrowEffects =
                new ArrayList<>();

        for (MobEffectInstance effect : arrowContents.getAllEffects()) {
            arrowEffects.add(effect);
        }

        double arrowFactor = arrowContents.potion().isPresent()
                ? 1.0
                : dilution(arrowEffects.size());

        // Убираем прежнее разбавление и множитель добавки,
        // прежде чем рассчитывать новый результат.
        for (MobEffectInstance effect : arrowEffects) {
            MobEffectInstance restored = scaled(
                    effect,
                    1.0 / (arrowFactor * previousDurationFactor)
            );

            merged.merge(
                    effect.getEffect(),
                    restored,
                    EffectArrowRecipe::stronger
            );
        }

        if (merged.size() > ModBalance.MAX_MIXED_EFFECTS) {
            return null;
        }

        MobEffectCategory category = null;

        for (MobEffectInstance effect : merged.values()) {
            MobEffectCategory current = effect.getEffect()
                    .value()
                    .getCategory();

            if (category == null) {
                category = current;
            } else if (category != current) {
                return null;
            }
        }

        double factor = dilution(merged.size());

        double additiveFactor = additive == null
                ? 1.0
                : additive.durationFactor;

        List<MobEffectInstance> result = new ArrayList<>();

        for (MobEffectInstance effect : merged.values()) {
            int same = 0;

            for (MobEffectInstance potionEffect : potionEffects) {
                if (potionEffect.getEffect().equals(effect.getEffect())
                        && potionEffect.getAmplifier()
                        == effect.getAmplifier()) {
                    same++;
                }
            }

            double bonus = 1.0
                    + ModBalance.EXTRA_PER_IDENTICAL_POTION
                    * Math.max(0, same - 1);

            result.add(scaled(
                    effect,
                    factor * bonus * additiveFactor
            ));
        }

        return new Mix(arrows, result, additive);
    }

    /**
     * Причина отказа для красной подсказки в окне.
     */
    public static String failReason(
            PotionContents arrowContents,
            List<ItemStack> potionStacks
    ) {
        if (!arrowContents.hasEffects() || potionStacks.isEmpty()) {
            return null;
        }

        Set<Holder<MobEffect>> effects = new LinkedHashSet<>();

        for (MobEffectInstance effect : arrowContents.getAllEffects()) {
            effects.add(effect.getEffect());
        }

        for (ItemStack stack : potionStacks) {
            for (MobEffectInstance effect : contentsOf(stack).getAllEffects()) {
                effects.add(effect.getEffect());
            }
        }

        if (effects.size() > ModBalance.MAX_MIXED_EFFECTS) {
            return "gui.fletchemy.too_many_effects";
        }

        MobEffectCategory category = null;

        for (Holder<MobEffect> effect : effects) {
            MobEffectCategory current = effect.value().getCategory();

            if (category == null) {
                category = current;
            } else if (category != current) {
                return "gui.fletchemy.mixed_categories";
            }
        }

        return null;
    }

    /**
     * Создаёт стрелы с эффектами, именем, режимом
     * и параметрами выбранной добавки.
     */
    public static ItemStack buildResult(Mix mix) {
        ItemStack result = new ItemStack(
                Items.TIPPED_ARROW,
                mix.arrows()
        );

        result.set(
                DataComponents.POTION_CONTENTS,
                new PotionContents(
                        Optional.empty(),
                        Optional.empty(),
                        mix.effects()
                )
        );

        result.set(
                DataComponents.CUSTOM_NAME,
                mixName(mix.effects())
        );

        ArrowMode.setDirect(result, mix.direct());

        List<Component> lore = new ArrayList<>();

        String modeKey = mix.direct()
                ? "tooltip.fletchemy.mode.direct"
                : "tooltip.fletchemy.mode.cloud";

        lore.add(Component.translatable(modeKey)
                .withStyle(ChatFormatting.GRAY)
                .withStyle(style -> style.withItalic(false)));

        ArrowAdditive additive = mix.additive();

        if (additive != null) {
            lore.add(additive.describe());

            if (mix.direct() && additive != ArrowAdditive.REDSTONE) {
                lore.add(Component.translatable(
                                "tooltip.fletchemy.mode.cloud_parameters_inactive"
                        )
                        .withStyle(ChatFormatting.DARK_GRAY)
                        .withStyle(style -> style.withItalic(false)));
            }
        }

        result.set(
                DataComponents.LORE,
                new ItemLore(lore)
        );

        if (additive != null) {
            CustomData.update(
                    DataComponents.CUSTOM_DATA,
                    result,
                    tag -> {
                        tag.putString(
                                TAG_ADDITIVE,
                                additive.name()
                        );

                        tag.putDouble(
                                TAG_DURATION_FACTOR,
                                additive.durationFactor
                        );

                        tag.putFloat(
                                ArrowAdditive.TAG_RADIUS,
                                additive.radiusFactor
                        );

                        tag.putFloat(
                                ArrowAdditive.TAG_CLOUD_LIFE,
                                additive.cloudLifeFactor
                        );

                        tag.putBoolean(
                                ArrowAdditive.TAG_FAST,
                                additive.fastCloud
                        );

                        tag.putBoolean(
                                ArrowAdditive.TAG_ALLIES,
                                additive.alliesOnly
                        );
                    }
            );
        }

        return result;
    }

    /**
     * Верстак: стрелы в боковых колонках,
     * зелья в центральной, без новой добавки.
     */
    private static Mix tryMix(CraftingInput input) {
        if (input.width() != 3 || input.height() != 3) {
            return null;
        }

        int arrows = 0;
        ItemStack sourceArrow = ItemStack.EMPTY;
        List<ItemStack> potionStacks = new ArrayList<>();

        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                ItemStack stack = input.getItem(x, y);

                if (stack.isEmpty()) {
                    continue;
                }

                if (x == 1) {
                    potionStacks.add(stack);
                } else {
                    if (!stack.is(Items.TIPPED_ARROW)) {
                        return null;
                    }

                    if (sourceArrow.isEmpty()) {
                        sourceArrow = stack;
                    } else if (!ItemStack.isSameItemSameComponents(
                            sourceArrow,
                            stack
                    )) {
                        return null;
                    }

                    arrows++;
                }
            }
        }

        if (sourceArrow.isEmpty()) {
            return null;
        }

        return combine(
                sourceArrow,
                arrows,
                potionStacks,
                null
        );
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return tryMix(input) != null;
    }

    @Override
    public ItemStack assemble(
            CraftingInput input,
            HolderLookup.Provider registries
    ) {
        Mix mix = tryMix(input);

        return mix == null
                ? ItemStack.EMPTY
                : buildResult(mix);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.EFFECT_ARROW;
    }
}