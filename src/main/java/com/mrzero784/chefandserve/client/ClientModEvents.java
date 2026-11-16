package com.mrzero784.chefandserve.client;

import com.mrzero784.chefandserve.client.compat.McaClientCompat;
import com.mrzero784.chefandserve.client.gui.ChefProficiencyScreen;
import com.mrzero784.chefandserve.client.gui.OrderScreen;
import com.mrzero784.chefandserve.client.gui.RestaurantInfoScreen;
import com.mrzero784.chefandserve.client.render.ChefCustomerRenderer;
import com.mrzero784.chefandserve.client.render.InvisibleSeatRenderer;
import com.mrzero784.chefandserve.common.entity.ModEntities;
import com.mrzero784.chefandserve.common.menu.ModMenuTypes;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

public class ClientModEvents {

    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.CHEF_CUSTOMER.get(), ChefCustomerRenderer::new);
        event.registerEntityRenderer(ModEntities.INVISIBLE_SEAT.get(), InvisibleSeatRenderer::new);
    }

    public static void addEntityLayers(EntityRenderersEvent.AddLayers event) {
        if (ModList.get().isLoaded("mca")) {
            McaClientCompat.onAddLayers(event);
        }
    }

    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.ORDER_MENU.get(), OrderScreen::new);
        event.register(ModMenuTypes.CHEF_PROFICIENCY_MENU.get(), ChefProficiencyScreen::new);
        event.register(ModMenuTypes.RESTAURANT_INFO_MENU.get(), RestaurantInfoScreen::new);
        event.register(ModMenuTypes.MENU_EDITOR_MENU.get(), com.mrzero784.chefandserve.client.gui.MenuEditorScreen::new);
    }
}
