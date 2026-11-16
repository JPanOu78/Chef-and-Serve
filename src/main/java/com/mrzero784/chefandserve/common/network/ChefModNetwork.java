package com.mrzero784.chefandserve.common.network;

import com.mrzero784.chefandserve.ChefAndServe;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ChefModNetwork {

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ChefModNetwork::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(ChefAndServe.MOD_ID);
        registrar.playToServer(
                ServerboundUpdateRestaurantNamePacket.TYPE,
                ServerboundUpdateRestaurantNamePacket.STREAM_CODEC,
                ServerboundUpdateRestaurantNamePacket::handle
        );
        registrar.playToServer(
                ServerboundUpdateMenuDishesPacket.TYPE,
                ServerboundUpdateMenuDishesPacket.STREAM_CODEC,
                ServerboundUpdateMenuDishesPacket::handle
        );
    }
}

