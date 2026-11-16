package com.mrzero784.chefandserve.common.network;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.block.ShopBellBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ServerboundUpdateRestaurantNamePacket(BlockPos bellPos, String newName) implements CustomPacketPayload {

    public static final Type<ServerboundUpdateRestaurantNamePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "update_restaurant_name"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundUpdateRestaurantNamePacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC,
                    ServerboundUpdateRestaurantNamePacket::bellPos,
                    ByteBufCodecs.STRING_UTF8,
                    ServerboundUpdateRestaurantNamePacket::newName,
                    ServerboundUpdateRestaurantNamePacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundUpdateRestaurantNamePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                if (player.level().getBlockEntity(packet.bellPos()) instanceof ShopBellBlockEntity bell) {
                    bell.setRestaurantName(packet.newName());
                }
            }
        });
    }
}

