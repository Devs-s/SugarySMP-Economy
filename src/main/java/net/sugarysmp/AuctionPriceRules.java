package net.sugarysmp;

import net.minecraft.world.item.Item;

import java.util.Map;

import static java.util.Map.entry;

public final class AuctionPriceRules {
    private static final double NO_MAXIMUM = -1.0;

    private static final Map<String, Rule> RULES = Map.ofEntries(
            entry("minecraft:deepslate_coal_ore", new Rule(100000.0, 1000000.0)),
            entry("minecraft:deepslate_copper_ore", new Rule(19000.0, NO_MAXIMUM)),
            entry("minecraft:deepslate_diamond_ore", new Rule(31000.0, 999000.0)),
            entry("minecraft:deepslate_emerald_ore", new Rule(750000.0, 55000000.0)),
            entry("minecraft:deepslate_gold_ore", new Rule(10000.0, 500000.0)),
            entry("minecraft:deepslate_iron_ore", new Rule(9500.0, 50000.0)),
            entry("minecraft:deepslate_redstone_ore", new Rule(23000.0, 199000.0)),
            entry("minecraft:diamond_ore", new Rule(60000.0, 5000000.0)),
            entry("minecraft:emerald_ore", new Rule(30000.0, 1000000.0)),
            entry("minecraft:ancient_debris", new Rule(950000.0, 61770000.0)),
            entry("minecraft:coal", new Rule(20000.0, 95000.0)),
            entry("minecraft:charcoal", new Rule(20000.0, 50000.0)),
            entry("minecraft:iron_ingot", new Rule(8000.0, 64000.0)),
            entry("minecraft:gold_ingot", new Rule(20000.0, 198000.0)),
            entry("minecraft:emerald", new Rule(10000.0, NO_MAXIMUM)),
            entry("minecraft:emerald_block", new Rule(60000.0, 1500000.0)),
            entry("minecraft:netherite_scrap", new Rule(949000.0, 80000000.0)),
            entry("minecraft:netherite_ingot", new Rule(3550000.0, NO_MAXIMUM)),
            entry("minecraft:netherite_block", new Rule(33990000.0, 2300000000.0)),
            entry("minecraft:oak_log", new Rule(7000.0, 125000.0)),
            entry("minecraft:birch_log", new Rule(10000.0, 45000.0)),
            entry("minecraft:spruce_log", new Rule(15000.0, 40000.0)),
            entry("minecraft:jungle_log", new Rule(10000.0, 100000.0)),
            entry("minecraft:acacia_log", new Rule(120000.0, 120000.0)),
            entry("minecraft:dark_oak_log", new Rule(30000.0, 40000.0)),
            entry("minecraft:oak_planks", new Rule(30000.0, 320000.0)),
            entry("minecraft:birch_planks", new Rule(15000.0, 200000.0)),
            entry("minecraft:spruce_planks", new Rule(9999.0, 9999.0)),
            entry("minecraft:jungle_planks", new Rule(50000.0, 50000.0)),
            entry("minecraft:acacia_planks", new Rule(600000.0, 600000.0)),
            entry("minecraft:dark_oak_planks", new Rule(20000.0, 25000.0)),
            entry("minecraft:oak_door", new Rule(150000.0, NO_MAXIMUM)),
            entry("minecraft:birch_door", new Rule(30000.0, NO_MAXIMUM)),
            entry("minecraft:spruce_door", new Rule(100000.0, NO_MAXIMUM)),
            entry("minecraft:jungle_door", new Rule(90000.0, NO_MAXIMUM)),
            entry("minecraft:acacia_door", new Rule(2000000.0, NO_MAXIMUM)),
            entry("minecraft:dark_oak_door", new Rule(1200000.0, NO_MAXIMUM)),
            entry("minecraft:oak_fence_gate", new Rule(99000.0, 190000.0)),
            entry("minecraft:birch_fence_gate", new Rule(2000000.0, 4500000.0)),
            entry("minecraft:spruce_fence_gate", new Rule(40000.0, 69000.0)),
            entry("minecraft:jungle_fence_gate", new Rule(100000.0, 100000.0)),
            entry("minecraft:acacia_fence_gate", new Rule(100000.0, NO_MAXIMUM)),
            entry("minecraft:dark_oak_fence_gate", new Rule(60000.0, 250000.0)),
            entry("minecraft:stripped_oak_log", new Rule(290000.0, 290000.0)),
            entry("minecraft:stripped_birch_log", new Rule(1000000.0, NO_MAXIMUM)),
            entry("minecraft:stripped_spruce_log", new Rule(140000.0, 140000.0)),
            entry("minecraft:stripped_jungle_log", new Rule(200000.0, 200000.0)),
            entry("minecraft:stripped_acacia_log", new Rule(70000.0, NO_MAXIMUM)),
            entry("minecraft:stripped_dark_oak_log", new Rule(100000.0, 100000.0)),
            entry("minecraft:stripped_oak_wood", new Rule(5000000.0, 5000000.0)),
            entry("minecraft:stripped_birch_wood", new Rule(3000000.0, 16000000.0)),
            entry("minecraft:stripped_spruce_wood", new Rule(900000.0, 900000.0)),
            entry("minecraft:stripped_jungle_wood", new Rule(950000.0, 950000.0)),
            entry("minecraft:stripped_acacia_wood", new Rule(300000.0, 841000000.0)),
            entry("minecraft:stripped_dark_oak_wood", new Rule(200000.0, 600000.0)),
            entry("minecraft:glass", new Rule(30000.0, 30000.0)),
            entry("minecraft:glass_pane", new Rule(38000.0, 38000.0)),
            entry("minecraft:glass_bottle", new Rule(10000.0, 497550000.0)),
            entry("minecraft:tinted_glass", new Rule(50000.0, 195000.0)),
            entry("minecraft:white_stained_glass", new Rule(28000.0, 100000.0)),
            entry("minecraft:white_stained_glass_pane", new Rule(100000.0, 180000.0)),
            entry("minecraft:black_stained_glass", new Rule(42000.0, 99000.0)),
            entry("minecraft:black_stained_glass_pane", new Rule(200000.0, 200000.0)),
            entry("minecraft:blue_stained_glass", new Rule(14000.0, 70000.0)),
            entry("minecraft:blue_stained_glass_pane", new Rule(200000.0, 200000.0)),
            entry("minecraft:brown_stained_glass", new Rule(199990.0, 199990.0)),
            entry("minecraft:brown_stained_glass_pane", new Rule(299990.0, 299990.0)),
            entry("minecraft:cyan_stained_glass", new Rule(130000.0, 130000.0)),
            entry("minecraft:cyan_stained_glass_pane", new Rule(499000.0, 497550000.0)),
            entry("minecraft:gray_stained_glass", new Rule(90000.0, 90000.0)),
            entry("minecraft:gray_stained_glass_pane", new Rule(349000.0, 499000.0)),
            entry("minecraft:green_stained_glass", new Rule(75000.0, 300000.0)),
            entry("minecraft:green_stained_glass_pane", new Rule(100000.0, 100000.0)),
            entry("minecraft:light_blue_stained_glass", new Rule(115000.0, 115000.0)),
            entry("minecraft:light_blue_stained_glass_pane", new Rule(120000.0, 120000.0)),
            entry("minecraft:light_gray_stained_glass", new Rule(140000.0, 140000.0)),
            entry("minecraft:light_gray_stained_glass_pane", new Rule(1200000.0, 1200000.0)),
            entry("minecraft:lime_stained_glass", new Rule(90000.0, 90000.0)),
            entry("minecraft:lime_stained_glass_pane", new Rule(600000.0, 600000.0)),
            entry("minecraft:magenta_stained_glass", new Rule(80000.0, 80000.0)),
            entry("minecraft:magenta_stained_glass_pane", new Rule(450000.0, 450000.0)),
            entry("minecraft:orange_stained_glass", new Rule(100000.0, 125000.0)),
            entry("minecraft:orange_stained_glass_pane", new Rule(2000000.0, 2000000.0)),
            entry("minecraft:pink_stained_glass", new Rule(20000.0, 98000.0)),
            entry("minecraft:pink_stained_glass_pane", new Rule(3000000.0, 3000000.0)),
            entry("minecraft:purple_stained_glass", new Rule(79000.0, 79000.0)),
            entry("minecraft:purple_stained_glass_pane", new Rule(85000.0, 85000.0)),
            entry("minecraft:red_stained_glass", new Rule(100000.0, 100000.0)),
            entry("minecraft:red_stained_glass_pane", new Rule(110000.0, 110000.0)),
            entry("minecraft:yellow_stained_glass", new Rule(80000.0, 80000.0)),
            entry("minecraft:yellow_stained_glass_pane", new Rule(150000.0, 150000.0)),
            entry("minecraft:white_terracotta", new Rule(75000.0, 400000.0)),
            entry("minecraft:black_terracotta", new Rule(350000.0, 350000.0)),
            entry("minecraft:blue_terracotta", new Rule(150000.0, 150000.0)),
            entry("minecraft:brown_terracotta", new Rule(95000.0, 95000.0)),
            entry("minecraft:cyan_terracotta", new Rule(300000.0, 300000.0)),
            entry("minecraft:gray_terracotta", new Rule(366660.0, 366660.0)),
            entry("minecraft:green_terracotta", new Rule(36990.0, 195000.0)),
            entry("minecraft:light_blue_terracotta", new Rule(250000.0, 250000.0)),
            entry("minecraft:light_gray_terracotta", new Rule(60000.0, 60000.0)),
            entry("minecraft:lime_terracotta", new Rule(247000.0, 247000.0)),
            entry("minecraft:magenta_terracotta", new Rule(1000000.0, 1000000.0)),
            entry("minecraft:orange_terracotta", new Rule(40000.0, 73000.0)),
            entry("minecraft:pink_terracotta", new Rule(400000.0, 400000.0)),
            entry("minecraft:purple_terracotta", new Rule(594994.0, 594994.0)),
            entry("minecraft:red_terracotta", new Rule(84999.0, 84999.0)),
            entry("minecraft:yellow_terracotta", new Rule(40000.0, 40000.0)),
            entry("minecraft:white_wool", new Rule(44990.0, 44990.0)),
            entry("minecraft:black_wool", new Rule(20000.0, 44000.0)),
            entry("minecraft:blue_wool", new Rule(9000.0, 300000.0)),
            entry("minecraft:brown_wool", new Rule(40000.0, 259000.0)),
            entry("minecraft:cyan_wool", new Rule(150000.0, 150000.0)),
            entry("minecraft:gray_wool", new Rule(60000.0, 65000.0)),
            entry("minecraft:green_wool", new Rule(290000.0, 290000.0)),
            entry("minecraft:light_blue_wool", new Rule(125000.0, 299000.0)),
            entry("minecraft:light_gray_wool", new Rule(299000.0, 299000.0)),
            entry("minecraft:lime_wool", new Rule(150000.0, 400000.0)),
            entry("minecraft:magenta_wool", new Rule(150000.0, 150000.0)),
            entry("minecraft:orange_wool", new Rule(150000.0, 150000.0)),
            entry("minecraft:pink_wool", new Rule(180000.0, 180000.0)),
            entry("minecraft:purple_wool", new Rule(250000.0, 250000.0)),
            entry("minecraft:red_wool", new Rule(139000.0, 139000.0)),
            entry("minecraft:yellow_wool", new Rule(250000.0, 250000.0)),
            entry("minecraft:stone", new Rule(150000.0, 150000.0)),
            entry("minecraft:stone_bricks", new Rule(5000000.0, 5000000.0)),
            entry("minecraft:mossy_stone_bricks", new Rule(199000.0, 199000.0)),
            entry("minecraft:cracked_stone_bricks", new Rule(199000.0, 199000.0)),
            entry("minecraft:chiseled_stone_bricks", new Rule(115000.0, 115000.0)),
            entry("minecraft:cobblestone", new Rule(20000.0, 30000.0)),
            entry("minecraft:andesite", new Rule(4000.0, 399000.0)),
            entry("minecraft:polished_andesite", new Rule(10000.0, 175000.0)),
            entry("minecraft:diorite", new Rule(100000.0, 300000.0)),
            entry("minecraft:polished_diorite", new Rule(79999.0, 79999.0)),
            entry("minecraft:granite", new Rule(5000.0, 35000.0)),
            entry("minecraft:polished_granite", new Rule(50000.0, 75000.0)),
            entry("minecraft:dirt", new Rule(20000.0, 21000.0)),
            entry("minecraft:coarse_dirt", new Rule(60000.0, 95000.0)),
            entry("minecraft:grass_block", new Rule(80000.0, 80000.0)),
            entry("minecraft:podzol", new Rule(150000.0, 150000.0)),
            entry("minecraft:sand", new Rule(15000.0, 15000.0)),
            entry("minecraft:red_sand", new Rule(30000.0, 30000.0)),
            entry("minecraft:gravel", new Rule(33000.0, 50000.0)),
            entry("minecraft:packed_ice", new Rule(13000.0, 15990.0)),
            entry("minecraft:blue_ice", new Rule(20000.0, 1000000.0)),
            entry("minecraft:bubble_coral_fan", new Rule(100000.0, 450000.0)),
            entry("minecraft:fire_coral_fan", new Rule(800000.0, 800000.0)),
            entry("minecraft:horn_coral_fan", new Rule(79000.0, 1250000.0)),
            entry("minecraft:dead_brain_coral_fan", new Rule(150000.0, NO_MAXIMUM)),
            entry("minecraft:dead_bubble_coral_fan", new Rule(149990.0, NO_MAXIMUM)),
            entry("minecraft:dead_fire_coral_fan", new Rule(499000.0, NO_MAXIMUM)),
            entry("minecraft:dead_horn_coral_fan", new Rule(150000.0, 400000.0)),
            entry("minecraft:dead_tube_coral_fan", new Rule(399000.0, NO_MAXIMUM)),
            entry("minecraft:iron_door", new Rule(99000.0, 500000.0)),
            entry("minecraft:bookshelf", new Rule(40000.0, 399999.0)),
            entry("minecraft:conduit", new Rule(149000.0, NO_MAXIMUM)),
            entry("minecraft:spyglass", new Rule(60000.0, NO_MAXIMUM)),
            entry("minecraft:iron_bars", new Rule(60000.0, 60000.0)),
            entry("minecraft:sea_lantern", new Rule(17000.0, 270000.0)),
            entry("minecraft:exposed_cut_copper", new Rule(333330.0, NO_MAXIMUM)),
            entry("minecraft:waxed_exposed_copper", new Rule(3000000.0, NO_MAXIMUM)),
            entry("minecraft:waxed_exposed_cut_copper", new Rule(1000000.0, NO_MAXIMUM)),
            entry("minecraft:waxed_exposed_cut_copper_slab", new Rule(3000000.0, NO_MAXIMUM)),
            entry("minecraft:waxed_exposed_cut_copper_stairs", new Rule(5000000.0, 1182800000.0))
    );

    private AuctionPriceRules() {
    }

    public static Rule forItem(Item item) {
        return forItemId(InventoryUtil.itemId(item));
    }

    public static Rule forItemId(String itemId) {
        return RULES.get(itemId);
    }

    public static Map<String, Rule> rules() {
        return RULES;
    }

    public record Rule(double minimum, double maximum) {
        public boolean hasMaximum() {
            return maximum > 0.0;
        }

        public double sellUnitPrice(Item item) {
            return minimum / Math.max(1, item.getDefaultMaxStackSize());
        }
    }
}
