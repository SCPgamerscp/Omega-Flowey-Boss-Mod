package com.omegaflowey.boss.registry;

import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.block.FloweyPotBlock;
import com.omegaflowey.boss.block.FloweyPotBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, OmegaFloweyMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, OmegaFloweyMod.MOD_ID);

    public static final RegistryObject<Block> FLOWEY_POT = BLOCKS.register("flowey_pot",
            () -> new FloweyPotBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(1.0f, 4.0f)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion()));

    public static final RegistryObject<BlockEntityType<FloweyPotBlockEntity>> FLOWEY_POT_BE =
            BLOCK_ENTITIES.register("flowey_pot",
                    () -> BlockEntityType.Builder.of(FloweyPotBlockEntity::new, FLOWEY_POT.get()).build(null));
}
