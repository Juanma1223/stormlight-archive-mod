package com.stormlight.mod.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.UUID;

/**
 * A Lightweaver's Illumination decoy that draws hostile mob attention before dissipating into Stormlight.
 */
public class IllusionDecoyEntity extends PathfinderMob {
    private UUID ownerUuid;
    private int lifetimeTicks = 240;

    public IllusionDecoyEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public void setOwnerUuid(UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public void setLifetimeTicks(int ticks) {
        this.lifetimeTicks = ticks;
    }

    @Override
    protected void registerGoals() {
        // Stationary holographic decoy
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (this.tickCount % 3 == 0) {
                this.level().addParticle(ParticleTypes.END_ROD,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.6,
                        this.getY() + this.random.nextDouble() * 1.7,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.6,
                        0.0, 0.02, 0.0);
            }
            return;
        }

        lifetimeTicks--;
        if (lifetimeTicks <= 0) {
            dissolve();
            return;
        }

        // Taunt nearby hostile monsters every 15 ticks
        if (this.tickCount % 15 == 0) {
            AABB tauntBox = this.getBoundingBox().inflate(14.0);
            List<Monster> hostiles = this.level().getEntitiesOfClass(Monster.class, tauntBox);
            for (Monster monster : hostiles) {
                if (monster.getTarget() == null || !monster.getTarget().equals(this)) {
                    monster.setTarget(this);
                }
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide) {
            dissolve();
        }
        return true;
    }

    private void dissolve() {
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                    this.getX(), this.getY() + 1.0, this.getZ(),
                    20, 0.35, 0.7, 0.35, 0.08);
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK,
                    this.getSoundSource(), 0.7f, 1.5f);
        }
        this.discard();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Lifetime", lifetimeTicks);
        if (ownerUuid != null) {
            tag.putUUID("Owner", ownerUuid);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Lifetime")) {
            lifetimeTicks = tag.getInt("Lifetime");
        }
        if (tag.hasUUID("Owner")) {
            ownerUuid = tag.getUUID("Owner");
        }
    }
}
