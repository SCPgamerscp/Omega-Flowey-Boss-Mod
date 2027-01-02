package com.omegaflowey.boss.entity.projectile;

import com.omegaflowey.boss.entity.OmegaFloweyEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Floating serrated vine chomper head (video 03:17) connected via a segmented green vine stalk
 * back to Omega Flowey! Smooth snaking movement with no double-move jitter.
 */
public class ChomperVineEntity extends Mob implements GeoEntity {
    private static final EntityDataAccessor<Integer> ANCHOR_ENTITY_ID =
            SynchedEntityData.defineId(ChomperVineEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SHOULDER_SIDE =
            SynchedEntityData.defineId(ChomperVineEntity.class, EntityDataSerializers.FLOAT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int lifeTicks = 0;
    private float phaseOffset = 0.0f;

    public ChomperVineEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 28.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.35);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ANCHOR_ENTITY_ID, -1);
        this.entityData.define(SHOULDER_SIDE, 0.0f);
    }

    public void setAnchorBoss(int bossEntityId, float shoulderSide, float phaseOffset) {
        this.entityData.set(ANCHOR_ENTITY_ID, bossEntityId);
        this.entityData.set(SHOULDER_SIDE, shoulderSide);
        this.phaseOffset = phaseOffset;
    }

    public int getAnchorEntityId() {
        return this.entityData.get(ANCHOR_ENTITY_ID);
    }

    public float getShoulderSide() {
        return this.entityData.get(SHOULDER_SIDE);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(28.0);
    }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;
        if (this.level().isClientSide) {
            return;
        }
        net.minecraft.world.entity.LivingEntity target = null;
        net.minecraft.world.entity.Entity anchor = getAnchorEntityId() >= 0 ? this.level().getEntity(getAnchorEntityId()) : null;
        if (anchor instanceof com.omegaflowey.boss.entity.OmegaFloweyEntity boss) {
            net.minecraft.world.entity.LivingEntity bt = boss.getActiveCombatTarget();
            if (bt != null && bt.isAlive() && bt.distanceToSqr(this) < 64 * 64) {
                target = bt;
            }
        }
        if (target == null) {
            Player nearest = this.level().getNearestPlayer(this, 64.0);
            if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
                target = nearest;
            }
        }
        if (target != null && target.isAlive()) {
            Vec3 targetCenter = target.position().add(0, target.getBbHeight() * 0.5, 0);
            Vec3 diff = targetCenter.subtract(this.position());
            double dist = diff.length();
            if (dist > 0.4) {
                Vec3 dir = diff.normalize();
                Vec3 side = new Vec3(-dir.z, 0, dir.x);
                Vec3 wobble = side.scale(Math.sin(lifeTicks * 0.28 + phaseOffset) * 0.28)
                        .add(0, Math.cos(lifeTicks * 0.22 + phaseOffset) * 0.14, 0);
                Vec3 vel = dir.scale(0.52).add(wobble);
                this.setDeltaMovement(vel);
                float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
                this.setYRot(yaw);
                this.yBodyRot = yaw;
                this.yHeadRot = yaw;
            }
            if ((dist < Math.max(2.6, target.getBbWidth() * 0.9 + 1.5) || this.getBoundingBox().inflate(1.2).intersects(target.getBoundingBox()))
                    && lifeTicks % 12 == 0) {
                if (!(target instanceof Player pl) || (!pl.isCreative() && !pl.isSpectator())) {
                    OmegaFloweyEntity.hurtCombatTarget(target, this.damageSources().mobAttack(this), 13.0f);
                }
            }
        }
        if (lifeTicks > 20 * 7) {
            this.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Life", lifeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lifeTicks = tag.getInt("Life");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, e ->
                e.setAndContinue(RawAnimation.begin().thenLoop("chomp"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
