package com.mrzero784.chefandserve.common.entity;

import com.mrzero784.chefandserve.common.proficiency.FoodProficiencyHelper;
import com.mrzero784.chefandserve.common.tag.ModTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public enum CustomerVariant implements StringRepresentable {
    VILLAGER(0, "villager", "Villager Guest",
            ModTags.Items.PROFESSION_FARMER,
            List.of(Items.BREAD, Items.BAKED_POTATO, Items.MUSHROOM_STEW, Items.BEETROOT_SOUP, Items.COOKIE),
            List.of(Items.EMERALD, Items.PUMPKIN_SEEDS, Items.MELON_SEEDS, Items.COCOA_BEANS, Items.BOOKSHELF, Items.NAME_TAG)
    ),
    PILLAGER(1, "pillager", "Pillager Wanderer",
            ModTags.Items.PROFESSION_SMITH_GUARD,
            List.of(Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_MUTTON, Items.PUMPKIN_PIE, Items.COOKED_CHICKEN),
            List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.EXPERIENCE_BOTTLE, Items.CROSSBOW, Items.TOTEM_OF_UNDYING)
    ),
    ZOMBIE(2, "zombie", "Zombie Diner",
            ModTags.Items.PROFESSION_BUTCHER,
            List.of(Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN, Items.RABBIT_STEW, Items.COOKED_BEEF, Items.BAKED_POTATO),
            List.of(Items.IRON_INGOT, Items.COPPER_INGOT, Items.REDSTONE, Items.LAPIS_LAZULI, Items.DIAMOND)
    ),
    SKELETON(3, "skeleton", "Skeleton Traveler",
            ModTags.Items.PROFESSION_FISHERMAN,
            List.of(Items.MUSHROOM_STEW, Items.COOKED_SALMON, Items.COOKED_COD, Items.BEETROOT_SOUP, Items.COOKIE, Items.PUMPKIN_PIE),
            List.of(Items.AMETHYST_SHARD, Items.QUARTZ, Items.GLOWSTONE_DUST, Items.MUSIC_DISC_CAT, Items.BOW)
    ),
    WITHER_SKELETON(4, "wither_skeleton", "Wither Skeleton VIP",
            ModTags.Items.PROFESSION_CLERIC,
            List.of(Items.GOLDEN_CARROT, Items.GOLDEN_APPLE, Items.RABBIT_STEW, Items.SUSPICIOUS_STEW, Items.PUMPKIN_PIE),
            List.of(Items.BLAZE_ROD, Items.GHAST_TEAR, Items.ENDER_PEARL, Items.GOLD_BLOCK, Items.NETHERITE_SCRAP)
    );

    private final int id;
    private final String name;
    private final String displayName;
    private final TagKey<Item> dishTag;
    private final List<Item> fallbackDishes;
    private final List<Item> rewardItems;

    CustomerVariant(int id, String name, String displayName, TagKey<Item> dishTag, List<Item> fallbackDishes, List<Item> rewardItems) {
        this.id = id;
        this.name = name;
        this.displayName = displayName;
        this.dishTag = dishTag;
        this.fallbackDishes = fallbackDishes;
        this.rewardItems = rewardItems;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<Item> getPreferredDishes() {
        Set<Item> combined = new LinkedHashSet<>(FoodProficiencyHelper.getItemsFromTag(dishTag));
        combined.addAll(fallbackDishes);
        return new ArrayList<>(combined);
    }

    public List<Item> getRewardItems() {
        return rewardItems;
    }

    public static CustomerVariant byId(int id) {
        for (CustomerVariant v : values()) {
            if (v.id == id) return v;
        }
        return VILLAGER;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
