package com.mrzero784.chefandserve.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mrzero784.chefandserve.ChefAndServe;
import com.mrzero784.chefandserve.client.model.CustomerIllagerModel;
import com.mrzero784.chefandserve.common.entity.ChefCustomerEntity;
import com.mrzero784.chefandserve.common.entity.CustomerVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;

public class ChefCustomerRenderer extends LivingEntityRenderer<ChefCustomerEntity, EntityModel<ChefCustomerEntity>> {

    private static final ResourceLocation TEXTURE_ORDER_BUBBLE =
            ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "textures/entity/order_bubble.png");
    private static final ResourceLocation TEXTURE_EXCLAMATION =
            ResourceLocation.fromNamespaceAndPath(ChefAndServe.MOD_ID, "textures/entity/order_exclamation.png");
    private static final ResourceLocation TEXTURE_VILLAGER =
            ResourceLocation.withDefaultNamespace("textures/entity/villager/villager.png");
    private static final ResourceLocation TEXTURE_PILLAGER =
            ResourceLocation.withDefaultNamespace("textures/entity/illager/pillager.png");
    private static final ResourceLocation TEXTURE_ZOMBIE =
            ResourceLocation.withDefaultNamespace("textures/entity/zombie/zombie.png");
    private static final ResourceLocation TEXTURE_SKELETON =
            ResourceLocation.withDefaultNamespace("textures/entity/skeleton/skeleton.png");
    private static final ResourceLocation TEXTURE_WITHER_SKELETON =
            ResourceLocation.withDefaultNamespace("textures/entity/skeleton/wither_skeleton.png");

    private final CustomerVillagerModel villagerModel;
    private final CustomerIllagerModel pillagerModel;
    private final CustomerZombieModel zombieModel;
    private final CustomerSkeletonModel skeletonModel;
    private final CustomerSkeletonModel witherSkeletonModel;

    public ChefCustomerRenderer(EntityRendererProvider.Context context) {
        super(context, new CustomerVillagerModel(context.bakeLayer(ModelLayers.VILLAGER)), 0.5f);
        this.villagerModel = (CustomerVillagerModel) this.model;
        this.pillagerModel = new CustomerIllagerModel(context.bakeLayer(ModelLayers.PILLAGER));
        this.zombieModel = new CustomerZombieModel(context.bakeLayer(ModelLayers.ZOMBIE));
        this.skeletonModel = new CustomerSkeletonModel(context.bakeLayer(ModelLayers.SKELETON));
        this.witherSkeletonModel = new CustomerSkeletonModel(context.bakeLayer(ModelLayers.WITHER_SKELETON));
    }

    @Override
    public ResourceLocation getTextureLocation(ChefCustomerEntity entity) {
        CustomerVariant variant = entity.getVariant();
        return switch (variant) {
            case VILLAGER -> TEXTURE_VILLAGER;
            case PILLAGER -> TEXTURE_PILLAGER;
            case ZOMBIE -> TEXTURE_ZOMBIE;
            case SKELETON -> TEXTURE_SKELETON;
            case WITHER_SKELETON -> TEXTURE_WITHER_SKELETON;
        };
    }

    @Override
    public void render(ChefCustomerEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        CustomerVariant variant = entity.getVariant();

        this.model = switch (variant) {
            case VILLAGER -> this.villagerModel;
            case PILLAGER -> this.pillagerModel;
            case ZOMBIE -> this.zombieModel;
            case SKELETON -> this.skeletonModel;
            case WITHER_SKELETON -> this.witherSkeletonModel;
        };

        poseStack.pushPose();
        if (variant == CustomerVariant.WITHER_SKELETON) {
            poseStack.scale(1.2f, 1.2f, 1.2f);
        }

        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        poseStack.popPose();

        renderOrderBubble(entity, poseStack, buffer, packedLight, partialTicks);
    }

    private void renderOrderBubble(ChefCustomerEntity entity, PoseStack poseStack, MultiBufferSource buffer, int packedLight, float partialTicks) {
        int state = entity.getState();
        if (state != ChefCustomerEntity.STATE_WAITING_ORDER && state != ChefCustomerEntity.STATE_WAITING_FOOD) {
            return;
        }

        poseStack.pushPose();

        double yOffset = (entity.getVariant() == CustomerVariant.WITHER_SKELETON) ? 2.85 : 2.45;
        float bob = Mth.sin((entity.tickCount + partialTicks) * 0.12F) * 0.035F;
        poseStack.translate(0.0, yOffset + bob, 0.0);

        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(0.025F, 0.025F, 0.025F);

        Matrix4f mat = poseStack.last().pose();
        VertexConsumer bgConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE_ORDER_BUBBLE));
        int fullLight = LightTexture.FULL_BRIGHT;

        drawBubbleQuad(bgConsumer, mat, -17.0F, 0.0F, 17.0F, 34.0F, 0.0F, fullLight);

        if (state == ChefCustomerEntity.STATE_WAITING_ORDER) {
            VertexConsumer exConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE_EXCLAMATION));
            poseStack.pushPose();
            poseStack.translate(0.0F, 20.5F, 0.5F);

            float bounce = Mth.sin((entity.tickCount + partialTicks) * 0.1F) * 0.8F;
            poseStack.translate(0.0F, bounce, 0.0F);

            drawBubbleQuad(exConsumer, poseStack.last().pose(), -8.0F, -8.0F, 8.0F, 8.0F, 0.0F, fullLight);
            poseStack.popPose();
        } else if (state == ChefCustomerEntity.STATE_WAITING_FOOD) {
            Item dish = entity.getPrimaryDish();
            if (dish != Items.AIR) {
                ItemStack foodStack = new ItemStack(dish);
                poseStack.pushPose();
                poseStack.translate(0.0F, 20.5F, 0.5F);
                poseStack.scale(17.0F, 17.0F, 1.0F);

                float sway = Mth.sin((entity.tickCount + partialTicks) * 0.08F) * 8.0F;
                poseStack.mulPose(Axis.ZP.rotationDegrees(sway));

                Minecraft.getInstance().getItemRenderer().renderStatic(
                        foodStack,
                        ItemDisplayContext.GUI,
                        fullLight,
                        OverlayTexture.NO_OVERLAY,
                        poseStack,
                        buffer,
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

        consumer.addVertex(mat, minX, minY, z).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        consumer.addVertex(mat, maxX, minY, z).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        consumer.addVertex(mat, maxX, maxY, z).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);
        consumer.addVertex(mat, minX, maxY, z).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, 1.0F);

        consumer.addVertex(mat, minX, maxY, z).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
        consumer.addVertex(mat, maxX, maxY, z).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
        consumer.addVertex(mat, maxX, minY, z).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
        consumer.addVertex(mat, minX, minY, z).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(overlay).setLight(light).setNormal(0.0F, 0.0F, -1.0F);
    }

    @Override
    protected boolean shouldShowName(ChefCustomerEntity entity) {
        int state = entity.getState();
        if (state == ChefCustomerEntity.STATE_WAITING_ORDER || state == ChefCustomerEntity.STATE_WAITING_FOOD) {
            return false;
        }
        return super.shouldShowName(entity);
    }

    public static class CustomerVillagerModel extends VillagerModel<ChefCustomerEntity> {
        private final ModelPart rightLeg;
        private final ModelPart leftLeg;

        public CustomerVillagerModel(ModelPart root) {
            super(root);
            this.rightLeg = root.getChild("right_leg");
            this.leftLeg = root.getChild("left_leg");
        }

        @Override
        public void setupAnim(ChefCustomerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            if (this.riding) {
                this.rightLeg.xRot = -1.4137167F;
                this.rightLeg.yRot = ((float) Math.PI / 10F);
                this.rightLeg.zRot = 0.07853982F;
                this.leftLeg.xRot = -1.4137167F;
                this.leftLeg.yRot = -((float) Math.PI / 10F);
                this.leftLeg.zRot = -0.07853982F;
            } else {
                this.rightLeg.yRot = 0.0F;
                this.rightLeg.zRot = 0.0F;
                this.leftLeg.yRot = 0.0F;
                this.leftLeg.zRot = 0.0F;
            }
        }
    }

    public static class CustomerZombieModel extends HumanoidModel<ChefCustomerEntity> {
        public CustomerZombieModel(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(ChefCustomerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            if (!this.riding) {
                AnimationUtils.animateZombieArms(this.leftArm, this.rightArm, false, this.attackTime, ageInTicks);
            }
        }
    }

    public static class CustomerSkeletonModel extends HumanoidModel<ChefCustomerEntity> {
        public CustomerSkeletonModel(ModelPart root) {
            super(root);
        }
    }
}
