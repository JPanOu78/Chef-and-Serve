package com.mrzero784.chefandserve.common.block;

import com.mrzero784.chefandserve.ChefAndServe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ChefAndServe.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShopBellBlockEntity>> SHOP_BELL =
            BLOCK_ENTITIES.register("shop_bell", () ->
                    BlockEntityType.Builder.of(ShopBellBlockEntity::new, ModBlocks.SHOP_BELL.get()).build(null)
            );

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}

