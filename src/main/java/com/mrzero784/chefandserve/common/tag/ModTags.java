package com.mrzero784.chefandserve.common.tag;

import com.mrzero784.chefandserve.ChefAndServe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {

    private ModTags() {}

    public static final class Items {
        // 4 Culinary Proficiency Categories (Add modded dishes here to classify them!)
        public static final TagKey<Item> CATEGORY_ROASTING_SMOKING = tag("categories/roasting_smoking");
        public static final TagKey<Item> CATEGORY_STEWING_BOILING = tag("categories/stewing_boiling");
        public static final TagKey<Item> CATEGORY_BAKING_PASTRY = tag("categories/baking_pastry");
        public static final TagKey<Item> CATEGORY_GOLDEN_ALCHEMY = tag("categories/golden_alchemy");

        // Raw ingredients / non-cooked items that should NOT receive cooking stars or be ordered
        public static final TagKey<Item> RAW_INGREDIENTS = tag("raw_ingredients");

        // Master list of all dishes customers can order
        public static final TagKey<Item> MENU_ALL_DISHES = tag("menu/all_dishes");

        // 5 Food Tiers
        public static final TagKey<Item> FOOD_TIER_1 = tag("food_tier/tier_1");
        public static final TagKey<Item> FOOD_TIER_2 = tag("food_tier/tier_2");
        public static final TagKey<Item> FOOD_TIER_3 = tag("food_tier/tier_3");
        public static final TagKey<Item> FOOD_TIER_4 = tag("food_tier/tier_4");
        public static final TagKey<Item> FOOD_TIER_5 = tag("food_tier/tier_5");

        // Profession-specific dish preferences (for Vanilla & MCA Reborn Villagers)
        public static final TagKey<Item> PROFESSION_FARMER = tag("professions/farmer");
        public static final TagKey<Item> PROFESSION_FISHERMAN = tag("professions/fisherman");
        public static final TagKey<Item> PROFESSION_BUTCHER = tag("professions/butcher");
        public static final TagKey<Item> PROFESSION_SHEPHERD = tag("professions/shepherd");
        public static final TagKey<Item> PROFESSION_CLERIC = tag("professions/cleric");
        public static final TagKey<Item> PROFESSION_SMITH_GUARD = tag("professions/smith_guard");
        public static final TagKey<Item> PROFESSION_SCHOLAR = tag("professions/scholar");

        private static TagKey<Item> tag(String path) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, path));
        }
    }

    public static final class Blocks {
        // Modded & vanilla blocks that produce cooked food when interacted with
        public static final TagKey<Block> COOKING_BLOCKS = tag("cooking_blocks");
        public static final TagKey<Block> TABLES = tag("tables");
        public static final TagKey<Block> SEATS = tag("seats");
        public static final TagKey<Block> TABLE_BLACKLIST = tag("table_blacklist");

        private static TagKey<Block> tag(String path) {
            return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, path));
        }
    }

    public static final class EntityTypes {
        public static final TagKey<EntityType<?>> ELIGIBLE_CUSTOMERS = tag("eligible_customers");
        public static final TagKey<EntityType<?>> CUSTOMER_BLACKLIST = tag("customer_blacklist");
        public static final TagKey<EntityType<?>> CUSTOMER_TIER_1 = tag("customers/tier_1");
        public static final TagKey<EntityType<?>> CUSTOMER_TIER_2 = tag("customers/tier_2");
        public static final TagKey<EntityType<?>> CUSTOMER_TIER_3 = tag("customers/tier_3");
        public static final TagKey<EntityType<?>> CUSTOMER_TIER_4 = tag("customers/tier_4");
        public static final TagKey<EntityType<?>> CUSTOMER_TIER_5 = tag("customers/tier_5");

        private static TagKey<EntityType<?>> tag(String path) {
            return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, path));
        }
    }
}

