package com.mrzero784.chefandserve.common.menu;

import com.mrzero784.chefandserve.ChefAndServe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, ChefAndServe.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<OrderMenu>> ORDER_MENU =
            MENU_TYPES.register("order_menu", () ->
                    IMenuTypeExtension.create(OrderMenu::new)
            );

    public static final DeferredHolder<MenuType<?>, MenuType<ChefProficiencyMenu>> CHEF_PROFICIENCY_MENU =
            MENU_TYPES.register("chef_proficiency_menu", () ->
                    IMenuTypeExtension.create(ChefProficiencyMenu::new)
            );

    public static final DeferredHolder<MenuType<?>, MenuType<RestaurantInfoMenu>> RESTAURANT_INFO_MENU =
            MENU_TYPES.register("restaurant_info_menu", () ->
                    IMenuTypeExtension.create(RestaurantInfoMenu::new)
            );

    public static final DeferredHolder<MenuType<?>, MenuType<MenuEditorMenu>> MENU_EDITOR_MENU =
            MENU_TYPES.register("menu_editor_menu", () ->
                    IMenuTypeExtension.create(MenuEditorMenu::new)
            );

    public static void register(IEventBus eventBus) {
        MENU_TYPES.register(eventBus);
    }
}
