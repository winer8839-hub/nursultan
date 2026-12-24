package ru.nursultan.port.ui;

import ru.nursultan.port.Modules;

final class Theme {
    static boolean blur = false, glow = true;
    private static Modules.Option choice;

    static void init() {
        choice = Modules.implement("MenuTheme").choice("theme", "Тема", "Чёрно-белая",
                "Чёрно-белая", "Синяя", "Красная", "Фиолетовая");
    }
    private static String name() { return choice == null ? "Чёрно-белая" : choice.value(); }
    static int accent() {
        return switch (name()) {
            case "Синяя" -> 0x3B7DDD;
            case "Красная" -> 0x9B2C2C;
            case "Фиолетовая" -> 0x6D3FC4;
            default -> 0x5E5E5E;
        };
    }
    /** Every theme except the blue one turns the base colors into shades of gray. */
    static int color(int argb) {
        if (name().equals("Синяя")) return argb;
        int l = (((argb >> 16) & 255) * 30 + ((argb >> 8) & 255) * 59 + (argb & 255) * 11) / 100;
        return (argb & 0xFF000000) | l << 16 | l << 8 | l;
    }
}
