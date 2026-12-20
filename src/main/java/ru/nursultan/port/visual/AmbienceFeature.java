package ru.nursultan.port.visual;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import org.joml.Vector4f;
import ru.nursultan.port.Modules;

import java.time.LocalTime;

/**
 * Ambience: overrides client world time and fog color/distances.
 */
public final class AmbienceFeature {
    private static Modules.Entry module;
    private static Modules.Option time;
    private static Modules.Option fog;
    private static Modules.Option fogColor;
    private static Modules.Option fogStart;
    private static Modules.Option fogEnd;

    private AmbienceFeature() {
    }

    public static void init() {
        module = Modules.implement("Ambience");
        time = module.choice("time", "Время", "Ночь",
            "Не менять", "Рассвет", "Утро", "День", "Вечер", "Заход солнца", "Ночь", "Время из реальной жизни");
        fog = module.choice("fog", "Туман", "Ничего не делать", "Ничего не делать", "Очистить", "Переопределить");
        fogColor = module.color("fogColor", "Цвет тумана", -5332236)
            .visibleWhen(() -> fog.selected("Переопределить"));
        fogStart = module.number("fogStart", "Начало тумана", 1.0, 0.1, 1.5, 0.1)
            .visibleWhen(() -> fog.selected("Переопределить"));
        fogEnd = module.number("fogEnd", "Конец тумана", 1.0, 0.1, 1.5, 0.1)
            .visibleWhen(() -> fog.selected("Переопределить"));
    }

    public static boolean enabled() {
        return module != null && module.enabled();
    }

    public static long timeOverride() {
        if (!enabled() || time == null) {
            return -1L;
        }
        return switch (String.valueOf(time.value())) {
            case "Рассвет" -> 23100L;
            case "Утро" -> 100L;
            case "День" -> 5000L;
            case "Вечер" -> 12000L;
            case "Заход солнца" -> 12500L;
            case "Ночь" -> 17000L;
            case "Время из реальной жизни" -> {
                long raw = (long) (LocalTime.now().toNanoOfDay() / 8.64e13 * 24000.0 - 6000.0);
                yield ((raw % 24000L) + 24000L) % 24000L;
            }
            default -> -1L;
        };
    }

    public static void onTick(Minecraft mc) {
        long target = timeOverride();
        if (target >= 0L && mc.level != null) {
            mc.level.getLevelData().setDayTime(target);
        }
    }

    public static String fogMode() {
        if (!enabled() || fog == null) {
            return "Ничего не делать";
        }
        return String.valueOf(fog.value());
    }

    public static Vector4f applyFog(FogData data, Vector4f vanillaColor, float renderDistanceBlocks) {
        if (!enabled() || data == null) {
            return vanillaColor;
        }
        String mode = fogMode();
        if ("Очистить".equals(mode)) {
            data.environmentalStart = Math.max(data.environmentalStart, renderDistanceBlocks * 10.0f);
            data.environmentalEnd = Math.max(data.environmentalEnd, renderDistanceBlocks * 12.0f);
            data.renderDistanceStart = renderDistanceBlocks * 10.0f;
            data.renderDistanceEnd = renderDistanceBlocks * 12.0f;
            return vanillaColor;
        }
        if ("Переопределить".equals(mode)) {
            float startFrac = (float) fogStart.number();
            float endFrac = (float) fogEnd.number();
            float baseDist = Math.max(16.0f, renderDistanceBlocks);
            float start = baseDist * startFrac * 0.5f;
            float end = Math.max(start + 4.0f, baseDist * endFrac);
            data.environmentalStart = start;
            data.environmentalEnd = end;
            data.renderDistanceStart = start;
            data.renderDistanceEnd = end;
            data.skyEnd = end;
            int argb = fogColor.argb();
            float a = ((argb >>> 24) & 0xFF) / 255.0f;
            float r = ((argb >>> 16) & 0xFF) / 255.0f;
            float g = ((argb >>> 8) & 0xFF) / 255.0f;
            float b = (argb & 0xFF) / 255.0f;
            return new Vector4f(r, g, b, Math.max(0.05f, a));
        }
        return vanillaColor;
    }

    public static boolean shouldLockDayTime(ClientLevel ignored) {
        return timeOverride() >= 0L;
    }
}
