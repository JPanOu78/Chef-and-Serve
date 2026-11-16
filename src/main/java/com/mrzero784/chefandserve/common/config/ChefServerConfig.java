package com.mrzero784.chefandserve.common.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ChefServerConfig {
        public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
        public static final ModConfigSpec SPEC;

        // Popularity Settings
        public static final ModConfigSpec.IntValue STARTING_POPULARITY;
        public static final ModConfigSpec.DoubleValue POPULARITY_GAIN_FAST;
        public static final ModConfigSpec.DoubleValue POPULARITY_GAIN_NORMAL;
        public static final ModConfigSpec.DoubleValue POPULARITY_GAIN_PRIMARY_BONUS;
        public static final ModConfigSpec.IntValue POPULARITY_PENALTY_WRONG_ORDER;
        public static final ModConfigSpec.IntValue POPULARITY_PENALTY_TIMEOUT;

        // Tier-based Popularity Gain Multipliers (scales popularity gain by Tier)
        public static final ModConfigSpec.DoubleValue TIER_1_POPULARITY_GAIN_MULT;
        public static final ModConfigSpec.DoubleValue TIER_2_POPULARITY_GAIN_MULT;
        public static final ModConfigSpec.DoubleValue TIER_3_POPULARITY_GAIN_MULT;
        public static final ModConfigSpec.DoubleValue TIER_4_POPULARITY_GAIN_MULT;
        public static final ModConfigSpec.DoubleValue TIER_5_POPULARITY_GAIN_MULT;

        // Spawn Rate & Frequency Settings
        public static final ModConfigSpec.IntValue MIN_SPAWN_COOLDOWN_TICKS;
        public static final ModConfigSpec.IntValue MAX_SPAWN_COOLDOWN_TICKS;
        public static final ModConfigSpec.DoubleValue POPULARITY_SPEED_MODIFIER_MAX;

        // Customer Group Arrival Settings
        public static final ModConfigSpec.BooleanValue ENABLE_GROUP_SPAWNING;
        public static final ModConfigSpec.IntValue MAX_GROUP_SIZE;

        // Waiting Queue Settings (when tables are full)
        public static final ModConfigSpec.IntValue QUEUE_WAIT_SECONDS;
        public static final ModConfigSpec.IntValue MAX_QUEUE_SIZE;

        // Tier-based Customer Population & Spawn Speed Multipliers (scales customer
        // arrival frequency by Tier)
        public static final ModConfigSpec.DoubleValue TIER_1_SPAWN_SPEED_MULT;
        public static final ModConfigSpec.DoubleValue TIER_2_SPAWN_SPEED_MULT;
        public static final ModConfigSpec.DoubleValue TIER_3_SPAWN_SPEED_MULT;
        public static final ModConfigSpec.DoubleValue TIER_4_SPAWN_SPEED_MULT;
        public static final ModConfigSpec.DoubleValue TIER_5_SPAWN_SPEED_MULT;

        // Restaurant Tier Upgrade & Open Requirements
        public static final ModConfigSpec.IntValue TIER_1_REQ_MENU_DISHES;

        public static final ModConfigSpec.IntValue TIER_2_REQ_POPULARITY;
        public static final ModConfigSpec.IntValue TIER_2_REQ_SEATS;
        public static final ModConfigSpec.IntValue TIER_2_REQ_MENU_DISHES;
        public static final ModConfigSpec.IntValue TIER_2_REQ_STAR_DISHES;
        public static final ModConfigSpec.IntValue TIER_2_REQ_TOTAL_SERVED;
        public static final ModConfigSpec.IntValue TIER_2_REQ_SATISFACTION;
        public static final ModConfigSpec.IntValue TIER_2_COST_EMERALDS;

        public static final ModConfigSpec.IntValue TIER_3_REQ_POPULARITY;
        public static final ModConfigSpec.IntValue TIER_3_REQ_SEATS;
        public static final ModConfigSpec.IntValue TIER_3_REQ_MENU_DISHES;
        public static final ModConfigSpec.IntValue TIER_3_REQ_STAR_DISHES;
        public static final ModConfigSpec.IntValue TIER_3_REQ_TOTAL_SERVED;
        public static final ModConfigSpec.IntValue TIER_3_REQ_SATISFACTION;
        public static final ModConfigSpec.IntValue TIER_3_COST_EMERALDS;

        public static final ModConfigSpec.IntValue TIER_4_REQ_POPULARITY;
        public static final ModConfigSpec.IntValue TIER_4_REQ_SEATS;
        public static final ModConfigSpec.IntValue TIER_4_REQ_MENU_DISHES;
        public static final ModConfigSpec.IntValue TIER_4_REQ_STAR_DISHES;
        public static final ModConfigSpec.IntValue TIER_4_REQ_TOTAL_SERVED;
        public static final ModConfigSpec.IntValue TIER_4_REQ_SATISFACTION;
        public static final ModConfigSpec.IntValue TIER_4_COST_EMERALD_BLOCKS;

        public static final ModConfigSpec.IntValue TIER_5_REQ_POPULARITY;
        public static final ModConfigSpec.IntValue TIER_5_REQ_SEATS;
        public static final ModConfigSpec.IntValue TIER_5_REQ_MENU_DISHES;
        public static final ModConfigSpec.IntValue TIER_5_REQ_STAR5_DISHES;
        public static final ModConfigSpec.IntValue TIER_5_REQ_STAR4_DISHES;
        public static final ModConfigSpec.IntValue TIER_5_REQ_TOTAL_SERVED;
        public static final ModConfigSpec.IntValue TIER_5_REQ_SATISFACTION;
        public static final ModConfigSpec.IntValue TIER_5_COST_EMERALD_BLOCKS;
        public static final ModConfigSpec.IntValue TIER_5_COST_NETHERITE;

        static {
                BUILDER.push("popularity");
                STARTING_POPULARITY = BUILDER
                                .comment("Starting popularity for newly configured restaurants (-100 to 100)")
                                .defineInRange("startingPopularity", 0, -100, 100);
                POPULARITY_GAIN_FAST = BUILDER
                                .comment("Bonus popularity points when serving a dish quickly (< 30 seconds)")
                                .defineInRange("gainFastService", 0.15, 0.0, 50.0);
                POPULARITY_GAIN_NORMAL = BUILDER
                                .comment("Bonus popularity points when serving a dish normally")
                                .defineInRange("gainNormalService", 0.05, 0.0, 50.0);
                POPULARITY_GAIN_PRIMARY_BONUS = BUILDER
                                .comment("Bonus popularity points when serving the primary (favorite) dish")
                                .defineInRange("gainPrimaryDishBonus", 0.15, 0.0, 20.0);
                POPULARITY_PENALTY_WRONG_ORDER = BUILDER
                                .comment("Popularity points deducted when serving a wrong dish that customer didn't order")
                                .defineInRange("penaltyWrongOrder", 3, 0, 50);
                POPULARITY_PENALTY_TIMEOUT = BUILDER
                                .comment("Popularity points deducted when a customer's patience runs out and leaves without food")
                                .defineInRange("penaltyPatienceTimeout", 5, 0, 50);

                BUILDER.push("tier_popularity_gain_multipliers");
                TIER_1_POPULARITY_GAIN_MULT = BUILDER
                                .comment("Popularity difficulty multiplier at Tier 1 (Street Cart)")
                                .defineInRange("tier1PopularityGainMult", 1.0, 0.05, 10.0);
                TIER_2_POPULARITY_GAIN_MULT = BUILDER
                                .comment("Popularity difficulty multiplier at Tier 2 (Cozy Eatery)")
                                .defineInRange("tier2PopularityGainMult", 0.85, 0.05, 10.0);
                TIER_3_POPULARITY_GAIN_MULT = BUILDER
                                .comment("Popularity difficulty multiplier at Tier 3 (Grand Bistro)")
                                .defineInRange("tier3PopularityGainMult", 0.70, 0.05, 10.0);
                TIER_4_POPULARITY_GAIN_MULT = BUILDER
                                .comment("Popularity difficulty multiplier at Tier 4 (Fine Dining)")
                                .defineInRange("tier4PopularityGainMult", 0.55, 0.05, 10.0);
                TIER_5_POPULARITY_GAIN_MULT = BUILDER
                                .comment("Popularity difficulty multiplier at Tier 5 (Royal Palace)")
                                .defineInRange("tier5PopularityGainMult", 0.40, 0.05, 10.0);
                BUILDER.pop();

                BUILDER.pop();

                BUILDER.push("customer_spawning");
                MIN_SPAWN_COOLDOWN_TICKS = BUILDER
                                .comment("Base minimum ticks between customer visits (20 ticks = 1 second; 600 ticks = 30 seconds)")
                                .defineInRange("minSpawnCooldownTicks", 600, 40, 12000);
                MAX_SPAWN_COOLDOWN_TICKS = BUILDER
                                .comment("Base maximum ticks between customer visits (900 ticks = 45 seconds)")
                                .defineInRange("maxSpawnCooldownTicks", 900, 60, 24000);
                POPULARITY_SPEED_MODIFIER_MAX = BUILDER
                                .comment("Max percentage by which 100 popularity speeds up customer arrival")
                                .defineInRange("popularitySpeedModifierMax", 0.40, 0.0, 0.90);

                ENABLE_GROUP_SPAWNING = BUILDER
                                .comment("Enable customers arriving in groups of 1 to 6 people")
                                .define("enableGroupSpawning", true);
                MAX_GROUP_SIZE = BUILDER
                                .comment("Maximum customer group size (1 to 16)")
                                .defineInRange("maxGroupSize", 6, 1, 16);

                QUEUE_WAIT_SECONDS = BUILDER
                                .comment("Seconds a customer will wait when all tables are full before leaving angrily (default 30 seconds)")
                                .defineInRange("queueWaitSeconds", 30, 5, 300);
                MAX_QUEUE_SIZE = BUILDER
                                .comment("Maximum customers allowed in the waiting queue when tables are full")
                                .defineInRange("maxQueueSize", 6, 1, 32);

                BUILDER.push("tier_customer_population_speed_multipliers");
                TIER_1_SPAWN_SPEED_MULT = BUILDER
                                .comment("Customer spawn frequency multiplier at Tier 1 (1.0 = baseline)")
                                .defineInRange("tier1CustomerSpawnSpeedMult", 1.0, 0.1, 10.0);
                TIER_2_SPAWN_SPEED_MULT = BUILDER
                                .comment("Customer spawn frequency multiplier at Tier 2")
                                .defineInRange("tier2CustomerSpawnSpeedMult", 1.0, 0.1, 10.0);
                TIER_3_SPAWN_SPEED_MULT = BUILDER
                                .comment("Customer spawn frequency multiplier at Tier 3")
                                .defineInRange("tier3CustomerSpawnSpeedMult", 1.0, 0.1, 10.0);
                TIER_4_SPAWN_SPEED_MULT = BUILDER
                                .comment("Customer spawn frequency multiplier at Tier 4")
                                .defineInRange("tier4CustomerSpawnSpeedMult", 1.0, 0.1, 10.0);
                TIER_5_SPAWN_SPEED_MULT = BUILDER
                                .comment("Customer spawn frequency multiplier at Tier 5")
                                .defineInRange("tier5CustomerSpawnSpeedMult", 1.0, 0.1, 10.0);
                BUILDER.pop();

                BUILDER.pop();

                BUILDER.push("restaurant_tier_requirements");
                TIER_1_REQ_MENU_DISHES = BUILDER
                                .comment("Minimum menu dishes required to open a Tier 1 restaurant (and must include at least one 1-star+ dish)")
                                .defineInRange("tier1ReqMenuDishes", 3, 1, 256);

                // Tier 2
                TIER_2_REQ_POPULARITY = BUILDER
                                .comment("Popularity required to upgrade to Tier 2 (Casual Dining)")
                                .defineInRange("tier2ReqPopularity", 40, 0, 100);
                TIER_2_REQ_SEATS = BUILDER
                                .comment("Dining seats required to upgrade to Tier 2")
                                .defineInRange("tier2ReqSeats", 10, 1, 256);
                TIER_2_REQ_MENU_DISHES = BUILDER
                                .comment("Minimum menu dishes required for Tier 2")
                                .defineInRange("tier2ReqMenuDishes", 8, 1, 256);
                TIER_2_REQ_STAR_DISHES = BUILDER
                                .comment("Minimum 2-star+ dishes required for Tier 2")
                                .defineInRange("tier2ReqStarDishes", 3, 0, 256);
                TIER_2_REQ_TOTAL_SERVED = BUILDER
                                .comment("Total customers served required to upgrade to Tier 2")
                                .defineInRange("tier2ReqTotalServed", 50, 0, 100000);
                TIER_2_REQ_SATISFACTION = BUILDER
                                .comment("Minimum customer satisfaction rate (%) required to upgrade to Tier 2")
                                .defineInRange("tier2ReqSatisfaction", 75, 0, 100);
                TIER_2_COST_EMERALDS = BUILDER
                                .comment("Emeralds required to upgrade to Tier 2 (consumed from inventory, 0 to disable)")
                                .defineInRange("tier2CostEmeralds", 16, 0, 6400);

                // Tier 3
                TIER_3_REQ_POPULARITY = BUILDER
                                .comment("Popularity required to upgrade to Tier 3 (Premium Dining)")
                                .defineInRange("tier3ReqPopularity", 65, 0, 100);
                TIER_3_REQ_SEATS = BUILDER
                                .comment("Dining seats required to upgrade to Tier 3")
                                .defineInRange("tier3ReqSeats", 20, 1, 256);
                TIER_3_REQ_MENU_DISHES = BUILDER
                                .comment("Minimum menu dishes required for Tier 3")
                                .defineInRange("tier3ReqMenuDishes", 15, 1, 256);
                TIER_3_REQ_STAR_DISHES = BUILDER
                                .comment("Minimum 3-star+ dishes required for Tier 3")
                                .defineInRange("tier3ReqStarDishes", 5, 0, 256);
                TIER_3_REQ_TOTAL_SERVED = BUILDER
                                .comment("Total customers served required to upgrade to Tier 3")
                                .defineInRange("tier3ReqTotalServed", 125, 0, 100000);
                TIER_3_REQ_SATISFACTION = BUILDER
                                .comment("Minimum customer satisfaction rate (%) required to upgrade to Tier 3")
                                .defineInRange("tier3ReqSatisfaction", 80, 0, 100);
                TIER_3_COST_EMERALDS = BUILDER
                                .comment("Emeralds required to upgrade to Tier 3 (consumed from inventory, 0 to disable)")
                                .defineInRange("tier3CostEmeralds", 48, 0, 6400);

                // Tier 4
                TIER_4_REQ_POPULARITY = BUILDER
                                .comment("Popularity required to upgrade to Tier 4 (Fine Dining)")
                                .defineInRange("tier4ReqPopularity", 85, 0, 100);
                TIER_4_REQ_SEATS = BUILDER
                                .comment("Dining seats required to upgrade to Tier 4")
                                .defineInRange("tier4ReqSeats", 36, 1, 256);
                TIER_4_REQ_MENU_DISHES = BUILDER
                                .comment("Minimum menu dishes required for Tier 4")
                                .defineInRange("tier4ReqMenuDishes", 22, 1, 256);
                TIER_4_REQ_STAR_DISHES = BUILDER
                                .comment("Minimum 4-star+ dishes required for Tier 4")
                                .defineInRange("tier4ReqStarDishes", 6, 0, 256);
                TIER_4_REQ_TOTAL_SERVED = BUILDER
                                .comment("Total customers served required to upgrade to Tier 4")
                                .defineInRange("tier4ReqTotalServed", 250, 0, 100000);
                TIER_4_REQ_SATISFACTION = BUILDER
                                .comment("Minimum customer satisfaction rate (%) required to upgrade to Tier 4")
                                .defineInRange("tier4ReqSatisfaction", 85, 0, 100);
                TIER_4_COST_EMERALD_BLOCKS = BUILDER
                                .comment("Emerald Blocks required to upgrade to Tier 4 (consumed from inventory, 0 to disable)")
                                .defineInRange("tier4CostEmeraldBlocks", 16, 0, 6400);

                // Tier 5
                TIER_5_REQ_POPULARITY = BUILDER
                                .comment("Popularity required to upgrade to Tier 5 (Michelin)")
                                .defineInRange("tier5ReqPopularity", 95, 0, 100);
                TIER_5_REQ_SEATS = BUILDER
                                .comment("Dining seats required to upgrade to Tier 5")
                                .defineInRange("tier5ReqSeats", 60, 1, 256);
                TIER_5_REQ_MENU_DISHES = BUILDER
                                .comment("Minimum menu dishes required for Tier 5")
                                .defineInRange("tier5ReqMenuDishes", 30, 1, 256);
                TIER_5_REQ_STAR5_DISHES = BUILDER
                                .comment("Minimum 5-star dishes required for Tier 5")
                                .defineInRange("tier5ReqStar5Dishes", 4, 0, 256);
                TIER_5_REQ_STAR4_DISHES = BUILDER
                                .comment("Minimum 4-star+ dishes required for Tier 5")
                                .defineInRange("tier5ReqStar4Dishes", 8, 0, 256);
                TIER_5_REQ_TOTAL_SERVED = BUILDER
                                .comment("Total customers served required to upgrade to Tier 5")
                                .defineInRange("tier5ReqTotalServed", 500, 0, 100000);
                TIER_5_REQ_SATISFACTION = BUILDER
                                .comment("Minimum customer satisfaction rate (%) required to upgrade to Tier 5")
                                .defineInRange("tier5ReqSatisfaction", 90, 0, 100);
                TIER_5_COST_EMERALD_BLOCKS = BUILDER
                                .comment("Emerald Blocks required to upgrade to Tier 5 (consumed from inventory, 0 to disable)")
                                .defineInRange("tier5CostEmeraldBlocks", 32, 0, 6400);
                TIER_5_COST_NETHERITE = BUILDER
                                .comment("Netherite Ingots required to upgrade to Tier 5 (consumed from inventory, 0 to disable)")
                                .defineInRange("tier5CostNetherite", 1, 0, 6400);
                BUILDER.pop();

                SPEC = BUILDER.build();
        }
}
