package ru.nursultan.port.player;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import ru.nursultan.port.Modules;

/** Original Sprint settings; activation follows vanilla forward-movement checks. */
public final class Sprint {
    private static final Modules.Entry MODULE=Modules.implement("Sprint");
    private static final Modules.Option KEEP=MODULE.bool("keepSprint","Сохранять при ударе",false);
    private static final Modules.Option HUNGER=MODULE.bool("ignoreHunger","Игнорировать голод",false);
    private static final Modules.Option ITEM=MODULE.bool("ignoreItemSlowness","Игнорировать замедление от предмета",false);
    public static void init() {}
    public static boolean enabled(){return MODULE.enabled();}
    public static boolean ignoreHunger(){return enabled() && HUNGER.enabled();}
    public static boolean ignoreItem(){return enabled() && ITEM.enabled();}
    public static boolean keep(Player player){return player==Minecraft.getInstance().player && enabled() && KEEP.enabled();}
    private Sprint() {}
}
