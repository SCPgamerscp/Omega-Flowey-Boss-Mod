package com.omegaflowey.boss.boss;

/**
 * Pure Java state machine for Omega Flowey's 6-cycle + Finale + Soul Revolt + Ending flow.
 * Normal cycles: Armor 30 / Toughness 20.
 * Finale ("Flowey's DEFENSE dropped to 0!"): Armor 0 / Toughness 0, raw player weapon damage (1.0x).
 */
public class BossPhaseManager {

    public enum Stage {
        INTRO,
        NORMAL_CYCLE,
        SOUL_WARNING,
        SOUL_PHASE,
        SAVE_OVERWRITE_LASER,
        FINALE,
        PELLET_TRAP,
        SOUL_REVOLT,
        DEFEATED
    }

    public static final float DEFAULT_BASE_HP = 9999.0f;
    public static final double NORMAL_ARMOR = 30.0;
    public static final double NORMAL_ARMOR_TOUGHNESS = 20.0;

    // Thresholds triggering each of the 6 Soul phases (index 0..5)
    public static final double[] SOUL_HP_THRESHOLDS = {0.85, 0.70, 0.55, 0.40, 0.25, 0.10};
    public static final double SAVE_OVERWRITE_THRESHOLD = 0.35;

    private Stage stage = Stage.INTRO;
    private int currentCycle = 0; // 0..5 (6 cycles)
    private int soulsCleared = 0; // 0..6
    private boolean saveOverwriteUsed = false;
    private boolean finaleEntered = false;
    private int stageTicks = 0;

    public Stage getStage() {
        return stage;
    }

    public int getCurrentCycle() {
        return currentCycle;
    }

    public int getSoulsCleared() {
        return soulsCleared;
    }

    public boolean isSaveOverwriteUsed() {
        return saveOverwriteUsed;
    }

    public boolean isFinaleEntered() {
        return finaleEntered;
    }

    public int getStageTicks() {
        return stageTicks;
    }

    public SoulType getActiveSoul() {
        return SoulType.byIndex(currentCycle);
    }

    public boolean isInvulnerable() {
        return stage == Stage.INTRO
                || stage == Stage.SOUL_WARNING
                || stage == Stage.SOUL_PHASE
                || stage == Stage.SAVE_OVERWRITE_LASER
                || stage == Stage.PELLET_TRAP
                || stage == Stage.SOUL_REVOLT
                || stage == Stage.DEFEATED;
    }

    public void startBattle() {
        this.stage = Stage.NORMAL_CYCLE;
        this.currentCycle = 0;
        this.soulsCleared = 0;
        this.saveOverwriteUsed = false;
        this.finaleEntered = false;
        this.stageTicks = 0;
    }

    public void tickStage() {
        this.stageTicks++;
    }

    public void forceStage(Stage newStage, int cycle) {
        this.stage = newStage;
        this.currentCycle = Math.max(0, Math.min(5, cycle));
        if (newStage == Stage.FINALE) {
            this.soulsCleared = 6;
            this.finaleEntered = true;
        }
        this.stageTicks = 0;
    }

    public boolean updateFromHpRatio(double hpRatio) {
        double ratio = Math.max(0.0, Math.min(1.0, hpRatio));

        if (stage == Stage.NORMAL_CYCLE) {
            if (!saveOverwriteUsed && soulsCleared >= 3 && ratio <= SAVE_OVERWRITE_THRESHOLD) {
                saveOverwriteUsed = true;
                stage = Stage.SAVE_OVERWRITE_LASER;
                stageTicks = 0;
                return true;
            }
            if (soulsCleared < SOUL_HP_THRESHOLDS.length && ratio <= SOUL_HP_THRESHOLDS[soulsCleared]) {
                currentCycle = soulsCleared;
                stage = Stage.SOUL_WARNING;
                stageTicks = 0;
                return true;
            }
        } else if (stage == Stage.FINALE) {
            if (ratio <= 0.001) {
                stage = Stage.PELLET_TRAP;
                stageTicks = 0;
                return true;
            }
        }
        return false;
    }

    public void beginSoulAttack() {
        if (stage == Stage.SOUL_WARNING) {
            stage = Stage.SOUL_PHASE;
            stageTicks = 0;
        }
    }

    public void completeSoulPhase() {
        if (stage == Stage.SOUL_PHASE || stage == Stage.SOUL_WARNING) {
            soulsCleared = Math.min(6, soulsCleared + 1);
            stageTicks = 0;
            if (soulsCleared >= 6 && !finaleEntered) {
                finaleEntered = true;
                stage = Stage.FINALE;
            } else {
                currentCycle = Math.min(5, soulsCleared);
                stage = Stage.NORMAL_CYCLE;
            }
        }
    }

    public void completeSaveOverwriteLaser() {
        if (stage == Stage.SAVE_OVERWRITE_LASER) {
            stage = Stage.NORMAL_CYCLE;
            stageTicks = 0;
        }
    }

    public void startPelletTrap() {
        if (stage != Stage.PELLET_TRAP && stage != Stage.SOUL_REVOLT && stage != Stage.DEFEATED) {
            stage = Stage.PELLET_TRAP;
            stageTicks = 0;
        }
    }

    public void startSoulRevolt() {
        if (stage == Stage.PELLET_TRAP) {
            stage = Stage.SOUL_REVOLT;
            stageTicks = 0;
        }
    }

    public void markDefeated() {
        stage = Stage.DEFEATED;
        stageTicks = 0;
    }

    /**
     * Active Armor attribute value: 30.0 during Normal Cycles, 0.0 during Finale!
     */
    public double getActiveArmor() {
        return (stage == Stage.FINALE) ? 0.0 : NORMAL_ARMOR;
    }

    /**
     * Active Armor Toughness attribute value: 20.0 during Normal Cycles, 0.0 during Finale!
     */
    public double getActiveArmorToughness() {
        return (stage == Stage.FINALE) ? 0.0 : NORMAL_ARMOR_TOUGHNESS;
    }

    /**
     * Uses exact player weapon damage (1.0x) so Netherite Sword = 8 (subject to Armor 30/Toughness 20 in normal
     * cycles and unreduced 0 armor in Finale).
     */
    public float getDamageTakenMultiplier() {
        if (isInvulnerable()) {
            return 0.0f;
        }
        return 1.0f;
    }

    public static float getPartDamageMultiplier(String partName) {
        if (partName == null) {
            return 1.0f;
        }
        return switch (partName) {
            case "head_tv" -> 1.0f;
            case "body_jaw" -> 1.0f;
            case "left_arm_vine", "right_arm_vine" -> 1.0f;
            default -> 1.0f;
        };
    }

    public static float computeScaledMaxHp(float baseHp, int participantCount, double configMultiplier) {
        int n = Math.max(1, participantCount);
        double playerScale = 1.0 + 0.5 * (n - 1);
        return (float) Math.max(50.0, baseHp * playerScale * Math.max(0.1, configMultiplier));
    }

    public float getAttackCadenceMultiplier() {
        if (stage == Stage.FINALE) {
            return 1.65f;
        }
        return 1.0f + 0.08f * soulsCleared;
    }
}
