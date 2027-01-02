package com.omegaflowey.boss.entity;

import com.omegaflowey.boss.boss.*;
import com.omegaflowey.boss.config.ModConfig;
import com.omegaflowey.boss.entity.projectile.*;
import com.omegaflowey.boss.network.*;
import com.omegaflowey.boss.registry.ModEntities;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Giant airborne tracking Omega Flowey boss (797 cubes, 29 bones, multipart hitboxes).
 * v1.3.0 Mob Battle, Multiplayer & Spectacle Edition:
 * - Full Mob Battle compatibility: retaliates when hit by mobs, obeys setTarget() (Mob Battle Mod),
 *   all attacks damage hostile LivingEntities, 8s auto-clear on Soul Phases in pure Mob Battles,
 *   and clean official KO death (no stuck GUI) when defeated by a mob!
 * - Keeps iconic airborne floating height (target.Y + 3.0) so the full 797-cube model never clips terrain,
 *   with lowered hanging vine-arm hitboxes and stand-your-ground spacing (7.5..12.5 blocks) so melee players & mobs connect!
 * - Multiplayer polish: Survival-only HP scaling, auto-clear BossBar/BGM on leave (>82 blocks),
 *   multi-target Flamethrower & Hyper Laser, and comfortable Creative/Spectator viewing!
 */
public class OmegaFloweyEntity extends Mob implements GeoEntity, Enemy {
    public static final float BASE_MAX_HP = BossPhaseManager.DEFAULT_BASE_HP; // 9999.0f
    private static final int PERSISTENT_PROP_TICKS = 20 * 600;

    private static final EntityDataAccessor<Integer> TV_EXPR =
            SynchedEntityData.defineId(OmegaFloweyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CURRENT_ATTACK =
            SynchedEntityData.defineId(OmegaFloweyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LASER_ACTIVE =
            SynchedEntityData.defineId(OmegaFloweyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLAME_ACTIVE =
            SynchedEntityData.defineId(OmegaFloweyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STAGE_ORD =
            SynchedEntityData.defineId(OmegaFloweyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SOUL_ORD =
            SynchedEntityData.defineId(OmegaFloweyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HURT_FLASH =
            SynchedEntityData.defineId(OmegaFloweyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> BEAM_PITCH =
            SynchedEntityData.defineId(OmegaFloweyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> FLAME_SWEEP =
            SynchedEntityData.defineId(OmegaFloweyEntity.class, EntityDataSerializers.FLOAT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final BossPhaseManager phaseManager = new BossPhaseManager();
    private final SaveLoadSnapshotManager snapshotManager = new SaveLoadSnapshotManager(20, 20 * 14);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.literal("§cオメガフラウィー"),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.NOTCHED_12
    );

    // Multipart hitboxes
    private final OmegaFloweyPartEntity headPart;
    private final OmegaFloweyPartEntity bodyPart;
    private final OmegaFloweyPartEntity leftArmPart;
    private final OmegaFloweyPartEntity rightArmPart;
    private final OmegaFloweyPartEntity[] parts;

    private int battleTicks = 0;
    private int attackCooldown = 12;
    private int attackTimer = 0;
    private AttackType subAttack1 = AttackType.NONE;
    private int subTimer1 = 0;
    private AttackType subAttack2 = AttackType.NONE;
    private int subTimer2 = 0;

    private int hurtFlashTicks = 0;
    private boolean scaledForPlayers = false;
    private final Set<UUID> participants = new HashSet<>();
    private final Set<UUID> hostileMobs = new HashSet<>();
    private LivingEntity activeCombatTarget = null;
    private DamageSource lastCombatDamageSource = null;
    private int lastMobHitTick = -999;

    private final Random rng = new Random();
    private int lastAttackIdx = -1;
    private boolean actSpawnedThisSoul = false;
    private boolean soulPropsSpawned = false;
    private final List<UUID> activeSoulPropUuids = new ArrayList<>();
    private boolean finaleSoulsSpawned = false;
    private boolean spawnedWeakenedEnding = false;
    private boolean killedByCommand = false;
    private boolean pelletTrapEntered = false;
    private int activeHostileProjCount = 0;

    // Video FILE 2 SAVED / LOADED replay state (cycles 3..6)
    private int file2ReplayRemaining = 0;
    private long file2Seed = 0L;
    private Vec3 file2SavedTargetPos = null;
    private int file2ReplayDelay = 0;

    public OmegaFloweyEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = true;
        this.xpReward = 2500;
        this.headPart = new OmegaFloweyPartEntity(this, "head_tv", 5.2f, 4.4f);
        this.bodyPart = new OmegaFloweyPartEntity(this, "body_jaw", 5.0f, 6.6f);
        this.leftArmPart = new OmegaFloweyPartEntity(this, "left_arm_vine", 4.0f, 8.0f);
        this.rightArmPart = new OmegaFloweyPartEntity(this, "right_arm_vine", 4.0f, 8.0f);
        this.parts = new OmegaFloweyPartEntity[]{headPart, bodyPart, leftArmPart, rightArmPart};
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (this.parts != null) {
            for (int i = 0; i < this.parts.length; i++) {
                this.parts[i].setId(id + i + 1);
            }
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, BASE_MAX_HP)
                .add(Attributes.MOVEMENT_SPEED, 0.35)
                .add(Attributes.FOLLOW_RANGE, 128.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, BossPhaseManager.NORMAL_ARMOR)
                .add(Attributes.ARMOR_TOUGHNESS, BossPhaseManager.NORMAL_ARMOR_TOUGHNESS);
    }

    /**
     * Single source of truth for Mob Battle & PvE combat targeting across all Omega Flowey attacks:
     * - Hits Survival/Adventure players, hostile mobs (Enemy), non-passive mobs/modded bosses (Warden, Iron Golem, custom bosses),
     *   Brain-AI aggroing mobs, Scoreboard-team opponents (Mob Battle Mod), and any targeted/retaliating entity!
     * - Protects Omega Flowey itself, Wild Flowey, Chomper Vines, ACT Buttons, Creative/Spectator players,
     *   and uninvolved passive farm animals / villagers / water mobs!
     */
    public static boolean isValidCombatTarget(@Nullable Entity owner, @Nullable LivingEntity candidate) {
        if (candidate == null || !candidate.isAlive() || candidate.isRemoved()) return false;
        if (candidate == owner) return false;
        if (candidate instanceof WildFloweyEntity
                || candidate instanceof ChomperVineEntity
                || candidate instanceof ActButtonEntity) {
            return false;
        }
        if (candidate instanceof Player p) {
            return !p.isCreative() && !p.isSpectator();
        }
        if (owner instanceof OmegaFloweyEntity boss) {
            // Explicit target / retaliation / Mob Battle team opponent -> ALWAYS valid (even animals/villagers/other Omega Floweys!)
            if (candidate == boss.getTarget() || candidate == boss.getLastHurtByMob()) return true;
            if (boss.isHostileMob(candidate.getUUID())) return true;
            if (candidate instanceof Mob m && isTargetingBoss(m, boss)) return true;
            if (boss.getTeam() != null && candidate.getTeam() != null && !boss.isAlliedTo(candidate)) return true;
            if (candidate instanceof OmegaFloweyEntity) return false;
            // Protect uninvolved passive farm animals, villagers, and fish from stray bullets
            if (candidate instanceof net.minecraft.world.entity.animal.Animal
                    || candidate instanceof net.minecraft.world.entity.npc.AbstractVillager
                    || candidate instanceof net.minecraft.world.entity.animal.WaterAnimal) {
                return false;
            }
            // Hit all hostile monsters, Wardens, Withers, Dragons, Iron Golems, and custom modded bosses!
            return true;
        }
        if (candidate instanceof OmegaFloweyEntity) return false;
        if (candidate instanceof net.minecraft.world.entity.animal.Animal
                || candidate instanceof net.minecraft.world.entity.npc.AbstractVillager
                || candidate instanceof net.minecraft.world.entity.animal.WaterAnimal) {
            return false;
        }
        return true;
    }

    /**
     * Safely hurts a combat target, automatically routing through Forge PartEntity hitboxes first
     * for multipart bosses (such as Ender Dragon or modded multipart bosses whose root hurt() ignores direct calls).
     */
    public static boolean hurtCombatTarget(LivingEntity target, DamageSource src, float amount) {
        if (target.isMultipartEntity()) {
            PartEntity<?>[] subParts = target.getParts();
            if (subParts != null) {
                for (PartEntity<?> part : subParts) {
                    if (part != null && part.hurt(src, amount)) {
                        return true;
                    }
                }
            }
        }
        return target.hurt(src, amount);
    }

    private static boolean isTargetingBoss(Mob mob, OmegaFloweyEntity boss) {
        LivingEntity t = mob.getTarget();
        if (t != null && (t == boss || t.getUUID().equals(boss.getUUID()))) {
            return true;
        }
        if (mob.getLastHurtByMob() == boss) {
            return true;
        }
        // Support Brain-based mobs like Warden, Piglin, Hoglin!
        if (mob.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET)) {
            LivingEntity bt = mob.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET).orElse(null);
            if (bt != null && (bt == boss || bt.getUUID().equals(boss.getUUID()))) {
                return true;
            }
        }
        return false;
    }

    public boolean isHostileMob(UUID uuid) {
        return hostileMobs.contains(uuid);
    }

    @Nullable
    public LivingEntity getActiveCombatTarget() {
        return activeCombatTarget;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null) {
            if (target == this || target instanceof WildFloweyEntity
                    || target instanceof ChomperVineEntity || target instanceof ActButtonEntity) {
                return;
            }
            if (target instanceof Player p && (p.isCreative() || p.isSpectator())) {
                return;
            }
            if (!(target instanceof Player)) {
                hostileMobs.add(target.getUUID());
                lastMobHitTick = battleTicks;
            }
        }
        super.setTarget(target);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(TV_EXPR, TvExpression.EVIL_GRIN.ordinal());
        this.entityData.define(CURRENT_ATTACK, AttackType.NONE.ordinal());
        this.entityData.define(LASER_ACTIVE, false);
        this.entityData.define(FLAME_ACTIVE, false);
        this.entityData.define(STAGE_ORD, BossPhaseManager.Stage.NORMAL_CYCLE.ordinal());
        this.entityData.define(SOUL_ORD, 0);
        this.entityData.define(HURT_FLASH, false);
        this.entityData.define(BEAM_PITCH, -0.45f);
        this.entityData.define(FLAME_SWEEP, 0.0f);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return this.parts;
    }

    public TvExpression getTvExpression() {
        return TvExpression.fromOrdinalSafe(this.entityData.get(TV_EXPR));
    }

    public void setTvExpression(TvExpression expr) {
        this.entityData.set(TV_EXPR, expr.ordinal());
    }

    public AttackType getCurrentAttack() {
        AttackType[] vals = AttackType.values();
        int idx = this.entityData.get(CURRENT_ATTACK);
        return vals[Math.max(0, Math.min(vals.length - 1, idx))];
    }

    public void setCurrentAttack(AttackType atk) {
        this.entityData.set(CURRENT_ATTACK, atk.ordinal());
    }

    public boolean isLaserActive() {
        return this.entityData.get(LASER_ACTIVE);
    }

    public boolean isFlameActive() {
        return this.entityData.get(FLAME_ACTIVE);
    }

    public float getBeamPitchRad() {
        return this.entityData.get(BEAM_PITCH);
    }

    public float getFlameSweepRad() {
        return this.entityData.get(FLAME_SWEEP);
    }

    private void syncBeamAim(Vec3 aimDir, float sweepRad) {
        double horiz = Math.max(1e-4, Math.hypot(aimDir.x, aimDir.z));
        float pitch = (float) Math.atan2(aimDir.y, horiz);
        this.entityData.set(BEAM_PITCH, pitch);
        this.entityData.set(FLAME_SWEEP, sweepRad);
    }

    public boolean isHurtFlashing() {
        return this.entityData.get(HURT_FLASH);
    }

    public BossPhaseManager.Stage getSyncedStage() {
        BossPhaseManager.Stage[] vals = BossPhaseManager.Stage.values();
        int i = this.entityData.get(STAGE_ORD);
        return vals[Math.max(0, Math.min(vals.length - 1, i))];
    }

    public SoulType getSyncedSoul() {
        return SoulType.byIndex(this.entityData.get(SOUL_ORD));
    }

    public BossPhaseManager getPhaseManager() {
        return phaseManager;
    }

    public void beginBattleImmediately() {
        phaseManager.startBattle();
        syncDefenseAttributes();
        syncPhaseState();
        setTvExpression(TvExpression.EVIL_GRIN);
        if (this.level() instanceof ServerLevel sl) {
            updateParticipantsAndScaling(sl);
            broadcastBgm(sl, S2CBgmControlPacket.Track.NORMAL);
            broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SUBTITLE, 65, 1.0f, "§c* さあ、ショータイムの始まりだ！");
            broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SHAKE, 20, 1.0f, "");
            broadcastOverlay(sl, S2CBossOverlayPacket.Kind.COLOR_FLASH, 8, 0.55f, "#CC1122");
            sl.playSound(null, this.blockPosition(), ModSounds.LAUGH.get(), SoundSource.HOSTILE, 2.5f, 0.9f);
        }
    }

    public void debugForcePhase(BossPhaseManager.Stage stage, int cycle) {
        phaseManager.forceStage(stage, cycle);
        actSpawnedThisSoul = false;
        soulPropsSpawned = false;
        pelletTrapEntered = false;
        clearSubAttacks();
        if (this.level() instanceof ServerLevel sl) {
            discardActiveSoulProps(sl);
        }
        syncDefenseAttributes();
        syncPhaseState();
        if (this.level() instanceof ServerLevel sl) {
            if (stage == BossPhaseManager.Stage.FINALE) {
                enterFinale(sl);
            } else if (stage == BossPhaseManager.Stage.SOUL_WARNING) {
                enterSoulWarning(sl);
            } else if (stage == BossPhaseManager.Stage.SAVE_OVERWRITE_LASER) {
                enterSaveOverwriteLaser(sl);
            }
        }
    }

    public void debugTriggerEndingChoice() {
        phaseManager.markDefeated();
        spawnWeakenedChoiceFlowey();
        this.discard();
    }

    private void syncDefenseAttributes() {
        AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.setBaseValue(phaseManager.getActiveArmor());
        AttributeInstance tough = this.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (tough != null) tough.setBaseValue(phaseManager.getActiveArmorToughness());
    }

    private void clearSubAttacks() {
        subAttack1 = AttackType.NONE;
        subTimer1 = 0;
        subAttack2 = AttackType.NONE;
        subTimer2 = 0;
    }

    private void refreshProjectileCount(ServerLevel sl) {
        AABB arena = new AABB(this.blockPosition()).inflate(96.0);
        int count = 0;
        for (OmegaProjectileEntity p : sl.getEntitiesOfClass(OmegaProjectileEntity.class, arena)) {
            if (!p.isPropEntity() && !OmegaProjectileEntity.isHealKind(p.getKind())) {
                count++;
            }
        }
        activeHostileProjCount = count;
    }

    private boolean spawnBullet(ServerLevel sl, OmegaProjectileEntity p) {
        if (p == null) return false;
        if (!p.isPropEntity() && !OmegaProjectileEntity.isHealKind(p.getKind())) {
            if (activeHostileProjCount >= ModConfig.getMaxActiveProjectiles()) {
                return false;
            }
            activeHostileProjCount++;
        }
        return sl.addFreshEntity(p);
    }

    private void scanAggroingMobs(ServerLevel sl) {
        AABB box = new AABB(this.blockPosition()).inflate(64.0);
        for (Mob m : sl.getEntitiesOfClass(Mob.class, box)) {
            if (m != this && !(m instanceof ChomperVineEntity) && !(m instanceof ActButtonEntity)
                    && !(m instanceof WildFloweyEntity)) {
                boolean opposingTeam = this.getTeam() != null && m.getTeam() != null && !this.isAlliedTo(m);
                if (isTargetingBoss(m, this) || opposingTeam) {
                    hostileMobs.add(m.getUUID());
                    if (this.getTarget() == null) {
                        super.setTarget(m);
                    }
                }
            }
        }
    }

    @Nullable
    private LivingEntity resolveActiveTarget(ServerLevel sl) {
        // 1. Keep explicit Mob Battle target (from setTarget() or retaliation) if alive & in range
        LivingEntity explicit = this.getTarget();
        if (explicit != null && isValidCombatTarget(this, explicit) && explicit.distanceToSqr(this) < 96 * 96) {
            return explicit;
        } else if (explicit != null) {
            super.setTarget(null);
        }

        // 2. If recently hit by a mob, retaliate against it immediately!
        LivingEntity hurtBy = this.getLastHurtByMob();
        if (hurtBy != null && !(hurtBy instanceof Player) && (battleTicks - lastMobHitTick) < 120
                && isValidCombatTarget(this, hurtBy) && hurtBy.distanceToSqr(this) < 96 * 96) {
            super.setTarget(hurtBy);
            return hurtBy;
        }

        // 3. Default priority: nearest Survival/Adventure player (never Creative/Spectator!)
        ServerPlayer nearestPlayer = null;
        double bestPlayerDist = 96.0 * 96.0;
        for (ServerPlayer sp : sl.getPlayers(p -> !p.isCreative() && !p.isSpectator() && p.isAlive())) {
            double d = sp.distanceToSqr(this);
            if (d < bestPlayerDist) {
                bestPlayerDist = d;
                nearestPlayer = sp;
            }
        }
        if (nearestPlayer != null) {
            return nearestPlayer;
        }

        // 4. Nearest remaining hostile mob (pruning dead/removed entries)
        LivingEntity nearestMob = null;
        double bestMobDist = 96.0 * 96.0;
        Iterator<UUID> it = hostileMobs.iterator();
        while (it.hasNext()) {
            Entity ent = sl.getEntity(it.next());
            if (!(ent instanceof LivingEntity le) || !le.isAlive() || le.isRemoved()) {
                it.remove();
                continue;
            }
            double d = le.distanceToSqr(this);
            if (d < bestMobDist) {
                bestMobDist = d;
                nearestMob = le;
            }
        }
        if (nearestMob != null) {
            super.setTarget(nearestMob);
        }
        return nearestMob;
    }

    @Override
    public void tick() {
        super.tick();
        updateMultipartPositions();

        if (this.level().isClientSide) {
            return;
        }
        if (!(this.level() instanceof ServerLevel sl)) return;

        battleTicks++;
        boolean wasPieWeak = phaseManager.isPieWeakened();
        phaseManager.tickStage();
        if (wasPieWeak && !phaseManager.isPieWeakened()
                && phaseManager.getStage() == BossPhaseManager.Stage.NORMAL_CYCLE) {
            setTvExpression(TvExpression.EVIL_GRIN);
        }
        if (hurtFlashTicks > 0) {
            hurtFlashTicks--;
            this.entityData.set(HURT_FLASH, hurtFlashTicks > 0);
            if (hurtFlashTicks == 0 && phaseManager.getStage() == BossPhaseManager.Stage.NORMAL_CYCLE) {
                setTvExpression(phaseManager.isPieWeakened()
                        ? TvExpression.PANIC_NO
                        : (battleTicks % 40 < 20 ? TvExpression.REAL_FACE_LAUGH : TvExpression.EVIL_GRIN));
            }
        }

        if (phaseManager.getStage() == BossPhaseManager.Stage.INTRO) {
            beginBattleImmediately();
        }

        if (battleTicks % 10 == 0) {
            scanAggroingMobs(sl);
        }

        updateParticipantsAndScaling(sl);
        syncDefenseAttributes();
        updateBossBar();

        LivingEntity target = resolveActiveTarget(sl);
        this.activeCombatTarget = target;
        if (target == null) return;

        refreshProjectileCount(sl);

        // Smooth airborne tracking hover (preserves floating height so the 797-cube model never clips terrain!)
        trackTargetInAir(target);

        // Apply progressive Beacon Lv2 buffs strictly to Survival/Adventure players (never rival mobs!)
        boolean isFinale = phaseManager.getStage() == BossPhaseManager.Stage.FINALE;
        if (battleTicks % 20 == 0 && phaseManager.getSoulsCleared() > 0) {
            for (ServerPlayer sp : getCombatPlayers(sl)) {
                SoulBuffManager.applySoulBuffs(sp, phaseManager.getSoulsCleared(), isFinale);
            }
        }

        // Record safe in-memory rewind snapshot every 10 ticks
        if (battleTicks % 10 == 0 && !phaseManager.isInvulnerable()) {
            snapshotManager.record(new SaveLoadSnapshotManager.Snapshot(
                    getX(), getY(), getZ(), getHealth(),
                    target.getX(), target.getY(), target.getZ(), target.getHealth(), battleTicks));
        }

        switch (phaseManager.getStage()) {
            case NORMAL_CYCLE -> tickNormalCombat(sl, target, false);
            case SOUL_WARNING -> tickSoulWarning(sl, target);
            case SOUL_PHASE -> tickSoulPhase(sl, target);
            case SAVE_OVERWRITE_LASER -> tickSaveOverwriteLaser(sl, target);
            case FINALE -> tickNormalCombat(sl, target, true);
            case PELLET_TRAP -> tickPelletTrap(sl, target);
            case SOUL_REVOLT -> tickSoulRevolt(sl, target);
            default -> {}
        }

        syncPhaseState();
    }

    private Vec3 getForwardVector() {
        double rad = Math.toRadians(this.getYRot());
        return new Vec3(-Math.sin(rad), 0.0, Math.cos(rad));
    }

    private Vec3 getRightVector() {
        double rad = Math.toRadians(this.getYRot());
        return new Vec3(-Math.cos(rad), 0.0, -Math.sin(rad));
    }

    private void updateMultipartPositions() {
        Vec3 fwd = getForwardVector();
        Vec3 right = getRightVector();
        // Keep full visual boss floating cleanly in the air while hanging vine-arm hitboxes extend lower for melee reach!
        headPart.setPos(getX() + fwd.x * 0.9, getY() + 10.6, getZ() + fwd.z * 0.9);
        bodyPart.setPos(getX() + fwd.x * 0.6, getY() + 4.2, getZ() + fwd.z * 0.6);
        leftArmPart.setPos(getX() - right.x * 6.8 + fwd.x * 0.8, getY() - 0.8, getZ() - right.z * 6.8 + fwd.z * 0.8);
        rightArmPart.setPos(getX() + right.x * 6.8 + fwd.x * 0.8, getY() - 0.8, getZ() + right.z * 6.8 + fwd.z * 0.8);
    }

    private void trackTargetInAir(LivingEntity target) {
        Vec3 toBoss = this.position().subtract(target.position());
        double horizDist = Math.max(0.01, Math.hypot(toBoss.x, toBoss.z));
        double dirX = toBoss.x / horizDist;
        double dirZ = toBoss.z / horizDist;

        // Stand-your-ground horizontal spacing: let melee players & mobs close in cleanly while staying airborne!
        double minHold = (target instanceof Player) ? 6.0 : 4.2;
        double desiredDist;
        if (phaseManager.getStage() == BossPhaseManager.Stage.SOUL_PHASE) {
            desiredDist = 17.5;
        } else if (horizDist > 13.0) {
            desiredDist = 11.5;
        } else if (horizDist < minHold) {
            desiredDist = minHold + 0.3;
        } else {
            desiredDist = horizDist;
        }

        double sway = Math.sin(battleTicks * 0.035) * 0.045;
        double nx = target.getX() + (dirX * Math.cos(sway) - dirZ * Math.sin(sway)) * desiredDist;
        double nz = target.getZ() + (dirX * Math.sin(sway) + dirZ * Math.cos(sway)) * desiredDist;
        // Preserve iconic airborne height (+3.0) so the entire model stays crisp & visible above terrain!
        double ny = target.getY() + 3.0 + Math.sin(battleTicks * 0.055) * 0.7;

        Vec3 next = this.position().lerp(new Vec3(nx, ny, nz), 0.06);
        this.setPos(next.x, next.y, next.z);

        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private void tickNormalCombat(ServerLevel sl, LivingEntity target, boolean finale) {
        double ratio = this.getHealth() / this.getMaxHealth();
        if (phaseManager.updateFromHpRatio(ratio)) {
            syncDefenseAttributes();
            clearSubAttacks();
            if (phaseManager.getStage() == BossPhaseManager.Stage.SOUL_WARNING) {
                enterSoulWarning(sl);
                return;
            } else if (phaseManager.getStage() == BossPhaseManager.Stage.SAVE_OVERWRITE_LASER) {
                enterSaveOverwriteLaser(sl);
                return;
            } else if (phaseManager.getStage() == BossPhaseManager.Stage.PELLET_TRAP) {
                enterPelletTrap(sl);
                return;
            }
        }

        // Video mid-battle FILE 2 SAVED -> Ultradense Vine+Shuriken+Pellet -> FILE 2 LOADED rewind combo!
        if (file2ReplayRemaining > 0) {
            file2ReplayDelay--;
            if (file2ReplayDelay <= 0) {
                file2ReplayRemaining--;
                file2ReplayDelay = 30;
                if (file2SavedTargetPos != null && isValidCombatTarget(this, target)
                        && target.position().distanceToSqr(file2SavedTargetPos) < 30 * 30) {
                    Vec3 pulled = target.position().lerp(file2SavedTargetPos, 0.65);
                    target.teleportTo(pulled.x, pulled.y, pulled.z);
                }
                for (ServerPlayer sp : getCombatPlayers(sl)) {
                    ModPackets.sendToPlayer(sp, new S2CSaveLoadBannerPacket("FILE 2 LOADED", true, 26));
                    ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.STATIC_NOISE, 10, 0.85f, ""));
                    ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.SHAKE, 14, 1.15f, ""));
                    ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.COLOR_FLASH, 5, 0.45f, "#FFEE55"));
                }
                sl.playSound(null, blockPosition(), ModSounds.LOAD_SOUND.get(), SoundSource.HOSTILE, 2.2f, 1.0f);
                spawnDeterministicVineAndShurikenSalvo(sl, target, file2Seed);
            }
            return;
        }

        if (!finale && phaseManager.getSoulsCleared() >= 2 && attackTimer == 0 && battleTicks % 80 == 0
                && rng.nextFloat() < 0.38f && snapshotManager.canRewind(battleTicks, ModConfig.MAX_LOAD_REWINDS.get())) {
            snapshotManager.consumeRewind(battleTicks);
            clearSubAttacks();
            file2Seed = rng.nextLong();
            file2SavedTargetPos = target.position();
            file2ReplayRemaining = 2;
            file2ReplayDelay = 30;
            for (ServerPlayer sp : getCombatPlayers(sl)) {
                ModPackets.sendToPlayer(sp, new S2CSaveLoadBannerPacket("FILE 2 SAVED", false, 28));
                ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.COLOR_FLASH, 5, 0.35f, "#FFFFFF"));
            }
            sl.playSound(null, blockPosition(), ModSounds.SAVE_SOUND.get(), SoundSource.HOSTILE, 2.1f, 1.0f);
            spawnDeterministicVineAndShurikenSalvo(sl, target, file2Seed);
            return;
        }

        // Finale: All 6 orbiting Souls shower Survival/Adventure players with green heal sprites (never rival mobs!)
        if (finale && battleTicks % 24 == 0) {
            List<ServerPlayer> combatPlayers = getCombatPlayers(sl);
            if (!combatPlayers.isEmpty()) {
                for (int s = 0; s < 2; s++) {
                    SoulType healSoul = SoulType.byIndex(((battleTicks / 24) * 2 + s) % 6);
                    OmegaProjectileEntity.Kind healKind = OmegaProjectileEntity.healKindForSoul(healSoul);
                    for (ServerPlayer sp : combatPlayers) {
                        double ang = rng.nextDouble() * Math.PI * 2;
                        Vec3 start = sp.position().add(Math.cos(ang) * 6.5, 3.0 + rng.nextDouble() * 1.5, Math.sin(ang) * 6.5);
                        Vec3 vel = sp.getEyePosition().subtract(start).normalize().scale(0.36);
                        spawnBullet(sl, OmegaProjectileEntity.create(sl, this, healKind, start, vel, 5.5f, 0x48FF64, 100, true));
                    }
                }
            }
        }

        // Tick simultaneous sub-attacks (Cycle 3-6 = 2 simultaneous, Finale = 3 simultaneous!)
        if (subTimer1 > 0 && subAttack1 != AttackType.NONE) {
            executeAttackTick(sl, target, subAttack1, subTimer1, finale, true);
            subTimer1--;
            if (subTimer1 == 0) subAttack1 = AttackType.NONE;
        }
        if (subTimer2 > 0 && subAttack2 != AttackType.NONE) {
            executeAttackTick(sl, target, subAttack2, subTimer2, finale, true);
            subTimer2--;
            if (subTimer2 == 0) subAttack2 = AttackType.NONE;
        }

        if (attackTimer > 0) {
            executeAttackTick(sl, target, getCurrentAttack(), attackTimer, finale, false);
            attackTimer--;
            if (attackTimer == 0) {
                setCurrentAttack(AttackType.NONE);
                this.entityData.set(FLAME_ACTIVE, subAttack1 == AttackType.FLAMETHROWER || subAttack2 == AttackType.FLAMETHROWER);
                this.entityData.set(LASER_ACTIVE, false);
                attackCooldown = finale ? 6 : (phaseManager.getSoulsCleared() >= 2 ? 7 : 9);
            }
            return;
        }

        attackCooldown--;
        if (attackCooldown <= 0) {
            startEscalatingComboWave(sl, target, finale);
        }
    }

    private void spawnDeterministicVineAndShurikenSalvo(ServerLevel sl, LivingEntity target, long seed) {
        Random drng = new Random(seed);
        float dmgMul = (float) (double) ModConfig.BOSS_DAMAGE_MULTIPLIER.get();
        Vec3 right = getRightVector();
        Vec3 fwd = getForwardVector();
        for (int i = 0; i < 10; i++) {
            VineSpikeEntity spike = ModEntities.VINE_SPIKE.get().create(sl);
            if (spike != null) {
                double ang = (i / 10.0) * Math.PI + drng.nextDouble() * 0.28;
                Vec3 off = right.scale(Math.cos(ang) * 16.0).add(fwd.scale(Math.sin(ang) * 16.0));
                Vec3 start = target.position().add(off).add(0, 0.7 + drng.nextDouble() * 2.4, 0);
                Vec3 aim = target.position().add(right.scale((drng.nextDouble() - 0.5) * 4.5))
                        .add(0, Math.max(0.5, target.getBbHeight() * 0.5), 0);
                spike.setPos(start.x, start.y, start.z);
                spike.setup(aim.subtract(start), 20.0f * dmgMul, 15, this, i == 0);
                sl.addFreshEntity(spike);
            }
        }
        Vec3 mouthPos = this.position().add(0, 6.5, 0);
        Vec3 toTarget = target.getEyePosition().subtract(mouthPos).normalize();
        for (int side : new int[]{-1, 1}) {
            Vec3 emit = mouthPos.add(right.scale(side * 2.5)).add(0, 2.0, 0);
            for (int k = -4; k <= 4; k++) {
                Vec3 v = rotateY(toTarget, k * 0.13).normalize().scale(0.84);
                spawnBullet(sl, OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SHURIKEN,
                        emit, v, 11.5f * dmgMul, 0xFFFFFF, 90, false));
            }
        }
        spawnPelletRingWave(sl, target, 16, 7.6);
    }

    private void startEscalatingComboWave(ServerLevel sl, LivingEntity target, boolean finale) {
        AttackType[] pool = {
                AttackType.FLAMETHROWER,
                AttackType.SHURIKEN_WAVE,
                AttackType.PELLET_RING,
                AttackType.NUKE_BARRAGE,
                AttackType.VINE_THRUST,
                AttackType.FLYTRAP_INHALE,
                AttackType.CHOMPER_VINE,
                AttackType.FINGER_GUN
        };
        int idx;
        do {
            idx = rng.nextInt(pool.length);
        } while (idx == lastAttackIdx && pool.length > 1);
        lastAttackIdx = idx;
        AttackType main = pool[idx];

        setCurrentAttack(main);
        setTvExpression(rng.nextBoolean() ? TvExpression.REAL_FACE_LAUGH : TvExpression.EVIL_GRIN);
        attackTimer = initializeAttack(sl, target, main, finale, false);

        boolean allowSub1 = finale || phaseManager.getSoulsCleared() >= 2;
        if (allowSub1 && subTimer1 <= 0) {
            AttackType s1 = pickDistinctAttack(pool, main, AttackType.NONE);
            subAttack1 = s1;
            subTimer1 = initializeAttack(sl, target, s1, finale, true);
        }
        if (finale && subTimer2 <= 0) {
            AttackType s2 = pickDistinctAttack(pool, main, subAttack1);
            subAttack2 = s2;
            subTimer2 = initializeAttack(sl, target, s2, true, true);
        }
    }

    private AttackType pickDistinctAttack(AttackType[] pool, AttackType exclude1, AttackType exclude2) {
        for (int tries = 0; tries < 12; tries++) {
            AttackType cand = pool[rng.nextInt(pool.length)];
            if (cand != exclude1 && cand != exclude2) {
                return cand;
            }
        }
        return AttackType.PELLET_RING;
    }

    private int initializeAttack(ServerLevel sl, LivingEntity target, AttackType atk, boolean finale, boolean isSub) {
        float mul = isSub ? 0.78f : (finale ? 0.88f : 1.0f);
        switch (atk) {
            case FLAMETHROWER -> {
                this.entityData.set(FLAME_ACTIVE, true);
                if (!isSub) {
                    sl.playSound(null, blockPosition(), ModSounds.FLAMETHROWER.get(), SoundSource.HOSTILE, 2.0f, 0.9f);
                    broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SHAKE, 14, 0.7f, "");
                }
                return (int) (64 * mul);
            }
            case SHURIKEN_WAVE -> {
                return (int) (68 * mul);
            }
            case PELLET_RING -> {
                spawnPelletRingWave(sl, target, isSub ? 18 : 24, 8.0);
                return (int) (66 * mul);
            }
            case NUKE_BARRAGE -> {
                if (!isSub) {
                    sl.playSound(null, blockPosition(), ModSounds.NUKE_DROP.get(), SoundSource.HOSTILE, 2.1f, 0.95f);
                }
                return (int) (60 * mul);
            }
            case VINE_THRUST -> {
                return (int) (54 * mul);
            }
            case FLYTRAP_INHALE -> {
                if (!isSub) {
                    sl.playSound(null, blockPosition(), ModSounds.FLYTRAP_INHALE.get(), SoundSource.HOSTILE, 2.0f, 0.95f);
                }
                return (int) (64 * mul);
            }
            case CHOMPER_VINE -> {
                spawnChomperVines(sl, isSub ? 4 : (finale ? 9 : 6));
                return (int) (52 * mul);
            }
            case FINGER_GUN -> {
                spawnFingerGunProps(sl, target);
                return (int) (62 * mul);
            }
            default -> {
                return 30;
            }
        }
    }

    private void executeAttackTick(ServerLevel sl, LivingEntity target, AttackType atk, int timer, boolean finale, boolean isSub) {
        float dmgMul = (float) (double) ModConfig.BOSS_DAMAGE_MULTIPLIER.get();
        Vec3 fwd = getForwardVector();
        Vec3 right = getRightVector();
        Vec3 mouthPos = this.position().add(0, 6.5, 0).add(fwd.scale(1.2));
        Vec3 targetCenter = target.position().add(0, target.getBbHeight() * 0.5, 0);
        Vec3 toTarget = targetCenter.subtract(mouthPos).normalize();

        switch (atk) {
            case FLAMETHROWER -> {
                // Multi-target twin scissor-sweeping 3D fire cones pitched directly into the target!
                double sweep1 = Math.sin(timer * 0.25) * 0.36;
                double sweep2 = -sweep1;
                syncBeamAim(toTarget, (float) sweep1);
                double[] sweeps = isSub ? new double[]{sweep1} : new double[]{sweep1, sweep2};
                AABB flameScan = new AABB(this.blockPosition()).inflate(34.0);
                List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class,
                        flameScan, e -> isValidCombatTarget(this, e));
                List<PartEntity> partVictims = sl.getEntitiesOfClass(PartEntity.class, flameScan);
                Set<UUID> flameHitThisTick = new HashSet<>();
                for (double sw : sweeps) {
                    Vec3 dir = rotateY(toTarget, sw).normalize();
                    for (int i = 1; i <= 28; i++) {
                        Vec3 p = mouthPos.add(dir.scale(i));
                        if (i % 2 == 0) {
                            sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 4, 0.5, 0.5, 0.5, 0.04);
                            if (i % 4 == 0) {
                                sl.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 1, 0.35, 0.35, 0.35, 0.03);
                            }
                            for (PartEntity<?> part : partVictims) {
                                if (part.getParent() instanceof LivingEntity parent
                                        && isValidCombatTarget(this, parent)
                                        && part.getBoundingBox().inflate(1.9).contains(p)
                                        && flameHitThisTick.add(parent.getUUID())) {
                                    DamageSource flameSrc = parent.fireImmune() ? damageSources().mobAttack(this) : damageSources().inFire();
                                    part.hurt(flameSrc, 13.0f * dmgMul);
                                    parent.setSecondsOnFire(4);
                                }
                            }
                            for (LivingEntity v : victims) {
                                if (v.getBoundingBox().inflate(1.9).contains(p) && flameHitThisTick.add(v.getUUID())) {
                                    DamageSource flameSrc = v.fireImmune() ? damageSources().mobAttack(this) : damageSources().inFire();
                                    hurtCombatTarget(v, flameSrc, 13.0f * dmgMul);
                                    v.setSecondsOnFire(4);
                                }
                            }
                        }
                    }
                }
                if (timer % (isSub ? 6 : 3) == 0) {
                    for (int side : new int[]{-1, 1}) {
                        Vec3 sp = mouthPos.add(right.scale(side * 5.2)).add(0, -0.8 + (rng.nextDouble() - 0.5) * 2.2, 0);
                        Vec3 v = rotateY(targetCenter.subtract(sp).normalize(), (rng.nextDouble() - 0.5) * 0.25).scale(0.84);
                        spawnBullet(sl, OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.PELLET,
                                sp, v, 11.0f * dmgMul, 0xFFDD66, 80, false));
                    }
                }
            }
            case SHURIKEN_WAVE -> {
                if (timer % (isSub ? 4 : 2) == 0) {
                    if (timer % 8 == 0) {
                        sl.playSound(null, blockPosition(), ModSounds.SHURIKEN.get(), SoundSource.HOSTILE, 1.15f, 1.05f);
                    }
                    double[] eyeX = isSub ? new double[]{-2.4, 2.4} : new double[]{-4.8, -2.1, 2.1, 4.8};
                    for (int e = 0; e < eyeX.length; e++) {
                        int side = eyeX[e] < 0 ? -1 : 1;
                        Vec3 emit = mouthPos.add(right.scale(eyeX[e])).add(0, e == 0 || e == 3 ? 3.2 : 1.8, 0);
                        Vec3 vel = targetCenter.subtract(emit).normalize().scale(0.78);
                        OmegaProjectileEntity s1 = OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SHURIKEN,
                                emit, vel, 11.5f * dmgMul, 0xFFFFFF, 90, false);
                        s1.setSineWave(right, 0.44 * side, 0.30, timer * 0.35 + e * 0.8);
                        spawnBullet(sl, s1);
                    }
                }
                if (timer == 46 || timer == 22) {
                    int spokes = isSub ? 16 : 24;
                    sl.addFreshEntity(OmegaProjectileEntity.createShockwave(sl, this, mouthPos, 0xFFFFFF, 1.5f, 1.05f, 11));
                    for (int i = 0; i < spokes; i++) {
                        double a = (i / (double) spokes) * Math.PI * 2 + (timer == 22 ? 0.14 : 0.0);
                        Vec3 v = right.scale(Math.cos(a) * 0.75).add(0, Math.sin(a) * 0.30, 0).add(fwd.scale(0.45)).normalize().scale(0.84);
                        spawnBullet(sl, OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SHURIKEN,
                                mouthPos, v, 11.5f * dmgMul, 0xFFFFFF, 90, false));
                    }
                }
            }
            case PELLET_RING -> {
                if (timer == 50 || timer == 34 || timer == 18) {
                    spawnPelletRingWave(sl, target, isSub ? 18 : 24, 8.2);
                    if (!isSub) {
                        spawnPelletRingWave(sl, target, 12, 11.2);
                    }
                }
            }
            case NUKE_BARRAGE -> {
                if (timer % (isSub ? 7 : 4) == 0) {
                    int cols = isSub ? 2 : (finale ? 4 : 3);
                    for (int c = 0; c < cols; c++) {
                        FloweyNukeEntity nuke = ModEntities.FLOWEY_NUKE.get().create(sl);
                        if (nuke != null) {
                            double lat = (c - (cols - 1) * 0.5) * 6.0 + (rng.nextDouble() - 0.5) * 3.8;
                            double dep = (rng.nextDouble() - 0.5) * 12.0;
                            Vec3 dropPos = target.position().add(right.scale(lat)).add(fwd.scale(dep));
                            nuke.setPos(dropPos.x, target.getY() + 18.0 + c * 1.8, dropPos.z);
                            nuke.setDamage(22.0f * dmgMul);
                            nuke.setOwnerUuid(this.getUUID());
                            sl.addFreshEntity(nuke);
                        }
                    }
                }
            }
            case VINE_THRUST -> {
                if (timer == 50 || timer == 26 || (finale && timer == 10)) {
                    int count = isSub ? 7 : (finale ? 14 : 11);
                    for (int i = 0; i < count; i++) {
                        VineSpikeEntity spike = ModEntities.VINE_SPIKE.get().create(sl);
                        if (spike != null) {
                            double angle = (i / (double) count) * Math.PI + rng.nextDouble() * 0.25;
                            Vec3 offset = right.scale(Math.cos(angle) * 16.0).add(fwd.scale(Math.sin(angle) * 16.0));
                            Vec3 start = target.position().add(offset).add(0, 0.5 + rng.nextDouble() * 2.8, 0);
                            Vec3 aim = target.position().add(right.scale((rng.nextDouble() - 0.5) * 4.5))
                                    .add(0, Math.max(0.5, target.getBbHeight() * 0.5), 0);
                            spike.setPos(start.x, start.y, start.z);
                            spike.setup(aim.subtract(start), 20.0f * dmgMul, 16, this, i == 0);
                            sl.addFreshEntity(spike);
                        }
                    }
                }
            }
            case FLYTRAP_INHALE -> {
                // Dense buzzing Fly Swarm waves across the arena (no player suction pull!)
                if (timer % 10 == 0) {
                    for (LivingEntity victim : sl.getEntitiesOfClass(LivingEntity.class,
                            new AABB(mouthPos.x - 5, mouthPos.y - 5, mouthPos.z - 5, mouthPos.x + 5, mouthPos.y + 5, mouthPos.z + 5),
                            e -> isValidCombatTarget(this, e))) {
                        hurtCombatTarget(victim, damageSources().mobAttack(this), 19.0f * dmgMul);
                    }
                }
                if (timer % (isSub ? 3 : 2) == 0) {
                    int fliesPerTick = isSub ? 2 : 4;
                    for (int f = 0; f < fliesPerTick; f++) {
                        int side = (f % 2 == 0) ? -1 : 1;
                        Vec3 spawn = target.position()
                                .add(right.scale(-side * (11.5 + rng.nextDouble() * 4.0)))
                                .add(fwd.scale((rng.nextDouble() - 0.5) * 6.5))
                                .add(0, 0.5 + rng.nextDouble() * 2.2, 0);
                        Vec3 aimPoint = targetCenter.add(0, (rng.nextDouble() - 0.5) * 1.4, 0);
                        Vec3 vel = aimPoint.subtract(spawn).normalize().scale(0.72);
                        OmegaProjectileEntity fly = OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.FLY_SWARM,
                                spawn, vel, 11.0f * dmgMul, 0xFFFFFF, 78, false);
                        fly.setSineWave(new Vec3(0, 1, 0), 0.18, 0.45, timer + f * 1.4);
                        spawnBullet(sl, fly);
                    }
                }
            }
            case CHOMPER_VINE -> {
                if (!isSub && timer % 8 == 0) {
                    for (int k = -3; k <= 3; k++) {
                        Vec3 v = rotateY(toTarget, k * 0.16).normalize().scale(0.78);
                        spawnBullet(sl, OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.PELLET,
                                mouthPos, v, 10.5f * dmgMul, 0x88FF66, 80, false));
                    }
                }
            }
            case FINGER_GUN -> {
                if (timer % (isSub ? 3 : 2) == 0) {
                    if (timer % 6 == 0) {
                        sl.playSound(null, blockPosition(), ModSounds.FINGER_GUN.get(), SoundSource.HOSTILE, 1.15f, 1.15f);
                    }
                    int rows = isSub ? 2 : 3;
                    for (int side : new int[]{-1, 1}) {
                        for (int row = 0; row < rows; row++) {
                            double yOff = 0.65 + row * 1.15 + Math.sin(timer * 0.35 + row) * 0.25;
                            double zOff = Math.cos(timer * 0.25 + row * 2.0) * 2.8;
                            Vec3 origin = target.position().add(right.scale(side * 13.5)).add(fwd.scale(zOff)).add(0, yOff, 0);
                            Vec3 vel = right.scale(-side * 1.05).add(0, (rng.nextDouble() - 0.5) * 0.06, 0);
                            spawnBullet(sl, OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.DAISY_PETAL,
                                    origin, vel, 11.5f * dmgMul, 0xFFFFFF, 55, false));
                            if (timer % 4 == 0) {
                                sl.sendParticles(ParticleTypes.FLAME, origin.x, origin.y, origin.z, 2, 0.2, 0.2, 0.2, 0.04);
                            }
                        }
                    }
                }
            }
            default -> {}
        }
    }

    private void spawnPelletRingWave(ServerLevel sl, LivingEntity target, int count, double radius) {
        if (target == null) return;
        sl.playSound(null, target.blockPosition(), ModSounds.PELLET.get(), SoundSource.HOSTILE, 1.35f, 1.0f);
        float dmgMul = (float) (double) ModConfig.BOSS_DAMAGE_MULTIPLIER.get();
        double centerYOff = Math.max(0.5, target.getBbHeight() * 0.5);
        sl.addFreshEntity(OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.RED_CIRCLE_PROP,
                target.position(), Vec3.ZERO, 0f, 0xFF2828, 22, false).withScale((float) (radius * 0.85)));
        for (int i = 0; i < count; i++) {
            double ang = (i / (double) count) * Math.PI * 2;
            Vec3 pos = target.position().add(Math.cos(ang) * radius, centerYOff + (i % 2) * 0.45, Math.sin(ang) * radius);
            OmegaProjectileEntity p = OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.PELLET,
                    pos, Vec3.ZERO, 11.5f * dmgMul, 0xFFFFFF, 78, false);
            p.setConvergeTarget(target.getX(), target.getY() + centerYOff, target.getZ(), 16, 1.08f);
            spawnBullet(sl, p);
        }
    }

    private void spawnChomperVines(ServerLevel sl, int count) {
        Vec3 right = getRightVector();
        for (int i = 0; i < count; i++) {
            ChomperVineEntity c = ModEntities.CHOMPER_VINE.get().create(sl);
            if (c != null) {
                float side = (i % 2 == 0) ? -1.0f : 1.0f;
                Vec3 start = this.position().add(right.scale(side * (4.0 + i * 1.1))).add(0, 3.2 + (i % 3) * 1.4, 0);
                c.setPos(start.x, start.y, start.z);
                c.setAnchorBoss(this.getId(), side, i * 1.35f);
                sl.addFreshEntity(c);
            }
        }
    }

    private void spawnFingerGunProps(ServerLevel sl, LivingEntity target) {
        for (int side : new int[]{-1, 1}) {
            for (int row = 0; row < 3; row++) {
                Vec3 pos = target.position().add(getRightVector().scale(side * 14.0)).add(0, 0.85 + row * 1.25, 0);
                OmegaProjectileEntity fg = OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.FINGER_PROP,
                        pos, Vec3.ZERO, 0f, 0xFFFFFF, 64, false);
                if (fg != null) {
                    fg.setTrackTarget(target.getUUID(), this.getUUID(), side * 14.0, 0.85 + row * 1.25, 0.0, true);
                    sl.addFreshEntity(fg);
                }
            }
        }
    }

    private void discardActiveSoulProps(ServerLevel sl) {
        for (UUID id : activeSoulPropUuids) {
            Entity e = sl.getEntity(id);
            if (e != null) {
                e.discard();
            }
        }
        activeSoulPropUuids.clear();
    }

    private void enterSoulWarning(ServerLevel sl) {
        SoulType soul = phaseManager.getActiveSoul();
        actSpawnedThisSoul = false;
        soulPropsSpawned = false;
        discardActiveSoulProps(sl);
        clearSubAttacks();
        this.entityData.set(FLAME_ACTIVE, false);
        this.entityData.set(LASER_ACTIVE, false);
        setCurrentAttack(AttackType.NONE);
        setTvExpression(TvExpression.warningFor(soul));
        broadcastBgm(sl, S2CBgmControlPacket.Track.SOUL);
        String hex = String.format("#%06X", soul.getRgb());
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SOUL_WARNING_BANNER, 52, 1.0f,
                hex + "|WARNING!!  " + soul.getJaName() + "のソウル戦 (" + (phaseManager.getCurrentCycle() + 1) + "/6)");
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.COLOR_FLASH, 12, 0.65f, hex);
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SHAKE, 26, 0.95f, "");
        sl.playSound(null, blockPosition(), ModSounds.WARNING_ALARM.get(), SoundSource.HOSTILE, 2.3f, 1.0f);
    }

    private void tickSoulWarning(ServerLevel sl, LivingEntity target) {
        if (phaseManager.getStageTicks() >= 48) {
            phaseManager.beginSoulAttack();
            broadcastOverlay(sl, S2CBossOverlayPacket.Kind.STATIC_NOISE, 14, 0.9f, "");
            sl.playSound(null, blockPosition(), ModSounds.STATIC_NOISE.get(), SoundSource.HOSTILE, 1.6f, 1.0f);
        }
    }

    private void tickSoulPhase(ServerLevel sl, LivingEntity target) {
        SoulType soul = phaseManager.getActiveSoul();
        setTvExpression(TvExpression.warningFor(soul));
        int t = phaseManager.getStageTicks();
        Vec3 right = getRightVector();
        Vec3 fwd = getForwardVector();

        if (!soulPropsSpawned) {
            soulPropsSpawned = true;
            spawnSoulStageProps(sl, target, soul, right, fwd);
        }

        // Pure Mob Battle auto-clear after 8 seconds (160 ticks) so Mob Battles show full Soul spectacle & never softlock!
        boolean pureMobBattle = !(target instanceof Player) && !hasSurvivalPlayerParticipants(sl);
        if (pureMobBattle && t >= 160) {
            onActHelpActivated(target);
            return;
        }

        // Spawn glowing ACT / HELP button after 5.0 seconds (100 ticks)
        if (t >= 100) {
            boolean needAct = !actSpawnedThisSoul;
            if (!needAct && t % 20 == 0) {
                AABB arena = new AABB(blockPosition()).inflate(80.0);
                needAct = sl.getEntitiesOfClass(ActButtonEntity.class, arena).isEmpty();
            }
            if (needAct) {
                actSpawnedThisSoul = true;
                ActButtonEntity act = ModEntities.ACT_BUTTON.get().create(sl);
                if (act != null) {
                    double ang = rng.nextDouble() * Math.PI * 2;
                    Vec3 pos = new Vec3(target.getX() + Math.cos(ang) * 7.8, target.getY() + 1.4, target.getZ() + Math.sin(ang) * 7.8);
                    act.setPos(pos.x, pos.y, pos.z);
                    act.setOwnerBoss(this.getUUID());
                    act.setSoulIndex(soul.ordinal());
                    sl.addFreshEntity(act);
                    sl.addFreshEntity(OmegaProjectileEntity.createShockwave(sl, this, pos, 0xFFCC33, 1.4f, 0.9f, 12));
                }
                broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SUBTITLE, 80, 1.0f, "§6★ 周囲に出現した [ACT] ボタンに触れるか叩いて助けを呼べ！");
                broadcastOverlay(sl, S2CBossOverlayPacket.Kind.COLOR_FLASH, 6, 0.4f, "#FFCC33");
            }
        }

        float dmgMul = (float) (double) ModConfig.BOSS_DAMAGE_MULTIPLIER.get();
        switch (soul) {
            case CYAN -> {
                Vec3 tgtMid = target.position().add(0, target.getBbHeight() * 0.5, 0);
                if (t % 10 == 0) {
                    sl.playSound(null, target.blockPosition(), ModSounds.SOUL_KNIFE.get(), SoundSource.HOSTILE, 1.05f, 1.0f);
                    for (int gx = -5; gx <= 5; gx++) {
                        Vec3 p = target.position().add(right.scale(gx * 2.2)).add(fwd.scale(-9.0)).add(0, 6.5, 0);
                        Vec3 targetLane = tgtMid.add(right.scale(gx * 1.4));
                        Vec3 thrust = targetLane.subtract(p).normalize().scale(0.82);
                        OmegaProjectileEntity k = OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_KNIFE,
                                p, Vec3.ZERO, 12.0f * dmgMul, 0x80FFFF, 78, false);
                        k.setKnifeGridSnap(12, thrust);
                        spawnBullet(sl, k);
                    }
                }
                if (t % 18 == 9) {
                    for (int side : new int[]{-1, 1}) {
                        for (int h = 0; h < 3; h++) {
                            Vec3 p = target.position().add(right.scale(side * 11.0)).add(0, 0.8 + h * 1.2, (rng.nextDouble() - 0.5) * 4.5);
                            OmegaProjectileEntity k = OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_KNIFE,
                                    p, Vec3.ZERO, 12.0f * dmgMul, 0x44FFFF, 75, false);
                            k.setKnifeGridSnap(10, right.scale(-side * 0.88));
                            spawnBullet(sl, k);
                        }
                    }
                }
            }
            case ORANGE -> {
                if (t % 12 == 0) {
                    sl.playSound(null, target.blockPosition(), ModSounds.SOUL_GLOVE.get(), SoundSource.HOSTILE, 1.05f, 1.0f);
                    int gap = rng.nextInt(14);
                    double centerShift = ((t / 12) % 3 - 1) * 3.2;
                    Vec3 center = target.position().add(right.scale(centerShift)).add(0, Math.max(0.55, target.getBbHeight() * 0.5), 0);
                    double spinDir = ((t / 12) % 2 == 0) ? 0.095 : -0.095;
                    for (int i = 0; i < 14; i++) {
                        if (i == gap || i == (gap + 1) % 14) continue;
                        double a = (i / 14.0) * Math.PI * 2;
                        Vec3 p = center.add(Math.cos(a) * 10.5, 0, Math.sin(a) * 10.5);
                        OmegaProjectileEntity g = OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_GLOVE,
                                p, Vec3.ZERO, 12.0f * dmgMul, 0xFFCC88, 86, false);
                        g.setOrbitShrink(center.x, center.y, center.z, a, 10.5, spinDir, 0.125, Vec3.ZERO);
                        spawnBullet(sl, g);
                    }
                }
            }
            case BLUE -> {
                if (t % 3 == 0) {
                    for (int zLane : new int[]{-3, 3}) {
                        Vec3 starPos = target.position().add(right.scale(-13.5)).add(fwd.scale(zLane)).add(0, 0.45, 0);
                        sl.addFreshEntity(OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_STAR_PROP,
                                starPos, right.scale(0.58), 0f, 0x77BBFF, 54, false).withScale(0.85f));
                    }
                }
                if (t % 5 == 0) {
                    if (t % 10 == 0) {
                        sl.playSound(null, target.blockPosition(), ModSounds.SOUL_SHOE.get(), SoundSource.HOSTILE, 1.0f, 1.0f);
                    }
                    int side = (t / 5) % 2 == 0 ? -1 : 1;
                    for (int tier = 0; tier < 2; tier++) {
                        Vec3 shoePos = target.position()
                                .add(right.scale(side * 13.0))
                                .add(fwd.scale((rng.nextDouble() - 0.5) * 6.5))
                                .add(0, 3.2 + tier * 2.8, 0);
                        spawnBullet(sl, OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_SHOE,
                                shoePos, right.scale(-side * 0.56).add(0, -0.08, 0), 12.5f * dmgMul, 0x99CCFF, 76, false));
                    }
                }
            }
            case PURPLE -> {
                if (t % 3 == 0) {
                    if (t % 9 == 0) {
                        sl.playSound(null, target.blockPosition(), ModSounds.SOUL_NOTE.get(), SoundSource.HOSTILE, 1.0f, 0.9f);
                    }
                    for (int side : new int[]{-1, 1}) {
                        Vec3 p = target.position()
                                .add(right.scale(side * 12.0))
                                .add(fwd.scale((rng.nextDouble() - 0.5) * 7.0))
                                .add(0, 0.75 + rng.nextDouble() * 3.0, 0);
                        spawnBullet(sl, OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_WORD_BAD,
                                p, right.scale(-side * 0.62), 12.0f * dmgMul, 0xDD77FF, 76, false));
                    }
                }
            }
            case GREEN -> {
                if (t % 2 == 0) {
                    if (t % 10 == 0) {
                        sl.playSound(null, target.blockPosition(), ModSounds.SOUL_PAN.get(), SoundSource.HOSTILE, 1.05f, 1.0f);
                    }
                    int activeIdx = (t / 2) % Math.max(1, activeSoulPropUuids.size());
                    Vec3 fireOrigin = target.position().add(right.scale((activeIdx - 1) * 5.6)).add(0, 6.4, 0);

                    if (!activeSoulPropUuids.isEmpty()) {
                        Entity panEnt = sl.getEntity(activeSoulPropUuids.get(activeIdx));
                        if (panEnt instanceof OmegaProjectileEntity pan) {
                            float tilt = ((t / 2) % 2 == 0) ? 26.0f : -26.0f;
                            pan.triggerActionFlash(6, tilt);
                            fireOrigin = pan.position().add(0, -0.7, 0);
                            sl.sendParticles(ParticleTypes.FLAME, fireOrigin.x, fireOrigin.y, fireOrigin.z, 8, 1.6, 0.3, 1.2, 0.08);
                            sl.sendParticles(ParticleTypes.LAVA, fireOrigin.x, fireOrigin.y, fireOrigin.z, 3, 1.2, 0.2, 1.0, 0.12);
                            if (t % 12 == 0) {
                                sl.addFreshEntity(OmegaProjectileEntity.createShockwave(sl, this, fireOrigin, 0xFF9922, 1.0f, 0.65f, 9));
                            }
                        }
                    }

                    for (int k = 0; k < 3; k++) {
                        Vec3 spawnPos = fireOrigin.add((rng.nextDouble() - 0.5) * 3.0, -0.2, (rng.nextDouble() - 0.5) * 2.2);
                        Vec3 vel = new Vec3((rng.nextDouble() - 0.5) * 0.36, -0.28 - rng.nextDouble() * 0.14, (rng.nextDouble() - 0.5) * 0.36);
                        spawnBullet(sl, OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_FIRE_DROP,
                                spawnPos, vel, 12.0f * dmgMul, 0xFFCC77, 92, false));
                    }
                }
            }
            case YELLOW -> {
                if (t % 7 == 0) {
                    sl.playSound(null, target.blockPosition(), ModSounds.SOUL_REVOLVER.get(), SoundSource.HOSTILE, 1.35f, 1.05f);
                    Vec3 origin = this.position().add(0, 8.5, 0).add(fwd.scale(3.0));
                    if (!activeSoulPropUuids.isEmpty()) {
                        Entity revEnt = sl.getEntity(activeSoulPropUuids.get(0));
                        if (revEnt instanceof OmegaProjectileEntity rev) {
                            rev.triggerActionFlash(5, rev.getRollDeg());
                            origin = rev.position();
                        }
                    }
                    for (int b = -1; b <= 1; b++) {
                        Vec3 aimPos = target.position().add(right.scale(b * 2.2)).add(0, Math.max(0.55, target.getBbHeight() * 0.5), 0);
                        sl.addFreshEntity(OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_RETICLE_PROP,
                                aimPos, Vec3.ZERO, 0f, 0xFF2222, 14, false));
                        Vec3 v = aimPos.subtract(origin).normalize().scale(1.18);
                        spawnBullet(sl, OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_REVOLVER_BULLET,
                                origin, v, 13.0f * dmgMul, 0xFFEE66, 72, false));
                    }
                    sl.sendParticles(ParticleTypes.END_ROD, origin.x, origin.y, origin.z, 8, 0.5, 0.5, 0.5, 0.14);
                }
            }
        }
    }

    private void spawnSoulStageProps(ServerLevel sl, LivingEntity target, SoulType soul, Vec3 right, Vec3 fwd) {
        discardActiveSoulProps(sl);
        switch (soul) {
            case PURPLE -> {
                for (int side : new int[]{-1, 1}) {
                    for (int row = 0; row < 3; row++) {
                        double offR = side * 12.8;
                        double offY = 1.6 + row * 3.6;
                        Vec3 p = target.position().add(right.scale(offR)).add(0, offY, 0);
                        OmegaProjectileEntity nb = OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_NOTEBOOK_PROP,
                                p, Vec3.ZERO, 0f, 0xEEAAFF, PERSISTENT_PROP_TICKS, false);
                        if (nb != null) {
                            nb.setTrackTarget(target.getUUID(), this.getUUID(), offR, offY, 0.0, true);
                            sl.addFreshEntity(nb);
                            activeSoulPropUuids.add(nb.getUUID());
                        }
                    }
                }
            }
            case GREEN -> {
                for (int i = -1; i <= 1; i++) {
                    double offR = i * 5.6;
                    Vec3 p = target.position().add(right.scale(offR)).add(0, 7.0, 0);
                    OmegaProjectileEntity pan = OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_PAN_PROP,
                            p, Vec3.ZERO, 0f, 0xFFFFFF, PERSISTENT_PROP_TICKS, false);
                    if (pan != null) {
                        pan.setTrackTarget(target.getUUID(), this.getUUID(), offR, 7.0, 0.0, true);
                        sl.addFreshEntity(pan);
                        activeSoulPropUuids.add(pan.getUUID());
                    }
                }
            }
            case YELLOW -> {
                Vec3 p = this.position().add(0, 8.5, 0).add(fwd.scale(3.2));
                OmegaProjectileEntity rev = OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.SOUL_REVOLVER_PROP,
                        p, Vec3.ZERO, 0f, 0xFFEE88, PERSISTENT_PROP_TICKS, false);
                if (rev != null) {
                    rev.setTrackTarget(this.getUUID(), this.getUUID(), 0.0, 8.5, 3.2, true);
                    sl.addFreshEntity(rev);
                    activeSoulPropUuids.add(rev.getUUID());
                }
            }
            default -> {}
        }
    }

    public void onActHelpActivated(@Nullable Entity activator) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        SoulType clearedSoul = phaseManager.getActiveSoul();

        discardActiveSoulProps(sl);
        AABB actBox = new AABB(blockPosition()).inflate(80.0);
        for (ActButtonEntity act : sl.getEntitiesOfClass(ActButtonEntity.class, actBox)) {
            act.discard();
        }

        Vec3 burstPos = activator != null ? activator.position().add(0, 1.0, 0) : this.position().add(0, 4.0, 0);
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.COLOR_FLASH, 14, 0.72f, "#44FF66");
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SHAKE, 14, 0.85f, "");
        sl.addFreshEntity(OmegaProjectileEntity.createShockwave(sl, this, burstPos, 0x44FF66, 2.0f, 1.4f, 15));

        List<ServerPlayer> combatPlayers = getCombatPlayers(sl);
        boolean playerFight = !combatPlayers.isEmpty() || (activator instanceof Player p && !p.isCreative() && !p.isSpectator());

        AABB arena = new AABB(blockPosition()).inflate(64);
        for (OmegaProjectileEntity proj : sl.getEntitiesOfClass(OmegaProjectileEntity.class, arena)) {
            if (proj.getKind() != OmegaProjectileEntity.Kind.SHOCKWAVE_RING_PROP) {
                if (playerFight) {
                    proj.convertToSoulHeal(clearedSoul);
                } else {
                    // Pure Mob Battle: clear hostile projectiles cleanly without healing rival mobs!
                    proj.discard();
                }
            }
        }

        if (playerFight) {
            OmegaProjectileEntity.Kind healKind = OmegaProjectileEntity.healKindForSoul(clearedSoul);
            for (ServerPlayer sp : combatPlayers) {
                for (int i = 0; i < 14; i++) {
                    double ang = (i / 14.0) * Math.PI * 2;
                    double rad = 4.0 + (i % 3) * 2.5;
                    Vec3 start = sp.position().add(Math.cos(ang) * rad, 3.5 + (i % 4) * 1.1, Math.sin(ang) * rad);
                    Vec3 vel = sp.getEyePosition().subtract(start).normalize().scale(0.35);
                    spawnBullet(sl, OmegaProjectileEntity.create(sl, this, healKind, start, vel, 5.5f, 0x48FF64, 100, true));
                }
            }
        }

        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SUBTITLE, 70, 1.0f,
                "§a* You called for help... §e(" + clearedSoul.getJaName() + "の魂が力を貸してくれた！)");
        sl.playSound(null, blockPosition(), ModSounds.HEAL_CHIME.get(), SoundSource.PLAYERS, 2.0f, 1.0f);

        phaseManager.completeSoulPhase();
        syncDefenseAttributes();
        // Only buff/heal Survival/Adventure players (never rival mobs in Mob Battles!)
        for (ServerPlayer sp : combatPlayers) {
            SoulBuffManager.applySoulBuffs(sp, phaseManager.getSoulsCleared(), phaseManager.getStage() == BossPhaseManager.Stage.FINALE);
            sp.heal(8.0f);
        }

        if (phaseManager.getStage() == BossPhaseManager.Stage.FINALE) {
            enterFinale(sl);
        } else {
            setTvExpression(TvExpression.PAIN_DAMAGE);
            hurtFlashTicks = 30;
            this.entityData.set(HURT_FLASH, true);
            broadcastBgm(sl, S2CBgmControlPacket.Track.NORMAL);
        }
        syncPhaseState();
    }

    private void enterSaveOverwriteLaser(ServerLevel sl) {
        clearSubAttacks();
        setCurrentAttack(AttackType.HYPER_LASER);
        setTvExpression(TvExpression.TROLL_IDIOT);
        this.entityData.set(LASER_ACTIVE, true);
        float healRatio = (float) (double) ModConfig.SAVE_OVERWRITE_HEAL_RATIO.get();
        this.setHealth(Math.min(this.getMaxHealth(), this.getMaxHealth() * healRatio));
        for (ServerPlayer sp : getCombatPlayers(sl)) {
            ModPackets.sendToPlayer(sp, new S2CSaveLoadBannerPacket("FILE 3 SAVED", false, 55));
            ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.SUBTITLE, 55, 1.0f, "§c* You IDIOT. (HPが上書き回復された！)"));
            ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.SHAKE, 96, 1.45f, ""));
            ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.COLOR_FLASH, 10, 0.72f, "#AAFFFF"));
        }
        sl.playSound(null, blockPosition(), ModSounds.SAVE_SOUND.get(), SoundSource.HOSTILE, 2.2f, 0.85f);
        sl.playSound(null, blockPosition(), ModSounds.HYPER_LASER.get(), SoundSource.HOSTILE, 2.6f, 0.95f);
    }

    private void tickSaveOverwriteLaser(ServerLevel sl, LivingEntity target) {
        int t = phaseManager.getStageTicks();
        float dmgMul = (float) (double) ModConfig.BOSS_DAMAGE_MULTIPLIER.get();
        this.entityData.set(LASER_ACTIVE, true);
        Vec3 fwd = getForwardVector();
        Vec3 mouth = this.position().add(0, 6.5, 0).add(fwd.scale(1.2));
        Vec3 targetCenter = target.position().add(0, target.getBbHeight() * 0.5, 0);
        Vec3 aimDir = targetCenter.subtract(mouth).normalize();
        syncBeamAim(aimDir, 0.0f);

        if (t % 4 == 0) {
            int pulseColor = switch ((t / 4) % 4) {
                case 0 -> 0x66FFFF;
                case 1 -> 0xFF66FF;
                case 2 -> 0xFFFF66;
                default -> 0xFFFFFF;
            };
            Vec3 ringPos = mouth.add(aimDir.scale(4.0 + ((t * 3) % 28)));
            sl.addFreshEntity(OmegaProjectileEntity.createShockwave(sl, this, ringPos, pulseColor, 2.4f, 1.15f, 10));
        }

        // Multi-target Hyper Laser beam pitched directly into the target (hits ALL combat players, mobs & multipart bosses!)
        AABB laserScan = new AABB(this.blockPosition()).inflate(44.0);
        List<LivingEntity> victims = (t % 5 == 0)
                ? sl.getEntitiesOfClass(LivingEntity.class, laserScan, e -> isValidCombatTarget(this, e))
                : Collections.emptyList();
        List<PartEntity> partVictims = (t % 5 == 0)
                ? sl.getEntitiesOfClass(PartEntity.class, laserScan)
                : Collections.emptyList();
        Set<UUID> laserHitThisTick = (t % 5 == 0) ? new HashSet<>() : Collections.emptySet();

        for (int i = 1; i <= 40; i++) {
            Vec3 p = mouth.add(aimDir.scale(i));
            if (i % 2 == 0) {
                sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 3, 1.2, 1.2, 1.2, 0.04);
                if (i % 4 == 0) {
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 3, 1.4, 1.4, 1.4, 0.1);
                }
                if (!partVictims.isEmpty()) {
                    for (PartEntity<?> part : partVictims) {
                        if (part.getParent() instanceof LivingEntity parent
                                && isValidCombatTarget(this, parent)
                                && part.getBoundingBox().inflate(2.6).contains(p)
                                && laserHitThisTick.add(parent.getUUID())) {
                            part.hurt(damageSources().mobAttack(this), 24.0f * dmgMul);
                        }
                    }
                }
                if (!victims.isEmpty()) {
                    for (LivingEntity v : victims) {
                        if (v.getBoundingBox().inflate(2.6).contains(p) && laserHitThisTick.add(v.getUUID())) {
                            hurtCombatTarget(v, damageSources().mobAttack(this), 24.0f * dmgMul);
                        }
                    }
                }
            }
        }

        if (t == 32 || t == 64) {
            setTvExpression(TvExpression.EVIL_GRIN);
            for (ServerPlayer sp : getCombatPlayers(sl)) {
                ModPackets.sendToPlayer(sp, new S2CSaveLoadBannerPacket("FILE 3 LOADED", true, 30));
                ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.GLITCH_CRASH_FLASH, 10, 1.0f, ""));
                ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.COLOR_FLASH, 8, 0.78f, "#FFFFFF"));
                ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.SHAKE, 26, 1.55f, ""));
            }
            sl.addFreshEntity(OmegaProjectileEntity.createShockwave(sl, this, mouth.add(aimDir.scale(6.0)), 0xFFFFFF, 2.8f, 1.6f, 12));
            sl.playSound(null, blockPosition(), ModSounds.LOAD_SOUND.get(), SoundSource.HOSTILE, 2.2f, 0.9f);
            sl.playSound(null, blockPosition(), ModSounds.HYPER_LASER.get(), SoundSource.HOSTILE, 2.5f, 1.0f);
        }
        if (t >= 96) {
            this.entityData.set(LASER_ACTIVE, false);
            setCurrentAttack(AttackType.NONE);
            phaseManager.completeSaveOverwriteLaser();
            broadcastBgm(sl, S2CBgmControlPacket.Track.NORMAL);
        }
    }

    private void enterFinale(ServerLevel sl) {
        this.setHealth(this.getMaxHealth()); // Full 9999 HP Finale with DEFENSE = 0!
        syncDefenseAttributes();
        setTvExpression(TvExpression.PANIC_NO);
        broadcastBgm(sl, S2CBgmControlPacket.Track.FINALE);
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SUBTITLE, 100, 1.0f,
                "§a* Flowey's DEFENSE dropped to 0! §e全6ソウルがビーコンLv2祝福を付与！");
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.COLOR_FLASH, 16, 0.8f, "#FFEE66");
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SHAKE, 25, 1.1f, "");
        sl.playSound(null, blockPosition(), ModSounds.ACT_HELP.get(), SoundSource.PLAYERS, 2.4f, 1.15f);

        if (!finaleSoulsSpawned) {
            finaleSoulsSpawned = true;
            for (ServerPlayer sp : getCombatPlayers(sl)) {
                SoulBuffManager.applySoulBuffs(sp, 6, true);
                for (int i = 0; i < 6; i++) {
                    OrbitingSoulEntity.spawn(sl, SoulType.byIndex(i), sp.getUUID(),
                            (float) (i * Math.PI / 3.0), 3.0f, 20 * 240);
                }
            }
        }
    }

    private void enterPelletTrap(ServerLevel sl) {
        if (pelletTrapEntered || killedByCommand) return;
        pelletTrapEntered = true;
        clearSubAttacks();
        discardActiveSoulProps(sl);
        phaseManager.startPelletTrap();
        this.setHealth(1.0f);
        this.entityData.set(FLAME_ACTIVE, false);
        this.entityData.set(LASER_ACTIVE, false);
        setCurrentAttack(AttackType.PELLET_TRAP);
        setTvExpression(TvExpression.EVIL_GRIN);
        syncPhaseState();
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SUBTITLE, 75, 1.0f, "§c* Call for help... But nobody came. (LOAD FAILED!)");
        sl.playSound(null, blockPosition(), ModSounds.LAUGH.get(), SoundSource.HOSTILE, 2.5f, 0.85f);

        // Surround combat players OR rival mob with 32 closing white pellets!
        List<LivingEntity> trapTargets = new ArrayList<>(getCombatPlayers(sl));
        if (trapTargets.isEmpty() && activeCombatTarget != null && activeCombatTarget.isAlive()) {
            trapTargets.add(activeCombatTarget);
        }
        for (LivingEntity ent : trapTargets) {
            if (ent instanceof ServerPlayer sp) {
                ModPackets.sendToPlayer(sp, new S2CSaveLoadBannerPacket("LOAD FAILED", true, 55));
            }
            for (int i = 0; i < 32; i++) {
                double ang = (i / 32.0) * Math.PI * 2;
                Vec3 pos = ent.position().add(Math.cos(ang) * 8.0, 1.1, Math.sin(ang) * 8.0);
                OmegaProjectileEntity p = OmegaProjectileEntity.create(sl, this, OmegaProjectileEntity.Kind.PELLET,
                        pos, Vec3.ZERO, 0.0f, 0xFFFFFF, 75, false).withScale(0.75f);
                p.setOrbitShrink(ent.getX(), ent.getY() + 1.1, ent.getZ(), ang, 8.0, 0.045, 0.095, Vec3.ZERO);
                sl.addFreshEntity(p);
            }
        }
    }

    private void tickPelletTrap(ServerLevel sl, LivingEntity target) {
        if (phaseManager.getStageTicks() >= 65) {
            phaseManager.startSoulRevolt();
            setTvExpression(TvExpression.PANIC_NO);
            AABB arena = new AABB(blockPosition()).inflate(56);
            boolean playerFight = hasSurvivalPlayerParticipants(sl);
            for (OmegaProjectileEntity proj : sl.getEntitiesOfClass(OmegaProjectileEntity.class, arena)) {
                if (playerFight) {
                    proj.convertToSoulHeal(SoulType.GREEN);
                } else {
                    proj.discard();
                }
            }
            for (int i = 0; i < 6; i++) {
                OrbitingSoulEntity.spawn(sl, SoulType.byIndex(i), this.getUUID(),
                        (float) (i * Math.PI / 3.0), 6.0f, 100);
            }
            sl.addFreshEntity(OmegaProjectileEntity.createShockwave(sl, this, this.position().add(0, 6.0, 0),
                    0xFFFFFF, 3.0f, 1.8f, 18));
            sl.playSound(null, blockPosition(), ModSounds.SOUL_REVOLT.get(), SoundSource.HOSTILE, 2.5f, 1.0f);
            for (ServerPlayer sp : getCombatPlayers(sl)) {
                ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.GLITCH_CRASH_FLASH, 60, 1.0f, "NO!! NO!! STOP IT!!"));
                ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.SHAKE, 55, 1.4f, ""));
            }
        }
    }

    private void tickSoulRevolt(ServerLevel sl, LivingEntity target) {
        int t = phaseManager.getStageTicks();
        if (t == 55) {
            setTvExpression(TvExpression.WHITE_OUT);
            for (ServerPlayer sp : getCombatPlayers(sl)) {
                ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.WHITE_OUT, 65, 1.0f, ""));
            }
        }
        if (t >= 95) {
            phaseManager.markDefeated();
            if (hasSurvivalPlayerParticipants(sl)) {
                spawnWeakenedChoiceFlowey();
                bossEvent.removeAllPlayers();
                this.discard();
            } else {
                // Pure Mob Battle Victory: explosive official KO death (no weakened GUI waiting for players!)
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 6.0, getZ(), 6, 3.5, 3.5, 3.5, 0.0);
                sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 6.0, getZ(), 48, 4.0, 4.0, 4.0, 0.25);
                sl.addFreshEntity(OmegaProjectileEntity.createShockwave(sl, this, this.position().add(0, 5.0, 0),
                        0xFFFFFF, 3.5f, 2.2f, 20));
                sl.playSound(null, blockPosition(), ModSounds.NUKE_EXPLODE.get(), SoundSource.HOSTILE, 2.6f, 0.75f);
                stopBgmForAllParticipants(sl);
                cleanupBattleEntities(sl);
                bossEvent.removeAllPlayers();
                this.setHealth(0.0f);
                super.die(lastCombatDamageSource != null ? lastCombatDamageSource : damageSources().generic());
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    private void spawnWeakenedChoiceFlowey() {
        if (!(this.level() instanceof ServerLevel sl)) return;
        spawnedWeakenedEnding = true;
        WildFloweyEntity wf = ModEntities.WILD_FLOWEY.get().create(sl);
        if (wf != null) {
            List<ServerPlayer> combatPlayers = getCombatPlayers(sl);
            Player nearest = combatPlayers.isEmpty() ? sl.getNearestPlayer(this, 64) : combatPlayers.get(0);
            double x = nearest != null ? nearest.getX() + 3 : getX();
            double y = nearest != null ? nearest.getY() : getY() - 2;
            double z = nearest != null ? nearest.getZ() + 3 : getZ();
            wf.moveTo(x, y, z, 0, 0);
            wf.setWeakenedChoiceMode(true);
            sl.addFreshEntity(wf);
            for (ServerPlayer sp : combatPlayers) {
                ModPackets.sendToPlayer(sp, new S2CBgmControlPacket(S2CBgmControlPacket.Track.GAMEOVER_MERCY));
                ModPackets.sendToPlayer(sp, new S2CChoiceGuiPacket(wf.getId()));
            }
        }
    }

    private void cleanupBattleEntities(ServerLevel sl) {
        discardActiveSoulProps(sl);
        AABB arena = new AABB(this.blockPosition()).inflate(108.0);
        for (OmegaProjectileEntity e : sl.getEntitiesOfClass(OmegaProjectileEntity.class, arena)) {
            e.discard();
        }
        for (FloweyNukeEntity e : sl.getEntitiesOfClass(FloweyNukeEntity.class, arena)) {
            e.discard();
        }
        for (VineSpikeEntity e : sl.getEntitiesOfClass(VineSpikeEntity.class, arena)) {
            e.discard();
        }
        for (ChomperVineEntity e : sl.getEntitiesOfClass(ChomperVineEntity.class, arena)) {
            e.discard();
        }
        for (ActButtonEntity e : sl.getEntitiesOfClass(ActButtonEntity.class, arena)) {
            e.discard();
        }
        for (OrbitingSoulEntity e : sl.getEntitiesOfClass(OrbitingSoulEntity.class, arena)) {
            e.discard();
        }
    }

    private void stopBgmForAllParticipants(ServerLevel sl) {
        Set<ServerPlayer> targets = new HashSet<>(bossEvent.getPlayers());
        targets.addAll(sl.getPlayers(p -> p.distanceToSqr(this) < 128 * 128));
        for (UUID id : participants) {
            ServerPlayer sp = sl.getServer().getPlayerList().getPlayer(id);
            if (sp != null) {
                targets.add(sp);
            }
        }
        for (ServerPlayer sp : targets) {
            ModPackets.sendToPlayer(sp, new S2CBgmControlPacket(S2CBgmControlPacket.Track.STOP));
        }
    }

    @Override
    public void kill() {
        if (this.isRemoved()) return;
        this.killedByCommand = true;
        this.spawnedWeakenedEnding = false;
        this.phaseManager.markDefeated();
        clearSubAttacks();
        this.entityData.set(FLAME_ACTIVE, false);
        this.entityData.set(LASER_ACTIVE, false);
        this.setCurrentAttack(AttackType.NONE);
        if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            stopBgmForAllParticipants(sl);
            cleanupBattleEntities(sl);
        }
        this.bossEvent.removeAllPlayers();
        this.remove(RemovalReason.KILLED);
    }

    public boolean hurtFromPart(OmegaFloweyPartEntity part, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.kill();
            return true;
        }
        // Immediate retaliation when struck by ANY hostile mob, modded projectile/AOE, or Survival player!
        Entity attackerEnt = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        if (attackerEnt instanceof net.minecraft.world.entity.projectile.Projectile proj && proj.getOwner() != null) {
            attackerEnt = proj.getOwner();
        }
        if (attackerEnt instanceof LivingEntity attacker && attacker != this
                && !(attacker instanceof WildFloweyEntity)
                && !(attacker instanceof ChomperVineEntity)
                && !(attacker instanceof ActButtonEntity)) {
            boolean skipCreative = attacker instanceof Player p && (p.isCreative() || p.isSpectator());
            if (!skipCreative) {
                this.setLastHurtByMob(attacker);
                this.setTarget(attacker);
                if (!(attacker instanceof Player)) {
                    hostileMobs.add(attacker.getUUID());
                    lastMobHitTick = battleTicks;
                }
            }
        }
        if (this.killedByCommand || phaseManager.isInvulnerable()) {
            return false;
        }
        float finalDmg = amount * phaseManager.getDamageTakenMultiplier();
        if (finalDmg <= 0.01f) return false;
        this.lastCombatDamageSource = source;
        hurtFlashTicks = 8;
        this.entityData.set(HURT_FLASH, true);
        setTvExpression(TvExpression.PAIN_DAMAGE);
        if (phaseManager.getStage() == BossPhaseManager.Stage.FINALE && this.getHealth() - finalDmg <= 1.0f) {
            this.setHealth(1.0f);
            if (this.level() instanceof ServerLevel sl) {
                enterPelletTrap(sl);
            }
            return true;
        }
        if (phaseManager.getStage() == BossPhaseManager.Stage.NORMAL_CYCLE) {
            float maxSafeDmg = Math.max(0.0f, this.getHealth() - 1.0f);
            if (maxSafeDmg <= 0.01f) {
                return false;
            }
            finalDmg = Math.min(finalDmg, maxSafeDmg);
        }
        return super.hurt(source, finalDmg);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return hurtFromPart(this.bodyPart, source, amount);
    }

    @Override
    public void die(DamageSource source) {
        if (this.killedByCommand || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.kill();
            return;
        }
        if (phaseManager.getStage() != BossPhaseManager.Stage.DEFEATED && this.level() instanceof ServerLevel sl) {
            this.setHealth(1.0f);
            enterPelletTrap(sl);
            return;
        }
        super.die(source);
    }

    private void updateParticipantsAndScaling(ServerLevel sl) {
        // BossBar & BGM for ALL viewers (including Creative/Spectator spectators!), removing players who left > 82 blocks!
        List<ServerPlayer> viewers = getViewingPlayers(sl);
        Set<ServerPlayer> currentViewers = new HashSet<>(viewers);
        for (ServerPlayer existing : new ArrayList<>(bossEvent.getPlayers())) {
            if (!currentViewers.contains(existing) || existing.level() != sl || existing.distanceToSqr(this) > 82 * 82) {
                bossEvent.removePlayer(existing);
                ModPackets.sendToPlayer(existing, new S2CBgmControlPacket(S2CBgmControlPacket.Track.STOP));
            }
        }
        for (ServerPlayer sp : viewers) {
            if (!bossEvent.getPlayers().contains(sp)) {
                bossEvent.addPlayer(sp);
                if (ModConfig.ENABLE_CUSTOM_BGM.get()) {
                    ModPackets.sendToPlayer(sp, new S2CBgmControlPacket(currentTrackForStage()));
                }
            }
        }

        // Only Survival/Adventure players count toward combat participants & multiplayer HP scaling!
        List<ServerPlayer> combatPlayers = getCombatPlayers(sl);
        for (ServerPlayer sp : combatPlayers) {
            participants.add(sp.getUUID());
        }
        if (!scaledForPlayers && !participants.isEmpty()) {
            scaledForPlayers = true;
            float scaled = BossPhaseManager.computeScaledMaxHp(BASE_MAX_HP, participants.size(), ModConfig.BOSS_HP_MULTIPLIER.get());
            Objects.requireNonNull(this.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(scaled);
            this.setHealth(scaled);
        }
    }

    private S2CBgmControlPacket.Track currentTrackForStage() {
        return switch (phaseManager.getStage()) {
            case SOUL_WARNING, SOUL_PHASE -> S2CBgmControlPacket.Track.SOUL;
            case FINALE, PELLET_TRAP, SOUL_REVOLT -> S2CBgmControlPacket.Track.FINALE;
            default -> S2CBgmControlPacket.Track.NORMAL;
        };
    }

    private boolean hasSurvivalPlayerParticipants(ServerLevel sl) {
        return !getCombatPlayers(sl).isEmpty() || !participants.isEmpty();
    }

    /**
     * Triggered when a player eats Butterscotch Pie within 72 blocks (Asgore fight homage):
     * During NORMAL_CYCLE or FINALE, shakes Omega Flowey's old memories for 8 seconds (1/3 armor & toughness,
     * +80% damage taken) with a shared 30-second boss cooldown.
     */
    public boolean tryTriggerButterscotchPieReaction(ServerLevel sl, @Nullable Player eater) {
        if (!phaseManager.tryActivatePieWeakness()) {
            return false;
        }
        syncDefenseAttributes();
        hurtFlashTicks = 30;
        this.entityData.set(HURT_FLASH, true);
        setTvExpression(TvExpression.PANIC_NO);

        sl.addFreshEntity(OmegaProjectileEntity.createShockwave(
                sl, this, this.position().add(0, 6.0, 0), 0xFFD060, 2.2f, 1.25f, 14));
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 6.5, getZ(), 24, 3.0, 2.8, 3.0, 0.12);
        sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 6.5, getZ(), 18, 2.6, 2.4, 2.6, 0.15);

        sl.playSound(null, blockPosition(), ModSounds.SOUL_REVOLT.get(), SoundSource.HOSTILE, 1.65f, 1.15f);
        sl.playSound(null, blockPosition(), ModSounds.STATIC_NOISE.get(), SoundSource.HOSTILE, 1.45f, 1.05f);

        String debuffNote = (phaseManager.getStage() == BossPhaseManager.Stage.FINALE)
                ? "8秒間 被ダメージ+80%"
                : "8秒間 防御1/3・被ダメージ+80%";
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SUBTITLE, 85, 1.0f,
                "§e* バタースコッチの甘い香りが漂った… §cオメガフラウィーは昔の記憶を思い出し怯んだ！（" + debuffNote + "）");
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.COLOR_FLASH, 8, 0.45f, "#FFD066");
        broadcastOverlay(sl, S2CBossOverlayPacket.Kind.SHAKE, 16, 0.9f, "");
        updateBossBar();
        return true;
    }

    private void updateBossBar() {
        float prog = Math.max(0.0f, Math.min(1.0f, this.getHealth() / this.getMaxHealth()));
        bossEvent.setProgress(prog);
        String hpTag = String.format(" (%d / %d)", Math.round(getHealth()), Math.round(getMaxHealth()));
        boolean pieWeak = phaseManager.isPieWeakened();
        int activeDef = (int) Math.round(phaseManager.getActiveArmor());
        String weakTag = pieWeak ? " §6[記憶の揺らぎ: 被ダメ+80%]" : "";
        String title = switch (phaseManager.getStage()) {
            case SOUL_WARNING, SOUL_PHASE -> "§eオメガフラウィー [" + phaseManager.getActiveSoul().getJaName() + "のソウル戦]" + hpTag;
            case FINALE -> "§aオメガフラウィー [FINALE / DEFENSE: 0]" + weakTag + hpTag;
            case SAVE_OVERWRITE_LASER -> "§4FILE 3 LOADED..." + hpTag;
            case PELLET_TRAP, SOUL_REVOLT -> "§fNO... NO... NO!!!";
            default -> "§cオメガフラウィー [Cycle " + (phaseManager.getSoulsCleared() + 1) + "/6 / DEF:" + activeDef + "]" + weakTag + hpTag;
        };
        bossEvent.setName(Component.literal(title));
    }

    private void syncPhaseState() {
        this.entityData.set(STAGE_ORD, phaseManager.getStage().ordinal());
        this.entityData.set(SOUL_ORD, phaseManager.getCurrentCycle());
    }

    /** Active Survival/Adventure combat players within 64 blocks (excludes Creative & Spectator viewers). */
    private List<ServerPlayer> getCombatPlayers(ServerLevel sl) {
        return sl.getPlayers(p -> p.distanceToSqr(this) < 64 * 64 && !p.isCreative() && !p.isSpectator());
    }

    /** All viewing players within 72 blocks (includes Creative & Spectator viewers for BossBar & BGM). */
    private List<ServerPlayer> getViewingPlayers(ServerLevel sl) {
        return sl.getPlayers(p -> p.distanceToSqr(this) < 72 * 72);
    }

    private void broadcastOverlay(ServerLevel sl, S2CBossOverlayPacket.Kind kind, int dur, float intensity, String text) {
        if (!ModConfig.ENABLE_META_EFFECTS.get() && kind != S2CBossOverlayPacket.Kind.SUBTITLE) return;
        // Send subtitles to all viewers; send screen-obstructing shake/noise/flashes strictly to active combat players!
        List<ServerPlayer> recipients = (kind == S2CBossOverlayPacket.Kind.SUBTITLE) ? getViewingPlayers(sl) : getCombatPlayers(sl);
        for (ServerPlayer sp : recipients) {
            ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(kind, dur, intensity, text));
        }
    }

    private void broadcastBgm(ServerLevel sl, S2CBgmControlPacket.Track track) {
        if (track == S2CBgmControlPacket.Track.STOP) {
            stopBgmForAllParticipants(sl);
            return;
        }
        if (!ModConfig.ENABLE_CUSTOM_BGM.get()) return;
        for (ServerPlayer sp : getViewingPlayers(sl)) {
            ModPackets.sendToPlayer(sp, new S2CBgmControlPacket(track));
        }
    }

    private static Vec3 rotateY(Vec3 v, double rad) {
        double c = Math.cos(rad), s = Math.sin(rad);
        return new Vec3(v.x * c - v.z * s, v.y, v.x * s + v.z * c);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide && this.level() instanceof ServerLevel sl && !spawnedWeakenedEnding) {
            stopBgmForAllParticipants(sl);
        }
        super.remove(reason);
        bossEvent.removeAllPlayers();
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, e -> {
            BossPhaseManager.Stage stage = getSyncedStage();
            if (stage == BossPhaseManager.Stage.SOUL_REVOLT) {
                return e.setAndContinue(RawAnimation.begin().thenLoop("panic_revolt"));
            }
            if (stage == BossPhaseManager.Stage.SOUL_PHASE || stage == BossPhaseManager.Stage.SOUL_WARNING) {
                return e.setAndContinue(RawAnimation.begin().thenLoop("soul_barrier"));
            }
            if (isHurtFlashing()) {
                return e.setAndContinue(RawAnimation.begin().thenPlay("pain_damage"));
            }
            AttackType atk = getCurrentAttack();
            if (atk != AttackType.NONE) {
                return e.setAndContinue(RawAnimation.begin().thenLoop(atk.getAnimationName()));
            }
            return e.setAndContinue(RawAnimation.begin().thenLoop("idle_hover"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SoulsCleared", phaseManager.getSoulsCleared());
        tag.putInt("Cycle", phaseManager.getCurrentCycle());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SoulsCleared")) {
            phaseManager.forceStage(tag.getInt("SoulsCleared") >= 6
                    ? BossPhaseManager.Stage.FINALE : BossPhaseManager.Stage.NORMAL_CYCLE, tag.getInt("Cycle"));
            syncDefenseAttributes();
        }
    }
}
