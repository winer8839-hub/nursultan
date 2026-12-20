package ru.nursultan.port.extra;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import ru.nursultan.port.Modules;
import ru.nursultan.port.player.mixin.SlotSync;

/**
 * Walking bot shared by AutoMiner and AutoWoodcutter. It only walks over ground the player could walk on
 * and only breaks the target block (an ore that touches walkable space, or a tree log), so it never digs tunnels.
 */
final class BotCore {
    enum Mode { ORE, WOOD }

    private enum State { IDLE, WALK, MINE, PICKUP }

    private static final int[][] HORIZONTAL = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final Mode mode;
    private final Modules.Entry module;
    private final Modules.Option range;
    private final List<Modules.Option> oreOptions = new ArrayList<>();
    private final List<int[]> offsets = new ArrayList<>();
    private final Set<Long> blacklist = new HashSet<>();
    private final Random random = new Random();

    private State state = State.IDLE;
    private List<BlockPos> path = new ArrayList<>();
    private int pathIndex;
    private BlockPos target;
    private BlockPos lastWork;
    private BlockPos pickup;
    private int cooldown;
    private int mineTicks;
    private int stuckTicks;
    private int pickupTicks;
    private int messageCooldown;
    private Vec3 lastPos = Vec3.ZERO;
    private boolean keysForced;

    BotCore(Mode mode, Modules.Entry module) {
        this.mode = mode;
        this.module = module;
        this.range = module.number("range", "Радиус поиска", 16, 6, 28, 1);
        if (mode == Mode.ORE) {
            oreOptions.add(module.bool("coal", "Уголь", true));
            oreOptions.add(module.bool("iron", "Железо", true));
            oreOptions.add(module.bool("copper", "Медь", false));
            oreOptions.add(module.bool("gold", "Золото", true));
            oreOptions.add(module.bool("redstone", "Редстоун", false));
            oreOptions.add(module.bool("lapis", "Лазурит", false));
            oreOptions.add(module.bool("diamond", "Алмазы", true));
            oreOptions.add(module.bool("emerald", "Изумруды", true));
            oreOptions.add(module.bool("debris", "Древние обломки", true));
            for (int[] h : HORIZONTAL) {
                offsets.add(new int[]{h[0], 0, h[1]});
                offsets.add(new int[]{h[0], 1, h[1]});
            }
            offsets.add(new int[]{0, 2, 0});
        } else {
            for (int[] h : HORIZONTAL) {
                for (int dy = 0; dy <= 4; dy++) {
                    offsets.add(new int[]{h[0], dy, h[1]});
                }
            }
        }
        ClientTickEvents.START_CLIENT_TICK.register(this::tick);
    }

    // ---------------------------------------------------------------- tick

    private void tick(Minecraft mc) {
        Player player = mc.player;
        if (!module.enabled() || player == null || mc.level == null || mc.gameMode == null) {
            stop(mc);
            return;
        }
        if (mc.screen != null) {
            releaseKeys(mc);
            return;
        }
        if (player.isDeadOrDying() || player.getHealth() < 6.0f) {
            say(mc, "Бот остановлен: мало здоровья.");
            module.toggle();
            stop(mc);
            return;
        }
        if (messageCooldown > 0) {
            messageCooldown--;
        }
        boolean forward = false;
        boolean jump = false;
        switch (state) {
            case IDLE -> idle(mc, player);
            case WALK -> {
                boolean[] keys = walk(mc, player);
                forward = keys[0];
                jump = keys[1];
            }
            case MINE -> mine(mc, player);
            case PICKUP -> forward = pickup(mc, player);
        }
        mc.options.keyUp.setDown(forward);
        mc.options.keyJump.setDown(jump);
        keysForced = forward || jump || keysForced;
    }

    private void idle(Minecraft mc, Player player) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (search(mc, player)) {
            state = State.WALK;
            stuckTicks = 0;
            lastPos = player.position();
            return;
        }
        cooldown = 20;
        if (messageCooldown == 0) {
            say(mc, mode == Mode.ORE ? "Руд поблизости, до которых можно дойти, нет." : "Деревьев поблизости нет.");
            messageCooldown = 300;
        }
    }

    private boolean[] walk(Minecraft mc, Player player) {
        if (pathIndex >= path.size()) {
            state = State.MINE;
            mineTicks = 0;
            lastWork = null;
            return new boolean[]{false, false};
        }
        BlockPos node = path.get(pathIndex);
        Vec3 center = Vec3.atBottomCenterOf(node);
        double dx = center.x - player.getX();
        double dz = center.z - player.getZ();
        double horizontal = Math.hypot(dx, dz);
        if (horizontal < 0.35 && Math.abs(player.getY() - center.y) < 1.2) {
            pathIndex++;
            stuckTicks = 0;
            return new boolean[]{false, false};
        }
        aim(player, new Vec3(center.x, player.getEyeY() - 0.2, center.z), 14.0f);
        boolean jump = player.onGround()
            && ((center.y > player.getY() + 0.4 && horizontal < 1.7) || player.horizontalCollision);
        if (player.position().distanceToSqr(lastPos) < 0.0004) {
            stuckTicks++;
        } else {
            stuckTicks = 0;
            lastPos = player.position();
        }
        if (stuckTicks > 40) {
            if (target != null) {
                blacklist.add(target.asLong());
            }
            state = State.IDLE;
            cooldown = 10;
            return new boolean[]{false, false};
        }
        return new boolean[]{true, jump};
    }

    private void mine(Minecraft mc, Player player) {
        Level level = mc.level;
        if (target == null) {
            state = State.IDLE;
            return;
        }
        if (!isTarget(level, target)) {
            finishBlock(mc, player);
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 center = Vec3.atCenterOf(target);
        if (eye.distanceTo(center) > 4.6) {
            state = State.IDLE;
            cooldown = 5;
            return;
        }
        BlockPos work = target;
        BlockHitResult hit = level.clip(new ClipContext(eye, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.BLOCK && !hit.getBlockPos().equals(target)) {
            BlockState blocker = level.getBlockState(hit.getBlockPos());
            if (mode == Mode.WOOD && blocker.is(BlockTags.LEAVES)) {
                work = hit.getBlockPos();
            } else {
                blacklist.add(target.asLong());
                target = null;
                state = State.IDLE;
                cooldown = 5;
                return;
            }
        }
        if (!work.equals(lastWork)) {
            lastWork = work;
            mineTicks = 0;
        }
        Vec3 workCenter = Vec3.atCenterOf(work);
        if (!aim(player, workCenter, 11.0f)) {
            return;
        }
        selectTool(mc, player, level.getBlockState(work));
        Direction face = faceTowards(workCenter, eye);
        if (mineTicks == 0) {
            mc.gameMode.startDestroyBlock(work, face);
        } else {
            mc.gameMode.continueDestroyBlock(work, face);
        }
        player.swing(InteractionHand.MAIN_HAND);
        mineTicks++;
        if (level.getBlockState(work).isAir()) {
            mineTicks = 0;
            if (work.equals(target)) {
                finishBlock(mc, player);
            }
        } else if (mineTicks > 200) {
            blacklist.add(target.asLong());
            target = null;
            state = State.IDLE;
            cooldown = 5;
        }
    }

    private void finishBlock(Minecraft mc, Player player) {
        mc.gameMode.stopDestroyBlock();
        BlockPos mined = target;
        target = null;
        cooldown = 4 + random.nextInt(9);
        if (mined != null && mined.getY() == player.blockPosition().getY() && walkable(mc.level, mined)) {
            pickup = mined;
            pickupTicks = 0;
            state = State.PICKUP;
        } else {
            state = State.IDLE;
        }
    }

    private boolean pickup(Minecraft mc, Player player) {
        if (pickup == null || pickupTicks++ > 24) {
            state = State.IDLE;
            return false;
        }
        Vec3 center = Vec3.atBottomCenterOf(pickup);
        double dx = center.x - player.getX();
        double dz = center.z - player.getZ();
        if (Math.hypot(dx, dz) < 0.4) {
            state = State.IDLE;
            return false;
        }
        aim(player, new Vec3(center.x, player.getEyeY() - 0.2, center.z), 16.0f);
        return true;
    }

    // ---------------------------------------------------------------- search

    private boolean search(Minecraft mc, Player player) {
        Level level = mc.level;
        BlockPos start = player.blockPosition();
        int limit = (int) Math.round(range.number());
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Map<Long, Long> parent = new HashMap<>();
        Map<Long, Integer> dist = new HashMap<>();
        queue.add(start);
        parent.put(start.asLong(), Long.MIN_VALUE);
        dist.put(start.asLong(), 0);
        int visited = 0;
        while (!queue.isEmpty() && visited++ < 4500) {
            BlockPos current = queue.poll();
            BlockPos found = findTargetFrom(level, current);
            if (found != null) {
                List<BlockPos> result = new ArrayList<>();
                long key = current.asLong();
                while (key != Long.MIN_VALUE) {
                    result.add(BlockPos.of(key));
                    key = parent.get(key);
                }
                Collections.reverse(result);
                path = result;
                pathIndex = result.size() > 1 ? 1 : 0;
                target = found;
                return true;
            }
            int d = dist.get(current.asLong());
            if (d >= limit) {
                continue;
            }
            for (BlockPos next : neighbours(level, current)) {
                if (parent.containsKey(next.asLong())) {
                    continue;
                }
                parent.put(next.asLong(), current.asLong());
                dist.put(next.asLong(), d + 1);
                queue.add(next);
            }
        }
        return false;
    }

    private BlockPos findTargetFrom(Level level, BlockPos node) {
        for (int[] o : offsets) {
            BlockPos pos = node.offset(o[0], o[1], o[2]);
            if (!blacklist.contains(pos.asLong()) && isTarget(level, pos)) {
                return pos;
            }
        }
        return null;
    }

    private boolean isTarget(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (mode == Mode.WOOD) {
            if (!state.is(BlockTags.LOGS)) {
                return false;
            }
            for (int y = 1; y <= 9; y++) {
                if (level.getBlockState(pos.above(y)).is(BlockTags.LEAVES)) {
                    return true;
                }
            }
            return level.getBlockState(pos.below()).is(BlockTags.LOGS) || level.getBlockState(pos.above()).is(BlockTags.LOGS);
        }
        return (oreOptions.get(0).enabled() && state.is(BlockTags.COAL_ORES))
            || (oreOptions.get(1).enabled() && state.is(BlockTags.IRON_ORES))
            || (oreOptions.get(2).enabled() && state.is(BlockTags.COPPER_ORES))
            || (oreOptions.get(3).enabled() && (state.is(BlockTags.GOLD_ORES) || state.is(Blocks.NETHER_GOLD_ORE)))
            || (oreOptions.get(4).enabled() && state.is(BlockTags.REDSTONE_ORES))
            || (oreOptions.get(5).enabled() && state.is(BlockTags.LAPIS_ORES))
            || (oreOptions.get(6).enabled() && state.is(BlockTags.DIAMOND_ORES))
            || (oreOptions.get(7).enabled() && state.is(BlockTags.EMERALD_ORES))
            || (oreOptions.get(8).enabled() && state.is(Blocks.ANCIENT_DEBRIS));
    }

    // ---------------------------------------------------------------- terrain

    private static boolean dangerous(BlockState s) {
        return s.is(Blocks.FIRE) || s.is(Blocks.SOUL_FIRE) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.CACTUS)
            || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.CAMPFIRE) || s.is(Blocks.SOUL_CAMPFIRE)
            || s.is(Blocks.WITHER_ROSE) || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.COBWEB)
            || s.getFluidState().is(FluidTags.LAVA);
    }

    private static boolean passable(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.getCollisionShape(level, pos).isEmpty() && s.getFluidState().isEmpty() && !dangerous(s);
    }

    private static boolean solidGround(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return !s.getCollisionShape(level, pos).isEmpty() && s.getFluidState().isEmpty() && !dangerous(s);
    }

    private static boolean walkable(Level level, BlockPos pos) {
        return passable(level, pos) && passable(level, pos.above()) && solidGround(level, pos.below());
    }

    private static List<BlockPos> neighbours(Level level, BlockPos pos) {
        List<BlockPos> result = new ArrayList<>(4);
        for (int[] h : HORIZONTAL) {
            BlockPos next = pos.offset(h[0], 0, h[1]);
            if (walkable(level, next)) {
                result.add(next);
                continue;
            }
            if (passable(level, next) && passable(level, next.above())) {
                for (int drop = 1; drop <= 3; drop++) {
                    BlockPos below = next.below(drop);
                    if (!passable(level, below) && !walkable(level, below)) {
                        break;
                    }
                    if (walkable(level, below)) {
                        result.add(below);
                        break;
                    }
                }
            } else if (passable(level, pos.above(2)) && walkable(level, next.above())) {
                result.add(next.above());
            }
        }
        return result;
    }

    // ---------------------------------------------------------------- helpers

    private boolean aim(Player player, Vec3 point, float maxStep) {
        Vec3 eye = player.getEyePosition();
        double dx = point.x - eye.x;
        double dy = point.y - eye.y;
        double dz = point.z - eye.z;
        float yawTarget = (float) (Mth.atan2(dz, dx) * 57.29577951308232) - 90.0f;
        float pitchTarget = (float) -(Mth.atan2(dy, Math.hypot(dx, dz)) * 57.29577951308232);
        float deltaYaw = Mth.wrapDegrees(yawTarget - player.getYRot());
        float deltaPitch = pitchTarget - player.getXRot();
        float step = maxStep * (0.55f + 0.45f * random.nextFloat());
        player.setYRot(player.getYRot() + Mth.clamp(deltaYaw, -step, step));
        player.setXRot(Mth.clamp(player.getXRot() + Mth.clamp(deltaPitch, -step, step), -90.0f, 90.0f));
        return Math.abs(deltaYaw) < 7.0f && Math.abs(deltaPitch) < 7.0f;
    }

    private static Direction faceTowards(Vec3 blockCenter, Vec3 eye) {
        double dx = eye.x - blockCenter.x;
        double dy = eye.y - blockCenter.y;
        double dz = eye.z - blockCenter.z;
        double ax = Math.abs(dx);
        double ay = Math.abs(dy);
        double az = Math.abs(dz);
        if (ay >= ax && ay >= az) {
            return dy > 0 ? Direction.UP : Direction.DOWN;
        }
        if (ax >= az) {
            return dx > 0 ? Direction.EAST : Direction.WEST;
        }
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private void selectTool(Minecraft mc, Player player, BlockState state) {
        var inventory = player.getInventory();
        int best = inventory.getSelectedSlot();
        float bestSpeed = inventory.getItem(best).getDestroySpeed(state);
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inventory.getItem(slot);
            float speed = stack.getDestroySpeed(state);
            if (speed > bestSpeed + 0.01f) {
                bestSpeed = speed;
                best = slot;
            }
        }
        if (best != inventory.getSelectedSlot()) {
            inventory.setSelectedSlot(best);
            ((SlotSync) mc.gameMode).nursultan$syncHand();
        }
    }

    private void releaseKeys(Minecraft mc) {
        if (keysForced) {
            mc.options.keyUp.setDown(false);
            mc.options.keyJump.setDown(false);
            keysForced = false;
        }
    }

    private void stop(Minecraft mc) {
        if (state != State.IDLE || keysForced) {
            if (mc.gameMode != null) {
                mc.gameMode.stopDestroyBlock();
            }
            releaseKeys(mc);
        }
        state = State.IDLE;
        target = null;
        pickup = null;
        blacklist.clear();
    }

    private void say(Minecraft mc, String text) {
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("§f[EzraDLC] §7" + text), false);
        }
    }
}
