package com.omegaflowey.boss.item;

import com.omegaflowey.boss.boss.SoulBuffManager;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SoulConsumableItem extends Item {
    public enum Kind { BANDAGE, DISH, CLOVER }

    private final Kind kind;

    public SoulConsumableItem(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            switch (kind) {
                case BANDAGE -> {
                    player.heal(10.0f);
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
                }
                case DISH -> {
                    player.heal(14.0f);
                    player.getFoodData().eat(10, 1.0f);
                    player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1));
                }
                case CLOVER -> {
                    player.heal(20.0f);
                    SoulBuffManager.applySoulBuffs(player, 6, true);
                }
            }
            level.playSound(null, player.blockPosition(), ModSounds.HEAL_CHIME.get(), SoundSource.PLAYERS, 1.0f, 1.1f);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.getCooldowns().addCooldown(this, 25);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal(switch (kind) {
            case BANDAGE -> "§aHP即時回復＋再生II付与。";
            case DISH -> "§a満腹度・HP回復＋衝撃吸収II。";
            case CLOVER -> "§e全6ソウルのビーコンLv2祝福を付与！";
        }));
    }
}
