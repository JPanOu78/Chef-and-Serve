package com.mrzero784.chefandserve.common.network;

import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.block.ShopBellBlockEntity;
import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.component.RestaurantMenuData;
import com.mrzero784.chefandserve.common.item.ModItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record ServerboundUpdateMenuDishesPacket(InteractionHand hand, List<ResourceLocation> dishIds) implements CustomPacketPayload {

    public static final Type<ServerboundUpdateMenuDishesPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "update_menu_dishes"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundUpdateMenuDishesPacket> STREAM_CODEC =
            StreamCodec.of(
                    (buf, packet) -> {
                        buf.writeBoolean(packet.hand() == InteractionHand.MAIN_HAND);
                        buf.writeVarInt(packet.dishIds().size());
                        for (ResourceLocation id : packet.dishIds()) {
                            buf.writeResourceLocation(id);
                        }
                    },
                    buf -> {
                        InteractionHand hand = buf.readBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                        int count = buf.readVarInt();
                        List<ResourceLocation> dishes = new ArrayList<>(count);
                        for (int i = 0; i < count; i++) {
                            dishes.add(buf.readResourceLocation());
                        }
                        return new ServerboundUpdateMenuDishesPacket(hand, dishes);
                    }
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundUpdateMenuDishesPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ItemStack stack = player.getItemInHand(packet.hand());
                if (stack.is(ModItems.MENU.get())) {
                    RestaurantMenuData current = stack.getOrDefault(ModDataComponents.RESTAURANT_MENU, RestaurantMenuData.EMPTY);
                    ShopBellBlockEntity bell = null;

                    if (current.bellPos().isPresent() && player.serverLevel().isLoaded(current.bellPos().get())) {
                        if (player.serverLevel().getBlockEntity(current.bellPos().get()) instanceof ShopBellBlockEntity b) {
                            bell = b;
                        }
                    }

                    if (bell == null) {
                        bell = ShopBellBlockEntity.findNearestBell(player.serverLevel(), player.blockPosition(), 64.0 * 64.0);
                    }

                    if (bell != null) {
                        boolean wasOpen = bell.isOpen();
                        bell.setMenuDishIds(packet.dishIds());
                        if (wasOpen && !bell.isOpen()) {
                            player.sendSystemMessage(
                                    net.minecraft.network.chat.Component.translatable(
                                            "message.chefandserve.shop_auto_closed_no_menu",
                                            bell.getReqMenuDishesForCurrentTier(),
                                            bell.getRestaurantTier()
                                    ).withStyle(net.minecraft.ChatFormatting.RED, net.minecraft.ChatFormatting.BOLD)
                            );
                        }
                        RestaurantMenuData updated = new RestaurantMenuData(
                                Optional.of(bell.getBlockPos()),
                                bell.getRestaurantName(),
                                packet.dishIds()
                        );
                        stack.set(ModDataComponents.RESTAURANT_MENU, updated);
                    } else {
                        RestaurantMenuData updated = new RestaurantMenuData(current.bellPos(), current.restaurantName(), packet.dishIds());
                        stack.set(ModDataComponents.RESTAURANT_MENU, updated);
                    }
                }
            }
        });
    }
}

