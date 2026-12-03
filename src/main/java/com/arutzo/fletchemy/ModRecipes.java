package com.arutzo.fletchemy;

import com.arutzo.fletchemy.recipe.EffectArrowRecipe;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

public class ModRecipes {
    public static final RecipeSerializer<EffectArrowRecipe> EFFECT_ARROW = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER,
            Fletchemy.id("effect_arrow"),
            new SimpleCraftingRecipeSerializer<>(EffectArrowRecipe::new));

    public static void init() {
        // пустой метод: вызов нужен, чтобы рецепт зарегистрировался
    }
}