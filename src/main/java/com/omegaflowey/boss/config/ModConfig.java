package com.omegaflowey.boss.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class ModConfig {
    public static final ForgeConfigSpec COMMON_SPEC;

    public static final ForgeConfigSpec.DoubleValue BOSS_HP_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue BOSS_DAMAGE_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue ENABLE_TERRAIN_DESTRUCTION;
    public static final ForgeConfigSpec.BooleanValue ENABLE_META_EFFECTS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_FAKE_GAME_OVER;
    public static final ForgeConfigSpec.BooleanValue KEEP_INVENTORY_IN_FAKE_GAME_OVER;
    public static final ForgeConfigSpec.IntValue MAX_LOAD_REWINDS;
    public static final ForgeConfigSpec.DoubleValue SAVE_OVERWRITE_HEAL_RATIO;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CUSTOM_BGM;
    public static final ForgeConfigSpec.BooleanValue SKIP_INTRO_CUTSCENE_OPTION;
    public static final ForgeConfigSpec.BooleanValue ENABLE_WILD_FLOWEY_SPAWN;
    public static final ForgeConfigSpec.IntValue MAX_ACTIVE_PROJECTILES;
    public static final ForgeConfigSpec.BooleanValue ENABLE_NIGHTMARE_ATMOSPHERE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("combat");
        BOSS_HP_MULTIPLIER = b
                .comment("Multiplier applied to Omega Flowey's max HP (base 9999 before multiplayer scaling).")
                .defineInRange("bossHpMultiplier", 1.0, 0.2, 10.0);
        BOSS_DAMAGE_MULTIPLIER = b
                .comment("Multiplier applied to all Omega Flowey attacks.")
                .defineInRange("bossDamageMultiplier", 1.0, 0.2, 5.0);
        ENABLE_TERRAIN_DESTRUCTION = b
                .comment("Whether nukes/lasers/flamethrower break blocks. Default false to protect bases.")
                .define("enableTerrainDestruction", false);
        MAX_ACTIVE_PROJECTILES = b
                .comment("Maximum concurrent Omega Flowey projectiles in the arena (higher = denser bullet hell).")
                .defineInRange("maxActiveProjectiles", 300, 60, 600);
        b.pop();

        b.push("meta_effects");
        ENABLE_META_EFFECTS = b
                .comment("Enable safe in-game meta effects (screen noise, glitches, SAVE/LOAD banners, garbled chat).")
                .define("enableMetaEffects", true);
        ENABLE_NIGHTMARE_ATMOSPHERE = b
                .comment("Enable phase-reactive nightmare sky/fog, HUD vignette, and subtle CRT scanlines during the boss fight.")
                .define("enableNightmareAtmosphere", true);
        ENABLE_FAKE_GAME_OVER = b
                .comment("Intercept fatal hits during the boss fight with the fake GAME OVER sequence and auto-retry.")
                .define("enableFakeGameOver", true);
        KEEP_INVENTORY_IN_FAKE_GAME_OVER = b
                .comment("Keep player items when triggering fake Game Over retry during the boss fight.")
                .define("keepInventoryInFakeGameOver", true);
        MAX_LOAD_REWINDS = b
                .comment("Maximum number of FILE 2 LOAD rewind events per boss battle.")
                .defineInRange("maxLoadRewinds", 4, 0, 12);
        SAVE_OVERWRITE_HEAL_RATIO = b
                .comment("Fraction of max HP restored by the one-time FILE 3 SAVE overwrite event (0.8 = 80%, 1.0 = full).")
                .defineInRange("saveOverwriteHealRatio", 0.8, 0.3, 1.0);
        b.pop();

        b.push("audio_and_ux");
        ENABLE_CUSTOM_BGM = b
                .comment("Play replaceable boss BGM tracks during the fight.")
                .define("enableCustomBgm", true);
        SKIP_INTRO_CUTSCENE_OPTION = b
                .comment("Allow skipping the Wild Flowey intro dialogue.")
                .define("skipIntroCutsceneOption", true);
        ENABLE_WILD_FLOWEY_SPAWN = b
                .comment("Allow Wild Flowey to naturally spawn in Plains/Flower Forest biomes.")
                .define("enableWildFloweySpawn", true);
        b.pop();

        COMMON_SPEC = b.build();
    }

    public static boolean isTerrainDestructionAllowed() {
        try {
            return ENABLE_TERRAIN_DESTRUCTION.get();
        } catch (IllegalStateException ex) {
            return false;
        }
    }

    public static int getMaxActiveProjectiles() {
        try {
            return MAX_ACTIVE_PROJECTILES.get();
        } catch (IllegalStateException ex) {
            return 300;
        }
    }

    public static boolean isNightmareAtmosphereEnabled() {
        try {
            return ENABLE_NIGHTMARE_ATMOSPHERE.get();
        } catch (IllegalStateException ex) {
            return true;
        }
    }
}
