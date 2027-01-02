package com.omegaflowey.boss;

import com.omegaflowey.boss.boss.BossPhaseManager;
import com.omegaflowey.boss.boss.SaveLoadSnapshotManager;
import com.omegaflowey.boss.boss.SoulBuffManager;
import com.omegaflowey.boss.boss.SoulType;
import com.omegaflowey.boss.boss.TvExpression;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BossLogicTest {

    @Test
    void testSixCycleProgressionArmor30ToFinaleDefenseZero() {
        BossPhaseManager pm = new BossPhaseManager();
        assertEquals(BossPhaseManager.Stage.INTRO, pm.getStage());

        pm.startBattle();
        assertEquals(BossPhaseManager.Stage.NORMAL_CYCLE, pm.getStage());
        assertEquals(30.0, pm.getActiveArmor(), 0.001);
        assertEquals(20.0, pm.getActiveArmorToughness(), 0.001);
        assertEquals(1.0f, pm.getDamageTakenMultiplier(), 0.001f);

        double[] thresholds = BossPhaseManager.SOUL_HP_THRESHOLDS;
        for (int i = 0; i < 6; i++) {
            if (i == 4) {
                assertTrue(pm.updateFromHpRatio(0.30));
                assertEquals(BossPhaseManager.Stage.SAVE_OVERWRITE_LASER, pm.getStage());
                assertTrue(pm.isSaveOverwriteUsed());
                pm.completeSaveOverwriteLaser();
                assertEquals(BossPhaseManager.Stage.NORMAL_CYCLE, pm.getStage());
            }
            assertTrue(pm.updateFromHpRatio(thresholds[i]), "Cycle " + i + " should trigger soul warning");
            assertEquals(BossPhaseManager.Stage.SOUL_WARNING, pm.getStage());
            assertTrue(pm.isInvulnerable());
            assertEquals(SoulType.byIndex(i), pm.getActiveSoul());

            pm.beginSoulAttack();
            assertEquals(BossPhaseManager.Stage.SOUL_PHASE, pm.getStage());

            pm.completeSoulPhase();
            if (i < 5) {
                assertEquals(BossPhaseManager.Stage.NORMAL_CYCLE, pm.getStage());
                assertEquals(i + 1, pm.getSoulsCleared());
                assertEquals(30.0, pm.getActiveArmor(), 0.001);
                assertEquals(20.0, pm.getActiveArmorToughness(), 0.001);
            }
        }

        // Finale: "Flowey's DEFENSE dropped to 0!" -> Armor 0, Toughness 0, raw player damage 1.0x!
        assertEquals(BossPhaseManager.Stage.FINALE, pm.getStage());
        assertTrue(pm.isFinaleEntered());
        assertEquals(0.0, pm.getActiveArmor(), 0.001);
        assertEquals(0.0, pm.getActiveArmorToughness(), 0.001);
        assertEquals(1.0f, pm.getDamageTakenMultiplier(), 0.001f);

        assertTrue(pm.updateFromHpRatio(0.0));
        assertEquals(BossPhaseManager.Stage.PELLET_TRAP, pm.getStage());
        pm.startSoulRevolt();
        assertEquals(BossPhaseManager.Stage.SOUL_REVOLT, pm.getStage());
        pm.markDefeated();
        assertEquals(BossPhaseManager.Stage.DEFEATED, pm.getStage());
    }

    @Test
    void testProgressiveBeaconLevelTwoBuffs() {
        assertEquals(0, SoulBuffManager.getEffectKeysForClearedCount(0, false).size());
        assertEquals(List.of("speed_2"), SoulBuffManager.getEffectKeysForClearedCount(1, false));
        assertEquals(List.of("speed_2", "strength_2", "jump_boost_2"),
                SoulBuffManager.getEffectKeysForClearedCount(3, false));
        assertEquals(6, SoulBuffManager.getEffectKeysForClearedCount(0, true).size());
        assertEquals(1, SoulBuffManager.BEACON_LEVEL_TWO_AMPLIFIER);
    }

    @Test
    void testSaveLoadSnapshotRewindLimits() {
        SaveLoadSnapshotManager mgr = new SaveLoadSnapshotManager(10, 100);
        assertFalse(mgr.canRewind(200, 4));

        mgr.record(new SaveLoadSnapshotManager.Snapshot(0, 5, 0, 9999f, 1, 0, 1, 20f, 10));
        mgr.record(new SaveLoadSnapshotManager.Snapshot(5, 6, 5, 9200f, 2, 0, 2, 18f, 20));
        assertTrue(mgr.canRewind(100, 2));

        SaveLoadSnapshotManager.Snapshot rewound = mgr.consumeRewind(100);
        assertNotNull(rewound);
        assertEquals(9999f, rewound.bossHp(), 0.001f);
        assertEquals(1, mgr.getRewindsUsed());
        assertEquals(0, mgr.getHistorySize());

        mgr.record(new SaveLoadSnapshotManager.Snapshot(1, 5, 1, 8000f, 0, 0, 0, 10f, 120));
        assertFalse(mgr.canRewind(150, 2));
        assertTrue(mgr.canRewind(210, 2));
        mgr.consumeRewind(210);
        mgr.record(new SaveLoadSnapshotManager.Snapshot(1, 5, 1, 7000f, 0, 0, 0, 10f, 350));
        assertFalse(mgr.canRewind(400, 2));
    }

    @Test
    void testHp9999ScalingAndRawPlayerDamageParts() {
        assertEquals(9999.0f, BossPhaseManager.DEFAULT_BASE_HP, 0.001f);
        assertEquals(1.0f, BossPhaseManager.getPartDamageMultiplier("head_tv"), 0.001f);
        assertEquals(1.0f, BossPhaseManager.getPartDamageMultiplier("body_jaw"), 0.001f);
        assertEquals(1.0f, BossPhaseManager.getPartDamageMultiplier("left_arm_vine"), 0.001f);

        assertEquals(9999.0f, BossPhaseManager.computeScaledMaxHp(9999f, 1, 1.0), 0.1f);
        assertEquals(14998.5f, BossPhaseManager.computeScaledMaxHp(9999f, 2, 1.0), 0.1f);
        assertEquals(19998.0f, BossPhaseManager.computeScaledMaxHp(9999f, 3, 1.0), 0.1f);

        assertEquals(TvExpression.WARNING_CYAN, TvExpression.warningFor(SoulType.CYAN));
        assertEquals(TvExpression.WARNING_YELLOW, TvExpression.warningFor(SoulType.YELLOW));
    }

    @Test
    void testStartPelletTrapAndCommandDefeatTransition() {
        BossPhaseManager pm = new BossPhaseManager();
        pm.startBattle();
        pm.forceStage(BossPhaseManager.Stage.FINALE, 5);
        assertEquals(BossPhaseManager.Stage.FINALE, pm.getStage());
        assertFalse(pm.isInvulnerable());

        pm.startPelletTrap();
        assertEquals(BossPhaseManager.Stage.PELLET_TRAP, pm.getStage());
        assertTrue(pm.isInvulnerable());

        // markDefeated() (used by /kill) immediately locks into DEFEATED and prevents startPelletTrap() from regressing
        pm.markDefeated();
        assertEquals(BossPhaseManager.Stage.DEFEATED, pm.getStage());
        pm.startPelletTrap();
        assertEquals(BossPhaseManager.Stage.DEFEATED, pm.getStage());
    }

    @Test
    void testButterscotchPieWeaknessAndCooldown() {
        BossPhaseManager pm = new BossPhaseManager();
        pm.startBattle();

        // Normal cycle baseline: Armor 30, Toughness 20, Damage multiplier 1.0x
        assertFalse(pm.isPieWeakened());
        assertEquals(30.0, pm.getActiveArmor(), 0.001);
        assertEquals(20.0, pm.getActiveArmorToughness(), 0.001);
        assertEquals(1.0f, pm.getDamageTakenMultiplier(), 0.001f);

        // Activate Butterscotch Pie weakness: 8s (160 ticks) of 1/3 armor & toughness, +80% damage taken (1.8x)
        assertTrue(pm.tryActivatePieWeakness());
        assertTrue(pm.isPieWeakened());
        assertEquals(10.0, pm.getActiveArmor(), 0.001);
        assertEquals(20.0 / 3.0, pm.getActiveArmorToughness(), 0.001);
        assertEquals(1.8f, pm.getDamageTakenMultiplier(), 0.001f);

        // Shared 30s (600 ticks) cooldown prevents re-triggering or stacking
        assertFalse(pm.tryActivatePieWeakness());

        // Advance full 160 ticks -> weakness ends, armor & multiplier restore, cooldown still active
        for (int i = 0; i < BossPhaseManager.PIE_WEAKNESS_DURATION_TICKS; i++) {
            pm.tickStage();
        }
        assertFalse(pm.isPieWeakened());
        assertEquals(30.0, pm.getActiveArmor(), 0.001);
        assertEquals(20.0, pm.getActiveArmorToughness(), 0.001);
        assertEquals(1.0f, pm.getDamageTakenMultiplier(), 0.001f);
        assertFalse(pm.tryActivatePieWeakness());

        // Advance remaining 440 ticks -> cooldown finishes
        for (int i = 0; i < BossPhaseManager.PIE_WEAKNESS_COOLDOWN_TICKS - BossPhaseManager.PIE_WEAKNESS_DURATION_TICKS; i++) {
            pm.tickStage();
        }

        // Soul phase invulnerability blocks activation
        pm.forceStage(BossPhaseManager.Stage.SOUL_PHASE, 0);
        assertFalse(pm.tryActivatePieWeakness());
        assertFalse(pm.isPieWeakened());

        // Finale: Armor stays 0.0, damage taken becomes 1.8x (+80%)
        pm.forceStage(BossPhaseManager.Stage.FINALE, 5);
        assertTrue(pm.tryActivatePieWeakness());
        assertTrue(pm.isPieWeakened());
        assertEquals(0.0, pm.getActiveArmor(), 0.001);
        assertEquals(0.0, pm.getActiveArmorToughness(), 0.001);
        assertEquals(1.8f, pm.getDamageTakenMultiplier(), 0.001f);
    }
}
