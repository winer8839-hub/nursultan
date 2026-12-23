package ru.nursultan.port.extra;

/** Дополнительные функции, добавленные поверх порта. Существующие модули не затрагиваются. */
public final class ExtraFeatures {
    private static boolean initialized;

    private ExtraFeatures() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        ZoomFeature.init();
        DeathPointFeature.init();
        BedwarsBridgeFeature.init();
        SafeWalkFeature.init();
        BlockRefillFeature.init();
        AutoMinerFeature.init();
        AutoWoodcutterFeature.init();
        StructureFinderFeature.init();
        ExtraCommands.init();
        FakePlayerFeature.init();
        ru.nursultan.port.visual.ExtraVisuals.init();
        ru.nursultan.port.visual.EspSuite.init();
        MovementExtras.init();
        PlayerModelTweaks.init();
        ru.nursultan.port.fake.FakeItems.init();
        ru.nursultan.port.fake.FakeCars.init();
    }
}
