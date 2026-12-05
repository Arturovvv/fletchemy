package com.arutzo.fletchemy.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;

public final class HudPositionSettings {
    private static final Path FILE = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("fletchemy-hud.properties");

    private static final String[] NAMES = {
            "Сверху слева",
            "По центру слева",
            "По центру справа",
            "Снизу слева",
            "Слева от хотбара",
            "Справа от хотбара",
            "Снизу справа",
            "Свободно"
    };

    private static final int FREE_POSITION = NAMES.length - 1;
    private static final int PREVIEW_SIZE = 22;

    private record Settings(int position, int customX, int customY, boolean enabled) {
    }

    private static final Settings INITIAL_SETTINGS = load();
    private static int position = INITIAL_SETTINGS.position();
    private static int customX = INITIAL_SETTINGS.customX();
    private static int customY = INITIAL_SETTINGS.customY();
    private static boolean enabled = INITIAL_SETTINGS.enabled();

    private HudPositionSettings() {
    }

    /** Показывать ли HUD-ячейку с выбранной стрелой. */
    public static boolean isEnabled() {
        return enabled;
    }

    private static Settings load() {
        if (!Files.exists(FILE)) {
            return new Settings(4, -1, -1, true);
        }

        Properties properties = new Properties();

        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);

            int loadedPosition = parseInt(properties.getProperty("position"), 4);
            if (loadedPosition < 0 || loadedPosition >= NAMES.length) {
                loadedPosition = 4;
            }

            int loadedX = parseInt(properties.getProperty("customX"), -1);
            int loadedY = parseInt(properties.getProperty("customY"), -1);
            boolean loadedEnabled = Boolean.parseBoolean(
                    properties.getProperty("enabled", "true")
            );

            return new Settings(loadedPosition, loadedX, loadedY, loadedEnabled);
        } catch (IOException e) {
            System.err.println("Fletchemy: не удалось прочитать настройки HUD: " + e);
            return new Settings(4, -1, -1, true);
        }
    }

    private static int parseInt(String value, int fallback) {
        if (value == null) {
            return fallback;
        }

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("position", Integer.toString(position));
        properties.setProperty("customX", Integer.toString(customX));
        properties.setProperty("customY", Integer.toString(customY));
        properties.setProperty("enabled", Boolean.toString(enabled));

        try {
            Files.createDirectories(FILE.getParent());

            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Fletchemy HUD");
            }
        } catch (IOException e) {
            System.err.println("Fletchemy: не удалось сохранить настройки HUD: " + e);
        }
    }

    public static int[] getCoordinates(
            int width,
            int height,
            boolean offhandOnLeft,
            boolean offhandOnRight
    ) {
        int x;
        int y;

        if (position == FREE_POSITION && customX >= 0 && customY >= 0) {
            x = customX;
            y = customY;
        } else {
            int presetPosition = position == FREE_POSITION ? 4 : position;
            int[] preset = getPresetCoordinates(
                    presetPosition,
                    width,
                    height,
                    offhandOnLeft,
                    offhandOnRight
            );
            x = preset[0];
            y = preset[1];
        }

        x = Math.max(0, Math.min(x, Math.max(0, width - PREVIEW_SIZE)));
        y = Math.max(0, Math.min(y, Math.max(0, height - PREVIEW_SIZE)));

        return new int[]{x, y};
    }

    private static int[] getPresetCoordinates(
            int presetPosition,
            int width,
            int height,
            boolean offhandOnLeft,
            boolean offhandOnRight
    ) {
        int x;
        int y;

        switch (presetPosition) {
            case 0 -> {
                x = 2;
                y = 2;
            }
            case 1 -> {
                x = 2;
                y = (height - PREVIEW_SIZE) / 2;
            }
            case 2 -> {
                x = width - 24;
                y = (height - PREVIEW_SIZE) / 2;
            }
            case 3 -> {
                x = 2;
                y = height - PREVIEW_SIZE;
            }
            case 5 -> {
                x = width / 2 + (offhandOnRight ? 122 : 93);
                y = height - PREVIEW_SIZE;
            }
            case 6 -> {
                x = width - 24;
                y = height - PREVIEW_SIZE;
            }
            default -> {
                x = width / 2 - (offhandOnLeft ? 144 : 115);
                y = height - PREVIEW_SIZE;
            }
        }

        return new int[]{x, y};
    }

    private static int[] getScreenCoordinates(int width, int height) {
        LocalPlayer player = Minecraft.getInstance().player;

        boolean offhandOnLeft = player != null
                && !player.getOffhandItem().isEmpty()
                && player.getMainArm() == HumanoidArm.RIGHT;

        boolean offhandOnRight = player != null
                && !player.getOffhandItem().isEmpty()
                && player.getMainArm() == HumanoidArm.LEFT;

        return getCoordinates(width, height, offhandOnLeft, offhandOnRight);
    }

    private static void setCustomCoordinates(int x, int y, int width, int height) {
        customX = Math.max(0, Math.min(x, Math.max(0, width - PREVIEW_SIZE)));
        customY = Math.max(0, Math.min(y, Math.max(0, height - PREVIEW_SIZE)));
    }

    public static Screen createScreen(Screen parent) {
        return new SettingsScreen(parent);
    }

    private static class SettingsScreen extends Screen {
        private final Screen parent;
        private Button positionButton;
        private boolean draggingPreview;
        private double dragOffsetX;
        private double dragOffsetY;

        private SettingsScreen(Screen parent) {
            super(Component.literal("Настройки HUD колчана"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            int x = this.width / 2 - 100;
            int y = this.height / 2 - 10;

            // Клавиша смены стрелы: включить (R) / выключить.
            this.addRenderableWidget(
                    Button.builder(cycleKeyText(), button -> {
                        setCycleKeyEnabled(!cycleKeyEnabled());
                        button.setMessage(cycleKeyText());
                    }).bounds(x, y - 52, 200, 20).build()
            );

            // Включить / выключить HUD-иконку выбранной стрелы.
            this.addRenderableWidget(
                    Button.builder(enabledText(), button -> {
                        enabled = !enabled;
                        draggingPreview = false;
                        button.setMessage(enabledText());
                        positionButton.active = enabled;
                        save();
                    }).bounds(x, y - 26, 200, 20).build()
            );

            positionButton = this.addRenderableWidget(
                    Button.builder(positionText(), button -> {
                        position = (position + 1) % NAMES.length;
                        button.setMessage(positionText());
                        save();
                    }).bounds(x, y, 200, 20).build()
            );
            positionButton.active = enabled;

            this.addRenderableWidget(
                    Button.builder(Component.literal("Готово"), button -> onClose())
                            .bounds(x, y + 26, 200, 20)
                            .build()
            );
        }

        private static boolean cycleKeyEnabled() {
            KeyMapping key = FletchemyClient.cycleQuiverArrowKey;
            return key != null && !key.isUnbound();
        }

        private static void setCycleKeyEnabled(boolean on) {
            KeyMapping key = FletchemyClient.cycleQuiverArrowKey;
            if (key == null) {
                return;
            }

            key.setKey(on
                    ? InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_R)
                    : InputConstants.UNKNOWN);
            KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
        }

        private static Component cycleKeyText() {
            KeyMapping key = FletchemyClient.cycleQuiverArrowKey;
            Component value = cycleKeyEnabled()
                    ? key.getTranslatedKeyMessage()
                    : Component.literal("Выключена");
            return Component.literal("Клавиша смены стрелы: ").append(value);
        }

        private Component enabledText() {
            return Component.literal(
                    "HUD колчана: " + (enabled ? "Включён" : "Выключен")
            );
        }

        private Component positionText() {
            return Component.literal("Положение: " + NAMES[position]);
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            super.render(graphics, mouseX, mouseY, partialTick);

            if (enabled) {
                QuiverHud.renderPreview(graphics);
            }

            graphics.drawCenteredString(
                    this.font,
                    this.title,
                    this.width / 2,
                    this.height / 2 - 80,
                    0xFFFFFF
            );

            if (enabled && position == FREE_POSITION) {
                graphics.drawCenteredString(
                        this.font,
                        "Перетащите ячейку мышью",
                        this.width / 2,
                        this.height / 2 + 55,
                        0xC0C0C0
                );
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0 && enabled && position == FREE_POSITION) {
                int[] coordinates = getScreenCoordinates(this.width, this.height);
                int x = coordinates[0];
                int y = coordinates[1];

                if (mouseX >= x
                        && mouseX < x + PREVIEW_SIZE
                        && mouseY >= y
                        && mouseY < y + PREVIEW_SIZE) {
                    draggingPreview = true;
                    dragOffsetX = mouseX - x;
                    dragOffsetY = mouseY - y;
                    return true;
                }
            }

            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseDragged(
                double mouseX,
                double mouseY,
                int button,
                double dragX,
                double dragY
        ) {
            if (draggingPreview && button == 0) {
                setCustomCoordinates(
                        (int) Math.round(mouseX - dragOffsetX),
                        (int) Math.round(mouseY - dragOffsetY),
                        this.width,
                        this.height
                );
                return true;
            }

            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            if (draggingPreview && button == 0) {
                setCustomCoordinates(
                        (int) Math.round(mouseX - dragOffsetX),
                        (int) Math.round(mouseY - dragOffsetY),
                        this.width,
                        this.height
                );
                draggingPreview = false;
                save();
                return true;
            }

            return super.mouseReleased(mouseX, mouseY, button);
        }

        @Override
        public void onClose() {
            if (draggingPreview) {
                draggingPreview = false;
                save();
            }
            this.minecraft.setScreen(parent);
        }
    }
}