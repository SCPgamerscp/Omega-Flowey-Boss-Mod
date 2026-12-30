package com.omegaflowey.boss.entity;

import com.omegaflowey.boss.boss.SoulType;
import com.omegaflowey.boss.config.ModConfig;
import com.omegaflowey.boss.network.*;
import com.omegaflowey.boss.registry.ModEntities;
import com.omegaflowey.boss.registry.ModItems;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Wild Flowey encountered in Plains/Flower Forests.
 * - Normal mode: right-click starts intro dialogue -> 6-Soul absorption -> red silhouette -> Omega Flowey!
 * - Weakened mode (post-boss defeat): right-click opens FIGHT / MERCY ending choice GUI!
 */
public class WildFloweyEntity extends PathfinderMob implements GeoEntity {
    public enum Face { SMILE, WINK, SERIOUS, EVIL, TERRIFIED, WEAKENED }

    private static final EntityDataAccessor<Integer> FACE =
            SynchedEntityData.defineId(WildFloweyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TRANSFORMING =
            SynchedEntityData.defineId(WildFloweyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WEAKENED_CHOICE =
            SynchedEntityData.defineId(WildFloweyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RUNNING_AWAY =
            SynchedEntityData.defineId(WildFloweyEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int transformTicks = 0;
    private int runAwayTicks = 0;
    private boolean choiceResolved = false;

    public WildFloweyEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(FACE, Face.SMILE.ordinal());
        this.entityData.define(TRANSFORMING, false);
        this.entityData.define(WEAKENED_CHOICE, false);
        this.entityData.define(RUNNING_AWAY, false);
    }

    public Face getFace() {
        Face[] vals = Face.values();
        return vals[Math.max(0, Math.min(vals.length - 1, this.entityData.get(FACE)))];
    }

    public void setFace(Face face) {
        this.entityData.set(FACE, face.ordinal());
    }

    public void setWeakenedChoiceMode(boolean weakened) {
        this.entityData.set(WEAKENED_CHOICE, weakened);
        if (weakened) {
            setFace(Face.WEAKENED);
        }
    }

    public boolean isWeakenedChoiceMode() {
        return this.entityData.get(WEAKENED_CHOICE);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.level().isClientSide || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (this.entityData.get(TRANSFORMING) || this.entityData.get(RUNNING_AWAY) || choiceResolved) {
            return InteractionResult.PASS;
        }
        if (isWeakenedChoiceMode()) {
            ModPackets.sendToPlayer(sp, new S2CChoiceGuiPacket(this.getId()));
        } else {
            ModPackets.sendToPlayer(sp, new S2CBgmControlPacket(S2CBgmControlPacket.Track.INTRO));
            ModPackets.sendToPlayer(sp, new S2CDialoguePacket(this.getId(), ModConfig.SKIP_INTRO_CUTSCENE_OPTION.get()));
        }
        return InteractionResult.CONSUME;
    }

    public void startTransformation(ServerPlayer initiator) {
        if (this.entityData.get(TRANSFORMING) || isWeakenedChoiceMode()) return;
        this.entityData.set(TRANSFORMING, true);
        this.transformTicks = 0;
        setFace(Face.EVIL);
        if (this.level() instanceof ServerLevel sl) {
            // Spawn 6 colored souls orbiting Wild Flowey!
            for (int i = 0; i < 6; i++) {
                OrbitingSoulEntity.spawn(sl, SoulType.byIndex(i), this.getUUID(),
                        (float) (i * Math.PI / 3.0), 2.8f, 110);
            }
            for (ServerPlayer sp : sl.getPlayers(p -> p.distanceToSqr(this) < 64 * 64)) {
                ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.RED_SILHOUETTE, 95, 1.0f, "オメガフラウィー降臨..."));
                ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.SHAKE, 70, 1.0f, ""));
            }
            sl.playSound(null, this.blockPosition(), ModSounds.LAUGH.get(), SoundSource.HOSTILE, 2.2f, 0.85f);
        }
    }

    public void resolveFinalChoice(ServerPlayer player, boolean mercy) {
        if (choiceResolved || !isWeakenedChoiceMode()) return;
        choiceResolved = true;
        if (!(this.level() instanceof ServerLevel sl)) return;

        // Shared base rewards
        dropReward(sl, new ItemStack(ModItems.DETERMINATION_KNIFE.get()));
        dropReward(sl, new ItemStack(ModItems.JUSTICE_REVOLVER.get()));
        dropReward(sl, new ItemStack(ModItems.OMEGA_SEED.get()));
        dropReward(sl, new ItemStack(ModItems.SAVE_STAR.get()));
        dropReward(sl, new ItemStack(ModItems.SOUL_HELMET.get()));
        dropReward(sl, new ItemStack(ModItems.SOUL_CHESTPLATE.get()));
        dropReward(sl, new ItemStack(ModItems.SOUL_LEGGINGS.get()));
        dropReward(sl, new ItemStack(ModItems.SOUL_BOOTS.get()));
        dropReward(sl, new ItemStack(ModItems.SOUL_BANDAGE.get(), 4));
        dropReward(sl, new ItemStack(ModItems.KINDNESS_DISH.get(), 4));
        dropReward(sl, new ItemStack(ModItems.HOPE_CLOVER.get(), 2));

        if (mercy) {
            setFace(Face.TERRIFIED);
            this.entityData.set(RUNNING_AWAY, true);
            dropReward(sl, new ItemStack(ModItems.FLOWEY_POT_ITEM.get()));
            for (ServerPlayer sp : sl.getPlayers(p -> p.distanceToSqr(this) < 64 * 64)) {
                sp.sendSystemMessage(Component.literal("§e* フラウィー「……なんで、ぼくにこんなに優しくするんだ？ 理解できない……！」"));
                sp.sendSystemMessage(Component.literal("§7* フラウィーは逃げ出した。"));
                ModPackets.sendToPlayer(sp, new S2CBgmControlPacket(S2CBgmControlPacket.Track.STOP));
            }
            sl.playSound(null, this.blockPosition(), ModSounds.HEAL_CHIME.get(), SoundSource.PLAYERS, 1.4f, 1.0f);
        } else {
            // FIGHT ending
            sl.playSound(null, this.blockPosition(), ModSounds.FIGHT_SLASH.get(), SoundSource.PLAYERS, 2.0f, 0.9f);
            dropReward(sl, new ItemStack(ModItems.HOPE_CLOVER.get(), 4));
            for (ServerPlayer sp : sl.getPlayers(p -> p.distanceToSqr(this) < 64 * 64)) {
                sp.sendSystemMessage(Component.literal("§c* 君はフラウィーにトドメを刺した……"));
                ModPackets.sendToPlayer(sp, new S2CBgmControlPacket(S2CBgmControlPacket.Track.STOP));
            }
            this.discard();
        }
    }

    private void dropReward(ServerLevel sl, ItemStack stack) {
        ItemEntity ie = new ItemEntity(sl, getX(), getY() + 0.8, getZ(), stack);
        ie.setDefaultPickUpDelay();
        ie.setDeltaMovement((sl.random.nextDouble() - 0.5) * 0.2, 0.35, (sl.random.nextDouble() - 0.5) * 0.2);
        sl.addFreshEntity(ie);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            Player nearest = sl.getNearestPlayer(this, 24.0);
            if (nearest != null) {
                double dx = nearest.getX() - getX();
                double dz = nearest.getZ() - getZ();
                float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
                this.setYRot(targetYaw);
                this.yBodyRot = targetYaw;
                this.yHeadRot = targetYaw;
                this.getLookControl().setLookAt(nearest, 30.0f, 30.0f);
            }
            if (this.entityData.get(TRANSFORMING)) {
                transformTicks++;
                if (transformTicks == 45) {
                    for (ServerPlayer sp : sl.getPlayers(p -> p.distanceToSqr(this) < 64 * 64)) {
                        ModPackets.sendToPlayer(sp, new S2CBossOverlayPacket(S2CBossOverlayPacket.Kind.STATIC_NOISE, 25, 0.9f, ""));
                    }
                    sl.playSound(null, this.blockPosition(), ModSounds.STATIC_NOISE.get(), SoundSource.HOSTILE, 1.5f, 1.0f);
                }
                if (transformTicks >= 95) {
                    OmegaFloweyEntity boss = ModEntities.OMEGA_FLOWEY.get().create(sl);
                    if (boss != null) {
                        boss.moveTo(getX(), getY() + 3.0, getZ(), this.getYRot(), 0);
                        sl.addFreshEntity(boss);
                        boss.beginBattleImmediately();
                    }
                    this.discard();
                }
            }
            if (this.entityData.get(RUNNING_AWAY)) {
                runAwayTicks++;
                if (runAwayTicks > 26) {
                    this.discard();
                }
            }
        }
    }

    @Override
    public void kill() {
        this.choiceResolved = true;
        if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            for (ServerPlayer sp : sl.getPlayers(p -> p.distanceToSqr(this) < 96 * 96)) {
                ModPackets.sendToPlayer(sp, new S2CBgmControlPacket(S2CBgmControlPacket.Track.STOP));
            }
            AABB box = new AABB(this.blockPosition()).inflate(24.0);
            for (OrbitingSoulEntity soul : sl.getEntitiesOfClass(OrbitingSoulEntity.class, box)) {
                soul.discard();
            }
        }
        this.remove(RemovalReason.KILLED);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.kill();
            return true;
        }
        if (isWeakenedChoiceMode() && source.getEntity() instanceof ServerPlayer sp && !choiceResolved) {
            ModPackets.sendToPlayer(sp, new S2CChoiceGuiPacket(this.getId()));
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isWeakenedChoiceMode() && !this.entityData.get(TRANSFORMING);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("WeakenedChoice", isWeakenedChoiceMode());
        tag.putBoolean("ChoiceResolved", choiceResolved);
        tag.putInt("Face", this.entityData.get(FACE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setWeakenedChoiceMode(tag.getBoolean("WeakenedChoice"));
        choiceResolved = tag.getBoolean("ChoiceResolved");
        this.entityData.set(FACE, tag.getInt("Face"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, e -> {
            if (this.entityData.get(RUNNING_AWAY)) {
                return e.setAndContinue(RawAnimation.begin().thenPlayAndHold("run_away"));
            }
            if (this.entityData.get(TRANSFORMING)) {
                return e.setAndContinue(RawAnimation.begin().thenPlayAndHold("evil_transform"));
            }
            if (isWeakenedChoiceMode()) {
                return e.setAndContinue(RawAnimation.begin().thenLoop("weakened_pant"));
            }
            return e.setAndContinue(RawAnimation.begin().thenLoop("idle"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
