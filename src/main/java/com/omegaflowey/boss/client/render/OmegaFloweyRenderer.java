package com.omegaflowey.boss.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.boss.TvExpression;
import com.omegaflowey.boss.entity.OmegaFloweyEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * High-poly GeckoLib 4 renderer for Omega Flowey:
 * - Captures animated bone matrices during renderForBone() WITHOUT calling bufferSource.getBuffer() mid-pass
 *   (preventing Minecraft's shared BufferBuilder from getting hijacked to the TV/white texture!).
 * - Renders the dynamic CRT TV expression, 3D Hyper Laser, and 3D Flamethrower cleanly inside render()
 *   after actuallyRender() finishes all 29 body bones!
 */
public class OmegaFloweyRenderer extends GeoEntityRenderer<OmegaFloweyEntity> {
    private static final ResourceLocation WHITE_TEX =
            new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/tv/white_out.png");

    public OmegaFloweyRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new OmegaFloweyModel());
        this.shadowRadius = 4.5f;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.addRenderLayer(new DeferredBoneEffectsLayer(this));
    }

    @Override
    protected float getDeathMaxRotation(OmegaFloweyEntity animatable) {
        return 0.0f;
    }

    /**
     * Draws a full [0..1] texture directly over a GeoBone's NORTH (front) face using a captured
     * bone-space Matrix4f + Matrix3f — safe to call AFTER actuallyRender() finishes all bones!
     */
    public static void renderBoneNorthFaceWithCapturedMatrix(Matrix4f mat, Matrix3f normMat, GeoBone bone,
                                                             MultiBufferSource bufferSource,
                                                             RenderType renderType, int packedLight, float pushOutBlocks) {
        if (mat == null || normMat == null || bone == null || bone.getCubes().isEmpty()) return;
        GeoCube cube = bone.getCubes().get(0);
        GeoQuad northQuad = null;
        for (GeoQuad q : cube.quads()) {
            if (q != null && q.direction() == Direction.NORTH) {
                northQuad = q;
                break;
            }
        }
        if (northQuad == null) return;

        GeoVertex[] verts = northQuad.vertices();
        float minU = Float.MAX_VALUE, maxU = -Float.MAX_VALUE;
        float minV = Float.MAX_VALUE, maxV = -Float.MAX_VALUE;
        for (GeoVertex v : verts) {
            minU = Math.min(minU, v.texU());
            maxU = Math.max(maxU, v.texU());
            minV = Math.min(minV, v.texV());
            maxV = Math.max(maxV, v.texV());
        }
        float spanU = Math.max(1e-5f, maxU - minU);
        float spanV = Math.max(1e-5f, maxV - minV);

        Vector3f n = northQuad.normal();
        Vector3f worldN = new Vector3f(n.x(), n.y(), n.z()).mul(normMat);

        VertexConsumer vc = bufferSource.getBuffer(renderType);
        for (GeoVertex v : verts) {
            float nu = (v.texU() - minU) / spanU;
            float nv = (v.texV() - minV) / spanV;
            float vx = v.position().x() + n.x() * pushOutBlocks;
            float vy = v.position().y() + n.y() * pushOutBlocks;
            float vz = v.position().z() + n.z() * pushOutBlocks;
            vc.vertex(mat, vx, vy, vz)
                    .color(255, 255, 255, 255)
                    .uv(nu, nv)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(packedLight)
                    .normal(worldN.x(), worldN.y(), worldN.z())
                    .endVertex();
        }
    }

    private static class DeferredBoneEffectsLayer extends GeoRenderLayer<OmegaFloweyEntity> {
        private Matrix4f tvPoseMat = null;
        private Matrix3f tvNormMat = null;
        private GeoBone tvBone = null;
        private Matrix4f jawPoseMat = null;

        public DeferredBoneEffectsLayer(OmegaFloweyRenderer renderer) {
            super(renderer);
        }

        @Override
        public void preRender(PoseStack poseStack, OmegaFloweyEntity animatable, BakedGeoModel bakedModel,
                              RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                              float partialTick, int packedLight, int packedOverlay) {
            tvPoseMat = null;
            tvNormMat = null;
            tvBone = null;
            jawPoseMat = null;
        }

        @Override
        public void renderForBone(PoseStack poseStack, OmegaFloweyEntity animatable, GeoBone bone,
                                  RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                                  float partialTick, int packedLight, int packedOverlay) {
            // ONLY capture matrices here — NEVER touch bufferSource.getBuffer() mid-bone traversal!
            String name = bone.getName();
            if ("tv_screen".equals(name)) {
                tvPoseMat = new Matrix4f(poseStack.last().pose());
                tvNormMat = new Matrix3f(poseStack.last().normal());
                tvBone = bone;
            } else if ("center_jaw_face".equals(name)) {
                jawPoseMat = new Matrix4f(poseStack.last().pose());
            }
        }

        @Override
        public void render(PoseStack poseStack, OmegaFloweyEntity animatable, BakedGeoModel bakedModel,
                           RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                           float partialTick, int packedLight, int packedOverlay) {
            // Now all 29 main-body bones have finished rendering cleanly with omega_flowey.png!
            if (tvPoseMat != null && tvBone != null) {
                TvExpression expr = animatable.getTvExpression();
                ResourceLocation tex = new ResourceLocation(OmegaFloweyMod.MOD_ID,
                        "textures/entity/tv/" + expr.getTextureKey() + ".png");
                renderBoneNorthFaceWithCapturedMatrix(tvPoseMat, tvNormMat, tvBone, bufferSource,
                        RenderType.entityCutoutNoCull(tex), 0xF000F0, 0.014f);
            }

            if (jawPoseMat != null) {
                float time = animatable.tickCount + partialTick;
                float pitchRad = animatable.getBeamPitchRad();
                if (animatable.isLaserActive()) {
                    // Colossal 3-layer rainbow/cyan/white plasma Hyper Laser pitched straight into the target!
                    int rainbow = java.awt.Color.HSBtoRGB(((time * 14.0f) % 360.0f) / 360.0f, 0.78f, 1.0f);
                    int rr = (rainbow >> 16) & 0xFF;
                    int rg = (rainbow >> 8) & 0xFF;
                    int rb = rainbow & 0xFF;
                    float pulse = 1.0f + 0.12f * (float) Math.sin(time * 1.4f);
                    Matrix4f aimMat = new Matrix4f(jawPoseMat).translate(0.0f, 6.5f, -0.9f).rotateX(pitchRad);
                    render3DBeamWithMatrix(aimMat, bufferSource, 4.3f * pulse, 40.0f,
                            rr, rg, rb, 135, 95, 235, 255, 200);
                    render3DBeamWithMatrix(aimMat, bufferSource, 2.3f * pulse, 40.0f,
                            165, 250, 255, 220, 255, 255, 255, 252);
                    renderLaserShockRings(aimMat, bufferSource, time, rr, rg, rb);
                } else if (animatable.isFlameActive()) {
                    // Twin roaring scissor-sweeping 3D flamethrower streams pitched straight down into the target!
                    float pulse = 1.45f + (float) Math.sin(time * 1.05f) * 0.30f;
                    float sweep = animatable.getFlameSweepRad();
                    Matrix4f leftCone = new Matrix4f(jawPoseMat).translate(0.0f, 6.5f, -0.9f).rotateY(sweep).rotateX(pitchRad);
                    Matrix4f rightCone = new Matrix4f(jawPoseMat).translate(0.0f, 6.5f, -0.9f).rotateY(-sweep).rotateX(pitchRad);
                    VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
                    emitCrossedBeam(vc, leftCone, pulse, 28.0f, 255, 80, 10, 175);
                    emitCrossedBeam(vc, leftCone, pulse * 0.50f, 27.0f, 255, 235, 90, 235);
                    emitCrossedBeam(vc, rightCone, pulse, 28.0f, 255, 80, 10, 175);
                    emitCrossedBeam(vc, rightCone, pulse * 0.50f, 27.0f, 255, 235, 90, 235);
                }
            }
        }

        private void renderLaserShockRings(Matrix4f aimMat, MultiBufferSource bufferSource,
                                           float time, int r, int g, int b) {
            VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(
                    new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/proj/shockwave_ring.png")));
            for (int i = 0; i < 6; i++) {
                float dist = ((time * 2.4f + i * 6.5f) % 38.0f) + 1.5f;
                float ringRad = 3.2f + (dist / 38.0f) * 3.6f;
                int alpha = Math.max(40, (int) (235.0f * (1.0f - dist / 40.0f)));
                Matrix4f m = new Matrix4f(aimMat).translate(0.0f, 0.0f, -dist);
                quad(vc, m, -ringRad, -ringRad, 0, ringRad, -ringRad, 0, ringRad, ringRad, 0, -ringRad, ringRad, 0, r, g, b, alpha);
                quad(vc, m, -ringRad, ringRad, 0, ringRad, ringRad, 0, ringRad, -ringRad, 0, -ringRad, -ringRad, 0, r, g, b, alpha);
            }
        }

        private void render3DBeamWithMatrix(Matrix4f aimMat, MultiBufferSource bufferSource,
                                            float radius, float length,
                                            int or, int og, int ob, int oa,
                                            int ir, int ig, int ib, int ia) {
            VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
            emitCrossedBeam(vc, aimMat, radius, length, or, og, ob, oa);
            emitCrossedBeam(vc, aimMat, radius * 0.48f, length, ir, ig, ib, ia);
        }

        private void emitCrossedBeam(VertexConsumer vc, Matrix4f m, float r, float len, int cr, int cg, int cb, int ca) {
            quad(vc, m, -r, 0, 0,  r, 0, 0,  r, 0, -len,  -r, 0, -len, cr, cg, cb, ca);
            quad(vc, m, -r, 0, -len,  r, 0, -len,  r, 0, 0,  -r, 0, 0, cr, cg, cb, ca);
            quad(vc, m, 0, -r, 0,  0, r, 0,  0, r, -len,  0, -r, -len, cr, cg, cb, ca);
            quad(vc, m, 0, -r, -len,  0, r, -len,  0, r, 0,  0, -r, 0, cr, cg, cb, ca);
        }

        private void quad(VertexConsumer vc, Matrix4f m,
                          float x0, float y0, float z0, float x1, float y1, float z1,
                          float x2, float y2, float z2, float x3, float y3, float z3,
                          int r, int g, int b, int a) {
            vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
            vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
            vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
            vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        }
    }
}
