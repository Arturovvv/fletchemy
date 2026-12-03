package com.arutzo.fletchemy.client;

import com.arutzo.fletchemy.item.QuiverItem;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

public final class QuiverHud {
    private static final ResourceLocation HOTBAR =
            ResourceLocation.fromNamespaceAndPath("minecraft", "hud/hotbar");

    private QuiverHud() {
    }

    public static void render(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;

        if (player == null
                || minecraft.options.hideGui
                || minecraft.screen != null
                || !HudPositionSettings.isEnabled()) {
            return;
        }

        HudData data = findQuiver(player);

        if (data == null) {
            return;
        }

        int[] coordinates = getCoordinates(graphics, player);
        drawHud(graphics, data.arrow(), coordinates[0], coordinates[1]);
    }

    public static void renderPreview(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;

        HudData data = player == null ? null : findQuiver(player);

        ItemStack arrow = data == null
                ? new ItemStack(Items.ARROW, 32)
                : data.arrow();

        int[] coordinates = getCoordinates(graphics, player);
        drawHud(graphics, arrow, coordinates[0], coordinates[1]);
    }

    private static int[] getCoordinates(GuiGraphics graphics, LocalPlayer player) {
        boolean offhandOnLeft = player != null
                && !player.getOffhandItem().isEmpty()
                && player.getMainArm() == HumanoidArm.RIGHT;

        boolean offhandOnRight = player != null
                && !player.getOffhandItem().isEmpty()
                && player.getMainArm() == HumanoidArm.LEFT;

        return HudPositionSettings.getCoordinates(
                graphics.guiWidth(),
                graphics.guiHeight(),
                offhandOnLeft,
                offhandOnRight
        );
    }

    private static void drawHud(
            GuiGraphics graphics,
            ItemStack arrow,
            int x,
            int y
    ) {
        Minecraft minecraft = Minecraft.getInstance();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // Ячейка 22x22 из ванильной текстуры хотбара (182x22):
        // левая половина первого слота + правая половина последнего слота.
        graphics.blitSprite(HOTBAR, 182, 22, 0, 0, x, y, 11, 22);
        graphics.blitSprite(HOTBAR, 182, 22, 171, 0, x + 11, y, 11, 22);

        RenderSystem.disableBlend();

        // Как в ванильном хотбаре: предмет на (x + 3, y + 3).
        if (!arrow.isEmpty()) {
            graphics.renderItem(arrow, x + 3, y + 3);

            graphics.renderItemDecorations(
                    minecraft.font,
                    arrow,
                    x + 3,
                    y + 3,
                    Integer.toString(arrow.getCount())
            );
        } else {
            graphics.drawString(
                    minecraft.font,
                    "0",
                    x + 8,
                    y + 7,
                    0xFFFFFF,
                    true
            );
        }
    }

    private record HudData(ItemStack quiver, ItemStack arrow) {
    }

    private static HudData findQuiver(LocalPlayer player) {
        HudData firstEmpty = null;

        // Сначала инвентарь.
        for (ItemStack stack : player.getInventory().items) {
            HudData data = readQuiver(stack);

            if (data == null) {
                continue;
            }

            if (!data.arrow().isEmpty()) {
                return data;
            }

            if (firstEmpty == null) {
                firstEmpty = data;
            }
        }

        // Затем вторая рука.
        for (ItemStack stack : player.getInventory().offhand) {
            HudData data = readQuiver(stack);

            if (data == null) {
                continue;
            }

            if (!data.arrow().isEmpty()) {
                return data;
            }

            if (firstEmpty == null) {
                firstEmpty = data;
            }
        }

        // Затем нагрудный слот.
        HudData chest = readQuiver(player.getItemBySlot(EquipmentSlot.CHEST));

        if (chest != null && !chest.arrow().isEmpty()) {
            return chest;
        }

        return firstEmpty != null ? firstEmpty : chest;
    }

    private static HudData readQuiver(ItemStack stack) {
        if (!(stack.getItem() instanceof QuiverItem)) {
            return null;
        }

        NonNullList<ItemStack> arrows =
                NonNullList.withSize(QuiverItem.SIZE, ItemStack.EMPTY);

        stack.getOrDefault(
                DataComponents.CONTAINER,
                ItemContainerContents.EMPTY
        ).copyInto(arrows);

        int start = QuiverItem.getSelectedSlot(stack);

        for (int step = 0; step < QuiverItem.SIZE; step++) {
            int slot = (start + step) % QuiverItem.SIZE;
            ItemStack arrow = arrows.get(slot);

            if (!arrow.isEmpty() && arrow.is(ItemTags.ARROWS)) {
                return new HudData(stack, arrow);
            }
        }

        return new HudData(stack, ItemStack.EMPTY);
    }
}