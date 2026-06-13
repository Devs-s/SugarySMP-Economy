package net.sugarysmp;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class InventoryUtil {
    private InventoryUtil() {
    }

    public static Item parseItem(String input) {
        Identifier id = Identifier.tryParse(input.contains(":") ? input : "minecraft:" + input);
        if (id == null) return null;
        Item item = BuiltInRegistries.ITEM.getValue(id);
        return item == Items.AIR ? null : item;
    }

    public static String itemId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    public static int count(ServerPlayer player, Item item) {
        int total = 0;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    public static boolean remove(ServerPlayer player, Item item, int amount) {
        if (count(player, item) < amount) return false;

        int remaining = amount;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (remaining <= 0) break;
            if (!stack.is(item)) continue;

            int take = Math.min(remaining, stack.getCount());
            stack.shrink(take);
            remaining -= take;
        }
        return true;
    }

    public static void giveOrDrop(ServerPlayer player, Item item, int amount) {
        int remaining = amount;
        int maxStackSize = Math.max(1, item.getDefaultMaxStackSize());
        while (remaining > 0) {
            int count = Math.min(remaining, maxStackSize);
            giveOrDrop(player, new ItemStack(item, count));
            remaining -= count;
        }
    }

    public static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack) && !stack.isEmpty()) {
            player.drop(stack, false);
        }
    }
}
