package com.omegaflowey.boss.item;

import com.omegaflowey.boss.entity.projectile.OmegaProjectileEntity;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class JusticeRevolverItem extends Item {
    public JusticeRevolverItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Vec3 look = player.getLookAngle();
            Vec3 pos = player.getEyePosition().add(look.scale(0.8));
            level.addFreshEntity(OmegaProjectileEntity.create(level, player,
                    OmegaProjectileEntity.Kind.PLAYER_REVOLVER_SHOT, pos, look.scale(1.9),
                    14.0f, 0xFFF23A, 60, true));
            level.playSound(null, player.blockPosition(), ModSounds.SOUL_REVOLVER.get(), SoundSource.PLAYERS, 1.0f, 1.1f);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            player.getCooldowns().addCooldown(this, 8);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§e右クリックで黄色の正義弾を発射。"));
    }
}
