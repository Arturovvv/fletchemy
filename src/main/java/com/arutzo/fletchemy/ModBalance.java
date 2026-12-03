package com.arutzo.fletchemy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.DoubleConsumer;

/** Баланс загружается из config/fletchemy.json при запуске игры. */
public final class ModBalance {
    private ModBalance() {
    }

    // Пока оставляем постоянными: интерфейс и ванильная подсказка рассчитаны на /8 и 3 эффекта.
    public static final int CLOUD_EFFECT_DURATION_DIVISOR = 8;
    public static final int MAX_MIXED_EFFECTS = 3;

    public static float CLOUD_RADIUS = 2.5F;
    public static float CLOUD_RADIUS_ON_USE = -0.25F;
    public static int CLOUD_DURATION_TICKS = 200;
    public static int CLOUD_WAIT_TIME_TICKS = 15;
    public static int SUGAR_CLOUD_WAIT_TIME_TICKS = 0;

    // Индекс = количество эффектов, 0-й элемент не используется.
    public static final double[] MIX_DILUTION = {1.0, 1.0, 0.6, 0.4};
    public static double EXTRA_PER_IDENTICAL_POTION = 0.15;
    public static double REDSTONE_DURATION_FACTOR = 1.25;
    public static double GLOWSTONE_DURATION_FACTOR = 0.75;
    public static float GLOWSTONE_RADIUS_FACTOR = 1.5F;
    public static float DRAGON_BREATH_CLOUD_LIFE_FACTOR = 2.0F;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private record Setting(String key, double defaultValue, double min, double max,
                           boolean integer, DoubleConsumer setter) {
    }

    private static List<Setting> settings() {
        return List.of(
                new Setting("cloudRadius", 2.5, 0.5, 32, false,
                        v -> CLOUD_RADIUS = (float) v),
                new Setting("cloudRadiusOnUse", -0.25, -32, 0, false,
                        v -> CLOUD_RADIUS_ON_USE = (float) v),
                new Setting("cloudDurationTicks", 200, 1, 72000, true,
                        v -> CLOUD_DURATION_TICKS = (int) v),
                new Setting("cloudWaitTimeTicks", 15, 0, 1200, true,
                        v -> CLOUD_WAIT_TIME_TICKS = (int) v),
                new Setting("sugarCloudWaitTimeTicks", 0, 0, 1200, true,
                        v -> SUGAR_CLOUD_WAIT_TIME_TICKS = (int) v),
                new Setting("oneEffectDurationFactor", 1.0, 0.01, 1, false,
                        v -> MIX_DILUTION[1] = v),
                new Setting("twoEffectsDurationFactor", 0.6, 0.01, 1, false,
                        v -> MIX_DILUTION[2] = v),
                new Setting("threeEffectsDurationFactor", 0.4, 0.01, 1, false,
                        v -> MIX_DILUTION[3] = v),
                new Setting("extraPerIdenticalPotion", 0.15, 0, 1, false,
                        v -> EXTRA_PER_IDENTICAL_POTION = v),
                new Setting("redstoneDurationFactor", 1.25, 1, 16, false,
                        v -> REDSTONE_DURATION_FACTOR = v),
                new Setting("glowstoneDurationFactor", 0.75, 0.01, 1, false,
                        v -> GLOWSTONE_DURATION_FACTOR = v),
                new Setting("glowstoneRadiusFactor", 1.5, 1, 8, false,
                        v -> GLOWSTONE_RADIUS_FACTOR = (float) v),
                new Setting("dragonBreathCloudLifeFactor", 2.0, 1, 16, false,
                        v -> DRAGON_BREATH_CLOUD_LIFE_FACTOR = (float) v)
        );
    }

    /** Вызывать до регистрации предметов, рецептов и меню. Перезагрузки на лету пока нет. */
    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir()
                .resolve("fletchemy.json");
        List<Setting> entries = settings();
        for (Setting setting : entries) {
            setting.setter().accept(setting.defaultValue());
        }

        try {
            // Единственная ссылка на старое имя: перенос настроек при переименовании.
            // Старый файл сохраняем, существующий новый файл не перезаписываем.
            Path previousConfig = path.resolveSibling("flatching-table-expanded.json");
            if (!Files.exists(path) && Files.isRegularFile(previousConfig)) {
                Files.copy(previousConfig, path);
                Fletchemy.LOGGER.info("Copied previous balance config from {} to {}", previousConfig, path);
            }
            if (!Files.exists(path)) {
                Files.createDirectories(path.getParent());
                JsonObject defaults = new JsonObject();
                for (Setting setting : entries) {
                    if (setting.integer()) {
                        defaults.addProperty(setting.key(), (int) setting.defaultValue());
                    } else {
                        defaults.addProperty(setting.key(), setting.defaultValue());
                    }
                }
                try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                    GSON.toJson(defaults, writer);
                }
                Fletchemy.LOGGER.info("Created balance config: {}", path);
                return;
            }

            JsonObject json;
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (!parsed.isJsonObject()) {
                    throw new IllegalArgumentException("Config must contain a JSON object");
                }
                json = parsed.getAsJsonObject();
            }

            // Сначала проверяем ВСЕ значения, чтобы при ошибке не загрузить половину настроек.
            double[] values = new double[entries.size()];
            for (int i = 0; i < entries.size(); i++) {
                values[i] = readNumber(json, entries.get(i));
            }
            if (values[3] >= values[2] || values[4] >= values[2]) {
                throw new IllegalArgumentException(
                        "Both cloud wait times must be less than cloudDurationTicks");
            }
            for (int i = 0; i < entries.size(); i++) {
                entries.get(i).setter().accept(values[i]);
            }
            Fletchemy.LOGGER.info("Loaded balance config: {}", path);
        } catch (IOException | RuntimeException exception) {
            // Повреждённый файл не перезаписываем: пользователь сможет его исправить.
            Fletchemy.LOGGER.error(
                    "Cannot load balance config {}. Using defaults; the file was not replaced.",
                    path, exception);
        }
    }

    private static double readNumber(JsonObject json, Setting setting) {
        JsonElement element = json.get(setting.key());
        if (element == null) {
            return setting.defaultValue();
        }
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException(setting.key() + " must be a number");
        }
        double value = element.getAsDouble();
        if (!Double.isFinite(value) || value < setting.min() || value > setting.max()
                || (setting.integer() && value != Math.rint(value))) {
            throw new IllegalArgumentException(setting.key() + " must be "
                    + (setting.integer() ? "an integer" : "a number")
                    + " from " + setting.min() + " to " + setting.max());
        }
        return value;
    }
}
