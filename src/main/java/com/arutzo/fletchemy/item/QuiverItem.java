package com.arutzo.fletchemy.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class QuiverItem extends Item implements Equipable {
    public static final int SIZE = 5;
    private static final String SELECTED_KEY = "quiver_selected";

    public QuiverItem(Properties properties) {
        super(properties);
    }

    // Колчан надевается в слот груди; при надевании играет шорох кожи.
    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.CHEST;
    }

    @Override
    public Holder<SoundEvent> getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    /** Номер выбранного слота (0..SIZE-1). Если ничего не выбрано, то 0. */
    public static int getSelectedSlot(ItemStack quiver) {
        CustomData data = quiver.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        int slot = data.copyTag().getInt(SELECTED_KEY);
        return (slot >= 0 && slot < SIZE) ? slot : 0;
    }

    public static void setSelectedSlot(ItemStack quiver, int slot) {
        CustomData.update(DataComponents.CUSTOM_DATA, quiver, tag -> tag.putInt(SELECTED_KEY, slot));
    }

    /** Колчан игрока: сначала надетый, потом любой из инвентаря. */
    public static ItemStack findQuiver(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof QuiverItem) {
            return chest;
        }

        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof QuiverItem) {
                return stack;
            }
        }

        return ItemStack.EMPTY;
    }


    /** Переключает выбор на следующую непустую ячейку. Вызывать только на сервере. */
    public static void cycleSelectedArrow(Level level, Player player, ItemStack quiver) {
        QuiverContainer container = new QuiverContainer(quiver);
        int current = getSelectedSlot(quiver);
        int next = -1;

        for (int step = 1; step <= SIZE; step++) {
            int candidate = (current + step) % SIZE;
            if (!container.getItem(candidate).isEmpty()) {
                next = candidate;
                break;
            }
        }

        if (next < 0) {
            player.displayClientMessage(
                    Component.translatable("message.fletchemy.quiver_no_arrows"), true);
            return;
        }

        setSelectedSlot(quiver, next);
        playWorldSound(level, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.6F, 1.4F);

        player.displayClientMessage(
                Component.translatable(
                        "message.fletchemy.quiver_selected",
                        container.getItem(next).getHoverName()
                ),
                true
        );
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Shift + ПКМ: переключить выбранную стрелу
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                cycleSelectedArrow(level, player, stack);
            }

            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        // Обычное ПКМ: открыть окно колчана
        if (!level.isClientSide) {
            QuiverContainer container = new QuiverContainer(stack);
            player.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new QuiverMenu(id, inventory, container, stack, hand),
                    stack.getHoverName()
            ));
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /**
     * ПКМ по ячейке инвентаря, когда колчан находится на курсоре:
     * переносит одну стрелу. Shift+ПКМ обрабатывается миксином меню.
     */
    @Override
    public boolean overrideStackedOnOther(
            ItemStack quiverStack,
            Slot slot,
            ClickAction action,
            Player player
    ) {
        if (action != ClickAction.SECONDARY) {
            return false;
        }

        return extractArrowFromQuiver(
                quiverStack,
                slot,
                player,
                player.isShiftKeyDown()
        );
    }

    /**
     * ПКМ по колчану, когда на курсоре стрелы:
     * переносит одну стрелу; Shift+ПКМ — весь стак.
     */
    @Override
    public boolean overrideOtherStackedOnMe(
            ItemStack quiverStack,
            ItemStack arrowStack,
            Slot slot,
            ClickAction action,
            Player player,
            SlotAccess cursorStackReference
    ) {
        if (action != ClickAction.SECONDARY || !arrowStack.is(ItemTags.ARROWS)) {
            return false;
        }

        return insertArrowsIntoQuiver(
                quiverStack,
                arrowStack,
                slot,
                cursorStackReference,
                player.isShiftKeyDown(),
                player
        );
    }

    public static boolean extractArrowFromQuiver(
            ItemStack quiverStack,
            Slot targetSlot,
            Player player,
            boolean wholeStack
    ) {
        if (targetSlot.container != player.getInventory()) {
            return false;
        }

        QuiverContainer container = new QuiverContainer(quiverStack);
        int arrowSlot = findNextArrowSlot(container, getSelectedSlot(quiverStack));

        // Поглощаем ПКМ, чтобы пустой колчан не переместился неожиданно.
        if (arrowSlot < 0) {
            return true;
        }

        ItemStack storedArrow = container.getItem(arrowSlot);
        int amount = wholeStack ? storedArrow.getCount() : 1;
        ItemStack arrowToInsert = storedArrow.copyWithCount(amount);

        // При Shift переносим весь стак или ничего.
        if (!canFitIntoInventorySlot(targetSlot, arrowToInsert, amount)) {
            return true;
        }

        ItemStack remainder = targetSlot.safeInsert(arrowToInsert, amount);
        int inserted = amount - remainder.getCount();

        if (inserted <= 0) {
            return true;
        }

        playQuiverSound(player, SoundEvents.BUNDLE_REMOVE_ONE);

        storedArrow.shrink(inserted);

        if (storedArrow.isEmpty()) {
            container.setItem(arrowSlot, ItemStack.EMPTY);

            int nextArrowSlot = findNextArrowSlot(
                    container,
                    (arrowSlot + 1) % SIZE
            );

            setSelectedSlot(
                    quiverStack,
                    nextArrowSlot >= 0 ? nextArrowSlot : arrowSlot
            );
        } else {
            container.setChanged();
            setSelectedSlot(quiverStack, arrowSlot);
        }

        return true;
    }

    public static boolean insertArrowsIntoQuiver(
            ItemStack quiverStack,
            ItemStack carriedArrows,
            Slot quiverSlot,
            SlotAccess cursorStackReference,
            boolean wholeStack,
            Player player
    ) {
        if (!carriedArrows.is(ItemTags.ARROWS)) {
            return false;
        }

        int amount = wholeStack ? carriedArrows.getCount() : 1;
        QuiverContainer container = new QuiverContainer(quiverStack);
        int targetSlot = findInsertionSlot(
                container,
                quiverStack,
                carriedArrows,
                amount
        );

        // Поглощаем клик: если места нет, предметы остаются на месте.
        if (targetSlot < 0) {
            return true;
        }

        ItemStack remainingArrows = carriedArrows.copy();
        remainingArrows.shrink(amount);

        if (!cursorStackReference.set(
                remainingArrows.isEmpty() ? ItemStack.EMPTY : remainingArrows
        )) {
            return true;
        }

        ItemStack storedArrow = container.getItem(targetSlot);

        if (storedArrow.isEmpty()) {
            container.setItem(targetSlot, carriedArrows.copyWithCount(amount));
        } else {
            storedArrow.grow(amount);
            container.setChanged();
        }

        quiverSlot.setChanged();
        playQuiverSound(player, SoundEvents.BUNDLE_INSERT);
        return true;
    }

    // Звук для всех рядом, включая самого игрока (вызывается на сервере).
    private static void playWorldSound(
            Level level,
            Player player,
            SoundEvent sound,
            float volume,
            float pitch
    ) {
        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                sound,
                SoundSource.PLAYERS,
                volume,
                pitch
        );
    }

    private static void playQuiverSound(Player player, SoundEvent sound) {
        player.playSound(
                sound,
                0.8F,
                0.8F + player.level().getRandom().nextFloat() * 0.4F
        );
    }

    private static int findNextArrowSlot(QuiverContainer container, int startSlot) {
        for (int step = 0; step < SIZE; step++) {
            int slot = (startSlot + step) % SIZE;
            ItemStack arrow = container.getItem(slot);

            if (!arrow.isEmpty() && arrow.is(ItemTags.ARROWS)) {
                return slot;
            }
        }

        return -1;
    }

    private static int findInsertionSlot(
            QuiverContainer container,
            ItemStack quiverStack,
            ItemStack incomingArrow,
            int amount
    ) {
        int selectedSlot = getSelectedSlot(quiverStack);
        ItemStack selectedStack = container.getItem(selectedSlot);

        if (canStoreInQuiverSlot(selectedStack, incomingArrow, amount)) {
            return selectedSlot;
        }

        // Сначала ищем подходящий стак, начиная после выбранного слота.
        for (int step = 1; step < SIZE; step++) {
            int slot = (selectedSlot + step) % SIZE;
            ItemStack existing = container.getItem(slot);

            if (!existing.isEmpty()
                    && canStoreInQuiverSlot(existing, incomingArrow, amount)) {
                return slot;
            }
        }

        // Затем ищем пустую ячейку, начиная с выбранной.
        for (int step = 1; step <= SIZE; step++) {
            int slot = (selectedSlot + step) % SIZE;
            ItemStack existing = container.getItem(slot);

            if (existing.isEmpty()
                    && canStoreInQuiverSlot(existing, incomingArrow, amount)) {
                return slot;
            }
        }

        return -1;
    }

    private static boolean canStoreInQuiverSlot(
            ItemStack existing,
            ItemStack incoming,
            int amount
    ) {
        if (existing.isEmpty()) {
            return amount <= incoming.getMaxStackSize();
        }

        if (!ItemStack.isSameItemSameComponents(existing, incoming)) {
            return false;
        }

        int maxCount = Math.min(
                existing.getMaxStackSize(),
                incoming.getMaxStackSize()
        );

        return existing.getCount() + amount <= maxCount;
    }

    private static boolean canFitIntoInventorySlot(
            Slot slot,
            ItemStack arrow,
            int amount
    ) {
        if (!slot.mayPlace(arrow)) {
            return false;
        }

        ItemStack existing = slot.getItem();
        int maxCount = Math.min(
                slot.getMaxStackSize(arrow),
                arrow.getMaxStackSize()
        );

        if (existing.isEmpty()) {
            return amount <= maxCount;
        }

        if (!ItemStack.isSameItemSameComponents(existing, arrow)) {
            return false;
        }

        return existing.getCount() + amount <= maxCount;
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        QuiverContainer container = new QuiverContainer(stack);
        List<ItemStack> arrows = new ArrayList<>();

        for (int i = 0; i < SIZE; i++) {
            ItemStack arrow = container.getItem(i);

            if (!arrow.isEmpty()) {
                arrows.add(arrow.copy());
            }
        }

        if (arrows.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(
                new BundleTooltip(new BundleContents(arrows))
        );
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            List<Component> tooltip,
            TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltip, flag);

        QuiverContainer container = new QuiverContainer(stack);
        int selected = getSelectedSlot(stack);
        boolean empty = true;

        for (int i = 0; i < SIZE; i++) {
            ItemStack arrow = container.getItem(i);

            if (!arrow.isEmpty()) {
                empty = false;
                boolean isSelected = (i == selected);
                tooltip.add(Component.literal(
                                (isSelected ? "> " : "  ")
                                        + arrow.getCount()
                                        + " × "
                        )
                        .append(arrow.getHoverName())
                        .withStyle(isSelected ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
            }
        }

        if (empty) {
            tooltip.add(Component.translatable("tooltip.fletchemy.quiver_empty")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}