package com.omegaflowey.boss.entity.projectile;

import com.omegaflowey.boss.boss.SoulType;
import com.omegaflowey.boss.entity.OmegaFloweyEntity;
import com.omegaflowey.boss.registry.ModEntities;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * High-performance synced 3D/2.5D danmaku, persistent tracking Soul prop, and shockwave VFX entity:
 * - Expanded frustum culling AABB so huge props (Frying Pans, Notebook Walls, Giant Revolver, 16m Fire Pillars, Shockwaves) NEVER vanish at screen edges!
 * - All hostile damage uses armor-respecting DamageSources (mobProjectile / thrown / inFire) — NEVER bypasses armor!
 * - Vanilla 0.5s player i-frames are strictly preserved.
 */
public class OmegaProjectileEntity extends Projectile {
    public enum Kind {
        PELLET,
        SHURIKEN,
        FLY_SWARM,
        DAISY_PETAL,
        FINGER_PROP,
        RED_CIRCLE_PROP,
        FIRE_PILLAR_PROP,
        SHOCKWAVE_RING_PROP,
        SOUL_KNIFE,
        SOUL_GLOVE,
        SOUL_SHOE,
        SOUL_STAR_PROP,
        SOUL_NOTEBOOK_PROP,
        SOUL_WORD_BAD,
        SOUL_PAN_PROP,
        SOUL_FIRE_DROP,
        SOUL_REVOLVER_PROP,
        SOUL_RETICLE_PROP,
        SOUL_REVOLVER_BULLET,
        HEAL_BANDAGE,
        HEAL_THUMBSUP,
        HEAL_NOTE,
        HEAL_WORD_HOPE,
        HEAL_DONUT,
        HEAL_CLOVER,
        HEAL_ORB,
        PLAYER_REVOLVER_SHOT,
        PLAYER_SHURIKEN
    }

    public enum MotionMode {
        LINEAR,
        CONVERGE_DELAY,
        SINE_WAVE,
        ORBIT_SHRINK,
        KNIFE_SNAP_GRID,
        BOUNCE_GRAVITY,
        STATIC_PROP,
        TRACK_OFFSET
    }

    private static final EntityDataAccessor<Integer> KIND_DATA =
            SynchedEntityData.defineId(OmegaProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TINT_RGB =
            SynchedEntityData.defineId(OmegaProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE_DATA =
            SynchedEntityData.defineId(OmegaProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROLL_DEG =
            SynchedEntityData.defineId(OmegaProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPIN_SPEED =
            SynchedEntityData.defineId(OmegaProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> ACTION_FLASH =
            SynchedEntityData.defineId(OmegaProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_LIFE_DATA =
            SynchedEntityData.defineId(OmegaProjectileEntity.class, EntityDataSerializers.INT);

    private float damage = 11.0f;
    private int maxLifeTicks = 120;
    private int age = 0;
    private boolean friendly = false;
    private boolean isProp = false;
    private MotionMode motionMode = MotionMode.LINEAR;

    private double targetX, targetY, targetZ;
    private int delayTicks = 0;
    private float convergeSpeed = 0.95f;
    private Vec3 baseVel = Vec3.ZERO;
    private Vec3 perpAxis = new Vec3(1, 0, 0);
    private double waveAmp = 0.0;
    private double waveFreq = 0.25;
    private double wavePhase = 0.0;

    // Orbit / shrink parameters (Orange Gloves ring & Finale Pellet Trap)
    private double orbitCenterX, orbitCenterY, orbitCenterZ;
    private double orbitAngle = 0.0;
    private double orbitRadius = 8.0;
    private double orbitAngularVel = 0.08;
    private double orbitShrinkRate = 0.09;
    private double orbitDriftX, orbitDriftY, orbitDriftZ;

    // Knife grid snap-rotate
    private Vec3 snapVel = Vec3.ZERO;

    // Persistent tracking prop parameters (Overhead Frying Pans, Notebook Walls, Giant Revolver)
    private UUID trackTargetUuid = null;
    private UUID trackBasisBossUuid = null;
    private double trackOffRight = 0.0;
    private double trackOffY = 0.0;
    private double trackOffFwd = 0.0;
    private boolean trackUseBossAxes = false;

    // Shockwave expansion rate
    private float expandPerTick = 0.95f;

    public OmegaProjectileEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static OmegaProjectileEntity create(Level level, Entity owner, Kind kind, Vec3 pos, Vec3 vel,
                                               float damage, int rgb, int maxLife, boolean friendly) {
        OmegaProjectileEntity p = ModEntities.OMEGA_PROJECTILE.get().create(level);
        if (p != null) {
            p.setOwner(owner);
            p.setPos(pos.x, pos.y, pos.z);
            p.setOldPosAndRot();
            p.setDeltaMovement(vel);
            p.baseVel = vel;
            p.entityData.set(KIND_DATA, kind.ordinal());
            p.entityData.set(TINT_RGB, rgb);
            p.damage = damage;
            p.maxLifeTicks = maxLife;
            p.entityData.set(MAX_LIFE_DATA, maxLife);
            p.friendly = friendly;
            p.isProp = isPropKind(kind);
            p.entityData.set(SCALE_DATA, defaultScaleFor(kind));
            p.entityData.set(SPIN_SPEED, defaultSpinFor(kind));
            if (kind == Kind.SOUL_FIRE_DROP || kind == Kind.SOUL_SHOE) {
                p.motionMode = MotionMode.BOUNCE_GRAVITY;
            } else if (p.isProp) {
                p.motionMode = MotionMode.STATIC_PROP;
            }
        }
        return p;
    }

    public static OmegaProjectileEntity createShockwave(Level level, Entity owner, Vec3 pos, int rgb,
                                                        float startScale, float expandRate, int maxLife) {
        OmegaProjectileEntity ring = create(level, owner, Kind.SHOCKWAVE_RING_PROP, pos, Vec3.ZERO,
                0.0f, rgb, maxLife, false);
        if (ring != null) {
            ring.withScale(startScale);
            ring.expandPerTick = expandRate;
        }
        return ring;
    }

    public static boolean isPropKind(Kind k) {
        return k == Kind.FINGER_PROP
                || k == Kind.RED_CIRCLE_PROP
                || k == Kind.FIRE_PILLAR_PROP
                || k == Kind.SHOCKWAVE_RING_PROP
                || k == Kind.SOUL_STAR_PROP
                || k == Kind.SOUL_NOTEBOOK_PROP
                || k == Kind.SOUL_PAN_PROP
                || k == Kind.SOUL_REVOLVER_PROP
                || k == Kind.SOUL_RETICLE_PROP;
    }

    public static boolean isHealKind(Kind k) {
        return k == Kind.HEAL_BANDAGE
                || k == Kind.HEAL_THUMBSUP
                || k == Kind.HEAL_NOTE
                || k == Kind.HEAL_WORD_HOPE
                || k == Kind.HEAL_DONUT
                || k == Kind.HEAL_CLOVER
                || k == Kind.HEAL_ORB;
    }

    public static Kind healKindForSoul(SoulType soul) {
        return switch (soul) {
            case CYAN -> Kind.HEAL_BANDAGE;
            case ORANGE -> Kind.HEAL_THUMBSUP;
            case BLUE -> Kind.HEAL_NOTE;
            case PURPLE -> Kind.HEAL_WORD_HOPE;
            case GREEN -> Kind.HEAL_DONUT;
            case YELLOW -> Kind.HEAL_CLOVER;
        };
    }

    private static float defaultScaleFor(Kind k) {
        return switch (k) {
            case RED_CIRCLE_PROP -> 5.8f;
            case FIRE_PILLAR_PROP -> 3.4f;
            case SHOCKWAVE_RING_PROP -> 2.0f;
            case SOUL_NOTEBOOK_PROP -> 4.2f;
            case SOUL_PAN_PROP -> 3.4f;
            case SOUL_REVOLVER_PROP -> 3.6f;
            case FINGER_PROP -> 2.0f;
            case SOUL_SHOE -> 1.45f;
            case SOUL_WORD_BAD, HEAL_WORD_HOPE -> 1.50f;
            case SOUL_RETICLE_PROP -> 1.65f;
            case SOUL_KNIFE -> 1.10f;
            case SOUL_GLOVE -> 1.05f;
            case SHURIKEN, PLAYER_SHURIKEN -> 0.96f;
            case SOUL_FIRE_DROP -> 0.92f;
            case DAISY_PETAL, FLY_SWARM -> 0.80f;
            case PELLET -> 0.66f;
            case SOUL_REVOLVER_BULLET, PLAYER_REVOLVER_SHOT -> 0.88f;
            default -> 0.90f;
        };
    }

    private static float defaultSpinFor(Kind k) {
        return switch (k) {
            case SHURIKEN, PLAYER_SHURIKEN -> 32.0f;
            case SOUL_KNIFE -> 24.0f;
            case SOUL_STAR_PROP -> 14.0f;
            case SOUL_REVOLVER_PROP -> 9.0f;
            case SOUL_RETICLE_PROP -> 16.0f;
            case DAISY_PETAL -> 22.0f;
            default -> 0.0f;
        };
    }

    public OmegaProjectileEntity withScale(float scale) {
        this.entityData.set(SCALE_DATA, scale);
        return this;
    }

    public OmegaProjectileEntity withRoll(float deg, float spinDegPerTick) {
        this.entityData.set(ROLL_DEG, deg);
        this.entityData.set(SPIN_SPEED, spinDegPerTick);
        return this;
    }

    public void setTrackTarget(UUID targetUuid, UUID basisBossUuid, double offRight, double offY, double offFwd, boolean useBossAxes) {
        this.trackTargetUuid = targetUuid;
        this.trackBasisBossUuid = basisBossUuid;
        this.trackOffRight = offRight;
        this.trackOffY = offY;
        this.trackOffFwd = offFwd;
        this.trackUseBossAxes = useBossAxes;
        this.motionMode = MotionMode.TRACK_OFFSET;
    }

    public void triggerActionFlash(int durationTicks, float tiltDeg) {
        this.entityData.set(ACTION_FLASH, durationTicks);
        this.entityData.set(ROLL_DEG, tiltDeg);
    }

    public void setConvergeTarget(double tx, double ty, double tz, int delayTicks, float speed) {
        this.targetX = tx;
        this.targetY = ty;
        this.targetZ = tz;
        this.delayTicks = delayTicks;
        this.convergeSpeed = speed;
        this.motionMode = MotionMode.CONVERGE_DELAY;
    }

    public void setConvergeTarget(double tx, double ty, double tz, int delayTicks) {
        setConvergeTarget(tx, ty, tz, delayTicks, 0.95f);
    }

    public void setSineWave(Vec3 perpAxis, double amp, double freq, double phase) {
        this.perpAxis = perpAxis.normalize();
        this.waveAmp = amp;
        this.waveFreq = freq;
        this.wavePhase = phase;
        this.motionMode = MotionMode.SINE_WAVE;
    }

    public void setOrbitShrink(double cx, double cy, double cz, double startAngle, double startRadius,
                               double angularVel, double shrinkRate, Vec3 drift) {
        this.orbitCenterX = cx;
        this.orbitCenterY = cy;
        this.orbitCenterZ = cz;
        this.orbitAngle = startAngle;
        this.orbitRadius = startRadius;
        this.orbitAngularVel = angularVel;
        this.orbitShrinkRate = shrinkRate;
        this.orbitDriftX = drift.x;
        this.orbitDriftY = drift.y;
        this.orbitDriftZ = drift.z;
        this.motionMode = MotionMode.ORBIT_SHRINK;
    }

    public void setKnifeGridSnap(int holdTicks, Vec3 thrustVel) {
        this.delayTicks = holdTicks;
        this.snapVel = thrustVel;
        this.motionMode = MotionMode.KNIFE_SNAP_GRID;
    }

    public Kind getKind() {
        Kind[] vals = Kind.values();
        int idx = this.entityData.get(KIND_DATA);
        return vals[Math.max(0, Math.min(vals.length - 1, idx))];
    }

    public int getTintRgb() {
        return this.entityData.get(TINT_RGB);
    }

    public float getRenderScale() {
        return this.entityData.get(SCALE_DATA);
    }

    public float getRollDeg() {
        return this.entityData.get(ROLL_DEG);
    }

    public float getSpinSpeed() {
        return this.entityData.get(SPIN_SPEED);
    }

    public int getActionFlashTicks() {
        return this.entityData.get(ACTION_FLASH);
    }

    public int getMaxLifeSynced() {
        return Math.max(1, this.entityData.get(MAX_LIFE_DATA));
    }

    public boolean isPropEntity() {
        return isProp || isPropKind(getKind());
    }

    /**
     * Critical frustum-culling override: prevents giant Frying Pans (+7 blocks overhead), Notebook Walls,
     * Giant Revolver, 16-block Fire Pillars, and Shockwave Rings from vanishing when looking slightly away!
     */
    @Override
    public AABB getBoundingBoxForCulling() {
        Kind k = getKind();
        if (k == Kind.FIRE_PILLAR_PROP) {
            return super.getBoundingBoxForCulling().inflate(7.0, 20.0, 7.0);
        }
        if (isPropKind(k)) {
            return super.getBoundingBoxForCulling().inflate(24.0);
        }
        float r = Math.max(3.5f, getRenderScale() * 2.5f);
        return super.getBoundingBoxForCulling().inflate(r);
    }

    public void convertToSoulHeal(SoulType soul) {
        if (isProp) {
            this.discard();
            return;
        }
        Kind heal = healKindForSoul(soul);
        this.entityData.set(KIND_DATA, heal.ordinal());
        this.entityData.set(TINT_RGB, 0x48FF64);
        this.entityData.set(SCALE_DATA, 1.05f);
        this.friendly = true;
        this.damage = 5.0f;
        this.motionMode = MotionMode.LINEAR;
        Player p = this.level().getNearestPlayer(this, 42.0);
        if (p != null) {
            this.setDeltaMovement(p.getEyePosition().subtract(this.position()).normalize().scale(0.36));
        } else {
            this.setDeltaMovement(0, -0.15, 0);
        }
        this.maxLifeTicks = Math.max(this.maxLifeTicks, this.age + 100);
        this.entityData.set(MAX_LIFE_DATA, this.maxLifeTicks);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(KIND_DATA, 0);
        this.entityData.define(TINT_RGB, 0xFFFFFF);
        this.entityData.define(SCALE_DATA, 0.8f);
        this.entityData.define(ROLL_DEG, 0.0f);
        this.entityData.define(SPIN_SPEED, 0.0f);
        this.entityData.define(ACTION_FLASH, 0);
        this.entityData.define(MAX_LIFE_DATA, 120);
    }

    /**
     * Always returns an armor-respecting DamageSource (never indirectMagic / onFire) so Armor,
     * Armor Toughness, and Protection enchantments work fully, while NOT triggering IS_PROJECTILE immunity
     * on Endermen, <50% HP Withers, or projectile-immune modded bosses!
     */
    private DamageSource buildArmorRespectingDamageSource() {
        Entity owner = this.getOwner();
        if (owner instanceof LivingEntity living) {
            return this.damageSources().mobAttack(living);
        }
        return this.damageSources().thrown(this, owner);
    }

    private void spawnClientTrailParticles() {
        Kind k = getKind();
        int phase = (this.age + this.getId()) % 3;
        if (k == Kind.FIRE_PILLAR_PROP) {
            if (phase == 0) {
                double ox = (this.random.nextDouble() - 0.5) * 2.8;
                double oy = this.random.nextDouble() * 14.5;
                double oz = (this.random.nextDouble() - 0.5) * 2.8;
                this.level().addParticle(ParticleTypes.FLAME, getX() + ox, getY() + oy, getZ() + oz, 0, 0.22, 0);
                if (this.random.nextBoolean()) {
                    this.level().addParticle(ParticleTypes.LAVA, getX() + ox * 0.7, getY() + oy * 0.6, getZ() + oz * 0.7, 0, 0.1, 0);
                }
            }
            return;
        }
        if (k == Kind.SOUL_PAN_PROP) {
            int flash = getActionFlashTicks();
            if (flash > 0 || phase == 0) {
                int count = flash > 0 ? 3 : 1;
                for (int i = 0; i < count; i++) {
                    double ox = (this.random.nextDouble() - 0.5) * 3.8;
                    double oz = (this.random.nextDouble() - 0.5) * 2.2;
                    this.level().addParticle(flash > 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME,
                            getX() + ox, getY() - 0.5, getZ() + oz, 0, -0.28, 0);
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.xo = getX();
        this.yo = getY();
        this.zo = getZ();
        age++;

        if (this.level().isClientSide) {
            Vec3 v = this.getDeltaMovement();
            this.setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
            spawnClientTrailParticles();
            return;
        }

        // Countdown prop action flash (e.g. Frying Pan tilt & glow flash)
        int flash = this.entityData.get(ACTION_FLASH);
        if (flash > 0) {
            flash--;
            this.entityData.set(ACTION_FLASH, flash);
            if (flash == 0 && getKind() == Kind.SOUL_PAN_PROP) {
                this.entityData.set(ROLL_DEG, 0.0f);
            }
        }

        // Server authoritative motion
        switch (motionMode) {
            case TRACK_OFFSET -> {
                if (this.level() instanceof ServerLevel sl && trackTargetUuid != null) {
                    Entity tgt = sl.getEntity(trackTargetUuid);
                    if (tgt != null && tgt.isAlive()) {
                        Vec3 right = new Vec3(1, 0, 0);
                        Vec3 fwd = new Vec3(0, 0, 1);
                        if (trackUseBossAxes && trackBasisBossUuid != null) {
                            Entity boss = sl.getEntity(trackBasisBossUuid);
                            if (boss != null) {
                                double rad = Math.toRadians(boss.getYRot());
                                fwd = new Vec3(-Math.sin(rad), 0.0, Math.cos(rad));
                                right = new Vec3(-Math.cos(rad), 0.0, -Math.sin(rad));
                            }
                        }
                        Vec3 desired = tgt.position()
                                .add(right.scale(trackOffRight))
                                .add(0.0, trackOffY, 0.0)
                                .add(fwd.scale(trackOffFwd));
                        Vec3 next = this.position().lerp(desired, 0.28);
                        this.setDeltaMovement(next.subtract(this.position()));
                        this.setPos(next.x, next.y, next.z);
                    }
                }
            }
            case STATIC_PROP -> {
                Vec3 v = this.getDeltaMovement();
                this.setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
                Kind k = getKind();
                if (k == Kind.RED_CIRCLE_PROP) {
                    float s = Math.max(0.5f, getRenderScale() * 0.92f);
                    this.entityData.set(SCALE_DATA, s);
                } else if (k == Kind.SHOCKWAVE_RING_PROP) {
                    this.entityData.set(SCALE_DATA, getRenderScale() + expandPerTick);
                }
            }
            case CONVERGE_DELAY -> {
                if (delayTicks > 0) {
                    delayTicks--;
                    if (delayTicks == 0) {
                        Vec3 dir = new Vec3(targetX - getX(), targetY - getY(), targetZ - getZ()).normalize();
                        setDeltaMovement(dir.scale(convergeSpeed));
                    }
                } else {
                    Vec3 v = getDeltaMovement();
                    this.setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
                }
            }
            case KNIFE_SNAP_GRID -> {
                if (delayTicks > 0) {
                    delayTicks--;
                    if (delayTicks == 0) {
                        this.setDeltaMovement(snapVel);
                    }
                } else {
                    Vec3 v = getDeltaMovement();
                    this.setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
                }
            }
            case SINE_WAVE -> {
                double offset = Math.cos(age * waveFreq + wavePhase) * waveAmp;
                Vec3 v = baseVel.add(perpAxis.scale(offset));
                this.setDeltaMovement(v);
                this.setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
            }
            case ORBIT_SHRINK -> {
                orbitCenterX += orbitDriftX;
                orbitCenterY += orbitDriftY;
                orbitCenterZ += orbitDriftZ;
                orbitAngle += orbitAngularVel;
                orbitRadius = Math.max(0.25, orbitRadius - orbitShrinkRate);
                double nx = orbitCenterX + Math.cos(orbitAngle) * orbitRadius;
                double nz = orbitCenterZ + Math.sin(orbitAngle) * orbitRadius;
                Vec3 v = new Vec3(nx - getX(), orbitCenterY - getY(), nz - getZ());
                this.setDeltaMovement(v);
                this.setPos(nx, orbitCenterY, nz);
            }
            case BOUNCE_GRAVITY -> {
                Vec3 v = this.getDeltaMovement().add(0, -0.052, 0);
                if (this.level().getBlockState(this.blockPosition().below()).isSolid() && v.y < 0) {
                    v = new Vec3(v.x, Math.max(0.36, Math.abs(v.y) * 0.88), v.z);
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.1, getZ(), 2, 0.25, 0.05, 0.25, 0.03);
                    }
                }
                this.setDeltaMovement(v);
                this.setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
            }
            case LINEAR -> {
                Vec3 v = this.getDeltaMovement();
                this.setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
            }
        }

        // Collision checks (non-armor-piercing, preserving vanilla 0.5s i-frames; swept AABB + multipart boss support!)
        Kind k = getKind();
        if (k == Kind.FIRE_PILLAR_PROP) {
            if (age % 5 == 0) {
                AABB pillarBox = this.getBoundingBox().inflate(2.4, 8.5, 2.4);
                java.util.Set<UUID> pillarHit = new java.util.HashSet<>();
                for (net.minecraftforge.entity.PartEntity<?> part : this.level().getEntitiesOfClass(
                        net.minecraftforge.entity.PartEntity.class, pillarBox)) {
                    if (part.getParent() instanceof LivingEntity parent
                            && OmegaFloweyEntity.isValidCombatTarget(this.getOwner(), parent)
                            && pillarHit.add(parent.getUUID())) {
                        DamageSource fireSrc = parent.fireImmune() ? buildArmorRespectingDamageSource() : this.damageSources().inFire();
                        part.hurt(fireSrc, damage);
                        parent.setSecondsOnFire(4);
                    }
                }
                for (LivingEntity le : this.level().getEntitiesOfClass(LivingEntity.class, pillarBox,
                        e -> OmegaFloweyEntity.isValidCombatTarget(this.getOwner(), e))) {
                    if (pillarHit.add(le.getUUID())) {
                        DamageSource fireSrc = le.fireImmune() ? buildArmorRespectingDamageSource() : this.damageSources().inFire();
                        OmegaFloweyEntity.hurtCombatTarget(le, fireSrc, damage);
                        le.setSecondsOnFire(4);
                    }
                }
            }
        } else if (!isProp) {
            if (isHealKind(k)) {
                // Heals apply strictly to Survival/Adventure players (never heal rival mobs in Mob Battles!)
                List<Player> hits = this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(1.3),
                        p -> !p.isCreative() && !p.isSpectator());
                if (!hits.isEmpty()) {
                    Player p = hits.get(0);
                    p.heal(5.5f);
                    p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 90, 1, true, true));
                    this.level().playSound(null, p.blockPosition(), ModSounds.HEAL_CHIME.get(), SoundSource.PLAYERS, 0.75f, 1.15f);
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1.0, p.getZ(), 6, 0.4, 0.4, 0.4, 0.05);
                    }
                    this.discard();
                    return;
                }
            } else if (friendly) {
                AABB swept = this.getBoundingBox().minmax(new AABB(xo, yo, zo, xo, yo, zo)).inflate(1.0);
                List<LivingEntity> hits = this.level().getEntitiesOfClass(LivingEntity.class, swept,
                        e -> e != this.getOwner() && !(e instanceof Player) && e.isAlive());
                if (!hits.isEmpty()) {
                    LivingEntity tgt = hits.get(0);
                    OmegaFloweyEntity.hurtCombatTarget(tgt, buildArmorRespectingDamageSource(), damage);
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.3, getZ(), 6, 0.25, 0.25, 0.25, 0.15);
                    }
                    this.discard();
                    return;
                }
            } else {
                double rad = Math.min(1.25, 0.55 + getRenderScale() * 0.30);
                // Swept AABB from previous tick pos (xo, yo, zo) to current pos eliminates fast-bullet tunneling!
                AABB swept = this.getBoundingBox().minmax(new AABB(xo, yo, zo, xo, yo, zo)).inflate(rad);
                // Check Forge PartEntity hitboxes FIRST so Ender Dragon & multipart modded bosses always register hits!
                List<net.minecraftforge.entity.PartEntity> partHits =
                        this.level().getEntitiesOfClass(net.minecraftforge.entity.PartEntity.class, swept);
                for (net.minecraftforge.entity.PartEntity<?> part : partHits) {
                    if (part.getParent() instanceof LivingEntity parent
                            && OmegaFloweyEntity.isValidCombatTarget(this.getOwner(), parent)) {
                        part.hurt(buildArmorRespectingDamageSource(), damage);
                        if (k == Kind.SOUL_FIRE_DROP) {
                            parent.setSecondsOnFire(3);
                        }
                        if (this.level() instanceof ServerLevel sl) {
                            sl.sendParticles(k == Kind.SOUL_FIRE_DROP ? ParticleTypes.FLAME : ParticleTypes.CRIT,
                                    getX(), getY() + 0.3, getZ(), 6, 0.25, 0.25, 0.25, 0.12);
                        }
                        this.discard();
                        return;
                    }
                }
                List<LivingEntity> hits = this.level().getEntitiesOfClass(LivingEntity.class, swept,
                        e -> OmegaFloweyEntity.isValidCombatTarget(this.getOwner(), e));
                if (!hits.isEmpty()) {
                    LivingEntity tgt = hits.get(0);
                    OmegaFloweyEntity.hurtCombatTarget(tgt, buildArmorRespectingDamageSource(), damage);
                    if (k == Kind.SOUL_FIRE_DROP) {
                        tgt.setSecondsOnFire(3);
                    }
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(k == Kind.SOUL_FIRE_DROP ? ParticleTypes.FLAME : ParticleTypes.CRIT,
                                getX(), getY() + 0.3, getZ(), 6, 0.25, 0.25, 0.25, 0.12);
                    }
                    this.discard();
                    return;
                }
            }
        }

        if (age >= maxLifeTicks) {
            this.discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(KIND_DATA, tag.getInt("Kind"));
        this.damage = tag.getFloat("Damage");
        this.friendly = tag.getBoolean("Friendly");
        this.isProp = isPropKind(getKind());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Kind", this.entityData.get(KIND_DATA));
        tag.putFloat("Damage", this.damage);
        tag.putBoolean("Friendly", this.friendly);
    }
}
