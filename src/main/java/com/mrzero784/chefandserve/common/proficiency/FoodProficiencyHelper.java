package com.mrzero784.chefandserve.common.proficiency;

import com.mrzero784.chefandserve.common.compat.MinecoloniesCompat;
import com.mrzero784.chefandserve.common.component.ChefFoodData;
import com.mrzero784.chefandserve.common.tag.ModTags;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FoodProficiencyHelper {

    public static Optional<CookingCategory> getCategoryForItem(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();

        // 0. Exclude raw ingredients explicitly
        if (stack.is(ModTags.Items.RAW_INGREDIENTS)) {
            return Optional.empty();
        }

        // 1. Check data-driven category item tags first (supports Kaleidoscope Cookery & any future mod via tags)
        if (stack.is(ModTags.Items.CATEGORY_GOLDEN_ALCHEMY)) {
            return Optional.of(CookingCategory.GOLDEN_ALCHEMY);
        }
        if (stack.is(ModTags.Items.CATEGORY_STEWING_BOILING)) {
            return Optional.of(CookingCategory.STEWING_BOILING);
        }
        if (stack.is(ModTags.Items.CATEGORY_BAKING_PASTRY)) {
            return Optional.of(CookingCategory.BAKING_PASTRY);
        }
        if (stack.is(ModTags.Items.CATEGORY_ROASTING_SMOKING)) {
            return Optional.of(CookingCategory.ROASTING_SMOKING);
        }

        Item item = stack.getItem();

        // 2. Hardcoded vanilla safety checks (in case tags haven't bound yet in early lifecycle)
        if (item == Items.GOLDEN_CARROT || item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE || item == Items.HONEY_BOTTLE) {
            return Optional.of(CookingCategory.GOLDEN_ALCHEMY);
        }
        if (item == Items.MUSHROOM_STEW || item == Items.BEETROOT_SOUP || item == Items.RABBIT_STEW || item == Items.SUSPICIOUS_STEW) {
            return Optional.of(CookingCategory.STEWING_BOILING);
        }
        if (item == Items.BREAD || item == Items.COOKIE || item == Items.PUMPKIN_PIE || item == Items.CAKE) {
            return Optional.of(CookingCategory.BAKING_PASTRY);
        }
        if (item == Items.COOKED_BEEF || item == Items.COOKED_PORKCHOP || item == Items.COOKED_MUTTON ||
            item == Items.COOKED_CHICKEN || item == Items.COOKED_RABBIT || item == Items.COOKED_COD ||
            item == Items.COOKED_SALMON || item == Items.BAKED_POTATO || item == Items.DRIED_KELP) {
            return Optional.of(CookingCategory.ROASTING_SMOKING);
        }

        // 3. Automatic fallback for other modded foods
        if (stack.has(DataComponents.FOOD) || stack.is(ModTags.Items.MENU_ALL_DISHES)) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            String path = id.getPath().toLowerCase();

            // Skip raw meats/crops/seeds
            if (path.startsWith("raw_") || path.contains("_raw") || path.endsWith("_seed") || path.endsWith("_seeds")) {
                return Optional.empty();
            }

            if (path.contains("stew") || path.contains("soup") || path.contains("boiled") ||
                path.contains("curry") || path.contains("noodle") || path.contains("congee") || path.contains("tea")) {
                return Optional.of(CookingCategory.STEWING_BOILING);
            } else if (path.contains("bread") || path.contains("pie") || path.contains("cake") ||
                       path.contains("cookie") || path.contains("pastry") || path.contains("baozi") ||
                       path.contains("mantou") || path.contains("dumpling") || path.contains("sushi") ||
                       path.contains("burger") || path.contains("zongzi") || path.contains("samsa")) {
                return Optional.of(CookingCategory.BAKING_PASTRY);
            } else if (path.contains("golden") || path.contains("gold_") || path.contains("honey") ||
                       path.contains("crystal_") || path.contains("blaze_") || path.contains("frost_") ||
                       path.contains("buddha")) {
                return Optional.of(CookingCategory.GOLDEN_ALCHEMY);
            } else {
                return Optional.of(CookingCategory.ROASTING_SMOKING);
            }
        }

        return Optional.empty();
    }

    public static List<Item> getItemsFromTag(TagKey<Item> tagKey) {
        List<Item> result = new ArrayList<>();
        Optional<HolderSet.Named<Item>> tagOpt = BuiltInRegistries.ITEM.getTag(tagKey);
        if (tagOpt.isPresent()) {
            for (Holder<Item> holder : tagOpt.get()) {
                Item item = holder.value();
                if (item != Items.AIR) {
                    result.add(item);
                }
            }
        }
        return result;
    }

    public static TagKey<Item> getProfessionMenuTag(LivingEntity entity) {
        if (ModList.get().isLoaded("minecolonies") && MinecoloniesCompat.isCitizen(entity)) {
            return MinecoloniesCompat.getCitizenProfessionMenuTag(entity);
        }
        if (entity instanceof VillagerDataHolder holder) {
            VillagerProfession prof = holder.getVillagerData().getProfession();
            ResourceLocation profId = BuiltInRegistries.VILLAGER_PROFESSION.getKey(prof);
            String path = profId != null ? profId.getPath().toLowerCase() : "none";

            return switch (path) {
                case "farmer", "fletcher" -> ModTags.Items.PROFESSION_FARMER;
                case "fisherman" -> ModTags.Items.PROFESSION_FISHERMAN;
                case "butcher", "leatherworker" -> ModTags.Items.PROFESSION_BUTCHER;
                case "shepherd" -> ModTags.Items.PROFESSION_SHEPHERD;
                case "cleric", "cultist" -> ModTags.Items.PROFESSION_CLERIC;
                case "armorer", "weaponsmith", "toolsmith", "mason",
                     "guard", "archer", "mercenary", "adventurer", "outlaw" -> ModTags.Items.PROFESSION_SMITH_GUARD;
                default -> ModTags.Items.PROFESSION_SCHOLAR;
            };
        }
        return ModTags.Items.MENU_ALL_DISHES;
    }

    public static List<Item> getPreferredDishesForVillager(LivingEntity entity) {
        TagKey<Item> profTag = getProfessionMenuTag(entity);
        List<Item> dishes = getItemsFromTag(profTag);
        if (dishes.isEmpty()) {
            dishes = getItemsFromTag(ModTags.Items.MENU_ALL_DISHES);
        }
        if (dishes.isEmpty()) {
            dishes = List.of(Items.BREAD, Items.COOKED_BEEF, Items.COOKED_SALMON, Items.PUMPKIN_PIE, Items.MUSHROOM_STEW);
        }
        return dishes;
    }

    public static List<Item> getRewardItemsForVillager(LivingEntity entity) {
        if (ModList.get().isLoaded("minecolonies") && MinecoloniesCompat.isCitizen(entity)) {
            TagKey<Item> tag = MinecoloniesCompat.getCitizenProfessionMenuTag(entity);
            if (tag == ModTags.Items.PROFESSION_FARMER) {
                return List.of(Items.EMERALD, Items.EMERALD, Items.GOLDEN_CARROT, Items.HONEY_BOTTLE, Items.ENCHANTED_GOLDEN_APPLE);
            } else if (tag == ModTags.Items.PROFESSION_FISHERMAN) {
                return List.of(Items.EMERALD, Items.EMERALD, Items.PRISMARINE_CRYSTALS, Items.NAUTILUS_SHELL, Items.HEART_OF_THE_SEA);
            } else if (tag == ModTags.Items.PROFESSION_BUTCHER || tag == ModTags.Items.PROFESSION_SHEPHERD) {
                return List.of(Items.EMERALD, Items.EMERALD, Items.LEATHER, Items.RABBIT_FOOT, Items.EMERALD_BLOCK);
            } else if (tag == ModTags.Items.PROFESSION_CLERIC) {
                return List.of(Items.EMERALD, Items.EXPERIENCE_BOTTLE, Items.ENDER_PEARL, Items.BLAZE_POWDER, Items.TOTEM_OF_UNDYING);
            } else if (tag == ModTags.Items.PROFESSION_SMITH_GUARD) {
                return List.of(Items.EMERALD, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.NETHERITE_SCRAP);
            } else {
                return List.of(Items.EMERALD, Items.EMERALD, Items.BOOK, Items.AMETHYST_SHARD, Items.NAME_TAG);
            }
        }
        if (entity instanceof VillagerDataHolder holder) {
            VillagerProfession prof = holder.getVillagerData().getProfession();
            ResourceLocation profId = BuiltInRegistries.VILLAGER_PROFESSION.getKey(prof);
            String path = profId != null ? profId.getPath().toLowerCase() : "none";

            return switch (path) {
                case "farmer", "fletcher" -> List.of(Items.EMERALD, Items.EMERALD, Items.GOLDEN_CARROT, Items.HONEY_BOTTLE, Items.ENCHANTED_GOLDEN_APPLE);
                case "fisherman" -> List.of(Items.EMERALD, Items.EMERALD, Items.PRISMARINE_CRYSTALS, Items.NAUTILUS_SHELL, Items.HEART_OF_THE_SEA);
                case "butcher", "leatherworker", "shepherd" -> List.of(Items.EMERALD, Items.EMERALD, Items.LEATHER, Items.RABBIT_FOOT, Items.EMERALD_BLOCK);
                case "cleric", "cultist" -> List.of(Items.EMERALD, Items.EXPERIENCE_BOTTLE, Items.ENDER_PEARL, Items.BLAZE_POWDER, Items.TOTEM_OF_UNDYING);
                case "armorer", "weaponsmith", "toolsmith", "mason",
                     "guard", "archer", "mercenary", "adventurer", "outlaw" -> List.of(Items.EMERALD, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.NETHERITE_SCRAP);
                default -> List.of(Items.EMERALD, Items.EMERALD, Items.BOOK, Items.AMETHYST_SHARD, Items.NAME_TAG);
            };
        }
        return List.of(Items.EMERALD, Items.GOLD_INGOT, Items.DIAMOND);
    }

    public static String getProfessionDisplayName(LivingEntity entity) {
        if (ModList.get().isLoaded("minecolonies") && MinecoloniesCompat.isCitizen(entity)) {
            return MinecoloniesCompat.getCitizenProfessionDisplayName(entity);
        }
        if (entity instanceof VillagerDataHolder holder) {
            VillagerProfession prof = holder.getVillagerData().getProfession();
            ResourceLocation profId = BuiltInRegistries.VILLAGER_PROFESSION.getKey(prof);
            if (profId != null && !profId.getPath().equals("none")) {
                String raw = profId.getPath().replace('_', ' ');
                return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
            }
            return "Villager";
        }
        return "Guest";
    }

    public static void applyEatingEffects(Player player, ItemStack stack, ChefFoodData foodData) {
        int stars = foodData.starTier();

        // Calculate duration based on stars
        // 1★: 5m (6000), 2★: 10m (12000), 3★: 15m (18000), 4★: 20m (24000), 5★: 30m (36000)
        int finalDurationTicks = switch (stars) {
            case 5 -> 36000;
            case 4 -> 24000;
            case 3 -> 18000;
            case 2 -> 12000;
            default -> 6000;
        };

        // Amplifier: Lv I (0) for 1-2★, Lv II (1) for 3-4★, Lv III (2) for 5★
        int primaryAmp = (stars >= 5) ? 2 : (stars >= 3 ? 1 : 0);

        Optional<CookingCategory> categoryOpt = getCategoryForItem(stack);
        if (categoryOpt.isEmpty()) return;

        CookingCategory category = categoryOpt.get();
        Item item = stack.getItem();

        switch (category) {
            case ROASTING_SMOKING -> {
                if (item == Items.COOKED_COD || item == Items.COOKED_SALMON) {
                    addEffect(player, MobEffects.WATER_BREATHING, finalDurationTicks, 0);
                    if (stars >= 3) {
                        addEffect(player, MobEffects.DOLPHINS_GRACE, finalDurationTicks / 2, 0);
                    }
                } else {
                    addEffect(player, MobEffects.DAMAGE_BOOST, finalDurationTicks, primaryAmp);
                }
                if (stars >= 4) {
                    addEffect(player, MobEffects.DAMAGE_RESISTANCE, finalDurationTicks, 0);
                }
            }
            case STEWING_BOILING -> {
                addEffect(player, MobEffects.REGENERATION, finalDurationTicks, primaryAmp);
                if (stars >= 4) {
                    addEffect(player, MobEffects.DAMAGE_RESISTANCE, finalDurationTicks, 0);
                }
            }
            case BAKING_PASTRY -> {
                addEffect(player, MobEffects.DIG_SPEED, finalDurationTicks, primaryAmp);
                addEffect(player, MobEffects.MOVEMENT_SPEED, finalDurationTicks, primaryAmp);
                if (stars >= 4) {
                    addEffect(player, MobEffects.LUCK, finalDurationTicks, 0);
                }
            }
            case GOLDEN_ALCHEMY -> {
                addEffect(player, MobEffects.NIGHT_VISION, finalDurationTicks, 0);
                addEffect(player, MobEffects.ABSORPTION, finalDurationTicks, primaryAmp + 1);
                if (stars >= 4) {
                    addEffect(player, MobEffects.FIRE_RESISTANCE, finalDurationTicks, 0);
                }
            }
        }

        // Apply bonus hunger / saturation
        float bonusMultiplier = switch (stars) {
            case 5 -> 2.0f;
            case 4 -> 1.75f;
            case 3 -> 1.5f;
            case 2 -> 1.25f;
            default -> 1.0f;
        };

        // Extra saturation reward
        if (bonusMultiplier > 1.0f) {
            float extraSaturation = (bonusMultiplier - 1.0f) * 4.0f;
            player.getFoodData().eat(0, extraSaturation);
        }
    }

    private static void addEffect(Player player, Holder<MobEffect> effect, int duration, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, duration, amplifier, false, true, true));
    }
}
