package com.claudehorror.entity;

import com.claudehorror.HorrorMod;
import com.claudehorror.director.Director;
import com.claudehorror.director.Fx;
import com.claudehorror.item.FlashlightItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;

public class DoppelgangerEntity extends Monster {
    public enum Mode { STALK, BEHIND, CHASE }

    private static final EntityDataAccessor<Optional<UUID>> VICTIM =
            SynchedEntityData.defineId(DoppelgangerEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private Mode mode = Mode.STALK;
    private int age;
    private int watched;

    public DoppelgangerEntity(EntityType<? extends DoppelgangerEntity> type, Level level) {
        super(type, level);
        ((GroundPathNavigation) getNavigation()).setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100)
                .add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.ATTACK_DAMAGE, 6);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VICTIM, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, false));
    }

    public void setup(UUID victim, Mode mode) {
        entityData.set(VICTIM, Optional.of(victim));
        this.mode = mode;
        this.age = 0;
        this.watched = 0;
    }

    public UUID getVictim() {
        return entityData.get(VICTIM).orElse(null);
    }

    public Mode getMode() {
        return mode;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        UUID id = getVictim();
        if (id == null) {
            // Spawned by egg or /summon: pick the nearest player.
            if (level().getNearestPlayer(this, 48) instanceof ServerPlayer p) setup(p.getUUID(), Mode.STALK);
            return;
        }
        if (!(level().getPlayerByUUID(id) instanceof ServerPlayer player) || !player.isAlive()
                || player.isSpectator()) {
            discard();
            return;
        }
        age++;
        double dist = distanceTo(player);
        getLookControl().setLookAt(player, 90, 90);
        boolean seen = Fx.isLookingAt(player, this);

        switch (mode) {
            case STALK -> {
                getNavigation().stop();
                setYRot(yHeadRot);
                if (seen) watched++;
                if (seen && dist < 9) {
                    startChase(player);
                } else if (dist < 14 || watched > 50) {
                    vanish();
                    Fx.sound(player, HorrorMod.WHISPER.get(), player.position(), 1F, 1F);
                } else if (age > 1200) {
                    discard();
                }
            }
            case BEHIND -> {
                getNavigation().stop();
                if (age % 40 == 5) Fx.sound(player, HorrorMod.BREATH.get(), position(), 1F, 1F);
                if (seen && age > 3) {
                    Fx.jumpscare(player, 25);
                    vanish();
                } else if (age > 300 || dist > 8) {
                    discard();
                }
            }
            case CHASE -> {
                if (age % 5 == 0) getNavigation().moveTo(player, 1.0);
                if (age % 60 == 1) Fx.sound(player, HorrorMod.BREATH.get(), position(), 2F, 0.8F);
                if (seen && dist < 16 && FlashlightItem.isHoldingLit(player)) {
                    addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 2, false, false));
                }
                // Stuck or left behind: reappear near the victim.
                if (age % 80 == 0 && (dist > 24 || (getNavigation().isDone() && dist > 4))) {
                    Fx.findSpot(player, 8, 12, true).ifPresent(p -> teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5));
                }
                if (dist < 1.6 && hasLineOfSight(player)) {
                    Fx.jumpscare(player, 40);
                    player.hurt(damageSources().mobAttack(this), 6F);
                    player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0));
                    vanish();
                    Director.chaseEnded(player);
                } else if (age > 500) {
                    vanish();
                    Director.chaseEnded(player);
                }
            }
        }
    }

    public void startChase(ServerPlayer player) {
        setup(player.getUUID(), Mode.CHASE);
        Fx.sound(player, HorrorMod.SCREAM.get(), position(), 2F, 0.7F);
        Fx.sound(player, HorrorMod.DRONE.get(), player.position(), 1F, 1F);
    }

    public void vanish() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 30, 0.3, 0.8, 0.3, 0.02);
        }
        playSound(SoundEvents.ENDERMAN_TELEPORT, 0.5F, 0.5F);
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        // Weapons do not work on him. A hit only makes a watcher angry.
        if (!level().isClientSide && mode != Mode.CHASE && source.getEntity() instanceof ServerPlayer p) {
            startChase(p);
        }
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
