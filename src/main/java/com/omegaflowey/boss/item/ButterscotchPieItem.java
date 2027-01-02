package com.omegaflowey.boss.item;

import com.omegaflowey.boss.entity.OmegaFloweyEntity;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Toriel's Butterscotch-Cinnamon Pie ("バタースコッチパイ"):
 * - 200 durability (1 consumed per eat, Unbreaking & Mending compatible, anvil repairable, fire-resistant).
 * - Fast eat (16 ticks ~0.8s), always edible even at full hunger, 5s cooldown (100 ticks).
 * - Restores 100% HP + full hunger/saturation + 60s Level III Absorption, Resistance, Speed, and Regeneration.
 * - Eating near Omega Flowey triggers an 8s memory-flinch debuff (1/3 Defense & +80% damage taken; 30s boss cooldown).
 */
public class ButterscotchPieItem extends Item {
    public static final int MAX_DURABILITY = 200;
    public static final int EAT_DURATION_TICKS = 16;     // ~0.8s fast eat
    public static final int COOLDOWN_TICKS = 100;        // 5s cooldown
    public static final int BUFF_DURATION_TICKS = 1200;  // 60s buffs
    public static final int BUFF_AMPLIFIER = 2;          // Level III (0=I, 1=II, 2=III)
    public static final double BOSS_REACTION_RANGE = 72.0;

    public static final FoodProperties PIE_FOOD = new FoodProperties.Builder()
            .nutrition(20)
            .saturationMod(1.0f)
            .alwaysEat()
            .fast()
            .build();

    public ButterscotchPieItem(Properties properties) {
        super(properties.food(PIE_FOOD));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return EAT_DURATION_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity living) {
        if (!level.isClientSide) {
            // 1. Full 100% HP heal + 60s Level III buffs (Absorption, Resistance, Speed, Regeneration)
            living.setHealth(living.getMaxHealth());
            living.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, BUFF_DURATION_TICKS, BUFF_AMPLIFIER));
            living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, BUFF_DURATION_TICKS, BUFF_AMPLIFIER));
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, BUFF_DURATION_TICKS, BUFF_AMPLIFIER));
            living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, BUFF_DURATION_TICKS, BUFF_AMPLIFIER));

            // 2. Undertale-inspired sounds & warm golden-heart particles
            level.playSound(null, living.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.9f, 1.0f);
            level.playSound(null, living.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.45f, 1.05f);
            level.playSound(null, living.blockPosition(), ModSounds.HEAL_CHIME.get(), SoundSource.PLAYERS, 1.15f, 1.08f);

            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HEART, living.getX(), living.getY() + 1.3, living.getZ(), 10, 0.6, 0.5, 0.6, 0.04);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, living.getX(), living.getY() + 1.1, living.getZ(), 14, 0.7, 0.6, 0.7, 0.05);
                sl.sendParticles(ParticleTypes.END_ROD, living.getX(), living.getY() + 1.0, living.getZ(), 12, 0.6, 0.5, 0.6, 0.06);
            }

            if (living instanceof Player player) {
                // Max hunger (20) & max saturation (20.0)
                player.getFoodData().eat(20, 1.0f);
                player.awardStat(Stats.ITEM_USED.get(this));
                if (player instanceof ServerPlayer sp) {
                    CriteriaTriggers.CONSUME_ITEM.trigger(sp, stack);
                }

                player.displayClientMessage(
                        Component.literal("§e* バタースコッチパイを食べた。§aHPがまんたんになった！"), false);

                // 3. Special Undertale homage: trigger Omega Flowey memory-flinch debuff if fighting nearby!
                if (level instanceof ServerLevel sl) {
                    List<OmegaFloweyEntity> bosses = sl.getEntitiesOfClass(
                            OmegaFloweyEntity.class,
                            player.getBoundingBox().inflate(BOSS_REACTION_RANGE),
                            LivingEntity::isAlive);
                    for (OmegaFloweyEntity boss : bosses) {
                        boss.tryTriggerButterscotchPieReaction(sl, player);
                    }
                }

                // 4. 5s cooldown & consume 1 durability (respecting Unbreaking; breaks cleanly at 0)
                player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
                if (!player.getAbilities().instabuild) {
                    stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
                }
            }
        }
        return stack;
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.WHEAT) || repair.is(Items.SUGAR) || repair.is(Items.COCOA_BEANS)
                || super.isValidRepairItem(toRepair, repair);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return stack.getCount() == 1;
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == Enchantments.UNBREAKING || enchantment == Enchantments.MENDING;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        tip.add(Component.literal("§e* バタースコッチとシナモンの懐かしい甘い香り。"));
        tip.add(Component.literal("§aHP100%全回復＋満腹度MAX（満腹時でも使用可 / 0.8秒高速食べ）"));
        tip.add(Component.literal("§b60秒間: 衝撃吸収III・耐性III・移動速度III・再生III"));
        tip.add(Component.literal("§6オメガフラウィー戦で食べると8秒間怯ませ、防御1/3＆被ダメ+80%！"));
        tip.add(Component.literal("§7残り回数: " + remaining + " / " + stack.getMaxDamage() + "（修繕・耐久力・金床修理対応）"));
    }
}
