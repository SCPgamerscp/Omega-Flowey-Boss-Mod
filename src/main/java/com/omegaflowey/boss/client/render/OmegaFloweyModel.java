package com.omegaflowey.boss.client.render;

import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.entity.OmegaFloweyEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class OmegaFloweyModel extends GeoModel<OmegaFloweyEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(OmegaFloweyMod.MOD_ID, "geo/omega_flowey.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(OmegaFloweyMod.MOD_ID, "textures/entity/omega_flowey.png");
    private static final ResourceLocation ANIMATION =
            new ResourceLocation(OmegaFloweyMod.MOD_ID, "animations/omega_flowey.animation.json");

    @Override
    public ResourceLocation getModelResource(OmegaFloweyEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(OmegaFloweyEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(OmegaFloweyEntity animatable) {
        return ANIMATION;
    }
}
