package ru.nursultan.port.extra;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import ru.nursultan.port.Modules;

/** BlockRefill: когда блоки в руке заканчиваются, подкладывает такие же из инвентаря. */
public final class BlockRefillFeature {
    private static Modules.Entry module;
    private static Modules.Option threshold;
    private static Item lastBlock;
    private static int cooldown;

    private BlockRefillFeature() {
    }

    public static void init() {
        module = Modules.implement("BlockRefill");
        threshold = module.number("threshold", "Пополнять при остатке", 4, 0, 32, 1);
        ClientTickEvents.END_CLIENT_TICK.register(BlockRefillFeature::onTick);
    }

    private static void onTick(Minecraft mc) {
        if (module == null || !module.enabled()) {
            return;
        }
        Player player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            lastBlock = null;
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        var inv = player.getInventory();
        ItemStack held = player.getMainHandItem();
        Item wanted;
        if (!held.isEmpty() && held.getItem() instanceof BlockItem) {
            lastBlock = held.getItem();
            if (held.getCount() > (int) Math.round(threshold.number())) {
                return;
            }
            wanted = held.getItem();
        } else if (held.isEmpty() && lastBlock != null) {
            wanted = lastBlock;
        } else {
            return;
        }
        int hotbar = inv.getSelectedSlot();
        int best = -1;
        int bestCount = 0;
        for (int slot = 9; slot < 36; slot++) {
            ItemStack stack = inv.getItem(slot);
            if (!stack.isEmpty() && stack.getItem() == wanted && stack.getCount() > bestCount) {
                best = slot;
                bestCount = stack.getCount();
            }
        }
        if (best < 0 || bestCount <= held.getCount()) {
            return;
        }
        mc.gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, best, hotbar, ClickType.SWAP, player);
        cooldown = 5;
    }
}
