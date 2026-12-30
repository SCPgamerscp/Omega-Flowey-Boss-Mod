package com.omegaflowey.boss.item;

import com.omegaflowey.boss.entity.projectile.OmegaProjectileEntity;
import com.omegaflowey.boss.entity.projectile.VineSpikeEntity;
import com.omegaflowey.boss.registry.ModEntities;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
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

/**
 * Omega Seed wand: Shift+Right-click toggles between Shuriken / Pellet Ring / Vine Spike!
 */
public class OmegaSeedItem extends Item {
    public OmegaSeedItem(Properties props) {
        super(props);
    }

    private int getMode(ItemStack stack) {
        return stack.getOrCreateTag().getInt("Mode") % 3;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                int next = (getMode(stack) + 1) % 3;
                stack.getOrCreateTag().putInt("Mode", next);
                String name = switch (next) {
                    case 0 -> "X字手裏剣";
                    case 1 -> "ペレット連射";
                    default -> "トゲツタ突き出し";
                };
                player.displayClientMessage(Component.literal("§aオメガの種 モード: §e" + name), true);
            } else {
                int mode = getMode(stack);
                Vec3 look = player.getLookAngle();
                if (mode == 0) {
                    for (int k = -1; k <= 1; k++) {
                        Vec3 v = look.yRot(k * 0.16f).scale(1.3);
                        level.addFreshEntity(OmegaProjectileEntity.create(level, player,
                                OmegaProjectileEntity.Kind.PLAYER_SHURIKEN, player.getEyePosition().add(look), v, 10.0f, 0xFFFFFF, 70, true));
                    }
                    level.playSound(null, player.blockPosition(), ModSounds.SHURIKEN.get(), SoundSource.PLAYERS, 1.0f, 1.15f);
                } else if (mode == 1) {
                    for (int i = 0; i < 6; i++) {
                        Vec3 v = look.yRot((i - 2.5f) * 0.12f).scale(1.1);
                        level.addFreshEntity(OmegaProjectileEntity.create(level, player,
                                OmegaProjectileEntity.Kind.PELLET, player.getEyePosition().add(look), v, 7.5f, 0xFFFFFF, 70, true));
                    }
                    level.playSound(null, player.blockPosition(), ModSounds.PELLET.get(), SoundSource.PLAYERS, 1.0f, 1.1f);
                } else {
                    VineSpikeEntity spike = ModEntities.VINE_SPIKE.get().create(level);
                    if (spike != null) {
                        spike.setPos(player.getX(), player.getEyeY() - 0.4, player.getZ());
                        spike.setup(look, 12.0f, 6, player);
                        level.addFreshEntity(spike);
                    }
                }
                player.getCooldowns().addCooldown(this, 14);
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§aスニーク右クリックで技切替（手裏剣/ペレット/トゲツタ）。"));
    }
}
