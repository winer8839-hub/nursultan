package ru.nursultan.port.extra;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import ru.nursultan.port.Modules;
import ru.nursultan.port.player.mixin.SlotSync;

/**
 * BedwarsBridge в стиле ninja bridging: на краю блока автоматически приседаем (чтобы не упасть)
 * и ставим блок на боковую грань блока, на котором стоим, по направлению движения.
 */
public final class BedwarsBridgeFeature {
    private static Modules.Entry module;
    private static Modules.Option delay;
    private static Modules.Option autoSelect;
    private static Modules.Option edge;
    private static Modules.Option autoSneak;
    private static Modules.Option onlyBackwards;
    private static int cooldown;
    private static boolean forcedSneak;

    private BedwarsBridgeFeature() {
    }

    public static void init() {
        module = Modules.implement("BedwarsBridge");
        delay = module.number("delay", "Задержка (тики)", 0, 0, 4, 1);
        edge = module.number("edge", "Расстояние до края (%)", 15, 0, 30, 1);
        autoSelect = module.bool("autoSelect", "Авто-выбор блоков", true);
        autoSneak = module.bool("autoSneak", "Авто-приседание на краю", true);
        onlyBackwards = module.bool("onlyBackwards", "Только спиной вперёд", false);
        ClientTickEvents.START_CLIENT_TICK.register(BedwarsBridgeFeature::onTick);
    }

    private static void releaseSneak(Minecraft mc) {
        if (forcedSneak) {
            mc.options.keyShift.setDown(false);
            forcedSneak = false;
        }
    }

    private static void onTick(Minecraft mc) {
        if (module == null || !module.enabled()) {
            releaseSneak(mc);
            return;
        }
        Player player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || mc.screen != null
                || player.isSpectator() || player.isUsingItem() || player.getAbilities().flying
                || player.isInWater() || !player.onGround()) {
            releaseSneak(mc);
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        double hLen = Math.hypot(motion.x, motion.z);
        if (hLen < 0.03) {
            releaseSneak(mc);
            return;
        }
        double dx = motion.x / hLen;
        double dz = motion.z / hLen;
        if (onlyBackwards.enabled()) {
            Vec3 look = player.getLookAngle();
            if (look.x * dx + look.z * dz > -0.2) {
                releaseSneak(mc);
                return;
            }
        }
        Direction dir = (Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH));

        BlockPos support = BlockPos.containing(player.getX(), player.getY() - 0.5, player.getZ());
        var supportState = mc.level.getBlockState(support);
        BlockPos target = support.relative(dir);
        if (supportState.isAir() || supportState.canBeReplaced() || !mc.level.getBlockState(target).canBeReplaced()) {
            releaseSneak(mc);
            return;
        }

        HandChoice hand = chooseHand(mc, player);
        if (hand == null) {
            releaseSneak(mc);
            return;
        }

        // Ninja bridging: приседаем у края, чтобы не упасть.
        if (autoSneak.enabled()) {
            mc.options.keyShift.setDown(true);
            forcedSneak = true;
        }

        if (cooldown > 0) {
            cooldown--;
            return;
        }
        double toEdge = (player.getX() - (support.getX() + 0.5)) * dir.getStepX()
                + (player.getZ() - (support.getZ() + 0.5)) * dir.getStepZ();
        if (toEdge < edge.number() / 100.0) {
            return;
        }
        // Клик по боковой грани блока под ногами в сторону движения.
        Vec3 point = Vec3.atCenterOf(support).add(dir.getStepX() * 0.5, 0.0, dir.getStepZ() * 0.5);
        BlockHitResult hit = new BlockHitResult(point, dir, support, false);
        var result = mc.gameMode.useItemOn(mc.player, hand.hand, hit);
        if (result.consumesAction()) {
            player.swing(hand.hand);
            cooldown = (int) Math.round(delay.number());
        }
    }

    private record HandChoice(InteractionHand hand) {
    }

    private static HandChoice chooseHand(Minecraft mc, Player player) {
        if (isBridgeBlock(player.getMainHandItem())) {
            return new HandChoice(InteractionHand.MAIN_HAND);
        }
        if (autoSelect.enabled()) {
            var inv = player.getInventory();
            int best = -1;
            int bestCount = 0;
            for (int slot = 0; slot < 9; slot++) {
                ItemStack stack = inv.getItem(slot);
                if (isBridgeBlock(stack) && stack.getCount() > bestCount) {
                    best = slot;
                    bestCount = stack.getCount();
                }
            }
            if (best >= 0) {
                if (inv.getSelectedSlot() != best) {
                    inv.setSelectedSlot(best);
                    ((SlotSync) mc.gameMode).nursultan$syncHand();
                }
                return new HandChoice(InteractionHand.MAIN_HAND);
            }
        }
        if (isBridgeBlock(player.getOffhandItem())) {
            return new HandChoice(InteractionHand.OFF_HAND);
        }
        return null;
    }

    static boolean isBridgeBlock(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
            return false;
        }
        var block = blockItem.getBlock();
        if (block instanceof FallingBlock || block instanceof TntBlock || block instanceof EntityBlock) {
            return false;
        }
        return block.defaultBlockState().isCollisionShapeFullBlock(Minecraft.getInstance().level, BlockPos.ZERO);
    }
}
