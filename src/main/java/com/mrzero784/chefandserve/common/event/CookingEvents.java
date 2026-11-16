package com.mrzero784.chefandserve.common.event;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.attachment.ModAttachments;
import com.mrzero784.chefandserve.common.component.ChefFoodData;
import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.proficiency.CookingCategory;
import com.mrzero784.chefandserve.common.proficiency.FoodProficiencyHelper;
import com.mrzero784.chefandserve.common.proficiency.PlayerCookingProficiency;
import com.mrzero784.chefandserve.common.tag.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = ChefAndServe.MOD_ID)
public class CookingEvents {

    private static final Map<UUID, Long> RECENT_COOKING_INTERACTION = new HashMap<>();
    private static final Map<UUID, Set<Integer>> PRE_INTERACT_UNSTAMPED_SLOTS = new HashMap<>();

    @SubscribeEvent
    public static void onItemSmelted(PlayerEvent.ItemSmeltedEvent event) {
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide) return;

        ItemStack stack = event.getSmelting();
        net.minecraft.world.item.Item targetItem = (stack != null && stack.getItem() != net.minecraft.world.item.Items.AIR) ? stack.getItem() : net.minecraft.world.item.Items.AIR;

        // 1. Process direct stack on cursor (normal click)
        if (stack != null && !stack.isEmpty()) {
            processCookedStack(player, stack, 10, false);
        }

        // 2. Process bulk / Shift-smelted items moved directly into player inventory
        if (targetItem != net.minecraft.world.item.Items.AIR) {
            stampMatchingInventoryFood(player, targetItem, 10, false);
        }
    }

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide) return;

        ItemStack stack = event.getCrafting();
        net.minecraft.world.item.Item targetItem = (stack != null && stack.getItem() != net.minecraft.world.item.Items.AIR) ? stack.getItem() : net.minecraft.world.item.Items.AIR;

        // 1. Process direct stack on cursor (normal click)
        if (stack != null && !stack.isEmpty()) {
            processCookedStack(player, stack, 15, true);
        }

        // 2. Process bulk / Shift-crafted items moved directly into player inventory
        if (targetItem != net.minecraft.world.item.Items.AIR) {
            stampMatchingInventoryFood(player, targetItem, 15, true);
        } else {
            // General fallback: scan inventory for any newly arrived unstamped food
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack invStack = player.getInventory().getItem(i);
                if (!invStack.isEmpty() && !invStack.has(ModDataComponents.CHEF_FOOD) && FoodProficiencyHelper.getCategoryForItem(invStack).isPresent()) {
                    processCookedStack(player, invStack, 15, true);
                }
            }
        }
    }

    public static void stampMatchingInventoryFood(Player player, net.minecraft.world.item.Item targetItem, int xpPerItem, boolean allowDoublePortion) {
        if (targetItem == null || targetItem == net.minecraft.world.item.Items.AIR) return;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack invStack = player.getInventory().getItem(i);
            if (!invStack.isEmpty() && invStack.getItem() == targetItem && !invStack.has(ModDataComponents.CHEF_FOOD)) {
                if (FoodProficiencyHelper.getCategoryForItem(invStack).isPresent()) {
                    processCookedStack(player, invStack, xpPerItem, allowDoublePortion);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        if (player == null || level.isClientSide) return;

        BlockState state = level.getBlockState(event.getPos());
        if (isCookingBlock(state)) {
            RECENT_COOKING_INTERACTION.put(player.getUUID(), level.getGameTime());

            // Snapshot slots that already had unstamped food BEFORE interacting with the cooking block
            Set<Integer> unstampedSlots = new HashSet<>();
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack s = player.getInventory().getItem(i);
                if (!s.isEmpty() && !s.has(ModDataComponents.CHEF_FOOD) && FoodProficiencyHelper.getCategoryForItem(s).isPresent()) {
                    unstampedSlots.add(i);
                }
            }
            PRE_INTERACT_UNSTAMPED_SLOTS.put(player.getUUID(), unstampedSlots);
        }
    }

    @SubscribeEvent
    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        Player player = event.getPlayer();
        if (player == null || player.level().isClientSide) return;

        ItemEntity itemEntity = event.getItemEntity();
        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty() || stack.has(ModDataComponents.CHEF_FOOD)) return;

        boolean recentInteract = isRecentlyCooking(player, 25);
        boolean nearCookingBlock = itemEntity.getAge() <= 20 && isNearCookingBlock(player.level(), itemEntity.blockPosition());

        if (recentInteract || nearCookingBlock) {
            processCookedStack(player, stack, 15, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide) return;

        boolean recentBlockCook = isRecentlyCooking(player, 5);
        boolean cookingGuiOpen = isCookingContainerOpen(player);

        if (!recentBlockCook && !cookingGuiOpen) {
            return;
        }

        Set<Integer> ignoredSlots = PRE_INTERACT_UNSTAMPED_SLOTS.getOrDefault(player.getUUID(), Set.of());

        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (recentBlockCook && ignoredSlots.contains(i)) {
                continue;
            }
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && !stack.has(ModDataComponents.CHEF_FOOD)) {
                if (FoodProficiencyHelper.getCategoryForItem(stack).isPresent()) {
                    processCookedStack(player, stack, 15, true);
                }
            }
        }

        // Also check cursor item when using a modded cooking GUI
        if (cookingGuiOpen && player.containerMenu != null) {
            ItemStack carried = player.containerMenu.getCarried();
            if (!carried.isEmpty() && !carried.has(ModDataComponents.CHEF_FOOD)) {
                if (FoodProficiencyHelper.getCategoryForItem(carried).isPresent()) {
                    processCookedStack(player, carried, 15, false);
                }
            }
        }
    }

    public static void processCookedStack(Player player, ItemStack stack, int baseXpPerItem, boolean allowDoublePortion) {
        if (stack.isEmpty() || stack.has(ModDataComponents.CHEF_FOOD)) return;

        Optional<CookingCategory> categoryOpt = FoodProficiencyHelper.getCategoryForItem(stack);
        if (categoryOpt.isEmpty()) return;

        PlayerCookingProficiency proficiency = player.getData(ModAttachments.COOKING_PROFICIENCY);
        CookingCategory category = categoryOpt.get();

        int stars = proficiency.rollStarTier(category, player.getRandom());
        stack.set(ModDataComponents.CHEF_FOOD, new ChefFoodData(stars));

        // Award XP
        ResourceLocation dishId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        int xpPerItem = (category == CookingCategory.GOLDEN_ALCHEMY) ? Math.max(baseXpPerItem, 30) : baseXpPerItem;
        int xpGain = xpPerItem * Math.max(1, stack.getCount());
        boolean leveledUp = proficiency.addXp(category, xpGain);
        proficiency.incrementDish(dishId, stack.getCount());

        // Perk: Lv 7+ Double Portion (15% chance to give 1 bonus item)
        if (allowDoublePortion && proficiency.getLevel(category) >= 7 && player.getRandom().nextFloat() < 0.15f) {
            ItemStack bonus = stack.copy();
            bonus.setCount(1);
            if (!player.getInventory().add(bonus)) {
                player.drop(bonus, false);
            }
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(Component.translatable("message.chefandserve.double_portion"));
            }
        }

        if (leveledUp && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(Component.translatable("message.chefandserve.level_up",
                    category.getDisplayName(), proficiency.getLevel(category)));
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.2f);
        }
    }

    public static boolean isCookingBlock(BlockState state) {
        if (state.isAir()) return false;
        if (state.is(ModTags.Blocks.COOKING_BLOCKS)) return true;

        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String namespace = id.getNamespace();
        String path = id.getPath().toLowerCase();

        if (namespace.equals("kaleidoscope_cookery") || namespace.equals("kaleidoscope_japanese_food") || namespace.equals("farmersdelight")) {
            // Exclude furniture like chairs/tables/stools
            if (!path.contains("chair") && !path.contains("stool") && !path.contains("table") && !path.contains("bench")) {
                return true;
            }
        }

        return path.contains("pot") || path.contains("stockpot") || path.contains("steamer") ||
               path.contains("spit") || path.contains("teapot") || path.contains("skillet") ||
               path.contains("oven") || path.contains("grill") || path.contains("cooking") ||
               path.contains("sushi") || path.contains("tamagoyaki") || path.contains("bamboo_tray") ||
               path.contains("fryer") || path.contains("wok");
    }

    private static boolean isRecentlyCooking(Player player, int maxAgeTicks) {
        Long lastTick = RECENT_COOKING_INTERACTION.get(player.getUUID());
        if (lastTick == null) return false;
        return (player.level().getGameTime() - lastTick) <= maxAgeTicks;
    }

    private static boolean isNearCookingBlock(Level level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            if (isCookingBlock(level.getBlockState(pos))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isCookingContainerOpen(Player player) {
        if (player.containerMenu == null || player.containerMenu == player.inventoryMenu) {
            return false;
        }
        String menuClass = player.containerMenu.getClass().getSimpleName().toLowerCase();
        return menuClass.contains("cook") || menuClass.contains("pot") || menuClass.contains("oven") ||
               menuClass.contains("skillet") || menuClass.contains("kitchen") || menuClass.contains("steamer") ||
               menuClass.contains("kettle") || menuClass.contains("stove");
    }

    @SubscribeEvent
    public static void onEatFood(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.level().isClientSide) return;

        ItemStack stack = event.getItem();
        if (stack.isEmpty() || !stack.has(ModDataComponents.CHEF_FOOD)) return;

        ChefFoodData data = stack.get(ModDataComponents.CHEF_FOOD);
        if (data != null) {
            FoodProficiencyHelper.applyEatingEffects(player, stack, data);
        }
    }
}
