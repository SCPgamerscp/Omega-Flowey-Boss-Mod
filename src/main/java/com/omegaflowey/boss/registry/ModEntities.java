package com.omegaflowey.boss.registry;

import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.entity.ActButtonEntity;
import com.omegaflowey.boss.entity.OmegaFloweyEntity;
import com.omegaflowey.boss.entity.OrbitingSoulEntity;
import com.omegaflowey.boss.entity.WildFloweyEntity;
import com.omegaflowey.boss.entity.projectile.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, OmegaFloweyMod.MOD_ID);

    public static final RegistryObject<EntityType<OmegaFloweyEntity>> OMEGA_FLOWEY =
            ENTITY_TYPES.register("omega_flowey", () ->
                    EntityType.Builder.of(OmegaFloweyEntity::new, MobCategory.MONSTER)
                            .sized(6.5f, 13.5f)
                            .clientTrackingRange(128)
                            .fireImmune()
                            .build(OmegaFloweyMod.MOD_ID + ":omega_flowey"));

    public static final RegistryObject<EntityType<WildFloweyEntity>> WILD_FLOWEY =
            ENTITY_TYPES.register("wild_flowey", () ->
                    EntityType.Builder.of(WildFloweyEntity::new, MobCategory.CREATURE)
                            .sized(0.9f, 1.5f)
                            .clientTrackingRange(64)
                            .build(OmegaFloweyMod.MOD_ID + ":wild_flowey"));

    public static final RegistryObject<EntityType<ActButtonEntity>> ACT_BUTTON =
            ENTITY_TYPES.register("act_button", () ->
                    EntityType.Builder.of(ActButtonEntity::new, MobCategory.MISC)
                            .sized(1.8f, 1.2f)
                            .clientTrackingRange(96)
                            .fireImmune()
                            .build(OmegaFloweyMod.MOD_ID + ":act_button"));

    public static final RegistryObject<EntityType<OrbitingSoulEntity>> ORBITING_SOUL =
            ENTITY_TYPES.register("orbiting_soul", () ->
                    EntityType.Builder.of(OrbitingSoulEntity::new, MobCategory.MISC)
                            .sized(0.9f, 0.9f)
                            .clientTrackingRange(96)
                            .fireImmune()
                            .build(OmegaFloweyMod.MOD_ID + ":orbiting_soul"));

    public static final RegistryObject<EntityType<FloweyNukeEntity>> FLOWEY_NUKE =
            ENTITY_TYPES.register("flowey_nuke", () ->
                    EntityType.Builder.of(FloweyNukeEntity::new, MobCategory.MISC)
                            .sized(1.4f, 2.2f)
                            .clientTrackingRange(96)
                            .fireImmune()
                            .build(OmegaFloweyMod.MOD_ID + ":flowey_nuke"));

    public static final RegistryObject<EntityType<ChomperVineEntity>> CHOMPER_VINE =
            ENTITY_TYPES.register("chomper_vine", () ->
                    EntityType.Builder.of(ChomperVineEntity::new, MobCategory.MONSTER)
                            .sized(1.5f, 1.5f)
                            .clientTrackingRange(96)
                            .fireImmune()
                            .build(OmegaFloweyMod.MOD_ID + ":chomper_vine"));

    public static final RegistryObject<EntityType<VineSpikeEntity>> VINE_SPIKE =
            ENTITY_TYPES.register("vine_spike", () ->
                    EntityType.Builder.of(VineSpikeEntity::new, MobCategory.MISC)
                            .sized(1.2f, 1.2f)
                            .clientTrackingRange(96)
                            .fireImmune()
                            .build(OmegaFloweyMod.MOD_ID + ":vine_spike"));

    public static final RegistryObject<EntityType<OmegaProjectileEntity>> OMEGA_PROJECTILE =
            ENTITY_TYPES.register("omega_projectile", () ->
                    EntityType.Builder.<OmegaProjectileEntity>of(OmegaProjectileEntity::new, MobCategory.MISC)
                            .sized(0.9f, 0.9f)
                            .clientTrackingRange(96)
                            .updateInterval(2)
                            .fireImmune()
                            .build(OmegaFloweyMod.MOD_ID + ":omega_projectile"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(OMEGA_FLOWEY.get(), OmegaFloweyEntity.createAttributes().build());
        event.put(WILD_FLOWEY.get(), WildFloweyEntity.createAttributes().build());
        event.put(ACT_BUTTON.get(), ActButtonEntity.createAttributes().build());
        event.put(CHOMPER_VINE.get(), ChomperVineEntity.createAttributes().build());
    }
}
