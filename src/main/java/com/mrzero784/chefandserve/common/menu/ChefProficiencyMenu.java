package com.mrzero784.chefandserve.common.menu;

import com.mrzero784.chefandserve.common.proficiency.CookingCategory;
import com.mrzero784.chefandserve.common.proficiency.PlayerCookingProficiency;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ChefProficiencyMenu extends AbstractContainerMenu {

    public record DishRecord(ResourceLocation itemId, int count) {}

    private final Map<CookingCategory, Integer> categoryXp = new EnumMap<>(CookingCategory.class);
    private final int totalDishesCooked;
    private final List<DishRecord> topDishes = new ArrayList<>();

    // Client-side constructor
    public ChefProficiencyMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        super(ModMenuTypes.CHEF_PROFICIENCY_MENU.get(), containerId);

        for (CookingCategory cat : CookingCategory.values()) {
            categoryXp.put(cat, extraData.readVarInt());
        }
        this.totalDishesCooked = extraData.readVarInt();
        int topCount = extraData.readVarInt();
        for (int i = 0; i < topCount; i++) {
            ResourceLocation id = extraData.readResourceLocation();
            int count = extraData.readVarInt();
            topDishes.add(new DishRecord(id, count));
        }
    }

    // Server-side constructor
    public ChefProficiencyMenu(int containerId, Inventory playerInventory, PlayerCookingProficiency proficiency) {
        super(ModMenuTypes.CHEF_PROFICIENCY_MENU.get(), containerId);
        for (CookingCategory cat : CookingCategory.values()) {
            categoryXp.put(cat, proficiency.getXp(cat));
        }
        this.totalDishesCooked = proficiency.getTotalDishesCooked();
        this.topDishes.addAll(extractTopDishes(proficiency));
    }

    public static void writeData(FriendlyByteBuf buf, PlayerCookingProficiency proficiency) {
        for (CookingCategory cat : CookingCategory.values()) {
            buf.writeVarInt(proficiency.getXp(cat));
        }
        buf.writeVarInt(proficiency.getTotalDishesCooked());
        List<DishRecord> top = extractTopDishes(proficiency);
        buf.writeVarInt(top.size());
        for (DishRecord record : top) {
            buf.writeResourceLocation(record.itemId());
            buf.writeVarInt(record.count());
        }
    }

    private static List<DishRecord> extractTopDishes(PlayerCookingProficiency proficiency) {
        List<DishRecord> list = new ArrayList<>();
        proficiency.getDishMasteryMap().forEach((id, count) -> {
            if (count > 0) {
                list.add(new DishRecord(id, count));
            }
        });
        list.sort((a, b) -> Integer.compare(b.count(), a.count()));
        return list.size() > 5 ? list.subList(0, 5) : list;
    }

    public int getXp(CookingCategory category) {
        return categoryXp.getOrDefault(category, 0);
    }

    public int getLevel(CookingCategory category) {
        int xp = getXp(category);
        for (int lv = PlayerCookingProficiency.LEVEL_THRESHOLDS.length; lv >= 1; lv--) {
            if (xp >= PlayerCookingProficiency.LEVEL_THRESHOLDS[lv - 1]) {
                return lv;
            }
        }
        return 1;
    }

    public int getTotalDishesCooked() {
        return totalDishesCooked;
    }

    public List<DishRecord> getTopDishes() {
        return topDishes;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}

