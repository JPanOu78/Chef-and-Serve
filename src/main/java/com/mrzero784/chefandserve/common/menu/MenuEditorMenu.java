package com.mrzero784.chefandserve.common.menu;

import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.component.RestaurantMenuData;
import com.mrzero784.chefandserve.common.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MenuEditorMenu extends AbstractContainerMenu {

    private final InteractionHand hand;
    private final Optional<BlockPos> bellPos;
    private final String restaurantName;
    private final List<ResourceLocation> dishIds;

    // Client-side constructor
    public MenuEditorMenu(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        super(ModMenuTypes.MENU_EDITOR_MENU.get(), containerId);
        this.hand = buf.readBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        boolean hasBell = buf.readBoolean();
        this.bellPos = hasBell ? Optional.of(buf.readBlockPos()) : Optional.empty();
        this.restaurantName = buf.readUtf();

        int count = buf.readVarInt();
        this.dishIds = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            this.dishIds.add(buf.readResourceLocation());
        }
    }

    // Server-side constructor
    public MenuEditorMenu(int containerId, Inventory playerInventory, InteractionHand hand, ItemStack stack) {
        super(ModMenuTypes.MENU_EDITOR_MENU.get(), containerId);
        this.hand = hand;
        RestaurantMenuData data = stack.getOrDefault(ModDataComponents.RESTAURANT_MENU, RestaurantMenuData.EMPTY);
        this.bellPos = data.bellPos();
        this.restaurantName = data.restaurantName();
        this.dishIds = new ArrayList<>(data.dishIds());
    }

    public static void writeData(FriendlyByteBuf buf, InteractionHand hand, ItemStack stack) {
        buf.writeBoolean(hand == InteractionHand.MAIN_HAND);
        RestaurantMenuData data = stack.getOrDefault(ModDataComponents.RESTAURANT_MENU, RestaurantMenuData.EMPTY);
        buf.writeBoolean(data.bellPos().isPresent());
        data.bellPos().ifPresent(buf::writeBlockPos);
        buf.writeUtf(data.restaurantName());

        buf.writeVarInt(data.dishIds().size());
        for (ResourceLocation id : data.dishIds()) {
            buf.writeResourceLocation(id);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        ItemStack held = player.getItemInHand(hand);
        return !held.isEmpty() && held.is(ModItems.MENU.get());
    }

    public InteractionHand getHand() {
        return hand;
    }

    public Optional<BlockPos> getBellPos() {
        return bellPos;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public List<ResourceLocation> getDishIds() {
        return dishIds;
    }
}

