package com.mrzero784.chefandserve.common.entity;

import com.mrzero784.chefandserve.ChefAndServe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, ChefAndServe.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<ChefCustomerEntity>> CHEF_CUSTOMER =
            ENTITY_TYPES.register("chef_customer", () ->
                    EntityType.Builder.of(ChefCustomerEntity::new, MobCategory.CREATURE)
                            .sized(0.6f, 1.95f)
                            .clientTrackingRange(10)
                            .build("chef_customer")
            );

    public static final DeferredHolder<EntityType<?>, EntityType<InvisibleSeatEntity>> INVISIBLE_SEAT =
            ENTITY_TYPES.register("invisible_seat", () ->
                    EntityType.Builder.<InvisibleSeatEntity>of(InvisibleSeatEntity::create, MobCategory.MISC)
                            .sized(0.1f, 0.1f)
                            .noSave()
                            .clientTrackingRange(4)
                            .build("invisible_seat")
            );

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}

