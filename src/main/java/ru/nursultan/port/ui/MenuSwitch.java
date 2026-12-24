package ru.nursultan.port.ui;

import net.minecraft.client.gui.screens.Screen;
import ru.nursultan.port.Modules;

/** Выбор между новым (EzraDLC) и старым меню клиента. */
public final class MenuSwitch {
    private static Modules.Option newMenu;

    private MenuSwitch() {
    }

    public static void init() {
        newMenu = Modules.get("ClickGui").bool("newMenuV2", "Новое меню (бета)", false);
    }

    public static Screen create() {
        return newMenu != null && newMenu.enabled() ? new EzraMenuScreen() : new NursultanScreen();
    }

    public static boolean isMenu(Screen screen) {
        return screen instanceof NursultanScreen || screen instanceof EzraMenuScreen;
    }
}
