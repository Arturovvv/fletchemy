package com.arutzo.fletchemy.client;

import com.arutzo.fletchemy.ModBalance;
import com.arutzo.fletchemy.menu.FletchingMenu;
import com.arutzo.fletchemy.recipe.EffectArrowRecipe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.ArrayList;
import java.util.List;

public class FletchingScreen
        extends AbstractContainerScreen<FletchingMenu> {

    private static final int ARROW_SLOT_INDEX = 0;
    private static final int FIRST_POTION_INDEX = 1;
    private static final int POTION_COUNT = 3;
    private static final int RESULT_SLOT_INDEX = 5;

    private static final int COLOR_TEXT = 0xFF404040;
    private static final int COLOR_ERROR = 0xFFB00000;

    private static final int PANEL = 0xFFC6C6C6;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int SHADOW = 0xFF555555;
    private static final int BLACK = 0xFF000000;
    private static final int SLOT_FILL = 0xFF8B8B8B;
    private static final int SLOT_DARK = 0xFF373737;

    private Button modeButton;

    public FletchingScreen(
            FletchingMenu menu,
            Inventory inventory,
            Component title
    ) {
        super(menu, inventory, title);

        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = 93;
    }

    @Override
    protected void init() {
        super.init();

        modeButton = this.addRenderableWidget(
                Button.builder(modeLabel(), button -> {
                    if (this.minecraft != null
                            && this.minecraft.gameMode != null) {
                        this.minecraft.gameMode.handleInventoryButtonClick(
                                this.menu.containerId,
                                FletchingMenu.MODE_BUTTON
                        );
                    }
                }).bounds(
                        this.leftPos + 108,
                        this.topPos + 5,
                        60,
                        16
                ).build()
        );
    }

    private Component modeLabel() {
        return Component.translatable(
                this.menu.isDirectMode()
                        ? "gui.fletchemy.mode.direct"
                        : "gui.fletchemy.mode.cloud"
        );
    }

    @Override
    public void render(
            GuiGraphics g,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        if (modeButton != null) {
            modeButton.setMessage(modeLabel());
        }

        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(
            GuiGraphics g,
            float partialTick,
            int mouseX,
            int mouseY
    ) {
        drawPanel(
                g,
                leftPos,
                topPos,
                leftPos + imageWidth,
                topPos + imageHeight
        );

        for (Slot slot : this.menu.slots) {
            drawSlot(
                    g,
                    leftPos + slot.x - 1,
                    topPos + slot.y - 1
            );
        }
    }

    private static void drawPanel(
            GuiGraphics g,
            int x0,
            int y0,
            int x1,
            int y1
    ) {
        g.fill(x0, y0, x1, y1, BLACK);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, PANEL);

        g.fill(x0 + 1, y0 + 1, x1 - 2, y0 + 3, WHITE);
        g.fill(x0 + 1, y0 + 1, x0 + 3, y1 - 2, WHITE);

        g.fill(x0 + 2, y1 - 3, x1 - 1, y1 - 1, SHADOW);
        g.fill(x1 - 3, y0 + 2, x1 - 1, y1 - 1, SHADOW);
    }

    private static void drawSlot(
            GuiGraphics g,
            int x,
            int y
    ) {
        g.fill(x, y, x + 18, y + 18, SLOT_FILL);

        g.fill(x, y, x + 17, y + 1, SLOT_DARK);
        g.fill(x, y, x + 1, y + 17, SLOT_DARK);

        g.fill(x + 1, y + 17, x + 18, y + 18, WHITE);
        g.fill(x + 17, y + 1, x + 18, y + 18, WHITE);
    }

    @Override
    protected void renderLabels(
            GuiGraphics g,
            int mouseX,
            int mouseY
    ) {
        g.drawString(
                this.font,
                this.title,
                this.titleLabelX,
                this.titleLabelY,
                COLOR_TEXT,
                false
        );

        g.drawString(
                this.font,
                this.playerInventoryTitle,
                this.inventoryLabelX,
                this.inventoryLabelY,
                COLOR_TEXT,
                false
        );

        label(g, "gui.fletchemy.arrows", 17);
        label(g, "gui.fletchemy.potions", 63);
        label(g, "gui.fletchemy.additive", 109);
        label(g, "gui.fletchemy.result", 157);

        ItemStack result = this.menu.getSlot(
                RESULT_SLOT_INDEX
        ).getItem();

        if (result.isEmpty()) {
            showFailReason(g);
            return;
        }

        PotionContents contents = result.get(
                DataComponents.POTION_CONTENTS
        );

        if (contents == null) {
            return;
        }

        int y = 58;
        int shown = 0;

        for (MobEffectInstance effect : contents.getAllEffects()) {
            if (shown >= ModBalance.MAX_MIXED_EFFECTS) {
                break;
            }

            int effectTicks = Math.max(
                    1,
                    effect.getDuration()
                            / ModBalance.CLOUD_EFFECT_DURATION_DIVISOR
            );

            int seconds = effectTicks / 20;

            String time = (seconds / 60)
                    + ":"
                    + String.format("%02d", seconds % 60);

            Component line = Component.empty()
                    .append(
                            effect.getEffect()
                                    .value()
                                    .getDisplayName()
                    )
                    .append(" " + time);

            g.drawString(
                    this.font,
                    line,
                    8,
                    y,
                    COLOR_TEXT,
                    false
            );

            y += 10;
            shown++;
        }
    }

    private void label(
            GuiGraphics g,
            String key,
            int centerX
    ) {
        Component text = Component.translatable(key);
        int width = this.font.width(text);

        int x = Math.max(
                3,
                Math.min(
                        centerX - width / 2,
                        this.imageWidth - 4 - width
                )
        );

        g.drawString(
                this.font,
                text,
                x,
                24,
                COLOR_TEXT,
                false
        );
    }

    private void showFailReason(GuiGraphics g) {
        ItemStack arrow = this.menu.getSlot(
                ARROW_SLOT_INDEX
        ).getItem();

        if (arrow.isEmpty()) {
            return;
        }

        List<ItemStack> potions = new ArrayList<>();

        for (int i = 0; i < POTION_COUNT; i++) {
            ItemStack stack = this.menu.getSlot(
                    FIRST_POTION_INDEX + i
            ).getItem();

            if (!stack.isEmpty()) {
                potions.add(stack);
            }
        }

        if (potions.isEmpty()) {
            return;
        }

        String key = EffectArrowRecipe.failReason(
                EffectArrowRecipe.contentsOf(arrow),
                potions
        );

        if (key == null) {
            return;
        }

        Component text = Component.translatable(
                key,
                ModBalance.MAX_MIXED_EFFECTS
        );

        int y = 58;

        for (FormattedCharSequence line : this.font.split(
                text,
                this.imageWidth - 16
        )) {
            g.drawString(
                    this.font,
                    line,
                    8,
                    y,
                    COLOR_ERROR,
                    false
            );

            y += 10;
        }
    }
}