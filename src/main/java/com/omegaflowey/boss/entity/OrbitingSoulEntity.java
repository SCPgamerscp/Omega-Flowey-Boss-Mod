package com.omegaflowey.boss.entity;

import com.omegaflowey.boss.boss.SoulType;
import com.omegaflowey.boss.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

/**
 * Floating colored Human Soul heart used during the Intro, Finale orbiting ally phase, and Soul Revolt!
 */
public class OrbitingSoulEntity extends Entity {
    private static final EntityDataAccessor<Integer> SOUL_INDEX =
            SynchedEntityData.defineId(OrbitingSoulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ORBIT_ANGLE =
            SynchedEntityData.defineId(OrbitingSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ORBIT_RADIUS =
            SynchedEntityData.defineId(OrbitingSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Optional<UUID>> TARGET_ENTITY =
            SynchedEntityData.defineId(OrbitingSoulEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private int lifeTicks = 0;
    private int maxLife = 20 * 120;

    public OrbitingSoulEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static OrbitingSoulEntity spawn(ServerLevel level, SoulType soul, UUID target, float startAngle, float radius, int maxLife) {
        OrbitingSoulEntity s = ModEntities.ORBITING_SOUL.get().create(level);
        if (s != null) {
            s.entityData.set(SOUL_INDEX, soul.ordinal());
            s.entityData.set(ORBIT_ANGLE, startAngle);
            s.entityData.set(ORBIT_RADIUS, radius);
            s.entityData.set(TARGET_ENTITY, Optional.ofNullable(target));
            s.maxLife = maxLife;
            Entity tgt = target == null ? null : level.getEntity(target);
            if (tgt != null) {
                s.setPos(tgt.getX() + Math.cos(startAngle) * radius, tgt.getY() + 2.2, tgt.getZ() + Math.sin(startAngle) * radius);
            }
            level.addFreshEntity(s);
        }
        return s;
    }

    public SoulType getSoulType() {
        return SoulType.byIndex(this.entityData.get(SOUL_INDEX));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(SOUL_INDEX, 0);
        this.entityData.define(ORBIT_ANGLE, 0f);
        this.entityData.define(ORBIT_RADIUS, 3.2f);
        this.entityData.define(TARGET_ENTITY, Optional.empty());
    }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;
        if (this.level() instanceof ServerLevel sl) {
            Optional<UUID> tgtOpt = this.entityData.get(TARGET_ENTITY);
            if (tgtOpt.isPresent()) {
                Entity tgt = sl.getEntity(tgtOpt.get());
                if (tgt != null && tgt.isAlive()) {
                    float angle = this.entityData.get(ORBIT_ANGLE) + 0.09f;
                    float radius = this.entityData.get(ORBIT_RADIUS);
                    this.entityData.set(ORBIT_ANGLE, angle);
                    double tx = tgt.getX() + Math.cos(angle) * radius;
                    double ty = tgt.getY() + 1.8 + Math.sin(lifeTicks * 0.12 + angle) * 0.65;
                    double tz = tgt.getZ() + Math.sin(angle) * radius;
                    Vec3 next = this.position().lerp(new Vec3(tx, ty, tz), 0.35);
                    this.setPos(next.x, next.y, next.z);
                }
            }
            if (lifeTicks > maxLife) {
                this.discard();
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(SOUL_INDEX, tag.getInt("Soul"));
        this.maxLife = tag.getInt("MaxLife");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Soul", this.entityData.get(SOUL_INDEX));
        tag.putInt("MaxLife", this.maxLife);
    }
}
