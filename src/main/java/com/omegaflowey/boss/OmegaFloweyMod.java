package com.omegaflowey.boss;

import com.mojang.logging.LogUtils;
import com.omegaflowey.boss.config.ModConfig;
import com.omegaflowey.boss.network.ModPackets;
import com.omegaflowey.boss.registry.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import software.bernie.geckolib.GeckoLib;

import java.lang.reflect.Field;

@Mod(OmegaFloweyMod.MOD_ID)
public class OmegaFloweyMod {
    public static final String MOD_ID = "omega_flowey_boss";
    public static final Logger LOGGER = LogUtils.getLogger();

    public OmegaFloweyMod() {
        GeckoLib.initialize();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModSounds.SOUND_EVENTS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.BLOCK_ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModCreativeTabs.CREATIVE_TABS.register(modBus);

        modBus.addListener(this::commonSetup);
        modBus.addListener(ModEntities::registerAttributes);

        ModLoadingContext.get().registerConfig(Type.COMMON, ModConfig.COMMON_SPEC);
        LOGGER.info("Omega Flowey Boss mod initialized (GeckoLib 4 ready).");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModPackets.register();
            unlockMaxHealthAttributeCap();
        });
    }

    /**
     * Safely lifts vanilla Minecraft's 1024.0 MAX_HEALTH clamp so Omega Flowey can genuinely have 9999 HP
     * (works in both Mojang-mapped dev environments and SRG-obfuscated production Forge).
     */
    public static void unlockMaxHealthAttributeCap() {
        if (!(Attributes.MAX_HEALTH instanceof RangedAttribute ranged)) {
            return;
        }
        if (ranged.getMaxValue() >= 100000.0) {
            return;
        }
        for (String fieldName : new String[]{"maxValue", "f_22308_"}) {
            try {
                Field f = RangedAttribute.class.getDeclaredField(fieldName);
                f.setAccessible(true);
                f.setDouble(ranged, 1_000_000.0);
                LOGGER.info("Raised Attributes.MAX_HEALTH cap to 1,000,000.0 via field {}", fieldName);
                return;
            } catch (NoSuchFieldException ignored) {
            } catch (Exception ex) {
                LOGGER.warn("Could not raise MAX_HEALTH via {}: {}", fieldName, ex.toString());
            }
        }
        // Fallback: locate the double field matching 1024.0
        for (Field f : RangedAttribute.class.getDeclaredFields()) {
            if (f.getType() == double.class) {
                try {
                    f.setAccessible(true);
                    if (Math.abs(f.getDouble(ranged) - 1024.0) < 0.01) {
                        f.setDouble(ranged, 1_000_000.0);
                        LOGGER.info("Raised Attributes.MAX_HEALTH cap to 1,000,000.0 via value scan ({})", f.getName());
                        return;
                    }
                } catch (Exception ignored) {
                }
            }
        }
    }
}
