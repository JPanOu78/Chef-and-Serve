package com.mrzero784.chefandserve.common.util;

import com.mrzero784.chefandserve.common.tag.ModTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.*;

/**
 * Dynamic Customer Scanner that strictly discovers Humanoid / Biped mobs
 * across Minecraft and ALL installed mods at runtime, fully customizable via Tags.
 */
public class DynamicCustomerHelper {

    private static final Map<Integer, List<EntityType<?>>> TIER_CUSTOMER_CACHE = new HashMap<>();
    private static boolean initialized = false;

    // Conventional humanoid tags
    private static final TagKey<EntityType<?>> TAG_C_HUMANOIDS =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "humanoids"));
    private static final TagKey<EntityType<?>> TAG_C_BIPEDS =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bipeds"));
    private static final TagKey<EntityType<?>> TAG_C_NPCS =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "npcs"));

    private static final Set<String> BLACKLISTED_PATHS = Set.of(
            "ender_dragon", "wither", "elder_guardian", "warden", "giant",
            "creeper", "slime", "magma_cube", "ghast", "phantom", "shulker",
            "blaze", "silverfish", "endermite", "bat", "vex", "allay", "armor_stand",
            "cow", "pig", "sheep", "chicken", "horse", "donkey", "mule", "llama",
            "wolf", "cat", "ocelot", "fox", "bee", "spider", "cave_spider"
    );

    public static synchronized void initializeIfNeeded() {
        if (initialized) return;

        for (int t = 1; t <= 5; t++) {
            TIER_CUSTOMER_CACHE.put(t, new ArrayList<>());
        }

        // Vanilla base fallback guarantees
        addCandidate(1, EntityType.VILLAGER);
        addCandidate(1, EntityType.WANDERING_TRADER);
        addCandidate(1, EntityType.ZOMBIE);
        addCandidate(1, EntityType.SKELETON);

        addCandidate(2, EntityType.VILLAGER);
        addCandidate(2, EntityType.HUSK);
        addCandidate(2, EntityType.STRAY);
        addCandidate(2, EntityType.ZOMBIFIED_PIGLIN);
        addCandidate(2, EntityType.PILLAGER);

        addCandidate(3, EntityType.VINDICATOR);
        addCandidate(3, EntityType.WITCH);
        addCandidate(3, EntityType.PIGLIN);

        addCandidate(4, EntityType.EVOKER);
        addCandidate(4, EntityType.PIGLIN_BRUTE);
        addCandidate(4, EntityType.DROWNED);

        addCandidate(5, EntityType.WITHER_SKELETON);

        // Scan all registered entity types across Minecraft and all installed mods!
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            // 1. Tag Blacklist Check
            if (type.is(ModTags.EntityTypes.CUSTOMER_BLACKLIST)) {
                continue;
            }

            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            String path = id.getPath().toLowerCase();

            if (BLACKLISTED_PATHS.contains(path)) {
                continue;
            }

            // 2. Explicit Tier Tag Customization (Highest priority user/datapack override)
            if (type.is(ModTags.EntityTypes.CUSTOMER_TIER_5)) {
                addCandidate(5, type);
                continue;
            }
            if (type.is(ModTags.EntityTypes.CUSTOMER_TIER_4)) {
                addCandidate(4, type);
                continue;
            }
            if (type.is(ModTags.EntityTypes.CUSTOMER_TIER_3)) {
                addCandidate(3, type);
                continue;
            }
            if (type.is(ModTags.EntityTypes.CUSTOMER_TIER_2)) {
                addCandidate(2, type);
                continue;
            }
            if (type.is(ModTags.EntityTypes.CUSTOMER_TIER_1)) {
                addCandidate(1, type);
                continue;
            }

            // 3. Strict Humanoid Proportions & Category Filter
            MobCategory category = type.getCategory();
            if (category == MobCategory.AMBIENT || category == MobCategory.WATER_AMBIENT || category == MobCategory.WATER_CREATURE) {
                continue;
            }

            float height = type.getDimensions().height();
            float width = type.getDimensions().width();

            // Strict Humanoid Dimensions:
            // - Height: 1.2m to 2.5m (Humanoid height range)
            // - Width: 0.4m to 0.85m (Humanoid shoulder width)
            // - Height to Width Ratio: >= 1.9 (Upright standing biped, excludes quadrupeds and wide beasts)
            if (height < 1.2f || height > 2.5f || width < 0.4f || width > 0.85f) {
                continue;
            }
            if ((height / width) < 1.9f) {
                continue;
            }

            // 4. Humanoid Tag & Keyword Detection
            boolean hasHumanoidTag = type.is(ModTags.EntityTypes.ELIGIBLE_CUSTOMERS)
                    || type.is(TAG_C_HUMANOIDS)
                    || type.is(TAG_C_BIPEDS)
                    || type.is(TAG_C_NPCS);

            boolean matchesKeyword = isHumanoidOrNpc(path);

            if (!hasHumanoidTag && !matchesKeyword) {
                continue;
            }

            int tier = evaluateCustomerTier(path);
            addCandidate(tier, type);
        }

        initialized = true;
    }

    private static boolean isHumanoidOrNpc(String path) {
        return path.contains("villager") || path.contains("trader") || path.contains("guard")
                || path.contains("citizen") || path.contains("human") || path.contains("npc")
                || path.contains("biped") || path.contains("goblin") || path.contains("kobold")
                || path.contains("elf") || path.contains("dwarf") || path.contains("orc")
                || path.contains("piglin") || path.contains("illager") || path.contains("witch")
                || path.contains("knight") || path.contains("adventurer") || path.contains("merchant")
                || path.contains("skeleton") || path.contains("zombie") || path.contains("vampire")
                || path.contains("hunter") || path.contains("bandit") || path.contains("pirate")
                || path.contains("monk") || path.contains("scholar") || path.contains("cleric")
                || path.contains("mage") || path.contains("wizard");
    }

    private static int evaluateCustomerTier(String path) {
        // Tier 5: Royalty, Arch-mages, Legendary & Wither
        if (path.contains("wither") || path.contains("royal") || path.contains("king")
                || path.contains("queen") || path.contains("noble") || path.contains("arch")
                || path.contains("vip") || path.contains("emperor") || path.contains("lord")) {
            return 5;
        }

        // Tier 4: High ranking, Evokers, Brutes, Mages, Captains
        if (path.contains("evoker") || path.contains("brute") || path.contains("mage")
                || path.contains("wizard") || path.contains("captain") || path.contains("elite")
                || path.contains("champion") || path.contains("master") || path.contains("drowned")) {
            return 4;
        }

        // Tier 3: Vindicators, Witches, Piglins, Knights, Warriors
        if (path.contains("vindicator") || path.contains("witch") || path.contains("piglin")
                || path.contains("knight") || path.contains("warrior") || path.contains("merchant")
                || path.contains("paladin") || path.contains("specialist")) {
            return 3;
        }

        // Tier 2: Guards, Soldiers, Illagers, Travelers, Husks, Strays
        if (path.contains("guard") || path.contains("soldier") || path.contains("pillager")
                || path.contains("husk") || path.contains("stray") || path.contains("hunter")
                || path.contains("ranger") || path.contains("wanderer") || path.contains("traveler")) {
            return 2;
        }

        // Tier 1: Common villagers, peasants, commoners, goblins, zombies, skeletons
        return 1;
    }

    private static void addCandidate(int tier, EntityType<?> type) {
        if (type == null) return;
        List<EntityType<?>> list = TIER_CUSTOMER_CACHE.get(tier);
        if (list != null && !list.contains(type)) {
            list.add(type);
        }
    }

    public static EntityType<?> pickCustomerType(int effectiveTier, RandomSource random) {
        initializeIfNeeded();
        int tier = Math.clamp(effectiveTier, 1, 5);
        List<EntityType<?>> pool = TIER_CUSTOMER_CACHE.getOrDefault(tier, Collections.emptyList());
        if (pool.isEmpty()) {
            return EntityType.VILLAGER;
        }
        return pool.get(random.nextInt(pool.size()));
    }

    public static EntityType<?> pickNonVillagerCustomerType(int effectiveTier, RandomSource random) {
        initializeIfNeeded();
        int tier = Math.clamp(effectiveTier, 1, 5);
        List<EntityType<?>> pool = TIER_CUSTOMER_CACHE.getOrDefault(tier, Collections.emptyList());
        List<EntityType<?>> nonVillagers = new ArrayList<>();
        for (EntityType<?> type : pool) {
            if (type == EntityType.VILLAGER) continue;
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            String ns = id.getNamespace().toLowerCase();
            String path = id.getPath().toLowerCase();
            if (ns.equals("mca")) {
                continue;
            }
            if (ns.equals("minecolonies") && (path.equals("citizen") || path.equals("visitor") || path.equals("mercenary"))) {
                continue;
            }
            if (path.contains("villager")) {
                continue;
            }
            nonVillagers.add(type);
        }
        if (!nonVillagers.isEmpty()) {
            return nonVillagers.get(random.nextInt(nonVillagers.size()));
        }
        return switch (tier) {
            case 5 -> EntityType.WITHER_SKELETON;
            case 4 -> EntityType.EVOKER;
            case 3 -> EntityType.VINDICATOR;
            case 2 -> EntityType.PILLAGER;
            default -> random.nextBoolean() ? EntityType.WANDERING_TRADER : EntityType.ZOMBIE;
        };
    }
}
