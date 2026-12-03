package com.arutzo.fletchemy;

import com.arutzo.fletchemy.menu.FletchingMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;

public class ModMenus {
    public static final MenuType<FletchingMenu> FLETCHING = Registry.register(
            BuiltInRegistries.MENU,
            Fletchemy.id("fletching"),
            new ExtendedScreenHandlerType<>(FletchingMenu::new, BlockPos.STREAM_CODEC));

    public static void init() {
        // пустой метод: вызов нужен, чтобы класс загрузился и меню зарегистрировалось
    }
}