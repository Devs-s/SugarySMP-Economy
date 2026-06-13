package net.sugarysmp;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class UnsafeEnchanting {
    private UnsafeEnchanting() {
    }

    public static void add(ItemStack stack, Holder<Enchantment> enchantment, int level) {
        if (stack.isEmpty()) return;
        int safeLevel = Math.max(1, level);
        EnchantmentHelper.updateEnchantments(stack, mutable -> {
            int current = mutable.getLevel(enchantment);
            mutable.set(enchantment, Math.max(current, safeLevel));
        });
    }

    public static ItemStack combineAnvil(ItemStack left, ItemStack right, String name) {
        if (left.isEmpty() || right.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemEnchantments rightEnchantments = right.getEnchantments();
        ItemEnchantments storedEnchantments = right.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (rightEnchantments.isEmpty() && storedEnchantments.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack output = left.copy();
        output.setCount(1);
        merge(output, rightEnchantments);
        merge(output, storedEnchantments);
        applyName(output, name);
        return output;
    }

    private static void merge(ItemStack output, ItemEnchantments enchantments) {
        if (enchantments.isEmpty()) return;
        EnchantmentHelper.updateEnchantments(output, mutable -> {
            for (var entry : enchantments.entrySet()) {
                Holder<Enchantment> enchantment = entry.getKey();
                int current = mutable.getLevel(enchantment);
                mutable.set(enchantment, Math.max(current, entry.getIntValue()));
            }
        });
    }

    private static void applyName(ItemStack stack, String name) {
        if (name == null) return;
        if (name.isBlank()) {
            stack.remove(DataComponents.CUSTOM_NAME);
        } else {
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        }
    }
}
