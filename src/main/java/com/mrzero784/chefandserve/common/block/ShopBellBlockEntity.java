package com.mrzero784.chefandserve.common.block;

import com.mrzero784.chefandserve.common.attachment.CustomerOrderData;
import com.mrzero784.chefandserve.common.attachment.ModAttachments;
import com.mrzero784.chefandserve.common.compat.McaCompat;
import com.mrzero784.chefandserve.common.compat.MinecoloniesCompat;
import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.component.RestaurantData;
import com.mrzero784.chefandserve.common.config.ChefServerConfig;
import com.mrzero784.chefandserve.common.entity.CustomerVariant;
import com.mrzero784.chefandserve.common.entity.ChefCustomerEntity;
import com.mrzero784.chefandserve.common.entity.InvisibleSeatEntity;
import com.mrzero784.chefandserve.common.entity.ModEntities;
import com.mrzero784.chefandserve.common.event.CustomerInteractEvents;
import com.mrzero784.chefandserve.common.tag.ModTags;
import com.mrzero784.chefandserve.common.util.DiningSpot;
import com.mrzero784.chefandserve.common.util.RestaurantUpgradeHelper;
import com.mrzero784.chefandserve.common.util.TableSeatScanner;
import com.mrzero784.chefandserve.common.proficiency.FoodTierHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

public class ShopBellBlockEntity extends BlockEntity {

    private BlockPos pos1 = null;
    private BlockPos pos2 = null;
    private boolean isOpen = false;
    private final List<DiningSpot> cachedSpots = new ArrayList<>();
    private final Set<BlockPos> occupiedSeats = new HashSet<>();
    private final List<java.util.UUID> waitingQueue = new ArrayList<>();
    private int spawnCooldown = 100; // Ticks until next customer spawn check

    // Restaurant details & progression
    private String restaurantName = "Chef and Serve";
    private int popularity = 0;
    private int restaurantTier = 1;
    private int totalServed = 0;
    private int happyCustomers = 0;
    private int angryCustomers = 0;
    private double popularityRemainder = 0.0;
    private final List<net.minecraft.resources.ResourceLocation> menuDishIds = new ArrayList<>();

    public ShopBellBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SHOP_BELL.get(), pos, blockState);
    }

    public void setZone(BlockPos p1, BlockPos p2) {
        this.pos1 = p1;
        this.pos2 = p2;
        rescanSpots();
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private static final Set<BlockPos> LOADED_BELLS = new HashSet<>();

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide) {
            LOADED_BELLS.add(this.worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        LOADED_BELLS.remove(this.worldPosition);
    }

    public static ShopBellBlockEntity findNearestBell(Level level, BlockPos pos, double maxDistSq) {
        if (level == null || level.isClientSide) return null;
        ShopBellBlockEntity nearest = null;
        double bestDist = maxDistSq;
        for (BlockPos bPos : new ArrayList<>(LOADED_BELLS)) {
            if (level.isLoaded(bPos) && level.getBlockEntity(bPos) instanceof ShopBellBlockEntity bell) {
                double dist = pos.distSqr(bPos);
                if (dist < bestDist) {
                    bestDist = dist;
                    nearest = bell;
                }
            } else {
                LOADED_BELLS.remove(bPos);
            }
        }
        return nearest;
    }

    public void saveToItem(ItemStack stack) {
        RestaurantData data = new RestaurantData(
                this.restaurantName,
                this.popularity,
                this.restaurantTier,
                this.totalServed,
                this.happyCustomers,
                this.angryCustomers,
                Optional.ofNullable(this.pos1),
                Optional.ofNullable(this.pos2),
                new ArrayList<>(this.menuDishIds)
        );
        stack.set(ModDataComponents.RESTAURANT_DATA, data);
    }

    public static String sanitizeRestaurantName(String name) {
        if (name == null) return "Chef and Serve";
        String clean = name.replaceAll("[\\p{So}\\p{Cn}\\uD800-\\uDFFF]", "").trim();
        return clean.isEmpty() ? "Chef and Serve" : clean;
    }

    public void loadFromItem(ItemStack stack) {
        RestaurantData data = stack.get(ModDataComponents.RESTAURANT_DATA);
        if (data != null) {
            this.restaurantName = sanitizeRestaurantName(data.name());
            this.popularity = data.popularity();
            this.restaurantTier = data.tier();
            this.totalServed = data.totalServed();
            this.happyCustomers = data.happyCustomers();
            this.angryCustomers = data.angryCustomers();
            this.pos1 = data.pos1().orElse(null);
            this.pos2 = data.pos2().orElse(null);
            this.menuDishIds.clear();
            this.menuDishIds.addAll(data.menuDishes());
            rescanSpots();
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    }

    public void rescanSpots() {
        cachedSpots.clear();
        if (level != null && pos1 != null && pos2 != null) {
            cachedSpots.addAll(TableSeatScanner.scanShopZone(level, pos1, pos2));
        }
    }

    public boolean toggleOpen() {
        if (!this.isOpen && !canOpenShop()) {
            return false;
        }
        this.isOpen = !this.isOpen;
        if (this.isOpen) {
            rescanSpots();
            this.spawnCooldown = 40; // Spawn first guest soon after opening
        }
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return this.isOpen;
    }

    public boolean isOpen() {
        return isOpen;
    }

    public BlockPos getPos1() {
        return pos1;
    }

    public BlockPos getPos2() {
        return pos2;
    }

    public List<DiningSpot> getCachedSpots() {
        return cachedSpots;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public void setRestaurantName(String name) {
        if (name != null) {
            String clean = sanitizeRestaurantName(name);
            if (!clean.isEmpty()) {
                this.restaurantName = clean;
                setChanged();
                if (level != null && !level.isClientSide) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                }
            }
        }
    }

    public int getPopularity() {
        return popularity;
    }

    public void setPopularity(int popularity) {
        this.popularity = Math.clamp(popularity, -100, 100);
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void addPopularity(int delta) {
        setPopularity(this.popularity + delta);
    }

    public int getRestaurantTier() {
        return restaurantTier;
    }

    public void setRestaurantTier(int tier) {
        this.restaurantTier = Math.clamp(tier, 1, 5);
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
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

    public void incrementAngryCustomers() {
        this.angryCustomers++;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void addToQueue(java.util.UUID uuid) {
        if (!waitingQueue.contains(uuid)) {
            waitingQueue.add(uuid);
        }
    }

    public void removeFromQueue(java.util.UUID uuid) {
        waitingQueue.remove(uuid);
    }

    public List<java.util.UUID> getWaitingQueue() {
        return Collections.unmodifiableList(waitingQueue);
    }

    public void cleanWaitingQueue(ServerLevel serverLevel) {
        waitingQueue.removeIf(uuid -> {
            net.minecraft.world.entity.Entity entity = serverLevel.getEntity(uuid);
            if (entity == null || !entity.isAlive()) return true;
            if (entity instanceof ChefCustomerEntity cce) {
                return cce.getState() != ChefCustomerEntity.STATE_WAITING_IN_QUEUE;
            }
            if (entity.hasData(ModAttachments.CUSTOMER_ORDER)) {
                return entity.getData(ModAttachments.CUSTOMER_ORDER).getState() != CustomerOrderData.STATE_WAITING_IN_QUEUE;
            }
            return true;
        });
    }

    public java.util.UUID pollNextWaitingCustomer(ServerLevel serverLevel) {
        cleanWaitingQueue(serverLevel);
        if (waitingQueue.isEmpty()) return null;
        return waitingQueue.remove(0);
    }

    public boolean isInsideShopZone(BlockPos pos) {
        if (pos1 == null || pos2 == null || pos == null) return false;
        int minX = Math.min(pos1.getX(), pos2.getX());
        int maxX = Math.max(pos1.getX(), pos2.getX());
        int minY = Math.min(pos1.getY(), pos2.getY()) - 1;
        int maxY = Math.max(pos1.getY(), pos2.getY()) + 2;
        int minZ = Math.min(pos1.getZ(), pos2.getZ());
        int maxZ = Math.max(pos1.getZ(), pos2.getZ());
        return pos.getX() >= minX && pos.getX() <= maxX &&
               pos.getY() >= minY && pos.getY() <= maxY &&
               pos.getZ() >= minZ && pos.getZ() <= maxZ;
    }

    public BlockPos getOutsideQueueWaitingPos(ServerLevel level, int queueIndex) {
        if (pos1 == null || pos2 == null) {
            return worldPosition.offset(3, 0, 3);
        }

        int minX = Math.min(pos1.getX(), pos2.getX());
        int maxX = Math.max(pos1.getX(), pos2.getX());
        int minZ = Math.min(pos1.getZ(), pos2.getZ());
        int maxZ = Math.max(pos1.getZ(), pos2.getZ());

        double centerX = (minX + maxX) / 2.0;
        double centerZ = (minZ + maxZ) / 2.0;

        // Vector from restaurant center through shop bell pointing outwards towards the outside
        double dirX = worldPosition.getX() - centerX;
        double dirZ = worldPosition.getZ() - centerZ;
        double len = Math.sqrt(dirX * dirX + dirZ * dirZ);
        if (len < 0.1) {
            dirX = 0;
            dirZ = 1;
            len = 1.0;
        }
        double normX = dirX / len;
        double normZ = dirZ / len;

        // Perpendicular vector for queue spacing
        double perpX = -normZ;
        double perpZ = normX;

        // Find primary outside anchor on walkable ground outside the shop zone
        BlockPos bestAnchor = null;
        for (int r = 1; r <= 14; r++) {
            int cx = worldPosition.getX() + (int) Math.round(normX * r);
            int cz = worldPosition.getZ() + (int) Math.round(normZ * r);
            int cy = worldPosition.getY();

            for (int dy = -2; dy <= 2; dy++) {
                BlockPos candidate = new BlockPos(cx, cy + dy, cz);
                if (!isInsideShopZone(candidate) && TableSeatScanner.hasWalkableApproach(level, candidate)) {
                    bestAnchor = candidate;
                    break;
                }
            }
            if (bestAnchor != null) break;
        }

        // If direct vector didn't find a walkable floor, search in expanding rings around the bell
        if (bestAnchor == null) {
            for (int r = 2; r <= 10; r++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                        BlockPos candidate = worldPosition.offset(dx, 0, dz);
                        for (int dy = -2; dy <= 2; dy++) {
                            BlockPos p = candidate.above(dy);
                            if (!isInsideShopZone(p) && TableSeatScanner.hasWalkableApproach(level, p)) {
                                bestAnchor = p;
                                break;
                            }
                        }
                        if (bestAnchor != null) break;
                    }
                    if (bestAnchor != null) break;
                }
                if (bestAnchor != null) break;
            }
        }

        if (bestAnchor == null) {
            bestAnchor = worldPosition.offset((int) (normX * 4), 0, (int) (normZ * 4));
        }

        // Offset per queueIndex so waiting customers don't overlap on a single block
        if (queueIndex > 0) {
            int lineOffset = (queueIndex + 1) / 2;
            int sign = (queueIndex % 2 == 1) ? 1 : -1;
            int offX = (int) Math.round(perpX * lineOffset * sign + normX * (queueIndex * 0.5));
            int offZ = (int) Math.round(perpZ * lineOffset * sign + normZ * (queueIndex * 0.5));
            BlockPos slotted = bestAnchor.offset(offX, 0, offZ);
            for (int dy = -2; dy <= 2; dy++) {
                BlockPos p = slotted.above(dy);
                if (!isInsideShopZone(p) && TableSeatScanner.hasWalkableApproach(level, p)) {
                    return p;
                }
            }
        }

        return bestAnchor;
    }

    public List<net.minecraft.resources.ResourceLocation> getMenuDishIds() {
        return Collections.unmodifiableList(menuDishIds);
    }

    public void setMenuDishIds(List<net.minecraft.resources.ResourceLocation> dishIds) {
        this.menuDishIds.clear();
        if (dishIds != null) {
            this.menuDishIds.addAll(dishIds);
        }
        if (this.isOpen && !canOpenShop()) {
            this.isOpen = false;
        }
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public List<net.minecraft.world.item.Item> getMenuDishes() {
        List<net.minecraft.world.item.Item> items = new ArrayList<>();
        for (net.minecraft.resources.ResourceLocation id : menuDishIds) {
            net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
            if (item != null && item != net.minecraft.world.item.Items.AIR) {
                items.add(item);
            }
        }
        return items;
    }

    public double getMenuSpeedBonusPct() {
        List<net.minecraft.world.item.Item> dishes = getMenuDishes();
        if (dishes.isEmpty()) return -20.0;
        double countBonus = Math.min(25.0, dishes.size() * 2.5); // Up to +25% for ~10 dishes
        double totalStars = 0;
        for (net.minecraft.world.item.Item item : dishes) {
            totalStars += FoodTierHelper.getFoodTier(item);
        }
        double avgStars = totalStars / dishes.size();
        double starBonus = Math.max(0.0, (avgStars - 1.0) * 7.5); // Up to +30% for 5-star avg
        return Math.round((countBonus + starBonus) * 10.0) / 10.0;
    }

    public double getAverageMenuStars() {
        List<net.minecraft.world.item.Item> dishes = getMenuDishes();
        if (dishes.isEmpty()) return 1.0;
        double totalStars = 0;
        for (net.minecraft.world.item.Item item : dishes) {
            totalStars += FoodTierHelper.getFoodTier(item);
        }
        return Math.round((totalStars / dishes.size()) * 10.0) / 10.0;
    }

    public int getEffectiveTier() {
        List<net.minecraft.world.item.Item> dishes = getMenuDishes();
        if (dishes.isEmpty()) return restaurantTier;
        double avg = getAverageMenuStars();
        int maxTier = 1;
        for (net.minecraft.world.item.Item item : dishes) {
            int t = FoodTierHelper.getFoodTier(item);
            if (t > maxTier) maxTier = t;
        }
        double score = (restaurantTier * 0.55) + (avg * 0.35) + (maxTier * 0.10);
        return Math.clamp((int) Math.round(score), 1, 5);
    }

    public int getUniqueTableCount() {
        Set<BlockPos> tables = new HashSet<>();
        for (DiningSpot s : cachedSpots) {
            tables.add(s.tablePos());
        }
        return tables.size();
    }

    public int getReqPopularityForNextTier() {
        return switch (restaurantTier) {
            case 1 -> ChefServerConfig.TIER_2_REQ_POPULARITY.get();
            case 2 -> ChefServerConfig.TIER_3_REQ_POPULARITY.get();
            case 3 -> ChefServerConfig.TIER_4_REQ_POPULARITY.get();
            case 4 -> ChefServerConfig.TIER_5_REQ_POPULARITY.get();
            default -> 100;
        };
    }

    public int getReqSeatsForNextTier() {
        return switch (restaurantTier) {
            case 1 -> ChefServerConfig.TIER_2_REQ_SEATS.get();
            case 2 -> ChefServerConfig.TIER_3_REQ_SEATS.get();
            case 3 -> ChefServerConfig.TIER_4_REQ_SEATS.get();
            case 4 -> ChefServerConfig.TIER_5_REQ_SEATS.get();
            default -> 64;
        };
    }

    public int getReqTablesForNextTier() {
        return getReqSeatsForNextTier();
    }

    public static int getReqMenuDishesForTier(int tier) {
        return switch (Math.clamp(tier, 1, 5)) {
            case 1 -> ChefServerConfig.TIER_1_REQ_MENU_DISHES.get();
            case 2 -> ChefServerConfig.TIER_2_REQ_MENU_DISHES.get();
            case 3 -> ChefServerConfig.TIER_3_REQ_MENU_DISHES.get();
            case 4 -> ChefServerConfig.TIER_4_REQ_MENU_DISHES.get();
            case 5 -> ChefServerConfig.TIER_5_REQ_MENU_DISHES.get();
            default -> 3;
        };
    }

    public int getReqMenuDishesForCurrentTier() {
        return getReqMenuDishesForTier(this.restaurantTier);
    }

    public int getReqMenuDishesForNextTier() {
        return getReqMenuDishesForTier(Math.min(5, this.restaurantTier + 1));
    }

    public int getReqTotalServedForTier(int tier) {
        return switch (Math.clamp(tier, 1, 5)) {
            case 2 -> ChefServerConfig.TIER_2_REQ_TOTAL_SERVED.get();
            case 3 -> ChefServerConfig.TIER_3_REQ_TOTAL_SERVED.get();
            case 4 -> ChefServerConfig.TIER_4_REQ_TOTAL_SERVED.get();
            case 5 -> ChefServerConfig.TIER_5_REQ_TOTAL_SERVED.get();
            default -> 0;
        };
    }

    public int getReqTotalServedForNextTier() {
        return getReqTotalServedForTier(Math.min(5, this.restaurantTier + 1));
    }

    public int getReqSatisfactionForTier(int tier) {
        return switch (Math.clamp(tier, 1, 5)) {
            case 2 -> ChefServerConfig.TIER_2_REQ_SATISFACTION.get();
            case 3 -> ChefServerConfig.TIER_3_REQ_SATISFACTION.get();
            case 4 -> ChefServerConfig.TIER_4_REQ_SATISFACTION.get();
            case 5 -> ChefServerConfig.TIER_5_REQ_SATISFACTION.get();
            default -> 0;
        };
    }

    public int getReqSatisfactionForNextTier() {
        return getReqSatisfactionForTier(Math.min(5, this.restaurantTier + 1));
    }

    public int getSatisfactionRate() {
        if (this.totalServed <= 0) return 0;
        return Math.clamp((this.happyCustomers * 100) / this.totalServed, 0, 100);
    }

    public int countDishesWithMinStar(int minStar) {
        int count = 0;
        for (net.minecraft.world.item.Item item : getMenuDishes()) {
            if (FoodTierHelper.getFoodTier(item) >= minStar) {
                count++;
            }
        }
        return count;
    }

    public int getReqStarDishesCountForTier(int tier) {
        return switch (Math.clamp(tier, 1, 5)) {
            case 2 -> ChefServerConfig.TIER_2_REQ_STAR_DISHES.get();
            case 3 -> ChefServerConfig.TIER_3_REQ_STAR_DISHES.get();
            case 4 -> ChefServerConfig.TIER_4_REQ_STAR_DISHES.get();
            case 5 -> ChefServerConfig.TIER_5_REQ_STAR5_DISHES.get();
            default -> 1;
        };
    }

    public int getReqStarDishesCountForNextTier() {
        return getReqStarDishesCountForTier(Math.min(5, this.restaurantTier + 1));
    }

    public int getMaxMenuDishStarTier() {
        List<net.minecraft.world.item.Item> dishes = getMenuDishes();
        if (dishes.isEmpty()) {
            return 0;
        }
        int maxStar = 0;
        for (net.minecraft.world.item.Item item : dishes) {
            int tier = FoodTierHelper.getFoodTier(item);
            if (tier > maxStar) {
                maxStar = tier;
            }
        }
        return maxStar;
    }

    public boolean hasRequiredMenuForTier(int targetTier) {
        int clampedTier = Math.clamp(targetTier, 1, 5);
        List<net.minecraft.world.item.Item> dishes = getMenuDishes();
        if (dishes.size() < getReqMenuDishesForTier(clampedTier)) {
            return false;
        }
        return switch (clampedTier) {
            case 1 -> getMaxMenuDishStarTier() >= 1;
            case 2 -> countDishesWithMinStar(2) >= ChefServerConfig.TIER_2_REQ_STAR_DISHES.get();
            case 3 -> countDishesWithMinStar(3) >= ChefServerConfig.TIER_3_REQ_STAR_DISHES.get();
            case 4 -> countDishesWithMinStar(4) >= ChefServerConfig.TIER_4_REQ_STAR_DISHES.get();
            case 5 -> countDishesWithMinStar(5) >= ChefServerConfig.TIER_5_REQ_STAR5_DISHES.get()
                    && countDishesWithMinStar(4) >= ChefServerConfig.TIER_5_REQ_STAR4_DISHES.get();
            default -> true;
        };
    }

    public boolean canOpenShop() {
        return hasRequiredMenuForTier(this.restaurantTier);
    }

    public boolean canUpgradeTier(Player player) {
        if (restaurantTier >= 5) return false;
        int nextTier = restaurantTier + 1;
        return cachedSpots.size() >= getReqSeatsForNextTier()
                && totalServed >= getReqTotalServedForNextTier()
                && getSatisfactionRate() >= getReqSatisfactionForNextTier()
                && hasRequiredMenuForTier(nextTier)
                && RestaurantUpgradeHelper.canAffordUpgrade(player, nextTier);
    }

    public boolean canUpgradeTier() {
        return canUpgradeTier(null);
    }

    public boolean upgradeTier(Player player) {
        if (!canUpgradeTier(player)) return false;
        if (!RestaurantUpgradeHelper.consumeUpgradeCosts(player, restaurantTier + 1)) return false;
        restaurantTier++;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return true;
    }

    public boolean upgradeTier() {
        return upgradeTier(null);
    }

    public void recordServiceResult(boolean success, boolean isFast, boolean isPrimaryMatch, ServerLevel serverLevel) {
        recordServiceResult(success, isFast, isPrimaryMatch, 1, serverLevel);
    }

    public void recordServiceResult(boolean success, boolean isFast, boolean isPrimaryMatch, int foodTier, ServerLevel serverLevel) {
        totalServed++;
        if (success) {
            happyCustomers++;
            // Base gain from food tier (Tier 1: 0.10, Tier 2: 0.20, Tier 3: 0.35, Tier 4: 0.55, Tier 5: 0.80)
            double baseGain = switch (Math.clamp(foodTier, 1, 5)) {
                case 1 -> 0.10;
                case 2 -> 0.20;
                case 3 -> 0.35;
                case 4 -> 0.55;
                case 5 -> 0.80;
                default -> 0.10;
            };

            // Service bonuses: Fast (<30s) = +1.0, Normal = +0.5, Primary favorite match = +1.0
            double speedBonus = isFast ? ChefServerConfig.POPULARITY_GAIN_FAST.get() : ChefServerConfig.POPULARITY_GAIN_NORMAL.get();
            double matchBonus = isPrimaryMatch ? ChefServerConfig.POPULARITY_GAIN_PRIMARY_BONUS.get() : 0.0;

            // Tier Difficulty Multiplier (Diminishing factor: higher restaurant tier makes gaining reputation harder)
            double tierDiffMult = switch (restaurantTier) {
                case 1 -> ChefServerConfig.TIER_1_POPULARITY_GAIN_MULT.get();
                case 2 -> ChefServerConfig.TIER_2_POPULARITY_GAIN_MULT.get();
                case 3 -> ChefServerConfig.TIER_3_POPULARITY_GAIN_MULT.get();
                case 4 -> ChefServerConfig.TIER_4_POPULARITY_GAIN_MULT.get();
                case 5 -> ChefServerConfig.TIER_5_POPULARITY_GAIN_MULT.get();
                default -> 1.0;
            };

            double netGain = (baseGain + speedBonus + matchBonus) * tierDiffMult;
            popularityRemainder += netGain;
            int intGain = (int) popularityRemainder;
            if (intGain > 0) {
                popularityRemainder -= intGain;
                addPopularity(intGain);
            }
        } else {
            angryCustomers++;
            addPopularity(-ChefServerConfig.POPULARITY_PENALTY_WRONG_ORDER.get());
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ShopBellBlockEntity bell) {
        if (!bell.isOpen || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        if (!bell.canOpenShop()) {
            bell.isOpen = false;
            bell.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
            return;
        }

        // Automatic live re-scan every 60 ticks (3 seconds) so newly placed or removed tables & seats update automatically
        if (level.getGameTime() % 60 == 0 && bell.pos1 != null && bell.pos2 != null) {
            bell.rescanSpots();
        }

        if (bell.cachedSpots.isEmpty()) {
            return;
        }

        bell.spawnCooldown--;
        if (bell.spawnCooldown <= 0) {
            // Spawn interval capped based on minSpawnCooldownTicks (default 600 ticks = 30s) and maxSpawnCooldownTicks (default 900 ticks = 45s)
            int minBase = Math.max(400, ChefServerConfig.MIN_SPAWN_COOLDOWN_TICKS.get());
            int maxBase = Math.max(minBase + 60, ChefServerConfig.MAX_SPAWN_COOLDOWN_TICKS.get());

            double maxMod = ChefServerConfig.POPULARITY_SPEED_MODIFIER_MAX.get();
            double popSpeedMult = Math.max(0.4, 1.0 + ((bell.popularity / 100.0) * maxMod));

            double tierSpeedMult = switch (bell.restaurantTier) {
                case 1 -> ChefServerConfig.TIER_1_SPAWN_SPEED_MULT.get();
                case 2 -> ChefServerConfig.TIER_2_SPAWN_SPEED_MULT.get();
                case 3 -> ChefServerConfig.TIER_3_SPAWN_SPEED_MULT.get();
                case 4 -> ChefServerConfig.TIER_4_SPAWN_SPEED_MULT.get();
                case 5 -> ChefServerConfig.TIER_5_SPAWN_SPEED_MULT.get();
                default -> 1.0;
            };

            // Menu speed multiplier: based on variety and star prestige
            double menuBonusPct = bell.getMenuSpeedBonusPct();
            double menuSpeedMult = Math.max(0.5, 1.0 + (menuBonusPct / 100.0));

            int minCooldown = Math.max(300, (int) Math.round(minBase / (tierSpeedMult * menuSpeedMult * popSpeedMult)));
            int maxCooldown = Math.max(minCooldown + 60, (int) Math.round(maxBase / (tierSpeedMult * menuSpeedMult * popSpeedMult)));

            boolean villageModLoaded = ModList.get().isLoaded("mca")
                    || ModList.get().isLoaded("minecolonies")
                    || ModList.get().isLoaded("mcaminecolonies");

            if (villageModLoaded) {
                minCooldown = (int) (minCooldown * 1.1);
                maxCooldown = (int) (maxCooldown * 1.1);
            }

            bell.spawnCooldown = minCooldown + level.random.nextInt(Math.max(1, maxCooldown - minCooldown));

            // Clean up occupied seats
            bell.cleanOccupiedSeats(serverLevel);

            // If seats are available, immediately pull from waiting queue
            if (!bell.waitingQueue.isEmpty()) {
                bell.cleanWaitingQueue(serverLevel);
                if (!bell.waitingQueue.isEmpty()) {
                    List<DiningSpot> freeSpots = new ArrayList<>();
                    for (DiningSpot spot : bell.cachedSpots) {
                        if (!bell.isSeatOccupied(serverLevel, spot.seatPos())) {
                            freeSpots.add(spot);
                        }
                    }
                    while (!freeSpots.isEmpty() && !bell.waitingQueue.isEmpty()) {
                        DiningSpot targetSpot = freeSpots.remove(0);
                        java.util.UUID nextUUID = bell.pollNextWaitingCustomer(serverLevel);
                        if (nextUUID != null) {
                            net.minecraft.world.entity.Entity entity = serverLevel.getEntity(nextUUID);
                            if (entity instanceof ChefCustomerEntity cce && cce.isAlive()) {
                                bell.occupiedSeats.add(targetSpot.seatPos());
                                cce.assignToDiningSpot(bell.worldPosition, targetSpot, cce.getVariant());
                                serverLevel.playSound(null, cce.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.7f, 1.2f);
                                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, cce.getX(), cce.getY() + cce.getEyeHeight() + 0.3, cce.getZ(), 5, 0.2, 0.2, 0.2, 0.05);
                            } else if (entity instanceof PathfinderMob pm && pm.isAlive() && pm.hasData(ModAttachments.CUSTOMER_ORDER)) {
                                bell.occupiedSeats.add(targetSpot.seatPos());
                                CustomerOrderData order = pm.getData(ModAttachments.CUSTOMER_ORDER);
                                CustomerInteractEvents.assignVillagerToSpot(pm, bell.worldPosition, targetSpot, bell.getEffectiveTier(), bell.getMenuDishes(), order.isTemporary());
                                serverLevel.playSound(null, pm.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.7f, 1.2f);
                                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pm.getX(), pm.getY() + pm.getEyeHeight() + 0.3, pm.getZ(), 5, 0.2, 0.2, 0.2, 0.05);
                            }
                        }
                    }
                }
            }

            // Collect all available dining spots
            List<DiningSpot> availableSpots = new ArrayList<>();
            for (DiningSpot spot : bell.cachedSpots) {
                if (!bell.isSeatOccupied(serverLevel, spot.seatPos())) {
                    availableSpots.add(spot);
                }
            }

            if (!availableSpots.isEmpty()) {
                // Determine group size (1 to 6 people)
                int maxGroup = ChefServerConfig.MAX_GROUP_SIZE.get();
                boolean allowGroups = ChefServerConfig.ENABLE_GROUP_SPAWNING.get();
                int rolledSize = 1;
                if (allowGroups && maxGroup > 1) {
                    int roll = level.random.nextInt(100);
                    // 1: 35%, 2: 30%, 3: 15%, 4: 10%, 5: 6%, 6: 4%
                    if (roll < 35) {
                        rolledSize = 1;
                    } else if (roll < 65) {
                        rolledSize = 2;
                    } else if (roll < 80) {
                        rolledSize = 3;
                    } else if (roll < 90) {
                        rolledSize = 4;
                    } else if (roll < 96) {
                        rolledSize = 5;
                    } else {
                        rolledSize = 6;
                    }
                    rolledSize = Math.min(rolledSize, maxGroup);
                }

                int partySize = Math.min(rolledSize, availableSpots.size());

                // Smart Table Allocation: try to seat party members around the same table
                java.util.Map<BlockPos, List<DiningSpot>> spotsByTable = new java.util.LinkedHashMap<>();
                for (DiningSpot spot : availableSpots) {
                    spotsByTable.computeIfAbsent(spot.tablePos(), k -> new ArrayList<>()).add(spot);
                }

                List<DiningSpot> selectedSpots = new ArrayList<>();
                BlockPos bestTable = null;
                for (java.util.Map.Entry<BlockPos, List<DiningSpot>> entry : spotsByTable.entrySet()) {
                    if (entry.getValue().size() >= partySize) {
                        bestTable = entry.getKey();
                        break;
                    }
                }

                if (bestTable != null) {
                    List<DiningSpot> tableSpots = spotsByTable.get(bestTable);
                    for (int i = 0; i < partySize; i++) {
                        selectedSpots.add(tableSpots.get(i));
                    }
                } else {
                    List<List<DiningSpot>> sortedTables = new ArrayList<>(spotsByTable.values());
                    sortedTables.sort((a, b) -> Integer.compare(b.size(), a.size()));
                    for (List<DiningSpot> tableSpots : sortedTables) {
                        for (DiningSpot s : tableSpots) {
                            if (selectedSpots.size() < partySize) {
                                selectedSpots.add(s);
                            }
                        }
                        if (selectedSpots.size() >= partySize) break;
                    }
                }

                // Cluster spawn origin outside restaurant
                BlockPos clusterOrigin = findSpawnPosition(serverLevel, pos, 15, 20);
                if (clusterOrigin == null) {
                    clusterOrigin = findSpawnPosition(serverLevel, pos, 8, 15);
                }
                if (clusterOrigin == null) {
                    clusterOrigin = pos.above();
                }

                for (int i = 0; i < selectedSpots.size(); i++) {
                    DiningSpot targetSpot = selectedSpots.get(i);
                    int dx = (i % 3) - 1;
                    int dz = (i / 3) - 1;
                    BlockPos memberSpawnPos = clusterOrigin.offset(dx, 0, dz);

                    // 90% Villagers (or MCA), 10% other humanoid mobs
                    int mobRoll = level.random.nextInt(100);
                    if (mobRoll < 90) {
                        if (selectedSpots.size() == 1) {
                            PathfinderMob villageCustomer = findEligibleVillageVillager(serverLevel, pos);
                            if (villageCustomer != null) {
                                if (ModList.get().isLoaded("mca")) {
                                    McaCompat.ensureValidMcaAppearance(villageCustomer);
                                }
                                CustomerInteractEvents.assignVillagerToSpot(villageCustomer, pos, targetSpot, bell.getEffectiveTier(), bell.getMenuDishes(), false);
                                bell.occupiedSeats.add(targetSpot.seatPos());
                                continue;
                            }
                        }
                        spawnTemporaryVillagerCustomer(serverLevel, memberSpawnPos, bell, targetSpot);
                    } else {
                        spawnTemporaryOtherMobCustomer(serverLevel, memberSpawnPos, bell, targetSpot);
                    }
                }

                // Group breathing buffer: give the chef extra time to cook for larger parties before next arrival
                if (selectedSpots.size() > 1) {
                    bell.spawnCooldown += (selectedSpots.size() - 1) * 100;
                }
            } else {
                // All tables are FULL! Check if waiting queue has space (30s wait outside)
                int maxQueue = ChefServerConfig.MAX_QUEUE_SIZE.get();
                bell.cleanWaitingQueue(serverLevel);
                if (bell.waitingQueue.size() < maxQueue) {
                    BlockPos clusterOrigin = findSpawnPosition(serverLevel, pos, 15, 20);
                    if (clusterOrigin == null) {
                        clusterOrigin = findSpawnPosition(serverLevel, pos, 8, 15);
                    }
                    if (clusterOrigin == null) {
                        clusterOrigin = pos.above();
                    }

                    int queueIdx = bell.waitingQueue.size();
                    BlockPos waitPos = bell.getOutsideQueueWaitingPos(serverLevel, queueIdx);

                    int mobRoll = level.random.nextInt(100);
                    if (mobRoll < 90) {
                        spawnWaitingVillagerCustomer(serverLevel, clusterOrigin, bell, waitPos);
                    } else {
                        spawnWaitingOtherMobCustomer(serverLevel, clusterOrigin, bell, waitPos);
                    }
                }
            }
        }
    }

    private static final List<net.minecraft.world.entity.npc.VillagerProfession> WORKING_PROFESSIONS = List.of(
            net.minecraft.world.entity.npc.VillagerProfession.FARMER,
            net.minecraft.world.entity.npc.VillagerProfession.FISHERMAN,
            net.minecraft.world.entity.npc.VillagerProfession.SHEPHERD,
            net.minecraft.world.entity.npc.VillagerProfession.FLETCHER,
            net.minecraft.world.entity.npc.VillagerProfession.LIBRARIAN,
            net.minecraft.world.entity.npc.VillagerProfession.CARTOGRAPHER,
            net.minecraft.world.entity.npc.VillagerProfession.CLERIC,
            net.minecraft.world.entity.npc.VillagerProfession.ARMORER,
            net.minecraft.world.entity.npc.VillagerProfession.WEAPONSMITH,
            net.minecraft.world.entity.npc.VillagerProfession.TOOLSMITH,
            net.minecraft.world.entity.npc.VillagerProfession.BUTCHER,
            net.minecraft.world.entity.npc.VillagerProfession.LEATHERWORKER,
            net.minecraft.world.entity.npc.VillagerProfession.MASON
    );

    private static void spawnTemporaryVillagerCustomer(ServerLevel serverLevel, BlockPos spawnPos, ShopBellBlockEntity bell, DiningSpot availableSpot) {
        if (spawnPos == null) {
            spawnPos = findSpawnPosition(serverLevel, bell.getBlockPos(), 15, 20);
            if (spawnPos == null) {
                spawnPos = findSpawnPosition(serverLevel, bell.getBlockPos(), 8, 15);
            }
        }
        if (spawnPos == null) {
            return;
        }

        int effTier = bell.getEffectiveTier();
        PathfinderMob customer = null;
        net.minecraft.world.entity.npc.VillagerProfession chosenProf =
                WORKING_PROFESSIONS.get(serverLevel.random.nextInt(WORKING_PROFESSIONS.size()));

        if (ModList.get().isLoaded("mca")) {
            customer = McaCompat.spawnMcaVillager(serverLevel, spawnPos, chosenProf);
        }

        if (customer == null) {
            customer = net.minecraft.world.entity.EntityType.VILLAGER.create(serverLevel);
            if (customer != null) {
                customer.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5,
                        serverLevel.random.nextFloat() * 360f, 0.0f);
                try {
                    customer.finalizeSpawn(
                            serverLevel,
                            serverLevel.getCurrentDifficultyAt(spawnPos),
                            net.minecraft.world.entity.MobSpawnType.EVENT,
                            null
                    );
                } catch (Exception ignored) {}

                customer.setBaby(false);
                if (customer instanceof Villager villager) {
                    net.minecraft.world.entity.npc.VillagerProfession prof = villager.getVillagerData().getProfession();
                    if (prof == net.minecraft.world.entity.npc.VillagerProfession.NONE || prof == net.minecraft.world.entity.npc.VillagerProfession.NITWIT) {
                        villager.setVillagerData(villager.getVillagerData().setProfession(chosenProf));
                    }
                }
            }
        }

        if (customer != null) {
            customer.getPersistentData().putBoolean("ChefCustomer", true);
            customer.setPersistenceRequired();

            CustomerInteractEvents.assignVillagerToSpot(customer, bell.getBlockPos(), availableSpot, effTier, bell.getMenuDishes(), true);
            serverLevel.addFreshEntity(customer);
            bell.occupiedSeats.add(availableSpot.seatPos());
        }
    }

    private static void spawnTemporaryOtherMobCustomer(ServerLevel serverLevel, BlockPos spawnPos, ShopBellBlockEntity bell, DiningSpot availableSpot) {
        if (spawnPos == null) {
            spawnPos = findSpawnPosition(serverLevel, bell.getBlockPos(), 15, 20);
            if (spawnPos == null) {
                spawnPos = findSpawnPosition(serverLevel, bell.getBlockPos(), 8, 15);
            }
        }
        if (spawnPos != null) {
            int effTier = bell.getEffectiveTier();
            net.minecraft.world.entity.EntityType<?> customerType = com.mrzero784.chefandserve.common.util.DynamicCustomerHelper.pickNonVillagerCustomerType(effTier, serverLevel.random);
            net.minecraft.world.entity.Entity entity = customerType.create(serverLevel);

            PathfinderMob customer;
            if (entity instanceof PathfinderMob pm) {
                customer = pm;
            } else {
                if (entity != null) entity.discard();
                spawnTemporaryVillagerCustomer(serverLevel, spawnPos, bell, availableSpot);
                return;
            }

            if (customer != null) {
                customer.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5,
                        serverLevel.random.nextFloat() * 360f, 0.0f);
                try {
                    customer.finalizeSpawn(
                            serverLevel,
                            serverLevel.getCurrentDifficultyAt(spawnPos),
                            net.minecraft.world.entity.MobSpawnType.EVENT,
                            null
                    );
                } catch (Exception ignored) {}
                customer.setBaby(false);
                if (customer instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin) {
                    piglin.setImmuneToZombification(true);
                }
                customer.getPersistentData().putBoolean("ChefCustomer", true);
                customer.setPersistenceRequired();

                CustomerInteractEvents.assignVillagerToSpot(customer, bell.getBlockPos(), availableSpot, effTier, bell.getMenuDishes(), true);
                serverLevel.addFreshEntity(customer);
                bell.occupiedSeats.add(availableSpot.seatPos());
            }
        }
    }

    private static void spawnWaitingVillagerCustomer(ServerLevel serverLevel, BlockPos spawnPos, ShopBellBlockEntity bell, BlockPos waitPos) {
        if (spawnPos == null) {
            spawnPos = findSpawnPosition(serverLevel, bell.getBlockPos(), 15, 20);
            if (spawnPos == null) {
                spawnPos = findSpawnPosition(serverLevel, bell.getBlockPos(), 8, 15);
            }
        }
        if (spawnPos == null) {
            return;
        }

        int effTier = bell.getEffectiveTier();
        PathfinderMob customer = null;
        net.minecraft.world.entity.npc.VillagerProfession chosenProf =
                WORKING_PROFESSIONS.get(serverLevel.random.nextInt(WORKING_PROFESSIONS.size()));

        if (ModList.get().isLoaded("mca")) {
            customer = McaCompat.spawnMcaVillager(serverLevel, spawnPos, chosenProf);
        }

        if (customer == null) {
            customer = net.minecraft.world.entity.EntityType.VILLAGER.create(serverLevel);
            if (customer != null) {
                customer.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5,
                        serverLevel.random.nextFloat() * 360f, 0.0f);
                try {
                    customer.finalizeSpawn(
                            serverLevel,
                            serverLevel.getCurrentDifficultyAt(spawnPos),
                            net.minecraft.world.entity.MobSpawnType.EVENT,
                            null
                    );
                } catch (Exception ignored) {}

                customer.setBaby(false);
                if (customer instanceof Villager villager) {
                    net.minecraft.world.entity.npc.VillagerProfession prof = villager.getVillagerData().getProfession();
                    if (prof == net.minecraft.world.entity.npc.VillagerProfession.NONE || prof == net.minecraft.world.entity.npc.VillagerProfession.NITWIT) {
                        villager.setVillagerData(villager.getVillagerData().setProfession(chosenProf));
                    }
                }
            }
        }

        if (customer != null) {
            customer.getPersistentData().putBoolean("ChefCustomer", true);
            customer.setPersistenceRequired();

            CustomerInteractEvents.assignVillagerToQueue(customer, bell.getBlockPos(), effTier, bell.getMenuDishes(), true, waitPos);
            serverLevel.addFreshEntity(customer);
            bell.addToQueue(customer.getUUID());
        }
    }

    private static void spawnWaitingOtherMobCustomer(ServerLevel serverLevel, BlockPos spawnPos, ShopBellBlockEntity bell, BlockPos waitPos) {
        if (spawnPos == null) {
            spawnPos = findSpawnPosition(serverLevel, bell.getBlockPos(), 15, 20);
            if (spawnPos == null) {
                spawnPos = findSpawnPosition(serverLevel, bell.getBlockPos(), 8, 15);
            }
        }
        if (spawnPos != null) {
            int effTier = bell.getEffectiveTier();
            net.minecraft.world.entity.EntityType<?> customerType = com.mrzero784.chefandserve.common.util.DynamicCustomerHelper.pickNonVillagerCustomerType(effTier, serverLevel.random);
            net.minecraft.world.entity.Entity entity = customerType.create(serverLevel);

            PathfinderMob customer;
            if (entity instanceof PathfinderMob pm) {
                customer = pm;
            } else {
                if (entity != null) entity.discard();
                spawnWaitingVillagerCustomer(serverLevel, spawnPos, bell, waitPos);
                return;
            }

            if (customer != null) {
                customer.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5,
                        serverLevel.random.nextFloat() * 360f, 0.0f);
                try {
                    customer.finalizeSpawn(
                            serverLevel,
                            serverLevel.getCurrentDifficultyAt(spawnPos),
                            net.minecraft.world.entity.MobSpawnType.EVENT,
                            null
                    );
                } catch (Exception ignored) {}
                customer.setBaby(false);
                if (customer instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin) {
                    piglin.setImmuneToZombification(true);
                }
                customer.getPersistentData().putBoolean("ChefCustomer", true);
                customer.setPersistenceRequired();

                CustomerInteractEvents.assignVillagerToQueue(customer, bell.getBlockPos(), effTier, bell.getMenuDishes(), true, waitPos);
                serverLevel.addFreshEntity(customer);
                bell.addToQueue(customer.getUUID());
            }
        }
    }

    public static CustomerVariant selectVariantForTier(int tier, RandomSource random, boolean excludeVillager) {
        int roll = random.nextInt(100);
        if (excludeVillager) {
            // Royal VIP (Wither Skeleton) capped strictly at 5% maximum
            if (tier >= 5) {
                if (roll < 5) return CustomerVariant.WITHER_SKELETON; // 5% VIP
                if (roll < 35) return CustomerVariant.SKELETON;
                if (roll < 65) return CustomerVariant.ZOMBIE;
                return CustomerVariant.PILLAGER;
            } else if (tier == 4) {
                if (roll < 2) return CustomerVariant.WITHER_SKELETON; // 2% VIP
                if (roll < 35) return CustomerVariant.SKELETON;
                if (roll < 68) return CustomerVariant.ZOMBIE;
                return CustomerVariant.PILLAGER;
            } else if (tier == 3) {
                if (roll < 35) return CustomerVariant.SKELETON;
                if (roll < 68) return CustomerVariant.ZOMBIE;
                return CustomerVariant.PILLAGER;
            } else {
                return (roll < 50) ? CustomerVariant.ZOMBIE : CustomerVariant.PILLAGER;
            }
        }

        // Standard spawning progression with Villagers (Royal VIP Wither Skeleton strictly capped at 5% max):
        // Tier 1: 85% Villager, 15% Pillager
        // Tier 2: 50% Villager, 35% Pillager, 15% Zombie
        // Tier 3: 30% Villager, 25% Pillager, 25% Zombie, 20% Skeleton
        // Tier 4: 25% Villager, 25% Pillager, 25% Zombie, 23% Skeleton, 2% Wither Skeleton VIP
        // Tier 5: 25% Villager, 25% Pillager, 25% Zombie, 20% Skeleton, 5% Wither Skeleton VIP
        if (tier >= 5) {
            if (roll < 5) return CustomerVariant.WITHER_SKELETON; // 5% VIP
            if (roll < 25) return CustomerVariant.SKELETON;
            if (roll < 50) return CustomerVariant.ZOMBIE;
            if (roll < 75) return CustomerVariant.PILLAGER;
            return CustomerVariant.VILLAGER;
        } else if (tier == 4) {
            if (roll < 2) return CustomerVariant.WITHER_SKELETON; // 2% VIP
            if (roll < 25) return CustomerVariant.SKELETON;
            if (roll < 50) return CustomerVariant.ZOMBIE;
            if (roll < 75) return CustomerVariant.PILLAGER;
            return CustomerVariant.VILLAGER;
        } else if (tier == 3) {
            if (roll < 20) return CustomerVariant.SKELETON;
            if (roll < 45) return CustomerVariant.ZOMBIE;
            if (roll < 70) return CustomerVariant.PILLAGER;
            return CustomerVariant.VILLAGER;
        } else if (tier == 2) {
            if (roll < 15) return CustomerVariant.ZOMBIE;
            if (roll < 50) return CustomerVariant.PILLAGER;
            return CustomerVariant.VILLAGER;
        } else {
            return (roll < 15) ? CustomerVariant.PILLAGER : CustomerVariant.VILLAGER;
        }
    }

    private static PathfinderMob findEligibleVillageVillager(ServerLevel level, BlockPos shopPos) {
        AABB searchArea = new AABB(shopPos).inflate(64.0, 24.0, 64.0);
        long now = level.getGameTime();
        boolean minecoloniesLoaded = ModList.get().isLoaded("minecolonies");

        List<PathfinderMob> candidates = level.getEntitiesOfClass(
                PathfinderMob.class,
                searchArea,
                mob -> {
                    if (!mob.isAlive() || mob instanceof ChefCustomerEntity) return false;
                    if (mob.isBaby() || mob.isSleeping() || mob.isPassenger()) return false;

                    boolean isCitizen = minecoloniesLoaded && MinecoloniesCompat.isCitizen(mob);
                    if (isCitizen) {
                        if (!MinecoloniesCompat.isEligibleCitizenCustomer(mob)) {
                            return false;
                        }
                    } else if (!(mob instanceof Villager) && !mob.getType().is(ModTags.EntityTypes.ELIGIBLE_CUSTOMERS)) {
                        return false;
                    }

                    if (mob instanceof AbstractVillager av && av.isTrading()) {
                        return false;
                    }
                    if (mob.hasData(ModAttachments.CUSTOMER_ORDER)) {
                        CustomerOrderData order = mob.getData(ModAttachments.CUSTOMER_ORDER);
                        if (order.isBusyDining() || order.isOnCooldown(now)) {
                            return false;
                        }
                    }
                    return true;
                }
        );

        if (candidates.isEmpty()) {
            return null;
        }

        Collections.shuffle(candidates, new Random(level.random.nextLong()));

        // Prioritize hungry MineColonies citizens if any are available nearby
        if (minecoloniesLoaded) {
            for (PathfinderMob candidate : candidates) {
                if (MinecoloniesCompat.isHungryCitizen(candidate)) {
                    return candidate;
                }
            }
        }

        return candidates.get(0);
    }

    public boolean isSeatOccupied(ServerLevel level, BlockPos seatPos) {
        if (occupiedSeats.contains(seatPos)) {
            return true;
        }

        AABB seatBox = new AABB(seatPos).inflate(0.6, 1.0, 0.6);
        List<InvisibleSeatEntity> seats = level.getEntitiesOfClass(InvisibleSeatEntity.class, seatBox);
        for (InvisibleSeatEntity seat : seats) {
            if (seat.isAlive() && seat.hasPassenger(p -> p.isAlive())) {
                occupiedSeats.add(seatPos);
                return true;
            }
        }

        AABB searchBox = new AABB(seatPos).inflate(48.0);
        List<ChefCustomerEntity> customers = level.getEntitiesOfClass(
                ChefCustomerEntity.class, searchBox,
                c -> c.isAlive() && c.getDiningSpot() != null &&
                        c.getDiningSpot().seatPos().equals(seatPos) &&
                        c.getState() != ChefCustomerEntity.STATE_LEAVING
        );
        if (!customers.isEmpty()) {
            occupiedSeats.add(seatPos);
            return true;
        }

        List<PathfinderMob> externalCustomers = level.getEntitiesOfClass(
                PathfinderMob.class, searchBox,
                mob -> !(mob instanceof ChefCustomerEntity) &&
                        mob.isAlive() &&
                        mob.hasData(ModAttachments.CUSTOMER_ORDER) &&
                        seatPos.equals(mob.getData(ModAttachments.CUSTOMER_ORDER).getSeatPos()) &&
                        mob.getData(ModAttachments.CUSTOMER_ORDER).getState() != CustomerOrderData.STATE_IDLE &&
                        mob.getData(ModAttachments.CUSTOMER_ORDER).getState() != CustomerOrderData.STATE_LEAVING
        );
        if (!externalCustomers.isEmpty()) {
            occupiedSeats.add(seatPos);
            return true;
        }

        return false;
    }

    private void cleanOccupiedSeats(ServerLevel level) {
        occupiedSeats.removeIf(seatPos -> {
            if (!TableSeatScanner.isSeat(level.getBlockState(seatPos))) {
                return true;
            }

            AABB seatBox = new AABB(seatPos).inflate(0.6, 1.0, 0.6);
            List<InvisibleSeatEntity> seats = level.getEntitiesOfClass(InvisibleSeatEntity.class, seatBox);
            for (InvisibleSeatEntity seat : seats) {
                if (seat.isAlive() && seat.hasPassenger(p -> p.isAlive())) {
                    return false;
                }
            }

            AABB searchBox = new AABB(seatPos).inflate(48.0);
            List<ChefCustomerEntity> customers = level.getEntitiesOfClass(
                    ChefCustomerEntity.class, searchBox,
                    c -> c.isAlive() && c.getDiningSpot() != null &&
                            c.getDiningSpot().seatPos().equals(seatPos) &&
                            c.getState() != ChefCustomerEntity.STATE_LEAVING
            );
            if (!customers.isEmpty()) {
                return false;
            }

            List<PathfinderMob> externalCustomers = level.getEntitiesOfClass(
                    PathfinderMob.class, searchBox,
                    mob -> !(mob instanceof ChefCustomerEntity) &&
                            mob.isAlive() &&
                            mob.hasData(ModAttachments.CUSTOMER_ORDER) &&
                            seatPos.equals(mob.getData(ModAttachments.CUSTOMER_ORDER).getSeatPos()) &&
                            mob.getData(ModAttachments.CUSTOMER_ORDER).getState() != CustomerOrderData.STATE_IDLE &&
                            mob.getData(ModAttachments.CUSTOMER_ORDER).getState() != CustomerOrderData.STATE_LEAVING
            );
            return externalCustomers.isEmpty();
        });
    }

    public void releaseSeat(BlockPos seatPos) {
        occupiedSeats.remove(seatPos);
        if (level instanceof ServerLevel serverLevel && !waitingQueue.isEmpty()) {
            cleanWaitingQueue(serverLevel);
            if (!waitingQueue.isEmpty()) {
                DiningSpot freedSpot = null;
                for (DiningSpot s : cachedSpots) {
                    if (s.seatPos().equals(seatPos)) {
                        freedSpot = s;
                        break;
                    }
                }
                if (freedSpot != null) {
                    java.util.UUID nextUUID = pollNextWaitingCustomer(serverLevel);
                    if (nextUUID != null) {
                        net.minecraft.world.entity.Entity entity = serverLevel.getEntity(nextUUID);
                        if (entity instanceof ChefCustomerEntity cce && cce.isAlive()) {
                            occupiedSeats.add(seatPos);
                            cce.assignToDiningSpot(worldPosition, freedSpot, cce.getVariant());
                            serverLevel.playSound(null, cce.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.7f, 1.2f);
                            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, cce.getX(), cce.getY() + cce.getEyeHeight() + 0.3, cce.getZ(), 5, 0.2, 0.2, 0.2, 0.05);
                        } else if (entity instanceof PathfinderMob pm && pm.isAlive() && pm.hasData(ModAttachments.CUSTOMER_ORDER)) {
                            occupiedSeats.add(seatPos);
                            CustomerOrderData order = pm.getData(ModAttachments.CUSTOMER_ORDER);
                            CustomerInteractEvents.assignVillagerToSpot(pm, worldPosition, freedSpot, getEffectiveTier(), getMenuDishes(), order.isTemporary());
                            serverLevel.playSound(null, pm.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.7f, 1.2f);
                            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pm.getX(), pm.getY() + pm.getEyeHeight() + 0.3, pm.getZ(), 5, 0.2, 0.2, 0.2, 0.05);
                        }
                    }
                }
            }
        }
    }

    private static BlockPos findSpawnPosition(ServerLevel level, BlockPos origin, int minRadius, int maxRadius) {
        for (int attempts = 0; attempts < 15; attempts++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double distance = minRadius + level.random.nextDouble() * (maxRadius - minRadius);
            int x = origin.getX() + (int) (Math.cos(angle) * distance);
            int z = origin.getZ() + (int) (Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

            BlockPos candidate = new BlockPos(x, y, z);
            if (level.getBlockState(candidate.below()).isSolid() && level.getBlockState(candidate).isAir() && level.getBlockState(candidate.above()).isAir()) {
                return candidate;
            }
        }
        return null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("is_open", isOpen);
        if (pos1 != null) {
            tag.putLong("pos1", pos1.asLong());
        }
        if (pos2 != null) {
            tag.putLong("pos2", pos2.asLong());
        }

        tag.putString("restaurant_name", restaurantName);
        tag.putInt("popularity", popularity);
        tag.putInt("restaurant_tier", restaurantTier);
        tag.putInt("total_served", totalServed);
        tag.putInt("happy_customers", happyCustomers);
        tag.putInt("angry_customers", angryCustomers);

        ListTag menuTag = new ListTag();
        for (net.minecraft.resources.ResourceLocation id : menuDishIds) {
            menuTag.add(net.minecraft.nbt.StringTag.valueOf(id.toString()));
        }
        tag.put("menu_dishes", menuTag);

        ListTag spotsTag = new ListTag();
        for (DiningSpot spot : cachedSpots) {
            DiningSpot.CODEC.encodeStart(NbtOps.INSTANCE, spot)
                    .resultOrPartial()
                    .ifPresent(spotsTag::add);
        }
        tag.put("spots", spotsTag);

        ListTag queueTag = new ListTag();
        for (java.util.UUID u : waitingQueue) {
            queueTag.add(net.minecraft.nbt.StringTag.valueOf(u.toString()));
        }
        tag.put("waiting_queue", queueTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        isOpen = tag.getBoolean("is_open");
        if (tag.contains("pos1")) {
            pos1 = BlockPos.of(tag.getLong("pos1"));
        }
        if (tag.contains("pos2")) {
            pos2 = BlockPos.of(tag.getLong("pos2"));
        }

        if (tag.contains("restaurant_name")) {
            restaurantName = sanitizeRestaurantName(tag.getString("restaurant_name"));
        }
        if (tag.contains("popularity")) {
            popularity = tag.getInt("popularity");
        }
        if (tag.contains("restaurant_tier")) {
            restaurantTier = tag.getInt("restaurant_tier");
        }
        if (tag.contains("total_served")) {
            totalServed = tag.getInt("total_served");
        }
        if (tag.contains("happy_customers")) {
            happyCustomers = tag.getInt("happy_customers");
        }
        if (tag.contains("angry_customers")) {
            angryCustomers = tag.getInt("angry_customers");
        }

        menuDishIds.clear();
        if (tag.contains("menu_dishes", Tag.TAG_LIST)) {
            ListTag menuTag = tag.getList("menu_dishes", Tag.TAG_STRING);
            for (int i = 0; i < menuTag.size(); i++) {
                net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(menuTag.getString(i));
                if (id != null) {
                    menuDishIds.add(id);
                }
            }
        }

        cachedSpots.clear();
        if (tag.contains("spots", Tag.TAG_LIST)) {
            ListTag spotsTag = tag.getList("spots", Tag.TAG_COMPOUND);
            for (int i = 0; i < spotsTag.size(); i++) {
                DiningSpot.CODEC.parse(NbtOps.INSTANCE, spotsTag.getCompound(i))
                        .resultOrPartial()
                        .ifPresent(cachedSpots::add);
            }
        }

        waitingQueue.clear();
        if (tag.contains("waiting_queue", Tag.TAG_LIST)) {
            ListTag queueTag = tag.getList("waiting_queue", Tag.TAG_STRING);
            for (int i = 0; i < queueTag.size(); i++) {
                try {
                    waitingQueue.add(java.util.UUID.fromString(queueTag.getString(i)));
                } catch (Exception ignored) {}
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
