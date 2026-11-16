package com.mrzero784.chefandserve.common.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerOrderData {

    public static final int STATE_IDLE = 0;
    public static final int STATE_WALKING_TO_SEAT = 1;
    public static final int STATE_WAITING_ORDER = 2;
    public static final int STATE_WAITING_FOOD = 3;
    public static final int STATE_EATING = 4;
    public static final int STATE_LEAVING = 5;
    public static final int STATE_WAITING_IN_QUEUE = 6;

    // 12,000 ticks = 10 minutes real time (half a Minecraft day) cooldown before same villager dines again
    public static final long DINING_COOLDOWN_TICKS = 12000L;

    private BlockPos shopPos;
    private BlockPos tablePos;
    private BlockPos seatPos;
    private BlockPos waitPos;
    private double seatHeight = 0.5;
    private Direction seatFacing = Direction.NORTH;
    private int state;
    private Item primaryDish;
    private List<Item> secondaryDishes;
    private int patienceTicks;
    private long cooldownUntilGameTime;

    // Transient runtime timers
    private int eatingTimer = 0;
    private int leavingTimer = 0;
    private int servedStars = 1;
    private boolean isPrimaryMatch = true;
    private int customerTier = 1;
    private boolean isOffMenu = false;
    private boolean isTemporary = false;
    private java.util.UUID servingPlayerUUID = null;
    private boolean rewardsGiven = false;

    // Transient stuck detection for pathfinding
    private double lastTrackedX = 0;
    private double lastTrackedY = 0;
    private double lastTrackedZ = 0;
    private int stuckTicks = 0;

    public static final Codec<CustomerOrderData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    BlockPos.CODEC.optionalFieldOf("shop_pos").forGetter(d -> Optional.ofNullable(d.shopPos)),
                    BlockPos.CODEC.optionalFieldOf("table_pos").forGetter(d -> Optional.ofNullable(d.tablePos)),
                    BlockPos.CODEC.optionalFieldOf("seat_pos").forGetter(d -> Optional.ofNullable(d.seatPos)),
                    BlockPos.CODEC.optionalFieldOf("wait_pos").forGetter(d -> Optional.ofNullable(d.waitPos)),
                    Codec.DOUBLE.optionalFieldOf("seat_height", 0.5).forGetter(CustomerOrderData::getSeatHeight),
                    Direction.CODEC.optionalFieldOf("seat_facing", Direction.NORTH).forGetter(CustomerOrderData::getSeatFacing),
                    Codec.INT.fieldOf("state").forGetter(CustomerOrderData::getState),
                    BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("primary_dish").forGetter(d -> Optional.ofNullable(d.primaryDish)),
                    Codec.list(BuiltInRegistries.ITEM.byNameCodec()).optionalFieldOf("secondary_dishes", List.of()).forGetter(CustomerOrderData::getSecondaryDishes),
                    Codec.INT.fieldOf("patience_ticks").forGetter(CustomerOrderData::getPatienceTicks),
                    Codec.LONG.optionalFieldOf("cooldown_until", 0L).forGetter(CustomerOrderData::getCooldownUntilGameTime),
                    Codec.INT.optionalFieldOf("customer_tier", 1).forGetter(CustomerOrderData::getCustomerTier),
                    Codec.BOOL.optionalFieldOf("is_off_menu", false).forGetter(CustomerOrderData::isOffMenu),
                    Codec.BOOL.optionalFieldOf("is_temporary", false).forGetter(CustomerOrderData::isTemporary)
            ).apply(instance, (sPos, tPos, sePos, wPos, sHeight, sFacing, st, pDish, sDishes, pTicks, cdUntil, cTier, offMenu, isTemp) -> {
                CustomerOrderData data = new CustomerOrderData();
                data.shopPos = sPos.orElse(null);
                data.tablePos = tPos.orElse(null);
                data.seatPos = sePos.orElse(null);
                data.waitPos = wPos.orElse(null);
                data.seatHeight = sHeight;
                data.seatFacing = sFacing;
                data.state = st;
                data.primaryDish = pDish.orElse(Items.AIR);
                data.secondaryDishes = new ArrayList<>(sDishes);
                data.patienceTicks = pTicks;
                data.cooldownUntilGameTime = cdUntil;
                data.customerTier = cTier;
                data.isOffMenu = offMenu;
                data.isTemporary = isTemp;
                return data;
            })
    );

    public CustomerOrderData() {
        this.state = STATE_IDLE;
        this.primaryDish = Items.AIR;
        this.secondaryDishes = new ArrayList<>();
        this.patienceTicks = 3600;
        this.cooldownUntilGameTime = 0L;
    }

    public boolean hasActiveOrder() {
        return state == STATE_WAITING_ORDER || state == STATE_WAITING_FOOD;
    }

    public boolean isBusyDining() {
        return state != STATE_IDLE;
    }

    public boolean isOnCooldown(long currentGameTime) {
        return currentGameTime < cooldownUntilGameTime;
    }

    public BlockPos getShopPos() { return shopPos; }
    public void setShopPos(BlockPos shopPos) { this.shopPos = shopPos; }

    public BlockPos getTablePos() { return tablePos; }
    public void setTablePos(BlockPos tablePos) { this.tablePos = tablePos; }

    public BlockPos getSeatPos() { return seatPos; }
    public void setSeatPos(BlockPos seatPos) { this.seatPos = seatPos; }

    public BlockPos getWaitPos() { return waitPos; }
    public void setWaitPos(BlockPos waitPos) { this.waitPos = waitPos; }

    public double getSeatHeight() { return seatHeight; }
    public void setSeatHeight(double seatHeight) { this.seatHeight = seatHeight; }

    public Direction getSeatFacing() { return seatFacing; }
    public void setSeatFacing(Direction seatFacing) { this.seatFacing = seatFacing; }

    public int getState() { return state; }
    public void setState(int state) { this.state = state; }

    public Item getPrimaryDish() { return primaryDish; }
    public void setPrimaryDish(Item primaryDish) { this.primaryDish = primaryDish; }

    public List<Item> getSecondaryDishes() { return secondaryDishes; }
    public void setSecondaryDishes(List<Item> secondaryDishes) { this.secondaryDishes = new ArrayList<>(secondaryDishes); }

    public int getPatienceTicks() { return patienceTicks; }
    public void setPatienceTicks(int patienceTicks) { this.patienceTicks = patienceTicks; }
    public void decrementPatience() { if (patienceTicks > 0) patienceTicks--; }

    public long getCooldownUntilGameTime() { return cooldownUntilGameTime; }
    public void setCooldownUntilGameTime(long cooldownUntilGameTime) { this.cooldownUntilGameTime = cooldownUntilGameTime; }

    public int getEatingTimer() { return eatingTimer; }
    public void setEatingTimer(int eatingTimer) { this.eatingTimer = eatingTimer; }

    public int getLeavingTimer() { return leavingTimer; }
    public void setLeavingTimer(int leavingTimer) { this.leavingTimer = leavingTimer; }

    public int getServedStars() { return servedStars; }
    public void setServedStars(int servedStars) { this.servedStars = servedStars; }

    public boolean isPrimaryMatch() { return isPrimaryMatch; }
    public void setPrimaryMatch(boolean primaryMatch) { isPrimaryMatch = primaryMatch; }

    public int getCustomerTier() { return customerTier; }
    public void setCustomerTier(int customerTier) { this.customerTier = Math.clamp(customerTier, 1, 5); }

    public boolean isOffMenu() { return isOffMenu; }
    public void setOffMenu(boolean offMenu) { this.isOffMenu = offMenu; }

    public java.util.UUID getServingPlayerUUID() { return servingPlayerUUID; }
    public void setServingPlayerUUID(java.util.UUID uuid) { this.servingPlayerUUID = uuid; }

    public boolean isRewardsGiven() { return rewardsGiven; }
    public void setRewardsGiven(boolean rewardsGiven) { this.rewardsGiven = rewardsGiven; }

    public boolean isTemporary() { return isTemporary; }
    public void setTemporary(boolean temporary) { this.isTemporary = temporary; }

    public double getLastTrackedX() { return lastTrackedX; }
    public double getLastTrackedY() { return lastTrackedY; }
    public double getLastTrackedZ() { return lastTrackedZ; }
    public void setLastTrackedPos(double x, double y, double z) {
        this.lastTrackedX = x;
        this.lastTrackedY = y;
        this.lastTrackedZ = z;
    }

    public int getStuckTicks() { return stuckTicks; }
    public void incrementStuckTicks() { this.stuckTicks++; }
    public void resetStuckTicks() { this.stuckTicks = 0; }
}
