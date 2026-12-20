package ru.nursultan.port.extra;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import ru.nursultan.port.Modules;

/** SafeWalk: автоматически приседает у края блока, чтобы не упасть. */
public final class SafeWalkFeature {
    private static Modules.Entry module;
    private static boolean forced;

    private SafeWalkFeature() {
    }

    public static void init() {
        module = Modules.implement("SafeWalk");
        ClientTickEvents.START_CLIENT_TICK.register(SafeWalkFeature::onTick);
    }

    private static void release(Minecraft mc) {
        if (forced) {
            mc.options.keyShift.setDown(false);
            forced = false;
        }
    }

    private static void onTick(Minecraft mc) {
        if (module == null || !module.enabled()) {
            release(mc);
            return;
        }
        Player player = mc.player;
        if (player == null || mc.level == null || mc.screen != null || !player.onGround()
                || player.getAbilities().flying || player.isInWater()) {
            release(mc);
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        double hLen = Math.hypot(motion.x, motion.z);
        if (hLen < 0.03) {
            release(mc);
            return;
        }
        Direction dir = (Math.abs(motion.x) > Math.abs(motion.z) ? (motion.x > 0 ? Direction.EAST : Direction.WEST) : (motion.z > 0 ? Direction.SOUTH : Direction.NORTH));
        BlockPos support = BlockPos.containing(player.getX(), player.getY() - 0.5, player.getZ());
        BlockPos ahead = support.relative(dir);
        boolean edge = !mc.level.getBlockState(support).canBeReplaced()
                && mc.level.getBlockState(ahead).canBeReplaced()
                && mc.level.getBlockState(ahead.below()).canBeReplaced();
        if (edge) {
            mc.options.keyShift.setDown(true);
            forced = true;
        } else {
            release(mc);
        }
    }
}
