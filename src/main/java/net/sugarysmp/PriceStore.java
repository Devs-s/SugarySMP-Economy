package net.sugarysmp;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.logging.Logger;

import static java.util.Map.entry;

/**
 * PriceStore – item sell-price registry for DonutSMP / SugarySMP.
 *
 * Coverage: Minecraft Java Edition through 26.1.2 (Tiny Takeover, released March 24 2026).
 *
 * Price hierarchy (highest wins):
 *   1. AuctionPriceRules  – live market data
 *   2. OVERRIDES          – hand-tuned economy prices
 *   3. heuristicPrice()   – pattern-matched fallback
 *   4. 5.0                – absolute fallback for unknown items
 *
 * All new block families added:
 *   – 1.19: Mangrove wood set, mud/packed mud/mud bricks, froglight, sculk family,
 *           reinforced deepslate, chest boat variants
 *   – 1.20: Bamboo wood set (+ mosaic/raft), Cherry wood set, pink petals,
 *           chiseled bookshelf, decorated pots, suspicious sand/gravel,
 *           hanging signs, calibrated sculk sensor, sniffer egg, pitcher plant
 *   – 1.21: Tuff block family (polished, bricks, chiseled, + stair/slab/wall),
 *           Copper expanded family (grate, bulb, door, trapdoor, chiseled, bars, chain,
 *           lantern, torch, chest) — all oxidation/wax variants,
 *           Pale Oak wood set, Trial Chamber blocks (trial spawner, vault, heavy core),
 *           wind charge, mace, breeze rod, ominous bottle, bolt armor trim
 *   – 1.21.2: Bundle (re-added), copper nugget, copper equipment
 *   – 1.21.4: Spring to Life — pale oak/pale moss/closed eyeblossom/open eyeblossom,
 *             resin blocks, creaking heart, resin clump
 *   – 1.21.9: Shelves (all wood variants), copper chest, copper golem statue,
 *             copper bars/chain/lantern/torch (all oxidation stages)
 *   – 25.1 / 26.1: Tiny Takeover — golden dandelion, craftable name tags
 */
public final class PriceStore {

    private static final Logger LOG = Logger.getLogger(PriceStore.class.getName());

    // -----------------------------------------------------------------------
    // OVERRIDES  –  hand-tuned prices that bypass the heuristic
    // -----------------------------------------------------------------------
    private static final Map<String, Double> OVERRIDES = buildOverrides(

        // ── Ores ────────────────────────────────────────────────────────────
        entry("minecraft:coal_ore",                    50_000.0),
        entry("minecraft:deepslate_coal_ore",         100_000.0),
        entry("minecraft:iron_ore",                    40_000.0),
        entry("minecraft:deepslate_iron_ore",           9_500.0),
        entry("minecraft:copper_ore",                   8_000.0),
        entry("minecraft:deepslate_copper_ore",        19_000.0),
        entry("minecraft:gold_ore",                    45_000.0),
        entry("minecraft:deepslate_gold_ore",          10_000.0),
        entry("minecraft:redstone_ore",                20_000.0),
        entry("minecraft:deepslate_redstone_ore",      23_000.0),
        entry("minecraft:lapis_ore",                   25_000.0),
        entry("minecraft:deepslate_lapis_ore",         30_000.0),
        entry("minecraft:diamond_ore",                 60_000.0),
        entry("minecraft:deepslate_diamond_ore",       31_000.0),
        entry("minecraft:emerald_ore",                 30_000.0),
        entry("minecraft:deepslate_emerald_ore",      750_000.0),
        entry("minecraft:nether_gold_ore",              8_500.0),
        entry("minecraft:nether_quartz_ore",            3_500.0),
        entry("minecraft:ancient_debris",             950_000.0),

        // ── Raw materials & ingots ───────────────────────────────────────────
        entry("minecraft:raw_iron",                        25.0),
        entry("minecraft:iron_ingot",                   8_000.0),
        entry("minecraft:raw_copper",                       7.5),
        entry("minecraft:copper_ingot",                    10.0),
        entry("minecraft:copper_nugget",                    2.0),  // 1.21.2
        entry("minecraft:raw_gold",                        75.0),
        entry("minecraft:gold_ingot",                  20_000.0),
        entry("minecraft:gold_nugget",                    733.0),
        entry("minecraft:diamond",                        275.0),
        entry("minecraft:emerald",                     10_000.0),
        entry("minecraft:coal",                        20_000.0),
        entry("minecraft:charcoal",                    20_000.0),
        entry("minecraft:redstone",                        10.0),
        entry("minecraft:lapis_lazuli",                    20.0),
        entry("minecraft:quartz",                          18.0),
        entry("minecraft:amethyst_shard",                  22.0),
        entry("minecraft:echo_shard",                     600.0),
        entry("minecraft:netherite_scrap",            949_000.0),
        entry("minecraft:netherite_ingot",          3_550_000.0),
        entry("minecraft:resin_clump",                     15.0),  // 1.21.4

        // ── Storage blocks ───────────────────────────────────────────────────
        entry("minecraft:emerald_block",               60_000.0),
        entry("minecraft:diamond_block",            2_475_000.0),
        entry("minecraft:gold_block",               1_800_000.0),
        entry("minecraft:iron_block",                  72_000.0),
        entry("minecraft:copper_block",                    90.0),
        entry("minecraft:netherite_block",         33_990_000.0),
        entry("minecraft:raw_iron_block",             225_000.0),
        entry("minecraft:raw_copper_block",             6_750.0),
        entry("minecraft:raw_gold_block",             675_000.0),
        entry("minecraft:coal_block",               1_800_000.0),
        entry("minecraft:lapis_block",                  1_800.0),
        entry("minecraft:redstone_block",                 900.0),
        entry("minecraft:quartz_block",                   720.0),
        entry("minecraft:amethyst_block",                 198.0),
        entry("minecraft:resin_block",                    135.0),  // 1.21.4

        // ── Copper oxidised/waxed block variants (1.17+) ────────────────────
        entry("minecraft:exposed_copper",                  72.0),
        entry("minecraft:weathered_copper",                54.0),
        entry("minecraft:oxidized_copper",                 40.0),
        entry("minecraft:waxed_copper_block",             100.0),
        entry("minecraft:waxed_exposed_copper",            80.0),
        entry("minecraft:waxed_weathered_copper",          65.0),
        entry("minecraft:waxed_oxidized_copper",           50.0),
        entry("minecraft:cut_copper",                     100.0),
        entry("minecraft:exposed_cut_copper",              80.0),
        entry("minecraft:weathered_cut_copper",            65.0),
        entry("minecraft:oxidized_cut_copper",             50.0),
        entry("minecraft:waxed_cut_copper",               100.0),
        entry("minecraft:waxed_exposed_cut_copper",        80.0),
        entry("minecraft:waxed_weathered_cut_copper",      65.0),
        entry("minecraft:waxed_oxidized_cut_copper",       50.0),
        // Chiseled copper (1.21)
        entry("minecraft:chiseled_copper",                120.0),
        entry("minecraft:exposed_chiseled_copper",         95.0),
        entry("minecraft:weathered_chiseled_copper",       75.0),
        entry("minecraft:oxidized_chiseled_copper",        55.0),
        entry("minecraft:waxed_chiseled_copper",          120.0),
        entry("minecraft:waxed_exposed_chiseled_copper",   95.0),
        entry("minecraft:waxed_weathered_chiseled_copper", 75.0),
        entry("minecraft:waxed_oxidized_chiseled_copper",  55.0),
        // Copper grate (1.21)
        entry("minecraft:copper_grate",                   120.0),
        entry("minecraft:exposed_copper_grate",            95.0),
        entry("minecraft:weathered_copper_grate",          75.0),
        entry("minecraft:oxidized_copper_grate",           55.0),
        entry("minecraft:waxed_copper_grate",             120.0),
        entry("minecraft:waxed_exposed_copper_grate",      95.0),
        entry("minecraft:waxed_weathered_copper_grate",    75.0),
        entry("minecraft:waxed_oxidized_copper_grate",     55.0),
        // Copper bulb (1.21)
        entry("minecraft:copper_bulb",                    160.0),
        entry("minecraft:exposed_copper_bulb",            125.0),
        entry("minecraft:weathered_copper_bulb",          100.0),
        entry("minecraft:oxidized_copper_bulb",            75.0),
        entry("minecraft:waxed_copper_bulb",              160.0),
        entry("minecraft:waxed_exposed_copper_bulb",      125.0),
        entry("minecraft:waxed_weathered_copper_bulb",    100.0),
        entry("minecraft:waxed_oxidized_copper_bulb",      75.0),
        // Copper door / trapdoor (1.21)
        entry("minecraft:copper_door",                    200.0),
        entry("minecraft:exposed_copper_door",            160.0),
        entry("minecraft:weathered_copper_door",          130.0),
        entry("minecraft:oxidized_copper_door",           100.0),
        entry("minecraft:waxed_copper_door",              200.0),
        entry("minecraft:waxed_exposed_copper_door",      160.0),
        entry("minecraft:waxed_weathered_copper_door",    130.0),
        entry("minecraft:waxed_oxidized_copper_door",     100.0),
        entry("minecraft:copper_trapdoor",                180.0),
        entry("minecraft:exposed_copper_trapdoor",        145.0),
        entry("minecraft:weathered_copper_trapdoor",      115.0),
        entry("minecraft:oxidized_copper_trapdoor",        85.0),
        entry("minecraft:waxed_copper_trapdoor",          180.0),
        entry("minecraft:waxed_exposed_copper_trapdoor",  145.0),
        entry("minecraft:waxed_weathered_copper_trapdoor",115.0),
        entry("minecraft:waxed_oxidized_copper_trapdoor",  85.0),
        // Copper chest (1.21.9)
        entry("minecraft:copper_chest",                 2_000.0),
        entry("minecraft:exposed_copper_chest",         1_600.0),
        entry("minecraft:weathered_copper_chest",       1_300.0),
        entry("minecraft:oxidized_copper_chest",        1_000.0),
        entry("minecraft:waxed_copper_chest",           2_000.0),
        entry("minecraft:waxed_exposed_copper_chest",   1_600.0),
        entry("minecraft:waxed_weathered_copper_chest", 1_300.0),
        entry("minecraft:waxed_oxidized_copper_chest",  1_000.0),
        // Copper bars (1.21.9)
        entry("minecraft:copper_bars",                     80.0),
        entry("minecraft:exposed_copper_bars",             65.0),
        entry("minecraft:weathered_copper_bars",           50.0),
        entry("minecraft:oxidized_copper_bars",            38.0),
        entry("minecraft:waxed_copper_bars",               80.0),
        entry("minecraft:waxed_exposed_copper_bars",       65.0),
        entry("minecraft:waxed_weathered_copper_bars",     50.0),
        entry("minecraft:waxed_oxidized_copper_bars",      38.0),
        // Copper chain (1.21.9)
        entry("minecraft:copper_chain",                    80.0),
        entry("minecraft:exposed_copper_chain",            65.0),
        entry("minecraft:weathered_copper_chain",          50.0),
        entry("minecraft:oxidized_copper_chain",           38.0),
        entry("minecraft:waxed_copper_chain",              80.0),
        entry("minecraft:waxed_exposed_copper_chain",      65.0),
        entry("minecraft:waxed_weathered_copper_chain",    50.0),
        entry("minecraft:waxed_oxidized_copper_chain",     38.0),
        // Copper lantern (1.21.9)
        entry("minecraft:copper_lantern",                 200.0),
        entry("minecraft:exposed_copper_lantern",         160.0),
        entry("minecraft:weathered_copper_lantern",       130.0),
        entry("minecraft:oxidized_copper_lantern",        100.0),
        entry("minecraft:waxed_copper_lantern",           200.0),
        entry("minecraft:waxed_exposed_copper_lantern",   160.0),
        entry("minecraft:waxed_weathered_copper_lantern", 130.0),
        entry("minecraft:waxed_oxidized_copper_lantern",  100.0),
        // Copper torch (1.21.9)
        entry("minecraft:copper_torch",                    60.0),
        entry("minecraft:exposed_copper_torch",            50.0),
        entry("minecraft:weathered_copper_torch",          40.0),
        entry("minecraft:oxidized_copper_torch",           30.0),
        entry("minecraft:waxed_copper_torch",              60.0),
        entry("minecraft:waxed_exposed_copper_torch",      50.0),
        entry("minecraft:waxed_weathered_copper_torch",    40.0),
        entry("minecraft:waxed_oxidized_copper_torch",     30.0),

        // ── Cut copper slabs / stairs ────────────────────────────────────────
        entry("minecraft:cut_copper_slab",                 55.0),
        entry("minecraft:exposed_cut_copper_slab",         44.0),
        entry("minecraft:weathered_cut_copper_slab",       36.0),
        entry("minecraft:oxidized_cut_copper_slab",        27.0),
        entry("minecraft:waxed_cut_copper_slab",           55.0),
        entry("minecraft:waxed_exposed_cut_copper_slab",   44.0),
        entry("minecraft:waxed_weathered_cut_copper_slab", 36.0),
        entry("minecraft:waxed_oxidized_cut_copper_slab",  27.0),
        entry("minecraft:cut_copper_stairs",               75.0),
        entry("minecraft:exposed_cut_copper_stairs",       60.0),
        entry("minecraft:weathered_cut_copper_stairs",     48.0),
        entry("minecraft:oxidized_cut_copper_stairs",      36.0),
        entry("minecraft:waxed_cut_copper_stairs",         75.0),
        entry("minecraft:waxed_exposed_cut_copper_stairs", 60.0),
        entry("minecraft:waxed_weathered_cut_copper_stairs",48.0),
        entry("minecraft:waxed_oxidized_cut_copper_stairs", 36.0),

        // ── Tuff block family (1.21) ─────────────────────────────────────────
        entry("minecraft:tuff",                             1.2),
        entry("minecraft:chiseled_tuff",                    8.0),
        entry("minecraft:polished_tuff",                    4.0),
        entry("minecraft:tuff_bricks",                      5.0),
        entry("minecraft:chiseled_tuff_bricks",            10.0),
        entry("minecraft:tuff_slab",                        0.6),
        entry("minecraft:tuff_stairs",                      0.9),
        entry("minecraft:tuff_wall",                        0.9),
        entry("minecraft:polished_tuff_slab",               2.0),
        entry("minecraft:polished_tuff_stairs",             3.0),
        entry("minecraft:polished_tuff_wall",               3.0),
        entry("minecraft:tuff_brick_slab",                  2.5),
        entry("minecraft:tuff_brick_stairs",                3.75),
        entry("minecraft:tuff_brick_wall",                  3.75),

        // ── Pale Oak wood set (1.21.4) ───────────────────────────────────────
        entry("minecraft:pale_oak_log",                 7_000.0),
        entry("minecraft:pale_oak_wood",               28_000.0),
        entry("minecraft:stripped_pale_oak_log",      290_000.0),
        entry("minecraft:stripped_pale_oak_wood",   5_000_000.0),
        entry("minecraft:pale_oak_planks",             30_000.0),
        entry("minecraft:pale_oak_sapling",             2_500.0),
        entry("minecraft:pale_oak_leaves",                 10.0),
        entry("minecraft:pale_oak_slab",               15_000.0),
        entry("minecraft:pale_oak_stairs",             22_500.0),
        entry("minecraft:pale_oak_fence",              14_000.0),
        entry("minecraft:pale_oak_fence_gate",        100_000.0),
        entry("minecraft:pale_oak_door",              150_000.0),
        entry("minecraft:pale_oak_trapdoor",          120_000.0),
        entry("minecraft:pale_oak_pressure_plate",     12_000.0),
        entry("minecraft:pale_oak_button",              5_000.0),
        entry("minecraft:pale_oak_sign",               15_000.0),
        entry("minecraft:pale_oak_hanging_sign",       20_000.0),
        entry("minecraft:pale_oak_boat",              140_000.0),
        entry("minecraft:pale_oak_chest_boat",        180_000.0),
        // Shelves (1.21.9)
        entry("minecraft:pale_oak_shelf",             225_000.0),

        // ── Pale Moss / Eyeblossom / Creaking (1.21.4) ──────────────────────
        entry("minecraft:pale_moss_block",                 30.0),
        entry("minecraft:pale_moss_carpet",                12.0),
        entry("minecraft:pale_hanging_moss",               18.0),
        entry("minecraft:closed_eyeblossom",              450.0),
        entry("minecraft:open_eyeblossom",                900.0),
        entry("minecraft:creaking_heart",               8_000.0),
        entry("minecraft:resin_bricks",                    20.0),
        entry("minecraft:resin_brick_slab",                10.0),
        entry("minecraft:resin_brick_stairs",              15.0),
        entry("minecraft:resin_brick_wall",                15.0),
        entry("minecraft:chiseled_resin_bricks",           28.0),

        // ── Cherry wood set (1.20) ───────────────────────────────────────────
        entry("minecraft:cherry_log",                  12_000.0),
        entry("minecraft:cherry_wood",                 48_000.0),
        entry("minecraft:stripped_cherry_log",        200_000.0),
        entry("minecraft:stripped_cherry_wood",     3_200_000.0),
        entry("minecraft:cherry_planks",               25_000.0),
        entry("minecraft:cherry_sapling",               2_000.0),
        entry("minecraft:cherry_leaves",                   12.0),
        entry("minecraft:cherry_slab",                 12_500.0),
        entry("minecraft:cherry_stairs",               18_750.0),
        entry("minecraft:cherry_fence",                11_000.0),
        entry("minecraft:cherry_fence_gate",           90_000.0),
        entry("minecraft:cherry_door",                120_000.0),
        entry("minecraft:cherry_trapdoor",             95_000.0),
        entry("minecraft:cherry_pressure_plate",       10_000.0),
        entry("minecraft:cherry_button",                4_500.0),
        entry("minecraft:cherry_sign",                 12_000.0),
        entry("minecraft:cherry_hanging_sign",         16_000.0),
        entry("minecraft:cherry_boat",                110_000.0),
        entry("minecraft:cherry_chest_boat",          150_000.0),
        entry("minecraft:cherry_shelf",               180_000.0),
        entry("minecraft:pink_petals",                    250.0),
        entry("minecraft:pitcher_plant",                  800.0),
        entry("minecraft:pitcher_pod",                    200.0),
        entry("minecraft:torchflower",                    600.0),
        entry("minecraft:torchflower_seeds",              120.0),

        // ── Bamboo wood set (1.20) ───────────────────────────────────────────
        entry("minecraft:bamboo",                           5.0),
        entry("minecraft:bamboo_block",                    35.0),
        entry("minecraft:stripped_bamboo_block",           45.0),
        entry("minecraft:bamboo_mosaic",                   60.0),
        entry("minecraft:bamboo_planks",                   30.0),
        entry("minecraft:bamboo_sapling",                 120.0),
        entry("minecraft:bamboo_slab",                     15.0),
        entry("minecraft:bamboo_mosaic_slab",              30.0),
        entry("minecraft:bamboo_stairs",                   22.0),
        entry("minecraft:bamboo_mosaic_stairs",            45.0),
        entry("minecraft:bamboo_fence",                    18.0),
        entry("minecraft:bamboo_fence_gate",               45.0),
        entry("minecraft:bamboo_door",                     60.0),
        entry("minecraft:bamboo_trapdoor",                 50.0),
        entry("minecraft:bamboo_pressure_plate",           12.0),
        entry("minecraft:bamboo_button",                    5.0),
        entry("minecraft:bamboo_sign",                     40.0),
        entry("minecraft:bamboo_hanging_sign",             55.0),
        entry("minecraft:bamboo_raft",                    100.0),
        entry("minecraft:bamboo_chest_raft",              140.0),
        entry("minecraft:bamboo_shelf",                   120.0),

        // ── Mangrove wood set (1.19) ─────────────────────────────────────────
        entry("minecraft:mangrove_log",                10_000.0),
        entry("minecraft:mangrove_wood",               40_000.0),
        entry("minecraft:stripped_mangrove_log",      200_000.0),
        entry("minecraft:stripped_mangrove_wood",   2_500_000.0),
        entry("minecraft:mangrove_planks",             20_000.0),
        entry("minecraft:mangrove_roots",               5_000.0),
        entry("minecraft:muddy_mangrove_roots",         6_000.0),
        entry("minecraft:mangrove_sapling",             2_000.0),
        entry("minecraft:mangrove_leaves",                 10.0),
        entry("minecraft:mangrove_propagule",           3_000.0),
        entry("minecraft:mangrove_slab",               10_000.0),
        entry("minecraft:mangrove_stairs",             15_000.0),
        entry("minecraft:mangrove_fence",               9_000.0),
        entry("minecraft:mangrove_fence_gate",         90_000.0),
        entry("minecraft:mangrove_door",              110_000.0),
        entry("minecraft:mangrove_trapdoor",           90_000.0),
        entry("minecraft:mangrove_pressure_plate",      8_000.0),
        entry("minecraft:mangrove_button",              3_500.0),
        entry("minecraft:mangrove_sign",               10_000.0),
        entry("minecraft:mangrove_hanging_sign",       14_000.0),
        entry("minecraft:mangrove_boat",               90_000.0),
        entry("minecraft:mangrove_chest_boat",        130_000.0),
        entry("minecraft:mangrove_shelf",             135_000.0),

        // ── Mud / Packed Mud / Mud Bricks (1.19) ────────────────────────────
        entry("minecraft:mud",                              1.0),
        entry("minecraft:packed_mud",                       3.5),
        entry("minecraft:mud_bricks",                       5.0),
        entry("minecraft:mud_brick_slab",                   2.5),
        entry("minecraft:mud_brick_stairs",                 3.75),
        entry("minecraft:mud_brick_wall",                   3.75),

        // ── Sculk family (1.19) ──────────────────────────────────────────────
        entry("minecraft:sculk",                           15.0),
        entry("minecraft:sculk_vein",                       8.0),
        entry("minecraft:sculk_catalyst",               1_500.0),
        entry("minecraft:sculk_shrieker",               2_500.0),
        entry("minecraft:sculk_sensor",                   800.0),
        entry("minecraft:calibrated_sculk_sensor",      3_500.0),  // 1.20

        // ── Froglight (1.19) ─────────────────────────────────────────────────
        entry("minecraft:ochre_froglight",                250.0),
        entry("minecraft:verdant_froglight",              250.0),
        entry("minecraft:pearlescent_froglight",          250.0),
        entry("minecraft:frogspawn",                      180.0),

        // ── Deepslate family (1.17) ──────────────────────────────────────────
        entry("minecraft:deepslate",                        1.5),
        entry("minecraft:cobbled_deepslate",                1.2),
        entry("minecraft:polished_deepslate",               3.0),
        entry("minecraft:deepslate_bricks",                 4.0),
        entry("minecraft:deepslate_tiles",                  5.0),
        entry("minecraft:chiseled_deepslate",               7.0),
        entry("minecraft:cracked_deepslate_bricks",         6.0),
        entry("minecraft:cracked_deepslate_tiles",          6.0),
        entry("minecraft:reinforced_deepslate",        20_000.0),  // 1.19
        entry("minecraft:cobbled_deepslate_slab",           0.6),
        entry("minecraft:cobbled_deepslate_stairs",         0.9),
        entry("minecraft:cobbled_deepslate_wall",           0.9),
        entry("minecraft:polished_deepslate_slab",          1.5),
        entry("minecraft:polished_deepslate_stairs",        2.25),
        entry("minecraft:polished_deepslate_wall",          2.25),
        entry("minecraft:deepslate_brick_slab",             2.0),
        entry("minecraft:deepslate_brick_stairs",           3.0),
        entry("minecraft:deepslate_brick_wall",             3.0),
        entry("minecraft:deepslate_tile_slab",              2.5),
        entry("minecraft:deepslate_tile_stairs",            3.75),
        entry("minecraft:deepslate_tile_wall",              3.75),

        // ── Existing wood sets – shelves added (1.21.9) ──────────────────────
        entry("minecraft:oak_shelf",                  120_000.0),
        entry("minecraft:spruce_shelf",                60_000.0),
        entry("minecraft:birch_shelf",                 80_000.0),
        entry("minecraft:jungle_shelf",               160_000.0),
        entry("minecraft:acacia_shelf",             3_000_000.0),
        entry("minecraft:dark_oak_shelf",             200_000.0),
        entry("minecraft:crimson_shelf",              180_000.0),
        entry("minecraft:warped_shelf",               180_000.0),

        // ── Existing wood sets ───────────────────────────────────────────────
        entry("minecraft:oak_log",                      7_000.0),
        entry("minecraft:birch_log",                   10_000.0),
        entry("minecraft:jungle_log",                  10_000.0),
        entry("minecraft:acacia_log",                 120_000.0),
        entry("minecraft:dark_oak_log",                30_000.0),
        entry("minecraft:spruce_log",                  15_000.0),
        entry("minecraft:oak_planks",                  30_000.0),
        entry("minecraft:birch_planks",                15_000.0),
        entry("minecraft:spruce_planks",                9_999.0),
        entry("minecraft:jungle_planks",               50_000.0),
        entry("minecraft:acacia_planks",              600_000.0),
        entry("minecraft:dark_oak_planks",             20_000.0),
        entry("minecraft:oak_door",                   150_000.0),
        entry("minecraft:birch_door",                  30_000.0),
        entry("minecraft:spruce_door",                100_000.0),
        entry("minecraft:jungle_door",                 90_000.0),
        entry("minecraft:acacia_door",              2_000_000.0),
        entry("minecraft:dark_oak_door",            1_200_000.0),
        entry("minecraft:oak_fence_gate",              99_000.0),
        entry("minecraft:birch_fence_gate",         2_000_000.0),
        entry("minecraft:spruce_fence_gate",           40_000.0),
        entry("minecraft:jungle_fence_gate",          100_000.0),
        entry("minecraft:acacia_fence_gate",          100_000.0),
        entry("minecraft:dark_oak_fence_gate",         60_000.0),
        entry("minecraft:stripped_oak_log",           290_000.0),
        entry("minecraft:stripped_birch_log",       1_000_000.0),
        entry("minecraft:stripped_spruce_log",        140_000.0),
        entry("minecraft:stripped_jungle_log",        200_000.0),
        entry("minecraft:stripped_acacia_log",         70_000.0),
        entry("minecraft:stripped_dark_oak_log",      100_000.0),
        entry("minecraft:stripped_oak_wood",        5_000_000.0),
        entry("minecraft:stripped_birch_wood",      3_000_000.0),
        entry("minecraft:stripped_spruce_wood",       900_000.0),
        entry("minecraft:stripped_jungle_wood",       950_000.0),
        entry("minecraft:stripped_acacia_wood",       300_000.0),
        entry("minecraft:stripped_dark_oak_wood",     200_000.0),

        // ── Nether wood sets ─────────────────────────────────────────────────
        entry("minecraft:crimson_stem",                 8_000.0),
        entry("minecraft:warped_stem",                  8_000.0),
        entry("minecraft:stripped_crimson_stem",       80_000.0),
        entry("minecraft:stripped_warped_stem",        80_000.0),
        entry("minecraft:crimson_hyphae",              30_000.0),
        entry("minecraft:warped_hyphae",               30_000.0),
        entry("minecraft:stripped_crimson_hyphae",    300_000.0),
        entry("minecraft:stripped_warped_hyphae",     300_000.0),
        entry("minecraft:crimson_planks",              18_000.0),
        entry("minecraft:warped_planks",               18_000.0),
        entry("minecraft:crimson_door",               100_000.0),
        entry("minecraft:warped_door",                100_000.0),
        entry("minecraft:crimson_fence_gate",          75_000.0),
        entry("minecraft:warped_fence_gate",           75_000.0),

        // ── Chiseled / Carved specialties ────────────────────────────────────
        entry("minecraft:chiseled_stone_bricks",           10.0),
        entry("minecraft:chiseled_sandstone",              18.0),
        entry("minecraft:chiseled_red_sandstone",          20.0),
        entry("minecraft:chiseled_quartz_block",          100.0),
        entry("minecraft:chiseled_nether_bricks",          12.0),
        entry("minecraft:chiseled_polished_blackstone",    22.0),
        entry("minecraft:chiseled_bookshelf",             350.0),  // 1.20

        // ── Decorated pots / Suspicious blocks (1.20) ───────────────────────
        entry("minecraft:decorated_pot",                  100.0),
        entry("minecraft:suspicious_sand",                 25.0),
        entry("minecraft:suspicious_gravel",               25.0),
        entry("minecraft:sniffer_egg",               10_000.0),

        // ── Trial Chamber / 1.21 combat blocks ──────────────────────────────
        entry("minecraft:trial_spawner",             50_000.0),
        entry("minecraft:vault",                     30_000.0),
        entry("minecraft:heavy_core",                25_000.0),
        entry("minecraft:ominous_trial_key",         15_000.0),
        entry("minecraft:trial_key",                  5_000.0),
        entry("minecraft:wind_charge",                   30.0),
        entry("minecraft:breeze_rod",                 3_000.0),
        entry("minecraft:mace",                       8_000.0),
        entry("minecraft:ominous_bottle",               500.0),

        // ── Copper equipment (1.21.2) ─────────────────────────────────────────
        entry("minecraft:copper_sword",                 1_000.0),
        entry("minecraft:copper_axe",                   1_500.0),
        entry("minecraft:copper_pickaxe",               1_500.0),
        entry("minecraft:copper_shovel",                  750.0),
        entry("minecraft:copper_hoe",                   1_000.0),
        entry("minecraft:copper_helmet",                2_500.0),
        entry("minecraft:copper_chestplate",            4_000.0),
        entry("minecraft:copper_leggings",              3_500.0),
        entry("minecraft:copper_boots",                 2_000.0),
        entry("minecraft:copper_horse_armor",           4_000.0),

        // ── Bundle (1.21.2) ───────────────────────────────────────────────────
        entry("minecraft:bundle",                        800.0),
        entry("minecraft:white_bundle",                  800.0),
        entry("minecraft:orange_bundle",                 800.0),
        entry("minecraft:magenta_bundle",                800.0),
        entry("minecraft:light_blue_bundle",             800.0),
        entry("minecraft:yellow_bundle",                 800.0),
        entry("minecraft:lime_bundle",                   800.0),
        entry("minecraft:pink_bundle",                   800.0),
        entry("minecraft:gray_bundle",                   800.0),
        entry("minecraft:light_gray_bundle",             800.0),
        entry("minecraft:cyan_bundle",                   800.0),
        entry("minecraft:purple_bundle",                 800.0),
        entry("minecraft:blue_bundle",                   800.0),
        entry("minecraft:brown_bundle",                  800.0),
        entry("minecraft:green_bundle",                  800.0),
        entry("minecraft:red_bundle",                    800.0),
        entry("minecraft:black_bundle",                  800.0),

        // ── 26.1 Tiny Takeover additions ─────────────────────────────────────
        entry("minecraft:golden_dandelion",           12_000.0),  // 26.1

        // ── Rare / boss drops ─────────────────────────────────────────────────
        entry("minecraft:nether_star",                  8_000.0),
        entry("minecraft:dragon_egg",                  25_000.0),
        entry("minecraft:elytra",                      12_000.0),
        entry("minecraft:totem_of_undying",             3_000.0),
        entry("minecraft:heart_of_the_sea",             1_800.0),
        entry("minecraft:nautilus_shell",                 150.0),
        entry("minecraft:trident",                      2_200.0),
        entry("minecraft:saddle",                         350.0),
        entry("minecraft:name_tag",                       250.0),
        entry("minecraft:shulker_shell",                  700.0),
        entry("minecraft:experience_bottle",               65.0),
        entry("minecraft:golden_apple",                   850.0),
        entry("minecraft:enchanted_golden_apple",       9_500.0),
        entry("minecraft:end_crystal",                  2_500.0),
        entry("minecraft:disc_fragment_5",                300.0),

        // ── Mob drops / materials ────────────────────────────────────────────
        entry("minecraft:ender_pearl",                    813.0),
        entry("minecraft:eye_of_ender",                   160.0),
        entry("minecraft:blaze_rod",                       80.0),
        entry("minecraft:blaze_powder",                   781.0),
        entry("minecraft:ghast_tear",                     220.0),
        entry("minecraft:bone",                             4.0),
        entry("minecraft:string",                           4.0),
        entry("minecraft:spider_eye",                       7.0),
        entry("minecraft:gunpowder",                       16.0),
        entry("minecraft:rotten_flesh",                     2.0),
        entry("minecraft:slime_ball",                      28.0),
        entry("minecraft:magma_cream",                     50.0),
        entry("minecraft:phantom_membrane",                95.0),
        entry("minecraft:prismarine_shard",                35.0),
        entry("minecraft:prismarine_crystals",             45.0),
        entry("minecraft:scute",                          180.0),
        entry("minecraft:armadillo_scute",                 80.0),
        entry("minecraft:leather",                          8.0),
        entry("minecraft:feather",                          3.0),
        entry("minecraft:egg",                              2.0),
        entry("minecraft:honeycomb",                       12.0),
        entry("minecraft:honey_bottle",                    16.0),
        entry("minecraft:rabbit_hide",                      5.0),
        entry("minecraft:rabbit_foot",                     80.0),
        entry("minecraft:dragon_breath",                  800.0),
        entry("minecraft:wither_rose",                    600.0),
        entry("minecraft:wolf_armor",                   1_200.0),

        // ── Foods ────────────────────────────────────────────────────────────
        entry("minecraft:apple",                            4.0),
        entry("minecraft:bread",                            7.0),
        entry("minecraft:beef",                             8.0),
        entry("minecraft:cooked_beef",                     14.0),
        entry("minecraft:porkchop",                         8.0),
        entry("minecraft:cooked_porkchop",                 14.0),
        entry("minecraft:mutton",                           7.0),
        entry("minecraft:cooked_mutton",                   12.0),
        entry("minecraft:chicken",                        781.0),
        entry("minecraft:cooked_chicken",                  11.0),
        entry("minecraft:rabbit",                           7.0),
        entry("minecraft:cooked_rabbit",                   12.0),
        entry("minecraft:rabbit_stew",                     30.0),
        entry("minecraft:cod",                              5.0),
        entry("minecraft:cooked_cod",                       9.0),
        entry("minecraft:salmon",                           6.0),
        entry("minecraft:cooked_salmon",                   10.0),
        entry("minecraft:tropical_fish",                   25.0),
        entry("minecraft:pufferfish",                      20.0),
        entry("minecraft:potato",                           3.0),
        entry("minecraft:baked_potato",                   469.0),
        entry("minecraft:carrot",                           3.0),
        entry("minecraft:golden_carrot",                  800.0),
        entry("minecraft:wheat",                            3.0),
        entry("minecraft:sugar_cane",                       3.0),
        entry("minecraft:sugar",                            2.0),
        entry("minecraft:melon_slice",                      2.0),
        entry("minecraft:pumpkin",                          9.0),
        entry("minecraft:cactus",                           2.5),
        entry("minecraft:kelp",                             1.0),
        entry("minecraft:dried_kelp",                       2.0),
        entry("minecraft:glow_berries",                     5.0),
        entry("minecraft:sweet_berries",                    4.0),
        entry("minecraft:chorus_fruit",                    20.0),
        entry("minecraft:popped_chorus_fruit",             15.0),
        entry("minecraft:beetroot",                         4.0),
        entry("minecraft:beetroot_soup",                   15.0),
        entry("minecraft:mushroom_stew",                   25.0),
        entry("minecraft:suspicious_stew",                 35.0),
        entry("minecraft:honey_bottle",                    16.0),

        // ── Farming & crop materials ─────────────────────────────────────────
        entry("minecraft:wheat_seeds",                    453.0),
        entry("minecraft:pumpkin_seeds",                  313.0),
        entry("minecraft:melon_seeds",                    250.0),
        entry("minecraft:beetroot_seeds",                 469.0),
        entry("minecraft:cocoa_beans",                    458.0),
        entry("minecraft:nether_wart",                     18.0),
        entry("minecraft:bone_meal",                      781.0),
        entry("minecraft:clay_ball",                      357.0),

        // ── Misc ─────────────────────────────────────────────────────────────
        entry("minecraft:obsidian",                        22.0),
        entry("minecraft:crying_obsidian",                 45.0),
        entry("minecraft:end_stone",                      313.0),
        entry("minecraft:netherrack",                       0.5),
        entry("minecraft:basalt",                           1.2),
        entry("minecraft:blackstone",                       1.6),
        entry("minecraft:glowstone_dust",                  12.0),
        entry("minecraft:glowstone",                       48.0),
        entry("minecraft:sea_lantern",                    120.0),
        entry("minecraft:spawner",                     15_000.0),
        entry("minecraft:beacon",                       9_500.0),
        entry("minecraft:bowl",                           313.0),
        entry("minecraft:cobblestone",                    364.0),
        entry("minecraft:red_mushroom",                   435.0),
        entry("minecraft:packed_ice",                     625.0),
        entry("minecraft:chest",                          781.0),
        entry("minecraft:light_blue_shulker_box",         781.0),
        entry("minecraft:polished_granite",               781.0),
        entry("minecraft:sand",                           781.0),
        entry("minecraft:stone",                          781.0),
        entry("minecraft:torch",                          781.0),
        entry("minecraft:glass",                          813.0)
    );

    @SafeVarargs
    private static Map<String, Double> buildOverrides(Map.Entry<String, Double>... entries) {
        Map<String, Double> map = new LinkedHashMap<>();
        for (Map.Entry<String, Double> entry : entries) {
            map.put(entry.getKey(), entry.getValue());
        }
        return Map.copyOf(map);
    }

    // -----------------------------------------------------------------------
    // Instance fields
    // -----------------------------------------------------------------------

    private final Path file;
    private final Path legacyFile;
    private final Map<String, Double> prices = new TreeMap<>();

    // -----------------------------------------------------------------------
    // Constructors
    // -----------------------------------------------------------------------

    public PriceStore(Path file) {
        this(file, null);
    }

    public PriceStore(Path file, Path legacyFile) {
        this.file = file;
        this.legacyFile = legacyFile;
        reload();
    }

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /** Sell price of an item in the current economy. Returns 0 for AIR. */
    public double price(Item item) {
        if (item == Items.AIR) return 0.0;
        String id = InventoryUtil.itemId(item);
        return prices.getOrDefault(id, fallbackPrice(id));
    }

    /** Formatted sell price string. */
    public String formatPrice(EconomyStore economy, Item item) {
        return economy.format(price(item));
    }

    /** Number of items currently stored in the price map. */
    public int size() {
        return prices.size();
    }

    /** Number of non-AIR items registered in Minecraft's item registry. */
    public int scannedItemCount() {
        return (int) BuiltInRegistries.ITEM.keySet().stream()
                .filter(id -> BuiltInRegistries.ITEM.getValue(id) != Items.AIR)
                .count();
    }

    /** File path of the current prices file. */
    public String path() {
        return file.toString();
    }

    /** All price entries as a list (sorted alphabetically by item ID). */
    public List<Map.Entry<String, Double>> entries() {
        return new ArrayList<>(prices.entrySet());
    }

    /**
     * Case-insensitive substring search across item IDs.
     * Results are sorted: exact-match prefix first, then alphabetically.
     */
    public List<Map.Entry<String, Double>> search(String query) {
        String needle = query.toLowerCase(Locale.ROOT);
        List<Map.Entry<String, Double>> matches = new ArrayList<>();
        for (Map.Entry<String, Double> e : prices.entrySet()) {
            if (e.getKey().toLowerCase(Locale.ROOT).contains(needle)) {
                matches.add(e);
            }
        }
        // Prefer entries whose path starts with the needle
        matches.sort(Comparator
            .<Map.Entry<String, Double>, Boolean>comparing(e -> !e.getKey().contains(":" + needle))
            .thenComparing(Map.Entry::getKey));
        return matches;
    }

    /**
     * Returns the top-N most expensive items.
     * Useful for generating /prices top in-game commands.
     */
    public List<Map.Entry<String, Double>> topN(int n) {
        return prices.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(n)
                .toList();
    }

    /** Set the price of an item and persist. Minimum price: 0.01. */
    public void set(Item item, double price) {
        if (item == Items.AIR) return;
        prices.put(InventoryUtil.itemId(item), roundMoney(Math.max(0.01, price)));
        save();
    }

    /** Reload prices from disk, re-scan all registered items, and save. */
    public void reload() {
        prices.clear();
        migrateLegacyFile();
        loadExisting();
        addMissingDefaults();
        applyMarketPrices();
        save();
        LOG.info("[PriceStore] Loaded " + prices.size() + " item prices (MC 26.1.2 coverage).");
    }

    /**
     * Scan the registry for any newly registered items not yet priced.
     * @return number of new items added
     */
    public int scanAndSave() {
        int before = prices.size();
        addMissingDefaults();
        applyMarketPrices();
        save();
        return prices.size() - before;
    }

    /** Default (un-overridden) price for an item. */
    public double defaultPriceFor(Item item) {
        if (item == Items.AIR) return 0.0;
        return defaultPrice(BuiltInRegistries.ITEM.getKey(item));
    }

    /** Reset a single item to its default price and persist. */
    public void reset(Item item) {
        if (item == Items.AIR) return;
        prices.put(InventoryUtil.itemId(item), defaultPriceFor(item));
        save();
    }

    /**
     * Look up a price directly by item-ID string (e.g. "minecraft:diamond").
     * Returns empty if the ID is unknown or not parseable.
     */
    public Optional<Double> priceById(String itemId) {
        if (itemId == null) return Optional.empty();
        Double direct = prices.get(itemId);
        if (direct != null) return Optional.of(direct);
        Identifier id = Identifier.tryParse(itemId);
        if (id == null) return Optional.empty();
        return Optional.of(defaultPrice(id));
    }

    // -----------------------------------------------------------------------
    // Private – file I/O
    // -----------------------------------------------------------------------

    private void migrateLegacyFile() {
        if (legacyFile == null || Files.exists(file) || !Files.exists(legacyFile)) return;
        try {
            Files.createDirectories(file.getParent());
            Files.copy(legacyFile, file);
        } catch (IOException e) {
            LOG.warning("[PriceStore] Legacy migration failed: " + e.getMessage());
        }
    }

    private void loadExisting() {
        if (!Files.exists(file)) return;
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                int split = trimmed.indexOf('=');
                if (split <= 0) continue;
                String itemId = trimmed.substring(0, split).trim();
                String value  = trimmed.substring(split + 1).trim();
                try {
                    double price = Double.parseDouble(value);
                    if (price > 0.0 && InventoryUtil.parseItem(itemId) != null) {
                        prices.put(itemId, roundMoney(price));
                    }
                } catch (NumberFormatException ignored) { }
            }
        } catch (IOException e) {
            LOG.warning("[PriceStore] Failed to load prices file: " + e.getMessage());
        }
    }

    private void addMissingDefaults() {
        BuiltInRegistries.ITEM.keySet().stream()
                .sorted(Comparator.comparing(Identifier::toString))
                .forEach(id -> {
                    Item item = BuiltInRegistries.ITEM.getValue(id);
                    if (item != Items.AIR) {
                        prices.putIfAbsent(id.toString(), defaultPrice(id));
                    }
                });
    }

    private void applyMarketPrices() {
        AuctionPriceRules.rules().forEach((itemId, rule) -> {
            Item item = InventoryUtil.parseItem(itemId);
            if (item != null) {
                prices.put(itemId, roundMoney(rule.sellUnitPrice(item)));
            }
        });
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(file)) {
                writer.write("# DonutSMP / SugarySMP item sell prices");
                writer.newLine();
                writer.write("# Generated by PriceStore – Minecraft Java Edition 26.1.2 coverage");
                writer.newLine();
                writer.write("# OPs: /prices set <item> <price>  |  /prices sethand <price>  |  /prices reset <item>");
                writer.newLine();
                writer.write("# Edit values here, then run /prices reload or restart the server.");
                writer.newLine();
                writer.write("# Every registered item has a price so /sell hand and /sell all always work.");
                writer.newLine();
                writer.newLine();
                for (Map.Entry<String, Double> entry : new LinkedHashMap<>(prices).entrySet()) {
                    writer.write(entry.getKey());
                    writer.write('=');
                    writer.write(formatRaw(entry.getValue()));
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            LOG.severe("[PriceStore] Failed to save prices file: " + e.getMessage());
        }
    }

    // -----------------------------------------------------------------------
    // Private – price resolution
    // -----------------------------------------------------------------------

    private static double defaultPrice(Identifier id) {
        // 1. Live market rule
        AuctionPriceRules.Rule marketRule = AuctionPriceRules.forItemId(id.toString());
        if (marketRule != null) return roundMoney(marketRule.sellUnitPrice(BuiltInRegistries.ITEM.getValue(id)));

        // 2. Hand-tuned override
        Double override = OVERRIDES.get(id.toString());
        if (override != null) return override;

        // 3. Heuristic
        return roundMoney(heuristicPrice(id.getPath()));
    }

    private static double fallbackPrice(String itemId) {
        Identifier id = Identifier.tryParse(itemId);
        return id == null ? 1.0 : defaultPrice(id);
    }

    // -----------------------------------------------------------------------
    // Heuristic pricing  (pattern-matched, lowest priority)
    // -----------------------------------------------------------------------

    private static double heuristicPrice(String path) {

        // ── Smithing templates ───────────────────────────────────────────────
        if (path.endsWith("_netherite_upgrade_smithing_template")) return 1_800.0;
        if (path.endsWith("_smithing_template"))                   return   450.0;

        // ── Banner patterns / Sherds / Music discs ───────────────────────────
        if (path.endsWith("_banner_pattern")) return 180.0;
        if (path.endsWith("_sherd"))          return 120.0;
        if (path.endsWith("_music_disc") || path.startsWith("music_disc_")) return 650.0;

        // ── Spawn eggs ───────────────────────────────────────────────────────
        if (path.contains("spawn_egg")) return 1_000.0;

        // ── Armor trims ──────────────────────────────────────────────────────
        if (path.endsWith("_armor_trim_smithing_template")) return 650.0;

        // ── Block-family dispatcher ──────────────────────────────────────────
        if (path.endsWith("_block"))          return blockPrice(path);

        // ── Material-based tools & armour ────────────────────────────────────
        if (path.contains("diamond"))   return equipmentOrMaterial(path, 275.0);
        if (path.contains("netherite")) return equipmentOrMaterial(path, 1_500.0);
        if (path.contains("emerald"))   return 250.0;
        if (path.contains("golden") || path.contains("gold")) return equipmentOrMaterial(path, 100.0);
        if (path.contains("iron"))   return equipmentOrMaterial(path, 35.0);
        if (path.contains("copper")) return equipmentOrMaterial(path, 12.0);
        if (path.contains("stone"))  return equipmentOrMaterial(path, 4.0);
        if (path.contains("wooden") || path.contains("wood")) return equipmentOrMaterial(path, 2.0);

        // ── Ores ─────────────────────────────────────────────────────────────
        if (path.endsWith("_ore")) {
            double base = orePrice(path);
            return path.startsWith("deepslate_") ? roundMoney(base * 1.25) : base;
        }

        // ── Wood / plant family ──────────────────────────────────────────────
        if (path.endsWith("_log") || path.endsWith("_stem") ||
            path.endsWith("_wood") || path.endsWith("_hyphae"))         return 2.5;
        if (path.endsWith("_planks"))                                    return 1.0;
        if (path.endsWith("_sapling") || path.endsWith("_propagule"))   return 5.0;
        if (path.endsWith("_leaves"))                                    return 0.25;
        if (path.endsWith("_door"))                                      return 6.0;
        if (path.endsWith("_trapdoor"))                                  return 4.0;
        if (path.endsWith("_fence_gate"))                                return 5.0;
        if (path.endsWith("_fence"))                                     return 2.0;
        if (path.endsWith("_stairs"))                                    return 1.5;
        if (path.endsWith("_slab"))                                      return 0.75;
        if (path.endsWith("_button"))                                    return 0.5;
        if (path.endsWith("_pressure_plate"))                            return 1.5;
        if (path.endsWith("_sign") || path.endsWith("_hanging_sign"))   return 4.0;
        if (path.endsWith("_boat") || path.endsWith("_chest_boat") ||
            path.endsWith("_raft") || path.endsWith("_chest_raft"))     return 12.0;
        if (path.endsWith("_shelf"))                                     return 25.0;

        // ── Concrete / terracotta / glass / textile ──────────────────────────
        if (path.contains("glazed_terracotta"))                return  5.0;
        if (path.contains("terracotta") || path.contains("concrete")) return 3.0;
        if (path.contains("wool") || path.contains("carpet"))  return  2.5;
        if (path.contains("glass"))                             return  3.5;
        if (path.contains("candle"))                            return  7.0;
        if (path.contains("coral"))                             return 25.0;
        if (path.contains("banner"))                            return 12.0;
        if (path.contains("bed"))                               return 18.0;
        if (path.contains("dye"))                               return  4.0;

        // ── Froglight ────────────────────────────────────────────────────────
        if (path.endsWith("froglight"))  return 250.0;

        // ── Sculk family ─────────────────────────────────────────────────────
        if (path.startsWith("sculk"))    return 20.0;

        // ── Mud / deepslate / tuff ────────────────────────────────────────────
        if (path.contains("mud"))        return  2.0;
        if (path.contains("deepslate"))  return  2.0;
        if (path.contains("tuff"))       return  1.5;

        // ── Potions & arrows ─────────────────────────────────────────────────
        if (path.contains("lingering_potion")) return 140.0;
        if (path.contains("splash_potion"))    return  95.0;
        if (path.contains("potion"))           return  75.0;
        if (path.contains("arrow"))            return path.contains("tipped") ? 8.0 : 2.0;

        // ── Ranged / shield / book ────────────────────────────────────────────
        if (path.contains("bow") || path.contains("crossbow")) return 45.0;
        if (path.contains("shield"))                           return 60.0;
        if (path.contains("book")) return path.contains("enchanted") ? 250.0 : 12.0;

        // ── Tools & armour (catch-all) ────────────────────────────────────────
        if (path.endsWith("_sword"))     return equipmentOrMaterial(path, 25.0) * 2.5;
        if (path.endsWith("_axe"))       return equipmentOrMaterial(path, 25.0) * 3.0;
        if (path.endsWith("_pickaxe"))   return equipmentOrMaterial(path, 25.0) * 3.0;
        if (path.endsWith("_shovel"))    return equipmentOrMaterial(path, 25.0);
        if (path.endsWith("_hoe"))       return equipmentOrMaterial(path, 25.0) * 2.0;
        if (path.endsWith("_helmet"))    return equipmentOrMaterial(path, 25.0) * 5.0;
        if (path.endsWith("_chestplate"))return equipmentOrMaterial(path, 25.0) * 8.0;
        if (path.endsWith("_leggings"))  return equipmentOrMaterial(path, 25.0) * 7.0;
        if (path.endsWith("_boots"))     return equipmentOrMaterial(path, 25.0) * 4.0;
        if (path.contains("horse_armor"))return equipmentOrMaterial(path, 35.0) * 8.0;

        // ── Crops / seeds / food ──────────────────────────────────────────────
        if (path.contains("seed") || path.contains("beetroot") || path.contains("wheat")) return 3.0;
        if (path.contains("stew") || path.contains("soup"))                               return 10.0;
        if (path.contains("cookie") || path.contains("cake") || path.contains("pie"))     return 18.0;
        if (path.contains("meat") || path.contains("beef") ||
            path.contains("pork") || path.contains("chicken"))                            return  8.0;
        if (path.contains("fish") || path.contains("cod") || path.contains("salmon"))     return  6.0;

        // ── Redstone / mechanical ─────────────────────────────────────────────
        if (path.contains("torch") || path.contains("lantern"))             return  4.0;
        if (path.contains("rail"))                                           return  8.0;
        if (path.contains("minecart"))                                       return 80.0;
        if (path.contains("redstone"))                                       return 10.0;
        if (path.contains("piston") || path.contains("observer") ||
            path.contains("dispenser") || path.contains("dropper") ||
            path.contains("hopper"))                                         return 55.0;
        if (path.contains("comparator") || path.contains("repeater"))       return 30.0;

        // ── Stone family ──────────────────────────────────────────────────────
        if (path.contains("cobblestone") || path.contains("granite") ||
            path.contains("diorite") || path.contains("andesite"))          return  1.0;
        if (path.contains("sand") || path.contains("gravel") ||
            path.contains("dirt") || path.contains("mud") ||
            path.contains("clay"))                                           return  1.0;
        if (path.contains("brick") || path.contains("tile"))                return  4.0;
        if (path.contains("ice"))                                            return  8.0;

        // ── Absolute fallback ─────────────────────────────────────────────────
        return 5.0;
    }

    private static double blockPrice(String path) {
        if (path.contains("netherite")) return 13_500.0;
        if (path.contains("diamond"))   return  2_475.0;
        if (path.contains("emerald"))   return  2_250.0;
        if (path.contains("gold"))      return    900.0;
        if (path.contains("iron"))      return    315.0;
        if (path.contains("copper"))    return     90.0;
        if (path.contains("coal"))      return     72.0;
        if (path.contains("lapis"))     return    180.0;
        if (path.contains("redstone"))  return     90.0;
        if (path.contains("quartz"))    return     80.0;
        if (path.contains("amethyst"))  return     90.0;
        if (path.contains("resin"))     return     45.0;  // 1.21.4
        if (path.contains("slime"))     return    252.0;
        if (path.contains("honey"))     return     64.0;
        if (path.contains("hay"))       return     27.0;
        if (path.contains("bone"))      return     36.0;
        return 4.0;
    }

    private static double orePrice(String path) {
        if (path.contains("diamond"))  return 325.0;
        if (path.contains("emerald"))  return 300.0;
        if (path.contains("gold"))     return  95.0;
        if (path.contains("iron"))     return  35.0;
        if (path.contains("copper"))   return  15.0;
        if (path.contains("coal"))     return  12.0;
        if (path.contains("lapis"))    return  45.0;
        if (path.contains("redstone")) return  30.0;
        if (path.contains("quartz"))   return  30.0;
        return 20.0;
    }

    private static double equipmentOrMaterial(String path, double mat) {
        if (path.endsWith("_sword"))      return mat * 2.5;
        if (path.endsWith("_axe") || path.endsWith("_pickaxe")) return mat * 3.0;
        if (path.endsWith("_shovel"))     return mat;
        if (path.endsWith("_hoe"))        return mat * 2.0;
        if (path.endsWith("_helmet"))     return mat * 5.0;
        if (path.endsWith("_chestplate")) return mat * 8.0;
        if (path.endsWith("_leggings"))   return mat * 7.0;
        if (path.endsWith("_boots"))      return mat * 4.0;
        if (path.contains("horse_armor")) return mat * 8.0;
        return mat;
    }

    // -----------------------------------------------------------------------
    // Utilities
    // -----------------------------------------------------------------------

    private static double roundMoney(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static String formatRaw(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
