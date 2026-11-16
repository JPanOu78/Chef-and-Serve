package com.mrzero784.chefandserve.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mrzero784.chefandserve.ChefAndServe;
import net.conczin.mca.client.model.VillagerEntityModelMCA;
import net.conczin.mca.client.render.VillagerEntityMCARenderer;
import net.conczin.mca.client.render.layer.FaceLayer;
import net.conczin.mca.client.render.layer.HairLayer;
import net.conczin.mca.client.resources.EyeTextureLayers;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.ai.Genetics;
import net.conczin.mca.entity.ai.Traits;
import net.conczin.mca.resources.HairStyleList;
import net.conczin.mca.resources.data.skin.HairStyle;
import net.conczin.mca.resources.data.skin.LayeredHair;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

public class McaClientCompat {

    private static Field s_LayersField;
    private static Method s_GetOrGenerateEyeLayer;

    static {
        try {
            s_LayersField = LivingEntityRenderer.class.getDeclaredField("layers");
            s_LayersField.setAccessible(true);
        } catch (Exception e) {
            ChefAndServe.LOGGER.warn("Failed to reflect LivingEntityRenderer.layers", e);
        }

        try {
            s_GetOrGenerateEyeLayer = FaceLayer.class.getDeclaredMethod(
                    "getOrGenerateEyeLayer",
                    ResourceLocation.class,
                    EyeTextureLayers.Layer.class,
                    EyeTextureLayers.Side.class
            );
            s_GetOrGenerateEyeLayer.setAccessible(true);
        } catch (Exception e) {
            ChefAndServe.LOGGER.warn("Failed to reflect FaceLayer.getOrGenerateEyeLayer", e);
        }
    }

    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        patchMcaVillagerRenderer(event, ResourceLocation.fromNamespaceAndPath("mca", "male_villager"));
        patchMcaVillagerRenderer(event, ResourceLocation.fromNamespaceAndPath("mca", "female_villager"));
        patchMcaVillagerRenderer(event, ResourceLocation.fromNamespaceAndPath("mca", "male_zombie_villager"));
        patchMcaVillagerRenderer(event, ResourceLocation.fromNamespaceAndPath("mca", "female_zombie_villager"));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void patchMcaVillagerRenderer(EntityRenderersEvent.AddLayers event, ResourceLocation entityId) {
        try {
            EntityType<?> rawType = BuiltInRegistries.ENTITY_TYPE.get(entityId);
            if (rawType == null || rawType == EntityType.PIG) {
                return;
            }
            EntityType<VillagerEntityMCA> mcaType = (EntityType<VillagerEntityMCA>) rawType;
            EntityRenderer<?> rawRenderer = event.getRenderer(mcaType);
            if (!(rawRenderer instanceof VillagerEntityMCARenderer mcaRenderer)) {
                return;
            }

            List<RenderLayer<VillagerEntityMCA, VillagerEntityModelMCA<VillagerEntityMCA>>> layers = getRendererLayers(mcaRenderer);
            if (layers == null) {
                return;
            }

            for (int i = 0; i < layers.size(); i++) {
                RenderLayer<VillagerEntityMCA, VillagerEntityModelMCA<VillagerEntityMCA>> layer = layers.get(i);
                if (layer instanceof FaceLayer && !(layer instanceof McaFaceLayer)) {
                    McaFaceLayer customFace = new McaFaceLayer(mcaRenderer, ((FaceLayer<VillagerEntityMCA, VillagerEntityModelMCA<VillagerEntityMCA>>) layer).model, "normal");
                    layers.set(i, customFace);
                    ChefAndServe.LOGGER.info("Patched FaceLayer for MCA renderer: {}", entityId);
                } else if (layer instanceof HairLayer && !(layer instanceof McaHairLayer)) {
                    McaHairLayer customHair = new McaHairLayer(mcaRenderer, ((HairLayer<VillagerEntityMCA, VillagerEntityModelMCA<VillagerEntityMCA>>) layer).model);
                    layers.set(i, customHair);
                    ChefAndServe.LOGGER.info("Patched HairLayer for MCA renderer: {}", entityId);
                }
            }
        } catch (Exception e) {
            ChefAndServe.LOGGER.error("Failed to patch MCA renderer layers for {}", entityId, e);
        }
    }

    @SuppressWarnings("unchecked")
    private static List<RenderLayer<VillagerEntityMCA, VillagerEntityModelMCA<VillagerEntityMCA>>> getRendererLayers(LivingEntityRenderer<?, ?> renderer) {
        if (s_LayersField != null) {
            try {
                return (List<RenderLayer<VillagerEntityMCA, VillagerEntityModelMCA<VillagerEntityMCA>>>) s_LayersField.get(renderer);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /**
     * Custom FaceLayer for MCA Villagers:
     * 1. isTranslucent() returns false to enable OpenGL depth writing, preventing eyes from clipping or bleeding through layered hair bangs.
     * 2. Physical eye rendering order:
     *    - Pass 1: SCLERA (Eyeball white background)
     *    - Pass 2: IRIS (Colored eye circle, supporting heterochromia and static/rainbow colors)
     *    - Pass 3: DETAILS (Pupils & highlights layered cleanly ON TOP of the iris)
     * 3. Draw-time micro-scaling (+0.004F) on model.head to eliminate Z-fighting against the base skin head.
     * 4. Accurate natural blinking animation using genetics hemoglobin gene and tickCount.
     */
    public static class McaFaceLayer extends FaceLayer<VillagerEntityMCA, VillagerEntityModelMCA<VillagerEntityMCA>> {

        public McaFaceLayer(
                RenderLayerParent<VillagerEntityMCA, VillagerEntityModelMCA<VillagerEntityMCA>> parent,
                VillagerEntityModelMCA<VillagerEntityMCA> model,
                String variant
        ) {
            super(parent, model, variant);
        }

        @Override
        protected boolean isTranslucent() {
            return false;
        }

        private boolean isBlinking(VillagerEntityMCA villager) {
            if (villager.isSleeping() || villager.isDeadOrDying()) {
                return true;
            }
            float gene = villager.getGenetics().getGene(Genetics.HEMOGLOBIN);
            int offset = (int) (gene * 65536.0F);
            int time = (villager.tickCount / 2 + offset);
            return time % 50 == 1 || time % 57 == 1;
        }

        @Override
        public void renderFinal(
                PoseStack poseStack,
                MultiBufferSource buffer,
                int packedLight,
                VillagerEntityMCA villager,
                float partialTicks,
                boolean isVisible,
                boolean isGlowing
        ) {
            int overlay = LivingEntityRenderer.getOverlayCoords(villager, 0.0F);
            ResourceLocation faceSkin = this.getSkin(villager);

            // Natural blinking state
            if (isBlinking(villager) || (faceSkin != null && faceSkin.getPath().contains("blink"))) {
                ResourceLocation blinkSkin = ResourceLocation.fromNamespaceAndPath("mca", "skins/face/normal/blink.png");
                if (this.canUse(blinkSkin)) {
                    this.renderModel(poseStack, buffer, packedLight, this.model, 0xFFFFFFFF, blinkSkin, overlay, isVisible, isGlowing);
                    return;
                }
            }

            if (faceSkin == null || !this.canUse(faceSkin)) {
                return;
            }

            try {
                ResourceLocation scleraLoc = resolveEyeLayer(faceSkin, EyeTextureLayers.Layer.SCLERA, EyeTextureLayers.Side.FULL);
                ResourceLocation detailsLoc = resolveEyeLayer(faceSkin, EyeTextureLayers.Layer.DETAILS, EyeTextureLayers.Side.FULL);

                // Pass 1: SCLERA (Eyeball white background) - color 0xFFFFFFFF
                if (scleraLoc != null) {
                    this.renderModel(poseStack, buffer, packedLight, this.model, 0xFFFFFFFF, scleraLoc, overlay, isVisible, isGlowing);
                }

                // Pass 2: IRIS (Colored iris drawn directly on top of sclera)
                if (villager.getTraits() != null && villager.getTraits().hasTrait(Traits.HETEROCHROMIA)) {
                    int leftColor = EyeTextureLayers.getStaticEyeColor(villager, true);
                    int rightColor = EyeTextureLayers.getStaticEyeColor(villager, false);
                    ResourceLocation leftIris = resolveEyeLayer(faceSkin, EyeTextureLayers.Layer.IRIS, EyeTextureLayers.Side.LEFT);
                    ResourceLocation rightIris = resolveEyeLayer(faceSkin, EyeTextureLayers.Layer.IRIS, EyeTextureLayers.Side.RIGHT);
                    if (leftIris != null) {
                        this.renderModel(poseStack, buffer, packedLight, this.model, leftColor, leftIris, overlay, isVisible, isGlowing);
                    }
                    if (rightIris != null) {
                        this.renderModel(poseStack, buffer, packedLight, this.model, rightColor, rightIris, overlay, isVisible, isGlowing);
                    }
                } else {
                    int eyeColor = EyeTextureLayers.getStaticEyeColor(villager, false);
                    ResourceLocation irisLoc = resolveEyeLayer(faceSkin, EyeTextureLayers.Layer.IRIS, EyeTextureLayers.Side.FULL);
                    if (irisLoc != null) {
                        this.renderModel(poseStack, buffer, packedLight, this.model, eyeColor, irisLoc, overlay, isVisible, isGlowing);
                    }
                }

                // Pass 3: DETAILS (Pupils, highlights & eyelashes rendered cleanly ON TOP of the iris!)
                if (detailsLoc != null) {
                    this.renderModel(poseStack, buffer, packedLight, this.model, -8355712, detailsLoc, overlay, isVisible, isGlowing);
                }
            } catch (Exception e) {
                // Fallback to face texture directly
                this.renderModel(poseStack, buffer, packedLight, this.model, 0xFFFFFFFF, faceSkin, overlay, isVisible, isGlowing);
            }
        }

        private ResourceLocation resolveEyeLayer(ResourceLocation texture, EyeTextureLayers.Layer layer, EyeTextureLayers.Side side) {
            if (s_GetOrGenerateEyeLayer != null) {
                try {
                    return (ResourceLocation) s_GetOrGenerateEyeLayer.invoke(this, texture, layer, side);
                } catch (Exception ignored) {
                }
            }
            return null;
        }

        @Override
        protected void renderModel(
                PoseStack poseStack,
                MultiBufferSource buffer,
                int packedLight,
                VillagerEntityModelMCA<VillagerEntityMCA> model,
                int color,
                ResourceLocation textureLocation,
                int overlay,
                boolean isVisible,
                boolean isGlowing
        ) {
            poseStack.pushPose();
            // Scale head by 1.004F at draw time so the eye layer sits cleanly 0.004 units in front of base skin,
            // avoiding Z-fighting while maintaining precise depth testing against hair bangs.
            model.head.xScale *= 1.004F;
            model.head.yScale *= 1.004F;
            model.head.zScale *= 1.004F;
            try {
                super.renderModel(poseStack, buffer, packedLight, model, color, textureLocation, overlay, isVisible, isGlowing);
            } finally {
                model.head.xScale /= 1.004F;
                model.head.yScale /= 1.004F;
                model.head.zScale /= 1.004F;
                poseStack.popPose();
            }
        }
    }

    /**
     * Custom HairLayer for MCA Villagers:
     * 1. Preserves full hat geometry (contains 3D hair strands, bangs, and volume).
     * 2. Renders all 5 LayeredHair categories (BASE, BACK, BANGS, FRONT, EXTRA).
     * 3. Falls back to HairStyleList definition if individual category sync was delayed.
     * 4. Supports hair highlights/overlays and legacy hair texture fallbacks.
     */
    public static class McaHairLayer extends HairLayer<VillagerEntityMCA, VillagerEntityModelMCA<VillagerEntityMCA>> {

        public McaHairLayer(
                RenderLayerParent<VillagerEntityMCA, VillagerEntityModelMCA<VillagerEntityMCA>> parent,
                VillagerEntityModelMCA<VillagerEntityMCA> model
        ) {
            super(parent, model);
        }

        @Override
        public void renderFinal(
                PoseStack poseStack,
                MultiBufferSource buffer,
                int packedLight,
                VillagerEntityMCA entity,
                float partialTicks,
                boolean isVisible,
                boolean isGlowing
        ) {
            int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
            int hairColor = this.getColor(entity, partialTicks);
            boolean renderedAny = false;

            String styleId = entity.getHairStyleId();
            HairStyle hairStyle = null;
            if (styleId != null && !styleId.isBlank()) {
                try {
                    hairStyle = HairStyleList.getInstance().get(styleId);
                } catch (Exception ignored) {
                }
            }

            for (LayeredHair.Category category : LayeredHair.Category.RENDER_ORDER) {
                String layerStr = entity.getLayeredHair(category);
                if ((layerStr == null || layerStr.isBlank()) && hairStyle != null) {
                    layerStr = hairStyle.layer(category);
                }
                if (layerStr != null && !layerStr.isBlank()) {
                    ResourceLocation tex = resolveHairResource(layerStr);
                    if (tex != null && this.canUse(tex)) {
                        renderedAny = true;
                        this.renderModel(poseStack, buffer, packedLight, this.model, hairColor, tex, overlay, isVisible, isGlowing);
                    }
                    ResourceLocation overlayTex = resolveHairOverlayResource(layerStr);
                    if (overlayTex != null && this.canUse(overlayTex)) {
                        this.renderModel(poseStack, buffer, packedLight, this.model, 0xFFFFFFFF, overlayTex, overlay, isVisible, isGlowing);
                    }
                }
            }

            if (!renderedAny) {
                ResourceLocation legacyHair = this.getSkin(entity);
                if (legacyHair != null && this.canUse(legacyHair)) {
                    this.renderModel(poseStack, buffer, packedLight, this.model, hairColor, legacyHair, overlay, isVisible, isGlowing);
                }
            }
        }

        private static ResourceLocation resolveHairResource(String path) {
            if (path == null || path.isBlank() || path.equals("none")) {
                return null;
            }
            try {
                if (path.contains(":")) {
                    return ResourceLocation.parse(path);
                }
                if (path.startsWith("/")) {
                    path = path.substring(1);
                }
                if (!path.startsWith("skins/")) {
                    path = "skins/" + path;
                }
                return ResourceLocation.fromNamespaceAndPath("mca", path);
            } catch (Exception e) {
                return null;
            }
        }

        private static ResourceLocation resolveHairOverlayResource(String path) {
            if (path == null || path.isBlank() || path.equals("none")) {
                return null;
            }
            try {
                if (path.startsWith("/")) {
                    path = path.substring(1);
                }
                if (!path.startsWith("skins/")) {
                    path = "skins/" + path;
                }
                if (path.endsWith(".png")) {
                    String overlayPath = path.substring(0, path.length() - 4) + "_overlay.png";
                    return ResourceLocation.fromNamespaceAndPath("mca", overlayPath);
                }
            } catch (Exception ignored) {
            }
            return null;
        }
    }
}
