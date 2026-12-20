package ru.nursultan.port.extra;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import ru.nursultan.port.Modules;

/** Zoom: временно уменьшает FOV для приближения, при выключении возвращает прежнее значение. */
public final class ZoomFeature {
    private static Modules.Entry module;
    private static Modules.Option fov;
    private static Integer savedFov;

    private ZoomFeature() {
    }

    public static void init() {
        module = Modules.implement("Zoom");
        fov = module.number("fov", "Значение FOV", 30, 30, 90, 1);
        ClientTickEvents.END_CLIENT_TICK.register(ZoomFeature::onTick);
    }

    private static void onTick(Minecraft mc) {
        if (module == null || mc.options == null) {
            return;
        }
        boolean active = module.enabled() && mc.player != null && mc.level != null;
        var option = mc.options.fov();
        if (active) {
            if (savedFov == null) {
                savedFov = option.get();
            }
            int target = Math.max(30, Math.min(110, (int) Math.round(fov.number())));
            if (option.get() != target) {
                option.set(target);
            }
        } else if (savedFov != null) {
            option.set(savedFov);
            savedFov = null;
        }
    }
}
