package com.mrzero784.chefandserve.common.item;

import com.mrzero784.chefandserve.common.block.ShopBellBlockEntity;
import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.component.ZoningBounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.Optional;

public class ShopWandItem extends Item {

    public ShopWandItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        if (player == null) return InteractionResult.PASS;

        ZoningBounds bounds = stack.getOrDefault(ModDataComponents.ZONING_BOUNDS, ZoningBounds.EMPTY);

        // Shift + Right Click on Shop Bell to bind
        if (player.isShiftKeyDown()) {
            BlockEntity be = level.getBlockEntity(clickedPos);
            if (be instanceof ShopBellBlockEntity bellEntity) {
                if (bounds.isComplete()) {
                    if (!level.isClientSide) {
                        bellEntity.setZone(bounds.pos1().get(), bounds.pos2().get());
                        int spots = bellEntity.getCachedSpots().size();
                        player.sendSystemMessage(Component.translatable("message.chefandserve.wand_linked", spots)
                                .withStyle(ChatFormatting.GREEN));
                    }
                    level.playSound(null, clickedPos, SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 0.8f, 1.2f);
                    return InteractionResult.sidedSuccess(level.isClientSide);
                } else {
                    if (!level.isClientSide) {
                        player.sendSystemMessage(Component.translatable("message.chefandserve.wand_incomplete")
                                .withStyle(ChatFormatting.RED));
                    }
                    return InteractionResult.FAIL;
                }
            }
        }

        // Normal Right Click: Set Corner 2 (Pos 2)
        ZoningBounds updated = bounds.withPos2(clickedPos);
        stack.set(ModDataComponents.ZONING_BOUNDS, updated);

        if (!level.isClientSide) {
            player.sendSystemMessage(Component.translatable("message.chefandserve.pos2_set",
                    clickedPos.getX(), clickedPos.getY(), clickedPos.getZ())
                    .withStyle(ChatFormatting.AQUA));
        }
        level.playSound(null, clickedPos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.4f);

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static void handleLeftClick(Player player, ItemStack stack, BlockPos clickedPos) {
        ZoningBounds bounds = stack.getOrDefault(ModDataComponents.ZONING_BOUNDS, ZoningBounds.EMPTY);
        ZoningBounds updated = bounds.withPos1(clickedPos);
        stack.set(ModDataComponents.ZONING_BOUNDS, updated);

        if (!player.level().isClientSide) {
            player.sendSystemMessage(Component.translatable("message.chefandserve.pos1_set",
                    clickedPos.getX(), clickedPos.getY(), clickedPos.getZ())
                    .withStyle(ChatFormatting.GOLD));
        }
        player.level().playSound(null, clickedPos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.0f);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        ZoningBounds bounds = stack.getOrDefault(ModDataComponents.ZONING_BOUNDS, ZoningBounds.EMPTY);

        String p1Str = bounds.pos1().map(p -> "(" + p.getX() + ", " + p.getY() + ", " + p.getZ() + ")").orElse("None");
        String p2Str = bounds.pos2().map(p -> "(" + p.getX() + ", " + p.getY() + ", " + p.getZ() + ")").orElse("None");

        tooltipComponents.add(Component.translatable("tooltip.chefandserve.wand.instructions_1").withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(Component.translatable("tooltip.chefandserve.wand.instructions_2").withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(Component.translatable("tooltip.chefandserve.wand.instructions_3").withStyle(ChatFormatting.YELLOW));
        tooltipComponents.add(Component.translatable("tooltip.chefandserve.wand.pos1", p1Str).withStyle(ChatFormatting.GOLD));
        tooltipComponents.add(Component.translatable("tooltip.chefandserve.wand.pos2", p2Str).withStyle(ChatFormatting.AQUA));
    }
}

