package com.mrzero784.chefandserve.common.block;

import com.mrzero784.chefandserve.ChefAndServe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(ChefAndServe.MOD_ID);

    public static final DeferredBlock<ShopBellBlock> SHOP_BELL =
            BLOCKS.registerBlock("shop_bell", ShopBellBlock::new,
                    BlockBehaviour.Properties.of()
                            .strength(1.5f)
                            .sound(SoundType.METAL)
                            .noOcclusion()
            );

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}

