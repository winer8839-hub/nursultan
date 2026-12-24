package ru.nursultan.port;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import ru.nursultan.port.player.PlayerFeatures;
import ru.nursultan.port.friends.FriendFeatures;
import ru.nursultan.port.ui.NursultanHud;
import ru.nursultan.port.ui.NursultanScreen;

public final class NursultanClient implements ClientModInitializer {
    private static final Modules.Entry RESPAWN = Modules.implement("AutoRespawn");
    private static final Modules.Option DISABLE_AURA = RESPAWN.bool("disableAttackAura","Отключать AttackAura",true);
    private static final Modules.Entry FAST_PLACE = Modules.implement("FastPlace");
    private static final Modules.Option DELAY = FAST_PLACE.number("delay","Задержка",1,0,4,1);
    private static final Modules.Entry FULL_BRIGHT = Modules.implement("FullBright");
    private static final Modules.Option BRIGHTNESS = FULL_BRIGHT.number("brightness","Яркость",5,1,15,0.1);
    private static final Modules.Entry JUMP = Modules.implement("NoJumpDelay");
    private static final Modules.Entry ASPECT = Modules.implement("AspectRatio");
    private static final Modules.Option RATIO = ASPECT.choice("ratio","Соотношение","Кастомное","16:9","16:10","21:9","4:3","Кастомное");
    private static final Modules.Option WIDTH = ASPECT.number("value","Значение",1,0.5,2,0.01)
            .visibleWhen(() -> RATIO.value().equals("Кастомное"));

    @Override public void onInitializeClient() {
        Modules.implement("ClickGui");
        Modules.implement("Interface");
        PlayerFeatures.init();
        FriendFeatures.init();
        ru.nursultan.port.combat.AttackAura.init();
        ru.nursultan.port.combat.AutoSwap.init();
        ru.nursultan.port.combat.AutoTotem.init();
        ru.nursultan.port.combat.AimBot.init();
        ru.nursultan.port.combat.CombatModules.init();
        ru.nursultan.port.combat.CombatAutomation.init();
        ru.nursultan.port.player.FuntimeHelper.init();
        ru.nursultan.port.player.HolyWorldHelper.init();
        NursultanHud.init();
        ru.nursultan.port.visual.Visuals.init();
        ru.nursultan.port.extra.ExtraFeatures.init();
        ru.nursultan.port.misc.MiscModules.init();
        ru.nursultan.port.misc.MiscAutomation.init();
        ru.nursultan.port.misc.MiscHelpers.init();
        ru.nursultan.port.movement.MovementModules.init();
        ru.nursultan.port.commands.ClientCommands.init();
        ru.nursultan.port.commands.ClientCommandsHud.init();
        ru.nursultan.port.ui.MusicFeature.init();
        ru.nursultan.port.ui.WorldLyricsFeature.init();
        Modules.load();
        ru.nursultan.port.ui.StartupNotice.register();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (RESPAWN.enabled() && mc.screen instanceof DeathScreen && mc.player != null &&
                    mc.player.isDeadOrDying() && !mc.level.getLevelData().isHardcore()) {
                if (DISABLE_AURA.enabled() && Modules.get("AttackAura").enabled()) Modules.get("AttackAura").toggle();
                mc.player.respawn();
                mc.setScreen(null);
            }
        });
    }
    public static boolean press(int code) {
        var mc = Minecraft.getInstance();
        if (code < 0 || mc.screen != null || mc.player == null || !mc.isWindowActive()) return false;
        FriendFeatures.onPress(mc,code);
        ru.nursultan.port.combat.ElytraTarget.onPress(mc,code);
        boolean menu = Modules.get("ClickGui").bind() == code;
        for (var entry : Modules.all()) {
            if (!entry.implemented()) continue;
            if (entry.bind() == code) entry.toggle();
            for (var opt : entry.allOptions()) {
                if (opt.isBoolean() && opt.bind() == code) opt.next(1);
            }
        }
        return menu;
    }
    public static boolean input(int code,int action) {
        var mc=Minecraft.getInstance();
        if(mc.screen instanceof ru.nursultan.port.ui.AutoSwapScreen radial && code==ru.nursultan.port.combat.AutoSwap.key()) {
            if(action==org.lwjgl.glfw.GLFW.GLFW_RELEASE)radial.released();return true;
        }
        if(mc.isWindowActive() && ru.nursultan.port.combat.AutoSwap.input(mc,code,action))return true;
        if(mc.isWindowActive() && ru.nursultan.port.combat.CombatAutomation.onInput(mc,code,action))return true;
        if(mc.isWindowActive() && ru.nursultan.port.player.FuntimeHelper.input(mc,code,action))return true;
        if(mc.isWindowActive() && ru.nursultan.port.player.HolyWorldHelper.input(mc,code,action))return true;
        if(mc.isWindowActive() && ru.nursultan.port.player.PlayerCombatHelpers.onInput(mc,code,action))return true;
        if(mc.isWindowActive() && ru.nursultan.port.misc.MiscModules.onInput(mc,code,action))return true;
        if(mc.isWindowActive() && ru.nursultan.port.misc.MiscHelpers.onInput(mc,code,action))return true;
        if(mc.isWindowActive() && ru.nursultan.port.commands.ClientCommands.onInput(mc,code,action))return true;
        return action==org.lwjgl.glfw.GLFW.GLFW_PRESS && press(code);
    }
    public static void openMenu() {
        var mc = Minecraft.getInstance();
        if (mc.player != null && !ru.nursultan.port.ui.MenuSwitch.isMenu(mc.screen)) mc.setScreen(ru.nursultan.port.ui.MenuSwitch.create());
    }
    public static int useDelay(int vanilla) { return FAST_PLACE.enabled() ? (int)DELAY.number() : vanilla; }
    public static boolean noJumpDelay() { return JUMP.enabled(); }
    public static float vision(float vanilla) {
        if (ru.nursultan.port.movement.FreeCameraFeature.increaseBrightness()) return 1.0f;
        return FULL_BRIGHT.enabled() ? (float)(BRIGHTNESS.number()/10) : vanilla;
    }
    public static float aspect(float original) {
        if (!ASPECT.enabled()) return original;
        return switch (RATIO.value()) {
            case "16:9" -> 16f/9;
            case "16:10" -> 16f/10;
            case "21:9" -> 43f/18;
            case "4:3" -> 4f/3;
            default -> (float)(original/WIDTH.number());
        };
    }
}
