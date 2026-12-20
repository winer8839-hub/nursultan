package ru.nursultan.port.extra;

import ru.nursultan.port.Modules;

/** AutoMiner: бот сам идёт к видимым рудам и добывает их без туннелей. */
public final class AutoMinerFeature {
    private AutoMinerFeature() {
    }

    public static void init() {
        new BotCore(BotCore.Mode.ORE, Modules.implement("AutoMiner"));
    }
}
