package com.omegaflowey.boss.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.entity.WildFloweyEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * GeckoLib 4 renderer for Wild Flowey using deferred bone-matrix capture (zero mid-pass buffer switching).
 */
public class WildFloweyRenderer extends GeoEntityRenderer<WildFloweyEntity> {
    public WildFloweyRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GeoModel<>() {
            @Override public ResourceLocation getModelResource(WildFloweyEntity a) {
                return new ResourceLocation(OmegaFloweyMod.MOD_ID, "geo/wild_flowey.geo.json");
            }
            @Override public ResourceLocation getTextureResource(WildFloweyEntity a) {
                return new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/wild_flowey.png");
            }
            @Override public ResourceLocation getAnimationResource(WildFloweyEntity a) {
                return new ResourceLocation(OmegaFloweyMod.MOD_ID, "animations/wild_flowey.animation.json");
            }
        });
        this.shadowRadius = 0.5f;
        this.addRenderLayer(new DeferredWildFaceLayer(this));
    }

    @Override
    protected float getDeathMaxRotation(WildFloweyEntity animatable) {
        return 0.0f;
    }

    private static class DeferredWildFaceLayer extends GeoRenderLayer<WildFloweyEntity> {
        private Matrix4f faceMat = null;
        private Matrix3f faceNorm = null;
        private GeoBone faceBone = null;

        public DeferredWildFaceLayer(WildFloweyRenderer renderer) {
            super(renderer);
        }

        @Override
        public void preRender(PoseStack ps, WildFloweyEntity anim, BakedGeoModel model, RenderType rt,
                              MultiBufferSource buf, VertexConsumer vc0, float pt, int light, int overlay) {
            faceMat = null;
            faceNorm = null;
            faceBone = null;
        }

        @Override
        public void renderForBone(PoseStack ps, WildFloweyEntity anim, GeoBone bone, RenderType rt,
                                  MultiBufferSource buf, VertexConsumer vc0, float pt, int light, int overlay) {
            if ("wild_face".equals(bone.getName())) {
                faceMat = new Matrix4f(ps.last().pose());
                faceNorm = new Matrix3f(ps.last().normal());
                faceBone = bone;
            }
        }

        @Override
        public void render(PoseStack ps, WildFloweyEntity anim, BakedGeoModel model, RenderType rt,
                           MultiBufferSource buf, VertexConsumer vc0, float pt, int light, int overlay) {
            if (faceMat != null && faceBone != null) {
                String key = anim.getFace().name().toLowerCase();
                ResourceLocation face = new ResourceLocation(OmegaFloweyMod.MOD_ID,
                        "textures/entity/wild_face/" + key + ".png");
                OmegaFloweyRenderer.renderBoneNorthFaceWithCapturedMatrix(faceMat, faceNorm, faceBone, buf,
                        RenderType.entityCutoutNoCull(face), light, 0.006f);
            }
        }
    }
}
