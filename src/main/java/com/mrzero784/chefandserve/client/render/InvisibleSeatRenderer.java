package com.mrzero784.chefandserve.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.common.attachment.CustomerOrderData;
import com.mrzero784.chefandserve.common.entity.ChefCustomerEntity;
import com.mrzero784.chefandserve.common.entity.InvisibleSeatEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;

public class InvisibleSeatRenderer extends EntityRenderer<InvisibleSeatEntity> {

    private static final ResourceLocation TEXTURE_ORDER_BUBBLE =
            ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "textures/entity/order_bubble.png");
    private static final ResourceLocation TEXTURE_EXCLAMATION =
            ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "textures/entity/order_exclamation.png");

    private final ItemRenderer itemRenderer;

    public InvisibleSeatRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(InvisibleSeatEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        Entity passenger = entity.getFirstPassenger();
        if (passenger == null || passenger instanceof ChefCustomerEntity) {
            return;
        }

        int state = entity.getOrderState();
        if (state != CustomerOrderData.STATE_WAITING_ORDER && state != CustomerOrderData.STATE_WAITING_FOOD) {
            return;
        }

        double distanceSq = this.entityRenderDispatcher.distanceToSqr(entity);
        if (distanceSq > 1024.0D) {
            return;
        }

        poseStack.pushPose();
        // Position speech balloon comfortably above head & nameplate (with clearance for MCA / custom nametags)
        boolean hasNameplate = passenger.hasCustomName() || net.neoforged.fml.ModList.get().isLoaded("mca") || net.neoforged.fml.ModList.get().isLoaded("minecolonies");
        double nameplateClearance = hasNameplate ? 0.58D : 0.28D;
        float bob = net.minecraft.util.Mth.sin((entity.tickCount + partialTick) * 0.12F) * 0.035F;
        double bubbleY = (passenger.getY() - entity.getY()) + passenger.getBbHeight() + nameplateClearance + bob;
        poseStack.translate(0.0D, bubbleY, 0.0D);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());

        float scale = 0.025F;
        poseStack.scale(scale, scale, scale);

        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer bgConsumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE_ORDER_BUBBLE));
        int fullBright = LightTexture.FULL_BRIGHT;

        // Render textured rounded speech balloon from PNG (bounds: X [-17..17], Y [0..34])
        // Pointer tail tip sits at Y ~2.1F pointing towards customer's head
        // Body center sits cleanly at Y ~20.5F
        drawBubbleQuad(bgConsumer, matrix, -17.0F, 0.0F, 17.0F, 34.0F, 0.0F, fullBright);

        if (state == CustomerOrderData.STATE_WAITING_ORDER) {
            VertexConsumer exConsumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE_EXCLAMATION));
            poseStack.pushPose();
            poseStack.translate(0.0F, 20.5F, 0.5F);

            // Subtle gentle bounce animation for the exclamation mark
            float bounce = net.minecraft.util.Mth.sin((entity.tickCount + partialTick) * 0.1F) * 0.8F;
            poseStack.translate(0.0F, bounce, 0.0F);

            drawBubbleQuad(exConsumer, poseStack.last().pose(), -8.0F, -8.0F, 8.0F, 8.0F, 0.0F, fullBright);
            poseStack.popPose();
        } else if (state == CustomerOrderData.STATE_WAITING_FOOD) {
            Item primaryDish = entity.getPrimaryDish();
            if (primaryDish != Items.AIR) {
                ItemStack foodStack = new ItemStack(primaryDish);
                poseStack.pushPose();
                poseStack.translate(0.0F, 20.5F, 0.5F);
                poseStack.scale(17.0F, 17.0F, 1.0F);
                float sway = net.minecraft.util.Mth.sin((entity.tickCount + partialTick) * 0.08F) * 8.0F;
                poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(sway));
                this.itemRenderer.renderStatic(
                        foodStack,
                        ItemDisplayContext.GUI,
                        fullBright,
                        OverlayTexture.NO_OVERLAY,
                        poseStack,
                        bufferSource,
                        entity.level(),
                        entity.getId()
                );
                poseStack.popPose();
            }
        }

        poseStack.popPose();
    }

    private static void drawBubbleQuad(VertexConsumer consumer, Matrix4f mat, float minX, float minY, float maxX, float maxY, float z, int light) {
        int overlay = OverlayTexture.NO_OVERLAY;
        int r = 255, g = 255, b = 255, a = 255;

        // Front face (facing +Z towards camera)
        consumer.addVertex(mat, minX, minY, z).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        consumer.addVertex(mat, maxX, minY, z).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        consumer.addVertex(mat, maxX, maxY, z).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        consumer.addVertex(mat, minX, maxY, z).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);

        // Back face (facing -Z away from camera, for double-sided safety)
        consumer.addVertex(mat, minX, maxY, z).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
        consumer.addVertex(mat, maxX, maxY, z).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
        consumer.addVertex(mat, maxX, minY, z).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
        consumer.addVertex(mat, minX, minY, z).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
    }

    @Override
    public boolean shouldRender(InvisibleSeatEntity entity, Frustum camera, double camX, double camY, double camZ) {
        Entity passenger = entity.getFirstPassenger();
        if (passenger == null || passenger instanceof ChefCustomerEntity) {
            return false;
        }
        int state = entity.getOrderState();
        return state == CustomerOrderData.STATE_WAITING_ORDER || state == CustomerOrderData.STATE_WAITING_FOOD;
    }

    @Override
    public ResourceLocation getTextureLocation(InvisibleSeatEntity entity) {
        return null;
    }
}
