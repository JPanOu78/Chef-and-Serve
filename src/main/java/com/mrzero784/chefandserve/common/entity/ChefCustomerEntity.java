package com.mrzero784.chefandserve.common.entity;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.block.ShopBellBlockEntity;
import com.mrzero784.chefandserve.common.component.ChefFoodData;
import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.config.ChefServerConfig;
import com.mrzero784.chefandserve.common.menu.OrderMenu;
import com.mrzero784.chefandserve.common.proficiency.FoodTierHelper;
import com.mrzero784.chefandserve.common.util.DiningSpot;
import com.mrzero784.chefandserve.common.util.TableSeatScanner;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ChefCustomerEntity extends PathfinderMob implements MenuProvider {

    public static final int STATE_WALKING = 1;
    public static final int STATE_WAITING_ORDER = 2;
    public static final int STATE_WAITING_FOOD = 3;
    public static final int STATE_EATING = 4;
    public static final int STATE_LEAVING = 5;
    public static final int STATE_WAITING_IN_QUEUE = 6;

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(ChefCustomerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(ChefCustomerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_PRIMARY_DISH =
            SynchedEntityData.defineId(ChefCustomerEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_CUSTOMER_TIER =
            SynchedEntityData.defineId(ChefCustomerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_IS_OFF_MENU =
            SynchedEntityData.defineId(ChefCustomerEntity.class, EntityDataSerializers.BOOLEAN);

    private BlockPos shopBellPos = null;
    private DiningSpot diningSpot = null;
    private BlockPos queueWaitPos = null;
    private final List<Item> secondaryDishes = new ArrayList<>();
    private int patienceTicks = 3600; // 3 minutes patience
    private int eatingTimer = 0;
    private int leavingTimer = 0;
    private int leavingStage = 0; // 0 = walking to shop entrance/bell, 1 = walking outside away from shop
    private BlockPos outdoorExitTarget = null;
    private int servedStars = 1;
    private boolean isPrimaryMatch = true;
    private boolean refusedOrder = false;
    private java.util.UUID servingPlayerUUID = null;
    private boolean rewardsGiven = false;

    private Vec3 lastTrackedPos = Vec3.ZERO;
    private int stuckTicks = 0;

    public ChefCustomerEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPathfindingMalus(PathType.DOOR_OPEN, 0.0F);
        this.setPathfindingMalus(PathType.DOOR_WOOD_CLOSED, 0.0F);
        this.setPathfindingMalus(PathType.WATER, 0.0F);
        this.setPathfindingMalus(PathType.FENCE, -1.0F);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation nav = new GroundPathNavigation(this, level);
        nav.setCanOpenDoors(true);
        nav.setCanPassDoors(true);
        nav.setCanFloat(true);
        return nav;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_STATE, STATE_WALKING);
        builder.define(DATA_PRIMARY_DISH, "");
        builder.define(DATA_CUSTOMER_TIER, 1);
        builder.define(DATA_IS_OFF_MENU, false);
    }

    public int getCustomerTier() {
        return entityData.get(DATA_CUSTOMER_TIER);
    }

    public void setCustomerTier(int tier) {
        entityData.set(DATA_CUSTOMER_TIER, Math.clamp(tier, 1, 5));
    }

    public boolean isOffMenu() {
        return entityData.get(DATA_IS_OFF_MENU);
    }

    public void setOffMenu(boolean offMenu) {
        entityData.set(DATA_IS_OFF_MENU, offMenu);
    }

    public java.util.UUID getServingPlayerUUID() {
        return servingPlayerUUID;
    }

    public void setServingPlayerUUID(java.util.UUID uuid) {
        this.servingPlayerUUID = uuid;
    }

    public void assignToDiningSpot(BlockPos shopPos, DiningSpot spot) {
        assignToDiningSpot(shopPos, spot, false);
    }

    public void assignToDiningSpot(BlockPos shopPos, DiningSpot spot, CustomerVariant variant) {
        int cTier = 1;
        List<Item> menuDishes = null;
        if (shopPos != null && level().getBlockEntity(shopPos) instanceof ShopBellBlockEntity bell) {
            cTier = FoodTierHelper.rollCustomerTier(bell.getRestaurantTier(), bell.getMenuDishes(), random);
            menuDishes = bell.getMenuDishes();
        }
        assignToDiningSpot(shopPos, spot, variant, cTier, menuDishes);
    }

    public void assignToDiningSpot(BlockPos shopPos, DiningSpot spot, CustomerVariant variant, int customerTier) {
        assignToDiningSpot(shopPos, spot, variant, customerTier, null);
    }

    public void assignToDiningSpot(BlockPos shopPos, DiningSpot spot, CustomerVariant variant, int customerTier, List<Item> menuDishes) {
        this.shopBellPos = shopPos;
        this.diningSpot = spot;
        this.lastTrackedPos = position();
        this.stuckTicks = 0;
        this.refusedOrder = false;
        this.rewardsGiven = false;

        setVariant(variant);
        setCustomerTier(customerTier);

        List<Item> preferred = new ArrayList<>(variant.getPreferredDishes());
        boolean[] offMenuArr = new boolean[1];
        Item primary = FoodTierHelper.selectDishFromMenuOrPool(customerTier, menuDishes, preferred, random, offMenuArr);
        setPrimaryDish(primary);
        setOffMenu(offMenuArr[0]);

        secondaryDishes.clear();
        if (!offMenuArr[0]) {
            List<Item> sourceList = (menuDishes != null && !menuDishes.isEmpty()) ? menuDishes : preferred;
            int secCount = 1 + random.nextInt(Math.min(3, Math.max(1, sourceList.size() - 1)));
            for (int i = 0; i < secCount; i++) {
                Item sec = FoodTierHelper.selectDishForCustomer(customerTier, sourceList, random);
                if (!secondaryDishes.contains(sec) && sec != primary) {
                    secondaryDishes.add(sec);
                }
            }
        }

        setState(STATE_WALKING);
        startWalkingTowardsSpot(spot);
    }

    public void assignToDiningSpot(BlockPos shopPos, DiningSpot spot, boolean excludeVillagerVariant) {
        int resTier = 1;
        int effTier = 1;
        List<Item> menuDishes = null;
        if (shopPos != null && level().getBlockEntity(shopPos) instanceof ShopBellBlockEntity bell) {
            resTier = bell.getRestaurantTier();
            effTier = bell.getEffectiveTier();
            menuDishes = bell.getMenuDishes();
        }
        CustomerVariant variant = ShopBellBlockEntity.selectVariantForTier(effTier, random, excludeVillagerVariant);
        int cTier = FoodTierHelper.rollCustomerTier(resTier, menuDishes, random);
        assignToDiningSpot(shopPos, spot, variant, cTier, menuDishes);
    }

    public void assignToWaitingQueue(BlockPos shopPos, CustomerVariant variant, int customerTier, List<Item> menuDishes) {
        assignToWaitingQueue(shopPos, variant, customerTier, menuDishes, null);
    }

    public void assignToWaitingQueue(BlockPos shopPos, CustomerVariant variant, int customerTier, List<Item> menuDishes, BlockPos waitPos) {
        this.shopBellPos = shopPos;
        this.diningSpot = null;
        this.queueWaitPos = waitPos;
        this.lastTrackedPos = position();
        this.stuckTicks = 0;
        this.refusedOrder = false;
        this.rewardsGiven = false;
        this.patienceTicks = ChefServerConfig.QUEUE_WAIT_SECONDS.get() * 20;

        setVariant(variant);
        setCustomerTier(customerTier);

        List<Item> preferred = new ArrayList<>(variant.getPreferredDishes());
        boolean[] offMenuArr = new boolean[1];
        Item primary = FoodTierHelper.selectDishFromMenuOrPool(customerTier, menuDishes, preferred, random, offMenuArr);
        setPrimaryDish(primary);
        setOffMenu(offMenuArr[0]);

        secondaryDishes.clear();
        if (!offMenuArr[0]) {
            List<Item> sourceList = (menuDishes != null && !menuDishes.isEmpty()) ? menuDishes : preferred;
            int secCount = 1 + random.nextInt(Math.min(3, Math.max(1, sourceList.size() - 1)));
            for (int i = 0; i < secCount; i++) {
                Item sec = FoodTierHelper.selectDishForCustomer(customerTier, sourceList, random);
                if (!secondaryDishes.contains(sec) && sec != primary) {
                    secondaryDishes.add(sec);
                }
            }
        }

        setState(STATE_WAITING_IN_QUEUE);
        BlockPos target = (waitPos != null) ? waitPos : shopPos;
        if (target != null) {
            this.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.05);
        }
    }

    private void startWalkingTowardsSpot(DiningSpot spot) {
        BlockPos approach = spot.getApproachPos(level(), blockPosition());
        double targetX = approach.getX() + 0.5;
        double targetY = approach.getY();
        double targetZ = approach.getZ() + 0.5;
        this.getNavigation().moveTo(targetX, targetY, targetZ, 1.05);
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) return;

        int state = getState();

        if (state == STATE_WALKING) {
            if (diningSpot != null) {
                if (this.tickCount % 20 == 0) {
                    boolean seatValid = TableSeatScanner.isSeat(level().getBlockState(diningSpot.seatPos()));
                    boolean tableValid = TableSeatScanner.isTable(level().getBlockState(diningSpot.tablePos()));
                    if (!seatValid || !tableValid) {
                        leaveShop(false);
                        return;
                    }
                }

                BlockPos approach = diningSpot.getApproachPos(level(), blockPosition());
                double targetX = approach.getX() + 0.5;
                double targetY = approach.getY();
                double targetZ = approach.getZ() + 0.5;

                double seatCenterX = diningSpot.seatPos().getX() + 0.5;
                double seatCenterZ = diningSpot.seatPos().getZ() + 0.5;

                double dxSeat = getX() - seatCenterX;
                double dzSeat = getZ() - seatCenterZ;
                double distSeatSq = dxSeat * dxSeat + dzSeat * dzSeat;

                double dxApproach = getX() - targetX;
                double dzApproach = getZ() - targetZ;
                double distApproachSq = dxApproach * dxApproach + dzApproach * dzApproach;

                double verticalDist = Math.abs(getY() - diningSpot.seatPos().getY());

                // Check if mob is standing on top of the table surface
                boolean onTopOfTable = (getY() > diningSpot.tablePos().getY() + 0.7)
                        && blockPosition().getX() == diningSpot.tablePos().getX()
                        && blockPosition().getZ() == diningSpot.tablePos().getZ();

                double distMovedSq = distanceToSqr(lastTrackedPos);
                if (distMovedSq < 0.04) {
                    stuckTicks++;
                } else {
                    stuckTicks = 0;
                    lastTrackedPos = position();
                }

                double distToTableSq = distanceToSqr(Vec3.atBottomCenterOf(diningSpot.tablePos()));
                boolean stuckNearDiningSpot = stuckTicks >= 20 && (distSeatSq <= 6.25 || distToTableSq <= 4.0);

                if (!onTopOfTable && verticalDist <= 1.5 && ((distApproachSq < 2.5 || distSeatSq < 2.8) || stuckNearDiningSpot)) {
                    mountDiningSeat();
                    setState(STATE_WAITING_ORDER);
                } else {
                    if (stuckTicks >= 40) {
                        stuckTicks = 0;
                        this.getNavigation().moveTo(targetX, targetY, targetZ, 1.15);
                    } else if (this.tickCount % 30 == 0 || (this.tickCount % 10 == 0 && this.getNavigation().isDone())) {
                        this.getNavigation().moveTo(targetX, targetY, targetZ, 1.05);
                    }
                }
            }
        } else if (state == STATE_WAITING_IN_QUEUE) {
            if (shopBellPos == null) {
                leaveShop(false);
                return;
            }

            BlockPos waitTarget = this.queueWaitPos;
            if (waitTarget == null) {
                if (level().getBlockEntity(shopBellPos) instanceof ShopBellBlockEntity bell) {
                    waitTarget = bell.getOutsideQueueWaitingPos((ServerLevel) level(), 0);
                    this.queueWaitPos = waitTarget;
                } else {
                    waitTarget = shopBellPos;
                }
            }

            double distWaitSq = distanceToSqr(Vec3.atBottomCenterOf(waitTarget));
            if (distWaitSq > 4.5) {
                if (this.tickCount % 20 == 0 || (this.tickCount % 10 == 0 && this.getNavigation().isDone())) {
                    this.getNavigation().moveTo(waitTarget.getX() + 0.5, waitTarget.getY(), waitTarget.getZ() + 0.5, 1.05);
                }
            } else {
                this.getNavigation().stop();
                this.getLookControl().setLookAt(shopBellPos.getX() + 0.5, shopBellPos.getY() + 0.5, shopBellPos.getZ() + 0.5);

                this.patienceTicks--;
                if (this.tickCount % 40 == 0 && level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getEyeHeight() + 0.3, getZ(), 1, 0.1, 0.1, 0.1, 0.02);
                }

                if (this.patienceTicks <= 0) {
                    if (level().getBlockEntity(shopBellPos) instanceof ShopBellBlockEntity bell) {
                        int penalty = ChefServerConfig.POPULARITY_PENALTY_WRONG_ORDER.get();
                        bell.addPopularity(-penalty);
                        bell.incrementAngryCustomers();
                        bell.removeFromQueue(getUUID());
                    }
                    if (level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + getEyeHeight() + 0.5, getZ(), 3, 0.25, 0.25, 0.25, 0.0);
                    }
                    level().playSound(null, blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.8f, 1.0f);
                    leaveShop(false);
                    return;
                }
            }
        } else if (state == STATE_WAITING_ORDER || state == STATE_WAITING_FOOD) {
            if (diningSpot != null) {
                boolean seatValid = TableSeatScanner.isSeat(level().getBlockState(diningSpot.seatPos()));
                boolean tableValid = TableSeatScanner.isTable(level().getBlockState(diningSpot.tablePos()));
                if (!seatValid || !tableValid) {
                    this.stopRiding();
                    leaveShop(false);
                    return;
                }
                if (!isPassenger()) {
                    if (this.tickCount <= 20) {
                        mountDiningSeat();
                    } else {
                        leaveShop(false);
                        return;
                    }
                }
                float tableYaw = diningSpot.seatFacing().toYRot();
                this.setYRot(tableYaw);
                this.setYBodyRot(tableYaw);
            }

            patienceTicks--;
            if (patienceTicks <= 0) {
                leaveShop(false);
            }
        } else if (state == STATE_EATING) {
            if (diningSpot != null) {
                boolean seatValid = TableSeatScanner.isSeat(level().getBlockState(diningSpot.seatPos()));
                boolean tableValid = TableSeatScanner.isTable(level().getBlockState(diningSpot.tablePos()));
                if (!seatValid || !tableValid) {
                    this.stopRiding();
                    leaveShop(false);
                    return;
                }
                if (!isPassenger() && this.tickCount <= 20) {
                    mountDiningSeat();
                }
                float tableYaw = diningSpot.seatFacing().toYRot();
                this.setYRot(tableYaw);
                this.setYBodyRot(tableYaw);
            }

            eatingTimer++;
            if (eatingTimer % 10 == 0) {
                level().playSound(null, blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.5f, 1.0f);
            }
            if (eatingTimer >= 60) {
                if (!rewardsGiven) {
                    Player p = (servingPlayerUUID != null && level() instanceof ServerLevel sl) ? sl.getPlayerByUUID(servingPlayerUUID) : null;
                    giveRewardsToPlayer(p);
                }
                leaveShop(true);
            }
        } else if (state == STATE_LEAVING) {
            tickLeavingShop();
        }
    }

    private void mountDiningSeat() {
        if (diningSpot == null) return;
        double seatCenterX = diningSpot.seatPos().getX() + 0.5;
        double seatCenterY = diningSpot.seatPos().getY() + diningSpot.seatHeight();
        double seatCenterZ = diningSpot.seatPos().getZ() + 0.5;
        float tableYaw = diningSpot.seatFacing().toYRot();

        AABB seatBox = new AABB(diningSpot.seatPos()).inflate(0.5, 0.8, 0.5);
        List<InvisibleSeatEntity> staleSeats = level().getEntitiesOfClass(InvisibleSeatEntity.class, seatBox);
        for (InvisibleSeatEntity stale : staleSeats) {
            if (!stale.hasPassenger(this)) {
                stale.discard();
            }
        }

        this.moveTo(seatCenterX, seatCenterY, seatCenterZ, tableYaw, 0.0F);
        InvisibleSeatEntity seatEntity = InvisibleSeatEntity.create(level(), diningSpot.seatPos(), diningSpot.seatHeight(), diningSpot.seatFacing());
        level().addFreshEntity(seatEntity);
        this.startRiding(seatEntity, true);
        this.setYRot(tableYaw);
        this.setYBodyRot(tableYaw);
        this.setYHeadRot(tableYaw);
    }

    public void leaveShop(boolean happy) {
        this.stopRiding();
        moveToStandUpFloorPos();

        setState(STATE_LEAVING);
        this.leavingTimer = 0;

        if (shopBellPos != null && level().getBlockEntity(shopBellPos) instanceof ShopBellBlockEntity bell) {
            if (diningSpot != null) {
                bell.releaseSeat(diningSpot.seatPos());
            }
            bell.removeFromQueue(getUUID());
        }

        if (happy) {
            level().playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.4f);
        } else {
            level().playSound(null, blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.8f, 1.0f);
            if (level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                        getX(), getY() + 1.2, getZ(),
                        6, 0.35, 0.35, 0.35, 0.05);
                if (patienceTicks <= 0 && shopBellPos != null && level().getBlockEntity(shopBellPos) instanceof ShopBellBlockEntity bell) {
                    bell.addPopularity(-ChefServerConfig.POPULARITY_PENALTY_TIMEOUT.get());
                }
            }
        }

        if (shopBellPos != null && isInsideShopZone() && distanceToSqr(shopBellPos.getX() + 0.5, shopBellPos.getY(), shopBellPos.getZ() + 0.5) > 6.25) {
            this.leavingStage = 0;
            this.outdoorExitTarget = null;
            this.getNavigation().moveTo(shopBellPos.getX() + 0.5, shopBellPos.getY(), shopBellPos.getZ() + 0.5, 1.1);
        } else {
            this.leavingStage = 1;
            this.outdoorExitTarget = findOutdoorExitPosition();
            this.getNavigation().moveTo(outdoorExitTarget.getX() + 0.5, outdoorExitTarget.getY(), outdoorExitTarget.getZ() + 0.5, 1.15);
        }
    }

    private void tickLeavingShop() {
        leavingTimer++;

        if (leavingStage == 0) {
            boolean reachedBell = (shopBellPos == null) ||
                    (distanceToSqr(shopBellPos.getX() + 0.5, shopBellPos.getY(), shopBellPos.getZ() + 0.5) <= 7.5);
            if (reachedBell || !isInsideShopZone() || leavingTimer >= 80) {
                leavingStage = 1;
                outdoorExitTarget = findOutdoorExitPosition();
                this.getNavigation().moveTo(outdoorExitTarget.getX() + 0.5, outdoorExitTarget.getY(), outdoorExitTarget.getZ() + 0.5, 1.15);
            } else if (leavingTimer % 20 == 0 && this.getNavigation().isDone() && shopBellPos != null) {
                this.getNavigation().moveTo(shopBellPos.getX() + 0.5, shopBellPos.getY(), shopBellPos.getZ() + 0.5, 1.15);
            }
            return;
        }

        if (outdoorExitTarget == null || (leavingTimer % 25 == 0 && this.getNavigation().isDone())) {
            outdoorExitTarget = findOutdoorExitPosition();
            this.getNavigation().moveTo(outdoorExitTarget.getX() + 0.5, outdoorExitTarget.getY(), outdoorExitTarget.getZ() + 0.5, 1.15);
        }

        boolean outsideZone = !isInsideShopZone();
        double distFromSeatSq = (diningSpot != null)
                ? distanceToSqr(diningSpot.seatPos().getX() + 0.5, diningSpot.seatPos().getY(), diningSpot.seatPos().getZ() + 0.5)
                : 100.0;
        double distFromBellSq = (shopBellPos != null)
                ? distanceToSqr(shopBellPos.getX() + 0.5, shopBellPos.getY(), shopBellPos.getZ() + 0.5)
                : 100.0;
        double distToTargetSq = (outdoorExitTarget != null)
                ? distanceToSqr(outdoorExitTarget.getX() + 0.5, outdoorExitTarget.getY(), outdoorExitTarget.getZ() + 0.5)
                : 0.0;

        if (outsideZone && distFromSeatSq >= 49.0 && (distToTargetSq <= 6.25 || distFromBellSq >= 100.0 || leavingTimer >= 160)) {
            despawnWithWhiteSmoke();
        } else if (leavingTimer >= 600) {
            despawnWithWhiteSmoke();
        }
    }

    private void moveToStandUpFloorPos() {
        if (diningSpot == null) return;
        BlockPos seatPos = diningSpot.seatPos();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (dir == diningSpot.seatFacing()) continue;
            BlockPos adj = seatPos.relative(dir);
            if (level().getBlockState(adj).getCollisionShape(level(), adj).isEmpty() &&
                level().getBlockState(adj.above()).getCollisionShape(level(), adj.above()).isEmpty()) {
                this.setPos(adj.getX() + 0.5, adj.getY(), adj.getZ() + 0.5);
                return;
            }
        }
        this.setPos(seatPos.getX() + 0.5, seatPos.getY() + 0.5, seatPos.getZ() + 0.5);
    }

    private boolean isInsideShopZone() {
        if (shopBellPos != null && level().getBlockEntity(shopBellPos) instanceof ShopBellBlockEntity bell) {
            BlockPos p1 = bell.getPos1();
            BlockPos p2 = bell.getPos2();
            if (p1 != null && p2 != null) {
                int minX = Math.min(p1.getX(), p2.getX());
                int maxX = Math.max(p1.getX(), p2.getX());
                int minY = Math.min(p1.getY(), p2.getY()) - 1;
                int maxY = Math.max(p1.getY(), p2.getY()) + 2;
                int minZ = Math.min(p1.getZ(), p2.getZ());
                int maxZ = Math.max(p1.getZ(), p2.getZ());
                BlockPos cur = blockPosition();
                return cur.getX() >= minX && cur.getX() <= maxX &&
                       cur.getY() >= minY && cur.getY() <= maxY &&
                       cur.getZ() >= minZ && cur.getZ() <= maxZ;
            }
        }
        return false;
    }

    private BlockPos findOutdoorExitPosition() {
        Vec3 awayFrom = (diningSpot != null)
                ? Vec3.atBottomCenterOf(diningSpot.tablePos())
                : (shopBellPos != null ? Vec3.atBottomCenterOf(shopBellPos) : position());

        for (int i = 0; i < 10; i++) {
            Vec3 candidateVec = LandRandomPos.getPosAway(this, 16, 6, awayFrom);
            if (candidateVec != null) {
                BlockPos candidatePos = BlockPos.containing(candidateVec);
                if (!isPosInsideShopZone(candidatePos)) {
                    return candidatePos;
                }
            }
        }

        BlockPos origin = (shopBellPos != null) ? shopBellPos : blockPosition();
        for (int attempt = 0; attempt < 15; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = 12.0 + random.nextDouble() * 6.0;
            int x = origin.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = origin.getZ() + (int) Math.round(Math.sin(angle) * dist);
            int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (!isPosInsideShopZone(pos)) {
                return pos;
            }
        }
        return origin.offset(14, 0, 14);
    }

    private boolean isPosInsideShopZone(BlockPos pos) {
        if (shopBellPos != null && level().getBlockEntity(shopBellPos) instanceof ShopBellBlockEntity bell) {
            BlockPos p1 = bell.getPos1();
            BlockPos p2 = bell.getPos2();
            if (p1 != null && p2 != null) {
                int minX = Math.min(p1.getX(), p2.getX());
                int maxX = Math.max(p1.getX(), p2.getX());
                int minZ = Math.min(p1.getZ(), p2.getZ());
                int maxZ = Math.max(p1.getZ(), p2.getZ());
                return pos.getX() >= minX && pos.getX() <= maxX && pos.getZ() >= minZ && pos.getZ() <= maxZ;
            }
        }
        return false;
    }

    private void despawnWithWhiteSmoke() {
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.POOF,
                    getX(), getY() + 0.8, getZ(),
                    25, 0.35, 0.45, 0.35, 0.05);
            serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    getX(), getY() + 0.5, getZ(),
                    12, 0.25, 0.35, 0.25, 0.02);
            serverLevel.playSound(null, blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 1.0f, 0.7f);
        }
        this.discard();
    }

    private void giveRewardsToPlayer(Player player) {
        if (refusedOrder) {
            return;
        }

        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        int cTier = getCustomerTier();
        if (isOffMenu() && cTier >= 3) {
            cTier = Math.min(5, cTier + 1);
        }
        List<ItemStack> drops;
        if (com.mrzero784.chefandserve.common.config.CustomLootConfig.isCustomLootEnabled()) {
            drops = new ArrayList<>(com.mrzero784.chefandserve.common.config.CustomLootConfig.rollCustomLoot(cTier, servedStars, random));
        } else {
            ResourceLocation lootTableId = ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "customer_rewards/tier_" + cTier);
            ResourceKey<LootTable> lootKey = ResourceKey.create(Registries.LOOT_TABLE, lootTableId);
            LootTable lootTable = serverLevel.getServer().reloadableRegistries().getLootTable(lootKey);

            LootParams params = new LootParams.Builder(serverLevel)
                    .withParameter(LootContextParams.THIS_ENTITY, this)
                    .withParameter(LootContextParams.ORIGIN, this.position())
                    .create(LootContextParamSets.GIFT);

            drops = new ArrayList<>(lootTable.getRandomItems(params));
            drops.addAll(com.mrzero784.chefandserve.common.util.DynamicRewardHelper.rollBonusRewards(cTier, servedStars, random));
        }

        if (drops.isEmpty()) {
            CustomerVariant variant = getVariant();
            List<Item> rewards = variant.getRewardItems();
            if (!rewards.isEmpty()) {
                int baseCount = (servedStars >= 5) ? 3 : (servedStars >= 3 ? 2 : 1);
                if (!isPrimaryMatch) {
                    baseCount = Math.max(1, Math.round(baseCount * 0.7f));
                }
                for (int i = 0; i < Math.max(1, baseCount); i++) {
                    Item rewardItem = rewards.get(random.nextInt(rewards.size()));
                    drops.add(new ItemStack(rewardItem, 1 + (servedStars >= 4 && random.nextBoolean() ? 1 : 0)));
                }
            }
        }

        if (player != null && player.isAlive()) {
            for (ItemStack drop : drops) {
                if (servedStars >= 5 && drop.getMaxStackSize() > 1 && random.nextBoolean()) {
                    drop.grow(1);
                }
                if (!player.getInventory().add(drop)) {
                    player.drop(drop, false);
                }
            }
            player.playSound(SoundEvents.ITEM_PICKUP, 0.7f, 1.2f);
        } else {
            for (ItemStack drop : drops) {
                this.spawnAtLocation(drop);
            }
        }
    }

    public boolean tryServeItem(ItemStack stack) {
        return tryServeItem(null, stack);
    }

    public boolean tryServeItem(Player player, ItemStack stack) {
        if (stack.isEmpty()) return false;
        int state = getState();
        if (state != STATE_WAITING_ORDER && state != STATE_WAITING_FOOD) return false;

        Item primary = getPrimaryDish();
        boolean matchesPrimary = (stack.getItem() == primary);
        boolean matchesSecondary = secondaryDishes.contains(stack.getItem());

        if (!level().isClientSide) {
            ShopBellBlockEntity bell = (shopBellPos != null && level().getBlockEntity(shopBellPos) instanceof ShopBellBlockEntity b) ? b : null;

            if (matchesPrimary || matchesSecondary) {
                if (player != null) {
                    this.servingPlayerUUID = player.getUUID();
                }
                this.isPrimaryMatch = matchesPrimary;
                this.refusedOrder = false;
                ChefFoodData foodData = stack.get(ModDataComponents.CHEF_FOOD);
                this.servedStars = (foodData != null) ? foodData.starTier() : 1;

                giveRewardsToPlayer(player);
                this.rewardsGiven = true;

                boolean isFast = (this.patienceTicks >= 3000);
                int foodTier = FoodTierHelper.getFoodTier(stack);
                stack.shrink(1);
                this.eatingTimer = 0;
                setState(STATE_EATING);
                level().playSound(null, blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.7f, 1.0f);

                if (level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.HEART,
                            getX(), getY() + 1.2, getZ(),
                            6, 0.35, 0.35, 0.35, 0.1);
                    if (bell != null) {
                        bell.recordServiceResult(true, isFast, matchesPrimary, foodTier, serverLevel);
                    }
                }

                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.chefandserve.guest_served", getDisplayName())
                            .withStyle(ChatFormatting.GREEN));
                }
            } else {
                this.refusedOrder = true;
                this.servedStars = 0;
                stack.shrink(1);

                if (level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                            getX(), getY() + 1.2, getZ(),
                            8, 0.4, 0.4, 0.4, 0.05);
                    if (bell != null) {
                        bell.recordServiceResult(false, false, false, 1, serverLevel);
                    }
                }
                level().playSound(null, blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0f, 0.9f);

                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.chefandserve.wrong_dish_served", getDisplayName())
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                }

                leaveShop(false);
            }
        }
        return true;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;

        int state = getState();
        ItemStack heldItem = player.getItemInHand(hand);

        if (state == STATE_WAITING_IN_QUEUE) {
            if (!level().isClientSide) {
                level().playSound(null, blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.7f, 1.0f);
                player.sendSystemMessage(Component.translatable("message.chefandserve.customer_waiting_queue", getDisplayName())
                        .withStyle(ChatFormatting.YELLOW));
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        } else if (state == STATE_WAITING_ORDER) {
            if (!level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                serverPlayer.openMenu(this, buf ->
                        OrderMenu.writeData(buf, this, getVariant().getDisplayName(), getPrimaryDish(), secondaryDishes, getCustomerTier(), isOffMenu())
                );
                setState(STATE_WAITING_FOOD);
                level().playSound(null, blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8f, 1.2f);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        } else if (state == STATE_WAITING_FOOD) {
            if (tryServeItem(player, heldItem)) {
                return InteractionResult.sidedSuccess(level().isClientSide);
            } else {
                if (!level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.openMenu(this, buf ->
                            OrderMenu.writeData(buf, this, getVariant().getDisplayName(), getPrimaryDish(), secondaryDishes, getCustomerTier(), isOffMenu())
                    );
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
        }

        return super.mobInteract(player, hand);
    }

    public DiningSpot getDiningSpot() {
        return diningSpot;
    }

    public CustomerVariant getVariant() {
        return CustomerVariant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(CustomerVariant variant) {
        entityData.set(DATA_VARIANT, variant.getId());
    }

    public int getState() {
        return entityData.get(DATA_STATE);
    }

    public void setState(int state) {
        entityData.set(DATA_STATE, state);
    }

    public Item getPrimaryDish() {
        String idStr = entityData.get(DATA_PRIMARY_DISH);
        if (idStr.isEmpty()) return Items.AIR;
        return BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(idStr));
    }

    public void setPrimaryDish(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        entityData.set(DATA_PRIMARY_DISH, id.toString());
    }

    public List<Item> getSecondaryDishes() {
        return secondaryDishes;
    }

    @Override
    public Component getDisplayName() {
        return Component.literal(getVariant().getDisplayName());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new OrderMenu(containerId, playerInventory, this, getVariant().getDisplayName(), getPrimaryDish(), secondaryDishes, getCustomerTier());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("variant", getVariant().getId());
        compound.putInt("state", getState());
        compound.putString("primary_dish", entityData.get(DATA_PRIMARY_DISH));
        compound.putInt("patience", patienceTicks);
        compound.putInt("customer_tier", getCustomerTier());
        compound.putBoolean("is_off_menu", isOffMenu());
        if (servingPlayerUUID != null) {
            compound.putUUID("serving_player", servingPlayerUUID);
        }
        if (shopBellPos != null) {
            compound.putLong("shop_pos", shopBellPos.asLong());
        }
        if (queueWaitPos != null) {
            compound.putLong("queue_wait_pos", queueWaitPos.asLong());
        }
        if (diningSpot != null) {
            DiningSpot.CODEC.encodeStart(NbtOps.INSTANCE, diningSpot)
                    .resultOrPartial()
                    .ifPresent(tag -> compound.put("dining_spot", tag));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("variant")) {
            setVariant(CustomerVariant.byId(compound.getInt("variant")));
        }
        if (compound.contains("state")) {
            setState(compound.getInt("state"));
        }
        if (compound.contains("primary_dish")) {
            entityData.set(DATA_PRIMARY_DISH, compound.getString("primary_dish"));
        }
        if (compound.contains("patience")) {
            patienceTicks = compound.getInt("patience");
        }
        if (compound.contains("customer_tier")) {
            setCustomerTier(compound.getInt("customer_tier"));
        }
        if (compound.contains("is_off_menu")) {
            setOffMenu(compound.getBoolean("is_off_menu"));
        }
        if (compound.hasUUID("serving_player")) {
            servingPlayerUUID = compound.getUUID("serving_player");
        }
        if (compound.contains("shop_pos")) {
            shopBellPos = BlockPos.of(compound.getLong("shop_pos"));
        }
        if (compound.contains("queue_wait_pos")) {
            queueWaitPos = BlockPos.of(compound.getLong("queue_wait_pos"));
        }
        if (compound.contains("dining_spot")) {
            DiningSpot.CODEC.parse(NbtOps.INSTANCE, compound.getCompound("dining_spot"))
                    .resultOrPartial()
                    .ifPresent(spot -> this.diningSpot = spot);
        }
    }
}
