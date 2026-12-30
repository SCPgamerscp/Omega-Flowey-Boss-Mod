package com.omegaflowey.boss.entity;

import com.omegaflowey.boss.boss.BossPhaseManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.entity.PartEntity;

/**
 * Multipart hitbox segment for Omega Flowey (head_tv = 1.25x weakpoint, body_jaw = 1.0x, arms = 0.85x).
 */
public class OmegaFloweyPartEntity extends PartEntity<OmegaFloweyEntity> {
    public final String partName;
    private final EntityDimensions size;

    public OmegaFloweyPartEntity(OmegaFloweyEntity parent, String partName, float width, float height) {
        super(parent);
        this.partName = partName;
        this.size = EntityDimensions.scalable(width, height);
        this.refreshDimensions();
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return this.getParent().hurtFromPart(this, source, amount);
        }
        if (this.isInvulnerableTo(source)) {
            return false;
        }
        float mul = BossPhaseManager.getPartDamageMultiplier(partName);
        return this.getParent().hurtFromPart(this, source, amount * mul);
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || this.getParent() == entity;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        throw new UnsupportedOperationException("Part entities are synced via parent OmegaFloweyEntity");
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return this.size;
    }
}
