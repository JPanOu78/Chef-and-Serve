package com.mrzero784.chefandserve.common.entity;

import com.mrzero784.chefandserve.common.attachment.CustomerOrderData;
import com.mrzero784.chefandserve.common.compat.MinecoloniesCompat;
import com.mrzero784.chefandserve.common.util.TableSeatScanner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

public class InvisibleSeatEntity extends Entity {

    private static final EntityDataAccessor<Integer> DATA_ORDER_STATE =
            SynchedEntityData.defineId(InvisibleSeatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_PRIMARY_DISH =
            SynchedEntityData.defineId(InvisibleSeatEntity.class, EntityDataSerializers.STRING);

    public static InvisibleSeatEntity create(EntityType<? extends InvisibleSeatEntity> entityType, Level level) {
        if (ModList.get().isLoaded("minecolonies")) {
            return MinecoloniesCompat.createSeat(entityType, level);
        }
        return new InvisibleSeatEntity(entityType, level);
    }

    public static InvisibleSeatEntity create(Level level, BlockPos pos, double cushionHeight) {
        return create(level, pos, cushionHeight, null);
    }

    public static InvisibleSeatEntity create(Level level, BlockPos pos, double cushionHeight, net.minecraft.core.Direction facing) {
        if (ModList.get().isLoaded("minecolonies")) {
            return MinecoloniesCompat.createSeat(level, pos, cushionHeight, facing);
        }
        return new InvisibleSeatEntity(level, pos, cushionHeight, facing);
    }

    public InvisibleSeatEntity(EntityType<? extends InvisibleSeatEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }

    public InvisibleSeatEntity(Level level, BlockPos pos, double cushionHeight) {
        this(level, pos, cushionHeight, null);
    }

    public InvisibleSeatEntity(Level level, BlockPos pos, double cushionHeight, net.minecraft.core.Direction facing) {
        this(ModEntities.INVISIBLE_SEAT.get(), level);
        // Keep the seat entity at the cushion surface so blockPosition() always resolves to the chair block
        double targetY = pos.getY() + Math.clamp(cushionHeight, 0.0625, 0.95);
        double offsetX = 0.0;
        double offsetZ = 0.0;
        if (facing != null) {
            // Shift slightly towards the chair backrest (opposite to facing direction towards the table)
            net.minecraft.core.Direction backrestDir = facing.getOpposite();
            offsetX = backrestDir.getStepX() * 0.12;
            offsetZ = backrestDir.getStepZ() * 0.12;
        }
        this.setPos(pos.getX() + 0.5 + offsetX, targetY, pos.getZ() + 0.5 + offsetZ);
    }

    @Override
    public boolean shouldRiderSit() {
        return true;
    }

    @Override
    public Vec3 getPassengerRidingPosition(Entity passenger) {
        // Minecraft 1.21.1's Entity.positionRider computes:
        //   passengerY = getPassengerRidingPosition(passenger).y - passenger.getVehicleAttachmentPoint(this).y
        // For Player: attachY is 0.6.
        // For all mobs (Zombie, Skeleton, MCA Villager, Citizen): attachY is 0.0.
        // In Humanoid models (including MCA Villager and Citizen), the hip pivot is 12 pixels (0.75 blocks) above feet.
        // For seated buttocks to rest smoothly on the chair cushion surface (this.getY()):
        //   passengerY + (0.72 * scale) == this.getY()
        //   => passengerY == this.getY() - (0.72 * scale)
        // Adding attachY back prevents double-subtraction by positionRider.
        double attachY = passenger.getVehicleAttachmentPoint(this).y;
        double scale = (passenger instanceof net.minecraft.world.entity.LivingEntity living) ? living.getScale() : 1.0;
        try {
            java.lang.reflect.Method m = passenger.getClass().getMethod("getRawVerticalScaleFactor");
            Object val = m.invoke(passenger);
            if (val instanceof Number n) {
                scale *= n.doubleValue();
            }
        } catch (Exception ignored) {}

        double desiredSink = 0.72 * scale;

        // If the entity is a vanilla unmodded Villager (whose vanilla model does not bend legs),
        // sink must be 0 so it stays grounded rather than penetrating into the cushion:
        if (isVanillaUnbentVillager(passenger)) {
            desiredSink = 0.0;
        }

        return this.position().add(0.0, attachY - desiredSink, 0.0);
    }

    private static boolean isVanillaUnbentVillager(Entity entity) {
        if (entity == null) return false;
        String name = entity.getClass().getName();
        return entity instanceof net.minecraft.world.entity.npc.Villager
                && !name.contains("mca")
                && !name.contains("MCA")
                && !name.contains("Citizen")
                && !name.contains("Chef");
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // Expand culling box to cover the seated villager and overhead speech balloon so EntityCulling never hides it
        return this.getBoundingBox().inflate(1.2D, 3.0D, 1.2D);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            // Check if seat block is destroyed or no longer a valid seat
            if (this.tickCount > 10) {
                if (getPassengers().isEmpty() || !TableSeatScanner.isSeat(level().getBlockState(blockPosition()))) {
                    this.discard();
                }
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_ORDER_STATE, 0);
        builder.define(DATA_PRIMARY_DISH, "");
    }

    public int getOrderState() {
        return this.entityData.get(DATA_ORDER_STATE);
    }

    public void setOrderState(int state) {
        this.entityData.set(DATA_ORDER_STATE, state);
    }

    public boolean hasActiveOrder() {
        int st = getOrderState();
        return st == CustomerOrderData.STATE_WAITING_ORDER || st == CustomerOrderData.STATE_WAITING_FOOD;
    }

    public Item getPrimaryDish() {
        String idStr = this.entityData.get(DATA_PRIMARY_DISH);
        if (idStr == null || idStr.isEmpty()) return Items.AIR;
        ResourceLocation loc = ResourceLocation.tryParse(idStr);
        return loc != null ? BuiltInRegistries.ITEM.get(loc) : Items.AIR;
    }

    public void setPrimaryDish(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        this.entityData.set(DATA_PRIMARY_DISH, id != null ? id.toString() : "");
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        if (compound.contains("order_state")) {
            setOrderState(compound.getInt("order_state"));
        }
        if (compound.contains("primary_dish")) {
            this.entityData.set(DATA_PRIMARY_DISH, compound.getString("primary_dish"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("order_state", getOrderState());
        compound.putString("primary_dish", this.entityData.get(DATA_PRIMARY_DISH));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
        return new ClientboundAddEntityPacket(this, serverEntity);
    }
}
