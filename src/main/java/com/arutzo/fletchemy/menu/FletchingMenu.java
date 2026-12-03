package com.arutzo.fletchemy.menu;

import com.arutzo.fletchemy.ModMenus;
import com.arutzo.fletchemy.recipe.ArrowAdditive;
import com.arutzo.fletchemy.recipe.ArrowMode;
import com.arutzo.fletchemy.recipe.EffectArrowRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

public class FletchingMenu extends AbstractContainerMenu {

    // Слоты стола.
    private static final int ARROW_SLOT = 0;
    private static final int POTION_FIRST = 1;
    private static final int POTION_COUNT = 3;
    private static final int ADDITIVE_SLOT = 4;
    private static final int INPUT_COUNT = 5;
    private static final int RESULT_SLOT = 5;

    // Инвентарь игрока: начало включительно, конец не включительно.
    private static final int PLAYER_START = 6;
    private static final int PLAYER_END = 42;

    // Номер действия кнопки переключения режима.
    public static final int MODE_BUTTON = 0;

    private final ContainerLevelAccess access;

    // 0 — облако, 1 — прямое попадание.
    // DataSlot передаёт выбранное значение с сервера клиенту.
    private final DataSlot directMode = DataSlot.standalone();

    // Запоминаем исходные стрелы, чтобы изменение зелий
    // или добавки не сбрасывало выбранный режим.
    private ItemStack modeSource = ItemStack.EMPTY;

    // Чтобы звук ошибки играл один раз, а не при каждом изменении слотов.
    private boolean wasFailing = false;

    private final Container inputs = new SimpleContainer(INPUT_COUNT) {
        @Override
        public void setChanged() {
            super.setChanged();
            FletchingMenu.this.slotsChanged(this);
        }
    };

    private final Container output = new SimpleContainer(1);

    public FletchingMenu(
            int syncId,
            Inventory playerInventory,
            BlockPos pos
    ) {
        super(ModMenus.FLETCHING, syncId);

        this.access = ContainerLevelAccess.create(
                playerInventory.player.level(),
                pos
        );

        this.addDataSlot(this.directMode);

        // Слот 0: стрелы с эффектами.
        this.addSlot(new Slot(inputs, ARROW_SLOT, 8, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.TIPPED_ARROW);
            }
        });

        // Слоты 1–3: зелья.
        for (int i = 0; i < POTION_COUNT; i++) {
            this.addSlot(new Slot(
                    inputs,
                    POTION_FIRST + i,
                    36 + i * 18,
                    35
            ) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return EffectArrowRecipe.isPotion(stack);
                }
            });
        }

        // Слот 4: зарегистрированная добавка.
        this.addSlot(new Slot(inputs, ADDITIVE_SLOT, 100, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ArrowAdditive.of(stack) != null;
            }
        });

        // Слот 5: результат.
        this.addSlot(new Slot(output, 0, 148, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return this.hasItem() && getCarried().isEmpty();
            }

            @Override
            public ItemStack remove(int amount) {
                // Результат всегда забирается целиком.
                return super.remove(this.getItem().getCount());
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                inputs.removeItem(
                        ARROW_SLOT,
                        inputs.getItem(ARROW_SLOT).getCount()
                );

                for (int i = 0; i < POTION_COUNT; i++) {
                    inputs.removeItem(POTION_FIRST + i, 1);
                }

                inputs.removeItem(ADDITIVE_SLOT, 1);

                // Звук готовых стрел (как у зельеварки).
                player.playSound(SoundEvents.BREWING_STAND_BREW, 0.6F, 1.2F);

                super.onTake(player, stack);
            }
        });

        // Основной инвентарь игрока.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(
                        playerInventory,
                        col + row * 9 + 9,
                        8 + col * 18,
                        104 + row * 18
                ));
            }
        }

        // Хотбар.
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(
                    playerInventory,
                    col,
                    8 + col * 18,
                    162
            ));
        }
    }

    private void updateResult() {
        ItemStack arrows = inputs.getItem(ARROW_SLOT);

        /*
         * Когда кладём другую разновидность стрел,
         * подставляем её сохранённый режим.
         *
         * Изменение только количества не сбрасывает
         * выбор, сделанный кнопкой.
         */
        if (!ItemStack.isSameItemSameComponents(arrows, modeSource)) {
            modeSource = arrows.copy();

            directMode.set(
                    ArrowMode.isDirect(arrows) ? 1 : 0
            );
        }

        List<ItemStack> potions = new ArrayList<>();

        for (int i = 0; i < POTION_COUNT; i++) {
            ItemStack potion = inputs.getItem(
                    POTION_FIRST + i
            );

            if (!potion.isEmpty()) {
                potions.add(potion);
            }
        }

        ArrowAdditive additive = ArrowAdditive.of(
                inputs.getItem(ADDITIVE_SLOT)
        );

        EffectArrowRecipe.Mix mix = null;

        if (arrows.is(Items.TIPPED_ARROW)) {
            mix = EffectArrowRecipe.combine(
                    arrows,
                    arrows.getCount(),
                    potions,
                    additive
            );
        }

        if (mix != null) {
            // Для стола режим результата задаёт переключатель.
            mix = new EffectArrowRecipe.Mix(
                    mix.arrows(),
                    mix.effects(),
                    mix.additive(),
                    isDirectMode()
            );
        }

        // Звук ошибки: один раз, когда появляется красная подсказка.
        boolean failing = false;

        if (mix == null
                && arrows.is(Items.TIPPED_ARROW)
                && !potions.isEmpty()) {
            failing = EffectArrowRecipe.failReason(
                    EffectArrowRecipe.contentsOf(arrows),
                    potions
            ) != null;
        }

        wasFailing = failing;

        output.setItem(
                0,
                mix == null
                        ? ItemStack.EMPTY
                        : EffectArrowRecipe.buildResult(mix)
        );
    }

    public boolean isDirectMode() {
        return directMode.get() == 1;
    }

    /**
     * Обрабатывает на сервере нажатие кнопки режима.
     */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != MODE_BUTTON || !stillValid(player)) {
            return false;
        }

        directMode.set(isDirectMode() ? 0 : 1);

        updateResult();
        broadcastChanges();

        return true;
    }

    @Override
    public void slotsChanged(Container container) {
        if (container == this.inputs) {
            updateResult();
        }

        super.slotsChanged(container);
    }

    @Override
    public boolean canTakeItemForPickAll(
            ItemStack stack,
            Slot slot
    ) {
        return slot.container != this.output;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index == RESULT_SLOT) {
            // Результат забирается обычным кликом.
            return ItemStack.EMPTY;
        }

        ItemStack moved = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            moved = stack.copy();

            if (index < PLAYER_START) {
                // Из стола в инвентарь.
                if (!this.moveItemStackTo(
                        stack,
                        PLAYER_START,
                        PLAYER_END,
                        true
                )) {
                    return ItemStack.EMPTY;
                }
            } else {
                // Из инвентаря в подходящий входной слот стола.
                if (!this.moveItemStackTo(
                        stack,
                        0,
                        INPUT_COUNT,
                        false
                )) {
                    return ItemStack.EMPTY;
                }
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return moved;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);

        // Возвращаем оставшиеся входные предметы игроку.
        this.clearContainer(player, this.inputs);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(
                access,
                player,
                Blocks.FLETCHING_TABLE
        );
    }
}