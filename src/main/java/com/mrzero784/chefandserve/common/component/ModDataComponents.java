package com.mrzero784.chefandserve.common.component;

import com.mrzero784.chefandserve.ChefAndServe;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ChefAndServe.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ChefFoodData>> CHEF_FOOD =
            DATA_COMPONENT_TYPES.register("chef_food", () ->
                    DataComponentType.<ChefFoodData>builder()
                            .persistent(ChefFoodData.CODEC)
                            .networkSynchronized(ChefFoodData.STREAM_CODEC)
                            .build()
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ZoningBounds>> ZONING_BOUNDS =
            DATA_COMPONENT_TYPES.register("zoning_bounds", () ->
                    DataComponentType.<ZoningBounds>builder()
                            .persistent(ZoningBounds.CODEC)
                            .networkSynchronized(ZoningBounds.STREAM_CODEC)
                            .build()
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RestaurantData>> RESTAURANT_DATA =
            DATA_COMPONENT_TYPES.register("restaurant_data", () ->
                    DataComponentType.<RestaurantData>builder()
                            .persistent(RestaurantData.CODEC)
                            .networkSynchronized(RestaurantData.STREAM_CODEC)
                            .build()
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RestaurantMenuData>> RESTAURANT_MENU =
            DATA_COMPONENT_TYPES.register("restaurant_menu", () ->
                    DataComponentType.<RestaurantMenuData>builder()
                            .persistent(RestaurantMenuData.CODEC)
                            .networkSynchronized(RestaurantMenuData.STREAM_CODEC)
                            .build()
            );

    public static void register(IEventBus eventBus) {
        DATA_COMPONENT_TYPES.register(eventBus);
    }
}
