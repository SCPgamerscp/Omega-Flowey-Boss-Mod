package com.omegaflowey.boss.entity.projectile;

import com.omegaflowey.boss.config.ModConfig;
import com.omegaflowey.boss.network.ModPackets;
import com.omegaflowey.boss.network.S2CBossOverlayPacket;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Video-faithful telegraphed 3D Thorny Vine thrust (video 01:58, 02:47, 04:10):
 * - Bright crimson-white laser warning web -> slams a massive 34-block 3D thorny vine across the arena
 * - Triggers shockwave ring, screen shake & brief crimson flash; deals armor-respecting mobAttack/thrown damage!
 */
public class VineSpikeEntity extends Entity {
    private static final EntityDataAccessor<Boolean> THRUSTING =
            SynchedEntityData.defineId(VineSpikeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DIR_X =
            SynchedEntityData.defineId(VineSpikeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y =
            SynchedEntityData.defineId(VineSpikeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z =
            SynchedEntityData.defineId(VineSpikeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LENGTH =
            SynchedEntityData.defineId(VineSpikeEntity.class, EntityDataSerializers.FLOAT);

    private int age = 0;
    private int telegraphTicks = 18;
    private float damage = 20.0f;
    private UUID ownerUuid = null;
    private boolean leadFx = true;

    public VineSpikeEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void setup(Vec3 direction, float damage, int telegraphTicks, Entity owner, boolean leadFx) {
        Vec3 n = direction.lengthSqr() > 1e-6 ? direction.normalize() : new Vec3(0, 0, 1);
        this.entityData.set(DIR_X, (float) n.x);
        this.entityData.set(DIR_Y, (float) n.y);
        this.entityData.set(DIR_Z, (float) n.z);
        this.entityData.set(LENGTH, 34.0f);
        this.damage = damage;
        this.telegraphTicks = telegraphTicks;
        this.ownerUuid = owner != null ? owner.getUUID() : null;
        this.leadFx = leadFx;
    }

    public void setup(Vec3 direction, float damage, int telegraphTicks, Entity owner) {
        setup(direction, damage, telegraphTicks, owner, true);
    }

    public void setup(Vec3 direction, float damage, int telegraphTicks) {
        setup(direction, damage, telegraphTicks, null, true);
    }

    public boolean isThrusting() {
        return this.entityData.get(THRUSTING);
    }

    public Vec3 getThrustDirection() {
        return new Vec3(this.entityData.get(DIR_X), this.entityData.get(DIR_Y), this.entityData.get(DIR_Z));
    }

    public float getBeamLength() {
        return this.entityData.get(LENGTH);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(THRUSTING, false);
        this.entityData.define(DIR_X, 0f);
        this.entityData.define(DIR_Y, 0f);
        this.entityData.define(DIR_Z, 1f);
        this.entityData.define(LENGTH, 34.0f);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(38.0);
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        Vec3 dir = getThrustDirection();
        if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            if (age == telegraphTicks) {
                this.entityData.set(THRUSTING, true);
                Entity ownerEnt = ownerUuid != null ? sl.getEntity(ownerUuid) : null;
                // Strictly armor-respecting damage (mobAttack or thrown — NEVER indirectMagic!)
                var dmgSrc = (ownerEnt instanceof LivingEntity living)
                        ? this.damageSources().mobAttack(living)
                        : this.damageSources().thrown(this, ownerEnt);

                if (leadFx) {
                    sl.playSound(null, this.blockPosition(), ModSounds.VINE_THRUST.get(), SoundSource.HOSTILE, 2.0f, 0.85f);
                    Vec3 mid = this.position().add(dir.scale(getBeamLength() * 0.45));
                    sl.addFreshEntity(OmegaProjectileEntity.createShockwave(sl, ownerEnt != null ? ownerEnt : this,
                            mid, 0x55FF44, 1.4f, 0.95f, 11));
                    if (ModConfig.ENABLE_META_EFFECTS.get()) {
                        for (ServerPlayer sp : sl.getPlayers(p -> p.distanceToSqr(this) < 64 * 64 && !p.isCreative() && !p.isSpectator())) {
                            ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.SHAKE, 10, 0.9f, ""));
                            ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.COLOR_FLASH, 4, 0.30f, "#FF2A3A"));
                        }
                    }
                }

                int len = (int) getBeamLength();
                Set<UUID> hitEntities = new HashSet<>();
                for (int i = 0; i < len; i++) {
                    Vec3 p = this.position().add(dir.scale(i));
                    if (i % 3 == 0) {
                        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.x, p.y, p.z, 2, 0.35, 0.35, 0.35, 0.04);
                        sl.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 2, 0.25, 0.25, 0.25, 0.12);
                    }
                    AABB hit = new AABB(p.x - 1.05, p.y - 1.05, p.z - 1.05, p.x + 1.05, p.y + 1.05, p.z + 1.05);
                    for (net.minecraftforge.entity.PartEntity<?> part : sl.getEntitiesOfClass(
                            net.minecraftforge.entity.PartEntity.class, hit)) {
                        if (part.getParent() instanceof LivingEntity parent
                                && com.omegaflowey.boss.entity.OmegaFloweyEntity.isValidCombatTarget(ownerEnt, parent)
                                && hitEntities.add(parent.getUUID()) && part.hurt(dmgSrc, damage)) {
                            Vec3 cur = parent.getDeltaMovement();
                            parent.setDeltaMovement(cur.x + dir.x * 0.55, Math.max(cur.y, 1.34), cur.z + dir.z * 0.55);
                            parent.hurtMarked = true;
                        }
                    }
                    for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, hit,
                            x -> com.omegaflowey.boss.entity.OmegaFloweyEntity.isValidCombatTarget(ownerEnt, x))) {
                        // Only launch once per hit (no multi-segment / multi-vine stacking); vy=1.34 peaks at ~10 blocks!
                        if (hitEntities.add(le.getUUID()) && com.omegaflowey.boss.entity.OmegaFloweyEntity.hurtCombatTarget(le, dmgSrc, damage)) {
                            Vec3 cur = le.getDeltaMovement();
                            le.setDeltaMovement(cur.x + dir.x * 0.55, Math.max(cur.y, 1.34), cur.z + dir.z * 0.55);
                            le.hurtMarked = true;
                        }
                    }
                }
            } else if (age > telegraphTicks + 16) {
                this.discard();
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
