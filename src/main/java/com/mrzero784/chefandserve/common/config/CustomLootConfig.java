package com.mrzero784.chefandserve.common.config;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.*;

/**
 * Custom loot drop configuration for Chef and Serve.
 * When enabled, replaces default dynamic loot drops with user-defined 5-tier loot lists.
 */
public class CustomLootConfig {
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;

    // Tier 1
    public static final ModConfigSpec.ConfigValue<List<? extends String>> TIER_1_ITEMS;
    public static final ModConfigSpec.IntValue TIER_1_ROLLS;

    // Tier 2
    public static final ModConfigSpec.ConfigValue<List<? extends String>> TIER_2_ITEMS;
    public static final ModConfigSpec.IntValue TIER_2_ROLLS;

    // Tier 3
    public static final ModConfigSpec.ConfigValue<List<? extends String>> TIER_3_ITEMS;
    public static final ModConfigSpec.IntValue TIER_3_ROLLS;

    // Tier 4
    public static final ModConfigSpec.ConfigValue<List<? extends String>> TIER_4_ITEMS;
    public static final ModConfigSpec.IntValue TIER_4_ROLLS;

    // Tier 5
    public static final ModConfigSpec.ConfigValue<List<? extends String>> TIER_5_ITEMS;
    public static final ModConfigSpec.IntValue TIER_5_ROLLS;

    static {
        BUILDER.comment("Chef and Serve Custom Loot Configuration",
                "When enabled is set to true, customers will drop items defined in this file across 5 Tiers.",
                "Format for items: 'modid:item_name[:count or min-max][:weight]'",
                "Examples:",
                "  'minecraft:emerald'              -> drops 1 emerald with weight 10",
                "  'minecraft:coal:2-5'             -> drops 2 to 5 coal with weight 10",
                "  'minecraft:diamond:1-2:30'       -> drops 1 to 2 diamonds with weight 30",
                "  'minecraft:iron_ingot:3:50'      -> drops 3 iron ingots with weight 50"
        );

        BUILDER.push("general");
        ENABLED = BUILDER
                .comment("Enable custom loot drops from this config file.",
                        "If true: customer service rewards will strictly use the 5 tier loot lists below.",
                        "If false: default dynamic scanner and loot tables are used.")
                .define("enabled", false);
        BUILDER.pop();

        // Tier 1
        BUILDER.push("tier_1");
        TIER_1_ITEMS = BUILDER
                .comment("List of custom loot items for Tier 1 customers (1★ Eatery)")
                .defineList("items", List.of(
                        "minecraft:emerald:1-2:40",
                        "minecraft:coal:2-5:30",
                        "minecraft:copper_ingot:2-4:25",
                        "minecraft:iron_ingot:1:15",
                        "minecraft:bread:1:10"
                ), obj -> obj instanceof String);
        TIER_1_ROLLS = BUILDER
                .comment("Number of item rolls rewarded to player upon serving Tier 1 customers")
                .defineInRange("rolls", 1, 1, 16);
        BUILDER.pop();

        // Tier 2
        BUILDER.push("tier_2");
        TIER_2_ITEMS = BUILDER
                .comment("List of custom loot items for Tier 2 customers (2★ Bistro)")
                .defineList("items", List.of(
                        "minecraft:emerald:2-4:35",
                        "minecraft:iron_ingot:2-3:30",
                        "minecraft:copper_ingot:3-6:20",
                        "minecraft:redstone:3-6:15"
                ), obj -> obj instanceof String);
        TIER_2_ROLLS = BUILDER
                .comment("Number of item rolls rewarded to player upon serving Tier 2 customers")
                .defineInRange("rolls", 1, 1, 16);
        BUILDER.pop();

        // Tier 3
        BUILDER.push("tier_3");
        TIER_3_ITEMS = BUILDER
                .comment("List of custom loot items for Tier 3 customers (3★ Fine Dining)")
                .defineList("items", List.of(
                        "minecraft:emerald:4-8:30",
                        "minecraft:iron_ingot:3-5:20",
                        "minecraft:lapis_lazuli:4-8:18",
                        "minecraft:diamond:1-2:14",
                        "minecraft:ender_eye:1-2:12",
                        "minecraft:ghast_tear:1:10"
                ), obj -> obj instanceof String);
        TIER_3_ROLLS = BUILDER
                .comment("Number of item rolls rewarded to player upon serving Tier 3 customers")
                .defineInRange("rolls", 2, 1, 16);
        BUILDER.pop();

        // Tier 4
        BUILDER.push("tier_4");
        TIER_4_ITEMS = BUILDER
                .comment("List of custom loot items for Tier 4 customers (4★ Gourmet Grand)")
                .defineList("items", List.of(
                        "minecraft:emerald:8-14:35",
                        "minecraft:gold_ingot:2-5:25",
                        "minecraft:diamond:1-2:25",
                        "minecraft:experience_bottle:2-4:20",
                        "minecraft:obsidian:2-4:10"
                ), obj -> obj instanceof String);
        TIER_4_ROLLS = BUILDER
                .comment("Number of item rolls rewarded to player upon serving Tier 4 customers")
                .defineInRange("rolls", 2, 1, 16);
        BUILDER.pop();

        // Tier 5
        BUILDER.push("tier_5");
        TIER_5_ITEMS = BUILDER
                .comment("List of custom loot items for Tier 5 customers (5★ Michelin VIP)")
                .defineList("items", List.of(
                        "minecraft:emerald:16-32:40",
                        "minecraft:netherite_scrap:1:25",
                        "minecraft:diamond:2-4:25",
                        "minecraft:ghast_tear:1-2:15",
                        "minecraft:blaze_rod:2-4:15",
                        "minecraft:totem_of_undying:1:10"
                ), obj -> obj instanceof String);
        TIER_5_ROLLS = BUILDER
                .comment("Number of item rolls rewarded to player upon serving Tier 5 customers")
                .defineInRange("rolls", 3, 1, 16);
        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    public static boolean isCustomLootEnabled() {
        try {
            return ENABLED.get();
        } catch (Exception ignored) {
            return false;
        }
    }

    public record CustomLootEntry(ResourceLocation itemId, int minCount, int maxCount, int weight) {
        public ItemStack roll(RandomSource random) {
            Item item = BuiltInRegistries.ITEM.get(itemId);
            if (item == Items.AIR) return ItemStack.EMPTY;
            int count = minCount;
            if (maxCount > minCount) {
                count += random.nextInt(maxCount - minCount + 1);
            }
            return new ItemStack(item, Math.max(1, count));
        }
    }

    public static CustomLootEntry parseEntry(String entryStr) {
        if (entryStr == null || entryStr.isBlank()) return null;
        String[] parts = entryStr.trim().split(":");
        if (parts.length < 2) return null;

        ResourceLocation id = ResourceLocation.tryParse(parts[0].trim() + ":" + parts[1].trim());
        if (id == null) return null;

        int min = 1;
        int max = 1;
        int weight = 10;

        if (parts.length >= 3) {
            String countPart = parts[2].trim();
            if (countPart.contains("-")) {
                String[] range = countPart.split("-");
                try {
                    min = Math.max(1, Integer.parseInt(range[0].trim()));
                    max = Math.max(min, Integer.parseInt(range[1].trim()));
                } catch (NumberFormatException ignored) {}
            } else {
                try {
                    min = Math.max(1, Integer.parseInt(countPart));
                    max = min;
                } catch (NumberFormatException ignored) {}
            }
        }

        if (parts.length >= 4) {
            try {
                weight = Math.max(1, Integer.parseInt(parts[3].trim()));
            } catch (NumberFormatException ignored) {}
        }

        return new CustomLootEntry(id, min, max, weight);
    }

    public static List<CustomLootEntry> getEntriesForTier(int tier) {
        List<? extends String> rawList = switch (Math.clamp(tier, 1, 5)) {
            case 1 -> TIER_1_ITEMS.get();
            case 2 -> TIER_2_ITEMS.get();
            case 3 -> TIER_3_ITEMS.get();
            case 4 -> TIER_4_ITEMS.get();
            case 5 -> TIER_5_ITEMS.get();
            default -> Collections.emptyList();
        };

        if (rawList == null || rawList.isEmpty()) {
            return Collections.emptyList();
        }

        List<CustomLootEntry> parsed = new ArrayList<>();
        for (String raw : rawList) {
            CustomLootEntry entry = parseEntry(raw);
            if (entry != null) {
                parsed.add(entry);
            }
        }
        return parsed;
    }

    public static int getRollsForTier(int tier) {
        return switch (Math.clamp(tier, 1, 5)) {
            case 1 -> TIER_1_ROLLS.get();
            case 2 -> TIER_2_ROLLS.get();
            case 3 -> TIER_3_ROLLS.get();
            case 4 -> TIER_4_ROLLS.get();
            case 5 -> TIER_5_ROLLS.get();
            default -> 1;
        };
    }

    public static List<ItemStack> rollCustomLoot(int tier, int servedStars, RandomSource random) {
        int cTier = Math.clamp(tier, 1, 5);
        List<CustomLootEntry> entries = getEntriesForTier(cTier);
        if (entries.isEmpty()) {
            return Collections.emptyList();
        }

        int rolls = getRollsForTier(cTier);
        if (servedStars >= 4) {
            rolls++;
        }

        int totalWeight = 0;
        for (CustomLootEntry entry : entries) {
            totalWeight += entry.weight();
        }
        if (totalWeight <= 0) return Collections.emptyList();

        List<ItemStack> drops = new ArrayList<>();
        for (int r = 0; r < rolls; r++) {
            int target = random.nextInt(totalWeight);
            int current = 0;
            for (CustomLootEntry entry : entries) {
                current += entry.weight();
                if (target < current) {
                    ItemStack stack = entry.roll(random);
                    if (!stack.isEmpty()) {
                        if (servedStars >= 5 && stack.getMaxStackSize() > 1 && random.nextBoolean()) {
                            stack.grow(1);
                        }
                        drops.add(stack);
                    }
                    break;
                }
            }
        }

        return drops;
    }
}
