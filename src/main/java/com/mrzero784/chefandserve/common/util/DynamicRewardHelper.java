package com.mrzero784.chefandserve.common.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;

import java.util.*;

/**
 * Dynamic reward scanner that automatically indexes minerals, ingots, gems, and
 * materials
 * from Minecraft and ANY installed mod at runtime into 5 Reward Rarities:
 * COMMON, UNCOMMON, RARE, EPIC, and LEGENDARY.
 *
 * Rewards are rolled using customer tier percentage tables (Option A):
 * - Tier 1: Common 70%, Uncommon 20%, Rare 10%
 * - Tier 2: Common 60%, Uncommon 30%, Rare 10%
 * - Tier 3: Common 50%, Uncommon 30%, Rare 20%
 * - Tier 4: Common 20%, Uncommon 40%, Rare 30%, Epic 8%, Legendary 2%
 * - Tier 5: Common 10%, Uncommon 20%, Rare 35%, Epic 25%, Legendary 10%
 */
public class DynamicRewardHelper {

    public enum RewardRarity {
        COMMON,
        UNCOMMON,
        RARE,
        EPIC,
        LEGENDARY
    }

    private static final Map<RewardRarity, List<Item>> RARITY_MINERAL_CACHE = new EnumMap<>(RewardRarity.class);
    private static boolean initialized = false;

    public static synchronized void initializeIfNeeded() {
        if (initialized)
            return;

        for (RewardRarity r : RewardRarity.values()) {
            RARITY_MINERAL_CACHE.put(r, new ArrayList<>());
        }

        // Vanilla base fallback guarantees
        RARITY_MINERAL_CACHE.get(RewardRarity.COMMON).addAll(List.of(
                Items.COAL, Items.COPPER_INGOT, Items.RAW_COPPER, Items.IRON_INGOT, Items.RAW_IRON, Items.IRON_NUGGET,
                Items.FLINT));
        RARITY_MINERAL_CACHE.get(RewardRarity.UNCOMMON).addAll(List.of(
                Items.GOLD_INGOT, Items.RAW_GOLD, Items.REDSTONE, Items.GLOWSTONE_DUST));
        RARITY_MINERAL_CACHE.get(RewardRarity.RARE).addAll(List.of(
                Items.DIAMOND, Items.EMERALD, Items.LAPIS_LAZULI, Items.QUARTZ, Items.AMETHYST_SHARD,
                Items.PRISMARINE_SHARD, Items.ENDER_PEARL));
        RARITY_MINERAL_CACHE.get(RewardRarity.EPIC).addAll(List.of(
                Items.EXPERIENCE_BOTTLE, Items.OBSIDIAN, Items.GHAST_TEAR, Items.BLAZE_ROD, Items.ENDER_EYE));
        RARITY_MINERAL_CACHE.get(RewardRarity.LEGENDARY).addAll(List.of(
                Items.NETHERITE_SCRAP, Items.NETHERITE_INGOT, Items.ECHO_SHARD, Items.TOTEM_OF_UNDYING));

        // Scan all registered items across Minecraft and ALL installed mods!
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR)
                continue;
            // Skip food items
            if (item.components().has(DataComponents.FOOD))
                continue;
            // Skip equipment / tools / armor / weapons (items with durability)
            if (item.components().has(DataComponents.MAX_DAMAGE))
                continue;

            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            String path = id.getPath().toLowerCase();

            // Check if item is a candidate mineral, ingot, gem, or raw material
            if (!isMaterialCandidate(item, id, path)) {
                continue;
            }

            RewardRarity rarity = evaluateMaterialRarity(item, id, path);
            List<Item> pool = RARITY_MINERAL_CACHE.get(rarity);
            if (pool != null && !pool.contains(item)) {
                pool.add(item);
            }
        }

        initialized = true;
    }

    private static boolean isExcludedBlockOrJunk(ResourceLocation id, String path) {
        // Plain building stones / ground materials (never restaurant rewards)
        if (path.equals("basalt") || path.contains("smooth_basalt") || path.contains("polished_basalt")
                || path.equals("stone") || path.equals("smooth_stone") || path.contains("cobblestone")
                || path.equals("deepslate") || path.contains("cobbled_deepslate") || path.contains("polished_deepslate")
                || path.equals("tuff") || path.contains("polished_tuff") || path.contains("tuff_bricks")
                || path.equals("blackstone") || path.contains("polished_blackstone")
                || path.equals("andesite") || path.contains("polished_andesite")
                || path.equals("diorite") || path.contains("polished_diorite")
                || path.equals("granite") || path.contains("polished_granite")
                || path.equals("calcite") || path.equals("dripstone_block") || path.equals("pointed_dripstone")
                || path.equals("netherrack") || path.equals("end_stone") || path.contains("sandstone")
                || path.equals("bedrock") || path.equals("gravel") || path.equals("dirt")
                || path.contains("grass_block") || path.equals("sand") || path.equals("red_sand")
                || path.equals("clay") || path.contains("terracotta") || path.contains("concrete")) {
            return true;
        }

        // Structural construction blocks (slabs, stairs, walls, pillars, fences,
        // bricks, etc.)
        if (path.endsWith("_slab") || path.endsWith("_stairs") || path.endsWith("_wall")
                || path.endsWith("_fence") || path.endsWith("_fence_gate") || path.endsWith("_pillar")
                || path.endsWith("_bricks") || path.endsWith("_tiles") || path.endsWith("_planks")
                || path.endsWith("_door") || path.endsWith("_trapdoor") || path.endsWith("_button")
                || path.endsWith("_pressure_plate")) {
            return true;
        }

        return false;
    }

    private static boolean isCoreItem(String path) {
        return path.endsWith("_core") || path.startsWith("core_") || path.contains("_core_") || path.equals("core");
    }

    private static boolean isMaterialCandidate(Item item, ResourceLocation id, String path) {
        // Exclude all placeable blocks (stones, rocks, terrain, ore blocks) from restaurant loot, except Obsidian
        if (item instanceof BlockItem && item != Items.OBSIDIAN) {
            return false;
        }

        if (isExcludedBlockOrJunk(id, path)) {
            return false;
        }

        // Tag check for conventional mineral tags (excluding ore carrier/in-ground
        // stone tags)
        boolean hasMaterialTag = item.builtInRegistryHolder().tags().anyMatch(t -> {
            String tagStr = t.location().toString().toLowerCase();
            if (tagStr.contains("in_ground") || tagStr.contains("ores_in_ground") || tagStr.contains("stone")) {
                return false;
            }
            return tagStr.contains("ingot") || tagStr.contains("gem") || tagStr.contains("raw_materials")
                    || tagStr.contains("nugget") || tagStr.contains("dust") || tagStr.contains("crystal")
                    || tagStr.endsWith("/ores") || tagStr.equals("c:ores") || tagStr.equals("forge:ores");
        });
        if (hasMaterialTag)
            return true;

        // Path / Name heuristic for modded items
        return path.endsWith("_ingot") || path.endsWith("_gem") || path.endsWith("_crystal")
                || path.endsWith("_shard") || path.endsWith("_scrap") || path.startsWith("raw_")
                || path.endsWith("_nugget") || path.endsWith("_dust")
                || path.endsWith("_ore") || path.startsWith("ore_") || path.contains("_ore_")
                || path.contains("debris")
                || isCoreItem(path)
                || path.contains("apatite") || path.contains("bauxite") || path.contains("certus")
                || path.contains("desh") || path.contains("ostrum") || path.contains("calorite")
                || path.contains("draconi") || path.contains("allthemodium") || path.contains("vibranium")
                || path.contains("unobtainium") || path.contains("ignitium") || path.contains("mithril")
                || path.contains("fluorite") || path.contains("yellorite") || path.contains("evolution")
                || path.contains("osmium") || path.contains("uranium") || path.contains("cobalt")
                || path.contains("platinum");
    }

    private static boolean isGemItem(Item item, String path) {
        if (path.endsWith("_gem") || path.contains("gem/") || path.contains("gems/")
                || path.contains("gem_") || path.contains("_gem")
                || path.contains("diamond") || path.contains("ruby") || path.contains("sapphire")
                || path.contains("topaz") || path.contains("emerald") || path.contains("amethyst")
                || path.contains("quartz") || path.contains("certus") || path.contains("fluorite")
                || path.contains("lapis") || path.contains("opal") || path.contains("garnet")
                || path.contains("peridot") || path.contains("jade") || path.contains("alexandrite")
                || path.contains("spinel") || path.contains("zircon") || path.contains("tanzanite")
                || path.contains("malachite") || path.contains("agate") || path.contains("jasper")
                || path.contains("aquamarine")) {
            return true;
        }
        return item.builtInRegistryHolder().tags().anyMatch(t -> t.location().toString().toLowerCase().contains("gem"));
    }

    private static RewardRarity evaluateMaterialRarity(Item item, ResourceLocation id, String path) {
        Rarity vanillaRarity = item.components().getOrDefault(DataComponents.RARITY, Rarity.COMMON);

        // 1. LEGENDARY (God Materials & Boss Cores)
        if (path.contains("unobtainium") || path.contains("vibranium") || path.contains("allthemodium")
                || path.contains("draconi") || path.contains("void_core") || path.contains("volcano_core")
                || path.contains("ignis_core") || path.contains("ancient_core") || path.contains("monstrous_horn")
                || path.contains("burning_ashes") || path.contains("witherite")
                || path.contains("ignitium") || path.contains("calorite") || path.contains("netherite")
                || path.contains("terrasteel") || path.contains("refined_obsidian") || path.contains("stellar")
                || path.contains("singularity") || path.contains("awakened")) {
            return RewardRarity.LEGENDARY;
        }

        // 2. EPIC (Space minerals, machinery/magical cores, and high-end treasures)
        if (path.contains("desh") || path.contains("ostrum") || path.contains("iridium")
                || path.contains("arcane_debris") || isCoreItem(path)
                || vanillaRarity == Rarity.EPIC
                || path.contains("ghast_tear") || path.contains("blaze_rod") || path.contains("experience_bottle")
                || path.equals("obsidian")) {
            return RewardRarity.EPIC;
        }

        // 3. RARE (Gems, evolution stones, and rare minerals)
        if (isGemItem(item, path)
                || path.contains("diamond") || path.contains("emerald")
                || path.contains("uranium") || path.contains("yellorite") || path.contains("cobalt")
                || path.contains("fluorite") || path.contains("platinum") || path.contains("mithril")
                || path.contains("evolution")
                || (path.contains("stone")
                        && (path.contains("fire") || path.contains("water") || path.contains("thunder")
                                || path.contains("leaf") || path.contains("moon") || path.contains("sun")
                                || path.contains("dusk")
                                || path.contains("dawn") || path.contains("shiny") || path.contains("ice")))
                || path.contains("titanium") || path.contains("tungsten") || path.contains("palladium")
                || path.contains("lapis") || path.contains("prismarine") || path.contains("ender")
                || path.contains("amethyst") || path.contains("quartz") || path.contains("certus")
                || vanillaRarity == Rarity.RARE) {
            return RewardRarity.RARE;
        }

        // 4. UNCOMMON (Gold, advanced tech metals, and uncommon materials)
        if (path.contains("gold") || path.contains("electrum") || path.contains("rose_gold")
                || path.contains("yellow")
                || path.contains("osmium") || path.contains("lead") || path.contains("silver")
                || path.contains("nickel") || path.contains("redstone")
                || path.contains("steel") || path.contains("invar") || path.contains("constantan")
                || path.contains("bronze") || path.contains("brass") || path.contains("glowstone")
                || vanillaRarity == Rarity.UNCOMMON) {
            return RewardRarity.UNCOMMON;
        }

        // 5. COMMON (Basic utility resources)
        return RewardRarity.COMMON;
    }

    private static RewardRarity rollRarityForCustomerTier(int customerTier, RandomSource random) {
        int roll = random.nextInt(100);
        return switch (customerTier) {
            case 1 -> {
                // Tier 1: Common 70%, Uncommon 20%, Rare 10%
                if (roll < 70)
                    yield RewardRarity.COMMON;
                if (roll < 90)
                    yield RewardRarity.UNCOMMON;
                yield RewardRarity.RARE;
            }
            case 2 -> {
                // Tier 2: Common 60%, Uncommon 30%, Rare 10%
                if (roll < 60)
                    yield RewardRarity.COMMON;
                if (roll < 90)
                    yield RewardRarity.UNCOMMON;
                yield RewardRarity.RARE;
            }
            case 3 -> {
                // Tier 3: Common 50%, Uncommon 30%, Rare 20%
                if (roll < 50)
                    yield RewardRarity.COMMON;
                if (roll < 80)
                    yield RewardRarity.UNCOMMON;
                yield RewardRarity.RARE;
            }
            case 4 -> {
                // Tier 4: Common 20%, Uncommon 40%, Rare 30%, Epic 8%, Legendary 2%
                if (roll < 20)
                    yield RewardRarity.COMMON;
                if (roll < 60)
                    yield RewardRarity.UNCOMMON;
                if (roll < 90)
                    yield RewardRarity.RARE;
                if (roll < 98)
                    yield RewardRarity.EPIC;
                yield RewardRarity.LEGENDARY;
            }
            case 5 -> {
                // Tier 5: Common 10%, Uncommon 20%, Rare 35%, Epic 25%, Legendary 10%
                if (roll < 10)
                    yield RewardRarity.COMMON;
                if (roll < 30)
                    yield RewardRarity.UNCOMMON;
                if (roll < 65)
                    yield RewardRarity.RARE;
                if (roll < 90)
                    yield RewardRarity.EPIC;
                yield RewardRarity.LEGENDARY;
            }
            default -> RewardRarity.COMMON;
        };
    }

    private static List<Item> getPoolWithFallback(RewardRarity rarity) {
        List<Item> pool = RARITY_MINERAL_CACHE.get(rarity);
        if (pool != null && !pool.isEmpty()) {
            return pool;
        }
        // Fallback to lower rarities if empty
        RewardRarity[] all = RewardRarity.values();
        for (int i = rarity.ordinal() - 1; i >= 0; i--) {
            List<Item> fb = RARITY_MINERAL_CACHE.get(all[i]);
            if (fb != null && !fb.isEmpty())
                return fb;
        }
        return Collections.emptyList();
    }

    private static int getDropQuantity(RewardRarity rarity, Item mineral, RandomSource random) {
        return switch (rarity) {
            case COMMON -> 2 + random.nextInt(4); // 2-5 common
            case UNCOMMON -> 1 + random.nextInt(3); // 1-3 uncommon
            case RARE -> (mineral == Items.DIAMOND || mineral == Items.EMERALD) ? 1 : (1 + random.nextInt(2)); // 1-2
                                                                                                               // gems
            case EPIC -> 1 + (random.nextInt(100) < 30 ? 1 : 0); // 1-2 epic
            case LEGENDARY -> 1; // 1 legendary
        };
    }

    public static List<ItemStack> rollBonusRewards(int customerTier, int servedStars, RandomSource random) {
        initializeIfNeeded();

        int cTier = Math.clamp(customerTier, 1, 5);
        int count = (servedStars >= 4) ? 2 : 1;
        List<ItemStack> bonus = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            RewardRarity rolledRarity = rollRarityForCustomerTier(cTier, random);
            List<Item> pool = getPoolWithFallback(rolledRarity);
            if (pool.isEmpty())
                continue;

            Item mineral = pool.get(random.nextInt(pool.size()));
            int quantity = getDropQuantity(rolledRarity, mineral, random);

            if (servedStars >= 5 && random.nextBoolean()) {
                quantity++;
            }
            bonus.add(new ItemStack(mineral, quantity));
        }

        return bonus;
    }
}
