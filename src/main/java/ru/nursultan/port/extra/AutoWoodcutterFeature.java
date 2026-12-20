package ru.nursultan.port.extra;

import ru.nursultan.port.Modules;

/** AutoWoodcutter: бот сам находит деревья и срубает их. */
public final class AutoWoodcutterFeature {
    private AutoWoodcutterFeature() {
    }

    public static void init() {
        new BotCore(BotCore.Mode.WOOD, Modules.implement("AutoWoodcutter"));
    }
}
