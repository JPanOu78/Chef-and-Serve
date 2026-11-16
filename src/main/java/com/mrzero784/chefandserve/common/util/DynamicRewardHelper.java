package com.mrzero784.chefandserve.common.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;

import java.util.*;

/**
 * Dynamic reward scanner that automatically indexes minerals, ingots, gems, and materials
 * from Minecraft and ANY installed mod at runtime into 5 Reward Tiers.
 */
public class DynamicRewardHelper {

    private static final Map<Integer, List<Item>> TIER_MINERAL_CACHE = new HashMap<>();
    private static boolean initialized = false;

    public static synchronized void initializeIfNeeded() {
        if (initialized) return;

        for (int t = 1; t <= 5; t++) {
            TIER_MINERAL_CACHE.put(t, new ArrayList<>());
        }

        // Vanilla base fallback guarantees
        TIER_MINERAL_CACHE.get(1).addAll(List.of(Items.COAL, Items.COPPER_INGOT, Items.RAW_COPPER, Items.IRON_NUGGET, Items.FLINT));
        TIER_MINERAL_CACHE.get(2).addAll(List.of(Items.IRON_INGOT, Items.RAW_IRON, Items.COPPER_INGOT, Items.REDSTONE));
        TIER_MINERAL_CACHE.get(3).addAll(List.of(Items.DIAMOND, Items.LAPIS_LAZULI, Items.QUARTZ, Items.AMETHYST_SHARD, Items.ENDER_EYE, Items.ENDER_PEARL, Items.GHAST_TEAR, Items.GLOWSTONE_DUST, Items.PRISMARINE_SHARD, Items.PRISMARINE_CRYSTALS));
        TIER_MINERAL_CACHE.get(4).addAll(List.of(Items.GOLD_INGOT, Items.RAW_GOLD, Items.DIAMOND, Items.EMERALD, Items.EXPERIENCE_BOTTLE, Items.OBSIDIAN, Items.GHAST_TEAR));
        TIER_MINERAL_CACHE.get(5).addAll(List.of(Items.NETHERITE_SCRAP, Items.NETHERITE_INGOT, Items.ECHO_SHARD, Items.GHAST_TEAR, Items.TOTEM_OF_UNDYING));

        // Scan all registered items across Minecraft and ALL installed mods!
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            // Skip food items
            if (item.components().has(DataComponents.FOOD)) continue;
            // Skip equipment / tools / armor / weapons (items with durability)
            if (item.components().has(DataComponents.MAX_DAMAGE)) continue;

            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            String path = id.getPath().toLowerCase();

            // Check if item is a candidate mineral, ingot, gem, or raw material
            if (!isMaterialCandidate(item, id, path)) {
                continue;
            }

            int tier = evaluateMaterialTier(item, id, path);
            List<Item> pool = TIER_MINERAL_CACHE.get(tier);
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

        // Structural construction blocks (slabs, stairs, walls, pillars, fences, bricks, etc.)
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
        if (isExcludedBlockOrJunk(id, path)) {
            return false;
        }

        // Tag check for conventional mineral tags (excluding ore carrier/in-ground stone tags)
        boolean hasMaterialTag = item.builtInRegistryHolder().tags().anyMatch(t -> {
            String tagStr = t.location().toString().toLowerCase();
            if (tagStr.contains("in_ground") || tagStr.contains("ores_in_ground") || tagStr.contains("stone")) {
                return false;
            }
            return tagStr.contains("ingot") || tagStr.contains("gem") || tagStr.contains("raw_materials")
                    || tagStr.contains("nugget") || tagStr.contains("dust") || tagStr.contains("crystal")
                    || tagStr.endsWith("/ores") || tagStr.equals("c:ores") || tagStr.equals("forge:ores");
        });
        if (hasMaterialTag) return true;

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

    private static int evaluateMaterialTier(Item item, ResourceLocation id, String path) {
        Rarity rarity = item.components().getOrDefault(DataComponents.RARITY, Rarity.COMMON);
        int tier = evaluateBaseMaterialTier(item, id, path, rarity);

        // User Rule: Yellow items (Rarity.UNCOMMON has ChatFormatting.YELLOW hover name) belong strictly to Tier 4+ (Yellow Tier)
        if (rarity == Rarity.UNCOMMON && tier < 4) {
            tier = 4;
        }

        // User Rule: Aqua items (Rarity.RARE has ChatFormatting.AQUA hover name) belong strictly to Tier 3+
        if (rarity == Rarity.RARE && tier < 3) {
            tier = 3;
        }

        // User Rule: Purple items (Rarity.EPIC has ChatFormatting.LIGHT_PURPLE hover name) belong strictly to Tier 5
        if (rarity == Rarity.EPIC && tier < 5) {
            tier = 5;
        }

        // User Rule: ALL Gems must drop at Tier 3 or higher (3★+)
        if (isGemItem(item, path) && tier < 3) {
            tier = 3;
        }

        // User Rule: ALL Cores must drop at Tier 4 or 5 (strictly NO cores at Tier 1-3)
        if (isCoreItem(path) && tier < 4) {
            tier = 4;
        }

        // User Rule: Yellow / Gold minerals drop strictly at Tier 4+
        if ((path.contains("gold") || path.contains("yellow")) && tier < 4) {
            tier = 4;
        }

        // STRICT TIER 1 & 2 SANITIZER:
        // Tier 1 and Tier 2 MUST ONLY contain Rarity.COMMON (White name) items.
        // If an item is NOT COMMON (e.g. UNCOMMON yellow, RARE aqua, EPIC purple), it cannot drop in Tier 1 or 2!
        if (tier <= 2 && rarity != Rarity.COMMON) {
            tier = (rarity == Rarity.UNCOMMON) ? 4 : (rarity == Rarity.RARE ? 3 : 5);
        }

        return tier;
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

    private static int evaluateBaseMaterialTier(Item item, ResourceLocation id, String path, Rarity rarity) {
        // 1. Tier 5 (Legendary / End-Game God Materials & Legendary Boss Cores)
        if (path.contains("unobtainium") || path.contains("vibranium") || path.contains("allthemodium")
                || path.contains("draconi") || path.contains("void_core") || path.contains("volcano_core")
                || path.contains("ignis_core") || path.contains("ancient_core") || path.contains("monstrous_horn")
                || path.contains("burning_ashes") || path.contains("witherite")
                || path.contains("ignitium") || path.contains("calorite") || path.contains("netherite")
                || path.contains("terrasteel") || path.contains("refined_obsidian") || path.contains("stellar")
                || path.contains("singularity") || path.contains("awakened")) {
            return 5;
        }

        // 2. Tier 4 (Epic / Advanced Space, Precious Materials & Modded Machine/Magical Cores)
        if (path.contains("desh") || path.contains("ostrum") || path.contains("iridium")
                || path.contains("mithril") || path.contains("arcane_debris")
                || path.contains("diamond") || path.contains("emerald")
                || path.contains("gold") || path.contains("electrum") || path.contains("rose_gold")
                || path.contains("yellow") || path.contains("ruby") || path.contains("sapphire")
                || path.contains("topaz") || path.contains("titanium") || path.contains("tungsten")
                || path.contains("palladium") || isCoreItem(path)) {
            return 4;
        }

        // 3. Tier 3 (Rare: Evolution Stones, Uranium, Cobalt, Fluorite, Platinum & Rare Minerals & Gems)
        if (path.contains("uranium") || path.contains("yellorite") || path.contains("cobalt")
                || path.contains("fluorite") || path.contains("platinum")
                || path.contains("evolution")
                || (path.contains("stone") && (path.contains("fire") || path.contains("water") || path.contains("thunder")
                    || path.contains("leaf") || path.contains("moon") || path.contains("sun") || path.contains("dusk")
                    || path.contains("dawn") || path.contains("shiny") || path.contains("ice")))
                || path.contains("lapis") || path.contains("prismarine") || path.contains("ender")
                || path.contains("amethyst") || path.contains("quartz") || path.contains("certus")) {
            return 3;
        }

        // 4. Tier 2 (Uncommon: Osmium, Lead, Silver, Nickel & Basic Metals - strictly NO gems, cores, or yellow/uncommon items)
        if (path.contains("osmium") || path.contains("lead") || path.contains("silver")
                || path.contains("nickel")
                || path.contains("iron") || path.contains("redstone")
                || path.contains("steel") || path.contains("invar") || path.contains("constantan")
                || path.contains("bronze") || path.contains("brass")) {
            return 2;
        }

        // 5. Tier 1 (Common: Zinc, Tin, Aluminum, Bauxite, Apatite, Copper, Coal, Nuggets - strictly NO gems, cores, or yellow/uncommon items)
        if (path.contains("zinc") || path.contains("tin") || path.contains("aluminum")
                || path.contains("aluminium") || path.contains("bauxite") || path.contains("apatite")
                || path.contains("copper") || path.contains("coal") || path.contains("charcoal")
                || path.contains("nugget") || path.contains("flint")) {
            return 1;
        }

        // Fallback by item rarity:
        // UNCOMMON in Minecraft renders with a YELLOW hover name -> strictly Tier 4 (Yellow Tier)
        return switch (rarity) {
            case EPIC -> 5;
            case RARE -> 3;
            case UNCOMMON -> 4;
            default -> 1;
        };
    }

    public static List<ItemStack> rollBonusRewards(int customerTier, int servedStars, RandomSource random) {
        initializeIfNeeded();

        int tier = Math.clamp(customerTier, 1, 5);
        List<Item> pool = TIER_MINERAL_CACHE.getOrDefault(tier, Collections.emptyList());
        if (pool.isEmpty()) {
            return Collections.emptyList();
        }

        List<ItemStack> bonus = new ArrayList<>();
        // 1 - 2 distinct bonus materials
        int count = (servedStars >= 4) ? 2 : 1;
        for (int i = 0; i < count; i++) {
            Item mineral = pool.get(random.nextInt(pool.size()));
            int quantity = switch (tier) {
                case 1 -> 2 + random.nextInt(4); // 2-5 common
                case 2 -> 1 + random.nextInt(3); // 1-3 basic ingots
                case 3 -> (mineral == Items.DIAMOND || mineral == Items.GHAST_TEAR || mineral == Items.ENDER_EYE) ? 1 : (1 + random.nextInt(2));
                case 4 -> 1 + (random.nextInt(100) < 40 ? 1 : 0); // 1-2 gems
                case 5 -> 1; // 1 legendary
                default -> 1;
            };
            if (servedStars >= 5 && random.nextBoolean()) {
                quantity++;
            }
            bonus.add(new ItemStack(mineral, quantity));
        }

        return bonus;
    }
}
