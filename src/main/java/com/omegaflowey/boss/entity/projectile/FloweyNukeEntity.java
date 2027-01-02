package com.omegaflowey.boss.entity.projectile;

import com.omegaflowey.boss.config.ModConfig;
import com.omegaflowey.boss.network.ModPackets;
import com.omegaflowey.boss.network.S2CBossOverlayPacket;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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

import java.util.UUID;

/**
 * Falling atomic bomb with Flowey's grinning face (video 02:42).
 * Detonates into a colossal 16-block roaring 3D fire pillar, incandescent mushroom shockwave rings,
 * heavy screen shake, brief orange-white flash, and armor-respecting explosion damage!
 */
public class FloweyNukeEntity extends Entity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float damage = 22.0f;
    private int age = 0;
    private UUID ownerUuid = null;

    public FloweyNukeEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    public void setOwnerUuid(UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(6.0);
    }

    @Override
    public void tick() {
        super.tick();
        this.xo = getX();
        this.yo = getY();
        this.zo = getZ();
        age++;
        this.setDeltaMovement(0, -0.88, 0);
        this.setPos(getX(), getY() + getDeltaMovement().y, getZ());

        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.FLAME, getX(), getY() + 2.3, getZ(), 0, 0.24, 0);
            this.level().addParticle(ParticleTypes.LAVA, getX(), getY() + 2.1, getZ(), 0, 0.16, 0);
            this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 2.7, getZ(), 0, 0.26, 0);
        } else {
            boolean hitGround = this.level().getBlockState(this.blockPosition().below()).isSolid() || age > 85;
            if (hitGround) {
                detonate();
            }
        }
    }

    private void detonate() {
        Level lvl = this.level();
        lvl.playSound(null, this.blockPosition(), ModSounds.NUKE_EXPLODE.get(), SoundSource.HOSTILE, 2.0f, 0.85f);
        if (lvl instanceof ServerLevel sl) {
            Entity owner = ownerUuid != null ? sl.getEntity(ownerUuid) : null;
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.0, getZ(), 2, 1.0, 1.0, 1.0, 0.0);
            for (int i = 0; i < 16; i++) {
                sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + i * 1.0, getZ(), 9, 1.35, 0.4, 1.35, 0.06);
                if (i % 3 == 0) {
                    sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + i * 0.9, getZ(), 4, 1.1, 0.3, 1.1, 0.1);
                }
            }
            // Mushroom cap smoke & glowing ring burst!
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 13.0, getZ(), 24, 3.6, 1.2, 3.6, 0.04);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 8.0, getZ(), 18, 2.8, 3.5, 2.8, 0.12);

            // Towering 16-block persistent 3D flame pillar (inFire -> armor-respecting!)
            sl.addFreshEntity(OmegaProjectileEntity.create(sl, owner != null ? owner : this,
                    OmegaProjectileEntity.Kind.FIRE_PILLAR_PROP,
                    new Vec3(getX(), getY() + 0.4, getZ()), Vec3.ZERO, damage * 0.75f, 0xFF7A18, 44, false));

            // Dual expanding giant shockwave rings (ground blast + mushroom cap!)
            sl.addFreshEntity(OmegaProjectileEntity.createShockwave(sl, owner != null ? owner : this,
                    new Vec3(getX(), getY() + 0.5, getZ()), 0xFF8C24, 2.2f, 1.25f, 14));
            sl.addFreshEntity(OmegaProjectileEntity.createShockwave(sl, owner != null ? owner : this,
                    new Vec3(getX(), getY() + 9.5, getZ()), 0xFFF2AA, 1.8f, 1.05f, 14));

            // Screen shake + fiery incandescent flash for active combat players only (skip Creative/Spectator viewers)
            if (ModConfig.ENABLE_META_EFFECTS.get()) {
                for (ServerPlayer sp : sl.getPlayers(p -> p.distanceToSqr(this) < 64 * 64 && !p.isCreative() && !p.isSpectator())) {
                    ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.SHAKE, 16, 1.3f, ""));
                    ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.COLOR_FLASH, 6, 0.45f, "#FFBB55"));
                }
            }

            if (ModConfig.isTerrainDestructionAllowed()) {
                lvl.explode(this, getX(), getY(), getZ(), 3.8f, Level.ExplosionInteraction.MOB);
            }
            AABB blast = new AABB(blockPosition()).inflate(4.8, 12.0, 4.8);
            var dmgSrc = this.damageSources().explosion(this, owner != null ? owner : this);
            java.util.Set<UUID> damaged = new java.util.HashSet<>();
            for (net.minecraftforge.entity.PartEntity<?> part : lvl.getEntitiesOfClass(
                    net.minecraftforge.entity.PartEntity.class, blast)) {
                if (part.getParent() instanceof net.minecraft.world.entity.LivingEntity parent
                        && com.omegaflowey.boss.entity.OmegaFloweyEntity.isValidCombatTarget(owner, parent)
                        && damaged.add(parent.getUUID())) {
                    part.hurt(dmgSrc, damage);
                    parent.setSecondsOnFire(4);
                }
            }
            for (net.minecraft.world.entity.LivingEntity le : lvl.getEntitiesOfClass(
                    net.minecraft.world.entity.LivingEntity.class, blast,
                    e -> com.omegaflowey.boss.entity.OmegaFloweyEntity.isValidCombatTarget(owner, e))) {
                if (damaged.add(le.getUUID())) {
                    com.omegaflowey.boss.entity.OmegaFloweyEntity.hurtCombatTarget(le, dmgSrc, damage);
                    le.setSecondsOnFire(4);
                }
            }
        }
        this.discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        damage = tag.getFloat("Damage");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Damage", damage);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, e ->
                e.setAndContinue(RawAnimation.begin().thenLoop("fall"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
