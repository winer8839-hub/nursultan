package ru.nursultan.port.ui;

import net.minecraft.client.gui.screens.Screen;
import ru.nursultan.port.Modules;

/** Выбор между новым (EzraDLC) и старым меню клиента. */
public final class MenuSwitch {
    private static Modules.Option newMenu;

    private MenuSwitch() {
    }

    private static Modules.Option menuSize;

    static float size() {
        return menuSize == null ? 0.7f : (float) menuSize.number();
    }

    public static void init() {
        Theme.init();
        menuSize = Modules.get("ClickGui").number("menuSize", "Размер меню", 0.7, 0.5, 1.0, 0.05);
        newMenu = Modules.get("ClickGui").bool("newMenu", "Новое меню", true);
    }

    public static Screen create() {
        return newMenu == null || newMenu.enabled() ? new EzraClickGui() : new NursultanScreen();
    }

    public static boolean isMenu(Screen screen) {
        return screen instanceof NursultanScreen || screen instanceof EzraClickGui;
    }
}
