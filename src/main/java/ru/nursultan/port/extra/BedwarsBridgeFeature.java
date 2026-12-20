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
 * BedwarsBridge: автоматически и быстро строит мост под ногами и чуть впереди по ходу движения.
 * Ставит блоки в обычном режиме клика по соседнему блоку, как при ручной постройке.
 */
public final class BedwarsBridgeFeature {
    private static Modules.Entry module;
    private static Modules.Option perTick;
    private static Modules.Option delay;
    private static Modules.Option autoSelect;
    private static Modules.Option onlyMoving;
    private static Modules.Option tower;
    private static int cooldown;

    private BedwarsBridgeFeature() {
    }

    public static void init() {
        module = Modules.implement("BedwarsBridge");
        perTick = module.number("perTick", "Блоков за тик", 1, 1, 3, 1);
        delay = module.number("delay", "Задержка (тики)", 0, 0, 4, 1);
        autoSelect = module.bool("autoSelect", "Авто-выбор блоков", true);
        onlyMoving = module.bool("onlyMoving", "Только при движении", false);
        tower = module.bool("tower", "Башня при прыжке", true);
        ClientTickEvents.END_CLIENT_TICK.register(BedwarsBridgeFeature::onTick);
    }

    private static void onTick(Minecraft mc) {
        if (module == null || !module.enabled()) {
            return;
        }
        Player player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        if (player.isSpectator() || player.isUsingItem() || player.getAbilities().flying || player.isInWater()) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        double hx = motion.x;
        double hz = motion.z;
        double hLen = Math.hypot(hx, hz);
        boolean moving = hLen > 0.02;
        if (onlyMoving.enabled() && !moving) {
            return;
        }
        double dx = moving ? hx / hLen : 0.0;
        double dz = moving ? hz / hLen : 0.0;

        HandChoice hand = chooseHand(mc, player);
        if (hand == null) {
            return;
        }

        int count = (int) Math.round(perTick.number());
        boolean placedAny = false;
        BlockPos last = null;
        for (int i = 0; i < count; i++) {
            double ahead = moving ? 0.35 + i : 0.0;
            if (!moving && i > 0) {
                break;
            }
            BlockPos target = BlockPos.containing(player.getX() + dx * ahead, player.getY() - 0.5, player.getZ() + dz * ahead);
            if (target.equals(last) || !mc.level.getBlockState(target).canBeReplaced()) {
                continue;
            }
            BlockHitResult hit = findHit(mc, player, target);
            if (hit == null) {
                continue;
            }
            if (!tower.enabled() && !moving) {
                continue;
            }
            var result = mc.gameMode.useItemOn(mc.player, hand.hand, hit);
            if (result.consumesAction()) {
                player.swing(hand.hand);
                placedAny = true;
                last = target;
            }
        }
        if (placedAny) {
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

    private static boolean isBridgeBlock(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
            return false;
        }
        var block = blockItem.getBlock();
        if (block instanceof FallingBlock || block instanceof TntBlock || block instanceof EntityBlock) {
            return false;
        }
        return block.defaultBlockState().isCollisionShapeFullBlock(Minecraft.getInstance().level, BlockPos.ZERO);
    }

    /** Ищет соседний твёрдый блок, по грани которого можно поставить блок в target. */
    private static BlockHitResult findHit(Minecraft mc, Player player, BlockPos target) {
        BlockHitResult best = null;
        double bestDistance = Double.MAX_VALUE;
        Vec3 eye = player.getEyePosition();
        for (Direction direction : Direction.values()) {
            if (direction == Direction.UP) {
                continue;
            }
            BlockPos neighbor = target.relative(direction);
            var state = mc.level.getBlockState(neighbor);
            if (state.isAir() || state.canBeReplaced()) {
                continue;
            }
            Direction face = direction.getOpposite();
            Vec3 point = Vec3.atCenterOf(neighbor).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            double distance = eye.distanceToSqr(point);
            if (distance > 4.5 * 4.5) {
                continue;
            }
            if (distance < bestDistance) {
                bestDistance = distance;
                best = new BlockHitResult(point, face, neighbor, false);
            }
        }
        return best;
    }
}
