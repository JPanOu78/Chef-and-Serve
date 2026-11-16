package com.mrzero784.chefandserve.common.event;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.attachment.CustomerOrderData;
import com.mrzero784.chefandserve.common.attachment.ModAttachments;
import com.mrzero784.chefandserve.common.block.ShopBellBlockEntity;
import com.mrzero784.chefandserve.common.compat.MinecoloniesCompat;
import com.mrzero784.chefandserve.common.component.ChefFoodData;
import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.entity.ChefCustomerEntity;
import com.mrzero784.chefandserve.common.entity.InvisibleSeatEntity;
import com.mrzero784.chefandserve.common.menu.OrderMenu;
import com.mrzero784.chefandserve.common.proficiency.FoodProficiencyHelper;
import com.mrzero784.chefandserve.common.proficiency.FoodTierHelper;
import com.mrzero784.chefandserve.common.util.DiningSpot;
import com.mrzero784.chefandserve.common.util.TableSeatScanner;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

@EventBusSubscriber(modid = ChefAndServe.MOD_ID)
public class CustomerInteractEvents {

    public static void assignVillagerToSpot(PathfinderMob mob, BlockPos shopBellPos, DiningSpot spot) {
        assignVillagerToSpot(mob, shopBellPos, spot, 1, null);
    }

    public static void assignVillagerToSpot(PathfinderMob mob, BlockPos shopBellPos, DiningSpot spot, int restaurantTier) {
        assignVillagerToSpot(mob, shopBellPos, spot, restaurantTier, null);
    }

    public static void assignVillagerToSpot(PathfinderMob mob, BlockPos shopBellPos, DiningSpot spot, int restaurantTier, List<Item> menuDishes) {
        assignVillagerToSpot(mob, shopBellPos, spot, restaurantTier, menuDishes, false);
    }

    public static void assignVillagerToSpot(PathfinderMob mob, BlockPos shopBellPos, DiningSpot spot, int restaurantTier, List<Item> menuDishes, boolean isTemporary) {
        CustomerOrderData order = mob.getData(ModAttachments.CUSTOMER_ORDER);
        order.setShopPos(shopBellPos);
        order.setTablePos(spot.tablePos());
        order.setSeatPos(spot.seatPos());
        order.setSeatHeight(spot.seatHeight());
        order.setSeatFacing(spot.seatFacing());
        order.setPatienceTicks(3600);
        order.setEatingTimer(0);
        order.setLeavingTimer(0);
        order.setRewardsGiven(false);
        order.setTemporary(isTemporary);

        int customerTier = FoodTierHelper.rollCustomerTier(restaurantTier, menuDishes, mob.getRandom());
        order.setCustomerTier(customerTier);

        // Ensure door navigation is enabled
        mob.setPathfindingMalus(PathType.DOOR_OPEN, 0.0F);
        mob.setPathfindingMalus(PathType.DOOR_WOOD_CLOSED, 0.0F);
        if (mob.getNavigation() instanceof GroundPathNavigation groundNav) {
            groundNav.setCanOpenDoors(true);
            groundNav.setCanPassDoors(true);
        }

        // Select preferred dishes based on profession, customer tier, and restaurant menu
        List<Item> preferred = new ArrayList<>(FoodProficiencyHelper.getPreferredDishesForVillager(mob));
        boolean[] offMenuArr = new boolean[1];
        Item primary = FoodTierHelper.selectDishFromMenuOrPool(customerTier, menuDishes, preferred, mob.getRandom(), offMenuArr);
        order.setPrimaryDish(primary);
        order.setOffMenu(offMenuArr[0]);

        List<Item> secondary = new ArrayList<>();
        if (!offMenuArr[0]) {
            List<Item> sourceList = (menuDishes != null && !menuDishes.isEmpty()) ? menuDishes : preferred;
            int secCount = 1 + mob.getRandom().nextInt(Math.min(3, Math.max(1, sourceList.size() - 1)));
            for (int i = 0; i < secCount; i++) {
                Item sec = FoodTierHelper.selectDishForCustomer(customerTier, sourceList, mob.getRandom());
                if (!secondary.contains(sec) && sec != primary) {
                    secondary.add(sec);
                }
            }
        }
        order.setSecondaryDishes(secondary);

        order.setState(CustomerOrderData.STATE_WALKING_TO_SEAT);
        BlockPos approach = spot.getApproachPos(mob.level(), mob.blockPosition());
        if (ModList.get().isLoaded("minecolonies") && MinecoloniesCompat.isCitizen(mob)) {
            MinecoloniesCompat.ensureDiningStateBlocker(mob);
            MinecoloniesCompat.navigateCitizen(mob, approach, 1.0, true);
        } else {
            navigateVillagerTowards(mob, shopBellPos, approach);
        }
    }

    public static void assignVillagerToQueue(PathfinderMob mob, BlockPos shopBellPos, int restaurantTier, List<Item> menuDishes, boolean isTemporary) {
        assignVillagerToQueue(mob, shopBellPos, restaurantTier, menuDishes, isTemporary, null);
    }

    public static void assignVillagerToQueue(PathfinderMob mob, BlockPos shopBellPos, int restaurantTier, List<Item> menuDishes, boolean isTemporary, BlockPos waitPos) {
        CustomerOrderData order = mob.getData(ModAttachments.CUSTOMER_ORDER);
        order.setShopPos(shopBellPos);
        order.setTablePos(null);
        order.setSeatPos(null);
        order.setWaitPos(waitPos);
        order.setPatienceTicks(com.mrzero784.chefandserve.common.config.ChefServerConfig.QUEUE_WAIT_SECONDS.get() * 20);
        order.setEatingTimer(0);
        order.setLeavingTimer(0);
        order.setRewardsGiven(false);
        order.setTemporary(isTemporary);

        int customerTier = FoodTierHelper.rollCustomerTier(restaurantTier, menuDishes, mob.getRandom());
        order.setCustomerTier(customerTier);

        // Ensure door navigation is enabled
        mob.setPathfindingMalus(PathType.DOOR_OPEN, 0.0F);
        mob.setPathfindingMalus(PathType.DOOR_WOOD_CLOSED, 0.0F);
        if (mob.getNavigation() instanceof GroundPathNavigation groundNav) {
            groundNav.setCanOpenDoors(true);
            groundNav.setCanPassDoors(true);
        }

        order.setState(CustomerOrderData.STATE_WAITING_IN_QUEUE);
        BlockPos target = (waitPos != null) ? waitPos : shopBellPos;
        navigateVillagerTowards(mob, shopBellPos, target);
    }

    private static void navigateVillagerTowards(PathfinderMob mob, BlockPos shopBellPos, BlockPos seatPos) {
        if (ModList.get().isLoaded("minecolonies") && MinecoloniesCompat.isCitizen(mob)) {
            MinecoloniesCompat.navigateCitizen(mob, seatPos, 1.0, false);
            return;
        }
        BlockPos finalGoal = seatPos;

        // Step in 14-block increments if the goal is far away so 16-block PathNavigation never truncates or fails
        BlockPos stepTarget = finalGoal;
        double dx = (finalGoal.getX() + 0.5) - mob.getX();
        double dz = (finalGoal.getZ() + 0.5) - mob.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist > 14.0) {
            int stepX = mob.getBlockX() + (int) Math.round((dx / dist) * 13.0);
            int stepZ = mob.getBlockZ() + (int) Math.round((dz / dist) * 13.0);
            int stepY = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, stepX, stepZ);
            stepTarget = new BlockPos(stepX, stepY, stepZ);
        }

        double navSpeed = (mob instanceof net.minecraft.world.entity.npc.AbstractVillager) ? 0.72 : 1.05;
        mob.getNavigation().moveTo(stepTarget.getX() + 0.5, stepTarget.getY(), stepTarget.getZ() + 0.5, navSpeed);

        // Update Villager Brain WALK_TARGET so MCA Reborn / Vanilla Villager AI walks to the restaurant without getting pulled back to job site
        try {
            mob.getBrain().eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
            mob.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(stepTarget, 0.6F, 1));
            mob.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(stepTarget));
        } catch (Exception ignored) {}
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof PathfinderMob mob)) return;
        if (mob instanceof ChefCustomerEntity) return;
        if (mob.level().isClientSide || !mob.isAlive()) return;
        if (!mob.hasData(ModAttachments.CUSTOMER_ORDER)) return;

        CustomerOrderData order = mob.getData(ModAttachments.CUSTOMER_ORDER);
        int state = order.getState();
        if (state == CustomerOrderData.STATE_IDLE) return;

        // Pacify dining customers and protect against sunlight burning
        if (order.isBusyDining()) {
            if (mob.isOnFire()) {
                mob.clearFire();
            }
            if (mob.getTarget() != null) {
                mob.setTarget(null);
            }
        }

        BlockPos seatPos = order.getSeatPos();
        BlockPos tablePos = order.getTablePos();
        BlockPos shopPos = order.getShopPos();

        if (state == CustomerOrderData.STATE_WALKING_TO_SEAT) {
            if (seatPos == null || tablePos == null) {
                finishExternalDining(mob, order, false);
                return;
            }

            if (mob.tickCount % 20 == 0) {
                boolean seatValid = TableSeatScanner.isSeat(mob.level().getBlockState(seatPos));
                boolean tableValid = TableSeatScanner.isTable(mob.level().getBlockState(tablePos));
                if (!seatValid || !tableValid) {
                    finishExternalDining(mob, order, false);
                    return;
                }
            }

            Direction facing = order.getSeatFacing();
            BlockPos approach = getApproachPos(mob.level(), seatPos, facing, mob.blockPosition());
            double targetX = approach.getX() + 0.5;
            double targetZ = approach.getZ() + 0.5;

            double seatCenterX = seatPos.getX() + 0.5;
            double seatCenterZ = seatPos.getZ() + 0.5;

            double dxSeat = mob.getX() - seatCenterX;
            double dzSeat = mob.getZ() - seatCenterZ;
            double distSeatSq = dxSeat * dxSeat + dzSeat * dzSeat;

            double dxApproach = mob.getX() - targetX;
            double dzApproach = mob.getZ() - targetZ;
            double distApproachSq = dxApproach * dxApproach + dzApproach * dzApproach;

            double verticalDist = Math.abs(mob.getY() - seatPos.getY());

            // Only consider mob "on the table" if they climbed on top of the table surface
            boolean onTopOfTable = (mob.getY() > tablePos.getY() + 0.7)
                    && mob.blockPosition().getX() == tablePos.getX()
                    && mob.blockPosition().getZ() == tablePos.getZ();

            // Track movement to detect when customer gets stuck against table/chairs
            double distMovedSq = mob.distanceToSqr(order.getLastTrackedX(), order.getLastTrackedY(), order.getLastTrackedZ());
            if (distMovedSq < 0.04) {
                order.incrementStuckTicks();
            } else {
                order.resetStuckTicks();
                order.setLastTrackedPos(mob.getX(), mob.getY(), mob.getZ());
            }

            double distToTableSq = mob.distanceToSqr(Vec3.atBottomCenterOf(tablePos));
            boolean stuckNearDiningSpot = order.getStuckTicks() >= 20 && (distSeatSq <= 6.25 || distToTableSq <= 4.0);

            // Mount if reached seat or approach, OR if stuck bumping into table/chair near dining spot
            if (!onTopOfTable && verticalDist <= 1.5 && ((distApproachSq < 2.5 || distSeatSq < 2.8) || stuckNearDiningSpot)) {
                mountExternalVillagerSeat(mob, order);
                order.setState(CustomerOrderData.STATE_WAITING_ORDER);
            } else {
                // Refresh navigation only when idle or every 30 ticks (prevents path oscillation into table corner)
                if (mob.tickCount % 30 == 0 || (mob.getNavigation().isDone() && mob.tickCount % 10 == 0)) {
                    navigateVillagerTowards(mob, shopPos, approach);
                }
                order.decrementPatience();
                if (order.getPatienceTicks() <= 0) {
                    finishExternalDining(mob, order, false);
                }
            }
        } else if (state == CustomerOrderData.STATE_WAITING_IN_QUEUE) {
            if (shopPos == null) {
                finishExternalDining(mob, order, false);
                return;
            }

            BlockPos waitTarget = order.getWaitPos();
            if (waitTarget == null) {
                if (mob.level().getBlockEntity(shopPos) instanceof ShopBellBlockEntity bell) {
                    waitTarget = bell.getOutsideQueueWaitingPos((ServerLevel) mob.level(), 0);
                    order.setWaitPos(waitTarget);
                } else {
                    waitTarget = shopPos;
                }
            }

            double distWaitSq = mob.distanceToSqr(Vec3.atBottomCenterOf(waitTarget));
            if (distWaitSq > 4.5) {
                // Customer is walking towards the outside waiting area
                if (mob.tickCount % 20 == 0 || (mob.getNavigation().isDone() && mob.tickCount % 10 == 0)) {
                    navigateVillagerTowards(mob, shopPos, waitTarget);
                }
            } else {
                // Standing in the outdoor queue waiting for a table
                mob.getNavigation().stop();
                mob.getLookControl().setLookAt(shopPos.getX() + 0.5, shopPos.getY() + 0.5, shopPos.getZ() + 0.5);

                order.decrementPatience();

                if (mob.tickCount % 40 == 0 && mob.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            mob.getX(), mob.getY() + mob.getEyeHeight() + 0.3, mob.getZ(),
                            1, 0.1, 0.1, 0.1, 0.02);
                }

                if (order.getPatienceTicks() <= 0) {
                    // 30 seconds expired without a table! Customer leaves angrily and reduces Popularity
                    if (mob.level().getBlockEntity(shopPos) instanceof ShopBellBlockEntity bell) {
                        int penalty = com.mrzero784.chefandserve.common.config.ChefServerConfig.POPULARITY_PENALTY_WRONG_ORDER.get();
                        bell.addPopularity(-penalty);
                        bell.incrementAngryCustomers();
                        bell.removeFromQueue(mob.getUUID());
                    }
                    if (mob.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                                mob.getX(), mob.getY() + mob.getEyeHeight() + 0.5, mob.getZ(),
                                3, 0.25, 0.25, 0.25, 0.0);
                    }
                    mob.level().playSound(null, mob.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.8f, 1.0f);
                    finishExternalDining(mob, order, false);
                    return;
                }
            }
        } else if (state == CustomerOrderData.STATE_WAITING_ORDER || state == CustomerOrderData.STATE_WAITING_FOOD) {
            if (seatPos == null || tablePos == null ||
                !TableSeatScanner.isSeat(mob.level().getBlockState(seatPos)) ||
                !TableSeatScanner.isTable(mob.level().getBlockState(tablePos))) {
                finishExternalDining(mob, order, false);
                return;
            }

            if (!mob.isPassenger()) {
                mountExternalVillagerSeat(mob, order);
            }

            if (mob.getVehicle() instanceof InvisibleSeatEntity seat) {
                if (seat.getOrderState() != state) {
                    seat.setOrderState(state);
                }
                if (seat.getPrimaryDish() != order.getPrimaryDish()) {
                    seat.setPrimaryDish(order.getPrimaryDish());
                }
            }

            float tableYaw = order.getSeatFacing().toYRot();
            mob.setYRot(tableYaw);
            mob.setYBodyRot(tableYaw);

            order.decrementPatience();
            if (order.getPatienceTicks() <= 0) {
                finishExternalDining(mob, order, false);
            }
        } else if (state == CustomerOrderData.STATE_EATING) {
            if (seatPos == null || tablePos == null ||
                !TableSeatScanner.isSeat(mob.level().getBlockState(seatPos)) ||
                !TableSeatScanner.isTable(mob.level().getBlockState(tablePos))) {
                finishExternalDining(mob, order, false);
                return;
            }

            if (!mob.isPassenger()) {
                mountExternalVillagerSeat(mob, order);
            }

            if (mob.getVehicle() instanceof InvisibleSeatEntity seat && seat.getOrderState() != CustomerOrderData.STATE_EATING) {
                seat.setOrderState(CustomerOrderData.STATE_EATING);
            }

            float tableYaw = order.getSeatFacing().toYRot();
            mob.setYRot(tableYaw);
            mob.setYBodyRot(tableYaw);

            int timer = order.getEatingTimer() + 1;
            order.setEatingTimer(timer);
            if (timer % 10 == 0) {
                mob.level().playSound(null, mob.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.6f, 1.0f);
            }
            if (timer >= 60) {
                if (!order.isRewardsGiven()) {
                    giveVillagerRewardsToPlayer(null, mob, order);
                }
                finishExternalDining(mob, order, true);
            }
        } else if (state == CustomerOrderData.STATE_LEAVING) {
            int timer = order.getLeavingTimer() + 1;
            order.setLeavingTimer(timer);
            if (timer == 35 && shopPos != null) {
                // After walking toward the shop bell entrance, walk outward toward the village/colony
                double angle = mob.getRandom().nextDouble() * Math.PI * 2.0;
                int exitX = shopPos.getX() + (int) Math.round(Math.cos(angle) * 14.0);
                int exitZ = shopPos.getZ() + (int) Math.round(Math.sin(angle) * 14.0);
                int exitY = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, exitX, exitZ);
                BlockPos exitPos = new BlockPos(exitX, exitY, exitZ);
                if (ModList.get().isLoaded("minecolonies") && MinecoloniesCompat.isCitizen(mob)) {
                    MinecoloniesCompat.navigateCitizen(mob, exitPos, 1.0, true);
                } else {
                    mob.getNavigation().moveTo(exitPos.getX() + 0.5, exitPos.getY(), exitPos.getZ() + 0.5, 0.65);
                    try {
                        mob.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(exitPos, 0.55F, 2));
                    } catch (Exception ignored) {}
                }
            } else if (timer >= 100) {
                if (order.isTemporary()) {
                    if (mob.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.POOF,
                                mob.getX(), mob.getY() + 0.5, mob.getZ(),
                                12, 0.35, 0.5, 0.35, 0.05);
                    }
                    mob.discard();
                } else {
                    // Return villager/citizen to normal village/colony AI life without despawning!
                    order.setState(CustomerOrderData.STATE_IDLE);
                }
            }
        }
    }

    public static BlockPos getApproachPos(Level level, BlockPos seatPos, Direction facing) {
        return getApproachPos(level, seatPos, facing, null);
    }

    public static BlockPos getApproachPos(Level level, BlockPos seatPos, Direction facing, BlockPos mobPos) {
        Direction back = facing.getOpposite();
        Direction left = facing.getClockWise();
        Direction right = facing.getCounterClockWise();

        Direction[] candidates = new Direction[]{back, left, right};
        List<BlockPos> validApproaches = new ArrayList<>();
        for (Direction dir : candidates) {
            BlockPos adj = seatPos.relative(dir);
            if (TableSeatScanner.hasWalkableApproach(level, adj)) {
                validApproaches.add(adj);
            }
        }
        if (validApproaches.isEmpty()) {
            return seatPos.relative(back);
        }
        if (mobPos != null && validApproaches.size() > 1) {
            // Pick approach closest to the mob's position so they don't awkwardly walk past the table
            validApproaches.sort((a, b) -> Double.compare(a.distSqr(mobPos), b.distSqr(mobPos)));
        }
        return validApproaches.get(0);
    }

    private static void mountExternalVillagerSeat(PathfinderMob mob, CustomerOrderData order) {
        BlockPos seatPos = order.getSeatPos();
        if (seatPos == null) return;
        double seatCenterX = seatPos.getX() + 0.5;
        double seatCenterY = seatPos.getY() + order.getSeatHeight();
        double seatCenterZ = seatPos.getZ() + 0.5;
        float tableYaw = order.getSeatFacing().toYRot();
        mob.getNavigation().stop();
        try {
            mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        } catch (Exception ignored) {}

        // Clean up any stale invisible seats at this position
        AABB seatBox = new AABB(seatPos).inflate(0.5, 0.8, 0.5);
        List<InvisibleSeatEntity> staleSeats = mob.level().getEntitiesOfClass(InvisibleSeatEntity.class, seatBox);
        for (InvisibleSeatEntity stale : staleSeats) {
            if (!stale.hasPassenger(mob)) {
                stale.discard();
            }
        }

        mob.moveTo(seatCenterX, seatCenterY, seatCenterZ, tableYaw, 0.0F);
        InvisibleSeatEntity seatEntity = InvisibleSeatEntity.create(mob.level(), seatPos, order.getSeatHeight(), order.getSeatFacing());
        seatEntity.setOrderState(order.getState() == CustomerOrderData.STATE_WALKING_TO_SEAT
                ? CustomerOrderData.STATE_WAITING_ORDER
                : order.getState());
        seatEntity.setPrimaryDish(order.getPrimaryDish());
        mob.level().addFreshEntity(seatEntity);
        mob.startRiding(seatEntity, true);
        mob.setYRot(tableYaw);
        mob.setYBodyRot(tableYaw);
        mob.setYHeadRot(tableYaw);
    }

    public static void finishExternalDining(PathfinderMob mob, CustomerOrderData order, boolean happy) {
        mob.stopRiding();
        moveVillagerToStandUpFloorPos(mob, order);

        BlockPos shopPos = order.getShopPos();
        BlockPos seatPos = order.getSeatPos();
        if (shopPos != null && mob.level().getBlockEntity(shopPos) instanceof ShopBellBlockEntity bell) {
            if (seatPos != null) {
                bell.releaseSeat(seatPos);
            }
            bell.removeFromQueue(mob.getUUID());
        }

        // Apply per-villager dining cooldown so they don't repeatedly come back right away
        order.setCooldownUntilGameTime(mob.level().getGameTime() + CustomerOrderData.DINING_COOLDOWN_TICKS);

        if (happy) {
            mob.level().playSound(null, mob.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.4f);
            order.setState(CustomerOrderData.STATE_LEAVING);
            order.setLeavingTimer(0);

            // Walk toward the shop entrance/bell first to exit the building cleanly
            BlockPos exitTarget = (shopPos != null) ? shopPos : mob.blockPosition();
            if (ModList.get().isLoaded("minecolonies") && MinecoloniesCompat.isCitizen(mob)) {
                MinecoloniesCompat.navigateCitizen(mob, exitTarget, 1.0, true);
            } else {
                mob.getNavigation().moveTo(exitTarget.getX() + 0.5, exitTarget.getY(), exitTarget.getZ() + 0.5, 0.68);
                try {
                    mob.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(exitTarget, 0.58F, 1));
                } catch (Exception ignored) {}
            }
        } else {
            mob.level().playSound(null, mob.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.8f, 1.0f);
            if (order.isTemporary()) {
                order.setState(CustomerOrderData.STATE_LEAVING);
                order.setLeavingTimer(0);
                BlockPos exitTarget = (shopPos != null) ? shopPos : mob.blockPosition();
                mob.getNavigation().moveTo(exitTarget.getX() + 0.5, exitTarget.getY(), exitTarget.getZ() + 0.5, 0.68);
            } else {
                order.setState(CustomerOrderData.STATE_IDLE);
            }
        }
    }

    private static void moveVillagerToStandUpFloorPos(PathfinderMob mob, CustomerOrderData order) {
        BlockPos seatPos = order.getSeatPos();
        if (seatPos == null) return;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (dir == order.getSeatFacing()) continue;
            BlockPos adj = seatPos.relative(dir);
            if (mob.level().getBlockState(adj).getCollisionShape(mob.level(), adj).isEmpty() &&
                mob.level().getBlockState(adj.above()).getCollisionShape(mob.level(), adj.above()).isEmpty()) {
                mob.setPos(adj.getX() + 0.5, adj.getY(), adj.getZ() + 0.5);
                return;
            }
        }
        mob.setPos(seatPos.getX() + 0.5, seatPos.getY() + 0.5, seatPos.getZ() + 0.5);
    }

    private static void giveVillagerRewardsToPlayer(Player player, LivingEntity mob, CustomerOrderData order) {
        if (!(mob.level() instanceof ServerLevel serverLevel)) return;

        int cTier = order.getCustomerTier();
        if (order.isOffMenu() && cTier >= 3) {
            cTier = Math.min(5, cTier + 1); // +1 Loot Tier for off-menu orders!
        }
        List<ItemStack> drops;
        if (com.mrzero784.chefandserve.common.config.CustomLootConfig.isCustomLootEnabled()) {
            drops = new ArrayList<>(com.mrzero784.chefandserve.common.config.CustomLootConfig.rollCustomLoot(cTier, order.getServedStars(), mob.getRandom()));
        } else {
            ResourceLocation lootTableId = ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "customer_rewards/tier_" + cTier);
            ResourceKey<LootTable> lootKey = ResourceKey.create(Registries.LOOT_TABLE, lootTableId);
            LootTable lootTable = serverLevel.getServer().reloadableRegistries().getLootTable(lootKey);

            LootParams params = new LootParams.Builder(serverLevel)
                    .withParameter(LootContextParams.THIS_ENTITY, mob)
                    .withParameter(LootContextParams.ORIGIN, mob.position())
                    .create(LootContextParamSets.GIFT);

            drops = new ArrayList<>(lootTable.getRandomItems(params));

            // Add dynamic modded minerals, ingots, and gems from all installed mods!
            drops.addAll(com.mrzero784.chefandserve.common.util.DynamicRewardHelper.rollBonusRewards(cTier, order.getServedStars(), mob.getRandom()));
        }

        // Fallback if empty
        if (drops.isEmpty() && mob instanceof PathfinderMob pathfinderMob) {
            List<Item> rewards = FoodProficiencyHelper.getRewardItemsForVillager(pathfinderMob);
            if (!rewards.isEmpty()) {
                int stars = order.getServedStars();
                int baseCount = (stars >= 5) ? 3 : (stars >= 3 ? 2 : 1);
                if (!order.isPrimaryMatch()) {
                    baseCount = Math.max(1, Math.round(baseCount * 0.7f));
                }
                for (int i = 0; i < Math.max(1, baseCount); i++) {
                    Item rewardItem = rewards.get(mob.getRandom().nextInt(rewards.size()));
                    drops.add(new ItemStack(rewardItem, 1 + (stars >= 4 && mob.getRandom().nextBoolean() ? 1 : 0)));
                }
            }
        }

        // Give loot directly to the serving player!
        if (player != null && player.isAlive()) {
            for (ItemStack drop : drops) {
                if (order.getServedStars() >= 5 && drop.getMaxStackSize() > 1 && mob.getRandom().nextBoolean()) {
                    drop.grow(1);
                }
                if (!player.getInventory().add(drop)) {
                    player.drop(drop, false);
                }
            }
            player.playSound(SoundEvents.ITEM_PICKUP, 0.7f, 1.2f);
        } else {
            // Fallback: spawn on table/ground if player is not present
            for (ItemStack drop : drops) {
                mob.spawnAtLocation(drop);
            }
        }
    }

    public static boolean tryServeExternalCustomer(Player player, LivingEntity living, ItemStack stack) {
        if (stack.isEmpty() || !living.hasData(ModAttachments.CUSTOMER_ORDER)) return false;

        CustomerOrderData order = living.getData(ModAttachments.CUSTOMER_ORDER);
        if (!order.hasActiveOrder()) return false;

        boolean matchesPrimary = (stack.getItem() == order.getPrimaryDish());
        boolean matchesSecondary = order.getSecondaryDishes().contains(stack.getItem());

        if (!player.level().isClientSide) {
            BlockPos shopPos = order.getShopPos();
            ShopBellBlockEntity bell = (shopPos != null && player.level().getBlockEntity(shopPos) instanceof ShopBellBlockEntity b) ? b : null;

            if (matchesPrimary || matchesSecondary) {
                // Correct dish!
                if (player != null) {
                    order.setServingPlayerUUID(player.getUUID());
                }
                int stars = 1;
                ChefFoodData foodData = stack.get(ModDataComponents.CHEF_FOOD);
                if (foodData != null) {
                    stars = foodData.starTier();
                }

                boolean isFast = (order.getPatienceTicks() >= 3000);
                order.setServedStars(stars);
                order.setPrimaryMatch(matchesPrimary);
                order.setEatingTimer(0);
                order.setState(CustomerOrderData.STATE_EATING);

                // Give rewards directly to player immediately upon serving!
                giveVillagerRewardsToPlayer(player, living, order);
                order.setRewardsGiven(true);

                if (living.getVehicle() instanceof InvisibleSeatEntity seat) {
                    seat.setOrderState(CustomerOrderData.STATE_EATING);
                }

                ItemStack servedCopy = stack.copyWithCount(1);
                stack.shrink(1);
                living.level().playSound(null, living.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8f, 1.0f);

                if (player.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.HEART,
                            living.getX(), living.getY() + 1.2, living.getZ(),
                            6, 0.35, 0.35, 0.35, 0.1);
                    if (bell != null) {
                        int foodTier = FoodTierHelper.getFoodTier(stack);
                        bell.recordServiceResult(true, isFast, matchesPrimary, foodTier, serverLevel);
                    }
                }

                if (player instanceof ServerPlayer serverPlayer) {
                    rewardMcaHeartsAndMood(living, serverPlayer, stars);
                    if (ModList.get().isLoaded("minecolonies") && MinecoloniesCompat.isCitizen(living)) {
                        MinecoloniesCompat.onCitizenServedFood(living, serverPlayer, servedCopy, stars);
                    }
                }

                player.sendSystemMessage(Component.translatable("message.chefandserve.guest_served", living.getDisplayName())
                        .withStyle(ChatFormatting.GREEN));
            } else {
                // Wrong dish! Customer is angry, shows angry particles, and leaves without paying!
                order.setServedStars(0);
                stack.shrink(1);

                if (player.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                            living.getX(), living.getY() + 1.2, living.getZ(),
                            8, 0.4, 0.4, 0.4, 0.05);
                    if (bell != null) {
                        bell.recordServiceResult(false, false, false, 1, serverLevel);
                    }
                }
                living.level().playSound(null, living.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0f, 0.9f);

                player.sendSystemMessage(Component.translatable("message.chefandserve.wrong_dish_served", living.getDisplayName())
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));

                if (living.isPassenger()) {
                    living.stopRiding();
                }
                if (living instanceof PathfinderMob mob) {
                    finishExternalDining(mob, order, false);
                }
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof LivingEntity living)) return;
        if (living instanceof ChefCustomerEntity) return;

        if (handleExternalCustomerInteraction(event.getEntity(), living)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getEntity().level().isClientSide));
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof LivingEntity living)) return;
        if (living instanceof ChefCustomerEntity) return;

        if (handleExternalCustomerInteraction(event.getEntity(), living)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getEntity().level().isClientSide));
        }
    }

    private static boolean handleExternalCustomerInteraction(Player player, LivingEntity living) {
        // Client-side check via synced InvisibleSeatEntity so MCA Reborn's dialogue GUI is blocked on the client too!
        if (player.level().isClientSide) {
            return living.getVehicle() instanceof InvisibleSeatEntity seat && seat.hasActiveOrder();
        }

        if (!living.hasData(ModAttachments.CUSTOMER_ORDER)) return false;

        CustomerOrderData order = living.getData(ModAttachments.CUSTOMER_ORDER);
        if (!order.hasActiveOrder()) return false;

        int state = order.getState();
        ItemStack heldItem = player.getMainHandItem();
        String profName = FoodProficiencyHelper.getProfessionDisplayName(living);
        String customerTitle = living.getDisplayName().getString() + " (" + profName + ")";

        if (state == CustomerOrderData.STATE_WAITING_ORDER) {
            if (player instanceof ServerPlayer serverPlayer) {
                order.setState(CustomerOrderData.STATE_WAITING_FOOD);
                if (living.getVehicle() instanceof InvisibleSeatEntity seat) {
                    seat.setOrderState(CustomerOrderData.STATE_WAITING_FOOD);
                    seat.setPrimaryDish(order.getPrimaryDish());
                }
                openExternalOrderMenu(serverPlayer, living, customerTitle, order);
                living.level().playSound(null, living.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8f, 1.1f);
            }
            return true;
        } else if (state == CustomerOrderData.STATE_WAITING_FOOD) {
            if (tryServeExternalCustomer(player, living, heldItem)) {
                return true;
            } else {
                if (player instanceof ServerPlayer serverPlayer) {
                    openExternalOrderMenu(serverPlayer, living, customerTitle, order);
                }
                return true;
            }
        }

        return false;
    }

    private static void openExternalOrderMenu(ServerPlayer serverPlayer, LivingEntity customer, String customerTitle, CustomerOrderData order) {
        serverPlayer.openMenu(
                new SimpleMenuProvider(
                        (containerId, inv, p) -> new OrderMenu(containerId, inv, customer, customerTitle, order.getPrimaryDish(), order.getSecondaryDishes(), order.getCustomerTier(), order.isOffMenu()),
                        Component.literal(customerTitle)
                ),
                buf -> OrderMenu.writeData(buf, customer, customerTitle, order.getPrimaryDish(), order.getSecondaryDishes(), order.getCustomerTier(), order.isOffMenu())
        );
    }

    private static void rewardMcaHeartsAndMood(LivingEntity villager, ServerPlayer player, int stars) {
        try {
            Method getVillagerBrain = villager.getClass().getMethod("getVillagerBrain");
            Object mcaBrain = getVillagerBrain.invoke(villager);
            if (mcaBrain != null) {
                Method rewardHearts = mcaBrain.getClass().getMethod("rewardHearts", ServerPlayer.class, int.class);
                rewardHearts.invoke(mcaBrain, player, stars * 2);

                Method modifyMood = mcaBrain.getClass().getMethod("modifyMoodValue", int.class);
                modifyMood.invoke(mcaBrain, stars * 3);
            }
        } catch (Exception ignored) {}
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        // Prevent dining customers from targeting anyone while eating
        if (event.getEntity().hasData(ModAttachments.CUSTOMER_ORDER)) {
            CustomerOrderData order = event.getEntity().getData(ModAttachments.CUSTOMER_ORDER);
            if (order.isBusyDining()) {
                event.setNewAboutToBeSetTarget(null);
                return;
            }
        }

        // Prevent other mobs (e.g. Iron Golems / Hostiles) from targeting dining customers
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target != null && target.hasData(ModAttachments.CUSTOMER_ORDER)) {
            CustomerOrderData order = target.getData(ModAttachments.CUSTOMER_ORDER);
            if (order.isBusyDining()) {
                event.setNewAboutToBeSetTarget(null);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getEntity().hasData(ModAttachments.CUSTOMER_ORDER)) {
            CustomerOrderData order = event.getEntity().getData(ModAttachments.CUSTOMER_ORDER);
            if (order.isBusyDining()) {
                if (event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FIRE) ||
                    event.getSource().is(net.minecraft.tags.DamageTypeTags.PANIC_CAUSES)) {
                    event.setCanceled(true);
                    event.getEntity().clearFire();
                }
            }
        }
    }
}
