package com.mrzero784.chefandserve.common.proficiency;

import com.mrzero784.chefandserve.common.component.ChefFoodData;
import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.tag.ModTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.List;

public class FoodTierHelper {

    public static int getFoodTier(Item item) {
        if (item == null || item == Items.AIR) return 1;

        // 1. Tag Data-Driven Overrides (highest priority)
        var holder = item.builtInRegistryHolder();
        if (holder.is(ModTags.Items.FOOD_TIER_5)) return 5;
        if (holder.is(ModTags.Items.FOOD_TIER_4)) return 4;
        if (holder.is(ModTags.Items.FOOD_TIER_3)) return 3;
        if (holder.is(ModTags.Items.FOOD_TIER_2)) return 2;
        if (holder.is(ModTags.Items.FOOD_TIER_1)) return 1;

        // Raw ingredients locked at Tier 1
        if (holder.is(ModTags.Items.RAW_INGREDIENTS) || isRawIngredient(item)) {
            return 1;
        }

        return evaluateDynamicFoodTier(item, 1);
    }

    public static int getFoodTier(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 1;

        Item item = stack.getItem();

        // 1. Tag Data-Driven Overrides (highest priority)
        var holder = item.builtInRegistryHolder();
        if (holder.is(ModTags.Items.FOOD_TIER_5)) return 5;
        if (holder.is(ModTags.Items.FOOD_TIER_4)) return 4;
        if (holder.is(ModTags.Items.FOOD_TIER_3)) return 3;
        if (holder.is(ModTags.Items.FOOD_TIER_2)) return 2;
        if (holder.is(ModTags.Items.FOOD_TIER_1)) return 1;

        // Raw ingredients locked at Tier 1
        if (holder.is(ModTags.Items.RAW_INGREDIENTS) || isRawIngredient(item)) {
            return 1;
        }

        int stars = 1;
        if (stack.has(ModDataComponents.CHEF_FOOD)) {
            ChefFoodData data = stack.get(ModDataComponents.CHEF_FOOD);
            if (data != null) {
                stars = data.starTier();
            }
        }

        return evaluateDynamicFoodTier(item, stars);
    }

    public static int evaluateDynamicFoodTier(Item item, int stars) {
        if (item == null || item == Items.AIR) return 1;

        net.minecraft.resources.ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        String path = id.getPath();

        // --- A. อาหารพิเศษระดับตำนาน (Tier 5 เสมอ) ---
        if (item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE ||
            path.contains("crimson_fungus_pot_soup") || path.contains("warped_fungus_pot_soup") ||
            path.contains("buddha_jumps_over_the_wall")) {
            return 5;
        }

        // --- B. อาหารหรูหรา / จัดเลี้ยง / คอร์สภัตตาคาร (1-3★ = Tier 4, 4-5★ = Tier 5) ---
        if (item == Items.CAKE || item == Items.GOLDEN_CARROT ||
            path.contains("knight_steak") || path.contains("dongpo_pork") ||
            path.contains("four_joy_meatball_soup") || path.contains("braised_pork_ribs") ||
            path.contains("stargazy_pie") || path.contains("sweet_and_sour_ender_pearls") ||
            path.contains("blaze_lamb_chop") || path.contains("crystal_lamb_chop") ||
            path.contains("frost_lamb_chop") || path.contains("sashimi") ||
            path.contains("clay_pot_milk_tea")) {
            return (stars >= 4) ? 5 : 4;
        }

        // --- C. อาหารประเภทเผาอย่างเดียว (Furnace / Smoker / Campfire) ---
        // 1-2★ = Tier 1, 3-4★ = Tier 2, 5★ = Tier 3 (สเต็กย่าง, หมูย่าง, ไก่ย่าง, มันเผา, ไข่ดาว ฯลฯ)
        if (isSingleSmeltedFood(item, path)) {
            if (stars <= 2) return 1;
            if (stars <= 4) return 2;
            return 3;
        }

        // --- D. อาหารคราฟต์พื้นฐานของ Vanilla (ขนมปัง, คุกกี้, ซุป, สตูว์ ตันที่ Tier 3) ---
        if (isVanillaBasicCrafted(item)) {
            if (stars <= 4) return 2;
            return 3; // 5★ Masterpiece ตันที่ Tier 3
        }

        // --- E. อาหารประเภท Kaleidoscope Cookery & Culinary Mods ---
        // 1. หม้อต้มซุป / บะหมี่ / ราเมง / ชามข้าวหน้าต่างๆ (Stockpot / Noodles / Rice Bowls):
        if (path.contains("noodle") || path.contains("soup") || path.contains("stew") ||
            path.contains("congee") || path.contains("rice_bowl") || path.contains("egg_fried_rice")) {
            return (stars >= 4) ? 4 : 3;
        }

        // 2. หม้อนึ่ง / ติ่มซำ / ของว่าง / ซูชิคำเดียว (Steamer / Dim Sum / Pastry):
        if (path.contains("baozi") || path.contains("dumpling") || path.contains("zongzi") ||
            path.contains("mantou") || path.contains("qingtuan") || path.contains("samsa") ||
            path.contains("spring_roll") || path.contains("cooked_rice") || path.contains("sushi") ||
            path.contains("tamagoyaki") || path.contains("burger") || path.contains("candy")) {
            return (stars >= 5) ? 3 : 2;
        }

        // 3. Fallback สำหรับม็อดอื่น: ประเมินตามหมวดหมู่และค่าอาหาร
        var holder = item.builtInRegistryHolder();
        if (holder.is(ModTags.Items.CATEGORY_STEWING_BOILING)) {
            return (stars >= 4) ? 4 : 3;
        }
        if (holder.is(ModTags.Items.CATEGORY_BAKING_PASTRY)) {
            return (stars >= 5) ? 3 : 2;
        }
        if (holder.is(ModTags.Items.CATEGORY_ROASTING_SMOKING)) {
            if (stars <= 2) return 1;
            if (stars <= 4) return 2;
            return 3;
        }

        if (item.components().has(DataComponents.FOOD)) {
            FoodProperties food = item.components().get(DataComponents.FOOD);
            if (food != null) {
                if (food.nutrition() >= 12 || food.saturation() >= 14.0f) {
                    return (stars >= 4) ? 4 : 3;
                }
                if (food.nutrition() >= 6 || food.saturation() >= 6.0f) {
                    return (stars >= 5) ? 3 : 2;
                }
            }
        }

        return 1;
    }

    private static boolean isSingleSmeltedFood(Item item, String path) {
        if (item == Items.COOKED_BEEF || item == Items.COOKED_PORKCHOP ||
            item == Items.COOKED_MUTTON || item == Items.COOKED_CHICKEN ||
            item == Items.COOKED_RABBIT || item == Items.COOKED_COD ||
            item == Items.COOKED_SALMON || item == Items.BAKED_POTATO ||
            item == Items.DRIED_KELP) {
            return true;
        }
        return path.equals("fried_egg") || path.equals("cooked_lamb_chops") ||
               path.equals("cooked_cow_offal") || path.equals("cooked_pork_belly") ||
               path.equals("cooked_cut_small_meats") || path.equals("cooked_meatball") ||
               path.equals("fried_caterpillar") || path.equals("chorus_fried_egg");
    }

    private static boolean isVanillaBasicCrafted(Item item) {
        return item == Items.BREAD || item == Items.COOKIE ||
               item == Items.MUSHROOM_STEW || item == Items.BEETROOT_SOUP ||
               item == Items.PUMPKIN_PIE || item == Items.RABBIT_STEW ||
               item == Items.SUSPICIOUS_STEW;
    }

    private static boolean isRawIngredient(Item item) {
        return item == Items.BEEF || item == Items.PORKCHOP || item == Items.MUTTON ||
               item == Items.CHICKEN || item == Items.RABBIT || item == Items.COD ||
               item == Items.SALMON || item == Items.ROTTEN_FLESH || item == Items.SPIDER_EYE ||
               item == Items.POISONOUS_POTATO || item == Items.WHEAT || item == Items.POTATO ||
               item == Items.CARROT || item == Items.BEETROOT || item == Items.SWEET_BERRIES ||
               item == Items.GLOW_BERRIES;
    }

    public static int rollCustomerTier(int restaurantTier, RandomSource random) {
        return rollCustomerTier(restaurantTier, null, random);
    }

    public static int rollCustomerTier(int restaurantTier, List<Item> menuDishes, RandomSource random) {
        int effTier = restaurantTier;

        if (menuDishes != null && !menuDishes.isEmpty()) {
            double totalStars = 0;
            int maxMenuTier = 1;
            for (Item item : menuDishes) {
                int t = getFoodTier(item);
                totalStars += t;
                if (t > maxMenuTier) maxMenuTier = t;
            }
            double avgStars = totalStars / menuDishes.size();
            double score = (restaurantTier * 0.55) + (avgStars * 0.35) + (maxMenuTier * 0.10);
            effTier = Math.clamp((int) Math.round(score), 1, 5);
            // Tier 1-3 restaurants are strictly limited from inflating customer tiers from menu alone
            if (restaurantTier <= 3) {
                effTier = Math.min(restaurantTier, effTier);
            }

            // Special food attraction: only in advanced restaurants (Tier 4+) can high-tier delicacies attract VIP customers
            if (restaurantTier >= 4 && maxMenuTier >= 4 && random.nextInt(100) < (maxMenuTier == 5 ? 15 : 8)) {
                return maxMenuTier;
            }
        }

        int roll = random.nextInt(100);
        switch (effTier) {
            case 5:
                // 1★ (5%), 2★ (20%), 3★ (40%), 4★ (30%), 5★ (5% VIP)
                if (roll < 5) return 5;
                if (roll < 35) return 4;
                if (roll < 75) return 3;
                if (roll < 95) return 2;
                return 1;
            case 4:
                // 1★ (10%), 2★ (30%), 3★ (40%), 4★ (18%), 5★ (2%)
                if (roll < 2) return 5;
                if (roll < 20) return 4;
                if (roll < 60) return 3;
                if (roll < 90) return 2;
                return 1;
            case 3:
                // Tier 3 restaurant: significantly reduced 3★+ customers (3★ = 6%, 4★ = 1%)
                if (roll < 1) return 4;
                if (roll < 7) return 3;
                if (roll < 52) return 2;
                return 1;
            case 2:
                // Tier 2 restaurant: significantly reduced 3★ customers (3★ = 2%, 4★+ = 0%)
                if (roll < 2) return 3;
                if (roll < 42) return 2;
                return 1;
            case 1:
            default:
                // Tier 1 restaurant: 1★ (90%), 2★ (10%), 3★+ (0%)
                if (roll < 10) return 2;
                return 1;
        }
    }

    public static int selectFoodTierForCustomer(int customerTier, RandomSource random) {
        int cTier = Math.clamp(customerTier, 1, 5);
        int[] weights = new int[5]; // index 0 = tier 1, index 4 = tier 5
        int totalWeight = 0;

        for (int t = 1; t <= 5; t++) {
            if (t > cTier) {
                weights[t - 1] = 0; // Customers NEVER order above their own star tier
            } else if (t == cTier) {
                weights[t - 1] = 70; // 70% weight for their exact star tier
            } else if (t == cTier - 1) {
                weights[t - 1] = 20; // 20% weight for 1 tier below
            } else {
                weights[t - 1] = 10; // 10% weight for 2+ tiers below
            }
            totalWeight += weights[t - 1];
        }

        if (totalWeight <= 0) return cTier;

        int roll = random.nextInt(totalWeight);
        int cumulative = 0;
        for (int t = 1; t <= 5; t++) {
            cumulative += weights[t - 1];
            if (roll < cumulative) {
                return t;
            }
        }
        return cTier;
    }

    public static Item selectDishForCustomer(int customerTier, List<Item> preferredDishes, RandomSource random) {
        if (preferredDishes == null || preferredDishes.isEmpty()) {
            return Items.BREAD;
        }

        int cTier = Math.clamp(customerTier, 1, 5);
        int targetTier = selectFoodTierForCustomer(cTier, random);

        // Filter dishes that do not exceed customer's star tier
        List<Item> eligible = new ArrayList<>();
        List<Item> exactMatches = new ArrayList<>();
        for (Item item : preferredDishes) {
            int tier = getFoodTier(item);
            if (tier <= cTier) {
                eligible.add(item);
                if (tier == targetTier) {
                    exactMatches.add(item);
                }
            }
        }

        if (!exactMatches.isEmpty()) {
            return exactMatches.get(random.nextInt(exactMatches.size()));
        }

        // If no exact match for targetTier, pick the closest dish <= customerTier
        if (!eligible.isEmpty()) {
            List<Item> closestMatches = new ArrayList<>();
            int bestDiff = 999;
            for (Item item : eligible) {
                int diff = Math.abs(getFoodTier(item) - targetTier);
                if (diff < bestDiff) {
                    bestDiff = diff;
                    closestMatches.clear();
                    closestMatches.add(item);
                } else if (diff == bestDiff) {
                    closestMatches.add(item);
                }
            }
            if (!closestMatches.isEmpty()) {
                return closestMatches.get(random.nextInt(closestMatches.size()));
            }
            return eligible.get(random.nextInt(eligible.size()));
        }

        // Fallback if the menu only contains dishes higher than customerTier: pick the lowest-tier dish on the menu
        List<Item> lowestTierDishes = new ArrayList<>();
        int minTier = 999;
        for (Item item : preferredDishes) {
            int tier = getFoodTier(item);
            if (tier < minTier) {
                minTier = tier;
                lowestTierDishes.clear();
                lowestTierDishes.add(item);
            } else if (tier == minTier) {
                lowestTierDishes.add(item);
            }
        }
        if (!lowestTierDishes.isEmpty()) {
            return lowestTierDishes.get(random.nextInt(lowestTierDishes.size()));
        }
        return preferredDishes.get(0);
    }

    private static List<Item> s_AllFoodsCache = null;

    public static List<Item> getAllRegisteredFoods() {
        if (s_AllFoodsCache == null) {
            List<Item> foods = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (item != Items.AIR && item.components().has(DataComponents.FOOD)) {
                    foods.add(item);
                }
            }
            s_AllFoodsCache = foods;
        }
        return s_AllFoodsCache;
    }

    public static List<Item> getFoodsOfTier(int tier) {
        List<Item> result = new ArrayList<>();
        for (Item item : getAllRegisteredFoods()) {
            if (getFoodTier(item) == tier) {
                result.add(item);
            }
        }
        return result;
    }

    public static Item selectDishFromMenuOrPool(int customerTier, List<Item> menuDishes, List<Item> fallbackDishes, RandomSource random, boolean[] outIsOffMenu) {
        if (outIsOffMenu != null && outIsOffMenu.length > 0) {
            outIsOffMenu[0] = false;
        }

        if (menuDishes != null && !menuDishes.isEmpty()) {
            // 5% chance for customers to request an off-menu dish strictly locked to <= customerTier
            if (random.nextInt(100) < 5) {
                int cTier = Math.clamp(customerTier, 1, 5);
                int targetTier = selectFoodTierForCustomer(cTier, random);
                List<Item> exactOffMenu = new ArrayList<>();
                List<Item> eligibleOffMenu = new ArrayList<>();
                for (Item food : getAllRegisteredFoods()) {
                    if (menuDishes.contains(food)) continue;
                    if (isRawIngredient(food) || food == Items.PUFFERFISH || food.builtInRegistryHolder().is(ModTags.Items.RAW_INGREDIENTS)) {
                        continue;
                    }
                    int t = getFoodTier(food);
                    if (t <= cTier) {
                        eligibleOffMenu.add(food);
                        if (t == targetTier) {
                            exactOffMenu.add(food);
                        }
                    }
                }
                List<Item> pool = !exactOffMenu.isEmpty() ? exactOffMenu : eligibleOffMenu;
                if (!pool.isEmpty()) {
                    if (outIsOffMenu != null && outIsOffMenu.length > 0) {
                        outIsOffMenu[0] = true;
                    }
                    return pool.get(random.nextInt(pool.size()));
                }
            }
            return selectDishForCustomer(customerTier, menuDishes, random);
        }

        // When restaurant has no custom menu, merge fallback dishes with modded foods pool so modded dishes are served
        List<Item> combined = new ArrayList<>();
        if (fallbackDishes != null) {
            combined.addAll(fallbackDishes);
        }
        List<Item> tierFoods = getFoodsOfTier(customerTier);
        if (!tierFoods.isEmpty()) {
            for (int i = 0; i < Math.min(5, tierFoods.size()); i++) {
                Item modded = tierFoods.get(random.nextInt(tierFoods.size()));
                if (!combined.contains(modded)) {
                    combined.add(modded);
                }
            }
        }
        return selectDishForCustomer(customerTier, combined, random);
    }
}
