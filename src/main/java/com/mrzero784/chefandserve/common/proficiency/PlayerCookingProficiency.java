package com.mrzero784.chefandserve.common.proficiency;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public class PlayerCookingProficiency {

    public static final int[] LEVEL_THRESHOLDS = {
            0,      // Lv 1
            100,    // Lv 2
            250,    // Lv 3
            500,    // Lv 4
            900,    // Lv 5
            1500,   // Lv 6
            2300,   // Lv 7
            3300,   // Lv 8
            4600,   // Lv 9
            6200    // Lv 10
    };

    private final Map<CookingCategory, Integer> categoryXp;
    private final Map<ResourceLocation, Integer> dishMastery;

    public static final Codec<PlayerCookingProficiency> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.unboundedMap(Codec.STRING, Codec.INT)
                            .xmap(
                                    map -> {
                                        Map<CookingCategory, Integer> res = new EnumMap<>(CookingCategory.class);
                                        map.forEach((k, v) -> {
                                            try {
                                                res.put(CookingCategory.valueOf(k), v);
                                            } catch (Exception ignored) {}
                                        });
                                        return res;
                                    },
                                    map -> {
                                        Map<String, Integer> res = new HashMap<>();
                                        map.forEach((k, v) -> res.put(k.name(), v));
                                        return res;
                                    }
                            ).fieldOf("categories").forGetter(p -> p.categoryXp),
                    Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT)
                            .fieldOf("dish_mastery").forGetter(p -> p.dishMastery)
            ).apply(instance, PlayerCookingProficiency::new)
    );

    public PlayerCookingProficiency() {
        this(new EnumMap<>(CookingCategory.class), new HashMap<>());
    }

    public PlayerCookingProficiency(Map<CookingCategory, Integer> categoryXp, Map<ResourceLocation, Integer> dishMastery) {
        this.categoryXp = new EnumMap<>(CookingCategory.class);
        this.categoryXp.putAll(categoryXp);
        this.dishMastery = new HashMap<>(dishMastery);
    }

    public int getXp(CookingCategory category) {
        return categoryXp.getOrDefault(category, 0);
    }

    public int getLevel(CookingCategory category) {
        int xp = getXp(category);
        for (int lv = LEVEL_THRESHOLDS.length; lv >= 1; lv--) {
            if (xp >= LEVEL_THRESHOLDS[lv - 1]) {
                return lv;
            }
        }
        return 1;
    }

    public static int getThresholdForLevel(int level) {
        int idx = Math.clamp(level - 1, 0, LEVEL_THRESHOLDS.length - 1);
        return LEVEL_THRESHOLDS[idx];
    }

    public int getNextLevelThreshold(CookingCategory category) {
        int lv = getLevel(category);
        if (lv >= LEVEL_THRESHOLDS.length) {
            return LEVEL_THRESHOLDS[LEVEL_THRESHOLDS.length - 1];
        }
        return LEVEL_THRESHOLDS[lv];
    }

    public int getTotalDishesCooked() {
        int total = 0;
        for (int count : dishMastery.values()) {
            total += count;
        }
        return total;
    }

    public Map<ResourceLocation, Integer> getDishMasteryMap() {
        return dishMastery;
    }

    public boolean addXp(CookingCategory category, int amount) {
        int oldLevel = getLevel(category);
        int currentXp = getXp(category);
        categoryXp.put(category, currentXp + amount);
        int newLevel = getLevel(category);
        return newLevel > oldLevel;
    }

    public int getDishCount(ResourceLocation dishId) {
        return dishMastery.getOrDefault(dishId, 0);
    }

    public void incrementDish(ResourceLocation dishId, int count) {
        dishMastery.put(dishId, getDishCount(dishId) + count);
    }

    public static String getStarOddsDescription(int level) {
        if (level <= 2) {
            return "1★: 75% | 2★: 20% | 3★: 5%";
        } else if (level <= 4) {
            return "1★: 40% | 2★: 45% | 3★: 12% | 4★: 3%";
        } else if (level <= 6) {
            return "1★: 15% | 2★: 40% | 3★: 35% | 4★: 9% | 5★: 1%";
        } else if (level <= 8) {
            return "2★: 25% | 3★: 45% | 4★: 25% | 5★: 5%";
        } else if (level == 9) {
            return "2★: 10% | 3★: 35% | 4★: 40% | 5★: 15%";
        } else {
            return "3★: 25% | 4★: 45% | 5★: 30%";
        }
    }

    public int rollStarTier(CookingCategory category, RandomSource random) {
        int level = getLevel(category);
        int roll = random.nextInt(100); // 0..99

        if (level <= 2) {
            if (roll < 75) return 1;
            if (roll < 95) return 2;
            return 3;
        } else if (level <= 4) {
            if (roll < 40) return 1;
            if (roll < 85) return 2;
            if (roll < 97) return 3;
            return 4;
        } else if (level <= 6) {
            if (roll < 15) return 1;
            if (roll < 55) return 2;
            if (roll < 90) return 3;
            if (roll < 99) return 4;
            return 5;
        } else if (level <= 8) {
            if (roll < 25) return 2;
            if (roll < 70) return 3;
            if (roll < 95) return 4;
            return 5;
        } else if (level == 9) {
            if (roll < 10) return 2;
            if (roll < 45) return 3;
            if (roll < 85) return 4;
            return 5;
        } else {
            if (roll < 25) return 3;
            if (roll < 70) return 4;
            return 5;
        }
    }
}
