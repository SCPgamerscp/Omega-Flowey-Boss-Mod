package com.omegaflowey.boss.entity;

import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;

/**
 * Glowing ACT / HELP button spawned during each of the 6 Soul phases.
 * Touching, right-clicking, or striking it calls for help, reverses projectiles into heals,
 * drops Flowey's defense, and grants Beacon Lv2 buff!
 */
public class ActButtonEntity extends Mob {
    private static final EntityDataAccessor<Optional<UUID>> OWNER_BOSS =
            SynchedEntityData.defineId(ActButtonEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> SOUL_INDEX =
            SynchedEntityData.defineId(ActButtonEntity.class, EntityDataSerializers.INT);

    private boolean triggered = false;
    private int lifeTicks = 0;

    public ActButtonEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(OWNER_BOSS, Optional.empty());
        this.entityData.define(SOUL_INDEX, 0);
    }

    public void setOwnerBoss(UUID uuid) {
        this.entityData.set(OWNER_BOSS, Optional.ofNullable(uuid));
    }

    public void setSoulIndex(int idx) {
        this.entityData.set(SOUL_INDEX, idx);
    }

    public int getSoulIndex() {
        return this.entityData.get(SOUL_INDEX);
    }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;
        this.setDeltaMovement(0, Math.sin(lifeTicks * 0.16) * 0.05, 0);
        if (this.level().isClientSide) {
            if (lifeTicks % 2 == 0) {
                double ang = lifeTicks * 0.4;
                this.level().addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,
                        getX() + Math.cos(ang) * 1.1, getY() + 0.65, getZ() + Math.sin(ang) * 1.1, 0, 0.05, 0);
            }
            return;
        }
        if (!triggered) {
            Player near = this.level().getNearestPlayer(this, 2.6);
            if (near != null && !near.isSpectator() && !near.isCreative()) {
                activate(near);
                return;
            }
            if (this.level() instanceof ServerLevel sl) {
                Entity bossEnt = this.entityData.get(OWNER_BOSS).map(sl::getEntity).orElse(null);
                java.util.List<net.minecraft.world.entity.LivingEntity> nearMobs = sl.getEntitiesOfClass(
                        net.minecraft.world.entity.LivingEntity.class, this.getBoundingBox().inflate(2.2),
                        e -> !(e instanceof Player) && OmegaFloweyEntity.isValidCombatTarget(bossEnt, e));
                if (!nearMobs.isEmpty()) {
                    activate(nearMobs.get(0));
                }
            }
        }
    }

    @Override
    public void kill() {
        this.triggered = true;
        this.remove(RemovalReason.KILLED);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.kill();
            return true;
        }
        if (!this.level().isClientSide && !triggered && source.getEntity() instanceof net.minecraft.world.entity.LivingEntity le) {
            if (le instanceof Player p) {
                if (!p.isSpectator()) {
                    activate(p);
                }
            } else if (this.level() instanceof ServerLevel sl) {
                Entity bossEnt = this.entityData.get(OWNER_BOSS).map(sl::getEntity).orElse(null);
                if (OmegaFloweyEntity.isValidCombatTarget(bossEnt, le)) {
                    activate(le);
                }
            }
        }
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide && !triggered && !player.isSpectator()) {
            activate(player);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    private void activate(Entity activator) {
        triggered = true;
        this.level().playSound(null, this.blockPosition(), ModSounds.ACT_HELP.get(), SoundSource.PLAYERS, 2.0f, 1.0f);
        if (this.level() instanceof ServerLevel sl) {
            this.entityData.get(OWNER_BOSS).ifPresent(uuid -> {
                Entity ent = sl.getEntity(uuid);
                if (ent instanceof OmegaFloweyEntity boss) {
                    boss.onActHelpActivated(activator);
                }
            });
        }
        this.discard();
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SoulIndex", getSoulIndex());
        this.entityData.get(OWNER_BOSS).ifPresent(u -> tag.putUUID("OwnerBoss", u));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSoulIndex(tag.getInt("SoulIndex"));
        if (tag.hasUUID("OwnerBoss")) {
            setOwnerBoss(tag.getUUID("OwnerBoss"));
        }
    }
}
