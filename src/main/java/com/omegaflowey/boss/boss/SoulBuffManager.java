package com.omegaflowey.boss.boss;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Grants Beacon Level II buffs (amplifier = 1) progressively as each Soul is cleared,
 * and all 6 Beacon Level II buffs continuously during the Finale.
 */
public class SoulBuffManager {

    public static final int BEACON_LEVEL_TWO_AMPLIFIER = 1; // Level II in Minecraft!
    public static final int DEFAULT_DURATION_TICKS = 240;

    public static Set<SoulType> getActiveSoulsForClearedCount(int soulsCleared, boolean isFinale) {
        Set<SoulType> set = EnumSet.noneOf(SoulType.class);
        if (isFinale || soulsCleared >= 6) {
            set.addAll(EnumSet.allOf(SoulType.class));
            return set;
        }
        for (int i = 0; i < Math.min(6, soulsCleared); i++) {
            set.add(SoulType.byIndex(i));
        }
        return set;
    }

    public static MobEffect getBeaconEffectForSoul(SoulType soul) {
        return switch (soul) {
            case CYAN -> MobEffects.MOVEMENT_SPEED;        // 移動速度 II
            case ORANGE -> MobEffects.DAMAGE_BOOST;        // 攻撃力上昇 II
            case BLUE -> MobEffects.JUMP;                  // 跳躍力上昇 II
            case PURPLE -> MobEffects.DIG_SPEED;           // 採掘速度上昇 II
            case GREEN -> MobEffects.REGENERATION;         // 再生能力 II
            case YELLOW -> MobEffects.DAMAGE_RESISTANCE;   // 耐性 II
        };
    }

    public static List<String> getEffectKeysForClearedCount(int soulsCleared, boolean isFinale) {
        List<String> keys = new ArrayList<>();
        for (SoulType soul : getActiveSoulsForClearedCount(soulsCleared, isFinale)) {
            keys.add(switch (soul) {
                case CYAN -> "speed_2";
                case ORANGE -> "strength_2";
                case BLUE -> "jump_boost_2";
                case PURPLE -> "haste_2";
                case GREEN -> "regeneration_2";
                case YELLOW -> "resistance_2";
            });
        }
        return keys;
    }

    public static void applySoulBuffs(Player player, int soulsCleared, boolean isFinale) {
        for (SoulType soul : getActiveSoulsForClearedCount(soulsCleared, isFinale)) {
            MobEffect effect = getBeaconEffectForSoul(soul);
            MobEffectInstance current = player.getEffect(effect);
            if (current == null || current.getAmplifier() < BEACON_LEVEL_TWO_AMPLIFIER || current.getDuration() < 80) {
                player.addEffect(new MobEffectInstance(effect, DEFAULT_DURATION_TICKS, BEACON_LEVEL_TWO_AMPLIFIER, true, true, true));
            }
        }
    }
}
