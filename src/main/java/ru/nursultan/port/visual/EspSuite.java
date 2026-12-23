package ru.nursultan.port.visual;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import ru.nursultan.port.Modules;
import ru.nursultan.port.ui.VisualUi;

/** Набор ESP: ChestESP, MobESP, PlayerESP, SpecialItemESP и QItemESP (рамки через стены). */
public final class EspSuite {
    private record Chest(BlockPos pos, int color, String name) {
    }

    private static Modules.Entry chestEsp;
    private static Modules.Option chestChest;
    private static Modules.Option chestBarrel;
    private static Modules.Option chestEnder;
    private static Modules.Option chestShulker;
    private static Modules.Option chestRange;

    private static Modules.Entry mobEsp;
    private static Modules.Option mobHostile;
    private static Modules.Option mobPassive;
    private static Modules.Option mobRange;

    private static Modules.Entry playerEsp;
    private static Modules.Option playerHealth;
    private static Modules.Option playerRange;

    private static Modules.Entry specialEsp;
    private static Modules.Option specialRange;
    private static Modules.Entry qEsp;
    private static Modules.Option qRange;

    private static final List<Chest> CHESTS = new ArrayList<>();
    private static int ticks;

    private static final Item[] SPECIAL = {
        Items.DIAMOND, Items.DIAMOND_BLOCK, Items.NETHERITE_INGOT, Items.NETHERITE_SCRAP, Items.ANCIENT_DEBRIS,
        Items.EMERALD, Items.EMERALD_BLOCK, Items.TOTEM_OF_UNDYING, Items.ENCHANTED_GOLDEN_APPLE, Items.ELYTRA,
        Items.NETHER_STAR, Items.BEACON, Items.TRIDENT, Items.DRAGON_EGG, Items.HEART_OF_THE_SEA,
        Items.WITHER_SKELETON_SKULL, Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_HELMET,
        Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS
    };

    private EspSuite() {
    }

    public static void init() {
        chestEsp = Modules.implement("ChestESP");
        chestChest = chestEsp.bool("chest", "Сундуки", true);
        chestBarrel = chestEsp.bool("barrel", "Бочки", true);
        chestEnder = chestEsp.bool("ender", "Эндер-сундуки", true);
        chestShulker = chestEsp.bool("shulker", "Шалкеры", true);
        chestRange = chestEsp.number("range", "Дистанция", 64, 16, 128, 4);

        mobEsp = Modules.implement("MobESP");
        mobHostile = mobEsp.bool("hostile", "Враждебные", true);
        mobPassive = mobEsp.bool("passive", "Мирные", true);
        mobRange = mobEsp.number("range", "Дистанция", 64, 16, 128, 4);

        playerEsp = Modules.implement("PlayerESP");
        playerHealth = playerEsp.bool("health", "Здоровье", true);
        playerRange = playerEsp.number("range", "Дистанция", 128, 16, 256, 4);

        specialEsp = Modules.implement("SpecialItemESP");
        specialRange = specialEsp.number("range", "Дистанция", 64, 16, 128, 4);
        qEsp = Modules.implement("QItemESP");
        qRange = qEsp.number("range", "Дистанция", 64, 16, 128, 4);

        ClientTickEvents.END_CLIENT_TICK.register(EspSuite::onTick);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, VisualUi.nursultan("esp_suite"), EspSuite::render);
    }

    // ------------------------------------------------------------ chest scan

    private static void onTick(Minecraft mc) {
        if (chestEsp == null || mc.level == null || mc.player == null) {
            CHESTS.clear();
            return;
        }
        if (!chestEsp.enabled() || ++ticks % 20 != 0) {
            return;
        }
        List<Chest> found = new ArrayList<>();
        int pcx = mc.player.blockPosition().getX() >> 4;
        int pcz = mc.player.blockPosition().getZ() >> 4;
        int r = Math.min(10, (int) Math.ceil(chestRange.number() / 16.0) + 1);
        for (int cx = pcx - r; cx <= pcx + r; cx++) {
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (var be : new ArrayList<>(chunk.getBlockEntities().values())) {
                    Block block = be.getBlockState().getBlock();
                    if (block == Blocks.CHEST && chestChest.enabled()) {
                        found.add(new Chest(be.getBlockPos(), 0xFFFFA500, "Сундук"));
                    } else if (block == Blocks.TRAPPED_CHEST && chestChest.enabled()) {
                        found.add(new Chest(be.getBlockPos(), 0xFFFF4040, "Ловушка"));
                    } else if (block == Blocks.BARREL && chestBarrel.enabled()) {
                        found.add(new Chest(be.getBlockPos(), 0xFFB5793B, "Бочка"));
                    } else if (block == Blocks.ENDER_CHEST && chestEnder.enabled()) {
                        found.add(new Chest(be.getBlockPos(), 0xFFB060FF, "Эндер"));
                    } else if (block instanceof ShulkerBoxBlock && chestShulker.enabled()) {
                        found.add(new Chest(be.getBlockPos(), 0xFFFF70C8, "Шалкер"));
                    }
                }
            }
        }
        CHESTS.clear();
        CHESTS.addAll(found);
    }

    // ------------------------------------------------------------ rendering

    private static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui) {
            return;
        }
        boolean any = (chestEsp != null && chestEsp.enabled()) || (mobEsp != null && mobEsp.enabled())
            || (playerEsp != null && playerEsp.enabled()) || (specialEsp != null && specialEsp.enabled())
            || (qEsp != null && qEsp.enabled());
        if (!any) {
            return;
        }
        try {
            float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
            Vec3 cam = VisualRender.cameraPos(mc);
            Matrix4f projView = VisualRender.createProjViewMatrix(mc, partialTick);
            if (projView == null) {
                return;
            }
            int sw = mc.getWindow().getGuiScaledWidth();
            int sh = mc.getWindow().getGuiScaledHeight();
            if (chestEsp.enabled()) {
                double range = chestRange.number();
                for (Chest chest : CHESTS) {
                    Vec3 center = Vec3.atCenterOf(chest.pos());
                    double dist = cam.distanceTo(center);
                    if (dist <= range) {
                        box(g, mc, new AABB(chest.pos()).deflate(0.05), cam, projView, sw, sh, chest.color(),
                            chest.name() + " " + Math.round(dist) + "м", -1.0f);
                    }
                }
            }
            int drawn = 0;
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (drawn > 160 || entity == mc.player || entity.isRemoved()) {
                    continue;
                }
                double dist = cam.distanceTo(entity.position());
                Vec3 shift = VisualRender.interpolatedPos(entity, partialTick).subtract(entity.position());
                AABB aabb = entity.getBoundingBox().move(shift);
                if (entity instanceof Player player) {
                    if (playerEsp.enabled() && dist <= playerRange.number()) {
                        float hp = playerHealth.enabled() ? player.getHealth() / Math.max(1.0f, player.getMaxHealth()) : -1.0f;
                        box(g, mc, aabb, cam, projView, sw, sh, 0xFFFFFFFF,
                            player.getName().getString() + " " + Math.round(dist) + "м", hp);
                        drawn++;
                    }
                } else if (entity instanceof Mob mob) {
                    boolean hostile = mob instanceof Enemy;
                    if (mobEsp.enabled() && dist <= mobRange.number() && (hostile ? mobHostile.enabled() : mobPassive.enabled())) {
                        box(g, mc, aabb, cam, projView, sw, sh, hostile ? 0xFFFF4B4B : 0xFF55FF77,
                            mob.getName().getString() + " " + Math.round(dist) + "м", -1.0f);
                        drawn++;
                    }
                } else if (entity instanceof ItemEntity item) {
                    ItemStack stack = item.getItem();
                    if (specialEsp.enabled() && dist <= specialRange.number() && isSpecial(stack)) {
                        box(g, mc, aabb.inflate(0.12), cam, projView, sw, sh, 0xFF55FFFF,
                            label(stack) + " " + Math.round(dist) + "м", -1.0f);
                        drawn++;
                    } else if (qEsp.enabled() && dist <= qRange.number() && isQuality(stack)) {
                        box(g, mc, aabb.inflate(0.12), cam, projView, sw, sh, rarityColor(stack),
                            label(stack) + " " + Math.round(dist) + "м", -1.0f);
                        drawn++;
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // an overlay must never crash the game
        }
    }

    private static boolean isSpecial(ItemStack stack) {
        for (Item item : SPECIAL) {
            if (stack.is(item)) {
                return true;
            }
        }
        return false;
    }

    /** "Качественный" предмет: редкий, зачарованный или с собственным названием. */
    private static boolean isQuality(ItemStack stack) {
        return stack.getRarity() != Rarity.COMMON || stack.isEnchanted() || stack.has(DataComponents.CUSTOM_NAME);
    }

    private static int rarityColor(ItemStack stack) {
        Rarity rarity = stack.getRarity();
        if (rarity == Rarity.EPIC) {
            return 0xFFD070FF;
        }
        if (rarity == Rarity.RARE) {
            return 0xFF55FFFF;
        }
        if (rarity == Rarity.UNCOMMON) {
            return 0xFFFFFF55;
        }
        return 0xFFFFA84A;
    }

    private static String label(ItemStack stack) {
        String name = stack.getHoverName().getString();
        return stack.getCount() > 1 ? name + " x" + stack.getCount() : name;
    }

    private static void box(GuiGraphics g, Minecraft mc, AABB b, Vec3 cam, Matrix4f projView, int sw, int sh,
                            int color, String label, float health) {
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            Vec3 corner = new Vec3((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ);
            VisualRender.ScreenPoint p = VisualRender.project(corner, cam, projView, sw, sh);
            if (p == null) {
                return;
            }
            minX = Math.min(minX, p.x());
            minY = Math.min(minY, p.y());
            maxX = Math.max(maxX, p.x());
            maxY = Math.max(maxY, p.y());
        }
        if (maxX < -50 || minX > sw + 50 || maxY < -50 || minY > sh + 50 || maxX - minX > sw * 2) {
            return;
        }
        int x1 = Math.round(minX);
        int y1 = Math.round(minY);
        int x2 = Math.max(x1 + 3, Math.round(maxX));
        int y2 = Math.max(y1 + 3, Math.round(maxY));
        g.fill(x1, y1, x2, y2, (0x20 << 24) | (color & 0xFFFFFF));
        g.fill(x1, y1, x2, y1 + 1, color);
        g.fill(x1, y2 - 1, x2, y2, color);
        g.fill(x1, y1, x1 + 1, y2, color);
        g.fill(x2 - 1, y1, x2, y2, color);
        if (health >= 0.0f) {
            int hh = Math.round((y2 - y1) * Math.min(1.0f, health));
            int hc = health > 0.5f ? 0xFF55FF55 : health > 0.25f ? 0xFFFFD34A : 0xFFFF4B4B;
            g.fill(x1 - 4, y1, x1 - 2, y2, 0x90000000);
            g.fill(x1 - 4, y2 - hh, x1 - 2, y2, hc);
        }
        if (label != null) {
            var font = mc.font;
            int w = font.width(label);
            g.fill((x1 + x2) / 2 - w / 2 - 2, y1 - 12, (x1 + x2) / 2 + w / 2 + 2, y1 - 1, 0x90000000);
            g.drawString(font, label, (x1 + x2) / 2 - w / 2, y1 - 11, color, false);
        }
    }

    static String fmt(double v) {
        return String.format(Locale.ROOT, "%.0f", v);
    }
}
