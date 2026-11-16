package com.mrzero784.chefandserve;

import com.mojang.logging.LogUtils;
import com.mrzero784.chefandserve.client.ClientModEvents;
import com.mrzero784.chefandserve.common.attachment.ModAttachments;
import com.mrzero784.chefandserve.common.block.ModBlockEntities;
import com.mrzero784.chefandserve.common.block.ModBlocks;
import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.entity.ModEntities;
import com.mrzero784.chefandserve.common.event.CommonModEvents;
import com.mrzero784.chefandserve.common.config.ChefServerConfig;
import com.mrzero784.chefandserve.common.config.CustomLootConfig;
import com.mrzero784.chefandserve.common.item.ModCreativeTabs;
import com.mrzero784.chefandserve.common.item.ModItems;
import com.mrzero784.chefandserve.common.menu.ModMenuTypes;
import com.mrzero784.chefandserve.common.network.ChefModNetwork;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

@Mod(ChefAndServe.MOD_ID)
public class ChefAndServe {
    public static final String MOD_ID = "chefandserve";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ChefAndServe(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("Initializing Chef and Serve: The Culinary Exchange...");

        modContainer.registerConfig(ModConfig.Type.SERVER, ChefServerConfig.SPEC, "chefandserve-server.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, CustomLootConfig.SPEC, "customlootconfig.toml");

        ModDataComponents.register(modEventBus);
        ModAttachments.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModItems.register(modEventBus);
        ModEntities.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ChefModNetwork.register(modEventBus);

        modEventBus.addListener(CommonModEvents::registerAttributes);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(ClientModEvents::registerEntityRenderers);
            modEventBus.addListener(ClientModEvents::addEntityLayers);
            modEventBus.addListener(ClientModEvents::registerScreens);
        }

        LOGGER.info("Chef and Serve successfully initialized!");
    }
}
