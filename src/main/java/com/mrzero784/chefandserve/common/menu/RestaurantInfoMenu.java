package com.mrzero784.chefandserve.common.menu;

import com.mrzero784.chefandserve.common.block.ShopBellBlockEntity;
import com.mrzero784.chefandserve.common.config.ChefServerConfig;
import com.mrzero784.chefandserve.common.util.RestaurantUpgradeHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public class RestaurantInfoMenu extends AbstractContainerMenu {

    private final BlockPos bellPos;
    private final Inventory playerInventory;
    private String restaurantName;
    private boolean isOpen;
    private int popularity;
    private int restaurantTier;
    private int tableCount;
    private int seatCount;
    private int totalServed;
    private int happyCustomers;
    private int angryCustomers;
    private int reqPopularity;
    private int reqSeats;
    private int menuDishCount;
    private double menuAvgStars;
    private int menuBonusPct;
    private int reqMenuDishesCurrent;
    private int reqMenuDishesNext;
    private int maxMenuDishStar;
    private int reqTotalServed;
    private int reqSatisfaction;
    private int curStarDishes;
    private int reqStarDishes;
    private int curStar4Dishes;
    private int reqStar4Dishes;

    // Client constructor
    public RestaurantInfoMenu(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        super(ModMenuTypes.RESTAURANT_INFO_MENU.get(), containerId);
        this.playerInventory = playerInventory;
        this.bellPos = buf.readBlockPos();
        this.restaurantName = buf.readUtf();
        this.isOpen = buf.readBoolean();
        this.popularity = buf.readVarInt();
        this.restaurantTier = buf.readVarInt();
        this.tableCount = buf.readVarInt();
        this.seatCount = buf.readVarInt();
        this.totalServed = buf.readVarInt();
        this.happyCustomers = buf.readVarInt();
        this.angryCustomers = buf.readVarInt();
        this.reqPopularity = buf.readVarInt();
        this.reqSeats = buf.readVarInt();
        this.menuDishCount = buf.readVarInt();
        this.menuAvgStars = buf.readDouble();
        this.menuBonusPct = buf.readVarInt();
        this.reqMenuDishesCurrent = buf.readVarInt();
        this.reqMenuDishesNext = buf.readVarInt();
        this.maxMenuDishStar = buf.readVarInt();
        this.reqTotalServed = buf.readVarInt();
        this.reqSatisfaction = buf.readVarInt();
        this.curStarDishes = buf.readVarInt();
        this.reqStarDishes = buf.readVarInt();
        this.curStar4Dishes = buf.readVarInt();
        this.reqStar4Dishes = buf.readVarInt();
    }

    // Server constructor
    public RestaurantInfoMenu(int containerId, Inventory playerInventory, ShopBellBlockEntity bell) {
        super(ModMenuTypes.RESTAURANT_INFO_MENU.get(), containerId);
        this.playerInventory = playerInventory;
        this.bellPos = bell.getBlockPos();
        this.restaurantName = bell.getRestaurantName();
        this.isOpen = bell.isOpen();
        this.popularity = bell.getPopularity();
        this.restaurantTier = bell.getRestaurantTier();
        this.tableCount = bell.getUniqueTableCount();
        this.seatCount = bell.getCachedSpots().size();
        this.totalServed = bell.getTotalServed();
        this.happyCustomers = bell.getHappyCustomers();
        this.angryCustomers = bell.getAngryCustomers();
        this.reqPopularity = bell.getReqPopularityForNextTier();
        this.reqSeats = bell.getReqSeatsForNextTier();
        this.menuDishCount = bell.getMenuDishes().size();
        this.menuAvgStars = bell.getAverageMenuStars();
        this.menuBonusPct = (int) Math.round(bell.getMenuSpeedBonusPct());
        this.reqMenuDishesCurrent = bell.getReqMenuDishesForCurrentTier();
        this.reqMenuDishesNext = bell.getReqMenuDishesForNextTier();
        this.maxMenuDishStar = bell.getMaxMenuDishStarTier();
        int nextTier = Math.min(5, bell.getRestaurantTier() + 1);
        this.reqTotalServed = bell.getReqTotalServedForTier(nextTier);
        this.reqSatisfaction = bell.getReqSatisfactionForTier(nextTier);
        this.curStarDishes = bell.countDishesWithMinStar(Math.min(5, nextTier));
        this.reqStarDishes = bell.getReqStarDishesCountForTier(nextTier);
        this.curStar4Dishes = bell.countDishesWithMinStar(4);
        this.reqStar4Dishes = ChefServerConfig.TIER_5_REQ_STAR4_DISHES.get();
    }

    public static void writeData(FriendlyByteBuf buf, ShopBellBlockEntity bell) {
        buf.writeBlockPos(bell.getBlockPos());
        buf.writeUtf(bell.getRestaurantName());
        buf.writeBoolean(bell.isOpen());
        buf.writeVarInt(bell.getPopularity());
        buf.writeVarInt(bell.getRestaurantTier());
        buf.writeVarInt(bell.getUniqueTableCount());
        buf.writeVarInt(bell.getCachedSpots().size());
        buf.writeVarInt(bell.getTotalServed());
        buf.writeVarInt(bell.getHappyCustomers());
        buf.writeVarInt(bell.getAngryCustomers());
        buf.writeVarInt(bell.getReqPopularityForNextTier());
        buf.writeVarInt(bell.getReqSeatsForNextTier());
        buf.writeVarInt(bell.getMenuDishes().size());
        buf.writeDouble(bell.getAverageMenuStars());
        buf.writeVarInt((int) Math.round(bell.getMenuSpeedBonusPct()));
        buf.writeVarInt(bell.getReqMenuDishesForCurrentTier());
        buf.writeVarInt(bell.getReqMenuDishesForNextTier());
        buf.writeVarInt(bell.getMaxMenuDishStarTier());
        int nextTier = Math.min(5, bell.getRestaurantTier() + 1);
        buf.writeVarInt(bell.getReqTotalServedForTier(nextTier));
        buf.writeVarInt(bell.getReqSatisfactionForTier(nextTier));
        buf.writeVarInt(bell.countDishesWithMinStar(Math.min(5, nextTier)));
        buf.writeVarInt(bell.getReqStarDishesCountForTier(nextTier));
        buf.writeVarInt(bell.countDishesWithMinStar(4));
        buf.writeVarInt(ChefServerConfig.TIER_5_REQ_STAR4_DISHES.get());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (player.level().isClientSide) return false;

        if (player.level().getBlockEntity(bellPos) instanceof ShopBellBlockEntity bell) {
            if (id == 0) {
                // Button 0: Toggle Open / Closed
                if (!bell.isOpen() && !bell.canOpenShop()) {
                    this.isOpen = false;
                    player.level().playSound(null, bellPos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 1.0f, 1.0f);
                    player.sendSystemMessage(Component.translatable(
                            "message.chefandserve.cannot_open_menu_req",
                            bell.getMenuDishes().size(),
                            bell.getReqMenuDishesForCurrentTier(),
                            bell.getRestaurantTier()
                    ).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                    return true;
                }
                boolean nowOpen = bell.toggleOpen();
                this.isOpen = nowOpen;
                player.level().playSound(null, bellPos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.2f, 1.5f);
                if (nowOpen) {
                    player.sendSystemMessage(Component.translatable("message.chefandserve.shop_opened", bell.getCachedSpots().size())
                            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                } else {
                    player.sendSystemMessage(Component.translatable("message.chefandserve.shop_closed")
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                }
                return true;
            } else if (id == 1) {
                // Button 1: Upgrade Restaurant Tier
                if (bell.canUpgradeTier(player)) {
                    boolean upgraded = bell.upgradeTier(player);
                    if (upgraded) {
                        this.restaurantTier = bell.getRestaurantTier();
                        this.reqPopularity = bell.getReqPopularityForNextTier();
                        this.reqSeats = bell.getReqSeatsForNextTier();
                        this.reqMenuDishesCurrent = bell.getReqMenuDishesForCurrentTier();
                        this.reqMenuDishesNext = bell.getReqMenuDishesForNextTier();
                        int nTier = Math.min(5, bell.getRestaurantTier() + 1);
                        this.reqTotalServed = bell.getReqTotalServedForTier(nTier);
                        this.reqSatisfaction = bell.getReqSatisfactionForTier(nTier);
                        this.curStarDishes = bell.countDishesWithMinStar(Math.min(5, nTier));
                        this.reqStarDishes = bell.getReqStarDishesCountForTier(nTier);
                        this.curStar4Dishes = bell.countDishesWithMinStar(4);
                        this.reqStar4Dishes = ChefServerConfig.TIER_5_REQ_STAR4_DISHES.get();
                        player.level().playSound(null, bellPos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0f, 1.0f);
                        player.sendSystemMessage(Component.translatable("message.chefandserve.tier_upgraded", bell.getRestaurantTier())
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                        return true;
                    }
                } else {
                    player.level().playSound(null, bellPos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 1.0f, 1.0f);
                    player.sendSystemMessage(Component.translatable("message.chefandserve.cannot_upgrade_req")
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(bellPos.getX() + 0.5, bellPos.getY() + 0.5, bellPos.getZ() + 0.5) <= 64.0;
    }

    public BlockPos getBellPos() {
        return bellPos;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public void setRestaurantName(String name) {
        this.restaurantName = name;
    }

    public boolean isOpen() {
        return isOpen;
    }

    public void setOpen(boolean open) {
        this.isOpen = open;
    }

    public int getPopularity() {
        return popularity;
    }

    public int getRestaurantTier() {
        return restaurantTier;
    }

    public int getTableCount() {
        return tableCount;
    }

    public int getSeatCount() {
        return seatCount;
    }

    public int getTotalServed() {
        return totalServed;
    }

    public int getHappyCustomers() {
        return happyCustomers;
    }

    public int getAngryCustomers() {
        return angryCustomers;
    }

    public int getReqPopularity() {
        return reqPopularity;
    }

    public int getReqSeats() {
        return reqSeats;
    }

    public int getReqTables() {
        return reqSeats;
    }

    public int getMenuDishCount() {
        return menuDishCount;
    }

    public double getMenuAvgStars() {
        return menuAvgStars;
    }

    public int getMenuBonusPct() {
        return menuBonusPct;
    }

    public int getReqMenuDishesCurrent() {
        return reqMenuDishesCurrent;
    }

    public int getReqMenuDishesNext() {
        return reqMenuDishesNext;
    }

    public int getMaxMenuDishStar() {
        return maxMenuDishStar;
    }

    public Inventory getPlayerInventory() {
        return playerInventory;
    }

    public int getReqTotalServed() {
        return reqTotalServed;
    }

    public int getReqSatisfaction() {
        return reqSatisfaction;
    }

    public int getCurStarDishes() {
        return curStarDishes;
    }

    public int getReqStarDishes() {
        return reqStarDishes;
    }

    public int getCurStar4Dishes() {
        return curStar4Dishes;
    }

    public int getReqStar4Dishes() {
        return reqStar4Dishes;
    }

    public int getSatisfactionRate() {
        if (this.totalServed <= 0) return 0;
        return Math.clamp((this.happyCustomers * 100) / this.totalServed, 0, 100);
    }

    public boolean canAffordUpgrade() {
        if (this.playerInventory == null || this.playerInventory.player == null) return false;
        return RestaurantUpgradeHelper.canAffordUpgrade(this.playerInventory.player, this.restaurantTier + 1);
    }

    public boolean canOpenShop() {
        return this.menuDishCount >= this.reqMenuDishesCurrent && this.maxMenuDishStar >= this.restaurantTier;
    }

    public boolean canUpgradeTier() {
        if (this.restaurantTier >= 5) return false;
        int nextTier = this.restaurantTier + 1;
        boolean seatMet = this.seatCount >= this.reqSeats;
        boolean servedMet = this.totalServed >= this.reqTotalServed;
        boolean satMet = getSatisfactionRate() >= this.reqSatisfaction;
        boolean menuDishesMet = this.menuDishCount >= this.reqMenuDishesNext;
        boolean starDishesMet = this.curStarDishes >= this.reqStarDishes;
        if (nextTier == 5) {
            starDishesMet = starDishesMet && (this.curStar4Dishes >= this.reqStar4Dishes);
        }
        boolean costMet = canAffordUpgrade();
        return seatMet && servedMet && satMet && menuDishesMet && starDishesMet && costMet;
    }
}

