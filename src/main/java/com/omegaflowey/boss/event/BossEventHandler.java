package com.omegaflowey.boss.event;

import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.config.ModConfig;
import com.omegaflowey.boss.entity.OmegaFloweyEntity;
import com.omegaflowey.boss.network.ModPackets;
import com.omegaflowey.boss.network.S2CFakeGameOverPacket;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = OmegaFloweyMod.MOD_ID)
public class BossEventHandler {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isCreative() || player.isSpectator()) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (!ModConfig.ENABLE_FAKE_GAME_OVER.get()) return;

        AABB box = player.getBoundingBox().inflate(72.0);
        List<OmegaFloweyEntity> bosses = player.serverLevel().getEntitiesOfClass(OmegaFloweyEntity.class, box);
        if (!bosses.isEmpty()) {
            // Safe fake Game Over -> laugh -> auto-retry without losing items!
            event.setCanceled(true);
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            player.getFoodData().setFoodLevel(20);
            player.clearFire();
            player.serverLevel().playSound(null, player.blockPosition(), ModSounds.LAUGH.get(), SoundSource.HOSTILE, 2.0f, 0.9f);
            ModPackets.sendToPlayer(player, new S2CFakeGameOverPacket(true));
        }
    }
}
