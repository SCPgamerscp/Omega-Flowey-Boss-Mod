package com.omegaflowey.boss.registry;

import com.omegaflowey.boss.OmegaFloweyMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, OmegaFloweyMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = CREATIVE_TABS.register("main_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.omega_flowey_boss"))
                    .icon(() -> new ItemStack(ModItems.OMEGA_SEED.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.WILD_FLOWEY_SPAWN_EGG.get());
                        output.accept(ModItems.OMEGA_FLOWEY_SPAWN_EGG.get());
                        output.accept(ModItems.DETERMINATION_KNIFE.get());
                        output.accept(ModItems.JUSTICE_REVOLVER.get());
                        output.accept(ModItems.OMEGA_SEED.get());
                        output.accept(ModItems.SAVE_STAR.get());
                        output.accept(ModItems.SOUL_BANDAGE.get());
                        output.accept(ModItems.KINDNESS_DISH.get());
                        output.accept(ModItems.HOPE_CLOVER.get());
                        output.accept(ModItems.BUTTERSCOTCH_PIE.get());
                        output.accept(ModItems.SOUL_HELMET.get());
                        output.accept(ModItems.SOUL_CHESTPLATE.get());
                        output.accept(ModItems.SOUL_LEGGINGS.get());
                        output.accept(ModItems.SOUL_BOOTS.get());
                        output.accept(ModItems.FLOWEY_POT_ITEM.get());
                    })
                    .build());
}
