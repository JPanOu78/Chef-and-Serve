package com.mrzero784.chefandserve.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.block.ShopBellBlockEntity;
import com.mrzero784.chefandserve.common.component.ModDataComponents;
import com.mrzero784.chefandserve.common.component.ZoningBounds;
import com.mrzero784.chefandserve.common.item.ShopWandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = ChefAndServe.MOD_ID, value = Dist.CLIENT)
public class ShopZoneRenderer {

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) return;

        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        ItemStack wandStack = (mainHand.getItem() instanceof ShopWandItem) ? mainHand
                : ((offHand.getItem() instanceof ShopWandItem) ? offHand : ItemStack.EMPTY);

        PoseStack poseStack = event.getPoseStack();
        Vec3 camPos = event.getCamera().getPosition();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer lineConsumer = bufferSource.getBuffer(RenderType.lines());

        if (!wandStack.isEmpty()) {
            ZoningBounds bounds = wandStack.getOrDefault(ModDataComponents.ZONING_BOUNDS, ZoningBounds.EMPTY);

            if (bounds.isComplete()) {
                BlockPos p1 = bounds.pos1().get();
                BlockPos p2 = bounds.pos2().get();
                renderBoundingBox(poseStack, lineConsumer, camPos, p1, p2, 0.2f, 0.8f, 1.0f, 1.0f);
            } else {
                bounds.pos1().ifPresent(p1 -> renderSingleBlockBox(poseStack, lineConsumer, camPos, p1, 1.0f, 0.8f, 0.2f, 1.0f));
                bounds.pos2().ifPresent(p2 -> renderSingleBlockBox(poseStack, lineConsumer, camPos, p2, 0.2f, 0.8f, 1.0f, 1.0f));
            }
        } else if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) {
            // If looking at a shop bell, preview its zone
            BlockPos lookPos = BlockPos.containing(mc.hitResult.getLocation());
            BlockEntity be = mc.level.getBlockEntity(lookPos);
            if (be instanceof ShopBellBlockEntity bell) {
                if (bell.getPos1() != null && bell.getPos2() != null) {
                    float r = bell.isOpen() ? 0.2f : 1.0f;
                    float g = bell.isOpen() ? 1.0f : 0.3f;
                    float b = bell.isOpen() ? 0.3f : 0.3f;
                    renderBoundingBox(poseStack, lineConsumer, camPos, bell.getPos1(), bell.getPos2(), r, g, b, 0.8f);
                }
            }
        }
    }

    private static void renderBoundingBox(PoseStack poseStack, VertexConsumer consumer, Vec3 camPos,
                                          BlockPos p1, BlockPos p2, float r, float g, float b, float a) {
        int minX = Math.min(p1.getX(), p2.getX());
        int maxX = Math.max(p1.getX(), p2.getX()) + 1;
        int minY = Math.min(p1.getY(), p2.getY());
        int maxY = Math.max(p1.getY(), p2.getY()) + 1;
        int minZ = Math.min(p1.getZ(), p2.getZ());
        int maxZ = Math.max(p1.getZ(), p2.getZ()) + 1;

        poseStack.pushPose();
        LevelRenderer.renderLineBox(poseStack, consumer,
                minX - camPos.x, minY - camPos.y, minZ - camPos.z,
                maxX - camPos.x, maxY - camPos.y, maxZ - camPos.z,
                r, g, b, a);
        poseStack.popPose();
    }

    private static void renderSingleBlockBox(PoseStack poseStack, VertexConsumer consumer, Vec3 camPos,
                                             BlockPos pos, float r, float g, float b, float a) {
        poseStack.pushPose();
        LevelRenderer.renderLineBox(poseStack, consumer,
                pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z,
                pos.getX() + 1 - camPos.x, pos.getY() + 1 - camPos.y, pos.getZ() + 1 - camPos.z,
                r, g, b, a);
        poseStack.popPose();
    }
}

