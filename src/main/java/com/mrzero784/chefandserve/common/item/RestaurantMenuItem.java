package com.mrzero784.chefandserve.common.item;

import com.mrzero784.chefandserve.common.block.ShopBellBlockEntity;
import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.component.RestaurantMenuData;
import com.mrzero784.chefandserve.common.menu.MenuEditorMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.Optional;

public class RestaurantMenuItem extends Item {

    public RestaurantMenuItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();

        BlockEntity be = level.getBlockEntity(clickedPos);
        if (be instanceof ShopBellBlockEntity bell) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                ItemStack stack = context.getItemInHand();
                RestaurantMenuData current = stack.getOrDefault(ModDataComponents.RESTAURANT_MENU, RestaurantMenuData.EMPTY);

                // Sync dishes between bell and menu item
                List<net.minecraft.resources.ResourceLocation> dishesToUse = current.dishIds();
                if (dishesToUse.isEmpty() && !bell.getMenuDishIds().isEmpty()) {
                    dishesToUse = bell.getMenuDishIds();
                } else if (!dishesToUse.isEmpty()) {
                    bell.setMenuDishIds(dishesToUse);
                }

                RestaurantMenuData updated = new RestaurantMenuData(
                        Optional.of(bell.getBlockPos()),
                        bell.getRestaurantName(),
                        dishesToUse
                );
                stack.set(ModDataComponents.RESTAURANT_MENU, updated);

                level.playSound(null, clickedPos, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 1.0f, 1.2f);
                player.displayClientMessage(Component.translatable("message.chefandserve.menu_linked", bell.getRestaurantName())
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);

                // If not sneaking, open the menu editor immediately
                if (!player.isCrouching()) {
                    serverPlayer.openMenu(
                            new SimpleMenuProvider(
                                    (containerId, inv, p) -> new MenuEditorMenu(containerId, inv, context.getHand(), stack),
                                    Component.translatable("gui.chefandserve.menu_editor_title")
                            ),
                            buf -> MenuEditorMenu.writeData(buf, context.getHand(), stack)
                    );
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            RestaurantMenuData current = stack.getOrDefault(ModDataComponents.RESTAURANT_MENU, RestaurantMenuData.EMPTY);

            // Auto-link to nearest Shop Bell if unlinked or if linked bell is invalid
            boolean needsLink = true;
            if (current.bellPos().isPresent()) {
                BlockPos pos = current.bellPos().get();
                if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ShopBellBlockEntity) {
                    needsLink = false;
                }
            }

            if (needsLink) {
                ShopBellBlockEntity nearestBell = ShopBellBlockEntity.findNearestBell(level, player.blockPosition(), 64.0 * 64.0);
                if (nearestBell != null) {
                    List<net.minecraft.resources.ResourceLocation> dishesToUse = current.dishIds();
                    if (dishesToUse.isEmpty() && !nearestBell.getMenuDishIds().isEmpty()) {
                        dishesToUse = nearestBell.getMenuDishIds();
                    } else if (!dishesToUse.isEmpty()) {
                        nearestBell.setMenuDishIds(dishesToUse);
                    }
                    current = new RestaurantMenuData(
                            Optional.of(nearestBell.getBlockPos()),
                            nearestBell.getRestaurantName(),
                            dishesToUse
                    );
                    stack.set(ModDataComponents.RESTAURANT_MENU, current);
                    serverPlayer.displayClientMessage(
                            Component.translatable("message.chefandserve.menu_linked", nearestBell.getRestaurantName())
                                    .withStyle(ChatFormatting.GOLD), true
                    );
                }
            }

            final ItemStack finalStack = stack;
            serverPlayer.openMenu(
                    new SimpleMenuProvider(
                            (containerId, inv, p) -> new MenuEditorMenu(containerId, inv, hand, finalStack),
                            Component.translatable("gui.chefandserve.menu_editor_title")
                    ),
                    buf -> MenuEditorMenu.writeData(buf, hand, finalStack)
            );
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        RestaurantMenuData data = stack.getOrDefault(ModDataComponents.RESTAURANT_MENU, RestaurantMenuData.EMPTY);

        if (data.bellPos().isPresent()) {
            String name = data.restaurantName().isEmpty() ? "Restaurant" : data.restaurantName();
            tooltipComponents.add(Component.translatable("tooltip.chefandserve.menu_linked_to", name)
                    .withStyle(ChatFormatting.GOLD));
        } else {
            tooltipComponents.add(Component.translatable("tooltip.chefandserve.menu_unlinked")
                    .withStyle(ChatFormatting.GRAY));
        }

        tooltipComponents.add(Component.translatable("tooltip.chefandserve.menu_dish_count", data.dishIds().size())
                .withStyle(ChatFormatting.YELLOW));
        tooltipComponents.add(Component.translatable("tooltip.chefandserve.menu_hint_link")
                .withStyle(ChatFormatting.DARK_GRAY));
        tooltipComponents.add(Component.translatable("tooltip.chefandserve.menu_hint_open")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}

