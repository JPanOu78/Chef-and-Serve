package com.mrzero784.chefandserve.common.util;

import com.mrzero784.chefandserve.common.config.ChefServerConfig;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class RestaurantUpgradeHelper {

    public record UpgradeCost(Item item, int count) {}

    public static List<UpgradeCost> getUpgradeCosts(int targetTier) {
        List<UpgradeCost> costs = new ArrayList<>();
        switch (targetTier) {
            case 2 -> {
                int c = ChefServerConfig.TIER_2_COST_EMERALDS.get();
                if (c > 0) costs.add(new UpgradeCost(Items.EMERALD, c));
            }
            case 3 -> {
                int c = ChefServerConfig.TIER_3_COST_EMERALDS.get();
                if (c > 0) costs.add(new UpgradeCost(Items.EMERALD, c));
            }
            case 4 -> {
                int c = ChefServerConfig.TIER_4_COST_EMERALD_BLOCKS.get();
                if (c > 0) costs.add(new UpgradeCost(Items.EMERALD_BLOCK, c));
            }
            case 5 -> {
                int blocks = ChefServerConfig.TIER_5_COST_EMERALD_BLOCKS.get();
                if (blocks > 0) costs.add(new UpgradeCost(Items.EMERALD_BLOCK, blocks));
                int neth = ChefServerConfig.TIER_5_COST_NETHERITE.get();
                if (neth > 0) costs.add(new UpgradeCost(Items.NETHERITE_INGOT, neth));
            }
        }
        return costs;
    }

    public static int countItem(Inventory inv, Item item) {
        if (inv == null || item == null) return 0;
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static boolean canAffordUpgrade(Player player, int targetTier) {
        if (player == null) return true;
        if (player.isCreative()) return true;
        for (UpgradeCost cost : getUpgradeCosts(targetTier)) {
            if (cost.count() <= 0) continue;
            if (countItem(player.getInventory(), cost.item()) < cost.count()) {
                return false;
            }
        }
        return true;
    }

    public static boolean consumeUpgradeCosts(Player player, int targetTier) {
        if (player == null) return true;
        if (player.isCreative()) return true;
        if (!canAffordUpgrade(player, targetTier)) return false;

        for (UpgradeCost cost : getUpgradeCosts(targetTier)) {
            if (cost.count() <= 0) continue;
            consumeItem(player.getInventory(), cost.item(), cost.count());
        }
        return true;
    }

    public static void consumeItem(Inventory inv, Item item, int count) {
        if (inv == null || item == null) return;
        int remaining = count;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                int take = Math.min(stack.getCount(), remaining);
                stack.shrink(take);
                remaining -= take;
                if (remaining <= 0) break;
            }
        }
    }
}
