package com.omegaflowey.boss.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.entity.ActButtonEntity;
import com.omegaflowey.boss.entity.OrbitingSoulEntity;
import com.omegaflowey.boss.entity.projectile.ChomperVineEntity;
import com.omegaflowey.boss.entity.projectile.FloweyNukeEntity;
import com.omegaflowey.boss.entity.projectile.OmegaProjectileEntity;
import com.omegaflowey.boss.entity.projectile.VineSpikeEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Spectacle-upgraded renderers for all Omega Flowey sub-entities:
 * - Double-layer radial glow bloom aura behind every bullet, soul prop, ACT button, and orbiting Soul
 * - Towering 16-block 3-layer incandescent 3D Fire Pillars with rising fire rings
 * - Expanding 3D Shockwave Rings for Nukes, Hyper Laser, Vine Slams, and ACT bursts
 * - Huge overhead Giant Frying Pans with dynamic fire-pouring tilt & molten gold-orange blaze halo
 * - Thick dual-core red laser vine telegraphs -> massive 3-layer thorny 3D vines
 */
public class SubEntityRenderers {
    private static final ResourceLocation WHITE_TEX =
            new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/tv/white_out.png");
    private static final ResourceLocation VINE_SEG_TEX =
            new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/proj/vine_segment.png");
    private static final ResourceLocation GLOW_HALO_TEX =
            new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/proj/glow_halo.png");
    private static final ResourceLocation SHOCKWAVE_TEX =
            new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/proj/shockwave_ring.png");

    private static void drawBillboardAlpha(PoseStack ps, MultiBufferSource buf, ResourceLocation tex,
                                           float width, float height, int rgb, int alpha,
                                           float rollDeg, double yOffset, float zBias) {
        if (alpha <= 2) return;
        ps.pushPose();
        ps.translate(0, yOffset, 0);
        ps.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        ps.mulPose(Axis.YP.rotationDegrees(180.0f));
        if (Math.abs(zBias) > 1e-4f) {
            // After cameraOrientation() + YP(180), +Z faces the camera, so -zBias places the halo cleanly behind the sprite
            ps.translate(0, 0, -zBias);
        }
        if (Math.abs(rollDeg) > 0.01f) {
            ps.mulPose(Axis.ZP.rotationDegrees(rollDeg));
        }
        int cr = (rgb >> 16) & 0xFF;
        int cg = (rgb >> 8) & 0xFF;
        int cb = rgb & 0xFF;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(tex));
        Matrix4f m = ps.last().pose();
        vc.vertex(m, -width, -height, 0).color(cr, cg, cb, alpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 0, 1).endVertex();
        vc.vertex(m, width, -height, 0).color(cr, cg, cb, alpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 0, 1).endVertex();
        vc.vertex(m, width, height, 0).color(cr, cg, cb, alpha).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 0, 1).endVertex();
        vc.vertex(m, -width, height, 0).color(cr, cg, cb, alpha).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 0, 1).endVertex();
        ps.popPose();
    }

    private static void drawBillboard(PoseStack ps, MultiBufferSource buf, ResourceLocation tex,
                                      float width, float height, int rgb, float rollDeg, double yOffset) {
        drawBillboardAlpha(ps, buf, tex, width, height, rgb, 255, rollDeg, yOffset, 0.0f);
    }

    private static void drawHorizontalQuad(PoseStack ps, MultiBufferSource buf, ResourceLocation tex,
                                           float radius, double yOffset, int rgb, int alpha) {
        if (alpha <= 2) return;
        int cr = (rgb >> 16) & 0xFF;
        int cg = (rgb >> 8) & 0xFF;
        int cb = rgb & 0xFF;
        ps.pushPose();
        ps.translate(0, yOffset, 0);
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(tex));
        Matrix4f m = ps.last().pose();
        // Top face
        vc.vertex(m, -radius, 0, -radius).color(cr, cg, cb, alpha).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, radius, 0, -radius).color(cr, cg, cb, alpha).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, radius, 0, radius).color(cr, cg, cb, alpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, -radius, 0, radius).color(cr, cg, cb, alpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        // Bottom face (visible from underneath!)
        vc.vertex(m, -radius, 0, radius).color(cr, cg, cb, alpha).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, -1, 0).endVertex();
        vc.vertex(m, radius, 0, radius).color(cr, cg, cb, alpha).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, -1, 0).endVertex();
        vc.vertex(m, radius, 0, -radius).color(cr, cg, cb, alpha).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, -1, 0).endVertex();
        vc.vertex(m, -radius, 0, -radius).color(cr, cg, cb, alpha).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, -1, 0).endVertex();
        ps.popPose();
    }

    private static void draw3DBeamSegment(PoseStack ps, MultiBufferSource buf, Vec3 start, Vec3 end,
                                          float radius, int r, int g, int b, int a) {
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 1e-4) return;
        Vec3 dir = diff.scale(1.0 / len);
        Vec3 up = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side1 = dir.cross(up).normalize().scale(radius);
        Vec3 side2 = dir.cross(side1).normalize().scale(radius);

        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(WHITE_TEX));
        Matrix4f m = ps.last().pose();
        emitBeamQuad(vc, m, start, end, side1, r, g, b, a);
        emitBeamQuad(vc, m, start, end, side2, r, g, b, a);
    }

    private static void emitBeamQuad(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 s, int cr, int cg, int cb, int ca) {
        Vec3 p0 = a.subtract(s), p1 = a.add(s), p2 = b.add(s), p3 = b.subtract(s);
        vc.vertex(m, (float) p0.x, (float) p0.y, (float) p0.z).color(cr, cg, cb, ca).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, (float) p1.x, (float) p1.y, (float) p1.z).color(cr, cg, cb, ca).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, (float) p2.x, (float) p2.y, (float) p2.z).color(cr, cg, cb, ca).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, (float) p3.x, (float) p3.y, (float) p3.z).color(cr, cg, cb, ca).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, (float) p3.x, (float) p3.y, (float) p3.z).color(cr, cg, cb, ca).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, (float) p2.x, (float) p2.y, (float) p2.z).color(cr, cg, cb, ca).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, (float) p1.x, (float) p1.y, (float) p1.z).color(cr, cg, cb, ca).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, (float) p0.x, (float) p0.y, (float) p0.z).color(cr, cg, cb, ca).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
    }

    public static class NukeRenderer extends GeoEntityRenderer<FloweyNukeEntity> {
        public NukeRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new GeoModel<>() {
                @Override public ResourceLocation getModelResource(FloweyNukeEntity a) {
                    return new ResourceLocation(OmegaFloweyMod.MOD_ID, "geo/flowey_nuke.geo.json");
                }
                @Override public ResourceLocation getTextureResource(FloweyNukeEntity a) {
                    return new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/flowey_nuke.png");
                }
                @Override public ResourceLocation getAnimationResource(FloweyNukeEntity a) {
                    return new ResourceLocation(OmegaFloweyMod.MOD_ID, "animations/flowey_nuke.animation.json");
                }
            });
        }
    }

    public static class ChomperRenderer extends GeoEntityRenderer<ChomperVineEntity> {
        public ChomperRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new GeoModel<>() {
                @Override public ResourceLocation getModelResource(ChomperVineEntity a) {
                    return new ResourceLocation(OmegaFloweyMod.MOD_ID, "geo/chomper_head.geo.json");
                }
                @Override public ResourceLocation getTextureResource(ChomperVineEntity a) {
                    return new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/chomper_head.png");
                }
                @Override public ResourceLocation getAnimationResource(ChomperVineEntity a) {
                    return new ResourceLocation(OmegaFloweyMod.MOD_ID, "animations/chomper_head.animation.json");
                }
            });
        }

        @Override
        public void render(ChomperVineEntity entity, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            super.render(entity, yaw, pt, ps, buf, light);
            int anchorId = entity.getAnchorEntityId();
            if (anchorId < 0) return;
            Entity anchor = entity.level().getEntity(anchorId);
            if (anchor == null) return;

            Vec3 headPos = entity.getPosition(pt).add(0, 0.75, 0);
            Vec3 shoulder = anchor.getPosition(pt).add(entity.getShoulderSide() * 4.0, 5.5, 0);
            Vec3 relEnd = shoulder.subtract(headPos);
            int segments = 12;
            for (int i = 1; i < segments; i++) {
                float t = i / (float) segments;
                double arcY = Math.sin(t * Math.PI) * 1.6;
                double px = relEnd.x * t;
                double py = relEnd.y * t + arcY + 0.75;
                double pz = relEnd.z * t;
                ps.pushPose();
                ps.translate(px, py, pz);
                drawBillboard(ps, buf, VINE_SEG_TEX, 0.65f, 0.65f, 0xFFFFFF, (entity.tickCount + i * 18) * 7f, 0);
                ps.popPose();
            }
        }
    }

    public static class ActButtonRenderer extends EntityRenderer<ActButtonEntity> {
        private static final ResourceLocation TEX = new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/proj/act_button.png");
        public ActButtonRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
        @Override public void render(ActButtonEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            float pulse = 1.0f + 0.14f * (float) Math.sin((e.tickCount + pt) * 0.25f);
            drawBillboardAlpha(ps, buf, GLOW_HALO_TEX, 2.7f * pulse, 1.8f * pulse, 0xFFBB22, 165, 0f, 0.65, 0.04f);
            drawBillboard(ps, buf, TEX, 1.55f * pulse, 0.78f * pulse, 0xFFFFFF, (float) Math.sin((e.tickCount + pt) * 0.14) * 8f, 0.65);
        }
        @Override public ResourceLocation getTextureLocation(ActButtonEntity e) { return TEX; }
    }

    public static class OrbitingSoulRenderer extends EntityRenderer<OrbitingSoulEntity> {
        private static final ResourceLocation TEX = new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/proj/soul_heart.png");
        public OrbitingSoulRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
        @Override public void render(OrbitingSoulEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            int rgb = e.getSoulType().getRgb();
            drawBillboardAlpha(ps, buf, GLOW_HALO_TEX, 1.15f, 1.15f, rgb, 155, 0f, 0.45, 0.03f);
            drawBillboard(ps, buf, TEX, 0.56f, 0.56f, rgb, 0f, 0.45);
        }
        @Override public ResourceLocation getTextureLocation(OrbitingSoulEntity e) { return TEX; }
    }

    public static class VineSpikeRenderer extends EntityRenderer<VineSpikeEntity> {
        public VineSpikeRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
        @Override
        public void render(VineSpikeEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            Vec3 dir = e.getThrustDirection();
            float len = e.getBeamLength();
            Vec3 end = dir.scale(len);
            if (!e.isThrusting()) {
                boolean flash = (e.tickCount % 3) < 2;
                draw3DBeamSegment(ps, buf, Vec3.ZERO, end, flash ? 0.24f : 0.14f, 255, flash ? 40 : 15, 25, 225);
                draw3DBeamSegment(ps, buf, Vec3.ZERO, end, flash ? 0.09f : 0.05f, 255, 240, 240, 250);
            } else {
                // Massive 3-layer thorny 3D green vine beam + oversized thorns!
                draw3DBeamSegment(ps, buf, Vec3.ZERO, end, 0.86f, 40, 110, 22, 235);
                draw3DBeamSegment(ps, buf, Vec3.ZERO, end, 0.50f, 92, 185, 42, 255);
                draw3DBeamSegment(ps, buf, Vec3.ZERO, end, 0.20f, 188, 255, 118, 255);
                for (int i = 0; i < (int) len; i += 2) {
                    Vec3 p = dir.scale(i);
                    ps.pushPose();
                    ps.translate(p.x, p.y, p.z);
                    drawBillboard(ps, buf, VINE_SEG_TEX, 0.96f, 0.96f, 0xFFFFFF, i * 35f, 0);
                    ps.popPose();
                }
            }
        }
        @Override public ResourceLocation getTextureLocation(VineSpikeEntity e) { return VINE_SEG_TEX; }
    }

    public static class ProjectileRenderer extends EntityRenderer<OmegaProjectileEntity> {
        public ProjectileRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

        @Override
        public void render(OmegaProjectileEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            OmegaProjectileEntity.Kind kind = e.getKind();
            float s = e.getRenderScale();
            float roll = e.getRollDeg() + e.getSpinSpeed() * (e.tickCount + pt);

            if (kind == OmegaProjectileEntity.Kind.FIRE_PILLAR_PROP) {
                // Colossal 16-block 3-layer roaring fiery column + rising energy rings!
                float flicker = 0.92f + 0.14f * (float) Math.sin((e.tickCount + pt) * 0.8f);
                draw3DBeamSegment(ps, buf, Vec3.ZERO, new Vec3(0, 16.0, 0), s * 0.82f * flicker, 255, 78, 12, 185);
                draw3DBeamSegment(ps, buf, Vec3.ZERO, new Vec3(0, 15.6, 0), s * 0.50f * flicker, 255, 168, 32, 225);
                draw3DBeamSegment(ps, buf, Vec3.ZERO, new Vec3(0, 15.0, 0), s * 0.24f * flicker, 255, 250, 190, 250);
                for (int r = 0; r < 3; r++) {
                    double ry = ((e.tickCount + pt + r * 7.0) * 0.9) % 15.0;
                    drawHorizontalQuad(ps, buf, SHOCKWAVE_TEX, s * (1.25f + (float) (ry * 0.04)), ry, 0xFFAA33, 185);
                }
                return;
            }

            if (kind == OmegaProjectileEntity.Kind.SHOCKWAVE_RING_PROP) {
                float lifeRatio = 1.0f - Math.min(1.0f, (e.tickCount + pt) / (float) e.getMaxLifeSynced());
                int alpha = Math.max(0, Math.min(255, (int) (245.0f * lifeRatio)));
                drawHorizontalQuad(ps, buf, SHOCKWAVE_TEX, s, 0.15, e.getTintRgb(), alpha);
                drawBillboardAlpha(ps, buf, SHOCKWAVE_TEX, s * 0.72f, s * 0.72f, e.getTintRgb(), (int) (alpha * 0.55f), 0f, 0.25, 0.0f);
                return;
            }

            if (kind == OmegaProjectileEntity.Kind.RED_CIRCLE_PROP) {
                drawHorizontalQuad(ps, buf, getTextureLocation(e), s, 0.18, 0xFF2222, 235);
                drawHorizontalQuad(ps, buf, SHOCKWAVE_TEX, s * 1.12f, 0.20, 0xFF5533, 145);
                return;
            }

            if (kind == OmegaProjectileEntity.Kind.SOUL_PAN_PROP) {
                // Giant Overhead Tracking Frying Pan + molten orange blaze halo underneath when pouring fire!
                int flash = e.getActionFlashTicks();
                float w = s * 1.85f;
                float h = s * 0.95f;
                int auraAlpha = flash > 0 ? 225 : 130;
                float auraScale = flash > 0 ? 1.45f : 1.15f;
                int auraColor = flash > 0 ? 0xFFEE55 : 0xFF7711;
                drawBillboardAlpha(ps, buf, GLOW_HALO_TEX, w * auraScale, h * auraScale * 1.35f, auraColor, auraAlpha, 0f, 0.0, 0.06f);
                drawBillboard(ps, buf, getTextureLocation(e), w, h, flash > 0 ? 0xFFF2AA : 0xFFFFFF, roll, 0.35);
                return;
            }

            float w = s;
            float h = s;
            if (kind == OmegaProjectileEntity.Kind.SOUL_WORD_BAD || kind == OmegaProjectileEntity.Kind.HEAL_WORD_HOPE) {
                w = s * 1.55f;
                h = s * 0.64f;
            } else if (kind == OmegaProjectileEntity.Kind.SOUL_NOTEBOOK_PROP) {
                w = s * 1.15f;
                h = s * 1.35f;
            }

            // Crisp Undertale-style projectile sprite without blurry glow halo orb
            drawBillboard(ps, buf, getTextureLocation(e), w, h, e.getTintRgb(), roll, e.getBbHeight() * 0.5);
        }

        @Override
        public ResourceLocation getTextureLocation(OmegaProjectileEntity e) {
            String key = switch (e.getKind()) {
                case PELLET -> "pellet";
                case SHURIKEN, PLAYER_SHURIKEN -> "shuriken";
                case FLY_SWARM -> "fly";
                case DAISY_PETAL -> "daisy_petal";
                case FINGER_PROP -> "finger_gun";
                case RED_CIRCLE_PROP -> "red_circle";
                case FIRE_PILLAR_PROP -> "pellet";
                case SHOCKWAVE_RING_PROP -> "shockwave_ring";
                case SOUL_KNIFE -> "knife";
                case SOUL_GLOVE -> "glove";
                case SOUL_SHOE -> "shoe";
                case SOUL_STAR_PROP -> "soul_star";
                case SOUL_NOTEBOOK_PROP -> "soul_notebook";
                case SOUL_WORD_BAD -> "word_bad";
                case SOUL_PAN_PROP -> "pan";
                case SOUL_FIRE_DROP -> "soul_fire_drop";
                case SOUL_REVOLVER_PROP -> "soul_revolver_big";
                case SOUL_RETICLE_PROP -> "reticle";
                case SOUL_REVOLVER_BULLET, PLAYER_REVOLVER_SHOT -> "bullet";
                case HEAL_BANDAGE -> "heal_bandage";
                case HEAL_THUMBSUP -> "heal_thumbsup";
                case HEAL_NOTE -> "heal_note";
                case HEAL_WORD_HOPE -> "word_good";
                case HEAL_DONUT -> "heal_donut";
                case HEAL_CLOVER -> "heal_clover";
                case HEAL_ORB -> "heal_orb";
            };
            return new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/proj/" + key + ".png");
        }
    }
}
