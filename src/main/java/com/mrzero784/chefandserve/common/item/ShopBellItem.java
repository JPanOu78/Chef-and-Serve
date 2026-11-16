package com.mrzero784.chefandserve.common.item;

import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.component.RestaurantData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class ShopBellItem extends BlockItem {

    public ShopBellItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        RestaurantData data = stack.get(ModDataComponents.RESTAURANT_DATA);
        if (data != null && data.name() != null && !data.name().trim().isEmpty()) {
            return Component.translatable("item.chefandserve.shop_bell_named", data.name());
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);

        RestaurantData data = stack.get(ModDataComponents.RESTAURANT_DATA);
        if (data != null) {
            tooltip.add(Component.translatable("tooltip.chefandserve.bell.restaurant_name", data.name())
                    .withStyle(ChatFormatting.GOLD));

            String tierKey = "gui.chefandserve.tier_" + data.tier();
            tooltip.add(Component.translatable("tooltip.chefandserve.bell.tier", Component.translatable(tierKey))
                    .withStyle(ChatFormatting.YELLOW));

            tooltip.add(Component.translatable("tooltip.chefandserve.bell.popularity", data.popularity())
                    .withStyle(ChatFormatting.AQUA));

            tooltip.add(Component.translatable("tooltip.chefandserve.bell.stats", data.totalServed(), data.happyCustomers(), data.angryCustomers())
                    .withStyle(ChatFormatting.GRAY));

            if (data.pos1().isPresent() && data.pos2().isPresent()) {
                BlockPos p1 = data.pos1().get();
                BlockPos p2 = data.pos2().get();
                tooltip.add(Component.translatable("tooltip.chefandserve.bell.zone_saved",
                        p1.getX(), p1.getY(), p1.getZ(), p2.getX(), p2.getY(), p2.getZ())
                        .withStyle(ChatFormatting.DARK_GREEN));
            } else {
                tooltip.add(Component.translatable("tooltip.chefandserve.bell.zone_none")
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        } else {
            tooltip.add(Component.translatable("tooltip.chefandserve.bell.fresh")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}

